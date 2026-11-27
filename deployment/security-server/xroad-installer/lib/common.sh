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
  local jdbc_url hostport db_path

  if [[ ! -f "$DB_PROPS" ]]; then
    log_die "$DB_PROPS not found."
  fi

  jdbc_url=$(get_serverconf_prop 'hibernate.connection.url' | tr -d ' ')

  if [[ -z "$jdbc_url" ]]; then
    log_die "serverconf JDBC URL not found in $DB_PROPS."
  fi

  hostport=$(echo "$jdbc_url" | sed 's|jdbc:postgresql://\([^/]*\)/.*|\1|')

  db_host="${hostport%%:*}"
  if [[ "$hostport" == *:* ]]; then
    db_port="${hostport##*:}"
  else
    db_port="5432"
  fi

  db_user=$(get_serverconf_prop 'hibernate.connection.username')
  db_password=$(get_serverconf_prop 'hibernate.connection.password')
  db_user="${db_user%%@*}"

  db_path=$(echo "$jdbc_url" | sed 's|jdbc:postgresql://[^/]*/\([^?]*\).*|\1|')
  db_database="${db_path:-serverconf}"
}

# Checks that PostgreSQL is reachable and at major version 15 or newer.
# Prints the major version and returns 0, or prints the problem and returns 1.
pg_check_version() {
  local host="$1"
  local port="$2"
  local user="$3"
  local pass="$4"

  if ! command -v psql >/dev/null 2>&1; then
    echo "The psql client is not installed, so PostgreSQL at $host:$port cannot be reached"
    return 1
  fi

  local pg_version_num
  pg_version_num=$(PGPASSWORD="$pass" psql -w -h "$host" -p "$port" -U "$user" \
    -d postgres -tAc "SHOW server_version_num" 2>/dev/null | tr -d '[:space:]') || {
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
    crudini --set "$file" "" "$key" "$value"
    if [[ "$is_secret" == "true" ]]; then
      log_info "Added ${key} to ${file}"
    else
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

package_installed_ubuntu() {
  dpkg-query -W -f='${Status}' "$1" 2>/dev/null | grep -q '^install ok installed$'
}

package_installed_rhel() {
  rpm -q --quiet "$1"
}

package_installed() {
  execute_by_os package_installed_ubuntu package_installed_rhel "$1"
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
# branch starts OpenBao + the secret-store init service, which step 9 (TLS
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
