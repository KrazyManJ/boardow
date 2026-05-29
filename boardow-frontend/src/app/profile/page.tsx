"use client";

import { useEffect, useState } from "react";
import { useSession } from "next-auth/react";
import {
  createEmptyUserProfileFormState,
  formStateToProfileUpdateRequest,
  userInfoToFormState,
  type UserProfileFormState,
} from "@/lib/user-profile";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

type AuthSession = {
  accessToken?: string;
  idToken?: string;
  user?: {
    email?: string | null;
  };
};

type UserProfileResponse = {
  username?: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  address?: {
    street?: string;
    city?: string;
    zipCode?: number | null;
    streetNumber?: number | null;
  };
};

export default function ProfilePage() {
  const { data: session, status } = useSession();
  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [profile, setProfile] = useState<UserProfileFormState>(createEmptyUserProfileFormState());

  useEffect(() => {
    if (status !== "authenticated") return;
    const controller = new AbortController();
    let active = true;

    (async () => {
      try {
        const authSession = session as AuthSession | null | undefined;
        const maybeAccess = authSession?.accessToken;
        const maybeId = authSession?.idToken;

        const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

        // Try access token first
        let res = null as Response | null;
        if (maybeAccess) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, signal: controller.signal });
        }

        // If access token missing or unauthorized, try id token
        if ((!res || res.status === 401) && maybeId) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, signal: controller.signal });
        }

        // As a last resort, try cookies (include credentials)
        if (!res || res.status === 401) {
          res = await fetch(`${BACKEND_URL}/users/me`, { headers: baseHeaders, signal: controller.signal, credentials: "include" });
        }

        if (!res.ok) throw new Error(`Could not load profile (${res.status})`);
        const data = (await res.json()) as UserProfileResponse;

        if (!active) return;

        setProfile({
          ...userInfoToFormState(data),
          email: data.email ?? authSession?.user?.email ?? "",
        });
      } catch (err: unknown) {
        if (!(err instanceof DOMException && err.name === "AbortError")) {
          setError(err instanceof Error ? err.message : String(err));
        }
      } finally {
        if (active) setLoaded(true);
      }
    })();

    return () => {
      active = false;
      controller.abort();
    };
  }, [session, status]);

  const save = async () => {
    setError(null);
    setSuccess(null);
    try {
      const authSession = session as AuthSession | null | undefined;
      const maybeAccess = authSession?.accessToken;
      const maybeId = authSession?.idToken;
      const baseHeaders: Record<string, string> = { "Content-Type": "application/json" };

      const body = formStateToProfileUpdateRequest(profile);

      // Try access token -> id token -> credentials include
      let res: Response | null = null;
      if (maybeAccess) {
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: { ...baseHeaders, Authorization: `Bearer ${maybeAccess}` }, body: JSON.stringify(body) });
      }

      if ((!res || res.status === 401) && maybeId) {
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: { ...baseHeaders, Authorization: `Bearer ${maybeId}` }, body: JSON.stringify(body) });
      }

      if (!res || res.status === 401) {
        res = await fetch(`${BACKEND_URL}/users/me`, { method: "PUT", headers: baseHeaders, body: JSON.stringify(body), credentials: "include" });
      }

      if (!res.ok) throw new Error(`Could not save profile (${res.status})`);
      setSuccess("Profile saved.");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : String(err));
    }
  };

  if (status === "loading" || (status === "authenticated" && !loaded)) return <div className="p-8">Loading...</div>;

  if (status === "unauthenticated") {
    return (
      <main className="min-h-screen bg-slate-100 text-slate-900">
        <div className="mx-auto max-w-200 px-4 py-8">
          <div className="rounded-2xl bg-white p-8 shadow-sm text-center">Please sign in to edit your profile.</div>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto max-w-275 px-4 py-8">
        <h1 className="text-2xl font-semibold">EDIT PERSONAL INFORMATION</h1>

        {error && <div className="mt-4 rounded-2xl bg-rose-50 p-4 text-sm text-rose-700">{error}</div>}
        {success && <div className="mt-4 rounded-2xl bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div>}

        <section className="mt-6 rounded-4xl bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">PERSONAL DETAILS</div>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <label>
              <div className="text-sm text-slate-700">First Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.firstName} onChange={(e) => setProfile((current) => ({ ...current, firstName: e.target.value }))} />
            </label>
            <label>
              <div className="text-sm text-slate-700">Last Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.lastName} onChange={(e) => setProfile((current) => ({ ...current, lastName: e.target.value }))} />
            </label>
            <label>
              <div className="text-sm text-slate-700">Username</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 bg-slate-50 px-4 py-3" value={profile.username} readOnly />
            </label>
            <label className="sm:col-span-2">
              <div className="text-sm text-slate-700">Email Address</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.email} onChange={(e) => setProfile((current) => ({ ...current, email: e.target.value }))} />
            </label>
            <label className="sm:col-span-2">
              <div className="text-sm text-slate-700">Phone Number</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.phoneNumber} onChange={(e) => setProfile((current) => ({ ...current, phoneNumber: e.target.value }))} />
            </label>
          </div>
        </section>

        <section className="mt-6 rounded-4xl bg-white p-6 shadow-sm">
          <div className="text-lg font-semibold">DEFAULT DELIVERY ADDRESS</div>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <label>
              <div className="text-sm text-slate-700">Street Name</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.street} onChange={(e) => setProfile((current) => ({ ...current, street: e.target.value }))} />
            </label>
            <label>
              <div className="text-sm text-slate-700">Street Number</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.streetNumber} onChange={(e) => setProfile((current) => ({ ...current, streetNumber: e.target.value }))} />
            </label>
            <label>
              <div className="text-sm text-slate-700">City</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.city} onChange={(e) => setProfile((current) => ({ ...current, city: e.target.value }))} />
            </label>
            <label>
              <div className="text-sm text-slate-700">ZIP Code</div>
              <input className="mt-1 w-full rounded-3xl border border-slate-200 px-4 py-3" value={profile.zipCode} onChange={(e) => setProfile((current) => ({ ...current, zipCode: e.target.value }))} />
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
