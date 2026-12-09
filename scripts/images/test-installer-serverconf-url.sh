#!/usr/bin/env bash
# Container test for the installer step that writes the remote serverconf database URL to db.properties.
#
# Sources the real install_security_server.sh and common.sh (mounted read-only from this checkout) in a Linux
# container with real crudini, and calls preseed_serverconf_url once per case. A case is the content, owner and
# mode of /etc/xroad/db.properties before the call and the installer database host.
# Only pass / fail and host names are printed, never the content of the file.
#
# Usage: ./test-installer-serverconf-url.sh [image]
#   image defaults to ${INSTALLER_SERVERCONF_URL_TEST_IMAGE:-ubuntu:24.04}

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"

IMAGE="${1:-${INSTALLER_SERVERCONF_URL_TEST_IMAGE:-ubuntu:24.04}}"
INSTALLER_DIR="${ROOT_DIR}/deployment/security-server/xroad-installer"
CONTAINER="installer-serverconf-url-test-$$"
WORK_DIR="$(mktemp -d)"
ERR_FILE="${WORK_DIR}/call.err"

DB_PROPERTIES="/etc/xroad/db.properties"
URL_KEY="xroad.db.serverconf.hibernate.connection.url"
HOST="db.example.com:5432"
OTHER_HOST="other.example.com:5433"
PASSWORD_LINE="xroad.db.serverconf.hibernate.connection.password = stub-serverconf-secret"

FAILURES=0

cleanup() {
  docker rm -f "${CONTAINER}" >/dev/null 2>&1
  rm -rf "${WORK_DIR}"
}
trap cleanup EXIT

pass() { log_success "  ok: $1"; }
fail() {
  log_error "  FAILED: $1"
  FAILURES=$((FAILURES + 1))
}

in_container() { docker exec "${CONTAINER}" "$@"; }

start_container() {
  docker run -d --name "${CONTAINER}" \
    -v "${INSTALLER_DIR}/tasks/install_security_server.sh:/opt/installer/tasks/install_security_server.sh:ro" \
    -v "${INSTALLER_DIR}/lib:/opt/installer/lib:ro" \
    --entrypoint sleep "${IMAGE}" infinity >/dev/null || exit 1
  in_container bash -ec '
    export DEBIAN_FRONTEND=noninteractive
    apt-get update -qq
    apt-get install -y -qq crudini >/dev/null
    useradd --system xroad
    mkdir -p /etc/xroad' >/dev/null || { log_error "Container set-up failed"; exit 1; }
}

# seed_file OWNER MODE LINE...: replaces db.properties with the given lines; an empty line is a blank line.
seed_file() {
  local owner="$1" mode="$2" line
  shift 2
  in_container rm -f "${DB_PROPERTIES}"
  { for line in "$@"; do printf '%s\n' "${line}"; done; } \
    | docker exec -i "${CONTAINER}" sh -c "cat > ${DB_PROPERTIES}"
  in_container chown "${owner}" "${DB_PROPERTIES}"
  in_container chmod "${mode}" "${DB_PROPERTIES}"
}

remove_file() { in_container rm -f "${DB_PROPERTIES}"; }

# call_preseed HOST: runs the installer function with the given installer database host. The exit status is the
# function's; its console output goes to ERR_FILE.
call_preseed() {
  docker exec -e XROAD_DB_CONNECTION_HOST_PORT="$1" -e XROAD_INSTALLER_LOG_FILE=/tmp/installer.log "${CONTAINER}" \
    bash -c 'source /opt/installer/tasks/install_security_server.sh && preseed_serverconf_url' >/dev/null 2>"${ERR_FILE}"
}

# file_state: owner:group, mode and checksum of db.properties, or "absent".
file_state() {
  in_container bash -c "if [[ -e ${DB_PROPERTIES} ]]; then echo \"\$(stat -c '%U:%G %a' ${DB_PROPERTIES}) \$(sha256sum < ${DB_PROPERTIES})\"; else echo absent; fi"
}

file_content() { in_container cat "${DB_PROPERTIES}"; }

expected_url_line() { echo "${URL_KEY} = jdbc:postgresql://$1/serverconf"; }

if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
  docker pull "${IMAGE}" >/dev/null || { log_error "Image ${IMAGE} not available"; exit 1; }
fi
log_info "Image: ${IMAGE}"
start_container

log_info "Remote host set, no file"
remove_file
if call_preseed "${HOST}"; then
  state="$(file_state)"
  content="$(file_content)"
  if [[ "${state}" == "xroad:xroad 640 "* ]]; then
    pass "file created as xroad:xroad 640"
  else
    fail "file created as xroad:xroad 640, got ${state%% *} ${state#* }"
  fi
  if [[ "${content}" == "$(expected_url_line "${HOST}")" ]]; then
    pass "file holds exactly the serverconf URL line"
  else
    fail "file holds exactly the serverconf URL line"
  fi
else
  fail "call succeeds"
fi

log_info "Re-run with the same host"
before="$(file_state)"
if call_preseed "${HOST}" && [[ "$(file_state)" == "${before}" ]]; then
  pass "checksum, owner and mode unchanged"
else
  fail "checksum, owner and mode unchanged"
fi

log_info "Remote host set, file with other keys and no serverconf URL"
seed_file root:root 600 "# header" "xroad.db.messagelog.hibernate.connection.username = messagelog" "" "${PASSWORD_LINE}" ""
original="$(file_content)"
if call_preseed "${HOST}"; then
  state="$(file_state)"
  expected="${original}"$'\n'"$(expected_url_line "${HOST}")"
  if [[ "${state%% *}" == "root:root" && "${state#* }" == 600* ]]; then
    pass "owner and mode stay"
  else
    fail "owner and mode stay, got ${state%% *} ${state#* }"
  fi
  if [[ "$(file_content)" == "${expected}" ]]; then
    pass "URL added, other lines and blank lines unchanged"
  else
    fail "URL added, other lines and blank lines unchanged"
  fi
else
  fail "call succeeds"
fi

log_info "Existing serverconf URL with the same host and other settings"
seed_file root:xroad 640 "$(expected_url_line "${HOST}")" "${PASSWORD_LINE}"
before="$(file_state)"
if call_preseed "${HOST}" && [[ "$(file_state)" == "${before}" ]]; then
  pass "file unchanged"
else
  fail "file unchanged"
fi

log_info "Existing serverconf URL with a different host"
seed_file root:xroad 640 "$(expected_url_line "${OTHER_HOST}")" "${PASSWORD_LINE}"
before="$(file_state)"
if call_preseed "${HOST}"; then
  fail "call exits non-zero"
else
  pass "call exits non-zero"
fi
if grep -qF "${OTHER_HOST}" "${ERR_FILE}" && grep -qF "${HOST}" "${ERR_FILE}"; then
  pass "error names both hosts"
else
  fail "error names both hosts"
fi
if grep -qF "stub-serverconf-secret" "${ERR_FILE}"; then
  fail "error does not print the password"
else
  pass "error does not print the password"
fi
if [[ "$(file_state)" == "${before}" ]]; then
  pass "file unchanged"
else
  fail "file unchanged"
fi

log_info "Local type (empty host), no file"
remove_file
if call_preseed "" && [[ "$(file_state)" == absent ]]; then
  pass "no file created"
else
  fail "no file created"
fi

log_info "Local type (empty host), existing file"
seed_file root:xroad 640 "$(expected_url_line "${OTHER_HOST}")" "${PASSWORD_LINE}"
before="$(file_state)"
if call_preseed "" && [[ "$(file_state)" == "${before}" ]]; then
  pass "file unchanged"
else
  fail "file unchanged"
fi

log_info "Look-alike lines"
seed_file root:xroad 640 "# $(expected_url_line "${OTHER_HOST}")" "${PASSWORD_LINE}"
original="$(file_content)"
if call_preseed "${HOST}" && [[ "$(file_content)" == "${original}"$'\n'"$(expected_url_line "${HOST}")" ]]; then
  pass "commented URL with another host does not count as an existing URL"
else
  fail "commented URL with another host does not count as an existing URL"
fi

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
