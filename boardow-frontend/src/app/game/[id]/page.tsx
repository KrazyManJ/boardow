"use client";

import { useEffect, useState } from "react";
import { useCart } from "@/components/providers/CartProvider";
import { useSession } from "next-auth/react";
import { useParams } from "next/navigation";
import Toast from "@/components/Toast";

const BACKEND_URL = process.env.NEXT_PUBLIC_BACKEND_URL || "/api/proxy";

export default function GamePage() {
  const params = useParams();
  const id = params?.id as string | undefined;
  const { data: session } = useSession();
  const [game, setGame] = useState<any | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [quantity, setQuantity] = useState<number>(1);
  const { addItem } = useCart();
  const [invPrice, setInvPrice] = useState<number | null>(null);
  const [invStock, setInvStock] = useState<number | null>(null);
  const [invRecordId, setInvRecordId] = useState<number | null>(null);
  const [imgError, setImgError] = useState(false);
  const [toastOpen, setToastOpen] = useState(false);
  const [toastMessage, setToastMessage] = useState("");
  useEffect(() => {
    // reset image error when the cover changes so retries can attempt to load
    setImgError(false);
  }, [game?.thumbnail, game?.detailsImage]);

  useEffect(() => {
    let mounted = true;
    const fetchGame = async () => {
      setLoading(true);
      setError(null);
      try {
        const numericId = Number(id);
        if (!Number.isFinite(numericId) || Number.isNaN(numericId)) {
          throw new Error(`Invalid game id: ${id}`);
        }

        const maybeAccess = (session as any)?.accessToken as string | undefined;
        const maybeId = (session as any)?.idToken as string | undefined;
        const token = maybeAccess ?? maybeId;
        const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
        const res = await fetch(`${BACKEND_URL}/games/${numericId}`, { headers, credentials: "include" });
        if (!res.ok) {
          const text = await res.text();
          throw new Error(`Failed to load game (${res.status})${text ? `: ${text}` : ''}`);
        }
        const data = await res.json();
        if (mounted) {
          setGame(data);
        }
      } catch (err: any) {
        if (mounted) setError(err.message ?? String(err));
      } finally {
        if (mounted) setLoading(false);
      }
    };
    void fetchGame();
    return () => {
      mounted = false;
    };
  }, [id, session]);

  // Clamp quantity when inventory changes
  useEffect(() => {
    const inventoryStock = (invStock ?? game?.stock ?? 0);
    if (inventoryStock <= 0) {
      setQuantity(0);
    } else if (quantity <= 0) {
      setQuantity(1);
    } else if (quantity > inventoryStock) {
      setQuantity(inventoryStock);
    }
  }, [game?.stock, invStock]);

  // Fetch inventory details by board game id
  useEffect(() => {
    const numericId = Number(id);
    if (!Number.isFinite(numericId) || Number.isNaN(numericId)) return;
    let mounted = true;
    const controller = new AbortController();
    (async () => {
      try {
        const res = await fetch(`${BACKEND_URL}/inventory/by-game/${numericId}`, { signal: controller.signal });
        if (!res.ok) return;
        const data = await res.json();
        if (!mounted) return;
        setInvRecordId(Number(data.id ?? null));
        setInvPrice(Number(data.pricePerPiecePerDay ?? data.pricePerPiece ?? 0));
        setInvStock(data.availableStock != null ? Number(data.availableStock) : Number(data.quantity ?? 0));
      } catch (e) {
        // ignore
      }
    })();
    return () => {
      mounted = false;
      controller.abort();
    };
  }, [id]);

  if (loading) return <div className="p-6">Loading...</div>;
  if (error) return <div className="p-6 text-rose-700">{error}</div>;
  if (!game) return <div className="p-6">Game not found</div>;

  const cover = game.thumbnail ?? game.detailsImage ?? null;
  const normalizedCover = cover
    ? (String(cover).startsWith('//')
        ? `https:${String(cover)}`
        : String(cover).startsWith('http')
        ? String(cover)
        : `https://${String(cover)}`)
    : null;
  const coverSrc = normalizedCover ? `/api/image-proxy?url=${encodeURIComponent(normalizedCover)}` : null;
  const title = `${game.name ?? 'Unknown'}${game.yearPublished ? ` (${game.yearPublished})` : ''}`;
  const categories = game.category ?? "";

  // Prefer inventory endpoint values when available
  const inventoryPrice = invPrice ?? (game.pricePerPiecePerDay ?? null);
  const inventoryStock = (invStock != null ? invStock : (game.stock ?? 0));
  const pricePerDay = inventoryPrice ? Number(inventoryPrice) : 0;

  return (
    <main className="min-h-screen bg-slate-100 text-slate-900">
      <div className="mx-auto flex min-h-screen max-w-[1400px] flex-col gap-6 px-4 py-6 sm:px-6 lg:px-8">
        <section className="space-y-6 rounded-[32px] border border-slate-200 bg-white p-6 shadow-sm">
          <div className="mb-4">
            <a href="/" className="text-sm text-slate-600">&lt;&lt; Back to Catalog</a>
          </div>

          <div className="grid gap-6 lg:grid-cols-[360px_1fr]">
            <div className="rounded-3xl border border-slate-200 bg-slate-50 p-5 shadow-sm">
              <div className="h-64 w-full overflow-hidden rounded-3xl bg-slate-200 flex items-center justify-center">
                {coverSrc && !imgError ? (
                  <img
                    src={coverSrc}
                    alt={game.name}
                    className="object-cover w-full h-full"
                    onError={(e) => {
                      // mark error to render fallback placeholder instead of broken icon
                      setImgError(true);
                      // log the broken URL for debugging
                      // eslint-disable-next-line no-console
                      console.warn('Failed to load image proxy:', (e.currentTarget as HTMLImageElement).src);
                    }}
                  />
                ) : (
                  <div className="flex flex-col items-center justify-center gap-2 text-sm text-slate-500">
                    <svg xmlns="http://www.w3.org/2000/svg" className="h-8 w-8 text-slate-400" viewBox="0 0 20 20" fill="currentColor" aria-hidden>
                      <path fillRule="evenodd" d="M4 3a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V7.414A2 2 0 0016.586 6L13 2.414A2 2 0 0011.586 2H4zM8 11l2 2 4-4 3 3v2H3v-3l5-4z" clipRule="evenodd" />
                    </svg>
                    <div>No image available</div>
                  </div>
                )}
              </div>
              <div className="mt-4 space-y-2">
                <div className="text-lg font-semibold text-slate-900">{game.name}</div>
                <div className="text-sm text-slate-600">{game.yearPublished ?? ''}</div>
                <div className="text-sm text-slate-500">In Stock: {inventoryStock}</div>
                <div className="text-sm text-slate-600">{categories}</div>
              </div>
            </div>

            <div className="space-y-6">
              <div>
                <h1 className="text-2xl font-semibold text-slate-900">{title}</h1>
                <div className="text-sm text-slate-600 mt-2">Players: {game.minPlayers ?? '-'} - {game.maxPlayers ?? '-'} | Playtime: {game.playingTime ?? '-'} | Age: {game.minAge ?? '-'}</div>
                <div className="text-sm text-slate-600 mt-1">Community Rating: {game.averageRating ?? '-'} / 10</div>
              </div>

              <div className="rounded-3xl bg-slate-50 p-4">
                <h3 className="text-sm font-semibold text-slate-700">DESCRIPTION:</h3>
                <p className="mt-2 text-sm text-slate-700">{game.description ?? 'No description available.'}</p>
              </div>

              <div className="grid gap-4 lg:grid-cols-[220px_1fr] items-start">
                <div className="rounded-3xl bg-slate-50 p-4">
                  <div className="text-sm text-slate-600">RENTAL INFO:</div>
                  <div className="mt-2 text-lg font-semibold">{pricePerDay ? `${pricePerDay} CZK / day` : '—'}</div>
                  <div className="text-sm text-slate-600 mt-1">In Stock: {inventoryStock}</div>
                </div>

                <div className="rounded-3xl bg-slate-50 p-4">
                  <div className="flex flex-col gap-3">
                    <label className="text-sm text-slate-600">Quantity</label>
                    <input
                      type="number"
                      min={1}
                      max={inventoryStock}
                      value={quantity}
                      onChange={(e) => setQuantity(Math.max(0, Math.min(inventoryStock, Number(e.target.value) || 0)))}
                      className="rounded-lg border px-3 py-2 w-32"
                    />

                    {(() => {
                      const atMax = inventoryStock > 0 ? (quantity >= inventoryStock) : false;
                      const disabled = inventoryStock <= 0 || quantity <= 0 || atMax;
                      return (
                        <button
                          onClick={() => {
                              const inventoryIdToUse = invRecordId ?? (game.inventoryId ?? null);
                              const ok = addItem({ inventoryId: inventoryIdToUse, boardGameId: game.id, name: game.name, pricePerPiecePerDay: Number(game.pricePerPiecePerDay ?? inventoryPrice ?? 0), maxStock: inventoryStock, quantity });
                              if (ok) {
                                setToastMessage(`Added ${quantity} × ${game.name} to cart`);
                                setToastOpen(true);
                              } else {
                                console.warn("Cannot add more than available stock.");
                              }
                            }}
                          className={`mt-5 w-full rounded-3xl px-4 py-3 text-sm font-semibold transition ${
                            disabled
                              ? "border border-slate-300 bg-white text-slate-400"
                              : "bg-amber-300 text-slate-900 hover:bg-amber-400"
                          }`}
                          disabled={disabled}
                        >
                          {inventoryStock === 0 ? "OUT OF STOCK" : atMax ? "MAX IN CART" : "Add to cart"}
                        </button>
                      );
                    })()}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>
        <Toast open={toastOpen} message={toastMessage} onClose={() => setToastOpen(false)} />
      </div>
    </main>
  );
}
