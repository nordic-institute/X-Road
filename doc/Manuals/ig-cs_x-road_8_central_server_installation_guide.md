# X-Road 8: Central Server Installation Guide <!-- omit in toc -->

Version: 1.10
Doc. ID: IG-CS-8

---

## Version history <!-- omit in toc -->
| Date       | Version | Description                                                                                                                                                                                                                  | Author            |
|------------|---------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------|
| 07.10.2025 | 1.0     | Initial version                                                                                                                                                                                                              | Justas Samuolis   |
| 11.11.2026 | 1.1     | Document the TLS certificate names, the per-node rows, the node name check, the default node name, the shared rows of a standalone server and the signer rows                                                                | Ričardas Bučiūnas |
| 12.11.2026 | 1.2     | Describe the root token file that every node of a cluster keeps                                                                                                                                                              | Ričardas Bučiūnas |
| 17.11.2026 | 1.3     | Document the ports between the nodes of a cluster and the OpenBao configuration files                                                                                                                                        | Ričardas Bučiūnas |
| 18.11.2026 | 1.4     | Correct the introduction and the line breaks of the OpenBao configuration files                                                                                                                                              | Ričardas Bučiūnas |
| 20.11.2026 | 1.5     | Use the term cluster bundle for the archive that a joining node imports                                                                                                                                                      | Ričardas Bučiūnas |
| 23.11.2026 | 1.6     | Document the Issuer Service health endpoint and correct the description of port 6181                                                                                                                                         | Ričardas Bučiūnas |
| 26.11.2026 | 1.7     | Update network diagram and port listings, add the table of network interface ports                                                                                                                                           | Petteri Kivimäki  |
| 27.11.2026 | 1.8     | Add the annex on the remote and shared database: write address, PostgreSQL 15 or newer, database master user attributes, the role ds-issuer-service and the preconfiguration of the packages, including the database address | Ričardas Bučiūnas |
| 03.12.2026 | 1.9     | Add system DID registration request                                                                                                                                                                                          | Petteri Kivimäki  |
| 08.12.2026 | 1.10    | Raise the recommended RAM to 4 GB, describe the disabled configuration client and the Issuer Service unit, add the remote database package and the upgrade guide, correct the database properties and references, add the initial configuration, the installation error handling and the manual database migrations in place of the references to the X-Road 7 guide | Justas Samuolis   |

## Table of Contents <!-- omit in toc -->

<!-- toc -->
<!-- vim-markdown-toc GFM -->

- [License](#license)
- [1. Introduction](#1-introduction)
  - [1.1 Target Audience](#11-target-audience)
  - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
  - [1.3 References](#13-references)
- [2. Installation](#2-installation)
  - [2.1 Prerequisites to Installation](#21-prerequisites-to-installation)
  - [2.2 Reference Data](#22-reference-data)
    - [2.2.1 Network Diagram](#221-network-diagram)
    - [2.2.2 Issuer Service health endpoint](#222-issuer-service-health-endpoint)
  - [2.3 Requirements to the Central Server](#23-requirements-to-the-central-server)
  - [2.4 Preparing OS](#24-preparing-os)
  - [2.5 Setup Package Repositories](#25-setup-package-repositories)
  - [2.6 Package Installation](#26-package-installation)
    - [2.6.1 Configuring TLS Certificates](#261-configuring-tls-certificates-for-global-configuration-distribution)
    - [2.6.2 Provisioning TLS Certificates for management services and user interface](#262-provisioning-tls-certificates-for-management-services-and-user-interface)
    - [2.6.3 Provisioning TLS Certificates for gRPC services](#263-provisioning-tls-certificates-for-grpc-services)
    - [2.6.4 Node name](#264-node-name)
  - [2.7 Pre-configuration for Registration Web Service](#27-pre-configuration-for-registration-web-service)
  - [2.8 Pre-configuration for Management Web Service](#28-pre-configuration-for-management-web-service)
  - [2.9 Post-Installation Checks](#29-post-installation-checks)
- [3 Initial Configuration](#3-initial-configuration)
  - [3.1 Reference Data](#31-reference-data)
  - [3.2 Initializing the Central Server](#32-initializing-the-central-server)
  - [3.3 Configuring the Central Server and the Management Services' Security Server](#33-configuring-the-central-server-and-the-management-services-security-server)
  - [3.4 Backup Encryption Configuration](#34-backup-encryption-configuration)
- [4 Installation Error Handling](#4-installation-error-handling)
  - [4.1 Cannot Set LC_ALL to Default Locale](#41-cannot-set-lc_all-to-default-locale)
  - [4.2 The Database Cannot Be Reached](#42-the-database-cannot-be-reached)
  - [4.3 The Database Cannot Be Created](#43-the-database-cannot-be-created)
  - [4.4 The Database Migration Fails](#44-the-database-migration-fails)
- [Annex A Central Server Default Database Properties](#annex-a-central-server-default-database-properties)
- [Annex B Database Users](#annex-b-database-users)
- [Annex C `xroad-secret-store-local` default configuration](#annex-c-xroad-secret-store-local-default-configuration)
- [Annex D Remote and Shared Database](#annex-d-remote-and-shared-database)
- [Annex E Run Database Migrations Manually](#annex-e-run-database-migrations-manually)

<!-- vim-markdown-toc -->
<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1. Introduction

### 1.1 Target Audience

The intended audience of this installation guide are the X-Road Central Server administrators responsible for installing and configuring the X-Road Central Server software.
The document is intended for readers with a good knowledge of Linux server management, computer networks, and the X-Road functioning principles.

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_UG-CS" class="anchor"></a>\[UG-CS\] X-Road: Central Server User Guide. Document ID: [UG-CS](ug-cs_x-road_6_central_server_user_guide.md)
2. <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS-8\] X-Road 8: Security Server Installation Guide for Ubuntu. Document ID: [IG-SS-8](ig-ss_x-road_v8_security_server_installation_guide.md)
3. <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road: Security Server User Guide. Document ID: [UG-SS](ug-ss_x-road_6_security_server_user_guide.md)
4. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).
5. <a id="Ref_UG-SYSPAR" class="anchor"></a>\[UG-SYSPAR\] X-Road: System Parameters User Guide. Document ID: [UG-SYSPAR](ug-syspar_x-road_v6_system_parameters.md).
6. <a id="Ref_IG-CS-8-UPGRADE" class="anchor"></a>\[IG-CS-8-UPGRADE\] Central Server Upgrade Guide: X-Road 7.8 to X-Road 8. Document ID: [IG-CS-8-UPGRADE](ig-cs_x-road_v8_central_server_upgrade_guide.md)

## 2. Installation

### 2.1 Prerequisites to Installation

The Central Server software assumes an existing installation of the Ubuntu 24.04 or 26.04 LTS operating system, on an x86-64bit platform. To provide management services, a Security Server is installed alongside the Central Server.

The Central Server’s software can be installed both on physical and virtualized hardware.

This guide describes a new installation. To upgrade a Central Server from X-Road 7.8, see the [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md) \[IG-CS-8-UPGRADE\].

### 2.2 Reference Data

Note: The information in empty cells will be determined at the latest during the server’s installation, by the person performing the installation.

Caution: Data necessary for the functioning of the operating system is not included.

| **Ref** |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | **Explanation**                                                                                                                                                                                                                                                                                 |
|---------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1.0     | Ubuntu 24.04 or 26.04 (x86-64), 4 GB RAM, 3 GB free disk space                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | Minimum requirements                                                                                                                                                                                                                                                                            |
| 1.1     | https://artifactory.niis.org/xroad8-snapshot-deb                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | X-Road package repository                                                                                                                                                                                                                                                                       |
| 1.2     | https://artifactory.niis.org/api/gpg/key/public                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index)      |
| 1.3     | https://pkgs.openbao.org/deb                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | OpenBao package repository                                                                                                                                                                                                                                                                      |
| 1.4     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Account name in the user interface                                                                                                                                                                                                                                                              |
| 1.5     | TCP 4001 service for authentication certificate and system DID registration<br>TCP 80 distribution of the global configuration, ACME challenge requests<br>TCP 443 distribution of the global configuration<br>TCP 6183, 6185, 6187 Issuer Service DID document, credential issuance and credential status lists                                                                                                                                                                                                                                                                                                    | Ports for inbound connections (from the external network to the Central Server)                                                                                                                                                                                                                 |
| 1.5.1   | TCP 4002 management services                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | Port for inbound connections from the management Security Server                                                                                                                                                                                                                                |
| 1.6     | TCP 80, 443 software updates<br>TCP 80, 443 communication with ACME servers<br>TCP 7183, 7185 DID documents and credentials API of the Security Servers (defaults shown)                                                                                                                                                                                                                                                                                                                                                                                                                                            | Ports for outbound connections (from the Central Server to the external network)                                                                                                                                                                                                                |
| 1.7     | TCP 80, 443 distribution of the global configuration to the management and monitoring Security Servers<br>TCP 4000 user interface and management REST API<br>TCP 4001 authentication certificate and system DID registration requests from the management and monitoring Security Servers<br>TCP 4002 management service requests (HTTPS) from the management Security Server<br>TCP 6183, 6185, 6187 Issuer Service, used by the management and monitoring Security Servers<br>TCP 7183, 7185 outbound to the DID documents and credentials API of the management and monitoring Security Servers (defaults shown) | Internal network ports: inbound connections to the Central Server from the internal network, and outbound connections to the management and monitoring Security Servers                                                                                                                         |
| 1.7.1   | TCP 8200 OpenBao API between the Central Server nodes of a cluster<br>TCP 8201 OpenBao cluster traffic between the Central Server nodes of a cluster                                                                                                                                                                                                                                                                                                                                                                                                                                                                | Ports for connections between the nodes of a cluster                                                                                                                                                                                                                                            |
| 1.8     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Central Server internal IP address(es) and hostname(s)                                                                                                                                                                                                                                          |
| 1.9     |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Central Server public IP address, NAT address                                                                                                                                                                                                                                                   |
| 1.10    | <by default, the server’s host name is the common name and its IP addresses and names are the alternative names; the installation asks for them>                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | Information about the user interface TLS certificate                                                                                                                                                                                                                                            |
| 1.11    | <by default, the server’s host name is the common name and its IP addresses and names are the alternative names; the installation asks for them>                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | Information about the services TLS certificate                                                                                                                                                                                                                                                  |
| 1.12    | <by default, the server’s IP addresses and names are added to the certificate’s Distinguished Name (DN) field>                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | Information about the global configuration TLS certificate                                                                                                                                                                                                                                      |

It is strongly recommended to protect the Central Server from unwanted access using a firewall (hardware or software based). The firewall can be applied to both incoming and outgoing connections depending on the security requirements of the environment where the Central Server is deployed. It is recommended to allow incoming traffic to specific ports only from explicitly defined sources using IP filtering. **Special attention should be paid with the firewall configuration since incorrect configuration may leave the Central Server vulnerable to exploits and attacks.**

#### 2.2.1 Network Diagram

The network diagram below provides an example of a basic Central Server setup.

![network diagram](img/ig-cs_network_diagram_v8.svg)

The table below lists the required connections between different components. Please note that required connections between Security Servers and trust services (OCSP service, time-stamping service) have been omitted from the diagram and the table below. Their configuration is described in [IG-SS-8](#Ref_IG-SS).

| **Connection Type** | **Source**                        | **Target**                    | **Target Ports**             | **Protocol** | **Note**                                                                                                                                                                                        |
|---------------------|-----------------------------------|-------------------------------|------------------------------|--------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Out                 | Monitoring Security Server        | X-Road Member Security Server | 5500, 5577, 7183, 7185, 8183 | tcp          | Operational and environmental monitoring data collection                                                                                                                                        |
| Out                 | Management Security Server        | X-Road Member Security Server | 7183, 7185, 8183             | tcp          | Security Server DID documents, credentials API, DSP endpoint                                                                                                                                    |
| Out                 | Central Server                    | Security Server               | 7183, 7185                   | tcp          | Security Server DID documents, credentials API. The DID port (7183) is chosen at each Security Server's installation (default shown)                                                            |
| Out                 | Central Server                    | ACME Server                   | 80, 443                      | tcp          | Ordering TLS certificates with ACME                                                                                                                                                             |
| In                  | X-Road Member Security Server     | Central Server                | 80, 443                      | tcp          | Global configuration distribution                                                                                                                                                               |
| In                  | X-Road Member Security Server     | Central Server                | 4001                         | tcp          | Authentication certificate and system DID registration requests from X-Road Members' Security Servers                                                                                           |
| In                  | Management Security Server        | Central Server                | 80, 443, 4001, 4002          | tcp          | Source in the internal network. Management service requests from Management Security Server. Global configuration distribution. Authentication certificate and system DID registration requests |
| In                  | Monitoring Security Server        | Central Server                | 80, 443, 4001                | tcp          | Source in the internal network. Global configuration distribution. Authentication certificate and system DID registration requests                                                              |
| In                  | Security Server                   | Central Server                | 6183, 6185, 6187             | tcp          | Issuer Service DID document, credential issuance and credential status lists                                                                                                                    |
| In                  | ACME Server                       | Central Server                | 80                           | tcp          | ACME challenge requests                                                                                                                                                                         |
| In                  | X-Road Member Security Server     | Management Security Server    | 5500, 5577, 7183, 7185, 8183 | tcp          | Management service requests from X-Road Members' Security Servers                                                                                                                               |
| In                  | X-Road Member Security Server     | Monitoring Security Server    | 7183, 7185, 8183             | tcp          | Security Server DID documents, credentials API, DSP endpoint                                                                                                                                    |
| In                  | Central Monitoring Client         | Monitoring Security Server    | 8080, 8443                   | tcp          | Source in the internal network                                                                                                                                                                  |
| In                  | Admin, management REST API client | Central Server                | 4000                         | tcp          | Source in the internal network                                                                                                                                                                  |
| In                  | Admin                             | Management Security Server    | 4000                         | tcp          | Source in the internal network                                                                                                                                                                  |
| In                  | Admin                             | Monitoring Security Server    | 4000                         | tcp          | Source in the internal network                                                                                                                                                                  |
| In                  | Central Server node               | Central Server node           | 8200                | tcp          | OpenBao API between the nodes of a cluster, see the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster)             |
| In                  | Central Server node               | Central Server node           | 8201                | tcp          | OpenBao cluster traffic between the nodes of a cluster (request forwarding)                                                                                                                     |

The table below lists the open ports for Central Server components, and explains how each port is used. Open these ports in the firewall only to the sources listed in the table above.

| **Component**                  | **Ports** | **Protocol** | **Note**                                                                                                                                       |
|--------------------------------|-----------|--------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| Global configuration (nginx)   | 80        | tcp          | Serves the global configuration to Security Servers over HTTP, and forwards ACME challenge requests from the ACME server to the admin service. |
| Global configuration (nginx)   | 443       | tcp          | Serves the global configuration to Security Servers over HTTPS.                                                                                |
| Admin service                  | 4000      | tcp          | User interface and management REST API. Internal network only.                                                                                 |
| Registration Service           | 4001      | tcp          | Receives authentication certificate and system DID registration requests from Security Servers.                                                |
| Management Service             | 4002      | tcp          | Receives management service requests from the management Security Server. Do not open it to other Security Servers. Internal network only.     |
| Issuer Service                 | 6183      | tcp          | Serves the Issuer Service's DID document, which Security Servers fetch to verify the signatures on membership credentials.                     |
| Issuer Service                 | 6185      | tcp          | Receives membership credential requests from Security Servers.                                                                                 |
| Issuer Service                 | 6187      | tcp          | Serves the credential status lists, which Security Servers check to see whether a membership credential has been revoked.                      |

The table below lists the open ports for Central Server components utilizing the _loopback_ interface. A loopback interface is a virtual network interface on a computer, facilitating self-communication for processes and applications. This enables local communication and the ports must be accessible locally. The OpenBao ports are the exception on a node of a cluster: besides the loopback interface, they also listen on the address of the node, and the port 8201 carries the cluster traffic (see the table above).

| **Component**        | **Ports** | **Protocol** | **Note**                                                   |
|----------------------|-----------|--------------|------------------------------------------------------------|
| Admin service        | 5987      | tcp          | ACME challenge responses, reached through nginx on port 80 |
| Issuer Service       | 6181      | tcp          | EDC default API (HTTPS). It is closed while no certificate is served. Do not use it as a load balancer probe |
| Issuer Service       | 6189      | tcp          | Health endpoint (plain HTTP), loopback by default                                                            |
| Issuer Service       | 5460      | tcp          | gRPC from the Central Server admin service                                                                   |
| PostgreSQL database  | 5432      | tcp          | Default PostgreSQL database port                                                                             |
| Signer               | 5560      | tcp          | Signer gRPC port                                                                                             |
| Audit log            | 514       | udp          |                                                                                                              |
| Secret Store         | 8200      | tcp          | Local Secret Store (OpenBao) port. A node of a cluster also listens on its node address                      |
| Secret Store         | 8201      | tcp          | OpenBao cluster port. OpenBao opens it next to port 8200, also on a standalone Central Server                |

The Issuer Service's public ports (6183, 6185, 6187) listen on the interface set by the
`xroad.dataspace.issuer.listen-address` property. The default is `0.0.0.0`; it and `::` both
listen on every interface, IPv4 and IPv6. Port 6181 always listens on 127.0.0.1 and the
property does not change it. Set a shared value, used by every node without its own value,
with:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.dataspace.issuer.listen-address <address>
```

Set a value for one node of a cluster instead with:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes --node <node> -- xroad.dataspace.issuer.listen-address <address>
```

On a single node with no node name configured, the node is `node_0`. The Issuer Service reads
the property once at startup, so restart it after a change:

```bash
sudo systemctl restart xroad-ds-issuer-service
```

**Caution:** a value other than `0.0.0.0`, `::` or a loopback address takes these ports off
loopback too, because the service then listens only on the interface named, and it can break a
haproxy backend that reaches these ports on loopback. The property has no validator: a mistyped
address does not fail the command that sets it, and shows up only as a bind failure when the
Issuer Service next starts.

#### 2.2.2 Issuer Service health endpoint

Each Issuer Service serves a read-only health endpoint in plain HTTP, without authentication.
The `xroad.dataspace.issuer.health-check-listen-address` property sets the interface. The
default is `127.0.0.1`. The `xroad.dataspace.issuer.health-check-port` property sets the port.
The default is `6189`. With the defaults, the endpoint is reachable only from the node itself.
To let a load balancer probe the node, set the address to one that the load balancer can reach.
Then allow the load balancer to connect to the port in the firewall.

Set a shared value, used by every node without its own value, with:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.dataspace.issuer.health-check-listen-address <address>
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.dataspace.issuer.health-check-port <port>
```

Set a value for one node of a cluster instead with:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes --node <node> -- xroad.dataspace.issuer.health-check-listen-address <address>
sudo /usr/share/xroad/scripts/db_property.sh set --yes --node <node> -- xroad.dataspace.issuer.health-check-port <port>
```

The Issuer Service reads both properties once at startup, so restart it after a change:

```bash
sudo systemctl restart xroad-ds-issuer-service
```

**Caution:** the properties have no validator. A bad value does not fail the command that sets
it. Bad values are a mistyped address, an address that is not on the node, and a port that
another process uses. A bad value shows up as a bind failure when the Issuer Service next
starts. Then the whole Issuer Service stops, including the DID document and the credential
issuance.

Use these two paths:

| **Path**          | **Use**             | **Answers UP when**                                                                                         |
|-------------------|---------------------|-------------------------------------------------------------------------------------------------------------|
| `/q/health/ready` | Load balancer probe | The Central Server database is reachable, and the public ports serve a TLS certificate that has not expired |
| `/q/health/live`  | Process check       | The Issuer Service process responds                                                                         |

The load balancer checks the HTTP status code of the answer. Each path answers HTTP 200 when
the answer is UP, and HTTP 503 when the answer is DOWN. This command, run on the node, prints
the status code of the readiness path:

```bash
curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:6189/q/health/ready
```

If you changed the address or the port, use the new values in the URL.

The body of the answer is JSON. The `status` field holds the overall answer, `UP` or `DOWN`.
The `checks` array holds the checks behind it. For `/q/health/ready`, the check named
`EDC_READINESS_CHECK` has a `data` object only when it is `DOWN`. That object has one field for
each component that fails, `database` or `dataspace-tls`, with a short cause.

The secret store (OpenBao) is not part of the readiness check. A short OpenBao outage keeps the
nodes in rotation. A database outage or an OpenBao outage never makes `/q/health/live` answer
DOWN.

The port refuses connections while the Issuer Service starts, and when it fails to start. A load
balancer reads this as down, which is correct.

To take a node out of rotation, disable it at the load balancer, or stop the service:

```bash
sudo systemctl stop xroad-ds-issuer-service
```

The Issuer Service has no maintenance mode. If the Java process runs out of memory, it exits
and systemd restarts it.

### 2.3 Requirements to the Central Server

Minimum recommended hardware parameters:
- the server hardware (motherboard, CPU, network interface cards, storage system) must be supported by Ubuntu in general;
- a 64-bit dual-core Intel, AMD or compatible CPU;
- 4 GB RAM;
- 100 Mbps network interface card.

Requirements for software and settings:
- an installed and configured Ubuntu 24.04 or 26.04 LTS x86-64 operating system;
- the necessary connections are allowed in the firewall (reference data: 1.5; 1.5.1; 1.6; 1.7; 1.7.1),
- if the Central Server has a private IP address, a corresponding NAT record must be created in the firewall (reference data: 1.9).

### 2.4 Preparing OS

- Add an X-Road system administrator user (reference data: 1.4) whom all roles in the user interface are granted to. 

  Add the new user with the command: `sudo adduser <username>`.

  User roles are discussed in detail in the Central Server User Guide [UG-CS](#Ref_UG-CS), section [2.1 User Roles](ug-cs_x-road_6_central_server_user_guide.md#21-user-roles). Do not use the user name `xroad`, it is reserved for the X-Road system user.

- Ensure that the packages `locales` and `lsb-release` are present
  
  `sudo apt install locales lsb-release`

- Set the operating system locale.

  Add the following line to the file `/etc/environment`: `LC_ALL=en_US.UTF-8`  
  Ensure that the locale is generated: `sudo locale-gen en_US.UTF-8`

### 2.5 Setup Package Repositories

Add the X-Road repository’s signing key to the list of trusted keys (**reference data: 1.2**):
```bash
curl -fsSL https://x-road.eu/gpg/key/public/niis-artifactory-public.gpg | sudo tee /usr/share/keyrings/niis-artifactory-keyring.gpg > /dev/null
```

Add X-Road package repository (**reference data: 1.1**):
```bash
echo "deb [signed-by=/usr/share/keyrings/niis-artifactory-keyring.gpg] https://artifactory.niis.org/xroad8-snapshot-deb $(lsb_release -sc)-current main" | sudo tee /etc/apt/sources.list.d/xroad.list > /dev/null
```

Add OpenBao package repository (**reference data: 1.3**):
```bash
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc | sudo tee /usr/share/keyrings/openbao-keyring.asc > /dev/null
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb/ stable main" | sudo tee /etc/apt/sources.list.d/openbao.list > /dev/null
```

### 2.6 Package Installation

Update package repository metadata:
```bash
sudo apt update
```

Issue the following command to install the Central Server packages:
```bash
sudo apt install xroad-centralserver
```

Upon the first installation of the Central Server software, the system asks for the following information, in this order.

- Database server address. Locally installed database is suggested as default. For a remote or shared database, install the package `xroad-database-remote` before the Central Server packages and enter the write address of the database, see [Annex D Remote and Shared Database](#annex-d-remote-and-shared-database). The package `xroad-secret-store-local` asks this question. The Central Server database and the database of the local OpenBao use the same answer.

- The node name, on the first installation only, and only when `/etc/xroad/conf.d/node.ini` has no node name yet. Leave the answer empty for a standalone Central Server. Enter the name of the node when the server is a node of a high availability cluster. The installation checks the name before it writes anything, and stops with an error when the name does not follow the rule. See [2.6.4 Node name](#264-node-name) for the rule. The preseed key is `xroad-common/node-name`.

- Account name for the user who will be granted the rights to perform all activities in the user interface (reference data: 1.4).

- Whether the database migrations should be skipped and handled manually instead. Usually automatic migrations should be used, but for legacy database support (like BDR1) it's possible to rely on manual operations instead. How to run the database migrations manually is described in [Annex E Run Database Migrations Manually](#annex-e-run-database-migrations-manually).

- Identification of the TLS certificate that is used for securing the HTTPS access point used for global configuration distribution (reference data: 1.8; 1.12). The name and IP addresses detected from the operating system are suggested as default values.

  The certificate owner’s Distinguished Name must be entered in the format: `/CN=server.domain.tld`.
  All IP addresses and domain names in use must be entered as alternative names in the format: `IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld`

- Names of the TLS certificate of the user interface (reference data: 1.10) and of the TLS certificate of the management services (reference data: 1.11). The installation asks the common name and the alternative names of each certificate. The suggested value is the value that this node uses now: its own row in the configuration database, else the shared row. When there is no row, the preseeded answer is suggested, else the name and IP addresses that the installation detects from the operating system.

  Enter the common name as a plain host name or IP address, for example `server.domain.tld`.
  All IP addresses and domain names in use must be entered as alternative names in the format: `IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld`

  The certificate gets exactly the names that are entered. The answers are stored in the configuration database and are used when the services create their keys, see [2.6.2 Provisioning TLS Certificates for management services and user interface](#262-provisioning-tls-certificates-for-management-services-and-user-interface). A key is stored only when it has no row yet, or when the answer differs from the value the node uses now. An unchanged answer writes nothing. A changed answer is stored as a row of the node when `node.ini` has a node name, and as a shared row otherwise. The preseed keys are `xroad-common/admin-subject`, `xroad-common/admin-altsubject`, `xroad-common/service-subject` and `xroad-common/service-altsubject`.

ATTENTION: Security Servers connect to the management services by the Central Server address in the global configuration (reference data: 1.9). A Security Server trusts the exact management services certificate that the Central Server publishes in the global configuration, whatever names the certificate carries, and it does not compare the address with the names in the certificate. The address therefore does not have to be in the certificate. Enter the names that other clients use to reach the node, for example a NAT address or a load balancer name. The names can also be changed after the installation. Follow the procedure in section [2.6.2](#262-provisioning-tls-certificates-for-management-services-and-user-interface).

#### 2.6.1 Configuring TLS Certificates for global configuration distribution

The installation process creates a self-signed TLS certificate for global configuration distribution. However, self-signed certificates are not recommended for production use, and should be substituted with certificate issued by a trusted Certificate Authority (CA).

To configure the Central Server to use a certificate issued by a trusted CA for serving global configurations over HTTPS, replace the existing certificate files (`global-conf.crt`) and its associated private key (`global-conf.key`), located in the `/etc/xroad/ssl/` directory.

Reload the nginx service for the certificate change to take effect.

```bash
systemctl reload nginx
```

#### 2.6.2 Provisioning TLS Certificates for management services and user interface

TLS certificates for the user interface and management services are automatically provisioned at the applications startup, using OpenBao PKI secrets engine (package `xroad-secret-store-local`).

Each node has its own keys. The user interface key is stored at `xrd-secret/tls/admin-service/<node>` and the management services key at `xrd-secret/tls/management-service/<node>`. `<node>` is the node name, see [2.6.4 Node name](#264-node-name).

The names in the certificates are the answers given during the installation, see [2.6 Package Installation](#26-package-installation). The installation detects the suggested names from the host and stores the answers in the configuration database. The services do not detect the host name or the addresses themselves.

The installation detects these names:

- The common name is the fully qualified host name (`hostname -f`). It is the short host name when the fully qualified name is longer than 64 characters.
- The DNS alternative names are the fully qualified and the short host name.
- The IP alternative names are the server's global-scope addresses. Loopback and link-local addresses are left out.

The answers are stored as rows of the node when `node.ini` has a node name, and as shared rows otherwise. A key that has no row uses a default: the common name is the value of the environment variable `XROAD_HOST`, or `localhost` when it is not set; there are no DNS alternative names; the IP alternative name is `127.0.0.1`. The defaults apply when no installation has stored rows, for example in container images. The installation stores no rows when systemd is not the running init, or when the environment variable `XROAD_IGNORE_DATABASE_SETUP` is set.

Each node resolves every key in this order: the row of the node, the shared row, the default.

Running `sudo dpkg-reconfigure xroad-center` asks the names again. The suggested value is the value the node uses now, except on a server without a node name that has a row set with `--node node_0`; see the next paragraph. A key is stored only when the answer differs from that value, in the scope of the node: as a node row when `node.ini` has a node name, as a shared row otherwise. A key that already exists keeps its names; delete it and restart the services as described below.

A server without a node name uses the node name `node_0`, so a row set with `db_property.sh --node node_0` wins over the shared row. On such a server the installation reads and writes shared rows only. It neither shows nor changes `node_0` rows. Set shared rows on a standalone server, without `--node`.

An upgrade follows the same rule as `dpkg-reconfigure`. A key that has a node row or a shared row and an unchanged answer is not written, so a shared row keeps applying to the node.

**Changing the certificate names**

Change the names when Security Servers or users reach the node by another name or address, for example a NAT address or a load balancer name. A service creates its key when it starts and the key is missing. A service reads the names once, when it starts. Changing the names in the configuration database therefore has no effect on a key that already exists. To get a certificate with new names, set the names, delete the key and restart the services that use it.

1. Set the names in the configuration database. For the management services certificate, use the keys `xroad.management-service.tls.certificate-provisioning.*`:

   ```bash
   sudo /usr/share/xroad/scripts/db_property.sh set xroad.management-service.tls.certificate-provisioning.common-name cs.example.org --yes
   sudo /usr/share/xroad/scripts/db_property.sh set xroad.management-service.tls.certificate-provisioning.alt-names cs.example.org --yes
   sudo /usr/share/xroad/scripts/db_property.sh set xroad.management-service.tls.certificate-provisioning.ip-subject-alt-names 203.0.113.10 --yes
   ```

   For the user interface certificate, use the keys `xroad.admin-service.tls.certificate-provisioning.*`.

   These rows are shared: they apply to every node that has no row of its own for the key. A node that has a node name usually has node rows already, because the installation stores a node row for every name that had no row, or that was changed. On a first installation with no rows set earlier, that is all six names. A node row wins over the shared row, so a shared row does not apply to such a node. To make the node use the shared row, remove the node row, for example `db_property.sh remove xroad.management-service.tls.certificate-provisioning.common-name --node node_1`. To avoid this, set the shared rows before the node is installed: the installation then suggests them and stores nothing for an unchanged answer.

   To set a key for one node only, add `--node <node>`, where `<node>` is the node name, see [2.6.4 Node name](#264-node-name). Node rows are for a cluster, where each node can have its own names:

   ```bash
   sudo /usr/share/xroad/scripts/db_property.sh set xroad.management-service.tls.certificate-provisioning.common-name cs-1.example.org --node node_1 --yes
   sudo /usr/share/xroad/scripts/db_property.sh set xroad.management-service.tls.certificate-provisioning.alt-names cs-1.example.org,cs.example.org --node node_1 --yes
   ```

   Each node resolves every key on its own, in this order: the row of the node, the shared row, the default. A node can therefore use its own common name together with the shared alternative names.

   For node 2 and later of a cluster, the rows can be set from an existing node before the new node is installed, because the configuration database already exists. The new node reads the rows when it creates its key at the first start.

   To check the rows, run `db_property.sh get <key>` for the shared row and `db_property.sh get <key> --node <node>` for the row of a node. `db_property.sh list --node <node>` shows all rows of a node. To make a node use the shared row again, run `db_property.sh remove <key> --node <node>`; the row of the node is deleted and the shared row applies.

2. Delete the key of the certificate. Do this and the next step on each node whose names changed: after a change of a shared row, that is every node without a row of its own for the key. The commands use the OpenBao command line tool `bao`. With the local secret store, the address is `https://127.0.0.1:8200` and the token is in `/etc/openbao/root-token`. In a cluster, every node keeps the root token file, see the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#42-root-token-file-and-unseal-keys-on-every-node). If `bao` does not trust the secret store certificate, set `BAO_CACERT` to the CA certificate file. Replace `<node>` with the node name, `node_0` when the name is not set:

   ```bash
   export BAO_ADDR=https://127.0.0.1:8200
   export BAO_TOKEN=$(sudo cat /etc/openbao/root-token)
   bao kv delete xrd-secret/tls/management-service/<node>
   ```

   For the user interface certificate, delete `xrd-secret/tls/admin-service/<node>` instead.

3. Restart the services that use the key. The first service in each list creates the new key, so start it first:

   - Management services certificate: `xroad-center-management-service`, then `xroad-center-registration-service`. The user interface service `xroad-center` reads this key whenever it needs it, so it uses the new key without a restart. It reads the management services names once, when it starts. If you create the key with "Re-create key" in the user interface after a row change, restart `xroad-center` first. Otherwise the new key gets the old names.
   - User interface certificate: `xroad-center`, then `xroad-center-management-service` and `xroad-center-registration-service`. The two services connect to `xroad-center` and trust its certificate from the key.

   Example for the management services certificate:

   ```bash
   sudo systemctl restart xroad-center-management-service
   sudo systemctl restart xroad-center-registration-service
   ```

4. Check the new certificate. For the user interface certificate, open the user interface in a Web browser and view the certificate. For the management services certificate, see [UG-CS](#Ref_UG-CS) section "Registration and Management Service TLS certificate".

After a new management services certificate is created, the management services' Security Server must trust it. Add it as an internal TLS certificate on that Security Server, see [UG-SS](#Ref_UG-SS) section "Managing Information System TLS Certificates".

#### 2.6.3 Provisioning TLS Certificates for gRPC services

TLS certificates for gRPC services are provisioned and rotated automatically, using OpenBao PKI secrets engine (package `xroad-secret-store-local`).

#### 2.6.4 Node name

The node name tells Central Server nodes apart when they share one secret store. The Central Server uses it in secret store paths and, when it is set, in the names of backup archives.

A standalone Central Server does not need a node name. Set one on every node of a high availability cluster, see the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md).

- Where to set it:
  - Native packages: the key `name` in the `[node]` section of `/etc/xroad/conf.d/node.ini`. The first installation asks for the name and writes the file when the answer is not empty. The question is skipped when `node.ini` already has a name, so the file can also be created before installing the packages. The directory does not exist before the first installation, so create it first with `sudo mkdir -p /etc/xroad/conf.d`. The package sets the ownership of the directory and its files when it is installed. Upgrades and `dpkg-reconfigure` do not ask for the name.
    ```ini
    [node]
    name=node_1
    ```
  - Containers: the environment variable `XROAD_NODE_NAME`.
- The rule:
  - Use 1 to 63 characters: letters, digits, `_` and `-`.
  - The first character must be a letter or a digit.
  - The name is read as plain text, so values such as `01`, `007` and `true` are valid.
- What it selects:
  - The node's keys in the secret store.
  - The node's signer rows: tokens, keys, certificates and certificate requests.
  - The node's configuration rows: a row set with `db_property.sh --node <node>` applies only to the node with that name, and only while the node has that name.
    - The user interface service, the management service, the registration service, the signer and the Issuer Service read the shared rows and the rows of their node. A row of the node wins over the shared row.
    - A service reads the rows once, when it starts. Restart the service after a change.
    - The user interface, and `db_property.sh get` and `list` without `--node`, show only the shared rows. The user interface cannot change the rows of a node.
    - A value that starts with `-` must follow `--`. Put the options `--yes` and `--node` before `--`, for example `db_property.sh set --yes --node node_1 -- <key> <value>`.
- If the name is not set:
  - The services use the name `node_0` in secret store paths.
  - Backup archive names have no node name suffix.
  - `node_0` is the default name of an initialized Central Server that is not clustered. The server does not report itself as clustered.
- To turn a standalone Central Server into node 1 of a cluster, set `name=node_0` in `node.ini`. The server keeps its keys in the secret store, because they are already stored under `node_0`. It keeps its configuration rows too: the installation and the migration from X-Road 7 write shared rows, and shared rows keep applying to the node. Nothing is moved. From then on the server reports itself as clustered. See the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md) for the other steps, including [joining the OpenBao cluster](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster).
- The installation checks the name that is entered at the prompt before it writes anything. A name that does not follow the rule stops the installation with an error, and neither `node.ini` nor any configuration row is written. Enter a valid name and run the installation again. The installation also stops when `node.ini` exists but cannot be read.
- The package database setup checks a name that is already in `node.ini` on install, upgrade and reconfigure. A name that does not follow the rule stops it with an error. Restoring a backup with `restore_db.sh` stops the same way. The services also check the name when they start. A node with a name that does not follow the rule does not start, and the message in the service log names the rule.
- Do not change the name after the node has been used. See the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#41-node-name-and-renaming-a-node) for how to rename a node and move its configuration rows.

### 2.7 Pre-configuration for Registration Web Service

The registration web service is installed by package `xroad-center-registration-service`. The package is included in the Central Server installation by default.

Configuration parameters for registration web service are specified in the [UG-SYSPAR](#Ref_UG-SYSPAR) section "Center parameters: `[registration-service]`".

**Note:** The registration service and the management service accept a management request SOAP message of at most 100 000 bytes.

### 2.8 Pre-configuration for Management Web Service
The management web service is installed by package `xroad-center-management-service`. The package is included in the Central Server installation by default.

Configuration parameters for management web service are specified in the [UG-SYSPAR](#Ref_UG-SYSPAR) section "Center parameters: `[management-service]`".

### 2.9 Post-Installation Checks

The installation is successful if the system services are started and the user interface is responding.

-   Ensure from the command line that relevant X-Road services are in the `running` state (example output follows). The installation stops and disables the `xroad-confclient` service on the Central Server. The Central Server writes its local copy of the global configuration itself, and it runs the configuration client only to verify an uploaded trusted anchor. `xroad-secret-store-local` runs the OpenBao setup after every start and every upgrade and then stops.
    ```bash
    sudo systemctl list-units "xroad*"

    UNIT                                      LOAD   ACTIVE SUB     DESCRIPTION
    xroad-base.service                        loaded active exited  X-Road initialization
    xroad-center-management-service.service   loaded active running X-Road Central Server Management Service
    xroad-center-registration-service.service loaded active running X-Road Central Server Registration Service
    xroad-center.service                      loaded active running X-Road Central Server
    xroad-ds-issuer-service.service           loaded active running X-Road DS Issuer Service
    xroad-secret-store-local.service          loaded active exited  X-Road OpenBao Auto Init Service
    xroad-signer.service                      loaded active running X-Road signer
    ```

-   Ensure that the Central Server user interface at https://CENTRALSERVER:4000/ (**reference data: 1.9; 1.7**) can be opened in a Web browser. To log in, use the account name chosen during the installation (**reference data: 1.4**). While the user interface is still starting up, the Web browser may display the "502 Bad Gateway" error.

-   Set up the Issuer Service before a Security Server needs membership credentials from it. See the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#45-setting-up-the-issuer-service), section 4.5, "Setting Up the Issuer Service".

## 3 Initial Configuration

### 3.1 Reference Data

Note: The information in empty cells will be determined at the latest during the initial configuration, by the person performing the configuration.

| **Ref** |     | **Explanation**                                                          |
|---------|-----|--------------------------------------------------------------------------|
| 2.1     |     | The X-Road instance identifier                                           |
| 2.2     |     | The external DNS name or IP address of the Central Server                |
| 2.3     |     | The software token PIN                                                   |
| 2.4     |     | Codes and descriptions of the member classes used in the X-Road instance |

### 3.2 Initializing the Central Server

Open the Central Server user interface at https://CENTRALSERVER:4000/ (**reference data: 1.9; 1.7**) and log in with the account name chosen during the installation (**reference data: 1.4**). Then enter the following values.

1. The X-Road instance identifier (**reference data: 2.1**), for example `DEV`.
2. The public DNS name or the public IP address of the Central Server (**reference data: 2.2**). Security Servers use this address to download the global configuration and to call the management services.
3. The PIN of the software token (**reference data: 2.3**). The PIN protects the keys in the software token. Keep the PIN in a secure place: if the PIN is lost, the private keys in the token cannot be used or recovered.

### 3.3 Configuring the Central Server and the Management Services' Security Server

After the initialization, do the following steps in this order. Do steps 8 and 9 in the management services' Security Server, the other steps in the Central Server.

1. Generate the internal and external configuration signing keys. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#541-generating-a-configuration-signing-key), section 5.4.1 "Generating a Configuration Signing Key".
2. Configure the member classes (**reference data: 2.4**). See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#41-managing-the-member-classes), section 4.1 "Managing the Member Classes".
3. Configure the management service provider:
   - Add the X-Road member that is responsible for the management services. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#71-adding-a-member), section 7.1 "Adding a Member".
   - Add the subsystem that provides the management services to this member. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#73-adding-a-subsystem-to-an-x-road-member), section 7.3 "Adding a Subsystem to an X-Road Member".
   - Appoint the subsystem as the management service provider. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#421-appointing-the-management-service-provider), section 4.2.1 "Appointing the Management Service Provider".
4. Configure the approved certification services. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#10-managing-the-approved-certification-services), section 10 "Managing the Approved Certification Services".
5. Configure the approved timestamping services. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#11-managing-the-approved-timestamping-services), section 11 "Managing the Approved Timestamping Services".
6. Make sure that the global configuration is generated without errors: the user interface shows no global error messages. Then download the internal configuration anchor. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#52-downloading-the-configuration-anchor), section 5.2 "Downloading the Configuration Anchor". The management services' Security Server needs the anchor.
7. Set up the Issuer Service: set the issuer host, get a connector TLS certificate for the host, and initialize the Issuer Service. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#45-setting-up-the-issuer-service), section 4.5 "Setting Up the Issuer Service". Security Servers get their membership credentials from the Issuer Service.
8. Install and configure the management services' Security Server. See the Security Server Installation Guide [IG-SS-8](#Ref_IG-SS).
9. Register the management services' Security Server in the Central Server. See [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#3-security-server-registration), section 3 "Security Server Registration".
10. Approve the registration of the management services' Security Server in the Central Server. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#74-registering-a-members-security-server), section 7.4 "Registering a Member's Security Server".
11. Register the management service provider as a client of the management services' Security Server. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#422-registering-the-management-service-provider-as-a-security-server-client), section 4.2.2 "Registering the Management Service Provider as a Security Server Client".
12. Add the management service provider as a client to the management services' Security Server. See [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#42-adding-a-security-server-client), section 4.2 "Adding a Security Server Client". The client shows the state "Registered", because the previous step already registered the client in the Central Server. If necessary, configure the signing key and the certificate of the client. See [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#44-configuring-a-signing-key-and-certificate-for-a-security-server-client), section 4.4 "Configuring a Signing Key and Certificate for a Security Server Client".
13. Configure the management services in the management services' Security Server, and give the global group `security-server-owners` access to them, `memberDidReg` included. See [UG-CS](ug-cs_x-road_6_central_server_user_guide.md#423-configuring-the-management-services-in-the-management-services-security-server), section 4.2.3 "Configuring the Management Services in the Management Services’ Security Server".

### 3.4 Backup Encryption Configuration

The Central Server uses GnuPG (https://www.gnupg.org) to sign and encrypt its configuration backups. Backups are always signed. Encryption is off by default.

The initialization of the Central Server creates the backup key of the server in the keyring `/etc/xroad/gpghome`. The user ID of the key is the instance identifier. The keyring is not included in the backups.

Encryption is set with two configuration properties in the database. Set them as shared rows: a backup does not read the rows of a node. A backup reads the properties every time it runs, so no restart is needed.

| Property                                  | Value                                                                                    |
|-------------------------------------------|------------------------------------------------------------------------------------------|
| `xroad.backups.backup-encryption-enabled` | `true` turns encryption on. Any other value, or no value, turns it off.                  |
| `xroad.backups.backup-encryption-keyids`  | IDs of additional keys to encrypt to, separated by commas without spaces, for example `KEYID1,KEYID2` |

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.backups.backup-encryption-enabled true --yes
sudo /usr/share/xroad/scripts/db_property.sh set xroad.backups.backup-encryption-keyids KEYID1,KEYID2 --yes
```

A backup is encrypted to the backup key of the server and to every key in `xroad.backups.backup-encryption-keyids`. Any of these keys can decrypt it. Set up at least one additional key: if the private key of the server is lost, only an additional key can decrypt the backups. The Central Server does not check the strength of the keys.

**Warning:** every key in `xroad.backups.backup-encryption-keyids` must be in the keyring `/etc/xroad/gpghome` and must be trusted, otherwise the backup fails. An untrusted key stops the backup with the message `There is no assurance this key belongs to the named user`. Import an additional public key into the keyring and trust it as the user `xroad`, which runs the backups. `<fingerprint>` is the fingerprint of the imported key:

```bash
sudo -u xroad gpg --homedir /etc/xroad/gpghome --import additional-public-key.gpg
echo "<fingerprint>:6:" | sudo -u xroad gpg --homedir /etc/xroad/gpghome --import-ownertrust
```

To check a backup outside the Central Server, export the public backup key of the server and import it into another keyring. `DEV` is the instance identifier in this example:

```bash
sudo -u xroad gpg --homedir /etc/xroad/gpghome --armor --output /tmp/server-public-key.gpg --export DEV
gpg --homedir <your_gpg_homedir_here> --import /tmp/server-public-key.gpg
```

## 4 Installation Error Handling

When an installation step fails, apt stops and leaves the package not configured. Correct the cause, then continue the installation:

```bash
sudo dpkg --configure -a
```

The errors about the node name are in [2.6.4 Node name](#264-node-name). The errors about a remote or shared database are in [Annex D Remote and Shared Database](#annex-d-remote-and-shared-database).

### 4.1 Cannot Set LC_ALL to Default Locale

If the command `locale` shows the error message

`locale: Cannot set LC_ALL to default locale: No such file or directory`

then the locale is not generated. Generate it and set it as the operating system locale (this example uses the US English locale):

```bash
sudo apt install locales
sudo locale-gen en_US.UTF-8
```

Add the following line to the file `/etc/environment`: `LC_ALL=en_US.UTF-8`. Then restart the operating system.

### 4.2 The Database Cannot Be Reached

While the installer waits for the database, it shows the message `PostgreSQL not ready yet (attempt <n>)...`. After 30 attempts, the installation stops with the message

`Unable to determine PostgreSQL version. Check the address, the port, the firewall and the credentials of the database role. Minimum required version is 15.`

For a local database, make sure that a PostgreSQL cluster exists, is online and listens on port 5432:

```bash
pg_lsclusters
```

The output must show a cluster with the port `5432` and the status `online`. If the cluster is down, start it with `sudo pg_ctlcluster <version> main start`. If the cluster uses another port, set `port = 5432` in `/etc/postgresql/<version>/main/postgresql.conf` and restart the cluster with `sudo pg_ctlcluster <version> main restart`. If no cluster exists, create one with `sudo pg_createcluster --start <version> main`. `<version>` is the major version of the installed PostgreSQL server.

For a remote database, check the database address, the firewall and the master user in `/etc/xroad.properties`, see [Annex D](#annex-d-remote-and-shared-database).

If the database server is older than PostgreSQL 15, the installation stops with the message `PostgreSQL version <n> is not supported. Minimum required version is 15.` Upgrade the database server.

### 4.3 The Database Cannot Be Created

If the installation stops with the message

`Creating database '<database>' on '<address>' failed, please check database availability and configuration in ...`

then the master user cannot create the database or its roles. For a remote database, see the conditions for the master user in [Annex D](#annex-d-remote-and-shared-database).

### 4.4 The Database Migration Fails

If the installation stops with the message `Database migration failed. ABORTING.`, the migration of the Central Server database failed. The installer output before this message shows the failed database change. Correct the cause and continue the installation with `sudo dpkg --configure -a`.

If a database role already exists with another password, the installation stops before the migration. See [Annex B Database Users](#annex-b-database-users).

## Annex A Central Server Default Database Properties

`/etc/xroad/db.properties`

```properties
spring.datasource.username=centerui
spring.datasource.password=<randomly generated password stored is stored here>
spring.datasource.hikari.data-source-properties.currentSchema=centerui,public
spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/centerui_production
skip_migrations=false
xroad.db.ds-issuer-service.hibernate.connection.driver_class=org.postgresql.Driver
xroad.db.ds-issuer-service.hibernate.connection.url=jdbc:postgresql://127.0.0.1:5432/centerui_production?currentSchema=ds-issuer-service,public
xroad.db.ds-issuer-service.hibernate.connection.username=ds-issuer-service
xroad.db.ds-issuer-service.hibernate.connection.password=<randomly generated password>
xroad.db.ds-issuer-service.hibernate.hikari.dataSource.currentSchema=ds-issuer-service,public
xroad.db.ds-issuer-service-identity.url=jdbc:postgresql://127.0.0.1:5432/centerui_production
xroad.db.ds-issuer-service-identity.username=ds-issuer-service
xroad.db.ds-issuer-service-identity.password=<the same password>
xroad.db.ds-issuer-service-identity.schema=centerui
```

The `spring.datasource.*` properties are the connection of the Central Server services. The `xroad.db.ds-issuer-service.*` properties are the connection of the Issuer Service to its own schema, and the `xroad.db.ds-issuer-service-identity.*` properties are the connection of the Issuer Service to the Central Server schema. Both use the role `ds-issuer-service`, see [Annex D Remote and Shared Database](#annex-d-remote-and-shared-database).

## Annex B Database Users

| User           | Database            | Privileges                                                                     | Description                                                              |
|----------------|---------------------|---------------------------------------------------------------------------------|--------------------------------------------------------------------------|
| centerui       | centerui_production | TEMPORARY,CONNECT; USAGE on schema `ds-issuer-service`; SELECT on `ds-issuer-service.keypair_resource` | The database user for application                                        |
| centerui_admin | centerui_production | CREATE,TEMPORARY,CONNECT  | The database admin user to create/modify the schema                      |                            
| ds-issuer-service | centerui_production | TEMPORARY,CONNECT; USAGE on schemas `public`, `centerui` and `ds-issuer-service`; SELECT, INSERT, UPDATE, DELETE on the tables of schema `ds-issuer-service`; SELECT on `centerui.issuer_dids`, `centerui.system_parameters` and `centerui.configuration_properties` | The database user for the Issuer Service (package `xroad-ds-issuer-service`) |
| openbao        | openbao             | CREATE,TEMPORARY,CONNECT  | The database user for local OpenBao (package `xroad-secret-store-local`) | 
| postgres       | ALL                 | ALL                       | PostgreSQL database default superuser.                                   |

If a database role already exists and its password differs from the stored one, the installation stops with the message "Logging in as database role '<role>' failed". The role `openbao` has its password in `/etc/openbao/xroad-openbao.env`, the other roles in `/etc/xroad/db.properties`. Set the stored password to match the role and rerun the installation.

The installer creates the database roles itself. If they already exist, on PostgreSQL 16 and later the master user needs ADMIN OPTION on them.

The Issuer Service tables are in the schema `ds-issuer-service` of the Central Server database. The user `centerui_admin` owns the schema and runs its migrations. The user `ds-issuer-service` reads the Central Server tables `issuer_dids`, `system_parameters` and `configuration_properties`.

The grant on `ds-issuer-service.keypair_resource` lets the key-missing alert read the Issuer Service's key-pair table directly. `setup_ds_issuerservice_db.sh` makes it on every install and upgrade; a failure there only logs a warning and does not stop the install. When `XROAD_IGNORE_DATABASE_SETUP` is set, that script does not run, so make the grant by hand once the Issuer Service's own schema exists:

```sql
GRANT USAGE ON SCHEMA "ds-issuer-service" TO "centerui";
GRANT SELECT ON "ds-issuer-service".keypair_resource TO "centerui";
```

## Annex C `xroad-secret-store-local` default configuration

Local Secret Store uses OpenBao for secrets storage. The default configuration files are located in `/etc/openbao/`, except the OpenBao configuration files and the systemd drop-in.<br/>
Files:<br/>
`/usr/share/xroad/openbao/xroad-openbao.hcl` - base OpenBao configuration file, shipped by the package. It holds the loopback listener `127.0.0.1:8200` with its TLS certificate, the PostgreSQL storage settings and the loopback API address. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. The `openbao.hcl` file of the OpenBao package is not used.<br/>
`/etc/xroad-secret-store/node.hcl` - node configuration file that X-Road writes with `/usr/share/xroad/scripts/secret-store-cluster-config.sh`, only on a cluster node. It holds the listener on the node address and the addresses that the node announces to the other nodes of the cluster. The file does not hold secrets. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. To make the node a single node again, run the script with `--single-node`: the script removes the file.<br/>
`/usr/lib/systemd/system/openbao.service.d/xroad.conf` - systemd drop-in, owned by the package, that starts OpenBao with the base file and, when it exists, the node file, and unseals OpenBao after every start. The OpenBao unit restarts OpenBao after a failure.<br/>
`xroad-openbao.env` - the database connection of OpenBao, including the credentials of the database role `openbao`. Owner `openbao:xroad`, mode `640`. A node that joins a cluster gets the file from the cluster bundle.<br/>
`root-token` - root OpenBao token. Owner `root:root`, mode `600`. In a cluster, every node keeps the same file, see the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#42-root-token-file-and-unseal-keys-on-every-node).<br/>
`unseal-keys` - OpenBao unseal keys. Owner `root:root`, mode `600`. In a cluster, every node keeps the same file.<br/>
The steps for joining a node to a cluster are in the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster).

## Annex D Remote and Shared Database

The Central Server can use a PostgreSQL database that runs on another host, and the nodes of a high availability cluster share one such database. Set up and operate this database yourself. The conditions below apply to a remote database and to a shared database. The Central Server High Availability Installation Guide gives the full conditions for a cluster: [section 3.1](ig-csha_x-road_6_ha_installation_guide.md#31-requirements).

**Remote database package.** Install the package `xroad-database-remote` before the Central Server packages. Otherwise apt installs the package `xroad-database-local`, which installs a local PostgreSQL server:

```bash
sudo apt install xroad-database-remote
```

For the backup and restore of the database, the major version of the local PostgreSQL client must be the same as or later than the version of the remote database server. Compare the two versions, and if necessary install another version of the package `postgresql-client` (see https://www.postgresql.org/download/linux/ubuntu/):

```bash
psql --version
psql -h <database host> -U <master_user> -tAc 'show server_version'
```

**Database address.** The database server URL that the installation asks for is one write address: the address of the one database server that accepts writes. It can be the primary server, a virtual IP address, a connection pooler, a managed database endpoint or a Kubernetes read-write service. Do not enter the address of a standby server or a read-only replica, and do not enter a list of hosts. The installer refuses an address that does not accept writes, and refuses a list of hosts on a first installation. You set the write address at the first installation. On an existing installation, the Central Server step uses the stored address and ignores the answer. On the upgrade from X-Road 7, the secret store step still creates the OpenBao database at the address in the answer, so enter the stored write address there. The installation stores the write address in `/etc/xroad/db.properties` and in `/etc/openbao/xroad-openbao.env`, and does not change it later, so use a stable name or a virtual IP address that follows a failover.

**PostgreSQL version.** Use PostgreSQL 15 or newer. The installer refuses an older version.

**Database master user.** The installer connects to the remote database as the master user. Set its name and password in `/etc/xroad.properties`:

```properties
postgres.connection.user=<master_user>
postgres.connection.password=<master_password>
```

The master user needs the attributes `CREATEROLE` and `CREATEDB`. It does not need to be a superuser. The installer uses it to create the databases and the roles in [Annex B Database Users](#annex-b-database-users), and the role `ds-issuer-service`. The installer does not check these attributes. If `CREATEDB` is missing, the database creation step stops with a permission error. If `CREATEROLE` is missing, the secret store, Central Server and Issuer Service steps stop with `permission denied to create role`. If the roles already exist, on PostgreSQL 16 and later the master user also needs ADMIN OPTION on them, see Annex B.

**Role `ds-issuer-service`.** The Issuer Service connects to the database as the role `ds-issuer-service`. The installer creates the role once, with a generated password, and stores the password in `/etc/xroad/db.properties`. The role can log in and has no other attributes. The Issuer Service schema `ds-issuer-service` is in the Central Server database. The role `centerui_admin` creates the schema and runs its migrations. The installer connects with it as `centerui.database.admin_user` and `centerui.database.admin_password` in `/etc/xroad.properties`. On the second and later nodes of a shared database, copy `/etc/xroad/db.properties` from the first node, so that the node has the password of the role. Also set `centerui.database.admin_user` and `centerui.database.admin_password` of the first node in `/etc/xroad.properties` on the node, because the Issuer Service step needs them. See the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md#4-general-installation-of-ha-support).

**Preconfiguration of the packages.** For a Central Server with a remote or shared database, apt must load the questions of the Central Server package before it configures the secret store package. Otherwise the step of the installation that creates the OpenBao database cannot tell that it runs on a Central Server, and it skips the version check, the write check and the host list check. It does not show a message. Do one of these:

- Make sure that the package `apt-utils` is installed. It is installed by default on Ubuntu Server. Then apt preconfigures all packages first.
- Preseed the answers for the database migrations and for the database address before the installation:

  ```bash
  sudo debconf-set-selections <<< 'xroad-center xroad-common/skip-cs-db-migrations boolean false'
  sudo debconf-set-selections <<< 'xroad-center xroad-common/database-host string <write_address_host>:<write_address_port>'
  ```

  Use `false` for automatic migrations, or `true` to run the migrations manually, see [Annex E](#annex-e-run-database-migrations-manually). Preseeding only the migrations answer is not enough. The question for the database address does not exist before the Central Server package is preconfigured, so the secret store step reads an empty answer. It then uses `127.0.0.1:5432`: it runs the checks against the local database and creates the OpenBao database there, not on the write address.

The Central Server High Availability Installation Guide describes the installer checks and what to do when one fails: [section 3.1.3](ig-csha_x-road_6_ha_installation_guide.md#313-installer-checks-of-the-database).

## Annex E Run Database Migrations Manually

If the answer to the question about skipping the database migrations is `true` (see [2.6 Package Installation](#26-package-installation)), the installer creates the Central Server database and its roles, but not the tables. The installer stores the answer as `skip_migrations = true` in `/etc/xroad/db.properties`. The installation finishes, but `xroad-center-management-service` and `xroad-center-registration-service` cannot start until the tables exist. The installer also skips two steps that need the tables, and shows the commands for them:

- It does not store the TLS certificate names for the user interface and the management services (see [2.6.2](#262-provisioning-tls-certificates-for-management-services-and-user-interface)).
- It does not configure the API keys of the management service and the registration service.

To run the migrations and the skipped steps, do the following:

1. Stop the Central Server services:

   ```bash
   sudo systemctl stop xroad-center xroad-center-management-service xroad-center-registration-service xroad-ds-issuer-service
   ```

2. Run the database migrations. The script connects as the database administrator user `centerui.database.admin_user` in `/etc/xroad.properties`. On success, the output ends with `Liquibase completed successfully`.

   ```bash
   sudo /usr/share/xroad/scripts/setup_centerui_db.sh
   ```

3. Store the TLS certificate names. Use the commands that the installer showed, with the names that you entered during the installation. A server with a node name also gets the `--node <node>` argument. For example:

   ```bash
   sudo bash /usr/share/xroad/scripts/write_tls_config.sh set admin-service 'cs.example.org' 'IP:203.0.113.10,DNS:cs.example.org' --yes
   sudo bash /usr/share/xroad/scripts/write_tls_config.sh set management-service 'cs.example.org' 'IP:203.0.113.10,DNS:cs.example.org' --yes
   ```

4. Configure the API keys of the management service and the registration service:

   ```bash
   sudo /usr/share/xroad/scripts/configure_management_api_key.sh management-service
   sudo /usr/share/xroad/scripts/configure_management_api_key.sh registration-service
   ```

5. Delete the TLS keys that the services created before the names were stored. Such a key has the default names, for example the common name `localhost`. `<node>` is the node name, or `node_0` on a server without a node name (see [2.6.4 Node name](#264-node-name)). For the address and the token, see step 2 in [2.6.2](#262-provisioning-tls-certificates-for-management-services-and-user-interface).

   ```bash
   export BAO_ADDR=https://127.0.0.1:8200
   export BAO_TOKEN=$(sudo cat /etc/openbao/root-token)
   bao kv delete xrd-secret/tls/admin-service/<node>
   bao kv delete xrd-secret/tls/management-service/<node>
   ```

6. Start the services. The services that failed during the installation can be in the systemd state `failed` with the start limit reached, so reset the state first. Start `xroad-center` first, because it creates the user interface key:

   ```bash
   sudo systemctl reset-failed 'xroad-*'
   sudo systemctl start xroad-center
   sudo systemctl start xroad-center-management-service xroad-center-registration-service xroad-ds-issuer-service
   ```

7. Do the checks in [2.9 Post-Installation Checks](#29-post-installation-checks).