# Security Server Installation Guide for Ubuntu <!-- omit in toc -->

**X-ROAD 8**

Version: 1.13
Doc. ID: IG-SS-8

---

## Version history <!-- omit in toc -->

| Date       | Version | Description                                                                                        | Author            |
|------------|---------|----------------------------------------------------------------------------------------------------|-------------------|
| 20.10.2025 | 1.0     | Initial version                                                                                    | Justas Samuolis   |
| 15.09.2026 | 1.1     | Updated component name and port for auxiliary service (7665 -> 5666)                               | Eneli Reimets     |
| 19.10.2026 | 1.2     | Updated port for operational monitoring daemon (2080 -> 2081)                                      | Eneli Reimets     |
| 17.11.2026 | 1.3     | Documented country profile selection and precedence                                                | Ričardas Bučiūnas |
| 18.11.2026 | 1.4     | Added the DID and DSP port choice at installation                                                  | Justas Samuolis   |
| 18.11.2026 | 1.5     | Name the OpenBao configuration files in Annex C                                                    | Ričardas Bučiūnas |
| 26.11.2026 | 1.6     | Update network diagram and port listings, add the table of network interface ports                 | Petteri Kivimäki  |
| 23.11.2026 | 1.7     | Added section 2.9 about installing an external operational monitoring                              | Eneli Reimets     |
| 27.11.2026 | 1.8     | One memory figure (5 GiB), dataspace units in the post-installation check, registered address rule | Andres Rosenthal  |
| 01.12.2026 | 1.9     | Added the installer script port keys and the fixed-after-binding port rule                         | Justas Samuolis   |
| 03.12.2026 | 1.10    | Add system DID registration request                                                                | Petteri Kivimäki  |
| 09.12.2026 | 1.11    | Updated guide requirements and installation steps                                                  | Stefan Cvetkovski |
| 14.12.2026 | 1.12    | Use the Connector package names                                                                    | Egidijus Milierius |
| 29.12.2026 | 1.13    | Added section 2.11 about hardware tokens and the backup encryption sentence in section 3           | Eneli Reimets     |

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## Table of Contents <!-- omit in toc -->

<!-- toc -->
<!-- vim-markdown-toc GFM -->

- [License](#license)
- [1 Introduction](#1-introduction)
  - [1.1 Target Audience](#11-target-audience)
  - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
  - [1.3 References](#13-references)
- [2 Installation](#2-installation)
  - [2.1 Prerequisites to Installation](#21-prerequisites-to-installation)
  - [2.2 Reference Data](#22-reference-data)
    - [2.2.1 Network Diagram](#221-network-diagram)
  - [2.3 Requirements for the Security Server](#23-requirements-for-the-security-server)
  - [2.4 Preparing OS](#24-preparing-os)
  - [2.5 Setup Package Repositories](#25-setup-package-repositories)
  - [2.6 Database Setup](#26-database-setup)
    - [2.6.1 Local Database Setup](#261-local-database-setup)
    - [2.6.2 Remote Database Setup](#262-remote-database-setup)
  - [2.7 Security Server Installation](#27-security-server-installation)
    - [2.7.1 Provisioning TLS certificates](#271-provisioning-tls-certificates)
    - [2.7.2 Country profile](#272-country-profile)
    - [2.7.3 DID and DSP ports](#273-did-and-dsp-ports)
  - [2.8 Post-Installation Checks](#28-post-installation-checks)
    - [2.8.1 Starting the services](#281-starting-the-services)
    - [2.8.2 Checking the installation](#282-checking-the-installation)
  - [2.9 Installing the Support for Environmental Monitoring](#29-installing-the-support-for-environmental-monitoring)
  - [2.10 Installing an External Operational Monitoring Daemon](#210-installing-an-external-operational-monitoring-daemon)
  - [2.11 Installing the Support for Hardware Tokens](#211-installing-the-support-for-hardware-tokens)
- [3 Security Server Initial Configuration](#3-security-server-initial-configuration)
- [4 Installation Error handling](#4-installation-error-handling)
  - [4.1 Locale Not Available](#41-locale-not-available)
  - [4.2 Database Setup Failed](#42-database-setup-failed)
  - [4.3 Different Versions of xroad-\* Packages after Successful Upgrade](#43-different-versions-of-xroad--packages-after-successful-upgrade)
  - [4.4 ERROR: Upgrade Supported from Version X.Y.Z or Newer](#44-error-upgrade-supported-from-version-xyz-or-newer)
  - [4.5 OpenBao Package Not Found](#45-openbao-package-not-found)
  - [4.6 Java 25 Not Available](#46-java-25-not-available)
  - [4.7 Invalid DID or DSP Port](#47-invalid-did-or-dsp-port)
- [Annex A Security Server Default Database Properties](#annex-a-security-server-default-database-properties)
- [Annex B Default Database Users](#annex-b-default-database-users)
- [Annex C `xroad-secret-store-local` default configuration](#annex-c-xroad-secret-store-local-default-configuration)

<!-- vim-markdown-toc -->
<!-- tocstop -->

## 1 Introduction


### 1.1 Target Audience

The intended audience of this Installation Guide are X-Road Security Server system administrators responsible for installing and using X-Road software. The daily operation and maintenance of the Security Server is covered by its User Guide \[[UG-SS](#Ref_UG-SS)\].

The document is intended for readers with a moderate knowledge of Linux server management, computer networks, and the X-Road working principles.


### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].


### 1.3 References

1. <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road 8. Security Server User Guide. Document ID: [UG-SS](ug-ss_x-road_6_security_server_user_guide.md)
2. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md)

## 2 Installation

### 2.1 Prerequisites to Installation

The Security Server is officially supported on the following platforms:

* Ubuntu Server 24.04 and 26.04 Long-Term Support (LTS) operating system on a x86-64 platform.

The software can be installed both on physical and virtualized hardware.

This guide installs a Security Server with a local PostgreSQL database and a local secret store (OpenBao). The Security Server packages depend on these components:

* Java 25 (OpenJDK). The packages install it as a dependency;
* OpenBao 2.7.0 or later, from the OpenBao package repository (**reference data: 1.3**);
* PostgreSQL 15 or later. The package `xroad-database-local` installs it from the Ubuntu repositories: PostgreSQL 16 on Ubuntu 24.04 and PostgreSQL 18 on Ubuntu 26.04.


### 2.2 Reference Data

*Note*: The information in empty cells should be determined before the server’s installation, by the person performing the installation.

**Caution**: Data necessary for the functioning of the operating system is not included.


| **Ref** |                                                                                                                      | **Explanation**                                                                                                                                                                                                                                                                            |
|---------|----------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1.0     | Ubuntu 24.04 or 26.04 (x86-64)<br>5 GiB RAM, 3 GB free disk space                                                     | Minimum requirements, including the dataspace services and environmental and operational monitoring.                                                                                                                                                                                   |
| 1.1     | https://artifactory.niis.org/xroad8-snapshot-deb                                                                     | X-Road package repository                                                                                                                                                                                                                                                                  |
| 1.2     | https://artifactory.niis.org/api/gpg/key/public                                                                      | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index) |
| 1.3   | https://pkgs.openbao.org/deb                                                                                         | OpenBao package repository                                                                                                                                                                                                                                                                 |
| 1.4     |                                                                                                                      | Account name in the user interface                                                                                                                                                                                                                                                         |
| 1.5     | **Inbound ports from external network**                                                                              | Ports for inbound connections from the external network to the Security Server                                                                                                                                                                                                             |
| &nbsp;  | TCP 80                                                                                                               | Incoming ACME challenge requests from ACME servers                                                                                                                                                                                                                                         |
| &nbsp;  | TCP 5500                                                                                                             | Message exchange between Security Servers                                                                                                                                                                                                                                                  |
| &nbsp;  | TCP 5577                                                                                                             | Querying of OCSP responses between Security Servers                                                                                                                                                                                                                                        |
| &nbsp;  | TCP 7183                                                                                                             | DID documents, fetched by the Central Server and by other Security Servers. Default; chosen at installation, see [2.7.3](#273-did-and-dsp-ports)                                                                                                                                           |
| &nbsp;  | TCP 7184                                                                                                             | Security Token Service, called by the Security Server itself through its public hostname                                                                                                                                                                                                   |
| &nbsp;  | TCP 7185                                                                                                             | Credentials API, called by other Security Servers to verify membership credentials and by the Central Server to deliver issued credentials                                                                                                                                                 |
| &nbsp;  | TCP 8183                                                                                                             | Dataspace Protocol messages from other Security Servers. Default; chosen at installation, see [2.7.3](#273-did-and-dsp-ports)                                                                                                                                                              |
| 1.6     | **Outbound ports to external network**                                                                               | Ports for outbound connections from the Security Server to the external network                                                                                                                                                                                                            |
| &nbsp;  | TCP 5500                                                                                                             | Message exchange between Security Servers                                                                                                                                                                                                                                                  |
| &nbsp;  | TCP 5577                                                                                                             | Querying of OCSP responses between Security Servers                                                                                                                                                                                                                                        |
| &nbsp;  | TCP 7183, 7185, 8183                                                                                                 | DID documents, credentials API and Dataspace Protocol messages of other Security Servers (defaults shown)                                                                                                                                                                                  |
| &nbsp;  | TCP 7184                                                                                                             | Security Token Service of the Security Server itself, reached through its public hostname                                                                                                                                                                                                  |
| &nbsp;  | TCP 4001                                                                                                             | Authentication certificate and system DID registration requests to the Central Server                                                                                                                                                                                                      |
| &nbsp;  | TCP 80,443                                                                                                           | Downloading global configuration from the Central Server                                                                                                                                                                                                                                   |
| &nbsp;  | TCP 6183, 6185, 6187                                                                                                 | Issuer Service of the Central Server: issuer DID document, membership credential requests and credential status lists                                                                                                                                                                      |
| &nbsp;  | TCP 80,443                                                                                                           | Most common OCSP and time-stamping services                                                                                                                                                                                                                                                |
| &nbsp;  | TCP 80,443                                                                                                           | Communication with ACME servers                                                                                                                                                                                                                                                            |
| &nbsp;  | TCP 587                                                                                                              | Communication with mail servers. The mail server may be located in internal or external network                                                                                                                                                                                            |
| 1.7     | **Inbound ports from internal network**                                                                              | Ports for inbound connections from the internal network to the Security Server                                                                                                                                                                                                             |
| &nbsp;  | TCP 4000                                                                                                             | User interface and management REST API (local network). **Must not be accessible from the internet!**                                                                                                                                                                                      |
| &nbsp;  | TCP 8080, 8443                                                                                                       | Information system access points (in the local network). **Must not be accessible from the external network without strong authentication. If open to the external network, IP filtering is strongly recommended.**                                                                        |
| &nbsp;  | TCP *other*                                                                                                          | Health check interface for monitoring systems (in the local network). Disabled by default; the default port is 5588 when it is enabled                                                                                                                                                     |
| 1.8     | **Outbound ports to internal network**                                                                               | Ports for outbound connections from the Security Server to the internal network                                                                                                                                                                                                            |
| &nbsp;  | TCP 80, 443, *other*                                                                                                 | Producer information system endpoints                                                                                                                                                                                                                                                      |
| &nbsp;  | TCP 2081                                                                                                             | gRPC connection between Security Server and operational data monitoring daemon, only when the daemon runs on another host. By default it runs on the Security Server and uses the loopback interface                                                                                       |
| 1.9     |                                                                                                                      | Security Server internal IP address(es) and hostname(s)                                                                                                                                                                                                                                    |
| 1.10     |                                                                                                                      | Security Server public IP address, NAT address                                                                                                                                                                                                                                             |
| 1.11    | &lt;by default, the server’s IP addresses and names are added to the certificate’s Distinguished Name (DN) field&gt; | Information about the user interface TLS certificate                                                                                                                                                                                                                                       |
| 1.12    | &lt;by default, the server’s IP addresses and names are added to the certificate’s Distinguished Name (DN) field&gt; | Information about the services TLS certificate                                                                                                                                                                                                                                             |

#### 2.2.1 Network Diagram

The network diagram below provides an example of a basic Security Server setup. Allowing incoming connections from the Monitoring Security Server on ports 5500/tcp, 5577/tcp, 7183/tcp, 7185/tcp and 8183/tcp is necessary for the X-Road Operator to be able to monitor the ecosystem and provide statistics and support for Members. Monitoring requests are negotiated with the Dataspace Protocol, so the Monitoring Security Server also needs the DID, credentials and DSP ports.

![network diagram](img/ig-ss_network_diagram_v8.svg)

The table below lists the required connections between different components.

| **Connection Type** | **Source**                                               | **Target**                                               | **Target Ports**                  | **Protocol** | **Note**                                                                                                                                                                              |
|---------------------|----------------------------------------------------------|----------------------------------------------------------|-----------------------------------|--------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Out                 | Security Server                                          | Central Server                                           | 80, 443, 4001, 6183, 6185, 6187   | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Management Security Server                               | 5500, 5577, 7183\*, 7185, 8183\*  | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Monitoring Security Server                               | 7183\*, 7185, 8183\*              | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | OCSP Service                                             | 80 / 443                          | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Timestamping Service                                     | 80 / 443                          | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Data Exchange Partner Security Server (Service Producer) | 5500, 5577, 7183\*, 7185, 8183\*  | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Data Exchange Partner Security Server (Service Consumer) | 7183\*, 7185, 8183\*              | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Producer Information System                              | 80, 443, other                    | tcp          | Target in the internal network                                                                                                                                                        |
| Out                 | Security Server                                          | ACME Server                                              | 80 / 443                          | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Mail server                                              | 587                               | tcp          |                                                                                                                                                                                       |
| Out                 | Security Server                                          | Security Server                                          | 7184                              | tcp          | Security Server must be able to connect to port 7184 on itself using its public hostname.                                                                                             |
| In                  | Central Server                                           | Security Server                                          | 7183\*, 7185                        | tcp          |                                                                                                                                                                                       |
| In                  | Management Security Server                               | Security Server                                          | 7183\*, 7185, 8183\*              | tcp          |                                                                                                                                                                                       |
| In                  | Monitoring Security Server                               | Security Server                                          | 5500, 5577, 7183\*, 7185, 8183\*  | tcp          |                                                                                                                                                                                       |
| In                  | Data Exchange Partner Security Server (Service Consumer) | Security Server                                          | 5500, 5577, 7183\*, 7185, 8183\*  | tcp          |                                                                                                                                                                                       |
| In                  | Data Exchange Partner Security Server (Service Producer) | Security Server                                          | 7183\*, 7185, 8183\*              | tcp          |                                                                                                                                                                                       |
| In                  | ACME Server                                              | Security Server                                          | 80                                | tcp          |                                                                                                                                                                                       |
| In                  | Consumer Information System                              | Security Server                                          | 8080, 8443                        | tcp          | Source in the internal network                                                                                                                                                        |
| In                  | Admin                                                    | Security Server                                          | 4000                              | tcp          | Source in the internal network                                                                                                                                                        |
| In                  | Monitoring system                                        | Security Server                                          | other                             | tcp          | Source in the internal network<br />The health check interface is disabled by default and the target port is defined by the Security Server administrator when the feature is enabled |
| In                  | Security Server                                          | Security Server                                          | 7184                              | tcp          | Security Server must be able to connect to port 7184 on itself using its public hostname.                                                                                             |

\* Chosen at installation, see [2.7.3](#273-did-and-dsp-ports) for details.

The table below lists the open ports for Security Server components, and explains how each port is used. Open these ports in the firewall only to the sources listed in the table above.

| **Component**           | **Ports**  | **Protocol** | **Note**                                                                                                                                                                                                     |
|-------------------------|------------|--------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Proxy                   | 5500       | tcp          | Receives service request messages from other Security Servers.                                                                                                                                               |
| Proxy                   | 5577       | tcp          | Serves the OCSP responses of the Security Server's authentication certificates to other Security Servers.                                                                                                    |
| Proxy                   | 8080, 8443 | tcp          | Receives requests from client information systems over HTTP and HTTPS. Internal network only.                                                                                                                |
| Proxy                   | other      | tcp          | Health check interface for monitoring systems. Disabled by default, the default port is 5588 when it is enabled. Internal network only.                                                                      |
| Admin service           | 4000       | tcp          | User interface and management REST API. Internal network only.                                                                                                                                               |
| Admin service           | 80         | tcp          | Receives ACME HTTP challenge requests from the ACME server when certificates are ordered with ACME.                                                                                                          |
| Dataspace identity hub  | 7183       | tcp          | Serves the Security Server's DID documents, which the Central Server and other Security Servers fetch to verify its identity and signed tokens. Chosen at installation, see [2.7.3](#273-did-and-dsp-ports). |
| Dataspace identity hub  | 7184       | tcp          | Security Token Service, which the control plane uses to get signed identity tokens for its outgoing Dataspace Protocol messages. Reached through the Security Server's own public hostname.                  |
| Dataspace identity hub  | 7185       | tcp          | Serves the Credentials API that other Security Servers query for the X-Road membership credential, and the Central Server's Issuer Service delivers issued credentials to it.                             |
| Dataspace control plane | 8183       | tcp          | Dataspace Protocol endpoint for catalog requests, contract negotiations and transfer processes with other Security Servers. Chosen at installation, see [2.7.3](#273-did-and-dsp-ports).                     |

The table below lists the open ports for Security Server components utilizing the _loopback_ interface. A loopback interface is a virtual network interface on a computer, facilitating self-communication for processes and applications. This enables local communication and the ports must be accessible locally.

| **Component**                 | **Ports** | **Protocol** | **Note**                                                   |
|-------------------------------|-----------|--------------|------------------------------------------------------------|
| PostgreSQL database           | 5432      | tcp          | Default PostgreSQL port                                    |
| OP Monitoring daemon          | 2081      | tcp          | Operational monitoring gRPC server port                    |
| Environmental monitoring      | 2552      | tcp          | Environmental monitoring gRPC server port                  |
| Signer                        | 5560      | tcp          | Signer gRPC port                                           |
| Proxy                         | 5566      | tcp          | Proxy admin port                                           |
| Proxy                         | 5567      | tcp          | Proxy gRPC server port                                     |
| Proxy                         | 5590      | tcp          | Proxy data plane port, called by the dataspace control plane |
| Configuration Client          | 5665      | tcp          | Configuration Client gRPC server port                      |
| Auxiliary service             | 5666      | tcp          | Auxiliary service gRPC server port                         |
| Dataspace control plane       | 8181      | tcp          | Control plane default API port                             |
| Dataspace control plane       | 8185      | tcp          | Control plane data plane signalling port \*\*              |
| Dataspace control plane       | 5461      | tcp          | Control plane gRPC provisioning port \*\*                  |
| Dataspace identity hub        | 7181      | tcp          | Identity hub default API port                              |
| Dataspace identity hub        | 5460      | tcp          | Identity hub gRPC provisioning port \*\*                   |
| Secret Store                  | 8200      | tcp          | Local Secret Store (OpenBao) port                          |
| Audit Log                     | 514       | udp          |                                                            |

\*\* These ports listen on all network interfaces by default, although only local components use them. Block them from external networks with a firewall.

### 2.3 Requirements for the Security Server

Minimum recommended hardware parameters:

* the server’s hardware (motherboard, CPU, network interface cards, storage system) must be supported by Ubuntu in general;
* a 64-bit dual-core Intel, AMD or compatible CPU; AES instruction set support is highly recommended;
* 5 GiB RAM. A virtual machine sold as "5 GB" may have less usable memory: 5 GB is about 4.66 GiB, and the kernel reserves some. Check `MemTotal` in `/proc/meminfo` before you install;
* a 100 Mbps network interface card;
* if necessary, interfaces for the use of hardware tokens.

Requirements to software and settings:

* an installed and configured 24.04 or 26.04 LTS x86-64 operating system;
* if the Security Server is separated from other networks by a firewall and/or NAT, the necessary connections to and from the Security Server are allowed (**reference data: 1.5; 1.6; 1.7; 1.8**). The enabling of auxiliary services which are necessary for the functioning and management of the operating system (such as DNS, NTP, and SSH) stay outside the scope of this guide;
* the DID port (default 7183), the credentials port 7185, the Security Token Service port 7184 and the DSP port (default 8183) are allowed for inbound connections (**reference data: 1.5**). The DID and DSP ports are chosen at installation, see [2.7.3 DID and DSP ports](#273-did-and-dsp-ports);
* if the Security Server has a private IP address, a corresponding NAT record must be created in the firewall (**reference data: 1.10**).

### 2.4 Preparing OS

* Add an X-Road system administrator user (**reference data: 1.4**) whom all roles in the user interface are granted to. Add a new user with the command

        sudo adduser <username>

    User roles are discussed in detail in X-Road Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. Do not use the user name `xroad`, it is reserved for the X-Road system user.

* Set the operating system locale. Add following line to the `/etc/environment` file.

        LC_ALL=en_US.UTF-8

* Ensure that the packages `locales` and `lsb-release` are present

        sudo apt-get install locales lsb-release

* Ensure that the locale is available

        sudo locale-gen en_US.UTF-8


### 2.5 Setup Package Repositories

Add the X-Road repository’s signing key to the list of trusted keys (**reference data: 1.2**):
```bash
sudo curl -fsSL -o /usr/share/keyrings/xroad-keyring.asc https://artifactory.niis.org/api/gpg/key/public
```

Add X-Road package repository (**reference data: 1.1**):
```bash
echo "deb [signed-by=/usr/share/keyrings/xroad-keyring.asc] https://artifactory.niis.org/xroad8-snapshot-deb $(lsb_release -sc)-current main" | sudo tee /etc/apt/sources.list.d/xroad.list > /dev/null
```

Add OpenBao package repository (**reference data: 1.3**):
```bash
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc | sudo tee /usr/share/keyrings/openbao-keyring.asc > /dev/null
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb/ stable main" | sudo tee /etc/apt/sources.list.d/openbao.list > /dev/null
```

Update package repository metadata:
```bash
sudo apt update
```

### 2.6 Database Setup

The Security Server stores its data in PostgreSQL databases. X-Road needs PostgreSQL 15 or later.

#### 2.6.1 Local Database Setup

The package `xroad-connector` depends on the package `xroad-database-local`. It installs the PostgreSQL server (version 16 on Ubuntu 24.04, version 18 on Ubuntu 26.04) and creates the databases and the database users of the Security Server (see [Annex A](#annex-a-security-server-default-database-properties) and [Annex B](#annex-b-default-database-users)). No separate step is needed. When the installation asks for the database server connection string, accept the default `127.0.0.1:5432`.

#### 2.6.2 Remote Database Setup

*This is an optional step.* It replaces the local database. Do it before the installation in section [2.7](#27-security-server-installation).

To avoid installing the local PostgreSQL server, first install the package `xroad-database-remote`. It cannot be installed together with `xroad-database-local`.

```bash
sudo apt install xroad-database-remote
```

For the application level backup and restore feature to work correctly, the local PostgreSQL client must have the same or a later major version than the remote database server. Check the versions:

```bash
psql --version
psql -h <database host> -U <superuser> -tAc 'show server_version'
```

The installation creates the databases and the database users on the remote server, so it needs the credentials of a database superuser. Create the file `/etc/xroad.properties` and write the credentials to it. Replace the values with your own values:

```bash
sudo touch /etc/xroad.properties
sudo chown root:root /etc/xroad.properties
sudo chmod 600 /etc/xroad.properties
```

```properties
postgres.connection.password = <database superuser password>
postgres.connection.user = <database superuser name, postgres by default>
```

Before you continue, test that the connection to the database works:

```bash
psql -h <database host> -U <superuser> -tAc 'show server_version'
```

When the installation asks for the database server connection string, enter the host and the port of the remote server in the format `<database host>:<port>`.

To use a TLS connection to the database for `psql`, create the file `/etc/xroad/db_libpq.env` with the additional `libpq` environment variables before the installation. See the section "Passing additional parameters to psql" of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

For additional security, remove the `postgres.connection.*` properties from `/etc/xroad.properties` after the installation. Keep the other properties that the installation added.

**More than one node.** All nodes of a cluster use the same remote database server. Set `max_connections` high enough for the connection pools of all nodes. A cluster of two nodes uses about 130 to 165 connections, and the PostgreSQL default is 100. Use at least 250. Each node after the first needs its own message log database and the database credentials of the first node (IG-XLB 3.3). See sections [3.1](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md#31-prerequisites) and [3.3](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md#33-a-secondary) of the External Load Balancer Installation Guide. Native clusters are not supported in this release. See section [6.4](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md#64-known-limitations) of that guide.

**TLS to the database.** The PostgreSQL JDBC driver uses `sslmode=prefer` when the connection URL has no `sslmode` parameter. It uses TLS if the server offers it and does not verify the server certificate. To require a verified connection, add `sslmode=verify-full` to the `xroad.db.*.hibernate.connection.url` values in `/etc/xroad/db.properties`.

### 2.7 Security Server Installation

As an alternative to the manual package installation below, the installer script downloads and configures the Security Server in one interactive run. For how to download and run the installer script, see [Get the Installer](ig-ss_x-road_v8_security_server_installer_guide.md#2-get-the-installer) in the Security Server Installer Guide. For the ports that the installer asks for, see [2.7.3](#273-did-and-dsp-ports).

Issue the following command to install the Security Server packages:

```bash
sudo apt install xroad-connector
```

To use a country profile, install a country package instead. See [2.7.2 Country profile](#272-country-profile).

Upon the first installation of the packages, the system asks for the following information, in this order.

* The database server connection string, in the format `<host>:<port>`. The local database, `127.0.0.1:5432`, is the default. See [2.6 Database Setup](#26-database-setup).

* The Common Name of the owner of the TLS certificate that is used for securing the HTTPS access point of information systems (*Subject Common Name*) and its alternative names (*subjectAltName*) (**reference data: 1.9; 1.12**). The name and IP addresses detected from the system are suggested as default values.

    * The *Subject Common Name* must be entered in the format:

            server.domain.tld

    * All IP addresses and domain names in use must be entered as alternative names in the format:

            IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld

* The decentralized identifier (DID) port and then the Dataspace Protocol (DSP) port, on the first installation only. The defaults are 7183 and 8183. See [2.7.3 DID and DSP ports](#273-did-and-dsp-ports).

* Account name for the user who will be granted the rights to perform all activities in the user interface (**reference data: 1.4**).

* The Common Name of the owner of the **user interface's and management REST API's** self-signed TLS certificate (*Subject Common Name*) and its alternative names (*subjectAltName*) (**reference data: 1.9; 1.11**). The certificate is used for securing connections to the user interface and to the management REST API.
  The name and IP addresses detected from the operating system are suggested as default values. The formats are the same as for the HTTPS access point above.

* The memory allocation configuration for the Java Virtual Machine (JVM) used by the proxy service.
  Allowed values are:
    * *d* - default, adds `-Xms100m -Xmx512m` config to the JVM options in `XROAD_PROXY_PARAMS` in `/etc/xroad/services/local.properties` file;

    * *r* - recommended, adds recommended Xms and Xmx values based on total memory in current server to the JVM options in `XROAD_PROXY_PARAMS` in `/etc/xroad/services/local.properties` file;

    * `<initialSize>[k|m|g] <maxSize>[k|m|g]` - custom values, which will be transformed to `-Xms<initialSize>[k|m|g] -Xmx<maxSize>[k|m|g]`.

  Note that in all cases `/etc/xroad/services/local.properties` file is updated so that `XROAD_PROXY_PARAMS` property contains new memory configs in the end of any other already present options there.

#### 2.7.1 Provisioning TLS certificates

TLS certificates for the user interface, the information system access point and gRPC services are automatically provisioned at the application startup, using OpenBao PKI secrets engine (package `xroad-secret-store-local`).

The installation asks for the names of the certificates of the **user interface and management REST API** (`proxy-ui-api`) and of the **HTTPS access point of information systems** (`proxy`) (**reference data: 1.9; 1.11; 1.12**) and stores the answers. The suggested *Subject Common Name* is the name from the command `hostname -f`. The suggested alternative names (*subjectAltName*) are the IP addresses and the hostnames that are detected from the operating system.

* The *Subject Common Name* is a hostname in the format `server.domain.tld`.
* All IP addresses and domain names in use must be entered as alternative names in the format `IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld`.

**Changing the certificate names**

A service creates its certificate when it starts and the certificate is missing. It reads the names only then, so changing the names has no effect on a certificate that already exists. To get a certificate with new names, set the names, delete the key and restart the service that uses it.

1. Set the names, once for each module:

   ```bash
   sudo /usr/share/xroad/scripts/write_tls_config.sh set proxy-ui-api server.domain.tld "IP:1.2.3.4,DNS:servername" --yes
   sudo /usr/share/xroad/scripts/write_tls_config.sh set proxy server.domain.tld "IP:1.2.3.4,DNS:servername" --yes
   ```

2. Delete the keys. The commands use the OpenBao command line tool `bao`. The token is in `/etc/openbao/root-token`. If `bao` does not trust the secret store certificate, set `BAO_CACERT` to the CA certificate file.

   ```bash
   export BAO_ADDR=https://127.0.0.1:8200
   export BAO_TOKEN=$(sudo cat /etc/openbao/root-token)
   bao kv delete xrd-secret/tls/admin-service
   bao kv delete xrd-secret/tls/internal
   ```

3. Restart the services:

   ```bash
   sudo systemctl restart xroad-proxy-ui-api xroad-proxy
   ```

The new access point certificate replaces an imported certificate. The client information systems must trust the new certificate.

The TLS certificate for the dataspace services is not set at installation. It is enrolled later, with ACME or with a certificate signing request (CSR) in the user interface.

**Client information system ports.** The Security Server accepts connections from the client information systems on port 8080 (HTTP) and port 8443 (HTTPS) by default. The country profile `EE` sets the ports 80 and 443 (see [2.7.2 Country profile](#272-country-profile)).

#### 2.7.2 Country profile

A country profile is a set of default values for system parameters that fit the rules of one country. The profiles are part of the product. A server without a country package uses only the default values of X-Road.

The profile files are in the X-Road source code, in the directory `src/lib/properties-core/src/main/resources/xroad-config/country-profile/`. There is one YAML file for each profile, named `<CC>.yaml`, where `<CC>` is the upper case country code. The files define the values of the profiles.

To use a country profile, install the country package `xroad-connector-<cc>` in place of the base package `xroad-connector`. Here `<cc>` is the lower case country code. To list the available country packages, run:

```bash
apt-cache search xroad-connector-
```

Then install the package of your country. For example:

```bash
sudo apt install xroad-connector-<cc>
```

A country package installs `xroad-connector` and `xroad-opmonitor`, so no other package is needed. The country profile switches operational monitoring on. The same command adds a country profile to a server that has only the base package. Only one country package can be installed on a server. On the first installation of a country package, the X-Road services are restarted so that they load the profile.

If you remove a country package, the X-Road services keep the profile until their next restart.

The country profile is not part of the configuration backup. To restore a backup on a server that must use a country profile, install the same country package on that server before the restore.

The value of a system parameter comes from the first of these sources that has a value:

1. The value that you saved for the system parameter in the admin user interface or in the configuration database. It always wins over the country profile.
2. The value of the country profile.
3. The default value of X-Road.

To see where a value comes from, open **Settings > System Parameters** in the admin user interface. The **Current Value** column shows the value that the server uses after the restart that the user interface asks for when you save a change. The **Source** column shows its origin:

| Source                 | Meaning                                                    |
|------------------------|------------------------------------------------------------|
| `Database`             | A value that an operator saved for the system parameter.   |
| `Country profile <CC>` | The value of the profile of the installed country package. |
| `Default`              | The default value of X-Road.                               |

#### 2.7.3 DID and DSP ports

The Security Server serves the documents of its decentralized identifiers (DIDs) on the DID port and the Dataspace Protocol (DSP) on the DSP port. The defaults are 7183 for the DID port and 8183 for the DSP port.

The DIDs carry the address under which the Security Server is registered, together with the DID port. Register the Security Server under a DNS name that contains only ASCII characters, not an IP address: the dataspace TLS certificate supports only DNS names as subject alternative names.

The ports are chosen once, on the first installation, before the services start. A DID cannot change its port after it is bound, so the installation never asks for the ports again and never changes them later.

The identity hub (`xroad-ds-identity-hub`) serves the DID documents on the stored DID port, and the control plane (`xroad-ds-control-plane`) serves the Dataspace Protocol on the stored DSP port. Each service reads its key when it starts. When a key has no row, the service uses the default port. The services open the two ports only after the dataspace TLS certificate is stored (see [2.7.1 Provisioning TLS certificates](#271-provisioning-tls-certificates)), so the ports are closed right after the installation.

Each port must be a number from 1024 to 65535, and the DID port must differ from the DSP port. Leading zeros are ignored (`08183` is `8183`). A port that equals its default is not stored, because a missing row means the default. A port that differs from its default is stored in the `serverconf` database as the key `xroad.dsp.did-port` or `xroad.dsp.dsp-port`, before the identity hub, the control plane and the admin service (`xroad-ds-identity-hub`, `xroad-ds-control-plane`, `xroad-proxy-ui-api`) start. The installation stops with an error when a port cannot be stored, or when an answer is not valid. A key that already has a row keeps its value.

**Ubuntu packages**

`apt` asks for the DID port and the DSP port on the first installation of the package `xroad-proxy`, with the defaults filled in. An invalid answer is asked again. To answer them in advance, preseed the answers before the installation. The owner is `xroad-proxy` and the keys are `xroad-common/did-port` and `xroad-common/dsp-port`:

```bash
echo "xroad-proxy xroad-common/did-port string 7190" | sudo debconf-set-selections
echo "xroad-proxy xroad-common/dsp-port string 8190" | sudo debconf-set-selections
```

A non-interactive installation without preseeded answers uses the defaults. An invalid preseeded value stops the installation.

**Installer script**

The Security Server installer script (`xroad-installer.sh`) asks for the two ports on a first installation. To answer them in advance, set these keys in the configuration file that you pass with `--config-file`. The file `xroad-installer.conf.sample` that comes with the installer shows both keys.

| Key              | Meaning                                            | Default |
|------------------|----------------------------------------------------|---------|
| `XROAD_DID_PORT` | The DID port, which serves the DID documents.      | 7183    |
| `XROAD_DSP_PORT` | The DSP port, which serves the Dataspace Protocol. | 8183    |

The value rules are the same as above: a number from 1024 to 65535, and the two ports must differ. A key that is not set is asked for interactively. The script asks for the ports and applies them on the first installation only. It does not ask when the Security Server is already installed, or when the host is a secondary node.

**Reinstall, upgrade and reconfigure**

A reinstall, a package upgrade and `sudo dpkg-reconfigure xroad-proxy` neither ask for the ports nor change them. An upgrade from X-Road 7.8 to X-Road 8 runs the upgrade wizard, which asks for the ports once, see the [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md#operator-choices). Changing them after the upgrade is not supported: the upgraded server is already registered, so its DIDs are bound soon after X-Road 8 starts.

To use other ports on a server that was installed with the defaults, before the server is registered and its DIDs are bound, write the rows by hand and restart the services that read them:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.dsp.did-port 7190 --yes
sudo /usr/share/xroad/scripts/db_property.sh set xroad.dsp.dsp-port 8190 --yes
sudo systemctl restart xroad-ds-identity-hub xroad-ds-control-plane xroad-proxy-ui-api
```

The checks of the installation do not run for rows written by hand. Use values that follow the rules above.

**The ports cannot change after the DIDs are bound.** This rule includes a hand edit of the stored value. The server does not block such an edit. A bound DID keeps the old DID port. Once the Security Server has published its DSP base URL, the published DSP base URL keeps the old DSP port. The identity hub and the control plane listen on the new ports, so peers cannot reach them. For a DSP port edit, the Security Server then shows the mismatch signal `dsp_base_url_mismatch` (see section [27.2](ug-ss_x-road_6_security_server_user_guide.md#272-host-status-and-mismatch-signals) of the Security Server User Guide). For a DID port edit, it shows no signal. Set the ports once, before the DIDs are bound.

**Secondary nodes**

A secondary node of a cluster neither asks for the ports nor stores them, because the primary node owns the rows. The packages treat the host as a secondary node when one of these holds:

* `/etc/xroad/conf.d/node.ini` has the value `secondary` (the legacy value `slave` also counts) for `type` in the `[node]` section before the packages are installed. The directory does not exist before the installation, so create it by hand:

  ```bash
  sudo mkdir -p /etc/xroad/conf.d
  printf '[node]\ntype=secondary\n' | sudo tee /etc/xroad/conf.d/node.ini
  ```

* The environment variable `XROAD_IGNORE_DATABASE_SETUP` is set, with any value. This is the supported switch for installing a secondary node. It also makes the packages skip their database setup, so use it only for a node that uses the database of the primary node.

A node that was installed first and made a secondary later, as described in the [External Load Balancer Installation Guide](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md), has port rows in its own local database when ports other than the defaults were chosen at its installation. The rows are unused once the node uses the database shared by the cluster.

**Firewall**

The DID port must accept inbound connections from the Central Server and from other Security Servers, which fetch DID documents from it. Other Security Servers send Dataspace Protocol messages to the DSP port. When a port differs from its default, change the firewall rules to match.

### 2.8 Post-Installation Checks

#### 2.8.1 Starting the services

The packages for Ubuntu enable the X-Road services and start them at the end of the installation, together with the services of the database and of the secret store: `postgresql`, `openbao` and `xroad-secret-store-local`. No command is needed to start them. To check the state of the services, do the checks in section [2.8.2 Checking the installation](#282-checking-the-installation). To start the three main services by hand, for example after you stopped them, run:

```bash
sudo systemctl start xroad-proxy xroad-ds-control-plane xroad-ds-identity-hub
```

The identity hub and the control plane are active after the installation, but they open the DID and DSP ports only when the dataspace TLS certificate is stored (see [2.7.1 Provisioning TLS certificates](#271-provisioning-tls-certificates)).

#### 2.8.2 Checking the installation

The installation is successful if system services are started and the user interface is responding.

* Ensure from the command line that X-Road services, OpenBao and PostgreSQL are in the `running` state (example output follows). The unit of PostgreSQL is `postgresql@16-main.service` on Ubuntu 24.04 and `postgresql@18-main.service` on Ubuntu 26.04:
  ```bash
  sudo systemctl list-units "xroad-*" openbao.service "postgresql@*"

  UNIT                              LOAD   ACTIVE SUB     DESCRIPTION
  openbao.service                  loaded active running "OpenBao - A tool for managing secrets"
  postgresql@16-main.service       loaded active running PostgreSQL Cluster 16-main
  xroad-auxiliary-service.service   loaded active running X-Road auxiliary service
  xroad-base.service               loaded active exited  X-Road initialization
  xroad-confclient.service         loaded active running X-Road confclient
  xroad-ds-control-plane.service   loaded active running X-Road DS Control Plane
  xroad-ds-identity-hub.service    loaded active running X-Road DS Identity Hub
  xroad-monitor.service            loaded active running X-Road Monitor
  xroad-proxy-ui-api.service       loaded active running X-Road Proxy UI REST API
  xroad-proxy.service              loaded active running X-Road Proxy
  xroad-secret-store-local.service loaded active exited  X-Road OpenBao Auto Init Service
  xroad-signer.service             loaded active running X-Road signer
  ```
* Ensure that the Security Server user interface at https://SECURITYSERVER:4000/ (**reference data: 1.9; 1.7**) can be opened in a Web browser. To log in, use the account name chosen during the installation (**reference data: 1.4**). While the user interface is still starting up, the Web browser may display a connection refused -error.

### 2.9 Installing the Support for Environmental Monitoring

The support for environmental monitoring functionality on a Security Server is provided by package xroad-monitor that is installed by default. The package installs and starts the `xroad-monitor` process that will gather and make available the monitoring information.

### 2.10 Installing an External Operational Monitoring Daemon

A standalone operational monitoring daemon runs on a host that is not the Security Server. This section describes how to install it on Ubuntu. For RHEL, see section 2.10 of the [Security Server Installation Guide for RHEL](ig-ss_x-road_v8_security_server_installation_guide_for_rhel.md#210-installing-an-external-operational-monitoring-daemon). The configuration of the daemon is in section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. This section does not repeat it.

**Prerequisites**

* The host runs Ubuntu Server 24.04 or 26.04 LTS on a x86-64 platform (see [2.1](#21-prerequisites-to-installation)).
* The host has the locale settings of section [2.4](#24-preparing-os) and the X-Road package repository of section [2.5](#25-setup-package-repositories). The host needs no X-Road administrator user. Do not add the OpenBao package repository: the host needs no OpenBao and no secret store.
* The database of the daemon is a local PostgreSQL 15 or later. The package `xroad-database-local` installs it.
* The host has the same X-Road version as the Security Server that it serves.

**Installation**

Run the following command to install the packages:

```bash
sudo apt install xroad-opmonitor xroad-database-local
```

The installation creates the database `op-monitor` and its database roles in the local PostgreSQL server on 127.0.0.1 and writes the connection properties to `/etc/xroad/db.properties` (see [Annex A](#annex-a-security-server-default-database-properties)). A remote database is not covered by this guide.

The daemon cannot run before the host is configured, so its first start after the installation fails. Continue with section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide.

**Verification**

* Ensure that the package is installed and that the database properties of the daemon exist. The command prints the property names only:

  ```bash
  sudo systemctl list-units --all "xroad-*" "postgresql@*"
  sudo grep -E '^xroad\.db\.op-monitor\.hibernate\.' /etc/xroad/db.properties | cut -d= -f1
  ```

  The first command must list `xroad-opmonitor.service` as `loaded`. Until the host is configured, the daemon is not active: its state is `activating` (`auto-restart`) or `failed`. Example output, for Ubuntu 24.04 (on Ubuntu 26.04 the PostgreSQL unit is `postgresql@18-main.service`):

  ```text
  UNIT                       LOAD   ACTIVE     SUB          DESCRIPTION
  postgresql@16-main.service loaded active     running      PostgreSQL Cluster 16-main
  xroad-base.service         loaded active     exited       X-Road initialization
  xroad-opmonitor.service    loaded activating auto-restart X-Road opmonitor daemon
  ```

  The second command must list six property names, as in [Annex A](#annex-a-security-server-default-database-properties).

### 2.11 Installing the Support for Hardware Tokens

The Security Server supports hardware security tokens (smartcard, USB token, Hardware Security Module). The X-Road packages include the support, so no additional package is installed. To use a hardware token, act as follows.

1. Install and configure a PKCS\#11 driver for the hardware token according to the manufacturer's instructions.

2. Add the module to the `xroad.signer.modules` configuration property. The settings of a module and the `db_property.sh` commands are described in section [2.7 Hardware Tokens](ug-cp_x-road_v8_configuration_proxy_manual.md#27-hardware-tokens) of the X-Road 8: Registry Proxy Manual.

3. Restart the `xroad-signer` service. The signer reads the module configuration only at startup.

   ```bash
   sudo systemctl restart xroad-signer
   ```

The authentication keys of the Security Server exist only on the software token. They cannot be generated on a hardware token, see section [3.2.1](ug-ss_x-road_6_security_server_user_guide.md#321-generating-an-authentication-key) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

## 3 Security Server Initial Configuration

Do the initial configuration in the Security Server user interface, as described in section [2.5 Initial Configuration](ug-ss_x-road_6_security_server_user_guide.md#25-initial-configuration) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. Configure backup encryption as described in section [13.4](ug-ss_x-road_6_security_server_user_guide.md#134-backup-encryption-configuration) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

## 4 Installation Error handling

### 4.1 Locale Not Available

If the `locale` command prints the error message

```
locale: Cannot set LC_ALL to default locale: No such file or directory
```

the locale is not available. Set it as in [2.4](#24-preparing-os), then run:

```bash
sudo update-locale LANG=en_US.UTF-8
```

### 4.2 Database Setup Failed

If the installation stops with one of the following messages, the database setup scripts could not prepare the database.

* `Unable to determine PostgreSQL version. Check the address, the port, the firewall and the credentials of the database role. Minimum required version is 15.`

  The script cannot connect to the database server. Check the database host and port, the firewall and the credentials of the database administrator role, then complete the installation as shown at the end of this section.

* `PostgreSQL version <N> is not supported. Minimum required version is 15.`

  Install PostgreSQL 15 or newer, or use a remote database server of version 15 or newer, see [2.6.2](#262-remote-database-setup).

* `Creating database '<name>' on '<host>' failed, please check database availability and configuration in <file> and <file>`

  The database server is not available, or the database administrator role cannot create the database or the roles. Check the database server. If the message names files, check these files too. The message of the OpenBao secret store (`xroad-secret-store-local`) names no files.

* `Logging in as database role '<role>' failed after database setup. If the role already existed, its password differs from the one in <file>: set the stored password to match the role and rerun.`
* `Logging in as database role '<role>' failed. Database '<name>' already exists and <file> stores a password for it, so nothing was changed. Set the stored password to match the role and rerun.`

  The role already exists with another password. Set the password of the role in the database to the value stored in the named file, or the stored value to the password of the role. For the role `openbao`, see [Annex B](#annex-b-default-database-users).

* `Database setup failed. ABORTING.`

  The packages `xroad-proxy`, `xroad-opmonitor`, `xroad-ds-control-plane` and `xroad-ds-identity-hub` print it after one of the messages above. The package `xroad-secret-store-local` prints one of the messages above and no `ABORTING` line, then stops. Fix the cause and complete the installation:

```bash
sudo apt-get -f install
```

### 4.3 Different Versions of xroad-\* Packages after Successful Upgrade

Sometimes, after using the `sudo apt-get upgrade` command, some of the packages are not upgraded. The command does not install new packages. When the upgrade needs a new package, the packages that depend on it stay at the old version.

To be sure that the packages are installed correctly, use `sudo apt full-upgrade`.

### 4.4 ERROR: Upgrade Supported from Version X.Y.Z or Newer

The following error message may come up during the Security Server upgrade:

`ERROR: Upgrade supported from <version> or newer`

In some packages the message reads `ERROR: Upgrade supported from version <version> or newer`.

The currently installed X-Road version is older than the minimum version for a direct upgrade. Upgrade the Security Server to the minimum version first and then to the target version. The minimum version is 7.8.0. For the upgrade steps, see the [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md).

### 4.5 OpenBao Package Not Found

The package `xroad-secret-store-local` needs the package `openbao` from the OpenBao package repository. If the repository is not added, `apt` does not stop when it installs `xroad-connector`: it selects the package `xroad-secret-store-remote` instead, which does not need OpenBao. The Security Server then does not use the local OpenBao secret store of this guide. To check which package is selected before the installation, run `apt-cache policy openbao`. The line `Candidate:` must show a version of 2.7.0 or later. If it shows `(none)`, add the repository as in [2.5](#25-setup-package-repositories) and run `sudo apt-get update` before the installation.

If `apt` stops with a message that the package `openbao` is not installable, for example

```
xroad-secret-store-local : Depends: openbao (>= 2.7.0) but it is not installable
```

then the OpenBao package repository is not added, or the repository has no version 2.7.0 or later for the platform. On Ubuntu 26.04, the message has the text `xroad-secret-store-local:amd64 Depends openbao (>= 2.7.0)` followed by `but none of the choices are installable`. Add the repository as in [2.5](#25-setup-package-repositories), run `sudo apt-get update` and run the installation command again, for example:

```bash
sudo apt install xroad-connector
```

### 4.6 Java 25 Not Available

If `apt` stops with a message that the package `openjdk-25-jre-headless` is not installable, for example

```
xroad-base : Depends: openjdk-25-jre-headless but it is not installable or
                      java25-runtime-headless but it is not installable or
                      java25-runtime but it is not installable
```

then the package repositories of the operating system do not offer Java 25. On Ubuntu 24.04, the package is in the `universe` component of the `noble-updates` and `noble-security` repositories: check that they are enabled. On Ubuntu 26.04, the package is in the `main` component of the `resolute`, `resolute-updates` and `resolute-security` repositories. The X-Road packages also need packages from the `universe` component, for example `rlwrap` and `crudini`, on both releases. Then run `sudo apt-get update` and run the installation command again, for example `sudo apt install xroad-connector`.

### 4.7 Invalid DID or DSP Port

The installation asks for the DID port and the DSP port, see [2.7.3](#273-did-and-dsp-ports). A port must be a number from 1024 to 65535, and the two ports must be different. If an answer is not valid, the installation shows the message "Invalid DID or DSP port, please fix issues" with one of the following texts and asks again:

* `The DID port '<value>' is not a number from 1024 to 65535.`
* `The DSP port '<value>' is not a number from 1024 to 65535.`
* `The DID port and the DSP port must be different, both are '<value>'.`

If the answers are preseeded and the installation does not ask for them, it stops with one of the following messages and then with `Failed to store the DID and DSP ports. ABORTING.`:

* `FATAL: Invalid DID port '<value>': expected a number from 1024 to 65535.`
* `FATAL: Invalid DSP port '<value>': expected a number from 1024 to 65535.`
* `FATAL: The DID port and the DSP port must be different, both are '<value>'.`
* `FATAL: the DID port and the DSP port must be different, both are '<value>' (xroad.dsp.did-port=<value>, xroad.dsp.dsp-port=<value>)` (the two stored values are equal)
* `FATAL: failed to read the row <key> from the database`
* `FATAL: failed to store xroad.dsp.did-port=<value> in the database`
* `FATAL: failed to store xroad.dsp.dsp-port=<value> in the database`
* `FATAL: Failed to store the DID port '<value>' and the DSP port '<value>'.`

If the message names the database, check that the database is running and reachable. Otherwise, correct the preseeded answers. Then run `sudo apt-get -f install`. A stored port is never changed by the installation, see [2.7.3](#273-did-and-dsp-ports).

## Annex A Security Server Default Database Properties

`/etc/xroad/db.properties`

```properties
# connection.url format: jdbc:postgresql://<hostname>:<port>/<database name>

xroad.db.serverconf.hibernate.connection.url = jdbc:postgresql://127.0.0.1:5432/serverconf
xroad.db.serverconf.hibernate.connection.username = serverconf
xroad.db.serverconf.hibernate.connection.password = <randomly generated password>
xroad.db.serverconf.hibernate.connection.driver_class = org.postgresql.Driver
xroad.db.serverconf.hibernate.dialect = org.hibernate.dialect.PostgreSQLDialect
xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema = serverconf,public
xroad.db.serverconf.hibernate.jdbc.use_streams_for_binary = true

xroad.db.messagelog.hibernate.connection.url = jdbc:postgresql://127.0.0.1:5432/messagelog
xroad.db.messagelog.hibernate.connection.username = messagelog
xroad.db.messagelog.hibernate.connection.password = <randomly generated password>
xroad.db.messagelog.hibernate.connection.driver_class = org.postgresql.Driver
xroad.db.messagelog.hibernate.hikari.dataSource.currentSchema = messagelog,public
xroad.db.messagelog.hibernate.jdbc.use_streams_for_binary = true

xroad.db.ds-control-plane.hibernate.connection.url = jdbc:postgresql://127.0.0.1:5432/ds-control-plane?currentSchema=ds-control-plane
xroad.db.ds-control-plane.hibernate.connection.username = ds-control-plane
xroad.db.ds-control-plane.hibernate.connection.password = <randomly generated password>
xroad.db.ds-control-plane.hibernate.connection.driver_class = org.postgresql.Driver
xroad.db.ds-control-plane.hibernate.hikari.dataSource.currentSchema = ds-control-plane,public
xroad.db.ds-control-plane.hibernate.jdbc.use_streams_for_binary = true

xroad.db.ds-identity-hub.hibernate.connection.url = jdbc:postgresql://127.0.0.1:5432/ds-identity-hub?currentSchema=ds-identity-hub
xroad.db.ds-identity-hub.hibernate.connection.username = ds-identity-hub
xroad.db.ds-identity-hub.hibernate.connection.password = <randomly generated password>
xroad.db.ds-identity-hub.hibernate.connection.driver_class = org.postgresql.Driver
xroad.db.ds-identity-hub.hibernate.hikari.dataSource.currentSchema = ds-identity-hub,public
xroad.db.ds-identity-hub.hibernate.jdbc.use_streams_for_binary = true

xroad.db.op-monitor.hibernate.connection.url = jdbc:postgresql://127.0.0.1:5432/op-monitor
xroad.db.op-monitor.hibernate.connection.username = opmonitor
xroad.db.op-monitor.hibernate.connection.password = <randomly generated password>
xroad.db.op-monitor.hibernate.connection.driver_class = org.postgresql.Driver
xroad.db.op-monitor.hibernate.hikari.dataSource.currentSchema = opmonitor,public
xroad.db.op-monitor.hibernate.jdbc.use_streams_for_binary = true

```

The installation of the package `xroad-opmonitor` writes the operational monitoring block.

## Annex B Default Database Users

| User             | Database   | Privileges               | Description                                                                              |
|------------------|------------|--------------------------|------------------------------------------------------------------------------------------|
| serverconf       | serverconf | TEMPORARY,CONNECT        | The database user used to read/write the serverconf database during application runtime. |
| serverconf_admin | serverconf | CREATE,TEMPORARY,CONNECT | The database user used to create/update the serverconf schema.                           |
| messagelog       | messagelog | TEMPORARY,CONNECT        | The database user used to read/write the messagelog database during application runtime. |
| messagelog_admin | messagelog | CREATE,TEMPORARY,CONNECT | The database user used to create/update the messagelog schema.                           |
| opmonitor        | op-monitor | TEMPORARY,CONNECT        | The database user used to read/write the op-monitor database during application runtime. |
| opmonitor_admin  | op-monitor | CREATE,TEMPORARY,CONNECT | The database user used to create/update the op-monitor schema.                           |
| ds-control-plane | ds-control-plane | TEMPORARY,CONNECT | The database user used to read/write the dataspace control plane database during application runtime. |
| ds-control-plane_admin | ds-control-plane | CREATE,TEMPORARY,CONNECT | The database user used to create/update the dataspace control plane schema. |
| ds-identity-hub  | ds-identity-hub | TEMPORARY,CONNECT | The database user used to read/write the dataspace identity hub database during application runtime. |
| ds-identity-hub_admin | ds-identity-hub | CREATE,TEMPORARY,CONNECT | The database user used to create/update the dataspace identity hub schema. |
| openbao          | openbao    | CREATE,TEMPORARY,CONNECT | The database user for local OpenBao (package `xroad-secret-store-local`)                 |
| postgres         | ALL        | ALL                      | PostgreSQL database default superuser.                                                   |

If a database role already exists and its password differs from the one stored in `db.properties`, the installation stops with the message "Logging in as database role '<role>' failed". Set the stored password in `db.properties` to match the role and rerun the installation.

For the role `openbao`, the stored password is not in `db.properties`. It is in `/etc/openbao/xroad-openbao.env` (see [Annex C](#annex-c-xroad-secret-store-local-default-configuration)).

The package setup scripts create the database roles. If they already exist, on PostgreSQL 16 and later the master user needs ADMIN OPTION on them.

## Annex C `xroad-secret-store-local` default configuration

Local Secret Store uses OpenBao for secrets storage. The default configuration files are located in `/etc/openbao/`, except the OpenBao configuration file.<br/>
Files:<br/>
`/usr/share/xroad/openbao/xroad-openbao.hcl` - OpenBao configuration file, shipped by the package. Contains the loopback listener and the storage options. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. A Security Server is a single node and has no node configuration file. `/usr/share/xroad/scripts/secret-store-cluster-config.sh --single-node` removes `/etc/xroad-secret-store/node.hcl` if it exists.<br/>
`xroad-openbao.env` - OpenBao database connection and credentials. Owner `openbao:xroad`, mode `640`.<br/>
`root-token` - root OpenBao token.<br/>
`unseal-keys` - OpenBao unseal keys.


