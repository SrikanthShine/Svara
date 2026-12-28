import { useEffect, useState } from "react";
import { CheckCircle2, Upload } from "lucide-react";
import { apiClient } from "../../shared/api/client.js";
import { getApiErrorMessage } from "../auth/authApi.js";
import { useAuthStore } from "../auth/authStore.js";

const initialForm = {
  title: "",
  artistName: "",
  genre: "",
  language: "",
  licenseType: "ARTIST_OWNED",
  rightsHolder: "",
  attributionText: "",
  licenseProofUrl: "",
  rightsConfirmed: true,
};

export default function ArtistUploadPage() {
  const user = useAuthStore((state) => state.user);
  const [form, setForm] = useState({
    ...initialForm,
    artistName: user?.displayName || user?.username || "",
    rightsHolder: user?.displayName || user?.username || "",
  });
  const [file, setFile] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([
      apiClient.get("/artist/submissions"),
      apiClient.get("/artist/profile").catch((requestError) => {
        if (requestError.response?.status === 404) return null;
        throw requestError;
      }),
    ])
      .then(([submissionResponse, profileResponse]) => {
        if (!active) return;
        setSubmissions(submissionResponse.data.data);
        if (profileResponse) {
          setForm((current) => ({ ...current, artistName: profileResponse.data.data.artistName }));
        }
      })
      .catch((requestError) => {
        if (active) setError(getApiErrorMessage(requestError, "Your artist data could not be loaded."));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  async function submit(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    setError("");
    setMessage("");
    if (!file) {
      setError("Choose an MP3 file to upload.");
      return;
    }

    const request = new FormData();
    request.append("metadata", new Blob([JSON.stringify(form)], { type: "application/json" }));
    request.append("file", file);
    setSubmitting(true);
    try {
      const response = await apiClient.post("/artist/songs", request);
      setSubmissions((current) => [response.data.data, ...current]);
      setMessage("Submitted for rights review. This song will remain private until approved.");
      setFile(null);
      formElement.reset();
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "The song could not be submitted."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="mx-auto max-w-3xl animate-fade-in">
      <div className="mb-8">
        <p className="section-label">Artist studio</p>
        <h1 className="mt-2 text-3xl font-medium tracking-[-0.05em]">Submit a song</h1>
        <p className="mt-3 text-sm leading-6 text-muted">
          Upload an MP3 and provide rights evidence. Submissions are private and cannot be streamed
          publicly until an administrator approves them.
        </p>
      </div>

      <form className="space-y-5 rounded-2xl border border-white/[0.07] bg-panel p-5 sm:p-7" onSubmit={submit}>
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2 text-sm">
            <span>Song title</span>
            <input className="form-input" name="title" value={form.title} onChange={updateField} required maxLength={200} />
          </label>
          <label className="space-y-2 text-sm">
            <span>Artist / performer name (set on first submission)</span>
            <input className="form-input" name="artistName" value={form.artistName} onChange={updateField} required maxLength={150} />
          </label>
          <label className="space-y-2 text-sm">
            <span>Genre</span>
            <input className="form-input" name="genre" value={form.genre} onChange={updateField} required maxLength={100} />
          </label>
          <label className="space-y-2 text-sm">
            <span>Language</span>
            <input className="form-input" name="language" value={form.language} onChange={updateField} required maxLength={100} />
          </label>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2 text-sm">
            <span>License / rights basis</span>
            <select className="form-input" name="licenseType" value={form.licenseType} onChange={updateField}>
              <option value="ARTIST_OWNED">I own or control the rights</option>
              <option value="PUBLIC_DOMAIN">Public domain</option>
              <option value="CC_BY">Creative Commons BY</option>
              <option value="CC_BY_SA">Creative Commons BY-SA</option>
            </select>
          </label>
          <label className="space-y-2 text-sm">
            <span>Rights holder</span>
            <input className="form-input" name="rightsHolder" value={form.rightsHolder} onChange={updateField} required maxLength={255} />
          </label>
        </div>

        <label className="block space-y-2 text-sm">
          <span>Attribution and license conditions</span>
          <textarea className="form-input min-h-24 resize-y" name="attributionText" value={form.attributionText} onChange={updateField} required maxLength={2000} />
        </label>
        <label className="block space-y-2 text-sm">
          <span>Rights evidence URL (HTTPS)</span>
          <input className="form-input" type="url" name="licenseProofUrl" value={form.licenseProofUrl} onChange={updateField} required maxLength={1024} placeholder="https://..." />
        </label>
        <label className="flex items-start gap-3 rounded-xl border border-white/[0.07] bg-white/[0.025] p-4 text-xs leading-5 text-white/65">
          <input
            className="mt-1 accent-accent"
            type="checkbox"
            checked={form.rightsConfirmed}
            onChange={(event) => setForm((current) => ({ ...current, rightsConfirmed: event.target.checked }))}
          />
          <span>
            I confirm that I have the legal authority to submit this recording, that the selected
            rights basis permits Svara to stream it, and that the information and evidence are accurate.
          </span>
        </label>

        <label className="block space-y-2 text-sm">
          <span>Audio file (MP3, up to 50 MB)</span>
          <input
            className="block w-full text-sm text-muted file:mr-3 file:rounded-lg file:border-0 file:bg-white/[0.08] file:px-3 file:py-2 file:text-xs file:font-medium file:text-white"
            type="file"
            accept=".mp3,audio/mpeg"
            required
            onChange={(event) => setFile(event.target.files?.[0] || null)}
          />
        </label>

        {error && <p className="text-sm text-red-200" role="alert">{error}</p>}
        {message && <p className="flex items-center gap-2 text-sm text-accent" role="status"><CheckCircle2 size={16} />{message}</p>}
        <button
          className="inline-flex items-center gap-2 rounded-full bg-accent px-5 py-3 text-sm font-semibold text-ink transition-colors hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          type="submit"
          disabled={submitting}
        >
          <Upload size={16} aria-hidden="true" />
          {submitting ? "Submitting…" : "Submit for review"}
        </button>
      </form>

      <section className="mt-9">
        <h2 className="text-lg font-medium">Your submissions</h2>
        {loading && <p className="mt-3 text-sm text-muted" role="status">Loading submissions…</p>}
        {!loading && submissions.length === 0 && <p className="mt-3 text-sm text-muted">No songs submitted yet.</p>}
        <ul className="mt-3 space-y-2">
          {submissions.map((submission) => (
            <li key={submission.id} className="flex items-center justify-between gap-4 rounded-xl border border-white/[0.07] bg-panel p-4 text-sm">
              <span className="truncate">{submission.songTitle}</span>
              <span className="shrink-0 rounded-full bg-white/[0.07] px-3 py-1 text-[10px] uppercase tracking-wide text-white/65">
                {submission.status}
              </span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
