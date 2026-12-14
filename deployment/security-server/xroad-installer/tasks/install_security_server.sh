#!/bin/bash

set -euo pipefail

# Get the directory where this script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Source common functions and logging
source "$SCRIPT_DIR/../lib/common.sh"

# Environment variables with defaults
XROAD_SS_PACKAGE="${XROAD_SS_PACKAGE:-xroad-securityserver}"
XROAD_DB_CONNECTION_HOST_PORT="${XROAD_DB_CONNECTION_HOST_PORT:-}"
XROAD_TLS_HOSTNAME="${XROAD_TLS_HOSTNAME:-}"
XROAD_TLS_ALT_NAMES="${XROAD_TLS_ALT_NAMES:-}"
XROAD_PROXY_MEM_SETTING="${XROAD_PROXY_MEM_SETTING:-}"
XROAD_SECRET_STORE_TYPE="${XROAD_SECRET_STORE_TYPE:-local}"

# Also the name of the systemd unit the package ships.
SECRET_STORE_LOCAL_PACKAGE="xroad-secret-store-local"

# Packages the install step passes to apt/dnf. For the local secret store, the package is named
# explicitly, so the package manager reports the real unmet dependency instead of falling back to
# the always-installable remote alternative.
SS_PACKAGES=("$XROAD_SS_PACKAGE")
if [[ "$XROAD_SECRET_STORE_TYPE" == "local" ]]; then
  SS_PACKAGES+=("$SECRET_STORE_LOCAL_PACKAGE")
fi

# Helper to set debconf selections
set_debconf() {
  local package="$1"
  local key="$2"
  local type="$3"
  local value="$4"
  echo "$package $key $type $value" | debconf-set-selections
  log_info "$key value set."
}

# Ensure debconf-utils is installed for debconf-set-selections
ensure_debconf_utils() {
  if ! command -v debconf-set-selections >/dev/null; then
    log_message "Installing debconf-utils..."
    apt-get update && apt-get install -y debconf-utils
  fi
}

# Apply proxy memory settings using the local helper script (before package installation)
# XROAD_PROXY_MEM_SETTING is expected to contain values like "100m 512m" (min max)
apply_proxy_memory() {
  if [[ -z "$XROAD_PROXY_MEM_SETTING" ]]; then
    return
  fi

  # Use local helper script from installer package
  local proxy_helper="$SCRIPT_DIR/../lib/proxy_memory_helper.sh"
  if [[ -x "$proxy_helper" ]]; then
    log_message "Applying proxy memory settings: $XROAD_PROXY_MEM_SETTING"
    mkdir -p /etc/xroad/services/
    if $proxy_helper apply $XROAD_PROXY_MEM_SETTING; then
      log_info "Proxy memory settings applied successfully"
    else
      log_warn "Failed to apply proxy memory settings. Please verify the settings in /etc/xroad/services/local.properties file."
    fi
  else
    log_warn "Proxy memory helper script not found at $proxy_helper"
  fi
}

# Install security server for Ubuntu
install_security_server_ubuntu() {
  log_message "Installing X-Road Security Server for Ubuntu..."
  log_message ""

  log_message "Packages to install: ${SS_PACKAGES[*]}"
  log_message ""

  ensure_debconf_utils

  log_message "Preseeding configuration..."
  
  # Preseed admin user
  set_debconf "xroad-base" "xroad-common/username" "string" "$XROAD_ADMIN_USERNAME"
  # Preseed database host
  if [[ -n "$XROAD_DB_CONNECTION_HOST_PORT" ]]; then
    set_debconf "xroad-proxy" "xroad-common/database-host" "string" "$XROAD_DB_CONNECTION_HOST_PORT"
  fi

  # Preseed proxy memory
  if [[ -n "$XROAD_PROXY_MEM_SETTING" ]]; then
    set_debconf "xroad-proxy" "xroad-common/proxy-memory" "string" "$XROAD_PROXY_MEM_SETTING"
  fi

  local pkg_word="Package"
  if (( ${#SS_PACKAGES[@]} > 1 )); then
    pkg_word="Packages"
  fi

  log_message "Installing ${SS_PACKAGES[*]}..."
  if DEBIAN_FRONTEND=noninteractive apt-get install -y "${SS_PACKAGES[@]}"; then
    log_info "$pkg_word ${SS_PACKAGES[*]} installed successfully"
  else
    log_die "Failed to install ${SS_PACKAGES[*]}"
  fi
  log_message ""
}

# Install security server for RHEL
install_security_server_rhel() {
  log_message "Installing X-Road Security Server for RHEL..."
  log_message ""

  log_message "Packages to install: ${SS_PACKAGES[*]}"
  log_message ""

  local pkg_word="Package"
  if (( ${#SS_PACKAGES[@]} > 1 )); then
    pkg_word="Packages"
  fi

  log_message "Installing ${SS_PACKAGES[*]}..."
  if dnf install -y "${SS_PACKAGES[@]}"; then
    log_info "$pkg_word ${SS_PACKAGES[*]} installed successfully"
  else
    log_die "Failed to install ${SS_PACKAGES[*]}"
  fi
  log_message ""

  # Add admin user
  # The username is passed via XROAD_ADMIN_USERNAME
  if [[ -n "$XROAD_ADMIN_USERNAME" ]]; then
    log_message "Configuring admin user: $XROAD_ADMIN_USERNAME"
    if [[ -x /usr/share/xroad/bin/xroad-add-admin-user.sh ]]; then
       if /usr/share/xroad/bin/xroad-add-admin-user.sh "$XROAD_ADMIN_USERNAME"; then
         log_info "Admin user '$XROAD_ADMIN_USERNAME' setup successfully"
       else
         log_die "Failed to setup admin user '$XROAD_ADMIN_USERNAME'"
       fi
    else
       log_die "/usr/share/xroad/bin/xroad-add-admin-user not found"
    fi
  else
    log_warn "XROAD_ADMIN_USERNAME not set, skipping admin user creation. You may need to create it manually using /usr/share/xroad/bin/xroad-add-admin-user.sh."
  fi
}

# Confirms the local secret store package installed and its systemd unit came up. Ends the
# installer run on either failure, before the success line is logged.
check_secret_store_local() {
  log_message "Checking secret store: $SECRET_STORE_LOCAL_PACKAGE"

  if ! package_installed "$SECRET_STORE_LOCAL_PACKAGE"; then
    local check_cmd
    if [[ "$OS_FAMILY" == "debian" ]]; then
      check_cmd="apt-get install -s $SECRET_STORE_LOCAL_PACKAGE"
    else
      check_cmd="dnf install --assumeno $SECRET_STORE_LOCAL_PACKAGE"
    fi
    log_die "Secret store package $SECRET_STORE_LOCAL_PACKAGE is not installed. Check: $check_cmd"
  fi

  if ! wait_for_service_active "$SECRET_STORE_LOCAL_PACKAGE"; then
    log_die "Secret store service $SECRET_STORE_LOCAL_PACKAGE is not active. Check: systemctl status $SECRET_STORE_LOCAL_PACKAGE openbao"
  fi

  log_info "Secret store $SECRET_STORE_LOCAL_PACKAGE is installed and active"
}

main() {
  log_message "================================"
  log_message "Installing Security Server"
  log_message "================================"
  log_message ""

  # Check if running as root
  require_root
  apply_proxy_memory
  execute_by_os install_security_server_ubuntu install_security_server_rhel

  if [[ "$XROAD_SECRET_STORE_TYPE" == "local" ]]; then
    check_secret_store_local
  fi

  log_message ""
  log_message "================================"
  log_info "Security Server installation completed successfully!"
  log_message "================================"
}

# Run main function if script is executed directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  main
fi
