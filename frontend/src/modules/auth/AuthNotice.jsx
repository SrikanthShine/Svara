export default function AuthNotice({ children, success = false }) {
  if (!children) return null;
  return (
    <p
      className={`rounded-xl border px-3.5 py-3 text-sm ${
        success
          ? "border-accent/20 bg-accent/[0.06] text-accent"
          : "border-red-300/20 bg-red-300/[0.06] text-red-200"
      }`}
      role={success ? "status" : "alert"}
    >
      {children}
    </p>
  );
}

