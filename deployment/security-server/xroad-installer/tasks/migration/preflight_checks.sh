#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"
source "$SCRIPT_DIR/../../lib/acme_keystore.sh"

XROAD_SS_PACKAGE="${XROAD_SS_PACKAGE:-xroad-securityserver}"
XROAD_REPO_URL_OVERRIDE="${XROAD_REPO_URL_OVERRIDE:-}"
XROAD_MIGRATION_UNATTENDED="${XROAD_MIGRATION_UNATTENDED:-}"
XROAD_SKIP_RAM_CHECK="${XROAD_SKIP_RAM_CHECK:-}"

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
  "check_postgresql_client:packages"
  "check_db_url_first_host_port:packages"
  "check_db_host_answer:packages"
  "check_db_master_user:packages"
  "check_memory:services-start"
  "check_postgresql:services-start"
  "check_acme_keystore:migration"
)

PREFLIGHT_FAILURES=()
PREFLIGHT_MEMORY_WARNING=""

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

# Below the minimum: an unattended run fails unless XROAD_SKIP_RAM_CHECK=yes, which warns and continues. An
# interactive run warns here and asks once the other checks have passed (confirm_low_memory).
report_low_memory() {
  local problem="$1"
  if [[ "$XROAD_SKIP_RAM_CHECK" == "true" ]]; then
    log_warn "$problem XROAD_SKIP_RAM_CHECK is set: continuing."
  elif [[ "$XROAD_MIGRATION_UNATTENDED" == "true" ]]; then
    preflight_fail "$problem Add memory, or set XROAD_SKIP_RAM_CHECK=yes to continue anyway."
  else
    log_warn "$problem"
    PREFLIGHT_MEMORY_WARNING="$problem"
  fi
}

check_memory() {
  local total_kib min_kib required_gib
  required_gib=$(awk -v mib="$MIN_MEMORY_MIB" 'BEGIN { printf "%g", mib / 1024 }')
  min_kib=$((MIN_MEMORY_MIB * 1024 * MEMORY_TOLERANCE_PERCENT / 100))

  total_kib=$(total_memory_kib)
  if ! [[ "$total_kib" =~ ^[0-9]+$ ]]; then
    report_low_memory "Cannot read the total memory from /proc/meminfo; X-Road 8 needs at least $required_gib GiB of RAM."
  elif [[ "$total_kib" -lt "$min_kib" ]]; then
    report_low_memory "This server has $((total_kib / 1024)) MiB of RAM; X-Road 8 needs at least $required_gib GiB of RAM."
  fi
}

# Asks the operator whether to continue on a server with too little memory. A decline stops the wizard with
# EXIT_CANCELLED; a fresh run has changed nothing yet.
confirm_low_memory() {
  [[ -n "$PREFLIGHT_MEMORY_WARNING" ]] || return 0
  if whiptail --title "Low memory" --yesno \
    "$PREFLIGHT_MEMORY_WARNING\n\nContinue the upgrade anyway?" 12 70; then
    log_info "Operator continues the upgrade despite the memory warning"
  else
    if [[ "${XROAD_UPGRADE_MODE:-fresh}" == "resume" ]]; then
      log_warn "Upgrade cancelled by operator. Re-run the wizard to resume."
    else
      log_warn "Upgrade cancelled by operator. No changes were made."
    fi
    exit "$EXIT_CANCELLED"
  fi
}

check_repository_key() {
  if ! curl -fsSL --max-time 30 -o /dev/null "$XROAD_REPO_GPG_KEY_URL"; then
    preflight_fail "The X-Road 8 repository GPG key is not reachable at $XROAD_REPO_GPG_KEY_URL."
  fi
}

# Prints the versions of the package given as $1 listed in a Debian Packages index read from stdin.
debian_index_versions() {
  awk -v pkg="$1" '
    /^Package:/ { current = $2 }
    /^Version:/ && current == pkg { print $2 }
  '
}

# Prints the packages the upgrade installs from the X-Road 8 repository: the Security Server package, the
# operational monitoring package and the country package, the last two only when they are installed now.
repository_packages() {
  local pkg
  echo "$XROAD_SS_PACKAGE"
  for pkg in xroad-opmonitor "${COUNTRY_PACKAGES[@]}"; do
    if [[ "$pkg" != "$XROAD_SS_PACKAGE" ]] && package_installed "$pkg"; then
      echo "$pkg"
    fi
  done
}

check_v8_repository_debian() {
  local codename arch repo_url url suite component index packages versions pkg

  codename=$(lsb_release -sc 2>/dev/null) || codename=""
  arch=$(dpkg --print-architecture 2>/dev/null) || arch=""
  if [[ -z "$codename" || -z "$arch" ]]; then
    preflight_fail "Cannot determine the OS codename and architecture (lsb_release and dpkg are needed)."
    return 0
  fi

  repo_url=$(v8_repo_url "$codename")
  read -r url suite component _ <<<"$repo_url"
  index="$url/dists/$suite/$component/binary-$arch"

  packages=$(
    { curl -fsSL --max-time 60 "$index/Packages.gz" | gzip -dc; } 2>/dev/null \
      || curl -fsSL --max-time 60 "$index/Packages" 2>/dev/null
  ) || packages=""

  for pkg in $(repository_packages); do
    versions=$(printf '%s\n' "$packages" | debian_index_versions "$pkg" | grep -E '^(1:)?8\.' || true)
    if [[ -z "$versions" ]]; then
      preflight_fail "The X-Road 8 repository has no $pkg 8.x package for $codename ($arch) at $index."
    fi
  done
}

check_v8_repository_rhel() {
  local repo_url cache_dir versions pkg

  repo_url=$(v8_repo_url)
  cache_dir=$(mktemp -d)
  for pkg in $(repository_packages); do
    versions=$(dnf -q \
      --repofrompath="xroad8-preflight,$repo_url" \
      --setopt=xroad8-preflight.gpgcheck=0 \
      --setopt=cachedir="$cache_dir" --setopt=keepcache=0 \
      repoquery --repo=xroad8-preflight --qf '%{version}' "$pkg" 2>/dev/null \
      | grep -E '^8\.' || true)
    if [[ -z "$versions" ]]; then
      preflight_fail "The X-Road 8 repository has no $pkg 8.x package for this architecture at $repo_url."
    fi
  done
  rm -rf "$cache_dir"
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
    printf '%s\n%s\n%s\n%s\n%s\n' "$db_host" "$db_port" "$db_conn_user" "$db_password" "$db_database"
  ) || connection=""
  if [[ -z "$connection" ]]; then
    preflight_fail "The serverconf database connection cannot be read from $DB_PROPS."
    return 0
  fi

  local -a fields
  mapfile -t fields <<<"$connection"
  result=$(pg_check_version "${fields[0]:-}" "${fields[1]:-}" "${fields[2]:-}" "${fields[3]:-}" "${fields[4]:-}") \
    || preflight_fail "$result"
}

check_postgresql_client() {
  postgresql_client_stream_missing || return 0
  preflight_fail "$(postgresql_client_stream_message)"
}

# Prints the stored apt (debconf) answer of xroad-common/database-host with its spaces removed. Prints nothing
# when the debconf tools are absent or no answer is stored. Only reads the answer.
read_database_host_answer() {
  local reply
  reply=$(printf 'GET xroad-common/database-host\n' | DEBIAN_FRONTEND=noninteractive debconf-communicate 2>/dev/null)
  [[ "$reply" == "0 "* ]] || return 0
  reply="${reply#0 }"
  printf '%s\n' "${reply//[[:space:]]/}"
}

# Prints "host port" for a host[:port] value, so that two values naming the same database print the same line.
# The host is lower case and has no brackets, the port defaults to 5432, and every loopback name prints as
# "loopback".
normalize_db_hostport() {
  local value="$1" host port=""

  if [[ "$value" == \[* ]]; then
    host="${value#\[}"
    host="${host%%\]*}"
    port="${value#*\]}"
    port="${port#:}"
  elif [[ "$value" == *:*:* ]]; then
    host="$value"
  else
    host="${value%%:*}"
    [[ "$value" != *:* ]] || port="${value#*:}"
  fi

  host="${host,,}"
  case "$host" in
    localhost|127.*|::1) host=loopback ;;
  esac
  printf '%s %s\n' "$host" "${port:-5432}"
}

# Succeeds when a host[:port] value has a non-empty port. A bare IPv6 address has no port.
db_hostport_has_port() {
  local value="$1" port

  if [[ "$value" == \[* ]]; then
    [[ "$value" == *\]:* ]] || return 1
    port="${value#*\]:}"
  elif [[ "$value" == *:*:* ]]; then
    return 1
  else
    [[ "$value" == *:* ]] || return 1
    port="${value#*:}"
  fi
  [[ -n "$port" ]]
}

# Prints the host list of the serverconf JDBC URL in db.properties as the URL writes it, for example
# "db1.example.org:5432,db2.example.org:5432". Fails when there is no jdbc:postgresql:// URL.
read_serverconf_url_hosts() {
  local jdbc_url rest

  jdbc_url=$(get_serverconf_prop 'hibernate.connection.url' | tr -d ' ') || return 1
  [[ "$jdbc_url" == jdbc:postgresql://* ]] || return 1
  rest="${jdbc_url#jdbc:postgresql://}"
  printf '%s\n' "${rest%%[/?;&#]*}"
}

# The database setup scripts of the X-Road 8 packages read the port of the first host of a JDBC URL host list
# with ${hosts[0]##*:}, so a first host without a port, or with an empty port, stops the package step. The
# serverconf, messagelog and op-monitor URLs of db.properties are read in the X-Road 8 format (xroad.db. prefix)
# or, when the file has not been migrated yet, in the X-Road 7 format. A key that is missing or holds no
# jdbc:postgresql:// URL is skipped. The host list ends at the first of / ? ; & #, and the problem names only the
# first host, never the rest of the URL, which can hold a password. db_libpq.env is not read.
check_db_url_first_host_port() {
  local database suffix key jdbc_url rest hosts first

  [[ -f "$DB_PROPS" ]] || return 0
  command -v crudini >/dev/null 2>&1 || return 0

  for database in serverconf messagelog op-monitor; do
    suffix="$database.hibernate.connection.url"
    key="xroad.db.$suffix"
    jdbc_url=$(get_db_prop "$DB_PROPS" "$key" | tr -d ' ')
    if [[ -z "$jdbc_url" ]]; then
      key="$suffix"
      jdbc_url=$(get_db_prop "$DB_PROPS" "$key" | tr -d ' ')
    fi
    [[ "$jdbc_url" == jdbc:postgresql://* ]] || continue

    rest="${jdbc_url#jdbc:postgresql://}"
    hosts="${rest%%[/?;&#]*}"
    first="${hosts%%,*}"
    [[ -n "$first" ]] || continue
    ! db_hostport_has_port "$first" || continue

    preflight_fail "The key $key in $DB_PROPS names the first database host $first without a port. The X-Road 8 packages need a port on the first host. Add the port, for example ${first%:}:5432, then run the wizard again."
  done
}

# On Ubuntu the packages of openbao, ds-control-plane and ds-identity-hub take the database host and port from
# the stored apt answer xroad-common/database-host, and use the serverconf URL only when the answer is empty.
# X-Road 7.8 copied the whole host list of the URL into the answer on every configure and X-Road 8 does not, so
# the two can differ. The answer must equal the URL host list entry by entry, and its first host must carry a
# port, because the package scripts read the port from it. A URL whose first host has no port is reported by
# check_db_url_first_host_port alone, so this check reports nothing then. The check only reads the answer.
check_db_host_answer() {
  local answer hosts url_fix index same_lists=true
  local -a url_entries answer_entries

  [[ "${OS_FAMILY:-}" == debian ]] || return 0
  [[ -f "$DB_PROPS" ]] || return 0
  command -v crudini >/dev/null 2>&1 || return 0
  answer=$(read_database_host_answer)
  [[ -n "$answer" ]] || return 0
  hosts=$(read_serverconf_url_hosts) || return 0

  IFS=, read -ra url_entries <<<"$hosts"
  IFS=, read -ra answer_entries <<<"$answer"
  [[ -n "${url_entries[0]:-}" ]] || return 0

  db_hostport_has_port "${url_entries[0]}" || return 0
  url_fix=$(IFS=,; printf '%s' "${url_entries[*]}")

  if [[ ${#url_entries[@]} -ne ${#answer_entries[@]} ]]; then
    same_lists=false
  else
    for index in "${!url_entries[@]}"; do
      if [[ "$(normalize_db_hostport "${answer_entries[index]}")" != "$(normalize_db_hostport "${url_entries[index]}")" ]]; then
        same_lists=false
        break
      fi
    done
  fi

  if [[ "$same_lists" == false ]]; then
    preflight_fail "The stored apt answer xroad-common/database-host is $answer, but the serverconf URL in $DB_PROPS names the database $url_fix. The Ubuntu packages of openbao, ds-control-plane and ds-identity-hub create their databases on the host in the answer, so the upgrade would put them on another server than serverconf. Fix the answer first: run echo 'xroad-proxy xroad-common/database-host string $url_fix' | debconf-set-selections, then run the wizard again."
    return 0
  fi

  if ! db_hostport_has_port "${answer_entries[0]}"; then
    preflight_fail "The stored apt answer xroad-common/database-host is $answer, which has no port. The Ubuntu packages of openbao, ds-control-plane and ds-identity-hub need host:port in the answer. Fix the answer first: run echo 'xroad-proxy xroad-common/database-host string $url_fix' | debconf-set-selections, then run the wizard again."
  fi
}

# The package scripts create the openbao, ds-control-plane and ds-identity-hub databases with the master user of
# the effective properties file. Without postgres.connection.password they use the local socket, whatever the
# database host is. The database is remote when any host of the URL host list is not a loopback host. The URL
# hosts are parsed here because read_serverconf_pg_connection cannot read [::1]:5432.
check_db_master_user() {
  local hosts entry host remote_host="" props_file
  local -a entries

  [[ -f "$DB_PROPS" ]] || return 0
  command -v crudini >/dev/null 2>&1 || return 0
  hosts=$(read_serverconf_url_hosts) || return 0

  IFS=, read -ra entries <<<"$hosts"
  for entry in "${entries[@]}"; do
    if [[ "$entry" == \[* ]]; then
      host="${entry#\[}"
      host="${host%%\]*}"
    else
      host="${entry%%:*}"
    fi
    [[ -n "$host" ]] || continue
    case "${host,,}" in
      localhost|127.*|::1) continue ;;
    esac
    remote_host="$host"
    break
  done
  [[ -n "$remote_host" ]] || return 0
  host="$remote_host"

  props_file=/etc/xroad.properties
  [[ ! -f /etc/xroad/xroad.properties ]] || props_file=/etc/xroad/xroad.properties
  if [[ -f "$props_file" && -n "$(get_db_prop "$props_file" postgres.connection.password)" ]]; then
    return 0
  fi

  preflight_fail "The serverconf database host $host is not on this host, so the upgrade treats the database as remote. The upgrade creates the databases openbao, ds-control-plane and ds-identity-hub on it with the database master user, and $props_file has no postgres.connection.password. Add postgres.connection.user and postgres.connection.password for the master user to $props_file, then run the wizard again."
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
  if [[ -n "$XROAD_SKIP_RAM_CHECK" ]]; then
    normalize_bool XROAD_SKIP_RAM_CHECK
  fi
  is_supported_os_release "$OS_ID" "$OS_VERSION_ID" \
    || preflight_fail "Unsupported OS: $OS_NAME $OS_VERSION_ID. Supported: Ubuntu 24.04/26.04, RHEL 9/10."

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

  confirm_low_memory

  log_message ""
  log_info "Preflight checks passed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
