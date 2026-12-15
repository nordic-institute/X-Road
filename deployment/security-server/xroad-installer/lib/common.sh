#!/bin/bash

# Color codes for output
RED='\033[0;31m'
YELLOW='\033[1;33m'
GREEN='\033[0;32m'
NC='\033[0m' # No Color

# Log file location
TIMESTAMP=$(date '+%Y-%m-%d_%H%M%S')
XROAD_INSTALLER_LOG_FILE="${XROAD_INSTALLER_LOG_FILE:-xroad-installer-${TIMESTAMP}.log}"

# Exit codes
EXIT_SUCCESS=0
EXIT_ERROR=1
# shellcheck disable=SC2034
EXIT_CANCELLED=130

# Return current timestamp in standard format
timestamp() {
  date '+%Y-%m-%d %H:%M:%S'
}

# Initialize log file with header if it doesn't exist
init_log() {
  # Ensure the directory for the log file exists
  mkdir -p "$(dirname "$XROAD_INSTALLER_LOG_FILE")"

  if [[ ! -f "$XROAD_INSTALLER_LOG_FILE" ]]; then
    touch "$XROAD_INSTALLER_LOG_FILE"
    {
      echo "================================================"
      echo "X-Road Security Server Installation Log"
      echo "Started: $(timestamp)"
      echo "================================================"
    } >> "$XROAD_INSTALLER_LOG_FILE"
  fi
}

# Log info message to console and file
log_info() {
  local message="$1"
  local ts
  ts=$(timestamp)

  # Console output with color
  echo -e "${GREEN}✓${NC} $message" >&2

  # File output without color codes
  init_log
  echo "[$ts] $message" >> "$XROAD_INSTALLER_LOG_FILE"
}

# Log warning message to console and file
log_warn() {
  local message="$1"
  local ts
  ts=$(timestamp)

  # Console output with color
  echo -e "${YELLOW}⚠${NC}  WARNING: $message" >&2

  # File output without color codes
  init_log
  echo "[$ts] [WARN] $message" >> "$XROAD_INSTALLER_LOG_FILE"
}

# Log error message to console and file
log_error() {
  local message="$1"
  local ts
  ts=$(timestamp)

  # Console output with color
  echo -e "${RED}✗${NC} ERROR: $message" >&2

  # File output without color codes
  init_log
  echo "[$ts] [ERROR] $message" >> "$XROAD_INSTALLER_LOG_FILE"
}

# Log plain message to console and file (without prefix)
log_message() {
  local message="$1"
  local ts
  ts=$(timestamp)

  # Console output
  echo "$message" >&2

  # File output
  init_log
  echo "[$ts] $message" >> "$XROAD_INSTALLER_LOG_FILE"
}

# Log error message and exit
log_die() {
  log_error "$1"
  exit $EXIT_ERROR
}

# Log warning message and exit with success (for cancellations/skips)
log_warn_exit() {
  log_warn "$1"
  exit $EXIT_SUCCESS
}

# Read a value from a sectionless properties file using crudini.
# Returns an empty string when the key is not found.
get_db_prop() {
  local file="$1"
  local key="$2"
  local value

  if value=$(crudini --get <(
    printf '[default]\n'
    cat "$file"
  ) default "$key" 2>/dev/null); then
    printf '%s\n' "$value"
  fi
}

# Reads a serverconf property of db.properties in the X-Road 8 format (xroad.db. prefix) or, when the file
# has not been migrated yet, in the X-Road 7 format. Prints an empty string when neither key is set.
get_serverconf_prop() {
  local suffix="$1"
  local value

  value=$(get_db_prop "$DB_PROPS" "xroad.db.serverconf.$suffix")
  if [[ -z "$value" ]]; then
    value=$(get_db_prop "$DB_PROPS" "serverconf.$suffix")
  fi
  printf '%s\n' "$value"
}

read_serverconf_pg_connection() {
  local jdbc_url hostport first_host db_path

  if [[ ! -f "$DB_PROPS" ]]; then
    log_die "$DB_PROPS not found."
  fi

  jdbc_url=$(get_serverconf_prop 'hibernate.connection.url' | tr -d ' ')

  if [[ -z "$jdbc_url" ]]; then
    log_die "serverconf JDBC URL not found in $DB_PROPS."
  fi

  hostport=$(echo "$jdbc_url" | sed 's|jdbc:postgresql://\([^/]*\)/.*|\1|')

  first_host="${hostport%%,*}"
  db_host="${first_host%%:*}"
  if [[ "$first_host" == *:* ]]; then
    db_port="${first_host##*:}"
  else
    db_port="5432"
  fi

  db_conn_user=$(get_serverconf_prop 'hibernate.connection.username')
  db_password=$(get_serverconf_prop 'hibernate.connection.password')

  db_path=$(echo "$jdbc_url" | sed 's|jdbc:postgresql://[^/]*/\([^?]*\).*|\1|')
  db_database="${db_path:-serverconf}"
}

DB_LIBPQ_ENV="/etc/xroad/db_libpq.env"

# Runs psql the way the X-Road services connect: the settings of db_libpq.env apply, and PGHOST and PGPORT
# from it win over the host and port of the JDBC URL. The file is sourced in a subshell, without nounset, and
# its exit status is ignored.
# Args: host, port, user, password, database, then the psql arguments.
psql_as_serverconf() {
  local host="$1" port="$2" user="$3" pass="$4" database="$5"
  shift 5
  (
    set +u
    if [[ -f "$DB_LIBPQ_ENV" ]]; then
      # shellcheck source=/dev/null
      source "$DB_LIBPQ_ENV" || true
    fi
    PGPASSWORD="$pass" exec psql -h "${PGHOST:-$host}" -p "${PGPORT:-$port}" -U "$user" -d "$database" "$@"
  )
}

# Checks that PostgreSQL is reachable and at major version 15 or newer.
# Prints the major version and returns 0, or prints the problem and returns 1.
# Args: host, port, user, password and, optionally, the database (default postgres).
pg_check_version() {
  local host="$1"
  local port="$2"
  local user="$3"
  local pass="$4"
  local database="${5:-postgres}"

  if ! command -v psql >/dev/null 2>&1; then
    echo "The psql client is not installed, so PostgreSQL at $host:$port cannot be reached"
    return 1
  fi

  local pg_version_num
  pg_version_num=$(psql_as_serverconf "$host" "$port" "$user" "$pass" "$database" \
    -w -tAc "SHOW server_version_num" 2>/dev/null | tr -d '[:space:]') || {
    echo "Could not connect to PostgreSQL at $host:$port"
    return 1
  }

  if ! [[ "$pg_version_num" =~ ^[0-9]+$ ]]; then
    echo "Could not determine the PostgreSQL version at $host:$port"
    return 1
  fi

  local pg_major=$(( pg_version_num / 10000 ))
  if [[ "$pg_major" -lt 15 ]]; then
    echo "PostgreSQL version $pg_major is not supported. Minimum required version is 15."
    return 1
  fi
  echo "$pg_major"
}

# Check PostgreSQL server version. Exits with error if PostgreSQL cannot be reached or its major version < 15.
check_pg_version() {
  local pg_major
  pg_major=$(pg_check_version "$@") || log_die "$pg_major"
  log_info "PostgreSQL version $pg_major verified (minimum: 15)"
}

handle_os_not_supported() {
  local os_name="$1"
  local os_version="${2:-}"

  log_error "Unsupported OS: $os_name $os_version"
  log_message "Supported versions are:"
  log_message "  - Ubuntu 24.04/26.04"
  log_message "  - RHEL 9/10"
  exit $EXIT_ERROR
}

# Succeeds when the OS ID and VERSION_ID of /etc/os-release name a supported release:
# Ubuntu 24.04 or 26.04, RHEL 9 or 10 and its rebuilds.
# Args: $1 - OS ID, $2 - VERSION_ID.
is_supported_os_release() {
  local id="$1" version="$2"
  case "$id" in
    ubuntu)
      [[ "$version" == "24.04" || "$version" == "26.04" ]]
      ;;
    rhel|rocky|almalinux|ol)
      [[ "$version" =~ ^9\. || "$version" =~ ^10\. ]]
      ;;
    *)
      return 1
      ;;
  esac
}

# Detect OS type
detect_os() {
  if [[ -f /etc/os-release ]]; then
    . /etc/os-release
    OS_ID="$ID"
    OS_VERSION_ID="$VERSION_ID"
    OS_NAME="$NAME"

    # Set OS family for grouping related distributions
    case "$OS_ID" in
      ubuntu|debian)
        OS_FAMILY="debian"
        ;;
      rhel|rocky|almalinux|ol)
        OS_FAMILY="rhel"
        ;;
      *)
        OS_FAMILY="$OS_ID"
        ;;
    esac
  else
    log_die "Cannot detect OS type"
  fi
}

# Fills the X-Road 8 repository variables that are not set, with the defaults of the detected OS family.
# Requires detect_os to have run.
set_v8_repo_defaults() {
  XROAD_REPO_BASE_URL="${XROAD_REPO_BASE_URL:-https://artifactory.niis.org}"
  XROAD_REPO_GPG_KEY_URL="${XROAD_REPO_GPG_KEY_URL:-https://artifactory.niis.org/api/gpg/key/public}"

  case "$OS_FAMILY" in
    debian)
      XROAD_REPO_MAIN="${XROAD_REPO_MAIN:-xroad8-snapshot-deb}"
      ;;
    rhel)
      XROAD_REPO_MAIN="${XROAD_REPO_MAIN:-xroad8-snapshot-rpm}"
      ;;
    *)
      handle_os_not_supported "$OS_NAME" "$OS_VERSION_ID"
      ;;
  esac
}

# Prints the X-Road 8 repository of the detected OS family: "URL suite component" on Debian (the suite
# is the codename given as $1 plus -current), the base URL on RHEL. XROAD_REPO_URL_OVERRIDE wins.
# Requires set_v8_repo_defaults to have run.
v8_repo_url() {
  if [[ -n "${XROAD_REPO_URL_OVERRIDE:-}" ]]; then
    printf '%s\n' "$XROAD_REPO_URL_OVERRIDE"
  elif [[ "$OS_FAMILY" == debian ]]; then
    printf '%s/%s %s-current main\n' "$XROAD_REPO_BASE_URL" "$XROAD_REPO_MAIN" "$1"
  else
    printf '%s/%s\n' "$XROAD_REPO_BASE_URL" "$XROAD_REPO_MAIN"
  fi
}

require_root() {
  if [[ $EUID -ne 0 ]]; then
    log_die "This script must be run as root"
  fi
}

# Normalise a boolean-ish value in place to "true"/"false"; exit on invalid input.
# Usage: normalize_bool VAR_NAME  (mutates the named variable)
normalize_bool() {
  local -n ref="$1"
  case "${ref,,}" in
    true|yes|1|on)   ref="true" ;;
    false|no|0|off)  ref="false" ;;
    *) log_die "Invalid value for $1: '$ref' (expected true/false)" ;;
  esac
}

# Succeeds when crudini --get, run in a UTF-8, C or POSIX locale, would read the value back changed.
# That is the case when the value
#  - holds a CR or LF,
#  - starts or ends with a character that crudini strips, or
#  - has a first ';' that directly follows such a character, which crudini reads as the start of an inline comment.
# crudini strips what Python str.strip() strips: tab, VT, FF, U+001C to U+001F, space, U+0085, U+00A0, U+1680,
# U+2000 to U+200A, U+2028, U+2029, U+202F, U+205F and U+3000.
# A ';' at the start of the value, a ';' after any other character, and '#' anywhere are stored as given.
# Compares explicit UTF-8 byte sequences, so the check itself does not depend on the locale. Under a locale
# with another charset, such as ISO-8859-1, crudini decodes the bytes differently and this check does not match it.
# Args: value.
crudini_get_alters_value() {
  local -r value="$1"
  local edge
  local -ra edges=(
    ' ' $'\t' $'\v' $'\f' $'\x1c' $'\x1d' $'\x1e' $'\x1f'
    $'\xc2\x85' $'\xc2\xa0' $'\xe1\x9a\x80'
    $'\xe2\x80\x80' $'\xe2\x80\x81' $'\xe2\x80\x82' $'\xe2\x80\x83' $'\xe2\x80\x84' $'\xe2\x80\x85'
    $'\xe2\x80\x86' $'\xe2\x80\x87' $'\xe2\x80\x88' $'\xe2\x80\x89' $'\xe2\x80\x8a'
    $'\xe2\x80\xa8' $'\xe2\x80\xa9' $'\xe2\x80\xaf' $'\xe2\x81\x9f' $'\xe3\x80\x80'
  )

  if [[ "$value" == *$'\r'* || "$value" == *$'\n'* ]]; then
    return 0
  fi
  for edge in "${edges[@]}"; do
    if [[ "$value" == "$edge"* || "$value" == *"$edge" ]]; then
      return 0
    fi
    if [[ "$value" == *';'* && "${value%%;*}" == *"$edge" ]]; then
      return 0
    fi
  done
  return 1
}

# Writes a secret to a sectionless properties file exactly as crudini --set --inplace -- file '' key value does,
# without putting the value on any command line, where other users could read it.
# A short Python program reads the value from stdin and runs the crudini script with the value in its in-process
# argument list. It relies on what the crudini package depends on: /usr/bin/python3, the interpreter named in the
# first line of the crudini script, and python3-iniparse.
# Args: file, key, value.
set_secret_prop() {
  local -r file="$1" key="$2" value="$3"

  printf '%s' "$value" | /usr/bin/python3 -I -c '
import os, runpy, sys
crudini, file, key = sys.argv[1:4]
value = os.fsdecode(sys.stdin.buffer.read())
sys.argv = [crudini, "--set", "--inplace", "--", file, "", key, value]
runpy.run_path(crudini, run_name="__main__")
' "$(command -v crudini)" "$file" "$key"
}

# Helper function to write property if not already present
set_prop() {
  local file="$1"
  local key="$2"
  local value="$3"
  local is_secret="${4:-false}"

  if [[ ! -f "$file" ]]; then
    touch "$file"
  fi

  # Check if key is already set using crudini
  # For properties files without sections, we use an empty string for the section
  if ! crudini --get "$file" "" "$key" >/dev/null 2>&1; then
    if [[ "$is_secret" == "true" ]]; then
      set_secret_prop "$file" "$key" "$value" || return 1
      log_info "Added ${key} to ${file}"
    else
      crudini --set "$file" "" "$key" "$value"
      log_info "Added ${key} = ${value} to ${file}"
    fi
  else
    log_info "Property ${key} already exists in ${file}, skipping."
  fi
}

execute_by_os() {
#  $1 function for debian-based systems
#  $2 function for rhel-based systems
#  $3.. arguments passed to the chosen function
  local debian_fn="$1" rhel_fn="$2"
  shift 2

  if [[ -z "${OS_FAMILY:-}" ]]; then
    detect_os
    log_info "Detected OS: $OS_NAME $OS_VERSION_ID"
  fi

  local fn
  case "$OS_FAMILY" in
    debian) fn="$debian_fn" ;;
    rhel) fn="$rhel_fn" ;;
    *) handle_os_not_supported "$OS_NAME" "$OS_VERSION_ID"; return $EXIT_ERROR ;;
  esac

  "$fn" "$@"
}

# Memory an X-Road 8 Security Server needs. Measured: the nine Java services, OpenBao and PostgreSQL use
# 4056 MiB at most; the figure adds 25% headroom and rounds up to the next 512 MiB.
MIN_MEMORY_MIB=5120
# The kernel reserves part of the RAM, so MemTotal of a host sold with the minimum size is below it.
MEMORY_TOLERANCE_PERCENT=95

# Prints the total memory of the host in KiB; prints nothing when it cannot be read.
total_memory_kib() {
  awk '/^MemTotal:/ { print $2 }' /proc/meminfo 2>/dev/null || true
}

# Security Server country packages. Mirrors the country profile files shipped in the product.
COUNTRY_PACKAGES=(xroad-securityserver-ee xroad-securityserver-fi xroad-securityserver-is xroad-securityserver-fo)

UPGRADE_STATE_DIR="/var/lib/xroad-upgrade"
COUNTRY_PACKAGE_STATE_FILE="$UPGRADE_STATE_DIR/country-package.state"
OP_MONITOR_STATE_FILE="$UPGRADE_STATE_DIR/op-monitor.state"

# Token PIN sources of X-Road 7 and the sentinel written once the PIN is in OpenBao.
AUTOLOGIN_CUSTOM_SCRIPT="/usr/share/xroad/autologin/custom-fetch-pin.sh"
AUTOLOGIN_DEFAULT_SCRIPT="/usr/share/xroad/autologin/default-fetch-pin.sh"
AUTOLOGIN_PIN_FILE="/etc/xroad/autologin"
TOKEN_PINS_SENTINEL="$UPGRADE_STATE_DIR/step-signer-token-pins.done"

# The sentinel of the signer-token-pins step holds the status the migration CLI reported. The PINs are in
# OpenBao only for SUCCESS and PARTIAL_SUCCESS.
token_pins_stored() {
  grep -qxE 'SUCCESS|PARTIAL_SUCCESS' "$TOKEN_PINS_SENTINEL" 2>/dev/null
}

INSTALLER_LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SECRET_STORE_PROPERTIES_FILE="/etc/xroad/services/local.properties"

# Loads is_secondary_node from the dsp_ports.sh staged next to this file. The wizard runs steps before the
# package upgrade, when /usr/share/xroad/scripts holds no 8.x scripts yet.
load_node_guard() {
  local helper="$INSTALLER_LIB_DIR/dsp_ports.sh"
  [[ -r "$helper" ]] || log_die "$helper not found. The release tarball of the installer contains it; use it instead of a source tree copy."
  # shellcheck source=/dev/null
  source "$helper"
}

# Returns 0 and logs the reason when node.ini marks this host as a secondary node. Needs load_node_guard.
# Args: $1 - what is skipped
skip_on_secondary() {
  is_secondary_node || return 1
  log_info "Skipping $1: node.ini marks this host as a secondary node, so the primary node does it"
}

# Returns 0 when OpenBao runs on another host: the last XROAD_SECRET_STORE_HOST in local.properties is set
# and is not a loopback address. A missing or unreadable file, and a missing key, mean the local OpenBao.
secret_store_is_remote() {
  local host
  host=$(sed -n 's/^[[:space:]]*XROAD_SECRET_STORE_HOST=//p' "$SECRET_STORE_PROPERTIES_FILE" 2>/dev/null \
    | tail -n 1 | tr -d "[:space:]\"'" || true)
  case "$host" in
    "" | 127.* | localhost | ::1 | "[::1]") return 1 ;;
    *) return 0 ;;
  esac
}

package_installed_ubuntu() {
  dpkg-query -W -f='${Status}' "$1" 2>/dev/null | grep -q '^install ok installed$'
}

package_installed_rhel() {
  rpm -q --quiet "$1"
}

package_installed() {
  execute_by_os package_installed_ubuntu package_installed_rhel "$1"
}

POSTGRESQL_CLIENT_STREAM="postgresql:16"

# Succeeds on a RHEL 9 host where dnf sees no postgresql >= 15 provider.
# RHEL 9 ships PostgreSQL 13 by default; version 15 and later come only from module streams.
postgresql_client_provider_missing() {
  [[ -n "${OS_FAMILY:-}" ]] || detect_os
  [[ "$OS_FAMILY" == "rhel" && "${OS_VERSION_ID%%.*}" == "9" ]] || return 1
  [[ -z "$(dnf -q repoquery --qf '%{version}' --whatprovides 'postgresql >= 15' 2>/dev/null | grep -E '^[0-9]' || true)" ]]
}

# Succeeds when postgresql_client_provider_missing does and xroad-database-remote is installed.
postgresql_client_stream_missing() {
  package_installed xroad-database-remote || return 1
  postgresql_client_provider_missing
}

# Prints the stop message for a RHEL 9 host without a PostgreSQL client of version 15 or newer.
postgresql_client_stream_message() {
  local message
  message="xroad-database-remote needs a PostgreSQL client of version 15 or newer, and dnf offers none on this RHEL 9 host. "
  message+="Run 'dnf module enable $POSTGRESQL_CLIENT_STREAM', then run the installer or the upgrade wizard again. "
  message+="If the stream is already enabled, check that the package repositories are reachable."
  if package_installed postgresql-server; then
    message+=" The host has the postgresql-server package: the stream change also upgrades the local PostgreSQL server "
    message+="on the next package transaction, and its existing data directory cannot start with the new major version."
  fi
  printf '%s' "$message"
}

# Writes the key=value arguments atomically to the state file, creating its directory if needed.
record_state() {
  local state_file="$1"
  shift
  local state_dir
  state_dir=$(dirname "$state_file")

  if [[ ! -d "$state_dir" ]]; then
    mkdir -p "$state_dir"
    chmod 750 "$state_dir"
    log_info "Created state directory: $state_dir"
  fi

  local tmp
  tmp=$(mktemp "$state_file.XXXXXX")
  printf '%s\n' "$@" > "$tmp"
  mv "$tmp" "$state_file"
}

# Prints the value of a key in a state file, or nothing when the file or key is missing.
read_state_value() {
  local state_file="$1"
  local key="$2"
  [[ -f "$state_file" ]] || return 0
  sed -n "s/^${key}=//p" "$state_file"
}

# Creates the upgrade state directory when it is missing.
ensure_sentinel_dir() {
  if [[ ! -d "$UPGRADE_STATE_DIR" ]]; then
    mkdir -p "$UPGRADE_STATE_DIR"
    chmod 750 "$UPGRADE_STATE_DIR"
    log_info "Created sentinel directory: $UPGRADE_STATE_DIR"
  fi
}

# Sub-step sentinels of the migration CLI step.
is_step_done() {
  [[ -f "$UPGRADE_STATE_DIR/step-${1}.done" ]]
}

mark_step_done() {
  touch "$UPGRADE_STATE_DIR/step-${1}.done"
  rm -f "$UPGRADE_STATE_DIR/step-${1}.declined"
  log_info "Sentinel written: $UPGRADE_STATE_DIR/step-${1}.done"
}

# An operator who declines a sub-step leaves a marker, so the cleanup keeps the files the step would have migrated.
mark_step_declined() {
  touch "$UPGRADE_STATE_DIR/step-${1}.declined"
}

# Prints the path set under [section] key of local.ini, or the default.
v7_configured_path() {
  crudini --get /etc/xroad/conf.d/local.ini "$1" "$2" 2>/dev/null || echo "$3"
}

# Each wizard step from the package step on leaves a marker when it finishes; upgrade.done follows the last one.
# The phase names, in run order: packages, tls, migration, op-monitor-flag, dsp-ports, services-start, cleanup.
# The markers are empty files: their presence is the state.
UPGRADE_DONE_MARKER="$UPGRADE_STATE_DIR/upgrade.done"

# The migration CLI JAR path, shared by the wizard and the migration tasks.
MIGRATION_CLI_JAR="/var/tmp/migration-cli.jar"

# The pre-upgrade snapshot of /etc/xroad is /var/lib/xroad/<prefix>-<timestamp>.tar.gz; an earlier installer left it in /etc/xroad.
PRE_UPGRADE_BACKUP_PREFIX="xroad-pre-v8-backup"

# Prints the path of each pre-upgrade snapshot found, one per line.
find_pre_upgrade_backups() {
  find /var/lib/xroad /etc/xroad -maxdepth 1 -type f -name "${PRE_UPGRADE_BACKUP_PREFIX}-*.tar.gz" 2>/dev/null | sort || true
}

is_phase_done() {
  [[ -f "$UPGRADE_STATE_DIR/phase-${1}.done" ]]
}

mark_phase_done() {
  ensure_sentinel_dir
  touch "$UPGRADE_STATE_DIR/phase-${1}.done"
  log_info "Step '$1' finished"
}

mark_upgrade_done() {
  ensure_sentinel_dir
  touch "$UPGRADE_DONE_MARKER"
}

# Removes the phase markers, upgrade.done, the migration CLI sub-step sentinels and declined markers. A fresh run starts
# from 7.8, so any marker found is left over from an earlier upgrade and must not steer a later resume.
clear_stale_upgrade_markers() {
  local marker
  local -a stale=()
  shopt -s nullglob
  stale=("$UPGRADE_STATE_DIR"/phase-*.done "$UPGRADE_STATE_DIR"/step-*.done "$UPGRADE_STATE_DIR"/step-*.declined)
  shopt -u nullglob
  [[ -f "$UPGRADE_DONE_MARKER" ]] && stale+=("$UPGRADE_DONE_MARKER")

  for marker in "${stale[@]}"; do
    rm -f "$marker"
    log_warn "Removed a leftover marker of an earlier upgrade: $marker"
  done
}

# Returns 0 when the phase still has to run: always on a fresh run, and on a resume until its marker exists.
upgrade_phase_pending() {
  [[ "${XROAD_UPGRADE_MODE:-fresh}" != "resume" ]] || ! is_phase_done "$1"
}

detect_xroad_version_ubuntu() {
  dpkg-query -W -f='${Version}' xroad-proxy 2>/dev/null
}

detect_xroad_version_rhel() {
  rpm -q --queryformat '%{VERSION}' xroad-proxy 2>/dev/null
}

# Prints the steps that recover a package step which stopped with X-Road 8 half installed.
package_step_recovery_steps() {
  printf '%s\n' \
    "1. Finish the package installation. Ubuntu: run 'dpkg --configure -a', then 'apt-get -f install'. RHEL: run 'dnf upgrade -y \"xroad-*\"'." \
    "2. Check that every X-Road package is fully installed at 8.x: on Ubuntu each line of 'dpkg -l \"xroad-*\"' for an installed package starts with 'ii'; on RHEL 'rpm -qa \"xroad-*\"' lists only 8.x versions. If not, do not go on: fix the package error first." \
    "3. Run 'touch $UPGRADE_STATE_DIR/phase-packages.done', then re-run the wizard: it resumes after the package step."
}

# Decides what the wizard does from the installed xroad-proxy version and the state markers.
# Sets XROAD_VERSION and XROAD_UPGRADE_MODE: "fresh" (7.8.x), "resume" (8.x, package step finished, upgrade
# not finished) or "done" (8.x, upgrade.done present). Stops the script for any other installation.
classify_upgrade_state() {
  XROAD_VERSION=$(execute_by_os detect_xroad_version_ubuntu detect_xroad_version_rhel) || true

  if [[ -z "$XROAD_VERSION" ]]; then
    log_die "xroad-proxy package not found. Cannot determine X-Road version."
  fi

  log_message "Detected X-Road version: $XROAD_VERSION"

  if [[ "$XROAD_VERSION" =~ ^7\.8\. ]]; then
    XROAD_UPGRADE_MODE=fresh
  elif [[ "$XROAD_VERSION" =~ ^8\. ]]; then
    if [[ -f "$UPGRADE_DONE_MARKER" ]]; then
      XROAD_UPGRADE_MODE="done"
    elif is_phase_done packages; then
      XROAD_UPGRADE_MODE=resume
    else
      log_die "X-Road $XROAD_VERSION is installed, but $UPGRADE_STATE_DIR has no record that this wizard finished its package step. Either the server was upgraded by other means, which the wizard cannot continue, or the package step stopped half-way. To recover from a package step that stopped half-way:
$(package_step_recovery_steps)"
    fi
  else
    log_die "This upgrade wizard requires X-Road 7.8.x. Detected version: $XROAD_VERSION"
  fi
}

# Prints the country package recorded before the upgrade, or "none".
captured_country_package() {
  local country_pkg
  country_pkg=$(read_state_value "$COUNTRY_PACKAGE_STATE_FILE" country_pkg)
  echo "${country_pkg:-none}"
}

# X-Road units that must NOT auto-start during package upgrade. The two xroad-ds-*
# units are held back so that they first start after write_dsp_ports.sh has stored
# the DID and DSP ports.
# xroad-secret-store-local is intentionally absent — its postinst fresh-install
# branch starts OpenBao + the secret-store init service, which step 11 (TLS
# migration) needs.
XROAD_MASK_UNITS=(
  xroad-base.service
  xroad-signer.service
  xroad-confclient.service
  xroad-confproxy.service
  xroad-proxy.service
  xroad-proxy-ui-api.service
  xroad-monitor.service
  xroad-opmonitor.service
  xroad-auxiliary-service.service
  xroad-ds-identity-hub.service
  xroad-ds-control-plane.service
)

mask_xroad_units() {
  log_message "Masking X-Road units to suppress auto-start during package upgrade:"
  for unit in "${XROAD_MASK_UNITS[@]}"; do
    log_message "  - $unit"
    systemctl mask "$unit" >/dev/null 2>&1 || true
  done
  log_info "X-Road units masked (xroad-secret-store-local left unmasked)"
}

unmask_xroad_units() {
  log_message "Unmasking X-Road units before service start:"
  for unit in "${XROAD_MASK_UNITS[@]}"; do
    log_message "  - $unit"
    systemctl unmask "$unit" >/dev/null 2>&1 || true
  done
  systemctl daemon-reload

  # On RHEL, %systemd_post's `systemctl preset` was blocked by the mask for
  # fresh-install V8 units (xroad-ds-identity-hub, xroad-ds-control-plane,
  # xroad-auxiliary-service). Preset applies the vendor preset policy to every
  # unit in the list, so those units get their default enabled-on-boot state.
  # It also re-enables a unit the operator had disabled.
  for unit in "${XROAD_MASK_UNITS[@]}"; do
    systemctl preset "$unit" >/dev/null 2>&1 || true
  done

  log_info "X-Road units unmasked"
}
