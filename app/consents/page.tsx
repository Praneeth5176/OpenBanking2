"use client";

import { useEffect, useState } from "react";
import { LayoutShell } from "@/components/layout-shell";
import {
  createRecord,
  readCollection,
  updateRecord
} from "@/lib/supabaseCrud";
import { DataTable } from "@/components/ui/data-table";
import { ModalForm } from "@/components/ui/modal-form";
import { StatusBadge } from "@/components/ui/status-badge";

type ConsentStatus = "CREATED" | "ACTIVE" | "EXPIRED" | "REVOKED";
type ConsentScope =
  | "accounts"
  | "balances"
  | "transactions"
  | "payments"
  | "beneficiaries";

type Consent = {
  id: string;
  user: string;
  client: string;
  scopes: ConsentScope[];
  status: ConsentStatus;
  grantedAt: string;
  expiresAt: string;
};

type ConsentFormState = {
  user: string;
  client: string;
  scopes: ConsentScope[];
  status: ConsentStatus;
  grantedAt: string;
  expiresAt: string;
};

const scopeOptions: ConsentScope[] = [
  "accounts",
  "balances",
  "transactions",
  "payments",
  "beneficiaries"
];

const initialConsents: Consent[] = [
  {
    id: "CNS-100241",
    user: "olivia.hale",
    client: "Atlas Treasury Web",
    scopes: ["accounts", "balances", "payments"],
    status: "ACTIVE",
    grantedAt: "2026-04-14 09:22",
    expiresAt: "2026-07-14 09:22"
  },
  {
    id: "CNS-100218",
    user: "marcus.lee",
    client: "Northwind Partner Portal",
    scopes: ["accounts", "transactions"],
    status: "CREATED",
    grantedAt: "2026-04-18 08:10",
    expiresAt: "2026-05-18 08:10"
  },
  {
    id: "CNS-100177",
    user: "sophia.reid",
    client: "Harbor Ops Console",
    scopes: ["balances", "transactions"],
    status: "REVOKED",
    grantedAt: "2026-03-03 12:34",
    expiresAt: "2026-06-03 12:34"
  },
  {
    id: "CNS-100132",
    user: "liam.turner",
    client: "Cedar Finance App",
    scopes: ["accounts", "payments"],
    status: "ACTIVE",
    grantedAt: "2026-04-11 14:48",
    expiresAt: "2026-07-11 14:48"
  },
  {
    id: "CNS-100089",
    user: "ava.mitchell",
    client: "Lighthouse Admin",
    scopes: ["accounts", "balances", "transactions", "beneficiaries"],
    status: "EXPIRED",
    grantedAt: "2026-01-08 11:16",
    expiresAt: "2026-04-08 11:16"
  },
  {
    id: "CNS-100044",
    user: "ethan.cross",
    client: "Atlas Treasury Web",
    scopes: ["accounts", "transactions"],
    status: "ACTIVE",
    grantedAt: "2026-04-09 16:02",
    expiresAt: "2026-07-09 16:02"
  }
];

const emptyFormState: ConsentFormState = {
  user: "",
  client: "Atlas Treasury Web",
  scopes: ["accounts"],
  status: "CREATED",
  grantedAt: new Date().toISOString().slice(0, 16),
  expiresAt: ""
};

const inputClassName =
  "w-full rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function toConsentId(seed: number) {
  return `CNS-${String(seed).padStart(6, "0")}`;
}

export default function ConsentsPage() {
  const [consents, setConsents] = useState<Consent[]>(initialConsents);
  const [modalOpen, setModalOpen] = useState(false);
  const [formState, setFormState] = useState<ConsentFormState>(emptyFormState);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadConsents = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<Consent>("consents", initialConsents, {
        orderBy: "grantedAt"
      });
      setConsents(rows);
    } catch {
      setError("Unable to load consents right now.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadConsents();
  }, []);

  const activeConsents = consents.filter(
    (consent) => consent.status === "ACTIVE"
  ).length;
  const revokedConsents = consents.filter(
    (consent) => consent.status === "REVOKED"
  ).length;

  const openCreateModal = () => {
    setFormState({
      ...emptyFormState,
      grantedAt: new Date().toISOString().slice(0, 16)
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
  };

  const updateFormState = <K extends keyof ConsentFormState>(
    key: K,
    value: ConsentFormState[K]
  ) => {
    setFormState((current) => ({
      ...current,
      [key]: value
    }));
  };

  const toggleScope = (scope: ConsentScope) => {
    setFormState((current) => ({
      ...current,
      scopes: current.scopes.includes(scope)
        ? current.scopes.filter((item) => item !== scope)
        : [...current.scopes, scope]
    }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (
      !formState.user.trim() ||
      formState.scopes.length === 0 ||
      !formState.expiresAt
    ) {
      return;
    }

    const nextConsent: Consent = {
      id: toConsentId(100000 + consents.length + 1),
      user: formState.user.trim(),
      client: formState.client,
      scopes: formState.scopes,
      status: formState.status,
      grantedAt: formState.grantedAt.replace("T", " "),
      expiresAt: formState.expiresAt.replace("T", " ")
    };

    await createRecord<Consent>("consents", initialConsents, nextConsent);
    setConsents((current) => [nextConsent, ...current]);
    closeModal();
  };

  const revokeConsent = async (id: string) => {
    const targetConsent = consents.find((consent) => consent.id === id);
    if (!targetConsent || targetConsent.status === "REVOKED") {
      return;
    }

    await updateRecord<Consent>("consents", initialConsents, "id", id, {
      status: "REVOKED"
    });
    setConsents((current) =>
      current.map((consent) =>
        consent.id === id ? { ...consent, status: "REVOKED" } : consent
      )
    );
  };

  return (
    <LayoutShell
      title="Consents"
      description="Observe authorization lifecycle, create new grants, and revoke access when a customer or operator requests it."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Consent Registry
            </p>
            <h3 className="mt-3 text-3xl font-semibold">
              Authorization lifecycle
            </h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Track live consent grants, identify expirations, and revoke access
              from a single operational control surface.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create consent
              </button>
              <div className="rounded-2xl border border-white/20 px-4 py-3 text-sm text-white/75">
                {activeConsents} active consents
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Registry Size
              </p>
              <p className="mt-3 text-3xl font-semibold">{consents.length}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Total consent records tracked
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Revoked
              </p>
              <p className="mt-3 text-3xl font-semibold">{revokedConsents}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Consents revoked by user or operator action
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={6}
          loading={loading}
          error={error}
          emptyState="No consent records are available yet."
          data={consents}
          filters={[
            {
              key: "status",
              label: "Status",
              options: [
                { label: "Created", value: "CREATED" },
                { label: "Active", value: "ACTIVE" },
                { label: "Expired", value: "EXPIRED" },
                { label: "Revoked", value: "REVOKED" }
              ]
            }
          ]}
          columns={[
            { key: "id", header: "Consent ID" },
            { key: "user", header: "User" },
            { key: "client", header: "Client" },
            {
              key: "scopes",
              header: "Scopes",
              render: (row) => (
                <div className="flex flex-wrap gap-2">
                  {row.scopes.map((scope) => (
                    <span
                      key={scope}
                      className="rounded-full bg-white px-2.5 py-1 text-xs font-semibold text-ink ring-1 ring-line dark:bg-white/10 dark:text-mist dark:ring-white/10"
                    >
                      {scope}
                    </span>
                  ))}
                </div>
              )
            },
            {
              key: "status",
              header: "Status",
              render: (row) => <StatusBadge status={row.status} />
            },
            { key: "grantedAt", header: "Granted At" },
            { key: "expiresAt", header: "Expires At" },
            {
              key: "actions",
              header: "Actions",
              render: (row) => (
                <button
                  type="button"
                  className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink disabled:cursor-not-allowed disabled:opacity-40 dark:border-white/10 dark:bg-white/5 dark:text-mist"
                  onClick={() => revokeConsent(row.id)}
                  disabled={row.status === "REVOKED" || row.status === "EXPIRED"}
                >
                  Revoke
                </button>
              )
            }
          ]}
        />
      </div>

      <ModalForm
        open={modalOpen}
        title="Create consent"
        description="Register a new authorization record with its scope set and validity window."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel="Create consent"
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              User
            </span>
            <input
              className={inputClassName}
              value={formState.user}
              onChange={(event) => updateFormState("user", event.target.value)}
              placeholder="olivia.hale"
              required
            />
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Client
            </span>
            <select
              className={inputClassName}
              value={formState.client}
              onChange={(event) => updateFormState("client", event.target.value)}
            >
              <option value="Atlas Treasury Web">Atlas Treasury Web</option>
              <option value="Northwind Partner Portal">
                Northwind Partner Portal
              </option>
              <option value="Harbor Ops Console">Harbor Ops Console</option>
              <option value="Cedar Finance App">Cedar Finance App</option>
              <option value="Lighthouse Admin">Lighthouse Admin</option>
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
                updateFormState("status", event.target.value as ConsentStatus)
              }
            >
              <option value="CREATED">CREATED</option>
              <option value="ACTIVE">ACTIVE</option>
              <option value="EXPIRED">EXPIRED</option>
              <option value="REVOKED">REVOKED</option>
            </select>
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Granted at
            </span>
            <input
              type="datetime-local"
              className={inputClassName}
              value={formState.grantedAt}
              onChange={(event) =>
                updateFormState("grantedAt", event.target.value)
              }
              required
            />
          </label>

          <label className="space-y-2 sm:col-span-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Expires at
            </span>
            <input
              type="datetime-local"
              className={inputClassName}
              value={formState.expiresAt}
              onChange={(event) =>
                updateFormState("expiresAt", event.target.value)
              }
              required
            />
          </label>
        </div>

        <div className="rounded-[24px] border border-line bg-canvas p-4 dark:border-white/10 dark:bg-white/5">
          <p className="text-sm font-medium text-ink/70 dark:text-mist/70">
            Scopes
          </p>
          <div className="mt-4 flex flex-wrap gap-2">
            {scopeOptions.map((scope) => {
              const selected = formState.scopes.includes(scope);

              return (
                <button
                  key={scope}
                  type="button"
                  className={[
                    "rounded-full px-3 py-2 text-sm font-medium transition",
                    selected
                      ? "bg-accent text-white"
                      : "bg-white text-ink ring-1 ring-line dark:bg-white/10 dark:text-mist dark:ring-white/10"
                  ].join(" ")}
                  onClick={() => toggleScope(scope)}
                >
                  {scope}
                </button>
              );
            })}
          </div>
        </div>
      </ModalForm>
    </LayoutShell>
  );
}
