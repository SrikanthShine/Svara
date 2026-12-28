export default function AuthField({
  label,
  name,
  type = "text",
  value,
  onChange,
  autoComplete,
  required = true,
  minLength,
  maxLength,
  min,
  max,
  placeholder,
}) {
  return (
    <label className="block text-sm">
      <span className="mb-2 block font-medium text-white/85">{label}</span>
      <input
        className="h-11 w-full rounded-xl border border-white/[0.1] bg-white/[0.035] px-3.5 text-sm text-white outline-none transition-colors placeholder:text-muted focus:border-accent/70"
        name={name}
        type={type}
        value={value}
        onChange={onChange}
        autoComplete={autoComplete}
        required={required}
        minLength={minLength}
        maxLength={maxLength}
        min={min}
        max={max}
        placeholder={placeholder}
      />
    </label>
  );
}

