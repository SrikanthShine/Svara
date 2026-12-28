import { useEffect, useState } from "react";
import { Check, X } from "lucide-react";
import { apiClient } from "../../shared/api/client.js";
import { getApiErrorMessage } from "../auth/authApi.js";

export default function ModerationPage() {
  const [submissions, setSubmissions] = useState([]);
  const [remarks, setRemarks] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState(null);

  async function loadSubmissions() {
    setError("");
    try {
      const response = await apiClient.get("/admin/submissions");
      setSubmissions(response.data.data);
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "Pending submissions could not be loaded."));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadSubmissions();
  }, []);

  async function review(submissionId, decision) {
    setError("");
    setBusyId(submissionId);
    try {
      const url = `/admin/submissions/${submissionId}/${decision}`;
      const body = decision === "reject" ? { remarks: remarks[submissionId] || "" } : undefined;
      await apiClient.patch(url, body);
      setSubmissions((current) => current.filter((item) => item.id !== submissionId));
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "The submission could not be reviewed."));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="mx-auto max-w-4xl animate-fade-in">
      <div className="mb-8">
        <p className="section-label">Rights review</p>
        <h1 className="mt-2 text-3xl font-medium tracking-[-0.05em]">Artist submissions</h1>
        <p className="mt-3 text-sm text-muted">
          Approved submissions become public and streamable. Verify ownership and license evidence before approval.
        </p>
      </div>

      {error && <p className="mb-4 rounded-xl border border-red-300/20 bg-red-300/[0.06] p-4 text-sm text-red-200" role="alert">{error}</p>}
      {loading && <p className="text-sm text-muted" role="status">Loading submissions…</p>}
      {!loading && submissions.length === 0 && (
        <p className="rounded-xl border border-white/[0.07] bg-panel p-5 text-sm text-muted">There are no pending submissions.</p>
      )}
      <div className="space-y-4">
        {submissions.map((submission) => (
          <article key={submission.id} className="rounded-2xl border border-white/[0.07] bg-panel p-5 sm:p-6">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="text-lg font-medium">{submission.songTitle}</h2>
                <p className="mt-1 text-sm text-muted">{submission.artistName} · {submission.licenseType.replaceAll("_", " ")}</p>
              </div>
              <time className="text-xs text-muted" dateTime={submission.submittedAt}>
                Submitted {new Date(submission.submittedAt).toLocaleDateString()}
              </time>
            </div>
            <dl className="mt-5 grid gap-3 text-sm sm:grid-cols-2">
              <div><dt className="text-xs text-muted">Rights holder</dt><dd className="mt-1">{submission.rightsHolder}</dd></div>
              <div><dt className="text-xs text-muted">Attribution</dt><dd className="mt-1">{submission.attributionText}</dd></div>
            </dl>
            <a className="mt-4 inline-block text-xs text-accent underline underline-offset-2" href={submission.licenseProofUrl} target="_blank" rel="noreferrer">
              Open rights evidence
            </a>
            <div className="mt-5 border-t border-white/[0.07] pt-4">
              <label className="block space-y-2 text-xs text-muted">
                Rejection reason (required to reject)
                <textarea
                  className="form-input min-h-20 resize-y text-sm text-white"
                  value={remarks[submission.id] || ""}
                  onChange={(event) => setRemarks((current) => ({ ...current, [submission.id]: event.target.value }))}
                  maxLength={2000}
                />
              </label>
              <div className="mt-3 flex flex-wrap gap-2">
                <button
                  type="button"
                  className="inline-flex items-center gap-2 rounded-full bg-accent px-4 py-2 text-xs font-semibold text-ink disabled:opacity-50"
                  disabled={busyId === submission.id}
                  onClick={() => review(submission.id, "approve")}
                >
                  <Check size={14} /> Approve
                </button>
                <button
                  type="button"
                  className="inline-flex items-center gap-2 rounded-full border border-white/15 px-4 py-2 text-xs text-white/80 disabled:opacity-50"
                  disabled={busyId === submission.id || !remarks[submission.id]?.trim()}
                  onClick={() => review(submission.id, "reject")}
                >
                  <X size={14} /> Reject
                </button>
              </div>
            </div>
          </article>
        ))}
      </div>
    </div>
  );
}
