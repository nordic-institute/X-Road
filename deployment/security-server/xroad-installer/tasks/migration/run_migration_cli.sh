#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

source "$SCRIPT_DIR/../../lib/common.sh"
source "$SCRIPT_DIR/../../lib/acme_keystore.sh"

# Source secret-store-local.conf to export XROAD_SECRET_STORE_{HOST,PORT,SCHEME,TOKEN}.
# Guarded with [ -f ... ] so the wrapper continues on hosts without xroad-secret-store-local.
# Java side (MigrationVaultClient.createAndPreflight) per-subcommand validates these vars.
[ -f /etc/xroad/services/secret-store-local.conf ] && source /etc/xroad/services/secret-store-local.conf

XROAD_MIGRATION_UNATTENDED="${XROAD_MIGRATION_UNATTENDED:-}"

# The migration-CLI steps a secondary node always runs: validate reads only, signer-token-pins writes the PIN of
# the node's own tokens.
SECONDARY_NODE_STEPS=(validate signer-token-pins)

# The steps that write only to OpenBao. A secondary runs them while its OpenBao is local, because the keys they
# store are the node's own or the same as on the primary. With a shared OpenBao the primary stores them.
SECONDARY_LOCAL_OPENBAO_STEPS=(pgp-keys messagelog-db-encryption-keys)

# Every other step writes shared rows or shared secrets, so a secondary skips it.
# Args: $1 - migration CLI step name
secondary_runs_step() {
  [[ " ${SECONDARY_NODE_STEPS[*]} " == *" $1 "* ]] && return 0
  [[ " ${SECONDARY_LOCAL_OPENBAO_STEPS[*]} " == *" $1 "* ]] && ! secret_store_is_remote
}

# Prompt the operator for the soft token PIN before the keyconf migration step.
# The migration-CLI keyconf step reads the PIN from XROAD_MIGRATION_SOFTTOKEN_PIN
prompt_for_softtoken_pin() {
  local signer_dir="$1"
  local softtoken_p12="$signer_dir/softtoken/.softtoken.p12"

  if [[ ! -f "$softtoken_p12" ]]; then
    log_info "Soft token keystore not found at $softtoken_p12 — keyconf migration will not need a PIN"
    return 0
  fi

  if [[ -n "${XROAD_MIGRATION_SOFTTOKEN_PIN:-}" ]]; then
    log_info "XROAD_MIGRATION_SOFTTOKEN_PIN already set — reusing provided PIN for keyconf migration"
    return 0
  fi

  if [[ "${XROAD_MIGRATION_UNATTENDED:-}" == "true" ]]; then
    log_die "Unattended mode: export XROAD_MIGRATION_SOFTTOKEN_PIN before running the migration (required by the keyconf step)."
  fi

  local pin
  pin=$(whiptail --title "Migration Step: keyconf" --passwordbox \
    "Enter the soft token PIN.\n\nThe PIN is needed once to hash and store the existing soft token credential during the keyconf migration." \
    12 60 3>&1 1>&2 2>&3) || {
    log_warn "Soft token PIN entry cancelled by operator. Re-run the wizard to resume the upgrade."
    exit "$EXIT_CANCELLED"
  }

  if [[ -z "$pin" ]]; then
    log_die "Empty soft token PIN provided. Aborting keyconf migration."
  fi

  export XROAD_MIGRATION_SOFTTOKEN_PIN="$pin"
}

# Show a whiptail confirmation dialog before each migration step.
confirm_step() {
  local step="$1"
  local description="$2"

  if [[ "${XROAD_MIGRATION_UNATTENDED:-}" == "true" ]]; then
    log_info "Unattended mode: skipping confirmation for step '$step'"
    return 0
  fi

  if whiptail --title "Migration Step: $step" \
    --yesno "$description\n\nProceed?" 16 78; then
    log_info "Operator confirmed step: $step"
    return 0
  else
    log_info "Operator declined step '$step' — skipping and continuing"
    return 1
  fi
}

# Write every migration-CLI output line that starts with "WARNING:" to the upgrade log.
# log_warn adds its own "WARNING:" marker, so the prefix is stripped first. A bare grep
# fails the script under set -e when no line matches, hence the "|| true".
forward_migration_warnings() {
  local output_file="$1"
  local warnings line
  warnings=$(grep '^WARNING:' "$output_file" || true)
  if [[ -z "$warnings" ]]; then
    return 0
  fi
  while IFS= read -r line; do
    line="${line#WARNING:}"
    log_warn "${line# }"
  done <<< "$warnings"
}

# Run a single migration-CLI step with sentinel-based idempotency and
# per-step operator confirmation.
#
# Usage: run_migration_step <step> [--id <sentinel-id>] [--description <text>] [--no-confirm] [arg1] [arg2] ...
#   --id <sentinel-id>      Override the sentinel filename so the same CLI command
#                           can be invoked multiple times with distinct sentinels
#                           (e.g. file-to-db --id file-to-db-acme).
#   --description <text>    Operator-facing body shown in the whiptail confirmation
#                           dialog. Use this to explain what the step migrates and
#                           from/to where — important when the same CLI subcommand
#                           is invoked multiple times for different inputs.
#   --no-confirm            Skip the generic confirm_step prompt — used when the
#                           caller has already collected explicit operator intent
#                           via its own dialog (e.g. opt-in steps).
run_migration_step() {
  local step="$1"
  shift
  local sentinel="$step"
  local skip_confirm=false
  local description=""
  while true; do
    if [[ "${1:-}" == "--id" ]]; then
      shift
      sentinel="$1"
      shift
    elif [[ "${1:-}" == "--description" ]]; then
      shift
      description="$1"
      shift
    elif [[ "${1:-}" == "--no-confirm" ]]; then
      shift
      skip_confirm=true
    else
      break
    fi
  done
  local -a args=("$@")

  if ! secondary_runs_step "$step" && skip_on_secondary "step '$sentinel'"; then
    return 0
  fi

  if is_step_done "$sentinel"; then
    log_info "Step '$sentinel' already completed (sentinel found) — skipping"
    return 0
  fi

  if [[ "$skip_confirm" != "true" ]]; then
    if ! confirm_step "$sentinel" "${description:-Run migration CLI step: $step}"; then
      mark_step_declined "$sentinel"
      return 0
    fi
  fi

  log_message "Running: java -jar $MIGRATION_CLI_JAR $step ${args[*]}"
  local tmpout
  tmpout=$(mktemp)
  if ! java -jar "$MIGRATION_CLI_JAR" "$step" "${args[@]}" 2>&1 | tee "$tmpout"; then
    forward_migration_warnings "$tmpout"
    rm -f "$tmpout"
    log_die "Migration CLI step '$sentinel' failed (non-zero exit). Sentinel not written."
  fi
  forward_migration_warnings "$tmpout"
  # Migration-CLI sometimes returns 0 even after an internal exception. Scan
  # output for stack traces / error markers and fail if we see any.
  if grep -qE '^(Error |Caused by:|Exception in |[[:alpha:].]+Exception:)' "$tmpout"; then
    local firstline
    firstline=$(grep -m1 -E '^(Error |Caused by:|Exception in |[[:alpha:].]+Exception:)' "$tmpout")
    rm -f "$tmpout"
    log_die "Migration CLI step '$sentinel' reported an error: $firstline"
  fi
  local pin_status=""
  if [[ "$sentinel" == "signer-token-pins" ]]; then
    pin_status=$(sed -n 's/^Token PIN migration status: *//p' "$tmpout" | tail -n 1 | tr -d '[:space:]')
    pin_status="${pin_status:-UNKNOWN}"
  fi
  rm -f "$tmpout"

  mark_step_done "$sentinel"
  if [[ -n "$pin_status" ]]; then
    printf '%s\n' "$pin_status" >"$TOKEN_PINS_SENTINEL"
    token_pins_stored || log_warn "The migration CLI reported the token PIN status $pin_status: no PIN was stored in OpenBao, so the files that hold the PIN are kept."
  fi
}

main() {
  log_message "================================="
  log_message "Step: Run Migration CLI"
  log_message "================================="
  log_message ""

  require_root

  load_node_guard

  if [[ ! -f "$MIGRATION_CLI_JAR" ]]; then
    log_die "Migration CLI JAR not found at $MIGRATION_CLI_JAR. Run download_migration_cli.sh first."
  fi

  ensure_sentinel_dir

  # Suppress the migration-cli's stdin [y/N] confirmation for properties-to-db /
  # ini-to-db / file-to-db / etc. The wrapper already collects per-step operator
  # intent via confirm_step (whiptail), so the Java-layer prompt would ask the
  # same question twice — and stdin is piped through `tee` below, which breaks
  # interactive reads anyway.
  export XROAD_MIGRATION_AUTO_CONFIRM=true

  run_migration_step "validate" \
    --description "Validate prerequisites and connectivity to the configuration database before running any migration steps. This is a read-only check; no data is written."

  # configuration-anchor migrates the configuration anchor XML contents into
  # the configuration database. The anchor path is configured in local.ini
  # (proxy.configuration-anchor-file); fall back to the canonical default.
  # crudini is a guaranteed prerequisite (installed by setup_prerequisites.sh).
  local conf_anchor_file
  conf_anchor_file=$(v7_configured_path proxy configuration-anchor-file /etc/xroad/configuration-anchor.xml)
  if [[ -f "$conf_anchor_file" ]]; then
    run_migration_step "configuration-anchor" \
      --description "Import the X-Road configuration anchor XML\n  from: $conf_anchor_file\n  into: configuration database" \
      "$conf_anchor_file" "/etc/xroad/db.properties"
  else
    log_info "Configuration anchor file not found at $conf_anchor_file — skipping configuration-anchor migration"
  fi

  # signer-devices migrates HSM/signer module declarations from devices.ini into
  # the configuration database under the "signer" scope. The devices.ini path is
  # configured in local.ini (signer.device-configuration-file); fall back to the
  # canonical default.
  local devices_ini_file
  devices_ini_file=$(v7_configured_path signer device-configuration-file /etc/xroad/devices.ini)
  if [[ -f "$devices_ini_file" ]]; then
    run_migration_step "signer-devices" \
      --description "Migrate HSM/signer module declarations\n  from: $devices_ini_file\n  into: configuration database (signer scope)" \
      "$devices_ini_file" "/etc/xroad/db.properties"
  else
    log_info "Signer devices file not found at $devices_ini_file — skipping signer-devices migration"
  fi

  # ini-to-db: migrate INI configuration files into the configuration database.
  # Order mirrors src/tool/migration-cli/migrate-xroad-7-config.sh CONFIG_FILES:
  # alphabetical override-*.ini first, then local.ini. nullglob is toggled
  # locally so the override-*.ini glob expands to zero entries (instead of the
  # literal pattern) when no overrides are present. The ${arr[@]+"${arr[@]}"}
  # form is the set -u-safe expansion for a possibly-empty array.
  local ini_basename
  shopt -s nullglob
  local -a override_ini_files=(/etc/xroad/conf.d/override-*.ini)
  shopt -u nullglob
  for ini_file in ${override_ini_files[@]+"${override_ini_files[@]}"} /etc/xroad/conf.d/local.ini; do
    if [[ ! -f "$ini_file" ]]; then
      log_info "INI file not found at $ini_file — skipping ini-to-db migration"
      continue
    fi
    ini_basename=$(basename "$ini_file" .ini)
    if [[ "$ini_basename" == override-securityserver-* ]]; then
      log_warn "Skipping country package settings file $ini_file: country values come from the country profile. Edits made in this file are not migrated; re-enter them as system parameters"
      continue
    fi
    run_migration_step "ini-to-db" --id "ini-to-db-${ini_basename}" \
      --description "Migrate INI configuration\n  from: $ini_file\n  into: configuration database\n\nThis step runs once per INI file (override-*.ini and local.ini)." \
      "$ini_file" "/etc/xroad/db.properties"
  done

  # properties-to-db (ssl): migrate the SSL properties file into the
  # configuration database. Path is configured in local.ini
  # (proxy-ui-api.ssl-properties); fall back to the canonical default.
  # Distinct sentinel id so future properties-to-db steps don't collide.
  local ssl_properties_file
  ssl_properties_file=$(crudini --get /etc/xroad/conf.d/local.ini proxy-ui-api ssl-properties 2>/dev/null \
    || echo "/etc/xroad/ssl.properties")
  if [[ -f "$ssl_properties_file" ]]; then
    run_migration_step "properties-to-db" --id "properties-to-db-ssl" \
      --description "Migrate SSL properties\n  from: $ssl_properties_file\n  into: configuration database" \
      "$ssl_properties_file" "/etc/xroad/db.properties"
  else
    log_info "SSL properties file not found at $ssl_properties_file — skipping properties-to-db (ssl) migration"
  fi

  # keyconf is special: the soft token PIN must be collected from the operator
  # before invoking migration-cli. We confirm the step FIRST so an operator who
  # cancels at the confirmation dialog is never asked for the PIN. Then, since
  # confirmation has already been collected explicitly, run_migration_step is
  # invoked with --no-confirm to avoid a duplicate dialog.
  if skip_on_secondary "the keyconf migration and its soft token PIN question"; then
    :
  elif ! is_step_done "keyconf"; then
    if confirm_step "keyconf" "Migrate the signer keyconf (keys, certificates, soft token credentials)\n  from: /etc/xroad/signer\n  into: configuration database\n\nYou will be prompted for the soft token PIN next."; then
      prompt_for_softtoken_pin "/etc/xroad/signer"
      run_migration_step "keyconf" --no-confirm "/etc/xroad/signer" "/etc/xroad/db.properties"
      unset XROAD_MIGRATION_SOFTTOKEN_PIN
    fi
  fi

  # signer-token-pins migrates token PINs to OpenBao. The package upgrade
  # removes the packaged default fetch-pin script before this runs, so the PIN
  # file counts as a source too. The migration-cli probes the same three paths
  # and sets xroad.signer.autologin.enabled itself. The Sidecar migration sets
  # XROAD_MIGRATION_SKIP_TOKEN_PINS: it has no fetch-pin script and deletes the
  # PIN file itself.
  if [[ "${XROAD_MIGRATION_SKIP_TOKEN_PINS:-}" == "true" ]]; then
    log_info "Skipping signer-token-pins migration: the Sidecar migration does not migrate token PINs"
  elif [[ -f "$AUTOLOGIN_CUSTOM_SCRIPT" || -f "$AUTOLOGIN_DEFAULT_SCRIPT" || -f "$AUTOLOGIN_PIN_FILE" ]]; then
    run_migration_step "signer-token-pins" \
      --description "Migrate signer token PINs\n  from: fetch-pin scripts or the PIN file $AUTOLOGIN_PIN_FILE\n  into: OpenBao secret store"
  else
    log_info "No token PIN source found (checked $AUTOLOGIN_CUSTOM_SCRIPT, $AUTOLOGIN_DEFAULT_SCRIPT and $AUTOLOGIN_PIN_FILE) — skipping signer-token-pins migration"
  fi

  # file-to-db (acme): copies acme.yml into the database under xroad.acme,
  # with account-keystore-password stripped — X-Road 8 never reads that
  # field back out, so keeping it would just persist a dead secret. Distinct
  # sentinel id so it doesn't collide with the mail file-to-db sentinel below.
  local acme_yml="$ACME_CONFIG_FILE"
  if [[ -f "$acme_yml" ]]; then
    local acme_yml_for_db="$acme_yml"
    local acme_yml_scrubbed=""
    local acme_description="Migrate ACME configuration (full file contents)\n  from: $acme_yml\n  into: configuration database\n  key:  xroad.acme"
    if grep -qE '^account-keystore-password:' "$acme_yml" 2>/dev/null; then
      acme_yml_scrubbed=$(mktemp)
      grep -vE '^account-keystore-password:' "$acme_yml" > "$acme_yml_scrubbed" || true
      acme_yml_for_db="$acme_yml_scrubbed"
      acme_description="Migrate ACME configuration (full file contents, account-keystore-password stripped)\n  from: $acme_yml\n  into: configuration database\n  key:  xroad.acme"
    fi
    run_migration_step "file-to-db" --id "file-to-db-acme" \
      --description "$acme_description" \
      "$acme_yml_for_db" "/etc/xroad/db.properties" "xroad.acme"
    [[ -n "$acme_yml_scrubbed" ]] && rm -f "$acme_yml_scrubbed"
  else
    log_info "ACME configuration file not found at $acme_yml — skipping file-to-db (acme) migration"
  fi

  # acme-account-keys: migrates every alias in the X-Road 7 ACME account
  # keystore (X-Road 7 default path) into OpenBao, carrying each alias's
  # certificate expiry forward as its rotation-due timestamp. The password
  # comes from XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD, then acme.yml, then
  # ACCOUNT_KEYSTORE_PASSWORD (see lib/acme_keystore.sh). With no password
  # the step is skipped and X-Road 8 registers new ACME accounts with the EAB
  # credentials from xroad.acme. PKCS12 lowercases aliases at write time, so
  # the CLI recovers the original case by matching client identifiers
  # configured in the serverconf database — hence the trailing db.properties
  # argument.
  local acme_p12="$ACME_KEYSTORE_FILE"
  if skip_on_secondary "the acme-account-keys migration"; then
    :
  elif [[ -f "$acme_p12" ]]; then
    local acme_password
    acme_password=$(acme_keystore_password)
    if [[ -z "$acme_password" ]]; then
      log_warn "No ACME account keystore password known — skipping acme-account-keys migration. X-Road 8 will register new ACME accounts with the EAB credentials from xroad.acme."
    else
      # Pass the password via env var, not a CLI argument, so it doesn't land
      # in the log line or `ps` output. Unset immediately after the step.
      export XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD="$acme_password"
      run_migration_step "acme-account-keys" \
        --description "Migrate ACME account key pairs (all aliases)\n  from: $acme_p12\n  into: OpenBao secret store" \
        "$acme_p12" "/etc/xroad/db.properties"
      unset XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD
    fi
  else
    log_info "ACME account keystore not found at $acme_p12 — skipping acme-account-keys migration"
  fi

  # file-to-db (mail): stores the entire contents of mail.yml under property
  # key xroad.mail-notification.
  local mail_yml="/etc/xroad/conf.d/mail.yml"
  if [[ -f "$mail_yml" ]]; then
    run_migration_step "file-to-db" --id "file-to-db-mail" \
      --description "Migrate mail notification configuration (full file contents)\n  from: $mail_yml\n  into: configuration database\n  key:  xroad.mail-notification" \
      "$mail_yml" "/etc/xroad/db.properties" "xroad.mail-notification"
  else
    log_info "Mail notification configuration file not found at $mail_yml — skipping file-to-db (mail) migration"
  fi

  # pgp-keys: migrate PGP keys used for message log archive encryption from the
  # GPG home directory (configured in local.ini under
  # message-log.archive-gpg-home-directory, default /etc/xroad/gpghome) into the
  # OpenBao secret store.
  local local_ini="/etc/xroad/conf.d/local.ini"
  if [[ -f "$local_ini" ]]; then
    run_migration_step "pgp-keys" \
      --description "Migrate message log archive PGP keys\n  from: GPG home directory (per message-log.archive-gpg-home-directory in $local_ini)\n  into: OpenBao secret store" \
      "$local_ini"
  else
    log_info "local.ini not found at $local_ini — skipping pgp-keys migration"
  fi

  # messagelog-key-mappings: migrate the message log archive encryption key
  # mapping INI file into the configuration database. The mapping file path is
  # configured in local.ini under message-log.archive-encryption-keys-config;
  # there is no canonical default — when the setting is absent (or the file it
  # points to is missing) this step is skipped.
  local mapping_ini_file
  mapping_ini_file=$(crudini --get /etc/xroad/conf.d/local.ini message-log archive-encryption-keys-config 2>/dev/null || echo "")
  if [[ -z "$mapping_ini_file" ]]; then
    log_info "message-log.archive-encryption-keys-config not set in local.ini — skipping messagelog-key-mappings migration"
  elif [[ ! -f "$mapping_ini_file" ]]; then
    log_info "Message log key mapping file configured but not present at $mapping_ini_file — skipping messagelog-key-mappings migration"
  else
    run_migration_step "messagelog-key-mappings" \
      --description "Migrate message log archive encryption key mappings\n  from: $mapping_ini_file\n  into: configuration database" \
      "$mapping_ini_file" "/etc/xroad/db.properties"
  fi

  # messagelog-db-encryption-keys: migrate the X-Road 7 message log database
  # encryption key from a PKCS#12 keystore into the OpenBao secret store. The
  # keystore path, password, and key-id are read from /etc/xroad/conf.d/local.ini
  # under [message-log] (messagelog-keystore / messagelog-keystore-password /
  # messagelog-key-id). The step is skipped when the keystore setting is absent,
  # the keystore file is missing, or the key-id is not configured.
  local keystore_path keystore_password key_id
  keystore_path=$(crudini --get /etc/xroad/conf.d/local.ini message-log messagelog-keystore 2>/dev/null || echo "")
  if [[ -z "$keystore_path" ]]; then
    log_info "message-log.messagelog-keystore not set in local.ini — skipping messagelog-db-encryption-keys migration"
  elif [[ ! -f "$keystore_path" ]]; then
    log_info "Message log keystore configured but not present at $keystore_path — skipping messagelog-db-encryption-keys migration"
  else
    keystore_password=$(crudini --get /etc/xroad/conf.d/local.ini message-log messagelog-keystore-password 2>/dev/null || echo "")
    key_id=$(crudini --get /etc/xroad/conf.d/local.ini message-log messagelog-key-id 2>/dev/null || echo "")
    if [[ -z "$key_id" ]]; then
      log_info "message-log.messagelog-key-id not set in local.ini — skipping messagelog-db-encryption-keys migration (CLI requires a key-id)"
    else
      # Pass the keystore password via env var (mirrors XROAD_MIGRATION_SOFTTOKEN_PIN
      # for the keyconf step) so it does not land in the migration log line nor in
      # `ps` output. Unset immediately after the step.
      export XROAD_MIGRATION_MESSAGELOG_KEYSTORE_PASSWORD="$keystore_password"
      run_migration_step "messagelog-db-encryption-keys" \
        --description "Migrate message log database encryption key\n  from: $keystore_path (key-id: $key_id)\n  into: OpenBao secret store" \
        "$keystore_path" "$key_id"
      unset XROAD_MIGRATION_MESSAGELOG_KEYSTORE_PASSWORD
    fi
  fi

  # batch-signing: optional opt-in to preserve the X-Road 7 behavior of having
  # batch signing enabled. X-Road 8 disables it by default, except in the EE
  # country profile, which keeps it enabled, so an EE server is not asked.
  # When the operator opts in we set xroad.proxy.batch-signing-enabled=true via
  # set-property; otherwise the default (disabled) stands. The sentinel is
  # written either way so reruns don't re-prompt.
  local batch_sentinel="batch-signing-prompt"
  if skip_on_secondary "the batch signing prompt"; then
    :
  elif is_step_done "$batch_sentinel"; then
    log_info "Step '$batch_sentinel' already completed (sentinel found) — skipping"
  elif [[ "$(captured_country_package)" == "xroad-securityserver-ee" ]]; then
    log_info "The EE profile keeps batch signing enabled — skipping the batch signing prompt"
    mark_step_done "$batch_sentinel"
  elif [[ "${XROAD_MIGRATION_UNATTENDED:-}" == "true" ]]; then
    log_info "Unattended mode: writing no batch signing property; batch signing follows the country profile, or the X-Road 8 default (disabled) without one"
    mark_step_done "$batch_sentinel"
  elif whiptail --title "Migration Step: batch-signing" --defaultno \
    --yesno "Keep batch signing enabled?\n\nBatch signing is disabled by default in X-Road 8. Select Yes to preserve the X-Road 7 behavior of batch signing being enabled." 12 60; then
    log_info "Operator opted to enable batch signing"
    run_migration_step "set-property" --id "$batch_sentinel" --no-confirm \
      "/etc/xroad/db.properties" "xroad.proxy.batch-signing-enabled" "true"
  else
    log_info "Operator opted to leave batch signing at X-Road 8 default (disabled)"
    mark_step_done "$batch_sentinel"
  fi

  # strict-identifier-checks: X-Road 7's migrate-xroad-7-config.sh disabled
  # this unconditionally (disable_strict_identifier_checks). X-Road 8 defaults
  # it to true (stricter), so an upgraded server would silently start enforcing
  # stricter checks. Ask the operator whether to preserve the X-Road 7 behavior
  # (disabled) or accept the X-Road 8 default (enabled). Neither choice cancels
  # the migration — the sentinel is written either way.
  local strict_sentinel="strict-identifier-checks-prompt"
  if skip_on_secondary "the strict identifier checks prompt"; then
    :
  elif is_step_done "$strict_sentinel"; then
    log_info "Step '$strict_sentinel' already completed (sentinel found) — skipping"
  elif [[ "${XROAD_MIGRATION_UNATTENDED:-}" == "true" ]]; then
    log_info "Unattended mode: preserving X-Road 7 behavior (strict identifier checks disabled)"
    run_migration_step "set-property" --id "$strict_sentinel" --no-confirm \
      "/etc/xroad/db.properties" "xroad.proxy.strict-identifier-checks" "false"
  elif whiptail --title "Migration Step: strict-identifier-checks" \
    --yesno "Keep strict identifier checks disabled?\n\nStrict identifier checks were disabled in X-Road 7 and are enabled by default in X-Road 8.\n\nSelect Yes to preserve the X-Road 7 behavior (disabled).\nSelect No to use the X-Road 8 default (enabled)." 14 70; then
    log_info "Operator opted to keep strict identifier checks disabled (X-Road 7 behavior)"
    run_migration_step "set-property" --id "$strict_sentinel" --no-confirm \
      "/etc/xroad/db.properties" "xroad.proxy.strict-identifier-checks" "false"
  else
    log_info "Operator opted to enable strict identifier checks (X-Road 8 default)"
    mark_step_done "$strict_sentinel"
  fi

  log_message ""
  log_info "Migration CLI steps completed."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then main; fi
