# LXD Central Server cluster

A two-node Central Server cluster on LXD, built from the packages of this checkout. Both nodes use one PostgreSQL database and share one OpenBao cluster: node 1 creates it and node 2 joins it with the product scripts (`secret-store-cluster-config.sh`, `secret-store-cluster-bundle.sh`). Patroni runs PostgreSQL on two hosts (one leader, one streaming replica) and fails over automatically. A haproxy host gives the cluster one name and one database write address.

| Host | Role |
|---|---|
| `xrd-cs1`, `xrd-cs2` | Central Server nodes |
| `xrd-db1`, `xrd-db2` | PostgreSQL with Patroni, and etcd |
| `xrd-cs-lb` | haproxy and the third etcd member |
| `xrd-repo` | package repository, shared with the dev env |

Limits:

- `start-cluster.sh` initialises both nodes (`xroad_cs_initialize: true`): instance identifier `DEV`, the development token PIN, token login through the admin API and signer autologin. The cluster has no signing keys, CA, timestamping service or members; only `setup.hurl` creates them in the dev env profile.
- In the dev env profile the hurl setup initialises node 1 and node 2 stays uninitialised, so run `check-cluster.sh` there with `CHECK_CS_INITIALIZED=false`.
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

This removes the cluster hosts and keeps `xrd-repo`. `scripts/env-lxd/scripts/delete-env.sh` removes every `xrd-*` container.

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

A node serves the Issuer Service ports only with an Issuer Service TLS certificate. With `cs_ds_tls_throwaway=true` (default) the playbook issues it from a throwaway CA. The dev env profile sets it to `false`, because `setup.hurl` issues the certificate from the test CA.

## Initialisation

With `xroad_cs_initialize` true, the `xroad-cs` role initialises each node through its admin API after the install: it sends the initialisation request only when the status is `NOT_INITIALIZED`, logs in software token `0` when it is logged out, sets the shared `xroad.signer.autologin.enabled` row to `true` when it differs, restarts the signer only when one of these changed something, and waits until the token is logged in. The token login stores the PIN under `signer/token-pins/<node>/` in OpenBao, which the autologin of a restarted signer reads. No PIN is written to a configuration file, and the tasks that carry the PIN hide their output. The flag is `false` by default in the role; the inventories here set it `true` and the dev env profile passes `false`.

| Variable | Default | Meaning |
|---|---|---|
| `xroad_cs_initialize` | `false` (`true` in the inventories here) | initialise the node |
| `xroad_cs_instance_identifier` | `DEV` | instance identifier of the Central Server |
| `xroad_cs_token_pin` | development default | software token PIN; set your own with `-e` or in the inventory for a shared environment |
| `xroad_cs_central_server_address` | the node's own host name | Central Server address stored at initialisation; each node stores its own, never the cluster name |
| `xroad_cs_initialize_timeout` | 600 | seconds the initialisation request may run |

`-e xroad_cs_initialize=false` skips the initialisation. `check-cluster.sh` then needs `CHECK_CS_INITIALIZED=false`, or it fails the nodes that are not initialised. In a dev env profile cluster, a manual rerun of `start-cluster.sh` must pass the same `-e xroad_cs_initialize=false`: the inventory sets it `true`, and without the override the run would initialise the nodes that `setup.hurl` is to initialise.

`check-signer-restart.sh` needs a cluster that the role initialised with signer autologin on (the inventory default). It waits for all software tokens to be logged in before the first restart and fails with a message about this precondition when they are not.

## Check and fault steps

```
scripts/env-lxd/cluster/check-cluster.sh
scripts/env-lxd/cluster/check-signer-restart.sh [--dry-run]
scripts/env-lxd/cluster/fault-step.sh [--dry-run] [--start-again] <action> <host> [<service>]
```

`check-cluster.sh` verifies the running cluster against the inventory and exits non-zero on any failure. It checks the Patroni, etcd and database state, the Central Server nodes and the shared OpenBao cluster: every node runs OpenBao, HA is on, exactly one node is active and the others are standby, and the tokens, certificates and secrets of each node are as expected. When the inventory sets `xroad_cs_initialize` (or `CHECK_CS_INITIALIZED=true`), a node whose software token is not initialised, that holds no `signer/token-pins/<node>/`, or whose token is not logged in fails the check, and every node must report the instance identifier of the inventory (`xroad_cs_instance_identifier`, default `DEV`); an empty or different value fails. The effective initialisation flag must be exactly `true` or `false`: any other value, or a failed inventory read, exits 2. Each run leaves a row in the table `cluster_probe` of the `postgres` database and the member class `CLUSTERPROBE` in the Central Server.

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

The first Central Server admin API change after a failover may need a retry. `check-cluster.sh` waits for Patroni and for that change (see the wait variables below).

## Configuration

| Setting | Default | Meaning |
|---|---|---|
| `CLUSTER_INVENTORY` | `inventory.yml` next to the scripts | cluster inventory; read by every script here and by the profile of `start-env.sh`; a relative path is taken from where you start the script |
| `--custom-inventory` | none | `start-env.sh` option: dev env host inventory for the profile |
| `package_source` | `local` | `-e package_source=remote -e xroad_package_repo="deb ..."` takes packages from a remote repository, skips the local package check and does not create the package repository container |
| `cs_ds_tls_throwaway` | `true` | `-e cs_ds_tls_throwaway=false` leaves the Issuer Service TLS certificate to the caller |
| `xroad_cs_initialize` | `true` | `-e xroad_cs_initialize=false` skips the initialisation of the nodes (the dev env profile does); `check-cluster.sh` then needs `CHECK_CS_INITIALIZED=false` |
| `CHECK_CS_INITIALIZED` | `xroad_cs_initialize` of the inventory | exactly `true` or `false` (other values exit 2): whether `check-cluster.sh` expects initialised nodes |
| `RESTART_PROOF_WAIT` | 120 | seconds `check-signer-restart.sh` waits for the tokens before the first restart and after each restart |
| `FAULT_STEP_TIMEOUT` | 180 | seconds each fault step waits |
| `CHECK_PATRONI_WAIT`, `CHECK_CS_WRITE_WAIT` | 120 | seconds `check-cluster.sh` waits for Patroni to converge, and for the admin API (HA node name, then the change) |
| `XROAD_ADMIN_USER`, `XROAD_ADMIN_PASSWORD` | `xrd`, `xroad_cs_admin_password` of the inventory, else the development default | admin login of `check-cluster.sh` and `check-signer-restart.sh` |
| `FAULT_STEP_BACKEND`, `CLUSTER_BACKEND_FILE` | `lxd`, none | another backend: a shell file that defines `<name>_*` functions; run with `FAULT_STEP_BACKEND=<name> CLUSTER_BACKEND_FILE=<path>`; the functions are listed in the headers of `cluster-transport.sh` and `fault-step.sh` |

Extra arguments of `start-cluster.sh` go to `ansible-playbook`; the other variables of the inventory (`inventory.yml`) can be set the same way with `-e`.
