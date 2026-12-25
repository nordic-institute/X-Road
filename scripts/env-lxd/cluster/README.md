# LXD Central Server cluster

A two-node Central Server cluster on LXD, built from the packages of this checkout. Both nodes use one PostgreSQL database and share one OpenBao cluster: node 1 creates it and node 2 joins it with the product scripts (`secret-store-cluster-config.sh`, `secret-store-cluster-bundle.sh`). Patroni runs PostgreSQL on two hosts (one leader, one streaming replica) and fails over automatically. A haproxy host gives the cluster one name and one database write address.

| Host | Role |
|---|---|
| `xrd-cs1`, `xrd-cs2` | Central Server nodes |
| `xrd-db1`, `xrd-db2` | PostgreSQL with Patroni, and etcd |
| `xrd-cs-lb` | haproxy and the third etcd member |
| `xrd-repo` | package repository, shared with the dev env |
| `xrd-hurl` | runs hurl for the initialisation and the signing keys of the nodes; the dev env's own `xrd-hurl` when the cluster runs in the dev env |

Limits:

- `start-cluster.sh` initialises both nodes through hurl (see [Initialisation](#initialisation)): instance identifier `DEV`, the development token PIN, token login through the admin API and signer autologin. The standalone cluster has no signing keys, CA, timestamping service or members, so it generates no global configuration. In the dev env profile, `create-signing-keys.sh` creates the signing keys of every node (see [Signing keys](#signing-keys)).
- In the dev env profile, `start-env.sh` runs `start-cluster.sh --skip-init-nodes`, then `../init-env.sh --profile=cluster`: `init-nodes.sh` for every node, `create-signing-keys.sh`, `setup.hurl` (full setup through node 1; the inventory of the profile sets `hurl_skip_cs_node_init=true`, so `setup.hurl` neither initialises a node nor creates signing keys), then `../wait-xroad-ready.sh`. Both nodes end initialised, with an active signing key of each source.
- The Linux variant has not been run on a Linux host.

## Start, re-run, tear down

Build the packages first (`scripts/build-native-packages.sh -r resolute`). Run the commands below from the `core` directory. They are for macOS: the default `inventory.yml` reaches LXD in the lima VM `xroad-lxd`. On Linux, see [Linux](#linux).

Standalone cluster (only `xrd-repo` and the cluster hosts):

```
scripts/env-lxd/cluster/start-cluster.sh
```

Dev env with the cluster instead of the single-node `xrd-cs` (Security Servers, `xrd-is`, hurl setup; see [`../README.md`](../README.md#cluster-profile)):

```
cd scripts/env-lxd && ./start-env.sh --profile=cluster
```

Run the same command again to re-run. A run on an unchanged cluster changes nothing. It stops while a database or etcd host is not running: start the host with `fault-step.sh node-start <host>` (`node-thaw` when frozen) and run again.

Tear down:

```
scripts/env-lxd/cluster/delete-cluster.sh
```

This removes the cluster hosts and keeps `xrd-repo`. It removes `xrd-hurl` only when `start-cluster.sh` created it for the cluster (LXD config `user.xroad-cluster-hurl` is `true`); the dev env's `xrd-hurl` stays. `scripts/env-lxd/scripts/delete-env.sh` removes every `xrd-*` container.

### Linux

LXD runs directly on the host; no lima VM is used. Install and initialise LXD as described in [`../docs/linux-wsl-setup.md`](../docs/linux-wsl-setup.md). Then use the Linux inventory:

```
CLUSTER_INVENTORY=scripts/env-lxd/cluster/inventory.linux.sample.yml scripts/env-lxd/cluster/start-cluster.sh
```

For the dev env profile, run from `scripts/env-lxd`:

```
CLUSTER_INVENTORY=cluster/inventory.linux.sample.yml ./start-env.sh --profile=cluster \
  --custom-inventory=config/custom/linux-cluster.sample.hosts
```

Copy a sample before you change it: `config/custom/` ignores every file that is not a `*.sample.hosts` file. A user in the `lxd` group needs no `sudo`. If your setup needs it, add `-e onMacOs=yes --ask-become-pass` to `start-cluster.sh`.

## Addresses

| Address | Use |
|---|---|
| `xrd-cs-lb.lxd` | cluster name: the LXD name of `xrd-cs-lb`; haproxy passes ports 80, 6183, 6185 and 6187 to both nodes |
| `xrd-cs-lb.lxd:5432` | PostgreSQL write address: always the Patroni leader |
| `xrd-cs-lb.lxd:5433` | PostgreSQL read-only address: a streaming replica; refuses connections while only the leader runs |
| `https://xrd-cs1.lxd:4000` | Central Server admin UI of node 1; node 2 serves its own at `https://xrd-cs2.lxd:4000` |

`start-cluster.sh` prints these at the end.

The dev env profile sets `xroad_cs_issuer_provisioning_exposed=true`, so the Issuer Service of every node accepts plaintext provisioning calls on port 5460 from outside the node. The e2e program needs it for the credential revocation test. The inventory leaves it off.

A node serves the Issuer Service ports only with an Issuer Service TLS certificate. With `cs_ds_tls_throwaway=true` (default) the playbook issues it from a throwaway CA. The dev env profile sets it to `false`, because `setup.hurl` issues the certificate from the test CA.

## Initialisation

Ansible only installs the Central Server. `init-nodes.sh` initialises the nodes afterwards, one node at a time in inventory order, with the hurl scenario [`development/hurl/scenarios/cs-node-init.hurl`](../../../development/hurl/scenarios/cs-node-init.hurl). The script initialises every node of `cs_nodes`. `start-cluster.sh` runs it after the playbook, and `../init-env.sh` runs it before `setup.hurl`. `setup.hurl` expects the answer 200 on its own initialisation request, so the hurl host must set the variable `skip_cs_node_init` to `true` (inventory variable `hurl_skip_cs_node_init`) when the script has initialised the nodes. The script runs hurl inside the `hurl_servers` host of the inventory (`xrd-hurl`), which the playbook creates when it is absent and installs hurl on. It sends the scenario and the two secrets on the standard input, so no secret is on a command line, and hurl redacts them in its output. The scenario is not in the hurl host's scenario directory, so `run-hurl.sh` never adds it to `setup.hurl`.

The scenario logs in to the admin API, waits until the initialisation status is known, sends the initialisation request without retries, and accepts the answers 200 (initialised now) and 409 (already initialised, or a failed token initialisation). It then asserts that the status is `INITIALIZED`, that the instance identifier is the expected one and that the Central Server address is not empty, so a 409 after a failed token initialisation fails the run. It then logs in software token `0` (any answer is accepted: an active token refuses the login), sets the shared `xroad.signer.autologin.enabled` row to `true` through `PATCH /api/v1/system/property`, and waits until token `0` is logged in. The token login stores the PIN under `signer/token-pins/<node>/` in OpenBao, which the autologin of a restarted signer reads. The signer is not restarted; `check-signer-restart.sh` proves the autologin.

The scenario is the contract between the environments that run it. Run it with `hurl --test --insecure --connect-timeout 15` on the scenario file, once per node:

| Name | Kind | Meaning |
|---|---|---|
| `cs_node_host` | variable (`--variable`) | admin API host of the node; also stored as its Central Server address, so it is the node's own host name, never the cluster name |
| `cs_admin_user` | variable | admin user name |
| `cs_instance_identifier` | variable | instance identifier of the Central Server |
| `skip_autologin` | variable | `true` leaves out the signer autologin property request, which an X-Road 7 node does not have; `false` sends it |
| `cs_admin_password` | secret (`HURL_SECRET_cs_admin_password`) | admin password |
| `cs_token_pin` | secret (`HURL_SECRET_cs_token_pin`) | software token PIN; it must not contain `"` or `\`, because the scenario writes it into a JSON string |

`init-nodes.sh` takes these values as follows:

| Name | Source |
|---|---|
| `cs_node_host` | the node's address (`<node>.lxd`) |
| `cs_admin_user` | `XROAD_ADMIN_USER`, default `xrd` |
| `cs_instance_identifier` | `xroad_cs_instance_identifier` of the inventory, default `DEV` |
| `skip_autologin` | `CS_INIT_SKIP_AUTOLOGIN`, default `false`; `upgrade-from-7.sh base` sets `true` |
| `cs_admin_password` | `XROAD_ADMIN_PASSWORD`, else `xroad_cs_admin_password` of the inventory, else the development default |
| `cs_token_pin` | `cs_cluster_token_pin` of the inventory (a throwaway development value); the script stops when it is empty or has a `"` or `\` |

`start-cluster.sh --skip-init-nodes` leaves the nodes uninitialised; run `init-nodes.sh` later. A run of `start-cluster.sh` or `init-nodes.sh` on an initialised cluster changes nothing: the scenario answers 409 and its status assertions hold.

`check-signer-restart.sh` needs an initialised cluster. It waits for all software tokens to be logged in before the first restart and fails with a message about this precondition when they are not.

## Signing keys

A Central Server node generates global configuration only when it has an active INTERNAL and an active EXTERNAL configuration signing key, and signing keys belong to one node. `create-signing-keys.sh` creates them on every node of `cs_nodes`, with the hurl scenario [`development/hurl/scenarios/cs-node-signing-keys.hurl`](../../../development/hurl/scenarios/cs-node-signing-keys.hurl). `../init-env.sh --profile=cluster` runs it after `init-nodes.sh` and before `setup.hurl`. Without keys a node never writes `/etc/xroad/globalconf`, and its Issuer Service has an empty trust list. The standalone `start-cluster.sh` does not run it.

`setup.hurl` creates no signing keys when `skip_cs_node_init` is `true`. For each node the script stops when the software token is not logged in (run `init-nodes.sh` first), reads the keys of token `0` through the admin API of that node, and runs the scenario through the same transport as `init-nodes.sh` (standard input, no secret on a command line). The first key of a source that a node gets becomes its active key, unless the source already has an active key. A node that is rebuilt under the `ha_node_name` of an earlier node finds the source rows of that node with their active key, so its new key stays inactive. The scenario creates the key of one source. It reads the `id` and `active` flag from the response of the key request and sends `PUT /api/v1/signing-keys/{id}/activate` (the Activate action of the UI) when the key is not active; it then asserts that the node has an active key of that source.

The script is safe to re-run. It runs the scenario once for each source in which the node has no key, and it does nothing for a node that has both. The check is in the script because the tokens response has no boolean for "has a key of this source" and hurl has no filter that turns a count into a boolean. Run the scenario with `hurl --test --insecure --connect-timeout 15` and these names:

| Name | Kind | Meaning |
|---|---|---|
| `cs_node_host` | variable | admin API host of the node |
| `cs_admin_user` | variable | admin user name |
| `source_type` | variable | `INTERNAL` or `EXTERNAL`: the configuration source that gets the key |
| `key_name` | variable | the label of the new key (the script passes `Internal signing key` and `External signing key`) |
| `cs_admin_password` | secret (`HURL_SECRET_cs_admin_password`) | admin password |

The first configuration anchor that the Security Servers download is built from every node that has signing keys when `setup.hurl` runs. `init-env.sh` runs `create-signing-keys.sh` before `setup.hurl`, so that anchor lists every node. The Security Servers do not depend on node 1: they learn the nodes that are added later from the shared parameters of the global configuration (XRDADR-13), so no new anchor is needed.

## Upgrade from X-Road 7

`upgrade-from-7.sh base` builds the starting point of the upgrade from X-Road 7: the same cluster with the X-Road 7.8.3 Central Server on `xrd-cs1` and `xrd-cs2`, installed on noble as in the X-Road 7 high availability guide. Both nodes use the database write address of the load balancer host, `[center] ha-node-name` is `node_1` and `node_2`, and node 2 gets the `db.properties` and the database admin properties (`centerui.database.admin_user`, `centerui.database.admin_password` in `/etc/xroad.properties`) of node 1 before its install.

Build the 8 packages first from this checkout for noble (`scripts/build-native-packages.sh -r noble`): the nodes of the upgrade path run noble, so `upgrade` installs the `.ubuntu24.04` packages of `deployment/native-packages/build/ubuntu24.04`. `start-cluster.sh` builds the package repository from them even though the nodes install 7.8.3 from the public X-Road repository. `base` and `upgrade` (not `upgrade --rerun`) exit 1 before any change when `ubuntu24.04` has no `xroad-registry_*.deb`, or when `ubuntu26.04` holds a Central Server package with a newer version than the newest one in `ubuntu24.04` (a build for resolute only); the message names the directory and the versions, and prints the build command. The VPN must be off.

The public repository publishes amd64 only. LXD on an arm64 host (an Apple silicon Mac) installs a rebuild of the tag instead. Check out the tag next to this checkout, in a directory named `xroad-7.8.3` (from the top of this repository: `git worktree add --detach ../xroad-7.8.3 7.8.3`). With `JAVA_HOME` a JDK 21, compile it with `xroad-7.8.3/src/gradlew -p xroad-7.8.3/src -PxroadBuildType=RELEASE build -xtest -xintTest -x installGitHooks` (add `-x :shared-ui:installNode` when Node is already in `src/.gradle/pnpm-node/`), then run `./build_packages.sh -p -r noble` from inside `xroad-7.8.3/src`; `./build_packages.sh -r noble --skip-tests` fails in a linked worktree. `base` reads the `.deb` files from `src/packages/build/ubuntu24.04` of that checkout (`XROAD7_PACKAGES_DIR` selects another directory; `XROAD7_CHECKOUT_DIR` selects the checkout, default `xroad-7.8.3` next to this checkout, else in the `.worktrees/core` directory of the workspace) and exits 1 before any change, printing these commands, when it has no `xroad-centralserver_*.deb`.

```
scripts/env-lxd/cluster/upgrade-from-7.sh base [--from=7.8.3] [ansible options]
scripts/env-lxd/cluster/upgrade-from-7.sh upgrade --mode=upgrade-all|join [--restore | --rerun] [--migration-cli=<jar>] [ansible options]
scripts/env-lxd/cluster/upgrade-from-7.sh check [--from=7.8.3]
```

`base` runs these steps:

1. `start-cluster.sh --skip-init-nodes --tags init,repo,etcd,db,lb,hurl -e ubuntu_releasever=noble`: containers, etcd, Patroni, load balancer and the hurl host. The ansible options of `base` go to this step and to step 2, for example `-e patroni_postgresql_version=15` (PostgreSQL 15 is the minimum for the 8 upgrade; Patroni defaults to 18).
2. The play [`development/ansible/upgrade-from-7/xroad_cs_7x_base.yml`](../../../development/ansible/upgrade-from-7/xroad_cs_7x_base.yml) with the roles of the git tag `--from`, extracted to a temporary directory (`ANSIBLE_ROLES_PATH`). `-e xroad7_package_repo="deb ..."` replaces the public 7.8.3 repository line. On an arm64 host the wrapper passes `-e xroad7_packages_dir=<directory>`, and the play copies those `.deb` files to `/xroad7` on each node and installs from there as a flat repository.
3. `init-nodes.sh` with [`cs-node-init.hurl`](../../../development/hurl/scenarios/cs-node-init.hurl) and `CS_INIT_SKIP_AUTOLOGIN=true` (the X-Road 7 admin API has no signer autologin property): instance identifier `DEV` and the token PIN of the inventory, on each node.
4. `create-signing-keys.sh`: the INTERNAL and EXTERNAL configuration signing keys on every node. X-Road 7 writes software token 0 to `keyconf.xml` only when it holds a key, so without the keys the `keyconf` step of the upgrade has nothing to migrate and the upgrade play fails. The script and its scenario are the ones of the dev env; they work against the 7.8.3 admin API unchanged.
5. The LXD snapshot `custom` of every container of the cluster except `xrd-repo`, taken with all of them stopped so that every etcd member and both databases are cut at the same time; the wrapper then starts the database and load balancer containers, then the Central Server nodes, waits for Patroni and runs the checks of `check`.

`check` reads every Central Server node: package version `--from-*`, no failed `xroad-*` unit, the admin UI on port 4000, the database host of `db.properties` (host only, never the password) equal to the write address of the inventory, and the initialisation status. Each probe waits at most `UPGRADE_CHECK_WAIT` seconds (default 180), and the waits for Patroni at most `UPGRADE_PATRONI_WAIT` seconds (default 180).

To go back to the base state, run `upgrade-from-7.sh upgrade --mode=upgrade-all --restore ...` (it restores, then upgrades). Do not run `../scripts/restore-containers.sh` alone: it restores one container at a time while the others run, and a running etcd member or database hands its newer state to a restored one. `upgrade --restore` stops all cluster containers first, restores them (each starts again after its restore) and waits for Patroni; `check` then shows the same state.

`upgrade` runs the play [`development/ansible/xroad_cs_upgrade_from_7.yml`](../../../development/ansible/xroad_cs_upgrade_from_7.yml), which follows the Central Server upgrade guide and then gives every node the TLS names that the `xroad-cs` role preseeds on a fresh node (`xroad_host_fqdn`, the host name and `xroad_cs_cluster_name` of the inventory, and the node address) as rows of its node name: a node whose rows differ, or whose certificates in OpenBao lack one of the names, gets them, loses its admin-service and management-service keys in OpenBao (deleted with the root token of `/etc/openbao/root-token`, as the guide does) and restarts the services, which create the keys again with those names (guide section 2.6.2). The script then checks every node the play upgraded: package version `8.*`, every `xroad-*` unit active, `[node] name` in `node.ini` equal to the 7.8.3 `ha-node-name`, and the key names (never values) of the node-scoped TLS paths in OpenBao. The VPN must be off (guide step 5 fetches the OpenBao key). `--restore` first stops all of those containers, restores the snapshot `custom` of each (a live etcd member would hand its newer state to the restored ones) and waits for Patroni. The jar defaults to the single `migration-cli-*.jar` built in this checkout; the script exits 1 before any change, and prints the build command (`src/gradlew -p src :tool:migration-cli:shadowJar`, JDK 25), when there is none, and also when there are several (`--migration-cli=<jar>` selects one). It also exits 1 before any change when `xrd-repo` mounts the package build directory of another checkout, because the upgrade installs the packages that `xrd-repo` serves: run `delete-cluster.sh` and `start-cluster.sh` from this checkout, or build the packages where `xrd-repo` mounts them. The ansible options pass through, so `--limit xrd-cs1` upgrades and checks node 1 only.

`upgrade --mode=upgrade-all --rerun` proves that a second run changes nothing. It runs the play again without a restore, exits 3 when the recap of any host shows `changed` above 0 or when the output has no recap, and checks the nodes. It is refused with `--restore` and with `--mode=join`. The script runs ansible with `ANSIBLE_FORCE_COLOR=false` because `../config/ansible.cfg` sets `force_color`, whose colour codes break the recap reading.

The mode `upgrade-all` upgrades every Central Server node in one run:

1. The play stops the `xroad-*` services of every node that is still on 7.8.
2. Node 1 is upgraded, then exports the OpenBao cluster bundle (in memory only).
3. Each further node gets the database credentials of node 1, imports the bundle, joins the OpenBao cluster of node 1 and is upgraded.
4. The script checks every upgraded node, then checks that OpenBao has one member for each node and one active member. A failed check is exit 3.
5. The script runs the operator steps of the upgrade guide, each logged. They are not a repair of the upgrade: no install play and no node initialisation run again.
   - Software token login on every node: `init-nodes.sh` with the scenario `development/hurl/scenarios/cs-node-token-login.hurl` logs in to the admin API and logs in the token with the PIN of the inventory. `xroad.signer.autologin.enabled` stays unchanged, as in X-Road 7.
   - Issuer Service set-up on node 1 only: the play `development/ansible/xroad_cs_upgrade_from_7_issuer_service.yml` sets the cluster DNS name (`xroad_cs_issuer_host` of the inventory) as the Issuer Service host, provisions the TLS certificate for `xroad_cs_ds_tls_san` and initialises the Issuer Service. It uses the tasks of the `xroad-cs` role and keeps what already exists. The ansible options pass through.
   A failed step is exit 2 and names the step.
6. The script runs `check-cluster.sh`, which now finds the tokens logged in. A failed check is exit 3.

A run with `--limit` that covers one node skips the OpenBao members check, the operator steps and `check-cluster.sh`.

The play stops the 7.8.3 services only on the nodes in its scope: every node in `upgrade-all` mode, node 1 only in `join` mode, and no node outside the `--limit` hosts. The other 7.8.3 nodes keep running, and in `join` mode node 2 runs 7.8.3 until the script deletes it. This is acceptable only on the idle LXD test cluster. On a real cluster, stop every 7.8.3 node first (cluster step 1 of the upgrade guide).

In the mode `join` the play upgrades only the first Central Server node.

The mode `join` then adds a fresh X-Road 8 node 2 to the upgraded node 1. After the checks of node 1 it:

1. Deletes every further Central Server container (`lxc delete -f`). This also deletes the snapshot `custom` of that container, so a later `upgrade --restore` stops with exit 1 until `delete-cluster.sh` and `base` rebuild the cluster.
2. `start-cluster.sh --skip-init-nodes --tags init,cs -e ubuntu_releasever=noble`, the same Ubuntu release as `base`: the cluster play recreates the container and installs the Central Server on every node, node 1 first. Node 2 imports the OpenBao cluster bundle of node 1 and joins its OpenBao cluster. The database layer and the package repository are not touched. The play runs over all Central Server nodes, because node 2 reads the cluster bundle that node 1 registers, so `--limit` is refused.
3. `init-nodes.sh` and `create-signing-keys.sh` for every node.
4. Checks node 1 again, then node 2 (package version `8.*`, every `xroad-*` unit active, `[node] name` equal to `xroad_cs_ha_node_name` of the inventory), then runs `check-cluster.sh`. Exit 2 is a failed play or initialisation, exit 3 a failed check.

`base` stops with exit 1 before any change when a Central Server node exists and is not running, or already has an `xroad-registry-core` package or one under its X-Road 7 name `xroad-center`, so a second run changes nothing: run `delete-cluster.sh` to start again. Exit 2 is a failed play, restore or initialisation, exit 3 a failed check.

The upgraded nodes lack the dev env parts that the cluster play adds while it installs a node: Mailpit, the JVM debug configuration, the shortened global configuration cadence and, for the e2e program, the plaintext provisioning port of the Issuer Service. Do not run the cluster play over upgraded nodes. Run `development/ansible/xroad_cs_upgrade_from_7_dev_env.yml` instead, which applies the same tasks, or let `../start-env.sh --profile=cluster --cs-upgraded` run it and build the rest of the dev env. Use `-e cs_ds_tls_throwaway=false` for the upgrade (`upgrade --mode=upgrade-all --restore -e cs_ds_tls_throwaway=false`) and for the play, so that `setup.hurl` binds the Issuer Service host and issues its certificate from the test CA. Without that flag the upgrade binds the host with a throwaway CA certificate and `setup.hurl` stops with `issuer_service_already_bound`.

## Run the e2e program

The e2e program runs against the dev env cluster profile (`./start-env.sh --profile=cluster`). Run it from the `core/src` directory:

```
TEST_FRAMEWORK_LXD_CS_HOST=xrd-cs1.lxd \
TEST_FRAMEWORK_TOPOLOGY_CS_DB_HOSTS=xrd-db1,xrd-db2 \
TEST_FRAMEWORK_TOPOLOGY_CS_CLUSTER=true \
./gradlew :security-server:e2e-test:e2eTest -Pe2e.env-mode=lxd
```

| Setting | Meaning |
|---|---|
| `TEST_FRAMEWORK_LXD_CS_HOST` | admin API host of the Central Server for the program; node 1, because the cluster has no `xrd-cs` |
| `TEST_FRAMEWORK_TOPOLOGY_CS_DB_HOSTS` | LXD container names of the database hosts, comma separated; unset means the Central Server host itself |
| `TEST_FRAMEWORK_TOPOLOGY_CS_CLUSTER` | `true` declares the `CS_CLUSTER` capability, which the cluster checks (`CsClusterTest`) need; default `false` |

The program reads the addresses of the Central Server nodes from the high-availability cluster status API of `TEST_FRAMEWORK_LXD_CS_HOST`. The cluster checks (`CsClusterTest`) run only with `TEST_FRAMEWORK_TOPOLOGY_CS_CLUSTER=true`; without it they are skipped as missing the `CS_CLUSTER` capability. With it, a status API that lists fewer than two nodes fails the checks.

With database hosts set, the program asks each of them `select pg_is_in_recovery()` through `lxc exec` before every Central Server database call and sends the call to the host that answers `f`. It fails with an error that names every host when none does. A switchover or failover between two calls is therefore followed.

On macOS the test JVM does not use the `/etc/resolver` entry of the `.lxd` names. Add `-Pe2e.lxd-hosts-file=<file>` to the command, with a hosts file that lists every `xrd-*.lxd` name the program uses, including `xrd-cs1.lxd` and `xrd-cs2.lxd`.

## Check and fault steps

```
scripts/env-lxd/cluster/check-cluster.sh
scripts/env-lxd/cluster/check-signer-restart.sh [--dry-run]
scripts/env-lxd/cluster/fault-step.sh [--dry-run] [--start-again] <action> <host> [<service>]
```

`check-cluster.sh` verifies the running cluster against the inventory and exits non-zero on any failure. It checks the Patroni, etcd and database state, the Central Server nodes and the shared OpenBao cluster: every node runs OpenBao, HA is on, exactly one node is active and the others are standby, every node sees as many OpenBao members as the inventory lists Central Server nodes (a node that did not join the OpenBao cluster fails), and the tokens, certificates and secrets of each node are as expected. A node whose software token is not initialised, that holds no `signer/token-pins/<node>/`, or whose token is not logged in fails the check, and every node must report the instance identifier of the inventory (`xroad_cs_instance_identifier`, default `DEV`); an empty or different value fails. A failed read of the identifier exits 2. Each run leaves a row in the table `cluster_probe` of the `postgres` database and the member class `CLUSTERPROBE` in the Central Server.

`check-signer-restart.sh` first waits until the software tokens of all nodes are logged in; it fails when they are not (see [Initialisation](#initialisation)). It then restarts `xroad-signer` on each Central Server node in turn, through `fault-step.sh service-stop` and `service-start`, and after each restart waits until the software tokens of all nodes are logged in. When a stop or a start fails, it restarts no further node and exits 1. It proves the node-scoped PIN path and the signer autologin. It runs on the lxd backend and with `CLUSTER_BACKEND_FILE`. `--dry-run` changes nothing and reads no token. It prints the planned wait, then for each node the stop step as a command and a start step that reports the unit as already active (the unit still runs), followed by the planned wait. It still needs the hosts running.

`fault-step.sh` is the only supported way to change a running cluster. `<host>` is a cluster host name. Each action waits for its state (at most `FAULT_STEP_TIMEOUT` seconds) and fails with a message otherwise. Repeating a node or service action that already reached its state changes nothing and exits 0. `db-switchover`, `db-promote` and `openbao-failover` exit 1 and change nothing when the host already leads. `--dry-run` prints the commands and changes nothing.

| Action | Effect |
|---|---|
| `node-stop <host>` | stop the host |
| `node-start <host>` | start the host and wait for its services |
| `node-freeze <host>` | pause the host; requests to it time out |
| `node-thaw <host>` | resume a frozen host |
| `service-stop <host> <service>` | stop one systemd unit, for example `openbao` |
| `service-start <host> <service>` | start one systemd unit |
| `db-switchover <replica-host>` | planned handover of the database leadership to the replica |
| `db-promote <replica-host>` | forced failover to the replica |
| `openbao-failover <node>` | stop the `openbao` unit of the node that holds the active OpenBao and wait until the OpenBao of the standby `<node>` is active; `--start-again` starts the stopped one again and waits until it is a standby; when the standby does not become active in time, the stopped one stays stopped: start it with `service-start <host> openbao` |

Exit codes: 0 state reached, 1 failed or timed out, 2 unknown action, host or service, or wrong arguments (nothing changed).

What to wait for after a fault (Patroni `ttl` 30 s, `loop_wait` 10 s): the write address works again within 15 s after `db-switchover`, `db-promote` or `node-stop` of the leader, and within 50 s after `node-freeze` of the leader. `openbao-failover` waits at most `FAULT_STEP_TIMEOUT` seconds (default 180) for the OpenBao of `<node>` to become active. With `--start-again` it waits at most the same time for the stopped OpenBao to become a standby.

`xrd-cs-lb` marks a stopped Central Server node down within about 2 to 4 s (`haproxy_cs_check_inter` 1 s, `haproxy_cs_check_fall` 2 consecutive failed checks; a check to a stopped host times out after 1 s), and redispatches a connection already sent to that node to the other one on the first retry (`option redispatch 1`), not only on the last of the default 3. Backend names are resolved at run time from the container's own DNS, not once at startup, so a node that starts unresolved becomes reachable once its name resolves, with no haproxy reload.

The first Central Server admin API change after a failover may need a retry. `check-cluster.sh` waits for Patroni and for that change (see the wait variables below).

## Configuration

| Setting | Default | Meaning |
|---|---|---|
| `CLUSTER_INVENTORY` | `inventory.yml` next to the scripts | cluster inventory; read by every script here and by the profile of `start-env.sh`; a relative path is taken from where you start the script |
| `--custom-inventory` | none | `start-env.sh` option: dev env host inventory for the profile |
| `package_source` | `local` | `-e package_source=remote -e xroad_package_repo="deb ..."` takes packages from a remote repository, skips the local package check and does not create the package repository container |
| `cs_ds_tls_throwaway` | `true` | `-e cs_ds_tls_throwaway=false` leaves the Issuer Service TLS certificate to the caller |
| `--skip-init-nodes` | off | `start-cluster.sh` option: do not run `init-nodes.sh` after the playbook (`start-env.sh --profile=cluster` passes it and runs `init-env.sh`, which runs `init-nodes.sh` before `setup.hurl`) |
| `hurl_skip_cs_node_init` | `false` | inventory variable of the hurl host (`ansible_hosts_cluster.txt` sets `true`): `setup.hurl` skips the Central Server initialisation and signing key requests, because `init-nodes.sh` and `create-signing-keys.sh` have done them |
| `xroad_cs_instance_identifier`, `cs_cluster_token_pin` | `DEV`, a development PIN | inventory values that `init-nodes.sh` reads; `check-cluster.sh` reads the identifier |
| `RESTART_PROOF_WAIT` | 120 | seconds `check-signer-restart.sh` waits for the tokens before the first restart and after each restart |
| `FAULT_STEP_TIMEOUT` | 180 | seconds each fault step waits |
| `CHECK_PATRONI_WAIT`, `CHECK_CS_WRITE_WAIT` | 120 | seconds `check-cluster.sh` waits for Patroni to converge, and for the admin API (HA node name, then the change) |
| `XROAD_ADMIN_USER`, `XROAD_ADMIN_PASSWORD` | `xrd`, `xroad_cs_admin_password` of the inventory, else the development default | admin login of `init-nodes.sh`, `check-cluster.sh` and `check-signer-restart.sh` |
| `FAULT_STEP_BACKEND`, `CLUSTER_BACKEND_FILE` | `lxd`, none | another backend: a shell file that defines `<name>_*` functions; run with `FAULT_STEP_BACKEND=<name> CLUSTER_BACKEND_FILE=<path>`; the functions are listed in the headers of `cluster-transport.sh` and `fault-step.sh` |

Extra arguments of `start-cluster.sh` go to `ansible-playbook`; the other variables of the inventory (`inventory.yml`) can be set the same way with `-e`. The exception is `xroad_cs_admin_password`, `xroad_cs_instance_identifier` and `cs_cluster_token_pin`: `init-nodes.sh` reads them from the inventory only, so while the initialisation will run, `start-cluster.sh` stops before it touches the env when an argument names one of them (`-e name=value`, `--extra-vars=...` and JSON forms). It does not read an `-e @file` argument; keep these three out of such a file. With `--skip-init-nodes` the arguments go to Ansible unchanged. The preview and listing options `-C`, `--check`, `--syntax-check`, `--list-tasks`, `--list-hosts`, `--list-tags` and `--version` skip the initialisation too, because a preview must not change the cluster.
