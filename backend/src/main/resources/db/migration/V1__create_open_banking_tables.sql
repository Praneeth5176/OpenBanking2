create extension if not exists pgcrypto;

create table if not exists tenants (
    id uuid primary key default gen_random_uuid(),
    code varchar(64) not null,
    name varchar(150) not null,
    status varchar(32) not null,
    domain_name varchar(255),
    contact_email varchar(255),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_tenants_code unique (code),
    constraint uk_tenants_name unique (name)
);

create table if not exists tenant_configs (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    config_key varchar(120) not null,
    config_value jsonb not null,
    encrypted boolean not null default false,
    description varchar(255),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_tenant_configs_key unique (tenant_id, config_key)
);

create table if not exists oauth_clients (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    client_id varchar(128) not null,
    client_name varchar(150) not null,
    client_secret_hash varchar(255) not null,
    redirect_uris jsonb not null,
    scopes jsonb not null,
    grant_types jsonb not null,
    authentication_method varchar(64) not null,
    status varchar(32) not null,
    access_token_ttl_seconds integer not null,
    refresh_token_ttl_seconds integer not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_oauth_clients_client_id unique (tenant_id, client_id)
);

create table if not exists user_credentials (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    username varchar(120) not null,
    email varchar(255) not null,
    password_hash varchar(255) not null,
    status varchar(32) not null,
    failed_login_attempts integer not null default 0,
    locked_until timestamptz,
    last_login_at timestamptz,
    credential_metadata jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_user_credentials_username unique (tenant_id, username),
    constraint uk_user_credentials_email unique (tenant_id, email)
);

create table if not exists refresh_tokens (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    user_credential_id uuid not null references user_credentials (id) on delete cascade,
    token_hash varchar(255) not null,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    ip_address varchar(64),
    user_agent varchar(512),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_refresh_tokens_token_hash unique (token_hash)
);

create table if not exists consents (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    oauth_client_id uuid not null references oauth_clients (id) on delete restrict,
    user_credential_id uuid references user_credentials (id) on delete set null,
    consent_reference varchar(128) not null,
    scopes jsonb not null,
    status varchar(32) not null,
    granted_at timestamptz,
    expires_at timestamptz,
    revoked_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_consents_reference unique (tenant_id, consent_reference)
);

create table if not exists consent_audit (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    consent_id uuid not null references consents (id) on delete cascade,
    action varchar(64) not null,
    previous_status varchar(32),
    new_status varchar(32),
    changed_by_user_id uuid references user_credentials (id) on delete set null,
    reason varchar(500),
    changed_at timestamptz not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0
);

create table if not exists accounts (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    account_reference varchar(128) not null,
    masked_account_number varchar(64) not null,
    account_type varchar(64) not null,
    currency char(3) not null,
    available_balance numeric(19, 4) not null,
    ledger_balance numeric(19, 4) not null,
    status varchar(32) not null,
    owner_name varchar(150),
    account_metadata jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_accounts_reference unique (tenant_id, account_reference)
);

create table if not exists account_links (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    account_id uuid not null references accounts (id) on delete cascade,
    provider_name varchar(120) not null,
    external_account_id varchar(128) not null,
    link_status varchar(32) not null,
    linked_at timestamptz not null,
    unlinked_at timestamptz,
    provider_metadata jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0,
    constraint uk_account_links_external unique (tenant_id, provider_name, external_account_id)
);

create table if not exists transactions (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    account_id uuid not null references accounts (id) on delete cascade,
    reference_number varchar(128),
    transaction_type varchar(64) not null,
    direction varchar(32) not null,
    status varchar(32) not null,
    amount numeric(19, 4) not null,
    currency char(3) not null,
    transaction_time timestamptz not null,
    value_time timestamptz,
    merchant_name varchar(255),
    description varchar(500),
    running_balance numeric(19, 4),
    transaction_metadata jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0
);

create table if not exists payments (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    consent_id uuid references consents (id) on delete set null,
    debtor_account_id uuid not null references accounts (id) on delete restrict,
    reference_number varchar(128),
    idempotency_key varchar(128) not null,
    payment_type varchar(64) not null,
    creditor_name varchar(150) not null,
    creditor_account_number varchar(128) not null,
    creditor_bank_code varchar(64),
    amount numeric(19, 4) not null,
    currency char(3) not null,
    status varchar(32) not null,
    initiated_at timestamptz not null,
    processed_at timestamptz,
    remarks varchar(500),
    failure_reason varchar(500),
    payment_metadata jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0
);

create table if not exists payment_status_history (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    payment_id uuid not null references payments (id) on delete cascade,
    previous_status varchar(32),
    new_status varchar(32) not null,
    changed_at timestamptz not null,
    changed_by varchar(128) not null,
    detail varchar(500),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0
);

create table if not exists audit_logs (
    id uuid primary key default gen_random_uuid(),
    tenant_id uuid not null references tenants (id) on delete cascade,
    request_id varchar(128),
    trace_id varchar(128),
    actor_type varchar(64),
    actor_id varchar(128),
    action varchar(128) not null,
    resource_type varchar(128),
    resource_id varchar(128),
    outcome varchar(32) not null,
    severity varchar(32) not null,
    event_time timestamptz not null,
    payload jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    created_by varchar(128) not null,
    updated_by varchar(128) not null,
    version bigint not null default 0
);
