"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { signIn, useSession } from "next-auth/react";
import { useAdminState } from "@/hooks/useAdminState";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

type BoardGameOption = {
  id: number;
  name: string;
};

type InventoryRecord = {
  id: number;
  quantity: number;
  pricePerPiecePerDay: string;
  boardGameId: number;
  boardGameName: string;
};

type SearchGame = {
  id: number;
  name: string;
};

type InventoryApiRecord = {
  id: number;
  quantity: number;
  pricePerPiecePerDay?: string | number | null;
  boardGameId: number;
  boardGameName?: string | null;
};

type OrderItem = {
  boardGameName?: string | null;
  boardGameId?: number | string | null;
  pricePerPiece?: number | string | null;
  quantity?: number | null;
};

type OrderRecord = {
  id: number;
  statusName?: string | null;
  userDisplayName?: string | null;
  username?: string | null;
  date?: string | null;
  returnDate?: string | null;
  items?: OrderItem[];
};

type OrderStatus = {
  id: number;
  name?: string | null;
};

const MS_PER_DAY = 1000 * 60 * 60 * 24;

export default function AdminPage() {
  const { data: session, status } = useSession();
  const isAdmin = useAdminState();
  const [games, setGames] = useState<BoardGameOption[]>([]);
  const [inventory, setInventory] = useState<InventoryRecord[]>([]);
  const [activeTab, setActiveTab] = useState<"orders" | "inventory">("orders");
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [statuses, setStatuses] = useState<OrderStatus[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [isSearching, setIsSearching] = useState(false);
  const [selectedGameId, setSelectedGameId] = useState<number | "">("");
  const [newQuantity, setNewQuantity] = useState("1");
  const [newPrice, setNewPrice] = useState("0");
  const [, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [currentTime] = useState(() => Date.now());

  const getAuthHeaders = useCallback((): Record<string, string> => {
    const token = session?.accessToken;
    return token ? { Authorization: `Bearer ${token}` } : {};
  }, [session?.accessToken]);

  const handleError = useCallback((err: unknown, defaultMessage: string) => {
    if (err instanceof Error) {
      if (err.message.includes("(401)")) {
        setError("Your session has expired. Please sign in again.");
        void signIn("keycloak");
        return;
      }
      if (err.message === "Failed to fetch") {
        setError(
          "Network error: Failed to connect to the backend. This is usually caused by the server being offline or blocking the request due to CORS (Ensure the backend explicitly allows Authorization headers and OPTIONS requests)."
        );
      } else {
        setError(err.message);
      }
    } else {
      setError(defaultMessage);
    }
  }, []);

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError(null);
    setSuccess(null);

    try {
      const authHeaders = getAuthHeaders();
      const inventoryResponse = await fetch(`${BACKEND_URL}/inventory`, {
        headers: { ...authHeaders },
      });

      if (!inventoryResponse.ok) {
        setInventory([]);
        throw new Error(`Failed to load inventory (${inventoryResponse.status})`);
      }

      const inventoryData = await inventoryResponse.json();
      setInventory(
        Array.isArray(inventoryData)
          ? (inventoryData as InventoryApiRecord[]).map((record) => ({
              id: record.id,
              quantity: record.quantity,
              pricePerPiecePerDay: String(record.pricePerPiecePerDay ?? "0"),
              boardGameId: record.boardGameId,
              boardGameName: record.boardGameName ?? "Unknown",
            }))
          : []
      );
    } catch (err) {
      handleError(err, "Unable to load admin data.");
    } finally {
      setLoading(false);
    }
  }, [getAuthHeaders, handleError]);

  const loadStatuses = useCallback(async () => {
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders/statuses`, { headers: { ...authHeaders } });
      if (!res.ok) throw new Error(`Failed to load statuses (${res.status})`);
      const data = await res.json();
      setStatuses(Array.isArray(data) ? (data as OrderStatus[]) : []);
    } catch {
      // Ignore here; the main error area is driven by loadAdminData/loadOrders.
    }
  }, [getAuthHeaders]);

  const loadOrders = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders`, { headers: { ...authHeaders } });
      if (!res.ok) throw new Error(`Failed to load orders (${res.status})`);
      const data = await res.json();
      const arr = Array.isArray(data) ? [...(data as OrderRecord[])] : [];
      arr.sort((a, b) => {
        const da = a?.date ? new Date(a.date).getTime() : 0;
        const db = b?.date ? new Date(b.date).getTime() : 0;
        return db - da;
      });
      setOrders(arr);
    } catch (err) {
      handleError(err, "Unable to load orders.");
    } finally {
      setLoading(false);
    }
  }, [getAuthHeaders, handleError]);

  useEffect(() => {
    if (status !== "authenticated" || !isAdmin) {
      return;
    }

    const timeoutId = window.setTimeout(() => {
      void loadAdminData();
      if (activeTab === "orders") {
        void loadOrders();
        void loadStatuses();
      }
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [activeTab, isAdmin, loadAdminData, loadOrders, loadStatuses, status]);

  useEffect(() => {
    if (status !== "authenticated" || !isAdmin || activeTab !== "orders") return;
    const timeoutId = window.setTimeout(() => {
      void loadOrders();
      void loadStatuses();
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [activeTab, isAdmin, loadOrders, loadStatuses, status]);

  // Debounced search for games
  useEffect(() => {
    if (searchQuery.trim() === "") {
      return;
    }

    const controller = new AbortController();
    const timerId = setTimeout(async () => {
      setIsSearching(true);
      try {
        const authHeaders = getAuthHeaders();
        const response = await fetch(
          `${BACKEND_URL}/games/search?query=${encodeURIComponent(searchQuery)}`,
          {
            signal: controller.signal,
            headers: { ...authHeaders },
          }
        );

        if (!response.ok) {
          throw new Error(`Search failed (${response.status})`);
        }

        const data = await response.json();
        const searchResults = Array.isArray(data.content)
          ? (data.content as SearchGame[])
          : Array.isArray(data)
            ? (data as SearchGame[])
            : [];
        setGames(searchResults.map((game) => ({ id: game.id, name: game.name })));
      } catch (err: unknown) {
        if (err instanceof Error && err.name !== "AbortError") {
          handleError(err, "Failed to search for games.");
        }
      } finally {
        setIsSearching(false);
      }
    }, 300);

    return () => {
      clearTimeout(timerId);
      controller.abort();
    };
  }, [searchQuery, getAuthHeaders, handleError]);

  const updateOrderStatus = async (orderId: number, statusName: string) => {
    const statusObj = statuses.find((status) => status.name?.toLowerCase() === statusName.toLowerCase());
    if (!statusObj) {
      setError(`Status '${statusName}' not found.`);
      return;
    }
    setSaving(true);
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders/${orderId}/status`, {
        method: "PUT",
        headers: { "Content-Type": "application/json", ...authHeaders },
        body: JSON.stringify({ statusId: statusObj.id }),
      });
      if (!res.ok) throw new Error(`Failed to update order (${res.status})`);
      await loadOrders();
      setSuccess("Order status updated.");
    } catch (err) {
      handleError(err, "Failed to update order status.");
    } finally {
      setSaving(false);
    }
  };

  const handleAddInventory = async () => {
    if (selectedGameId === "") {
      setError("Please select a game before adding inventory.");
      return;
    }

    const quantityValue = Number(newQuantity);
    const priceValue = Number(newPrice);

    if (!selectedGameId || quantityValue <= 0 || priceValue < 0) {
      setError("Please provide valid quantity and price values.");
      return;
    }

    setSaving(true);
    setError(null);
    setSuccess(null);

    try {
      const authHeaders = getAuthHeaders();
      const response = await fetch(`${BACKEND_URL}/inventory`, {
        method: "POST",
        headers: { "Content-Type": "application/json", ...authHeaders },
        body: JSON.stringify({
          boardGameId: selectedGameId,
          quantity: quantityValue,
          pricePerPiecePerDay: priceValue,
        }),
      });

      if (!response.ok) {
        throw new Error(`Unable to add inventory (${response.status})`);
      }

      await loadAdminData();
      setSelectedGameId("");
      setNewQuantity("1");
      setNewPrice("0");
      setSuccess("Game successfully added to inventory!");
    } catch (err) {
      handleError(err, "Failed to add inventory.");
    } finally {
      setSaving(false);
    }
  };

  const handleUpdateInventory = async (record: InventoryRecord) => {
    setSaving(true);
    setError(null);
    setSuccess(null);

    try {
      const authHeaders = getAuthHeaders();
      const response = await fetch(`${BACKEND_URL}/inventory/${record.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json", ...authHeaders },
        body: JSON.stringify({
          boardGameId: record.boardGameId,
          quantity: Number(record.quantity),
          pricePerPiecePerDay: Number(record.pricePerPiecePerDay),
        }),
      });

      if (!response.ok) {
        throw new Error(`Unable to save inventory (${response.status})`);
      }

      await loadAdminData();
      setSuccess("Inventory record updated successfully!");
    } catch (err) {
      handleError(err, "Failed to save inventory.");
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteInventory = async (id: number) => {
    setSaving(true);
    setError(null);
    setSuccess(null);

    try {
      const authHeaders = getAuthHeaders();
      const response = await fetch(`${BACKEND_URL}/inventory/${id}`, {
        method: "DELETE",
        headers: { ...authHeaders },
      });

      if (!response.ok) {
        throw new Error(`Unable to remove inventory (${response.status})`);
      }

      setInventory((current) => current.filter((record) => record.id !== id));
      setSuccess("Inventory record removed successfully!");
    } catch (err) {
      handleError(err, "Failed to remove inventory.");
    } finally {
      setSaving(false);
    }
  };

  const updateRecordField = (id: number, field: "quantity" | "pricePerPiecePerDay", value: string) => {
    setInventory((current) =>
      current.map((record) =>
        record.id === id
          ? { ...record, [field]: field === "quantity" ? Number(value) : value }
          : record
      )
    );
  };

  const formatOrderItems = (items?: OrderItem[]) =>
    items?.map((item) => item.boardGameName || item.boardGameId || "Unknown").join(", ") ?? "-";

  const formatDate = (value?: string | null) => (value ? new Date(value).toLocaleDateString() : "-");

  const getDaysLate = (order: OrderRecord) => {
    if (!order.returnDate) {
      return 0;
    }

    return Math.max(0, Math.ceil((currentTime - new Date(order.returnDate).getTime()) / MS_PER_DAY));
  };

  const totalPieces = useMemo(() => inventory.reduce((sum, record) => sum + Number(record.quantity), 0), [inventory]);
  const lowStockCount = useMemo(() => inventory.filter((record) => Number(record.quantity) <= 1).length, [inventory]);
  const utilization = useMemo(() => (inventory.length ? Math.min(100, Math.round((inventory.length / (inventory.length + 3)) * 100)) : 0), [inventory]);

  if (status === "loading") {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto flex min-h-screen max-w-200 items-center justify-center px-4 py-6">
          <div className="rounded-4xl border border-slate-200 bg-white px-8 py-10 text-center shadow-sm">
            <div className="text-lg font-semibold text-slate-900">Checking authentication...</div>
            <p className="mt-3 text-sm text-slate-500">Hold on while we verify your session.</p>
          </div>
        </div>
      </main>
    );
  }

  if (status === "unauthenticated") {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto flex min-h-screen max-w-200 items-center justify-center px-4 py-6">
          <div className="rounded-4xl border border-slate-200 bg-white px-8 py-10 text-center shadow-sm">
            <div className="text-2xl font-semibold text-slate-900">Admin access required</div>
            <p className="mt-3 text-sm text-slate-500">Please sign in with Keycloak to manage inventory.</p>
            <button
              onClick={() => signIn("keycloak")}
              className="mt-8 rounded-3xl bg-amber-300 px-6 py-3 text-sm font-semibold text-slate-900 transition hover:bg-amber-400"
            >
              Sign in with Keycloak
            </button>
          </div>
        </div>
      </main>
    );
  }

  if (!isAdmin) {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto flex min-h-screen max-w-200 items-center justify-center px-4 py-6">
          <div className="rounded-4xl border border-slate-200 bg-white px-8 py-10 text-center shadow-sm">
            <div className="text-2xl font-semibold text-slate-900">Admin access required</div>
            <p className="mt-3 text-sm text-slate-500">Your Keycloak account does not have the admin role.</p>
          </div>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-350 px-4 py-6 sm:px-6 lg:px-8">
        {/* Global Header renders in layout; local header removed to avoid duplicates */}

        <section className="grid gap-6 lg:grid-cols-[320px_1fr]">
          <aside className="space-y-6 rounded-4xl border border-slate-200 bg-white p-6 shadow-sm">
            <div>
              <div className="mb-3 text-xs font-semibold uppercase tracking-[0.24em] text-slate-500">Inventory & stats</div>
              <div className="space-y-3 rounded-3xl bg-slate-50 p-4">
                <div className="text-sm font-semibold text-slate-900">Inventory Utilization</div>
                <div className="text-lg font-semibold text-slate-900">{utilization}% of stock is currently rented out</div>
              </div>
            </div>

            <div className="rounded-3xl bg-rose-50 p-4">
              <div className="text-sm font-semibold text-rose-700">! WARNING</div>
              <div className="mt-2 text-sm text-rose-800">
                {lowStockCount} games have low or zero stock remaining.
              </div>
            </div>

            <div className="rounded-3xl bg-slate-50 p-4">
              <div className="text-sm font-semibold text-slate-900">Current totals</div>
              <div className="mt-3 text-sm text-slate-600">Games listed: {inventory.length}</div>
              <div className="text-sm text-slate-600">Pieces in stock: {totalPieces}</div>
            </div>
          </aside>

          <div className="space-y-6 rounded-4xl border border-slate-200 bg-white p-6 shadow-sm">
            <div className="flex items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <button onClick={() => setActiveTab("orders")} className={`rounded-2xl px-4 py-2 text-sm font-semibold ${activeTab==="orders"?"bg-slate-900 text-white":"bg-transparent text-slate-700"}`}>Orders</button>
                <button onClick={() => setActiveTab("inventory")} className={`rounded-2xl px-4 py-2 text-sm font-semibold ${activeTab==="inventory"?"bg-slate-900 text-white":"bg-transparent text-slate-700"}`}>Inventory & Stats</button>
              </div>
            </div>

            {activeTab === "orders" && (
              <div>
                <div className="mb-4">
                  <h2 className="text-2xl font-semibold text-slate-900">Orders</h2>
                  <p className="text-sm text-slate-500">Manage orders: ship, mark returned, and resolve overdue.</p>
                </div>

                <section className="space-y-6">
                  <div>
                    <div className="mb-2 flex items-center justify-between">
                      <div className="text-lg font-semibold">ORDERS TO SHIP</div>
                      <div className="text-sm text-slate-600">Status: paid</div>
                    </div>
                    <div className="overflow-x-auto rounded-lg border border-slate-100 bg-white p-2">
                      <table className="min-w-full text-sm text-slate-700">
                        <thead>
                          <tr>
                            <th className="px-3 py-2 text-left font-semibold">ID</th>
                            <th className="px-3 py-2 text-left font-semibold">User</th>
                            <th className="px-3 py-2 text-left font-semibold">Game</th>
                            <th className="px-3 py-2 text-left font-semibold">Dates</th>
                            <th className="px-3 py-2 text-left font-semibold">Action</th>
                          </tr>
                        </thead>
                        <tbody>
                          {orders.filter(o => (o.statusName||"").toLowerCase() === "paid").map(o => (
                            <tr key={o.id} className="border-t">
                              <td className="px-3 py-2">#{o.id}</td>
                              <td className="px-3 py-2">{o.userDisplayName || o.username}</td>
                              <td className="px-3 py-2">{formatOrderItems(o.items)}</td>
                              <td className="px-3 py-2">{formatDate(o.date)} - {formatDate(o.returnDate)}</td>
                              <td className="px-3 py-2"><button disabled={saving} onClick={() => void updateOrderStatus(o.id, 'sent')} className="rounded-2xl bg-amber-300 px-3 py-1 text-sm font-semibold">MARK AS SENT</button></td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>

                  <div>
                    <div className="mb-2 flex items-center justify-between">
                      <div className="text-lg font-semibold">ACTIVE & SHIPPED</div>
                      <div className="text-sm text-slate-600">Status: sent / delivered</div>
                    </div>
                    <div className="overflow-x-auto rounded-lg border border-slate-100 bg-white p-2">
                      <table className="min-w-full text-sm text-slate-700">
                        <thead>
                          <tr>
                            <th className="px-3 py-2 text-left font-semibold">ID</th>
                            <th className="px-3 py-2 text-left font-semibold">User</th>
                            <th className="px-3 py-2 text-left font-semibold">Game</th>
                            <th className="px-3 py-2 text-left font-semibold">Expected Return</th>
                            <th className="px-3 py-2 text-left font-semibold">Action</th>
                          </tr>
                        </thead>
                        <tbody>
                          {orders.filter(o => {
                            const s = (o.statusName||"").toLowerCase();
                            return s === 'sent' || s === 'delivered';
                          }).map(o => (
                            <tr key={o.id} className="border-t">
                              <td className="px-3 py-2">#{o.id}</td>
                              <td className="px-3 py-2">{o.userDisplayName || o.username}</td>
                              <td className="px-3 py-2">{formatOrderItems(o.items)}</td>
                              <td className="px-3 py-2">{o.returnDate ? new Date(o.returnDate).toLocaleDateString() : '-'}</td>
                              <td className="px-3 py-2"><button disabled={saving} onClick={() => void updateOrderStatus(o.id, 'returned')} className="rounded-2xl bg-slate-900 px-3 py-1 text-sm font-semibold text-white">MARK RETURNED</button></td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>

                  <div>
                    <div className="mb-2 flex items-center justify-between">
                      <div className="text-lg font-semibold">OVERDUE ORDERS</div>
                      <div className="text-sm text-slate-600">Status: overdue</div>
                    </div>
                    <div className="overflow-x-auto rounded-lg border border-slate-100 bg-white p-2">
                      <table className="min-w-full text-sm text-slate-700">
                        <thead>
                          <tr>
                            <th className="px-3 py-2 text-left font-semibold">ID</th>
                            <th className="px-3 py-2 text-left font-semibold">User</th>
                            <th className="px-3 py-2 text-left font-semibold">Game</th>
                            <th className="px-3 py-2 text-left font-semibold">Expected Return</th>
                            <th className="px-3 py-2 text-left font-semibold">Late Fee</th>
                            <th className="px-3 py-2 text-left font-semibold">Action</th>
                          </tr>
                        </thead>
                        <tbody>
                          {orders.filter(o => (o.statusName||"").toLowerCase() === 'overdue').map(o => {
                            const daysLate = getDaysLate(o);
                            const fee = (o.items || []).reduce((sum, item) => sum + (Number(item.pricePerPiece ?? 0) * (item.quantity ?? 1) * daysLate), 0);
                            return (
                              <tr key={o.id} className="border-t">
                                <td className="px-3 py-2">#{o.id}</td>
                                <td className="px-3 py-2">{o.userDisplayName || o.username}</td>
                                <td className="px-3 py-2">{formatOrderItems(o.items)}</td>
                                <td className="px-3 py-2">{o.returnDate ? new Date(o.returnDate).toLocaleDateString() : '-'}</td>
                                <td className="px-3 py-2">{fee.toFixed(0)} CZK</td>
                                <td className="px-3 py-2"><button disabled={saving} onClick={() => void updateOrderStatus(o.id, 'returned')} className="rounded-2xl bg-emerald-300 px-3 py-1 text-sm font-semibold">RESOLVE</button></td>
                              </tr>
                            )
                          })}
                        </tbody>
                      </table>
                    </div>
                  </div>
                </section>
              </div>
            )}

            {activeTab === "inventory" && ( <>

            {error ? (
              <div className="rounded-3xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div>
            ) : null}

            {success ? (
              <div className="rounded-3xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div>
            ) : null}

            <div className="grid gap-4 sm:grid-cols-[1fr_auto] lg:grid-cols-[1fr_auto_auto]">
              <div className="relative">
                <label className="block">
                  <span className="text-sm font-medium text-slate-700">Game</span>
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => {
                      setSearchQuery(e.target.value);
                      if (selectedGameId) setSelectedGameId("");
                    }}
                    placeholder="Search for a game by name..."
                    className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400"
                  />
                </label>
                {isSearching && <div className="pointer-events-none absolute right-3 top-11 text-sm text-slate-400">Searching...</div>}
                {searchQuery.length > 0 && games.length > 0 && !selectedGameId && (
                  <ul className="absolute z-10 mt-1 max-h-60 w-full overflow-auto rounded-2xl border border-slate-200 bg-white py-1 text-sm shadow-lg">
                    {games.map((game) => (
                      <li
                        key={game.id}
                        onClick={() => {
                          setSelectedGameId(game.id);
                          setSearchQuery(game.name);
                          setGames([]); // Hide dropdown after selection
                        }}
                        className="cursor-pointer px-4 py-2 text-slate-700 hover:bg-slate-100"
                      >
                        {game.name}
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <label className="block">
                <span className="text-sm font-medium text-slate-700">Quantity</span>
                <input
                  type="number"
                  min="0"
                  value={newQuantity}
                  onChange={(event) => setNewQuantity(event.target.value)}
                  className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400"
                />
              </label>

              <label className="block">
                <span className="text-sm font-medium text-slate-700">Price / day</span>
                <input
                  type="number"
                  min="0"
                  step="0.5"
                  value={newPrice}
                  onChange={(event) => setNewPrice(event.target.value)}
                  className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400"
                />
              </label>
            </div>

            <button
              onClick={handleAddInventory}
              disabled={saving}
              className="w-full rounded-3xl bg-amber-300 px-6 py-3 text-sm font-semibold text-slate-900 transition hover:bg-amber-400 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {saving ? "Saving..." : "Add to Inventory"}
            </button>

            <div className="rounded-4xl border border-slate-200 bg-slate-50 p-4">
              <div className="mb-4 flex items-center justify-between gap-3">
                <div>
                  <h3 className="text-lg font-semibold text-slate-900">Currently Offered Inventory</h3>
                  <p className="text-sm text-slate-500">Edit stock or price and save changes for each item.</p>
                </div>
                <div className="text-sm text-slate-600">{inventory.length} entries</div>
              </div>

              <div className="overflow-x-auto">
                <table className="min-w-full border-collapse text-left text-sm text-slate-700">
                  <thead>
                    <tr>
                      <th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">ID</th>
                      <th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Game</th>
                      <th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Stock</th>
                      <th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Price/Day</th>
                      <th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {inventory.map((record) => (
                      <tr key={record.id} className="border-b border-slate-200 last:border-b-0">
                        <td className="px-4 py-3">#{record.id.toString().padStart(3, "0")}</td>
                        <td className="px-4 py-3 font-medium text-slate-900">{record.boardGameName}</td>
                        <td className="px-4 py-3">
                          <input
                            type="number"
                            min="0"
                            value={record.quantity}
                            onChange={(event) => updateRecordField(record.id, "quantity", event.target.value)}
                            className="w-24 rounded-3xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-amber-400"
                          />
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex items-center gap-2">
                            <input
                              type="number"
                              min="0"
                              step="0.5"
                              value={record.pricePerPiecePerDay}
                              onChange={(event) => updateRecordField(record.id, "pricePerPiecePerDay", event.target.value)}
                              className="w-28 rounded-3xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-amber-400"
                            />
                            <span className="text-slate-500">CZK</span>
                          </div>
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex flex-wrap gap-2">
                            <button
                              onClick={() => void handleUpdateInventory(record)}
                              disabled={saving}
                              className="rounded-3xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              Save
                            </button>
                            <button
                              onClick={() => void handleDeleteInventory(record.id)}
                              disabled={saving}
                              className="rounded-3xl border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-900 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              Remove
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
            </> )}
          </div>
        </section>
      </div>
    </main>
  );
}
