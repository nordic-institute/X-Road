#!/bin/bash
# Proves that the software token of every Central Server node stays logged in when a signer restarts: it
# restarts xroad-signer on each cs_nodes host in turn (fault-step.sh service-stop and service-start) and, after
# each restart, waits until the admin API of every node reports its software token 0 logged in. The signer logs
# in again by itself from the PIN that signer/token-pins/<node>/ holds in OpenBao.
#
# Usage: check-signer-restart.sh [--dry-run]
#
# --dry-run prints the fault steps of a real run (fault-step.sh --dry-run) and does not wait for the tokens.
# RESTART_PROOF_WAIT (seconds, default the check wait of the backend) bounds the wait for the tokens after each restart.
# Exits 0 when every token is logged in after every restart, 1 otherwise, 2 for an unknown backend or option.
#
# The backend (FAULT_STEP_BACKEND, CLUSTER_BACKEND_FILE), the inventory path (CLUSTER_INVENTORY) and the admin
# login are described in cluster-transport.sh and check-cluster.sh.
set -uo pipefail
INVOKED_FROM=$PWD
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
# shellcheck source=cluster-transport.sh
source ./cluster-transport.sh

if ! declare -F "${BACKEND}_host_command" >/dev/null; then
  echo "ERROR: unknown backend '$BACKEND'; built in: lxd, any other comes from CLUSTER_BACKEND_FILE" >&2
  exit 2
fi

SIGNER_UNIT=xroad-signer
TOKEN_WAIT="${RESTART_PROOF_WAIT:-$DEFAULT_CHECK_WAIT}"
FAILURES=0

pass() { echo "PASS: $*"; }
fail() { echo "FAIL: $*" >&2; FAILURES=$((FAILURES + 1)); }

usage() {
  echo "Usage: $0 [--dry-run]"
}

[[ -z "${BACKEND_FILE:-}" ]] || export CLUSTER_BACKEND_FILE="$BACKEND_FILE"

# Waits until the software token of every node in $1 (space separated) is logged in; prints the nodes that are not.
wait_for_tokens() {
  local deadline=$((SECONDS + TOKEN_WAIT)) node pending
  while :; do
    pending=""
    for node in $1; do
      software_token_logged_in "$node" || pending+="${pending:+ }$node"
    done
    [[ -z "$pending" ]] && return 0
    ((SECONDS >= deadline)) && break
    sleep 5
  done
  echo "$pending"
  return 1
}

restart_signer() {
  ./fault-step.sh service-stop "$1" "$SIGNER_UNIT" && ./fault-step.sh service-start "$1" "$SIGNER_UNIT"
}

main() {
  local argument dry_run=false node nodes pending
  for argument in "$@"; do
    case "$argument" in
      -h | --help) usage; exit 0 ;;
      --dry-run) dry_run=true ;;
      *) usage >&2; exit 2 ;;
    esac
  done
  load_inventory
  load_admin_password
  nodes=$(group_hosts cs_nodes)
  [[ -n "$nodes" ]] || die "no cs_nodes in $INVENTORY"
  for node in $nodes; do
    if $dry_run; then
      ./fault-step.sh --dry-run service-stop "$node" "$SIGNER_UNIT" || fail "dry run of the signer stop on $node failed"
      ./fault-step.sh --dry-run service-start "$node" "$SIGNER_UNIT" || fail "dry run of the signer start on $node failed"
      echo "dry-run: would wait up to ${TOKEN_WAIT}s until the software tokens of $(tr '\n' ' ' <<<"$nodes")are logged in"
      continue
    fi
    if ! restart_signer "$node"; then
      fail "the signer on $node did not restart"
      continue
    fi
    if pending=$(wait_for_tokens "$nodes"); then
      pass "after the signer restart on $node, the software tokens of $(tr '\n' ' ' <<<"$nodes")are logged in"
    else
      fail "after the signer restart on $node, the software token is not logged in on: $pending"
    fi
  done
  if [[ $FAILURES -gt 0 ]]; then
    echo "$FAILURES check(s) failed" >&2
    exit 1
  fi
  $dry_run && echo "dry-run: nothing changed" || echo "All checks passed"
}

main "$@"
