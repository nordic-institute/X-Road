#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"

# Makes a PostgreSQL client of version 15 or newer installable on RHEL 9 before the services stop, so the
# package step can upgrade xroad-database-remote to 8.x. Does nothing without xroad-database-remote.
enable_postgresql_stream_step() {
  if ! package_installed xroad-database-remote; then
    log_info "No PostgreSQL module stream change is needed"
    return 0
  fi
  enable_postgresql_client_stream
}

main() {
  log_message "==============================="
  log_message "Step: Enable PostgreSQL Module Stream"
  log_message "==============================="
  log_message ""

  require_root

  enable_postgresql_stream_step
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
