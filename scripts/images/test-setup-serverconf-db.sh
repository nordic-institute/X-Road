#!/usr/bin/env bash
# Container test for the serverconf and messagelog database setup scripts of the Security Server.
#
# Runs the real setup_serverconf_db.sh, setup_messagelog_db.sh and _setup_db.sh (mounted read-only from this checkout) in a Linux
# container with real crudini, once per case. psql, su and liquibase.sh are stubs that record their calls
# and answer as a database that accepts the login. A case is the node.ini type, the content of
# /etc/xroad/db.properties and the installer answer (first argument of the script). The checks read the
# resulting db.properties, the recorded calls and the exit status. Passwords in the cases are stub values.
#
# Usage: ./test-setup-serverconf-db.sh [image]
#   image defaults to ${SETUP_SERVERCONF_DB_TEST_IMAGE:-ubuntu:24.04}

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"
source "${ROOT_DIR}/scripts/lib/test-helpers.sh"

IMAGE="${1:-${SETUP_SERVERCONF_DB_TEST_IMAGE:-ubuntu:24.04}}"
PACKAGE_SOURCES="${PACKAGE_SOURCES:-${ROOT_DIR}/deployment/native-packages/src/xroad/common}"
LIB_SCRIPT="${PACKAGE_SOURCES}/base/usr/share/xroad/scripts/_setup_db.sh"
SETUP_SCRIPT_SOURCE="${PACKAGE_SOURCES}/proxy/usr/share/xroad/scripts/setup_serverconf_db.sh"
CONTAINER="setup-serverconf-db-test-$$"
WORK_DIR="$(mktemp -d)"
ERR_FILE="${WORK_DIR}/setup.err"

MESSAGELOG_SCRIPT_SOURCE="${PACKAGE_SOURCES}/proxy/usr/share/xroad/scripts/setup_messagelog_db.sh"
SETUP_SCRIPT=/usr/share/xroad/scripts/setup_serverconf_db.sh
MESSAGELOG_SCRIPT=/usr/share/xroad/scripts/setup_messagelog_db.sh
ML_URL_KEY="xroad.db.messagelog.hibernate.connection.url"
DB_PROPERTIES=/etc/xroad/db.properties
NODE_INI=/etc/xroad/conf.d/node.ini
CALLS=/var/log/stub-calls
CRUDINI_ARGS=/var/log/crudini-args
ROOT_PROPERTIES=/etc/xroad.properties
PARITY_COPY=/etc/xroad/parity-copy.properties
LOGIN_OK=/tmp/login-ok
NO_BOOTSTRAP=/tmp/no-bootstrap

URL_KEY="xroad.db.serverconf.hibernate.connection.url"
USER_KEY="xroad.db.serverconf.hibernate.connection.username"
PASSWORD_KEY="xroad.db.serverconf.hibernate.connection.password"
DIALECT_KEY="xroad.db.serverconf.hibernate.dialect"
DIALECT="org.hibernate.dialect.PostgreSQLDialect"
REMOTE_HOST="db.example.test"
MULTI_URL="jdbc:postgresql://db1.example.test:5432,db2.example.test:5432/serverconf?targetServerType=primary"

SPECIAL_PASSWORD="-s;p#c=%\$h\\q\"u'o t:[x]-rt"
SPECIAL_ADMIN_PASSWORD="--a;d#m=%\$i\\n\"u'o t:[y]-rt"
TAB_PASSWORD="tab"$'\t'"inside-rt"
NO_BREAK_SPACE=$'\xc2\xa0'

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

# The stub psql accepts the login once ${LOGIN_OK} exists. The stub su stands for the local postgres
# superuser: it consumes the bootstrap SQL and makes the login work, unless ${NO_BOOTSTRAP} exists.
install_stubs() {
  in_container bash -ec "
    mkdir -p /usr/share/xroad/db
    touch /usr/share/xroad/db/bootstrap-roles.sql /usr/share/xroad/db/bootstrap-schema.sql
    cat >/usr/local/bin/psql <<'STUB'
#!/bin/sh
echo \"psql \$*\" >>${CALLS}
case \"\$*\" in *server_version_num*) echo 160000; exit 0;; esac
[ -e ${LOGIN_OK} ]
STUB
    cat >/usr/local/bin/su <<'STUB'
#!/bin/sh
echo \"su \$*\" >>${CALLS}
case \"\$*\" in *server_version_num*) echo 160000; exit 0;; esac
cat >/dev/null
[ -e ${NO_BOOTSTRAP} ] || touch ${LOGIN_OK}
STUB
    cat >/usr/share/xroad/db/liquibase.sh <<'STUB'
#!/bin/sh
echo \"liquibase \$*\" >>${CALLS}
STUB
    chmod 755 /usr/local/bin/psql /usr/local/bin/su /usr/share/xroad/db/liquibase.sh" >/dev/null
}

start_container() {
  docker run -d --name "${CONTAINER}" \
    -v "${LIB_SCRIPT}:/usr/share/xroad/scripts/_setup_db.sh:ro" \
    -v "${SETUP_SCRIPT_SOURCE}:${SETUP_SCRIPT}:ro" \
    -v "${MESSAGELOG_SCRIPT_SOURCE}:${MESSAGELOG_SCRIPT}:ro" \
    --entrypoint sleep "${IMAGE}" infinity >/dev/null || exit 1
  in_container bash -ec '
    export DEBIAN_FRONTEND=noninteractive
    apt-get update -qq
    apt-get install -y -qq crudini >/dev/null
    mv /usr/bin/crudini /usr/bin/crudini.real
    useradd --system xroad
    mkdir -p /etc/xroad/conf.d' >/dev/null || { log_error "Container set-up failed"; exit 1; }
  write_crudini_recorder
  docker cp "${WORK_DIR}/crudini-recorder" "${CONTAINER}:/usr/bin/crudini" &&
    in_container chmod 755 /usr/bin/crudini || { log_error "Recorder set-up failed"; exit 1; }
  install_stubs || { log_error "Stub set-up failed"; exit 1; }
}

# The crudini stand-in appends the operating-system command line of its own process to ${CRUDINI_ARGS}, read from
# /proc, then runs the real crudini in the same process. A caller that builds the arguments in memory, as
# set_secret_prop does, therefore leaves no value in the record, while a call that passes the value as an argument does.
write_crudini_recorder() {
  cat >"${WORK_DIR}/crudini-recorder" <<STUB
#!/usr/bin/python3
import runpy
with open("/proc/self/cmdline", "rb") as cmdline:
    command_line = cmdline.read().rstrip(b"\0").replace(b"\0", b" ")
with open("${CRUDINI_ARGS}", "ab") as log:
    log.write(command_line + b"\n")
runpy.run_path("/usr/bin/crudini.real", run_name="__main__")
STUB
}

# new_case NODE_TYPE|none: clears the state of the previous case and sets the node.ini type.
new_case() {
  in_container rm -f "${DB_PROPERTIES}" /etc/xroad/xroad.properties /etc/xroad.properties "${NODE_INI}" \
    "${CALLS}" "${CRUDINI_ARGS}" "${LOGIN_OK}" "${NO_BOOTSTRAP}"
  if [[ "$1" != none ]]; then
    in_container crudini --set "${NODE_INI}" node type "$1"
  fi
  : >"${ERR_FILE}"
}

# put_db_properties LINE...: an existing db.properties with the given lines, owned by xroad, mode 640.
put_db_properties() {
  printf '%s\n' "$@" | docker exec -i "${CONTAINER}" sh -c "cat > ${DB_PROPERTIES}"
  in_container chown xroad:xroad "${DB_PROPERTIES}"
  in_container chmod 640 "${DB_PROPERTIES}"
}

# The database and the runtime role exist: the login check of the setup script passes.
login_works() { in_container touch "${LOGIN_OK}"; }

# run_setup [ANSWER]: runs the setup script as root with the installer answer as first argument, once.
run_setup() {
  docker exec "${CONTAINER}" bash "${SETUP_SCRIPT}" "${1:-}" 2>"${ERR_FILE}" >/dev/null
  RC=$?
}

# run_set_secret_prop LOCALE KEY VALUE: calls set_secret_prop of the library script on db.properties, in the locale.
run_set_secret_prop() {
  docker exec -e LC_ALL="$1" "${CONTAINER}" bash -c 'source /usr/share/xroad/scripts/_setup_db.sh; set_secret_prop "$@"' \
    _ "${DB_PROPERTIES}" "$2" "$3" 2>"${ERR_FILE}" >/dev/null
  RC=$?
}

# run_crudini_set_reference LOCALE KEY VALUE: crudini --set --inplace -- on ${PARITY_COPY}, without the recorder.
run_crudini_set_reference() {
  docker exec -e LC_ALL="$1" "${CONTAINER}" /usr/bin/crudini.real --set --inplace -- "${PARITY_COPY}" '' "$2" "$3" \
    2>/dev/null >/dev/null
  REFERENCE_RC=$?
}

# run_messagelog [ANSWER] [ENV_ANSWER]: runs the messagelog setup script as root with the answer as first
# argument (Debian family) and ENV_ANSWER as XROAD_MESSAGELOG_DB_HOST_PORT (RPM), once.
run_messagelog() {
  docker exec -e "XROAD_MESSAGELOG_DB_HOST_PORT=${2:-}" "${CONTAINER}" bash "${MESSAGELOG_SCRIPT}" "${1:-}" \
    2>"${ERR_FILE}" >/dev/null
  RC=$?
}

prop() { in_container crudini --get "${DB_PROPERTIES}" '' "$1" 2>/dev/null; }
prop_is() { [[ "$(prop "$1")" == "$2" ]]; }
prop_present() { prop "$1" >/dev/null; }
calls() { in_container cat "${CALLS}" 2>/dev/null; }
calls_have() { calls | grep -qE -- "$1"; }
calls_have_text() { calls | grep -qF -- "$1"; }
calls_lack() { ! calls_have "$1"; }
no_calls() { [[ -z "$(calls)" ]]; }
exit_ok() { [[ "${RC}" -eq 0 ]]; }
exit_failed() { [[ "${RC}" -ne 0 ]]; }
file_has_line() { in_container grep -qFx -- "$1" "$2"; }
no_world_read() {
  local mode
  mode="$(in_container stat -c %a "${DB_PROPERTIES}")" || return 1
  [[ $((8#${mode} & 4)) -eq 0 ]]
}
only_one_line() { [[ "$(in_container grep -c . "${DB_PROPERTIES}")" -eq 1 ]]; }
admin_password_stored() { in_container crudini --get /etc/xroad.properties '' serverconf.database.admin_password >/dev/null; }
root_prop() { in_container crudini --get "${ROOT_PROPERTIES}" '' "$1" 2>/dev/null; }
root_prop_is() { [[ "$(root_prop "$1")" == "$2" ]]; }
crudini_writes_recorded() { in_container grep -qF -e "${PASSWORD_KEY}" "${CRUDINI_ARGS}"; }
stored_like_crudini_set() { [[ "${RC}" -eq 0 && "${REFERENCE_RC}" -eq 0 ]] && in_container cmp -s "${DB_PROPERTIES}" "${PARITY_COPY}"; }
file_holds_text() { in_container grep -qF -e "$1" "${DB_PROPERTIES}"; }
secret_not_on_crudini_command_line() { [[ -n "$1" ]] && ! in_container grep -qF -e "$1" "${CRUDINI_ARGS}"; }
secret_not_in_calls() { [[ -n "$1" ]] && ! calls_have_text "$1"; }
db_properties_hash() { in_container sha256sum "${DB_PROPERTIES}"; }
same_hash() { [[ -n "$1" && "$1" == "$2" ]]; }

if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
  docker pull "${IMAGE}" >/dev/null || { log_error "Image ${IMAGE} not available"; exit 1; }
fi
log_info "Image: ${IMAGE}"
start_container

log_info "Stored URL wins over the installer answer"
new_case none
put_db_properties "${URL_KEY}=jdbc:postgresql://127.0.0.1:5433/serverconf" "${USER_KEY}=serverconf" "${PASSWORD_KEY}=stub-serverconf"
login_works
run_setup 127.0.0.1:5432
check "stored port 5433 case exits 0" exit_ok
check "stored port 5433 is kept" prop_is "${URL_KEY}" "jdbc:postgresql://127.0.0.1:5433/serverconf"
check "stored port 5433 is the port psql connects to" calls_have 'psql -h 127.0.0.1 -p 5433 '
check "port 5432 is never used" calls_lack ' -p 5432 '

new_case none
put_db_properties "${URL_KEY}=jdbc:postgresql://${REMOTE_HOST}:5432/serverconf" "${USER_KEY}=serverconf" "${PASSWORD_KEY}=stub-serverconf"
login_works
run_setup 127.0.0.1:5432
check "stored remote host case exits 0" exit_ok
check "stored remote host is kept" prop_is "${URL_KEY}" "jdbc:postgresql://${REMOTE_HOST}:5432/serverconf"
check "stored remote host is the host psql connects to" calls_have "psql -h ${REMOTE_HOST} -p 5432 "
check "local host is never used" calls_lack 'psql -h 127.0.0.1 '

new_case none
put_db_properties "${URL_KEY}=${MULTI_URL}" "${USER_KEY}=serverconf" "${PASSWORD_KEY}=stub-serverconf"
login_works
run_setup 127.0.0.1:5432
check "multi-host URL case exits 0" exit_ok
check "multi-host URL is kept unchanged" prop_is "${URL_KEY}" "${MULTI_URL}"
check "multi-host URL is the URL Liquibase gets" calls_have_text "--url=${MULTI_URL}&currentSchema="

log_info "Fresh install: the installer answer seeds the host"
new_case none
run_setup "${REMOTE_HOST}:5433"
check "fresh install with an answer exits 0" exit_ok
check "fresh install takes the host from the answer" prop_is "${URL_KEY}" "jdbc:postgresql://${REMOTE_HOST}:5433/serverconf"

new_case none
run_setup
check "fresh install without an answer exits 0" exit_ok
check "fresh install without an answer uses 127.0.0.1:5432" prop_is "${URL_KEY}" "jdbc:postgresql://127.0.0.1:5432/serverconf"

log_info "Cluster secondary: dialect only"
for node_type in secondary slave; do
  new_case "${node_type}"
  run_setup "${REMOTE_HOST}:5432"
  check "${node_type} without db.properties exits 0" exit_ok
  check "${node_type} without db.properties gets the dialect" prop_is "${DIALECT_KEY}" "${DIALECT}"
  check "${node_type} without db.properties makes no psql, su or Liquibase call" no_calls
  check "${node_type} without db.properties leaves no world-readable file" no_world_read
  check "${node_type} without db.properties writes no other key" only_one_line

  new_case "${node_type}"
  put_db_properties "# kept comment" "${URL_KEY}=${MULTI_URL}" "xroad.db.other.hibernate.connection.url=jdbc:postgresql://other.example.test:5432/other"
  run_setup "${REMOTE_HOST}:5432"
  check "${node_type} with db.properties exits 0" exit_ok
  check "${node_type} with db.properties gets the dialect" prop_is "${DIALECT_KEY}" "${DIALECT}"
  check "${node_type} with db.properties makes no psql, su or Liquibase call" no_calls
  check "${node_type} keeps the stored URL" prop_is "${URL_KEY}" "${MULTI_URL}"
  check "${node_type} keeps the comment line" file_has_line "# kept comment" "${DB_PROPERTIES}"
  check "${node_type} keeps the key of another database" file_has_line \
    "xroad.db.other.hibernate.connection.url=jdbc:postgresql://other.example.test:5432/other" "${DB_PROPERTIES}"
done

log_info "Primary, master and no node type: credentials, Liquibase and login check"
for node_type in primary master none; do
  new_case "${node_type}"
  run_setup
  check "${node_type} fresh setup exits 0" exit_ok
  check "${node_type} fresh setup creates the database through the local superuser" calls_have '^su .*psql '
  check "${node_type} fresh setup stores the runtime role" prop_is "${USER_KEY}" serverconf
  check "${node_type} fresh setup stores a runtime password" prop_present "${PASSWORD_KEY}"
  check "${node_type} fresh setup stores the admin credentials" admin_password_stored
  check "${node_type} fresh setup checks the login as the runtime role" calls_have 'psql -h 127.0.0.1 -p 5432 .* -c \\q'
  check "${node_type} fresh setup runs the serverconf Liquibase changelog" calls_have '^liquibase --changelog=serverconf .*--contexts=admin'
  check "${node_type} fresh setup writes the dialect" prop_is "${DIALECT_KEY}" "${DIALECT}"
done

new_case primary
in_container touch "${NO_BOOTSTRAP}"
run_setup
check "a failed login after the setup stops with an error" exit_failed
check "a failed login after the setup runs no Liquibase" calls_lack '^liquibase '

log_info "Re-run and keys the script does not own"
new_case primary
put_db_properties "# kept comment" "xroad.db.other.hibernate.connection.url=jdbc:postgresql://other.example.test:5432/other"
run_setup
first_hash="$(db_properties_hash)"
run_setup
second_hash="$(db_properties_hash)"
check "a second run exits 0" exit_ok
check "a second run leaves db.properties byte-identical" same_hash "${first_hash}" "${second_hash}"
check "primary keeps the comment line" file_has_line "# kept comment" "${DB_PROPERTIES}"
check "primary keeps the key of another database" file_has_line \
  "xroad.db.other.hibernate.connection.url=jdbc:postgresql://other.example.test:5432/other" "${DB_PROPERTIES}"

new_case secondary
run_setup
first_hash="$(db_properties_hash)"
run_setup
second_hash="$(db_properties_hash)"
check "a second run on a secondary leaves db.properties byte-identical" same_hash "${first_hash}" "${second_hash}"

ML_REMOTE_SERVERCONF=("${URL_KEY}=jdbc:postgresql://${REMOTE_HOST}:5432/serverconf" "${USER_KEY}=serverconf" "${PASSWORD_KEY}=stub-serverconf")
ML_LOCAL_URL="jdbc:postgresql://127.0.0.1:5432/messagelog"
ML_REMOTE_URL="jdbc:postgresql://${REMOTE_HOST}:5432/messagelog"

log_info "Messagelog host: no answer follows the serverconf host"
new_case none
put_db_properties "${ML_REMOTE_SERVERCONF[@]}"
run_messagelog
check "messagelog without an answer exits 0" exit_ok
check "messagelog without an answer follows the remote serverconf host" prop_is "${ML_URL_KEY}" "${ML_REMOTE_URL}"

new_case none
run_messagelog
check "messagelog without an answer and without serverconf URL exits 0" exit_ok
check "messagelog without an answer and without serverconf URL uses 127.0.0.1:5432" prop_is "${ML_URL_KEY}" "${ML_LOCAL_URL}"

log_info "Messagelog host: an explicit local answer keeps messagelog local"
new_case secondary
put_db_properties "${ML_REMOTE_SERVERCONF[@]}"
run_messagelog 127.0.0.1:5432
check "messagelog with a local answer exits 0" exit_ok
check "messagelog with a local answer stays on 127.0.0.1" prop_is "${ML_URL_KEY}" "${ML_LOCAL_URL}"
check "messagelog with a local answer never connects to the serverconf host" calls_lack "-h ${REMOTE_HOST}"
check "serverconf URL is left unchanged" prop_is "${URL_KEY}" "jdbc:postgresql://${REMOTE_HOST}:5432/serverconf"

log_info "Messagelog host: the RPM environment variable has the same meaning"
new_case none
put_db_properties "${ML_REMOTE_SERVERCONF[@]}"
run_messagelog "" 127.0.0.1:5432
check "messagelog with the environment variable exits 0" exit_ok
check "messagelog with the environment variable stays on 127.0.0.1" prop_is "${ML_URL_KEY}" "${ML_LOCAL_URL}"
check "messagelog with the environment variable never connects to the serverconf host" calls_lack "-h ${REMOTE_HOST}"

log_info "Messagelog host: an existing messagelog URL is kept"
for answer in "" "${REMOTE_HOST}:5432" 127.0.0.1:5432; do
  new_case none
  put_db_properties "${ML_REMOTE_SERVERCONF[@]}" "${ML_URL_KEY}=jdbc:postgresql://127.0.0.1:5433/messagelog" \
    "xroad.db.messagelog.hibernate.connection.username=messagelog" "xroad.db.messagelog.hibernate.connection.password=stub-messagelog"
  login_works
  run_messagelog "${answer}"
  check "existing messagelog URL with answer '${answer}' exits 0" exit_ok
  check "existing messagelog URL with answer '${answer}' is kept" prop_is "${ML_URL_KEY}" "jdbc:postgresql://127.0.0.1:5433/messagelog"
done

log_info "Messagelog host: re-run"
new_case none
put_db_properties "${ML_REMOTE_SERVERCONF[@]}"
run_messagelog 127.0.0.1:5432
first_hash="$(db_properties_hash)"
run_messagelog 127.0.0.1:5432
second_hash="$(db_properties_hash)"
check "a second messagelog run exits 0" exit_ok
check "a second messagelog run leaves db.properties byte-identical" same_hash "${first_hash}" "${second_hash}"
check "a second messagelog run keeps the messagelog URL" prop_is "${ML_URL_KEY}" "${ML_LOCAL_URL}"

log_info "Passwords stay off command lines"
new_case primary
run_setup
runtime_password="$(prop "${PASSWORD_KEY}")"
admin_password="$(root_prop serverconf.database.admin_password)"
check "a fresh serverconf setup records the crudini process that writes the runtime password" crudini_writes_recorded
check "a fresh serverconf setup puts the runtime password on no crudini command line" secret_not_on_crudini_command_line "${runtime_password}"
check "a fresh serverconf setup puts the admin password on no crudini command line" secret_not_on_crudini_command_line "${admin_password}"
check "a fresh serverconf setup puts no password on the su or psql command line" secret_not_in_calls "${admin_password}"

new_case none
run_messagelog
runtime_password="$(prop xroad.db.messagelog.hibernate.connection.password)"
admin_password="$(root_prop messagelog.database.admin_password)"
check "a fresh messagelog setup puts the runtime password on no crudini command line" secret_not_on_crudini_command_line "${runtime_password}"
check "a fresh messagelog setup puts the admin password on no crudini command line" secret_not_on_crudini_command_line "${admin_password}"

log_info "Passwords with special characters are stored unchanged"
new_case primary
put_db_properties "${PASSWORD_KEY}=${SPECIAL_PASSWORD}"
printf '%s\n' "serverconf.database.admin_password=${SPECIAL_ADMIN_PASSWORD}" | docker exec -i "${CONTAINER}" sh -c "cat > ${ROOT_PROPERTIES}"
run_setup
check "setup with special passwords exits 0" exit_ok
check "setup with special passwords creates the database, so it writes the admin password" calls_have '^su .*psql '
check "setup keeps the special runtime password" prop_is "${PASSWORD_KEY}" "${SPECIAL_PASSWORD}"
check "setup keeps the special admin password" root_prop_is serverconf.database.admin_password "${SPECIAL_ADMIN_PASSWORD}"
check "the special runtime password is on no crudini command line" secret_not_on_crudini_command_line "${SPECIAL_PASSWORD}"
check "the special admin password is on no crudini command line" secret_not_on_crudini_command_line "${SPECIAL_ADMIN_PASSWORD}"
check "the special passwords are on no su or psql command line" secret_not_in_calls "${SPECIAL_ADMIN_PASSWORD}"
first_hash="$(db_properties_hash)"
run_setup
check "a second setup with special passwords leaves db.properties byte-identical" same_hash "${first_hash}" "$(db_properties_hash)"

log_info "A stored password with a tab inside is written again unchanged"
new_case primary
put_db_properties "${PASSWORD_KEY}=${TAB_PASSWORD}"
login_works
run_setup
check "setup with a tab inside the stored password exits 0" exit_ok
check "setup keeps the stored password with a tab inside" prop_is "${PASSWORD_KEY}" "${TAB_PASSWORD}"

log_info "Passwords with edge whitespace, whitespace before a semicolon, an inner CR or a leading double dash are stored with the bytes of crudini --set"
parity_labels=("a leading space" "a trailing space" "a trailing tab" "a trailing no-break space" "a space before a semicolon" "an inner CR" "a leading double dash")
parity_tokens=(edge-lead-pw edge-trail-pw edge-tab-pw edge-nbsp-pw edge-semi-pw edge-cr-pw edge-dd-pw)
parity_values=(" edge-lead-pw" "edge-trail-pw " $'edge-tab-pw\t' "edge-nbsp-pw${NO_BREAK_SPACE}" "edge-semi-pw ;b" $'edge-cr-pw\rin' "--edge-dd-pw;x")
for locale in C C.UTF-8; do
  for index in "${!parity_values[@]}"; do
    value="${parity_values[index]}"
    new_case primary
    put_db_properties "# kept comment" "${PASSWORD_KEY}=old-pw" "other.key=1"
    in_container cp -p "${DB_PROPERTIES}" "${PARITY_COPY}"
    run_crudini_set_reference "${locale}" "${PASSWORD_KEY}" "${value}"
    run_set_secret_prop "${locale}" "${PASSWORD_KEY}" "${value}"
    check "${parity_labels[index]} is stored with the bytes of crudini --set in the ${locale} locale" stored_like_crudini_set
    check "${parity_labels[index]} replaces the old password in the ${locale} locale" file_holds_text "${parity_tokens[index]}"
    check "${parity_labels[index]} keeps db.properties readable by the xroad group only in the ${locale} locale" \
      [ "$(in_container stat -c '%a %U:%G' "${DB_PROPERTIES}")" = "640 xroad:xroad" ]
    check "${parity_labels[index]} is on no crudini command line in the ${locale} locale" secret_not_on_crudini_command_line "${value}"
  done
done

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
