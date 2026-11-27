#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"
source "$SCRIPT_DIR/../../lib/acme_keystore.sh"

XROAD_SS_PACKAGE="${XROAD_SS_PACKAGE:-xroad-securityserver}"
XROAD_REPO_URL_OVERRIDE="${XROAD_REPO_URL_OVERRIDE:-}"
XROAD_MIGRATION_UNATTENDED="${XROAD_MIGRATION_UNATTENDED:-}"

DB_PROPS="/etc/xroad/db.properties"

# Free space needed on / and /var: the package step (about 0.9 GiB download, 1.0 GiB installed), the two
# data space services and OpenBao (about 0.6 GiB), the /etc/xroad backup (about 0.1 GiB), plus 20% headroom.
PREFLIGHT_MIN_FREE_MIB=3072

# Each check is a function that reports problems with preflight_fail and never exits. Append new checks here.
# An entry is "check:phase". A check with a phase runs when that wizard step still has to run, so a resumed
# upgrade skips the checks of steps it has finished. A check without a phase runs every time and decides
# for itself. The phase names are listed in lib/common.sh.
PREFLIGHT_CHECKS=(
  "check_helper_scripts:"
  "check_disk_space:packages"
  "check_v8_repository:packages"
  "check_postgresql:services-start"
  "check_acme_keystore:migration"
)

PREFLIGHT_FAILURES=()

preflight_fail() {
  PREFLIGHT_FAILURES+=("$1")
}

check_helper_scripts() {
  local lib_dir="$SCRIPT_DIR/../../lib"
  local -a required=()
  local -a missing=()
  local file

  if upgrade_phase_pending dsp-ports; then
    required+=(dsp_ports.sh)
  fi
  if upgrade_phase_pending packages; then
    case "$OS_FAMILY" in
      debian) required+=(configure-mirror-openbao-deb.sh) ;;
      rhel) required+=(configure-mirror-openbao-rpm.sh) ;;
    esac
  fi

  for file in "${required[@]}"; do
    [[ -f "$lib_dir/$file" ]] || missing+=("$file")
  done

  if [[ ${#missing[@]} -gt 0 ]]; then
    preflight_fail "Helper script(s) missing from $lib_dir: ${missing[*]}. The release tarball of the installer contains them; use it instead of a source tree copy."
  fi
}

check_disk_space() {
  local mount free_mib
  for mount in / /var; do
    free_mib=$(df -Pm "$mount" 2>/dev/null | awk 'NR == 2 { print $4 }')
    if ! [[ "$free_mib" =~ ^[0-9]+$ ]]; then
      preflight_fail "Cannot read the free disk space on $mount."
    elif [[ "$free_mib" -lt "$PREFLIGHT_MIN_FREE_MIB" ]]; then
      preflight_fail "Free disk space on $mount is $free_mib MiB; the upgrade needs at least $PREFLIGHT_MIN_FREE_MIB MiB."
    fi
  done
}

check_repository_key() {
  if ! curl -fsSL --max-time 30 -o /dev/null "$XROAD_REPO_GPG_KEY_URL"; then
    preflight_fail "The X-Road 8 repository GPG key is not reachable at $XROAD_REPO_GPG_KEY_URL."
  fi
}

# Prints the versions of the Security Server package listed in a Debian Packages index read from stdin.
debian_index_versions() {
  awk -v pkg="$XROAD_SS_PACKAGE" '
    /^Package:/ { current = $2 }
    /^Version:/ && current == pkg { print $2 }
  '
}

check_v8_repository_debian() {
  local codename arch repo_url url suite component index versions

  codename=$(lsb_release -sc 2>/dev/null) || codename=""
  arch=$(dpkg --print-architecture 2>/dev/null) || arch=""
  if [[ -z "$codename" || -z "$arch" ]]; then
    preflight_fail "Cannot determine the OS codename and architecture (lsb_release and dpkg are needed)."
    return 0
  fi

  repo_url="${XROAD_REPO_URL_OVERRIDE:-${XROAD_REPO_BASE_URL}/${XROAD_REPO_MAIN} ${codename}-current main}"
  read -r url suite component _ <<<"$repo_url"
  index="$url/dists/$suite/$component/binary-$arch"

  versions=$(
    { curl -fsSL --max-time 60 "$index/Packages.gz" | gzip -dc; } 2>/dev/null \
      || curl -fsSL --max-time 60 "$index/Packages" 2>/dev/null
  ) || versions=""
  versions=$(printf '%s\n' "$versions" | debian_index_versions | grep -E '^(1:)?8\.' || true)

  if [[ -z "$versions" ]]; then
    preflight_fail "The X-Road 8 repository has no $XROAD_SS_PACKAGE 8.x package for $codename ($arch) at $index."
  fi
}

check_v8_repository_rhel() {
  local repo_url cache_dir versions

  repo_url="${XROAD_REPO_URL_OVERRIDE:-${XROAD_REPO_BASE_URL}/${XROAD_REPO_MAIN}}"
  cache_dir=$(mktemp -d)
  versions=$(dnf -q --disablerepo='*' \
    --repofrompath="xroad8-preflight,$repo_url" \
    --setopt=xroad8-preflight.gpgcheck=0 \
    --setopt=cachedir="$cache_dir" --setopt=keepcache=0 \
    repoquery --repo=xroad8-preflight --qf '%{version}' "$XROAD_SS_PACKAGE" 2>/dev/null \
    | grep -E '^8\.' || true)
  rm -rf "$cache_dir"

  if [[ -z "$versions" ]]; then
    preflight_fail "The X-Road 8 repository has no $XROAD_SS_PACKAGE 8.x package for this architecture at $repo_url."
  fi
}

# Reads the repository and key without changing the repository configuration of the system.
check_v8_repository() {
  case "$OS_FAMILY" in
    debian|rhel) ;;
    *) return 0 ;;
  esac
  set_v8_repo_defaults
  check_repository_key
  if [[ "$OS_FAMILY" == debian ]]; then
    check_v8_repository_debian
  else
    check_v8_repository_rhel
  fi
}

# db.properties is still in the X-Road 7 format here, and is read as it is.
check_postgresql() {
  local connection result

  if [[ ! -f "$DB_PROPS" ]]; then
    preflight_fail "$DB_PROPS not found."
    return 0
  fi
  if ! command -v crudini >/dev/null 2>&1; then
    preflight_fail "crudini is not installed, so $DB_PROPS cannot be read."
    return 0
  fi

  connection=$(
    read_serverconf_pg_connection 2>/dev/null
    # shellcheck disable=SC2154 # set by read_serverconf_pg_connection
    printf '%s\n%s\n%s\n%s\n' "$db_host" "$db_port" "$db_user" "$db_password"
  ) || connection=""
  if [[ -z "$connection" ]]; then
    preflight_fail "The serverconf database connection cannot be read from $DB_PROPS."
    return 0
  fi

  local -a fields
  mapfile -t fields <<<"$connection"
  result=$(pg_check_version "${fields[0]}" "${fields[1]}" "${fields[2]}" "${fields[3]}") \
    || preflight_fail "$result"
}

check_acme_keystore() {
  acme_keystore_password_missing || return 0
  if [[ "$XROAD_MIGRATION_UNATTENDED" == "true" ]]; then
    log_warn "$ACME_KEYSTORE_FILE has no password in acme.yml or XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD. The ACME account keys will not be migrated; X-Road 8 will register new ACME accounts with the EAB credentials from xroad.acme."
  else
    log_info "$ACME_KEYSTORE_FILE has no known password. The wizard asks for it or a skip next."
  fi
}

main() {
  log_message "==============================="
  log_message "Step: Preflight Checks"
  log_message "==============================="
  log_message ""

  require_root
  detect_os
  case "$OS_FAMILY" in
    debian|rhel) ;;
    *) preflight_fail "Unsupported OS: $OS_NAME $OS_VERSION_ID. Supported: Ubuntu 24.04/26.04, RHEL 9/10." ;;
  esac

  local entry check phase
  for entry in "${PREFLIGHT_CHECKS[@]}"; do
    check="${entry%%:*}"
    phase="${entry#*:}"
    if [[ -z "$phase" ]] || upgrade_phase_pending "$phase"; then
      "$check"
    fi
  done

  if [[ ${#PREFLIGHT_FAILURES[@]} -gt 0 ]]; then
    log_error "Preflight found ${#PREFLIGHT_FAILURES[@]} problem(s):"
    local failure
    for failure in "${PREFLIGHT_FAILURES[@]}"; do
      log_message "  - $failure"
    done
    exit "$EXIT_ERROR"
  fi

  log_message ""
  log_info "Preflight checks passed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
