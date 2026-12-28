import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import AdminSongsPage from "./AdminSongsPage.jsx";
import { apiClient } from "../../shared/api/client.js";

vi.mock("../../shared/api/client.js", () => ({
  apiClient: {
    get: vi.fn(),
    delete: vi.fn(),
  },
}));

const songs = [{
  id: "song-1",
  title: "Broken track",
  artistName: "Artist",
  status: "APPROVED",
}];

describe("admin song management", () => {
  beforeEach(() => {
    apiClient.get.mockResolvedValue({ data: { data: songs } });
    apiClient.delete.mockResolvedValue({});
    vi.spyOn(window, "confirm").mockReturnValue(true);
  });

  it("confirms permanent deletion and removes the song from the list", async () => {
    const user = userEvent.setup();
    render(<AdminSongsPage />);

    await screen.findByText("Broken track");
    await user.click(screen.getByRole("button", { name: /delete permanently/i }));

    expect(window.confirm).toHaveBeenCalledWith(expect.stringContaining("cannot be undone"));
    expect(apiClient.delete).toHaveBeenCalledWith("/admin/songs/song-1");
    expect(screen.queryByText("Broken track")).not.toBeInTheDocument();
    expect(await screen.findByText("There are no songs to manage.")).toBeInTheDocument();
  });

  it("does not delete when the administrator cancels confirmation", async () => {
    window.confirm.mockReturnValue(false);
    const user = userEvent.setup();
    render(<AdminSongsPage />);

    await screen.findByText("Broken track");
    await user.click(screen.getByRole("button", { name: /delete permanently/i }));

    expect(apiClient.delete).not.toHaveBeenCalled();
    expect(screen.getByText("Broken track")).toBeInTheDocument();
  });
});
