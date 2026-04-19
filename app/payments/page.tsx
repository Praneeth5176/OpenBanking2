"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { LayoutShell } from "@/components/layout-shell";
import {
  createRecord,
  deleteRecord,
  readCollection,
  updateRecord
} from "@/lib/supabaseCrud";
import { DataTable } from "@/components/ui/data-table";
import { ModalForm } from "@/components/ui/modal-form";
import { StatusBadge } from "@/components/ui/status-badge";
import { PaymentRecord, PaymentStatus, paymentRecords } from "./payment-data";

type PaymentFormState = {
  debtorAccountId: string;
  creditorAccountNumber: string;
  creditorName: string;
  amount: string;
  currency: string;
  remarks: string;
};

type PaymentFormErrors = Partial<Record<keyof PaymentFormState, string>>;

const emptyFormState: PaymentFormState = {
  debtorAccountId: "ACC-24018",
  creditorAccountNumber: "",
  creditorName: "",
  amount: "",
  currency: "EUR",
  remarks: ""
};

const inputClassName =
  "w-full rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function formatMoney(value: number, currency: string) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency
  }).format(value);
}

function validatePayment(formState: PaymentFormState) {
  const errors: PaymentFormErrors = {};

  if (!formState.debtorAccountId.trim()) {
    errors.debtorAccountId = "Debtor account is required.";
  }

  const normalizedCreditorAccount = formState.creditorAccountNumber.replace(
    /\s+/g,
    ""
  );
  if (normalizedCreditorAccount.length < 8) {
    errors.creditorAccountNumber = "Creditor account number is too short.";
  }

  if (!formState.creditorName.trim()) {
    errors.creditorName = "Creditor name is required.";
  }

  const amount = Number(formState.amount);
  if (!Number.isFinite(amount) || amount <= 0) {
    errors.amount = "Amount must be greater than zero.";
  }

  if (!formState.currency.trim()) {
    errors.currency = "Currency is required.";
  }

  if (formState.remarks.trim().length > 140) {
    errors.remarks = "Remarks must be 140 characters or fewer.";
  }

  return errors;
}

export default function PaymentsPage() {
  const [payments, setPayments] = useState<PaymentRecord[]>(paymentRecords);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [formState, setFormState] = useState<PaymentFormState>(emptyFormState);
  const [errors, setErrors] = useState<PaymentFormErrors>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadPayments = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<PaymentRecord>("payments", paymentRecords, {
        orderBy: "initiatedAt"
      });
      setPayments(rows);
    } catch {
      setError("Unable to load payments.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPayments();
  }, []);

  const openCreateModal = () => {
    setEditingId(null);
    setFormState(emptyFormState);
    setErrors({});
    setModalOpen(true);
  };

  const openEditModal = (payment: PaymentRecord) => {
    setEditingId(payment.id);
    setFormState({
      debtorAccountId: payment.debtorAccountId,
      creditorAccountNumber: payment.creditorAccountNumber,
      creditorName: payment.creditorName,
      amount: String(payment.amount),
      currency: payment.currency,
      remarks: payment.remarks
    });
    setErrors({});
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
    setEditingId(null);
    setErrors({});
  };

  const updateFormState = <K extends keyof PaymentFormState>(
    key: K,
    value: PaymentFormState[K]
  ) => {
    setFormState((current) => ({
      ...current,
      [key]: value
    }));
    setErrors((current) => ({
      ...current,
      [key]: undefined
    }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const nextErrors = validatePayment(formState);
    setErrors(nextErrors);

    if (Object.keys(nextErrors).length > 0) {
      return;
    }

    const existingPayment = editingId
      ? payments.find((payment) => payment.id === editingId)
      : null;

    const nextPayment: PaymentRecord = {
      id: editingId ?? `PMT-${String(90215 + payments.length).padStart(5, "0")}`,
      debtorAccountId: formState.debtorAccountId,
      creditorAccountNumber: formState.creditorAccountNumber.trim(),
      creditorName: formState.creditorName.trim(),
      amount: Number(formState.amount),
      currency: formState.currency,
      status: existingPayment?.status ?? "CREATED",
      initiatedAt:
        existingPayment?.initiatedAt ??
        new Date().toISOString().slice(0, 16).replace("T", " "),
      remarks: formState.remarks.trim(),
      tenant: existingPayment?.tenant ?? "Atlas Treasury",
      rail: existingPayment?.rail ?? "SEPA",
      history:
        existingPayment?.history ??
        [
          {
            status: "CREATED",
            at: new Date().toISOString().slice(0, 16).replace("T", " "),
            detail: "Payment created from control center form"
          }
        ]
    };

    if (editingId) {
      await updateRecord<PaymentRecord>(
        "payments",
        paymentRecords,
        "id",
        editingId,
        nextPayment
      );
      setPayments((current) =>
        current.map((payment) => (payment.id === editingId ? nextPayment : payment))
      );
    } else {
      await createRecord<PaymentRecord>("payments", paymentRecords, nextPayment);
      setPayments((current) => [nextPayment, ...current]);
    }

    closeModal();
  };

  const handleDelete = async (id: string) => {
    await deleteRecord<PaymentRecord>("payments", paymentRecords, "id", id);
    setPayments((current) => current.filter((payment) => payment.id !== id));
  };

  const statusOptions: Array<{ label: string; value: PaymentStatus }> = [
    { label: "Created", value: "CREATED" },
    { label: "Initiated", value: "INITIATED" },
    { label: "Processing", value: "PROCESSING" },
    { label: "Success", value: "SUCCESS" },
    { label: "Failed", value: "FAILED" },
    { label: "Cancelled", value: "CANCELLED" }
  ];

  return (
    <LayoutShell
      title="Payments"
      description="Track payment initiation, search by status or currency, and create or maintain payment instructions with validation."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Payment Execution
            </p>
            <h3 className="mt-3 text-3xl font-semibold">Initiate and track</h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Search payment traffic, inspect status transitions, and maintain
              payment instructions from one operator workspace.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create payment
              </button>
              <div className="rounded-2xl border border-white/20 px-4 py-3 text-sm text-white/75">
                {
                  payments.filter((payment) => payment.status === "SUCCESS").length
                }{" "}
                successful payments
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Payments
              </p>
              <p className="mt-3 text-3xl font-semibold">{payments.length}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Total payment instructions available
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                In Flight
              </p>
              <p className="mt-3 text-3xl font-semibold">
                {
                  payments.filter((payment) =>
                    ["CREATED", "INITIATED", "PROCESSING"].includes(payment.status)
                  ).length
                }
              </p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Payments still moving through execution
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={6}
          loading={loading}
          error={error}
          onRetry={loadPayments}
          title="Payments"
          description="Search payment traffic, filter by status and currency, and open the full detail timeline."
          emptyState="No payments matched the current search or filters."
          data={payments}
          filters={[
            {
              key: "status",
              label: "Status",
              options: statusOptions
            },
            {
              key: "currency",
              label: "Currency",
              options: [
                { label: "EUR", value: "EUR" },
                { label: "GBP", value: "GBP" },
                { label: "USD", value: "USD" },
                { label: "AUD", value: "AUD" }
              ]
            }
          ]}
          columns={[
            { key: "id", header: "Payment ID", sortable: true },
            { key: "debtorAccountId", header: "Debtor Account", sortable: true },
            { key: "creditorName", header: "Creditor Name", sortable: true },
            {
              key: "amount",
              header: "Amount",
              sortable: true,
              sortValue: (row) => row.amount,
              render: (row) => formatMoney(row.amount, row.currency)
            },
            { key: "currency", header: "Currency", sortable: true },
            {
              key: "status",
              header: "Status",
              sortable: true,
              render: (row) => <StatusBadge status={row.status} />
            },
            { key: "initiatedAt", header: "Initiated At", sortable: true },
            {
              key: "actions",
              header: "Actions",
              render: (row) => (
                <div className="flex flex-wrap gap-2">
                  <Link
                    href={`/payments/${row.id}`}
                    className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink"
                  >
                    View details
                  </Link>
                  <button
                    type="button"
                    className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink"
                    onClick={() => openEditModal(row)}
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink"
                    onClick={() => handleDelete(row.id)}
                  >
                    Delete
                  </button>
                </div>
              )
            }
          ]}
        />
      </div>

      <ModalForm
        open={modalOpen}
        title={editingId ? "Edit payment" : "Create payment"}
        description="Enter beneficiary details, amount, and optional remarks. Validation is applied before the payment is saved."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel={editingId ? "Save payment" : "Create payment"}
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Debtor account ID
            </span>
            <select
              className={inputClassName}
              value={formState.debtorAccountId}
              onChange={(event) =>
                updateFormState("debtorAccountId", event.target.value)
              }
            >
              <option value="ACC-24018">ACC-24018</option>
              <option value="ACC-24011">ACC-24011</option>
              <option value="ACC-23992">ACC-23992</option>
              <option value="ACC-23974">ACC-23974</option>
            </select>
            {errors.debtorAccountId ? (
              <p className="text-sm text-rose-600">{errors.debtorAccountId}</p>
            ) : null}
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Creditor account number
            </span>
            <input
              className={inputClassName}
              value={formState.creditorAccountNumber}
              onChange={(event) =>
                updateFormState("creditorAccountNumber", event.target.value)
              }
              placeholder="DE89 3704 0044 0532 0199 10"
              required
            />
            {errors.creditorAccountNumber ? (
              <p className="text-sm text-rose-600">
                {errors.creditorAccountNumber}
              </p>
            ) : null}
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Creditor name
            </span>
            <input
              className={inputClassName}
              value={formState.creditorName}
              onChange={(event) =>
                updateFormState("creditorName", event.target.value)
              }
              placeholder="Novus Payroll Services"
              required
            />
            {errors.creditorName ? (
              <p className="text-sm text-rose-600">{errors.creditorName}</p>
            ) : null}
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Amount
            </span>
            <input
              type="number"
              min="0"
              step="0.01"
              className={inputClassName}
              value={formState.amount}
              onChange={(event) => updateFormState("amount", event.target.value)}
              placeholder="1000.00"
              required
            />
            {errors.amount ? (
              <p className="text-sm text-rose-600">{errors.amount}</p>
            ) : null}
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Currency
            </span>
            <select
              className={inputClassName}
              value={formState.currency}
              onChange={(event) => updateFormState("currency", event.target.value)}
            >
              <option value="EUR">EUR</option>
              <option value="GBP">GBP</option>
              <option value="USD">USD</option>
              <option value="AUD">AUD</option>
            </select>
            {errors.currency ? (
              <p className="text-sm text-rose-600">{errors.currency}</p>
            ) : null}
          </label>

          <label className="space-y-2 sm:col-span-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Remarks
            </span>
            <textarea
              className={`${inputClassName} min-h-28`}
              value={formState.remarks}
              onChange={(event) => updateFormState("remarks", event.target.value)}
              placeholder="Optional transfer notes"
            />
            <div className="flex items-center justify-between text-xs uppercase tracking-[0.2em] text-ink/45 dark:text-mist/45">
              <span>Optional</span>
              <span>{formState.remarks.length}/140</span>
            </div>
            {errors.remarks ? (
              <p className="text-sm text-rose-600">{errors.remarks}</p>
            ) : null}
          </label>
        </div>
      </ModalForm>
    </LayoutShell>
  );
}
