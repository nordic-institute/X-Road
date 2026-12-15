#!/usr/bin/env bash
# Container test for the node guards of the Security Server upgrade wizard.
#
# Runs the real run_migration_cli.sh, fix_serverconf_identifier_duplicates.sh, migrate_tls_to_secret_store.sh and
# write_op_monitor_flag.sh of the installer (mounted read-only from this checkout, with the dsp_ports.sh that
# the release tarball stages into lib/) in a Linux container with real crudini, once per case. A case is the
# node.ini type, the interactive or unattended mode and the OpenBao host in local.properties. java, psql, curl,
# whiptail and db_property.sh are stubs that record their calls. The container has no /usr/share/xroad/scripts
# until the op-monitor cases, as a host has before the package upgrade. One case runs the Sidecar library
# layout, which has no node.ini. The checks read the recorded calls, the sentinel files and the exit status.
# Passwords and PINs in the cases are stub values.
#
# Usage: ./test-installer-node-guard.sh [image]
#   image defaults to ${INSTALLER_NODE_GUARD_TEST_IMAGE:-ubuntu:24.04}

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"
source "${ROOT_DIR}/scripts/lib/test-helpers.sh"

IMAGE="${1:-${INSTALLER_NODE_GUARD_TEST_IMAGE:-ubuntu:24.04}}"
INSTALLER_SOURCE="${ROOT_DIR}/deployment/security-server/xroad-installer"
STAGED_LIBRARY="${ROOT_DIR}/deployment/native-packages/src/xroad/common/base/usr/share/xroad/scripts/dsp_ports.sh"
CONTAINER="installer-node-guard-test-$$"
WORK_DIR="$(mktemp -d)"
ERR_FILE="${WORK_DIR}/run.err"

INSTALLER=/opt/installer
MIGRATION_TASKS="${INSTALLER}/tasks/migration"
CLI_SCRIPT="${MIGRATION_TASKS}/run_migration_cli.sh"
DEDUP_SCRIPT="${MIGRATION_TASKS}/fix_serverconf_identifier_duplicates.sh"
TLS_SCRIPT="${MIGRATION_TASKS}/migrate_tls_to_secret_store.sh"
OP_MONITOR_SCRIPT="${MIGRATION_TASKS}/write_op_monitor_flag.sh"
SIDECAR_LAYOUT=/opt/sidecar-migration-tasks
SIDECAR_MIGRATION_TASKS="${SIDECAR_LAYOUT}/tasks/migration"
DB_PROPERTY_STUB=/usr/share/xroad/scripts/db_property.sh
NODE_INI=/etc/xroad/conf.d/node.ini
LOCAL_PROPERTIES=/etc/xroad/services/local.properties
STATE_DIR=/var/lib/xroad-upgrade
CALLS=/var/log/stub-calls
LOG_FILE=/var/log/installer.log

PRIMARY_STEPS="validate configuration-anchor signer-devices ini-to-db properties-to-db keyconf signer-token-pins file-to-db acme-account-keys pgp-keys messagelog-key-mappings messagelog-db-encryption-keys set-property"
SECONDARY_STEPS="validate signer-token-pins"
SECONDARY_LOCAL_OPENBAO_STEPS="validate signer-token-pins pgp-keys messagelog-db-encryption-keys"
SHARED_STEPS_REGEX='^step (configuration-anchor|signer-devices|ini-to-db|properties-to-db|keyconf|file-to-db|acme-account-keys|messagelog-key-mappings|set-property)'

FAILURES=0
RC=0

cleanup() {
  docker rm -f "${CONTAINER}" >/dev/null 2>&1
  rm -rf "${WORK_DIR}"
}
trap cleanup EXIT

on_check_failure() {
  if [[ -s "${ERR_FILE}" ]]; then sed 's/^/    /' "${ERR_FILE}" >&2; fi
}

in_container() { docker exec "${CONTAINER}" "$@"; }

install_stubs() {
  in_container bash -ec "
    cat >/usr/local/bin/java <<'STUB'
#!/bin/bash
echo \"step \$3 \${*:4}\" >>${CALLS}
STUB
    cat >/usr/local/bin/psql <<'STUB'
#!/bin/sh
echo \"psql \$*\" >>${CALLS}
STUB
    cat >/usr/local/bin/curl <<'STUB'
#!/bin/sh
printf '%s\\n' \"curl \$*\" >>${CALLS}
printf '\nHTTP_STATUS:200\n'
STUB
    cat >/usr/local/bin/whiptail <<'STUB'
#!/bin/sh
echo \"whiptail \$*\" >>${CALLS}
case \"\$*\" in *--passwordbox*) echo stub-pin >&2;; esac
STUB
    chmod 755 /usr/local/bin/java /usr/local/bin/psql /usr/local/bin/curl /usr/local/bin/whiptail" >/dev/null
}

# The Sidecar image copies only these library files and tasks of the installer.
stage_sidecar_layout() {
  in_container bash -ec "
    mkdir -p ${SIDECAR_LAYOUT}/lib ${SIDECAR_MIGRATION_TASKS}
    cp /opt/installer-source/lib/common.sh /opt/installer-source/lib/acme_keystore.sh ${SIDECAR_LAYOUT}/lib/
    cp /opt/dsp_ports.sh ${SIDECAR_LAYOUT}/lib/dsp_ports.sh
    cp ${MIGRATION_TASKS}/migrate_tls_to_secret_store.sh ${MIGRATION_TASKS}/run_migration_cli.sh ${SIDECAR_MIGRATION_TASKS}/" >/dev/null
}

install_db_property_stub() {
  in_container bash -ec "
    mkdir -p /usr/share/xroad/scripts
    cat >${DB_PROPERTY_STUB} <<'STUB'
#!/bin/sh
printf '%s\\n' \"db_property \$*\" >>${CALLS}
STUB
    chmod 755 ${DB_PROPERTY_STUB}" >/dev/null
}

# The files that every migration-CLI step looks for, so that a primary node runs all of them.
install_fixtures() {
  in_container bash -ec "
    mkdir -p /etc/xroad/conf.d /etc/xroad/signer/softtoken /etc/xroad/ssl /etc/xroad/services /var/tmp
    touch /var/tmp/migration-cli.jar /etc/xroad/configuration-anchor.xml /etc/xroad/devices.ini \
      /etc/xroad/conf.d/override-test.ini /etc/xroad/ssl.properties /etc/xroad/signer/softtoken/.softtoken.p12 \
      /etc/xroad/autologin /etc/xroad/ssl/acme.p12 /etc/xroad/messagelog.p12 /etc/xroad/enc-keys.ini
    printf 'directory: stub\n' >/etc/xroad/conf.d/acme.yml
    printf 'smtp: stub\n' >/etc/xroad/conf.d/mail.yml
    crudini --set /etc/xroad/conf.d/local.ini message-log messagelog-keystore /etc/xroad/messagelog.p12
    crudini --set /etc/xroad/conf.d/local.ini message-log messagelog-key-id stub-key
    crudini --set /etc/xroad/conf.d/local.ini message-log messagelog-keystore-password stub-password
    crudini --set /etc/xroad/conf.d/local.ini message-log archive-encryption-keys-config /etc/xroad/enc-keys.ini
    printf 'export XROAD_SECRET_STORE_HOST=127.0.0.1\nexport XROAD_SECRET_STORE_PORT=8200\nexport XROAD_SECRET_STORE_SCHEME=https\nexport XROAD_SECRET_STORE_TOKEN=stub-token\n' \
      >/etc/xroad/services/secret-store-local.conf
    printf 'stub certificate\n' | tee /etc/xroad/ssl/internal.crt /etc/xroad/ssl/internal.key >/dev/null
    printf 'xroad.db.serverconf.hibernate.connection.url=jdbc:postgresql://127.0.0.1:5432/serverconf\nxroad.db.serverconf.hibernate.connection.username=serverconf\nxroad.db.serverconf.hibernate.connection.password=stub-serverconf\n' \
      >/etc/xroad/db.properties" >/dev/null
}

start_container() {
  docker run -d --name "${CONTAINER}" \
    -v "${INSTALLER_SOURCE}:/opt/installer-source:ro" \
    -v "${STAGED_LIBRARY}:/opt/dsp_ports.sh:ro" \
    --entrypoint sleep "${IMAGE}" infinity >/dev/null || exit 1
  in_container bash -ec '
    export DEBIAN_FRONTEND=noninteractive
    apt-get update -qq
    apt-get install -y -qq crudini >/dev/null
    cp -r /opt/installer-source /opt/installer
    cp /opt/dsp_ports.sh /opt/installer/lib/dsp_ports.sh' >/dev/null || { log_error "Container set-up failed"; exit 1; }
  install_stubs || { log_error "Stub set-up failed"; exit 1; }
  install_fixtures || { log_error "Fixture set-up failed"; exit 1; }
  stage_sidecar_layout || { log_error "Sidecar layout set-up failed"; exit 1; }
}

# new_case NODE_TYPE|none [OPENBAO_HOST...]: clears the state of the previous case, sets the node.ini type and
# writes one XROAD_SECRET_STORE_HOST line per given host to local.properties.
new_case() {
  local type="$1" host
  shift
  in_container rm -rf "${STATE_DIR}" "${NODE_INI}" "${LOCAL_PROPERTIES}" "${CALLS}" "${LOG_FILE}"
  if [[ "${type}" != none ]]; then
    in_container crudini --set "${NODE_INI}" node type "${type}"
  fi
  for host in "$@"; do
    in_container bash -c "echo 'XROAD_SECRET_STORE_HOST=${host}' >>${LOCAL_PROPERTIES}"
  done
  : >"${ERR_FILE}"
}

# run_cli unattended|interactive [SCRIPT]: runs the migration-CLI wrapper as root, once.
run_cli() {
  local script="${2:-${CLI_SCRIPT}}"
  local -a env=(-e "XROAD_INSTALLER_LOG_FILE=${LOG_FILE}" -e XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD=stub-acme)
  if [[ "$1" == unattended ]]; then
    env+=(-e XROAD_MIGRATION_UNATTENDED=true -e XROAD_MIGRATION_SOFTTOKEN_PIN=stub-pin)
  fi
  docker exec "${env[@]}" "${CONTAINER}" bash "${script}" 2>"${ERR_FILE}" >/dev/null
  RC=$?
}

# run_task SCRIPT: runs a migration task of the wizard as root, once.
run_task() {
  docker exec -e "XROAD_INSTALLER_LOG_FILE=${LOG_FILE}" "${CONTAINER}" bash "$1" 2>"${ERR_FILE}" >/dev/null
  RC=$?
}

# run_op_monitor_flag NODE_TYPE|none: runs the op-monitor flag task with a recorded state of "enabled".
run_op_monitor_flag() {
  new_case "$1"
  in_container bash -c "mkdir -p ${STATE_DIR} && printf 'feature=enabled\ndaemon_pkg=absent\n' >${STATE_DIR}/op-monitor.state"
  run_task "${OP_MONITOR_SCRIPT}"
}

calls() { in_container cat "${CALLS}" 2>/dev/null; }
calls_have() { calls | grep -qE -- "$1"; }
calls_lack() { ! calls_have "$1"; }
no_calls() { [[ -z "$(calls)" ]]; }
exit_ok() { [[ "${RC}" -eq 0 ]]; }
sorted_words() { tr ' ' '\n' | LC_ALL=C sort -u | tr '\n' ' '; }
steps_run() { calls | awk '/^step /{print $2}' | sorted_words; }
steps_are() { [[ "$(steps_run)" == "$(printf '%s' "$1" | sorted_words)" ]]; }
state_files() { in_container ls -A "${STATE_DIR}" 2>/dev/null | sorted_words; }
state_files_are() { [[ "$(state_files)" == "$(printf '%s' "$1" | sorted_words)" ]]; }
etc_xroad_hash() { in_container bash -c "find /etc/xroad -type f | LC_ALL=C sort | xargs sha256sum | sha256sum"; }
same_hash() { [[ -n "$1" && "$1" == "$2" ]]; }
no_package_scripts() { ! in_container test -e /usr/share/xroad/scripts; }
sidecar_layout_is_as_built() {
  [[ "$(in_container ls "${SIDECAR_LAYOUT}/lib" | sorted_words)" == "$(printf '%s' 'common.sh acme_keystore.sh dsp_ports.sh' | sorted_words)" ]] \
    && ! in_container test -e "${NODE_INI}"
}

if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
  docker pull "${IMAGE}" >/dev/null || { log_error "Image ${IMAGE} not available"; exit 1; }
fi
log_info "Image: ${IMAGE}"
start_container

log_info "Migration CLI: every node type that is not a secondary runs every step"
for type in primary master none; do
  new_case "${type}"
  run_cli unattended
  check "${type}: exits 0" exit_ok
  check "${type}: runs every step" steps_are "${PRIMARY_STEPS}"
  check "${type}: runs the strict identifier checks step" calls_have '^step set-property .*xroad.proxy.strict-identifier-checks'
done

log_info "Migration CLI: a secondary runs the steps that write nothing shared, and the OpenBao-only steps with a local OpenBao"
for type in secondary slave; do
  new_case "${type}" openbao.example.test
  run_cli unattended
  check "${type} with remote OpenBao: exits 0" exit_ok
  check "${type} with remote OpenBao: runs only validate and signer-token-pins" steps_are "${SECONDARY_STEPS}"
  check "${type} with remote OpenBao: leaves only the sentinels of the steps it ran" state_files_are "step-validate.done step-signer-token-pins.done"
  new_case "${type}"
  run_cli unattended
  check "${type} with local OpenBao: exits 0" exit_ok
  check "${type} with local OpenBao: runs the OpenBao-only steps too" steps_are "${SECONDARY_LOCAL_OPENBAO_STEPS}"
  check "${type} with local OpenBao: leaves only the sentinels of the steps it ran" \
    state_files_are "step-validate.done step-signer-token-pins.done step-pgp-keys.done step-messagelog-db-encryption-keys.done"
  check "${type} with local OpenBao: runs no shared or ACME step" calls_lack "${SHARED_STEPS_REGEX}"
  new_case "${type}" 127.0.0.1
  run_cli unattended
  check "${type} with OpenBao on 127.0.0.1: runs the OpenBao-only steps too" steps_are "${SECONDARY_LOCAL_OPENBAO_STEPS}"
done

log_info "Migration CLI: interactive prompts"
new_case primary
run_cli interactive
check "primary: exits 0" exit_ok
check "primary: asks the batch signing question" calls_have '^whiptail .*Migration Step: batch-signing'
check "primary: asks the strict identifier checks question" calls_have '^whiptail .*Migration Step: strict-identifier-checks'
check "primary: asks the soft token PIN question" calls_have '^whiptail .*--passwordbox'
check "primary: stores both properties" calls_have '^step set-property .*xroad.proxy.batch-signing-enabled'
new_case secondary openbao.example.test
run_cli interactive
check "secondary with remote OpenBao: exits 0" exit_ok
check "secondary with remote OpenBao: asks no question but the confirmation of validate and signer-token-pins" \
  calls_lack '^whiptail .*(batch-signing|strict-identifier-checks|passwordbox|keyconf|acme|pgp-keys|messagelog)'
check "secondary with remote OpenBao: runs only validate and signer-token-pins" steps_are "${SECONDARY_STEPS}"
new_case secondary
run_cli interactive
check "secondary with local OpenBao: exits 0" exit_ok
check "secondary with local OpenBao: asks no ACME, batch signing, strict identifier checks or PIN question" \
  calls_lack '^whiptail .*(batch-signing|strict-identifier-checks|passwordbox|keyconf|acme)'
check "secondary with local OpenBao: confirms the OpenBao-only steps" calls_have '^whiptail .*Migration Step: pgp-keys'
check "secondary with local OpenBao: runs the OpenBao-only steps too" steps_are "${SECONDARY_LOCAL_OPENBAO_STEPS}"

log_info "Migration CLI: a second run on a secondary changes nothing"
for openbao_host in openbao.example.test ""; do
  new_case secondary ${openbao_host:+"${openbao_host}"}
  run_cli unattended
  first_calls="$(calls)"
  first_state="$(state_files)"
  first_etc="$(etc_xroad_hash)"
  run_cli unattended
  check "second run (OpenBao host '${openbao_host}') exits 0" exit_ok
  check "second run (OpenBao host '${openbao_host}') runs no step the first did not" [ "$(calls)" == "${first_calls}" ]
  check "second run (OpenBao host '${openbao_host}') leaves the sentinels as they were" [ "$(state_files)" == "${first_state}" ]
  check "second run (OpenBao host '${openbao_host}') leaves /etc/xroad unchanged" same_hash "${first_etc}" "$(etc_xroad_hash)"
done

log_info "Sidecar library layout: lib/ holds only common.sh, acme_keystore.sh and dsp_ports.sh, and no node.ini exists"
new_case none
check "the layout has the three library files and the host has no node.ini" sidecar_layout_is_as_built
run_cli unattended "${SIDECAR_MIGRATION_TASKS}/run_migration_cli.sh"
check "sidecar layout: the migration CLI exits 0" exit_ok
check "sidecar layout: the migration CLI runs every step" steps_are "${PRIMARY_STEPS}"
new_case none
run_task "${SIDECAR_MIGRATION_TASKS}/migrate_tls_to_secret_store.sh"
check "sidecar layout: the TLS task exits 0" exit_ok
check "sidecar layout: the TLS task stores the certificate" calls_have '^curl .*/v1/xrd-secret/tls/internal'

log_info "Sidecar wiring: the image build stages dsp_ports.sh into the migration library"
check "sidecar/Dockerfile copies dsp_ports.sh from the base-scripts build context" \
  grep -qE '^COPY --from=base-scripts .*dsp_ports\.sh' "${ROOT_DIR}/sidecar/Dockerfile"
check "sidecar/docker-build.sh defines the base-scripts build context" \
  grep -qF -- '--build-context "base-scripts=' "${ROOT_DIR}/sidecar/docker-build.sh"

log_info "Identifier deduplication: only the staged library is available"
check "the container has no /usr/share/xroad/scripts" no_package_scripts
for type in secondary slave; do
  new_case "${type}"
  run_task "${DEDUP_SCRIPT}"
  check "dedup ${type}: exits 0" exit_ok
  check "dedup ${type}: never connects to the database" no_calls
done
for type in primary master none; do
  new_case "${type}"
  run_task "${DEDUP_SCRIPT}"
  check "dedup ${type}: exits 0" exit_ok
  check "dedup ${type}: runs the deduplication SQL" calls_have '^psql .*-f .*fix_serverconf_identifier_duplicates.sql'
done

log_info "TLS to secret store: a secondary skips it only with a remote OpenBao"
for type in primary master none; do
  new_case "${type}" openbao.example.test
  run_task "${TLS_SCRIPT}"
  check "tls ${type} with remote OpenBao: exits 0" exit_ok
  check "tls ${type} with remote OpenBao: stores the certificate" calls_have '^curl .*/v1/xrd-secret/tls/internal'
done
for type in secondary slave; do
  new_case "${type}" openbao.example.test
  run_task "${TLS_SCRIPT}"
  check "tls ${type} with remote OpenBao: exits 0" exit_ok
  check "tls ${type} with remote OpenBao: stores nothing" no_calls
  new_case "${type}"
  run_task "${TLS_SCRIPT}"
  check "tls ${type} with no OpenBao host: exits 0" exit_ok
  check "tls ${type} with no OpenBao host: stores the certificate" calls_have '^curl .*/v1/xrd-secret/tls/internal'
done
for host in 127.0.0.1 localhost "::1" "[::1]"; do
  new_case secondary "${host}"
  run_task "${TLS_SCRIPT}"
  check "tls secondary with OpenBao on ${host}: stores the certificate" calls_have '^curl .*/v1/xrd-secret/tls/internal'
done
new_case secondary openbao.example.test 127.0.0.1
run_task "${TLS_SCRIPT}"
check "tls secondary: the last OpenBao host wins" calls_have '^curl .*/v1/xrd-secret/tls/internal'

log_info "Operational monitoring flag: a secondary leaves the shared row to the primary"
install_db_property_stub
for type in secondary slave; do
  run_op_monitor_flag "${type}"
  check "op-monitor flag ${type}: exits 0" exit_ok
  check "op-monitor flag ${type}: writes no property" no_calls
done
for type in primary master none; do
  run_op_monitor_flag "${type}"
  check "op-monitor flag ${type}: exits 0" exit_ok
  check "op-monitor flag ${type}: writes the property" calls_have '^db_property set xroad.proxy.addon.op-monitor.enabled true --if-absent'
done

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
