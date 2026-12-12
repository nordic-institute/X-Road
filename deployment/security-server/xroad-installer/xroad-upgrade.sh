#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

TIMESTAMP=$(date '+%Y-%m-%d_%H%M%S')

XROAD_INSTALLER_LOG_FILE="${XROAD_INSTALLER_LOG_FILE:-xroad-upgrade-${TIMESTAMP}.log}"
export XROAD_INSTALLER_LOG_FILE

source "$SCRIPT_DIR/lib/common.sh"
source "$SCRIPT_DIR/lib/acme_keystore.sh"

XROAD_UPGRADE_CONFIG_FILE="${XROAD_UPGRADE_CONFIG_FILE:-}"
XROAD_UPGRADE_UNATTENDED="${XROAD_UPGRADE_UNATTENDED:-}"
XROAD_UPGRADE_CONFIRMED="${XROAD_UPGRADE_CONFIRMED:-}"

XROAD_MIGRATION_UNATTENDED="${XROAD_MIGRATION_UNATTENDED:-}"
XROAD_MIGRATION_CLI_URL="${XROAD_MIGRATION_CLI_URL:-}"

XROAD_REPO_BASE_URL="${XROAD_REPO_BASE_URL:-}"
XROAD_REPO_MAIN="${XROAD_REPO_MAIN:-}"
XROAD_REPO_GPG_KEY_URL="${XROAD_REPO_GPG_KEY_URL:-}"
XROAD_REPO_URL_OVERRIDE="${XROAD_REPO_URL_OVERRIDE:-}"

OPENBAO_MIRROR="${OPENBAO_MIRROR:-}"
OPENBAO_MIRROR_USER="${OPENBAO_MIRROR_USER:-}"

XROAD_SS_PACKAGE="${XROAD_SS_PACKAGE:-}"

XROAD_DELETE_OBSOLETE_FILES="${XROAD_DELETE_OBSOLETE_FILES:-}"

XROAD_DID_PORT="${XROAD_DID_PORT:-}"
XROAD_DSP_PORT="${XROAD_DSP_PORT:-}"

XROAD_SKIP_RAM_CHECK="${XROAD_SKIP_RAM_CHECK:-}"

parse_args() {
  while [[ $# -gt 0 ]]; do
    case $1 in
      --config-file)
          if [[ $# -lt 2 ]]; then
              log_die "Missing path argument for --config-file"
          fi
          XROAD_UPGRADE_CONFIG_FILE="$2"
          shift 2
          ;;
      -h|--help)
          show_help
          exit 0
          ;;
      *)
          log_die "Unknown option: $1"
          ;;
    esac
  done
}

show_help() {
    # shellcheck source=/dev/null
    [[ -f "$SCRIPT_DIR/lib/dsp_ports.sh" ]] && source "$SCRIPT_DIR/lib/dsp_ports.sh"
    local did_default="${DSP_DEFAULT_DID_PORT:-built in}"
    local dsp_default="${DSP_DEFAULT_DSP_PORT:-built in}"
    cat << EOF
Usage: $(basename "$0") [OPTIONS]

X-Road Security Server Upgrade Wizard (7.8.x -> 8.0)

A run that failed after the package step can be started again: it resumes at the first unfinished step.
On a server the wizard has already upgraded, it reports that and changes nothing.

OPTIONS:
    --config-file FILE          Path to a configuration file containing upgrade settings
                                (see xroad-upgrade.conf.sample for available variables)
    -h, --help                  Show this help message

CONFIG FILE VARIABLES (set with --config-file):
    XROAD_DID_PORT              Port for the dataspace identity (DID) documents, 1024-65535 (default: $did_default)
    XROAD_DSP_PORT              Port for the Dataspace Protocol (DSP), 1024-65535 (default: $dsp_default)
                                Asked interactively when not set; with XROAD_UPGRADE_UNATTENDED=true the defaults are used.
                                Stored before the services start; a port that is already stored is kept.
    XROAD_SKIP_RAM_CHECK        Set to yes to continue on a server with less than 5 GiB of RAM (default: ask when
                                interactive, fail when XROAD_UPGRADE_UNATTENDED=true)

EXAMPLES:
    sudo ./xroad-upgrade.sh
    sudo ./xroad-upgrade.sh --config-file /path/to/xroad-upgrade.conf

    # Unattended (Ansible) — set XROAD_UPGRADE_UNATTENDED=true in the config file or env.
    sudo XROAD_UPGRADE_UNATTENDED=true ./xroad-upgrade.sh --config-file xroad-upgrade.conf

EOF
}

# Args:
#   $1 — task script name under tasks/migration/ (e.g. "check_version_gate.sh")
#   $2 — success log message (printed via log_info after successful completion)
#   $3 — failure recovery hint (shown in whiptail msgbox or passed to log_die), or the name of a function that
#        prints it; the function runs only when the step fails
# A task that exits with EXIT_CANCELLED was declined by the operator and has logged it: the wizard stops with
# the same status and no failure message.
run_step() {
  local task="$1"
  local success_msg="$2"
  local failure_hint="$3"
  local task_path="$SCRIPT_DIR/tasks/migration/$task"

  if [[ ! -f "$task_path" ]]; then
    log_die "Upgrade task not found: $task_path"
  fi

  local rc=0
  bash "$task_path" || rc=$?

  if [[ $rc -eq 0 ]]; then
    log_info "$success_msg"
  elif [[ $rc -eq $EXIT_CANCELLED ]]; then
    exit "$EXIT_CANCELLED"
  else
    if declare -F -- "$failure_hint" >/dev/null 2>&1; then
      failure_hint=$("$failure_hint")
    fi
    if [[ "${XROAD_UPGRADE_UNATTENDED:-}" == "true" ]]; then
      log_die "$failure_hint"
    else
      log_error "$failure_hint"
      whiptail --scrolltext --msgbox "$failure_hint" 22 78 --title "Upgrade Failed"
      exit $EXIT_ERROR
    fi
  fi
  log_message ""
}

# Runs a step of the first run only. A resumed upgrade has finished it already.
# Args: the same as run_step.
run_fresh_step() {
  if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
    return 0
  fi
  run_step "$@"
}

# Runs a step that follows the package step and marks it finished. A resumed upgrade skips a finished step.
# Args: $1 — phase name (see lib/common.sh), then the arguments of run_step.
run_phase() {
  local phase="$1"
  shift
  if ! upgrade_phase_pending "$phase"; then
    log_info "Step '$phase' is already finished — skipping"
    return 0
  fi
  run_step "$@"
  # The cleanup step writes upgrade.done and removes the markers: leave them removed.
  if [[ ! -f "$UPGRADE_DONE_MARKER" ]]; then
    mark_phase_done "$phase"
  fi
}

# Warns that each pre-upgrade snapshot of /etc/xroad is still on the host. It holds the token PIN and the private keys.
warn_pre_upgrade_backup_kept() {
  local backup
  while IFS= read -r backup; do
    [[ -n "$backup" ]] || continue
    log_warn "The pre-upgrade backup of /etc/xroad was kept: $backup. It holds the token PIN and the private keys. Move it off this host or delete it."
  done < <(find_pre_upgrade_backups)
}

# Prints the recovery hint for a failed package step.
package_failure_hint() {
  printf '%s\n' "Package upgrade failed. V8 repo is active. Check this step's log messages for the package that failed. If xroad-proxy is still at 7.8, fix the cause and re-run the wizard. If it is already at 8.x, the wizard has no record of the package step and will refuse to continue until you recover it:"
  package_step_recovery_steps
}

# Prints the recovery hint for a failed version check. A resumed upgrade has changed the installation already.
version_check_failure_hint() {
  if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
    printf '%s' "Version check failed. The upgrade can be resumed: fix the issue and re-run the wizard."
  else
    printf '%s' "Version check failed. No changes were made to the X-Road installation. Fix the issue and re-run the wizard."
  fi
}

# Prints the recovery hint for failed preflight checks. A resumed upgrade has changed the installation already.
preflight_failure_hint() {
  if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
    printf '%s' "Preflight failed. Fix every problem listed above and re-run the wizard: it resumes at the first unfinished step."
  else
    printf '%s' "Preflight failed. No changes were made to the X-Road installation. Fix every problem listed above and re-run the wizard."
  fi
}

# Prints the recovery hint for a failed port write: the commands run from the wizard directory, in a
# non-root shell, with the ports the wizard chose.
dsp_ports_failure_hint() {
  printf '%s\n' "Storing the DID and DSP ports failed. X-Road services are stopped." \
    "Fix the cause (for example an unreachable database), then run in order:"
  printf '  cd %q\n' "$SCRIPT_DIR"
  printf '  sudo env XROAD_DID_PORT=%q XROAD_DSP_PORT=%q \\\n' \
    "${XROAD_DID_PORT:-$DSP_DEFAULT_DID_PORT}" "${XROAD_DSP_PORT:-$DSP_DEFAULT_DSP_PORT}"
  printf '    bash tasks/migration/write_dsp_ports.sh\n'
  printf '  sudo bash tasks/migration/start_xroad_services.sh\n'
  printf 'Or re-run the wizard: it resumes at this step.'
}

# Prints the recovery hint for a failed service start: the commands run from the wizard directory, in a
# non-root shell.
start_failure_hint() {
  printf '%s\n' "Some X-Road services are not active. The upgrade is installed and the other services were started." \
    "The obsolete V7 files were not removed." \
    "Run: systemctl status <service> to diagnose. Fix the cause, then run:"
  printf '  cd %q\n' "$SCRIPT_DIR"
  printf '  sudo bash tasks/migration/start_xroad_services.sh\n'
  printf 'Or re-run the wizard: it resumes at this step.'
}

# Loads the DID and DSP port questions. They need lib/dsp_ports.sh, which the preflight has checked.
load_dsp_port_prompt() {
  # shellcheck source=lib/dsp_port_prompt.sh
  source "$SCRIPT_DIR/lib/dsp_port_prompt.sh"
}

# Chooses the DID and DSP ports. Unattended runs use the defaults for a missing port, interactive runs ask.
# A secondary node asks for and stores no ports.
select_upgrade_dsp_ports() {
  local skip_reason
  if skip_reason=$(dsp_port_rows_skip_reason); then
    log_info "${skip_reason}, not asking for the DID and DSP ports"
  elif [[ "${XROAD_UPGRADE_UNATTENDED:-}" == "true" ]]; then
    select_dsp_ports --no-prompt
  else
    select_dsp_ports
  fi
  log_message ""
}

main() {
  parse_args "$@"

  # Load configuration file if provided (xroad-installer.sh pattern exactly).
  if [[ -n "$XROAD_UPGRADE_CONFIG_FILE" ]]; then
    if [[ -f "$XROAD_UPGRADE_CONFIG_FILE" ]]; then
      log_info "Loading configuration from: $XROAD_UPGRADE_CONFIG_FILE"
      set +u
      set -a
      source "$XROAD_UPGRADE_CONFIG_FILE"
      set +a
      set -u
    else
      log_die "Configuration file not found: $XROAD_UPGRADE_CONFIG_FILE"
    fi
  fi

  # Banner
  log_message "========================================"
  log_message "  X-Road Security Server Upgrade Wizard"
  log_message "========================================"
  log_message ""

  require_root

  if [[ "${XROAD_UPGRADE_UNATTENDED:-}" == "true" ]]; then
    log_info "Unattended mode enabled — bypassing interactive prompts across all steps"
    XROAD_UPGRADE_CONFIRMED=yes
    XROAD_MIGRATION_UNATTENDED=true
    export XROAD_UPGRADE_CONFIRMED
    export XROAD_MIGRATION_UNATTENDED
  fi

  export XROAD_UPGRADE_CONFIRMED
  export XROAD_MIGRATION_UNATTENDED
  export XROAD_MIGRATION_CLI_URL
  export XROAD_REPO_BASE_URL
  export XROAD_REPO_MAIN
  export XROAD_REPO_GPG_KEY_URL
  export XROAD_REPO_URL_OVERRIDE
  export OPENBAO_MIRROR
  export OPENBAO_MIRROR_USER
  export XROAD_SS_PACKAGE
  export XROAD_DELETE_OBSOLETE_FILES
  export XROAD_DID_PORT
  export XROAD_DSP_PORT
  export XROAD_SKIP_RAM_CHECK

  # Decide fresh run, resume or nothing to do before installing interactive prerequisites.
  classify_upgrade_state
  if [[ "$XROAD_UPGRADE_MODE" == "done" ]]; then
    log_info "X-Road $XROAD_VERSION is already upgraded; nothing to do."
    return 0
  fi
  if [[ "$XROAD_UPGRADE_MODE" == "resume" ]]; then
    log_info "The package step is finished: resuming the interrupted upgrade at the first unfinished step"
  fi
  export XROAD_UPGRADE_MODE
  log_message ""

  # Ensure whiptail is available for interactive upgrades.
  # Keep this outside run_step(), since its error handler may use whiptail.
  if [[ "${XROAD_UPGRADE_UNATTENDED:-}" != "true" ]]; then
    if bash "$SCRIPT_DIR/tasks/migration/ensure_whiptail.sh"; then
      log_info "whiptail prerequisite satisfied"
    else
      log_die "Failed to install the package providing whiptail (newt on RHEL, whiptail on Debian/Ubuntu). Install it manually and re-run the wizard."
    fi
    log_message ""
  fi

  # Step 1: Version gate — fail fast unless 7.8.x, or 8.x with an unfinished upgrade started by this wizard.
  run_step "check_version_gate.sh" \
    "Version gate passed" \
    version_check_failure_hint

  # Step 1a: Preflight — checks every prerequisite of the steps still to run and writes nothing. Lists all problems at once.
  run_step "preflight_checks.sh" \
    "Preflight checks passed" \
    preflight_failure_hint

  # The ACME keystore password question runs in this process; the answer reaches only the migration step.
  if upgrade_phase_pending migration; then
    prompt_acme_keystore_password
  fi

  # Step 1b: Choose the DID and DSP ports — asked before any change, stored in Step 12b before the services start.
  # An invalid port stops the wizard before any change is made.
  if upgrade_phase_pending dsp-ports; then
    load_dsp_port_prompt
    validate_dsp_port_config
    select_upgrade_dsp_ports
  fi

  # Step 2: Download migration-CLI JAR and check it — must run before stopping services.
  # Every run that still has to run the migration step downloads and checks the JAR again, so a JAR left in /var/tmp is never run unchecked.
  if upgrade_phase_pending migration; then
    if [[ "$XROAD_UPGRADE_MODE" == "fresh" ]]; then
      run_step "download_migration_cli.sh" \
        "Migration-CLI downloaded" \
        "Migration CLI download or check failed. No changes were made to the X-Road installation. Check XROAD_MIGRATION_CLI_URL and network connectivity."
    else
      run_step "download_migration_cli.sh" \
        "Migration-CLI downloaded" \
        "Migration CLI download or check failed. Check XROAD_MIGRATION_CLI_URL and network connectivity, then re-run the wizard to resume."
    fi
  fi

  # Step 3: Snapshot /etc/xroad to a timestamped tar.gz in /var/lib/xroad — must run before the first change to the system.
  run_fresh_step "backup_etc_xroad.sh" \
    "/etc/xroad backup created" \
    "Backup of /etc/xroad failed. No changes were made to the X-Road installation. Free up disk space or fix permissions on /etc/xroad and /var/lib/xroad and re-run the wizard."

  # Step 6: OpenBao repository setup — the first change to the system; required before stopping services.
  run_fresh_step "setup_openbao_repo.sh" \
    "OpenBao repository configured" \
    "OpenBao repository setup failed. The OpenBao repository configuration may be partly changed (see this step's log messages). X-Road 7.8 is still installed and its services were not stopped. Check network and OPENBAO_MIRROR settings, then re-run the wizard."

  # Step 6a: Record the 7.8 operational monitoring state — must run before the services stop and before the package step removes the add-on files.
  run_fresh_step "capture_op_monitor_state.sh" \
    "Operational monitoring state recorded" \
    "Recording the operational monitoring state failed. The OpenBao repository is configured; no services stopped yet. Fix the issue and re-run the wizard."

  # Step 6b: Record the installed country package — must run before the package step so it is upgraded with the base package.
  run_fresh_step "capture_country_package.sh" \
    "Country package recorded" \
    "Recording the country package failed. The OpenBao repository is configured; no services stopped yet. Fix the issue and re-run the wizard."

  # Step 6c: On RHEL 9 with xroad-database-remote, enable the PostgreSQL module stream that provides the 15+ client — must run before stopping services.
  run_fresh_step "enable_postgresql_stream.sh" \
    "PostgreSQL client availability ensured" \
    "Enabling the PostgreSQL module stream failed. The OpenBao repository is configured; no services stopped yet. Fix the issue and re-run the wizard."

  # Step 7: Stop X-Road services — dynamic discovery, polling wait.
  run_fresh_step "stop_xroad_services.sh" \
    "X-Road services stopped" \
    "Service stop failed. The OpenBao repository is configured and some services may still be running. Check: systemctl status xroad-proxy xroad-signer"

  # Step 8: Switch to V8 repository — backup V7 repo file, write V8 repo.
  run_fresh_step "switch_v8_repository.sh" \
    "V8 repository activated" \
    "Repository switch failed. The OpenBao repository is configured and the services are stopped. Restore V7 repo from: /etc/apt/sources.list.d/xroad.list.v7.bak.* (DEB) or /etc/yum.repos.d/ (RPM)"

  # Step 8a: Migrate db.properties to V8 format — add xroad.db.* prefix, backup original. Runs once the 7.8 services are stopped, before the first step that reads the new keys.
  run_fresh_step "migrate_db_properties.sh" \
    "db.properties migrated to V8 format" \
    "db.properties migration failed. X-Road services are stopped and the V8 repository is active. The original file is preserved at /etc/xroad/db.properties.bak (if a backup was written). Restore it and re-run the wizard."

  # Step 9: Fix duplicate serverconf.identifier rows before Liquibase migration. If the fix fails, correct the data manually and re-run the upgrade wizard.
  run_fresh_step "fix_serverconf_identifier_duplicates.sh" \
    "serverconf.identifier deduplication finished" \
    "serverconf.identifier deduplication failed. X-Road services are stopped, the V8 repository is active and db.properties is in the V8 format. Fix the problematic rows manually and re-run the upgrade wizard."

  # Step 10: Upgrade packages — apt-get install / yum update -y for xroad-securityserver, plus xroad-opmonitor and the country package when they were installed in 7.8.
  run_phase packages "upgrade_packages.sh" \
    "Security Server packages upgraded to 8.0" \
    package_failure_hint

  # Step 11: Migrate V7 on-disk TLS certificates/keys to the local secret store (KV xrd-secret/tls/*).
  run_phase tls "migrate_tls_to_secret_store.sh" \
    "TLS certificates migrated to secret store" \
    "TLS-to-secret-store migration failed. X-Road services are still stopped. Verify xroad-secret-store-local is installed and OpenBao is reachable, then re-run the wizard: it resumes at this step."

  # Step 12: Run migration-CLI subcommands — per-step confirmation + sentinel resumability.
  XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD="${ACME_KEYSTORE_PROMPTED_PASSWORD:-${XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD:-}}" \
    run_phase migration "run_migration_cli.sh" \
    "Migration-CLI steps completed" \
    "Migration failed. X-Road services are stopped. Fix the issue and re-run the wizard: it resumes at this step and skips the migration-CLI steps that finished."

  # Step 12a: Write xroad.proxy.addon.op-monitor.enabled from the recorded state; an existing row is kept.
  run_phase op-monitor-flag "write_op_monitor_flag.sh" \
    "Operational monitoring flag written" \
    "Writing the operational monitoring flag failed. X-Road services are stopped. Verify the configuration database is reachable and the state in /var/lib/xroad-upgrade/op-monitor.state is valid, then re-run the wizard: it resumes at this step."

  # Step 12b: Store the DID and DSP ports before the admin service starts and binds the DIDs; an existing row is kept.
  run_phase dsp-ports "write_dsp_ports.sh" \
    "DID and DSP ports stored" \
    dsp_ports_failure_hint

  # Step 13: Start X-Road services, is-active polling.
  run_phase services-start "start_xroad_services.sh" \
    "X-Road services started" \
    start_failure_hint

  # Step 14: Remove obsolete V7 config files (operator-confirmed; unattended deletes by default — set XROAD_DELETE_OBSOLETE_FILES=no to keep).
  run_phase cleanup "cleanup_obsolete_files.sh" \
    "Obsolete V7 config files cleanup completed" \
    "Obsolete files cleanup step failed. Upgrade succeeded; clean up the obsolete files by hand as manual step 14 of the upgrade guide describes, or re-run the wizard: it resumes at this step."

  mark_upgrade_done

  log_message "========================================"
  log_info "X-Road 8.0 upgrade completed successfully!"
  log_message "========================================"
  log_message ""
  log_message "Next steps:"
  log_message "  - Review the log file: $XROAD_INSTALLER_LOG_FILE"
  log_message "  - Verify services: systemctl list-units 'xroad-*'"
  log_message ""
  warn_pre_upgrade_backup_kept
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  main "$@"
fi
