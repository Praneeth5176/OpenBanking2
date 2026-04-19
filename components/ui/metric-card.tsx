type MetricCardProps = {
  title: string;
  value: string;
  trend?: {
    value: string;
    direction: "up" | "down" | "neutral";
    label?: string;
  };
};

const trendStyles = {
  up: "bg-emerald-100 text-emerald-700",
  down: "bg-rose-100 text-rose-700",
  neutral: "bg-slate-100 text-slate-700"
};

const trendSymbols = {
  up: "↑",
  down: "↓",
  neutral: "•"
};

export function MetricCard({ title, value, trend }: MetricCardProps) {
  return (
    <div className="rounded-2xl bg-canvas px-4 py-4">
      <div className="flex items-start justify-between gap-3">
        <p className="text-sm text-ink/60">{title}</p>
        {trend ? (
          <span
            className={[
              "inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-semibold",
              trendStyles[trend.direction]
            ].join(" ")}
          >
            <span aria-hidden="true">{trendSymbols[trend.direction]}</span>
            {trend.value}
          </span>
        ) : null}
      </div>
      <p className="mt-3 text-2xl font-semibold">{value}</p>
      {trend?.label ? (
        <p className="mt-2 text-xs uppercase tracking-[0.2em] text-ink/45">
          {trend.label}
        </p>
      ) : null}
    </div>
  );
}
