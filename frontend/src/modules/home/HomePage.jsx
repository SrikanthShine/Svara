import { HeartHandshake } from "lucide-react";
import { useEffect } from "react";
import { Link } from "react-router-dom";
import { apiClient } from "../../shared/api/client.js";
import { useAppStore } from "../../shared/stores/appStore.js";
import SongGrid from "../catalog/SongGrid.jsx";
import { useAuthStore } from "../auth/authStore.js";

export default function HomePage() {
  const setApiStatus = useAppStore((state) => state.setApiStatus);
  const user = useAuthStore((state) => state.user);

  useEffect(() => {
    let active = true;
    setApiStatus("checking");

    apiClient
      .get("/health")
      .then(() => {
        if (active) setApiStatus("connected");
      })
      .catch(() => {
        if (active) setApiStatus("unavailable");
      });

    return () => {
      active = false;
    };
  }, [setApiStatus]);

  return (
    <div className="animate-fade-in">
      <div className="mb-9 flex items-center gap-2 text-xs font-medium uppercase tracking-[0.18em] text-muted">
        <span className="size-1.5 rounded-full bg-accent" />
        Your listening space
      </div>

      <section className="relative overflow-hidden rounded-[2rem] border border-white/[0.07] bg-[#14171a] px-6 py-10 sm:px-10 sm:py-14 lg:px-14">
        <div className="hero-glow pointer-events-none absolute -right-20 -top-40 size-[30rem] rounded-full" />
        <div className="relative max-w-2xl">
          <p className="text-sm font-medium text-accent">A new kind of music home</p>
          <h1 className="mt-5 max-w-xl text-4xl font-medium leading-[1.08] tracking-[-0.055em] sm:text-6xl">
            A home for music
            <br />
            <span className="text-white/45">that matters.</span>
          </h1>
          <p className="mt-5 max-w-lg text-sm leading-6 text-white/55 sm:text-base sm:leading-7">
            Listen to a small, rights-checked catalog while Svara grows around
            independent artists, traditions, and the stories behind the music.
          </p>
          <Link
            to="/explore"
            className="mt-8 inline-flex items-center gap-2 rounded-full bg-accent px-4 py-2.5 text-xs font-semibold text-ink transition-colors hover:bg-white"
          >
            Explore free music
          </Link>
        </div>
        <div className="pointer-events-none absolute bottom-0 right-0 hidden h-full w-[40%] items-end justify-center overflow-hidden lg:flex">
          <div className="hero-orbit relative mb-[-9rem] size-[25rem] rounded-full border border-white/[0.08]">
            <div className="absolute inset-8 rounded-full border border-white/[0.08]" />
            <div className="absolute inset-16 rounded-full border border-white/[0.08]" />
            <div className="absolute inset-24 rounded-full border border-white/[0.08]" />
            <div className="absolute left-[49%] top-[13%] size-3 rounded-full bg-accent shadow-[0_0_30px_8px_rgba(197,243,107,0.2)]" />
          </div>
        </div>
      </section>

      <section className="mt-12">
        <SongGrid />
      </section>

      <section className="mt-14 flex flex-col justify-between gap-5 rounded-2xl border border-white/[0.07] bg-panel p-6 sm:flex-row sm:items-center sm:px-8">
        <div className="flex items-start gap-4">
          <div className="grid size-11 shrink-0 place-items-center rounded-full bg-accent/[0.09] text-accent">
            <HeartHandshake size={20} aria-hidden="true" />
          </div>
          <div>
            <p className="text-sm font-medium">Built on respect for creators</p>
            <p className="mt-1 max-w-xl text-sm leading-5 text-muted">
              Public tracks list their source and rights. Artist uploads stay
              private until a reviewer approves their rights declaration.
            </p>
          </div>
        </div>
        {user?.role === "ARTIST" ? (
          <Link className="text-xs font-medium text-accent hover:text-white" to="/artist/upload">
            Upload a song
          </Link>
        ) : (
          <span className="inline-flex items-center gap-2 text-xs font-medium text-accent">
            Rights first
          </span>
        )}
      </section>
    </div>
  );
}

