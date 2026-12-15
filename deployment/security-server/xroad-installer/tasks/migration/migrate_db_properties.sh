#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../../lib/common.sh"

DB_PROPS="/etc/xroad/db.properties"

DB_URL_DATABASES=(serverconf messagelog op-monitor)
DB_DEFAULT_PORT=5432

# Prints the first line of a properties file that sets the key, or nothing.
first_key_line() {
  local file="$1" key="$2"

  grep -m1 -E "^[[:space:]]*${key//./\\.}[[:space:]]*=" "$file" || true
}

# Prints the first host of a jdbc:postgresql:// URL set by a key = value line, as the line writes it. Prints
# nothing for any other value. The host list ends at the first of / ? ; & # or a space.
first_url_host() {
  local value="${1#*=}" rest

  value="${value#"${value%%[![:space:]]*}"}"
  [[ "$value" == jdbc:postgresql://* ]] || return 0
  rest="${value#jdbc:postgresql://}"
  printf '%s\n' "${rest%%[,/?;&#[:space:]]*}"
}

# The database setup scripts of the X-Road 8 packages read the port of the first host of a JDBC URL host list
# with ${hosts[0]##*:}, so a first host without a port, or with an empty port, stops the package step. The
# services (pgjdbc) use port 5432 for such a host, so the first host gets that port and no other host does.
# Only the serverconf, messagelog and op-monitor URLs change, and nothing else in their value or in the file.
# sed runs in the C locale, and no value is evaluated or printed.
add_default_port_to_first_hosts() {
  local source_file="$1" target_file="$2" keys host_pattern

  keys=$(IFS='|'; printf '%s' "${DB_URL_DATABASES[*]}")
  host_pattern='(\[[^]/?;&#,[:space:]]*\]|[^][/?;&#,:[:space:]]+)'
  LC_ALL=C sed -E \
    "s~^([[:space:]]*xroad\\.db\\.(${keys})\\.hibernate\\.connection\\.url[[:space:]]*=[[:space:]]*jdbc:postgresql://)${host_pattern}:?(([,/?;&#[:space:]].*)?)\$~\\1\\3:${DB_DEFAULT_PORT}\\4~" \
    "$source_file" > "$target_file"
}

log_added_default_ports() {
  local before_file="$1" after_file="$2" database key before after

  for database in "${DB_URL_DATABASES[@]}"; do
    key="xroad.db.$database.hibernate.connection.url"
    before=$(first_key_line "$before_file" "$key")
    after=$(first_key_line "$after_file" "$key")
    [[ "$before" != "$after" ]] || continue
    log_info "Added the default port $DB_DEFAULT_PORT to the first database host of $key: $(first_url_host "$after")"
  done
}

migrate_db_properties() {
  [[ -f "$DB_PROPS" ]] || { log_warn "$DB_PROPS not found, skipping migration"; return 0; }

  local prefixed ported
  prefixed=$(mktemp)
  ported=$(mktemp)

  # Prefix every key = value line with xroad.db. unless already prefixed.
  # Comments, blank lines, and prefixed keys pass through untouched.
  sed -E '/^[[:space:]]*([#!]|xroad\.db\.|$)/b; s/^([[:space:]]*)([^=[:space:]]+)([[:space:]]*=)/\1xroad.db.\2\3/' \
    "$DB_PROPS" > "$prefixed"
  add_default_port_to_first_hosts "$prefixed" "$ported"

  if cmp -s "$DB_PROPS" "$ported"; then
    log_info "$DB_PROPS already migrated, nothing to do"
  else
    cp -p "$DB_PROPS" "${DB_PROPS}.bak"
    cat "$ported" > "$DB_PROPS"   # in-place to preserve perms/ownership
    log_info "Migrated $DB_PROPS to xroad.db.* format (backup: ${DB_PROPS}.bak)"
    log_added_default_ports "$prefixed" "$ported"
  fi

  rm -f "$prefixed" "$ported"
}

main() {
  log_message "=== Migrate db.properties ==="
  require_root
  migrate_db_properties
  log_info "Migration completed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
