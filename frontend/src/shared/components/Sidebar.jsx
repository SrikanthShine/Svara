import {
  Compass,
  Download,
  Heart,
  Home,
  Library,
  ListMusic,
  Music2,
  ShieldCheck,
} from "lucide-react";
import { NavLink } from "react-router-dom";
import { useAuthStore } from "../../modules/auth/authStore.js";

const primaryLinks = [
  { label: "Home", to: "/", icon: Home },
  { label: "Explore", to: "/explore", icon: Compass },
];

const libraryLinks = [
  { label: "Your library", to: "/library", icon: Library },
  { label: "Playlists", to: "/playlists", icon: ListMusic },
  { label: "Favorites", to: "/favorites", icon: Heart },
  { label: "Downloads", to: "/downloads", icon: Download },
];

function NavigationLink({ label, to, icon: Icon }) {
  return (
    <NavLink
      to={to}
      end={to === "/"}
      className={({ isActive }) =>
        `nav-link ${isActive ? "nav-link-active" : ""}`
      }
    >
      <Icon size={18} strokeWidth={1.8} aria-hidden="true" />
      <span>{label}</span>
    </NavLink>
  );
}

export default function Sidebar() {
  const user = useAuthStore((state) => state.user);
  const creatorLinks = user?.role === "ARTIST"
    ? [{ label: "Upload a song", to: "/artist/upload", icon: Music2 }]
    : user?.role === "ADMIN"
      ? [
        { label: "Song review", to: "/admin/submissions", icon: Music2 },
        { label: "Manage songs", to: "/admin/songs", icon: ShieldCheck },
      ]
      : [];

  return (
    <aside className="fixed inset-x-0 top-0 z-30 flex h-16 items-center justify-between border-b border-white/[0.07] bg-ink/95 px-5 backdrop-blur-xl lg:inset-y-0 lg:right-auto lg:h-auto lg:w-64 lg:flex-col lg:items-stretch lg:justify-start lg:border-b-0 lg:border-r lg:px-5 lg:py-7">
      <NavLink to="/" className="flex items-center gap-3" aria-label="Svara home">
        <span className="grid size-9 place-items-center rounded-xl bg-accent text-ink">
          <Music2 size={20} strokeWidth={2.5} aria-hidden="true" />
        </span>
        <span className="text-xl font-semibold tracking-[-0.06em]">svara</span>
      </NavLink>

      <nav aria-label="Main navigation" className="hidden lg:mt-12 lg:block">
        <p className="section-label px-3">Discover</p>
        <div className="mt-3 space-y-1">
          {primaryLinks.map((link) => (
            <NavigationLink key={link.to} {...link} />
          ))}
        </div>
        <p className="section-label mt-10 px-3">Your space</p>
        <div className="mt-3 space-y-1">
          {libraryLinks.map((link) => (
            <NavigationLink key={link.to} {...link} />
          ))}
        </div>
        {creatorLinks.length > 0 && (
          <>
            <p className="section-label mt-10 px-3">Creator tools</p>
            <div className="mt-3 space-y-1">
              {creatorLinks.map((link) => (
                <NavigationLink key={link.to} {...link} />
              ))}
            </div>
          </>
        )}
      </nav>

      <div className="hidden rounded-2xl border border-white/[0.07] bg-white/[0.025] p-4 lg:mt-auto lg:block">
        <p className="text-sm font-medium text-white">Made for discovery</p>
        <p className="mt-2 text-xs leading-5 text-muted">
          A future home for independent voices and musical traditions.
        </p>
      </div>

      <nav aria-label="Mobile navigation" className="flex gap-1 lg:hidden">
        {primaryLinks.map(({ label, to, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === "/"}
            className={({ isActive }) =>
              `mobile-nav-link ${isActive ? "text-accent" : "text-muted"}`
            }
            aria-label={label}
          >
            <Icon size={19} aria-hidden="true" />
          </NavLink>
        ))}
        <NavLink
          to="/library"
          className={({ isActive }) =>
            `mobile-nav-link ${isActive ? "text-accent" : "text-muted"}`
          }
          aria-label="Your library"
        >
          <Library size={19} aria-hidden="true" />
        </NavLink>
        {creatorLinks.map(({ label, to, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `mobile-nav-link ${isActive ? "text-accent" : "text-muted"}`
            }
            aria-label={label}
          >
            <Icon size={19} aria-hidden="true" />
          </NavLink>
        ))}
      </nav>
    </aside>
  );
}

