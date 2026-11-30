#!/bin/bash
# Asserts the running cluster matches the cluster inventory:
#  - Patroni reports one leader and every other running database host as a streaming replica (waits for it, so a check
#    right after a failover or a rejoin converges), and etcd has quorum among its members;
#  - every Central Server database exists on the leader and no Central Server node runs a local PostgreSQL;
#  - a write through the write address lands on the leader and is visible on the replica; the read-only address
#    rejects writes and reaches a replica, or refuses connections while only the leader runs;
#  - an admin API change on the first node is read back and found in the Central Server database on the leader
#    (retried until a deadline, because the first call after a failover may use stale pooled connections);
#  - each node uses the database write address and carries its own HA node name, distinct from the others;
#  - each node reports its HA node name through the admin API;
#  - OpenBao runs on every node of the inventory; each such node reports HA enabled, exactly one of them is active and
#    the others are standby;
#  - on every node whose OpenBao runs, the openbao unit has only the packaged drop-in
#    /usr/lib/systemd/system/openbao.service.d/xroad.conf, the unit loads no environment file
#    and /etc/systemd/system/openbao.service.d does not exist;
#  - on every node whose OpenBao runs, the OpenBao certificate on the node address names the node address and the
#    host name, the root token and unseal keys files are identical on all such nodes, the client token files
#    differ, the node's own client token reads the first node's admin service TLS key and the issuer-key of the
#    ds mount, and (while the node's signer runs and its software token is initialised) the node holds
#    signer/token-pins/<node>/ (file contents are never printed: only hashes and HTTP status codes);
#  - on every node whose signer and admin service run and whose software token is initialised, the admin API
#    reports the software token logged in;
#  - when initialisation is expected (xroad_cs_initialize of the inventory, or CHECK_CS_INITIALIZED=true|false), a node
#    whose software token is not initialised, whose signer or admin API does not answer, or that holds no
#    signer/token-pins/<node>/ fails these checks instead of skipping them, and every node reports the instance
#    identifier of the inventory (xroad_cs_instance_identifier, default DEV);
#  - on every node whose admin service runs, OpenBao (read with the services' client token) holds
#    tls/admin-service/<node> and tls/management-service/<node> and no shared tls/admin-service or
#    tls/management-service secret;
#  - on every node whose admin service runs, the configuration database holds the six TLS name rows of the node
#    (common name, alternative names and addresses of the admin and management service) as preseeded, holds no
#    shared TLS name row, and ports 4000 and 4002 serve certificates carrying the preseeded names, the node
#    address and the cluster name;
#  - the cluster name resolves to the load balancer and, through it, the Issuer Service ports serve the
#    first node's certificate carrying the cluster name, and port 80 answers HTTP.
# CHECK_PATRONI_WAIT and CHECK_CS_WRITE_WAIT (seconds) bound the Patroni wait and the admin API retries.
# Exits non-zero when any check fails, 2 when the backend is unknown or the effective initialisation flag is not
# exactly true or false.
# Each run leaves a row in the cluster_probe table of the postgres database and sets the description of the
# member class CLUSTERPROBE of the Central Server; neither is removed.
#
# The backend (FAULT_STEP_BACKEND, CLUSTER_BACKEND_FILE) and the inventory path (CLUSTER_INVENTORY)
# are described in cluster-transport.sh. The admin password is XROAD_ADMIN_PASSWORD, else xroad_cs_admin_password
# of the inventory, else the development default.
set -uo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

if ! declare -F "${BACKEND}_host_command" >/dev/null; then
  echo "ERROR: unknown backend '$BACKEND'; built in: lxd, any other comes from CLUSTER_BACKEND_FILE" >&2
  exit 2
fi

CENTRAL_SERVER_DATABASES=(centerui_production openbao)
ETCD_CLIENT_PORT=2379
PATRONI_WAIT="${CHECK_PATRONI_WAIT:-$DEFAULT_CHECK_WAIT}"
CS_WRITE_WAIT="${CHECK_CS_WRITE_WAIT:-$DEFAULT_CHECK_WAIT}"
FAILURES=0

pass() { echo "PASS: $*"; }
fail() { echo "FAIL: $*" >&2; FAILURES=$((FAILURES + 1)); }

PROBE_MEMBER_CLASS=CLUSTERPROBE

# The remote script reads the admin password from the first line of its standard input, so it appears in no
# process argument list.
IFS= read -r -d '' ADMIN_API_CHANGE_SCRIPT <<'EOF' || true
IFS= read -r password
jar=$(mktemp)
trap 'rm -f "$jar"' EXIT
api=https://localhost:4000/api/v1/member-classes
printf '%s' "$password" | curl -sk -m 20 -c "$jar" -o /dev/null --data-urlencode "username=$XROAD_ADMIN_USER" --data-urlencode "password@-" https://localhost:4000/login
token=$(awk '$6 == "XSRF-TOKEN" {print $7}' "$jar")
call() { curl -sk -m 20 -b "$jar" -H "X-XSRF-TOKEN: $token" -H 'Content-Type: application/json' -w '\n%{http_code}' "$@"; }
if call "$api" | grep -Eq "\"code\" *: *\"$1\""; then
  status=$(call -X PATCH -d "{\"description\":\"$2\"}" "$api/$1" | tail -n 1)
else
  status=$(call -X POST -d "{\"code\":\"$1\",\"description\":\"$2\"}" "$api" | tail -n 1)
fi
case "$status" in
  2??) ;;
  *) echo "the change was answered with HTTP $status"; exit 1 ;;
esac
call "$api" | grep -Eq "\"description\" *: *\"$2\"" || { echo "the new description is not read back"; exit 1; }
EOF

# Prints "<name> <value>" lines for the OpenBao of the node. Arguments: the node's HA node name and the HA node name
# of the first node. Whether the openbao and xroad-center units are active is printed as "openbao <state>" and
# "xroad-center <state>". While openbao is active: HA state of the node from the leader endpoint (ha-enabled, is-self),
# SHA-256 hashes of the root token, unseal keys and client token files, the size and md5 of the upstream OpenBao
# environment file with its packaged md5, the number of dpkg leftovers in /etc/openbao, the drop-in files of the
# openbao unit, the environment files of the unit, whether /etc/systemd/system/openbao.service.d exists, the owner,
# group and mode of the X-Road OpenBao environment file, and HTTP status codes of reads made with the
# node's own client token. While xroad-center is active: the HTTP status of the node's own and the shared TLS secret
# of each service as "<secret path> <HTTP status>". The services' client token is sent from standard input to curl,
# so it appears in no argument list, and no response body is printed.
IFS= read -r -d '' OPENBAO_STATUS_SCRIPT <<'EOF' || true
. /etc/xroad/services/secret-store-local.conf
api=https://127.0.0.1:8200/v1
call() {
  printf 'X-Vault-Token: %s\n' "$XROAD_SECRET_STORE_TOKEN" | curl -sk -m 20 -H @- "$@"
}
status_of() {
  call -o /dev/null -w '%{http_code}' "$api/$1"
}
hash_of() {
  sha256sum "$1" | cut -d ' ' -f1
}
leader_field() {
  curl -sk -m 20 "$api/sys/leader" | sed -n "s/.*\"$1\" *: *\(true\|false\).*/\1/p"
}
if systemctl is-active --quiet openbao; then
  echo "openbao active"
  echo "ha-enabled $(leader_field ha_enabled)"
  echo "is-self $(leader_field is_self)"
  echo "root-token $(hash_of /etc/openbao/root-token)"
  echo "unseal-keys $(hash_of /etc/openbao/unseal-keys)"
  echo "client-token $(hash_of /etc/xroad/secret-store-client-token)"
  echo "upstream-env-size $(stat -c %s /etc/openbao/openbao.env)"
  echo "upstream-env-md5 $(md5sum /etc/openbao/openbao.env | cut -d ' ' -f1)"
  echo "upstream-env-packaged-md5 $(dpkg-query -W -f='${Conffiles}\n' openbao 2>/dev/null | awk '$1 == "/etc/openbao/openbao.env" {print $2}')"
  echo "dpkg-leftovers $(find /etc/openbao -maxdepth 1 \( -name '*.dpkg-dist' -o -name '*.dpkg-old' -o -name '*.dpkg-new' \) | wc -l)"
  echo "xroad-env-owner-mode $(stat -c '%U:%G:%a' /etc/openbao/xroad-openbao.env)"
  echo "unit-drop-ins $(systemctl cat openbao | sed -n 's/^# \(\/.*\.conf\)$/\1/p' | paste -sd, -)"
  echo "unit-env-files $(systemctl show openbao -p EnvironmentFiles --value || echo unreadable)"
  echo "etc-drop-in-dir $([ -e /etc/systemd/system/openbao.service.d ] && echo present || echo absent)"
  echo "pins $(status_of "xrd-secret/signer/token-pins/$1/?list=true")"
  echo "first-node-tls-key $(status_of "xrd-secret/tls/admin-service/$2")"
  echo "ds-list $(status_of "xrd-ds-secret/metadata/ds?list=true")"
  echo "issuer-key $(status_of "xrd-ds-secret/data/ds/issuer-key")"
else
  echo "openbao inactive"
fi
if systemctl is-active --quiet xroad-center; then
  echo "xroad-center active"
  for service in admin-service management-service; do
    echo "tls/$service/$1 $(status_of "xrd-secret/tls/$service/$1")"
    echo "tls/$service $(status_of "xrd-secret/tls/$service")"
  done
else
  echo "xroad-center inactive"
fi
EOF

admin_api_change_member_class() {
  printf '%s\n' "$ADMIN_PASSWORD" | host_exec_env "$1" "XROAD_ADMIN_USER=$ADMIN_USER" -- bash -c "$ADMIN_API_CHANGE_SCRIPT" bash "$PROBE_MEMBER_CLASS" "$2"
}

certificate_fingerprint() {
  host_exec "$1" bash -c "echo | timeout 10 openssl s_client -connect '$2' -servername '$3' 2>/dev/null | openssl x509 -noout -fingerprint -sha256" 2>/dev/null
}

certificate_names() {
  host_exec "$1" bash -c "echo | timeout 10 openssl s_client -connect '$2' -servername '$3' 2>/dev/null | openssl x509 -noout -ext subjectAltName" 2>/dev/null
}

TLS_NAME_ROW_PATTERN='^xroad\.(admin|management)-service\.tls\.certificate-provisioning\.(common-name|alt-names|ip-subject-alt-names)$'

# Prints the value of the row KEY ($2) from the db_property.sh list output ($1); fails when there is no such row.
tls_row_value() {
  awk -F'\t' -v key="$2" '$1 == key {found = 1; print $2} END {exit !found}' <<<"$1"
}

# Succeeds when the row KEY ($1) with value VALUE ($2) matches EXPECTED ($3): an address row holds the expected
# address among its entries, any other row equals it.
tls_row_matches() {
  if [[ "$1" == *.ip-subject-alt-names ]]; then
    tr ',' '\n' <<<"$2" | grep -qxF "$3"
  else
    [[ "$2" == "$3" ]]
  fi
}

# Sets expected_cn, expected_dns (comma separated) and expected_ip of NODE ($1) in the caller's variables, as the
# node's Central Server preseed gives them: the node address, the node name, the cluster name and the node address.
expected_tls_names() {
  expected_cn=$(host_address "$1")
  expected_dns=$expected_cn
  [[ "$1" == "$expected_cn" ]] || expected_dns+=",$1"
  expected_dns+=",$cluster_name"
  expected_ip=$(host_ip "$1" "$1")
}

# Checks the six TLS name rows of NODE ($1, HA node name $2) and that no shared TLS name row exists.
check_tls_name_rows() {
  local node=$1 node_name=$2 expected_cn expected_dns expected_ip node_rows shared_rows service key row_key expected value
  expected_tls_names "$node"
  if ! node_rows=$(host_exec "$node" /usr/share/xroad/scripts/db_property.sh list --node "$node_name" 2>&1); then
    fail "cannot list the rows of $node_name on $node: $node_rows"
    return
  fi
  for service in admin-service management-service; do
    for key in common-name alt-names ip-subject-alt-names; do
      case "$key" in
        common-name) expected=$expected_cn ;;
        alt-names) expected=$expected_dns ;;
        *) expected=$expected_ip ;;
      esac
      row_key="xroad.$service.tls.certificate-provisioning.$key"
      if ! value=$(tls_row_value "$node_rows" "$row_key"); then
        fail "$node holds no row $row_key for $node_name"
      elif [[ -n "$expected" ]] && tls_row_matches "$row_key" "$value" "$expected"; then
        pass "$node row $row_key of $node_name is '$value'"
      else
        fail "$node row $row_key of $node_name is '$value', expected '$expected'"
      fi
    done
  done
  if ! shared_rows=$(host_exec "$node" /usr/share/xroad/scripts/db_property.sh list 2>&1); then
    fail "cannot list the shared rows on $node: $shared_rows"
    return
  fi
  shared_rows=$(cut -f1 <<<"$shared_rows" | grep -E "$TLS_NAME_ROW_PATTERN")
  if [[ -z "$shared_rows" ]]; then
    pass "$node holds no shared TLS name row"
  else
    fail "$node holds shared TLS name rows: $(tr '\n' ' ' <<<"$shared_rows")"
  fi
}

# Checks that ports 4000 and 4002 of NODE ($1) serve certificates carrying the preseeded names and address.
check_tls_certificate_names() {
  local node=$1 expected_cn expected_dns expected_ip port names name
  expected_tls_names "$node"
  if [[ -z "$expected_cn" || -z "$expected_ip" ]]; then
    fail "cannot work out the expected certificate names of $node (name '$expected_cn', address '$expected_ip')"
    return
  fi
  for port in 4000 4002; do
    names=$(certificate_names "$node" "127.0.0.1:$port" "$expected_cn")
    for name in $(tr ',' ' ' <<<"$expected_dns") "IP Address:$expected_ip"; do
      [[ "$name" == "IP Address:"* ]] || name="DNS:$name"
      if tr ',' '\n' <<<"$names" | sed 's/^ *//' | grep -qxF "$name"; then
        pass "$node certificate on port $port carries $name"
      else
        fail "$node certificate on port $port does not carry $name: $names"
      fi
    done
  done
}

# Prints the value of the line NAME ($2) in the "<name> <value>" output $1.
status_field() {
  awk -v key="$2" '$1 == key {print $2}' <<<"$1"
}

ROOT_TOKEN_HASHES=""
UNSEAL_KEYS_HASHES=""
CLIENT_TOKEN_HASHES=""
OPENBAO_API_PORT=8200
ACTIVE_OPENBAO_NODES=0

# Checks the OpenBao cluster state of NODE ($1, HA node name $2; $3 is the HA node name of the first node) from the
# status lines $4 of OPENBAO_STATUS_SCRIPT, collects the file hashes for the comparison between nodes and counts the
# node when its OpenBao is active.
check_openbao_node() {
  local node=$1 node_name=$2 first_name=$3 status=$4 expected_cn expected_dns expected_ip names name value hash reason expected_hash
  value=$(status_field "$status" ha-enabled)
  if [[ "$value" == "true" ]]; then
    pass "$node OpenBao has HA enabled"
  else
    fail "$node OpenBao does not report HA enabled (ha_enabled '$value')"
  fi
  value=$(status_field "$status" is-self)
  case "$value" in
    true)
      pass "$node OpenBao is active"
      ACTIVE_OPENBAO_NODES=$((ACTIVE_OPENBAO_NODES + 1))
      ;;
    false) pass "$node OpenBao is standby" ;;
    *) fail "cannot tell whether the OpenBao of $node is active or standby (is_self '$value')" ;;
  esac
  for name in root-token unseal-keys client-token; do
    hash=$(status_field "$status" "$name")
    if [[ -z "$hash" ]]; then
      fail "cannot read the $name file hash on $node"
      continue
    fi
    case "$name" in
      root-token) ROOT_TOKEN_HASHES+="$hash"$'\n' ;;
      unseal-keys) UNSEAL_KEYS_HASHES+="$hash"$'\n' ;;
      *) CLIENT_TOKEN_HASHES+="$hash"$'\n' ;;
    esac
  done
  value=$(status_field "$status" upstream-env-size)
  if [[ "$value" == "0" ]]; then
    pass "$node upstream /etc/openbao/openbao.env is empty as packaged"
  else
    fail "$node upstream /etc/openbao/openbao.env has $value bytes, expected 0"
  fi
  value=$(status_field "$status" upstream-env-md5)
  expected_hash=$(status_field "$status" upstream-env-packaged-md5)
  if [[ -n "$expected_hash" && "$value" == "$expected_hash" ]]; then
    pass "$node upstream /etc/openbao/openbao.env has the packaged md5"
  else
    fail "$node upstream /etc/openbao/openbao.env md5 '$value' differs from the packaged md5 '$expected_hash'"
  fi
  value=$(status_field "$status" dpkg-leftovers)
  if [[ "$value" == "0" ]]; then
    pass "$node /etc/openbao holds no .dpkg-dist, .dpkg-old or .dpkg-new file"
  else
    fail "$node /etc/openbao holds $value .dpkg-dist, .dpkg-old or .dpkg-new files"
  fi
  value=$(status_field "$status" xroad-env-owner-mode)
  if [[ "$value" == "openbao:xroad:640" ]]; then
    pass "$node /etc/openbao/xroad-openbao.env is owned by openbao:xroad with mode 640"
  else
    fail "$node /etc/openbao/xroad-openbao.env has owner:group:mode '$value', expected openbao:xroad:640"
  fi
  value=$(status_field "$status" unit-drop-ins)
  if [[ "$value" == "/usr/lib/systemd/system/openbao.service.d/xroad.conf" ]]; then
    pass "$node openbao unit has only the packaged drop-in /usr/lib/systemd/system/openbao.service.d/xroad.conf"
  else
    fail "$node openbao unit drop-ins are '$value', expected only /usr/lib/systemd/system/openbao.service.d/xroad.conf"
  fi
  value=$(status_field "$status" unit-env-files)
  if [[ -z "$value" ]]; then
    pass "$node openbao unit loads no environment file"
  else
    fail "$node openbao unit loads the environment file '$value', expected none"
  fi
  value=$(status_field "$status" etc-drop-in-dir)
  if [[ "$value" == "absent" ]]; then
    pass "$node has no /etc/systemd/system/openbao.service.d"
  else
    fail "$node has /etc/systemd/system/openbao.service.d"
  fi
  value=$(status_field "$status" first-node-tls-key)
  if [[ "$value" == "200" ]]; then
    pass "$node reads tls/admin-service/$first_name with its own client token"
  else
    fail "$node cannot read tls/admin-service/$first_name with its own client token (HTTP '$value')"
  fi
  value=$(status_field "$status" ds-list)
  case "$value" in
    200 | 404) pass "$node lists the ds mount with its own client token (HTTP $value)" ;;
    *) fail "$node cannot list the ds mount with its own client token (HTTP '$value')" ;;
  esac
  value=$(status_field "$status" issuer-key)
  if [[ "$value" == "200" ]]; then
    pass "$node reads the issuer-key of the ds mount with its own client token"
  else
    fail "$node cannot read the issuer-key of the ds mount with its own client token (HTTP '$value')"
  fi
  value=$(status_field "$status" pins)
  case "$value" in
    200) pass "$node holds PINs under signer/token-pins/$node_name/" ;;
    404)
      reason=$(software_token_skip_reason "$node")
      if [[ -n "$reason" ]] && initialization_expected; then
        fail "$node holds no PINs under signer/token-pins/$node_name/: $reason"
      elif [[ -n "$reason" ]]; then
        echo "INFO: no PINs under signer/token-pins/$node_name/ expected on $node: $reason"
      else
        fail "$node signer runs but holds no PINs under signer/token-pins/$node_name/"
      fi
      ;;
    *) fail "cannot tell whether $node holds PINs under signer/token-pins/$node_name/ (HTTP '$value')" ;;
  esac
  expected_tls_names "$node"
  names=$(certificate_names "$node" "$expected_ip:$OPENBAO_API_PORT" "$expected_cn")
  for name in "DNS:$expected_cn" "IP Address:$expected_ip"; do
    if tr ',' '\n' <<<"$names" | sed 's/^ *//' | grep -qxF "$name"; then
      pass "$node OpenBao certificate carries $name"
    else
      fail "$node OpenBao certificate does not carry $name: $names"
    fi
  done
}

# Checks the hash list $1 (one per line) of the file $2 read from $3 nodes: every node reported one, and the hashes
# are all equal ($4 is "equal") or all different ($4 is "different").
check_hashes() {
  local list=$1 label=$2 expected_count=$3 relation=$4 total distinct
  total=$(grep -c . <<<"$list")
  distinct=$(grep . <<<"$list" | sort -u | wc -l | tr -d ' ')
  if [[ "$total" -ne "$expected_count" ]]; then
    fail "the $label hashes of $total of $expected_count nodes were read"
  elif [[ "$relation" == equal && "$distinct" -eq 1 ]]; then
    pass "the $label files of the $total nodes are identical"
  elif [[ "$relation" == different && "$distinct" -eq "$total" ]]; then
    pass "the $label files of the $total nodes all differ"
  else
    fail "the $label files of the $total nodes are not $relation ($distinct distinct hashes)"
  fi
}

# Prints why the software token of NODE ($1) cannot be checked; prints nothing when its signer runs and its software
# token is initialised.
software_token_skip_reason() {
  local response state
  if ! host_exec "$1" systemctl is-active --quiet xroad-signer; then
    echo "its signer is not running"
    return
  fi
  response=$(admin_api_status "$1" initialization/status)
  if [[ -z "$response" ]]; then
    echo "its admin API does not answer"
    return
  fi
  state=$(jq -r '.software_token_init_status // empty' <<<"$response" 2>/dev/null)
  [[ "$state" == "INITIALIZED" ]] || echo "its software token is not initialised"
}

# True when the cluster is expected to be initialised: CHECK_CS_INITIALIZED (true or false), else xroad_cs_initialize
# of the inventory. The dev env profile leaves node 2 uninitialised and runs the checks with CHECK_CS_INITIALIZED=false.
initialization_expected() {
  [[ "$INIT_EXPECTED" == true ]]
}

# Stops with exit code 2 unless the initialisation flag value ($1) is exactly true or false.
require_boolean_init_flag() {
  case "$1" in
    true | false) ;;
    *)
      echo "ERROR: CHECK_CS_INITIALIZED, or xroad_cs_initialize of $INVENTORY, must be exactly true or false; got '$1'" >&2
      exit 2
      ;;
  esac
}

# Prints the instance identifier NODE ($1) reports through the admin API; nothing when it reports none.
instance_identifier_of() {
  jq -r '.instance_identifier // empty' <<<"$(admin_api_status "$1" initialization/status)" 2>/dev/null
}

# True when exactly COUNT ($2) identifiers follow the expected identifier ($1) and each of them is non-empty and equal to it.
all_report_identifier() {
  local expected=$1 count=$2 identifier
  shift 2
  [[ -n "$expected" && $# -eq $count ]] || return 1
  for identifier in "$@"; do
    [[ -n "$identifier" && "$identifier" == "$expected" ]] || return 1
  done
}

# Checks that the software token of NODE ($1) is logged in, read through the admin API of the node (retried until a
# deadline, because autologin runs a few seconds after the signer starts).
check_token_login() {
  local node=$1 deadline logged_in
  deadline=$((SECONDS + CS_WRITE_WAIT))
  while :; do
    logged_in=$(software_token_login_state "$node")
    [[ "$logged_in" == "true" ]] && break
    ((SECONDS >= deadline)) && break
    sleep 5
  done
  if [[ "$logged_in" == "true" ]]; then
    pass "$node software token is logged in"
  else
    fail "$node software token is not logged in (logged_in='$logged_in')"
  fi
}

running_of() {
  local host
  for host in $1; do
    host_state_is "$host" RUNNING && echo "$host"
  done
}

load_inventory
db_host=$(inventory_value lb database_host)
write_port=$(inventory_value lb db_write_port)
read_port=$(inventory_value lb db_read_port)
admin_database_password=$(inventory_value lb database_admin_password)
load_admin_password
db_nodes=$(group_hosts db_nodes)
etcd_nodes=$(group_hosts etcd_nodes)
lb_node=$(group_hosts lb | head -n 1)
cluster_name=$(inventory_value "$lb_node" cluster_name)
nodes=$(group_hosts cs_nodes)
first_node=$(head -n 1 <<<"$nodes")
INIT_EXPECTED="${CHECK_CS_INITIALIZED:-$(inventory_value "$first_node" "xroad_cs_initialize | default(false) | bool | lower")}"
if [[ -z "$db_host" || -z "$db_nodes" || -z "$etcd_nodes" || -z "$write_port" || -z "$read_port" || -z "$lb_node" || -z "$cluster_name" || -z "$first_node" ]]; then
  echo "FAIL: cannot read the database, etcd, load balancer, cluster name and nodes from $INVENTORY" >&2
  exit 1
fi
require_boolean_init_flag "$INIT_EXPECTED"
EXPECTED_INSTANCE_IDENTIFIER=""
if initialization_expected; then
  EXPECTED_INSTANCE_IDENTIFIER=$(inventory_value "$first_node" "xroad_cs_instance_identifier | default('DEV')")
  if [[ -z "$EXPECTED_INSTANCE_IDENTIFIER" ]]; then
    echo "ERROR: cannot read xroad_cs_instance_identifier from $INVENTORY" >&2
    exit 2
  fi
fi

running_db=$(running_of "$db_nodes")
running_etcd=$(running_of "$etcd_nodes")
if [[ -z "$running_db" ]]; then
  echo "FAIL: no database host is running" >&2
  exit 1
fi
running_db_json=$(printf '%s\n' $running_db | jq -R . | jq -sc .)

# One running leader and every other running database host streaming; members on stopped hosts are ignored.
patroni_converged() {
  jq -e --argjson running "$running_db_json" '
    [.[] | select(.Member as $m | $running | index($m))] as $members
    | ([$members[] | select(.Role == "Leader" and .State == "running")] | length) == 1
      and ([$members[] | select(.Role != "Leader")] | length) == (($running | length) - 1)
      and all($members[] | select(.Role != "Leader"); .State == "streaming")' >/dev/null 2>&1 <<<"$1"
}

members=""
deadline=$((SECONDS + PATRONI_WAIT))
# shellcheck disable=SC2086
until members=$(patroni_members $running_db) && patroni_converged "$members"; do
  ((SECONDS >= deadline)) && break
  sleep 3
done
if [[ -n "$members" ]] && patroni_converged "$members"; then
  leader_node=$(jq -r --argjson running "$running_db_json" '.[] | select(.Role == "Leader" and (.Member as $m | $running | index($m))) | .Member' <<<"$members")
  replica_nodes=$(jq -r --argjson running "$running_db_json" '.[] | select(.Role != "Leader" and (.Member as $m | $running | index($m))) | .Member' <<<"$members")
  pass "Patroni leader is $leader_node"
  for replica in $replica_nodes; do
    pass "Patroni replica $replica is streaming, replay lag $(jq -r --arg h "$replica" '.[] | select(.Member == $h) | .["Replay Lag"]' <<<"$members")"
  done
  [[ -n "$replica_nodes" ]] || pass "no other database host is running; the leader runs alone"
else
  fail "Patroni did not converge to one leader with streaming replicas on $(tr '\n' ' ' <<<"$running_db")within ${PATRONI_WAIT}s: $(jq -c '.' <<<"$members" 2>/dev/null)"
  exit 1
fi

etcd_total=$(wc -w <<<"$etcd_nodes" | tr -d " ")
etcd_quorum=$((etcd_total / 2 + 1))
etcd_healthy=0
for member in $etcd_nodes; do
  if ! host_state_is "$member" RUNNING; then
    echo "INFO: etcd member $member is stopped"
    continue
  fi
  healthy=false
  for _ in $(seq 1 30); do
    if host_exec "$member" etcdctl --endpoints="http://127.0.0.1:$ETCD_CLIENT_PORT" endpoint health >/dev/null 2>&1; then
      healthy=true
      break
    fi
    sleep 2
  done
  if $healthy; then
    pass "etcd member $member is healthy"
    etcd_healthy=$((etcd_healthy + 1))
  else
    fail "etcd member $member is running but not healthy"
  fi
done
if [[ $etcd_healthy -ge $etcd_quorum ]]; then
  pass "etcd has quorum: $etcd_healthy of $etcd_total members healthy, $etcd_quorum needed"
else
  fail "etcd has no quorum: $etcd_healthy of $etcd_total members healthy, $etcd_quorum needed"
fi
member_count=$(host_exec "$(head -n 1 <<<"$running_etcd")" etcdctl --endpoints="http://127.0.0.1:$ETCD_CLIENT_PORT" member list 2>/dev/null | wc -l | tr -d " ")
if [[ "$member_count" -eq "$etcd_total" ]]; then
  pass "etcd has $member_count members, as the inventory lists"
else
  fail "etcd has $member_count members, the inventory lists $etcd_total"
fi

databases=$(psql_on "$leader_node" "SELECT datname FROM pg_database" 2>&1)
for database in "${CENTRAL_SERVER_DATABASES[@]}"; do
  if grep -qx "$database" <<<"$databases"; then
    pass "$database exists on the leader $leader_node"
  else
    fail "$database not found on the leader $leader_node"
  fi
done

pg_query_through() {
  psql_through "$leader_node" "$cluster_name" "$1" "$admin_database_password" "$2" 2>&1
}

marker="check-$(date -u +%Y%m%dT%H%M%SZ)-$$"
written=""
for _ in $(seq 1 30); do
  written=$(pg_query_through "$write_port" "CREATE TABLE IF NOT EXISTS cluster_probe (marker text PRIMARY KEY, written_at timestamptz DEFAULT now()); INSERT INTO cluster_probe (marker) VALUES ('$marker')")
  [[ "$written" == *"INSERT 0 1" ]] && break
  sleep 2
done
if [[ "$written" == *"INSERT 0 1" ]]; then
  pass "write through $cluster_name:$write_port succeeded"
else
  fail "write through $cluster_name:$write_port failed: $written"
fi
seen=$(psql_on "$leader_node" "SELECT count(*) FROM cluster_probe WHERE marker = '$marker'" 2>&1)
if [[ "$seen" == "1" ]]; then
  pass "marker written through $cluster_name:$write_port is on the leader $leader_node"
else
  fail "marker written through $cluster_name:$write_port is not on the leader $leader_node ('$seen')"
fi
for replica in $replica_nodes; do
  seen=""
  for _ in $(seq 1 15); do
    seen=$(psql_on "$replica" "SELECT count(*) FROM cluster_probe WHERE marker = '$marker'" 2>&1)
    [[ "$seen" == "1" ]] && break
    sleep 1
  done
  if [[ "$seen" == "1" ]]; then
    pass "marker is visible on the replica $replica"
  else
    fail "marker is not visible on the replica $replica ('$seen')"
  fi
done

if [[ -n "$replica_nodes" ]]; then
  rejected=""
  recovery=""
  for _ in $(seq 1 20); do
    rejected=$(pg_query_through "$read_port" "INSERT INTO cluster_probe (marker) VALUES ('$marker-read-only')")
    recovery=$(pg_query_through "$read_port" "SELECT pg_is_in_recovery()")
    grep -q "read-only transaction" <<<"$rejected" && [[ "$recovery" == "t" ]] && break
    sleep 2
  done
  if grep -q "read-only transaction" <<<"$rejected"; then
    pass "write through the read-only address $cluster_name:$read_port is rejected"
  else
    fail "write through the read-only address $cluster_name:$read_port was not rejected: $rejected"
  fi
  if [[ "$recovery" == "t" ]]; then
    pass "the read-only address $cluster_name:$read_port reaches a replica"
  else
    fail "the read-only address $cluster_name:$read_port did not reach a replica: $recovery"
  fi
else
  refused=false
  for _ in $(seq 1 20); do
    if ! pg_query_through "$read_port" "SELECT 1" >/dev/null; then
      refused=true
      break
    fi
    sleep 2
  done
  if $refused; then
    pass "the read-only address $cluster_name:$read_port refuses connections while only the leader runs"
  else
    fail "the read-only address $cluster_name:$read_port accepts connections while only the leader runs"
  fi
fi

node_names=()
instance_identifiers=()
first_name=$(inventory_value "$first_node" xroad_cs_ha_node_name)
openbao_nodes=0
for node in $nodes; do
  expected_name=$(inventory_value "$node" xroad_cs_ha_node_name)

  if host_state_is "$node" RUNNING; then
    local_postgres=$(host_exec "$node" bash -c 'if pgrep -x postgres >/dev/null || ss -ltn "sport = :5432" | grep -q LISTEN; then echo present; else echo absent; fi' 2>/dev/null)
  else
    local_postgres=""
  fi
  case "$local_postgres" in
    absent) pass "$node runs no local PostgreSQL" ;;
    present) fail "$node runs a local PostgreSQL" ;;
    *) fail "cannot tell whether $node runs a local PostgreSQL: the node is stopped or unreachable" ;;
  esac

  url=$(host_exec "$node" crudini --get /etc/xroad/db.properties '' spring.datasource.url 2>&1)
  configured_host=$(sed -n 's#^jdbc:postgresql://\([^/]*\)/centerui_production.*#\1#p' <<<"$url")
  if [[ "$configured_host" == "$db_host" ]]; then
    pass "$node database host is the write address $db_host"
  else
    fail "$node database host is '$configured_host', expected the write address $db_host"
  fi

  configured_name=$(host_exec "$node" crudini --get /etc/xroad/conf.d/node.ini node name 2>/dev/null)
  node_names+=("$configured_name")
  if [[ -n "$expected_name" && "$configured_name" == "$expected_name" ]]; then
    pass "$node node.ini carries HA node name $configured_name"
  else
    fail "$node node.ini carries HA node name '$configured_name', expected '$expected_name'"
  fi

  deadline=$((SECONDS + CS_WRITE_WAIT))
  while :; do
    status=$(admin_api_status "$node")
    ha_configured=$(jq -r '.high_availability_status.is_ha_configured' <<<"$status" 2>/dev/null)
    node_name=$(jq -r '.high_availability_status.node_name' <<<"$status" 2>/dev/null)
    [[ "$ha_configured" == "true" && "$node_name" == "$expected_name" ]] && break
    ((SECONDS >= deadline)) && break
    sleep 5
  done
  if [[ "$ha_configured" == "true" && "$node_name" == "$expected_name" ]]; then
    pass "$node admin API reports HA node name $node_name"
  else
    fail "$node admin API reports is_ha_configured=$ha_configured node_name=$node_name, expected node_name=$expected_name"
  fi

  node_status=""
  if host_state_is "$node" RUNNING; then
    node_status=$(host_exec "$node" bash -c "$OPENBAO_STATUS_SCRIPT" bash "$expected_name" "$first_name" 2>/dev/null)
  fi

  if [[ "$(status_field "$node_status" openbao)" == "active" ]]; then
    check_openbao_node "$node" "$expected_name" "$first_name" "$node_status"
    openbao_nodes=$((openbao_nodes + 1))
  else
    echo "INFO: skipping the OpenBao cluster checks on $node: its OpenBao is not running"
  fi

  if [[ "$(status_field "$node_status" xroad-center)" == "active" ]]; then
    for service in admin-service management-service; do
      node_secret="tls/$service/$expected_name"
      node_secret_status=$(awk -v key="$node_secret" '$1 == key {print $2}' <<<"$node_status")
      plain_secret_status=$(awk -v key="tls/$service" '$1 == key {print $2}' <<<"$node_status")
      if [[ "$node_secret_status" == "200" ]]; then
        pass "$node OpenBao holds $node_secret"
      else
        fail "$node OpenBao does not hold $node_secret (HTTP '$node_secret_status')"
      fi
      case "$plain_secret_status" in
        404) pass "$node OpenBao holds no shared tls/$service secret" ;;
        200) fail "$node OpenBao holds the shared tls/$service secret" ;;
        *) fail "cannot tell whether $node OpenBao holds the shared tls/$service secret (HTTP '$plain_secret_status')" ;;
      esac
    done
    check_tls_name_rows "$node" "$expected_name"
    check_tls_certificate_names "$node"
    reason=$(software_token_skip_reason "$node")
    if [[ -n "$reason" ]] && initialization_expected; then
      fail "$node software token is not usable: $reason"
    elif [[ -n "$reason" ]]; then
      echo "INFO: skipping the software token check on $node: $reason"
    else
      check_token_login "$node"
    fi
    if initialization_expected; then
      instance_identifiers+=("$(instance_identifier_of "$node")")
    fi
  else
    echo "INFO: skipping the OpenBao and TLS name checks on $node: its admin service is not running"
  fi
done

node_count=$(wc -w <<<"$nodes" | tr -d " ")
if [[ $openbao_nodes -lt $node_count ]]; then
  fail "OpenBao runs on $openbao_nodes of $node_count nodes, the inventory lists $node_count"
fi
if [[ $openbao_nodes -gt 0 ]]; then
  if [[ $ACTIVE_OPENBAO_NODES -eq 1 ]]; then
    pass "exactly one OpenBao node is active; the other $((openbao_nodes - 1)) are standby"
  else
    fail "$ACTIVE_OPENBAO_NODES OpenBao nodes are active, expected exactly one"
  fi
  check_hashes "$ROOT_TOKEN_HASHES" "root token" "$openbao_nodes" equal
  check_hashes "$UNSEAL_KEYS_HASHES" "unseal keys" "$openbao_nodes" equal
  check_hashes "$CLIENT_TOKEN_HASHES" "client token" "$openbao_nodes" different
fi

if initialization_expected; then
  if all_report_identifier "$EXPECTED_INSTANCE_IDENTIFIER" "$node_count" ${instance_identifiers[@]+"${instance_identifiers[@]}"}; then
    pass "all $node_count nodes report the instance identifier $EXPECTED_INSTANCE_IDENTIFIER"
  else
    fail "the $node_count nodes do not all report the instance identifier '$EXPECTED_INSTANCE_IDENTIFIER' of the inventory: '${instance_identifiers[*]+"${instance_identifiers[*]}"}'"
  fi
fi

proof_description=""
proof_output=""
proof_landed=false
deadline=$((SECONDS + CS_WRITE_WAIT))
until $proof_landed; do
  proof_description="probe $(date -u +%Y%m%dT%H%M%SZ)"
  if proof_output=$(admin_api_change_member_class "$first_node" "$proof_description" 2>&1); then
    in_database=$(psql_on "$leader_node" \
      "SELECT description FROM centerui.member_classes WHERE code = '$PROBE_MEMBER_CLASS'" centerui_production 2>&1)
    [[ "$in_database" == "$proof_description" ]] && proof_landed=true
    proof_output="read back through the admin API; the database row on $leader_node is '$in_database'"
  fi
  $proof_landed && break
  ((SECONDS >= deadline)) && break
  sleep 5
done
if $proof_landed; then
  pass "admin API change on $first_node (member class $PROBE_MEMBER_CLASS) is read back and found in the database on the leader $leader_node"
else
  fail "admin API change on $first_node did not land on the leader $leader_node within ${CS_WRITE_WAIT}s: $proof_output"
fi

if [[ $(printf '%s\n' "${node_names[@]}" | sort -u | wc -l) -eq ${#node_names[@]} ]]; then
  pass "HA node names are distinct: ${node_names[*]}"
else
  fail "HA node names are not distinct: ${node_names[*]}"
fi

lb_address=$(host_ip "$first_node" "$lb_node")
resolved=$(host_exec "$first_node" getent hosts "$cluster_name" | awk '{print $1}')
if [[ -n "$lb_address" && "$resolved" == "$lb_address" ]]; then
  pass "$cluster_name resolves to $lb_node ($lb_address) on $first_node"
else
  fail "$cluster_name resolves to '$resolved' on $first_node, expected $lb_address"
fi

tcp_ports=$(inventory_list "$lb_node" lb_tcp_ports) || tcp_ports=""
if [[ -z "$tcp_ports" ]]; then
  fail "cannot read the list lb_tcp_ports of $lb_node from $INVENTORY"
elif ! grep -qvxF 80 <<<"$tcp_ports"; then
  fail "lb_tcp_ports of $lb_node lists no Issuer Service port besides 80"
fi
for port in $tcp_ports; do
  if [[ "$port" == "80" ]]; then
    code=$(host_exec "$first_node" curl -s -o /dev/null -m 10 -w '%{http_code}' "http://$cluster_name:$port/")
    if [[ "$code" =~ ^[1-5][0-9][0-9]$ ]]; then
      pass "http://$cluster_name:$port answers HTTP $code"
    else
      fail "http://$cluster_name:$port gave no HTTP response"
    fi
    continue
  fi
  through=$(certificate_fingerprint "$first_node" "$cluster_name:$port" "$cluster_name")
  direct=$(certificate_fingerprint "$first_node" "$(host_address "$first_node"):$port" "$cluster_name")
  names=$(certificate_names "$first_node" "$cluster_name:$port" "$cluster_name")
  if [[ -n "$through" && "$through" == "$direct" ]]; then
    pass "$cluster_name:$port serves the certificate of $first_node"
  else
    fail "$cluster_name:$port serves '$through', $first_node serves '$direct'"
  fi
  if grep -q "DNS:$cluster_name" <<<"$names"; then
    pass "certificate on $cluster_name:$port carries $cluster_name"
  else
    fail "certificate on $cluster_name:$port does not carry $cluster_name"
  fi
done

if [[ $FAILURES -gt 0 ]]; then
  echo "$FAILURES check(s) failed" >&2
  exit 1
fi
echo "All checks passed"
