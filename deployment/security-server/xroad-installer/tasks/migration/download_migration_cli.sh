#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"

# Required: Artifactory download URL for the migration-cli fat JAR.
# Example: export XROAD_MIGRATION_CLI_URL=https://artifactory.example.com/migration-cli-1.0.0.jar
XROAD_MIGRATION_CLI_URL="${XROAD_MIGRATION_CLI_URL:-https://artifactory.niis.org/artifactory/xroad-scripts/0.0.1-beta/migration-cli.jar}"

MIGRATION_CLI_SHA256="${MIGRATION_CLI_JAR}.sha256"

download_sha256() {
  local sha256_url="${XROAD_MIGRATION_CLI_URL}.sha256"

  log_message "Downloading migration-cli checksum..."
  log_message "URL: $sha256_url"
  log_message "Destination: $MIGRATION_CLI_SHA256"

  if command -v curl >/dev/null 2>&1; then
    if curl -fsSL "$sha256_url" -o "$MIGRATION_CLI_SHA256"; then
      log_info "Downloaded migration-cli.jar.sha256 via curl"
    else
      log_die "curl failed to download migration-cli checksum from $sha256_url"
    fi
  elif command -v wget >/dev/null 2>&1; then
    if wget -qO "$MIGRATION_CLI_SHA256" "$sha256_url"; then
      log_info "Downloaded migration-cli.jar.sha256 via wget"
    else
      log_die "wget failed to download migration-cli checksum from $sha256_url"
    fi
  else
    log_die "Neither curl nor wget is available. Install one to proceed."
  fi

  if [[ ! -s "$MIGRATION_CLI_SHA256" ]]; then
    log_die "Checksum file is missing or empty at $MIGRATION_CLI_SHA256"
  fi
}

verify_jar_checksum() {
  local expected
  expected=$(awk '{print $1}' "$MIGRATION_CLI_SHA256" | tr '[:upper:]' '[:lower:]' | tr -d '[:space:]')

  if [[ -z "$expected" ]] || ! [[ "$expected" =~ ^[0-9a-f]{64}$ ]]; then
    log_die "Could not extract a valid sha256 digest from $MIGRATION_CLI_SHA256 (got: '$expected')"
  fi

  local actual
  actual=$(sha256sum "$MIGRATION_CLI_JAR" | awk '{print $1}' | tr '[:upper:]' '[:lower:]')

  if [[ "$expected" == "$actual" ]]; then
    log_info "migration-cli.jar sha256 verified"
  else
    log_die "migration-cli.jar sha256 verification failed: expected $expected, got $actual"
  fi
}

download_jar() {
  if [[ -z "${XROAD_MIGRATION_CLI_URL:-}" ]]; then
    log_die "XROAD_MIGRATION_CLI_URL is required. Set it to the Artifactory download URL for migration-cli.jar."
  fi

  log_message "Downloading migration-cli JAR..."
  log_message "URL: $XROAD_MIGRATION_CLI_URL"
  log_message "Destination: $MIGRATION_CLI_JAR"

  if command -v curl >/dev/null 2>&1; then
    if curl -fsSL "$XROAD_MIGRATION_CLI_URL" -o "$MIGRATION_CLI_JAR"; then
      log_info "Downloaded migration-cli.jar via curl"
    else
      log_die "curl failed to download migration-cli JAR from $XROAD_MIGRATION_CLI_URL"
    fi
  elif command -v wget >/dev/null 2>&1; then
    if wget -qO "$MIGRATION_CLI_JAR" "$XROAD_MIGRATION_CLI_URL"; then
      log_info "Downloaded migration-cli.jar via wget"
    else
      log_die "wget failed to download migration-cli JAR from $XROAD_MIGRATION_CLI_URL"
    fi
  else
    log_die "Neither curl nor wget is available. Install one to proceed."
  fi

  if [[ ! -f "$MIGRATION_CLI_JAR" ]]; then
    log_die "JAR file not found at $MIGRATION_CLI_JAR after download"
  fi

  download_sha256
  verify_jar_checksum

  chmod 600 "$MIGRATION_CLI_JAR"
  log_info "migration-cli.jar permissions set to 600"
}

PIN_SOURCE_LOOKUP_ENTRY="org/niis/xroad/migration/tokenpin/PinSourceLookup"

# The package upgrade removes the default fetch-pin script, so the token PIN file is the only PIN source unless
# a custom script exists. An older migration CLI does not read the file, so the signer-token-pins step would skip
# it and the PIN would stay unmigrated. A jar that reads the PIN file contains the PinSourceLookup class. Zip entry
# names are stored uncompressed, so grep finds the name without running java.
check_pin_file_support() {
  [[ -f "$AUTOLOGIN_PIN_FILE" && ! -f "$AUTOLOGIN_CUSTOM_SCRIPT" ]] || return 0

  if ! grep -qaF "$PIN_SOURCE_LOOKUP_ENTRY" "$MIGRATION_CLI_JAR"; then
    rm -f "$MIGRATION_CLI_JAR"
    log_die "The migration CLI at $XROAD_MIGRATION_CLI_URL does not read the token PIN file $AUTOLOGIN_PIN_FILE, which is the only source of the token PIN on this host. Set XROAD_MIGRATION_CLI_URL to the migration-cli jar of the X-Road 8 release you are upgrading to."
  fi
}

# A jar that failed a check must not stay in /var/tmp, where a later run could use it.
remove_downloaded_files_on_failure() {
  local rc=$?
  if [[ $rc -ne 0 ]]; then
    rm -f "$MIGRATION_CLI_JAR" "$MIGRATION_CLI_SHA256" 2>/dev/null || true
  fi
}

main() {
  trap remove_downloaded_files_on_failure EXIT

  log_message "==============================="
  log_message "Step: Download Migration CLI"
  log_message "==============================="
  log_message ""

  require_root

  download_jar
  check_pin_file_support

  log_message ""
  log_info "Migration CLI downloaded to $MIGRATION_CLI_JAR"
  rm -f "$MIGRATION_CLI_SHA256" 2>/dev/null || true
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
