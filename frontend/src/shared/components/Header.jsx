import { LogOut, Search, UserRound } from "lucide-react";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage, logout } from "../../modules/auth/authApi.js";
import { useAuthStore } from "../../modules/auth/authStore.js";
import { useAppStore } from "../stores/appStore.js";

export default function Header() {
  const navigate = useNavigate();
  const apiStatus = useAppStore((state) => state.apiStatus);
  const user = useAuthStore((state) => state.user);
  const [logoutError, setLogoutError] = useState("");

  async function handleLogout() {
    setLogoutError("");
    try {
      await logout();
    } catch (error) {
      setLogoutError(getApiErrorMessage(error, "Sign out could not reach the server."));
    }
  }

  function handleSearch(event) {
    event.preventDefault();
    const query = event.currentTarget.elements.namedItem("search").value.trim();
    navigate(query ? `/explore?q=${encodeURIComponent(query)}` : "/explore");
  }

  return (
    <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-4 border-b border-white/[0.06] bg-ink/90 px-5 backdrop-blur-xl sm:px-8 lg:px-10">
      <form onSubmit={handleSearch} className="flex h-10 w-full max-w-xl items-center gap-3 rounded-xl border border-white/[0.07] bg-white/[0.025] px-3.5 text-muted focus-within:border-white/20">
        <Search size={17} aria-hidden="true" />
        <span className="sr-only">Search Svara</span>
        <input
          className="w-full bg-transparent text-sm text-white outline-none placeholder:text-muted"
          type="search"
          placeholder="Search songs or artists..."
          name="search"
          aria-label="Search songs, artists, albums"
        />
        <button type="submit" className="sr-only">Search</button>
      </form>

      <div className="flex shrink-0 items-center gap-3">
        <span
          className={`hidden items-center gap-1.5 text-xs sm:flex ${
            apiStatus === "connected" ? "text-accent" : "text-muted"
          }`}
          role="status"
          aria-live="polite"
        >
          <span
            className={`size-1.5 rounded-full ${
              apiStatus === "connected" ? "bg-accent" : "bg-muted"
            }`}
          />
          {apiStatus === "connected"
            ? "API connected"
            : apiStatus === "checking"
              ? "Connecting"
              : "API unavailable"}
        </span>
        {user ? (
          <>
            <Link
              to="/profile"
              className="hidden max-w-32 truncate text-sm text-white/80 hover:text-accent sm:block"
              aria-label={`Profile for ${user.username}`}
            >
              {user.displayName || user.username}
            </Link>
            <Link
              to="/profile"
              className="grid size-9 place-items-center rounded-full border border-white/10 bg-white/[0.04] text-muted"
              aria-label="Open profile"
            >
              <UserRound size={17} aria-hidden="true" />
            </Link>
            <button
              type="button"
              className="grid size-9 place-items-center rounded-full border border-white/10 text-muted hover:text-white"
              onClick={handleLogout}
              aria-label="Sign out"
              title="Sign out"
            >
              <LogOut size={16} aria-hidden="true" />
            </button>
          </>
        ) : (
          <>
            <Link className="text-sm text-white/75 hover:text-white" to="/login">
              Sign in
            </Link>
            <Link className="hidden rounded-full bg-accent px-4 py-2 text-xs font-semibold text-ink hover:bg-white sm:inline-flex" to="/register">
              Join free
            </Link>
          </>
        )}
      </div>
      {logoutError && <span className="sr-only" role="alert">{logoutError}</span>}
    </header>
  );
}

