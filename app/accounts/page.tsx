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
import { Drawer } from "@/components/ui/drawer";
import { ModalForm } from "@/components/ui/modal-form";
import { StatusBadge } from "@/components/ui/status-badge";

type AccountStatus = "ACTIVE" | "INACTIVE" | "WARNING";
type AccountType = "Current" | "Savings" | "Credit";

type AccountRecord = {
  id: string;
  maskedAccountNumber: string;
  type: AccountType;
  currency: string;
  availableBalance: number;
  status: AccountStatus;
  iban: string;
  tenant: string;
  institution: string;
  bookedBalance: number;
  pendingBalance: number;
  lastUpdated: string;
};

type AccountFormState = {
  id: string;
  maskedAccountNumber: string;
  type: AccountType;
  currency: string;
  availableBalance: string;
  status: AccountStatus;
  iban: string;
  tenant: string;
  institution: string;
  bookedBalance: string;
  pendingBalance: string;
  lastUpdated: string;
};

const fallbackAccounts: AccountRecord[] = [
  {
    id: "ACC-24018",
    maskedAccountNumber: "•••• 4819",
    type: "Current",
    currency: "EUR",
    availableBalance: 18420.45,
    status: "ACTIVE",
    iban: "DE89 3704 0044 0532 0130 00",
    tenant: "Atlas Treasury",
    institution: "Bundesbank Connect",
    bookedBalance: 18192.12,
    pendingBalance: 228.33,
    lastUpdated: "2026-04-18 10:41"
  },
  {
    id: "ACC-24011",
    maskedAccountNumber: "•••• 1037",
    type: "Savings",
    currency: "GBP",
    availableBalance: 9330.08,
    status: "ACTIVE",
    iban: "GB82 WEST 1234 5698 7654 32",
    tenant: "Northwind Bank",
    institution: "Westminster API Hub",
    bookedBalance: 9300.08,
    pendingBalance: 30,
    lastUpdated: "2026-04-18 10:17"
  },
  {
    id: "ACC-23992",
    maskedAccountNumber: "•••• 9051",
    type: "Credit",
    currency: "USD",
    availableBalance: 2410.77,
    status: "WARNING",
    iban: "US00 TEST 0000 9051",
    tenant: "Harbor Credit",
    institution: "Coastal Card Network",
    bookedBalance: 2584.22,
    pendingBalance: -173.45,
    lastUpdated: "2026-04-18 09:54"
  },
  {
    id: "ACC-23974",
    maskedAccountNumber: "•••• 7740",
    type: "Current",
    currency: "EUR",
    availableBalance: 57221.1,
    status: "ACTIVE",
    iban: "FR14 2004 1010 0505 0001 3M02 606",
    tenant: "Cedar Finance",
    institution: "Paris Settlement Rail",
    bookedBalance: 56890.8,
    pendingBalance: 330.3,
    lastUpdated: "2026-04-18 09:23"
  },
  {
    id: "ACC-23948",
    maskedAccountNumber: "•••• 6604",
    type: "Savings",
    currency: "AUD",
    availableBalance: 12880.5,
    status: "INACTIVE",
    iban: "AU00 TEST 6604",
    tenant: "Lighthouse Wealth",
    institution: "Pacific Open Banking",
    bookedBalance: 12880.5,
    pendingBalance: 0,
    lastUpdated: "2026-04-18 08:44"
  }
];

const emptyFormState: AccountFormState = {
  id: "",
  maskedAccountNumber: "",
  type: "Current",
  currency: "EUR",
  availableBalance: "",
  status: "ACTIVE",
  iban: "",
  tenant: "",
  institution: "",
  bookedBalance: "",
  pendingBalance: "",
  lastUpdated: new Date().toISOString().slice(0, 16).replace("T", " ")
};

const inputClassName =
  "w-full rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function formatMoney(value: number, currency: string) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency
  }).format(value);
}

export default function AccountsPage() {
  const [accounts, setAccounts] = useState<AccountRecord[]>(fallbackAccounts);
  const [selectedAccount, setSelectedAccount] = useState<AccountRecord | null>(
    null
  );
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [formState, setFormState] = useState<AccountFormState>(emptyFormState);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAccounts = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<AccountRecord>("accounts", fallbackAccounts, {
        orderBy: "lastUpdated"
      });
      setAccounts(rows);
    } catch {
      setError("Unable to load account data.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAccounts();
  }, []);

  const openCreateModal = () => {
    setEditingId(null);
    setFormState(emptyFormState);
    setModalOpen(true);
  };

  const openEditModal = (account: AccountRecord) => {
    setEditingId(account.id);
    setFormState({
      id: account.id,
      maskedAccountNumber: account.maskedAccountNumber,
      type: account.type,
      currency: account.currency,
      availableBalance: String(account.availableBalance),
      status: account.status,
      iban: account.iban,
      tenant: account.tenant,
      institution: account.institution,
      bookedBalance: String(account.bookedBalance),
      pendingBalance: String(account.pendingBalance),
      lastUpdated: account.lastUpdated
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
    setEditingId(null);
  };

  const updateFormState = <K extends keyof AccountFormState>(
    key: K,
    value: AccountFormState[K]
  ) => {
    setFormState((current) => ({ ...current, [key]: value }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const nextAccount: AccountRecord = {
      id: formState.id.trim(),
      maskedAccountNumber: formState.maskedAccountNumber.trim(),
      type: formState.type,
      currency: formState.currency.trim(),
      availableBalance: Number(formState.availableBalance),
      status: formState.status,
      iban: formState.iban.trim(),
      tenant: formState.tenant.trim(),
      institution: formState.institution.trim(),
      bookedBalance: Number(formState.bookedBalance),
      pendingBalance: Number(formState.pendingBalance),
      lastUpdated: formState.lastUpdated.trim()
    };

    if (editingId) {
      await updateRecord<AccountRecord>(
        "accounts",
        fallbackAccounts,
        "id",
        editingId,
        nextAccount
      );
      setAccounts((current) =>
        current.map((account) => (account.id === editingId ? nextAccount : account))
      );
    } else {
      await createRecord<AccountRecord>("accounts", fallbackAccounts, nextAccount);
      setAccounts((current) => [nextAccount, ...current]);
    }

    closeModal();
  };

  const handleDelete = async (id: string) => {
    await deleteRecord<AccountRecord>("accounts", fallbackAccounts, "id", id);
    setAccounts((current) => current.filter((account) => account.id !== id));
    if (selectedAccount?.id === id) {
      setSelectedAccount(null);
    }
  };

  return (
    <LayoutShell
      title="Accounts"
      description="Inspect linked account inventory, current balances, and account-level operational state."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Account Inventory
            </p>
            <h3 className="mt-3 text-3xl font-semibold">Connected balances</h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Review account health, investigate stale balances, inspect details,
              and maintain account records from one operational workspace.
            </p>
            <div className="mt-6">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create account
              </button>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Linked Accounts
              </p>
              <p className="mt-3 text-3xl font-semibold">{accounts.length}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Accounts currently visible to the platform
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Warnings
              </p>
              <p className="mt-3 text-3xl font-semibold">
                {accounts.filter((account) => account.status === "WARNING").length}
              </p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Accounts requiring operational review
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={5}
          loading={loading}
          error={error}
          onRetry={loadAccounts}
          title="Accounts"
          description="View balances, sort by available funds, and manage account records."
          emptyState="No accounts are available for the current filters."
          data={accounts}
          columns={[
            { key: "id", header: "Account ID", sortable: true },
            {
              key: "maskedAccountNumber",
              header: "Masked Account Number"
            },
            { key: "type", header: "Type", sortable: true },
            { key: "currency", header: "Currency", sortable: true },
            {
              key: "availableBalance",
              header: "Available Balance",
              sortable: true,
              sortValue: (row) => row.availableBalance,
              render: (row) => formatMoney(row.availableBalance, row.currency)
            },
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
                    onClick={() => setSelectedAccount(row)}
                  >
                    View details
                  </button>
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
        title={editingId ? "Edit account" : "Create account"}
        description="Maintain account balances and operational metadata."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel={editingId ? "Save account" : "Create account"}
      >
        <div className="grid gap-4 sm:grid-cols-2">
          {(
            [
              ["id", "Account ID"],
              ["maskedAccountNumber", "Masked account number"],
              ["iban", "IBAN"],
              ["tenant", "Tenant"],
              ["institution", "Institution"],
              ["currency", "Currency"],
              ["availableBalance", "Available balance"],
              ["bookedBalance", "Booked balance"],
              ["pendingBalance", "Pending balance"],
              ["lastUpdated", "Last updated"]
            ] as const
          ).map(([key, label]) => (
            <label key={key} className="space-y-2">
              <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
                {label}
              </span>
              <input
                className={inputClassName}
                value={formState[key]}
                onChange={(event) => updateFormState(key, event.target.value)}
                required
              />
            </label>
          ))}
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Type
            </span>
            <select
              className={inputClassName}
              value={formState.type}
              onChange={(event) =>
                updateFormState("type", event.target.value as AccountType)
              }
            >
              <option value="Current">Current</option>
              <option value="Savings">Savings</option>
              <option value="Credit">Credit</option>
            </select>
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Status
            </span>
            <select
              className={inputClassName}
              value={formState.status}
              onChange={(event) =>
                updateFormState("status", event.target.value as AccountStatus)
              }
            >
              <option value="ACTIVE">ACTIVE</option>
              <option value="INACTIVE">INACTIVE</option>
              <option value="WARNING">WARNING</option>
            </select>
          </label>
        </div>
      </ModalForm>

      <Drawer
        open={selectedAccount !== null}
        title={selectedAccount?.id ?? "Account details"}
        description={
          selectedAccount
            ? `${selectedAccount.tenant} • ${selectedAccount.institution}`
            : undefined
        }
        onClose={() => setSelectedAccount(null)}
      >
        {selectedAccount ? (
          <div className="space-y-6">
            <div className="rounded-[24px] bg-ink px-5 py-6 text-white">
              <p className="text-xs uppercase tracking-[0.35em] text-white/60">
                Basic Info
              </p>
              <div className="mt-4 space-y-3 text-sm text-white/75">
                <p>Masked number: {selectedAccount.maskedAccountNumber}</p>
                <p>IBAN: {selectedAccount.iban}</p>
                <p>Type: {selectedAccount.type}</p>
                <p>Status: {selectedAccount.status}</p>
                <p>Last updated: {selectedAccount.lastUpdated}</p>
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-[#13201b]">
                <p className="text-xs uppercase tracking-[0.35em] text-accent">
                  Available
                </p>
                <p className="mt-3 text-3xl font-semibold">
                  {formatMoney(
                    selectedAccount.availableBalance,
                    selectedAccount.currency
                  )}
                </p>
              </div>
              <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-[#13201b]">
                <p className="text-xs uppercase tracking-[0.35em] text-accent">
                  Booked
                </p>
                <p className="mt-3 text-3xl font-semibold">
                  {formatMoney(
                    selectedAccount.bookedBalance,
                    selectedAccount.currency
                  )}
                </p>
              </div>
            </div>

            <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Balance Breakdown
              </p>
              <div className="mt-4 space-y-3">
                <div className="rounded-2xl bg-canvas px-4 py-4 dark:bg-white/5">
                  <p className="text-sm text-ink/60 dark:text-mist/60">
                    Pending balance
                  </p>
                  <p className="mt-1 text-xl font-semibold">
                    {formatMoney(
                      selectedAccount.pendingBalance,
                      selectedAccount.currency
                    )}
                  </p>
                </div>
                <div className="rounded-2xl bg-canvas px-4 py-4 dark:bg-white/5">
                  <p className="text-sm text-ink/60 dark:text-mist/60">Currency</p>
                  <p className="mt-1 text-xl font-semibold">
                    {selectedAccount.currency}
                  </p>
                </div>
              </div>
            </div>
          </div>
        ) : null}
      </Drawer>
    </LayoutShell>
  );
}
