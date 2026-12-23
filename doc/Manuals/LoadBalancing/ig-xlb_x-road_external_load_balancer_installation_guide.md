# X-Road: External Load Balancer Installation Guide

Version: 1.37
Doc. ID: IG-XLB


| Date       | Version | Description                                                                                                              | Author                      |
|------------|---------|--------------------------------------------------------------------------------------------------------------------------|-----------------------------|
| 22.3.2017  | 1.0     | Initial version                                                                                                          | Jarkko Hyöty, Olli Lindgren |
| 27.4.2017  | 1.1     | Added slave node user group instructions                                                                                 | Tatu Repo                   |
| 15.6.2017  | 1.2     | Added health check interface maintenance mode                                                                            | Tatu Repo                   |
| 21.6.2017  | 1.3     | Added chapter 7 on [upgrading the Security Server cluster](#7-upgrading-a-clustered-x-road-security-server-installation) | Olli Lindgren               |
| 02.03.2018 | 1.4     | Added uniform terms and conditions reference                                                                             | Tatu Repo                   |
| 15.11.2018 | 1.5     | Updates for Ubuntu 18.04 support                                                                                         | Jarkko Hyöty                |
| 20.12.2018 | 1.6     | Update upgrade instructions                                                                                              | Jarkko Hyöty                |
| 11.09.2019 | 1.7     | Remove Ubuntu 14.04 support                                                                                              | Jarkko Hyöty                |
| 08.10.2020 | 1.8     | Added notes about API keys and caching                                                                                   | Janne Mattila               |
| 19.10.2020 | 1.9     | Remove xroad-jetty and nginx mentions and add xroad-proxy-ui-api                                                         | Caro Hautamäki              |
| 19.10.2020 | 1.10    | Added information about management REST API permissions                                                                  | Petteri Kivimäki            |
| 23.12.2020 | 1.11    | Updates for Ubuntu 20.04 support                                                                                         | Jarkko Hyöty                |
| 02.07.2021 | 1.12    | Updates for state sync                                                                                                   | Jarkko Hyöty                |
| 25.08.2021 | 1.13    | Update X-Road references from version 6 to 7                                                                             | Caro Hautamäki              |
| 17.09.2021 | 1.14    | Add note about the proxy health check now also checking global conf validity                                             | Caro Hautamäki              |
| 17.06.2022 | 1.15    | Replace the word "replica" with "secondary"                                                                              | Petteri Kivimäki            |
| 26.09.2022 | 1.16    | Remove Ubuntu 18.04 support                                                                                              | Andres Rosenthal            |
| 01.03.2023 | 1.17    | Updates for user groups in secondary nodes                                                                               | Petteri Kivimäki            |
| 20.12.2023 | 1.18    | Added RHEL 9                                                                                                             | Justas Samuolis             |
| 12.01.2024 | 1.19    | RHEL PostgreSQL 12 support                                                                                               | Eneli Reimets               |
| 16.02.2024 | 1.20    | RHEL PostgreSQL 13 support                                                                                               | Eneli Reimets               |
| 19.04.2024 | 1.21    | Simplified creation of PostgreSQL serverconf service for RHEL 8, 9 and added warning about SELinux policy                | Eneli Reimets               |
| 26.04.2024 | 1.22    | Added Ubuntu 24.04 support                                                                                               | Madis Loitmaa               |
| 16.08.2024 | 1.23    | Added assumption that the load balancer supports TLS passthrough                                                         | Petteri Kivimäki            |
| 06.09.2024 | 1.24    | Updated RHEL default configuration files location                                                                        | Eneli Reimets               |
| 17.12.2024 | 1.25    | When adding user xroad-slave, the home directory must be explicitly added for Ubuntu                                     | Eneli Reimets               |
| 17.03.2025 | 1.26    | Syntax and styling                                                                                                       | Pauline Dimmek              |
| 02.04.2025 | 1.27    | Added Proxy memory health check paragraph                                                                                | Mikk-Erik Bachmann          |
| 06.05.2025 | 1.28    | Added more details about the soft token status check result caching                                                      | Petteri Kivimäki            |
| 01.08.2025 | 1.29    | Fix a broken link                                                                                                        | Petteri Kivimäki            |
| 25.02.2026 | 1.30    | Update PostgreSQL to version 15 on RHEL                                                                                  | Ričardas Bučiūnas           |
| 02.03.2026 | 1.31    | Fix broken link                                                                                                          | Petteri Kivimäki            |
| 22.04.2026 | 1.32    | Remove RHEL 8 and add RHEL 10 support                                                                                    | Eneli Reimets               |
| 22.05.2026 | 1.33    | Added ACME HTTP challenge port clarification for secondaries                                                             | Mikk-Erik Bachmann          |
| 07.12.2026 | 1.34    | Listed the secondary node user groups and API key roles for token activation and the connection test                     | Eneli Reimets               |
| 16.12.2026 | 1.35    | Updated the installation and upgrade procedures for X-Road 8 native clusters                                             | Stefan Cvetkovski           |
| 18.12.2026 | 1.36    | The configuration client on a secondary node only reads `serverconf`                                                     | Justas Samuolis             |
| 23.12.2026 | 1.37    | Described how a secondary node handles new HSM keys and tokens                                                           | Justas Samuolis             |

## Table of Contents

<!-- toc -->
<!-- vim-markdown-toc GFM -->

- [X-Road: External Load Balancer Installation Guide](#x-road-external-load-balancer-installation-guide)
  - [Table of Contents](#table-of-contents)
  - [License](#license)
  - [1. Introduction](#1-introduction)
    - [1.1 Target Audience](#11-target-audience)
    - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
    - [1.3 References](#13-references)
  - [2. Overview](#2-overview)
    - [2.1 Goals and assumptions](#21-goals-and-assumptions)
      - [2.1.1 Basic assumptions about the load balanced environment](#211-basic-assumptions-about-the-load-balanced-environment)
      - [2.1.2 Consequences of the selected implementation model](#212-consequences-of-the-selected-implementation-model)
    - [2.2 Communication with external servers and services: The cluster from the point of view of a client or service](#22-communication-with-external-servers-and-services-the-cluster-from-the-point-of-view-of-a-client-or-service)
    - [2.3 Shared and per-node state](#23-shared-and-per-node-state)
      - [2.3.1 The primary node](#231-the-primary-node)
      - [2.3.2 The message log](#232-the-message-log)
  - [3. X-Road Installation and configuration](#3-x-road-installation-and-configuration)
    - [3.1 Prerequisites](#31-prerequisites)
    - [3.2 The primary](#32-the-primary)
    - [3.3 A secondary](#33-a-secondary)
    - [3.4 Cluster-wide settings](#34-cluster-wide-settings)
  - [4. Shared OpenBao: interim steps](#4-shared-openbao-interim-steps)
    - [4.1 Prepare the remote OpenBao](#41-prepare-the-remote-openbao)
    - [4.2 Connect a node to the remote OpenBao](#42-connect-a-node-to-the-remote-openbao)
    - [4.3 Copy the secrets of the primary](#43-copy-the-secrets-of-the-primary)
    - [4.4 Accepted costs](#44-accepted-costs)
  - [5. Load balancer](#5-load-balancer)
    - [5.1 Ports](#51-ports)
    - [5.2 Health checks](#52-health-checks)
    - [5.3 Maintenance mode and the memory threshold](#53-maintenance-mode-and-the-memory-threshold)
    - [5.4 Token PIN and failover](#54-token-pin-and-failover)
  - [6. Verifying the setup](#6-verifying-the-setup)
    - [6.1 Verifying the health checks](#61-verifying-the-health-checks)
    - [6.2 Verifying the shared configuration](#62-verifying-the-shared-configuration)
    - [6.3 Verifying the database connections and the message logs](#63-verifying-the-database-connections-and-the-message-logs)
    - [6.4 Known limitations](#64-known-limitations)
  - [7. Upgrading a clustered X-Road Security Server installation](#7-upgrading-a-clustered-x-road-security-server-installation)
    - [7.1 Upgrading from X-Road 7.8 to X-Road 8](#71-upgrading-from-x-road-78-to-x-road-8)
      - [7.1.1 Before you start](#711-before-you-start)
      - [7.1.2 Phase 1: upgrade every node on the old layout](#712-phase-1-upgrade-every-node-on-the-old-layout)
      - [7.1.3 Phase 2: convert the nodes to the shared database and OpenBao](#713-phase-2-convert-the-nodes-to-the-shared-database-and-openbao)
      - [7.1.4 Retire the X-Road 7 replication and file synchronization](#714-retire-the-x-road-7-replication-and-file-synchronization)
    - [7.2 Upgrading from one X-Road 8 release to a later one](#72-upgrading-from-one-x-road-8-release-to-a-later-one)
      - [7.2.1 Default procedure with a short outage](#721-default-procedure-with-a-short-outage)

<!-- vim-markdown-toc -->
<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this
license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1. Introduction

**Not supported for production use.** A native cluster in this release can be used for testing only. See
[6.4 Known limitations](#64-known-limitations).

**Experimental.** A procedure that starts with this bold word was not run on the shipped packages. Run it in a test
cluster before you rely on it.

### 1.1 Target Audience

The intended audience of this installation guide are the X-Road Security Server administrators responsible for installing
and configuring X-Road Security Servers to use external load balancing. The document is intended for readers with a good
knowledge of Linux server management, computer networks, database administration, clustered environments and the X-Road
functioning principles.

This guide covers native packages only (Ubuntu and RHEL); for Kubernetes see \[[UG-K-SS-SIDECAR](#13-references)\].

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

|             Document Id              | Document                                                                                                                                   |
| :----------------------------------: | :----------------------------------------------------------------------------------------------------------------------------------------- |
|              \[IG-SS\]               | [X-Road: Security Server Installation Guide](../ig-ss_x-road_v8_security_server_installation_guide.md)                                     |
|            \[IG-SS-RHEL\]            | [X-Road: Security Server Installation Guide for RHEL](../ig-ss_x-road_v8_security_server_installation_guide_for_rhel.md)                   |
|              \[UG-SS\]               | [X-Road 7 Security Server User Guide](../ug-ss_x-road_6_security_server_user_guide.md)                                                     |
|         \[UG-K-SS-SIDECAR\]          | [Kubernetes Security Server Sidecar User Guide](../../Sidecar/kubernetes_security_server_sidecar_user_guide.md)                            |
| <a name="Ref_TERMS"></a>\[TA-TERMS\] | [X-Road Terms and Abbreviations](../../terms_x-road_docs.md)                                                                               |

## 2. Overview

This document describes how to run several X-Road 8 Security Servers as one cluster behind an external load balancer.
All nodes use one shared remote PostgreSQL server and one shared remote OpenBao, so every node has the same
configuration, keys and certificates. One node, the primary, runs the jobs that change the shared state. The other
nodes, the secondaries, handle messages.

Chapter [3. X-Road Installation and configuration](#3-x-road-installation-and-configuration) describes the installation
of a new cluster. Chapter [4. Shared OpenBao: interim steps](#4-shared-openbao-interim-steps) describes how to connect
the nodes to the shared OpenBao. Chapter [5. Load balancer](#5-load-balancer) describes the ports, the health checks and
the token PIN. Chapter [6. Verifying the setup](#6-verifying-the-setup) describes how to check the cluster.

Chapter [7. Upgrading a clustered X-Road Security Server installation](#7-upgrading-a-clustered-x-road-security-server-installation)
describes how to upgrade a cluster from X-Road 7.8 to X-Road 8, and from one X-Road 8 release to a later one.

### 2.1 Goals and assumptions

The primary goal of the load balancing support is, as the name suggests, load balancing, not fault tolerance.
A clustered environment increases fault tolerance but some X-Road messages can still be lost if a Security Server node fails.

The implementation does not include a load balancer component. It should be possible to use any external load balancer
component that supports HTTP-based health checks for the nodes, load balancing at the TCP level and TLS passthrough (e.g., haproxy, nginx,
AWS NLB or Classic Load Balancer, or a hardware appliance). The health check endpoints that monitor a node's
status are described in section [5.2 Health checks](#52-health-checks).
The load balancer must be configured to use TLS passthrough so that TLS termination is performed by the Security Server and
not by the load balancer.

The load balancing support is implemented with a few assumptions about the environment that users should be aware of.
Carefully consider these assumptions before deciding if the supported features are suitable for your needs.

#### 2.1.1 Basic assumptions about the load balanced environment
* A native cluster in this release can be used for testing only. It is not supported for production use. See
  [6.4 Known limitations](#64-known-limitations).
* Adding or removing nodes to or from the cluster is infrequent. New nodes need to be added manually and this takes some
  time.
* The cluster uses a primary-secondary model. The primary is set statically in the configuration of each node. There is no
  automatic election of a new primary.
* The shared PostgreSQL server and the shared OpenBao are highly available services that the adopter operates. X-Road does
  not install them.

#### 2.1.2 Consequences of the selected implementation model
* Changes to the shared configuration, authorization and signing keys are made on the primary. All nodes read the same
  database, so a change is visible on every node at once. The secondaries treat the configuration as read-only.
* The cluster nodes can continue operation if the primary fails but the configuration cannot be changed, and the
  primary-only jobs listed in [2.3.1 The primary node](#231-the-primary-node) do not run, until:
  - the primary comes back online, or
  - some other node is manually promoted to be the primary, see [5.4 Token PIN and failover](#54-token-pin-and-failover).
* If the shared PostgreSQL server or the shared OpenBao is not available, no node can process messages.
* If a node fails, the messages being processed by that node are lost.
  - It is the responsibility of the load balancer component to detect the failure and route further messages to other nodes.
    Because there potentially is some delay before the failure is noticed, some messages might be lost due to the delay.
  - Recovering lost messages is not supported.
* The token PIN is shared by the cluster. A login or logout on one node applies to every node, see
  [5.4 Token PIN and failover](#54-token-pin-and-failover).
* Each node keeps its own message log. A message log query that goes through the load balancer reaches one node and shows
  only the records of that node.

### 2.2 Communication with external servers and services: The cluster from the point of view of a client or service

When external Security Servers communicate with the cluster, they see only the public IP address of the cluster which is
registered to the global configuration as the Security Server address. From the caller point of view, this case is analogous
to making a request to a single Security Server.

![inbound traffic](img/load_balancing_traffic.png)

When a Security Server makes a request to an external server (Security Server, OCSP, TSA or a Central Server), the
external server sees only the public IP address. Note that depending on the configuration, the public IP address
might be different from the one used in the previous scenario. It should also be noted that the Security Servers will
independently make requests to OCSP and TSA services as well as to the Central Server to fetch the global configuration
as needed.

![outbound traffic](img/load_balancing_traffic-2.png)

### 2.3 Shared and per-node state

| Data                                                         | Where it is kept                                                                              |
| ------------------------------------------------------------ | --------------------------------------------------------------------------------------------- |
| `serverconf`, `ds-control-plane` and `ds-identity-hub` databases | Shared: one remote PostgreSQL server for all nodes                                        |
| Secrets, keys and certificates                               | Shared: one remote OpenBao for all nodes                                                      |
| Message log                                                  | Per node: a database `messagelog_<node>` with its own roles, on the shared PostgreSQL server  |
| Operational monitoring data                                  | One external operational monitoring daemon host, if you use operational monitoring           |
| Node type (primary or secondary)                             | Per node: `/etc/xroad/conf.d/node.ini`                                                        |
| Settings (system parameter rows in the database)             | Shared: one value for the whole cluster                                                       |

An upgraded X-Road 7 node keeps its local message log. A new node writes its message log to its own database on the
shared server.

#### 2.3.1 The primary node

The node type of a node is set in `/etc/xroad/conf.d/node.ini` with the key `type`. A node without this file or key
works as a standalone node. In a cluster, exactly one node has the type `primary`. All other nodes have the type
`secondary`. The node type check also accepts `master` for `primary` and `slave` for `secondary`, but use `primary` and
`secondary`. Never set the `name` key in the `[node]` section.

The following jobs run on the primary only:

* automatic backup and removal of old automatic backups;
* ACME certificate renewal;
* the cleaners for the Dataspace Protocol records and for the issuer data;
* dataspace participant provisioning;
* creation of the TLS keys (a secondary only reads them);
* updates of the `serverconf` data by the global configuration checker;
* saving of the configuration anchor and of the global configuration download locations by the configuration client
  (a secondary only reads them);
* writes to the signer database.

Message log archiving and cleaning are not limited to the primary. Each node does them for its own message log.

#### 2.3.2 The message log

Each node writes its message log to its own database `messagelog_<node>` (for example `messagelog_node1`) on the shared
PostgreSQL server. Each message log database has its own roles. Message logs are not shared, so the records of a message
are only on the node that handled it.

If the shared server is not available, the nodes cannot write their message logs.

## 3. X-Road Installation and configuration

This chapter describes how to install a new cluster. Install the primary first, then each secondary.

In the commands for X-Road 8 nodes, `<services>` is the list of the X-Road services of a node:
`xroad-proxy xroad-proxy-ui-api xroad-signer xroad-confclient xroad-monitor xroad-auxiliary-service xroad-ds-control-plane xroad-ds-identity-hub`,
and `xroad-opmonitor` if it is installed. Stop and start this list. Do not use `xroad-*` with a pattern on an X-Road 8
node:

* `systemctl start` with a pattern acts only on the units that are loaded, and a stopped unit is often not loaded.
* `systemctl start` fails on a masked unit that the pattern matches. The unit `xroad-secret-store-local` is masked after the
  node is connected to the remote OpenBao, see [4.2](#42-connect-a-node-to-the-remote-openbao).
* `systemctl stop` with a pattern also stops `xroad-base`, `xroad-secret-store-local` and the units of the file
  synchronization.

### 3.1 Prerequisites

* A remote PostgreSQL service with high availability, for example Patroni or a managed database. The nodes must reach the
  active database server through one address that follows the active server.
* On RHEL 9, enable the `postgresql:16` module stream on every node before the install:
  `sudo dnf module enable postgresql:16`. The node needs a PostgreSQL client of version 15 or newer, see section 2.6.1 of
  the RHEL guide \[[IG-SS-RHEL](#13-references)\]. The `pg_dump` of every node must have the same or a later major
  version than the shared server, see [6.4 Known limitations](#64-known-limitations). An RHEL 9 node that was upgraded
  from X-Road 7.8 keeps PostgreSQL 15.
* `max_connections` in PostgreSQL sized for the connection pools of all nodes. A cluster of two nodes used about 130 to
  165 connections when idle, and the PostgreSQL default is 100. With the default, the install of the second
  node stops with `remaining connection slots are reserved for roles with the SUPERUSER attribute`, and the admin user
  interface of a node can fail with `SQLState 53300`. A value of 200 left only about 35 free connections.
  **Recommendation:** use at least 250. Set it before you install the first node, for example with
  `alter system set max_connections = 250;`, and restart PostgreSQL.
* A remote OpenBao with raft storage. Its certificate must have a subject alternative name (SAN) that matches the host
  name the nodes use to connect to it. The certificate that the `openbao` package generates has no SAN, so the nodes
  cannot verify it.
* An operational monitoring daemon on one external host, if you use operational monitoring.
* A load balancer that supports TCP load balancing, TLS passthrough and HTTP health checks, see
  [5. Load balancer](#5-load-balancer).
* A DNS name for the load balancer. This name is the Security Server address that is registered in the global
  configuration.
* Network access from every node to the PostgreSQL server (tcp port 5432 by default) and to the OpenBao server (tcp
  port 8200 by default). SSH between the nodes is not needed.

### 3.2 The primary

**Get the installer.** On a host with internet access, run `get-xroad.sh` with `--config-file`, as in section 2.7 of the
RHEL guide \[[IG-SS-RHEL](#13-references)\]. On a host without internet access, copy `xroad-installer.tar.gz` from the
address of `get-xroad.sh` to the node, extract it with `sudo tar -xzf xroad-installer.tar.gz -C /opt/` and run
`sudo bash <installer>/xroad-installer.sh --config-file <file>`. In this guide `<installer>` is `/opt/xroad-installer`.

1. Prepare the shared PostgreSQL server as in section 2.6.2 of the Security Server installation guide
   \[[IG-SS](#13-references)\]. The RHEL guide \[[IG-SS-RHEL](#13-references)\] refers to the same section.

   The local OpenBao install of the primary creates the role and the database `openbao` (schema `openbao`) on the
   shared server. The node does not use them after it connects to the remote OpenBao, see
   [4.2](#42-connect-a-node-to-the-remote-openbao). Keep them: the backup of the node dumps this database as long as the
   directory `/etc/openbao` exists, so the backup fails if the database is gone.

   The host of the OpenBao database comes from the installer:
   * On Ubuntu, it is the database host answer of the install, `XROAD_DB_CONNECTION_HOST_PORT` in the installer file.
   * On RHEL, the package passes no host. The installer writes the serverconf database URL with the host and port of
     `XROAD_DB_CONNECTION_HOST_PORT` to `/etc/xroad/db.properties` before it installs the package, and the OpenBao
     database script takes the host from the URL. Without the URL, the script uses `127.0.0.1:5432`.
2. Before the X-Road packages are installed, create the `xroad` system user and `/etc/xroad/db.properties` with mode
   640 and owner `xroad`. The user is created with the same command as the package of the platform. On Ubuntu:
   ```bash
   sudo adduser --system --quiet --home /var/lib/xroad --shell /bin/bash --group --gecos "X-Road system user" xroad
   ```
   On RHEL:
   ```bash
   sudo useradd --system --home /var/lib/xroad --no-create-home --shell /bin/bash --user-group --comment "X-Road system user" xroad
   ```
   Then create the directory and the file:
   ```bash
   sudo install -d -m 755 /etc/xroad
   sudo install -m 640 -o xroad -g xroad /dev/null /etc/xroad/db.properties
   ```
   Add the message log connection of this node, with its own database and role name. `<shared>` is the address of the
   shared PostgreSQL server:
   ```properties
   xroad.db.messagelog.hibernate.connection.url=jdbc:postgresql://<shared>:5432/messagelog_node1
   xroad.db.messagelog.hibernate.connection.username = messagelog_node1
   ```
   Do not use the default role names: with them, the second node stops at the login check of the message log database.
   Some managed PostgreSQL services need the `@<server>` suffix in the user name. Add it to the stored user name by hand.
3. Set the node type:
   ```bash
   sudo mkdir -p /etc/xroad/conf.d
   printf '[node]\ntype=primary\n' | sudo tee /etc/xroad/conf.d/node.ini
   ```
   After the packages are installed, change the owner and group of the file to `xroad:xroad` if it is not already.
4. Install the Security Server with the remote database, see \[[IG-SS](#13-references)\]. Put these keys in the
   `--config-file` of the installer:

   | Key | Value |
   | --- | ----- |
   | `XROAD_DB_TYPE` | `remote` |
   | `XROAD_DB_CONNECTION_HOST_PORT` | `<shared>:5432` |
   | `XROAD_DB_USER` and `XROAD_DB_PASSWORD` | The superuser of the shared PostgreSQL server |
   | `XROAD_DB_LIBPQ_CONTENT` | The libpq connection settings, for example `PGSSLMODE=require`. The sample file documents the accepted values |

   When `XROAD_DB_TYPE` is set, the installer asks no database question, so the file must hold the host and port, the
   user and the password. The installer asks a question for each other setting that the file leaves out, and a question
   needs a terminal. The installer also shows a message box after the database check, and without a terminal the install
   stops. Run the installer in an interactive terminal, or install the packages by hand as described in
   \[[IG-SS](#13-references)\] or \[[IG-SS-RHEL](#13-references)\]. `xroad-installer.conf.sample` lists the settings.

   On RHEL, the installer asks "start the Security Server now?". Answer No. A Yes starts `xroad-proxy` with the local
   OpenBao before the node is connected to the remote OpenBao.
5. On Ubuntu the packages start the services at the end of the installation, with a local OpenBao. Stop the X-Road
   services. Keep `openbao` running, because step 7 reads the secrets of this node from it:
   ```bash
   sudo systemctl stop <services>
   sudo systemctl start openbao
   ```
   On RHEL the packages leave the X-Road services stopped, and `openbao` already runs.
6. Prepare the remote OpenBao, see [4.1](#41-prepare-the-remote-openbao).
7. Copy the secrets of this node to the remote OpenBao, see [4.3](#43-copy-the-secrets-of-the-primary). On RHEL, a node
   that has not run yet has no secrets to copy, and you skip this step.
8. Connect this node to the remote OpenBao, see [4.2](#42-connect-a-node-to-the-remote-openbao).
9. Set the cluster-wide settings, see [3.4 Cluster-wide settings](#34-cluster-wide-settings).
10. Start the X-Road services. On Ubuntu:
    ```bash
    sudo systemctl start <services>
    ```
    On RHEL:
    ```bash
    sudo systemctl start xroad-proxy xroad-ds-control-plane xroad-ds-identity-hub
    ```
11. Configure the primary as described in \[[IG-SS](#13-references)\]: install the configuration anchor, set up basic
    information, create authentication and signing keys and so on. Then wait until the node is ready. Check that
    `/q/health/ready` returns `HTTP 200`, see [5.2 Health checks](#52-health-checks). Before the configuration anchor is
    installed, the endpoint returns `HTTP 503` (`FAILURE_MALFORMED` in the global configuration check). After the
    anchor it returns `HTTP 200`, with `AWAITING_AUTH_KEY` until the keys exist. Start no secondary before the primary is
    ready, because the primary creates the agreement token signing key in the shared OpenBao on its first start.
12. **Experimental.** Read the database credentials that each secondary needs. On the primary, as root, read these lines
    and keys:
    * In `/etc/xroad/db.properties`: every line that starts with `xroad.db.serverconf.`, `xroad.db.ds-control-plane.` or
      `xroad.db.ds-identity-hub.`.
    * In the root properties file (`/etc/xroad/xroad.properties` if it exists, else `/etc/xroad.properties`): the keys
      `serverconf.database.admin_user` and `serverconf.database.admin_password`, and the same two keys for
      `ds-control-plane` (`ds-control-plane.database.admin_user` and `ds-control-plane.database.admin_password`) and for
      `ds-identity-hub`.

    Do not read the message log lines. Each node has its own message log database. The lines hold passwords in clear
    text. Move them to each secondary over a secure channel. Delete every transfer copy after the secondary is
    installed, see step 5 of [3.3 A secondary](#33-a-secondary).

### 3.3 A secondary

Repeat the steps for each secondary node. Use the node's own names in place of `node2`.

1. Set the node type before any X-Road package is installed:
   ```bash
   sudo mkdir -p /etc/xroad/conf.d
   printf '[node]\ntype=secondary\n' | sudo tee /etc/xroad/conf.d/node.ini
   ```
   After the packages are installed, change the owner and group of the file to `xroad:xroad` if it is not already.
2. Create the `xroad` user and `/etc/xroad/db.properties` as in step 2 of [3.2 The primary](#32-the-primary), with the names of
   this node: `messagelog_node2` for the database and for the role. Do not copy the message log lines of the primary.
3. Create the OpenBao environment file `/etc/openbao/xroad-openbao.env` of this node. Do this before the Security Server
   install of step 4.

   The package `xroad-secret-store-local` installs a local OpenBao on every node, and its script
   `secret-store-init-db.sh` sets up the OpenBao database on the database host. Without the file, the script uses the
   role and the database `openbao`. The primary created them with another password, so the install of the second node
   stops at the login check. The local OpenBao of this node runs until step 6. So give it its own role and database.

   The script (not the installer) follows these rules:

   | Subject | Rule |
   | ------- | ---- |
   | The seven keys | The file has `BAO_PG_USER`, `BAO_PG_PASSWORD`, `BAO_PG_HOST`, `BAO_PG_PORT`, `BAO_PG_DATABASE`, `BAO_PG_SCHEMA` and `BAO_PG_CONNECTION_URL`. The local OpenBao reads only `BAO_PG_CONNECTION_URL`, and it does not start if this key is missing or empty. The script does not compare the URL with the other six keys, so write the same values in all seven. |
   | Keys that must have a value | `BAO_PG_USER`, `BAO_PG_PASSWORD` and `BAO_PG_DATABASE` must not be empty. If one is missing or empty, or the file is empty or absent, the script deletes the file and writes a new one with the names `openbao`. The node then stops at the login check. |
   | A correct file | The script keeps a file that has the three keys above. It changes only the owner to `openbao:xroad` and the mode to 640. |
   | A role that cannot log in yet | The script creates the role and the database that the file names on the database host. The node uses them until step 6. After step 6 the node no longer uses them, but keep them: the backup of the node dumps the database as long as `/etc/openbao` exists, see step 1 of [3.2 The primary](#32-the-primary). |
   | Host and port | Set `BAO_PG_HOST` and `BAO_PG_PORT` to the shared server. If one of them is empty, the script takes both from the database address that the install gives it, and this replaces the value that is set. See the note below the table. |
   | Names and port | `BAO_PG_USER`, `BAO_PG_DATABASE` and `BAO_PG_SCHEMA` have 1 to 128 characters: letters, digits, `_`, `.`, `@` and `-`. The first character is a letter, digit or `_`. `BAO_PG_PORT` is a number from 1 to 65535. The script does not check the password. The password is part of the connection URL, so use letters and digits only. |
   | Syntax | Write one `KEY=value` per line, with no quotes and no spaces around `=`. The value is the text after the first `=`. If a key is repeated, the last line counts. |

   **Note on the database address.** When `BAO_PG_HOST` or `BAO_PG_PORT` is empty, the address comes from the install:
   * On Ubuntu, the package offers `BAO_PG_HOST:BAO_PG_PORT` as the database host answer when the file has a host. It uses
     port 5432 when `BAO_PG_PORT` is empty. So a set host with an empty port gives that host on port 5432. When the file
     has no host, the answer is the installer key `XROAD_DB_CONNECTION_HOST_PORT`.
   * On RHEL, the package passes no address. The script takes the host of the serverconf database URL in
     `/etc/xroad/db.properties`, with port 5432 if the URL has none. The installer writes this URL from
     `XROAD_DB_CONNECTION_HOST_PORT` before it installs the package. If there is no URL, the script uses `127.0.0.1:5432`.
     A node that has the X-Road 7.8 cluster layout has a serverconf URL that names `127.0.0.1:5433`. The script takes
     that host and port, and the local OpenBao goes to that database instance. Such a node is upgraded as in
     [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout), which writes the environment file with `127.0.0.1:5432`
     before the phase-1 wizard.

   Set the three variables at the top once. The commands create the directory and the file with mode 600 before the
   install. The password is generated, and it is on no command line:
   ```bash
   NODE=node2
   DB_HOST=db.example.com
   DB_PORT=5432
   BAO_PW=$(openssl rand -hex 24)

   sudo install -d -m 755 /etc/openbao
   sudo install -m 600 /dev/null /etc/openbao/xroad-openbao.env
   sudo tee /etc/openbao/xroad-openbao.env >/dev/null <<EOF
   BAO_PG_USER=openbao_${NODE}
   BAO_PG_PASSWORD=${BAO_PW}
   BAO_PG_HOST=${DB_HOST}
   BAO_PG_PORT=${DB_PORT}
   BAO_PG_DATABASE=openbao_${NODE}
   BAO_PG_SCHEMA=openbao

   BAO_PG_CONNECTION_URL=postgres://openbao_${NODE}:${BAO_PW}@${DB_HOST}:${DB_PORT}/openbao_${NODE}?search_path=openbao
   EOF
   ```
   The file now has this content (the password is an example):
   ```properties
   BAO_PG_USER=openbao_node2
   BAO_PG_PASSWORD=3f9a1c7e5b2d80466a1e9c3b7d5f2084b6c1e7a93d5f0b28
   BAO_PG_HOST=db.example.com
   BAO_PG_PORT=5432
   BAO_PG_DATABASE=openbao_node2
   BAO_PG_SCHEMA=openbao

   BAO_PG_CONNECTION_URL=postgres://openbao_node2:3f9a1c7e5b2d80466a1e9c3b7d5f2084b6c1e7a93d5f0b28@db.example.com:5432/openbao_node2?search_path=openbao
   ```
   Before the install, check that the file holds all seven keys with a value. The command must print `7`:
   ```bash
   sudo grep -cE '^(BAO_PG_USER|BAO_PG_PASSWORD|BAO_PG_HOST|BAO_PG_PORT|BAO_PG_DATABASE|BAO_PG_SCHEMA|BAO_PG_CONNECTION_URL)=.' /etc/openbao/xroad-openbao.env
   ```
   After the install of step 4, check that the local OpenBao runs and that the file is the one you wrote. The first
   command must print `active`, the second `openbao:xroad 640`, and the third the names of this node, not `openbao`:
   ```bash
   sudo systemctl is-active openbao
   sudo stat -c '%U:%G %a' /etc/openbao/xroad-openbao.env
   sudo grep -E '^BAO_PG_(USER|DATABASE)=' /etc/openbao/xroad-openbao.env
   ```

   **If the file was wrong**, the install of `xroad-secret-store-local` stops. On Ubuntu, `dpkg` reports that the
   post-installation script returned exit status 1. On RHEL, the package prints `OpenBao database setup failed`. The
   output tells the cause:
   * A missing or empty `BAO_PG_USER`, `BAO_PG_PASSWORD` or `BAO_PG_DATABASE`, or an empty or absent file: a line that
     starts with `Logging in as database role 'openbao' failed after database setup`. The script has then written a new
     file with the names `openbao`.
   * A name that is not valid, or an empty or missing `BAO_PG_SCHEMA`: a line that starts with `Invalid BAO_PG_`. The
     file is unchanged.
   * A bad host: a line that starts with `Creating database` and ends with `failed, please check database availability
     and configuration`. The file is unchanged.

   In every case, recover like this:
   1. Delete the file:
      ```bash
      sudo rm /etc/openbao/xroad-openbao.env
      ```
   2. Create the correct file again with the commands above. If the role of the node already exists on the shared
      server, use the password of the first file, because the script keeps the password of an existing role.
   3. Configure the packages again. On Ubuntu:
      ```bash
      sudo dpkg --configure -a
      ```
      On RHEL, run the three commands that the package prints:
      ```bash
      sudo /usr/share/xroad/scripts/secret-store-init-db.sh
      sudo /usr/share/xroad/scripts/secret-store-cluster-config.sh
      sudo systemctl enable --now openbao.service xroad-secret-store-local.service
      ```
4. **Experimental.** Add the database credentials of the primary and install the Security Server. Without them, the
   install of a fresh node stops at the database login check, because the roles of the primary exist with another
   password.
   1. Add the lines and keys that you read in step 12 of [3.2 The primary](#32-the-primary) with an editor. Do not use a
      command line, because the passwords would be visible in the process list. Keep the lines of the message log that
      step 2 added.
      * `/etc/xroad/db.properties`: mode 640, owner and group `xroad:xroad`.
      * The root properties file `/etc/xroad.properties`: mode 600, owner and group `root:root`. If the file does not
        exist, create it first with `sudo install -m 600 -o root -g root /dev/null /etc/xroad.properties`.
   2. Test the login with `psql` before the install. For each of the databases `serverconf`, `ds-control-plane` and
      `ds-identity-hub`, log in once as the admin user and once as the database user of the copied lines. Use the option
      `-W`, so that you type the password at the prompt and it is not on the command line. Set the libpq settings of
      `XROAD_DB_LIBPQ_CONTENT` (for example `PGSSLMODE=require`) in the environment:
      ```bash
      psql -h <shared> -p 5432 -U <user> -W -c 'select 1' <database>
      ```
      If a login fails, correct the copied lines before you go on.
   3. On RHEL, the installer writes the TLS identity rows of the shared database again. Give the secondary the same
      `XROAD_TLS_HOSTNAME` and `XROAD_TLS_ALT_NAMES` as the primary, or install the packages by hand as described in
      \[[IG-SS-RHEL](#13-references)\]. Also, the serverconf database URL that you copied must name the same host and
      port as `XROAD_DB_CONNECTION_HOST_PORT` of the installer file, or the installer stops.
   4. Run the installer in an interactive terminal, as in step 4 of [3.2 The primary](#32-the-primary), with the same
      keys. The installer stores `XROAD_DB_USER` and `XROAD_DB_PASSWORD` in `/etc/xroad.properties`, and the OpenBao
      script of step 3 uses them to create the role and the database.

   When the install is done, do the checks of step 3. If the install stopped, use the recovery of step 3. If the
   installer stops after the packages are installed (for example, `max_connections` is too low, or the run was
   interrupted), fix the cause and run the same installer command again.
5. Delete every transfer copy of the copied lines: the files and the editor backup and swap files on the primary, on the
   secondary and on any host that carried them. The lines in the two properties files of the secondary stay. Do this
   only after a run that ends without an error.
6. Connect the node to the remote OpenBao:
   1. On Ubuntu, stop the X-Road services: `sudo systemctl stop <services>`. The packages start the services at the end
      of the install with the local OpenBao, and a service that runs keeps that connection. Such a secondary stays at
      `HTTP 503` on `/q/health/ready`. On RHEL the packages leave the services stopped, so skip this action.
   2. Connect the node to the remote OpenBao as in [4.2](#42-connect-a-node-to-the-remote-openbao). Do not copy the
      secrets again: they are already in the shared OpenBao.
   3. Start the services. On Ubuntu: `sudo systemctl start <services>`. On RHEL, use the start command of step 10 of
      [3.2 The primary](#32-the-primary).

   A secondary needs no anchor import. Its `/q/health/ready` returns `HTTP 200` about a minute after the start, once the
   primary is ready.
7. Restrict the user groups of the admin user interface of the secondary, if you use it. Changes to the configuration of
   the cluster are made on the primary, so remove these user groups from the secondary Security Server:

   * `xroad-registration-officer`
   * `xroad-service-administrator`

   On a secondary node, the following user groups and the matching API key roles (`XROAD_SECURITYSERVER_OBSERVER`, `XROAD_SECURITY_OFFICER` and `XROAD_SYSTEM_ADMINISTRATOR`) give the following rights:

   * `xroad-securityserver-observer`: log in to the admin user interface and read the configuration. Every user of the secondary's admin user interface needs this group.
   * `xroad-security-officer`: enter token PIN codes.
   * `xroad-system-administrator`: activate tokens and run the connection test (`GET /api/v1/diagnostics/other-security-server-status`).

   After you remove these groups, the super user created during the Security Server installation is a member of the `xroad-securityserver-observer`, `xroad-security-officer` and `xroad-system-administrator` groups. Admin UI users are UNIX users that are members of specific privilege groups, so you can add more users to the groups as necessary. The Security Server installation scripts detect the node type of existing installations and modify the user group creation accordingly. However, an Ubuntu package upgrade adds the super user to these groups again. On RHEL, the `xroad-add-admin-user` command adds the user it is given to these groups. Other users keep their groups.

   For more information on user groups and their effect on admin user interface privileges in the Security Server, see the Security Server User Guide \[[UG-SS](#13-references)\].

   You can also use the management REST API of the secondary Security Server to read the configuration of the secondary. Changes to the configuration of the secondary through the management REST API are blocked. For API keys, see the next step.

   For more information on the management REST API, see the Security Server User Guide \[[UG-SS](#13-references)\].
8. API keys and caching:
   * API keys are kept in the shared `serverconf` database, so a key that was created on the primary is also valid on the secondaries.
   * On the secondary, a key has only the rights that step 7 lists for its roles. All other API calls with the key fail.
     To read configuration from the secondary, use keys associated with the `XROAD_SECURITYSERVER_OBSERVER` role.
   * API keys are accessed through a cache that assumes that all updates to keys (for example revoking keys or changing permissions) are done on the same node.
     If API keys are changed on the primary, the changes are not reflected in the secondary caches until the `xroad-proxy-ui-api` process is restarted.
     After you modify API keys, restart the `xroad-proxy-ui-api` process of the secondary nodes.

   Improvements to API key handling in clustered setups will be included in later releases.
9. Autologin: you can use the autologin package with secondary nodes to enable automatic PIN code insertion. The default implementation of the autologin package stores PIN codes in plain text and must not be used in production environments. To use a more secure custom PIN code storing implementation, see the [autologin documentation](../Utils/ug-autologin_x-road_v6_autologin_user_guide.md).
10. ACME: you cannot use ACME to order or renew certificates on secondaries. Only the primary node responds to ACME challenges, so the load balancer sends the ACME HTTP-01 challenge port (TCP 80) to the primary only, see [5.1 Ports](#51-ports).

### 3.4 Cluster-wide settings

The settings are rows in the shared database. A row has one value for the whole cluster. Set a row once, on any node.
The services read the settings when they start, so restart `xroad-proxy` on every node after a change.

Set a row with the command `db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- <key> <value>
```

The following settings are for a cluster:

| Setting                                                | Default                              | Description                                                                                                                                                 |
| ------------------------------------------------------ | ------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `xroad.proxy.health-check-enabled`                     | `false` (native packages)            | Switches the health check endpoints on or off.                                                                                                              |
| `xroad.proxy.health-check-port`                        | `5588`                               | The tcp port the health check endpoints listen to.                                                                                                          |
| `xroad.proxy.health-check-interface`                   | `0.0.0.0` (all network interfaces)   | The network interface the health check endpoints listen to. This should be an address that the load balancer can use to check the server status.            |
| `xroad.proxy.server.support-clients-pooled-connections` | `false`                              | Support for client-side pooled connections (HTTP connection persistence).                                                                                   |

Because the load balancing works at TCP level, disabling persistent HTTP connections is recommended so that the load
balancer can evenly distribute the traffic.

For a cluster, set `xroad.proxy.health-check-enabled` to `true` and explicitly set
`xroad.proxy.server.support-clients-pooled-connections` to `false`, including when a country profile enables it.
Keep the other values.

## 4. Shared OpenBao: interim steps

The installer cannot yet connect a Security Server to a shared OpenBao. Until it can, connect each node by hand with
the steps in this chapter. The packages install a local OpenBao on every node and use it. These steps switch the node
to the remote OpenBao.

Run the steps after the packages are installed, as shown in [3.2](#32-the-primary) and [3.3](#33-a-secondary).

### 4.1 Prepare the remote OpenBao

Prepare the remote OpenBao once, with the `bao` command as an administrator. Use raft storage: OpenBao 2.7.3 does not
accept `file` storage. Initialize OpenBao with 5 key shares and a threshold of 3. OpenBao must be unsealed after every
start. The certificate of the server needs a SAN for the host name that the nodes use.

1. Enable and configure the three secret engines. Replace `<host>` with the host name the nodes use for the remote OpenBao:
   ```bash
   bao secrets enable -path=xrd-pki -max-lease-ttl=175200h pki
   bao secrets tune -max-lease-ttl=175200h xrd-pki
   bao write xrd-pki/root/generate/internal common_name=localhost ttl=175200h
   bao write xrd-pki/config/urls issuing_certificates=https://<host>:8200/v1/xrd-pki/ca crl_distribution_points=https://<host>:8200/v1/xrd-pki/crl
   bao write xrd-pki/config/auto-tidy enabled=true interval_duration=12h tidy_cert_store=true tidy_revoked_certs=true
   bao write xrd-pki/roles/xrd-internal allow_any_name=true allow_subdomains=true allow_localhost=true allow_ip_sans=true max_ttl=87600h
   bao secrets enable -path=xrd-secret kv
   bao secrets enable -path=xrd-ds-secret kv-v2
   ```
   The `xrd-pki` engine uses the `config/urls` values for the certificates it issues. The `openbao` package would use the
   address `127.0.0.1`, so the host name must be set here.
2. Write the policy `xroad-policy` to a file `xroad-policy.hcl`:
   ```hcl
   path "xrd-pki/*" {
     capabilities = ["create", "read", "update", "delete", "list"]
   }
   path "xrd-secret/*" {
     capabilities = ["read", "list"]
   }
   path "xrd-secret/tls/*" {
     capabilities = ["read", "list", "create", "update"]
   }
   path "xrd-secret/message-log/archival/pgp/*" {
     capabilities = ["read", "list", "create", "update"]
   }
   path "xrd-secret/message-log/database-encryption/keys/*" {
     capabilities = ["read", "list", "create", "update"]
   }
   path "xrd-secret/signer/token-pins/*" {
     capabilities = ["read", "list", "create", "update", "delete"]
   }
   path "xrd-secret/acme/account-keys/*" {
     capabilities = ["read", "list", "create", "update"]
   }
   path "xrd-secret/agreement-token/signing-keys/*" {
     capabilities = ["read", "list", "create", "update", "delete"]
   }

   path "xrd-secret" {
     capabilities = ["list"]
   }

   # KV v2 paths for EDC-based services (ds-*).
   path "xrd-ds-secret/data/ds/*" {
     capabilities = ["read", "list", "create", "update"]
   }
   path "xrd-ds-secret/metadata/ds/*" {
     capabilities = ["read", "list", "delete"]
   }
   path "xrd-ds-secret/delete/ds/*" {
     capabilities = ["update"]
   }
   path "xrd-ds-secret" {
     capabilities = ["list"]
   }
   path "sys/internal/ui/mounts/*" {
     capabilities = ["read", "list"]
   }
   ```
   Then load it:
   ```bash
   bao policy write xroad-policy xroad-policy.hcl
   ```
3. Create one token for each node. Replace `<node>` with the name of the node:
   ```bash
   bao token create -policy=xroad-policy -period=768h -renewable=true -display-name=xroad-client-<node>
   ```
   Give each node only its own token.

### 4.2 Connect a node to the remote OpenBao

Do these steps on every node, with the X-Road services stopped.

1. Install the CA certificate of the remote OpenBao into the system trust store and the Java trust store. On Ubuntu:
   ```bash
   sudo cp <ca-certificate>.crt /usr/local/share/ca-certificates/<name>.crt
   sudo update-ca-certificates
   sudo /var/lib/dpkg/info/ca-certificates-java.postinst configure
   ```
   On RHEL:
   ```bash
   sudo cp <ca-certificate>.crt /etc/pki/ca-trust/source/anchors/<name>.crt
   sudo update-ca-trust
   ```
   On RHEL this updates the system and the Java trust store.
2. Store the token of the node. The file must have the owner `xroad:xroad` and the mode 640:
   ```bash
   sudo install -o xroad -g xroad -m 640 /dev/null /etc/xroad/secret-store-client-token
   ```
   Then write the token of this node into the file `/etc/xroad/secret-store-client-token` with an editor.
3. In `/etc/xroad/services/local.properties`, set the address of the remote OpenBao:
   ```properties
   XROAD_SECRET_STORE_HOST=<host>
   XROAD_SECRET_STORE_PORT=8200
   XROAD_SECRET_STORE_SCHEME=https
   ```
4. Stop, disable and mask the local OpenBao. Disabling alone is not enough, because every X-Road service needs
   `xroad-secret-store-local.service`, which needs `openbao.service`:
   ```bash
   sudo systemctl stop xroad-secret-store-local.service openbao.service
   sudo systemctl disable xroad-secret-store-local.service openbao.service
   sudo systemctl mask xroad-secret-store-local.service openbao.service
   ```

On the primary, do step 4 after the secrets are copied, see [4.3](#43-copy-the-secrets-of-the-primary).

### 4.3 Copy the secrets of the primary

Do this once, on the primary, while the local OpenBao runs and before step 4 of [4.2](#42-connect-a-node-to-the-remote-openbao).
The source is the local OpenBao at `https://127.0.0.1:8200`. Its root token is in `/etc/openbao/root-token`, and its
certificate is self-signed, so set `BAO_SKIP_VERIFY=true` for the source. Use a token of the remote OpenBao that is
allowed to write the paths.

On RHEL the packages do not start the X-Road services, so a primary that has not run yet has no secrets in its local
OpenBao. Skip this section for such a primary: the services create the secrets in the remote OpenBao when they first
start. Do this section for a primary that has run, which is always the case on Ubuntu, where the packages start the
services.

Copy each secret from the `xrd-secret` engine (kv version 1). For each path:

```bash
BAO_ADDR=https://127.0.0.1:8200 BAO_SKIP_VERIFY=true BAO_TOKEN=<local root token> \
  bao kv get -format=json -mount=xrd-secret <path> | jq '.data' \
  | BAO_ADDR=https://<host>:8200 BAO_TOKEN=<remote token> bao kv put -mount=xrd-secret <path> -
```

Copy these paths:

* `agreement-token/signing-keys/1`
* `signer/token-pins/node_0/0`, only if the primary was initialized before. A new primary does not have it: skip it,
  because the signer writes it to the remote OpenBao when the token is initialized in step 11 of
  [3.2 The primary](#32-the-primary)
* `tls/admin-service`
* `tls/internal`
* everything under `message-log/` and `acme/`, where they exist (list them with `bao kv list -mount=xrd-secret <path>`)

Copy the secrets under `ds/` in the `xrd-ds-secret` engine (kv version 2) in the same way. Read the value with
`jq '.data.data'` and write it with `-mount=xrd-ds-secret`.

Do not copy the `xrd-pki` root. It cannot be exported. The services issue their internal certificates from the root that
step 1 of [4.1](#41-prepare-the-remote-openbao) created.

The certificate `tls/ds-https` must cover the name of the load balancer. Enroll it on the primary before the
secondaries serve DID and DSP traffic. Use ACME or a certificate signing request in the admin user interface, as in
section 2.7.1 of \[[IG-SS](#13-references)\].

### 4.4 Accepted costs

* A package upgrade may undo the masking of `xroad-secret-store-local.service` and `openbao.service`. After each upgrade
  of a node, check the state of both units and mask them again if needed.
* X-Road does not back up or restore the remote OpenBao. The adopter must do it.
* The steps are manual until the installer supports a shared OpenBao.

## 5. Load balancer

The load balancer works at TCP level with TLS passthrough. The name of the load balancer is the Security Server address
that is registered in the global configuration. The certificate `tls/ds-https` covers this name.

### 5.1 Ports

The load balancer sends these ports to the nodes:

| Port | Used for                                                                          | Load balancer rule                                              |
| ---- | --------------------------------------------------------------------------------- | --------------------------------------------------------------- |
| 5500 | Service request messages from other Security Servers                              | All nodes                                                       |
| 5577 | OCSP responses of the authentication certificates, served to other Security Servers | All nodes                                                     |
| 7183 | DID documents (default port, chosen at installation)                              | All nodes                                                       |
| 7185 | Credentials API                                                                   | All nodes                                                       |
| 8183 | Dataspace Protocol endpoint (default port, chosen at installation)                | All nodes                                                       |
| 80   | ACME HTTP-01 challenge                                                            | The primary only                                                |
| 7184 | Security Token Service, called by the nodes through the load balancer name        | All nodes, from the addresses of the nodes only                 |

A node listens on 7183, 7184, 7185 and 8183 only when it takes part in a dataspace. The load balancer accepts
connections on these ports in any case, so a successful TCP connect to the load balancer does not show that a node
answers. Check `ss -ltn` on the node, or use a client of the dataspace.

The nodes must reach the load balancer name on the ports 7183, 7184 and 7185. Only the nodes call port 7184, through
the load balancer name. The load balancer accepts it from the addresses of the nodes only. The Security Server
installation guide lists the port as inbound, because the call arrives at the public address of the Security Server.

The ports 5590, 5461, 8181, 8184 and 8185 are node-local. The load balancer does not forward them. The admin user
interface (port 4000) is also node-local, for the internal network. The load balancer reaches the health check port
(5588 by default) of each node.

### 5.2 Health checks

The health check endpoints are provided by the `xroad-proxy` service. They are off by default. To switch them on, see
[3.4 Cluster-wide settings](#34-cluster-wide-settings). They use plain HTTP on the health check port (5588 by default):

| Endpoint          | Use                                                                               |
| ----------------- | --------------------------------------------------------------------------------- |
| `/q/health/live`  | Liveness: the process runs                                                        |
| `/q/health/ready` | Readiness: the node can process messages. Point the load balancer at this endpoint |
| `/q/health`       | Liveness and readiness together                                                   |

An endpoint returns `HTTP 200` when its checks pass and `HTTP 503` when a check is `DOWN`. The body of the response is a
JSON document with the status of each check.

The liveness checks are:

* the heap memory use (see [5.3](#53-maintenance-mode-and-the-memory-threshold));
* deadlock detection.

The readiness checks are:

* The server authentication key and its OCSP response. The check is `DOWN` when the token is not active
  (`TOKEN_NOT_ACTIVE`) or the OCSP response is not `good`. A missing key or certificate gives `UP` with an `AWAITING_*`
  status.
* The global configuration is valid and not expired.
* The `serverconf` database is accessible.
* The message log database of this node is accessible. This check runs only when the message log is switched on
  (`xroad.proxy.message-log.enabled=true`).
* The hardware security module (HSM). This check runs only when `xroad.proxy.hsm-health-check-enabled=true`.

The authentication key and HSM checks time out after 5 seconds. A check result is cached for a short time to avoid excess
resource usage. The cache is controlled by the properties with the prefixes `xroad.proxy.health-check.auth-key.` and
`xroad.proxy.health-check.hsm.`. A successful result is cached for 2 seconds. A failure is cached for 5 seconds, and the
failure time grows by a factor of 2 up to 30 seconds while the check keeps failing.

Before testing with an actual load balancer, you can test the endpoints on a node with `curl`:

```bash
curl -i http://localhost:5588/q/health/live
curl -i http://localhost:5588/q/health/ready
```

If the health check endpoints are on and the node is ready, both commands return `HTTP 200`. A node that is not ready
returns `HTTP 503` on `/q/health/ready`.

### 5.3 Maintenance mode and the memory threshold

You can switch the readiness endpoint of a Security Server to a maintenance mode. This tells the load balancer that the
Security Server is under maintenance and that it must stop sending traffic to it.

In maintenance mode `/q/health/ready` and `/q/health` return `HTTP 503` with the check `MAINTENANCE_MODE`. The
endpoint `/q/health/live` is not affected. Maintenance mode is disabled by default and resets to its default when the
proxy service is restarted.

To enable or disable the maintenance mode, send an `HTTP GET` request from the Security Server to its proxy admin port
`5566`. Give the new state in the `targetState` HTTP parameter:

| Command                  | URI                                                   |
| ------------------------ | ----------------------------------------------------- |
| Enable maintenance mode  | `http://localhost:5566/maintenance?targetState=true`  |
| Disable maintenance mode | `http://localhost:5566/maintenance?targetState=false` |

The proxy admin port responds with `200 OK` and a message with the change of state, for example
`Maintenance mode set: false => true`. If the health check endpoints are off, the admin port responds with
`Healthcheck endpoint disabled, maintenance mode not set`.

The proxy can also check its own memory use. The system parameter `xroad.health-check.memory.threshold-percent` is an
integer percentage of the maximum heap memory. If it is set to 80, the liveness check fails when the proxy uses more than
80% of the maximum. The maximum is set with the java `-Xmx` flag. If the parameter is not set, the check never fails. For
more info about configuring the Security Server Proxy's memory allocation see [Security Server User Guide](../ug-ss_x-road_6_security_server_user_guide.md#211-updating-proxy-services-memory-allocation-command-line-arguments).
To set the parameter, see [3.4 Cluster-wide settings](#34-cluster-wide-settings).

### 5.4 Token PIN and failover

The token PIN is shared by the cluster. A login or logout of the token on the primary applies to every node. A logout on
one node logs out every node, and the nodes stop signing about one minute later. Do not log out of the
token unless you want to stop the whole cluster from signing. After a logout, log in again on the primary.

If the primary fails and does not come back, promote another node. These steps have not been run on a cluster, so back
up the node first.

1. Make sure the failed primary does not start again with the type `primary`. Stop it, or set its type to `secondary` in
   `/etc/xroad/conf.d/node.ini`.
2. On the node that becomes the primary, set the type to `primary` in `/etc/xroad/conf.d/node.ini`.
3. Restart the X-Road services on that node. They read the node type when they start.
4. Wait until `/q/health/ready` of the node returns `HTTP 200`.
5. Change the load balancer rule for port 80 to the new primary.

Never run two nodes with the type `primary`.

When you start a new cluster, start the primary first and wait until it is ready, see step 11 of
[3.2 The primary](#32-the-primary).

## 6. Verifying the setup

This chapter briefly describes how to check that the cluster works. Message delivery is difficult to test without a
connection to an X-Road instance test environment.

### 6.1 Verifying the health checks

On each node, check that `/q/health/ready` returns `HTTP 200`:

```bash
curl -i http://localhost:5588/q/health/ready
```

Then check the same endpoint through the load balancer, and check that the load balancer lists every node as healthy.
Switch on the maintenance mode of one node (see [5.3](#53-maintenance-mode-and-the-memory-threshold)) and check that the
load balancer stops sending traffic to it. You do not need a load balancer frontend on port 5588: the load balancer
checks port 5588 of each node itself. With HAProxy (`option httpchk GET /q/health/ready`), the log shows the state of a
node, for example `Server b_5500/ss2 is DOWN, reason: Layer7 wrong status, code: 503`.

### 6.2 Verifying the shared configuration

Verifying the cluster setup via the admin interface requires the cluster to be part of an existing X-Road instance like
`FI-DEV` or `FI-TEST` or using a custom, configured X-Road environment with at least a Central Server and the security
server cluster behind a load balancer.

A new subsystem can be added to the primary node. A registration request can be sent to the Central Server, but it is not
required. The added subsystem should appear on the secondary nodes immediately, because all nodes read the same `serverconf`
database.

A key can be created in the admin interface of the primary node. In addition, a certificate signing request can be created
for the key in the UI, downloaded, signed by an external CA and then uploaded back to the admin UI. For help on these
tasks, see the Security Server User Guide \[[UG-SS](#13-references)\]. The keys and certificates should be visible
on the secondary nodes immediately.

Log in to the token on the primary node. Check that the token is logged in on the secondary nodes.

### 6.3 Verifying the database connections and the message logs

With a database administrator account, check the number of connections on the shared PostgreSQL server and compare it
with `max_connections`:

```bash
psql -h <shared> -U <admin> -c "select count(*) from pg_stat_activity;" -c "show max_connections;"
```

Check that every node has its own message log database, for example `messagelog_node1` and `messagelog_node2`:

```bash
psql -h <shared> -U <admin> -l
```

### 6.4 Known limitations

* A native cluster in this release can be used for testing only. It is not supported for production use.
* The signer on a secondary node does not save a key or token that it finds on the HSM and that has no database row. It
  writes a warning to the log and skips the key or token.
* A key or token that you add to the HSM appears on a secondary node after two steps. First, the signer on the primary
  node saves it to the shared database. Then the secondary node does its next refresh. No restart is needed. The
  secondary node can use a new key without a new login, if it is already logged in to the token. After a new token
  appears on a node, enter its PIN on that node. Do this on every node.
* In X-Road 7, the signer on a secondary cluster node changes the HSM.
* The token login state is shared by the cluster: one logout logs out every node. You cannot log out one node only. See
  [5.4 Token PIN and failover](#54-token-pin-and-failover).
* The upgrade wizard of X-Road 7.8 to X-Road 8 is not supported on a secondary node that already uses a writable shared
  database. Every write of the wizard replaces a row, so it silently overwrites the shared rows, and the guide has no
  step that finds this. Only the two-phase order of [7.1](#71-upgrading-from-x-road-78-to-x-road-8) is described.
* The upgrade of a secondary node in phase 1 is not supported unattended. A person must read each failure of the wizard
  and decide on the next step, see step 9 of [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout).
* `dpkg-reconfigure xroad-proxy` is not supported on a cluster node (Ubuntu). It runs the database setup again with the
  stored installer answer, which can point the serverconf database URL to another database.
* On Ubuntu, the package `xroad-secret-store-local` possibly sets the installer answer `xroad-common/database-host` from
  `/etc/openbao/xroad-openbao.env`, see step 4 of [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout). This
  comes from the code and was not tested. If so, the upgrade wizard on the primary can set again the answer that step
  4.1 cleared, and move the serverconf database URL back to port 5432. Step 4 of 7.1.2 gives the check after the wizard
  and the fix.
* The agreement token signing key is created by the primary on its first start. Nothing in the packages makes a
  secondary wait for it. Start no secondary before the primary is ready, see step 11 of
  [3.2 The primary](#32-the-primary).
* This guide covers native packages only; for Kubernetes see \[[UG-K-SS-SIDECAR](#13-references)\].
* The node backup fails if the `pg_dump` of the node is older than the shared server, for example PostgreSQL 15 on an
  RHEL 9 node and PostgreSQL 16 on the server. The error is
  `pg_dump: error: aborting because of server version mismatch`.

  **Experimental.** Neither remedy below was run on the shipped packages. Before you try one, back up the shared
  database with the tools of the database service. There are two remedies:
  * Use a shared server of the major version of the node.
  * On a node converted as in section 7.1.3, add `-S` to the backup command, and back up the shared database with the
    tools of the database service. `-S` does not help on a node installed as in chapter 3, because the backup also
    dumps the OpenBao database on the shared server. It does not help on a primary whose `openbao` database was on
    port 5433 either, see the next limitation.
* The node backup of a primary whose `openbao` database was in the database instance on port 5433 fails after step 9 of
  [7.1.3](#713-phase-2-convert-the-nodes-to-the-shared-database-and-openbao). The step stops that instance, the
  `openbao` database cannot be reached, and the backup dumps the OpenBao database as long as `/etc/openbao` exists. The
  database is on port 5433 when the node had no OpenBao environment file in step 4 of
  [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout).

  **Experimental.** Neither remedy below was run on the shipped packages. Both need a decision before step 9 of
  [7.1.3](#713-phase-2-convert-the-nodes-to-the-shared-database-and-openbao):
  * Dump the `openbao` database from port 5433, restore it to port 5432, and write an OpenBao environment file that
    names port 5432. The role `openbao` must exist in the instance on port 5432 for the restore.
  * Run the manual backup with `SKIP_OPENBAO_BACKUP=true`, which skips the OpenBao dump. The backup scripts read the
    variable from their environment, and `sudo` does not pass the shell environment on. Give the variable to `sudo`,
    for example:
    ```bash
    sudo -u xroad SKIP_OPENBAO_BACKUP=true \
      /usr/share/xroad/scripts/backup_xroad_proxy_configuration.sh -s <server id> -f <backup file>
    ```
    The scheduled backup has no such switch. X-Road does not back up the shared OpenBao, see
    [4.4 Accepted costs](#44-accepted-costs).

The defects behind the workarounds of this guide are tracked as follow-up stories.

## 7. Upgrading a clustered X-Road Security Server installation

This chapter describes two upgrades of a cluster: from X-Road 7.8 to X-Road 8 ([7.1](#71-upgrading-from-x-road-78-to-x-road-8)),
and from one X-Road 8 release to a later one ([7.2](#72-upgrading-from-one-x-road-8-release-to-a-later-one)).
Upgrades from versions older than 7.8 are not covered. Upgrade such a cluster to 7.8 first.

The upgrade procedures in this chapter are workarounds on the shipped packages and are not supported for production use,
see [6.4 Known limitations](#64-known-limitations).

In the commands for X-Road 8 nodes, `<services>` is the list of the X-Road services of a node. The list is defined at the
start of [3. X-Road Installation and configuration](#3-x-road-installation-and-configuration). Do not use `xroad-*` with a
pattern on an X-Road 8 node.

### 7.1 Upgrading from X-Road 7.8 to X-Road 8

An X-Road 7.8 cluster has a database `serverconf` that the secondaries get by replication, files under `/etc/xroad` that
are copied from the primary with rsync, and a local PostgreSQL server on every node. An X-Road 8 cluster has one shared
PostgreSQL server and one shared OpenBao, see [2. Overview](#2-overview). The upgrade has two phases. The cluster keeps
serving messages during both phases.

1. **Phase 1:** upgrade every node to X-Road 8 on the old layout. The primary goes first, while the secondaries keep
   serving on X-Road 7.8. Then each secondary is upgraded, on its read-only copy of the `serverconf` database.
2. **Phase 2:** convert the nodes one by one to the shared database and the shared OpenBao, see
   [7.1.3](#713-phase-2-convert-the-nodes-to-the-shared-database-and-openbao).

At the end, the X-Road 7 replication and rsync are retired, see
[7.1.4 Retire the X-Road 7 replication and file synchronization](#714-retire-the-x-road-7-replication-and-file-synchronization).

Each node is down while it is upgraded or converted, and the other nodes keep serving. The downtime depends on the host
and on the load. Plan for the longer time:

| Step | Node | Downtime |
|------|------|----------|
| Phase 1 | primary | about 1.5 to 6 minutes, plus the token login |
| Phase 1 | each secondary | up to about 8 minutes (*) |
| Phase 2 | primary | about 5 minutes |
| Phase 2 | each secondary | about 1 to 4 minutes; plan for 4 minutes (*) |

(*) The figures for a secondary were measured with the previous branch's packages, not with the shipped packages.

#### 7.1.1 Before you start

1. Upgrade the Central Server first, as described in the [Central Server Upgrade Guide](../ig-cs_x-road_v8_central_server_upgrade_guide.md).
   Keep the defaults of the legacy call settings until every Security Server of the instance is upgraded:
   * Do not refuse legacy calls: do not set `legacyProtocolDisabled` on the Central Server or
     `xroad.proxy.legacy-protocol-disabled` on a Security Server.
   * Do not raise the minimum global configuration version.

   The Security Servers of the cluster work in a mix of X-Road 7.8 and X-Road 8 during the upgrade.
2. Prepare the shared PostgreSQL server and the shared OpenBao as described in
   [3.1 Prerequisites](#31-prerequisites) and [4.1 Prepare the remote OpenBao](#41-prepare-the-remote-openbao). Create the
   OpenBao token of each node. Do not create the `serverconf`, `ds-control-plane` and `ds-identity-hub` databases or their
   roles on the shared server: phase 2 copies them from the primary.
3. Check the database host answer of the installer. Do not change it now. Step 4 of
   [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout) clears it on the Ubuntu primary only.
   * On Ubuntu, the answer `xroad-common/database-host` beats the host and port of the stored serverconf database URL in
     `/etc/xroad/db.properties` when the packages are upgraded. On a 7.8 cluster node the answer names port 5432 and the
     stored URL names port 5433. On the primary the upgrade then points the serverconf database to an empty database on
     port 5432, and the upgrade stops. On a secondary the packages skip the serverconf setup, so the answer has no
     effect there: keep it.
   * On RHEL, the package gets no answer, so the stored URL stays.
   * The databases that are new in X-Road 8 (OpenBao, `ds-control-plane` and `ds-identity-hub`) take their host and port
     in this order: the answer (Ubuntu only), else the host and port of the stored serverconf URL, else `127.0.0.1:5432`.
     On a 7.8 cluster node the stored URL names port 5433, so these databases land in the instance of the replicated
     `serverconf` database. Step 4 of [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout) prevents this for
     OpenBao, and step 9 for the `ds-control-plane` and `ds-identity-hub` databases of a secondary. On the primary these
     two databases stay in that instance, and
     [7.1.3](#713-phase-2-convert-the-nodes-to-the-shared-database-and-openbao) finds them before the copy.
   * On Ubuntu, check the answer:
     ```bash
     sudo debconf-show xroad-proxy | grep xroad-common/database-host
     ```
   * Never run `dpkg-reconfigure xroad-proxy` on a cluster node. It runs the same database setup with the stored answer.
4. Check that `/etc/xroad/conf.d/node.ini` of every node has the type of the node: `master` (or `primary`) on the primary
   and `slave` (or `secondary`) on the secondaries. The packages read this file. On a secondary they skip the setup of
   the `serverconf` database.
5. Compare the message log database encryption keystore of the nodes. Skip this step if message log database encryption
   is not switched on (`messagelog-encryption-enabled`). Do this on the X-Road 7.8 cluster, before any node is
   upgraded: the upgrade wizard deletes the keystore file after it moves the key to OpenBao, so the files cannot be
   compared later.

   On every node, run the commands below. The first command reads the keystore path from `messagelog-keystore` in the
   `[message-log]` section of `/etc/xroad/conf.d/local.ini`. The default path is `/etc/xroad/messagelog/messagelog.p12`:
   ```bash
   ks=$(sudo crudini --get /etc/xroad/conf.d/local.ini message-log messagelog-keystore 2>/dev/null || echo /etc/xroad/messagelog/messagelog.p12)
   sudo sha256sum "$ks"
   ```
   The checksums must be the same on all nodes. If they differ, stop. Do not copy the keystore of the primary over the
   keystore of another node: a copy does not re-encrypt the records that the node wrote with its own key, so it leaves
   them unreadable. After phase 2 every node reads its message log records with the key of the primary only, and the
   upgrade wizard moves only the key named by `messagelog-key-id` to OpenBao. A node can read the records that it wrote
   earlier only if that key encrypted them.
6. Configure the load balancer for the upgrade:
   * Keep port 5500 on every node during the whole upgrade.
   * Send the ports 7183, 7185 and 8183 only to nodes that are converted in phase 2. A node that is not converted has no
     certificate `tls/ds-https` and has local `ds-*` databases, so it cannot answer dataspace requests.
   * Use a health check that works for both versions. A node on X-Road 7.8 answers `HTTP 200` on every path of the
     health check port, so the check `GET /q/health/ready` works for both versions, see
     [5.2 Health checks](#52-health-checks).
7. Take a backup of every node and of the databases, as described in the upgrade guide
   [Security Server Upgrade Guide: X-Road 7.8 to X-Road 8](../ig-ss_x-road_v8_security_server_upgrade_guide.md).
   1. On the primary, run the backup script as the `xroad` user. `-s` is the server identifier and `-f` is the absolute
      path of the backup file. Without `-f` the script prints its usage:
      ```bash
      sudo -u xroad /usr/share/xroad/scripts/backup_xroad_proxy_configuration.sh -s <server id> -f /var/lib/xroad/backup/<name>.tar
      ```
   2. On a secondary, take the pre-upgrade backup by hand. The X-Road 7 file synchronization excludes
      `/etc/xroad/gpghome`, so a secondary may not have it, and the X-Road 7 configuration backup of such a secondary
      fails. Make a dump of the local `messagelog` database and a copy of `/etc/xroad`. The `serverconf` database of a
      secondary is a replica of the primary, and the primary backup holds it:
      ```bash
      sudo -u postgres pg_dump -p 5432 -Fc -f /var/tmp/messagelog.dump messagelog
      sudo tar -czf /var/tmp/etc-xroad.tar.gz -C /etc xroad
      sudo chmod 600 /var/tmp/messagelog.dump /var/tmp/etc-xroad.tar.gz
      ```
   3. Move the files off the node. Both files hold sensitive data, and the archive holds the private keys.

   A node that has `/etc/xroad/gpghome` keeps it, and it can decrypt the archives it made. The upgrade does not move or
   copy this directory. Keep it on every node that has it, also after phase 2.

#### 7.1.2 Phase 1: upgrade every node on the old layout

In phase 1 every node keeps its own local PostgreSQL clusters and its own local OpenBao.

First prepare all secondaries. This stops the changes of the primary from reaching a secondary that is not yet upgraded:

1. Disable the file synchronization on every secondary. Leave it disabled for the rest of the upgrade:
   ```bash
   sudo -u xroad touch /var/tmp/xroad/sync-disabled
   ```
   The `xroad-sync` unit reports `failed` while the file exists. This is expected.
2. Pause the database replication on every secondary. This assumes that the `serverconf` database runs on port `5433`:
   ```bash
   sudo -u postgres psql -p 5433 -c 'select pg_wal_replay_pause();'
   ```
   The secondary now serves on the database state of X-Road 7.8.

Then upgrade the primary. The secondaries keep serving during this step.

3. Switch the primary to maintenance mode, or take it out of the load balancer. Wait until the load balancer marks the
   node down and the node has no connections to port 5500, as described in [5.3 Maintenance mode and the memory threshold](#53-maintenance-mode-and-the-memory-threshold):
   ```bash
   curl 'http://localhost:5566/maintenance?targetState=true'
   watch -n1 ss -tn state established sport = :5500 or dport = :5500
   ```
   The admin port answers `Maintenance mode set: false => true`. This works when the health check is switched on in the
   X-Road 7.8 configuration of the node.
4. Prepare the primary and run the upgrade wizard on it:
   1. **Experimental.** On Ubuntu only, clear the installer answer for the database host. Without this, the package
      upgrade points the serverconf database to port 5432, see step 3 of
      [7.1.1](#711-before-you-start). Do not use `dpkg-reconfigure` for this. Check the result: the second command must
      print the key with an empty value.
      ```bash
      echo "xroad-common xroad-common/database-host string" | sudo debconf-set-selections
      sudo debconf-show xroad-proxy | grep xroad-common/database-host
      ```
   2. **Experimental.** On RHEL and on Ubuntu, write the OpenBao environment file with the local database
      `127.0.0.1:5432`. Without the file, the local OpenBao database is created in the database instance of the stored
      serverconf URL, that is port 5433, the instance of the replicated `serverconf` database. An X-Road 7.8 node has no
      OpenBao, so the file does not exist yet. The rules of the file are in step 3 of
      [3.3 A secondary](#33-a-secondary). The password is generated, and it is on no command line:
      ```bash
      BAO_PW=$(openssl rand -hex 24)

      sudo install -d -m 755 /etc/openbao
      sudo install -m 600 /dev/null /etc/openbao/xroad-openbao.env
      sudo tee /etc/openbao/xroad-openbao.env >/dev/null <<EOF
      BAO_PG_USER=openbao
      BAO_PG_PASSWORD=${BAO_PW}
      BAO_PG_HOST=127.0.0.1
      BAO_PG_PORT=5432
      BAO_PG_DATABASE=openbao
      BAO_PG_SCHEMA=openbao
      BAO_PG_CONNECTION_URL=postgres://openbao:${BAO_PW}@127.0.0.1:5432/openbao?search_path=openbao
      EOF
      ```
      The file must hold all seven keys with a value. The command must print `7`:
      ```bash
      sudo grep -cE '^(BAO_PG_USER|BAO_PG_PASSWORD|BAO_PG_HOST|BAO_PG_PORT|BAO_PG_DATABASE|BAO_PG_SCHEMA|BAO_PG_CONNECTION_URL)=.' /etc/openbao/xroad-openbao.env
      ```
   3. Run the upgrade wizard on the primary, see [Upgrade with the wizard](../ig-ss_x-road_v8_security_server_upgrade_guide.md#upgrade-with-the-wizard).
      After the wizard, `sudo systemctl is-active openbao` must print `active`.

      On Ubuntu, the package `xroad-secret-store-local` possibly sets the installer answer `xroad-common/database-host`
      from `/etc/openbao/xroad-openbao.env`
      (`deployment/native-packages/src/xroad/ubuntu/generic/xroad-secret-store-local.config` in the X-Road source). This
      comes from the code and was not tested. If so, the wizard sets again the answer that step 4.1 cleared, and moves
      the serverconf database URL back to port 5432. After the wizard, check the answer and the URL. The answer must be
      empty, and the serverconf URL must name port 5433:
      ```bash
      sudo debconf-show xroad-proxy | grep xroad-common/database-host
      sudo grep -E '^xroad\.db\.serverconf\.hibernate\.connection\.url' /etc/xroad/db.properties
      ```
      If the answer is not empty, clear it again as in step 4.1. If the URL names port 5432, stop the X-Road services,
      set the URL back to port 5433 and start the services:
      ```bash
      echo "xroad-common xroad-common/database-host string" | sudo debconf-set-selections
      sudo crudini --set /etc/xroad/db.properties '' xroad.db.serverconf.hibernate.connection.url jdbc:postgresql://127.0.0.1:5433/serverconf
      ```
5. Check the primary. Without `/etc/xroad/autologin` the token is logged out after the wizard. Until you log in to the
   token (admin user interface or REST API), `/q/health/ready` on the health check port returns 503 `TOKEN_NOT_ACTIVE`.
   Then it returns `HTTP 200`:
   ```bash
   curl -i http://localhost:5588/q/health/ready
   ```
   The upgrade clears the maintenance mode, so the node returns to the load balancer when its health check answers
   `HTTP 200`. If it does not, switch the mode off:
   ```bash
   curl 'http://localhost:5566/maintenance?targetState=false'
   ```
   The admin port prints `Maintenance mode set: false => false` when the mode was already off.

Then upgrade each secondary, one at a time:

6. Switch the secondary to maintenance mode, or take it out of the load balancer. Wait until the load balancer marks
   it down and it has no connections to port 5500, as in step 3.
7. Stop the X-Road services of X-Road 7.8, so that they do not run against the new schema. The node still runs
   X-Road 7.8, so the pattern is correct here: every X-Road unit must stop.
   ```bash
   sudo systemctl stop 'xroad-*'
   ```
8. Resume the replication, and wait until the secondary has received and replayed everything that the primary has
   written. The pause is lost when PostgreSQL restarts, and a paused secondary does not reconnect after the primary
   restarted. So resume the replication even if the secondary is not paused any more.
   1. On the primary, read the current write position:
      ```bash
      sudo -u postgres psql -p 5433 -Atc 'select pg_current_wal_lsn();'
      ```
   2. On the secondary, resume the replication:
      ```bash
      sudo -u postgres psql -p 5433 -c 'select pg_wal_replay_resume();'
      ```
   3. On the secondary, replace `<lsn>` with the value from the primary, and repeat the command until it returns `t`.
      Then the secondary has received and replayed everything that the primary had written when you read its position:
      ```bash
      sudo -u postgres psql -p 5433 -c "select pg_last_wal_receive_lsn() >= '<lsn>' and pg_last_wal_replay_lsn() >= '<lsn>';"
      ```
9. **Experimental.** Upgrade the secondary with the wizard and the manual steps below. This route was not run on RHEL
   or on the shipped packages. It needs a person at the console. It is not supported unattended.

   The wizard does not work on a secondary by itself. It writes to the `serverconf` database in steps that the primary
   already did, and the database of a secondary is a read-only copy. The steps fail with `cannot execute ... in a
   read-only transaction` or `cannot execute LOCK TABLE during recovery`.
   1. Put the installer in `/opt/xroad-installer`, with the offline route of
      [Upgrade with the wizard](../ig-ss_x-road_v8_security_server_upgrade_guide.md#upgrade-with-the-wizard). You need the
      task scripts of the installer in later steps.
   2. Write the OpenBao environment file with the local database `127.0.0.1:5432`, as in sub-step 2 of step 4. This
      applies to RHEL and to Ubuntu.
   3. Pre-seed the URLs of the `ds-control-plane` and `ds-identity-hub` databases at `127.0.0.1:5432`. Without them,
      the packages try to create these local databases in the instance of the replicated `serverconf` database. This
      instance is read-only, so the package scripts fail. The wizard keeps the lines that start with `xroad.db.`:
      ```bash
      sudo crudini --set /etc/xroad/db.properties '' xroad.db.ds-control-plane.hibernate.connection.url jdbc:postgresql://127.0.0.1:5432/ds-control-plane
      sudo crudini --set /etc/xroad/db.properties '' xroad.db.ds-identity-hub.hibernate.connection.url jdbc:postgresql://127.0.0.1:5432/ds-identity-hub
      ```
      Phase 2 discards these local databases.
   4. Run the upgrade wizard as in sub-step 3 of step 4. When it asks for the keystore password of ACME, you may leave
      it empty on a secondary. The wizard stops at the step that removes duplicate identifiers in the `serverconf`
      database, with the error `cannot execute LOCK TABLE during recovery`. At this point the X-Road services are
      stopped, the X-Road 8 repository is active, and `/etc/xroad/db.properties` is in the X-Road 8 format. Do not run
      the wizard again now: it starts at the same step and fails again.
   5. Run the package task of the installer. Set `XROAD_SS_PACKAGE` to the same value as in the configuration file of
      the wizard, by default `xroad-connector`. The task adds the country package of the node itself:
      ```bash
      sudo env XROAD_SS_PACKAGE=xroad-connector bash /opt/xroad-installer/tasks/migration/upgrade_packages.sh
      ```
      On a secondary the package scripts skip the setup of the `serverconf` database. The output has the line
      `Skipping database setup on cluster secondary node`.
   6. Mark the package step of the wizard as done:
      ```bash
      sudo touch /var/lib/xroad-upgrade/phase-packages.done
      ```
   7. Set the database dialect of X-Road 8. The skipped setup left the dialect of X-Road 7, and the proxy and the
      admin service fail at start with `ClassNotFoundException: ee.ria.xroad.common.db.CustomPostgreSQLDialect`. The
      primary has the same value:
      ```bash
      sudo crudini --set /etc/xroad/db.properties '' xroad.db.serverconf.hibernate.dialect org.hibernate.dialect.PostgreSQLDialect
      ```
   8. Mark the steps that write a row which the primary already wrote: the configuration anchor, the migration of
      `local.ini` and the question about strict identifier checks:
      ```bash
      sudo touch /var/lib/xroad-upgrade/step-configuration-anchor.done \
                 /var/lib/xroad-upgrade/step-ini-to-db-local.done \
                 /var/lib/xroad-upgrade/step-strict-identifier-checks-prompt.done
      ```
   9. Run the wizard again. It resumes after the package step. The step `signer-token-pins` fails after it stored the
      token PIN in the local OpenBao: `Failed to save configuration property xroad.signer.autologin.enabled`, with
      `cannot execute INSERT in a read-only transaction`. The primary already wrote this row, so mark the step as done
      and run the wizard again:
      ```bash
      sudo touch /var/lib/xroad-upgrade/step-signer-token-pins.done
      ```
      Another step can fail the same way, for example `signer-devices` (a `devices.ini` with an HSM),
      `properties-to-db-ssl`, `file-to-db-acme` and `file-to-db-mail`. The log of the wizard has a line
      `Sentinel written: /var/lib/xroad-upgrade/step-<id>.done` for each finished step, and the failed step has none.
      Mark a further step as done only when its error is `read-only transaction`, with the same command and the id of
      that step, and run the wizard again. A step with another error is not to be marked: see the fallback below. Never
      write `SUCCESS` into a sentinel. The cleanup of the wizard then believes that the PIN was stored, and it deletes
      the PIN files of a node where nothing proves that.

   The wizard ends with `X-Road 8.0 upgrade completed successfully!` and the warning that it kept `/etc/xroad/autologin`.
   Check the node as in step 10.

   **Experimental.** Fallback: if a step stops with another error, rebuild the secondary as a fresh X-Road 8 node
   after the primary is converted in phase 2. Follow [3.3 A secondary](#33-a-secondary), with the copy of the
   database properties lines from the primary. The local message log of the node is lost. Keep the `messagelog` dump of
   step 7 of [7.1.1](#711-before-you-start) if you need the records.
10. Check the secondary as in step 5. The wizard keeps `/etc/xroad/autologin` on a secondary, because the step
    `signer-token-pins` has no record of success. Check that the token is logged in, then delete the file:
    ```bash
    sudo rm /etc/xroad/autologin
    ```

When all nodes are upgraded, the cluster is on X-Road 8 with the X-Road 7 layout: the `serverconf` database is replicated
from the primary, and every node has its own OpenBao.

#### 7.1.3 Phase 2: convert the nodes to the shared database and OpenBao

Convert the primary first, then each secondary, one at a time. The other nodes keep serving while a node is converted.

Phase 2 moves the databases `serverconf`, `ds-control-plane` and `ds-identity-hub` and all secrets to the shared servers.
The message log stays local: every node keeps its message log database `messagelog` in its local PostgreSQL server.
Keep the local PostgreSQL cluster of the message log (port `5432`) running.

Before you convert the first node, check `show max_connections;` on the shared server, see
[3.1 Prerequisites](#31-prerequisites). With the default value 100, `xroad-proxy-ui-api` of a node fails with
`SQLState 53300` while the proxy still reports ready.

In the commands, replace:

* `<shared>` with the address of the shared PostgreSQL server;
* `<superuser>` with the superuser of the shared PostgreSQL server.

Give the credentials of the superuser to `psql` with a `~/.pgpass` file, not on the command line.

**Convert the primary**

1. Switch the primary to maintenance mode. Wait until it has no connections to port 5500, as in step 3 of phase 1.
2. Stop the X-Road services. Do not stop the local OpenBao, because step 6 reads the secrets from it:
   ```bash
   sudo systemctl stop <services>
   ```
3. Find the port of each of the databases `serverconf`, `ds-control-plane` and `ds-identity-hub` in its connection
   URL. The primary uses only the instance that this URL names. Do this also when you wrote the OpenBao environment
   file in step 4 of [7.1.2](#712-phase-1-upgrade-every-node-on-the-old-layout): the `ds-control-plane` and
   `ds-identity-hub` databases of the primary can be on port 5433, see step 3 of [7.1.1](#711-before-you-start). Do
   this step before step 8, because step 8 changes the URLs:
   ```bash
   sudo grep -oE '^xroad\.db\.(serverconf|ds-control-plane|ds-identity-hub)\.hibernate\.connection\.url *= *jdbc:postgresql://[^/]*' /etc/xroad/db.properties
   ```
   If a database has no line, stop. The port is the number after the host. A URL without a port means port 5432. Use
   these ports in place of `<serverconf-port>`, `<ds-control-plane-port>` and `<ds-identity-hub-port>` in this step and
   in step 4.

   **Experimental.** Make sure that each database is in the instance of its URL:
   ```bash
   sudo -u postgres psql -p 5433 -Atc 'select datname from pg_database'
   sudo -u postgres psql -p 5432 -Atc 'select datname from pg_database'
   ```
   If the instance of the URL does not list the database, stop. A database with the same name in the other instance is
   an old copy: do not copy it. For example, an X-Road 7 cluster can leave an old `serverconf` database on port 5432. A
   `pg_dump` on a wrong port fails, but the pipe to `psql` hides the error.

   Create the roles of the three databases on the shared server, with the passwords that they have on the primary. The
   password hashes go through the pipe and are not printed:
   ```bash
   { sudo -u postgres pg_dumpall -p <serverconf-port> --roles-only | grep -E '^(CREATE|ALTER) ROLE "?(serverconf|serverconf_admin)"?[ ;]'
     sudo -u postgres pg_dumpall -p <ds-control-plane-port> --roles-only | grep -E '^(CREATE|ALTER) ROLE "?(ds-control-plane|ds-control-plane_admin)"?[ ;]'
     sudo -u postgres pg_dumpall -p <ds-identity-hub-port> --roles-only | grep -E '^(CREATE|ALTER) ROLE "?(ds-identity-hub|ds-identity-hub_admin)"?[ ;]'
   } | psql -h <shared> -U <superuser> -d postgres -v ON_ERROR_STOP=1
   ```
4. Copy the three databases to the shared server. The superuser of the shared server must be allowed to create databases:
   ```bash
   sudo -u postgres pg_dump -p <serverconf-port> -C serverconf | psql -h <shared> -U <superuser> -d postgres -v ON_ERROR_STOP=1 -q -f -
   sudo -u postgres pg_dump -p <ds-control-plane-port> -C ds-control-plane | psql -h <shared> -U <superuser> -d postgres -v ON_ERROR_STOP=1 -q -f -
   sudo -u postgres pg_dump -p <ds-identity-hub-port> -C ds-identity-hub | psql -h <shared> -U <superuser> -d postgres -v ON_ERROR_STOP=1 -q -f -
   ```
5. Trust the CA of the shared OpenBao: step 1 of [4.2](#42-connect-a-node-to-the-remote-openbao). The next step connects
   to the shared OpenBao over TLS.
6. Copy the secrets of the primary to the shared OpenBao, as described in [4.3](#43-copy-the-secrets-of-the-primary).
   Copy all paths, including everything under `message-log/` and `acme/`. A node that was upgraded in phase 1
   can hold the message log encryption keys, the archive PGP keys and the ACME account keys in its OpenBao.
7. Connect the primary to the shared OpenBao: steps 2 to 4 of [4.2](#42-connect-a-node-to-the-remote-openbao).
8. Point the database URLs to the shared server. Keep the URL of the `messagelog` database as it is:
   ```bash
   sudo cp -a /etc/xroad/db.properties /etc/xroad/db.properties.before-shared
   sudo sed -i -E 's#^(xroad\.db\.(serverconf|ds-control-plane|ds-identity-hub)\.hibernate\.connection\.url *= *jdbc:postgresql://)[^/]+/#\1<shared>:5432/#' /etc/xroad/db.properties
   ```
   The command writes one host and port. If the nodes reach the database through a multi-host JDBC URL (see
   [3.1 Prerequisites](#31-prerequisites)), write that URL in the three properties instead.
9. If the query of step 3 found the database `openbao` on port 5433, it cannot be reached when the instance stops. The
   backup of the node then fails, because it dumps the OpenBao database as long as `/etc/openbao` exists. Decide on a
   remedy before you stop the instance, see [6.4 Known limitations](#64-known-limitations).

   Stop the local `serverconf` PostgreSQL cluster of X-Road 7 (port `5433`), and keep it from starting again. On Ubuntu,
   for PostgreSQL 16:
   ```bash
   sudo systemctl stop postgresql@16-serverconf
   echo manual | sudo tee /etc/postgresql/16/serverconf/start.conf
   ```
   On RHEL, stop and disable the service `postgresql-serverconf`. On both platforms, the cluster on port `5432` stays,
   because it holds the message log.
10. Start the services:
    ```bash
    sudo systemctl start <services>
    ```
11. Wait until `/q/health/ready` returns `HTTP 200`. Maintenance mode is off after the start.
12. Enroll the certificate `tls/ds-https` as described at the end of [4.3](#43-copy-the-secrets-of-the-primary).
13. Add the primary to the load balancer rules of the ports 7183, 7185 and 8183.

**Convert each secondary**

Start with the first secondary only after the primary is ready, because the primary now holds the shared secrets.

1. Switch the secondary to maintenance mode. Wait until it has no connections to port 5500.
2. Stop the X-Road services:
   ```bash
   sudo systemctl stop <services>
   ```
3. **Experimental.** Steps 3, 4, 6 and 7 copy the database credentials of the primary to the secondary by hand. On the
   primary, as root, read the lines and keys of step 12 of [3.2 The primary](#32-the-primary). The primary now points to
   the shared server, so the lines name the shared server.
4. Move the lines and keys to the secondary over a secure channel. They hold passwords in clear text.
5. On the secondary, back up the two properties files:
   ```bash
   sudo cp -a /etc/xroad/db.properties /etc/xroad/db.properties.before-shared
   root_props=/etc/xroad.properties; [ -f /etc/xroad/xroad.properties ] && root_props=/etc/xroad/xroad.properties
   sudo cp -a "$root_props" "$root_props.before-shared"
   ```
6. **Experimental.** On the secondary, replace or add the database credentials of the node with the lines and keys of
   the primary. Do not put them on a command line, because the passwords would be visible in the process list. Use an
   editor.
   1. In `/etc/xroad/db.properties`, delete every line that starts with `xroad.db.serverconf.`,
      `xroad.db.ds-control-plane.` or `xroad.db.ds-identity-hub.`. Add the lines of the primary. Keep the lines of the
      `messagelog` database of this node. Mode 640, owner and group `xroad:xroad`.
   2. In the root properties file (`/etc/xroad/xroad.properties` if it exists, else `/etc/xroad.properties`), replace
      or add the keys `serverconf.database.admin_user` and `serverconf.database.admin_password`, and the same two keys
      for `ds-control-plane` and `ds-identity-hub`, with the keys of the primary. Mode 600, owner and group `root:root`.
   3. Check the owner and the mode of both files after the edit:
      ```bash
      root_props=/etc/xroad.properties; [ -f /etc/xroad/xroad.properties ] && root_props=/etc/xroad/xroad.properties
      sudo stat -c '%U:%G %a %n' /etc/xroad/db.properties "$root_props"
      ```
   4. Test the login with `psql`. For each of the databases `serverconf`, `ds-control-plane` and `ds-identity-hub`, log
      in once as the admin user and once as the database user of the copied lines. Use the option `-W`, so that you
      type the password at the prompt and it is not on the command line. Set the libpq settings that the shared server
      needs (for example `PGSSLMODE=require`) in the environment:
      ```bash
      psql -h <shared> -p 5432 -U <user> -W -c 'select 1' <database>
      ```
      If a login fails, correct the copied lines before you go on.
7. Delete every transfer copy of the copied lines: the files and the editor backup and swap files on the primary, on the
   secondary and on any host that carried them. The lines in the two properties files of the secondary stay. The URL of
   the `messagelog` database and its credentials stay as they are.
8. Make sure that you have the backup of this node from step 7 of [7.1.1](#711-before-you-start). It holds the message log
   keystore and `/etc/xroad/gpghome`, if the node has it, from before the upgrade. The next step drops the data in the
   local OpenBao.
9. Connect the secondary to the shared OpenBao with its own token: steps 1 to 4 of
   [4.2](#42-connect-a-node-to-the-remote-openbao). Do not copy the secrets again.
   * The step drops the data in the local OpenBao of the secondary. This includes the message log encryption key and
     the archive PGP keys that the local OpenBao held.
   * From now on the node uses the secrets of the primary: its TLS keys, the token PIN and the agreement token signing
     key.
   * If the node has its own `/etc/xroad/gpghome` (step 7 of [7.1.1](#711-before-you-start)), it keeps it.
   * The node can read the message log records in its local database with the key of the primary, because the keystores
     are the same (step 5 of [7.1.1](#711-before-you-start)). Records that another key of the keystore encrypted stay
     unreadable.
10. Stop the local `serverconf` PostgreSQL cluster (the replica on port `5433`), as in step 9 of the primary.
11. Start the services:
    ```bash
    sudo systemctl start <services>
    ```
12. Wait until `/q/health/ready` returns `HTTP 200`.
13. Add the secondary to the load balancer rules of the ports 7183, 7185 and 8183.

When all nodes are converted, run the checks of [6. Verifying the setup](#6-verifying-the-setup). The old local
`serverconf` databases, an old X-Road 7 `serverconf` database on port 5432 if there is one, and the databases
`ds-control-plane` and `ds-identity-hub` on the nodes are not used any more.
Keep them until you are sure that the cluster works, then remove them. Keep the `openbao` database: the backup of the
node dumps it while `/etc/openbao` exists. If the `openbao` database of the primary is in the stopped instance on port
5433, keep that instance and its database until you have made the dump of the first remedy in
[6.4 Known limitations](#64-known-limitations).

#### 7.1.4 Retire the X-Road 7 replication and file synchronization

After all nodes are converted:

1. On every secondary, stop and disable the file synchronization, and remove its units and the flag:
   ```bash
   sudo systemctl disable --now xroad-sync.timer xroad-sync.service
   sudo rm /etc/systemd/system/xroad-sync.timer /etc/systemd/system/xroad-sync.service /etc/logrotate.d/xroad-slave-sync
   sudo systemctl daemon-reload
   sudo systemctl reset-failed xroad-sync.service
   sudo rm -f /var/tmp/xroad/sync-disabled
   ```
   If `reset-failed` reports that the unit is not loaded, the unit was not in the failed state, and you can ignore the
   message.
2. Optional: remove the user `xroad-slave` and its `authorized_keys` file on the primary. They are not needed any more.
3. The file synchronization copied the files under `/etc/xroad` that were not excluded. X-Road 8 does not copy any file
   between nodes. If you have custom files under `/etc/xroad`, copy them by hand to every node.

### 7.2 Upgrading from one X-Road 8 release to a later one

**Experimental.** The procedure in this section is a workaround. It was not run, because there is no later X-Road 8
release yet. It is not supported for production use, see [6.4 Known limitations](#64-known-limitations).

All nodes share one database. The upgrade of the primary changes its schema, and a node that still runs the old release
reads the new schema. So the procedure stops the secondaries before it upgrades the primary.

#### 7.2.1 Default procedure with a short outage

1. On Ubuntu, check the installer answer for the database host on every node, before you upgrade any node. Each package
   upgrade runs the database setup again, and the answer beats the host and port of the stored serverconf URL, see
   step 3 of [7.1.1](#711-before-you-start). The answer must be empty or equal to the host and port of the stored
   serverconf URL:
   ```bash
   sudo debconf-show xroad-proxy | grep xroad-common/database-host
   sudo crudini --get /etc/xroad/db.properties '' xroad.db.serverconf.hibernate.connection.url
   ```
   If the answer is neither, set it to the empty value, or to `<shared>:5432`. Do not use `dpkg-reconfigure`:
   ```bash
   echo "xroad-common xroad-common/database-host string" | sudo debconf-set-selections
   ```
   For `<shared>:5432`, write it after `string`. On RHEL the package gets no answer, so there is nothing to check.
2. Remove the secondaries from the load balancer, and stop their X-Road services:
   ```bash
   sudo systemctl stop <services>
   ```
   Removing a secondary from the load balancer is not enough: a running secondary would read the schema that the
   upgrade of the primary changes.
3. Upgrade the packages of the primary to the new release. The cluster is down while the primary is upgraded. A package
   upgrade may undo the masking of the local OpenBao units, see [4.4 Accepted costs](#44-accepted-costs). After the
   upgrade, check the units. Both commands must print `masked`. If a unit is not masked, mask it again as in step 4 of
   [4.2](#42-connect-a-node-to-the-remote-openbao):
   ```bash
   systemctl is-enabled openbao.service
   systemctl is-enabled xroad-secret-store-local.service
   ```
   Start the services of the primary, if the upgrade did not start them, and wait until `/q/health/ready` returns
   `HTTP 200`.
4. Upgrade each secondary, one at a time: upgrade the packages, check the masked units as in step 3, start the
   services, wait until `/q/health/ready` returns `HTTP 200`, and add the node back to the load balancer.
