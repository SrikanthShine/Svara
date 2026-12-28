import { Headphones } from "lucide-react";
import Header from "../shared/components/Header.jsx";
import PlayerBar from "../modules/player/PlayerBar.jsx";
import Sidebar from "../shared/components/Sidebar.jsx";

export default function AppShell({ children }) {
  return (
    <div className="min-h-screen bg-ink text-white">
      <Sidebar />
      <div className="min-h-screen lg:pl-64">
        <Header />
        <main className="mx-auto min-h-[calc(100vh-13rem)] max-w-[1500px] px-5 pb-36 pt-8 sm:px-8 lg:px-10">
          {children}
          <footer className="mt-16 flex items-center gap-2 border-t border-white/[0.07] py-6 text-xs text-muted">
            <Headphones size={14} aria-hidden="true" />
            <span>Music for everyone. Respect for every artist.</span>
          </footer>
        </main>
      </div>
      <PlayerBar />
    </div>
  );
}

