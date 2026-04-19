 import { MetricCard } from "@/components/ui/metric-card";

type Metric = {
  label: string;
  value: string;
  trend?: {
    value: string;
    direction: "up" | "down" | "neutral";
    label?: string;
  };
};

type Activity = {
  title: string;
  detail: string;
};

type PageContentProps = {
  heading: string;
  summary: string;
  metrics: Metric[];
  activities: Activity[];
};

export function PageContent({
  heading,
  summary,
  metrics,
  activities
}: PageContentProps) {
  return (
    <div className="space-y-8">
      <div className="grid gap-4 lg:grid-cols-[1.7fr,1fr]">
        <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
          <p className="text-xs uppercase tracking-[0.35em] text-white/60">
            Overview
          </p>
          <h3 className="mt-3 text-3xl font-semibold">{heading}</h3>
          <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
            {summary}
          </p>
        </div>

        <div className="rounded-[24px] border border-line bg-white p-6">
          <p className="text-xs uppercase tracking-[0.35em] text-accent">
            Status
          </p>
          <div className="mt-4 space-y-4">
            {metrics.map((metric) => (
              <MetricCard
                key={metric.label}
                title={metric.label}
                value={metric.value}
                trend={metric.trend}
              />
            ))}
          </div>
        </div>
      </div>

      <div className="grid gap-4 xl:grid-cols-[1.2fr,0.8fr]">
        <div className="rounded-[24px] border border-line bg-white p-6">
          <div className="flex items-center justify-between gap-4">
            <div>
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Recent Activity
              </p>
              <h4 className="mt-2 text-xl font-semibold">Latest events</h4>
            </div>
            <button
              type="button"
              className="rounded-full border border-line px-4 py-2 text-sm font-medium"
            >
              Export
            </button>
          </div>

          <div className="mt-6 space-y-3">
            {activities.map((activity) => (
              <div
                key={activity.title}
                className="rounded-2xl border border-line bg-canvas px-4 py-4"
              >
                <p className="font-medium">{activity.title}</p>
                <p className="mt-1 text-sm text-ink/65">{activity.detail}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-[24px] border border-dashed border-line bg-canvas p-6">
          <p className="text-xs uppercase tracking-[0.35em] text-accent">
            Notes
          </p>
          <h4 className="mt-2 text-xl font-semibold">Reusable shell ready</h4>
          <p className="mt-4 text-sm leading-6 text-ink/70">
            This page is rendered inside a shared layout component, so each
            section keeps the same sidebar, navbar, spacing, and responsive
            behavior.
          </p>
        </div>
      </div>
    </div>
  );
}
