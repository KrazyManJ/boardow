"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { useSession } from "next-auth/react";

function fmtDate(dt?: string) {
  if (!dt) return "-";
  try {
    return new Date(dt).toLocaleDateString();
  } catch (e) {
    return dt;
  }
}

export default function MyRentalsPage() {
  const { data: session, status } = useSession();
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [page, setPage] = useState(0);
  const [expanded, setExpanded] = useState<Record<number, boolean>>({});
  const PAGE_SIZE = 6;

  useEffect(() => {
    if (status !== "authenticated") return;
    const controller = new AbortController();
    (async () => {
      setLoading(true);
      setError(null);
      try {
        const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";
        const maybeAccess = (session as any)?.accessToken as string | undefined;
        const maybeId = (session as any)?.idToken as string | undefined;
        const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

        let res: Response | null = null;
        if (maybeAccess) {
          res = await fetch(`${BACKEND_URL}/orders/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, signal: controller.signal });
        }
        if ((!res || res.status === 401) && maybeId) {
          res = await fetch(`${BACKEND_URL}/orders/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, signal: controller.signal });
        }
        if (!res || res.status === 401) {
          res = await fetch(`${BACKEND_URL}/orders/me`, { headers: baseHeaders, signal: controller.signal, credentials: "include" });
        }

        if (!res || !res.ok) throw new Error(`Could not load orders (${res ? res.status : "no response"})`);
        const data = await res.json();
        const arr = Array.isArray(data) ? data : [];
        arr.sort((a: any, b: any) => {
          const da = a?.date ? new Date(a.date).getTime() : 0;
          const db = b?.date ? new Date(b.date).getTime() : 0;
          return db - da; // newest first
        });
        setOrders(arr);
      } catch (err: any) {
        if (err.name !== "AbortError") setError(err.message ?? String(err));
      } finally {
        setLoading(false);
      }
    })();
    return () => controller.abort();
  }, [session, status]);

  const [active, past] = useMemo(() => {
    const a: any[] = [];
    const p: any[] = [];
    for (const o of orders) {
      const label = (o.statusName ?? o?.status?.name ?? "").toLowerCase();
      if (label === "returned" || label === "cancelled") p.push(o); else a.push(o);
    }
    return [a, p];
  }, [orders]);

  const renderStatus = (o: any) => {
    const label = o.statusName ?? o.status?.name ?? "-";
    const isOverdue = (String(label).toLowerCase() === "overdue");
    const base = "rounded-full px-3 py-1 text-xs font-semibold mr-2";
    const cls = isOverdue ? `${base} bg-rose-50 text-rose-700` : `${base} bg-slate-100 text-slate-800`;
    return <span className={cls}>{label}</span>;
  };

  const pagedActive = active.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);
  const totalPages = Math.max(1, Math.ceil(active.length / PAGE_SIZE));

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-[1100px] px-4 py-4">
        <div className="flex items-center justify-between py-4">
          <h1 className="text-2xl font-semibold">MY RENTALS</h1>
        </div>

        {loading ? (
          <div className="mt-6 p-6 rounded-2xl bg-white">Loading…</div>
        ) : error ? (
          <div className="mt-6 p-6 rounded-2xl bg-rose-50 text-rose-700">{error}</div>
        ) : (
          <div className="space-y-4">
            <section className="rounded-[20px] bg-white p-6 shadow-sm">
              <div className="mb-2 flex items-center justify-between">
                <div className="text-lg font-semibold">ACTIVE RENTALS</div>
                <div className="text-sm text-slate-600">{active.length} active</div>
              </div>
              <div className="text-sm text-slate-700">
                <div className="grid grid-cols-12 gap-4 font-semibold border-b border-slate-100 pb-1">
                  <div className="col-span-2">Order ID</div>
                  <div className="col-span-6">Game(s)</div>
                  <div className="col-span-3">Rental Period</div>
                  <div className="col-span-1">Status</div>
                </div>

                {pagedActive.length === 0 && <div className="py-6 text-sm text-slate-600">No active rentals.</div>}

                {pagedActive.map((o) => (
                  <div key={o.id} className="border-b border-slate-50">
                    <div className="grid grid-cols-12 gap-4 py-3 items-center">
                      <div className="col-span-2 text-sm font-medium">#{o.id}</div>
                      <div className="col-span-6 text-sm text-slate-700">{o.items && o.items.length > 0 ? o.items.map((it: any) => it.boardGameName ?? it.boardGame?.name ?? it.boardGameId).join(", ") : `${(o.items ? o.items.reduce((s: number, it: any) => s + (it.quantity ?? 1), 0) : (o._itemCount ?? 0))} games`}</div>
                      <div className="col-span-3 text-sm">{fmtDate(o.date)} - {fmtDate(o.returnDate)}</div>
                      <div className="col-span-1 text-sm flex items-center justify-end">
                        {renderStatus(o)}
                        <button onClick={() => setExpanded((s) => ({ ...s, [o.id]: !s[o.id] }))} className="text-sm text-slate-500">{expanded[o.id] ? "Hide" : "Details"}</button>
                      </div>
                    </div>
                    {expanded[o.id] && (
                      <div className="px-4 pb-4">
                        <div className="mt-2 rounded-lg bg-slate-50 p-3 text-sm text-slate-700">
                          <div className="mb-2 font-medium">Items</div>
                          {o.items && o.items.length > 0 ? (
                            <ul className="space-y-2">
                              {o.items.map((it: any) => (
                                <li key={it.boardGameId} className="flex items-center justify-between">
                                  <div>{it.boardGameName ?? it.boardGame?.name ?? `#${it.boardGameId}`}</div>
                                  <div className="text-slate-600">Qty: {it.quantity ?? 1}</div>
                                  <div className="text-slate-600">Price: {it.pricePerPiece ?? "-"}</div>
                                </li>
                              ))}
                            </ul>
                          ) : (
                            <div className="text-slate-600">No item details available.</div>
                          )}

                          <div className="mt-3 text-xs text-slate-500">Order date: {fmtDate(o.date)} • Return: {fmtDate(o.returnDate)}</div>
                        </div>
                      </div>
                    )}
                  </div>
                ))}

              </div>

              <div className="mt-4 flex items-center justify-between">
                <div className="text-sm text-slate-600">&nbsp;</div>
                <div className="flex items-center gap-3">
                  <button onClick={() => setPage((p) => Math.max(0, p - 1))} disabled={page <= 0} className="rounded-2xl border px-3 py-1 text-sm">Prev</button>
                  <div className="text-sm">Page {page + 1} of {totalPages}</div>
                  <button onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))} disabled={page >= totalPages - 1} className="rounded-2xl border px-3 py-1 text-sm">Next</button>
                </div>
              </div>
            </section>

            <section className="rounded-[20px] bg-white p-6 shadow-sm">
              <div className="mb-2 flex items-center justify-between">
                <div className="text-lg font-semibold">PAST RENTALS</div>
                <div className="text-sm text-slate-600">{past.length} past</div>
              </div>

              <div className="text-sm text-slate-700">
                <div className="grid grid-cols-12 gap-4 font-semibold border-b border-slate-100 pb-1">
                  <div className="col-span-2">Order ID</div>
                  <div className="col-span-6">Game(s)</div>
                  <div className="col-span-3">Rental Period</div>
                  <div className="col-span-1">Status</div>
                </div>

                {past.length === 0 && <div className="py-6 text-sm text-slate-600">No past rentals.</div>}

                {past.map((o) => (
                  <div key={o.id} className="border-b border-slate-50">
                    <div className="grid grid-cols-12 gap-4 py-3 items-center">
                      <div className="col-span-2 text-sm font-medium">#{o.id}</div>
                      <div className="col-span-6 text-sm text-slate-700">{o.items && o.items.length > 0 ? o.items.map((it: any) => it.boardGameName ?? it.boardGame?.name ?? it.boardGameId).join(", ") : `${(o.items ? o.items.reduce((s: number, it: any) => s + (it.quantity ?? 1), 0) : (o._itemCount ?? 0))} games`}</div>
                      <div className="col-span-3 text-sm">{fmtDate(o.date)} - {fmtDate(o.returnDate)}</div>
                      <div className="col-span-1 text-sm flex items-center justify-end">
                        {renderStatus(o)}
                        <button onClick={() => setExpanded((s) => ({ ...s, [o.id]: !s[o.id] }))} className="text-sm text-slate-500">{expanded[o.id] ? "Hide" : "Details"}</button>
                      </div>
                    </div>
                    {expanded[o.id] && (
                      <div className="px-4 pb-4">
                        <div className="mt-2 rounded-lg bg-slate-50 p-3 text-sm text-slate-700">
                          <div className="mb-2 font-medium">Items</div>
                          {o.items && o.items.length > 0 ? (
                            <ul className="space-y-2">
                              {o.items.map((it: any) => (
                                <li key={it.boardGameId} className="flex items-center justify-between">
                                  <div>{it.boardGameName ?? it.boardGame?.name ?? `#${it.boardGameId}`}</div>
                                  <div className="text-slate-600">Qty: {it.quantity ?? 1}</div>
                                  <div className="text-slate-600">Price: {it.pricePerPiece ?? "-"}</div>
                                </li>
                              ))}
                            </ul>
                          ) : (
                            <div className="text-slate-600">No item details available.</div>
                          )}

                          <div className="mt-3 text-xs text-slate-500">Order date: {fmtDate(o.date)} • Return: {fmtDate(o.returnDate)}</div>
                        </div>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </section>
          </div>
        )}
      </div>
    </main>
  );
}
