#!/bin/bash
# Initialises the Central Server nodes of the cluster inventory (CLUSTER_INVENTORY, default inventory.yml) through
# the hurl scenario development/hurl/scenarios/cs-node-init.hurl, run one node at a time on the hurl host of the
# inventory (group hurl_servers). Safe to re-run: an initialised node answers the scenario's init request with 409,
# and the scenario then checks that the node is initialised.
#
# setup.hurl does not initialise a Central Server node when the hurl host sets skip_cs_node_init
# (hurl_skip_cs_node_init in the inventory), so this script initialises every node.
#
# CS_INIT_SCENARIO selects another scenario file (an absolute path) with the same variables and secrets, for
# example cs-node-token-login.hurl. CS_INIT_SKIP_AUTOLOGIN=true skips the signer autologin property of
# cs-node-init.hurl, which X-Road 7 nodes do not have (default false).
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

SCENARIO="${CS_INIT_SCENARIO:-$(realpath ../../../development/hurl/scenarios/cs-node-init.hurl)}"

usage() {
  echo "Usage: $0"
  echo "Initialises every Central Server node of the cluster inventory through cs-node-init.hurl."
  echo "CLUSTER_INVENTORY selects the inventory (default inventory.yml)."
}

main() {
  case "${1:-}" in
    -h | --help)
      usage
      exit 0
      ;;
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

  for node in $nodes; do
    echo "Initialising $node through $hurl_host"
    run_hurl_scenario "$hurl_host" "$SCENARIO" "$(printf 'cs_admin_password=%s\ncs_token_pin=%s' "$ADMIN_PASSWORD" "$pin")" \
      "cs_node_host=$(host_address "$node")" "cs_admin_user=$ADMIN_USER" "cs_instance_identifier=$identifier" \
      "skip_autologin=${CS_INIT_SKIP_AUTOLOGIN:-false}" \
      || die "the initialisation of $node failed"
  done
  echo "Initialised: ${nodes//$'\n'/ }"
}

main "$@"
