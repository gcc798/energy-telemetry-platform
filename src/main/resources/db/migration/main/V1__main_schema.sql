create table if not exists site (
  id bigserial primary key,
  code varchar(64) unique not null,
  name varchar(128) not null,
  location varchar(256),
  created_at timestamptz not null default now()
);

create table if not exists device (
  id bigserial primary key,
  site_id bigint not null references site(id),
  code varchar(64) unique not null,
  name varchar(128) not null,
  type varchar(32) not null,
  status varchar(32) not null,
  metadata jsonb,
  created_at timestamptz not null default now()
);

create table if not exists app_user (
  id bigserial primary key,
  username varchar(64) unique not null,
  display_name varchar(128) not null,
  created_at timestamptz not null default now()
);

create index if not exists idx_device_site_id on device(site_id);
create index if not exists idx_device_metadata_gin on device using gin(metadata);
