#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"

XROAD_UPGRADE_CONFIRMED="${XROAD_UPGRADE_CONFIRMED:-}"

# Confirm the upgrade interactively. A decline stops the wizard with EXIT_CANCELLED before any change.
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
    if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
      log_warn "Upgrade cancelled by operator. The upgrade is still unfinished; re-run the wizard to resume it."
    else
      log_warn "Upgrade cancelled by operator. No changes were made."
    fi
    exit "$EXIT_CANCELLED"
  fi
}

main() {
  log_message "==============================="
  log_message "Step: Version Gate Check"
  log_message "==============================="
  log_message ""

  require_root

  classify_upgrade_state

  if [[ "$XROAD_UPGRADE_MODE" == "done" ]]; then
    log_info "X-Road $XROAD_VERSION is already upgraded; nothing to do."
    return 0
  fi

  confirm_upgrade

  if [[ "$XROAD_UPGRADE_MODE" == "fresh" ]]; then
    clear_stale_upgrade_markers
  fi

  log_message ""
  log_info "Version gate passed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main "$@"; fi
