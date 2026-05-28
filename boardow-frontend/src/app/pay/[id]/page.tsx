"use client";

import { useState } from "react";
import { useRouter, useParams } from "next/navigation";
import { useSession, signIn } from "next-auth/react";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

export default function PayPage() {
  const { data: session, status } = useSession();
  const router = useRouter();
  const params = useParams();
  const id = params?.id as string | undefined;
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const getAuthHeaders = () => {
    const maybeAccess = (session as any)?.accessToken as string | undefined;
    const maybeId = (session as any)?.idToken as string | undefined;
    const token = maybeAccess ?? maybeId;
    return token ? { Authorization: `Bearer ${token}` } : {};
  };

  const handlePay = async () => {
    setError(null);
    if (status !== "authenticated") {
      void signIn("keycloak");
      return;
    }
    setLoading(true);
    try {
      const authHeaders = getAuthHeaders();
      const headers: HeadersInit = { "Content-Type": "application/json", ...(authHeaders as Record<string, string>) };
      if (!id) throw new Error("Order id missing in URL");
      const res = await fetch(`${BACKEND_URL}/orders/${id}/pay`, {
        method: "POST",
        headers,
        credentials: "include",
      });
      if (res.status === 401) {
        // Access token likely expired — prompt re-authentication
        setError("Session expired — please sign in again to complete payment.");
        void signIn("keycloak");
        return;
      }
      if (!res.ok) {
        const txt = await res.text();
        throw new Error(`Payment failed (${res.status}): ${txt}`);
      }
      // Redirect to My Rentals after successful payment
      router.push("/my-rentals");
    } catch (err: any) {
      setError(err?.message ?? "Payment failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-[800px] px-4 py-12">
        <div className="rounded-2xl bg-white p-8 shadow">
          <h1 className="text-2xl font-semibold">Mock Payment</h1>
          <p className="mt-2 text-sm text-slate-600">Order #{id ?? "—"}</p>

          {error && <div className="mt-4 rounded bg-rose-50 p-3 text-rose-700">{error}</div>}

          <div className="mt-6 flex items-center gap-3">
            <button
              onClick={() => void handlePay()}
              disabled={loading}
              className="rounded-3xl bg-amber-300 px-6 py-3 text-sm font-semibold text-slate-900"
            >
              {loading ? "Processing..." : "Pay now (mock)"}
            </button>
            <button onClick={() => router.push("/my-rentals")} className="text-sm text-slate-600">Cancel</button>
          </div>
        </div>
      </div>
    </main>
  );
}
