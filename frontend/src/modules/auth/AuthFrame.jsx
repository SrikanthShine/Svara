import { Link } from "react-router-dom";

export default function AuthFrame({ eyebrow, title, description, children, footer }) {
  return (
    <section className="mx-auto grid min-h-[65vh] max-w-lg place-items-center py-8">
      <div className="w-full rounded-3xl border border-white/[0.08] bg-panel p-6 sm:p-9">
        <p className="section-label">{eyebrow}</p>
        <h1 className="mt-3 text-3xl font-medium tracking-[-0.05em]">{title}</h1>
        <p className="mt-2 text-sm leading-6 text-muted">{description}</p>
        <div className="mt-7">{children}</div>
        {footer && (
          <div className="mt-6 border-t border-white/[0.07] pt-5 text-sm text-muted">
            {footer}
          </div>
        )}
      </div>
    </section>
  );
}

export function AuthLink({ to, children }) {
  return (
    <Link className="font-medium text-accent hover:text-white" to={to}>
      {children}
    </Link>
  );
}

