"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { LayoutShell } from "@/components/layout-shell";
import { readRecordById } from "@/lib/supabaseCrud";
import { StatusBadge } from "@/components/ui/status-badge";
import { Tabs } from "@/components/ui/tabs";
import { PaymentRecord, paymentRecords } from "../payment-data";

function TimelineItem({
  status,
  at,
  detail,
  latest
}: {
  status: string;
  at: string;
  detail: string;
  latest?: boolean;
}) {
  return (
    <div className="relative pl-10">
      <div
        className={[
          "absolute left-0 top-1 flex h-6 w-6 items-center justify-center rounded-full border-4 border-panel",
          latest ? "bg-accent" : "bg-ink/20"
        ].join(" ")}
      />
      {!latest ? (
        <div className="absolute left-[11px] top-7 h-[calc(100%+18px)] w-px bg-line" />
      ) : null}
      <div className="rounded-2xl border border-line bg-canvas px-4 py-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <StatusBadge status={status} />
          <p className="text-xs uppercase tracking-[0.2em] text-ink/45">{at}</p>
        </div>
        <p className="mt-3 text-sm text-ink/70">{detail}</p>
      </div>
    </div>
  );
}

function formatMoney(value: number, currency: string) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency
  }).format(value);
}

export default function PaymentDetailPage() {
  const params = useParams<{ paymentId: string }>();
  const paymentId = Array.isArray(params.paymentId)
    ? params.paymentId[0]
    : params.paymentId;
  const [payment, setPayment] = useState<PaymentRecord | null>(null);
  const [resolved, setResolved] = useState(false);

  useEffect(() => {
    readRecordById<PaymentRecord>("payments", paymentRecords, "id", paymentId).then(
      (result) => {
        setPayment(result);
        setResolved(true);
      }
    );
  }, [paymentId]);

  if (!resolved) {
    return (
      <LayoutShell
        title="Payment details"
        description="Loading payment detail view."
      >
        <div className="rounded-[24px] border border-line bg-white p-6 text-sm text-ink/65">
          Loading payment details...
        </div>
      </LayoutShell>
    );
  }

  if (!payment) {
    return (
      <LayoutShell
        title="Payment not found"
        description="The requested payment could not be found in the current payment registry."
      >
        <div className="rounded-[24px] border border-line bg-white p-6">
          <p className="text-sm text-ink/65">
            No payment record matched <span className="font-semibold">{paymentId}</span>.
          </p>
          <Link
            href="/payments"
            className="mt-4 inline-flex rounded-full border border-line bg-canvas px-4 py-2 text-sm font-medium text-ink"
          >
            Back to payments
          </Link>
        </div>
      </LayoutShell>
    );
  }

  const historyDescending = [...payment.history].reverse();

  return (
    <LayoutShell
      title={`Payment ${payment.id}`}
      description="Inspect payment metadata, processing timeline, and complete status history."
    >
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <Link
            href="/payments"
            className="rounded-full border border-line bg-white px-4 py-2 text-sm font-medium text-ink"
          >
            Back to payments
          </Link>
          <StatusBadge status={payment.status} />
        </div>

        <Tabs
          defaultTabId="overview"
          items={[
            {
              id: "overview",
              label: "Overview",
              content: (
                <div className="grid gap-4 lg:grid-cols-[1.1fr,0.9fr]">
                  <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
                    <p className="text-xs uppercase tracking-[0.35em] text-white/60">
                      Payment Summary
                    </p>
                    <h3 className="mt-3 text-3xl font-semibold">
                      {formatMoney(payment.amount, payment.currency)}
                    </h3>
                    <div className="mt-5 space-y-3 text-sm text-white/75">
                      <p>Debtor account: {payment.debtorAccountId}</p>
                      <p>Creditor name: {payment.creditorName}</p>
                      <p>
                        Creditor account: {payment.creditorAccountNumber}
                      </p>
                      <p>Initiated at: {payment.initiatedAt}</p>
                      <p>Rail: {payment.rail}</p>
                    </div>
                  </div>

                  <div className="space-y-4">
                    <div className="rounded-[24px] border border-line bg-white p-6">
                      <p className="text-xs uppercase tracking-[0.35em] text-accent">
                        Operational
                      </p>
                      <div className="mt-4 space-y-3 text-sm text-ink/70">
                        <p>Tenant: {payment.tenant}</p>
                        <p>Status: {payment.status}</p>
                        <p>Remarks: {payment.remarks || "No remarks provided"}</p>
                      </div>
                    </div>
                    <div className="rounded-[24px] border border-line bg-canvas p-6">
                      <p className="text-xs uppercase tracking-[0.35em] text-accent">
                        Routing
                      </p>
                      <p className="mt-3 text-sm text-ink/70">
                        The payment is currently routed through the {payment.rail} rail
                        with status updates stored against each transition.
                      </p>
                    </div>
                  </div>
                </div>
              )
            },
            {
              id: "timeline",
              label: "Timeline",
              content: (
                <div className="space-y-8">
                  {historyDescending.map((entry, index) => (
                    <TimelineItem
                      key={`${entry.status}-${entry.at}`}
                      status={entry.status}
                      at={entry.at}
                      detail={entry.detail}
                      latest={index === 0}
                    />
                  ))}
                </div>
              )
            },
            {
              id: "status-history",
              label: "Status History",
              content: (
                <div className="space-y-3">
                  {historyDescending.map((entry) => (
                    <div
                      key={`${entry.status}-${entry.at}-row`}
                      className="rounded-2xl border border-line bg-canvas px-4 py-4"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        <StatusBadge status={entry.status} />
                        <p className="text-xs uppercase tracking-[0.2em] text-ink/45">
                          {entry.at}
                        </p>
                      </div>
                      <p className="mt-3 text-sm text-ink/70">{entry.detail}</p>
                    </div>
                  ))}
                </div>
              )
            }
          ]}
        />
      </div>
    </LayoutShell>
  );
}
