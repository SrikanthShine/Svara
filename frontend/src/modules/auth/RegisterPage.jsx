import { useState } from "react";
import { useNavigate } from "react-router-dom";
import AuthField from "./AuthField.jsx";
import AuthFrame, { AuthLink } from "./AuthFrame.jsx";
import AuthNotice from "./AuthNotice.jsx";
import { getApiErrorMessage, register } from "./authApi.js";

const initialValues = {
  username: "",
  displayName: "",
  email: "",
  password: "",
  confirmPassword: "",
};

export default function RegisterPage() {
  const [values, setValues] = useState(initialValues);
  const [error, setError] = useState("");
  const navigate = useNavigate();

  function updateField(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    if (values.password !== values.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }
    try {
      await register({
        username: values.username,
        displayName: values.displayName || null,
        email: values.email,
        password: values.password,
        preferredGenres: [],
        preferredLanguages: [],
      });
      navigate("/", { replace: true });
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "Account could not be created. Please try again."));
    }
  }

  return (
    <AuthFrame
      eyebrow="Join the community"
      title="Create your account"
      description="A free account gives you a place to build your Svara library."
      footer={<>Already registered? <AuthLink to="/login">Sign in</AuthLink></>}
    >
      <form className="space-y-4" onSubmit={handleSubmit}>
        <AuthField
          label="Username"
          name="username"
          value={values.username}
          onChange={updateField}
          autoComplete="username"
          minLength={3}
          maxLength={30}
          placeholder="letters, numbers, . _ -"
        />
        <AuthField
          label="Display name (optional)"
          name="displayName"
          value={values.displayName}
          onChange={updateField}
          autoComplete="nickname"
          required={false}
          maxLength={100}
        />
        <AuthField
          label="Email"
          name="email"
          type="email"
          value={values.email}
          onChange={updateField}
          autoComplete="email"
        />
        <AuthField
          label="Password"
          name="password"
          type="password"
          value={values.password}
          onChange={updateField}
          autoComplete="new-password"
          minLength={12}
          maxLength={72}
        />
        <AuthField
          label="Confirm password"
          name="confirmPassword"
          type="password"
          value={values.confirmPassword}
          onChange={updateField}
          autoComplete="new-password"
          minLength={12}
          maxLength={72}
        />
        <p className="text-xs leading-5 text-muted">
          Passwords must contain at least 12 characters. New accounts start with the USER role.
        </p>
        <AuthNotice>{error}</AuthNotice>
        <button className="primary-button w-full" type="submit">Create account</button>
      </form>
    </AuthFrame>
  );
}

