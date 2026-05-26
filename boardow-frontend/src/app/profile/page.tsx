"use client";

import { useEffect, useState } from "react";
import { useSession } from "next-auth/react";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

export default function ProfilePage() {
  const { data: session, status } = useSession();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");

  const [street, setStreet] = useState("");
  const [buildingNo, setBuildingNo] = useState("");
  const [city, setCity] = useState("");
  const [zip, setZip] = useState("");

  useEffect(() => {
    if (status !== "authenticated") return;
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    // Debug: log session to inspect where tokens are stored
    // (visible in browser console)
    // eslint-disable-next-line no-console
    console.debug("Profile session:", session);

    (async () => {
      try {
          const maybeAccess = (session as any)?.accessToken as string | undefined;
          const maybeId = (session as any)?.idToken as string | undefined;

          // Expose simple debug flags in UI via console
          // eslint-disable-next-line no-console
          console.debug("Profile fetch tokens -> access:", Boolean(maybeAccess), "id:", Boolean(maybeId));

        const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

        // Try access token first
        let res = null as Response | null;
        if (maybeAccess) {
          // eslint-disable-next-line no-console
          console.debug("Trying accessToken for /users/me (masked):", maybeAccess?.slice(0, 8) + "..." );
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, signal: controller.signal });
        }

        // If access token missing or unauthorized, try id token
        if ((!res || res.status === 401) && maybeId) {
          // eslint-disable-next-line no-console
          console.debug("Trying idToken for /users/me (masked):", maybeId?.slice(0, 8) + "...");
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, signal: controller.signal });
        }

        // As a last resort, try cookies (include credentials)
        if (!res || res.status === 401) {
          // eslint-disable-next-line no-console
          console.debug("Trying cookie credentials for /users/me");
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: baseHeaders, signal: controller.signal, credentials: "include" });
        }

        if (!res.ok) throw new Error(`Could not load profile (${res.status})`);
        const data = await res.json();

        setFirstName(data.firstName ?? "");
        setLastName(data.lastName ?? "");
        setEmail(data.email ?? (session?.user?.email ?? ""));
        setPhone(data.phone ?? "");
        setStreet(data.address?.street ?? "");
        setBuildingNo(data.address?.buildingNo ?? "");
        setCity(data.address?.city ?? "");
        setZip(data.address?.zip ?? "");
      } catch (err: any) {
        if (err.name !== "AbortError") setError(err.message ?? String(err));
      } finally {
        setLoading(false);
      }
    })();

    return () => controller.abort();
  }, [session, status]);

  const save = async () => {
    setError(null);
    setSuccess(null);
    try {
      const maybeAccess = (session as any)?.accessToken as string | undefined;
      const maybeId = (session as any)?.idToken as string | undefined;
      const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

      const body = {
        firstName,
        lastName,
        phone,
        address: { street, buildingNo, city, zip },
      };

      // Try access token -> id token -> credentials include
      let res: Response | null = null;
      if (maybeAccess) {
        // eslint-disable-next-line no-console
        console.debug("Saving profile with accessToken (masked):", maybeAccess?.slice(0, 8) + "...");
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, body: JSON.stringify(body) });
      }

      if ((!res || res.status === 401) && maybeId) {
        // eslint-disable-next-line no-console
        console.debug("Saving profile with idToken (masked):", maybeId?.slice(0, 8) + "...");
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, body: JSON.stringify(body) });
      }

      if (!res || res.status === 401) {
        // eslint-disable-next-line no-console
        console.debug("Saving profile with credentials: include (cookies)");
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: baseHeaders, body: JSON.stringify(body), credentials: "include" });
      }

      if (!res.ok) throw new Error(`Could not save profile (${res.status})`);
      setSuccess("Profile saved.");
    } catch (err: any) {
      setError(err.message ?? String(err));
    }
  };

  if (status === "loading" || loading) return <div className="p-8">Loading...</div>;

  if (status === "unauthenticated") {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto max-w-[800px] px-4 py-8">
          <div className="rounded-2xl bg-white p-8 shadow-sm text-center">Please sign in to edit your profile.</div>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-[1100px] px-4 py-8">
        <h1 className="text-2xl font-semibold">EDIT PERSONAL INFORMATION</h1>

        {error && <div className="mt-4 rounded-2xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div>}
        {success && <div className="mt-4 rounded-2xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div>}

        <section className="mt-6 rounded-[32px] bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">PERSONAL DETAILS</div>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <label>
              <div className="text-sm text-slate-700">First Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={firstName} onChange={(e) => setFirstName(e.target.value)} />
            </label>
            <label>
              <div className="text-sm text-slate-700">Last Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={lastName} onChange={(e) => setLastName(e.target.value)} />
            </label>
            <label className="sm:col-span-2">
              <div className="text-sm text-slate-700">Email Address (from Keycloak)</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 bg-slate-50 px-4 py-3" value={email} readOnly />
            </label>
            <label className="sm:col-span-2">
              <div className="text-sm text-slate-700">Phone Number</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={phone} onChange={(e) => setPhone(e.target.value)} />
            </label>
          </div>
        </section>

        <section className="mt-6 rounded-[32px] bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">DEFAULT DELIVERY ADDRESS</div>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <label>
              <div className="text-sm text-slate-700">Street Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={street} onChange={(e) => setStreet(e.target.value)} />
            </label>
            <label>
              <div className="text-sm text-slate-700">Building No.</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={buildingNo} onChange={(e) => setBuildingNo(e.target.value)} />
            </label>
            <label>
              <div className="text-sm text-slate-700">City</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={city} onChange={(e) => setCity(e.target.value)} />
            </label>
            <label>
              <div className="text-sm text-slate-700">ZIP Code</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={zip} onChange={(e) => setZip(e.target.value)} />
            </label>
          </div>
        </section>

        <div className="mt-6 flex justify-end gap-4">
          <button onClick={() => window.history.back()} className="rounded-3xl border px-6 py-3">CANCEL</button>
          <button onClick={() => save()} className="rounded-3xl bg-amber-300 px-6 py-3 font-semibold">SAVE CHANGES</button>
        </div>
      </div>
    </main>
  );
}
