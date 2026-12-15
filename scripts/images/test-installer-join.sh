#!/usr/bin/env bash
# Container test for the join mode of the Security Server installer: the first node exports its database
# credentials, a second node joins the shared database from that file.
#
# Runs the real installer tasks (export_db_credentials.sh, join_shared_database.sh) and the real database setup
# scripts of the packages (serverconf, ds-control-plane, ds-identity-hub, messagelog, mounted read-only from this
# checkout) in node containers with real crudini and psql, against a real PostgreSQL container that plays the
# shared database and a second PostgreSQL container that plays the node-local message log server. A last group of
# cases sets up the message log of two nodes in separate databases on the shared server, from a pre-seeded stored URL
# and username. Only liquibase.sh is a stub: it logs the arguments of its call and logs in to the database as the
# administrator role.
# Passwords in the cases are test values.
#
# Usage: ./test-installer-join.sh [image]
#   image defaults to ${INSTALLER_JOIN_TEST_IMAGE:-postgres:18}
#   INSTALLER_DIR overrides the installer directory that the containers mount.
#   PACKAGE_SOURCES overrides the package source directory that the containers mount.

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"
source "${ROOT_DIR}/scripts/lib/test-helpers.sh"

IMAGE="${1:-${INSTALLER_JOIN_TEST_IMAGE:-postgres:18}}"
INSTALLER_DIR="${INSTALLER_DIR:-${ROOT_DIR}/deployment/security-server/xroad-installer}"
PACKAGE_SOURCES="${PACKAGE_SOURCES:-${ROOT_DIR}/deployment/native-packages/src/xroad/common}"
PREFIX="installer-join-test-$$"
NODE_IMAGE="${PREFIX}-node"
NETWORK="${PREFIX}-net"
SHARED_DB="${PREFIX}-shared-db"
ML_DB="${PREFIX}-ml-db"
NODE1="${PREFIX}-node1"
NODE2="${PREFIX}-node2"
WORK_DIR="$(mktemp -d)"
OUT_FILE="${WORK_DIR}/run.out"

SUPERUSER_PASSWORD="test-pg-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
DASH_PASSWORD="-dash-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
DASH_ADMIN_PASSWORD="-adm-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
DOUBLE_DASH_PASSWORD="--dd-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
DIRTY_PASSWORD="dirty-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
NO_BREAK_SPACE=$'\xc2\xa0'
EM_SPACE=$'\xe2\x80\x83'
TAB_PASSWORD="tab"$'\t'"pw-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
SEMICOLON_PASSWORD="semi;co#lon-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"
SPECIAL_PASSWORD="-s;p#c=%\$h\\q\"u'o t:[x]-$(od -An -N8 -tx1 /dev/urandom | tr -d ' \n')"

DATABASES=(serverconf ds-control-plane ds-identity-hub)
LABELS=(SERVERCONF DS_CONTROL_PLANE DS_IDENTITY_HUB)
FIELDS=(URL USER PASSWORD SCHEMA ADMIN_USER ADMIN_PASSWORD)
DB_PROPERTIES=/etc/xroad/db.properties
ROOT_PROPERTIES=/etc/xroad.properties
NEW_ROOT_PROPERTIES=/etc/xroad/xroad.properties
CRED_FILE=/root/cred
CRED_ORIG=/root/cred.orig
CALLS=/var/log/stub-calls
PSQL_ARGS=/var/log/psql-args
CRUDINI_ARGS=/var/log/crudini-args
WHIPTAIL_CALLS=/var/log/whiptail-calls
APT_CALLS=/var/log/apt-get-calls
INSTALLER_LOG=/var/log/xroad-installer-test.log
OWNED_KEY_PATTERN='^(xroad\.db\.(serverconf|ds-control-plane|ds-identity-hub)\.hibernate\.(connection\.(url|username|password)|hikari\.dataSource\.currentSchema)|(serverconf|ds-control-plane|ds-identity-hub)\.database\.admin_(user|password))[ =]'

FAILURES=0
RC=0
declare -A CRED=()
PASSWORDS=("${SUPERUSER_PASSWORD}" "${DASH_PASSWORD}" "${DASH_ADMIN_PASSWORD}" "${DOUBLE_DASH_PASSWORD}" "${DIRTY_PASSWORD}" "${SPECIAL_PASSWORD}" "${TAB_PASSWORD}" "${SEMICOLON_PASSWORD}")

cleanup() {
  docker rm -f "${NODE1}" "${NODE2}" "${SHARED_DB}" "${ML_DB}" >/dev/null 2>&1
  docker network rm "${NETWORK}" >/dev/null 2>&1
  docker rmi -f "${NODE_IMAGE}" >/dev/null 2>&1
  rm -rf "${WORK_DIR}"
}
trap cleanup EXIT

on_check_failure() {
  if [[ -s "${OUT_FILE}" ]]; then sed 's/^/    /' "${OUT_FILE}" | head -n 15 >&2; fi
}

in_n1() { docker exec "${NODE1}" "$@"; }
in_n2() { docker exec "${NODE2}" "$@"; }
in_shared() { docker exec -i "${SHARED_DB}" psql -U postgres -qtA "$@"; }
in_ml() { docker exec -i "${ML_DB}" psql -U postgres -qtA "$@"; }

wait_for_postgres() {
  local container="$1"
  for _ in {1..60}; do
    if docker exec "${container}" pg_isready -h 127.0.0.1 -U postgres >/dev/null 2>&1; then return 0; fi
    sleep 1
  done
  return 1
}

write_stubs() {
  cat >"${WORK_DIR}/crudini-recorder" <<STUB
#!/usr/bin/python3
import runpy
with open("/proc/self/cmdline", "rb") as cmdline:
    command_line = cmdline.read().rstrip(b"\0").replace(b"\0", b" ")
with open("${CRUDINI_ARGS}", "ab") as log:
    log.write(command_line + b"\n")
runpy.run_path("/usr/bin/crudini.real", run_name="__main__")
STUB
  cat >"${WORK_DIR}/liquibase.sh" <<'STUB'
#!/bin/bash
url="" user="" changelog="" schema="" context=""
for arg in "$@"; do
  case "$arg" in
    --url=*) url="${arg#--url=}" ;;
    --username=*) user="${arg#--username=}" ;;
    --changelog=*) changelog="${arg#--changelog=}" ;;
    --defaultSchemaName=*) schema="${arg#--defaultSchemaName=}" ;;
    --contexts=*) context="${arg#--contexts=}" ;;
  esac
done
echo "liquibase ${changelog} schema=${schema} user=${user} ${context} url=${url%%\?*}" >>/var/log/stub-calls
pattern='^jdbc:postgresql://([^/]+)/([^?]+)'
[[ "$url" =~ $pattern ]] || exit 1
host_port="${BASH_REMATCH[1]}"
PGPASSWORD="$LIQUIBASE_COMMAND_PASSWORD" psql -h "${host_port%%:*}" -p "${host_port##*:}" -U "$user" \
  -d "${BASH_REMATCH[2]}" -w -qtA -c 'SELECT 1' >/dev/null
STUB
  chmod 755 "${WORK_DIR}/liquibase.sh"
}

build_node_image() {
  local builder="${PREFIX}-builder"
  docker run -d --name "${builder}" --entrypoint sleep "${IMAGE}" infinity >/dev/null || return 1
  docker exec "${builder}" bash -ec '
    export DEBIAN_FRONTEND=noninteractive
    apt-get update -qq
    apt-get install -y -qq crudini >/dev/null
    useradd --system xroad
    mkdir -p /etc/xroad/conf.d /usr/share/xroad/scripts /usr/share/xroad/db
    real_psql="$(ls /usr/lib/postgresql/*/bin/psql | head -n 1)"
    mv "${real_psql}" "${real_psql}.real"
    printf "%s\n" "#!/bin/sh" "echo \"\$*\" >>'"${PSQL_ARGS}"'" "exec ${real_psql}.real \"\$@\"" >"${real_psql}"
    chmod 755 "${real_psql}"
    mv /usr/bin/crudini /usr/bin/crudini.real' >/dev/null || { docker rm -f "${builder}" >/dev/null 2>&1; return 1; }
  docker cp "${WORK_DIR}/crudini-recorder" "${builder}:/usr/bin/crudini" &&
    docker exec "${builder}" chmod 755 /usr/bin/crudini || { docker rm -f "${builder}" >/dev/null 2>&1; return 1; }
  docker commit "${builder}" "${NODE_IMAGE}" >/dev/null || { docker rm -f "${builder}" >/dev/null 2>&1; return 1; }
  docker rm -f "${builder}" >/dev/null 2>&1
}

start_node() {
  local name="$1"
  docker run -d --name "${name}" --network "${NETWORK}" \
    -v "${INSTALLER_DIR}:/opt/xroad-installer:ro" \
    -v "${PACKAGE_SOURCES}/base/usr/share/xroad/scripts/_setup_db.sh:/usr/share/xroad/scripts/_setup_db.sh:ro" \
    -v "${PACKAGE_SOURCES}/proxy/usr/share/xroad/scripts/setup_serverconf_db.sh:/usr/share/xroad/scripts/setup_serverconf_db.sh:ro" \
    -v "${PACKAGE_SOURCES}/proxy/usr/share/xroad/scripts/setup_messagelog_db.sh:/usr/share/xroad/scripts/setup_messagelog_db.sh:ro" \
    -v "${PACKAGE_SOURCES}/ds-control-plane/usr/share/xroad/scripts/setup_ds_controlplane_db.sh:/usr/share/xroad/scripts/setup_ds_controlplane_db.sh:ro" \
    -v "${PACKAGE_SOURCES}/ds-identity-hub/usr/share/xroad/scripts/setup_ds_identityhub_db.sh:/usr/share/xroad/scripts/setup_ds_identityhub_db.sh:ro" \
    -v "${PACKAGE_SOURCES}/base/usr/share/xroad/db/bootstrap-roles.sql:/usr/share/xroad/db/bootstrap-roles.sql:ro" \
    -v "${PACKAGE_SOURCES}/base/usr/share/xroad/db/bootstrap-schema.sql:/usr/share/xroad/db/bootstrap-schema.sql:ro" \
    -v "${WORK_DIR}/liquibase.sh:/usr/share/xroad/db/liquibase.sh:ro" \
    --entrypoint sleep "${NODE_IMAGE}" infinity >/dev/null
}

# put_lines NODE FILE LINE...: appends the lines to the file of the node.
put_lines() {
  local node="$1" file="$2"
  shift 2
  printf '%s\n' "$@" | docker exec -i "${node}" sh -c "cat >>${file}"
}

# fresh_state NODE: no property file of the node exists, except a root properties file with the superuser login that
# the installer database step stores.
fresh_state() {
  docker exec "$1" sh -c "rm -rf ${DB_PROPERTIES} ${NEW_ROOT_PROPERTIES} ${ROOT_PROPERTIES} ${CRED_FILE} ${CRED_FILE}.target ${CALLS} ${PSQL_ARGS} ${CRUDINI_ARGS} ${INSTALLER_LOG}
    install -m 600 -o root /dev/null ${ROOT_PROPERTIES}"
  put_lines "$1" "${ROOT_PROPERTIES}" "postgres.connection.user=postgres" "postgres.connection.password=${SUPERUSER_PASSWORD}"
}

# dirty_state NODE: the state of a fresh node whose installer already stored random passwords and unrelated keys.
dirty_state() {
  fresh_state "$1"
  docker exec "$1" install -m 640 -o xroad -g xroad /dev/null "${DB_PROPERTIES}"
  local database
  for database in "${DATABASES[@]}"; do
    put_lines "$1" "${ROOT_PROPERTIES}" "${database}.database.admin_user=${database}_admin" \
      "${database}.database.admin_password=${DIRTY_PASSWORD}"
    put_lines "$1" "${DB_PROPERTIES}" "xroad.db.${database}.hibernate.connection.username=${database}" \
      "xroad.db.${database}.hibernate.connection.password=${DIRTY_PASSWORD}" \
      "xroad.db.${database}.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect" \
      "xroad.db.${database}.hibernate.connection.driver_class=org.postgresql.Driver"
  done
  put_lines "$1" "${ROOT_PROPERTIES}" "other.key=kept-other"
  put_lines "$1" "${DB_PROPERTIES}" "# kept comment" "xroad.db.other.hibernate.connection.url=jdbc:postgresql://other.example.test:5432/other"
}

# run_setup NODE [messagelog]: the database setup scripts in the order of the package install. The message log
# script runs only when asked, and takes the message log server as the host answer. SETUP_RC is the first non-zero
# status.
run_setup() {
  local script answer
  local -a scripts=(setup_serverconf_db.sh setup_ds_controlplane_db.sh setup_ds_identityhub_db.sh)
  SETUP_RC=0
  : >"${OUT_FILE}"
  if [[ "${2:-}" == messagelog ]]; then scripts+=(setup_messagelog_db.sh); fi
  for script in "${scripts[@]}"; do
    answer="${SHARED_DB}:5432"
    if [[ "${script}" == setup_messagelog_db.sh ]]; then answer="${ML_DB}:5432"; fi
    docker exec "$1" bash "/usr/share/xroad/scripts/${script}" "${answer}" >>"${OUT_FILE}" 2>&1 || {
      local status=$?
      if [[ "${SETUP_RC}" -eq 0 ]]; then SETUP_RC="${status}"; fi
    }
  done
}

# run_export NODE FILE: runs the export task as root, once. The output goes to OUT_FILE.
run_export() {
  docker exec -e XROAD_INSTALLER_LOG_FILE="${INSTALLER_LOG}" "$1" bash /opt/xroad-installer/tasks/export_db_credentials.sh "$2" \
    >"${OUT_FILE}" 2>&1
  RC=$?
}

run_join() {
  docker exec -e XROAD_DB_TYPE="${JOIN_DB_TYPE:-remote}" -e XROAD_DB_JOIN_CREDENTIALS_FILE="${JOIN_FILE:-${CRED_FILE}}" \
    -e XROAD_INSTALLER_LOG_FILE="${INSTALLER_LOG}" -e LC_ALL="${JOIN_LOCALE:-C}" "${NODE2}" \
    bash /opt/xroad-installer/tasks/join_shared_database.sh \
    >"${OUT_FILE}" 2>&1
  RC=$?
}

# credential_file CHANGE: node 2 gets a fresh copy of node 1's credential file (root, mode 600), changed by the shell
# command CHANGE.
credential_file() {
  in_n2 sh -c "install -m 600 -o root ${CRED_ORIG} ${CRED_FILE}; ${1:-true}"
}

state_hash() {
  in_n2 sh -c "sha256sum ${DB_PROPERTIES} ${ROOT_PROPERTIES} ${NEW_ROOT_PROPERTIES} 2>&1; stat -c '%n %a %U' ${DB_PROPERTIES} ${ROOT_PROPERTIES} ${NEW_ROOT_PROPERTIES} 2>&1"
}

roles_hash() { in_shared -c "SELECT rolname, rolpassword FROM pg_authid ORDER BY 1" | sha256sum; }
non_owned_lines() { in_n2 sh -c "grep -vE '${OWNED_KEY_PATTERN}' $1 | sort"; }
calls() { in_n2 sh -c "sort ${CALLS} 2>/dev/null | grep -v '^liquibase messagelog '"; }

exit_ok() { [[ "${RC}" -eq 0 ]]; }
exit_failed() { [[ "${RC}" -ne 0 ]]; }
setup_ok() { [[ "${SETUP_RC}" -eq 0 ]]; }
setup_failed() { [[ "${SETUP_RC}" -ne 0 ]]; }
same_text() { [[ -n "$1" && "$1" == "$2" ]]; }
output_has() { grep -qF -- "$1" "${OUT_FILE}"; }
file_exists() { in_n2 test -e "$1"; }
file_missing() { ! in_n2 test -e "$1"; }

# no_password_in_node_file PATH: none of the known passwords is in the file of node 2.
no_password_in_node_file() {
  in_n2 cat "$1" >"${WORK_DIR}/node-file.txt" 2>/dev/null
  no_password_in "${WORK_DIR}/node-file.txt"
}

# no_password_in FILE...: none of the known passwords is in the host files.
no_password_in() {
  local file password
  for file in "$@"; do
    for password in "${PASSWORDS[@]}"; do
      if grep -qF -e "${password}" "${file}"; then return 1; fi
    done
  done
}

logged_in() {
  docker exec -e PGPASSWORD="$3" "${NODE1}" psql -h "${SHARED_DB}" -U "$1" -d "$2" -w -qtA -c 'SELECT 1' >/dev/null 2>&1
}

node1_logs_in() {
  local index key
  for index in 0 1 2; do
    key="${LABELS[index]}"
    logged_in "${CRED[${key}_USER]}" "${DATABASES[index]}" "${CRED[${key}_PASSWORD]}" || return 1
    logged_in "${CRED[${key}_ADMIN_USER]}" "${DATABASES[index]}" "${CRED[${key}_ADMIN_PASSWORD]}" || return 1
  done
}

credential_keys_are_fixed() {
  local expected actual label field
  expected="$(for label in "${LABELS[@]}"; do for field in "${FIELDS[@]}"; do echo "${label}_${field}"; done; done | sort)"
  actual="$(in_n1 cut -d= -f1 "${CRED_FILE}" | sort)"
  [[ "${expected}" == "${actual}" ]]
}

property_is() {
  [[ "$(in_n2 crudini --get "$1" '' "$2" 2>/dev/null)" == "$3" ]]
}

join_wrote_all_keys() {
  local index key database prefix
  for index in 0 1 2; do
    key="${LABELS[index]}"
    database="${DATABASES[index]}"
    prefix="xroad.db.${database}.hibernate"
    property_is "${DB_PROPERTIES}" "${prefix}.connection.url" "${CRED[${key}_URL]}" || return 1
    property_is "${DB_PROPERTIES}" "${prefix}.connection.username" "${CRED[${key}_USER]}" || return 1
    property_is "${DB_PROPERTIES}" "${prefix}.connection.password" "${CRED[${key}_PASSWORD]}" || return 1
    property_is "${DB_PROPERTIES}" "${prefix}.hikari.dataSource.currentSchema" "${CRED[${key}_SCHEMA]}" || return 1
    property_is "$1" "${database}.database.admin_user" "${CRED[${key}_ADMIN_USER]}" || return 1
    property_is "$1" "${database}.database.admin_password" "${CRED[${key}_ADMIN_PASSWORD]}" || return 1
  done
}

database_exists_on() {
  [[ "$("$1" -c "SELECT 1 FROM pg_database WHERE datname = 'messagelog'")" == 1 ]]
}
database_missing_on() { ! database_exists_on "$1"; }
no_serverconf_liquibase_call() { ! in_n2 grep -q '^liquibase serverconf ' "${CALLS}"; }
psql_arguments_recorded() { [[ -n "$(in_n2 cat "${PSQL_ARGS}" 2>/dev/null)" ]]; }
crudini_writes_recorded() { in_n2 grep -qF -e 'xroad.db.serverconf.hibernate.connection.password' "${CRUDINI_ARGS}"; }
crudini_superuser_key_recorded() { in_n2 grep -qF -e 'postgres.connection.password' "${CRUDINI_ARGS}"; }

# special_credential_file [PASSWORD]: node 2 gets a credential file of node 1's values, with PASSWORD (default
# SPECIAL_PASSWORD) as the runtime and the administrator password of serverconf.
special_credential_file() {
  local key
  for key in "${!CRED[@]}"; do
    if [[ "${key}" == SERVERCONF_PASSWORD || "${key}" == SERVERCONF_ADMIN_PASSWORD ]]; then
      printf '%s=%s\n' "${key}" "${1:-${SPECIAL_PASSWORD}}"
    else
      printf '%s=%s\n' "${key}" "${CRED[${key}]}"
    fi
  done | docker exec -i "${NODE2}" sh -c "umask 077; cat >${CRED_FILE}"
}

# special_role_passwords [PASSWORD]: the runtime and administrator roles of serverconf on the shared server take
# PASSWORD (default SPECIAL_PASSWORD).
special_role_passwords() {
  local role
  for role in "${CRED[SERVERCONF_USER]}" "${CRED[SERVERCONF_ADMIN_USER]}"; do
    echo "ALTER ROLE \"${role}\" PASSWORD :'pw'" | in_shared -v pw="${1:-${SPECIAL_PASSWORD}}" >/dev/null || return 1
  done
}

wiring_is_ordered() {
  local installer="${INSTALLER_DIR}/xroad-installer.sh" configure join install
  configure="$(grep -nF 'bash "$SCRIPT_DIR/tasks/configure_db.sh"' "${installer}" | head -n 1 | cut -d: -f1)"
  join="$(grep -nF 'bash "$SCRIPT_DIR/tasks/join_shared_database.sh"' "${installer}" | head -n 1 | cut -d: -f1)"
  install="$(grep -nF 'bash "$SCRIPT_DIR/tasks/install_security_server.sh"' "${installer}" | head -n 1 | cut -d: -f1)"
  [[ -n "${configure}" && -n "${join}" && -n "${install}" && "${configure}" -lt "${join}" && "${join}" -lt "${install}" ]]
}

wiring_is_conditional() {
  grep -qF 'if [[ -n "$XROAD_DB_JOIN_CREDENTIALS_FILE" ]]; then' "${INSTALLER_DIR}/xroad-installer.sh"
}

# reject_case DESCRIPTION CHANGE: node 2 is dirty, its credential file is changed by CHANGE, and the join must exit
# non-zero and leave every property file as it was.
reject_case() {
  local description="$1" before
  dirty_state "${NODE2}"
  credential_file "$2"
  before="$(state_hash)"
  run_join
  check "${description}: the join exits non-zero" exit_failed
  check "${description}: no property file changed" same_text "${before}" "$(state_hash)"
  check "${description}: no password in the output" no_password_in "${OUT_FILE}"
}

# reject_case_in_locales DESCRIPTION CHANGE: reject_case with the join running in the C and the C.UTF-8 locale.
reject_case_in_locales() {
  local locale
  for locale in C C.UTF-8; do
    JOIN_LOCALE="${locale}" reject_case "$1 (${locale})" "$2"
    check "$1 (${locale}): the credential reader refuses the value" output_has "starts or ends with whitespace"
  done
}

# preseed_messagelog NODE DATABASE [USERNAME]: a fresh node whose db.properties holds the message log URL of the shared
# server with DATABASE, and USERNAME as the message log role when given.
preseed_messagelog() {
  fresh_state "$1"
  docker exec "$1" install -m 640 -o xroad -g xroad /dev/null "${DB_PROPERTIES}"
  put_lines "$1" "${DB_PROPERTIES}" "xroad.db.messagelog.hibernate.connection.url=jdbc:postgresql://${SHARED_DB}:5432/$2"
  if [[ -n "${3:-}" ]]; then put_lines "$1" "${DB_PROPERTIES}" "xroad.db.messagelog.hibernate.connection.username = $3"; fi
}

# run_messagelog_setup NODE: the message log setup script with an empty host answer. SETUP_RC is its exit status.
run_messagelog_setup() {
  SETUP_RC=0
  docker exec "$1" bash /usr/share/xroad/scripts/setup_messagelog_db.sh "" >"${OUT_FILE}" 2>&1 || SETUP_RC=$?
}

node_property() { docker exec "$1" crudini --get "$2" '' "$3" 2>/dev/null; }

node_state_hash() {
  docker exec "$1" sh -c "sha256sum ${DB_PROPERTIES} ${ROOT_PROPERTIES} 2>&1; stat -c '%n %a %U' ${DB_PROPERTIES} ${ROOT_PROPERTIES} 2>&1"
}

# node_login NODE ROLE DATABASE FILE KEY: the role logs in to the database on the shared server with the password
# stored under KEY in FILE of the node.
node_login() {
  docker exec "$1" bash -c 'PGPASSWORD="$(crudini --get "$3" "" "$4")" psql -h "$5" -U "$1" -d "$2" -w -qtA -c "SELECT 1"' \
    _ "$2" "$3" "$4" "$5" "${SHARED_DB}" >/dev/null 2>&1
}

# node_called NODE LINE: the Liquibase stub of the node logged exactly this call.
node_called() { docker exec "$1" grep -qFx -- "$2" "${CALLS}"; }
node_not_called() { ! node_called "$@"; }

# roles_state ROLE...: the names and password hashes of the roles on the shared server.
roles_state() {
  local list role
  for role in "$@"; do list+="${list:+,}'${role}'"; done
  in_shared -c "SELECT rolname, rolpassword FROM pg_authid WHERE rolname IN (${list}) ORDER BY 1" | sha256sum
}

databases_state() { in_shared -c "SELECT datname FROM pg_database ORDER BY 1"; }
count_is() { [[ "$1" == "$2" ]]; }

# per_node_messagelog_checks NODE LABEL NAME: the set-up of a node whose message log database, runtime role and schema
# are all NAME, and whose administrator role is NAME_admin.
per_node_messagelog_checks() {
  local node="$1" label="$2" name="$3" password admin_password
  local url="jdbc:postgresql://${SHARED_DB}:5432/${name}"
  password="$(node_property "${node}" "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.password)"
  admin_password="$(node_property "${node}" "${ROOT_PROPERTIES}" messagelog.database.admin_password)"
  PASSWORDS+=("${password}" "${admin_password}")
  check "${label}: the message log setup exits 0" setup_ok
  check "${label}: database ${name} exists on the shared server" \
    count_is "$(in_shared -c "SELECT count(*) FROM pg_database WHERE datname = '${name}'")" 1
  check "${label}: roles ${name} and ${name}_admin exist on the shared server" \
    count_is "$(in_shared -c "SELECT count(*) FROM pg_roles WHERE rolname IN ('${name}', '${name}_admin')")" 2
  check "${label}: schema ${name} exists in database ${name}" \
    count_is "$(in_shared -d "${name}" -c "SELECT count(*) FROM information_schema.schemata WHERE schema_name = '${name}'")" 1
  check "${label}: a message log password is stored" [ -n "${password}" ]
  check "${label}: the runtime role logs in" node_login "${node}" "${name}" "${name}" "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.password
  check "${label}: the administrator role logs in" node_login "${node}" "${name}_admin" "${name}" "${ROOT_PROPERTIES}" messagelog.database.admin_password
  check "${label}: Liquibase ran the message log changelog on database ${name}" \
    node_called "${node}" "liquibase messagelog schema=${name} user=${name}_admin admin url=${url}"
  check "${label}: the stored URL is unchanged" property_of "${node}" "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.url "${url}"
  check "${label}: the stored username is unchanged" property_of "${node}" "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.username "${name}"
  check "${label}: the stored administrator role is ${name}_admin" property_of "${node}" "${ROOT_PROPERTIES}" messagelog.database.admin_user "${name}_admin"
  check "${label}: no password in the output" no_password_in "${OUT_FILE}"
}

property_of() { [[ "$(node_property "$1" "$2" "$3")" == "$4" ]]; }

# install_no_terminal_stubs NODE: whiptail logs its arguments and exits 255 like the real tool without a terminal,
# apt-get logs its arguments and succeeds (the remote database package is in no repository of the test image).
install_no_terminal_stubs() {
  docker exec "$1" sh -c "rm -f ${WHIPTAIL_CALLS} ${APT_CALLS}; : >${WHIPTAIL_CALLS}; : >${APT_CALLS}"
  printf '%s\n' '#!/bin/sh' "echo \"whiptail \$*\" >>${WHIPTAIL_CALLS}" 'exit 255' |
    docker exec -i "$1" sh -c 'cat >/usr/local/bin/whiptail && chmod 755 /usr/local/bin/whiptail'
  printf '%s\n' '#!/bin/sh' "echo \"apt-get \$*\" >>${APT_CALLS}" 'exit 0' |
    docker exec -i "$1" sh -c 'cat >/usr/local/bin/apt-get && chmod 755 /usr/local/bin/apt-get'
}

# run_configure_db PASSWORD: the remote database task on node 2 as a non-interactive docker exec (no -t), with the
# database login of the shared server taking PASSWORD.
run_configure_db() {
  docker exec -e XROAD_DB_TYPE=remote -e XROAD_DB_CONNECTION_HOST_PORT="${SHARED_DB}:5432" -e XROAD_DB_USER=postgres \
    -e XROAD_DB_PASSWORD="$1" -e XROAD_INSTALLER_LOG_FILE="${INSTALLER_LOG}" "${NODE2}" \
    bash /opt/xroad-installer/tasks/configure_db.sh >"${OUT_FILE}.run" 2>&1
  RC=$?
  { echo "exit status ${RC}"; cat "${OUT_FILE}.run"; } >"${OUT_FILE}"
}

whiptail_called_with() { in_n2 grep -qF -e "$1" "${WHIPTAIL_CALLS}"; }
whiptail_not_called_with() { ! whiptail_called_with "$1"; }

if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
  docker pull "${IMAGE}" >/dev/null || { log_error "Image ${IMAGE} not available"; exit 1; }
fi
log_info "Image: ${IMAGE}"
write_stubs
build_node_image || { log_error "Node image build failed"; exit 1; }
docker network create "${NETWORK}" >/dev/null || exit 1
for container in "${SHARED_DB}" "${ML_DB}"; do
  docker run -d --name "${container}" --network "${NETWORK}" -e POSTGRES_PASSWORD="${SUPERUSER_PASSWORD}" \
    "${IMAGE}" >/dev/null || { log_error "Database container ${container} failed to start"; exit 1; }
done
wait_for_postgres "${SHARED_DB}" && wait_for_postgres "${ML_DB}" || { log_error "PostgreSQL did not become ready"; exit 1; }
start_node "${NODE1}" && start_node "${NODE2}" || { log_error "Node containers failed to start"; exit 1; }

log_info "Node 1: first node creates the roles and exports the credentials"
fresh_state "${NODE1}"
docker exec "${NODE1}" install -m 640 -o xroad -g xroad /dev/null "${DB_PROPERTIES}"
put_lines "${NODE1}" "${DB_PROPERTIES}" "xroad.db.serverconf.hibernate.connection.password=${DASH_PASSWORD}"
put_lines "${NODE1}" "${ROOT_PROPERTIES}" "serverconf.database.admin_password=${DASH_ADMIN_PASSWORD}"
run_setup "${NODE1}"
check "node 1 setup exits 0" setup_ok
in_shared -c "ALTER ROLE \"ds-control-plane\" PASSWORD '${DOUBLE_DASH_PASSWORD}'" >/dev/null
in_n1 crudini --set --inplace -- "${DB_PROPERTIES}" '' xroad.db.ds-control-plane.hibernate.connection.password "${DOUBLE_DASH_PASSWORD}"

run_export "${NODE1}" "${CRED_FILE}"
check "export exits 0" exit_ok
check "export writes a file with mode 600" [ "$(in_n1 stat -c %a "${CRED_FILE}")" = 600 ]
check "export writes exactly the fixed keys" credential_keys_are_fixed
check "export prints no password" no_password_in "${OUT_FILE}"
before_second_export="$(in_n1 sha256sum "${CRED_FILE}")"
run_export "${NODE1}" "${CRED_FILE}"
check "a second export to the same file exits non-zero" exit_failed
check "a second export leaves the file unchanged" same_text "${before_second_export}" "$(in_n1 sha256sum "${CRED_FILE}")"

while IFS= read -r line; do
  CRED["${line%%=*}"]="${line#*=}"
done < <(in_n1 cat "${CRED_FILE}")
if [[ "${#CRED[@]}" -ne 18 ]]; then
  log_error "Node 1 did not produce the credential file, the join cases cannot run"
  exit 1
fi
for key in "${!CRED[@]}"; do
  if [[ "${key}" == *PASSWORD ]]; then PASSWORDS+=("${CRED[${key}]}"); fi
done
check "node 1 file holds the leading-dash passwords" \
  [ "${CRED[SERVERCONF_PASSWORD]}${CRED[SERVERCONF_ADMIN_PASSWORD]}${CRED[DS_CONTROL_PLANE_PASSWORD]}" = "${DASH_PASSWORD}${DASH_ADMIN_PASSWORD}${DOUBLE_DASH_PASSWORD}" ]
in_n1 cat "${CRED_FILE}" | docker exec -i "${NODE2}" sh -c "umask 077; cat >${CRED_ORIG}"
node1_calls="$(in_n1 sh -c "sort ${CALLS} | grep -v '^liquibase messagelog '")"

fresh_state "${NODE2}"
run_export "${NODE2}" "${CRED_FILE}.fresh"
check "export from a node without stored values exits non-zero" exit_failed
check "export from a node without stored values writes no file" file_missing "${CRED_FILE}.fresh"

log_info "Node 2: join from node 1's credentials"
dirty_state "${NODE2}"
credential_file true
non_owned_db_before="$(non_owned_lines "${DB_PROPERTIES}")"
non_owned_root_before="$(non_owned_lines "${ROOT_PROPERTIES}")"
roles_before="$(roles_hash)"
run_join
check "join exits 0" exit_ok
check "join writes all 18 values to the property files" join_wrote_all_keys "${ROOT_PROPERTIES}"
check "join prints no password" no_password_in "${OUT_FILE}"
check "join logs no password" no_password_in_node_file "${INSTALLER_LOG}"
check "join records the crudini process that writes the runtime password" crudini_writes_recorded
check "join puts no password on a crudini command line" no_password_in_node_file "${CRUDINI_ARGS}"
check "join keeps the other lines of db.properties" same_text "${non_owned_db_before}" "$(non_owned_lines "${DB_PROPERTIES}")"
check "join keeps the other lines of the root properties" same_text "${non_owned_root_before}" "$(non_owned_lines "${ROOT_PROPERTIES}")"
check "join keeps db.properties readable by the xroad group only" [ "$(in_n2 stat -c '%a %U:%G' "${DB_PROPERTIES}")" = "640 xroad:xroad" ]
check "join keeps the root properties file mode 600" [ "$(in_n2 stat -c '%a %U' "${ROOT_PROPERTIES}")" = "600 root" ]
joined_state="$(state_hash)"
run_join
check "a second join exits 0" exit_ok
check "a second join leaves the property files byte-identical" same_text "${joined_state}" "$(state_hash)"

run_setup "${NODE2}" messagelog
check "the database setup of node 2 exits 0" setup_ok
check "node 2 setup changes no role password" same_text "${roles_before}" "$(roles_hash)"
check "node 1 still logs in with every role" node1_logs_in
check "node 2 setup runs Liquibase for the three databases" [ "$(calls | grep -c '^liquibase ')" -eq 3 ]
check "node 2 setup gives Liquibase the schemas and roles of node 1" same_text "${node1_calls}" "$(calls)"
check "node 2 setup records its psql calls" psql_arguments_recorded
check "node 2 setup puts no password on a psql command line" no_password_in_node_file "${PSQL_ARGS}"
ml_password="$(in_n2 crudini --get "${DB_PROPERTIES}" '' xroad.db.messagelog.hibernate.connection.password)"
ml_admin_password="$(in_n2 crudini --get "${ROOT_PROPERTIES}" '' messagelog.database.admin_password)"
check "node 2 setup generated a message log password" [ -n "${ml_password}" ]
check "node 2 setup generated a message log administrator password" [ -n "${ml_admin_password}" ]
PASSWORDS+=("${ml_password}" "${ml_admin_password}")
check "node 2 setup puts no password on a crudini command line" no_password_in_node_file "${CRUDINI_ARGS}"
check "node 2 setup creates its message log database on the message log server" database_exists_on in_ml
check "node 2 setup does not create a message log database on the shared server" database_missing_on in_shared
check "node 2 message log URL names the message log server" property_is "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.url "jdbc:postgresql://${ML_DB}:5432/messagelog"
check "node 2 serverconf URL still names the shared server" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.url "${CRED[SERVERCONF_URL]}"

log_info "Join with the credentials in /etc/xroad/xroad.properties"
dirty_state "${NODE2}"
in_n2 sh -c "install -m 600 -o root ${ROOT_PROPERTIES} ${NEW_ROOT_PROPERTIES}; rm -f ${ROOT_PROPERTIES}"
credential_file true
run_join
check "join with an existing /etc/xroad/xroad.properties exits 0" exit_ok
check "join writes the administrator keys to /etc/xroad/xroad.properties" join_wrote_all_keys "${NEW_ROOT_PROPERTIES}"
check "join creates no legacy properties file" file_missing "${ROOT_PROPERTIES}"

log_info "Join into nodes without property files"
fresh_state "${NODE2}"
in_n2 rm -f "${ROOT_PROPERTIES}"
credential_file true
run_join
check "join without any property file exits 0" exit_ok
check "join creates db.properties with mode 640" [ "$(in_n2 stat -c '%a %U:%G' "${DB_PROPERTIES}")" = "640 xroad:xroad" ]
check "join creates the root properties file with mode 600" [ "$(in_n2 stat -c '%a %U' "${ROOT_PROPERTIES}")" = "600 root" ]
check "join without any property file writes all 18 values" join_wrote_all_keys "${ROOT_PROPERTIES}"

log_info "A credential file that is not acceptable is rejected before anything is written"
reject_case "mode 640" "chmod 640 ${CRED_FILE}"
reject_case "mode 400" "chmod 400 ${CRED_FILE}"
reject_case "mode 644" "chmod 644 ${CRED_FILE}"
reject_case "owner xroad" "chown xroad ${CRED_FILE}"
reject_case "a symbolic link" "mv ${CRED_FILE} ${CRED_FILE}.target; ln -s ${CRED_FILE}.target ${CRED_FILE}"
reject_case "a directory" "rm ${CRED_FILE}; mkdir -m 700 ${CRED_FILE}"
reject_case "an extra key" "echo EXTRA_KEY=x >>${CRED_FILE}"
reject_case "a missing key" "sed -i '/^SERVERCONF_SCHEMA=/d' ${CRED_FILE}"
reject_case "a missing admin password key" "sed -i '/^DS_IDENTITY_HUB_ADMIN_PASSWORD=/d' ${CRED_FILE}"
reject_case "a duplicate key" "head -n 1 ${CRED_FILE} >>${CRED_FILE}"
reject_case "an empty value" "sed -i 's/^SERVERCONF_USER=.*/SERVERCONF_USER=/' ${CRED_FILE}"
reject_case "a line that is not KEY=value" "echo 'not a credential line' >>${CRED_FILE}"
reject_case "a comment line" "echo '# comment' >>${CRED_FILE}"
reject_case_in_locales "a carriage return" "sed -i '1s/\$/\\r/' ${CRED_FILE}"
reject_case_in_locales "a value with a leading space" "sed -i '1s/=/= /' ${CRED_FILE}"
reject_case_in_locales "a value with a trailing space" "sed -i '1s/\$/ /' ${CRED_FILE}"
reject_case_in_locales "a value with a trailing no-break space" "sed -i '1s/\$/${NO_BREAK_SPACE}/' ${CRED_FILE}"
reject_case_in_locales "a value with a trailing em space" "sed -i '1s/\$/${EM_SPACE}/' ${CRED_FILE}"
reject_case_in_locales "a value with a space before a semicolon" "sed -i '1s/\$/ ;b/' ${CRED_FILE}"
reject_case_in_locales "a value with a no-break space before a semicolon" "sed -i '1s/\$/${NO_BREAK_SPACE};b/' ${CRED_FILE}"
reject_case "an empty file" ": >${CRED_FILE}"

dirty_state "${NODE2}"
before="$(state_hash)"
JOIN_FILE=/root/missing-file run_join
check "a credential file that does not exist: the join exits non-zero" exit_failed
check "a credential file that does not exist: no property file changed" same_text "${before}" "$(state_hash)"

credential_file true
JOIN_DB_TYPE=local run_join
check "a database type that is not remote: the join exits non-zero" exit_failed
check "a database type that is not remote: no property file changed" same_text "${before}" "$(state_hash)"

log_info "A password that does not log in is refused before anything is written"
reject_case "wrong runtime password of serverconf" "sed -i 's/^SERVERCONF_PASSWORD=.*/SERVERCONF_PASSWORD=wrong-password/' ${CRED_FILE}"
reject_case "wrong admin password of the last database" "sed -i 's/^DS_IDENTITY_HUB_ADMIN_PASSWORD=.*/DS_IDENTITY_HUB_ADMIN_PASSWORD=wrong-password/' ${CRED_FILE}"
reject_case "wrong admin user of ds-control-plane" "sed -i 's/^DS_CONTROL_PLANE_ADMIN_USER=.*/DS_CONTROL_PLANE_ADMIN_USER=nobody/' ${CRED_FILE}"
check "a refused join changes no role password" same_text "${roles_before}" "$(roles_hash)"

log_info "Without a credential file the installer behaves as before"
fresh_state "${NODE2}"
run_setup "${NODE2}"
check "a node that does not join stops at the login check" setup_failed
check "a node that does not join reports the failed login" output_has "Logging in as database role 'serverconf' failed"
check "a node that does not join runs no Liquibase for serverconf" no_serverconf_liquibase_call
check "the installer calls the join only when a credential file is set" wiring_is_conditional
check "the installer joins after the database step and before the package install" wiring_is_ordered

log_info "Passwords with special characters survive the join and the database setup unchanged"
special_role_passwords || { log_error "Setting the special role passwords failed"; exit 1; }
dirty_state "${NODE2}"
special_credential_file
run_join
check "join with special characters in the passwords exits 0" exit_ok
check "join stores the special runtime password unchanged" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${SPECIAL_PASSWORD}"
check "join stores the special administrator password unchanged" property_is "${ROOT_PROPERTIES}" serverconf.database.admin_password "${SPECIAL_PASSWORD}"
run_setup "${NODE2}"
check "the database setup with special characters in the passwords exits 0" setup_ok
check "the database setup keeps the special runtime password" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${SPECIAL_PASSWORD}"
check "the special passwords reach no crudini command line" no_password_in_node_file "${CRUDINI_ARGS}"
check "the special passwords reach no psql command line" no_password_in_node_file "${PSQL_ARGS}"
check "the special passwords reach no output" no_password_in "${OUT_FILE}"

log_info "A password with a tab inside survives the join and the database setup unchanged"
special_role_passwords "${TAB_PASSWORD}" || { log_error "Setting the tab role passwords failed"; exit 1; }
dirty_state "${NODE2}"
special_credential_file "${TAB_PASSWORD}"
run_join
check "join with a tab inside the passwords exits 0" exit_ok
check "join stores the runtime password with a tab unchanged" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${TAB_PASSWORD}"
check "join stores the administrator password with a tab unchanged" property_is "${ROOT_PROPERTIES}" serverconf.database.admin_password "${TAB_PASSWORD}"
run_setup "${NODE2}"
check "the database setup with a tab inside the passwords exits 0" setup_ok
check "the database setup keeps the runtime password with a tab" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${TAB_PASSWORD}"
check "the tab passwords reach no output" no_password_in "${OUT_FILE}"

log_info "A password with a semicolon and a hash after non-blank characters survives the join and the database setup unchanged"
special_role_passwords "${SEMICOLON_PASSWORD}" || { log_error "Setting the semicolon role passwords failed"; exit 1; }
dirty_state "${NODE2}"
special_credential_file "${SEMICOLON_PASSWORD}"
run_join
check "join with a semicolon inside the passwords exits 0" exit_ok
check "join stores the runtime password with a semicolon unchanged" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${SEMICOLON_PASSWORD}"
check "join stores the administrator password with a semicolon unchanged" property_is "${ROOT_PROPERTIES}" serverconf.database.admin_password "${SEMICOLON_PASSWORD}"
run_setup "${NODE2}"
check "the database setup with a semicolon inside the passwords exits 0" setup_ok
check "the database setup keeps the runtime password with a semicolon" property_is "${DB_PROPERTIES}" xroad.db.serverconf.hibernate.connection.password "${SEMICOLON_PASSWORD}"
check "the semicolon passwords reach no output" no_password_in "${OUT_FILE}"

log_info "Per-node message log databases on the shared server: each node pre-seeds its own URL and username"
preseed_messagelog "${NODE1}" messagelog_node1 messagelog_node1
run_messagelog_setup "${NODE1}"
per_node_messagelog_checks "${NODE1}" "node 1" messagelog_node1
check "node 1 creates no database named messagelog on the shared server" database_missing_on in_shared
node1_files="$(node_state_hash "${NODE1}")"
node1_roles="$(roles_state messagelog_node1 messagelog_node1_admin)"

preseed_messagelog "${NODE2}" messagelog_node2 messagelog_node2
run_messagelog_setup "${NODE2}"
per_node_messagelog_checks "${NODE2}" "node 2" messagelog_node2
check "node 2 creates no database named messagelog on the shared server" database_missing_on in_shared
check "node 2 setup leaves the roles and passwords of node 1 unchanged" same_text "${node1_roles}" "$(roles_state messagelog_node1 messagelog_node1_admin)"
check "node 2 setup leaves the property files of node 1 unchanged" same_text "${node1_files}" "$(node_state_hash "${NODE1}")"
check "node 2 setup leaves database messagelog_node1 in place" \
  count_is "$(in_shared -c "SELECT count(*) FROM pg_database WHERE datname = 'messagelog_node1'")" 1
check "the runtime role of node 1 still logs in" node_login "${NODE1}" messagelog_node1 messagelog_node1 "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.password
check "the administrator role of node 1 still logs in" node_login "${NODE1}" messagelog_node1_admin messagelog_node1 "${ROOT_PROPERTIES}" messagelog.database.admin_password
check "the Liquibase call of node 2 does not name database messagelog_node1" node_not_called "${NODE2}" "liquibase messagelog schema=messagelog_node1 user=messagelog_node1_admin admin url=jdbc:postgresql://${SHARED_DB}:5432/messagelog_node1"

log_info "A second message log setup on a node changes nothing"
for number in 1 2; do
  node="${PREFIX}-node${number}"
  files_before="$(node_state_hash "${node}")"
  roles_before="$(roles_hash)"
  databases_before="$(databases_state)"
  run_messagelog_setup "${node}"
  check "node ${number}: the repeated message log setup exits 0" setup_ok
  check "node ${number}: the repeated message log setup leaves the property files byte-identical" same_text "${files_before}" "$(node_state_hash "${node}")"
  check "node ${number}: the repeated message log setup changes no role or password on the shared server" same_text "${roles_before}" "$(roles_hash)"
  check "node ${number}: the repeated message log setup changes no database on the shared server" same_text "${databases_before}" "$(databases_state)"
done

log_info "Only the URL is pre-seeded: the default role name messagelog of node 1 clashes on node 2"
preseed_messagelog "${NODE1}" messagelog_clash1
run_messagelog_setup "${NODE1}"
check "the first node with the default role name exits 0" setup_ok
check "the first node with the default role name owns role messagelog" node_login "${NODE1}" messagelog messagelog_clash1 "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.password
node1_files="$(node_state_hash "${NODE1}")"
node1_roles="$(roles_state messagelog messagelog_admin)"
preseed_messagelog "${NODE2}" messagelog_clash2
run_messagelog_setup "${NODE2}"
check "the second node with the default role name exits non-zero" setup_failed
check "the second node with the default role name stops at the runtime login check" output_has "Logging in as database role 'messagelog' failed after database setup"
check "the second node with the default role name runs no Liquibase" node_not_called "${NODE2}" "liquibase messagelog schema=messagelog user=messagelog_admin admin url=jdbc:postgresql://${SHARED_DB}:5432/messagelog_clash2"
check "the clash leaves the roles and passwords of node 1 unchanged" same_text "${node1_roles}" "$(roles_state messagelog messagelog_admin)"
check "the clash leaves the property files of node 1 unchanged" same_text "${node1_files}" "$(node_state_hash "${NODE1}")"
check "the clash leaves database messagelog_clash1 in place" \
  count_is "$(in_shared -c "SELECT count(*) FROM pg_database WHERE datname = 'messagelog_clash1'")" 1
check "the runtime role of node 1 still logs in after the clash" node_login "${NODE1}" messagelog messagelog_clash1 "${DB_PROPERTIES}" xroad.db.messagelog.hibernate.connection.password

log_info "Remote database step without a terminal"
fresh_state "${NODE2}"
in_n2 rm -f "${ROOT_PROPERTIES}"
install_no_terminal_stubs "${NODE2}"
run_configure_db "${SUPERUSER_PASSWORD}"
check "a remote database with the correct password exits 0 without a terminal" exit_ok
check "a remote database with the correct password records the crudini process that reads the superuser password key" \
  crudini_superuser_key_recorded
check "a remote database with the correct password puts no password on a crudini command line" \
  no_password_in_node_file "${CRUDINI_ARGS}"
check "a remote database with the correct password reports the verified connection" output_has "Database connectivity verified successfully"
check "a remote database with the correct password shows no information box" whiptail_not_called_with "--msgbox"
check "a remote database with the correct password installs the remote database package" \
  in_n2 grep -qF "install -y xroad-database-remote" "${APT_CALLS}"

fresh_state "${NODE2}"
install_no_terminal_stubs "${NODE2}"
run_configure_db "wrong-password"
check "a remote database with a wrong password exits non-zero without a terminal" exit_failed
check "a remote database with a wrong password cancels the installation" output_has "Installation cancelled due to database connection failure"
check "a remote database with a wrong password asks whether to continue" whiptail_called_with "--yesno"

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
