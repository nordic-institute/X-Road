#!/bin/bash

# Joins this Security Server node to a shared database that another node created. It reads the credential
# file that export_db_credentials.sh wrote on the first node and writes the matching entries to db.properties
# and to the properties file of the database administrator credentials. The database setup scripts of the
# packages then find the roles and keep them.
# Nothing is written until the file is valid and every role of every database has logged in.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../lib/common.sh"
source "$SCRIPT_DIR/../lib/db_credentials.sh"

XROAD_DB_TYPE="${XROAD_DB_TYPE:-}"
XROAD_DB_JOIN_CREDENTIALS_FILE="${XROAD_DB_JOIN_CREDENTIALS_FILE:-}"

# Succeeds when the role can log in to the database that the JDBC URL names.
# Args: label of the role, JDBC URL, user, password.
check_role_login() {
  local label="$1" url="$2" user="$3" password="$4"
  local -r url_pattern='^jdbc:postgresql://([^/?]+)/([^?]+)'
  local first_host host port database

  if [[ ! "$url" =~ $url_pattern ]]; then
    log_error "The database URL of $label is not a PostgreSQL JDBC URL with a database name"
    return 1
  fi
  first_host="${BASH_REMATCH[1]%%,*}"
  database="${BASH_REMATCH[2]}"
  host="${first_host%%:*}"
  port=5432
  if [[ "$first_host" == *:* ]]; then
    port="${first_host##*:}"
  fi

  if ! PGCONNECT_TIMEOUT=10 psql_as_serverconf "$host" "$port" "$user" "$password" "$database" \
    -w -qtA -c "SELECT 1" >/dev/null 2>&1; then
    log_error "Logging in to database $database at $host:$port as the $label role '$user' failed. The credential file does not match the shared database."
    return 1
  fi
}

check_logins() {
  local database label url
  for database in "${DB_CREDENTIAL_DATABASES[@]}"; do
    label="${database^^}"
    label="${label//-/_}"
    url="${DB_CREDENTIALS[${label}_URL]}"
    check_role_login "$database runtime" "$url" "${DB_CREDENTIALS[${label}_USER]}" "${DB_CREDENTIALS[${label}_PASSWORD]}" || return 1
    check_role_login "$database admin" "$url" "${DB_CREDENTIALS[${label}_ADMIN_USER]}" "${DB_CREDENTIALS[${label}_ADMIN_PASSWORD]}" || return 1
  done
}

write_properties() {
  local db_file="$DB_CREDENTIAL_DB_PROPERTIES"
  local root_file key kind property file
  root_file="$(db_credential_root_properties)"

  if [[ ! -f "$db_file" ]]; then
    install -m 640 -o xroad -g xroad /dev/null "$db_file"
  fi
  if [[ ! -f "$root_file" ]]; then
    install -m 600 -o root -g root /dev/null "$root_file"
  fi

  while read -r key kind property; do
    if [[ "$kind" == db ]]; then
      file="$db_file"
    else
      file="$root_file"
    fi
    if [[ "$key" == *_PASSWORD ]]; then
      set_secret_prop "$file" "$property" "${DB_CREDENTIALS[$key]}" || return 1
    else
      crudini --set --inplace -- "$file" '' "$property" "${DB_CREDENTIALS[$key]}"
    fi
    log_info "Set $property in $file"
  done < <(db_credential_table)
}

main() {
  log_message "================================"
  log_message "Joining the shared database"
  log_message "================================"

  require_root

  if [[ -z "$XROAD_DB_JOIN_CREDENTIALS_FILE" ]]; then
    log_die "XROAD_DB_JOIN_CREDENTIALS_FILE is not set"
  fi
  if [[ "$XROAD_DB_TYPE" != remote ]]; then
    log_die "Joining a shared database needs XROAD_DB_TYPE=remote"
  fi
  if ! command -v psql >/dev/null 2>&1; then
    log_die "The psql client is not installed, so the shared database cannot be checked"
  fi

  read_db_credential_file "$XROAD_DB_JOIN_CREDENTIALS_FILE" || log_die "Credential file $XROAD_DB_JOIN_CREDENTIALS_FILE rejected, nothing was changed"
  check_logins || log_die "Shared database check failed, nothing was changed"
  write_properties

  log_info "Joined the shared database: the database setup of the packages reuses its roles"
}

main "$@"
