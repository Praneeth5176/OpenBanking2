create extension if not exists pgcrypto;

create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new."updatedAt" = timezone('utc', now());
  return new;
end;
$$;

do $$
begin
  if not exists (
    select 1 from pg_type where typname = 'tenant_status'
  ) then
    create type public.tenant_status as enum ('ACTIVE', 'INACTIVE');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'tenant_plan'
  ) then
    create type public.tenant_plan as enum ('Starter', 'Growth', 'Enterprise');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'tenant_region'
  ) then
    create type public.tenant_region as enum ('EU', 'UK', 'US', 'APAC');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'account_status'
  ) then
    create type public.account_status as enum ('ACTIVE', 'INACTIVE', 'WARNING');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'account_type'
  ) then
    create type public.account_type as enum ('Current', 'Savings', 'Credit');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'transaction_type'
  ) then
    create type public.transaction_type as enum ('CARD', 'TRANSFER', 'DIRECT_DEBIT', 'REFUND');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'transaction_status'
  ) then
    create type public.transaction_status as enum ('SUCCESS', 'FAILED', 'PENDING');
  end if;

  if not exists (
    select 1 from pg_type where typname = 'payment_status'
  ) then
    create type public.payment_status as enum (
      'CREATED',
      'INITIATED',
      'PROCESSING',
      'SUCCESS',
      'FAILED',
      'CANCELLED'
    );
  end if;

  if not exists (
    select 1 from pg_type where typname = 'consent_status'
  ) then
    create type public.consent_status as enum ('CREATED', 'ACTIVE', 'EXPIRED', 'REVOKED');
  end if;
end
$$;

create table if not exists public.tenants (
  code text primary key,
  name text not null unique,
  status public.tenant_status not null default 'ACTIVE',
  plan public.tenant_plan not null default 'Starter',
  region public.tenant_region not null default 'EU',
  "paymentsEnabled" boolean not null default true,
  "createdDate" date not null default current_date,
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now())
);

create table if not exists public.clients (
  id text primary key,
  "tenantCode" text not null references public.tenants (code) on update cascade on delete restrict,
  name text not null,
  scopes jsonb not null default '[]'::jsonb,
  "redirectUris" jsonb not null default '[]'::jsonb,
  active boolean not null default true,
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now()),
  constraint clients_redirect_uris_is_array check (jsonb_typeof("redirectUris") = 'array'),
  constraint clients_scopes_is_array check (jsonb_typeof(scopes) = 'array')
);

create table if not exists public.consents (
  id text primary key,
  "tenantCode" text not null references public.tenants (code) on update cascade on delete restrict,
  "clientId" text not null references public.clients (id) on update cascade on delete restrict,
  "userId" uuid null references auth.users (id) on update cascade on delete set null,
  "userIdentifier" text not null,
  scopes jsonb not null default '[]'::jsonb,
  status public.consent_status not null default 'CREATED',
  "grantedAt" timestamptz not null,
  "expiresAt" timestamptz not null,
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now()),
  constraint consents_scopes_is_array check (jsonb_typeof(scopes) = 'array'),
  constraint consents_expiry_after_grant check ("expiresAt" > "grantedAt")
);

create table if not exists public.accounts (
  id text primary key,
  "tenantCode" text not null references public.tenants (code) on update cascade on delete restrict,
  "maskedAccountNumber" text not null,
  type public.account_type not null,
  currency text not null,
  "availableBalance" numeric(18, 2) not null default 0,
  status public.account_status not null default 'ACTIVE',
  iban text not null,
  institution text not null,
  "bookedBalance" numeric(18, 2) not null default 0,
  "pendingBalance" numeric(18, 2) not null default 0,
  "lastUpdated" timestamptz not null default timezone('utc', now()),
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now()),
  constraint accounts_currency_length check (char_length(currency) between 3 and 5)
);

create table if not exists public.transactions (
  id text primary key,
  "accountId" text not null references public.accounts (id) on update cascade on delete cascade,
  type public.transaction_type not null,
  amount numeric(18, 2) not null,
  currency text not null,
  merchant text not null,
  date date not null,
  status public.transaction_status not null,
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now()),
  constraint transactions_currency_length check (char_length(currency) between 3 and 5)
);

create table if not exists public.payments (
  id text primary key,
  "tenantCode" text not null references public.tenants (code) on update cascade on delete restrict,
  "debtorAccountId" text not null references public.accounts (id) on update cascade on delete restrict,
  "creditorAccountNumber" text not null,
  "creditorName" text not null,
  amount numeric(18, 2) not null,
  currency text not null,
  status public.payment_status not null default 'CREATED',
  "initiatedAt" timestamptz not null default timezone('utc', now()),
  remarks text not null default '',
  rail text not null,
  "createdBy" uuid null references auth.users (id) on update cascade on delete set null,
  "createdAt" timestamptz not null default timezone('utc', now()),
  "updatedAt" timestamptz not null default timezone('utc', now()),
  constraint payments_currency_length check (char_length(currency) between 3 and 5)
);

create table if not exists public.payment_status_history (
  id uuid primary key default gen_random_uuid(),
  "paymentId" text not null references public.payments (id) on update cascade on delete cascade,
  status public.payment_status not null,
  "changedAt" timestamptz not null default timezone('utc', now()),
  detail text not null,
  "changedBy" uuid null references auth.users (id) on update cascade on delete set null
);

create table if not exists public.audit_logs (
  "requestId" text primary key,
  "tenantCode" text null references public.tenants (code) on update cascade on delete set null,
  actor text not null,
  action text not null,
  resource text not null,
  payload jsonb not null default '{}'::jsonb,
  "eventTime" timestamptz not null default timezone('utc', now()),
  "createdAt" timestamptz not null default timezone('utc', now()),
  constraint audit_logs_payload_is_object check (jsonb_typeof(payload) = 'object')
);

create index if not exists idx_tenants_status on public.tenants (status);
create index if not exists idx_tenants_region on public.tenants (region);
create index if not exists idx_clients_tenant_code on public.clients ("tenantCode");
create index if not exists idx_clients_active on public.clients (active);
create index if not exists idx_consents_client_id on public.consents ("clientId");
create index if not exists idx_consents_tenant_code on public.consents ("tenantCode");
create index if not exists idx_consents_status on public.consents (status);
create index if not exists idx_consents_expires_at on public.consents ("expiresAt" desc);
create index if not exists idx_accounts_tenant_code on public.accounts ("tenantCode");
create index if not exists idx_accounts_status on public.accounts (status);
create index if not exists idx_accounts_last_updated on public.accounts ("lastUpdated" desc);
create index if not exists idx_transactions_account_id on public.transactions ("accountId");
create index if not exists idx_transactions_date on public.transactions (date desc);
create index if not exists idx_transactions_type on public.transactions (type);
create index if not exists idx_transactions_status on public.transactions (status);
create index if not exists idx_payments_tenant_code on public.payments ("tenantCode");
create index if not exists idx_payments_debtor_account_id on public.payments ("debtorAccountId");
create index if not exists idx_payments_status on public.payments (status);
create index if not exists idx_payments_initiated_at on public.payments ("initiatedAt" desc);
create index if not exists idx_payment_history_payment_id on public.payment_status_history ("paymentId", "changedAt" desc);
create index if not exists idx_audit_logs_tenant_code on public.audit_logs ("tenantCode");
create index if not exists idx_audit_logs_actor on public.audit_logs (actor);
create index if not exists idx_audit_logs_action on public.audit_logs (action);
create index if not exists idx_audit_logs_event_time on public.audit_logs ("eventTime" desc);

drop trigger if exists set_tenants_updated_at on public.tenants;
create trigger set_tenants_updated_at
before update on public.tenants
for each row execute function public.set_updated_at();

drop trigger if exists set_clients_updated_at on public.clients;
create trigger set_clients_updated_at
before update on public.clients
for each row execute function public.set_updated_at();

drop trigger if exists set_consents_updated_at on public.consents;
create trigger set_consents_updated_at
before update on public.consents
for each row execute function public.set_updated_at();

drop trigger if exists set_accounts_updated_at on public.accounts;
create trigger set_accounts_updated_at
before update on public.accounts
for each row execute function public.set_updated_at();

drop trigger if exists set_transactions_updated_at on public.transactions;
create trigger set_transactions_updated_at
before update on public.transactions
for each row execute function public.set_updated_at();

drop trigger if exists set_payments_updated_at on public.payments;
create trigger set_payments_updated_at
before update on public.payments
for each row execute function public.set_updated_at();

create or replace function public.sync_payment_status_history()
returns trigger
language plpgsql
as $$
begin
  if tg_op = 'INSERT' then
    insert into public.payment_status_history ("paymentId", status, "changedAt", detail, "changedBy")
    values (
      new.id,
      new.status,
      new."initiatedAt",
      case
        when coalesce(new.remarks, '') <> '' then new.remarks
        else 'Payment created'
      end,
      new."createdBy"
    );
    return new;
  end if;

  if tg_op = 'UPDATE' and old.status is distinct from new.status then
    insert into public.payment_status_history ("paymentId", status, "changedAt", detail, "changedBy")
    values (
      new.id,
      new.status,
      timezone('utc', now()),
      format('Payment status changed from %s to %s', old.status, new.status),
      new."createdBy"
    );
  end if;

  return new;
end;
$$;

drop trigger if exists sync_payment_status_history_after_insert on public.payments;
create trigger sync_payment_status_history_after_insert
after insert on public.payments
for each row execute function public.sync_payment_status_history();

drop trigger if exists sync_payment_status_history_after_update on public.payments;
create trigger sync_payment_status_history_after_update
after update on public.payments
for each row execute function public.sync_payment_status_history();

create or replace view public.payment_details as
select
  p.id,
  p."tenantCode",
  t.name as tenant,
  p."debtorAccountId",
  p."creditorAccountNumber",
  p."creditorName",
  p.amount,
  p.currency,
  p.status,
  p."initiatedAt",
  p.remarks,
  p.rail,
  p."createdAt",
  p."updatedAt"
from public.payments p
join public.tenants t on t.code = p."tenantCode";

create or replace view public.account_details as
select
  a.id,
  a."tenantCode",
  t.name as tenant,
  a."maskedAccountNumber",
  a.type,
  a.currency,
  a."availableBalance",
  a.status,
  a.iban,
  a.institution,
  a."bookedBalance",
  a."pendingBalance",
  a."lastUpdated",
  a."createdAt",
  a."updatedAt"
from public.accounts a
join public.tenants t on t.code = a."tenantCode";

create or replace view public.client_details as
select
  c.id,
  c.name,
  c."tenantCode",
  t.name as tenant,
  c.scopes,
  c."redirectUris",
  c.active,
  c."createdAt",
  c."updatedAt"
from public.clients c
join public.tenants t on t.code = c."tenantCode";

create or replace view public.consent_details as
select
  c.id,
  c."tenantCode",
  t.name as tenant,
  c."clientId",
  cl.name as client,
  c."userId",
  c."userIdentifier",
  c.scopes,
  c.status,
  c."grantedAt",
  c."expiresAt",
  c."createdAt",
  c."updatedAt"
from public.consents c
join public.tenants t on t.code = c."tenantCode"
join public.clients cl on cl.id = c."clientId";

alter table public.tenants enable row level security;
alter table public.clients enable row level security;
alter table public.consents enable row level security;
alter table public.accounts enable row level security;
alter table public.transactions enable row level security;
alter table public.payments enable row level security;
alter table public.payment_status_history enable row level security;
alter table public.audit_logs enable row level security;

drop policy if exists "authenticated users can manage tenants" on public.tenants;
create policy "authenticated users can manage tenants"
on public.tenants for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can manage clients" on public.clients;
create policy "authenticated users can manage clients"
on public.clients for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can manage consents" on public.consents;
create policy "authenticated users can manage consents"
on public.consents for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can manage accounts" on public.accounts;
create policy "authenticated users can manage accounts"
on public.accounts for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can manage transactions" on public.transactions;
create policy "authenticated users can manage transactions"
on public.transactions for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can manage payments" on public.payments;
create policy "authenticated users can manage payments"
on public.payments for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can read payment history" on public.payment_status_history;
create policy "authenticated users can read payment history"
on public.payment_status_history for select
to authenticated
using (true);

drop policy if exists "authenticated users can write payment history" on public.payment_status_history;
create policy "authenticated users can write payment history"
on public.payment_status_history for insert
to authenticated
with check (true);

drop policy if exists "authenticated users can read audit logs" on public.audit_logs;
create policy "authenticated users can read audit logs"
on public.audit_logs for select
to authenticated
using (true);

drop policy if exists "authenticated users can insert audit logs" on public.audit_logs;
create policy "authenticated users can insert audit logs"
on public.audit_logs for insert
to authenticated
with check (true);
