#!/bin/bash
# Creates the configuration signing keys on every Central Server node of the cluster inventory (CLUSTER_INVENTORY,
# default inventory.yml) through the hurl scenario development/hurl/scenarios/cs-node-signing-keys.hurl. Signing
# keys belong to one node, and a node generates global configuration only when it has an active key of each source
# (INTERNAL and EXTERNAL). setup.hurl does not create keys when the hurl host sets skip_cs_node_init
# (hurl_skip_cs_node_init in the inventory). Run this script after init-nodes.sh: it stops for a node whose
# software token is not logged in.
#
# Safe to re-run: the script reads the keys of each node first and runs the scenario only for a source in which the
# node has no key. The scenario cannot decide that itself: the tokens response has no boolean for "has a key of this
# source", and hurl has no filter that turns a count into a boolean.
#
# Per-node values:
#   cs_node_host    host_address of the node
#   cs_admin_user   XROAD_ADMIN_USER (default xrd)
# Per-source values:
#   source_type     INTERNAL or EXTERNAL
#   key_name        the label of the new key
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
  echo "Creates the configuration signing keys on every Central Server node of the cluster inventory."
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

# Runs the scenario on NODE ($2) through the hurl host ($1) for the source type $3, with the key label $4.
create_signing_key() {
  echo "Creating the $3 signing key of $2 through $1"
  run_hurl_scenario "$1" "$SCENARIO" "cs_admin_password=$ADMIN_PASSWORD" \
    "cs_node_host=$(host_address "$2")" "cs_admin_user=$ADMIN_USER" "source_type=$3" "key_name=$4" \
    || die "the $3 signing key creation on $2 failed"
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

  for node in $nodes; do
    host_state_is "$node" RUNNING || die "$node is not running"
    software_token_logged_in "$node" || die "software token 0 of $node is not logged in: run init-nodes.sh first"
    internal=$(signing_key_count "$node" INTERNAL) || die "cannot read the signing keys of $node"
    external=$(signing_key_count "$node" EXTERNAL) || die "cannot read the signing keys of $node"
    echo "Signing keys of $node: INTERNAL $internal, EXTERNAL $external"
    [[ "$internal" -gt 0 ]] || create_signing_key "$hurl_host" "$node" INTERNAL "Internal signing key"
    [[ "$external" -gt 0 ]] || create_signing_key "$hurl_host" "$node" EXTERNAL "External signing key"
  done
  echo "Signing keys are in place on every node"
}

main "$@"
