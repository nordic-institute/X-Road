#!/bin/bash
# Offline test of upgrade-from-7.sh. It copies the script, cluster-transport.sh and the cluster inventory into a
# scratch tree and runs the copy against stub lxc, git and ansible-playbook commands and stub start-cluster.sh,
# init-nodes.sh, create-signing-keys.sh, snapshot-containers.sh and restore-containers.sh scripts that log their calls. The real ansible and ansible-inventory read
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
JAR="$TREE/src/tool/migration-cli/build/libs/migration-cli-1.0.jar"

make_stub() {
  local path=$1
  mkdir -p "$(dirname "$path")"
  cat >"$path"
  chmod +x "$path"
}

build_tree() {
  mkdir -p "$CLUSTER" "$TREE/bin" "$TREE/scripts/lib" "$TREE/scripts/env-lxd/config" "$TREE/scripts/env-lxd/scripts" \
    "$TREE/development/ansible/upgrade-from-7" "$TREE/development/ansible/roles/xroad-cs/defaults" "$TREE/development/hurl/scenarios" "$TREE/roles-src/ansible/roles/xroad-cs"
  cp "$UPGRADE_SCRIPT" "$CLUSTER/upgrade-from-7.sh"
  cp "$CLUSTER_SRC/cluster-transport.sh" "$CLUSTER_SRC/inventory.yml" "$CLUSTER/"
  cp "$CLUSTER_SRC/../../lib/base-script.sh" "$TREE/scripts/lib/"
  cp "$CLUSTER_SRC/../config/ansible.cfg" "$TREE/scripts/env-lxd/config/"
  cp "$CLUSTER_SRC/../../../development/ansible/roles/xroad-cs/defaults/main.yml" "$TREE/development/ansible/roles/xroad-cs/defaults/"
  mkdir -p "$(dirname "$JAR")"
  touch "$TREE/development/ansible/upgrade-from-7/xroad_cs_7x_base.yml" "$TREE/development/ansible/xroad_cs_upgrade_from_7.yml" \
    "$TREE/development/hurl/scenarios/cs-node-token-login.hurl" \
    "$TREE/development/ansible/xroad_cs_upgrade_from_7_issuer_service.yml" "$TREE/roles-src/ansible/roles/xroad-cs/main.yml" "$JAR"

  make_stub "$TREE/bin/lxc" <<'EOF'
#!/bin/bash
echo "lxc $*" >>"$CALLS"
case "$1" in
  list) [[ -n "${STUB_ABSENT:-}" && "$*" == *"^$STUB_ABSENT\$"* && -e "$TREE/absent" ]] || echo RUNNING ;;
  delete) [[ -z "${STUB_ABSENT:-}" || ! -e "$TREE/absent" ]] || exit 1; exit "${STUB_LXC_DELETE_EXIT:-0}" ;;
  info) echo "  kernel_architecture: ${STUB_ARCH:-x86_64}" ;;
  config) printf '%s\n' "${STUB_REPO_SOURCE-$(cd "$TREE" && pwd -P)/deployment/native-packages/build}" ;;
  query) [[ -z "${STUB_NO_SNAPSHOT:-}" ]] || exit 1 ;;
  stop) exit "${STUB_LXC_STOP_EXIT:-0}" ;;
  start) exit "${STUB_LXC_START_EXIT:-0}" ;;
  exec)
    shift
    while [[ "$1" == --env ]]; do shift 2; done
    container=$1
    shift
    [[ "$1" == -- ]] && shift
    case "$1" in
      dpkg-query)
        printf '%s' "${STUB_VERSION:-7.8.3-1.ubuntu24.04}"
        ;;
      grep) echo "spring.datasource.url = jdbc:postgresql://xrd-cs-lb.lxd:5432/centerui_production" ;;
      patronictl)
        if [[ -n "${STUB_PATRONI_EMPTY:-}" ]]; then
          echo '[]'
        else
          echo '[{"Member":"xrd-db1","Role":"Leader","State":"running"},{"Member":"xrd-db2","Role":"Replica","State":"streaming"}]'
        fi
        ;;
      crudini)
        case "$*" in
          *node.ini*) printf '%s\n' "${STUB_NODE_NAME-node_${container#xrd-cs}}" ;;
          *local.ini*) printf '%s\n' "${STUB_HA_NAME-node_${container#xrd-cs}}" ;;
        esac
        ;;
      systemctl)
        if [[ "$*" == *--all* ]]; then
          printf '%b\n' "${STUB_UNITS-xroad-signer.service loaded active running Signer\nxroad-center.service loaded active running Center\nxroad-obsolete.service not-found inactive dead xroad-obsolete.service}"
        fi
        ;;
      bash)
        cat >/dev/null
        if [[ "$*" == *Status-Abbrev* ]]; then
          [[ -z "${STUB_GUARD_FAIL:-}" ]] || exit 1
          printf '%s\nstate-read\n' "${STUB_CENTER_STATUS:-}"
        elif [[ "$*" == *sys/ha-status* ]]; then
          echo "${STUB_MEMBERS-2 1}"
        elif [[ "$*" == *xrd-secret/tls* ]]; then
          printf '%b\n' "${STUB_OPENBAO-admin-service/${*: -1}: certificate privateKey\nmanagement-service/${*: -1}: certificate privateKey}"
        else
          echo '{"software_token_init_status":"INITIALIZED"}'
        fi
        ;;
    esac
    ;;
esac
exit 0
EOF
  make_stub "$TREE/bin/uname" <<'EOF'
#!/bin/bash
echo Darwin
EOF
  make_stub "$TREE/bin/limactl" <<'EOF'
#!/bin/bash
echo "limactl $*" >>"$CALLS"
printf 'NAME STATUS\nxroad-lxd Running\n'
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
echo "ansible-playbook $* ANSIBLE_ROLES_PATH=$ANSIBLE_ROLES_PATH roles=$(ls "$ANSIBLE_ROLES_PATH" 2>&1) ANSIBLE_CONFIG=${ANSIBLE_CONFIG:-}" >>"$CALLS"
[[ "$*" != *--syntax-check* ]] || exit "${STUB_SYNTAX_EXIT:-0}"
printf 'PLAY RECAP *****\nxrd-cs1 : ok=5 changed=%s unreachable=0 failed=0\n' "${STUB_CHANGED:-0}"
[[ "$*" != *xroad_cs_upgrade_from_7_issuer_service.yml* ]] || exit "${STUB_ISSUER_EXIT:-0}"
exit "${STUB_PLAYBOOK_EXIT:-0}"
EOF
  make_stub "$CLUSTER/start-cluster.sh" <<'EOF'
#!/bin/bash
echo "start-cluster.sh $*" >>"$CALLS"
rm -f "$TREE/absent"
exit "${STUB_START_EXIT:-0}"
EOF
  make_stub "$CLUSTER/init-nodes.sh" <<'EOF'
#!/bin/bash
echo "init-nodes.sh CS_INIT_SCENARIO=$CS_INIT_SCENARIO CS_INIT_SKIP_AUTOLOGIN=${CS_INIT_SKIP_AUTOLOGIN:-}" >>"$CALLS"
exit "${STUB_INIT_EXIT:-0}"
EOF
  make_stub "$CLUSTER/create-signing-keys.sh" <<'EOF'
echo "create-signing-keys.sh CLUSTER_INVENTORY=$CLUSTER_INVENTORY" >>"$CALLS"
exit "${STUB_KEYS_EXIT:-0}"
EOF
  make_stub "$CLUSTER/check-cluster.sh" <<'EOF'
#!/bin/bash
echo "check-cluster.sh CLUSTER_INVENTORY=$CLUSTER_INVENTORY" >>"$CALLS"
exit "${STUB_CHECK_CLUSTER_EXIT:-0}"
EOF
  make_stub "$TREE/scripts/env-lxd/scripts/snapshot-containers.sh" <<'EOF'
#!/bin/bash
echo "snapshot-containers.sh $*" >>"$CALLS"
EOF
  make_stub "$TREE/scripts/env-lxd/scripts/restore-containers.sh" <<'EOF'
#!/bin/bash
echo "restore-containers.sh $*" >>"$CALLS"
exit "${STUB_RESTORE_EXIT:-0}"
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
output_count_is() { [[ "$(grep -c -- "$1" "$OUTPUT")" == "$2" ]]; }
output_lacks() { ! grep -q -- "$1" "$OUTPUT"; }
calls_have() { grep -q -- "$1" "$CALLS"; }
calls_lack() { ! grep -q -- "$1" "$CALLS"; }
line_of() { grep -n -m1 -- "$1" "$CALLS" | cut -d: -f1; }
rc_is() { [[ "$RC" -eq "$1" ]]; }
nothing_ran() { ! grep -v -- --syntax-check "$CALLS" | grep -Eq '^(start-cluster|init-nodes|create-signing-keys|check-cluster|snapshot-containers|restore-containers)\.sh|^ansible-playbook|^lxc delete'; }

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
unset STUB_CENTER_STATUS STUB_VERSION STUB_NO_TAG STUB_PLAYBOOK_EXIT STUB_START_EXIT STUB_ARCH XROAD7_PACKAGES_DIR \
  STUB_NO_SNAPSHOT STUB_RESTORE_EXIT STUB_LXC_STOP_EXIT STUB_LXC_START_EXIT STUB_PATRONI_EMPTY STUB_NODE_NAME STUB_HA_NAME STUB_UNITS STUB_OPENBAO \
  STUB_ABSENT STUB_LXC_DELETE_EXIT STUB_CHECK_CLUSTER_EXIT STUB_MEMBERS STUB_INIT_EXIT STUB_ISSUER_EXIT

log_info "usage"
run_script
check "no arguments: usage, exit 1" rc_is 1
check "no arguments: nothing runs" nothing_ran
run_script bogus
check "unknown subcommand: exit 1" rc_is 1
run_script upgrade
check "upgrade without a mode: exit 1" rc_is 1
check "upgrade without a mode: says what it needs" output_has "upgrade needs --mode=upgrade-all or --mode=join"
check "upgrade without a mode: nothing runs" nothing_ran
run_script upgrade --mode=bogus
check "upgrade with an unknown mode: exit 1" rc_is 1
check "upgrade with an unknown mode: nothing runs" nothing_ran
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
check "aarch64 without packages: prints the build commands" output_has "build_packages.sh -p -r noble"
check "aarch64 without packages: prints the compile command" output_has "-PxroadBuildType=RELEASE build -xtest -xintTest -x installGitHooks"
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
check "base: database layer, base play, initialisation, signing keys and snapshot run in this order" \
  in_order "^start-cluster.sh" "^ansible-playbook" "^init-nodes.sh" "^create-signing-keys.sh" "^snapshot-containers.sh"
check "base: the database layer skips the node initialisation and builds the layers" \
  calls_have "^start-cluster.sh --skip-init-nodes --tags init,repo,etcd,db,lb,hurl -e ubuntu_releasever=noble"
check "base: the pass-through option reaches start-cluster.sh" \
  calls_have "^start-cluster.sh .*-e patroni_postgresql_version=15"
check "base: the base play gets the version" calls_have "^ansible-playbook .*xroad_cs_7x_base.yml .*-e xroad_upgrade_from=7.8.3"
check "base: the base play gets the pass-through option" calls_have "^ansible-playbook .*-e patroni_postgresql_version=15"
check "base: the base play uses the roles of the tag" calls_have "ANSIBLE_ROLES_PATH=.*/ansible/roles roles=xroad-cs"
check "base: the temporary roles directory is removed" roles_dir_removed
check "base: the initialisation skips the signer autologin" calls_have "^init-nodes.sh CS_INIT_SCENARIO= CS_INIT_SKIP_AUTOLOGIN=true\$"
check "base: the signing keys script gets the inventory of the run" calls_have "^create-signing-keys.sh CLUSTER_INVENTORY=/.*inventory.yml"
check "base: the snapshot custom covers the database, load balancer and Central Server containers" \
  calls_have "^snapshot-containers.sh --name=custom --containers=xrd-db1 xrd-db2 xrd-cs-lb xrd-cs1 xrd-cs2\$"
check "base: every container of the cluster is stopped with one call before the snapshot" \
  calls_have "^lxc stop xrd-db1 xrd-db2 xrd-cs-lb xrd-cs1 xrd-cs2\$"
check "base: stop all, snapshot, start database and load balancer, start Central Server nodes, wait for Patroni, checks" \
  in_order "^init-nodes.sh" "^create-signing-keys.sh" "^lxc stop " "^snapshot-containers.sh" "^lxc start xrd-db1 xrd-db2 xrd-cs-lb\$" \
  "^lxc start xrd-cs1 xrd-cs2\$" "^lxc exec xrd-db1 -- patronictl" "^lxc exec xrd-cs1 -- systemctl"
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
export STUB_KEYS_EXIT=1
run_script base
check "base with a failed signing key creation: exit 2" rc_is 2
check "base with a failed signing key creation: says what failed" output_has "upgrade-from-7: the signing key creation failed"
check "base with a failed signing key creation: nothing is stopped" calls_lack "^lxc stop"
check "base with a failed signing key creation: no snapshot" calls_lack "^snapshot-containers.sh"
unset STUB_KEYS_EXIT
export STUB_LXC_STOP_EXIT=1
run_script base
check "base with a failed stop of the containers: exit 2" rc_is 2
check "base with a failed stop of the containers: says what failed" output_has "cannot stop the cluster containers before the snapshot"
check "base with a failed stop of the containers: no snapshot" calls_lack "^snapshot-containers.sh"
unset STUB_LXC_STOP_EXIT
export STUB_LXC_START_EXIT=1
run_script base
check "base with a failed start after the snapshot: exit 2" rc_is 2
check "base with a failed start after the snapshot: no Patroni wait" calls_lack "^lxc exec .* -- patronictl"
check "base with a failed start after the snapshot: no check" calls_lack "^lxc exec .* -- systemctl"
unset STUB_LXC_START_EXIT

log_info "upgrade refuses a missing jar"
mv "$JAR" "$JAR.away"
run_script upgrade --mode=upgrade-all
check "upgrade without the default jar: exit 1" rc_is 1
check "upgrade without the default jar: names the directory" output_has "no migration-cli-\*.jar in $TREE/src/tool/migration-cli/build/libs"
check "upgrade without the default jar: prints the Gradle command" output_has "gradlew -p $TREE/src :tool:migration-cli:shadowJar"
check "upgrade without the default jar: nothing runs" nothing_ran
run_script upgrade --mode=upgrade-all --migration-cli="$TREE/other.jar" --restore
check "upgrade with a missing --migration-cli jar: exit 1" rc_is 1
check "upgrade with a missing --migration-cli jar: nothing runs, no restore" nothing_ran
mv "$JAR.away" "$JAR"

log_info "upgrade"
export STUB_VERSION=8.0.0-1
run_script upgrade --mode=upgrade-all -e extra_var=1
check "upgrade: exit 0" rc_is 0
check "upgrade: the play gets the mode, the default jar and the inventory without a roles path" \
  calls_have "^ansible-playbook -i .*inventory.yml .*xroad_cs_upgrade_from_7.yml --forks 5 -e onMacOs=[a-z]* -e xroad_upgrade_mode=upgrade-all -e xroad_migration_cli_jar=$JAR -e extra_var=1 ANSIBLE_ROLES_PATH= "
check "upgrade: without --restore nothing is restored" calls_lack "^restore-containers.sh"
check "upgrade: no database layer" calls_lack "^start-cluster.sh"
check "upgrade: no node initialisation" calls_lack "^init-nodes.sh CS_INIT_SCENARIO= "
check "upgrade: no snapshot" calls_lack "^snapshot-containers.sh"
check "upgrade: the play runs before the checks" in_order "^ansible-playbook" "^lxc exec xrd-cs1 -- dpkg-query"
check "upgrade: every Central Server node is checked" calls_have "^lxc exec xrd-cs2 -- dpkg-query"
check "upgrade: milestone node upgraded" output_has "upgrade-from-7: node_1 upgraded to 8.0.0-1"
check "upgrade: the probe prints key names" output_has "OpenBao key names of xrd-cs1: admin-service/node_1: certificate privateKey"
check "upgrade: milestone checks passed" output_has "upgrade-from-7: checks passed (upgrade)"
check "upgrade of two nodes: both nodes, the OpenBao members and the cluster check run in this order" \
  in_order "^lxc exec xrd-cs1 -- dpkg-query" "^lxc exec xrd-cs2 -- dpkg-query" "^lxc exec xrd-cs1 -- bash -c printf 'X-Vault-Token" "^check-cluster.sh"
check "upgrade of two nodes: the cluster check gets the inventory of the run" calls_have "^check-cluster.sh CLUSTER_INVENTORY=/.*inventory.yml"
check "upgrade of two nodes: the OpenBao members are reported" output_has "OpenBao has 2 members and one active member"
check "upgrade of two nodes: OpenBao members, token login, Issuer Service set-up and cluster check run in this order" \
  in_order "^lxc exec xrd-cs1 -- bash -c printf 'X-Vault-Token" "^init-nodes.sh CS_INIT_SCENARIO=/.*/cs-node-token-login.hurl " \
  "^ansible-playbook .*xroad_cs_upgrade_from_7_issuer_service.yml" "^check-cluster.sh"
check "upgrade of two nodes: the Issuer Service play gets the inventory, the ansible.cfg and the pass-through option" \
  calls_have "^ansible-playbook -i /.*inventory.yml /.*xroad_cs_upgrade_from_7_issuer_service.yml -e extra_var=1 ANSIBLE_ROLES_PATH= .* ANSIBLE_CONFIG=/.*ansible.cfg\$"
check "upgrade of two nodes: the Issuer Service play does not get the upgrade variables" \
  calls_lack "xroad_cs_upgrade_from_7_issuer_service.yml.*xroad_upgrade_mode"
check "upgrade of two nodes: the token login is the only initialisation scenario" \
  calls_lack "^init-nodes.sh CS_INIT_SCENARIO= "
check "upgrade of two nodes: milestone token login" output_has "upgrade-from-7: operator step: software token login on every Central Server node"
check "upgrade of two nodes: milestone Issuer Service set-up" output_has "upgrade-from-7: operator step: Issuer Service set-up on the first Central Server node"
export STUB_INIT_EXIT=1
run_script upgrade --mode=upgrade-all
check "upgrade with a failed token login: exit 2" rc_is 2
check "upgrade with a failed token login: names the step" output_has "the operator step software token login failed"
check "upgrade with a failed token login: no Issuer Service set-up" calls_lack "xroad_cs_upgrade_from_7_issuer_service.yml"
check "upgrade with a failed token login: no cluster check" calls_lack "^check-cluster.sh"
check "upgrade with a failed token login: no checks-passed milestone" output_lacks "checks passed (upgrade)"
unset STUB_INIT_EXIT
export STUB_ISSUER_EXIT=1
run_script upgrade --mode=upgrade-all
check "upgrade with a failed Issuer Service set-up: exit 2" rc_is 2
check "upgrade with a failed Issuer Service set-up: names the step" output_has "the operator step Issuer Service set-up failed"
check "upgrade with a failed Issuer Service set-up: the token login ran" calls_have "^init-nodes.sh CS_INIT_SCENARIO=.*cs-node-token-login.hurl"
check "upgrade with a failed Issuer Service set-up: no cluster check" calls_lack "^check-cluster.sh"
check "upgrade with a failed Issuer Service set-up: no checks-passed milestone" output_lacks "checks passed (upgrade)"
unset STUB_ISSUER_EXIT
export STUB_CHECK_CLUSTER_EXIT=1
run_script upgrade --mode=upgrade-all
check "upgrade with a failing cluster check: exit 3" rc_is 3
check "upgrade with a failing cluster check: no checks-passed milestone" output_lacks "checks passed (upgrade)"
unset STUB_CHECK_CLUSTER_EXIT
export STUB_MEMBERS="1 1"
run_script upgrade --mode=upgrade-all
check "upgrade with one OpenBao member for two nodes: exit 3" rc_is 3
check "upgrade with one OpenBao member for two nodes: names the check" output_has "check failed: OpenBao seen from xrd-cs1 has '1 1'"
check "upgrade with one OpenBao member for two nodes: no cluster check" calls_lack "^check-cluster.sh"
check "upgrade with one OpenBao member for two nodes: no operator step" \
  calls_lack "^init-nodes.sh\|xroad_cs_upgrade_from_7_issuer_service.yml"
unset STUB_MEMBERS

log_info "upgrade --mode=join"
run_script upgrade --migration-cli="$JAR" --mode=join -e extra_var=1
check "join: exit 0" rc_is 0
check "join: the play gets the mode and the jar" calls_have "-e xroad_upgrade_mode=join -e xroad_migration_cli_jar=$JAR "
check "join: the second node is deleted, the first is not" calls_have "^lxc delete -f xrd-cs2\$"
check "join: the first node is not deleted" calls_lack "^lxc delete .*xrd-cs1"
check "join: the cluster play skips the initialisation, keeps to the container and Central Server tags, pins the Ubuntu release and gets the pass-through option" \
  calls_have "^start-cluster.sh --skip-init-nodes --tags init,cs -e ubuntu_releasever=noble -e extra_var=1\$"
check "join: upgrade play, first node check, delete, cluster play, initialisation, signing keys, second node check, cluster check run in this order" \
  in_order "^ansible-playbook" "^lxc exec xrd-cs1 -- dpkg-query" "^lxc delete -f xrd-cs2" "^start-cluster.sh" "^init-nodes.sh" \
  "^create-signing-keys.sh" "^lxc exec xrd-cs2 -- dpkg-query" "^check-cluster.sh"
check "join: the cluster check gets the inventory of the run" calls_have "^check-cluster.sh CLUSTER_INVENTORY=/.*inventory.yml"
check "join: no restore" calls_lack "^restore-containers.sh"
check "join: no token login scenario and no Issuer Service play" \
  calls_lack "cs-node-token-login.hurl\|xroad_cs_upgrade_from_7_issuer_service.yml"
check "join: milestone first node upgraded is logged once" output_count_is "upgrade-from-7: node_1 upgraded to 8.0.0-1" 1
check "join: milestone second node joined" output_has "upgrade-from-7: node_2 joined as a fresh 8 node (8.0.0-1)"
check "join: milestone checks passed" output_has "upgrade-from-7: checks passed (join)"
export STUB_ABSENT=xrd-cs2
touch "$TREE/absent"
run_script upgrade --mode=join
check "join with no second container: exit 0" rc_is 0
check "join with no second container: nothing to delete" calls_lack "^lxc delete"
check "join with no second container: the cluster play still runs" calls_have "^start-cluster.sh"
unset STUB_ABSENT
for limit_options in "--limit xrd-cs2" "--limit xrd-cs1" "--limit=xrd-cs1" "-l xrd-cs1"; do
  # shellcheck disable=SC2086
  run_script upgrade --mode=join $limit_options
  check "join $limit_options: exit 1" rc_is 1
  check "join $limit_options: says no --limit" output_has "takes no --limit"
  check "join $limit_options: nothing runs" nothing_ran
done
export STUB_VERSION=7.8.3-1.ubuntu24.04
run_script upgrade --mode=join
check "join with the first node not on 8: exit 3" rc_is 3
check "join with the first node not on 8: no container is deleted" calls_lack "^lxc delete"
check "join with the first node not on 8: no cluster play" calls_lack "^start-cluster.sh"
export STUB_VERSION=8.0.0-1
export STUB_LXC_DELETE_EXIT=1
run_script upgrade --mode=join
check "join with a failed delete: exit 2" rc_is 2
check "join with a failed delete: no cluster play" calls_lack "^start-cluster.sh"
unset STUB_LXC_DELETE_EXIT
export STUB_START_EXIT=1
run_script upgrade --mode=join
check "join with a failed cluster play: exit 2" rc_is 2
check "join with a failed cluster play: no initialisation" calls_lack "^init-nodes.sh"
unset STUB_START_EXIT
export STUB_KEYS_EXIT=1
run_script upgrade --mode=join
check "join with a failed signing key creation: exit 2" rc_is 2
check "join with a failed signing key creation: no check of the cluster" calls_lack "^check-cluster.sh"
unset STUB_KEYS_EXIT
export STUB_CHECK_CLUSTER_EXIT=1
run_script upgrade --mode=join
check "join with a failing cluster check: exit 3" rc_is 3
check "join with a failing cluster check: no checks-passed milestone" output_lacks "checks passed (join)"
unset STUB_CHECK_CLUSTER_EXIT

log_info "upgrade --limit"
for limit_options in "--limit xrd-cs1" "--limit=xrd-cs1" "-l xrd-cs1"; do
  # shellcheck disable=SC2086
  run_script upgrade --mode=upgrade-all $limit_options
  check "upgrade $limit_options: exit 0" rc_is 0
  check "upgrade $limit_options: the play gets the option" calls_have "^ansible-playbook .*xroad_cs_upgrade_from_7.yml .* $limit_options ANSIBLE_ROLES_PATH"
  check "upgrade $limit_options: the node in the limit is checked" calls_have "^lxc exec xrd-cs1 -- dpkg-query"
  check "upgrade $limit_options: the node outside the limit is not checked" calls_lack "^lxc exec xrd-cs2 -- dpkg-query"
  check "upgrade $limit_options: one node gets no OpenBao member check and no cluster check" calls_lack "^check-cluster.sh"
  check "upgrade $limit_options: one node gets no operator step" \
    calls_lack "^init-nodes.sh\|xroad_cs_upgrade_from_7_issuer_service.yml"
done

log_info "upgrade --restore"
run_script upgrade --mode=upgrade-all --restore --limit xrd-cs1
check "upgrade --restore: exit 0" rc_is 0
check "upgrade --restore: restores the snapshot custom of all five containers, whatever the limit" \
  calls_have "^restore-containers.sh --name=custom --containers=xrd-db1 xrd-db2 xrd-cs-lb xrd-cs1 xrd-cs2\$"
check "upgrade --restore: restore, Patroni wait, play and checks run in this order" \
  in_order "^restore-containers.sh" "^lxc exec xrd-db1 -- patronictl" "^ansible-playbook .*--forks" "^lxc exec xrd-cs1 -- dpkg-query"
check "upgrade --restore: milestone snapshot restored" output_has "upgrade-from-7: snapshot custom restored"
check "upgrade --restore: every container is stopped with one call before the restore" \
  calls_have "^lxc stop xrd-db1 xrd-db2 xrd-cs-lb xrd-cs1 xrd-cs2\$"
check "upgrade --restore: snapshot check, stop all, restore, Patroni wait, play run in this order" \
  in_order "^lxc query /1.0/instances/xrd-cs2/snapshots/custom" "^lxc stop " "^restore-containers.sh" "^lxc exec xrd-db1 -- patronictl" "^ansible-playbook .*--forks"
export STUB_NO_SNAPSHOT=1
run_script upgrade --mode=upgrade-all --restore
check "upgrade --restore without a snapshot: exit 1" rc_is 1
check "upgrade --restore without a snapshot: stops nothing" calls_lack "^lxc stop"
check "upgrade --restore without a snapshot: says which snapshot" output_has "has no snapshot custom; run delete-cluster.sh, then base"
check "upgrade --restore without a snapshot: nothing runs" nothing_ran
run_script upgrade --mode=upgrade-all
check "upgrade without --restore does not need the snapshot" rc_is 0
unset STUB_NO_SNAPSHOT
export STUB_RESTORE_EXIT=1
run_script upgrade --mode=upgrade-all --restore
check "upgrade with a failed restore: exit 2" rc_is 2
check "upgrade with a failed restore: no play" calls_lack "^ansible-playbook .*--forks"
unset STUB_RESTORE_EXIT
export STUB_LXC_STOP_EXIT=1
run_script upgrade --mode=upgrade-all --restore
check "upgrade with a failed stop before the restore: exit 2" rc_is 2
check "upgrade with a failed stop before the restore: says what failed" output_has "cannot stop the cluster containers before the restore"
check "upgrade with a failed stop before the restore: no restore, no play" nothing_ran
unset STUB_LXC_STOP_EXIT
export STUB_PATRONI_EMPTY=1
run_script upgrade --mode=upgrade-all --restore
check "upgrade with Patroni not converging after the restore: exit 2" rc_is 2
check "upgrade with Patroni not converging after the restore: no play" calls_lack "^ansible-playbook .*--forks"
unset STUB_PATRONI_EMPTY

log_info "upgrade failures"
export STUB_PLAYBOOK_EXIT=4
run_script upgrade --mode=upgrade-all
check "a failed upgrade play: exit 2" rc_is 2
check "a failed upgrade play: no check runs" calls_lack "^lxc exec .* dpkg-query"
check "a failed upgrade play: no operator step" calls_lack "^init-nodes.sh\|xroad_cs_upgrade_from_7_issuer_service.yml"
unset STUB_PLAYBOOK_EXIT
export STUB_VERSION=7.8.3-1.ubuntu24.04
run_script upgrade --mode=upgrade-all
check "upgrade with a node still on 7: exit 3" rc_is 3
check "upgrade with a node still on 7: names the failed check" output_has "check failed: version of xrd-cs1 is '7.8.3-1.ubuntu24.04', expected 8.*"
export STUB_VERSION=8.0.0-1
export STUB_UNITS='xroad-signer.service loaded active running Signer\nxroad-center.service loaded failed failed Center'
run_script upgrade --mode=upgrade-all
check "upgrade with an inactive unit: exit 3" rc_is 3
check "upgrade with an inactive unit: names the unit" output_has "not active: xroad-center.service"
export STUB_UNITS=''
run_script upgrade --mode=upgrade-all
check "upgrade with no X-Road unit listed: exit 3" rc_is 3
unset STUB_UNITS
export STUB_NODE_NAME=node_9
run_script upgrade --mode=upgrade-all
check "upgrade with another node name: exit 3" rc_is 3
check "upgrade with another node name: names the check" output_has "check failed: node name of xrd-cs1 is 'node_9', expected the ha-node-name 'node_1'"
unset STUB_NODE_NAME
export STUB_HA_NAME=''
run_script upgrade --mode=upgrade-all
check "upgrade with no ha-node-name to compare with: exit 3" rc_is 3
unset STUB_HA_NAME
export STUB_OPENBAO='admin-service/node_1: none\nmanagement-service/node_1: certificate privateKey'
run_script upgrade --mode=upgrade-all
check "upgrade with no TLS keys of the admin service in OpenBao: exit 3" rc_is 3
check "upgrade with no TLS keys of the admin service in OpenBao: names the check" output_has "check failed: OpenBao has no certificate and privateKey for admin-service/node_1"
unset STUB_OPENBAO STUB_VERSION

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
