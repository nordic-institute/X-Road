#!/bin/bash
# Creates the configuration signing keys on every Central Server node of the cluster inventory (CLUSTER_INVENTORY,
# default inventory.yml) except the node that setup.hurl configures, through the hurl scenario
# development/hurl/scenarios/cs-node-signing-keys.hurl. Signing keys belong to one node, and a node generates global
# configuration only when it has an active key of each source (INTERNAL and EXTERNAL). setup.hurl creates the keys
# of its own node; this script covers the other nodes. Run it after init-nodes.sh: it stops for a node whose
# software token is not logged in.
#
# The node of setup.hurl is the one whose address equals cs_host in the vars.env of the hurl host (the file that
# run-hurl.sh gives setup.hurl).
#
# Safe to re-run: the script reads the keys of each node first and leaves a source alone when the node already has
# a key for it. The scenario cannot decide that itself: the tokens response has no boolean for "has a key of this
# source", and hurl has no filter that turns a count into a boolean. The scenario gets the decision as the variables
# skip_internal_key and skip_external_key.
#
# Per-node values:
#   cs_node_host    host_address of the node
#   cs_admin_user   XROAD_ADMIN_USER (default xrd)
# Secret:
#   cs_admin_password   XROAD_ADMIN_PASSWORD, else xroad_cs_admin_password of the inventory, else the dev default
# The secret and the scenario reach the hurl host on the standard input, so no secret is on a command line, and
# hurl redacts it in its output.
set -euo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

SCENARIO="$(realpath ../../../development/hurl/scenarios/cs-node-signing-keys.hurl)"

usage() {
  echo "Usage: $0"
  echo "Creates the configuration signing keys on every Central Server node except the one setup.hurl configures."
  echo "CLUSTER_INVENTORY selects the inventory (default inventory.yml)."
}

# Prints the number of keys that token 0 of NODE holds for the source type SOURCE (INTERNAL or EXTERNAL).
signing_key_count() {
  local tokens
  tokens=$(admin_api_status "$1" tokens) || return 1
  jq -e 'type == "array"' >/dev/null 2>&1 <<<"$tokens" || return 1
  jq -r --arg source "$2" \
    '[.[] | select(.id == "0") | .configuration_signing_keys[]? | select(.source_type == $source)] | length' <<<"$tokens"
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

  local nodes hurl_host node internal external
  nodes=$(group_hosts cs_nodes) || die "cannot read the cs_nodes of $INVENTORY"
  [[ -n "$nodes" ]] || die "no cs_nodes in $INVENTORY"
  hurl_host=$(running_hurl_host) || exit 1
  # shellcheck disable=SC2086
  split_setup_node "$hurl_host" $nodes
  local setup_node=$SETUP_NODE
  echo "Node of setup.hurl, left alone: $setup_node"

  for node in ${OTHER_NODES[@]+"${OTHER_NODES[@]}"}; do
    host_state_is "$node" RUNNING || die "$node is not running"
    software_token_logged_in "$node" || die "software token 0 of $node is not logged in: run init-nodes.sh first"
    internal=$(signing_key_count "$node" INTERNAL) || die "cannot read the signing keys of $node"
    external=$(signing_key_count "$node" EXTERNAL) || die "cannot read the signing keys of $node"
    echo "Signing keys of $node: INTERNAL $internal, EXTERNAL $external"
    if [[ "$internal" -gt 0 && "$external" -gt 0 ]]; then
      continue
    fi
    echo "Creating the missing signing keys of $node through $hurl_host"
    run_hurl_scenario "$hurl_host" "$SCENARIO" "cs_admin_password=$ADMIN_PASSWORD" \
      "cs_node_host=$(host_address "$node")" "cs_admin_user=$ADMIN_USER" \
      "skip_internal_key=$([[ "$internal" -gt 0 ]] && echo true || echo false)" \
      "skip_external_key=$([[ "$external" -gt 0 ]] && echo true || echo false)" \
      || die "the signing key creation on $node failed"
  done
  echo "Signing keys are in place on every node except $setup_node"
}

main "$@"
