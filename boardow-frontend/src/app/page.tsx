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

export default function Home() {
  const { data: session } = useSession();
  const signOut = useFederatedLogout();
  const [games, setGames] = useState<BoardGame[]>([]);
  const [selectedGame, setSelectedGame] = useState<BoardGame | null>(null);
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

  async function handleSelectGame(gameId: number) {
    setSelectedGame(null);
    setError(null);

    try {
      const response = await fetch(`${BACKEND_URL}/games/${gameId}`);
      if (!response.ok) {
        throw new Error(`Could not load game details (${response.status})`);
      }
      const data: BoardGame = await response.json();
      setSelectedGame(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unknown error");
    }
  }

  return (
    <main className="min-h-screen bg-slate-50 p-4 text-slate-900">
      <header className="mb-6 flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white px-4 py-4 shadow-sm">
        <div className="flex flex-wrap items-center gap-3">
          <button
            onClick={() => signIn("keycloak")}
            className="rounded-full bg-amber-300 px-4 py-2 text-sm font-semibold text-slate-900 transition hover:bg-amber-400"
          >
            Login
          </button>
          {session && (
            <button
              onClick={() => signOut()}
              className="rounded-full bg-red-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-red-600"
            >
              Logout
            </button>
          )}
        </div>

        <div className="text-sm text-slate-600">
          {session?.user?.name ? `Logged in as ${session.user.name}` : "Not logged in"}
        </div>
      </header>

      <section className="grid gap-4 xl:grid-cols-[360px_1fr]">
        <aside className="rounded-3xl bg-white p-4 shadow-sm">
          <div className="mb-4 flex flex-wrap items-start justify-between gap-3 border-b pb-3">
            <div>
              <h1 className="text-xl font-semibold">Board games</h1>
              <p className="text-sm text-slate-500">Available without login • showing first 10 games</p>
            </div>
            <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-600">
              {games.length} items
            </span>
          </div>

          {loading ? (
            <div className="rounded-2xl bg-slate-50 p-6 text-center text-slate-500">Loading games…</div>
          ) : error ? (
            <div className="rounded-2xl bg-rose-50 p-6 text-sm text-rose-700">{error}</div>
          ) : (
            <ul className="space-y-2">
              {games.map((game) => {
                const isActive = selectedGame?.id === game.id;
                return (
                  <li key={game.id}>
                    <button
                      type="button"
                      onClick={() => handleSelectGame(game.id)}
                      className={`w-full rounded-2xl border p-4 text-left transition ${
                        isActive
                          ? "border-amber-400 bg-amber-50 shadow-sm"
                          : "border-slate-200 bg-white hover:border-slate-300 hover:bg-slate-50"
                      }`}
                    >
                      <div className="font-semibold text-slate-900">{game.name}</div>
                      <div className="mt-1 flex flex-wrap gap-2 text-xs text-slate-500">
                        {game.playingTime && <span>{game.playingTime}</span>}
                        {game.yearPublished && <span>{game.yearPublished}</span>}
                        {game.minPlayers && game.maxPlayers && <span>{game.minPlayers}-{game.maxPlayers} players</span>}
                      </div>
                    </button>
                  </li>
                );
              })}
            </ul>
          )}
        </aside>

        <article className="rounded-3xl bg-white p-4 shadow-sm">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3 border-b pb-3">
            <div>
              <h2 className="text-xl font-semibold">Game details</h2>
              <p className="text-sm text-slate-500">Click a game from the list to see its details.</p>
            </div>
            {selectedGame && (
              <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-600">
                ID {selectedGame.id}
              </span>
            )}
          </div>

          {error && !loading && (
            <div className="rounded-2xl bg-rose-50 p-6 text-sm text-rose-700">{error}</div>
          )}

          {!selectedGame ? (
            <div className="rounded-3xl border border-dashed border-slate-200 p-10 text-center text-slate-500">
              No game selected yet.
            </div>
          ) : (
            <div className="space-y-4">
              {selectedGame.thumbnail ? (
                <img
                  src={selectedGame.thumbnail}
                  alt={selectedGame.name}
                  className="h-56 w-full rounded-3xl object-cover shadow-sm"
                />
              ) : (
                <div className="flex h-56 items-center justify-center rounded-3xl bg-slate-100 text-slate-400">
                  No thumbnail available
                </div>
              )}

              <div className="space-y-3">
                <p className="text-base leading-7 text-slate-700">{selectedGame.description || "No description available."}</p>

                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                  {selectedGame.minPlayers && selectedGame.maxPlayers && (
                    <div className="rounded-3xl bg-slate-50 p-4 text-sm text-slate-700">
                      <div className="text-xs uppercase tracking-[0.2em] text-slate-500">Players</div>
                      <div className="mt-2 text-lg font-semibold">{selectedGame.minPlayers}–{selectedGame.maxPlayers}</div>
                    </div>
                  )}
                  {selectedGame.playingTime && (
                    <div className="rounded-3xl bg-slate-50 p-4 text-sm text-slate-700">
                      <div className="text-xs uppercase tracking-[0.2em] text-slate-500">Playing time</div>
                      <div className="mt-2 text-lg font-semibold">{selectedGame.playingTime}</div>
                    </div>
                  )}
                  {selectedGame.averageRating && (
                    <div className="rounded-3xl bg-slate-50 p-4 text-sm text-slate-700">
                      <div className="text-xs uppercase tracking-[0.2em] text-slate-500">Rating</div>
                      <div className="mt-2 text-lg font-semibold">{selectedGame.averageRating}</div>
                    </div>
                  )}
                  {selectedGame.yearPublished && (
                    <div className="rounded-3xl bg-slate-50 p-4 text-sm text-slate-700">
                      <div className="text-xs uppercase tracking-[0.2em] text-slate-500">Published</div>
                      <div className="mt-2 text-lg font-semibold">{selectedGame.yearPublished}</div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}
        </article>
      </section>
    </main>
  );
}
