"use client";

import Link from "next/link";
import { signIn, useSession } from "next-auth/react";
import { useCallback, useEffect, useMemo, useState } from "react";
import { useAdminState } from "@/hooks/useAdminState";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "http://localhost:8080";

type BoardGameOption = { id: number; name: string };
type InventoryRecord = { id: number; quantity: number; pricePerPiecePerDay: string; boardGameId: number; boardGameName: string };
type GameSearchResult = { id: number; name: string };
type InventoryApiRecord = { id: number; quantity: number; pricePerPiecePerDay?: number | string | null; boardGameId: number; boardGameName?: string | null };
type OrderItem = { boardGameName?: string | null; boardGameId?: number | string | null; pricePerPiece?: number | string | null; quantity?: number | null };
type OrderRecord = { id: number; statusName?: string | null; userDisplayName?: string | null; username?: string | null; date?: string | null; returnDate?: string | null; items?: OrderItem[] };
type OrderStatus = { id: number; name?: string | null };
type WarehouseStats = { totalGamesCount: number; totalInventoryCapacity: number; currentlyRentedCount: number; rentedPercentage: string; outOfStockCount: number };
type PeriodicReport = { unrentedGames: { id: number; name: string; rentalCount: number }[]; popularCategories: { name: string; count: number }[]; periodBestsellers: { id: number; name: string; rentalCount: number }[]; totalRevenue: string };
type ReportGame = { id?: number | string; name?: string; rentalCount?: number | string };
type ReportCategory = { name?: string; count?: number | string };

const MS_PER_DAY = 1000 * 60 * 60 * 24;

export default function AdminPage() {
  const { data: session, status } = useSession();
  const isAdmin = useAdminState();

  const [games, setGames] = useState<BoardGameOption[]>([]);
  const [inventory, setInventory] = useState<InventoryRecord[]>([]);
  const [activeTab, setActiveTab] = useState<"orders" | "inventory" | "stats">("orders");
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [statuses, setStatuses] = useState<OrderStatus[]>([]);
  const [orderIdQuery, setOrderIdQuery] = useState<string>("");
  const [selectedStatus, setSelectedStatus] = useState<string>("");
  const [page, setPage] = useState<number>(0);
  const [pageSize, setPageSize] = useState<number>(25);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [searchQuery, setSearchQuery] = useState("");
  const [isSearching, setIsSearching] = useState(false);
  const [selectedGameId, setSelectedGameId] = useState<number | "">("");
  const [newQuantity, setNewQuantity] = useState("1");
  const [newPrice, setNewPrice] = useState("0");
  const [, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [warehouseStats, setWarehouseStats] = useState<WarehouseStats | null>(null);
  const [periodicReport, setPeriodicReport] = useState<PeriodicReport | null>(null);
  const [statsLoading, setStatsLoading] = useState(false);
  const [currentTime] = useState(() => Date.now());
  const [orderDetails, setOrderDetails] = useState<unknown | null>(null);

  const getAuthHeaders = useCallback((): Record<string, string> => {
    const maybeAccess = (session as { accessToken?: string } | null | undefined)?.accessToken;
    const maybeId = (session as { idToken?: string } | null | undefined)?.idToken;
    const token = maybeAccess ?? maybeId;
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
        setError("Network error: Failed to connect to the backend. This is usually caused by the server being offline or blocking the request due to CORS (Ensure the backend explicitly allows Authorization headers and OPTIONS requests).");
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
      const response = await fetch(`${BACKEND_URL}/inventory`, { headers: { ...authHeaders }, credentials: "include" });
      if (!response.ok) {
        setInventory([]);
        throw new Error(`Failed to load inventory (${response.status})`);
      }

      const payload = await response.json();
      const items = Array.isArray(payload)
        ? (payload as InventoryApiRecord[])
        : Array.isArray((payload as { content?: unknown }).content)
          ? ((payload as { content: InventoryApiRecord[] }).content as InventoryApiRecord[])
          : [];

      setInventory(items.map((record) => ({
        id: record.id,
        quantity: record.quantity,
        pricePerPiecePerDay: String(record.pricePerPiecePerDay ?? "0"),
        boardGameId: record.boardGameId,
        boardGameName: record.boardGameName ?? "Unknown",
      })));
    } catch (err) {
      handleError(err, "Unable to load admin data.");
    } finally {
      setLoading(false);
    }
  }, [getAuthHeaders, handleError]);

  const formatDateTimeParam = (date: Date) => date.toISOString().split(".")[0];

  const [reportDays, setReportDays] = useState<number>(30);
  const [customFrom, setCustomFrom] = useState<string>(""); // yyyy-mm-dd
  const [customTo, setCustomTo] = useState<string>(""); // yyyy-mm-dd

  const selectedRangeLabel = useMemo(() => {
    if (reportDays !== 0) return `in the last ${reportDays} days`;
    if (customFrom && customTo) return `from ${customFrom} to ${customTo}`;
    return `custom range`;
  }, [reportDays, customFrom, customTo]);

  const buildPeriodicReportQuery = useCallback(() => {
    const now = new Date();

    if (reportDays !== 0) {
      const from = new Date(now.getTime() - reportDays * 24 * 60 * 60 * 1000);
      return `from=${encodeURIComponent(formatDateTimeParam(from))}&to=${encodeURIComponent(formatDateTimeParam(now))}`;
    }

    // custom
    const fromDate = customFrom ? new Date(`${customFrom}T00:00:00`) : null;
    const toDate = customTo ? new Date(`${customTo}T23:59:59`) : null;

    if (!fromDate || !toDate || isNaN(fromDate.getTime()) || isNaN(toDate.getTime())) {
      // fallback to last 30 days
      const fallbackFrom = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000);
      return `from=${encodeURIComponent(formatDateTimeParam(fallbackFrom))}&to=${encodeURIComponent(formatDateTimeParam(now))}`;
    }

    return `from=${encodeURIComponent(formatDateTimeParam(fromDate))}&to=${encodeURIComponent(formatDateTimeParam(toDate))}`;
  }, [customFrom, customTo, reportDays]);

  const loadStats = useCallback(async () => {
    setStatsLoading(true);
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const query = buildPeriodicReportQuery();
      const [warehouseRes, reportRes] = await Promise.all([
        fetch(`${BACKEND_URL}/stats/warehouse`, { headers: { ...authHeaders }, credentials: "include" }),
        fetch(`${BACKEND_URL}/stats/periodic-report?${query}`, { headers: { ...authHeaders }, credentials: "include" }),
      ]);


      if (!warehouseRes.ok) throw new Error(`Failed to load warehouse stats (${warehouseRes.status})`);
      if (!reportRes.ok) throw new Error(`Failed to load periodic report (${reportRes.status})`);

      const warehouseData = (await warehouseRes.json()) as Partial<WarehouseStats>;
      const reportData = (await reportRes.json()) as { totalRevenue?: string; unrentedGames?: ReportGame[]; periodBestsellers?: ReportGame[]; popularCategories?: ReportCategory[] };

      setWarehouseStats({
        totalGamesCount: Number(warehouseData.totalGamesCount ?? 0),
        totalInventoryCapacity: Number(warehouseData.totalInventoryCapacity ?? 0),
        currentlyRentedCount: Number(warehouseData.currentlyRentedCount ?? 0),
        rentedPercentage: String(warehouseData.rentedPercentage ?? "0%"),
        outOfStockCount: Number(warehouseData.outOfStockCount ?? 0),
      });
      setPeriodicReport({
        totalRevenue: String(reportData.totalRevenue ?? "0 CZK"),
        unrentedGames: Array.isArray(reportData.unrentedGames) ? reportData.unrentedGames.map((item) => ({ id: Number(item.id), name: item.name ?? "Unknown", rentalCount: Number(item.rentalCount ?? 0) })) : [],
        periodBestsellers: Array.isArray(reportData.periodBestsellers) ? reportData.periodBestsellers.map((item) => ({ id: Number(item.id), name: item.name ?? "Unknown", rentalCount: Number(item.rentalCount ?? 0) })) : [],
        popularCategories: Array.isArray(reportData.popularCategories) ? reportData.popularCategories.map((item) => ({ name: item.name ?? "Unknown", count: Number(item.count ?? 0) })) : [],
      });
    } catch (err) {
      handleError(err, "Unable to load statistics.");
    } finally {
      setStatsLoading(false);
    }
  }, [getAuthHeaders, handleError]);

  const loadStatuses = useCallback(async () => {
    try {
      const authHeaders = getAuthHeaders();
      const response = await fetch(`${BACKEND_URL}/orders/statuses`, { headers: { ...authHeaders }, credentials: "include" });
      if (!response.ok) throw new Error(`Failed to load statuses (${response.status})`);
      const data = await response.json();
      setStatuses(Array.isArray(data) ? (data as OrderStatus[]) : []);
    } catch {
      // ignore; main error area handles failures
    }
  }, [getAuthHeaders]);

  const loadOrders = useCallback(async (opts?: { orderId?: string; statuses?: string[]; page?: number; size?: number }) => {
    setLoading(true);
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const params = new URLSearchParams();
      if (opts?.orderId) params.append("orderId", opts.orderId);
      if (opts?.statuses && opts.statuses.length) params.append("status", opts.statuses.join(","));
      params.append("page", String(opts?.page ?? page));
      params.append("size", String(opts?.size ?? pageSize));

      const url = `${BACKEND_URL}/orders${params.toString() ? `?${params.toString()}` : ""}`;
      const response = await fetch(url, { headers: { ...authHeaders }, credentials: "include" });
      if (!response.ok) throw new Error(`Failed to load orders (${response.status})`);
      const payload = await response.json();

      // content may be array or paged { content: [...], totalPages }
      const arr = Array.isArray(payload)
        ? ([...payload] as OrderRecord[])
        : Array.isArray((payload as { content?: unknown }).content)
        ? ((payload as { content: OrderRecord[] }).content as OrderRecord[])
        : [];

      arr.sort((a, b) => (b?.date ? new Date(b.date).getTime() : 0) - (a?.date ? new Date(a.date).getTime() : 0));
      setOrders(arr);

      const totalPagesValue = typeof (payload as { totalPages?: unknown }).totalPages === "number"
        ? (payload as { totalPages: number }).totalPages
        : null;

      if (totalPagesValue !== null) {
        setTotalPages(totalPagesValue);
      } else if (Array.isArray(payload)) {
        setTotalPages(1);
      }
    } catch (err) {
      handleError(err, "Unable to load orders.");
    } finally {
      setLoading(false);
    }
  }, [getAuthHeaders, handleError, page, pageSize]);

  useEffect(() => {
    if (status !== "authenticated" || !isAdmin) return;
    const timeoutId = window.setTimeout(() => {
      void loadAdminData();
      void loadStats();
      if (activeTab === "orders") {
        void loadOrders({ orderId: orderIdQuery || undefined, statuses: selectedStatus ? [selectedStatus] : undefined, page, size: pageSize });
        void loadStatuses();
      }
    }, 0);
    return () => window.clearTimeout(timeoutId);
  }, [activeTab, isAdmin, loadAdminData, loadOrders, loadStatuses, loadStats, status]);

  // Debounced reload when filters change
  useEffect(() => {
    if (status !== "authenticated" || activeTab !== "orders") return;
    const id = window.setTimeout(() => {
      void loadOrders({ orderId: orderIdQuery.trim() || undefined, statuses: selectedStatus ? [selectedStatus] : undefined, page, size: pageSize });
    }, 300);
    return () => window.clearTimeout(id);
  }, [orderIdQuery, selectedStatus, page, pageSize, status, activeTab, loadOrders]);

  useEffect(() => {
    if (searchQuery.trim() === "") return;
    const controller = new AbortController();
    const timerId = window.setTimeout(async () => {
      setIsSearching(true);
      try {
        const authHeaders = getAuthHeaders();
        const response = await fetch(`${BACKEND_URL}/games/search?query=${encodeURIComponent(searchQuery)}`, { method: "POST", signal: controller.signal, headers: { ...authHeaders } });
        if (!response.ok) throw new Error(`Search failed (${response.status})`);
        const data = await response.json();
        const searchResults = Array.isArray(data) ? (data as GameSearchResult[]) : Array.isArray((data as { content?: unknown }).content) ? ((data as { content: GameSearchResult[] }).content as GameSearchResult[]) : [];
        setGames(searchResults.map((game) => ({ id: game.id, name: game.name })));
      } catch (err: unknown) {
        if (!(err instanceof Error && err.name === "AbortError")) {
          handleError(err, "Failed to search for games.");
        }
      } finally {
        setIsSearching(false);
      }
    }, 300);
    return () => { window.clearTimeout(timerId); controller.abort(); };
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
      const response = await fetch(`${BACKEND_URL}/orders/${orderId}/status`, { method: "PUT", headers: { "Content-Type": "application/json", ...authHeaders }, body: JSON.stringify({ statusId: statusObj.id }), credentials: "include" });
      if (!response.ok) throw new Error(`Failed to update order (${response.status})`);
      await loadOrders();
      setSuccess("Order status updated.");
    } catch (err) {
      handleError(err, "Failed to update order status.");
    } finally {
      setSaving(false);
    }
  };

  const loadOrderById = async (id: number) => {
    setError(null);
    try {
      const authHeaders = getAuthHeaders();
      const response = await fetch(`${BACKEND_URL}/orders/${id}`, { headers: { ...authHeaders }, credentials: "include" });
      if (!response.ok) throw new Error(`Failed to load order (${response.status})`);
      setOrderDetails(await response.json());
    } catch (err) {
      handleError(err, "Failed to load order details.");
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
      const response = await fetch(`${BACKEND_URL}/inventory`, { method: "POST", headers: { "Content-Type": "application/json", ...authHeaders }, body: JSON.stringify({ boardGameId: selectedGameId, quantity: quantityValue, pricePerPiecePerDay: priceValue }), credentials: "include" });
      if (!response.ok) throw new Error(`Unable to add inventory (${response.status})`);
      await loadAdminData();
      await loadStats();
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
      const response = await fetch(`${BACKEND_URL}/inventory/${record.id}`, { method: "PUT", headers: { "Content-Type": "application/json", ...authHeaders }, body: JSON.stringify({ boardGameId: record.boardGameId, quantity: Number(record.quantity), pricePerPiecePerDay: Number(record.pricePerPiecePerDay) }), credentials: "include" });
      if (!response.ok) throw new Error(`Unable to save inventory (${response.status})`);
      await loadAdminData();
      await loadStats();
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
      const response = await fetch(`${BACKEND_URL}/inventory/${id}`, { method: "DELETE", headers: { ...authHeaders }, credentials: "include" });
      if (!response.ok) throw new Error(`Unable to remove inventory (${response.status})`);
      setInventory((current) => current.filter((record) => record.id !== id));
      await loadStats();
      setSuccess("Inventory record removed successfully!");
    } catch (err) {
      handleError(err, "Failed to remove inventory.");
    } finally {
      setSaving(false);
    }
  };

  const updateRecordField = (id: number, field: "quantity" | "pricePerPiecePerDay", value: string) => {
    setInventory((current) => current.map((record) => (record.id === id ? { ...record, [field]: field === "quantity" ? Number(value) : value } : record)));
  };

  const formatOrderItems = (items?: OrderItem[]) => items?.map((item) => item.boardGameName || item.boardGameId || "Unknown").join(", ") ?? "-";
  const formatDate = (value?: string | null) => (value ? new Date(value).toLocaleDateString() : "-");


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
            <button onClick={() => signIn("keycloak")} className="mt-8 rounded-3xl bg-amber-300 px-6 py-3 text-sm font-semibold text-slate-900 transition hover:bg-amber-400">Sign in with Keycloak</button>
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
        <section className="grid gap-6">
          <div className="space-y-6 rounded-4xl border border-slate-200 bg-white p-6 shadow-sm flex-1">
            <div className="flex items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <button onClick={() => setActiveTab("orders")} className={`rounded-2xl px-4 py-2 text-sm font-semibold ${activeTab === "orders" ? "bg-slate-900 text-white" : "bg-transparent text-slate-700"}`}>Orders</button>
                <button onClick={() => setActiveTab("inventory")} className={`rounded-2xl px-4 py-2 text-sm font-semibold ${activeTab === "inventory" ? "bg-slate-900 text-white" : "bg-transparent text-slate-700"}`}>Inventory</button>
                <button onClick={() => setActiveTab("stats")} className={`rounded-2xl px-4 py-2 text-sm font-semibold ${activeTab === "stats" ? "bg-slate-900 text-white" : "bg-transparent text-slate-700"}`}>Stats</button>
              </div>
            </div>

            {activeTab === "orders" && (
              <div>
                <div className="mb-4">
                  <h2 className="text-2xl font-semibold text-slate-900">Orders</h2>
                  <p className="text-sm text-slate-500">Manage orders: ship, mark returned, and resolve overdue.</p>
                </div>

                {error ? <div className="rounded-3xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div> : null}
                {success ? <div className="rounded-3xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div> : null}

                <div className="mb-4 flex flex-wrap items-end gap-3">
                  <label className="block">
                    <div className="text-sm font-medium text-slate-700">Order ID</div>
                    <input type="text" value={orderIdQuery} onChange={(e) => setOrderIdQuery(e.target.value)} placeholder="Search by order id" className="mt-2 rounded-2xl border border-slate-300 px-3 py-2 text-sm outline-none" />
                  </label>

                  <label className="block">
                    <div className="text-sm font-medium text-slate-700">Status</div>
                    <select value={selectedStatus} onChange={(e) => setSelectedStatus(e.target.value)} className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none">
                      <option value="">All</option>
                      {statuses.map((s) => (<option key={s.id} value={s.name || ""}>{s.name}</option>))}
                    </select>
                  </label>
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
                      {orders.map((order) => (
                        <tr key={order.id} className="border-t">
                          <td className="px-3 py-2">#{order.id}</td>
                          <td className="px-3 py-2">{order.userDisplayName || order.username}</td>
                          <td className="px-3 py-2">{formatOrderItems(order.items)}</td>
                          <td className="px-3 py-2">{formatDate(order.date)} - {formatDate(order.returnDate)}</td>
                          <td className="px-3 py-2">{order.statusName || '-'}</td>
                          <td className="px-3 py-2">
                            <div className="flex flex-row items-center gap-2">
                              {(["created", "paid"].includes(((order.statusName||"").toLowerCase()))) && (
                                <button disabled={saving} onClick={() => void updateOrderStatus(order.id, 'cancelled')} className="rounded-2xl bg-rose-600 px-3 py-1 text-sm font-semibold text-white">CANCEL</button>
                              )}

                              {((order.statusName||"").toLowerCase() === 'paid') && (
                                <button disabled={saving} onClick={() => void updateOrderStatus(order.id, 'sent')} className="rounded-2xl bg-amber-300 px-3 py-1 text-sm font-semibold">MARK AS SENT</button>
                              )}



                              {((order.statusName||"").toLowerCase() === 'sent' || (order.statusName||"").toLowerCase() === 'delivered') && (
                                <button disabled={saving} onClick={() => void updateOrderStatus(order.id, 'returned')} className="rounded-2xl bg-slate-900 px-3 py-1 text-sm font-semibold text-white">MARK RETURNED</button>
                              )}

                              {((order.statusName||"").toLowerCase() === 'overdue') && (
                                <button disabled={saving} onClick={() => void updateOrderStatus(order.id, 'returned')} className="rounded-2xl bg-emerald-300 px-3 py-1 text-sm font-semibold">RESOLVE</button>
                              )}
                            </div>
                          </td>
                          <td className="px-3 py-2"><button onClick={() => void loadOrderById(order.id)} className="text-sm text-slate-600">Details</button></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <div className="mt-3 flex items-center justify-between">
                  <div className="text-sm text-slate-600">Page {page+1} of {totalPages}</div>
                  <div className="flex items-center gap-2">
                    <button disabled={page <= 0} onClick={() => { const np = Math.max(0, page-1); setPage(np); void loadOrders({ orderId: orderIdQuery, statuses: selectedStatus ? [selectedStatus] : [], page: np, size: pageSize }); }} className="rounded-2xl border px-3 py-1 text-sm">Prev</button>
                    <button disabled={page+1 >= totalPages} onClick={() => { const np = Math.min(totalPages-1, page+1); setPage(np); void loadOrders({ orderId: orderIdQuery, statuses: selectedStatus ? [selectedStatus] : [], page: np, size: pageSize }); }} className="rounded-2xl border px-3 py-1 text-sm">Next</button>
                  </div>
                </div>
              </div>
            )}

            {activeTab === "inventory" && (
              <>
                {error ? <div className="rounded-3xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div> : null}
                {success ? <div className="rounded-3xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div> : null}

                <div className="grid gap-4 sm:grid-cols-[1fr_auto] lg:grid-cols-[1fr_auto_auto]">
                  <div className="relative">
                    <label className="block">
                      <span className="text-sm font-medium text-slate-700">Game</span>
                      <input type="text" value={searchQuery} onChange={(event) => { const value = event.target.value; setSearchQuery(value); if (!value.trim()) setGames([]); if (selectedGameId) setSelectedGameId(""); }} placeholder="Search for a game by name..." className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400" />
                    </label>
                    {isSearching ? <div className="pointer-events-none absolute right-3 top-11 text-sm text-slate-400">Searching...</div> : null}
                    {searchQuery.length > 0 && games.length > 0 && !selectedGameId ? (
                      <ul className="absolute z-10 mt-1 max-h-60 w-full overflow-auto rounded-2xl border border-slate-200 bg-white py-1 text-sm shadow-lg">
                        {games.map((game) => (
                          <li key={game.id} onClick={() => { setSelectedGameId(game.id); setSearchQuery(game.name); setGames([]); }} className="cursor-pointer px-4 py-2 text-slate-700 hover:bg-slate-100">{game.name}</li>
                        ))}
                      </ul>
                    ) : null}
                  </div>
                  <label className="block"><span className="text-sm font-medium text-slate-700">Quantity</span><input type="number" min="0" value={newQuantity} onChange={(event) => setNewQuantity(event.target.value)} className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400" /></label>
                  <label className="block"><span className="text-sm font-medium text-slate-700">Price / day</span><input type="number" min="0" step="0.5" value={newPrice} onChange={(event) => setNewPrice(event.target.value)} className="mt-2 w-full rounded-3xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 shadow-sm outline-none transition focus:border-amber-400" /></label>
                </div>

                <button onClick={handleAddInventory} disabled={saving} className="w-full rounded-3xl bg-amber-300 px-6 py-3 text-sm font-semibold text-slate-900 transition hover:bg-amber-400 disabled:cursor-not-allowed disabled:opacity-60">{saving ? "Saving..." : "Add to Inventory"}</button>

                <div className="rounded-4xl border border-slate-200 bg-slate-50 p-4">
                  <div className="mb-4 flex items-center justify-between gap-3"><div><h3 className="text-lg font-semibold text-slate-900">Currently Offered Inventory</h3><p className="text-sm text-slate-500">Edit stock or price and save changes for each item.</p></div><div className="text-sm text-slate-600">{inventory.length} entries</div></div>
                  <div className="overflow-x-auto">
                    <table className="min-w-full border-collapse text-left text-sm text-slate-700">
                      <thead><tr><th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">ID</th><th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Game</th><th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Stock</th><th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Price/Day</th><th className="border-b border-slate-200 px-4 py-3 font-semibold text-slate-900">Actions</th></tr></thead>
                      <tbody>
                        {inventory.map((record) => (
                          <tr key={record.id} className="border-b border-slate-200 last:border-b-0">
                            <td className="px-4 py-3">#{record.id.toString().padStart(3, "0")}</td>
                            <td className="px-4 py-3 font-medium text-slate-900"><Link href={`/game/${record.boardGameId}`} className="text-amber-600 hover:underline">{record.boardGameName}</Link></td>
                            <td className="px-4 py-3"><input type="number" min="0" value={record.quantity} onChange={(event) => updateRecordField(record.id, "quantity", event.target.value)} className="w-24 rounded-3xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-amber-400" /></td>
                            <td className="px-4 py-3"><div className="flex items-center gap-2"><input type="number" min="0" step="0.5" value={record.pricePerPiecePerDay} onChange={(event) => updateRecordField(record.id, "pricePerPiecePerDay", event.target.value)} className="w-28 rounded-3xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-amber-400" /><span className="text-slate-500">CZK</span></div></td>
                            <td className="px-4 py-3"><div className="flex flex-wrap gap-2"><button onClick={() => void handleUpdateInventory(record)} disabled={saving} className="rounded-3xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:opacity-60">Save</button><button onClick={() => void handleDeleteInventory(record.id)} disabled={saving} className="rounded-3xl border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-900 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60">Remove</button></div></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </>
            )}

            {activeTab === "stats" && (
              <>
                {error ? <div className="rounded-3xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div> : null}
                {success ? <div className="rounded-3xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div> : null}

                <div className="mb-4">
                  <h2 className="text-2xl font-semibold text-slate-900">Stats</h2>
                  <p className="text-sm text-slate-500">Business analytics {selectedRangeLabel}.</p>
                </div>

                <div className="mb-4 rounded-3xl border border-slate-200 bg-white p-4">
                  <div className="flex flex-wrap items-end gap-3">
                    <label className="block">
                      <div className="text-sm font-medium text-slate-700">Time period</div>
                      <select
                        value={String(reportDays)}
                        onChange={(e) => {
                          const v = e.target.value;
                          if (v === "custom") {
                            setReportDays(0);
                          } else {
                            setReportDays(Number(v));
                          }
                        }}
                        className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none"
                      >
                        <option value="30">Last 30 days</option>
                        <option value="60">Last 60 days</option>
                        <option value="90">Last 90 days</option>
                        <option value="custom">Custom range</option>
                      </select>
                    </label>

                    {reportDays === 0 ? (
                      <>
                        <label className="block">
                          <div className="text-sm font-medium text-slate-700">From</div>
                          <input
                            type="date"
                            value={customFrom}
                            onChange={(e) => setCustomFrom(e.target.value)}
                            className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none"
                          />
                        </label>
                        <label className="block">
                          <div className="text-sm font-medium text-slate-700">To</div>
                          <input
                            type="date"
                            value={customTo}
                            onChange={(e) => setCustomTo(e.target.value)}
                            className="mt-2 rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm outline-none"
                          />
                        </label>
                      </>
                    ) : null}

                    <button
                      disabled={statsLoading}
                      onClick={() => void loadStats()}
                      className="mb-1 rounded-2xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      {statsLoading ? "Loading..." : "Apply"}
                    </button>
                  </div>
                </div>


                <div className="grid gap-4">
                  <div className="rounded-3xl bg-white p-4 shadow-sm">
                    <div className="text-sm font-semibold text-slate-900">Warehouse snapshot</div>
                    <div className="mt-3 text-sm text-slate-600">
                      {warehouseStats ? `${warehouseStats.totalInventoryCapacity} total pieces` : statsLoading ? "Loading stats..." : "No stats available"}
                    </div>
                    <div className="mt-3 grid gap-2 text-sm text-slate-600 sm:grid-cols-2">
                      <div>Total games: {warehouseStats?.totalGamesCount ?? "-"}</div>
                      <div>Rented now: {warehouseStats?.currentlyRentedCount ?? "-"}</div>
                      <div>Rental utilization: {warehouseStats?.rentedPercentage ?? "-"} %</div>
                      <div>Out of stock: {warehouseStats?.outOfStockCount ?? "-"}</div>
                    </div>
                  </div>


                  <div className="grid gap-4 lg:grid-cols-2">
                    <div className="rounded-3xl bg-white p-4 shadow-sm">
                      <div className="text-sm font-semibold text-slate-900">Analytics</div>
                      <div className="mt-3 text-sm text-slate-600">Revenue: {periodicReport?.totalRevenue ?? (statsLoading ? "Loading..." : "Unavailable")}</div>
                      <div className="mt-3 text-sm text-slate-600">Top category: {periodicReport?.popularCategories[0]?.name ?? "-"}</div>
                      <div className="mt-3 text-sm text-slate-600">Most rented: {periodicReport?.periodBestsellers[0]?.name ?? "-"}</div>

                    </div>

                    <div className="rounded-3xl bg-white p-4 shadow-sm">
                      <div className="text-sm font-semibold text-slate-900">Unrented games</div>
                      <div className="mt-3 text-sm text-slate-600">{periodicReport?.unrentedGames.length ?? 0} games have no rentals {selectedRangeLabel}.</div>

                      {periodicReport?.unrentedGames.slice(0, 3).map((game) => (
                        <div key={game.id} className="mt-3 text-sm text-slate-700">- {game.name}</div>
                      ))}
                    </div>
                  </div>
                </div>
              </>
            )}


            {orderDetails ? (
              <div className="fixed inset-0 z-50 flex items-center justify-center">
                <div className="absolute inset-0 bg-black opacity-40" onClick={() => setOrderDetails(null)} />
                <div className="relative z-10 max-h-[80vh] w-225 overflow-auto rounded-2xl bg-white p-6 shadow-lg">
                  <div className="flex items-center justify-between"><h3 className="text-lg font-semibold">Order details</h3><button onClick={() => setOrderDetails(null)} className="text-sm text-slate-500">Close</button></div>
                  <pre className="mt-4 max-h-[70vh] overflow-auto text-sm text-slate-800">{JSON.stringify(orderDetails, null, 2)}</pre>
                </div>
              </div>
            ) : null}
          </div>
        </section>
      </div>
    </main>
  );
}