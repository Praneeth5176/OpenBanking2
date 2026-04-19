alter table user_credentials
    add column if not exists roles jsonb not null default '[]'::jsonb;

alter table user_credentials
    add column if not exists scopes jsonb not null default '[]'::jsonb;

create index if not exists idx_user_credentials_status on user_credentials (tenant_id, status);
