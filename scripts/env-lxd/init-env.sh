#!/bin/bash
# Initialises a running dev env, in the order that leaves no credential pending, and waits until it is ready:
#   single   the hurl setup scenarios, then the readiness wait
#   cluster  cluster/init-nodes.sh (every Central Server node),
#            cluster/create-signing-keys.sh, the hurl setup scenarios, then the readiness wait
# With --skip-cs-init the cluster profile leaves out the node initialisation and the signing keys, for Central Server
# nodes that already have them, such as nodes upgraded from X-Road 7.
# The Central Server nodes must have their signing keys before the setup scenarios run, so that the first
# configuration anchor lists every node.
#
# The script runs on the cluster transport (cluster/cluster-transport.sh): the hosts come from the cluster
# inventory (CLUSTER_INVENTORY, default cluster/inventory.yml) and the host commands from the backend (LXD by
# default, or the file CLUSTER_BACKEND_FILE). The setup scenarios run on the first running host of the
# hurl_servers group through run-hurl.sh in /opt/hurl.
#
# In cluster mode the script stops when the xroad_cs_instance_identifier of the inventory differs from the
# xroad_instance of the vars.env of the hurl host: init-nodes.sh initialises the nodes with the first value and
# setup.hurl configures the instance with the second.
set -euo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")"
# shellcheck source=cluster/cluster-transport.sh
source ./cluster/cluster-transport.sh

PROFILE=single
SKIP_CS_INIT=false

usage() {
  echo "Usage: $0 [--profile=single|cluster] [--skip-cs-init]"
  echo "Initialises the dev env and waits until it is ready. single (default): setup scenarios, readiness wait."
  echo "cluster: Central Server node initialisation, signing keys, setup scenarios, readiness wait."
  echo "--skip-cs-init (cluster only): leave out the node initialisation and the signing keys, for nodes that have them."
  echo "CLUSTER_INVENTORY selects the inventory (default cluster/inventory.yml); CLUSTER_BACKEND_FILE selects the backend;"
  echo "set CLUSTER_BACKEND_FILE and FAULT_STEP_BACKEND together."
}

parse_arguments() {
  local argument
  for argument in "$@"; do
    case "$argument" in
      -h | --help)
        usage
        exit 0
        ;;
      --profile=single | --profile=cluster) PROFILE="${argument#*=}" ;;
      --skip-cs-init) SKIP_CS_INIT=true ;;
      *)
        usage >&2
        exit 2
        ;;
    esac
  done
  if [[ "$SKIP_CS_INIT" == true && "$PROFILE" != cluster ]]; then
    echo "--skip-cs-init needs --profile=cluster" >&2
    exit 2
  fi
}

assert_instance_identifier() {
  local hurl_host=$1 nodes first_node inventory_identifier hurl_identifier
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  first_node=$(head -n 1 <<<"$nodes")
  [[ -n "$first_node" ]] || die "no cs_nodes in $INVENTORY"
  inventory_identifier=$(inventory_value "$first_node" "xroad_cs_instance_identifier | default('DEV')") \
    || die "cannot read xroad_cs_instance_identifier from $INVENTORY"
  hurl_identifier=$(hurl_vars_value "$hurl_host" xroad_instance) || true
  [[ -n "$hurl_identifier" ]] || die "cannot read xroad_instance from $HURL_VARS_FILE on $hurl_host"
  [[ "$inventory_identifier" == "$hurl_identifier" ]] \
    || die "instance identifier mismatch: xroad_cs_instance_identifier is '$inventory_identifier' in $INVENTORY, xroad_instance is '$hurl_identifier' in $HURL_VARS_FILE on $hurl_host"
}

main() {
  parse_arguments "$@"
  require_tools
  load_inventory
  local hurl_host
  hurl_host=$(running_hurl_host) || exit 1

  if [[ "$PROFILE" == cluster ]]; then
    assert_instance_identifier "$hurl_host"
    if [[ "$SKIP_CS_INIT" == true ]]; then
      echo "== init-nodes and create-signing-keys: skipped (--skip-cs-init)"
    else
      echo "== init-nodes: initialise every Central Server node"
      ./cluster/init-nodes.sh
      echo "== create-signing-keys: create the signing keys of every node"
      ./cluster/create-signing-keys.sh
    fi
  fi
  echo "== setup scenarios: run them on $hurl_host"
  host_exec "$hurl_host" bash -c "cd $HURL_DIR && ./run-hurl.sh" </dev/null
  echo "== wait-xroad-ready: wait until the Security Servers are ready"
  ./wait-xroad-ready.sh
}

main "$@"
