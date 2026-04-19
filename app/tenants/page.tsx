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

type TenantStatus = "ACTIVE" | "INACTIVE";
type TenantPlan = "Starter" | "Growth" | "Enterprise";
type TenantRegion = "EU" | "UK" | "US" | "APAC";

type Tenant = {
  code: string;
  name: string;
  status: TenantStatus;
  plan: TenantPlan;
  region: TenantRegion;
  paymentsEnabled: boolean;
  createdDate: string;
};

type TenantFormState = {
  code: string;
  name: string;
  status: TenantStatus;
  plan: TenantPlan;
  region: TenantRegion;
  paymentsEnabled: boolean;
  createdDate: string;
};

const initialTenants: Tenant[] = [
  {
    code: "ATL",
    name: "Atlas Treasury",
    status: "ACTIVE",
    plan: "Enterprise",
    region: "EU",
    paymentsEnabled: true,
    createdDate: "2025-09-14"
  },
  {
    code: "NWB",
    name: "Northwind Bank",
    status: "ACTIVE",
    plan: "Growth",
    region: "UK",
    paymentsEnabled: true,
    createdDate: "2025-11-03"
  },
  {
    code: "HBC",
    name: "Harbor Credit",
    status: "INACTIVE",
    plan: "Starter",
    region: "US",
    paymentsEnabled: false,
    createdDate: "2026-01-19"
  },
  {
    code: "CDF",
    name: "Cedar Finance",
    status: "ACTIVE",
    plan: "Growth",
    region: "EU",
    paymentsEnabled: true,
    createdDate: "2026-02-06"
  },
  {
    code: "LHW",
    name: "Lighthouse Wealth",
    status: "ACTIVE",
    plan: "Enterprise",
    region: "APAC",
    paymentsEnabled: true,
    createdDate: "2026-02-28"
  },
  {
    code: "SVB",
    name: "Summit Vault Bank",
    status: "INACTIVE",
    plan: "Starter",
    region: "US",
    paymentsEnabled: false,
    createdDate: "2026-03-11"
  }
];

const emptyFormState: TenantFormState = {
  code: "",
  name: "",
  status: "ACTIVE",
  plan: "Starter",
  region: "EU",
  paymentsEnabled: true,
  createdDate: new Date().toISOString().slice(0, 10)
};

const inputClassName =
  "w-full rounded-2xl border border-line bg-canvas px-4 py-3 text-sm text-ink outline-none";

export default function TenantsPage() {
  const [tenants, setTenants] = useState<Tenant[]>(initialTenants);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingCode, setEditingCode] = useState<string | null>(null);
  const [formState, setFormState] = useState<TenantFormState>(emptyFormState);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadTenants = async () => {
    setLoading(true);
    setError(null);
    try {
      const rows = await readCollection<Tenant>("tenants", initialTenants, {
        orderBy: "createdDate"
      });
      setTenants(rows);
    } catch {
      setError("Unable to load tenants right now.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTenants();
  }, []);

  const activeCount = tenants.filter((tenant) => tenant.status === "ACTIVE").length;
  const paymentsEnabledCount = tenants.filter(
    (tenant) => tenant.paymentsEnabled
  ).length;

  const openCreateModal = () => {
    setEditingCode(null);
    setFormState({
      ...emptyFormState,
      createdDate: new Date().toISOString().slice(0, 10)
    });
    setModalOpen(true);
  };

  const openEditModal = (tenant: Tenant) => {
    setEditingCode(tenant.code);
    setFormState({
      code: tenant.code,
      name: tenant.name,
      status: tenant.status,
      plan: tenant.plan,
      region: tenant.region,
      paymentsEnabled: tenant.paymentsEnabled,
      createdDate: tenant.createdDate
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    setModalOpen(false);
    setEditingCode(null);
  };

  const updateFormState = <K extends keyof TenantFormState>(
    key: K,
    value: TenantFormState[K]
  ) => {
    setFormState((current) => ({
      ...current,
      [key]: value
    }));
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const nextTenant: Tenant = {
      code: formState.code.trim().toUpperCase(),
      name: formState.name.trim(),
      status: formState.status,
      plan: formState.plan,
      region: formState.region,
      paymentsEnabled: formState.paymentsEnabled,
      createdDate: formState.createdDate
    };

    if (!nextTenant.code || !nextTenant.name) {
      return;
    }

    if (editingCode) {
      await updateRecord<Tenant>(
        "tenants",
        initialTenants,
        "code",
        editingCode,
        nextTenant
      );
      setTenants((current) =>
        current.map((tenant) => (tenant.code === editingCode ? nextTenant : tenant))
      );
    } else {
      await createRecord<Tenant>("tenants", initialTenants, nextTenant);
      setTenants((current) => [nextTenant, ...current]);
    }

    closeModal();
  };

  const toggleStatus = async (tenantCode: string) => {
    const targetTenant = tenants.find((tenant) => tenant.code === tenantCode);
    if (!targetTenant) {
      return;
    }

    const nextStatus = targetTenant.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    await updateRecord<Tenant>("tenants", initialTenants, "code", tenantCode, {
      status: nextStatus
    });
    setTenants((current) =>
      current.map((tenant) =>
        tenant.code === tenantCode
          ? {
              ...tenant,
              status: nextStatus
            }
          : tenant
      )
    );
  };

  return (
    <LayoutShell
      title="Tenants"
      description="Manage tenant onboarding, commercial plans, regional coverage, and operational payment access."
    >
      <div className="space-y-8">
        <section className="grid gap-4 lg:grid-cols-[1.6fr,1fr]">
          <div className="rounded-[24px] bg-ink px-6 py-8 text-white">
            <p className="text-xs uppercase tracking-[0.35em] text-white/60">
              Tenant Operations
            </p>
            <h3 className="mt-3 text-3xl font-semibold">Portfolio control</h3>
            <p className="mt-4 max-w-2xl text-sm leading-6 text-white/70">
              Review tenant status, enable payments, and maintain regional setup
              from a single admin surface.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <button
                type="button"
                className="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-ink"
                onClick={openCreateModal}
              >
                Create tenant
              </button>
              <div className="rounded-2xl border border-white/20 px-4 py-3 text-sm text-white/75">
                {activeCount} active tenants
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <div className="rounded-[24px] border border-line bg-white p-6">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Coverage
              </p>
              <p className="mt-3 text-3xl font-semibold">{tenants.length}</p>
              <p className="mt-2 text-sm text-ink/60">
                Total tenants across active regions
              </p>
            </div>
            <div className="rounded-[24px] border border-line bg-white p-6">
              <p className="text-xs uppercase tracking-[0.35em] text-accent">
                Payments
              </p>
              <p className="mt-3 text-3xl font-semibold">{paymentsEnabledCount}</p>
              <p className="mt-2 text-sm text-ink/60">
                Tenants with payment initiation enabled
              </p>
            </div>
          </div>
        </section>

        <DataTable
          pageSize={6}
          loading={loading}
          error={error}
          onRetry={loadTenants}
          title="Tenant directory"
          description="Search, filter, and manage tenant onboarding and payment access."
          emptyState="No tenants matched the current search or filters."
          data={tenants}
          filters={[
            {
              key: "status",
              label: "Status",
              options: [
                { label: "Active", value: "ACTIVE" },
                { label: "Inactive", value: "INACTIVE" }
              ]
            },
            {
              key: "region",
              label: "Region",
              options: [
                { label: "EU", value: "EU" },
                { label: "UK", value: "UK" },
                { label: "US", value: "US" },
                { label: "APAC", value: "APAC" }
              ]
            }
          ]}
          columns={[
            { key: "code", header: "Tenant Code" },
            { key: "name", header: "Name" },
            {
              key: "status",
              header: "Status",
              render: (row) => <StatusBadge status={String(row.status)} />
            },
            { key: "plan", header: "Plan" },
            { key: "region", header: "Region" },
            {
              key: "paymentsEnabled",
              header: "Payments Enabled",
              render: (row) => (
                <span
                  className={[
                    "inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset",
                    row.paymentsEnabled
                      ? "bg-emerald-100 text-emerald-700 ring-emerald-200"
                      : "bg-slate-100 text-slate-600 ring-slate-200"
                  ].join(" ")}
                >
                  {row.paymentsEnabled ? "YES" : "NO"}
                </span>
              )
            },
            { key: "createdDate", header: "Created Date" },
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
                    onClick={() => toggleStatus(row.code)}
                  >
                    {row.status === "ACTIVE" ? "Deactivate" : "Activate"}
                  </button>
                </div>
              )
            }
          ]}
        />
      </div>

      <ModalForm
        open={modalOpen}
        title={editingCode ? "Edit tenant" : "Create tenant"}
        description="Capture commercial plan, region, and operational status for this tenant."
        onClose={closeModal}
        onSubmit={handleSubmit}
        submitLabel={editingCode ? "Save tenant" : "Create tenant"}
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Tenant code</span>
            <input
              className={inputClassName}
              value={formState.code}
              onChange={(event) => updateFormState("code", event.target.value)}
              placeholder="ATL"
              maxLength={8}
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Tenant name</span>
            <input
              className={inputClassName}
              value={formState.name}
              onChange={(event) => updateFormState("name", event.target.value)}
              placeholder="Atlas Treasury"
              required
            />
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Status</span>
            <select
              className={inputClassName}
              value={formState.status}
              onChange={(event) =>
                updateFormState("status", event.target.value as TenantStatus)
              }
            >
              <option value="ACTIVE">ACTIVE</option>
              <option value="INACTIVE">INACTIVE</option>
            </select>
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Plan</span>
            <select
              className={inputClassName}
              value={formState.plan}
              onChange={(event) =>
                updateFormState("plan", event.target.value as TenantPlan)
              }
            >
              <option value="Starter">Starter</option>
              <option value="Growth">Growth</option>
              <option value="Enterprise">Enterprise</option>
            </select>
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Region</span>
            <select
              className={inputClassName}
              value={formState.region}
              onChange={(event) =>
                updateFormState("region", event.target.value as TenantRegion)
              }
            >
              <option value="EU">EU</option>
              <option value="UK">UK</option>
              <option value="US">US</option>
              <option value="APAC">APAC</option>
            </select>
          </label>
          <label className="space-y-2">
            <span className="text-sm font-medium text-ink/70">Created date</span>
            <input
              type="date"
              className={inputClassName}
              value={formState.createdDate}
              onChange={(event) =>
                updateFormState("createdDate", event.target.value)
              }
              required
            />
          </label>
        </div>

        <label className="flex items-center justify-between rounded-2xl border border-line bg-canvas px-4 py-4">
          <div>
            <p className="text-sm font-medium">Payments enabled</p>
            <p className="mt-1 text-sm text-ink/60">
              Allow this tenant to initiate payment flows.
            </p>
          </div>
          <button
            type="button"
            className={[
              "inline-flex rounded-full px-4 py-2 text-sm font-semibold",
              formState.paymentsEnabled
                ? "bg-emerald-100 text-emerald-700"
                : "bg-slate-200 text-slate-700"
            ].join(" ")}
            onClick={() =>
              updateFormState("paymentsEnabled", !formState.paymentsEnabled)
            }
          >
            {formState.paymentsEnabled ? "Enabled" : "Disabled"}
          </button>
        </label>
      </ModalForm>
    </LayoutShell>
  );
}
