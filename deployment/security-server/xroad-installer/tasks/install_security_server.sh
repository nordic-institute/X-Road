#!/bin/bash

set -euo pipefail

# Get the directory where this script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Source common functions and logging
source "$SCRIPT_DIR/../lib/common.sh"

# Environment variables with defaults
XROAD_SS_PACKAGE="${XROAD_SS_PACKAGE:-xroad-securityserver}"
XROAD_DB_TYPE="${XROAD_DB_TYPE:-local}"
XROAD_DB_CONNECTION_HOST_PORT="${XROAD_DB_CONNECTION_HOST_PORT:-}"
export XROAD_MESSAGELOG_DB_HOST_PORT="${XROAD_MESSAGELOG_DB_HOST_PORT:-}"
XROAD_TLS_HOSTNAME="${XROAD_TLS_HOSTNAME:-}"
XROAD_TLS_ALT_NAMES="${XROAD_TLS_ALT_NAMES:-}"
XROAD_PROXY_MEM_SETTING="${XROAD_PROXY_MEM_SETTING:-}"

DB_PROPERTIES_FILE="/etc/xroad/db.properties"
SERVERCONF_URL_KEY="xroad.db.serverconf.hibernate.connection.url"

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

  log_message "Package to install: $XROAD_SS_PACKAGE"
  log_message ""

  ensure_debconf_utils

  log_message "Preseeding configuration..."
  
  # Preseed admin user
  set_debconf "xroad-base" "xroad-common/username" "string" "$XROAD_ADMIN_USERNAME"
  # Preseed database host
  if [[ -n "$XROAD_DB_CONNECTION_HOST_PORT" ]]; then
    set_debconf "xroad-proxy" "xroad-common/database-host" "string" "$XROAD_DB_CONNECTION_HOST_PORT"
  fi

  # Preseed message log database host
  if [[ -n "$XROAD_MESSAGELOG_DB_HOST_PORT" ]]; then
    set_debconf "xroad-proxy" "xroad-proxy/messagelog-database-host" "string" "$XROAD_MESSAGELOG_DB_HOST_PORT"
  fi

  # Preseed proxy memory
  if [[ -n "$XROAD_PROXY_MEM_SETTING" ]]; then
    set_debconf "xroad-proxy" "xroad-common/proxy-memory" "string" "$XROAD_PROXY_MEM_SETTING"
  fi

  # Install the security server package
  log_message "Installing $XROAD_SS_PACKAGE..."
  if DEBIAN_FRONTEND=noninteractive apt-get install -y "$XROAD_SS_PACKAGE"; then
    log_info "Package $XROAD_SS_PACKAGE installed successfully"
  else
    log_die "Failed to install $XROAD_SS_PACKAGE"
  fi
  log_message ""
}

# Writes the serverconf database URL of the remote database to db.properties, so that the package setup
# steps create all databases on that host. Does nothing unless the database type is remote and the database
# host is set. Stops when the file already names another host.
preseed_serverconf_url() {
  if [[ "$XROAD_DB_TYPE" != "remote" || -z "$XROAD_DB_CONNECTION_HOST_PORT" ]]; then
    return 0
  fi

  local existing_url existing_host_port
  local -r url_pattern='^jdbc:postgresql://([][A-Za-z0-9._:,-]+)([/?]|$)'
  if [[ ! -f "$DB_PROPERTIES_FILE" ]]; then
    mkdir -p "$(dirname "$DB_PROPERTIES_FILE")"
    install -m 0640 -o xroad -g xroad /dev/null "$DB_PROPERTIES_FILE"
  fi

  existing_url=$(get_db_prop "$DB_PROPERTIES_FILE" "$SERVERCONF_URL_KEY" | tr -d ' ')
  if [[ -z "$existing_url" ]]; then
    crudini --set "$DB_PROPERTIES_FILE" "" "$SERVERCONF_URL_KEY" "jdbc:postgresql://${XROAD_DB_CONNECTION_HOST_PORT}/serverconf"
    log_info "Added $SERVERCONF_URL_KEY for $XROAD_DB_CONNECTION_HOST_PORT to $DB_PROPERTIES_FILE"
    return 0
  fi

  if [[ ! "$existing_url" =~ $url_pattern ]]; then
    log_die "$DB_PROPERTIES_FILE sets $SERVERCONF_URL_KEY to a value that is not a PostgreSQL URL with a host and port. Correct the line or remove it from $DB_PROPERTIES_FILE, then run the installer again."
  fi
  existing_host_port="${BASH_REMATCH[1]}"
  if [[ "$existing_host_port" != "$XROAD_DB_CONNECTION_HOST_PORT" ]]; then
    log_die "$DB_PROPERTIES_FILE sets the serverconf database host to '$existing_host_port', but the installer database host is '$XROAD_DB_CONNECTION_HOST_PORT'. Remove the $SERVERCONF_URL_KEY line from $DB_PROPERTIES_FILE or set the installer database host to '$existing_host_port', then run the installer again."
  fi
  log_info "$DB_PROPERTIES_FILE already sets the serverconf database host to $existing_host_port"
}

# Install security server for RHEL
install_security_server_rhel() {
  log_message "Installing X-Road Security Server for RHEL..."
  log_message ""

  log_message "Package to install: $XROAD_SS_PACKAGE"
  log_message ""

  preseed_serverconf_url

  # Install the security server package
  log_message "Installing $XROAD_SS_PACKAGE..."
  if dnf install -y "$XROAD_SS_PACKAGE"; then
    log_info "Package $XROAD_SS_PACKAGE installed successfully"
  else
    log_die "Failed to install $XROAD_SS_PACKAGE"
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

main() {
  log_message "================================"
  log_message "Installing Security Server"
  log_message "================================"
  log_message ""

  # Check if running as root
  require_root
  apply_proxy_memory
  execute_by_os install_security_server_ubuntu install_security_server_rhel

  log_message ""
  log_message "================================"
  log_info "Security Server installation completed successfully!"
  log_message "================================"
}

# Run main function if script is executed directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  main
fi
