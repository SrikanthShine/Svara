import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import SongGrid from "./SongGrid.jsx";
import { apiClient } from "../../shared/api/client.js";
import { usePlayerStore } from "../player/playerStore.js";

vi.mock("../../shared/api/client.js", () => ({
  apiClient: {
    get: vi.fn(),
  },
}));

const song = {
  id: "song-1",
  title: "Anchors Aweigh",
  artistName: "U.S. Naval Academy Midshipmen Glee Club",
  genre: "March",
  language: "English",
  durationSeconds: null,
  licenseType: "PUBLIC_DOMAIN",
  licenseProofUrl: "https://commons.wikimedia.org/wiki/File:Anchors_Aweigh.mp3",
  streamUrl: "/api/v1/stream/song-1",
};

describe("licensed song catalog", () => {
  beforeEach(() => {
    apiClient.get.mockResolvedValue({ data: { data: { items: [song] } } });
    usePlayerStore.setState({
      queue: [],
      currentIndex: -1,
      currentSong: null,
      isPlaying: false,
      currentTime: 0,
      duration: 0,
      volume: 0.8,
      error: null,
    });
  });

  it("shows rights attribution and queues a selected song for playback", async () => {
    const user = userEvent.setup();
    render(<SongGrid />);

    expect(await screen.findByText("Anchors Aweigh")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /public domain.*source & rights/i }))
      .toHaveAttribute("href", song.licenseProofUrl);
    await user.click(screen.getByRole("button", { name: "Play Anchors Aweigh" }));

    expect(usePlayerStore.getState().currentSong).toEqual(song);
    expect(usePlayerStore.getState().isPlaying).toBe(true);
  });
});
