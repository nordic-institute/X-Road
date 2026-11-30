#!/bin/bash
# Initialises every Central Server node of the cluster inventory (CLUSTER_INVENTORY, default inventory.yml)
# through the hurl scenario development/hurl/scenarios/cs-node-init.hurl, run one node at a time on the hurl host
# of the inventory (group hurl_servers). Safe to re-run: an initialised node answers the scenario's init request
# with 409, and the scenario then checks that the node is initialised.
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

# The remote script reads the two secrets from the first two lines of its standard input; hurl reads the rest.
IFS= read -r -d '' HURL_RUNNER <<'EOF' || true
IFS= read -r HURL_SECRET_cs_admin_password
IFS= read -r HURL_SECRET_cs_token_pin
export HURL_SECRET_cs_admin_password HURL_SECRET_cs_token_pin
exec hurl --test --insecure --connect-timeout 15 \
  --variable "cs_node_host=$1" --variable "cs_admin_user=$2" --variable "cs_instance_identifier=$3"
EOF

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
  hurl_host=$(group_hosts hurl_servers | head -n 1) || true
  [[ -n "$hurl_host" ]] || die "no hurl_servers host in $INVENTORY"
  host_state_is "$hurl_host" RUNNING || die "$hurl_host is not running"
  identifier=$(inventory_value "$first_node" "xroad_cs_instance_identifier | default('DEV')")
  [[ -n "$identifier" ]] || die "cannot read xroad_cs_instance_identifier from $INVENTORY"
  pin=$(inventory_value "$first_node" "cs_cluster_token_pin | default('')")
  [[ -n "$pin" ]] || die "cannot read cs_cluster_token_pin from $INVENTORY"
  [[ "$pin" != *[\"\\]* ]] || die "cs_cluster_token_pin must not contain \" or \\"

  for node in $nodes; do
    echo "Initialising $node through $hurl_host"
    {
      printf '%s\n%s\n' "$ADMIN_PASSWORD" "$pin"
      cat "$SCENARIO"
    } | host_exec_env "$hurl_host" -- bash -c "$HURL_RUNNER" bash "$(host_address "$node")" "$ADMIN_USER" "$identifier" \
      || die "the initialisation of $node failed"
  done
  echo "Initialised: $(tr '\n' ' ' <<<"$nodes")"
}

main "$@"
