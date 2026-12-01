#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../../lib/common.sh"

DB_PROPS="/etc/xroad/db.properties"
SQL_FILE="$SCRIPT_DIR/fix_serverconf_identifier_duplicates.sql"

log_message "========================================"
log_message "Step: Serverconf Identifier Deduplication"
log_message "========================================"
log_message ""

require_root

prepare_serverconf_db() {
  read_serverconf_pg_connection
  db_schema="$(get_db_prop "$DB_PROPS" 'xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema')"
  db_schema="${db_schema%%,*}"
  db_schema="${db_schema:-serverconf}"
  log_info "PostgreSQL connection: host=${db_host} port=${db_port} user=${db_conn_user} db=${db_database} schema=${db_schema}"
}

psql_run() {
  psql_as_serverconf "${db_host}" "${db_port}" "${db_conn_user}" "${db_password}" "${db_database}" \
    -v ON_ERROR_STOP=1 "$@"
}

db_exists() {
  psql_as_serverconf "${db_host}" "${db_port}" "${db_conn_user}" "${db_password}" postgres \
    -qtAX \
    -c "SELECT 1 FROM pg_database WHERE datname = '${db_database}'" \
    | grep -qx '1'
}

run_migration() {
  log_info "Using DB=${db_database}, HOST=${db_host}, PORT=${db_port}"

  if ! db_exists; then
    log_die "Database ${db_database} not found on this host. Cannot run serverconf.identifier deduplication."
  fi

  psql_run -v schema="${db_schema}" -f "$SQL_FILE"
}

main() {
  prepare_serverconf_db
  run_migration

  log_message ""
  log_info "Serverconf.identifier deduplication completed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  main "$@"
fi