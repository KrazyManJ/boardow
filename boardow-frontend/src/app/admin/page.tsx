"use client";

import { useCallback, useEffect, useMemo, useState, useRef } from "react";
import { signIn, useSession } from "next-auth/react";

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

export default function AdminPage() {
  const { data: session, status } = useSession();
  const [games, setGames] = useState<BoardGameOption[]>([]);
  const [inventory, setInventory] = useState<InventoryRecord[]>([]);
  const [activeTab, setActiveTab] = useState<"orders" | "inventory">("orders");
  const [orders, setOrders] = useState<any[]>([]);
  const [statuses, setStatuses] = useState<any[]>([]);
  const [orderIdQuery, setOrderIdQuery] = useState<string>("");
  const [selectedStatuses, setSelectedStatuses] = useState<string[]>([]);
  const [selectedStatus, setSelectedStatus] = useState<string>("");
  const [sort, setSort] = useState<string>("date,desc");
  const [page, setPage] = useState<number>(0);
  const [pageSize, setPageSize] = useState<number>(25);
  const [totalPages, setTotalPages] = useState<number>(1);
  const skipAutoApplyRef = useRef(true);
  const [searchQuery, setSearchQuery] = useState("");
  const [isSearching, setIsSearching] = useState(false);
  const [selectedGameId, setSelectedGameId] = useState<number | "">("");
  const [newQuantity, setNewQuantity] = useState("1");
  const [newPrice, setNewPrice] = useState("0");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (status !== "authenticated") {
      return;
    }

    void loadAdminData();
    if (activeTab === "orders") {
      void loadOrders();
      void loadStatuses();
    }
  }, [status, session?.accessToken]);

  useEffect(() => {
    if (status !== "authenticated") return;
    if (activeTab === "orders") {
      void loadOrders({ orderId: orderIdQuery, statuses: selectedStatus ? [selectedStatus] : [], page, size: pageSize, sort });
      void loadStatuses();
    }
  }, [activeTab]);

  const getAuthHeaders = useCallback((): Record<string, string> => {
    const maybeAccess = (session as any)?.accessToken as string | undefined;
    const maybeId = (session as any)?.idToken as string | undefined;
    const token = maybeAccess ?? maybeId;
    return token ? { Authorization: `Bearer ${token}` } : {};
  }, [session]);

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

  // Debounced search for games
  useEffect(() => {
    if (searchQuery.trim() === "") {
      setGames([]);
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
        const searchResults = data.content ?? (Array.isArray(data) ? data : []);
        setGames(searchResults.map((game: any) => ({ id: game.id, name: game.name })));
      } catch (err: any) {
        if (err?.name !== "AbortError") {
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

  const loadAdminData = async () => {
    setLoading(true);
    setError(null);
    setSuccess(null);

    try {
      const authHeaders = getAuthHeaders();
      const inventoryResponse = await fetch(`${BACKEND_URL}/inventory`, {
        headers: { ...authHeaders },
        credentials: "include",
      });

      if (!inventoryResponse.ok) {
        setInventory([]);
        throw new Error(`Failed to load inventory (${inventoryResponse.status})`);
      }

      const inventoryData = await inventoryResponse.json();
      const items = Array.isArray(inventoryData)
        ? inventoryData
        : Array.isArray(inventoryData?.content)
        ? inventoryData.content
        : [];

      setInventory(
        items.map((record: any) => ({
          id: record.id,
          quantity: record.quantity,
          pricePerPiecePerDay: String(record.pricePerPiecePerDay ?? "0"),
          boardGameId: record.boardGameId,
          boardGameName: record.boardGameName ?? "Unknown",
        }))
      );
    } catch (err) {
      handleError(err, "Unable to load admin data.");
    } finally {
      setLoading(false);
    }
  };

  const loadStatuses = async () => {
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders/statuses`, { headers: { ...authHeaders }, credentials: "include" });
      if (!res.ok) throw new Error(`Failed to load statuses (${res.status})`);
      const data = await res.json();
      setStatuses(Array.isArray(data) ? data : []);
    } catch (err) {
      // ignore here; will be handled by main error area if needed
    }
  };

  const loadOrders = async (opts?: { orderId?: string; statuses?: string[]; page?: number; size?: number }) => {
    setLoading(true);
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const params = new URLSearchParams();
      if (opts?.orderId) params.append("orderId", opts.orderId);
      if (opts?.statuses && opts.statuses.length) params.append("status", opts.statuses.join(","));
      params.append("page", String(opts?.page ?? page));
      params.append("size", String(opts?.size ?? pageSize));
      params.append("sort", String((opts as any)?.sort ?? sort));

      const res = await fetch(`${BACKEND_URL}/orders?${params.toString()}`, { headers: { ...authHeaders }, credentials: "include" });
      if (!res.ok) throw new Error(`Failed to load orders (${res.status})`);
      const data = await res.json();

      let items: any[] = [];
      if (Array.isArray(data)) {
        items = data;
        setTotalPages(1);
        setPage(0);
      } else if (Array.isArray(data.content)) {
        items = data.content;
        setTotalPages(typeof data.totalPages === 'number' ? data.totalPages : 1);
        setPage(typeof data.number === 'number' ? data.number : 0);
      } else {
        items = [];
        setTotalPages(1);
        setPage(0);
      }

      items.sort((a: any, b: any) => {
        const da = a?.date ? new Date(a.date).getTime() : 0;
        const db = b?.date ? new Date(b.date).getTime() : 0;
        return db - da;
      });
      setOrders(items);
    } catch (err) {
      handleError(err, "Unable to load orders.");
    } finally {
      setLoading(false);
    }
  };

  // Debounced incremental search for order ID: when user types numbers, automatically search
  useEffect(() => {
    if (orderIdQuery.trim() === "") return;
    const prefix = orderIdQuery.trim();
    if (!/^[0-9]+$/.test(prefix)) return; // non-numeric -> don't auto search

    const controller = new AbortController();
    const timer = setTimeout(() => {
      void loadOrders({ orderId: prefix, statuses: selectedStatus ? [selectedStatus] : [], page: 0, size: pageSize, sort });
    }, 300);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [orderIdQuery, selectedStatus, pageSize, sort]);

  // Auto-apply status and sort changes (debounced), skip initial mount
  useEffect(() => {
    if (skipAutoApplyRef.current) {
      skipAutoApplyRef.current = false;
      return;
    }
    const timer = setTimeout(() => {
      setPage(0);
      void loadOrders({ orderId: orderIdQuery || undefined, statuses: selectedStatus ? [selectedStatus] : [], page: 0, size: pageSize, sort });
    }, 200);
    return () => clearTimeout(timer);
  }, [selectedStatus, sort]);


  const updateOrderStatus = async (orderId: number, statusName: string) => {
    const statusObj = statuses.find((s: any) => s.name?.toLowerCase() === statusName.toLowerCase());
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
        credentials: "include",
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

  const [orderDetails, setOrderDetails] = useState<any | null>(null);
  const loadOrderById = async (id: number) => {
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders/${id}`, { headers: { ...authHeaders }, credentials: "include" });
      if (!res.ok) throw new Error(`Failed to load order (${res.status})`);
      const data = await res.json();
      setOrderDetails(data);
    } catch (err) {
      handleError(err, "Failed to load order details.");
    }
  };

  const loadOverdueFromBackend = async () => {
    setLoading(true);
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const res = await fetch(`${BACKEND_URL}/orders/overdue`, { headers: { ...authHeaders }, credentials: "include" });
      if (!res.ok) throw new Error(`Failed to load overdue orders (${res.status})`);
      const data = await res.json();
      const arr = Array.isArray(data) ? data : [];
      arr.sort((a: any, b: any) => {
        const da = a?.date ? new Date(a.date).getTime() : 0;
        const db = b?.date ? new Date(b.date).getTime() : 0;
        return db - da;
      });
      setOrders(arr);
    } catch (err) {
      handleError(err, "Unable to load overdue orders.");
    } finally {
      setLoading(false);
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
        credentials: "include",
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
        credentials: "include",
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
        credentials: "include",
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

  const totalPieces = useMemo(() => inventory.reduce((sum, record) => sum + Number(record.quantity), 0), [inventory]);
  const lowStockCount = useMemo(() => inventory.filter((record) => Number(record.quantity) <= 1).length, [inventory]);
  const utilization = useMemo(() => (inventory.length ? Math.min(100, Math.round((inventory.length / (inventory.length + 3)) * 100)) : 0), [inventory]);

  if (status === "loading") {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto flex min-h-screen max-w-[800px] items-center justify-center px-4 py-6">
          <div className="rounded-[32px] border border-slate-200 bg-white px-8 py-10 shadow-sm text-center">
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
        <div className="mx-auto flex min-h-screen max-w-[800px] items-center justify-center px-4 py-6">
          <div className="rounded-[32px] border border-slate-200 bg-white px-8 py-10 shadow-sm text-center">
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

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-[1400px] px-4 py-6 sm:px-6 lg:px-8">
        {/* Global Header renders in layout; local header removed to avoid duplicates */}

        <section className="grid gap-6 lg:grid-cols-[320px_1fr]">
          <aside className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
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

          <div className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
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
                {error ? (
                  <div className="rounded-3xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div>
                ) : null}

                {success ? (
                  <div className="rounded-3xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div>
                ) : null}

                <div className="mb-4 flex items-center justify-end">
                  {/* Refresh button removed per request */}
                </div>

                <section className="space-y-6">
                  <div className="flex flex-wrap items-end gap-3">
                    <label className="block">
                      <div className="text-sm font-medium text-slate-700">Order ID</div>
                      <input type="text" value={orderIdQuery} onChange={(e)=>setOrderIdQuery(e.target.value)} placeholder="Search by order id" className="mt-2 rounded-2xl border border-slate-300 px-3 py-2 text-sm outline-none" />
                    </label>

                    <label className="block">
                      <div className="text-sm font-medium text-slate-700">Status</div>
                      <select value={selectedStatus} onChange={(e) => { setSelectedStatus(e.target.value); setSelectedStatuses(e.target.value ? [e.target.value] : []); }} className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none">
                        <option value="">All</option>
                        {statuses.map((s:any)=>(<option key={s.id} value={s.name}>{s.name}</option>))}
                      </select>
                    </label>

                    <label className="block">
                      <div className="text-sm font-medium text-slate-700">Sort</div>
                      <select value={sort} onChange={(e) => setSort(e.target.value)} className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none">
                        <option value="date,desc">Date (newest)</option>
                        <option value="date,asc">Date (oldest)</option>
                        <option value="id,asc">ID (asc)</option>
                        <option value="id,desc">ID (desc)</option>
                      </select>
                    </label>

                    <div>
                      <button onClick={() => { setOrderIdQuery(""); setSelectedStatuses([]); setSelectedStatus(""); setPage(0); void loadOrders({ page: 0, size: pageSize, sort }); }} className="ml-2 rounded-2xl border px-3 py-2 text-sm">Clear</button>
                    </div>
                  </div>

                  <div className="overflow-x-auto rounded-lg border border-slate-100 bg-white p-2">
                    <table className="min-w-full text-sm text-slate-700">
                      <thead>
                        <tr>
                          <th className="px-3 py-2 text-left font-semibold">ID</th>
                          <th className="px-3 py-2 text-left font-semibold">User</th>
                          <th className="px-3 py-2 text-left font-semibold">Game</th>
                          <th className="px-3 py-2 text-left font-semibold">Dates</th>
                          <th className="px-3 py-2 text-left font-semibold">Status</th>
                          <th className="px-3 py-2 text-left font-semibold">Action</th>
                          <th className="px-3 py-2 text-left font-semibold">Details</th>
                        </tr>
                      </thead>
                      <tbody>
                        {orders.map(o => (
                          <tr key={o.id} className="border-t">
                            <td className="px-3 py-2">#{o.id}</td>
                            <td className="px-3 py-2">{o.userDisplayName || o.username}</td>
                            <td className="px-3 py-2">{o.items?.map((it:any)=>it.boardGameName||it.boardGameId).join(', ')}</td>
                            <td className="px-3 py-2">{o.date ? new Date(o.date).toLocaleDateString() : '-'} - {o.returnDate ? new Date(o.returnDate).toLocaleDateString() : '-'}</td>
                            <td className="px-3 py-2">{o.statusName || '-'}</td>
                            <td className="px-3 py-2">
                              {((o.statusName||"").toLowerCase() === 'paid') && (<button disabled={saving} onClick={() => void updateOrderStatus(o.id, 'sent')} className="rounded-2xl bg-amber-300 px-3 py-1 text-sm font-semibold">MARK AS SENT</button>)}
                              {((o.statusName||"").toLowerCase() === 'sent') && (<button disabled={saving} onClick={() => void updateOrderStatus(o.id, 'returned')} className="rounded-2xl bg-slate-900 px-3 py-1 text-sm font-semibold text-white">MARK RETURNED</button>)}
                            </td>
                            <td className="px-3 py-2"><button onClick={() => void loadOrderById(o.id)} className="text-sm text-slate-600">Details</button></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>

                  <div className="flex items-center justify-between">
                    <div className="text-sm text-slate-600">Page {page+1} of {totalPages}</div>
                    <div className="flex items-center gap-2">
                      <button disabled={page <= 0} onClick={() => { const np = Math.max(0, page-1); setPage(np); void loadOrders({ orderId: orderIdQuery, statuses: selectedStatus ? [selectedStatus] : [], page: np, size: pageSize, sort }); }} className="rounded-2xl border px-3 py-1 text-sm">Prev</button>
                      <button disabled={page+1 >= totalPages} onClick={() => { const np = Math.min(totalPages-1, page+1); setPage(np); void loadOrders({ orderId: orderIdQuery, statuses: selectedStatus ? [selectedStatus] : [], page: np, size: pageSize, sort }); }} className="rounded-2xl border px-3 py-1 text-sm">Next</button>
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

            <div className="rounded-[32px] border border-slate-200 bg-slate-50 p-4">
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
            {orderDetails && (
              <div className="fixed inset-0 z-50 flex items-center justify-center">
                <div className="absolute inset-0 bg-black opacity-40" onClick={() => setOrderDetails(null)} />
                <div className="relative z-10 max-h-[80vh] w-[900px] overflow-auto rounded-2xl bg-white p-6 shadow-lg">
                  <div className="flex items-center justify-between">
                    <h3 className="text-lg font-semibold">Order #{orderDetails.id}</h3>
                    <button onClick={() => setOrderDetails(null)} className="text-sm text-slate-500">Close</button>
                  </div>
                  <pre className="mt-4 max-h-[70vh] overflow-auto text-sm text-slate-800">{JSON.stringify(orderDetails, null, 2)}</pre>
                </div>
              </div>
            )}
          </div>
        </section>
      </div>
    </main>
  );
}
