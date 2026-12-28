import { useLocation } from "react-router-dom";

const pageNames = {
  "/explore": "Explore",
  "/library": "Your library",
  "/playlists": "Playlists",
  "/favorites": "Favorites",
  "/downloads": "Downloads",
};

export default function PlaceholderPage() {
  const { pathname } = useLocation();
  const title = pageNames[pathname] || "Coming soon";

  return (
    <section className="grid min-h-[55vh] place-items-center text-center">
      <div>
        <p className="section-label">A little more time</p>
        <h1 className="mt-3 text-3xl font-medium tracking-[-0.04em]">{title}</h1>
        <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-muted">
          This part of Svara is planned, but it is not implemented yet.
        </p>
      </div>
    </section>
  );
}

