#!/bin/bash
#
# The password of the X-Road 7 ACME account keystore, shared by the upgrade preflight, the upgrade wizard
# and the acme-account-keys migration step. Sourced after lib/common.sh.
#
# Usage (when sourced):
#   acme_keystore_password           # Prints the password, or nothing when none is known
#   acme_keystore_password_missing   # Returns 0 when acme.p12 exists and no password is known
#   prompt_acme_keystore_password    # Interactive: asks for the password or a skip, exports the password
#

ACME_KEYSTORE_FILE="/etc/xroad/ssl/acme.p12"
ACME_CONFIG_FILE="/etc/xroad/conf.d/acme.yml"

# Prints the password in the account-keystore-password field of acme.yml, without quotes.
acme_yml_keystore_password() {
  [[ -f "$ACME_CONFIG_FILE" ]] || return 0
  grep -E '^account-keystore-password:' "$ACME_CONFIG_FILE" 2>/dev/null \
    | sed -E 's/^account-keystore-password:[[:space:]]*//' \
    | sed -E "s/^[\"']//; s/[\"']\$//" || true
}

# Prints the first known password: XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD, then acme.yml, then
# ACCOUNT_KEYSTORE_PASSWORD (the order X-Road 7 used, after the migration variable).
acme_keystore_password() {
  local password="${XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD:-}"
  if [[ -z "$password" ]]; then
    password=$(acme_yml_keystore_password)
  fi
  if [[ -z "$password" ]]; then
    password="${ACCOUNT_KEYSTORE_PASSWORD:-}"
  fi
  printf '%s\n' "$password"
}

acme_keystore_password_missing() {
  [[ -f "$ACME_KEYSTORE_FILE" ]] || return 1
  [[ -z "$(acme_keystore_password)" ]]
}

# Asks for the keystore password when acme.p12 exists and no password is known, or lets the operator skip.
# The password stays in the environment of this run. Runs in the wizard process, so later steps see it.
# Does nothing in unattended mode: the preflight has warned already.
prompt_acme_keystore_password() {
  acme_keystore_password_missing || return 0
  [[ "${XROAD_MIGRATION_UNATTENDED:-}" == "true" ]] && return 0

  local choice password
  choice=$(whiptail --title "ACME account keystore" --menu \
    "The ACME account keystore $ACME_KEYSTORE_FILE has no password in acme.yml or in the environment.\n\nWithout the password the ACME account keys cannot be migrated. X-Road 8 then registers new ACME accounts with the EAB credentials from the ACME configuration." \
    18 78 2 \
    password "Enter the keystore password" \
    skip "Skip and register new ACME accounts" 3>&1 1>&2 2>&3) || choice="skip"

  if [[ "$choice" == "password" ]]; then
    password=$(whiptail --title "ACME account keystore" --passwordbox \
      "Enter the password of $ACME_KEYSTORE_FILE." 10 60 3>&1 1>&2 2>&3) || password=""
    if [[ -n "$password" ]]; then
      export XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD="$password"
      log_info "ACME account keystore password set for this run"
      return 0
    fi
  fi
  log_warn "ACME account keys will not be migrated. X-Road 8 will register new ACME accounts with the EAB credentials from xroad.acme."
}
