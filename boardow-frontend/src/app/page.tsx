"use client";

import { useEffect, useState } from "react";
import { useFederatedLogout } from "@/hooks/useFederatedLogout";
import { signIn, useSession } from "next-auth/react";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL ?? "http://localhost:8080";

type BoardGame = {
  id: number;
  name: string;
  thumbnail?: string;
  description?: string;
  minPlayers?: string;
  maxPlayers?: string;
  playingTime?: string;
  yearPublished?: string;
  averageRating?: string;
};

const trendingItems = [
  { rank: 1, name: "Gloomhaven", rented: 42 },
  { rank: 2, name: "Wingspan", rented: 38 },
  { rank: 3, name: "Catan", rented: 35 },
];

const placeholderFilters = ["Strategy", "Party", "Family", "Cooperative", "Card Game"];

export default function Home() {
  const { data: session } = useSession();
  const signOut = useFederatedLogout();
  const [games, setGames] = useState<BoardGame[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadGames() {
      setLoading(true);
      setError(null);

      try {
        const response = await fetch(`${BACKEND_URL}/games?page=0&size=10`, {
          signal: controller.signal,
        });

        if (!response.ok) {
          throw new Error(`Could not load games (${response.status})`);
        }

        const data: BoardGame[] = await response.json();
        setGames(data);
      } catch (err) {
        if (!(err instanceof DOMException && err.name === "AbortError")) {
          setError(err instanceof Error ? err.message : "Unknown error");
        }
      } finally {
        setLoading(false);
      }
    }

    loadGames();

    return () => controller.abort();
  }, []);

  const inventoryCards = games.length
    ? games.slice(0, 6).map((game, index) => ({
        ...game,
        price: `${45 + index * 10} CZK / day`,
        stock: (index % 4) + 1,
        status: index % 4 === 2 ? "OUT OF STOCK" : "RENT GAME",
      }))
    : [
        { id: 1, name: "Ticket to Ride", price: "50 CZK / day", stock: 3, status: "RENT GAME" },
        { id: 2, name: "Scythe", price: "80 CZK / day", stock: 1, status: "RENT GAME" },
        { id: 3, name: "Root", price: "70 CZK / day", stock: 5, status: "RENT GAME" },
        { id: 4, name: "Azul", price: "45 CZK / day", stock: 2, status: "RENT GAME" },
        { id: 5, name: "Terraforming M.", price: "60 CZK / day", stock: 0, status: "OUT OF STOCK" },
        { id: 6, name: "Brass", price: "90 CZK / day", stock: 2, status: "RENT GAME" },
      ];

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto flex min-h-screen max-w-[1400px] flex-col gap-6 px-4 py-6 sm:px-6 lg:px-8">
        <header className="rounded-[32px] border border-slate-200 bg-white px-6 py-5 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-4">
              <div className="flex h-14 w-14 items-center justify-center rounded-3xl bg-amber-300 text-xl font-bold text-slate-900">B</div>
              <div>
                <div className="text-lg font-semibold text-slate-900">BOARDOW</div>
                <div className="text-sm text-slate-500">Board game rentals</div>
              </div>
            </div>

            <nav className="flex flex-wrap items-center gap-4 text-sm font-medium text-slate-600">
              <a href="#home" className="hover:text-slate-900">Home</a>
              <a href="#rentals" className="hover:text-slate-900">My Rentals</a>
              <a href="#admin" className="hover:text-slate-900">Admin Panel</a>
            </nav>

            <div className="flex items-center gap-3">
              <button
                onClick={() => signIn("keycloak")}
                className="rounded-full bg-slate-900 px-5 py-2 text-sm font-semibold text-white transition hover:bg-slate-700"
              >
                Login / OAuth
              </button>
              {session && (
                <button
                  onClick={() => signOut()}
                  className="rounded-full border border-slate-200 bg-white px-5 py-2 text-sm font-semibold text-slate-900 transition hover:bg-slate-50"
                >
                  Logout
                </button>
              )}
            </div>
          </div>
        </header>

        <section className="rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
          <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
            <div>
              <h2 className="text-2xl font-semibold text-slate-900">TRENDING THIS WEEK</h2>
              <p className="text-sm text-slate-500">Top rented statistics and the board games people love right now.</p>
            </div>
            <div className="rounded-full bg-slate-100 px-4 py-2 text-sm text-slate-600">
              {!loading ? `${games.length} games available` : "Loading inventory..."}
            </div>
          </div>

          <div className="grid gap-4 md:grid-cols-3">
            {trendingItems.map((item) => (
              <div key={item.rank} className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
                <div className="text-sm font-semibold uppercase tracking-[0.24em] text-slate-500">{item.rank}. Top rented</div>
                <div className="mt-4 text-xl font-semibold text-slate-900">{item.name}</div>
                <div className="mt-3 text-sm text-slate-600">Rented {item.rented} times</div>
              </div>
            ))}
          </div>
        </section>

        <section className="grid gap-6 lg:grid-cols-[320px_1fr]">
          <aside className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
            <div>
              <div className="mb-3 text-xs font-semibold uppercase tracking-[0.24em] text-slate-500">Filters</div>
              <div className="space-y-4 rounded-3xl bg-slate-50 p-4">
                <div className="text-sm font-medium text-slate-900">Category</div>
                <div className="space-y-2 pt-3 text-sm text-slate-700">
                  {placeholderFilters.map((label) => (
                    <label key={label} className="flex items-center gap-3">
                      <input type="checkbox" className="h-4 w-4 rounded border-slate-300 text-slate-900 focus:ring-amber-400" />
                      {label}
                    </label>
                  ))}
                </div>
              </div>
            </div>

            <div className="rounded-3xl bg-slate-50 p-4">
              <div className="text-sm font-medium text-slate-900">Players</div>
              <div className="mt-4 grid gap-3 text-sm text-slate-700">
                <div className="rounded-3xl bg-white px-4 py-3 shadow-sm">2</div>
                <div className="rounded-3xl bg-white px-4 py-3 shadow-sm">to</div>
                <div className="rounded-3xl bg-white px-4 py-3 shadow-sm">4</div>
              </div>
            </div>

            <button className="w-full rounded-3xl bg-slate-900 px-5 py-3 text-sm font-semibold text-white transition hover:bg-slate-700">
              Apply
            </button>
          </aside>

          <div className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-2xl font-semibold text-slate-900">AVAILABLE INVENTORY</h2>
                <p className="text-sm text-slate-500">Browse games ready for rental with placeholders for pricing and stock.</p>
              </div>
              <div className="rounded-full bg-slate-100 px-4 py-2 text-sm text-slate-600">Page 1 of 12</div>
            </div>

            {loading ? (
              <div className="rounded-3xl border border-dashed border-slate-200 p-8 text-center text-slate-500">Loading inventory cards…</div>
            ) : error ? (
              <div className="rounded-3xl bg-rose-50 p-6 text-sm text-rose-700">{error}</div>
            ) : (
              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
                {inventoryCards.map((card) => (
                  <div key={card.id} className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
                    <div className="h-40 rounded-3xl bg-slate-200" />
                    <div className="mt-4 space-y-2">
                      <div className="text-lg font-semibold text-slate-900">{card.name}</div>
                      <div className="text-sm text-slate-600">{card.price}</div>
                      <div className="text-sm text-slate-500">In Stock: {card.stock}</div>
                    </div>
                    <button
                      className={`mt-5 w-full rounded-3xl px-4 py-3 text-sm font-semibold transition ${
                        card.status === "OUT OF STOCK"
                          ? "border border-slate-300 bg-white text-slate-400"
                          : "bg-amber-300 text-slate-900 hover:bg-amber-400"
                      }`}
                      disabled={card.status === "OUT OF STOCK"}
                    >
                      {card.status}
                    </button>
                  </div>
                ))}
              </div>
            )}

            <div className="mt-4 flex items-center justify-between rounded-3xl bg-slate-50 px-4 py-3 text-sm text-slate-600">
              <button className="rounded-2xl border border-slate-200 bg-white px-4 py-2 font-semibold text-slate-900">Prev</button>
              <div>Page 1 of 12</div>
              <button className="rounded-2xl border border-slate-200 bg-white px-4 py-2 font-semibold text-slate-900">Next</button>
            </div>
          </div>
        </section>

        <footer className="rounded-[32px] border border-slate-200 bg-white px-6 py-5 text-sm text-slate-500 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>(c) 2026 Boardow Project</div>
            <div className="flex flex-wrap items-center gap-4">
              <a href="#api-docs" className="hover:text-slate-900">API Docs</a>
              <span>Powered by Spring & Keycloak</span>
            </div>
          </div>
        </footer>
      </div>
    </main>
  );
}
