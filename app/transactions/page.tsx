"use client";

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

type TransactionType = "CARD" | "TRANSFER" | "DIRECT_DEBIT" | "REFUND";
type TransactionStatus = "SUCCESS" | "FAILED" | "PENDING";

type TransactionRecord = {
  id: string;
  accountId: string;
  type: TransactionType;
  amount: number;
  currency: string;
  merchant: string;
  date: string;
  status: TransactionStatus;
};

type TransactionFormState = {
  id: string;
  accountId: string;
  type: TransactionType;
  amount: string;
  currency: string;
  merchant: string;
  date: string;
  status: TransactionStatus;
};

const fallbackTransactions: TransactionRecord[] = [
  {
    id: "TRX-810421",
    accountId: "ACC-24018",
    type: "TRANSFER",
    amount: 2840.22,
    currency: "EUR",
    merchant: "SEPA Settlement",
    date: "2026-04-18",
    status: "SUCCESS"
  },
  {
    id: "TRX-810419",
    accountId: "ACC-24011",
    type: "CARD",
    amount: 122.4,
    currency: "GBP",
    merchant: "Cloud Desk Ltd",
    date: "2026-04-18",
    status: "SUCCESS"
  },
  {
    id: "TRX-810417",
    accountId: "ACC-23992",
    type: "DIRECT_DEBIT",
    amount: 310.55,
    currency: "USD",
    merchant: "Coastal Utilities",
    date: "2026-04-17",
    status: "PENDING"
  },
  {
    id: "TRX-810403",
    accountId: "ACC-23974",
    type: "TRANSFER",
    amount: 47120,
    currency: "EUR",
    merchant: "Treasury Sweep",
    date: "2026-04-17",
    status: "SUCCESS"
  },
  {
    id: "TRX-810398",
    accountId: "ACC-23948",
    type: "REFUND",
    amount: 84.1,
    currency: "AUD",
    merchant: "Pacific Travel",
    date: "2026-04-16",
    status: "SUCCESS"
  },
  {
    id: "TRX-810382",
    accountId: "ACC-24018",
    type: "CARD",
    amount: 47.3,
    currency: "EUR",
    merchant: "Metro Fuel",
    date: "2026-04-16",
    status: "FAILED"
  },
  {
    id: "TRX-810374",
    accountId: "ACC-24011",
    type: "TRANSFER",
    amount: 990.85,
    currency: "GBP",
    merchant: "Partner Reimbursement",
    date: "2026-04-15",
    status: "SUCCESS"
  },
  {
    id: "TRX-810366",
    accountId: "ACC-23974",
    type: "DIRECT_DEBIT",
    amount: 1330.48,
    currency: "EUR",
    merchant: "Infrastructure Leasing",
    date: "2026-04-15",
    status: "PENDING"
  },
  {
    id: "TRX-810351",
    accountId: "ACC-23992",
    type: "CARD",
    amount: 215.97,
    currency: "USD",
    merchant: "Harbor Office Supply",
    date: "2026-04-14",
    status: "SUCCESS"
  },
  {
    id: "TRX-810344",
    accountId: "ACC-24018",
    type: "REFUND",
    amount: 61.22,
    currency: "EUR",
    merchant: "Nordic Airlines",
    date: "2026-04-14",
    status: "SUCCESS"
  }
];

const emptyFormState: TransactionFormState = {
  id: "",
  accountId: "",
  type: "TRANSFER",
  amount: "",
  currency: "EUR",
  merchant: "",
  date: "2026-04-18",
  status: "SUCCESS"
};

const inputClassName =
  "rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function formatMoney(value: number, currency: string) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency
  }).format(value);
}

export default function TransactionsPage() {
  const [transactions, setTransactions] =
    useState<TransactionRecord[]>(fallbackTransactions);
  const [dateFrom, setDateFrom] = useState("2026-04-14");
  const [dateTo, setDateTo] = useState("2026-04-18");
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [formState, setFormState] = useState<TransactionFormState>(emptyFormState);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadTransactions = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<TransactionRecord>(
        "transactions",
        fallbackTransactions,
        {
          orderBy: "date"
        }
      );
      setTransactions(rows);
    } catch {
      setError("Unable to load transactions.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTransactions();
  }, []);

  const openCreateModal = () => {
    setEditingId(null);
    setFormState(emptyFormState);
    setModalOpen(true);
  };

  const openEditModal = (transaction: TransactionRecord) => {
    setEditingId(transaction.id);
    setFormState({
      id: transaction.id,
      accountId: transaction.accountId,
      type: transaction.type,
      amount: String(transaction.amount),
      currency: transaction.currency,
      merchant: transaction.merchant,
      date: transaction.date,
      status: transaction.status
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
    setEditingId(null);
  };

  const updateFormState = <K extends keyof TransactionFormState>(
    key: K,
    value: TransactionFormState[K]
  ) => {
    setFormState((current) => ({ ...current, [key]: value }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const nextTransaction: TransactionRecord = {
      id: formState.id.trim(),
      accountId: formState.accountId.trim(),
      type: formState.type,
      amount: Number(formState.amount),
      currency: formState.currency.trim(),
      merchant: formState.merchant.trim(),
      date: formState.date.trim(),
      status: formState.status
    };

    if (editingId) {
      await updateRecord<TransactionRecord>(
        "transactions",
        fallbackTransactions,
        "id",
        editingId,
        nextTransaction
      );
      setTransactions((current) =>
        current.map((transaction) =>
          transaction.id === editingId ? nextTransaction : transaction
        )
      );
    } else {
      await createRecord<TransactionRecord>(
        "transactions",
        fallbackTransactions,
        nextTransaction
      );
      setTransactions((current) => [nextTransaction, ...current]);
    }

    closeModal();
  };

  const handleDelete = async (id: string) => {
    await deleteRecord<TransactionRecord>(
      "transactions",
      fallbackTransactions,
      "id",
      id
    );
    setTransactions((current) =>
      current.filter((transaction) => transaction.id !== id)
    );
  };

  const filteredByDate = transactions.filter((transaction) => {
    if (dateFrom && transaction.date < dateFrom) {
      return false;
    }
    if (dateTo && transaction.date > dateTo) {
      return false;
    }
    return true;
  });

  return (
    <LayoutShell
      title="Transactions"
      description="Analyze transaction ingestion, browse operational status, and inspect volumes with sortable records."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Transaction Stream
            </p>
            <h3 className="mt-3 text-3xl font-semibold">
              Search and reconcile
            </h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Filter by date window and type, then sort by amount, account, or
              transaction date to investigate exceptions and volume spikes.
            </p>
            <div className="mt-6">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create transaction
              </button>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                In Range
              </p>
              <p className="mt-3 text-3xl font-semibold">
                {filteredByDate.length}
              </p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Transactions matched by the selected date range
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Failed
              </p>
              <p className="mt-3 text-3xl font-semibold">
                {
                  filteredByDate.filter(
                    (transaction) => transaction.status === "FAILED"
                  ).length
                }
              </p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Failed transactions in the current range
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={6}
          loading={loading}
          error={error}
          onRetry={loadTransactions}
          title="Transactions"
          description="Search transaction history with date filters, sorting, pagination, and CRUD actions."
          emptyState="No transactions matched the selected range or filters."
          data={filteredByDate}
          filters={[
            {
              key: "type",
              label: "Type",
              options: [
                { label: "Card", value: "CARD" },
                { label: "Transfer", value: "TRANSFER" },
                { label: "Direct Debit", value: "DIRECT_DEBIT" },
                { label: "Refund", value: "REFUND" }
              ]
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
            { key: "id", header: "Transaction ID", sortable: true },
            { key: "accountId", header: "Account ID", sortable: true },
            { key: "type", header: "Type", sortable: true },
            {
              key: "amount",
              header: "Amount",
              sortable: true,
              sortValue: (row) => row.amount,
              render: (row) => formatMoney(row.amount, row.currency)
            },
            { key: "currency", header: "Currency", sortable: true },
            { key: "merchant", header: "Merchant", sortable: true },
            { key: "date", header: "Date", sortable: true },
            {
              key: "status",
              header: "Status",
              sortable: true,
              render: (row) => <StatusBadge status={row.status} />
            },
            {
              key: "actions",
              header: "Actions",
              render: (row) => (
                <div className="flex flex-wrap gap-2">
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
        title={editingId ? "Edit transaction" : "Create transaction"}
        description="Maintain transaction history records for reconciliation and testing."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel={editingId ? "Save transaction" : "Create transaction"}
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Transaction ID
            </span>
            <input
              className={inputClassName}
              value={formState.id}
              onChange={(event) => updateFormState("id", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Account ID
            </span>
            <input
              className={inputClassName}
              value={formState.accountId}
              onChange={(event) => updateFormState("accountId", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Type
            </span>
            <select
              className={inputClassName}
              value={formState.type}
              onChange={(event) =>
                updateFormState("type", event.target.value as TransactionType)
              }
            >
              <option value="CARD">CARD</option>
              <option value="TRANSFER">TRANSFER</option>
              <option value="DIRECT_DEBIT">DIRECT_DEBIT</option>
              <option value="REFUND">REFUND</option>
            </select>
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Amount
            </span>
            <input
              type="number"
              step="0.01"
              className={inputClassName}
              value={formState.amount}
              onChange={(event) => updateFormState("amount", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Currency
            </span>
            <input
              className={inputClassName}
              value={formState.currency}
              onChange={(event) => updateFormState("currency", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Merchant
            </span>
            <input
              className={inputClassName}
              value={formState.merchant}
              onChange={(event) => updateFormState("merchant", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Date
            </span>
            <input
              type="date"
              className={inputClassName}
              value={formState.date}
              onChange={(event) => updateFormState("date", event.target.value)}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Status
            </span>
            <select
              className={inputClassName}
              value={formState.status}
              onChange={(event) =>
                updateFormState("status", event.target.value as TransactionStatus)
              }
            >
              <option value="SUCCESS">SUCCESS</option>
              <option value="FAILED">FAILED</option>
              <option value="PENDING">PENDING</option>
            </select>
          </label>
        </div>
      </ModalForm>
    </LayoutShell>
  );
}
