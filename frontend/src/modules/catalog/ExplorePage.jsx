import { useSearchParams } from "react-router-dom";
import SongGrid from "./SongGrid.jsx";

export default function ExplorePage() {
  const [searchParams] = useSearchParams();
  const search = searchParams.get("q") || "";

  return (
    <div className="animate-fade-in">
      <div className="mb-8">
        <p className="section-label">Explore Svara</p>
        <h1 className="mt-2 text-3xl font-medium tracking-[-0.05em]">Music you can listen to</h1>
        <p className="mt-3 max-w-2xl text-sm leading-6 text-muted">
          Every track shown here has a documented public-domain or artist-declared license.
          Artist uploads remain private until reviewed by an administrator.
        </p>
      </div>
      <SongGrid heading={search ? `Results for “${search}”` : "Available to stream"} search={search} />
    </div>
  );
}
