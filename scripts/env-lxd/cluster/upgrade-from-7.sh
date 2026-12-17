#!/bin/bash
# Builds and checks the starting point of the upgrade from X-Road 7 (a two-node X-Road 7 Central Server cluster on the
# LXD cluster of the cluster inventory), then runs and checks the upgrade to X-Road 8.
# Subcommands, options, environment variables and exit codes: -h, and the upgrade section of README.md.
set -uo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
source "../../lib/base-script.sh"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

BASE_PLAYBOOK="$(realpath ../../../development/ansible/upgrade-from-7/xroad_cs_7x_base.yml)"
UPGRADE_PLAYBOOK="$(realpath ../../../development/ansible/xroad_cs_upgrade_from_7.yml)"
TOKEN_LOGIN_SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-node-token-login.hurl)"
ISSUER_PLAYBOOK="$(realpath ../../../development/ansible/xroad_cs_upgrade_from_7_issuer_service.yml)"
ANSIBLE_CFG="$(realpath ../config/ansible.cfg)"
SNAPSHOT_SCRIPT="../scripts/snapshot-containers.sh"
RESTORE_SCRIPT="../scripts/restore-containers.sh"
CORE_TOP="$(cd ../../.. && pwd)"
REPO_BUILD_DIR="$(cd ../../.. && pwd -P)/deployment/native-packages/build"
MIGRATION_CLI_DIR=src/tool/migration-cli/build/libs
DEFAULT_FROM=7.8.3
UBUNTU_RELEASE=noble
NODE_BUILD_SUBDIR=ubuntu24.04
NEWER_BUILD_SUBDIR=ubuntu26.04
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
PACKAGES_DIR=""
MODE=""
RESTORE=no
RERUN=no
MIGRATION_JAR=""

usage() {
  echo "Usage: $0 base [--from=VERSION] [ansible options]"
  echo "       $0 upgrade --mode=upgrade-all|join [--restore | --rerun] [--migration-cli=JAR] [ansible options]"
  echo "       $0 check [--from=VERSION]"
  echo "base builds the X-Road 7 Central Server cluster (default VERSION $DEFAULT_FROM): the database layer, the"
  echo "  cs_nodes with the roles of the git tag VERSION, the node initialisation and the signing keys; it snapshots all"
  echo "  cluster containers as custom and runs check. It refuses a cs_nodes container that is not running, a node that"
  echo "  has an xroad-registry-core package or its X-Road 7 name xroad-center, and a package build that fails the check"
  echo "  described for upgrade. The ansible options go to start-cluster.sh and to the base play."
  echo "check probes every Central Server node as the X-Road 7 base: package version, every xroad-* unit active, admin UI"
  echo "  on port 4000, database host, initialisation status."
  echo "upgrade runs the upgrade play over the cs_nodes and then checks every node it upgraded: package version 8.*, every"
  echo "  xroad-* unit active, node name equal to the ha-node-name of X-Road 7, and the TLS key names of the admin service"
  echo "  and the management service in OpenBao. It exits 1 before any change when the migration-cli jar is missing, when"
  echo "  xrd-repo mounts another checkout's package build directory, when ansible-playbook rejects the options, or (not"
  echo "  with --rerun) when the noble package build ($NODE_BUILD_SUBDIR) has no xroad-registry package or is older than"
  echo "  the one in $NEWER_BUILD_SUBDIR; the nodes install the noble build."
  echo "  --restore first restores the snapshot custom (all cluster containers are stopped, restored, then started)."
  echo "  --migration-cli=JAR selects the jar; the default is the single migration-cli-*.jar of tool/migration-cli in this"
  echo "  checkout. The ansible options pass through to the play, for example --limit xrd-cs1."
  echo "  --mode=upgrade-all upgrades every cs_nodes host in one run; when it covers several nodes the script also checks"
  echo "  the OpenBao members, runs the operator steps (software token login, Issuer Service set-up) and check-cluster.sh."
  echo "  --mode=join upgrades the first node, replaces each further node with a fresh X-Road 8 node that joins the first"
  echo "  one, and runs check-cluster.sh; --limit is refused."
  echo "  --rerun (mode upgrade-all, no --restore) runs only the play again, fails when any host reports changed above 0,"
  echo "  and checks the nodes."
  echo "Environment: CLUSTER_INVENTORY selects the inventory; UPGRADE_CHECK_WAIT and UPGRADE_PATRONI_WAIT are the waits in"
  echo "  seconds for the node probes and for Patroni (default 180); XROAD7_PACKAGES_DIR is the directory with the X-Road 7"
  echo "  packages on an aarch64 LXD host; XROAD7_CHECKOUT_DIR is the checkout of the tag that holds those packages"
  echo "  (default: xroad-VERSION next to this checkout, else in the .worktrees/core directory of the workspace)."
  echo "Exit codes: 0 ok, 1 usage or precondition, 2 play, restore, initialisation or operator step failed, 3 check failed."
}

check_failed() {
  log_error "upgrade-from-7: check failed: $1"
  exit 3
}

check_ok() {
  log_info "upgrade-from-7: ok: $1"
}

fail_step() {
  log_error "upgrade-from-7: $1"
  exit 2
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
      --rerun) RERUN=yes ;;
      --migration-cli=*) MIGRATION_JAR="${argument#--migration-cli=}" ;;
      *) EXTRA_ARGS+=("$argument") ;;
    esac
  done
  [[ "$MODE" == upgrade-all || "$MODE" == join ]] || { usage >&2; die "upgrade needs --mode=upgrade-all or --mode=join"; }
  [[ "$RERUN" == no || ("$MODE" == upgrade-all && "$RESTORE" == no) ]] ||
    { usage >&2; die "--rerun needs --mode=upgrade-all and cannot go with --restore"; }
  [[ -z "$MIGRATION_JAR" || "$MIGRATION_JAR" == /* ]] || MIGRATION_JAR="$INVOKED_FROM/$MIGRATION_JAR"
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
  local status
  status=$(admin_api_status "$1" initialization/status)
  [[ "$(jq -r '.software_token_init_status // empty' <<<"$status" 2>/dev/null)" == INITIALIZED ]]
}

database_host_of() {
  host_exec "$1" grep -h '^spring.datasource.url' /etc/xroad/db.properties </dev/null |
    sed -n 's#^[^=]*=[[:space:]]*jdbc:postgresql://\([^/]*\)/.*#\1#p' | head -n 1
}

# Sets NODE_VERSION to the version of xroad-registry-core of NODE ($1), or of its X-Road 7 name xroad-center, and checks
# it against the glob pattern $2.
check_package_version() {
  local node=$1 expected=$2 package
  for package in xroad-registry-core xroad-center; do
    NODE_VERSION=$(host_exec "$node" dpkg-query -W -f "$VERSION_FORMAT" "$package" </dev/null 2>/dev/null)
    [[ -z "$NODE_VERSION" ]] || break
  done
  # shellcheck disable=SC2053
  [[ "$NODE_VERSION" == $expected ]] || check_failed "version of $node is '$NODE_VERSION', expected $expected"
  check_ok "$node runs $package $NODE_VERSION"
}

check_units_active() {
  local node=$1 units inactive
  units=$(host_exec "$node" systemctl list-units 'xroad-*' --type=service --all --no-legend --plain </dev/null 2>/dev/null |
    awk '$2 == "loaded" {print $1, $3}')
  [[ -n "$units" ]] || check_failed "no X-Road unit found on $node"
  inactive=$(awk '$2 != "active" {print $1}' <<<"$units")
  [[ -z "$inactive" ]] || check_failed "X-Road units of $node that are not active: $(paste -sd' ' - <<<"$inactive")"
  check_ok "every X-Road unit of $node is active"
}

check_node() {
  local node=$1 expected_database=$2 configured
  host_state_is "$node" RUNNING || check_failed "$node is not running"
  check_package_version "$node" "$FROM-*"
  check_units_active "$node"
  until_deadline "$CHECK_WAIT" admin_ui_answers "$node" || check_failed "admin UI of $node on port 4000"
  check_ok "$node answers on the admin UI port 4000"
  configured=$(database_host_of "$node")
  [[ "$configured" == "$expected_database" ]] ||
    check_failed "database host of $node is '$configured', expected $expected_database"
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

check_running_on_8() {
  local node=$1
  host_state_is "$node" RUNNING || check_failed "$node is not running"
  check_package_version "$node" "8.*"
  check_units_active "$node"
}

# Checks that OpenBao holds a certificate and a privateKey under the node-scoped TLS paths of the admin service and
# the management service of NODE ($1, node name $2).
check_openbao_keys() {
  local node=$1 node_name=$2 keys service names
  keys=$(host_exec "$node" bash -c "$OPENBAO_KEY_NAMES_SCRIPT" bash "$node_name" </dev/null 2>/dev/null)
  for service in admin-service management-service; do
    names=" $(grep "^$service/$node_name:" <<<"$keys") "
    [[ "$names" == *" certificate "* && "$names" == *" privateKey "* ]] ||
      check_failed "OpenBao has no certificate and privateKey for $service/$node_name on $node"
  done
  check_ok "OpenBao key names of $node: $(paste -sd';' - <<<"$keys")"
}

check_upgraded_node() {
  local node=$1 announce=${2:-announce} node_name ha_name
  check_running_on_8 "$node"
  node_name=$(node_ini_value "$node" /etc/xroad/conf.d/node.ini node name)
  ha_name=$(node_ini_value "$node" /etc/xroad/conf.d/local.ini center ha-node-name)
  [[ -n "$ha_name" && "$node_name" == "$ha_name" ]] ||
    check_failed "node name of $node is '$node_name', expected the ha-node-name '$ha_name'"
  check_ok "$node keeps the node name $node_name"
  check_openbao_keys "$node" "$node_name"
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

wait_for_patroni() {
  local running_json members deadline
  running_json=$(printf '%s\n' "$@" | jq -R . | jq -sc .)
  deadline=$((SECONDS + PATRONI_WAIT))
  until members=$(patroni_members "$@") && patroni_converged "$members" "$running_json"; do
    ((SECONDS >= deadline)) && return 1
    sleep 3
  done
}

# Dies for a node that exists and is not running, for a node with an xroad-registry-core package or one under its
# X-Road 7 name xroad-center, and when the package state cannot be read.
refuse_unusable_nodes() {
  local node state package answer status
  for node in "$@"; do
    state=$(host_state "$node")
    [[ -z "$state" ]] && continue
    [[ "$state" == RUNNING ]] || die "$node exists and is $state; start it or delete the cluster, then run again"
    for package in xroad-registry-core xroad-center; do
      # shellcheck disable=SC2016
      answer=$(host_exec "$node" bash -c 'dpkg-query -W -f "$1" "$2" 2>/dev/null; echo; echo state-read' \
        bash "$STATUS_FORMAT" "$package" </dev/null 2>/dev/null)
      [[ "$answer" == *state-read ]] || die "cannot read the $package package state of $node"
      status=${answer%%$'\n'*}
      ! [[ "$status" =~ ^.[^nc] ]] ||
        die "$node already has an $package package, an existing set-up;" \
          "delete the cluster containers (delete-cluster.sh) to start again"
    done
  done
}

extract_roles() {
  git -C "$CORE_TOP" rev-parse --verify --quiet "refs/tags/$FROM" >/dev/null || die "git tag $FROM not found in $CORE_TOP"
  ROLES_DIR=$(mktemp -d) || die "cannot create a temporary directory"
  trap 'rm -rf "$ROLES_DIR"' EXIT
  { git -C "$CORE_TOP" archive "$FROM" ansible/roles | tar -x -C "$ROLES_DIR"; } ||
    die "cannot extract the roles of tag $FROM"
}

lxd_host_architecture() {
  local info
  info=$(lxc info 2>/dev/null) || {
    ensure_lima
    info=$(lxc info) || die "cannot read the LXD server information with lxc info"
  }
  sed -n 's/^[[:space:]]*kernel_architecture:[[:space:]]*//p' <<<"$info" | head -n 1
}

# The checkout of the tag FROM: XROAD7_CHECKOUT_DIR, else a sibling directory xroad-VERSION of this checkout, or,
# when this is the core clone of a workspace, the xroad-VERSION worktree that the workspace keeps next to its clones.
tag_checkout() {
  local sibling workspace_worktree
  [[ -z "${XROAD7_CHECKOUT_DIR:-}" ]] || { echo "$XROAD7_CHECKOUT_DIR"; return; }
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
  checkout=$(tag_checkout)
  PACKAGES_DIR="${XROAD7_PACKAGES_DIR:-$checkout/$TAG_BUILD_DIR}"
  compgen -G "$PACKAGES_DIR/xroad-centralserver_*.deb" >/dev/null && return 0
  log_error "upgrade-from-7: the LXD host is $architecture, and $PACKAGES_DIR has no xroad-centralserver_*.deb;"
  log_error "the release repository has no X-Road $FROM packages for it."
  log_error "Build them from the tag (JAVA_HOME is a JDK 21):"
  [[ -d "$checkout" ]] || log_error "  git -C $CORE_TOP worktree add --detach $checkout $FROM"
  log_error "  $checkout/src/gradlew -p $checkout/src -PxroadBuildType=RELEASE build -xtest -xintTest -x installGitHooks"
  log_error "  (add -x :shared-ui:installNode when Node is already in $checkout/src/.gradle/pnpm-node/)"
  log_error "  cd $checkout/src && ./build_packages.sh -p -r $UBUNTU_RELEASE"
  log_error "XROAD7_PACKAGES_DIR selects another directory."
  exit 1
}

# Prints the newest xroad-registry version in the package build directory $1, without the release suffix of the
# package file name (.ubuntu24.04); prints nothing when the directory has no such package.
newest_registry_version() {
  local package version
  for package in "$1"/xroad-registry_*.deb; do
    [[ -f "$package" ]] || continue
    version=${package##*/xroad-registry_}
    version=${version%_*.deb}
    echo "${version%.ubuntu*}"
  done | sort -V | tail -n 1
}

# The nodes of the upgrade path run noble and install the packages of the noble build directory, which the
# repository host serves. Exits 1 when that directory has no Central Server package or an older one than the
# directory of the newer release.
require_noble_package_build() {
  local node_dir="$REPO_BUILD_DIR/$NODE_BUILD_SUBDIR" newer_dir="$REPO_BUILD_DIR/$NEWER_BUILD_SUBDIR" node_version newer_version
  node_version=$(newest_registry_version "$node_dir")
  newer_version=$(newest_registry_version "$newer_dir")
  if [[ -z "$node_version" ]]; then
    log_error "upgrade-from-7: $node_dir has no xroad-registry_*.deb."
  elif [[ -n "$newer_version" && "$newer_version" != "$node_version" &&
    "$(printf '%s\n%s\n' "$node_version" "$newer_version" | sort -V | tail -n 1)" == "$newer_version" ]]; then
    log_error "upgrade-from-7: the Central Server package in $newer_dir ($newer_version) is newer than the one in"
    log_error "$node_dir ($node_version)."
  else
    return 0
  fi
  log_error "The nodes run $UBUNTU_RELEASE and install the $NODE_BUILD_SUBDIR packages. Build them from this checkout:"
  log_error "  cd $CORE_TOP && scripts/build-native-packages.sh -r $UBUNTU_RELEASE"
  exit 1
}

base() {
  local nodes db_nodes lb_nodes onMacOs=no containers
  load_inventory
  require_noble_package_build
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
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} || fail_step "the database layer failed"

  ANSIBLE_CONFIG="$ANSIBLE_CFG" ANSIBLE_ROLES_PATH="$ROLES_DIR/ansible/roles" \
    ansible-playbook -i "$INVENTORY" "$BASE_PLAYBOOK" --forks 5 \
    -e "onMacOs=$onMacOs" -e "xroad_upgrade_from=$FROM" \
    ${play_args[@]+"${play_args[@]}"} ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} ||
    fail_step "the X-Road $FROM base play failed"
  log_info "upgrade-from-7: base $FROM installed on ${nodes//$'\n'/ }"

  CS_INIT_SKIP_AUTOLOGIN=true ./init-nodes.sh || fail_step "the node initialisation failed"
  ./create-signing-keys.sh || fail_step "the signing key creation failed"

  containers=$(printf '%s\n' "$db_nodes" "$lb_nodes" "$nodes" | paste -sd' ' -)
  # shellcheck disable=SC2086
  stop_containers $containers || fail_step "cannot stop the cluster containers before the snapshot"
  "$SNAPSHOT_SCRIPT" --name=custom "--containers=$containers" || fail_step "the snapshot failed"
  log_info "upgrade-from-7: snapshot custom taken"
  # shellcheck disable=SC2086
  lxc start $db_nodes $lb_nodes || fail_step "cannot start the database and load balancer containers"
  # shellcheck disable=SC2086
  lxc start $nodes || fail_step "cannot start the Central Server containers"
  # shellcheck disable=SC2086
  wait_for_patroni $db_nodes || fail_step "Patroni did not converge after the snapshot"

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

# Sets MIGRATION_JAR to the single migration-cli-*.jar of this checkout, unless --migration-cli gave one; exits 1
# when the jar is missing.
require_migration_cli() {
  local jars=() jar
  if [[ -n "$MIGRATION_JAR" ]]; then
    [[ -f "$MIGRATION_JAR" ]] && return 0
    log_error "upgrade-from-7: $MIGRATION_JAR is not a file."
    exit 1
  fi
  for jar in "$CORE_TOP/$MIGRATION_CLI_DIR"/migration-cli-*.jar; do
    [[ -f "$jar" ]] && jars+=("$jar")
  done
  if [[ ${#jars[@]} -eq 1 ]]; then
    MIGRATION_JAR="${jars[0]}"
    return 0
  fi
  if [[ ${#jars[@]} -eq 0 ]]; then
    log_error "upgrade-from-7: no migration-cli-*.jar in $CORE_TOP/$MIGRATION_CLI_DIR."
    log_error "Build it from this checkout with a JDK 25:"
    log_error "  $CORE_TOP/src/gradlew -p $CORE_TOP/src :tool:migration-cli:shadowJar"
  else
    log_error "upgrade-from-7: several migration-cli-*.jar in $CORE_TOP/$MIGRATION_CLI_DIR: ${jars[*]};"
    log_error "remove the old ones."
  fi
  log_error "--migration-cli=JAR selects another jar."
  exit 1
}

# The upgrade installs the packages that xrd-repo serves, so xrd-repo must serve this checkout's build.
require_repo_build_of_this_checkout() {
  local mounted
  mounted=$(lxc config device get xrd-repo xroad-build source 2>/dev/null) || mounted=""
  [[ "$mounted" == "$REPO_BUILD_DIR" ]] && return 0
  log_error "upgrade-from-7: xrd-repo mounts '${mounted:-nothing}' as its package build directory."
  log_error "The package build directory of this checkout is $REPO_BUILD_DIR."
  log_error "Run delete-cluster.sh and start-cluster.sh from this checkout,"
  log_error "or build the packages where xrd-repo mounts them."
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
      die "$container has no snapshot custom; run delete-cluster.sh, then base"
  done
  # shellcheck disable=SC2086
  stop_containers $containers || fail_step "cannot stop the cluster containers before the restore"
  "$RESTORE_SCRIPT" --name=custom "--containers=$containers" || fail_step "the restore of the snapshot custom failed"
  # shellcheck disable=SC2086
  wait_for_patroni $db_nodes || fail_step "Patroni did not converge after the restore"
  log_info "upgrade-from-7: snapshot custom restored"
}

# The steps the upgrade guide tells the operator to take after the upgrade: a software token login on every cs_nodes
# host and the Issuer Service set-up on the first one. They do not repair the upgrade.
run_operator_steps() {
  log_info "upgrade-from-7: operator step: software token login on every Central Server node"
  CS_INIT_SCENARIO="$TOKEN_LOGIN_SCENARIO" ./init-nodes.sh || fail_step "the operator step software token login failed"
  log_info "upgrade-from-7: operator step: Issuer Service set-up on the first Central Server node"
  ANSIBLE_CONFIG="$ANSIBLE_CFG" ansible-playbook -i "$INVENTORY" "$ISSUER_PLAYBOOK" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} || fail_step "the operator step Issuer Service set-up failed"
}

# Replaces every further cs_nodes container ($@) with a new one and joins it to the upgraded first node: the
# cluster play installs it as a fresh X-Road 8 node. Its inventory-ordered run needs the first node, so no --limit.
join_further_nodes() {
  local node
  for node in "$@"; do
    [[ -z "$(host_state "$node")" ]] || lxc delete -f "$node" || fail_step "cannot delete $node"
  done
  ./start-cluster.sh --skip-init-nodes --tags init,cs -e "ubuntu_releasever=$UBUNTU_RELEASE" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} || fail_step "the cluster play failed"
  ./init-nodes.sh || fail_step "the node initialisation failed"
  ./create-signing-keys.sh || fail_step "the signing key creation failed"
}

# Prints the hosts of the PLAY RECAP in the file $1 that report changed above 0; fails when the file has no recap host.
recap_changed_hosts() {
  awk '
    /^PLAY RECAP/ { recap = 1; next }
    recap && /^[^ ]+ +: ok=[0-9]+/ {
      hosts++
      if (match($0, / changed=[0-9]+/) && substr($0, RSTART + 9, RLENGTH - 9) + 0 > 0) print $1
    }
    END { exit hosts == 0 ? 1 : 0 }' "$1"
}

# Runs the upgrade play; $1 is yes on macOS. With --rerun the play must change nothing.
run_upgrade_play() {
  local onMacOs=$1 log status changed
  log=$(mktemp) || die "cannot create a temporary file"
  ANSIBLE_FORCE_COLOR=false ANSIBLE_NOCOLOR=1 ANSIBLE_CONFIG="$ANSIBLE_CFG" ansible-playbook -i "$INVENTORY" \
    "$UPGRADE_PLAYBOOK" --forks 5 \
    -e "onMacOs=$onMacOs" -e "xroad_upgrade_mode=$MODE" -e "xroad_migration_cli_jar=$MIGRATION_JAR" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  if ((status != 0)); then
    rm -f "$log"
    fail_step "the upgrade play failed"
  fi
  if [[ "$RERUN" == yes ]]; then
    changed=$(recap_changed_hosts "$log") || {
      rm -f "$log"
      check_failed "the rerun printed no PLAY RECAP with hosts"
    }
    rm -f "$log"
    [[ -z "$changed" ]] ||
      check_failed "the rerun of the upgrade play changed $(paste -sd' ' - <<<"$changed"); it must change nothing"
    check_ok "the rerun of the upgrade play changed nothing"
  else
    rm -f "$log"
  fi
}

# Exits 1 before any change when ansible-playbook rejects the pass-through options.
validate_play_options() {
  local output
  output=$(ANSIBLE_CONFIG="$ANSIBLE_CFG" ansible-playbook -i "$INVENTORY" "$UPGRADE_PLAYBOOK" --syntax-check \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"} 2>&1) || {
    printf '%s\n' "$output" >&2
    usage >&2
    die "ansible-playbook rejects the options ${EXTRA_ARGS[*]-}"
  }
}

upgrade() {
  local nodes db_nodes lb_nodes targets containers node onMacOs=no further_nodes
  load_inventory
  require_migration_cli
  [[ "$RERUN" == yes ]] || require_noble_package_build
  command -v ansible-playbook >/dev/null || die "ansible-playbook not found"
  ensure_lima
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
  require_repo_build_of_this_checkout
  validate_play_options

  if [[ "$RESTORE" == yes ]]; then
    containers=$(printf '%s\n' "$db_nodes" "$lb_nodes" "$nodes" | paste -sd' ' -)
    restore_snapshot "$containers" "$db_nodes"
  fi

  run_upgrade_play "$onMacOs"

  for node in $targets; do
    check_upgraded_node "$node"
  done
  if [[ "$RERUN" == yes ]]; then
    log_info "upgrade-from-7: checks passed (rerun)"
  elif [[ "$MODE" == join ]]; then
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
  local argument command=${1:-}
  for argument in "$@"; do
    if [[ "$argument" == -h || "$argument" == --help ]]; then
      usage
      exit 0
    fi
  done
  case "$command" in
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
      ensure_lima
      run_checks
      ;;
    upgrade) upgrade ;;
    *) base ;;
  esac
}

main "$@"
