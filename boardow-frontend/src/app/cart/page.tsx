"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { useSession } from "next-auth/react";
import { useRouter } from "next/navigation";
import { useCart } from "@/components/providers/CartProvider";
import { formatUserAddress } from "@/lib/user-profile";

type AuthSession = {
  accessToken?: string;
  idToken?: string;
};

type UserAddressResponse = {
  street?: string;
  city?: string;
  zipCode?: number | null;
  streetNumber?: number | null;
};

type UserProfileResponse = {
  address?: UserAddressResponse;
};

function formatDate(d: Date) {
  return d.toISOString().slice(0, 10);
}

export default function CartPage() {
  const { items, removeItem, updateQuantity } = useCart();
  const { data: session, status } = useSession();
  const router = useRouter();

  const [mounted, setMounted] = useState(false);
  const [addrStreet, setAddrStreet] = useState("");
  const [addrBuilding, setAddrBuilding] = useState("");
  const [addrCity, setAddrCity] = useState("");
  const [addrZip, setAddrZip] = useState("");

  useEffect(() => {
    const timeoutId = window.setTimeout(() => setMounted(true), 0);
    return () => window.clearTimeout(timeoutId);
  }, []);

  useEffect(() => {
    if (status !== "authenticated") return;
    const controller = new AbortController();
    (async () => {
      try {
        const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";
        const authSession = session as AuthSession | null | undefined;
        const maybeAccess = authSession?.accessToken;
        const maybeId = authSession?.idToken;
        const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

        let res: Response | null = null;
        if (maybeAccess) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, signal: controller.signal });
        }
        if ((!res || res.status === 401) && maybeId) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, signal: controller.signal });
        }
        if (!res || res.status === 401) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: baseHeaders, signal: controller.signal, credentials: "include" });
        }
        if (!res || !res.ok) return;
        const data = (await res.json()) as UserProfileResponse;
        setAddrStreet(data.address?.street ?? "");
        setAddrBuilding(data.address?.streetNumber != null ? String(data.address.streetNumber) : "");
        setAddrCity(data.address?.city ?? "");
        setAddrZip(data.address?.zipCode != null ? String(data.address.zipCode) : "");
      } catch {
        // ignore
      }
    })();
    return () => controller.abort();
  }, [session, status]);

  // pickup is always today + 3 days
  const defaultPickupDate = useMemo(() => {
    const d = new Date();
    d.setDate(d.getDate() + 3);
    return formatDate(d);
  }, []);

  const [pickup] = useState<string>(defaultPickupDate);
  const { returnDate, setReturnDate } = useCart();
  const ret = returnDate ?? "";

  const minReturn = useMemo(() => {
    const p = new Date(pickup);
    p.setDate(p.getDate() + 3); // must be at least 3 days after pickup
    return formatDate(p);
  }, [pickup]);

  const days = useMemo(() => {
    if (!ret) return 0;
    const diff = Math.ceil((new Date(ret).getTime() - new Date(pickup).getTime()) / (1000 * 60 * 60 * 24));
    return Math.max(3, diff > 0 ? diff : 3);
  }, [pickup, ret]);

  const total = useMemo(() => {
    return items.reduce((sum, it) => {
      const price = Number(it.pricePerPiecePerDay ?? 0);
      return sum + it.quantity * price * (days || 3);
    }, 0);
  }, [items, days]);

  const { clear } = useCart();
  const [submitting, setSubmitting] = useState(false);
  const [orderError, setOrderError] = useState<string | null>(null);

  if (!mounted) {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto max-w-275 px-4 py-8">
          <div className="rounded-4xl bg-white p-6 shadow-sm">
            <div className="text-lg font-semibold">Loading cart...</div>
            <p className="mt-2 text-sm text-slate-600">Preparing your rental details.</p>
          </div>
        </div>
      </main>
    );
  }

  const confirmRental = async () => {
    setOrderError(null);
    if (!ret) {
      setOrderError("Please select a return date.");
      return;
    }
    if (items.length === 0) {
      setOrderError("Cart is empty.");
      return;
    }
    setSubmitting(true);
    try {
      const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";
        const authSession = session as AuthSession | null | undefined;
        const maybeAccess = authSession?.accessToken;
        const maybeId = authSession?.idToken;
      const body = {
        returnDate: ret,
        items: items.map((it) => ({ boardGameId: it.boardGameId, quantity: it.quantity })),
      };

      const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

      let res: Response | null = null;
      if (maybeAccess) {
        res = await fetch(`${BACKEND_URL}/orders`, { method: "POST", headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, body: JSON.stringify(body) });
      }
      if ((!res || res.status === 401) && maybeId) {
        res = await fetch(`${BACKEND_URL}/orders`, { method: "POST", headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, body: JSON.stringify(body) });
      }
      if (!res || res.status === 401) {
        res = await fetch(`${BACKEND_URL}/orders`, { method: "POST", headers: baseHeaders, body: JSON.stringify(body), credentials: "include" });
      }

      if (!res.ok) throw new Error(`Could not create order (${res.status})`);

      // parse created order id and redirect to mock payment
      const created = await res.json().catch(() => null);
      const orderId = created?.orderId ?? created?.order_id ?? null;
      clear();
      if (orderId) {
        router.push(`/pay/${orderId}`);
      } else {
        router.push("/");
      }
    } catch (err: unknown) {
      setOrderError(err instanceof Error ? err.message : String(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-275 px-4 py-8">
        <Link href="/" className="text-sm text-slate-600">&lt;&lt; Continue Shopping</Link>

        <h1 className="mt-4 text-2xl font-semibold">YOUR RENTAL CART</h1>

        <section className="mt-6 rounded-4xl bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">1. SELECT RENTAL DATES</div>
          <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-3">
            <label>
              <div className="text-sm text-slate-700">Pickup Date</div>
              <input type="date" value={pickup} readOnly className="mt-1 w-full rounded-3xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-800" />
            </label>
            <label>
              <div className="text-sm text-slate-700">Return Date</div>
                    <input type="date" value={ret} min={minReturn} onChange={(e) => setReturnDate(e.target.value)} className="mt-1 w-full rounded-3xl border border-slate-200 px-3 py-2 text-sm text-slate-800" />
            </label>
            <div className="flex items-end text-sm text-slate-700">Duration: {ret ? `${days} Days` : "Select return date"}</div>
          </div>
        </section>

        <section className="mt-6 rounded-4xl bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">2. REVIEW GAMES</div>
          <div className="mt-4 space-y-4">
            {items.length === 0 && <div className="text-sm text-slate-600">Your cart is empty.</div>}
            {items.map((it) => {
              const price = Number(it.pricePerPiecePerDay ?? 0);
              const subtotal = it.quantity * price * (days || 3);
              return (
                <div key={it.inventoryId} className="flex items-center justify-between gap-4 rounded-2xl border border-slate-100 bg-slate-50 p-4">
                  <div className="flex items-center gap-4">
                    <div className="text-sm font-semibold text-slate-900">{it.name}</div>
                    <div className="text-sm text-slate-600">{price} CZK / day</div>
                  </div>

                  <div className="flex items-center gap-4">
                    <input type="number" min={0} max={it.maxStock ?? undefined} value={it.quantity} onChange={(e) => updateQuantity(it.inventoryId, Number(e.target.value))} className="w-20 rounded-3xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800" />
                    <div className="text-sm text-slate-700">{subtotal} CZK</div>
                    <button aria-label={`Remove ${it.name}`} onClick={() => removeItem(it.inventoryId)} className="ml-2 rounded-full bg-rose-50 px-3 py-1 text-sm font-semibold text-rose-700">✕</button>
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        <section className="mt-6 rounded-4xl bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">3. DELIVERY DETAILS</div>
          <div className="mt-3 text-sm text-slate-700">
            {addrStreet || addrBuilding || addrCity || addrZip ? (
              <>
                Ship to: {formatUserAddress({ address: { street: addrStreet, city: addrCity, streetNumber: addrBuilding ? Number(addrBuilding) : null, zipCode: addrZip ? Number(addrZip) : null } })}
                <Link href="/profile" className="ml-4 inline-block rounded-3xl bg-amber-300 px-3 py-1 text-sm font-semibold">Edit Address</Link>
              </>
            ) : (
              <div className="flex items-center gap-3">
                <div>Delivery address not set.</div>
                <Link href="/profile" className="inline-block rounded-3xl bg-amber-300 px-3 py-1 text-sm font-semibold">Add Address</Link>
              </div>
            )}
          </div>

          {/* warning if missing fields */}
          {(!addrStreet || !addrBuilding || !addrCity || !addrZip) && (
            <div className="mt-3 rounded-2xl bg-rose-50 p-3 text-sm text-rose-700">Delivery address incomplete — please <Link href="/profile" className="underline font-semibold">edit your address</Link> before confirming rental.</div>
          )}
        </section>

        <div className="mt-6 flex justify-end">
          <div className="w-full max-w-sm rounded-4xl bg-white p-6 shadow-sm">
            <div className="text-sm text-slate-600">TOTAL DUE</div>
            <div className="mt-2 text-2xl font-semibold">{total} CZK</div>
            {orderError && <div className="mt-4 rounded-2xl bg-rose-50 p-3 text-sm text-rose-700">{orderError}</div>}
            <button onClick={confirmRental} disabled={submitting || !addrStreet || !addrBuilding || !addrCity || !addrZip} className={`mt-4 w-full rounded-3xl px-4 py-3 font-semibold ${submitting || !addrStreet || !addrBuilding || !addrCity || !addrZip ? 'bg-slate-200 text-slate-500 cursor-not-allowed' : 'bg-amber-300'}`}>{submitting ? 'Processing…' : 'CONFIRM RENTAL'}</button>
          </div>
        </div>
      </div>
    </main>
  );
}
