"use client";

import { useEffect, useState } from "react";
import { useFederatedLogout } from "@/hooks/useFederatedLogout";
import { signIn, useSession } from "next-auth/react";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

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

type InventoryItem = {
  id: number; // This is the inventory record's ID
  quantity: number;
  pricePerPiecePerDay: number;
  boardGameId: number;
};

type InventoryCardData = BoardGame & {
  inventoryId: number;
  quantity: number;
  pricePerPiecePerDay: number;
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
  const [inventoryCards, setInventoryCards] = useState<InventoryCardData[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadData() {
      setLoading(true);
      setError(null);

      try {
        // 1. Fetch all inventory items
        const inventoryResponse = await fetch(`${BACKEND_URL}/inventory`, { signal: controller.signal });
        if (!inventoryResponse.ok) {
          throw new Error(`Could not load inventory (${inventoryResponse.status})`);
        }
        const inventoryData = await inventoryResponse.json();
        const allInventory: InventoryItem[] = Array.isArray(inventoryData) ? inventoryData : inventoryData.content || [];

        if (allInventory.length === 0) {
          setInventoryCards([]);
          setLoading(false);
          return;
        }

        // 2. For each inventory item, create a promise to fetch its game details.
        // This is an N+1 query pattern, which can be slow for large inventories.
        // A better backend would support fetching multiple games by ID in one request.
        const gameDetailPromises = allInventory.map((item) =>
          fetch(`${BACKEND_URL}/games/${item.boardGameId}`, { signal: controller.signal })
            .then((res) => {
              if (!res.ok) {
                console.error(`Failed to fetch game ${item.boardGameId}: ${res.status}`);
                return null; // Return null for failed requests to not break the whole page
              }
              return res.json();
            })
            .then((gameData) => (gameData ? { ...gameData, inventoryData: item } : null))
        );

        const resolvedItems = await Promise.all(gameDetailPromises);

        // 3. Filter out failed fetches and map to the final card structure
        const mergedCards = resolvedItems
          .filter((item): item is BoardGame & { inventoryData: InventoryItem } => item !== null)
          .map((resolved) => ({
            ...resolved,
            inventoryId: resolved.inventoryData.id,
            quantity: resolved.inventoryData.quantity,
            pricePerPiecePerDay: resolved.inventoryData.pricePerPiecePerDay,
          }));

        setInventoryCards(mergedCards);
      } catch (err) {
        if (!(err instanceof DOMException && err.name === "AbortError")) {
          setError(err instanceof Error ? err.message : "Unknown error");
        }
      } finally {
        setLoading(false);
      }
    }

    loadData();

    return () => controller.abort();
  }, []);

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
              <a href="/admin" className="hover:text-slate-900">Admin Panel</a>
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
              {!loading ? `${inventoryCards.length} games available` : "Loading inventory..."}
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
                {inventoryCards.slice(0, 6).map((card) => (
                  <div key={card.inventoryId} className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
                    <div className="h-40 rounded-3xl bg-slate-200" />
                    <div className="mt-4 space-y-2">
                      <div className="text-lg font-semibold text-slate-900">{card.name}</div>
                      <div className="text-sm text-slate-600">{card.pricePerPiecePerDay} CZK / day</div>
                      <div className="text-sm text-slate-500">In Stock: {card.quantity}</div>
                    </div>
                    <button
                      className={`mt-5 w-full rounded-3xl px-4 py-3 text-sm font-semibold transition ${
                        card.quantity === 0
                          ? "border border-slate-300 bg-white text-slate-400"
                          : "bg-amber-300 text-slate-900 hover:bg-amber-400"
                      }`}
                      disabled={card.quantity === 0}
                    >
                      {card.quantity > 0 ? "RENT GAME" : "OUT OF STOCK"}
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
