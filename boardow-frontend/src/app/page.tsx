"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useCart } from "@/components/providers/CartProvider";
import { useFederatedLogout } from "@/hooks/useFederatedLogout";
import { signIn, useSession } from "next-auth/react";
import Toast from "@/components/Toast";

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
  availableStock?: number;
  pricePerPiecePerDay: number;
  category?: string;
};

type Bestseller = {
  id: number;
  name: string;
  rentalCount: number;
};

type InventoryApiItem = {
  id?: number;
  boardGameId?: number;
  boardGameName?: string;
  quantity?: number;
  availableStock?: number;
  pricePerPiecePerDay?: number | string;
  category?: string;
};

type InventoryPageResponse = {
  content?: InventoryApiItem[];
  totalPages?: number;
  totalElements?: number;
};

type BestsellerApiItem = {
  id?: number | string;
  name?: string;
  rentalCount?: number | string;
};

const placeholderFilters = ["Strategy", "Party", "Family", "Cooperative", "Card Game"];

export default function Home() {
  const { data: session } = useSession();
  const signOut = useFederatedLogout();
  const { addItem, items: cartItems } = useCart();
  const [inventoryCards, setInventoryCards] = useState<InventoryCardData[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [currentPage, setCurrentPage] = useState(0);
  const PAGE_SIZE = 6;
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const [bestSellers, setBestSellers] = useState<Bestseller[]>([]);
    const [availableCategories, setAvailableCategories] = useState<string[]>([]);
    const [selectedCategories, setSelectedCategories] = useState<string[]>([]);
    const [searchQuery, setSearchQuery] = useState<string>("");
    const [debouncedSearch, setDebouncedSearch] = useState<string>("");
    const [toastOpen, setToastOpen] = useState(false);
    const [toastMessage, setToastMessage] = useState("");

    // cache categories for 1h
    const CAT_CACHE_KEY = "boardow.categories.v1";
    const CAT_TTL = 60 * 60 * 1000;

    function readCatCache() {
      try {
        const raw = localStorage.getItem(CAT_CACHE_KEY);
        if (!raw) return null;
        const parsed = JSON.parse(raw);
        if (parsed?.expires && Date.now() > parsed.expires) { localStorage.removeItem(CAT_CACHE_KEY); return null; }
        return parsed.value;
      } catch (e) { return null; }
    }

    function writeCatCache(val: any) {
      try { localStorage.setItem(CAT_CACHE_KEY, JSON.stringify({ value: val, expires: Date.now() + CAT_TTL })); } catch (e) { }
    }
  const [trendingLoading, setTrendingLoading] = useState(true);
  const [trendingError, setTrendingError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadData() {
      setLoading(true);
      setError(null);

      try {
        const params = new URLSearchParams({ page: String(currentPage), size: String(PAGE_SIZE) });
        if (selectedCategories.length > 0) {
          // pass selected categories as comma-separated list for server-side OR matching
          params.append("category", selectedCategories.join(","));
        }
        if (debouncedSearch && debouncedSearch.length > 0) {
          params.append("search", debouncedSearch);
        }

        const inventoryResponse = await fetch(`${BACKEND_URL}/inventory?${params.toString()}`, { signal: controller.signal });
        if (!inventoryResponse.ok) {
          throw new Error(`Could not load inventory (${inventoryResponse.status})`);
        }

        const inventoryPage = (await inventoryResponse.json()) as InventoryPageResponse;
        const content = Array.isArray(inventoryPage.content) ? inventoryPage.content : [];

        const mergedCards: InventoryCardData[] = content.map((rec) => ({
          id: Number(rec.boardGameId ?? 0),
          name: rec.boardGameName ?? "Unknown",
          inventoryId: Number(rec.id ?? 0),
          quantity: Number(rec.quantity ?? 0),
          availableStock: Number((rec as any).availableStock ?? rec.quantity ?? 0),
          pricePerPiecePerDay: Number(rec.pricePerPiecePerDay ?? 0),
          category: (rec as any).category ?? "",
        }));

        setInventoryCards(mergedCards);
        const total = Number(inventoryPage.totalPages ?? Math.ceil((inventoryPage.totalElements || mergedCards.length) / PAGE_SIZE));
        setTotalPages(Math.max(1, total));
        setTotalItems(Number(inventoryPage.totalElements ?? mergedCards.length));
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
  }, [currentPage, selectedCategories, debouncedSearch]);

  useEffect(() => {
    setCurrentPage(0);
  }, [selectedCategories, debouncedSearch]);

  // debounce search input to avoid spamming backend
  useEffect(() => {
    const id = setTimeout(() => setDebouncedSearch(searchQuery.trim()), 300);
    return () => clearTimeout(id);
  }, [searchQuery]);

  // load available categories on mount
  useEffect(() => {
    const c = readCatCache();
    if (c && Array.isArray(c)) { setAvailableCategories(c); return; }
    let aborted = false;
    (async () => {
      const endpoints = [
        `/api/inventory-categories`, // server-side proxy (preferred)
        `${BACKEND_URL}/inventory/categories`,
        `/inventory/categories`,
        `${BACKEND_URL.replace(/\/+$/, '')}/inventory/categories`,
      ];
      // try backend on same host at port 8080 (useful for local dev without NEXT_PUBLIC_BACKEND_URL)
      try {
        if (typeof window !== "undefined") {
          const host = window.location.hostname;
          const proto = window.location.protocol;
          endpoints.push(`${proto}//${host}:8080/inventory/categories`);
        }
      } catch (e) {
        // ignore
      }
      for (const ep of endpoints) {
        try {
          const r = await fetch(ep, { credentials: 'include' });
          if (!r.ok) {
            // try next
            // eslint-disable-next-line no-console
            console.warn('categories fetch failed', { endpoint: ep, status: r.status });
            continue;
          }
          const list = await r.json();
          if (aborted) return;
          if (Array.isArray(list)) {
            setAvailableCategories(list);
            writeCatCache(list);
          }
          return;
        } catch (e) {
          // eslint-disable-next-line no-console
          console.warn('categories fetch error', { endpoint: ep, err: e instanceof Error ? e.message : String(e) });
          continue;
        }
      }
    })();
    return () => { aborted = true; };
  }, []);

  useEffect(() => {
    const controller = new AbortController();

    async function loadBestSellers() {
      setTrendingLoading(true);
      setTrendingError(null);

      try {
        const response = await fetch(`${BACKEND_URL}/api/stats/bestsellers`, { signal: controller.signal });
        if (!response.ok) {
          throw new Error(`Could not load trending games (${response.status})`);
        }

        const data = (await response.json()) as unknown;
        const sellers = Array.isArray(data)
          ? data.slice(0, 10).map((item) => {
              const seller = item as BestsellerApiItem;
              return {
                id: Number(seller.id ?? 0),
                name: seller.name ?? "Unknown",
                rentalCount: Number(seller.rentalCount ?? 0),
              };
            })
          : [];

        setBestSellers(sellers);
      } catch (err) {
        if (!(err instanceof DOMException && err.name === "AbortError")) {
          setTrendingError(err instanceof Error ? err.message : "Unknown error");
        }
      } finally {
        setTrendingLoading(false);
      }
    }

    void loadBestSellers();
    return () => controller.abort();
  }, []);

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto flex min-h-screen max-w-[1400px] flex-col gap-6 px-4 py-6 sm:px-6 lg:px-8">
        <section className="rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
            <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
            <div>
              <h2 className="text-2xl font-semibold text-slate-900">TRENDING THIS WEEK</h2>
              <p className="text-sm text-slate-500">Top rented statistics and the board games people love right now.</p>
            </div>
            <div className="rounded-full bg-slate-100 px-4 py-2 text-sm text-slate-600">
              {!loading ? `${totalItems} games available` : "Loading inventory..."}
            </div>
          </div>

          <div className="mb-4 text-sm text-slate-500">
            {trendingLoading && "Loading trending games..."}
            {!trendingLoading && trendingError && `Unable to load trending games: ${trendingError}`}
            {!trendingLoading && !trendingError && bestSellers.length > 0 && "Top rentals for the week"}
            {!trendingLoading && !trendingError && bestSellers.length === 0 && "No trending games available yet."}
          </div>
          {trendingLoading ? (
            <div className="rounded-3xl border border-slate-200 bg-slate-50 p-5 text-center text-slate-500">Loading trending games...</div>
          ) : trendingError ? (
            <div className="rounded-3xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-700">Unable to load trending games: {trendingError}</div>
          ) : bestSellers.length === 0 ? (
            <div className="rounded-3xl border border-slate-200 bg-slate-50 p-5 text-slate-500">No trending games found.</div>
          ) : (
            <div className="grid gap-4 md:grid-cols-3">
              {bestSellers.slice(0, 3).map((item, idx) => (
                <div key={item.id} className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
                  <div className="text-sm font-semibold uppercase tracking-[0.24em] text-slate-500">{idx + 1}. Top rented</div>
                  <div className="mt-4 text-xl font-semibold text-slate-900">{item.name}</div>
                  <div className="mt-3 text-sm text-slate-600">Rented {item.rentalCount} times</div>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="grid gap-6 lg:grid-cols-[320px_1fr]">
          <aside className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
            <div>
              <div className="mb-3 text-xs font-semibold uppercase tracking-[0.24em] text-slate-500">Filters</div>
              <div className="space-y-4 rounded-3xl bg-slate-50 p-4">
                <div className="text-sm font-medium text-slate-900">Search</div>
                <div className="mt-3">
                  <input
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") {
                        setDebouncedSearch(searchQuery.trim());
                        setCurrentPage(0);
                      }
                    }}
                    placeholder="Search games by name"
                    aria-label="Search games"
                    className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-2 text-sm focus:outline-none"
                  />
                  <div className="mt-3 text-xs text-slate-500">Search is performed server-side.</div>
                </div>

                <div className="text-sm font-medium text-slate-900">Category</div>
                <div className="space-y-2 pt-3 text-sm text-slate-700">
                  {(availableCategories.length ? availableCategories : placeholderFilters).map((label) => (
                    <label key={label} className="flex items-center gap-3">
                      <input
                        type="checkbox"
                        checked={selectedCategories.includes(label)}
                        onChange={(e) => {
                          if (e.target.checked) setSelectedCategories((s) => [...s, label]);
                          else setSelectedCategories((s) => s.filter((x) => x !== label));
                        }}
                        className="h-4 w-4 rounded border-slate-300 text-slate-900 focus:ring-amber-400"
                      />
                      {label}
                    </label>
                  ))}
                </div>
              </div>
            </div>

            
          </aside>

          <div className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-2xl font-semibold text-slate-900">AVAILABLE INVENTORY</h2>
                <p className="text-sm text-slate-500">Browse games ready for rental with placeholders for pricing and stock.</p>
              </div>
              <div className="rounded-full bg-slate-100 px-4 py-2 text-sm text-slate-600">Page {currentPage + 1} of {totalPages}</div>
            </div>

            {loading ? (
              <div className="rounded-3xl border border-dashed border-slate-200 p-8 text-center text-slate-500">Loading inventory cards…</div>
            ) : error ? (
              <div className="rounded-3xl bg-rose-50 p-6 text-sm text-rose-700">{error}</div>
            ) : (
              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
                {inventoryCards.map((card) => (
                  <div key={card.inventoryId} className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
                    <Link href={`/game/${card.id}`} className="block">
                      <div className="h-40 rounded-3xl bg-slate-200" />
                      <div className="mt-4 space-y-2">
                        <div className="text-lg font-semibold text-slate-900 hover:underline">{card.name}</div>
                        <div className="text-sm text-slate-600">{card.pricePerPiecePerDay} CZK / day</div>
                        <div className="text-sm text-slate-500">{card.category || "Uncategorized"}</div>
                        <div className="text-sm text-slate-500">In Stock: {card.availableStock ?? card.quantity}</div>
                      </div>
                    </Link>
                        {(() => {
                          const inCart = cartItems.find((ci) => ci.inventoryId === card.inventoryId);
                          const inCartQty = inCart ? inCart.quantity : 0;
                          const available = card.availableStock ?? card.quantity ?? 0;
                          const atMax = inCartQty >= available;
                          return (
                            <button
                              onClick={() => {
                                  const ok = addItem({ inventoryId: card.inventoryId, boardGameId: card.id, name: card.name, pricePerPiecePerDay: card.pricePerPiecePerDay, maxStock: available });
                                  if (ok) {
                                    setToastMessage(`Added 1 × ${card.name} to cart`);
                                    setToastOpen(true);
                                  } else {
                                    // brief visual feedback when limit reached
                                    console.warn("Cannot add more than available stock.");
                                  }
                                }}
                              className={`mt-5 w-full rounded-3xl px-4 py-3 text-sm font-semibold transition ${
                                available === 0 || atMax
                                  ? "border border-slate-300 bg-white text-slate-400"
                                  : "bg-amber-300 text-slate-900 hover:bg-amber-400"
                              }`}
                              disabled={(card.availableStock ?? card.quantity) === 0 || atMax}
                            >
                              {available === 0 ? "OUT OF STOCK" : atMax ? "MAX IN CART" : "Add to cart"}
                            </button>
                          );
                        })()}
                  </div>
                ))}
              </div>
            )}

            <div className="mt-4 flex items-center justify-between rounded-3xl bg-slate-50 px-4 py-3 text-sm text-slate-600">
              <button
                onClick={() => setCurrentPage((p) => Math.max(0, p - 1))}
                disabled={currentPage <= 0}
                className="rounded-2xl border border-slate-200 bg-white px-4 py-2 font-semibold text-slate-900 disabled:opacity-50 disabled:cursor-not-allowed"
              >
                Prev
              </button>

              <div>Page {currentPage + 1} of {totalPages}</div>

              <button
                onClick={() => setCurrentPage((p) => Math.min(totalPages - 1, p + 1))}
                disabled={currentPage >= totalPages - 1}
                className="rounded-2xl border border-slate-200 bg-white px-4 py-2 font-semibold text-slate-900 disabled:opacity-50 disabled:cursor-not-allowed"
              >
                Next
              </button>
            </div>
          </div>
        </section>

        {/* footer removed per design request */}
        <Toast open={toastOpen} message={toastMessage} onClose={() => setToastOpen(false)} />
      </div>
    </main>
  );
}
