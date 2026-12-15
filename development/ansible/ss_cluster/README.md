# Security Server cluster setup

This Ansible playbook configures a Security Server cluster for development and testing: one primary node and one or more secondary nodes. A load balancer in front of the nodes is out of scope.

The cluster follows the X-Road 8 layout:

* All nodes share one remote PostgreSQL server (`serverconf`, `ds-control-plane` and `ds-identity-hub` databases) and one remote OpenBao secret store. No database is replicated and no file is copied between nodes.
* Each node keeps its message log in its own database, `messagelog_<node>`, with its own roles, on the shared PostgreSQL server.
* The primary node runs the jobs that must run only once: participant provisioning, TLS key creation, ACME renewal, backups and cleaners. The node type is set in `/etc/xroad/conf.d/node.ini`.
* The settings rows in the `configuration_properties` table are cluster-wide.

The playbook does not install packages. It does not set up the shared database, the secret store or the load balancer. To install the nodes, follow [chapter 3 of the External Load Balancer Installation Guide (IG-XLB)](../../../doc/Manuals/LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md#3-x-road-installation-and-configuration). Run the playbook after the installation.

## Prerequisites

* A remote PostgreSQL server and a remote OpenBao that every node can reach.
* The Security Server packages are installed on every node as described in IG-XLB, chapter 3. This means that:
    * all nodes use the shared database, and the first node created the database users;
    * the message log host answer is empty, and each node has its own message log database URL and user in `/etc/xroad/db.properties` before `xroad-proxy` is installed;
    * the second node and the later nodes are installed in join mode, with the credential file exported from the first node;
    * every node uses the shared OpenBao.
* The control host that runs the playbook has SSH access with sudo privileges on all nodes. The control host can be one of the nodes, but a separate control host is recommended. Ansible 2.14 or later is required.
* The inventory has exactly one host in the `primary` group and at least one host in the `secondary` group. See `hosts/cluster-example.txt`.

## Running the playbook

Back up the servers before you start the playbook.

```
ansible-playbook -i hosts/cluster-example.txt xroad_ss_cluster.yml
```

To test the playbook in LXD containers, name the containers in the inventory. LXD cannot use the dotted names of `hosts/cluster-example.txt`.

```
ansible-playbook -c lxd --become-method=su -i <inventory with the container names> xroad_ss_cluster.yml
```

The playbook does the following:

* It writes `type = primary` or `type = secondary` to `node.ini` on each node.
* It writes the health check and keep-alive rows to the shared database with `db_property.sh`. Only the primary writes them, because every node reads the same rows. A row that already has the wanted value is not written again.
* It restarts the X-Road units on a node when the node type or the shared rows changed. It starts the units that are not running.
* It waits until the primary reports ready on the health check port (`/q/health/ready`), and only then configures the secondaries. The global configuration check needs a configuration anchor on the primary. To skip the wait, set `xroad_wait_for_primary_ready: false` in `group_vars/all`.

A second run changes nothing.

The restart happens only in the run that changed something. After a failed or stopped run, restart the X-Road units of that node by hand, because a second run changes nothing. Do not stop a run while the restart handler runs. When a node was set up by following IG-XLB, the first run restarts its units once. This takes about 1 to 1.5 minutes for each node.

## Settings

The file `group_vars/all` holds the settings:

* `xroad_proxy_health_check_port`: the health check port. The default is 5588.
* `xroad_wait_for_primary_ready`: wait for the primary before the secondaries are configured. The default is `true`.
* `xroad_cluster_settings`: the rows that the primary writes to the shared database.
* `xroad_cluster_services`: the units that are started and restarted. Units that are not installed are skipped.
