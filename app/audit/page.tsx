"use client";

import { useEffect, useMemo, useState } from "react";
import { LayoutShell } from "@/components/layout-shell";
import { Drawer } from "@/components/ui/drawer";
import { DataTable } from "@/components/ui/data-table";
import { readCollection } from "@/lib/supabaseCrud";

type AuditLogRecord = {
  eventTime: string;
  tenant: string;
  actor: string;
  action: string;
  resource: string;
  requestId: string;
  payload: Record<string, unknown>;
};

const initialAuditLogs: AuditLogRecord[] = [
  {
    eventTime: "2026-04-18 10:42",
    tenant: "Atlas Treasury",
    actor: "ops.platform",
    action: "PAYMENT_CREATED",
    resource: "payments/PMT-90214",
    requestId: "req_7db102",
    payload: {
      paymentId: "PMT-90214",
      actor: "ops.platform",
      status: "SUCCESS",
      amount: 18420,
      currency: "EUR"
    }
  },
  {
    eventTime: "2026-04-18 10:31",
    tenant: "Northwind Bank",
    actor: "partner.portal",
    action: "PAYMENT_PROCESSING",
    resource: "payments/PMT-90208",
    requestId: "req_7db0ff",
    payload: {
      paymentId: "PMT-90208",
      currentStatus: "PROCESSING",
      rail: "FPS"
    }
  },
  {
    eventTime: "2026-04-18 10:14",
    tenant: "Harbor Credit",
    actor: "risk.engine",
    action: "PAYMENT_FAILED",
    resource: "payments/PMT-90195",
    requestId: "req_7db0ef",
    payload: {
      paymentId: "PMT-90195",
      reason: "Beneficiary account verification failed",
      severity: "high"
    }
  },
  {
    eventTime: "2026-04-18 09:54",
    tenant: "Atlas Treasury",
    actor: "audit.bot",
    action: "EXPORT_CREATED",
    resource: "audit/export/quarterly-q2",
    requestId: "req_7db0c1",
    payload: {
      exportId: "quarterly-q2",
      format: "jsonl",
      records: 1284
    }
  },
  {
    eventTime: "2026-04-18 09:22",
    tenant: "Cedar Finance",
    actor: "tenant.admin",
    action: "ACCOUNT_REFRESH",
    resource: "accounts/ACC-23974",
    requestId: "req_7db090",
    payload: {
      accountId: "ACC-23974",
      refreshedAt: "2026-04-18 09:22",
      institution: "Paris Settlement Rail"
    }
  },
  {
    eventTime: "2026-04-17 18:05",
    tenant: "Lighthouse Wealth",
    actor: "security.bot",
    action: "SESSION_REVOKED",
    resource: "auth/session/af3d19",
    requestId: "req_7db041",
    payload: {
      sessionId: "af3d19",
      reason: "Suspicious geolocation",
      actor: "security.bot"
    }
  }
];

const inputClassName =
  "rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

export default function AuditPage() {
  const [auditLogs, setAuditLogs] = useState<AuditLogRecord[]>(initialAuditLogs);
  const [selectedLog, setSelectedLog] = useState<AuditLogRecord | null>(null);
  const [dateFrom, setDateFrom] = useState("2026-04-17");
  const [dateTo, setDateTo] = useState("2026-04-18");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const loadAuditLogs = async () => {
      setLoading(true);
      setError(null);
      try {
        const rows = await readCollection<AuditLogRecord>(
          "audit_logs",
          initialAuditLogs,
          {
            orderBy: "eventTime"
          }
        );
        setAuditLogs(rows);
      } catch {
        setError("Unable to load audit events right now.");
      } finally {
        setLoading(false);
      }
    };

    loadAuditLogs();
  }, []);

  const filteredLogs = useMemo(
    () =>
      auditLogs.filter((log) => {
        const logDate = log.eventTime.slice(0, 10);
        if (dateFrom && logDate < dateFrom) {
          return false;
        }
        if (dateTo && logDate > dateTo) {
          return false;
        }
        return true;
      }),
    [auditLogs, dateFrom, dateTo]
  );

  const actorOptions = Array.from(new Set(auditLogs.map((log) => log.actor))).map(
    (actor) => ({
      label: actor,
      value: actor
    })
  );

  const actionOptions = Array.from(
    new Set(auditLogs.map((log) => log.action))
  ).map((action) => ({
    label: action,
    value: action
  }));

  return (
    <LayoutShell
      title="Audit"
      description="Search immutable event logs, filter operator activity, and inspect full event payloads."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Audit Logs
            </p>
            <h3 className="mt-3 text-3xl font-semibold">Event traceability</h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Review who did what, against which resource, and open the full JSON
              payload for investigation or evidence export.
            </p>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Visible Events
              </p>
              <p className="mt-3 text-3xl font-semibold">{filteredLogs.length}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Audit events inside the chosen date range
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Distinct Actors
              </p>
              <p className="mt-3 text-3xl font-semibold">
                {new Set(filteredLogs.map((log) => log.actor)).size}
              </p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Actor identities represented in the current view
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={6}
          title="Audit events"
          description="Filter by actor, action, and date range, then inspect the raw payload."
          emptyState="No audit events matched the current filter combination."
          loading={loading}
          error={error}
          data={filteredLogs}
          filters={[
            {
              key: "actor",
              label: "Actor",
              options: actorOptions
            },
            {
              key: "action",
              label: "Action",
              options: actionOptions
            }
          ]}
          toolbarContent={
            <>
              <input
                type="date"
                className={inputClassName}
                value={dateFrom}
                onChange={(event) => setDateFrom(event.target.value)}
              />
              <input
                type="date"
                className={inputClassName}
                value={dateTo}
                onChange={(event) => setDateTo(event.target.value)}
              />
            </>
          }
          columns={[
            { key: "eventTime", header: "Event Time", sortable: true },
            { key: "tenant", header: "Tenant", sortable: true },
            { key: "actor", header: "Actor", sortable: true },
            { key: "action", header: "Action", sortable: true },
            { key: "resource", header: "Resource" },
            { key: "requestId", header: "Request ID", sortable: true },
            {
              key: "details",
              header: "Details",
              render: (row) => (
                <button
                  type="button"
                  className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink dark:border-white/10 dark:bg-white/5 dark:text-mist"
                  onClick={() => setSelectedLog(row)}
                >
                  View JSON
                </button>
              )
            }
          ]}
        />
      </div>

      <Drawer
        open={selectedLog !== null}
        title={selectedLog?.requestId ?? "Audit event"}
        description={
          selectedLog
            ? `${selectedLog.actor} • ${selectedLog.action}`
            : undefined
        }
        onClose={() => setSelectedLog(null)}
      >
        {selectedLog ? (
          <div className="space-y-4">
            <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-white/5">
              <div className="space-y-2 text-sm text-ink/70 dark:text-mist/70">
                <p>Event time: {selectedLog.eventTime}</p>
                <p>Tenant: {selectedLog.tenant}</p>
                <p>Resource: {selectedLog.resource}</p>
              </div>
            </div>
            <pre className="overflow-x-auto rounded-[24px] border border-line bg-ink p-5 text-sm leading-6 text-white dark:border-white/10">
              {JSON.stringify(selectedLog.payload, null, 2)}
            </pre>
          </div>
        ) : null}
      </Drawer>
    </LayoutShell>
  );
}
