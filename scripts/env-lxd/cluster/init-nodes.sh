#!/bin/bash
# Initialises the Central Server nodes of the cluster inventory (CLUSTER_INVENTORY, default inventory.yml) through
# the hurl scenario development/hurl/scenarios/cs-node-init.hurl, run one node at a time on the hurl host of the
# inventory (group hurl_servers). Safe to re-run: an initialised node answers the scenario's init request with 409,
# and the scenario then checks that the node is initialised.
#
# By default the script leaves the node that setup.hurl configures alone: setup.hurl initialises it itself and
# expects a 200 on the init request. That node is the one whose address equals cs_host in the vars.env of the hurl
# host. --all initialises every node and needs no vars.env; start-cluster.sh uses it, as no setup.hurl runs there.
#
# Per-node values:
#   cs_node_host            host_address of the node (the address Security Servers register through)
#   cs_admin_user           XROAD_ADMIN_USER (default xrd)
#   cs_instance_identifier  xroad_cs_instance_identifier of the inventory (default DEV)
# Secrets:
#   cs_admin_password       XROAD_ADMIN_PASSWORD, else xroad_cs_admin_password of the inventory, else the dev default
#   cs_token_pin            cs_cluster_token_pin of the inventory; no " or \ in it
# The secrets and the scenario reach the hurl host on the standard input, so no secret is on a command line, and
# hurl redacts them in its output. The scenario is not copied into the hurl host's scenario directory, where
# run-hurl.sh would add it to the combined scenario.
set -euo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-node-init.hurl)"

usage() {
  echo "Usage: $0 [--all]"
  echo "Initialises the Central Server nodes of the cluster inventory through cs-node-init.hurl, except the node"
  echo "that setup.hurl configures. --all initialises every node."
  echo "CLUSTER_INVENTORY selects the inventory (default inventory.yml)."
}

main() {
  local all=false
  case "${1:-}" in
    -h | --help)
      usage
      exit 0
      ;;
    --all) all=true ;;
    "") ;;
    *)
      usage >&2
      exit 2
      ;;
  esac
  [[ -f "$SCENARIO" ]] || die "scenario $SCENARIO not found"
  load_inventory
  load_admin_password

  local nodes first_node hurl_host identifier pin node
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  [[ -n "$nodes" ]] || die "no cs_nodes in $INVENTORY"
  first_node=$(head -n 1 <<<"$nodes")
  hurl_host=$(running_hurl_host) || exit 1
  identifier=$(inventory_value "$first_node" "xroad_cs_instance_identifier | default('DEV')")
  [[ -n "$identifier" ]] || die "cannot read xroad_cs_instance_identifier from $INVENTORY"
  pin=$(inventory_value "$first_node" "cs_cluster_token_pin | default('')")
  [[ -n "$pin" ]] || die "cannot read cs_cluster_token_pin from $INVENTORY"
  [[ "$pin" != *[\"\\]* ]] || die "cs_cluster_token_pin must not contain \" or \\"

  local targets=()
  if [[ "$all" == true ]]; then
    while IFS= read -r node; do
      targets+=("$node")
    done <<<"$nodes"
  else
    # shellcheck disable=SC2086
    split_setup_node "$hurl_host" $nodes
    echo "Node of setup.hurl, left alone: $SETUP_NODE"
    targets=(${OTHER_NODES[@]+"${OTHER_NODES[@]}"})
  fi

  for node in ${targets[@]+"${targets[@]}"}; do
    echo "Initialising $node through $hurl_host"
    run_hurl_scenario "$hurl_host" "$SCENARIO" "$(printf 'cs_admin_password=%s\ncs_token_pin=%s' "$ADMIN_PASSWORD" "$pin")" \
      "cs_node_host=$(host_address "$node")" "cs_admin_user=$ADMIN_USER" "cs_instance_identifier=$identifier" \
      || die "the initialisation of $node failed"
  done
  echo "Initialised: ${targets[*]-}"
}

main "$@"
