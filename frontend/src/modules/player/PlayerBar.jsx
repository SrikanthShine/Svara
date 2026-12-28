import { ListMusic, Pause, Play, SkipBack, SkipForward, Volume2 } from "lucide-react";
import { useEffect, useRef } from "react";
import { getStreamUrl } from "../catalog/songApi.js";
import { usePlayerStore } from "./playerStore.js";

function formatTime(seconds) {
  if (!Number.isFinite(seconds)) return "0:00";
  const minutes = Math.floor(seconds / 60);
  return `${minutes}:${String(Math.floor(seconds % 60)).padStart(2, "0")}`;
}

export default function PlayerBar() {
  const audioRef = useRef(null);
  const currentSong = usePlayerStore((state) => state.currentSong);
  const isPlaying = usePlayerStore((state) => state.isPlaying);
  const currentTime = usePlayerStore((state) => state.currentTime);
  const duration = usePlayerStore((state) => state.duration);
  const volume = usePlayerStore((state) => state.volume);
  const error = usePlayerStore((state) => state.error);
  const togglePlayback = usePlayerStore((state) => state.togglePlayback);
  const previousTrack = usePlayerStore((state) => state.previousTrack);
  const nextTrack = usePlayerStore((state) => state.nextTrack);
  const setPlaying = usePlayerStore((state) => state.setPlaying);
  const setCurrentTime = usePlayerStore((state) => state.setCurrentTime);
  const setDuration = usePlayerStore((state) => state.setDuration);
  const setVolume = usePlayerStore((state) => state.setVolume);
  const setError = usePlayerStore((state) => state.setError);

  useEffect(() => {
    const audio = audioRef.current;
    if (!audio || !currentSong) return;

    audio.src = getStreamUrl(currentSong);
    audio.load();
    if (isPlaying) {
      audio.play().catch(() => {
        setPlaying(false);
        setError("Playback could not start. Try playing this track again.");
      });
    } else {
      audio.pause();
    }
  }, [currentSong, isPlaying, setError, setPlaying]);

  useEffect(() => {
    if (audioRef.current) audioRef.current.volume = volume;
  }, [volume]);

  useEffect(() => {
    const audio = audioRef.current;
    if (audio && Number.isFinite(audio.duration) && Math.abs(audio.currentTime - currentTime) > 0.25) {
      audio.currentTime = currentTime;
    }
  }, [currentTime]);

  function seek(event) {
    const nextTime = Number(event.target.value);
    if (audioRef.current) audioRef.current.currentTime = nextTime;
    setCurrentTime(nextTime);
  }

  return (
    <footer className="fixed inset-x-0 bottom-0 z-40 border-t border-white/[0.09] bg-[#101115]/95 px-4 pb-[max(0.75rem,env(safe-area-inset-bottom))] pt-3 backdrop-blur-2xl sm:px-7">
      <audio
        ref={audioRef}
        preload="metadata"
        onTimeUpdate={(event) => setCurrentTime(event.currentTarget.currentTime)}
        onLoadedMetadata={(event) => setDuration(event.currentTarget.duration)}
        onEnded={nextTrack}
        onError={() => {
          if (currentSong) {
            setPlaying(false);
            setError("This track is temporarily unavailable from its audio host.");
          }
        }}
        onPlay={() => setPlaying(true)}
        onPause={() => setPlaying(false)}
      />
      <div className="mx-auto flex max-w-[1500px] items-center justify-between gap-3">
        <div className="flex min-w-0 flex-1 items-center gap-3 sm:flex-[0_1_280px]">
          <div className="grid size-11 shrink-0 place-items-center rounded-lg border border-white/[0.07] bg-white/[0.035] text-white/25">
            <ListMusic size={19} aria-hidden="true" />
          </div>
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-white/85">
              {currentSong?.title || "Nothing playing"}
            </p>
            <p className="mt-0.5 truncate text-xs text-muted">
              {currentSong?.artistName || "Choose a song to start listening"}
            </p>
          </div>
        </div>

        <div className="flex flex-col items-center gap-2 sm:flex-1">
          <div className="flex items-center gap-3">
            <button
              type="button"
              className="grid size-8 place-items-center text-white/60 hover:text-white disabled:cursor-not-allowed disabled:opacity-30"
              aria-label="Previous track"
              disabled={!currentSong}
              onClick={previousTrack}
            >
              <SkipBack size={17} fill="currentColor" />
            </button>
            <button
              type="button"
              className="grid size-9 place-items-center rounded-full bg-white text-ink disabled:cursor-not-allowed disabled:opacity-40"
              aria-label={isPlaying ? "Pause" : "Play"}
              disabled={!currentSong}
              onClick={togglePlayback}
            >
              {isPlaying ? <Pause size={16} fill="currentColor" /> : <Play size={16} fill="currentColor" />}
            </button>
            <button
              type="button"
              className="grid size-8 place-items-center text-white/60 hover:text-white disabled:cursor-not-allowed disabled:opacity-30"
              aria-label="Next track"
              disabled={!currentSong}
              onClick={nextTrack}
            >
              <SkipForward size={17} fill="currentColor" />
            </button>
          </div>
          <div className="hidden w-full max-w-md items-center gap-3 sm:flex">
            <span className="font-mono text-[10px] text-muted">{formatTime(currentTime)}</span>
            <input
              className="h-1 flex-1 cursor-pointer accent-accent disabled:cursor-not-allowed"
              type="range"
              min="0"
              max={Math.max(duration, 1)}
              step="0.1"
              value={Math.min(currentTime, duration || 0)}
              aria-label="Playback position"
              disabled={!currentSong || !duration}
              onChange={seek}
            />
            <span className="font-mono text-[10px] text-muted">{formatTime(duration)}</span>
          </div>
        </div>

        <div className="hidden flex-1 items-center justify-end gap-3 sm:flex sm:flex-[0_1_280px]">
          <Volume2 size={17} className="text-muted" aria-hidden="true" />
          <input
            className="h-1 w-24 cursor-pointer accent-accent"
            type="range"
            min="0"
            max="1"
            step="0.01"
            value={volume}
            aria-label="Volume"
            onChange={(event) => setVolume(Number(event.target.value))}
          />
        </div>
      </div>
      {error && <p className="mx-auto mt-2 max-w-[1500px] text-xs text-amber-200" role="alert">{error}</p>}
    </footer>
  );
}
