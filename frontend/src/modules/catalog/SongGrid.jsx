import { useEffect, useState } from "react";
import { Disc3, Play } from "lucide-react";
import { fetchSongs } from "./songApi.js";
import { usePlayerStore } from "../player/playerStore.js";

function formatDuration(seconds) {
  if (!seconds) return "Duration on play";
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
}

export default function SongGrid({ heading = "Available to stream", search = "" }) {
  const [songs, setSongs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const playSong = usePlayerStore((state) => state.playSong);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");
    fetchSongs({ search })
      .then((page) => {
        if (active) setSongs(page.items);
      })
      .catch(() => {
        if (active) setError("The music catalog could not be loaded. Please try again.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [search]);

  return (
    <section aria-labelledby="catalog-heading">
      <div className="mb-5 flex items-end justify-between gap-4">
        <div>
          <p className="section-label">Licensed catalog</p>
          <h2 id="catalog-heading" className="mt-2 text-2xl font-medium tracking-[-0.04em]">
            {heading}
          </h2>
        </div>
        <span className="text-xs text-muted">{songs.length} tracks</span>
      </div>

      {loading && <p className="py-8 text-sm text-muted" role="status">Loading songs…</p>}
      {error && <p className="rounded-xl border border-red-300/20 bg-red-300/[0.06] p-4 text-sm text-red-200" role="alert">{error}</p>}
      {!loading && !error && songs.length === 0 && (
        <p className="rounded-xl border border-white/[0.07] bg-panel p-5 text-sm text-muted">
          No songs are available yet.
        </p>
      )}

      {!loading && !error && songs.length > 0 && (
        <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          {songs.map((song) => (
            <article
              key={song.id}
              className="flex min-w-0 items-center gap-4 rounded-2xl border border-white/[0.07] bg-panel p-4 transition-colors hover:border-white/[0.14]"
            >
              <div className="grid size-12 shrink-0 place-items-center rounded-xl bg-accent/[0.09] text-accent">
                <Disc3 size={22} aria-hidden="true" />
              </div>
              <div className="min-w-0 flex-1">
                <h3 className="truncate text-sm font-medium">{song.title}</h3>
                <p className="mt-1 truncate text-xs text-muted">{song.artistName}</p>
                <p className="mt-2 truncate text-[11px] text-white/45">
                  {song.genre} · {song.language} · {formatDuration(song.durationSeconds)}
                </p>
                <a
                  className="mt-1 inline-block text-[11px] text-accent/80 underline decoration-white/20 underline-offset-2 hover:text-accent"
                  href={song.licenseProofUrl}
                  target="_blank"
                  rel="noreferrer"
                >
                  {song.licenseType.replaceAll("_", " ")} · source &amp; rights
                </a>
              </div>
              <button
                type="button"
                className="grid size-10 shrink-0 place-items-center rounded-full bg-accent text-ink transition-transform hover:scale-105"
                aria-label={`Play ${song.title}`}
                onClick={() => playSong(song, songs)}
              >
                <Play size={16} fill="currentColor" aria-hidden="true" />
              </button>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
