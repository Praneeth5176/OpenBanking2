"use client";

import { useEffect, useState } from "react";
import { DataTable } from "@/components/ui/data-table";
import { MetricCard } from "@/components/ui/metric-card";
import { StatusBadge } from "@/components/ui/status-badge";
import { LayoutShell } from "@/components/layout-shell";
import { useAuth } from "@/components/auth-provider";

type Metric = {
  title: string;
  value: string;
  trend: { value: string; direction: "up" | "down"; label: string };
};

type ChartPoint = {
  label: string;
  value: number;
};

type Payment = {
  id: string;
  tenantId: string;
  amount: number;
  status: string;
  createdAt: string;
};

type AuditLog = {
  id: string;
  actorType: string;
  actorId: string;
  action: string;
  resourceType: string;
  resourceId: string;
  eventTime: string;
};

type DashboardData = {
  metrics: Metric[];
  paymentsTrend: ChartPoint[];
  transactionVolume: ChartPoint[];
  recentPayments: Payment[];
  recentAuditLogs: AuditLog[];
};

type BarChartCardProps = {
  eyebrow: string;
  title: string;
  summary: string;
  data: ChartPoint[];
  accentClassName: string;
};

function BarChartCard({
  eyebrow,
  title,
  summary,
  data,
  accentClassName
}: BarChartCardProps) {
  const maxValue = Math.max(...data.map((item) => item.value), 1);

  return (
    <section className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-white/5">
      <p className="text-xs uppercase tracking-[0.35em] text-accent">{eyebrow}</p>
      <div className="mt-2 flex items-start justify-between gap-4">
        <div>
          <h3 className="text-xl font-semibold">{title}</h3>
          <p className="mt-2 max-w-xl text-sm leading-6 text-ink/65 dark:text-mist/65">
            {summary}
          </p>
        </div>
      </div>

      <div className="mt-8 flex h-64 items-end gap-3">
        {data.map((item) => (
          <div key={item.label} className="flex flex-1 flex-col items-center gap-3">
            <div className="flex h-52 w-full items-end rounded-[20px] bg-canvas px-2 py-2 dark:bg-night/40">
              <div
                className={[
                  "w-full rounded-[14px] transition-all duration-300",
                  accentClassName
                ].join(" ")}
                style={{ height: `${(item.value / maxValue) * 100}%` }}
              />
            </div>
            <div className="text-center">
              <p className="text-sm font-medium">{item.label}</p>
              <p className="text-xs uppercase tracking-[0.2em] text-ink/45 dark:text-mist/45">
                {item.value >= 1000 ? `${(item.value / 1000).toFixed(1)}k` : item.value}
              </p>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}

export default function DashboardPage() {
  const { session } = useAuth();
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function fetchDashboard() {
      if (!session?.user) return;

      try {
        // In a real app, the tenantId would come from the user's session/claims
        // For this demo, we'll use a fixed tenant ID if not available in session
        const tenantId = (session.user as any).tenant_id || "00000000-0000-0000-0000-000000000000";

        const response = await fetch("http://localhost:8080/api/dashboard", {
          headers: {
            "X-Tenant-Id": tenantId,
            Authorization: `Bearer ${session.access_token}`
          }
        });

        if (response.ok) {
          const result = await response.json();
          setData(result);
        } else {
          console.error("Dashboard fetch failed with status:", response.status);
        }
      } catch (error) {
        console.error("Failed to fetch dashboard data:", error);
      } finally {
        setLoading(false);
      }
    }

    fetchDashboard();
  }, [session]);

  if (loading) {
    return (
      <LayoutShell title="Dashboard" description="Loading dashboard operational data...">
        <div className="flex h-64 items-center justify-center">
          <p className="text-ink/60 dark:text-mist/60">Fetching latest data...</p>
        </div>
      </LayoutShell>
    );
  }

  if (!data) {
    return (
      <LayoutShell title="Dashboard" description="Operational summary.">
        <div className="flex h-64 items-center justify-center">
          <p className="text-red-500">Failed to load dashboard data.</p>
        </div>
      </LayoutShell>
    );
  }

  return (
    <LayoutShell
      title="Dashboard"
      description="Dashboard summary for platform health, customer traffic, payment execution, and audit visibility."
    >
      <div className="space-y-8">
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4 2xl:grid-cols-4">
          {data.metrics.map((metric) => (
            <MetricCard
              key={metric.title}
              title={metric.title}
              value={metric.value}
              trend={metric.trend}
            />
          ))}
        </section>

        <section className="grid gap-4 xl:grid-cols-2">
          <BarChartCard
            eyebrow="Payments"
            title="Payments trend"
            summary="Seven-day payment initiation throughput across all active rails."
            data={data.paymentsTrend}
            accentClassName="bg-gradient-to-t from-accent to-emerald-300"
          />
          <BarChartCard
            eyebrow="Transactions"
            title="Transaction volume"
            summary="Hourly transaction ingestion profile for the latest operating window."
            data={data.transactionVolume}
            accentClassName="bg-gradient-to-t from-ink to-slate-400 dark:from-accent dark:to-mist"
          />
        </section>

        <section className="grid gap-4 2xl:grid-cols-2">
          <DataTable
            pageSize={5}
            data={data.recentPayments}
            filters={[
              {
                key: "status",
                label: "Status",
                options: [
                  { label: "Success", value: "SUCCESS" },
                  { label: "Pending", value: "PENDING" },
                  { label: "Failed", value: "FAILED" },
                  { label: "Created", value: "CREATED" }
                ]
              }
            ]}
            columns={[
              { key: "id", header: "Payment ID" },
              { key: "tenantId", header: "Tenant ID" },
              { key: "amount", header: "Amount" },
              {
                key: "status",
                header: "Status",
                render: (row) => <StatusBadge status={String(row.status)} />
              },
              { key: "createdAt", header: "Created" }
            ]}
          />

          <DataTable
            pageSize={5}
            data={data.recentAuditLogs}
            filters={[
              {
                key: "status",
                label: "Status",
                options: [
                  { label: "Active", value: "ACTIVE" },
                  { label: "Success", value: "SUCCESS" },
                  { label: "Failed", value: "FAILED" },
                  { label: "Pending", value: "PENDING" },
                  { label: "Warning", value: "WARNING" }
                ]
              }
            ]}
            columns={[
              { key: "id", header: "Audit ID" },
              { key: "actorId", header: "Actor ID" },
              { key: "action", header: "Action" },
              { key: "resourceId", header: "Target ID" },
              { key: "eventTime", header: "Timestamp" }
            ]}
          />
        </section>
      </div>
    </LayoutShell>
  );
}
