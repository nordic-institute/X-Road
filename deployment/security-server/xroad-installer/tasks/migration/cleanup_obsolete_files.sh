#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../../lib/common.sh"
source "$SCRIPT_DIR/../../lib/acme_keystore.sh"

XROAD_UPGRADE_UNATTENDED="${XROAD_UPGRADE_UNATTENDED:-}"
XROAD_DELETE_OBSOLETE_FILES="${XROAD_DELETE_OBSOLETE_FILES:-}"

# Obsolete V7 paths (files, dirs, globs) that V8 no longer reads.
# Globs and literal paths are both resolved via `compgen -G` at deletion time;
# directories vs files are discriminated at deletion time with `[[ -d ]]`.
# The logback files are the 7.8 ones. V8 ships its own conf.d logback files
# (centralserver-*-service-logback.xml), which a glob would delete.
OBSOLETE_PATHS=(
  "/etc/xroad/conf.d/*.ini"
  "/etc/xroad/devices.ini"
  "/etc/xroad/configuration-anchor.xml"
  "/etc/xroad/conf.d/confclient-logback.xml"
  "/etc/xroad/conf.d/confclient-logback-service.xml"
  "/etc/xroad/conf.d/confproxy-logback.xml"
  "/etc/xroad/conf.d/op-monitor-logback.xml"
  "/etc/xroad/conf.d/proxy-logback.xml"
  "/etc/xroad/conf.d/proxy-ui-api-logback.xml"
  "/etc/xroad/conf.d/proxy-ui-api-logback-access.xml"
  "/etc/xroad/conf.d/signer-logback.xml"
  "/etc/xroad/conf.d/signer-console-logback.xml"
  "/etc/xroad/conf.d/addons/messagelog-archiver-logback.xml"
  "/etc/xroad/conf.d/addons/monitor-logback.xml"
  "/etc/xroad/conf.d/acme.yml"
  "/etc/xroad/conf.d/mail.yml"
  "/etc/xroad/db.properties.bak"
)

# Paths that match an OBSOLETE_PATHS glob but that V8 reads. node.ini sets the cluster node type (XROAD_NODE_TYPE).
KEPT_PATHS=(
  "/etc/xroad/conf.d/node.ini"
)

# Files that hold the token PIN in plaintext. They are obsolete only once the
# signer-token-pins migration has stored the PIN in OpenBao and the signer has logged in to its token with it.
PIN_PATHS=(
  "$AUTOLOGIN_PIN_FILE"
  "$AUTOLOGIN_CUSTOM_SCRIPT"
)

ADMIN_TLS_KEY_FILE="/etc/xroad/ssl/proxy-ui-api.key"
ADMIN_TLS_KEYSTORE_FILE="/etc/xroad/ssl/proxy-ui-api.p12"
ADMIN_TLS_CERT_FILE="/etc/xroad/ssl/proxy-ui-api.crt"
LOCAL_INI="/etc/xroad/conf.d/local.ini"
SIGNER_KEYCONF_DIR="/etc/xroad/signer"

# Upgrade state of the wizard, removed last and the phase markers at the very end. upgrade.done is not listed: it keeps the version gate reporting a finished upgrade.
STATE_PATHS=(
  "$UPGRADE_STATE_DIR/step-*.done"
  "$UPGRADE_STATE_DIR/step-*.declined"
  "$COUNTRY_PACKAGE_STATE_FILE"
  "$OP_MONITOR_STATE_FILE"
  "$MIGRATION_CLI_JAR"
  "${MIGRATION_CLI_JAR}.sha256"
  "$UPGRADE_STATE_DIR/phase-*.done"
)

# The cleanup polls 24 x 5 s for the autologin line after the services started.
TOKEN_PIN_AUTOLOGIN_POLLS=24
TOKEN_PIN_AUTOLOGIN_POLL_SECONDS=5

# yes once prove_token_pins_stored has seen the PIN stored in OpenBao and used by the signer.
TOKEN_PINS_PROVEN=no

# Succeeds when the current xroad-signer run logged in to a token with a PIN from OpenBao.
signer_autologin_succeeded() {
  local invocation journal
  invocation=$(systemctl show -p InvocationID --value xroad-signer 2>/dev/null) || return 1
  [[ -n "$invocation" ]] || return 1
  journal=$(journalctl -u xroad-signer "_SYSTEMD_INVOCATION_ID=$invocation" --no-pager 2>/dev/null) || return 1
  [[ "$journal" == *"Autologin successful for token"* ]]
}

# Succeeds when the migration CLI stored the PIN. The Sidecar migration never migrates PINs and has no systemd to ask.
token_pins_candidate() {
  [[ "${XROAD_MIGRATION_SKIP_TOKEN_PINS:-}" != "true" ]] && token_pins_stored
}

# Sets TOKEN_PINS_PROVEN=yes when the migration CLI stored the PIN and, unless no PIN file is left, the signer
# has logged in with it.
prove_token_pins_stored() {
  TOKEN_PINS_PROVEN=no
  token_pins_candidate || return 0

  local p attempt
  local -a present=()
  for p in "${PIN_PATHS[@]}"; do
    [[ -e "$p" ]] && present+=("$p")
  done
  if [[ ${#present[@]} -eq 0 ]]; then
    TOKEN_PINS_PROVEN=yes
    return 0
  fi

  log_info "Waiting up to $((TOKEN_PIN_AUTOLOGIN_POLLS * TOKEN_PIN_AUTOLOGIN_POLL_SECONDS)) s for xroad-signer to log in to its token with the PIN from OpenBao"
  for ((attempt = 0; attempt < TOKEN_PIN_AUTOLOGIN_POLLS; attempt++)); do
    if signer_autologin_succeeded; then
      TOKEN_PINS_PROVEN=yes
      return 0
    fi
    sleep "$TOKEN_PIN_AUTOLOGIN_POLL_SECONDS"
  done
  return 0
}

token_pins_migrated() {
  [[ "$TOKEN_PINS_PROVEN" == "yes" ]]
}

# Files the operator declined to migrate: the source of each declined sub-step is kept.
DECLINED_KEPT_PATHS=()

# Prints the source file of a migration CLI sub-step, or nothing for a step that has none.
declined_step_source() {
  case "$1" in
    configuration-anchor) v7_configured_path proxy configuration-anchor-file /etc/xroad/configuration-anchor.xml ;;
    signer-devices) v7_configured_path signer device-configuration-file /etc/xroad/devices.ini ;;
    ini-to-db-*) printf '/etc/xroad/conf.d/%s.ini\n' "${1#ini-to-db-}" ;;
    file-to-db-acme) printf '%s\n' "$ACME_CONFIG_FILE" ;;
    file-to-db-mail) printf '%s\n' "/etc/xroad/conf.d/mail.yml" ;;
  esac
  return 0
}

# Fills DECLINED_KEPT_PATHS from the declined markers of the sub-steps that migrate a file.
collect_declined_paths() {
  local marker id source
  DECLINED_KEPT_PATHS=()
  while IFS= read -r marker; do
    [[ -n "$marker" ]] || continue
    id="${marker##*/step-}"
    id="${id%.declined}"
    source=$(declined_step_source "$id")
    [[ -n "$source" ]] && DECLINED_KEPT_PATHS+=("$source")
  done < <(compgen -G "$UPGRADE_STATE_DIR/step-*.declined" || true)
  return 0
}

# The proxy-ui-api TLS key lives in OpenBao once the tls phase has stored it. The phase stores an identity only
# when both its certificate and its key file exist, so the same two files must still be there.
admin_tls_key_migrated() {
  is_phase_done tls && [[ -f "$ADMIN_TLS_CERT_FILE" && -f "$ADMIN_TLS_KEY_FILE" ]]
}

# Prints the message log keystore path set in local.ini, or nothing.
messagelog_keystore_path() {
  crudini --get "$LOCAL_INI" message-log messagelog-keystore 2>/dev/null || true
}

# Prints one line per key file or directory whose content moved to OpenBao or the configuration database:
# "<path><TAB><step><TAB><yes|no>".
# The last field says whether the step that moves the key has finished.
key_file_entries() {
  local migrated keystore
  migrated=no
  admin_tls_key_migrated && migrated=yes
  printf '%s\t%s\t%s\n' "$ADMIN_TLS_KEY_FILE" "tls" "$migrated"
  printf '%s\t%s\t%s\n' "$ADMIN_TLS_KEYSTORE_FILE" "tls" "$migrated"

  migrated=no
  is_step_done keyconf && migrated=yes
  printf '%s\t%s\t%s\n' "$SIGNER_KEYCONF_DIR" "keyconf" "$migrated"

  migrated=no
  is_step_done acme-account-keys && migrated=yes
  printf '%s\t%s\t%s\n' "$ACME_KEYSTORE_FILE" "acme-account-keys" "$migrated"

  keystore=$(messagelog_keystore_path)
  if [[ -n "$keystore" ]]; then
    migrated=no
    is_step_done messagelog-db-encryption-keys && migrated=yes
    printf '%s\t%s\t%s\n' "$keystore" "messagelog-db-encryption-keys" "$migrated"
  fi
}

# Prints the key files whose migration step finished.
migrated_key_paths() {
  local path step migrated
  while IFS=$'\t' read -r path step migrated; do
    [[ "$migrated" == "yes" ]] && printf '%s\n' "$path"
  done < <(key_file_entries)
  return 0
}

# Print the paths to clean up: key files whose migration finished, the PIN files, then OBSOLETE_PATHS.
# Key files come first because local.ini, which names the message log keystore, is among OBSOLETE_PATHS.
obsolete_patterns() {
  migrated_key_paths
  if token_pins_migrated; then
    printf '%s\n' "${PIN_PATHS[@]}"
  fi
  printf '%s\n' "${OBSOLETE_PATHS[@]}"
}

is_kept_path() {
  local kept
  for kept in "${KEPT_PATHS[@]}" ${DECLINED_KEPT_PATHS[@]+"${DECLINED_KEPT_PATHS[@]}"}; do
    [[ "$1" == "$kept" ]] && return 0
  done
  return 1
}

warn_if_pin_files_kept() {
  token_pins_migrated && return 0
  [[ "${XROAD_MIGRATION_SKIP_TOKEN_PINS:-}" != "true" ]] || return 0
  local kept=() p
  for p in "${PIN_PATHS[@]}"; do
    [[ -e "$p" ]] && kept+=("$p")
  done
  if [[ ${#kept[@]} -eq 0 ]]; then
    return 0
  fi
  if token_pins_stored; then
    log_warn "The signer has not logged in to its token with the PIN from OpenBao (no 'Autologin successful for token' line from the current xroad-signer run). Keeping the files that hold the PIN: ${kept[*]}"
  elif is_step_done signer-token-pins; then
    log_warn "The migration CLI stored no token PIN in OpenBao (status: $(tr -d '[:space:]' <"$TOKEN_PINS_SENTINEL" 2>/dev/null)). Keeping the files that hold the PIN: ${kept[*]}"
  else
    log_warn "The token PIN was not migrated to OpenBao (step signer-token-pins has not completed). Keeping the files that hold it: ${kept[*]}"
  fi
  return 0
}

warn_if_declined_files_kept() {
  local source
  for source in ${DECLINED_KEPT_PATHS[@]+"${DECLINED_KEPT_PATHS[@]}"}; do
    [[ -e "$source" ]] && log_warn "Keeping $source: you declined to migrate it, so its content is not in the configuration database."
  done
  return 0
}

warn_if_key_files_kept() {
  local path step migrated
  while IFS=$'\t' read -r path step migrated; do
    if [[ "$migrated" == "no" && -e "$path" ]]; then
      log_warn "Keeping $path: step $step has not completed, so its content may not be migrated."
    fi
  done < <(key_file_entries)
  return 0
}

# Prints the xroad-* packages that were removed but keep their configuration (dpkg state "rc").
# dpkg-query exits 1 when nothing matches.
list_removed_packages_debian() {
  { dpkg-query -W -f='${db:Status-Abbrev} ${Package}\n' 'xroad-*' 2>/dev/null || true; } | awk '$1=="rc"{print $2}'
}

# The RPM family has no removed-but-configured state.
list_removed_packages_rhel() {
  return 0
}

list_removed_packages() {
  execute_by_os list_removed_packages_debian list_removed_packages_rhel
}

purge_removed_packages_debian() {
  local packages=()
  mapfile -t packages < <(list_removed_packages_debian)
  if [[ ${#packages[@]} -eq 0 ]]; then
    return 0
  fi
  log_info "Purging removed X-Road packages: ${packages[*]}"
  dpkg --purge "${packages[@]}" || log_die "Purging the removed X-Road packages failed: ${packages[*]}"
}

purge_removed_packages_rhel() {
  return 0
}

purge_removed_packages() {
  execute_by_os purge_removed_packages_debian purge_removed_packages_rhel
}

# Resolve the patterns on stdin into concrete existing paths, without KEPT_PATHS (no-match returns empty).
resolve_paths() {
  local pattern match
  while IFS= read -r pattern; do
    while IFS= read -r match; do
      [[ -n "$match" ]] || continue
      is_kept_path "$match" || printf '%s\n' "$match"
    done < <(compgen -G "$pattern" || true)
  done
  return 0
}

delete_paths() {
  local p
  for p in "$@"; do
    if [[ "$p" == "$SIGNER_KEYCONF_DIR" && -d "$p" ]]; then
      find "$p" -mindepth 1 -delete || log_die "Emptying $p failed"
      log_info "Deleted the contents of the obsolete directory: $p"
    elif [[ -d "$p" ]]; then
      rm -rf "$p" || log_die "Deleting $p failed"
      log_info "Deleted obsolete directory: $p"
    else
      rm -f "$p" || log_die "Deleting $p failed"
      log_info "Deleted obsolete file: $p"
    fi
  done
}

# Written after everything except the phase markers is deleted, and before they go: a crash in between must not leave a server without a record of its upgrade.
ensure_upgrade_done_marker() {
  local phase_markers=()
  mapfile -t phase_markers < <(compgen -G "$UPGRADE_STATE_DIR/phase-*.done" || true)
  if [[ ${#phase_markers[@]} -gt 0 && ! -f "$UPGRADE_DONE_MARKER" ]]; then
    mark_upgrade_done
  fi
}

delete_obsolete() {
  prove_token_pins_stored
  warn_if_pin_files_kept
  local resolved=() state=() packages=()
  mapfile -t resolved < <(obsolete_patterns | resolve_paths)
  mapfile -t state < <(printf '%s\n' "${STATE_PATHS[@]}" | resolve_paths)
  mapfile -t packages < <(list_removed_packages)

  if [[ ${#resolved[@]} -eq 0 && ${#state[@]} -eq 0 && ${#packages[@]} -eq 0 ]]; then
    log_info "No obsolete V7 files found — nothing to clean up"
    return 0
  fi

  local p state_files=() phase_markers=()
  for p in "${state[@]}"; do
    if [[ "$p" == "$UPGRADE_STATE_DIR"/phase-*.done ]]; then
      phase_markers+=("$p")
    else
      state_files+=("$p")
    fi
  done

  delete_paths "${resolved[@]}"
  purge_removed_packages
  delete_paths "${state_files[@]}"
  ensure_upgrade_done_marker
  delete_paths "${phase_markers[@]}"
}

# Prints the prompt lines of one group: a heading and the entries, nothing when there are none.
# Args: $1 — heading. The entries come on stdin, one per line.
format_group_for_prompt() {
  local heading="$1" p first=yes
  while IFS= read -r p; do
    [[ -n "$p" ]] || continue
    if [[ "$first" == "yes" ]]; then
      printf '%s\n' "$heading"
      first=no
    fi
    if [[ "$p" == "$SIGNER_KEYCONF_DIR" && -d "$p" ]]; then
      printf '  %s  (directory contents)\n' "$p"
    elif [[ -d "$p" ]]; then
      printf '  %s  (directory)\n' "$p"
    else
      printf '  %s\n' "$p"
    fi
  done
  return 0
}

format_paths_for_prompt() {
  {
    printf '%s\n' "${OBSOLETE_PATHS[@]}"
    if token_pins_candidate; then
      printf '%s\n' "${PIN_PATHS[@]}"
    fi
  } | format_group_for_prompt "V7 configuration files:"
  migrated_key_paths | format_group_for_prompt "Key files, now stored in OpenBao or the configuration database:"
  printf '%s\n' "${STATE_PATHS[@]}" | format_group_for_prompt "Upgrade wizard state (the record that the upgrade finished stays):"
  list_removed_packages | format_group_for_prompt "Removed packages, purged with their configuration files:"
  printf '%s\n' "Kept, because V8 reads it: ${KEPT_PATHS[*]}"
  if [[ ${#DECLINED_KEPT_PATHS[@]} -gt 0 ]]; then
    printf '%s\n' "Kept, because you declined to migrate it: ${DECLINED_KEPT_PATHS[*]}"
  fi
  return 0
}

# Warns that the PIN files and key files still on the host hold secrets, after the operator chose to keep them.
warn_secret_files_kept() {
  local kept=() p step migrated
  for p in "${PIN_PATHS[@]}"; do
    [[ -e "$p" ]] && kept+=("$p")
  done
  while IFS=$'\t' read -r p step migrated; do
    [[ -e "$p" ]] && kept+=("$p")
  done < <(key_file_entries)
  if [[ ${#kept[@]} -gt 0 ]]; then
    log_warn "Obsolete V7 files were kept. These hold the token PIN or private keys: ${kept[*]}. Move them off this host or delete them once you have verified the upgrade."
  fi
  return 0
}

cleanup_obsolete() {
  collect_declined_paths
  warn_if_key_files_kept
  warn_if_declined_files_kept

  # Explicit env-var override (works in interactive and unattended).
  local choice="${XROAD_DELETE_OBSOLETE_FILES,,}"
  case "$choice" in
    yes|true|1|y)
      delete_obsolete
      return 0
      ;;
    no|false|0|n)
      log_info "Keeping obsolete V7 files (XROAD_DELETE_OBSOLETE_FILES=$XROAD_DELETE_OBSOLETE_FILES)"
      warn_secret_files_kept
      return 0
      ;;
    "")
      ;;
    *)
      log_warn "Unrecognised XROAD_DELETE_OBSOLETE_FILES=$XROAD_DELETE_OBSOLETE_FILES (use yes or no); keeping obsolete V7 files"
      warn_secret_files_kept
      return 0
      ;;
  esac

  # Unattended without explicit choice: delete (no operator to confirm).
  # Set XROAD_DELETE_OBSOLETE_FILES=no in your config to opt out.
  if [[ "$XROAD_UPGRADE_UNATTENDED" == "true" ]]; then
    log_info "Unattended mode — deleting obsolete V7 files"
    delete_obsolete
    return 0
  fi

  # Interactive: prompt the operator with the exact list.
  local prompt
  prompt="$(cat <<EOF
Upgrade to X-Road 8.0 completed.

The following V7 files are no longer used by V8 and can be deleted:

$(format_paths_for_prompt)

Delete these obsolete files now?
EOF
)"

  if whiptail --title "Delete obsolete V7 files?" --scrolltext --yesno "$prompt" 28 78; then
    delete_obsolete
  else
    log_info "Keeping obsolete V7 files — remove them manually once you have verified the upgrade"
    warn_secret_files_kept
  fi
}

main() {
  log_message "==============================="
  log_message "Step: Cleanup obsolete V7 files"
  log_message "==============================="
  log_message ""

  require_root
  cleanup_obsolete

  log_message ""
  log_info "Obsolete files cleanup completed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
