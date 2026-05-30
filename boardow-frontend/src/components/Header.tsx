"use client";

import Link from "next/link";
import { useSession, signIn } from "next-auth/react";
import { useCart } from "@/components/providers/CartProvider";
import { useEffect, useRef, useState } from "react";
import { useFederatedLogout } from "@/hooks/useFederatedLogout";
import { useAdminState } from "@/hooks/useAdminState";

export default function Header() {
  const { data: session } = useSession();
  const isAdmin = useAdminState();
  const signOut = useFederatedLogout();
  const cart = useCart();
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    function onDoc(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("click", onDoc);
    return () => document.removeEventListener("click", onDoc);
  }, []);

  return (
    <header className="rounded-none border-b border-slate-200 bg-white px-6 py-4 shadow-sm">
      <div className="mx-auto flex max-w-350 items-center justify-between gap-4">
        <div className="flex items-center gap-6">
          <Link href="/" className="text-xl font-bold text-slate-900">BOARDOW</Link>
          <nav className="flex items-center gap-4 text-sm text-slate-600">
            <Link href="/">Home</Link>
            {session ? <Link href="/my-rentals">My Rentals</Link> : null}
            {isAdmin ? <Link href="/admin">Admin Panel</Link> : null}
          </nav>
        </div>

        <div className="flex items-center gap-4">
          <Link href="/cart" aria-label={`Cart, ${cart.totalItems} items`} className="relative rounded-full border border-slate-200 bg-white px-3 py-2 text-sm font-semibold text-slate-900 hover:bg-slate-50 flex items-center gap-2">
            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 text-slate-900" viewBox="0 0 24 24" fill="none" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="1.5" d="M3 3h2l.4 2M7 13h10l4-8H5.4" />
              <circle cx="10" cy="19" r="1" />
              <circle cx="18" cy="19" r="1" />
            </svg>
            <span className="sr-only">Cart</span>
            <span className="ml-1 inline-block rounded-full bg-amber-300 px-2 py-0.5 text-xs font-medium text-slate-900">{cart.totalItems}</span>
          </Link>

          {session ? (
            <div ref={ref} className="relative">
              <button onClick={() => setOpen((v) => !v)} className="rounded-full px-3 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50">
                {session.user?.name ?? "User"}
              </button>
              {open && (
                <div className="absolute right-0 z-20 mt-2 w-44 rounded-2xl border border-slate-100 bg-white shadow-lg">
                  <Link href="/profile" className="block w-full px-4 py-3 text-left text-sm text-slate-700 hover:bg-slate-50">Edit profile</Link>
                  <button
                    onClick={() => signOut()}
                    className="w-full px-4 py-3 text-left text-sm text-slate-700 hover:bg-slate-50"
                  >
                    Logout
                  </button>
                </div>
              )}
            </div>
          ) : (
            <button onClick={() => signIn("keycloak")} className="rounded-full bg-slate-900 px-4 py-2 text-sm font-semibold text-white">Sign in</button>
          )}
        </div>
      </div>
    </header>
  );
}
