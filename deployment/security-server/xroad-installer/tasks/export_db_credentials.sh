#!/bin/bash

# Writes the database credentials of this Security Server node to a credential file for the nodes that join the
# same shared database. Usage: export_db_credentials.sh FILE
# The file holds the passwords in clear text, is readable by root only, and is not overwritten.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../lib/common.sh"
source "$SCRIPT_DIR/../lib/db_credentials.sh"

main() {
  local target="${1:-}"
  local key kind property file value
  local -a keys=()
  local -A values=()

  require_root

  if [[ -z "$target" ]]; then
    log_die "Usage: $(basename "$0") FILE"
  fi
  if [[ -e "$target" || -L "$target" ]]; then
    log_die "$target already exists, not overwriting it"
  fi
  if [[ ! -d "$(dirname "$target")" ]]; then
    log_die "Directory $(dirname "$target") not found"
  fi

  while read -r key kind property; do
    if [[ "$kind" == db ]]; then
      file="$DB_CREDENTIAL_DB_PROPERTIES"
    else
      file="$(db_credential_root_properties)"
    fi
    value=""
    if [[ -f "$file" ]]; then
      value="$(get_db_prop "$file" "$property")"
    fi
    if [[ -z "$value" ]]; then
      log_die "No stored value for $property in $file, so there is nothing to export for $key"
    fi
    keys+=("$key")
    values["$key"]="$value"
  done < <(db_credential_table)

  (
    umask 077
    set -o noclobber
    for key in "${keys[@]}"; do
      printf '%s=%s\n' "$key" "${values[$key]}"
    done >"$target"
  ) || log_die "Could not write $target"
  chmod 600 "$target"

  if ! read_db_credential_file "$target"; then
    rm -f -- "$target"
    log_die "The stored values do not make an acceptable credential file, so nothing was exported"
  fi

  log_info "Wrote ${#keys[@]} database credentials to $target (mode 600). It holds passwords in clear text: delete it after the other nodes have joined."
}

main "$@"
