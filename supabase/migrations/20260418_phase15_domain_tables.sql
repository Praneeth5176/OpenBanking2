create table if not exists public.clients (
  id text primary key,
  name text not null,
  tenant text not null,
  scopes jsonb not null default '[]'::jsonb,
  "redirectUris" jsonb not null default '[]'::jsonb,
  active boolean not null default true,
  "createdAt" timestamptz not null default timezone('utc', now())
);

create table if not exists public.consents (
  id text primary key,
  "user" text not null,
  client text not null,
  scopes jsonb not null default '[]'::jsonb,
  status text not null check (status in ('CREATED', 'ACTIVE', 'EXPIRED', 'REVOKED')),
  "grantedAt" timestamptz not null,
  "expiresAt" timestamptz not null,
  "createdAt" timestamptz not null default timezone('utc', now())
);

create table if not exists public.audit_logs (
  "requestId" text primary key,
  "eventTime" timestamptz not null,
  tenant text not null,
  actor text not null,
  action text not null,
  resource text not null,
  payload jsonb not null default '{}'::jsonb,
  "createdAt" timestamptz not null default timezone('utc', now())
);

create index if not exists idx_clients_tenant on public.clients (tenant);
create index if not exists idx_clients_active on public.clients (active);
create index if not exists idx_consents_status on public.consents (status);
create index if not exists idx_consents_client on public.consents (client);
create index if not exists idx_consents_granted_at on public.consents ("grantedAt" desc);
create index if not exists idx_audit_logs_event_time on public.audit_logs ("eventTime" desc);
create index if not exists idx_audit_logs_actor on public.audit_logs (actor);
create index if not exists idx_audit_logs_action on public.audit_logs (action);

alter table public.clients enable row level security;
alter table public.consents enable row level security;
alter table public.audit_logs enable row level security;

drop policy if exists "authenticated users can read clients" on public.clients;
create policy "authenticated users can read clients"
on public.clients for select
to authenticated
using (true);

drop policy if exists "authenticated users can write clients" on public.clients;
create policy "authenticated users can write clients"
on public.clients for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can read consents" on public.consents;
create policy "authenticated users can read consents"
on public.consents for select
to authenticated
using (true);

drop policy if exists "authenticated users can write consents" on public.consents;
create policy "authenticated users can write consents"
on public.consents for all
to authenticated
using (true)
with check (true);

drop policy if exists "authenticated users can read audit logs" on public.audit_logs;
create policy "authenticated users can read audit logs"
on public.audit_logs for select
to authenticated
using (true);
