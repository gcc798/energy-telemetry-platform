#!/usr/bin/env bash
set -euo pipefail

HOST="${PGHOST:-localhost}"
PORT="${PGPORT:-5432}"
USER="${PGUSER:-postgres}"
PASSWORD="${PGPASSWORD:-post123}"

create_database() {
  local database="$1"
  local exists
  exists="$(PGPASSWORD="${PASSWORD}" psql -h "${HOST}" -p "${PORT}" -U "${USER}" -d postgres -Atc "select 1 from pg_database where datname='${database}'")"
  if [[ "${exists}" == "1" ]]; then
    echo "database exists: ${database}"
  else
    PGPASSWORD="${PASSWORD}" createdb -h "${HOST}" -p "${PORT}" -U "${USER}" "${database}"
    echo "database created: ${database}"
  fi
}

create_database etp_main
create_database etp_telemetry
create_database etp_report
