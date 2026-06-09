create table if not exists telemetry_15m (
  id bigserial primary key,
  device_id bigint not null,
  variable varchar(64) not null,
  time timestamptz not null,
  value numeric(18,6) not null,
  quality varchar(32) not null default 'GOOD',
  raw jsonb,
  created_at timestamptz not null default now(),
  unique(device_id, variable, time)
);

create table if not exists telemetry_daily (
  id bigserial primary key,
  device_id bigint not null,
  variable varchar(64) not null,
  day date not null,
  total_value numeric(18,6) not null,
  max_value numeric(18,6),
  min_value numeric(18,6),
  point_count int not null,
  created_at timestamptz not null default now(),
  unique(device_id, variable, day)
);

create index if not exists idx_telemetry_15m_device_variable_time on telemetry_15m(device_id, variable, time);
create index if not exists idx_telemetry_15m_quality on telemetry_15m(quality);
create index if not exists idx_telemetry_15m_raw_gin on telemetry_15m using gin(raw);
