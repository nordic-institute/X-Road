#!/bin/bash
# Deletes the cluster containers named in the cluster inventory (CLUSTER_INVENTORY, default inventory.yml).
# The shared package repository container and every other container stay, and so does the hurl host
# unless start-cluster.sh created it for the cluster.
set -euo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")"
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

names=$(./list-cluster-containers.sh) || { echo "ERROR: cannot list the cluster containers; nothing deleted" >&2; exit 1; }
existing=$(lxc list -f csv -c n)

while IFS= read -r container; do
  [[ -n "$container" ]] || continue
  if grep -qxF "$container" <<<"$existing"; then
    echo "Deleting container: $container"
    lxc delete -f "$container"
  fi
done <<<"$names"

# Only a hurl host that start-cluster.sh created carries the marker; the dev env's own xrd-hurl stays.
hurl_hosts=$(group_hosts hurl_servers) || hurl_hosts=""
while IFS= read -r container; do
  [[ -n "$container" ]] || continue
  if grep -qxF "$container" <<<"$existing" && [[ "$(lxc config get "$container" user.xroad-cluster-hurl)" == true ]]; then
    echo "Deleting container: $container"
    lxc delete -f "$container"
  fi
done <<<"$hurl_hosts"

echo "Cleanup complete"
