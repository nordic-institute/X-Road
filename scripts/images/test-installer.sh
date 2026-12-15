#!/usr/bin/env bash
# Container test for the RHEL paths of the Security Server installer and the upgrade preflight's PostgreSQL client,
# database host answer and database master user checks.
#
# Sources the real installer scripts and common.sh (mounted read-only from this checkout) in a Linux container
# with real crudini and stand-ins for dnf and rpm on PATH. The stand-ins log every dnf call; the cases read the
# log. Cases cover the serverconf URL pre-seed (content, owner and mode of /etc/xroad/db.properties before the
# call, database type and host), the install wiring, and the stop of the remote database path and of the
# upgrade preflight when RHEL 9 offers no PostgreSQL client of version 15 or newer. Further cases cover the
# preflight stop of a remote serverconf database host with no master password in the effective properties file,
# the Ubuntu stop when the stored apt answer xroad-common/database-host and the serverconf URL name different
# databases or the answer has no port (real debconf in the container), and the upgrade step that adds port 5432
# to the first host of a serverconf, messagelog or op-monitor database URL in db.properties.
# Wiring checks read the preflight check list and the database type and message log host pass-throughs in
# xroad-installer.sh. One case runs the Ubuntu install function with stand-ins for apt-get and debconf and reads the
# message log host preseed. One check compares the set_secret_prop bodies of the package and the installer copies.
# Only pass / fail and host names are printed, never the content of the file. All passwords are dummy values.
#
# Usage: ./test-installer.sh [image]
#   image defaults to ${INSTALLER_TEST_IMAGE:-ubuntu:24.04}

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"

IMAGE="${1:-${INSTALLER_TEST_IMAGE:-ubuntu:24.04}}"
INSTALLER_DIR="${ROOT_DIR}/deployment/security-server/xroad-installer"
CONTAINER="installer-test-$$"
WORK_DIR="$(mktemp -d)"
ERR_FILE="${WORK_DIR}/call.err"

DB_PROPERTIES="/etc/xroad/db.properties"
DNF_LOG="/tmp/dnf.log"
DEBCONF_LOG="/tmp/debconf.log"
PACKAGE_SETUP_DB="${ROOT_DIR}/deployment/native-packages/src/xroad/common/base/usr/share/xroad/scripts/_setup_db.sh"
URL_KEY="xroad.db.serverconf.hibernate.connection.url"
HOST="db.example.com:5432"
OTHER_HOST="other.example.com:5433"
PASSWORD_LINE="xroad.db.serverconf.hibernate.connection.password = stub-serverconf-secret"
QUERY_SECRET="stub-query-secret"
STREAM="postgresql:16"
INSTALL_SS="install -y xroad-securityserver"
INSTALL_REMOTE="install -y xroad-database-remote"
STOP_COMMAND="dnf module enable ${STREAM}"
SERVER_EFFECT_TEXT="also upgrades the local PostgreSQL server"
OS_VERSION="9.6"

FAILURES=0

cleanup() {
  docker rm -f "${CONTAINER}" >/dev/null 2>&1
  rm -rf "${WORK_DIR}"
}
trap cleanup EXIT

pass() { log_success "  ok: $1"; }
fail() {
  log_error "  FAILED: $1"
  if [[ -s "${ERR_FILE}" ]]; then
    echo "  stderr of the last call:" >&2
    sed 's/^/    | /' "${ERR_FILE}" >&2
  fi
  FAILURES=$((FAILURES + 1))
}

# expect DESCRIPTION COMMAND...: passes when the command succeeds.
expect() {
  local description="$1"
  shift
  if "$@"; then pass "${description}"; else fail "${description}"; fi
}

# fails COMMAND...: passes when the command exits non-zero.
fails() { ! "$@"; }

in_container() { docker exec "${CONTAINER}" "$@"; }

# install_stand_in NAME: installs the script read from stdin as /usr/local/bin/NAME.
install_stand_in() {
  docker exec -i "${CONTAINER}" sh -c "cat > /usr/local/bin/$1 && chmod +x /usr/local/bin/$1"
}

start_container() {
  docker run -d --name "${CONTAINER}" \
    -v "${INSTALLER_DIR}/tasks:/opt/installer/tasks:ro" \
    -v "${INSTALLER_DIR}/lib:/opt/installer/lib:ro" \
    --entrypoint sleep "${IMAGE}" infinity >/dev/null || exit 1
  in_container bash -ec '
    export DEBIAN_FRONTEND=noninteractive
    apt-get update -qq
    apt-get install -y -qq crudini >/dev/null
    useradd --system xroad
    mkdir -p /etc/xroad' >/dev/null || { log_error "Container set-up failed"; exit 1; }

  # FAKE_PROVIDER set: dnf offers a postgresql >= 15 provider.
  # FAKE_NOISE set: the repoquery output has a line that is not a version.
  install_stand_in dnf <<'EOF' || exit 1
#!/bin/sh
state=absent
grep -q '^xroad.db.serverconf.hibernate.connection.url' /etc/xroad/db.properties 2>/dev/null && state=present
echo "$* url=$state" >> /tmp/dnf.log
case "$*" in
  *repoquery*)
    [ -n "$FAKE_NOISE" ] && echo "Last metadata expiration check: 0:01:00 ago"
    [ -n "$FAKE_PROVIDER" ] && echo 16.4
    ;;
esac
exit 0
EOF
  # FAKE_RPM_INSTALLED: space-separated names of the installed packages.
  install_stand_in rpm <<'EOF' || exit 1
#!/bin/sh
for package in $FAKE_RPM_INSTALLED; do
  [ "$package" = "$3" ] && exit 0
done
exit 1
EOF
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

# run_in_container SNIPPET [NAME=VALUE...]: runs the snippet as a RHEL OS_VERSION host with the dnf log emptied.
# The status is the snippet's; its console output goes to ERR_FILE.
run_in_container() {
  local snippet="$1" variable
  local -a variables=()
  shift
  for variable in "$@"; do variables+=(-e "${variable}"); done
  in_container rm -f "${DNF_LOG}"
  docker exec -e XROAD_INSTALLER_LOG_FILE=/tmp/installer.log -e OS_FAMILY=rhel -e "OS_VERSION_ID=${OS_VERSION}" \
    ${variables[@]+"${variables[@]}"} "${CONTAINER}" bash -c "${snippet}" >/dev/null 2>"${ERR_FILE}"
}

# call_preseed HOST [TYPE]: runs the pre-seed function with the given installer database host and type.
call_preseed() {
  run_in_container 'source /opt/installer/tasks/install_security_server.sh && preseed_serverconf_url' \
    "XROAD_DB_CONNECTION_HOST_PORT=$1" "XROAD_DB_TYPE=${2:-remote}"
}

# call_install_rhel TYPE HOST: runs the RHEL install function of the Security Server package.
call_install_rhel() {
  run_in_container 'source /opt/installer/tasks/install_security_server.sh && install_security_server_rhel' \
    "XROAD_DB_TYPE=$1" "XROAD_DB_CONNECTION_HOST_PORT=$2" XROAD_ADMIN_USERNAME= FAKE_PROVIDER=1
}

# call_install_ubuntu MESSAGELOG_HOST: runs the Ubuntu install function with stand-ins for apt-get and debconf; the
# debconf selections go to DEBCONF_LOG.
call_install_ubuntu() {
  run_in_container 'rm -f '"${DEBCONF_LOG}"'
    source /opt/installer/tasks/install_security_server.sh
    ensure_debconf_utils() { :; }
    apt-get() { :; }
    debconf-set-selections() { cat >> '"${DEBCONF_LOG}"'; }
    install_security_server_ubuntu' \
    "XROAD_MESSAGELOG_DB_HOST_PORT=$1" XROAD_ADMIN_USERNAME=
}

debconf_log_has() { in_container grep -qF -- "$1" "${DEBCONF_LOG}"; }
debconf_log_lacks() { ! in_container grep -qF -- "$1" "${DEBCONF_LOG}"; }

# set_secret_prop_body FILE: the lines of the set_secret_prop function in FILE.
set_secret_prop_body() { sed -n '/^set_secret_prop() {/,/^}/p' "$1"; }

# call_configure_db_rhel [NAME=VALUE...]: runs the RHEL database configuration of the remote type.
call_configure_db_rhel() {
  run_in_container 'source /opt/installer/tasks/configure_db.sh && configure_db_rhel' \
    XROAD_DB_TYPE=remote "XROAD_DB_CONNECTION_HOST_PORT=${HOST}" XROAD_DB_USER=stub-master XROAD_DB_PASSWORD=stub-master-secret "$@"
}

# call_preflight_client [NAME=VALUE...]: runs the PostgreSQL client check of the upgrade preflight. The status is
# non-zero when the check reports a problem; the reported problems go to ERR_FILE.
call_preflight_client() {
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    check_postgresql_client
    for failure in ${PREFLIGHT_FAILURES[@]+"${PREFLIGHT_FAILURES[@]}"}; do echo "${failure}" >&2; done
    [[ ${#PREFLIGHT_FAILURES[@]} -eq 0 ]]' "$@"
}

# call_preflight_master: runs the database master user check of the upgrade preflight. The status is non-zero
# when the check reports a problem; the reported problems go to ERR_FILE.
call_preflight_master() {
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    check_db_master_user
    for failure in ${PREFLIGHT_FAILURES[@]+"${PREFLIGHT_FAILURES[@]}"}; do echo "${failure}" >&2; done
    [[ ${#PREFLIGHT_FAILURES[@]} -eq 0 ]]' "$@"
}

# seed_props FILE LINE...: replaces the properties file FILE with the given lines; no line removes the file.
seed_props() {
  local file="$1" line
  shift
  in_container rm -f "${file}"
  [[ $# -gt 0 ]] || return 0
  { for line in "$@"; do printf '%s\n' "${line}"; done; } \
    | docker exec -i "${CONTAINER}" sh -c "cat > ${file}"
}

# file_state: owner:group, mode and checksum of db.properties, or "absent".
file_state() {
  in_container bash -c "if [[ -e ${DB_PROPERTIES} ]]; then echo \"\$(stat -c '%U:%G %a' ${DB_PROPERTIES}) \$(sha256sum < ${DB_PROPERTIES})\"; else echo absent; fi"
}

file_content() { in_container cat "${DB_PROPERTIES}"; }

expected_url_line() { echo "${URL_KEY} = jdbc:postgresql://$1/serverconf"; }

dnf_line() { in_container grep -nF -m1 -- "$1" "${DNF_LOG}" 2>/dev/null | cut -d: -f1; }
dnf_log_has() { [[ -n "$(dnf_line "$1")" ]]; }
dnf_log_lacks() { [[ -z "$(dnf_line "$1")" ]]; }
err_has() { grep -qF -- "$1" "${ERR_FILE}"; }
err_lacks() { ! grep -qF -- "$1" "${ERR_FILE}"; }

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

log_info "Existing serverconf URL with a different host and a password query string, no path"
seed_file root:xroad 640 "${URL_KEY} = jdbc:postgresql://${OTHER_HOST}?user=stub-user&password=${QUERY_SECRET}"
before="$(file_state)"
expect "call exits non-zero" fails call_preseed "${HOST}"
expect "error names the existing host and port" err_has "${OTHER_HOST}"
expect "error names the key" err_has "${URL_KEY}"
expect "error does not print the query string" err_lacks "password"
expect "error does not print the password" err_lacks "${QUERY_SECRET}"
expect "error does not print the user" err_lacks "stub-user"
expect "file unchanged" test "$(file_state)" == "${before}"

log_info "Existing serverconf URL that does not parse, with a password query string"
seed_file root:xroad 640 "${URL_KEY} = not-a-url?password=${QUERY_SECRET}"
before="$(file_state)"
expect "call exits non-zero" fails call_preseed "${HOST}"
expect "error prints no part of the value" err_lacks "not-a-url"
expect "error does not print the password" err_lacks "${QUERY_SECRET}"
expect "error names the key" err_has "${URL_KEY}"
expect "file unchanged" test "$(file_state)" == "${before}"

log_info "Existing serverconf URL with credentials in the host part"
seed_file root:xroad 640 "${URL_KEY} = jdbc:postgresql://stub-user:${QUERY_SECRET}@${OTHER_HOST}/serverconf"
expect "call exits non-zero" fails call_preseed "${HOST}"
expect "error does not print the password" err_lacks "${QUERY_SECRET}"
expect "error names the key" err_has "${URL_KEY}"

for separator in '&' ';' '#'; do
  log_info "Existing serverconf URL with '${separator}' and a password after the port"
  seed_file root:xroad 640 "${URL_KEY} = jdbc:postgresql://${OTHER_HOST}${separator}password=${QUERY_SECRET}"
  before="$(file_state)"
  expect "call exits non-zero" fails call_preseed "${HOST}"
  expect "error does not print the password" err_lacks "${QUERY_SECRET}"
  expect "error names the key" err_has "${URL_KEY}"
  expect "file unchanged" test "$(file_state)" == "${before}"
done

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

log_info "Local type with a host set, no file"
remove_file
expect "call succeeds" call_preseed "${HOST}" local
expect "no file created" test "$(file_state)" == absent

log_info "Local type with a host set, file with another host"
seed_file root:xroad 640 "$(expected_url_line "${OTHER_HOST}")" "${PASSWORD_LINE}"
before="$(file_state)"
expect "call succeeds" call_preseed "${HOST}" local
expect "file unchanged" test "$(file_state)" == "${before}"

log_info "Look-alike lines"
seed_file root:xroad 640 "# $(expected_url_line "${OTHER_HOST}")" "${PASSWORD_LINE}"
original="$(file_content)"
if call_preseed "${HOST}" && [[ "$(file_content)" == "${original}"$'\n'"$(expected_url_line "${HOST}")" ]]; then
  pass "commented URL with another host does not count as an existing URL"
else
  fail "commented URL with another host does not count as an existing URL"
fi

log_info "Install function, remote type"
remove_file
expect "call succeeds" call_install_rhel remote "${HOST}"
expect "the URL exists when the Security Server package is installed" dnf_log_has "${INSTALL_SS} url=present"

log_info "Install function, local type with a host set"
remove_file
expect "call succeeds" call_install_rhel local "${HOST}"
expect "no URL exists when the Security Server package is installed" dnf_log_has "${INSTALL_SS} url=absent"

log_info "Remote database path, RHEL 9, postgresql >= 15 provider visible"
expect "call succeeds" call_configure_db_rhel FAKE_PROVIDER=1
expect "no module stream is enabled" dnf_log_lacks "module enable"
expect "the remote database package is installed" dnf_log_has "${INSTALL_REMOTE}"

log_info "Remote database path, RHEL 9, no provider visible"
expect "call exits non-zero" fails call_configure_db_rhel
expect "error names the command that enables the stream" err_has "${STOP_COMMAND}"
expect "error does not mention the local server" err_lacks "${SERVER_EFFECT_TEXT}"
expect "no module stream is enabled" dnf_log_lacks "module enable"
expect "nothing is installed" dnf_log_lacks "install"

log_info "Remote database path, RHEL 9, no provider visible, postgresql-server installed"
expect "call exits non-zero" fails call_configure_db_rhel FAKE_RPM_INSTALLED=postgresql-server
expect "error names the command that enables the stream" err_has "${STOP_COMMAND}"
expect "error says the stream change also upgrades the local server" err_has "${SERVER_EFFECT_TEXT}"
expect "nothing is installed" dnf_log_lacks "install"

log_info "Remote database path, RHEL 10"
OS_VERSION="10.0"
expect "call succeeds" call_configure_db_rhel
expect "no module stream is enabled" dnf_log_lacks "module enable"
expect "dnf is not asked for a provider" dnf_log_lacks "repoquery"
expect "the remote database package is installed" dnf_log_has "${INSTALL_REMOTE}"
OS_VERSION="9.6"

log_info "Preflight client check, RHEL 9, xroad-database-remote installed, no provider visible"
expect "check reports a problem" fails call_preflight_client FAKE_RPM_INSTALLED=xroad-database-remote
expect "problem names the command that enables the stream" err_has "${STOP_COMMAND}"
expect "problem does not mention the local server" err_lacks "${SERVER_EFFECT_TEXT}"
expect "no module stream is enabled" dnf_log_lacks "module enable"

log_info "Preflight client check, RHEL 9, xroad-database-remote and postgresql-server installed, no provider visible"
expect "check reports a problem" fails call_preflight_client FAKE_RPM_INSTALLED="xroad-database-remote postgresql-server"
expect "problem names the command that enables the stream" err_has "${STOP_COMMAND}"
expect "problem says the stream change also upgrades the local server" err_has "${SERVER_EFFECT_TEXT}"

log_info "Preflight client check, RHEL 9, xroad-database-remote installed, postgresql >= 15 provider visible"
expect "check passes" call_preflight_client FAKE_RPM_INSTALLED=xroad-database-remote FAKE_PROVIDER=1

log_info "Preflight client check, RHEL 9, xroad-database-remote not installed, no provider visible"
expect "check passes" call_preflight_client
expect "dnf is not asked for a provider" dnf_log_lacks "repoquery"

log_info "Preflight client check, RHEL 9, xroad-database-remote installed, dnf prints only a non-version line"
expect "check reports a problem" fails call_preflight_client FAKE_RPM_INSTALLED=xroad-database-remote FAKE_NOISE=1
expect "problem names the command that enables the stream" err_has "${STOP_COMMAND}"

log_info "Preflight client check, RHEL 10, xroad-database-remote installed"
OS_VERSION="10.0"
expect "check passes" call_preflight_client FAKE_RPM_INSTALLED=xroad-database-remote
expect "dnf is not asked for a provider" dnf_log_lacks "repoquery"
OS_VERSION="9.6"

ETC_PROPS="/etc/xroad.properties"
XROAD_PROPS="/etc/xroad/xroad.properties"
MASTER_SECRET="stub-master-secret"
SERVERCONF_SECRET="stub-serverconf-secret"
MASTER_USER_LINE="postgres.connection.user=stub-master"
MASTER_PASSWORD_LINE="postgres.connection.password=${MASTER_SECRET}"
FIX_COMMAND_PATTERN="echo 'xroad-proxy xroad-common/database-host string [^']*' | debconf-set-selections"

# seed_master_db HOSTPORT: db.properties with a serverconf URL on HOSTPORT and a dummy serverconf password.
seed_master_db() {
  seed_file root:xroad 640 "${URL_KEY} = jdbc:postgresql://$1/serverconf" "${PASSWORD_LINE}"
}

# seed_master_case HOSTPORT [ETC_LINE...]: seeds db.properties with a URL on HOSTPORT, an empty
# /etc/xroad/xroad.properties (removed) and /etc/xroad.properties with the given lines.
seed_master_case() {
  local hostport="$1"
  shift
  seed_master_db "${hostport}"
  seed_props "${XROAD_PROPS}"
  seed_props "${ETC_PROPS}" "$@"
}

# call_preflight_ubuntu [NAME=VALUE...]: runs the database host answer check and the master user check in the
# order of the preflight list, on a Debian family host. The reported problems go to ERR_FILE.
# shellcheck disable=SC2120 # the arguments come through expect
call_preflight_ubuntu() {
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    check_db_host_answer
    check_db_master_user
    for failure in ${PREFLIGHT_FAILURES[@]+"${PREFLIGHT_FAILURES[@]}"}; do echo "${failure}" >&2; done
    [[ ${#PREFLIGHT_FAILURES[@]} -eq 0 ]]' OS_FAMILY=debian "$@"
}

# seed_answer VALUE: stores VALUE as the apt answer xroad-common/database-host.
seed_answer() {
  in_container bash -c "export DEBIAN_FRONTEND=noninteractive; echo 'xroad-proxy xroad-common/database-host string $1' | debconf-set-selections"
}

# clear_answer: removes the apt question xroad-common/database-host, so that no answer is stored.
clear_answer() {
  in_container bash -c "export DEBIAN_FRONTEND=noninteractive; echo 'UNREGISTER xroad-common/database-host' | debconf-communicate xroad-proxy >/dev/null 2>&1 || true"
}

# answer_state: the stored answer, or "none" when the question does not exist.
answer_state() {
  in_container bash -c "export DEBIAN_FRONTEND=noninteractive; reply=\$(echo 'GET xroad-common/database-host' | debconf-communicate 2>/dev/null) && echo \"\${reply}\" || echo none"
}

err_line_count() { wc -l <"${ERR_FILE}" | tr -d ' '; }

# no_secrets_in_err: the output holds neither dummy password.
no_secrets_in_err() { err_lacks "${SERVERCONF_SECRET}" && err_lacks "${MASTER_SECRET}"; }

log_info "Preflight master user check, remote host, no properties file"
seed_master_case "db.example.org:5432"
expect "check reports a problem" fails call_preflight_master
expect "problem names the host" err_has "db.example.org"
expect "problem names the effective file" err_has "${ETC_PROPS}"
expect "problem names the user key" err_has "postgres.connection.user"
expect "problem names the password key" err_has "postgres.connection.password"
expect "problem says to run the wizard again" err_has "run the wizard again"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, remote host, empty master password"
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "postgres.connection.password="
expect "check reports a problem" fails call_preflight_master
expect "problem names the effective file" err_has "${ETC_PROPS}"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, remote host, master password set"
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_master

for local_host in "127.0.0.1:5432" "localhost:5432" "[::1]:5432"; do
  log_info "Preflight master user check, loopback host ${local_host}, no master password"
  seed_master_case "${local_host}"
  expect "check passes" call_preflight_master
done

log_info "Preflight master user check, bracketed IPv6 remote host, no master password"
seed_master_case "[2001:db8::1]:5432"
expect "check reports a problem" fails call_preflight_master
expect "problem names the host" err_has "2001:db8::1"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, both properties files, password only in the older path"
seed_master_db "db.example.org:5432"
seed_props "${XROAD_PROPS}" "${MASTER_USER_LINE}"
seed_props "${ETC_PROPS}" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check reports a problem" fails call_preflight_master
expect "problem names the effective file" err_has "${XROAD_PROPS}"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, both properties files, password in the effective file"
seed_master_db "db.example.org:5432"
seed_props "${XROAD_PROPS}" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
seed_props "${ETC_PROPS}"
expect "check passes" call_preflight_master

log_info "Preflight master user check, db.properties missing"
remove_file
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}"
expect "check reports nothing" call_preflight_master
expect "nothing is written to stderr" test ! -s "${ERR_FILE}"

log_info "Preflight master user check, X-Road 7 key without the xroad.db. prefix, remote host, no master password"
seed_file root:xroad 640 "serverconf.hibernate.connection.url = jdbc:postgresql://db.example.org:5432/serverconf" \
  "serverconf.hibernate.connection.password = ${SERVERCONF_SECRET}"
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}"
expect "check reports a problem" fails call_preflight_master
expect "problem names the host" err_has "db.example.org"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, first host of a multi-host URL is a port-less loopback name, another host is remote"
seed_master_case "localhost,db.example.org:5432"
expect "check reports a problem" fails call_preflight_master
expect "problem names the remote host" err_has "db.example.org"
expect "only one problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, host list with a loopback first host and a remote host, no master password"
seed_master_case "localhost:5432,db2.example.org:5432"
expect "check reports a problem" fails call_preflight_master
expect "problem names the remote host" err_has "db2.example.org"
expect "problem names the password key" err_has "postgres.connection.password"
expect "only one problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, host list with a remote first host and a loopback host, no master password"
seed_master_case "db1.example.org:5432,localhost:5432"
expect "check reports a problem" fails call_preflight_master
expect "problem names the remote host" err_has "db1.example.org"
expect "only one problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight master user check, host list with a remote host, master password set"
seed_master_case "localhost:5432,db2.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_master

log_info "Preflight master user check, host list of only loopback hosts, no master password"
seed_master_case "localhost:5432,127.0.0.1:5433"
expect "check passes" call_preflight_master

log_info "Preflight master user check, upper-case LOCALHOST"
seed_master_case "LOCALHOST:5432"
expect "check passes" call_preflight_master

log_info "Preflight master user check, URL is not a jdbc:postgresql:// URL"
seed_file root:xroad 640 "${URL_KEY} = jdbc:mysql://db.example.org:3306/serverconf" "${PASSWORD_LINE}"
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}"
expect "check reports nothing" call_preflight_master

log_info "Preflight master user check, db.properties has no URL key"
seed_file root:xroad 640 "${PASSWORD_LINE}"
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}"
expect "check reports nothing" call_preflight_master

DB_HOST_ANSWER_KEY="xroad-common/database-host"

log_info "Preflight database host answer check, Ubuntu, answer 127.0.0.1:5432 and remote URL host, master user set"
seed_answer "127.0.0.1:5432"
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check reports a problem" fails call_preflight_ubuntu
expect "problem names the stored answer" err_has "127.0.0.1:5432"
expect "problem names the URL database" err_has "db.example.org:5432"
expect "problem names the answer key" err_has "${DB_HOST_ANSWER_KEY}"
expect "problem says the Ubuntu packages use the answer" err_has "Ubuntu packages"
expect "problem gives the fix command" err_has "echo 'xroad-proxy ${DB_HOST_ANSWER_KEY} string db.example.org:5432' | debconf-set-selections"
expect "problem says to fix the answer first" err_has "Fix the answer first"
expect "problem says to run the wizard again" err_has "run the wizard again"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err
expect "the check leaves the answer as it was" test "$(answer_state)" == "0 127.0.0.1:5432"

log_info "Preflight database host answer check, Ubuntu, answer mismatch and no master password"
seed_master_case "db.example.org:5432"
expect "check reports a problem" fails call_preflight_ubuntu
expect "two problems are reported" test "$(err_line_count)" == 2
expect "the answer problem comes first" grep -q "debconf-set-selections" <(head -n 1 "${ERR_FILE}")
expect "the master user problem follows" grep -q "postgres.connection.password" <(tail -n 1 "${ERR_FILE}")
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, the printed fix command is applied, no master password"
seed_answer "127.0.0.1:5432"
seed_master_case "db.example.org:5432"
call_preflight_ubuntu || true
expect "problem does not print a dummy password" no_secrets_in_err
fix_command="$(grep -o "${FIX_COMMAND_PATTERN}" "${ERR_FILE}" | head -n 1)"
expect "a fix command is printed" test -n "${fix_command}"
expect "the fix command succeeds" in_container bash -c "export DEBIAN_FRONTEND=noninteractive; ${fix_command}"
expect "the answer is the URL host" test "$(answer_state)" == "0 db.example.org:5432"
expect "check still reports the master user problem" fails call_preflight_ubuntu
expect "the answer problem is gone" err_lacks "debconf-set-selections"
expect "the master user problem remains" err_has "postgres.connection.password"
expect "only the master user problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, the printed fix command is applied, master user set"
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu

# same_database ANSWER URL_HOSTPORT: stores ANSWER and checks a URL on URL_HOSTPORT with a master password set.
same_database() {
  seed_answer "$1"
  seed_master_case "$2" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
  call_preflight_ubuntu
}

log_info "Preflight database host answer check, Ubuntu, values that name the same database"
expect "127.0.0.1:5432 and localhost:5432 match" same_database "127.0.0.1:5432" "localhost:5432"
expect "[::1]:5432 and LOCALHOST:5432 match" same_database "[::1]:5432" "LOCALHOST:5432"
expect "[::1]:5432 and 127.0.0.2:5432 match" same_database "[::1]:5432" "127.0.0.2:5432"
expect "equal remote values match" same_database "db.example.org:5432" "db.example.org:5432"
expect "URL host without a port counts as port 5432" same_database "db.example.org:5432" "db.example.org"
expect "a later URL host without a port counts as port 5432" same_database "db1.example.org:5432,db2.example.org:5432" "db1.example.org:5432,db2.example.org"
expect "host names match in any case" same_database "DB.Example.ORG:5432" "db.example.org:5432"
expect "bracketed IPv6 answer matches a bracketed URL host without a port" same_database "[2001:db8::1]:5432" "[2001:db8::1]"
expect "a later bracketed IPv6 URL host without a port counts as port 5432" same_database "[2001:db8::1]:5432,[2001:db8::2]:5432" "[2001:db8::1]:5432,[2001:db8::2]"
expect "bracketed IPv6 answer matches the bracketed URL host" same_database "[2001:DB8::1]:5433" "[2001:db8::1]:5433"

log_info "Preflight database host answer check, Ubuntu, values that name different databases"
for pair in "127.0.0.1:5433 localhost:5432" "db.example.org:5432 db.example.org:5433" "db.example.org:5432 other.example.org:5432" \
  "db.example.org:5432 localhost:5432" "db.example.org:5432 other.example.org:5432,db.example.org:5432"; do
  read -r answer url_hostport <<<"${pair}"
  expect "answer ${answer} and URL ${url_hostport} stop" fails same_database "${answer}" "${url_hostport}"
  expect "the problem names the answer and the fix" err_has "debconf-set-selections"
  expect "problem does not print a dummy password" no_secrets_in_err
done

log_info "Preflight database host answer check, Ubuntu, a different port prints the URL port in the fix command"
expect "check reports a problem" fails same_database "db.example.org:5432" "db.example.org:5433"
expect "the fix command names the URL host and port" err_has "string db.example.org:5433' | debconf-set-selections"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, URL host without a port prints port 5432 in the fix command"
expect "check reports a problem" fails same_database "other.example.org:5432" "db.example.org"
expect "the fix command names the URL host with port 5432" err_has "string db.example.org:5432' | debconf-set-selections"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, answer without a port, URL host without a port"
expect "check reports a problem" fails same_database "db.example.org" "db.example.org"
expect "problem names the stored answer" err_has "is db.example.org, which has no port"
expect "problem says the packages need host:port" err_has "need host:port in the answer"
expect "the fix command names the URL host with port 5432" err_has "string db.example.org:5432' | debconf-set-selections"
expect "problem says to run the wizard again" err_has "run the wizard again"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, URL host with an empty port"
expect "answer db.example.org:5432 matches the URL host db.example.org:" same_database "db.example.org:5432" "db.example.org:"
expect "a mismatching answer prints the URL host with port 5432" fails same_database "other.example.org:5432" "db.example.org:"
expect "the fix command names the URL host with port 5432" err_has "string db.example.org:5432' | debconf-set-selections"

log_info "Preflight database host answer check, Ubuntu, answer without a port, URL host with the same port"
expect "check reports a problem" fails same_database "DB.example.org" "db.example.org:5432"
expect "problem says the answer has no port" err_has "which has no port"
expect "the fix command names the URL host and port" err_has "string db.example.org:5432' | debconf-set-selections"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, answer without a port, URL host with another port"
expect "check reports a problem" fails same_database "db.example.org" "db.example.org:5433"
expect "the fix command names the URL host and port" err_has "string db.example.org:5433' | debconf-set-selections"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, IPv6 answers without a port"
for pair in "2001:db8::1 [2001:db8::1]:5432" "[2001:db8::1] [2001:db8::1]:5432" "[2001:db8::1] [2001:db8::1]" "::1 [::1]:5432"; do
  read -r answer url_hostport <<<"${pair}"
  expect "answer ${answer} and URL ${url_hostport} stop" fails same_database "${answer}" "${url_hostport}"
  expect "problem says the answer has no port" err_has "which has no port"
  expect "the fix command names the bracketed URL host with port 5432" err_has "string ${url_hostport%:5432}:5432' | debconf-set-selections"
  expect "only the answer problem is reported" test "$(err_line_count)" == 1
  expect "problem does not print a dummy password" no_secrets_in_err
done

LIST_URL="db1.example.org:5432,db2.example.org:5432"

log_info "Preflight database host answer check, Ubuntu, host lists that name the same databases"
expect "equal lists match" same_database "db1.example.org:5432,db2.example.org:5432" "${LIST_URL}"
expect "a missing port on a later answer entry matches port 5432" same_database "db1.example.org:5432,db2.example.org" "${LIST_URL}"
expect "a missing port on a later URL entry matches port 5432" same_database "${LIST_URL}" "db1.example.org:5432,db2.example.org"
expect "loopback names and host name case match entry by entry" same_database "LOCALHOST:5432,DB2.example.org:5432" "127.0.0.1:5432,db2.example.org:5432"

log_info "Preflight database host answer check, Ubuntu, host lists that name different databases"
for pair in "db2.example.org:5432,db1.example.org:5432 ${LIST_URL}" "127.0.0.1:5432 ${LIST_URL}" \
  "db1.example.org:5432 ${LIST_URL}" "db1.example.org:5432,db2.example.org:5433 ${LIST_URL}" "db1.example.org:5432,db2.example.org:5432,db3.example.org:5432 ${LIST_URL}"; do
  read -r answer url_hostport <<<"${pair}"
  expect "answer ${answer} and URL ${url_hostport} stop" fails same_database "${answer}" "${url_hostport}"
  expect "the fix command names the full URL host list" err_has "string ${LIST_URL}' | debconf-set-selections"
  expect "only the answer problem is reported" test "$(err_line_count)" == 1
  expect "problem does not print a dummy password" no_secrets_in_err
done

log_info "Preflight database host answer check, Ubuntu, list answer and single-host URL"
expect "check reports a problem" fails same_database "${LIST_URL}" "db1.example.org:5432"
expect "the fix command names the single URL host" err_has "string db1.example.org:5432' | debconf-set-selections"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, first host of a list answer without a port"
expect "check reports a problem" fails same_database "db1.example.org,db2.example.org:5432" "${LIST_URL}"
expect "problem says the answer has no port" err_has "which has no port"
expect "the fix command names the full URL host list" err_has "string ${LIST_URL}' | debconf-set-selections"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, URL list whose first host has no port, mismatching answer"
expect "check reports a problem" fails same_database "other.example.org:5432" "db1.example.org,db2.example.org:5433"
expect "the fix command adds port 5432 to the first URL host only" \
  err_has "string db1.example.org:5432,db2.example.org:5433' | debconf-set-selections"
expect "only the answer problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, the printed list fix command is applied"
seed_answer "127.0.0.1:5432"
seed_master_case "${LIST_URL}" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
call_preflight_ubuntu || true
expect "problem does not print a dummy password" no_secrets_in_err
fix_command="$(grep -o "${FIX_COMMAND_PATTERN}" "${ERR_FILE}" | head -n 1)"
expect "a fix command is printed" test -n "${fix_command}"
expect "the fix command succeeds" in_container bash -c "export DEBIAN_FRONTEND=noninteractive; ${fix_command}"
expect "the answer is the full URL host list" test "$(answer_state)" == "0 ${LIST_URL}"
expect "check passes" call_preflight_ubuntu
expect "nothing is written to stderr" test ! -s "${ERR_FILE}"

log_info "Preflight database host answer check, Ubuntu, the printed fix command is applied to an answer without a port"
seed_answer "db.example.org"
seed_master_case "db.example.org:5432"
call_preflight_ubuntu || true
expect "the answer problem is reported" err_has "which has no port"
expect "problem does not print a dummy password" no_secrets_in_err
fix_command="$(grep -o "${FIX_COMMAND_PATTERN}" "${ERR_FILE}" | head -n 1)"
expect "a fix command is printed" test -n "${fix_command}"
expect "the fix command succeeds" in_container bash -c "export DEBIAN_FRONTEND=noninteractive; ${fix_command}"
expect "the answer carries the URL port" test "$(answer_state)" == "0 db.example.org:5432"
expect "check still reports the master user problem" fails call_preflight_ubuntu
expect "the answer problem is gone" err_lacks "debconf-set-selections"
expect "only the master user problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu

log_info "Preflight database host answer check, Ubuntu, no answer stored"
clear_answer
expect "no answer is stored" test "$(answer_state)" == none
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu

log_info "Preflight database host answer check, Ubuntu, empty answer stored, master user set"
seed_answer ""
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu

log_info "Preflight database host answer check, Ubuntu, no answer stored, no master password"
clear_answer
seed_master_case "db.example.org:5432"
expect "check reports a problem" fails call_preflight_ubuntu
expect "only the master user problem is reported" test "$(err_line_count)" == 1
expect "the master user problem is reported" err_has "postgres.connection.password"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, debconf tools absent"
seed_answer "127.0.0.1:5432"
in_container mv /usr/bin/debconf-communicate /usr/bin/debconf-communicate.off
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu
seed_master_case "db.example.org:5432"
expect "check reports the master user problem as before" fails call_preflight_ubuntu
expect "only the master user problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err
in_container mv /usr/bin/debconf-communicate.off /usr/bin/debconf-communicate

log_info "Preflight database host answer check, RHEL, answer and URL name different databases"
seed_answer "127.0.0.1:5432"
seed_master_case "db.example.org:5432" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check passes" call_preflight_ubuntu OS_FAMILY=rhel
seed_master_case "db.example.org:5432"
expect "check reports the master user problem as before" fails call_preflight_ubuntu OS_FAMILY=rhel
expect "only the master user problem is reported" test "$(err_line_count)" == 1
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, URL is not a jdbc:postgresql:// URL"
seed_answer "127.0.0.1:5432"
seed_file root:xroad 640 "${URL_KEY} = jdbc:mysql://db.example.org:3306/serverconf" "${PASSWORD_LINE}"
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}"
expect "check reports nothing" call_preflight_ubuntu

log_info "Preflight database host answer check, Ubuntu, X-Road 7 key without the xroad.db. prefix"
seed_file root:xroad 640 "serverconf.hibernate.connection.url = jdbc:postgresql://db.example.org:5432/serverconf" \
  "serverconf.hibernate.connection.password = ${SERVERCONF_SECRET}"
seed_props "${XROAD_PROPS}"
seed_props "${ETC_PROPS}" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
expect "check reports a problem" fails call_preflight_ubuntu
expect "problem names the stored answer" err_has "127.0.0.1:5432"
expect "problem does not print a dummy password" no_secrets_in_err

log_info "Preflight database host answer check, Ubuntu, db.properties missing"
remove_file
expect "check reports nothing" call_preflight_ubuntu
expect "nothing is written to stderr" test ! -s "${ERR_FILE}"
clear_answer

# url_host_secret_fix SEPARATOR: the serverconf URL host is db.example.org:5432, SEPARATOR and the dummy password;
# the stored answer names another database. The fix command names the URL host only.
url_host_secret_fix() {
  local hostport="db.example.org:5432$1password=${SERVERCONF_SECRET}"
  seed_answer "other.example.org:5432"
  seed_master_case "${hostport}" "${MASTER_USER_LINE}" "${MASTER_PASSWORD_LINE}"
  file_content | grep -qF -- "jdbc:postgresql://${hostport}/serverconf" \
    && ! call_preflight_ubuntu && err_has "string db.example.org:5432' | debconf-set-selections" \
    && err_lacks "${SERVERCONF_SECRET}" && [[ "$(err_line_count)" == 1 ]]
}

log_info "Preflight database host answer check, Ubuntu, the URL host ends at ; & or #"
expect "; ends the host, the fix command has no password" url_host_secret_fix ";"
expect "& ends the host, the fix command has no password" url_host_secret_fix "&"
expect "# ends the host, the fix command has no password" url_host_secret_fix "#"
clear_answer

log_info "Preflight master user check, the URL host ends at ;"
seed_master_case "db.example.org;password=${SERVERCONF_SECRET}"
expect "the seeded URL holds the dummy password" grep -qF "db.example.org;password=" < <(file_content)
expect "check reports a problem" fails call_preflight_master
expect "problem names the remote host only" err_has "database host db.example.org is not on this host"
expect "problem does not print a dummy password" no_secrets_in_err

BACKUP="${DB_PROPERTIES}.bak"
INSTALLER_LOG="/tmp/installer.log"
MIGRATE_OWNER="root:xroad"
MIGRATE_MODE="640"

# call_migrate: runs step 8a (migrate_db_properties.sh) with no backup and an empty installer log. The console
# output goes to ERR_FILE.
call_migrate() {
  in_container rm -f "${BACKUP}" "${INSTALLER_LOG}"
  run_in_container 'source /opt/installer/tasks/migration/migrate_db_properties.sh && migrate_db_properties'
}

installer_log() { in_container cat "${INSTALLER_LOG}" 2>/dev/null; }
log_has() { installer_log | grep -qF -- "$1"; }
log_lacks() { ! log_has "$1"; }
owner_mode() { file_state | cut -d' ' -f1,2; }

# migrate_lines KEY URL: the db.properties of the migrate cases. Every line except KEY has the xroad.db. prefix, and
# the confproxy URL has no port and is not one of the three URLs the step changes.
migrate_lines() {
  printf '%s\n' "# db.properties" "xroad.db.other.key = a ; b # c" \
    "xroad.db.serverconf.hibernate.connection.username = stub-user" \
    "xroad.db.confproxy.hibernate.connection.url = jdbc:postgresql://db.example.org/confproxy" \
    "$1 = $2" "${PASSWORD_LINE}"
}

# seed_migrate KEY URL: seeds db.properties with migrate_lines, owned by MIGRATE_OWNER with mode MIGRATE_MODE.
seed_migrate() {
  local line
  local -a lines=()
  while IFS= read -r line; do lines+=("${line}"); done < <(migrate_lines "$1" "$2")
  seed_file "${MIGRATE_OWNER}" "${MIGRATE_MODE}" "${lines[@]}"
}

# url_becomes URL EXPECTED FIRST_HOST [SEED_KEY [KEY]]: the file seeded with SEED_KEY = URL (default URL_KEY; KEY, by
# default SEED_KEY, is the key after the step) ends with KEY = EXPECTED and every other line as before. The seeded
# file holds URL, owner and mode stay, the backup is the file as seeded, and the output and the installer log name
# KEY and FIRST_HOST and hold no dummy password.
url_becomes() {
  local url="$1" expected="$2" first="$3" seed_key="${4:-${URL_KEY}}" key="${5:-${4:-${URL_KEY}}}" state
  seed_migrate "${seed_key}" "${url}"
  file_content | grep -qxF -- "${seed_key} = ${url}" || return 1
  state="$(owner_mode)"
  call_migrate \
    && [[ "$(file_content)" == "$(migrate_lines "${key}" "${expected}")" ]] \
    && [[ "$(owner_mode)" == "${state}" ]] \
    && [[ "$(in_container cat "${BACKUP}")" == "$(migrate_lines "${seed_key}" "${url}")" ]] \
    && err_has "first database host of ${key}: ${first}" && log_has "first database host of ${key}: ${first}" \
    && no_secrets_in_err && log_lacks "${SERVERCONF_SECRET}"
}

# url_unchanged URL [KEY]: the file seeded with KEY = URL (default URL_KEY) is not changed, no backup is written
# and no port is logged.
url_unchanged() {
  local key="${2:-${URL_KEY}}" state
  seed_migrate "${key}" "$1"
  state="$(file_state)"
  call_migrate && [[ "$(file_state)" == "${state}" ]] && ! in_container test -e "${BACKUP}" \
    && log_has "nothing to do" && log_lacks "Added the default port"
}

# state_is STATE: db.properties has the file_state STATE and there is no backup.
state_is() { [[ "$(file_state)" == "$1" ]] && ! in_container test -e "${BACKUP}"; }

# second_run_changes_nothing URL: after one step on the file seeded with URL, a second step changes nothing.
second_run_changes_nothing() {
  local state
  seed_migrate "${URL_KEY}" "$1"
  call_migrate && in_container test -e "${BACKUP}" || return 1
  state="$(file_state)"
  call_migrate && [[ "$(file_state)" == "${state}" ]] && ! in_container test -e "${BACKUP}" \
    && log_lacks "Added the default port"
}

log_info "Migrate db.properties, a port-less single host in each of the three URLs"
for database in serverconf messagelog op-monitor; do
  expect "${database} gets port 5432 on the first host" url_becomes "jdbc:postgresql://db.example.org/${database}" \
    "jdbc:postgresql://db.example.org:5432/${database}" "db.example.org:5432" "xroad.db.${database}.hibernate.connection.url"
done

log_info "Migrate db.properties, X-Road 7 keys get the prefix and the port in one run"
for database in serverconf messagelog op-monitor; do
  expect "${database} gets the prefix and port 5432" url_becomes "jdbc:postgresql://db.example.org/${database}" \
    "jdbc:postgresql://db.example.org:5432/${database}" "db.example.org:5432" "${database}.hibernate.connection.url" \
    "xroad.db.${database}.hibernate.connection.url"
done

log_info "Migrate db.properties, host lists"
expect "only a port-less first host gets port 5432, the rest is kept" url_becomes \
  "jdbc:postgresql://db1.example.org,db2.example.org:5433/serverconf?targetServerType=primary" \
  "jdbc:postgresql://db1.example.org:5432,db2.example.org:5433/serverconf?targetServerType=primary" "db1.example.org:5432"
expect "a later entry without a port is not changed" url_unchanged "jdbc:postgresql://db1.example.org:5432,db2.example.org/serverconf"
expect "a first host with a port is not changed" url_unchanged "jdbc:postgresql://db1.example.org:5433,db2.example.org:5432/serverconf"
expect "a single host with a port is not changed" url_unchanged "jdbc:postgresql://db.example.org:5433/serverconf"

log_info "Migrate db.properties, empty port and bracketed IPv6"
expect "an empty port gets 5432" url_becomes "jdbc:postgresql://db.example.org:/serverconf" \
  "jdbc:postgresql://db.example.org:5432/serverconf" "db.example.org:5432"
expect "[2001:db8::1] gets port 5432" url_becomes "jdbc:postgresql://[2001:db8::1]/serverconf" \
  "jdbc:postgresql://[2001:db8::1]:5432/serverconf" "[2001:db8::1]:5432"
expect "[2001:db8::1]: gets port 5432" url_becomes "jdbc:postgresql://[2001:db8::1]:/serverconf" \
  "jdbc:postgresql://[2001:db8::1]:5432/serverconf" "[2001:db8::1]:5432"
expect "[2001:db8::1]:5432 is not changed" url_unchanged "jdbc:postgresql://[2001:db8::1]:5432/serverconf"
expect "a host without a path gets port 5432" url_becomes "jdbc:postgresql://db.example.org" \
  "jdbc:postgresql://db.example.org:5432" "db.example.org:5432"

log_info "Migrate db.properties, path, options and a password in the URL are kept and not printed"
expect "path and options are kept, the log names only the host" url_becomes \
  "jdbc:postgresql://db.example.org/stubpath?targetServerType=primary" \
  "jdbc:postgresql://db.example.org:5432/stubpath?targetServerType=primary" "db.example.org:5432"
expect "the log holds no path and no options" log_lacks "stubpath"
expect "the output holds no options" err_lacks "targetServerType"
expect "?password= is kept and not printed" url_becomes "jdbc:postgresql://db.example.org/serverconf?password=${SERVERCONF_SECRET}" \
  "jdbc:postgresql://db.example.org:5432/serverconf?password=${SERVERCONF_SECRET}" "db.example.org:5432"
expect "&PASSWORD= is kept and not printed" url_becomes \
  "jdbc:postgresql://db.example.org/serverconf?user=stub-user&PASSWORD=${SERVERCONF_SECRET}" \
  "jdbc:postgresql://db.example.org:5432/serverconf?user=stub-user&PASSWORD=${SERVERCONF_SECRET}" "db.example.org:5432"
expect ";password= is kept and not printed" url_becomes "jdbc:postgresql://db.example.org;password=${SERVERCONF_SECRET}" \
  "jdbc:postgresql://db.example.org:5432;password=${SERVERCONF_SECRET}" "db.example.org:5432"
expect "a password after a host list is kept and not printed" url_becomes \
  "jdbc:postgresql://db1.example.org,db2.example.org:5432/serverconf?password=${SERVERCONF_SECRET}" \
  "jdbc:postgresql://db1.example.org:5432,db2.example.org:5432/serverconf?password=${SERVERCONF_SECRET}" "db1.example.org:5432"

log_info "Migrate db.properties, owner and mode"
MIGRATE_OWNER="xroad:xroad"
MIGRATE_MODE="600"
expect "owner xroad:xroad and mode 600 stay" url_becomes "jdbc:postgresql://db.example.org/serverconf" \
  "jdbc:postgresql://db.example.org:5432/serverconf" "db.example.org:5432"
MIGRATE_OWNER="root:xroad"
MIGRATE_MODE="640"

log_info "Migrate db.properties, a second run"
expect "a port-less URL changes once" second_run_changes_nothing "jdbc:postgresql://db.example.org/serverconf"
expect "a host list changes once" second_run_changes_nothing "jdbc:postgresql://db1.example.org,db2.example.org:5432/serverconf"

log_info "Migrate db.properties, nothing to change"
expect "a URL with a port is not changed" url_unchanged "jdbc:postgresql://db.example.org:5432/serverconf"
expect "a mysql URL is not changed" url_unchanged "jdbc:mysql://db.example.org/serverconf"
expect "a value that is no URL is not changed" url_unchanged "db.example.org/messagelog" "xroad.db.messagelog.hibernate.connection.url"
seed_file "${MIGRATE_OWNER}" "${MIGRATE_MODE}" "${PASSWORD_LINE}"
state="$(file_state)"
expect "a file without a URL key is not changed" call_migrate
expect "the file is as seeded and no backup is written" state_is "${state}"
remove_file
expect "a missing file is skipped" call_migrate
expect "no file is created" test "$(file_state)" == absent

log_info "Wiring: upgrade preflight list"
expect "PREFLIGHT_CHECKS registers the PostgreSQL client check for the packages phase" \
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    printf "%s\n" "${PREFLIGHT_CHECKS[@]}" | grep -qx "check_postgresql_client:packages"'
expect "PREFLIGHT_CHECKS registers the database master user check for the packages phase" \
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    printf "%s\n" "${PREFLIGHT_CHECKS[@]}" | grep -qx "check_db_master_user:packages"'
expect "PREFLIGHT_CHECKS registers the database host answer check for the packages phase, before the master user check" \
  run_in_container 'source /opt/installer/tasks/migration/preflight_checks.sh
    [[ "${PREFLIGHT_CHECKS[*]}" == *"check_db_host_answer:packages check_db_master_user:packages"* ]]'

log_info "Wiring: installer call of the Security Server installation task"
install_call="$(sed -n '/if ! XROAD_SS_PACKAGE=/,/tasks\/install_security_server\.sh"/p' "${INSTALLER_DIR}/xroad-installer.sh")"
expect "the call block is found" test -n "${install_call}"
expect "the call passes XROAD_DB_TYPE" grep -qF 'XROAD_DB_TYPE="$XROAD_DB_TYPE"' <<<"${install_call}"
expect "the call passes XROAD_MESSAGELOG_DB_HOST_PORT" \
  grep -qF 'XROAD_MESSAGELOG_DB_HOST_PORT="$XROAD_MESSAGELOG_DB_HOST_PORT"' <<<"${install_call}"

log_info "Ubuntu install: message log database host preseed"
expect "a set value is preseeded" call_install_ubuntu "${HOST}"
expect "the debconf stand-in ran" debconf_log_has "xroad-common/username"
expect "the value is preseeded for the message log host question" \
  debconf_log_has "xroad-proxy xroad-proxy/messagelog-database-host string ${HOST}"
expect "an empty value is not preseeded" call_install_ubuntu ""
expect "the debconf stand-in ran again" debconf_log_has "xroad-common/username"
expect "the message log host question is not preseeded" debconf_log_lacks "xroad-proxy/messagelog-database-host"

log_info "set_secret_prop: the package copy and the installer copy are the same"
expect "the package copy is found" test -n "$(set_secret_prop_body "${PACKAGE_SETUP_DB}")"
expect "the bodies are equal" \
  test "$(set_secret_prop_body "${PACKAGE_SETUP_DB}")" == "$(set_secret_prop_body "${INSTALLER_DIR}/lib/common.sh")"

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
