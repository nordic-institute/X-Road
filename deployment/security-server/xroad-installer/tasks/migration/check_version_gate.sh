#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"

XROAD_UPGRADE_CONFIRMED="${XROAD_UPGRADE_CONFIRMED:-}"

# Skip interactive confirmation when validating before whiptail setup.
NO_CONFIRM=false

# Confirm the upgrade interactively.
confirm_upgrade() {
  local confirm_question="Proceed with upgrade to 8.0?"
  if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
    confirm_question="Resume the interrupted upgrade to 8.0?"
  fi

  if [[ "${XROAD_UPGRADE_CONFIRMED:-}" == "yes" ]]; then
    log_info "Upgrade confirmed via XROAD_UPGRADE_CONFIRMED env var"
    return 0
  fi

  if whiptail --title "X-Road Upgrade Confirmation" --yesno \
    "Detected X-Road version: $XROAD_VERSION\n\n$confirm_question" 10 60; then
    log_info "Operator confirmed upgrade"
  else
    log_warn_exit "Upgrade cancelled by operator"
  fi
}

parse_args() {
  while [[ $# -gt 0 ]]; do
    case $1 in
      --no-confirm)
          NO_CONFIRM=true
          shift
          ;;
      *)
          log_die "Unknown option: $1"
          ;;
    esac
  done
}

main() {
  parse_args "$@"

  if [[ "$NO_CONFIRM" == "true" ]]; then
    log_message "Checking source X-Road version..."
  else
    log_message "==============================="
    log_message "Step: Version Gate Check"
    log_message "==============================="
    log_message ""
  fi

  require_root

  classify_upgrade_state

  if [[ "$XROAD_UPGRADE_MODE" == "done" ]]; then
    log_info "X-Road $XROAD_VERSION is already upgraded; nothing to do."
    return 0
  fi

  if [[ "$NO_CONFIRM" == "true" ]]; then
    log_info "X-Road $XROAD_VERSION is supported for upgrade"
  else
    confirm_upgrade
    log_message ""
    log_info "Version gate passed."
  fi
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main "$@"; fi
