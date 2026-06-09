create table if not exists daily_energy_report (
  id bigserial primary key,
  report_day date not null,
  site_id bigint not null,
  device_id bigint not null,
  total_value numeric(18,6) not null,
  max_value numeric(18,6),
  min_value numeric(18,6),
  point_count int not null,
  created_at timestamptz not null default now(),
  unique(report_day, site_id, device_id)
);

create table if not exists device_rank_report (
  id bigserial primary key,
  report_day date not null,
  site_id bigint not null,
  device_id bigint not null,
  rank_no int not null,
  total_value numeric(18,6) not null,
  created_at timestamptz not null default now(),
  unique(report_day, site_id, rank_no)
);

create index if not exists idx_daily_energy_report_day_site on daily_energy_report(report_day, site_id);
