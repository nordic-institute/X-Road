#!/bin/bash
# Builds and checks the starting point of the upgrade from X-Road 7: a two-node X-Road 7 Central Server cluster
# on the LXD cluster of the cluster inventory (CLUSTER_INVENTORY, default inventory.yml).
#
#   base [--from=VERSION] [ansible options]
#       Builds the database layer (etcd, Patroni, load balancer, hurl host) with start-cluster.sh, installs the
#       X-Road 7 version VERSION (default 7.8.3) on the cs_nodes with the roles of its git tag
#       (development/ansible/upgrade-from-7/xroad_cs_7x_base.yml), initialises every node through
#       cs-7x-init.hurl, creates the configuration signing keys of every node (create-signing-keys.sh), takes the
#       LXD snapshot custom of all cluster containers and runs check.
#       The ansible options go to start-cluster.sh and to the base play, for example
#       -e patroni_postgresql_version=15 or -e xroad7_package_repo="deb ...".
#       It refuses a cs_nodes container that exists and is not running, and a node that already has an
#       xroad-center package; a second run on the same cluster therefore changes nothing.
#   check [--from=VERSION]
#       Read-only checks of every Central Server node: the package version, no failed X-Road unit, the admin UI
#       on port 4000, the database host, and the initialisation status.
#   upgrade --mode=upgrade-all|join [--restore] [--migration-cli=JAR] [ansible options]
#       Runs the upgrade play (development/ansible/xroad_cs_upgrade_from_7.yml) over the cs_nodes and then checks every
#       node the play upgraded: package version 8.*, every xroad-* unit active, the node name of node.ini equal to the
#       ha-node-name of X-Road 7, and the TLS key names under the node-scoped OpenBao paths. --restore first restores
#       the snapshot custom of the database, load balancer and Central Server containers. JAR defaults to the shadow
#       jar of tool/migration-cli in this checkout; the script exits 1 before any change, printing the Gradle command,
#       when it is missing. The ansible options pass through to the play, for example --limit xrd-cs1; the nodes
#       outside the limit are not checked.
#       In the mode upgrade-all the play upgrades every cs_nodes host in one run: node 1 first, then each further
#       node, which joins the OpenBao cluster of node 1. When the run covers more than one node, the script also
#       checks that OpenBao has one member for each node and one active member, then runs the operator steps of the
#       upgrade guide, each logged: a software token login on every cs_nodes host (init-nodes.sh with
#       cs-node-token-login.hurl) and the Issuer Service set-up on the first node (development/ansible/
#       xroad_cs_upgrade_from_7_issuer_service.yml, which needs xroad_cs_issuer_host in the inventory); it ends with
#       check-cluster.sh. A single-node run skips the OpenBao check, the operator steps and check-cluster.sh.
#       In the mode join the play upgrades only the first cs_nodes host. After its checks the script deletes every
#       further cs_nodes container, which also deletes its snapshot custom; runs the cluster play of start-cluster.sh
#       (--skip-init-nodes --tags init,cs, on the Ubuntu release of base) over all cs_nodes, which installs each further node as a fresh X-Road 8
#       node and joins it to the OpenBao cluster of the first node; initialises the nodes (init-nodes.sh) and creates
#       their signing keys (create-signing-keys.sh); checks the first node again, checks each further node (version
#       8.*, every xroad-* unit active, the node name of the inventory) and runs check-cluster.sh. The ansible options
#       pass through to the upgrade play and to start-cluster.sh, so --limit is refused.
#
# Exit codes: 0 ok; 1 usage error or a precondition failed before any change; 2 an Ansible play, the restore, the
# initialisation or an operator step failed; 3 a check failed.
#
# The 8 package build must exist (scripts/build-native-packages.sh -r noble), because start-cluster.sh builds the
# package repository from it. The X-Road 7 packages come from the public X-Road repository, which publishes amd64
# only. On an aarch64 LXD host they are the build of the tag in XROAD7_PACKAGES_DIR (default: the build directory
# src/packages/build/ubuntu24.04 of a checkout of the tag next to this one, named xroad-VERSION); base exits 1
# before any change, printing the build commands, when that directory has no xroad-centralserver_*.deb.
set -uo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
source "../../lib/base-script.sh"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

BASE_PLAYBOOK="$(realpath ../../../development/ansible/upgrade-from-7/xroad_cs_7x_base.yml)"
UPGRADE_PLAYBOOK="$(realpath ../../../development/ansible/xroad_cs_upgrade_from_7.yml)"
INIT_SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-7x-init.hurl)"
TOKEN_LOGIN_SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-node-token-login.hurl)"
ISSUER_PLAYBOOK="$(realpath ../../../development/ansible/xroad_cs_upgrade_from_7_issuer_service.yml)"
ANSIBLE_CFG="$(realpath ../config/ansible.cfg)"
SNAPSHOT_SCRIPT="../scripts/snapshot-containers.sh"
RESTORE_SCRIPT="../scripts/restore-containers.sh"
CHECKOUT_TOP="$(cd ../../.. && pwd)"
MIGRATION_CLI_JAR_PATH=src/tool/migration-cli/build/libs/migration-cli-1.0.jar
DEFAULT_FROM=7.8.3
UBUNTU_RELEASE=noble
CHECK_WAIT="${UPGRADE_CHECK_WAIT:-180}"
PATRONI_WAIT="${UPGRADE_PATRONI_WAIT:-180}"
# shellcheck disable=SC2016
VERSION_FORMAT='${Version}'
# shellcheck disable=SC2016
STATUS_FORMAT='${db:Status-Abbrev}'
FROM="$DEFAULT_FROM"
TAG_BUILD_DIR=src/packages/build/ubuntu24.04
EXTRA_ARGS=()
ROLES_DIR=""
CORE_TOP=""
PACKAGES_DIR=""
MODE=""
RESTORE=no
MIGRATION_JAR=""

usage() {
  echo "Usage: $0 base [--from=VERSION] [ansible options]"
  echo "       $0 upgrade --mode=upgrade-all|join [--restore] [--migration-cli=JAR] [ansible options]"
  echo "       $0 check [--from=VERSION]"
  echo "base builds the X-Road 7 Central Server cluster (default VERSION $DEFAULT_FROM) and snapshots it as custom;"
  echo "upgrade runs the upgrade play and checks the upgraded nodes, after restoring the snapshot with --restore;"
  echo "  the mode upgrade-all then, when it upgraded several nodes, checks the OpenBao members, runs the operator steps"
  echo "  (software token login, Issuer Service set-up) and runs check-cluster.sh;"
  echo "  the mode join then installs each further node fresh, joins it to the first node and runs check-cluster.sh;"
  echo "check probes every Central Server node. CLUSTER_INVENTORY selects the inventory."
  echo "Exit codes: 0 ok, 1 usage or precondition, 2 play, restore, initialisation or operator step failed, 3 check failed."
}

check_failed() {
  log_error "upgrade-from-7: check failed: $1"
  exit 3
}

check_ok() {
  log_info "upgrade-from-7: ok: $1"
}

parse_options() {
  local argument
  for argument in "$@"; do
    case "$argument" in
      --from=*)
        FROM="${argument#--from=}"
        [[ "$FROM" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { usage >&2; die "--from needs a version like $DEFAULT_FROM"; }
        ;;
      *) EXTRA_ARGS+=("$argument") ;;
    esac
  done
}

parse_upgrade_options() {
  local argument
  for argument in "$@"; do
    case "$argument" in
      --mode=*) MODE="${argument#--mode=}" ;;
      --restore) RESTORE=yes ;;
      --migration-cli=*) MIGRATION_JAR="${argument#--migration-cli=}" ;;
      *) EXTRA_ARGS+=("$argument") ;;
    esac
  done
  [[ "$MODE" == upgrade-all || "$MODE" == join ]] || { usage >&2; die "upgrade needs --mode=upgrade-all or --mode=join"; }
  MIGRATION_JAR="${MIGRATION_JAR:-$CHECKOUT_TOP/$MIGRATION_CLI_JAR_PATH}"
  [[ "$MIGRATION_JAR" == /* ]] || MIGRATION_JAR="$INVOKED_FROM/$MIGRATION_JAR"
}

until_deadline() {
  local wait=$1 deadline
  shift
  deadline=$((SECONDS + wait))
  until "$@"; do
    ((SECONDS >= deadline)) && return 1
    sleep 5
  done
}

admin_ui_answers() {
  host_exec "$1" curl -sk -m 20 -o /dev/null https://localhost:4000/ </dev/null
}

initialised() {
  [[ "$(jq -r '.software_token_init_status // empty' <<<"$(admin_api_status "$1" initialization/status)" 2>/dev/null)" == INITIALIZED ]]
}

database_host_of() {
  host_exec "$1" grep -h '^spring.datasource.url' /etc/xroad/db.properties </dev/null |
    sed -n 's#^[^=]*=[[:space:]]*jdbc:postgresql://\([^/]*\)/.*#\1#p' | head -n 1
}

check_node() {
  local node=$1 expected_database=$2 version failed configured
  host_state_is "$node" RUNNING || check_failed "$node is not running"
  version=$(host_exec "$node" dpkg-query -W -f "$VERSION_FORMAT" xroad-center </dev/null 2>/dev/null)
  [[ "$version" == "$FROM"-* ]] || check_failed "version of $node is '$version', expected $FROM-*"
  check_ok "$node runs xroad-center $version"
  failed=$(host_exec "$node" systemctl list-units 'xroad-*' --state=failed --no-legend --plain </dev/null 2>/dev/null)
  [[ -z "$failed" ]] || check_failed "failed X-Road units on $node: $(awk '{print $1}' <<<"$failed" | paste -sd' ' -)"
  check_ok "$node has no failed X-Road unit"
  until_deadline "$CHECK_WAIT" admin_ui_answers "$node" || check_failed "admin UI of $node on port 4000"
  check_ok "$node answers on the admin UI port 4000"
  configured=$(database_host_of "$node")
  [[ "$configured" == "$expected_database" ]] || check_failed "database host of $node is '$configured', expected $expected_database"
  check_ok "$node uses the database at $configured"
  until_deadline "$CHECK_WAIT" initialised "$node" || check_failed "initialisation of $node"
  check_ok "$node is initialised"
}

run_checks() {
  local nodes first_node expected_database node
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  [[ -n "$nodes" ]] || die "no cs_nodes in $INVENTORY"
  first_node=$(head -n 1 <<<"$nodes")
  expected_database=$(inventory_value "$first_node" database_host)
  [[ -n "$expected_database" ]] || die "cannot read database_host from $INVENTORY"
  load_admin_password
  for node in $nodes; do
    check_node "$node" "$expected_database"
  done
  log_info "upgrade-from-7: checks passed ($FROM)"
}

# Prints, for each node-scoped TLS path of the node name in $1, the key names stored there (never a value); the
# token reaches curl on its standard input.
IFS= read -r -d '' OPENBAO_KEY_NAMES_SCRIPT <<'EOF' || true
set +u; source /etc/xroad/services/secret-store-local.conf; set -u
address="${XROAD_SECRET_STORE_SCHEME}://${XROAD_SECRET_STORE_HOST}:${XROAD_SECRET_STORE_PORT}"
for path in "admin-service/$1" "management-service/$1"; do
  names=$(printf 'header = "X-Vault-Token: %s"\n' "$XROAD_SECRET_STORE_TOKEN" |
    curl -s -m 20 -K - "$address/v1/xrd-secret/tls/$path" |
    python3 -I -c 'import json, sys
data = json.load(sys.stdin).get("data") or {}
inner = data.get("data")
print(" ".join(sorted(inner if isinstance(inner, dict) else data)))' 2>/dev/null)
  echo "$path: ${names:-none}"
done
EOF

# Prints "<members> <active>": the number of nodes of the OpenBao cluster and how many of them are active. The
# root token reaches curl on its standard input.
IFS= read -r -d '' OPENBAO_MEMBERS_SCRIPT <<'EOF' || true
printf 'X-Vault-Token: %s\n' "$(cat /etc/openbao/root-token)" |
  curl -sk -m 20 -H @- https://127.0.0.1:8200/v1/sys/ha-status |
  python3 -I -c 'import json, sys
nodes = (json.load(sys.stdin).get("data") or {}).get("nodes") or []
print(len(nodes), sum(1 for node in nodes if node.get("active_node")))'
EOF

node_ini_value() {
  host_exec "$1" crudini --get "$2" "$3" "$4" </dev/null 2>/dev/null
}

# Checks that NODE ($1) runs X-Road 8 with every X-Road unit active; sets NODE_VERSION to the package version.
check_running_on_8() {
  local node=$1 units inactive
  host_state_is "$node" RUNNING || check_failed "$node is not running"
  NODE_VERSION=$(host_exec "$node" dpkg-query -W -f "$VERSION_FORMAT" xroad-center </dev/null 2>/dev/null)
  [[ "$NODE_VERSION" == 8.* ]] || check_failed "version of $node is '$NODE_VERSION', expected 8.*"
  check_ok "$node runs xroad-center $NODE_VERSION"
  units=$(host_exec "$node" systemctl list-units 'xroad-*' --type=service --all --no-legend --plain </dev/null 2>/dev/null |
    awk '$2 == "loaded" {print $1, $3}')
  [[ -n "$units" ]] || check_failed "no X-Road unit found on $node"
  inactive=$(awk '$2 != "active" {print $1}' <<<"$units")
  [[ -z "$inactive" ]] || check_failed "X-Road units of $node that are not active: $(paste -sd' ' - <<<"$inactive")"
  check_ok "every X-Road unit of $node is active"
}

check_upgraded_node() {
  local node=$1 announce=${2:-announce} node_name ha_name keys admin_keys
  check_running_on_8 "$node"
  node_name=$(node_ini_value "$node" /etc/xroad/conf.d/node.ini node name)
  ha_name=$(node_ini_value "$node" /etc/xroad/conf.d/local.ini center ha-node-name)
  [[ -n "$ha_name" && "$node_name" == "$ha_name" ]] || check_failed "node name of $node is '$node_name', expected the ha-node-name '$ha_name'"
  check_ok "$node keeps the node name $node_name"
  keys=$(host_exec "$node" bash -c "$OPENBAO_KEY_NAMES_SCRIPT" bash "$node_name" </dev/null 2>/dev/null)
  admin_keys=" $(grep "^admin-service/$node_name:" <<<"$keys") "
  [[ "$admin_keys" == *" certificate "* && "$admin_keys" == *" privateKey "* ]] ||
    check_failed "OpenBao has no certificate and privateKey for admin-service/$node_name on $node"
  check_ok "OpenBao key names of $node: $(paste -sd';' - <<<"$keys")"
  if [[ "$announce" == announce ]]; then
    log_info "upgrade-from-7: $node_name upgraded to $NODE_VERSION"
  fi
}

# Checks on NODE ($1) that the OpenBao cluster has $2 members and one active member.
check_openbao_members() {
  local node=$1 expected=$2 counts
  counts=$(host_exec "$node" bash -c "$OPENBAO_MEMBERS_SCRIPT" </dev/null 2>/dev/null)
  [[ "$counts" == "$expected 1" ]] ||
    check_failed "OpenBao seen from $node has '${counts:-no answer}' members and active members, expected '$expected 1'"
  check_ok "OpenBao has $expected members and one active member"
}

check_joined_node() {
  local node=$1 expected_name node_name
  check_running_on_8 "$node"
  expected_name=$(inventory_value "$node" xroad_cs_ha_node_name)
  [[ -n "$expected_name" ]] || die "cannot read xroad_cs_ha_node_name of $node from $INVENTORY"
  node_name=$(node_ini_value "$node" /etc/xroad/conf.d/node.ini node name)
  [[ "$node_name" == "$expected_name" ]] || check_failed "node name of $node is '$node_name', expected '$expected_name'"
  check_ok "$node has the node name $node_name"
  log_info "upgrade-from-7: $node_name joined as a fresh 8 node ($NODE_VERSION)"
}

patroni_converged() {
  jq -e --argjson running "$2" '
    [.[] | select(.Member as $m | $running | index($m))] as $members
    | ([$members[] | select(.Role == "Leader" and .State == "running")] | length) == 1
      and ([$members[] | select(.Role != "Leader")] | length) == (($running | length) - 1)
      and all($members[] | select(.Role != "Leader"); .State == "streaming")' >/dev/null 2>&1 <<<"$1"
}

wait_for_patroni() {
  local running_json members deadline
  running_json=$(printf '%s\n' "$@" | jq -R . | jq -sc .)
  deadline=$((SECONDS + PATRONI_WAIT))
  until members=$(patroni_members "$@") && patroni_converged "$members" "$running_json"; do
    ((SECONDS >= deadline)) && return 1
    sleep 3
  done
}

refuse_unusable_nodes() {
  local node state status
  for node in "$@"; do
    state=$(host_state "$node")
    [[ -z "$state" ]] && continue
    [[ "$state" == RUNNING ]] || die "$node exists and is $state; start it or delete the cluster, then run again"
    status=$(host_exec "$node" dpkg-query -W -f "$STATUS_FORMAT" xroad-center </dev/null 2>/dev/null)
    ! [[ "$status" =~ ^.[^nc] ]] || die "$node already has an xroad-center package, an existing set-up; delete the cluster containers (delete-cluster.sh) to start again"
  done
}

core_toplevel() {
  [[ -n "$CORE_TOP" ]] || CORE_TOP=$(git -C "$CLUSTER_DIR" rev-parse --show-toplevel) || die "$CLUSTER_DIR is not in a git checkout"
}

extract_roles() {
  core_toplevel
  git -C "$CORE_TOP" rev-parse --verify --quiet "refs/tags/$FROM" >/dev/null || die "git tag $FROM not found in $CORE_TOP"
  ROLES_DIR=$(mktemp -d) || die "cannot create a temporary directory"
  trap 'rm -rf "$ROLES_DIR"' EXIT
  { git -C "$CORE_TOP" archive "$FROM" ansible/roles | tar -x -C "$ROLES_DIR"; } || die "cannot extract the roles of tag $FROM"
}

lxd_host_architecture() {
  local info
  info=$(lxc info 2>/dev/null) || {
    ensure_lima
    info=$(lxc info) || die "cannot read the LXD server information with lxc info"
  }
  sed -n 's/^[[:space:]]*kernel_architecture:[[:space:]]*//p' <<<"$info" | head -n 1
}

# The checkout of the tag FROM: a sibling directory xroad-VERSION of this checkout, or, when this is the core clone
# of a workspace, the xroad-VERSION worktree that the workspace keeps next to its clones.
tag_checkout() {
  local sibling workspace_worktree
  sibling="$(dirname "$CORE_TOP")/xroad-$FROM"
  workspace_worktree="$CORE_TOP/../.worktrees/core/xroad-$FROM"
  if [[ ! -d "$sibling" && -d "$workspace_worktree" ]]; then echo "$workspace_worktree"; else echo "$sibling"; fi
}

# On an aarch64 LXD host the release repository has no X-Road 7 packages, so the base play installs a build of
# the tag from PACKAGES_DIR (XROAD7_PACKAGES_DIR, or the build directory of the tag checkout).
select_local_packages() {
  local architecture checkout
  architecture=$(lxd_host_architecture)
  [[ "$architecture" == aarch64 ]] || return 0
  core_toplevel
  checkout=$(tag_checkout)
  PACKAGES_DIR="${XROAD7_PACKAGES_DIR:-$checkout/$TAG_BUILD_DIR}"
  compgen -G "$PACKAGES_DIR/xroad-centralserver_*.deb" >/dev/null && return 0
  log_error "upgrade-from-7: the LXD host is $architecture, and $PACKAGES_DIR has no xroad-centralserver_*.deb; the release repository has no X-Road $FROM packages for it."
  log_error "Build them from the tag (JAVA_HOME is a JDK 21):"
  [[ -d "$checkout" ]] || log_error "  git -C $CORE_TOP worktree add --detach $checkout $FROM"
  log_error "  $checkout/src/gradlew -p $checkout/src -PxroadBuildType=RELEASE build -xtest -xintTest -x installGitHooks"
  log_error "  (add -x :shared-ui:installNode when Node is already in $checkout/src/.gradle/pnpm-node/)"
  log_error "  cd $checkout/src && ./build_packages.sh -p -r $UBUNTU_RELEASE"
  log_error "XROAD7_PACKAGES_DIR selects another directory."
  exit 1
}

base() {
  local nodes db_nodes lb_nodes onMacOs=no
  load_inventory
  command -v ansible-playbook >/dev/null || die "ansible-playbook not found"
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  db_nodes=$(group_hosts db_nodes) || die "cannot read the db_nodes of $INVENTORY"
  lb_nodes=$(group_hosts lb) || die "cannot read the lb group of $INVENTORY"
  [[ -n "$nodes" && -n "$db_nodes" && -n "$lb_nodes" ]] || die "$INVENTORY lacks cs_nodes, db_nodes or lb hosts"
  # shellcheck disable=SC2086
  refuse_unusable_nodes $nodes
  select_local_packages
  extract_roles
  local play_args=()
  [[ -z "$PACKAGES_DIR" ]] || play_args=(-e "xroad7_packages_dir=$PACKAGES_DIR")
  [[ "$(uname)" == Darwin ]] && onMacOs=yes

  ./start-cluster.sh --skip-init-nodes --tags init,repo,etcd,db,lb,hurl -e "ubuntu_releasever=$UBUNTU_RELEASE" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} || { log_error "upgrade-from-7: the database layer failed"; exit 2; }

  ANSIBLE_CONFIG="$ANSIBLE_CFG" ANSIBLE_ROLES_PATH="$ROLES_DIR/ansible/roles" \
    ansible-playbook -i "$INVENTORY" "$BASE_PLAYBOOK" --forks 5 \
    -e "onMacOs=$onMacOs" -e "xroad_upgrade_from=$FROM" ${play_args[@]+"${play_args[@]}"} ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} ||
    { log_error "upgrade-from-7: the X-Road $FROM base play failed"; exit 2; }
  log_info "upgrade-from-7: base $FROM installed on ${nodes//$'\n'/ }"

  CS_INIT_SCENARIO="$INIT_SCENARIO" ./init-nodes.sh || { log_error "upgrade-from-7: the node initialisation failed"; exit 2; }
  ./create-signing-keys.sh || { log_error "upgrade-from-7: the signing key creation failed"; exit 2; }

  local containers
  containers=$(printf '%s\n' "$db_nodes" "$lb_nodes" "$nodes" | paste -sd' ' -)
  # shellcheck disable=SC2086
  stop_containers $containers || { log_error "upgrade-from-7: cannot stop the cluster containers before the snapshot"; exit 2; }
  "$SNAPSHOT_SCRIPT" --name=custom "--containers=$containers" || { log_error "upgrade-from-7: the snapshot failed"; exit 2; }
  log_info "upgrade-from-7: snapshot custom taken"
  # shellcheck disable=SC2086
  lxc start $db_nodes $lb_nodes || { log_error "upgrade-from-7: cannot start the database and load balancer containers"; exit 2; }
  # shellcheck disable=SC2086
  lxc start $nodes || { log_error "upgrade-from-7: cannot start the Central Server containers"; exit 2; }
  # shellcheck disable=SC2086
  wait_for_patroni $db_nodes || check_failed "Patroni after the snapshot"

  run_checks
}

limit_pattern() {
  local index argument
  for ((index = 0; index < ${#EXTRA_ARGS[@]}; index++)); do
    argument="${EXTRA_ARGS[index]}"
    case "$argument" in
      --limit | -l)
        echo "${EXTRA_ARGS[index + 1]:-}"
        return
        ;;
      --limit=*)
        echo "${argument#--limit=}"
        return
        ;;
      -l?*)
        echo "${argument#-l}"
        return
        ;;
    esac
  done
}

# The cs_nodes hosts ($1) that the play upgrades: the first one in the mode join, narrowed by --limit.
upgraded_nodes() {
  local scope=$1 limit limited
  [[ "$MODE" != join ]] || scope=$(head -n 1 <<<"$scope")
  limit=$(limit_pattern)
  if [[ -n "$limit" ]]; then
    limited=$(ansible -i "$INVENTORY" "$limit" --list-hosts 2>/dev/null) || die "cannot resolve --limit $limit in $INVENTORY"
    scope=$(grep -Fxf <(tail -n +2 <<<"$limited" | tr -d ' ') <<<"$scope")
  fi
  echo "$scope"
}

require_migration_cli() {
  [[ -f "$MIGRATION_JAR" ]] && return 0
  log_error "upgrade-from-7: $MIGRATION_JAR is not a file. Build it from this checkout with a JDK 25:"
  log_error "  $CHECKOUT_TOP/src/gradlew -p $CHECKOUT_TOP/src :tool:migration-cli:shadowJar"
  log_error "--migration-cli=JAR selects another jar."
  exit 1
}

# Stops every running container of $@ with one lxc call, so that no etcd member or database keeps running while
# another one stops or is restored: a live member would hand its newer state to the restored ones.
stop_containers() {
  local container running=()
  for container in "$@"; do
    host_state_is "$container" RUNNING && running+=("$container")
  done
  [[ ${#running[@]} -eq 0 ]] || lxc stop "${running[@]}"
}

restore_snapshot() {
  local containers=$1 db_nodes=$2 container
  for container in $containers; do
    lxc query "/1.0/instances/$container/snapshots/custom" >/dev/null 2>&1 ||
      die "$container has no snapshot custom; run base first"
  done
  # shellcheck disable=SC2086
  stop_containers $containers || { log_error "upgrade-from-7: cannot stop the cluster containers before the restore"; exit 2; }
  "$RESTORE_SCRIPT" --name=custom "--containers=$containers" || { log_error "upgrade-from-7: the restore of the snapshot custom failed"; exit 2; }
  # shellcheck disable=SC2086
  wait_for_patroni $db_nodes || { log_error "upgrade-from-7: Patroni did not converge after the restore"; exit 2; }
  log_info "upgrade-from-7: snapshot custom restored"
}

# The steps the upgrade guide tells the operator to take after the upgrade: a software token login on every cs_nodes
# host and the Issuer Service set-up on the first one. They do not repair the upgrade.
run_operator_steps() {
  log_info "upgrade-from-7: operator step: software token login on every Central Server node"
  CS_INIT_SCENARIO="$TOKEN_LOGIN_SCENARIO" ./init-nodes.sh ||
    { log_error "upgrade-from-7: the operator step software token login failed"; exit 2; }
  log_info "upgrade-from-7: operator step: Issuer Service set-up on the first Central Server node"
  ANSIBLE_CONFIG="$ANSIBLE_CFG" ansible-playbook -i "$INVENTORY" "$ISSUER_PLAYBOOK" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} ||
    { log_error "upgrade-from-7: the operator step Issuer Service set-up failed"; exit 2; }
}

# Replaces every further cs_nodes container ($@) with a new one and joins it to the upgraded first node: the
# cluster play installs it as a fresh X-Road 8 node. Its inventory-ordered run needs the first node, so no --limit.
join_further_nodes() {
  local node
  for node in "$@"; do
    [[ -z "$(host_state "$node")" ]] || lxc delete -f "$node" || { log_error "upgrade-from-7: cannot delete $node"; exit 2; }
  done
  ./start-cluster.sh --skip-init-nodes --tags init,cs -e "ubuntu_releasever=$UBUNTU_RELEASE" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} ||
    { log_error "upgrade-from-7: the cluster play failed"; exit 2; }
  ./init-nodes.sh || { log_error "upgrade-from-7: the node initialisation failed"; exit 2; }
  ./create-signing-keys.sh || { log_error "upgrade-from-7: the signing key creation failed"; exit 2; }
}

upgrade() {
  local nodes db_nodes lb_nodes targets containers node onMacOs=no further_nodes
  load_inventory
  require_migration_cli
  command -v ansible-playbook >/dev/null || die "ansible-playbook not found"
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  db_nodes=$(group_hosts db_nodes) || die "cannot read the db_nodes of $INVENTORY"
  lb_nodes=$(group_hosts lb) || die "cannot read the lb group of $INVENTORY"
  [[ -n "$nodes" && -n "$db_nodes" && -n "$lb_nodes" ]] || die "$INVENTORY lacks cs_nodes, db_nodes or lb hosts"
  further_nodes=$(tail -n +2 <<<"$nodes")
  if [[ "$MODE" == join ]]; then
    [[ -n "$further_nodes" ]] || die "the mode join needs a second cs_nodes host in $INVENTORY"
    [[ -z "$(limit_pattern)" ]] || die "the mode join runs the cluster play over every cs_nodes host and takes no --limit"
  fi
  targets=$(upgraded_nodes "$nodes")
  [[ -n "$targets" ]] || die "the mode $MODE and the options leave no cs_nodes host to upgrade"
  [[ "$(uname)" == Darwin ]] && onMacOs=yes

  if [[ "$RESTORE" == yes ]]; then
    containers=$(printf '%s\n' "$db_nodes" "$lb_nodes" "$nodes" | paste -sd' ' -)
    restore_snapshot "$containers" "$db_nodes"
  fi

  ANSIBLE_CONFIG="$ANSIBLE_CFG" ansible-playbook -i "$INVENTORY" "$UPGRADE_PLAYBOOK" --forks 5 \
    -e "onMacOs=$onMacOs" -e "xroad_upgrade_mode=$MODE" -e "xroad_migration_cli_jar=$MIGRATION_JAR" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} || { log_error "upgrade-from-7: the upgrade play failed"; exit 2; }

  for node in $targets; do
    check_upgraded_node "$node"
  done
  if [[ "$MODE" == join ]]; then
    # shellcheck disable=SC2086
    join_further_nodes $further_nodes
    for node in $targets; do
      check_upgraded_node "$node" silent
    done
    for node in $further_nodes; do
      check_joined_node "$node"
    done
    ./check-cluster.sh || check_failed "check-cluster.sh reports failures"
    log_info "upgrade-from-7: checks passed (join)"
  else
    if [[ "$(grep -c . <<<"$targets")" -gt 1 ]]; then
      check_openbao_members "$(head -n 1 <<<"$targets")" "$(grep -c . <<<"$targets")"
      run_operator_steps
      ./check-cluster.sh || check_failed "check-cluster.sh reports failures"
    fi
    log_info "upgrade-from-7: checks passed (upgrade)"
  fi
}

main() {
  local command=${1:-}
  case "$command" in
    -h | --help)
      usage
      exit 0
      ;;
    base | check)
      shift
      parse_options "$@"
      ;;
    upgrade)
      shift
      parse_upgrade_options "$@"
      ;;
    *)
      usage >&2
      exit 1
      ;;
  esac
  case "$command" in
    check)
      [[ ${#EXTRA_ARGS[@]} -eq 0 ]] || { usage >&2; die "unknown option ${EXTRA_ARGS[0]}"; }
      load_inventory
      run_checks
      ;;
    upgrade) upgrade ;;
    *) base ;;
  esac
}

main "$@"
