#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"

# Makes a PostgreSQL client of version 15 or newer installable on RHEL 9 before the services stop, so the
# package step can install xroad-database-remote 8.x.
enable_postgresql_client_stream() {
  if ! postgresql_client_stream_missing; then
    log_info "No PostgreSQL module stream change is needed"
    return 0
  fi

  if package_installed postgresql-server; then
    log_die "$(postgresql_client_stream_server_conflict)"
  fi

  log_message "Enabling the $POSTGRESQL_CLIENT_STREAM module stream..."
  local output
  if ! output=$(dnf module enable -y "$POSTGRESQL_CLIENT_STREAM" 2>&1); then
    log_die "Command 'dnf module enable -y $POSTGRESQL_CLIENT_STREAM' failed: $output"
  fi
  log_info "Module stream $POSTGRESQL_CLIENT_STREAM enabled"
}

main() {
  log_message "==============================="
  log_message "Step: Enable PostgreSQL Module Stream"
  log_message "==============================="
  log_message ""

  require_root

  enable_postgresql_client_stream
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
