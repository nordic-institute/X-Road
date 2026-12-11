#!/bin/bash
# Offline test of upgrade-from-7.sh. It copies the script, cluster-transport.sh and the cluster inventory into a
# scratch tree and runs the copy against stub lxc, git and ansible-playbook commands and stub start-cluster.sh,
# init-nodes.sh and snapshot-containers.sh scripts that log their calls. The real ansible and ansible-inventory read
# the inventory. No container, network or package is needed.
#
# Usage: ./test-upgrade-from-7.sh
# UPGRADE_SCRIPT selects the script under test (default: the upgrade-from-7.sh next to this file).
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
CLUSTER_SRC="$PWD"
source ../../lib/base-script.sh
source ../../lib/test-helpers.sh

UPGRADE_SCRIPT="${UPGRADE_SCRIPT:-$CLUSTER_SRC/upgrade-from-7.sh}"
FAILURES=0
SCRATCH="$(mktemp -d)"
TREE="$SCRATCH/core"
trap 'rm -rf "$SCRATCH"' EXIT
CLUSTER="$TREE/scripts/env-lxd/cluster"
CALLS="$TREE/calls.log"
OUTPUT="$TREE/output.log"

make_stub() {
  local path=$1
  mkdir -p "$(dirname "$path")"
  cat >"$path"
  chmod +x "$path"
}

build_tree() {
  mkdir -p "$CLUSTER" "$TREE/bin" "$TREE/scripts/lib" "$TREE/scripts/env-lxd/config" "$TREE/scripts/env-lxd/scripts" \
    "$TREE/development/ansible/upgrade-from-7" "$TREE/development/hurl/scenarios" "$TREE/roles-src/ansible/roles/xroad-cs"
  cp "$UPGRADE_SCRIPT" "$CLUSTER/upgrade-from-7.sh"
  cp "$CLUSTER_SRC/cluster-transport.sh" "$CLUSTER_SRC/inventory.yml" "$CLUSTER/"
  cp "$CLUSTER_SRC/../../lib/base-script.sh" "$TREE/scripts/lib/"
  cp "$CLUSTER_SRC/../config/ansible.cfg" "$TREE/scripts/env-lxd/config/"
  touch "$TREE/development/ansible/upgrade-from-7/xroad_cs_7x_base.yml" "$TREE/development/hurl/scenarios/cs-7x-init.hurl" \
    "$TREE/roles-src/ansible/roles/xroad-cs/main.yml"

  make_stub "$TREE/bin/lxc" <<'EOF'
#!/bin/bash
echo "lxc $*" >>"$CALLS"
case "$1" in
  list) echo RUNNING ;;
  info) echo "  kernel_architecture: ${STUB_ARCH:-x86_64}" ;;
  exec)
    shift
    while [[ "$1" == --env ]]; do shift 2; done
    shift
    [[ "$1" == -- ]] && shift
    case "$1" in
      dpkg-query)
        if [[ "$*" == *Status-Abbrev* ]]; then
          printf '%s' "${STUB_CENTER_STATUS:-}"
        else
          printf '%s' "${STUB_VERSION:-7.8.3-1.ubuntu24.04}"
        fi
        ;;
      grep) echo "spring.datasource.url = jdbc:postgresql://xrd-cs-lb.lxd:5432/centerui_production" ;;
      patronictl) echo '[{"Member":"xrd-db1","Role":"Leader","State":"running"},{"Member":"xrd-db2","Role":"Replica","State":"streaming"}]' ;;
      bash)
        cat >/dev/null
        echo '{"software_token_init_status":"INITIALIZED"}'
        ;;
    esac
    ;;
esac
exit 0
EOF
  make_stub "$TREE/bin/git" <<'EOF'
#!/bin/bash
echo "git $*" >>"$CALLS"
[[ "$1" == -C ]] && shift 2
case "$1" in
  rev-parse)
    if [[ "$*" == *--show-toplevel* ]]; then echo "$TREE"; else [[ -z "${STUB_NO_TAG:-}" ]]; fi
    ;;
  archive) tar -c -C "$TREE/roles-src" ansible ;;
esac
EOF
  make_stub "$TREE/bin/ansible-playbook" <<'EOF'
#!/bin/bash
echo "ansible-playbook $* ANSIBLE_ROLES_PATH=$ANSIBLE_ROLES_PATH roles=$(ls "$ANSIBLE_ROLES_PATH" 2>&1)" >>"$CALLS"
exit "${STUB_PLAYBOOK_EXIT:-0}"
EOF
  make_stub "$CLUSTER/start-cluster.sh" <<'EOF'
#!/bin/bash
echo "start-cluster.sh $*" >>"$CALLS"
exit "${STUB_START_EXIT:-0}"
EOF
  make_stub "$CLUSTER/init-nodes.sh" <<'EOF'
#!/bin/bash
echo "init-nodes.sh CS_INIT_SCENARIO=$CS_INIT_SCENARIO" >>"$CALLS"
EOF
  make_stub "$TREE/scripts/env-lxd/scripts/snapshot-containers.sh" <<'EOF'
#!/bin/bash
echo "snapshot-containers.sh $*" >>"$CALLS"
EOF
}

# Runs upgrade-from-7.sh with the arguments; sets RC, and the output and the call log are in $OUTPUT and $CALLS.
run_script() {
  : >"$CALLS"
  RC=0
  (
    cd "$TREE" || exit 99
    export CALLS TREE UPGRADE_CHECK_WAIT=0 UPGRADE_PATRONI_WAIT=0
    PATH="$TREE/bin:$PATH" "$CLUSTER/upgrade-from-7.sh" "$@"
  ) >"$OUTPUT" 2>&1 || RC=$?
}

output_has() { grep -q -- "$1" "$OUTPUT"; }
calls_have() { grep -q -- "$1" "$CALLS"; }
calls_lack() { ! grep -q -- "$1" "$CALLS"; }
line_of() { grep -n -m1 -- "$1" "$CALLS" | cut -d: -f1; }
rc_is() { [[ "$RC" -eq "$1" ]]; }
nothing_ran() { ! grep -Eq '^(start-cluster|init-nodes|snapshot-containers)\.sh|^ansible-playbook' "$CALLS"; }

in_order() {
  local previous=0 line pattern
  for pattern in "$@"; do
    line=$(line_of "$pattern")
    [[ -n "$line" && "$line" -gt "$previous" ]] || return 1
    previous=$line
  done
}

roles_dir_removed() {
  local dir
  dir=$(sed -n 's/.*ANSIBLE_ROLES_PATH=\([^ ]*\) .*/\1/p' "$CALLS" | head -n 1)
  [[ -n "$dir" && ! -e "$dir" ]]
}

build_tree
unset STUB_CENTER_STATUS STUB_VERSION STUB_NO_TAG STUB_PLAYBOOK_EXIT STUB_START_EXIT STUB_ARCH XROAD7_PACKAGES_DIR

log_info "usage"
run_script
check "no arguments: usage, exit 1" rc_is 1
check "no arguments: nothing runs" nothing_ran
run_script bogus
check "unknown subcommand: exit 1" rc_is 1
run_script upgrade
check "upgrade: not available, exit 1" rc_is 1
check "upgrade: says so" output_has "not available yet"
run_script base --from=7.8
check "a malformed --from: exit 1" rc_is 1
check "a malformed --from: nothing runs" nothing_ran
run_script check --bogus
check "check with an unknown option: exit 1" rc_is 1

log_info "base refuses an existing set-up"
export STUB_CENTER_STATUS="ii "
run_script base
check "base on a node with xroad-center: exit 1" rc_is 1
check "base on a node with xroad-center: says existing set-up" output_has "existing set-up"
check "base on a node with xroad-center: starts nothing" nothing_ran
unset STUB_CENTER_STATUS

log_info "base refuses a missing tag"
export STUB_NO_TAG=1
run_script base --from=7.9.9
check "base with a missing tag: exit 1" rc_is 1
check "base with a missing tag: starts nothing" nothing_ran
unset STUB_NO_TAG

log_info "base on an aarch64 LXD host"
SIBLING_BUILD="$SCRATCH/xroad-7.8.3/src/packages/build/ubuntu24.04"
export STUB_ARCH=aarch64
unset XROAD7_PACKAGES_DIR
run_script base
check "aarch64 without packages: exit 1" rc_is 1
check "aarch64 without packages: names the missing package" output_has "has no xroad-centralserver_\*.deb"
check "aarch64 without packages: prints the build command" output_has "build_packages.sh -r noble --skip-tests"
check "aarch64 without packages: starts nothing" nothing_ran
mkdir -p "$SIBLING_BUILD"
touch "$SIBLING_BUILD/xroad-centralserver_7.8.3-1_all.deb"
run_script base
check "aarch64: exit 0" rc_is 0
check "aarch64: the base play gets the default build directory of the tag worktree" \
  calls_have "^ansible-playbook .*-e xroad7_packages_dir=$SIBLING_BUILD "
rm -rf "$SCRATCH/xroad-7.8.3"
mkdir -p "$TREE/own-packages"
touch "$TREE/own-packages/xroad-centralserver_7.8.3-1_all.deb"
export XROAD7_PACKAGES_DIR="$TREE/own-packages"
run_script base
check "aarch64 with XROAD7_PACKAGES_DIR: the base play gets that directory" \
  calls_have "^ansible-playbook .*-e xroad7_packages_dir=$TREE/own-packages "
unset XROAD7_PACKAGES_DIR STUB_ARCH
run_script base
check "amd64: exit 0" rc_is 0
check "amd64: the base play gets no local packages directory" calls_lack "xroad7_packages_dir"

log_info "base"
run_script base -e patroni_postgresql_version=15
check "base: exit 0" rc_is 0
check "base: database layer, base play, initialisation and snapshot run in this order" \
  in_order "^start-cluster.sh" "^ansible-playbook" "^init-nodes.sh" "^snapshot-containers.sh"
check "base: the database layer skips the node initialisation and builds the layers" \
  calls_have "^start-cluster.sh --skip-init-nodes --tags init,repo,etcd,db,lb,hurl -e ubuntu_releasever=noble"
check "base: the pass-through option reaches start-cluster.sh" \
  calls_have "^start-cluster.sh .*-e patroni_postgresql_version=15"
check "base: the base play gets the version" calls_have "^ansible-playbook .*xroad_cs_7x_base.yml .*-e xroad_upgrade_from=7.8.3"
check "base: the base play gets the pass-through option" calls_have "^ansible-playbook .*-e patroni_postgresql_version=15"
check "base: the base play uses the roles of the tag" calls_have "ANSIBLE_ROLES_PATH=.*/ansible/roles roles=xroad-cs"
check "base: the temporary roles directory is removed" roles_dir_removed
check "base: the initialisation runs cs-7x-init.hurl" calls_have "^init-nodes.sh CS_INIT_SCENARIO=.*/cs-7x-init.hurl"
check "base: the snapshot custom covers the database, load balancer and Central Server containers" \
  calls_have "^snapshot-containers.sh --name=custom --containers=xrd-db1 xrd-db2 xrd-cs-lb xrd-cs1 xrd-cs2\$"
check "base: milestone base installed" output_has "upgrade-from-7: base 7.8.3 installed on xrd-cs1 xrd-cs2"
check "base: milestone snapshot" output_has "upgrade-from-7: snapshot custom taken"
check "base: milestone checks passed" output_has "upgrade-from-7: checks passed (7.8.3)"

log_info "base failures"
export STUB_PLAYBOOK_EXIT=4
run_script base
check "a failed base play: exit 2" rc_is 2
check "a failed base play: no initialisation" calls_lack "^init-nodes.sh"
unset STUB_PLAYBOOK_EXIT
export STUB_START_EXIT=1
run_script base
check "a failed database layer: exit 2" rc_is 2
check "a failed database layer: no base play" calls_lack "^ansible-playbook"
unset STUB_START_EXIT

log_info "check"
run_script check
check "check: exit 0" rc_is 0
check "check: reports the checks passed" output_has "upgrade-from-7: checks passed (7.8.3)"
check "check: changes nothing" nothing_ran
export STUB_VERSION=8.0.0-1
run_script check
check "check with another package version: exit 3" rc_is 3
check "check with another package version: names the failed check" output_has "check failed: version of xrd-cs1"
unset STUB_VERSION

if ((FAILURES > 0)); then
  log_error "$FAILURES check(s) failed"
  exit 1
fi
log_success "all checks passed"
