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

type Scope =
  | "accounts.read"
  | "balances.read"
  | "transactions.read"
  | "payments.create"
  | "payments.read"
  | "consents.read";

type ClientRecord = {
  id: string;
  name: string;
  tenant: string;
  scopes: Scope[];
  redirectUris: string[];
  active: boolean;
};

type ClientFormState = {
  name: string;
  tenant: string;
  redirectUris: string;
  allowedScopes: Scope[];
};

const scopeOptions: Scope[] = [
  "accounts.read",
  "balances.read",
  "transactions.read",
  "payments.create",
  "payments.read",
  "consents.read"
];

const initialClients: ClientRecord[] = [
  {
    id: "cli_atlas_web",
    name: "Atlas Treasury Web",
    tenant: "Atlas Treasury",
    scopes: ["accounts.read", "transactions.read", "payments.create"],
    redirectUris: [
      "https://atlas.example.com/oauth/callback",
      "https://atlas.example.com/oauth/mobile"
    ],
    active: true
  },
  {
    id: "cli_northwind_portal",
    name: "Northwind Partner Portal",
    tenant: "Northwind Bank",
    scopes: ["accounts.read", "balances.read", "consents.read"],
    redirectUris: ["https://partners.northwind.example.com/callback"],
    active: true
  },
  {
    id: "cli_harbor_ops",
    name: "Harbor Ops Console",
    tenant: "Harbor Credit",
    scopes: ["payments.read", "transactions.read"],
    redirectUris: ["https://ops.harbor.example.com/auth/callback"],
    active: false
  },
  {
    id: "cli_cedar_app",
    name: "Cedar Finance App",
    tenant: "Cedar Finance",
    scopes: ["accounts.read", "payments.create", "payments.read"],
    redirectUris: [
      "https://app.cedar.example.com/callback",
      "https://app.cedar.example.com/refresh"
    ],
    active: true
  },
  {
    id: "cli_lighthouse_admin",
    name: "Lighthouse Admin",
    tenant: "Lighthouse Wealth",
    scopes: ["accounts.read", "balances.read", "transactions.read", "consents.read"],
    redirectUris: ["https://admin.lighthouse.example.com/oidc/callback"],
    active: true
  }
];

const emptyFormState: ClientFormState = {
  name: "",
  tenant: "Atlas Treasury",
  redirectUris: "",
  allowedScopes: ["accounts.read"]
};

const inputClassName =
  "w-full rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function toClientId(name: string) {
  return `cli_${name.trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "")}`;
}

export default function ClientsPage() {
  const [clients, setClients] = useState<ClientRecord[]>(initialClients);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [formState, setFormState] = useState<ClientFormState>(emptyFormState);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadClients = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<ClientRecord>("clients", initialClients, {
        orderBy: "name",
        ascending: true
      });
      setClients(rows);
    } catch {
      setError("Unable to load clients right now.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadClients();
  }, []);

  const activeClients = clients.filter((client) => client.active).length;
  const paymentCapable = clients.filter((client) =>
    client.scopes.includes("payments.create")
  ).length;

  const openCreateModal = () => {
    setEditingId(null);
    setFormState(emptyFormState);
    setModalOpen(true);
  };

  const openEditModal = (client: ClientRecord) => {
    setEditingId(client.id);
    setFormState({
      name: client.name,
      tenant: client.tenant,
      redirectUris: client.redirectUris.join("\n"),
      allowedScopes: client.scopes
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
    setEditingId(null);
  };

  const updateFormState = <K extends keyof ClientFormState>(
    key: K,
    value: ClientFormState[K]
  ) => {
    setFormState((current) => ({
      ...current,
      [key]: value
    }));
  };

  const toggleScope = (scope: Scope) => {
    setFormState((current) => ({
      ...current,
      allowedScopes: current.allowedScopes.includes(scope)
        ? current.allowedScopes.filter((item) => item !== scope)
        : [...current.allowedScopes, scope]
    }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const redirectUris = formState.redirectUris
      .split("\n")
      .map((item) => item.trim())
      .filter(Boolean);

    if (!formState.name.trim() || redirectUris.length === 0) {
      return;
    }

    const nextClient: ClientRecord = {
      id: editingId ?? toClientId(formState.name),
      name: formState.name.trim(),
      tenant: formState.tenant,
      scopes: formState.allowedScopes,
      redirectUris,
      active: editingId
        ? clients.find((client) => client.id === editingId)?.active ?? true
        : true
    };

    if (editingId) {
      await updateRecord<ClientRecord>(
        "clients",
        initialClients,
        "id",
        editingId,
        nextClient
      );
      setClients((current) =>
        current.map((client) => (client.id === editingId ? nextClient : client))
      );
    } else {
      await createRecord<ClientRecord>("clients", initialClients, nextClient);
      setClients((current) => [nextClient, ...current]);
    }

    closeModal();
  };

  const deactivateClient = async (id: string) => {
    await updateRecord<ClientRecord>("clients", initialClients, "id", id, {
      active: false
    });
    setClients((current) =>
      current.map((client) =>
        client.id === id ? { ...client, active: false } : client
      )
    );
  };

  return (
    <LayoutShell
      title="Clients"
      description="Review connected applications, allowed scopes, redirect handling, and activation state."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Client Registry
            </p>
            <h3 className="mt-3 text-3xl font-semibold">Application access</h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Maintain OAuth client definitions, redirect URI lists, and scope
              assignments from one admin surface.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create client
              </button>
              <div className="rounded-2xl border border-white/20 px-4 py-3 text-sm text-white/75">
                {activeClients} active clients
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Registry Size
              </p>
              <p className="mt-3 text-3xl font-semibold">{clients.length}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Total connected application clients
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6 dark:border-white/10 dark:bg-[#13201b]">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Payment Scope
              </p>
              <p className="mt-3 text-3xl font-semibold">{paymentCapable}</p>
              <p className="mt-2 text-sm text-ink/60 dark:text-mist/60">
                Clients allowed to create payments
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={5}
          loading={loading}
          error={error}
          emptyState="No clients are available yet."
          data={clients}
          columns={[
            { key: "name", header: "Client Name" },
            { key: "id", header: "Client ID" },
            { key: "tenant", header: "Tenant" },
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
              key: "redirectUris",
              header: "Redirect URIs",
              render: (row) => (
                <div className="space-y-1">
                  {row.redirectUris.map((uri) => (
                    <p
                      key={uri}
                      className="break-all text-xs text-ink/70 dark:text-mist/65"
                    >
                      {uri}
                    </p>
                  ))}
                </div>
              )
            },
            {
              key: "active",
              header: "Active",
              render: (row) => (
                <StatusBadge status={row.active ? "ACTIVE" : "INACTIVE"} />
              )
            },
            {
              key: "actions",
              header: "Actions",
              render: (row) => (
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink dark:border-white/10 dark:bg-white/5 dark:text-mist"
                    onClick={() => openEditModal(row)}
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    className="rounded-full border border-line bg-white px-3 py-2 text-xs font-semibold text-ink disabled:cursor-not-allowed disabled:opacity-40 dark:border-white/10 dark:bg-white/5 dark:text-mist"
                    onClick={() => deactivateClient(row.id)}
                    disabled={!row.active}
                  >
                    Deactivate
                  </button>
                </div>
              )
            }
          ]}
        />
      </div>

      <ModalForm
        open={modalOpen}
        title={editingId ? "Edit client" : "Create client"}
        description="Define redirect callbacks and scope access for a tenant-owned application client."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel={editingId ? "Save client" : "Create client"}
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2 sm:col-span-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Client name
            </span>
            <input
              className={inputClassName}
              value={formState.name}
              onChange={(event) => updateFormState("name", event.target.value)}
              placeholder="Atlas Treasury Web"
              required
            />
          </label>

          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Tenant
            </span>
            <select
              className={inputClassName}
              value={formState.tenant}
              onChange={(event) => updateFormState("tenant", event.target.value)}
            >
              <option value="Atlas Treasury">Atlas Treasury</option>
              <option value="Northwind Bank">Northwind Bank</option>
              <option value="Harbor Credit">Harbor Credit</option>
              <option value="Cedar Finance">Cedar Finance</option>
              <option value="Lighthouse Wealth">Lighthouse Wealth</option>
            </select>
          </label>

          <div className="rounded-2xl border border-line bg-canvas px-4 py-3 dark:border-white/10 dark:bg-white/5">
            <p className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Generated client ID
            </p>
            <p className="mt-2 break-all text-sm text-ink/60 dark:text-mist/60">
              {editingId ?? toClientId(formState.name || "new-client")}
            </p>
          </div>

          <label className="space-y-2 sm:col-span-2">
            <span className="text-sm font-medium text-ink/70 dark:text-mist/70">
              Redirect URIs
            </span>
            <textarea
              className={`${inputClassName} min-h-32`}
              value={formState.redirectUris}
              onChange={(event) =>
                updateFormState("redirectUris", event.target.value)
              }
              placeholder={"https://app.example.com/callback\nhttps://app.example.com/refresh"}
              required
            />
            <p className="text-xs uppercase tracking-[0.2em] text-ink/45 dark:text-mist/45">
              One URI per line
            </p>
          </label>
        </div>

        <div className="rounded-[24px] border border-line bg-canvas p-4 dark:border-white/10 dark:bg-white/5">
          <p className="text-sm font-medium text-ink/70 dark:text-mist/70">
            Allowed scopes
          </p>
          <div className="mt-4 flex flex-wrap gap-2">
            {scopeOptions.map((scope) => {
              const selected = formState.allowedScopes.includes(scope);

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
