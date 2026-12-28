import { useState } from "react";
import { apiClient } from "../../shared/api/client.js";
import AuthField from "./AuthField.jsx";
import AuthFrame, { AuthLink } from "./AuthFrame.jsx";
import AuthNotice from "./AuthNotice.jsx";
import { getApiErrorMessage } from "./authApi.js";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [sent, setSent] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setSent(false);
    try {
      await apiClient.post("/auth/forgot-password", { email });
      setSent(true);
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "The reset request could not be processed."));
    }
  }

  return (
    <AuthFrame
      eyebrow="Account recovery"
      title="Reset your password"
      description="Enter your account email. If it matches an active account, reset instructions will be sent."
      footer={<AuthLink to="/login">Back to sign in</AuthLink>}
    >
      <form className="space-y-4" onSubmit={handleSubmit}>
        <AuthField
          label="Email"
          name="email"
          type="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          autoComplete="email"
        />
        <AuthNotice success={sent}>
          {sent ? "If an active account matches that email, reset instructions will be sent." : error}
        </AuthNotice>
        <button className="primary-button w-full" type="submit">Send reset instructions</button>
      </form>
    </AuthFrame>
  );
}

