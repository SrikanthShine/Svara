import { useEffect, useState } from "react";
import { Trash2 } from "lucide-react";
import { apiClient } from "../../shared/api/client.js";
import { getApiErrorMessage } from "../auth/authApi.js";

export default function AdminSongsPage() {
  const [songs, setSongs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    let active = true;
    apiClient.get("/admin/songs")
      .then((response) => {
        if (active) setSongs(response.data.data);
      })
      .catch((requestError) => {
        if (active) setError(getApiErrorMessage(requestError, "Songs could not be loaded."));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  async function deleteSong(song) {
    const confirmation = `Permanently delete "${song.title}" by ${song.artistName}? This also removes its audio and cannot be undone.`;
    if (!window.confirm(confirmation)) return;

    setError("");
    setBusyId(song.id);
    try {
      await apiClient.delete(`/admin/songs/${song.id}`);
      setSongs((current) => current.filter((item) => item.id !== song.id));
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "The song could not be deleted."));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="mx-auto max-w-4xl animate-fade-in">
      <div className="mb-8">
        <p className="section-label">Administration</p>
        <h1 className="mt-2 text-3xl font-medium tracking-[-0.05em]">Manage songs</h1>
        <p className="mt-3 text-sm text-muted">
          Permanently delete songs and their stored audio. This cannot be undone.
        </p>
      </div>

      {error && <p className="mb-4 rounded-xl border border-red-300/20 bg-red-300/[0.06] p-4 text-sm text-red-200" role="alert">{error}</p>}
      {loading && <p className="text-sm text-muted" role="status">Loading songs…</p>}
      {!loading && !error && songs.length === 0 && (
        <p className="rounded-xl border border-white/[0.07] bg-panel p-5 text-sm text-muted">There are no songs to manage.</p>
      )}
      <div className="space-y-3">
        {songs.map((song) => (
          <article key={song.id} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-white/[0.07] bg-panel p-5">
            <div className="min-w-0">
              <h2 className="truncate font-medium">{song.title}</h2>
              <p className="mt-1 text-sm text-muted">{song.artistName} · {song.status.toLowerCase()}</p>
            </div>
            <button
              type="button"
              className="inline-flex items-center gap-2 rounded-full border border-red-300/30 px-4 py-2 text-xs text-red-200 hover:bg-red-300/[0.08] disabled:cursor-not-allowed disabled:opacity-50"
              disabled={busyId === song.id}
              onClick={() => deleteSong(song)}
            >
              <Trash2 size={14} aria-hidden="true" />
              {busyId === song.id ? "Deleting…" : "Delete permanently"}
            </button>
          </article>
        ))}
      </div>
    </div>
  );
}
