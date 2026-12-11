#!/bin/bash
# Builds and checks the starting point of the upgrade from X-Road 7: a two-node X-Road 7 Central Server cluster
# on the LXD cluster of the cluster inventory (CLUSTER_INVENTORY, default inventory.yml).
#
#   base [--from=VERSION] [ansible options]
#       Builds the database layer (etcd, Patroni, load balancer, hurl host) with start-cluster.sh, installs the
#       X-Road 7 version VERSION (default 7.8.3) on the cs_nodes with the roles of its git tag
#       (development/ansible/upgrade-from-7/xroad_cs_7x_base.yml), initialises every node through
#       cs-7x-init.hurl, takes the LXD snapshot custom of all cluster containers and runs check.
#       The ansible options go to start-cluster.sh and to the base play, for example
#       -e patroni_postgresql_version=15 or -e xroad7_package_repo="deb ...".
#       It refuses a cs_nodes container that exists and is not running, and a node that already has an
#       xroad-center package; a second run on the same cluster therefore changes nothing.
#   check [--from=VERSION]
#       Read-only checks of every Central Server node: the package version, no failed X-Road unit, the admin UI
#       on port 4000, the database host, and the initialisation status.
#   upgrade
#       Not available yet.
#
# Exit codes: 0 ok; 1 usage error or a precondition failed before any change; 2 an Ansible play or the
# initialisation failed; 3 a check failed.
#
# The 8 package build must exist (scripts/build-native-packages.sh -r noble), because start-cluster.sh builds the
# package repository from it. The X-Road 7 packages come from the public X-Road repository, which publishes amd64
# only. On an aarch64 LXD host they are the build of the tag in XROAD7_PACKAGES_DIR (default: the build directory
# src/packages/build/ubuntu24.04 of the tag worktree .worktrees/core/xroad-VERSION); base exits 1 before any change,
# printing the build command, when that directory has no xroad-centralserver_*.deb.
set -uo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
source "../../lib/base-script.sh"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

BASE_PLAYBOOK="$(realpath ../../../development/ansible/upgrade-from-7/xroad_cs_7x_base.yml)"
INIT_SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-7x-init.hurl)"
ANSIBLE_CFG="$(realpath ../config/ansible.cfg)"
SNAPSHOT_SCRIPT="../scripts/snapshot-containers.sh"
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

usage() {
  echo "Usage: $0 base [--from=VERSION] [ansible options]"
  echo "       $0 check [--from=VERSION]"
  echo "base builds the X-Road 7 Central Server cluster (default VERSION $DEFAULT_FROM) and snapshots it as custom;"
  echo "check probes every Central Server node. CLUSTER_INVENTORY selects the inventory."
  echo "Exit codes: 0 ok, 1 usage or precondition, 2 play or initialisation failed, 3 check failed."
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

# The checkout of the tag FROM: a sibling worktree of this checkout (.worktrees/core/xroad-VERSION), or that
# worktree of the workspace when this is the core clone.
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
  log_error "  cd $checkout/src && ./build_packages.sh -r $UBUNTU_RELEASE --skip-tests"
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

  local containers
  containers=$(printf '%s\n' "$db_nodes" "$lb_nodes" "$nodes" | paste -sd' ' -)
  "$SNAPSHOT_SCRIPT" --name=custom "--containers=$containers" || { log_error "upgrade-from-7: the snapshot failed"; exit 2; }
  log_info "upgrade-from-7: snapshot custom taken"
  # shellcheck disable=SC2086
  wait_for_patroni $db_nodes || check_failed "Patroni after the snapshot"

  run_checks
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
      echo "upgrade-from-7: the upgrade is not available yet" >&2
      exit 1
      ;;
    *)
      usage >&2
      exit 1
      ;;
  esac
  if [[ "$command" == check ]]; then
    [[ ${#EXTRA_ARGS[@]} -eq 0 ]] || { usage >&2; die "unknown option ${EXTRA_ARGS[0]}"; }
    load_inventory
    run_checks
  else
    base
  fi
}

main "$@"
