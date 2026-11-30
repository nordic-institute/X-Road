#!/bin/bash
# Proves that the software token of every Central Server node stays logged in when a signer restarts: it
# restarts xroad-signer on each cs_nodes host in turn (fault-step.sh service-stop and service-start) and, after
# each restart, waits until the admin API of every node reports its software token 0 logged in. The signer logs
# in again by itself from the PIN that signer/token-pins/<node>/ holds in OpenBao.
#
# Precondition: a cluster that the xroad-cs role initialised with signer autologin on. Before the first restart
# the proof waits until every software token is logged in and fails when it is not.
# A failed stop or start of a signer ends the proof; the nodes after it are not restarted.
#
# Usage: check-signer-restart.sh [--dry-run]
#
# --dry-run changes nothing and does not read a token. It prints the planned wait for the tokens, then for each node
# what fault-step.sh --dry-run prints: the stop step as the command it would run and, because the signer still runs,
# the start step as "already active"; each node is followed by the planned wait. It still needs the hosts running.
# RESTART_PROOF_WAIT (seconds, default the check wait of the backend) bounds each wait for the tokens.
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
  if $dry_run; then
    echo "dry-run: would wait up to ${TOKEN_WAIT}s until the software tokens of $(tr '\n' ' ' <<<"$nodes")are logged in before the first restart"
  elif pending=$(wait_for_tokens "$nodes"); then
    pass "the software tokens of $(tr '\n' ' ' <<<"$nodes")are logged in before the first restart"
  else
    fail "the software token is not logged in on: $pending; the proof needs a Central Server cluster initialised by the xroad-cs role (xroad_cs_initialize true) with signer autologin on"
    echo "$FAILURES check(s) failed" >&2
    exit 1
  fi
  for node in $nodes; do
    if $dry_run; then
      ./fault-step.sh --dry-run service-stop "$node" "$SIGNER_UNIT" || fail "dry run of the signer stop on $node failed"
      ./fault-step.sh --dry-run service-start "$node" "$SIGNER_UNIT" || fail "dry run of the signer start on $node failed"
      echo "dry-run: would wait up to ${TOKEN_WAIT}s until the software tokens of $(tr '\n' ' ' <<<"$nodes")are logged in"
      continue
    fi
    if ! restart_signer "$node"; then
      fail "the signer on $node did not restart; the nodes after it are not restarted"
      break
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
