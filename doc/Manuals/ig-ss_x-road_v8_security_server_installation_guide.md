# Security Server Installation Guide for Ubuntu <!-- omit in toc -->

**X-ROAD 8**

Version: 1.11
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
| 23.11.2026 | 1.6     | Added section 2.9 about installing an external operational monitoring                              | Eneli Reimets     |
| 26.11.2026 | 1.7     | Update network diagram and port listings, add the table of network interface ports                 | Petteri Kivimäki  |
| 27.11.2026 | 1.8     | One memory figure (5 GiB), dataspace units in the post-installation check, registered address rule | Andres Rosenthal  |
| 01.12.2026 | 1.9     | Added the installer script port keys and the fixed-after-binding port rule                         | Justas Samuolis   |
| 03.12.2026 | 1.10    | Add system DID registration request                                                                | Petteri Kivimäki  |
| 07.12.2026 | 1.11    | Updated requirements, installation steps and initial configuration                                 | Stefan Cvetkovski |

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
  - [2.6 Security Server Installation](#26-security-server-installation)
    - [2.6.1 Provisioning TLS certificates](#261-provisioning-tls-certificates) 
    - [2.6.2 Country profile](#262-country-profile)
    - [2.6.3 DID and DSP ports](#263-did-and-dsp-ports)
    - [2.6.4 Remote database](#264-remote-database)
  - [2.7 Post-Installation Checks](#27-post-installation-checks)
  - [2.8 Installing the Support for Environmental Monitoring](#28-installing-the-support-for-environmental-monitoring)
  - [2.9 Installing an External Operational Monitoring Daemon](#29-installing-an-external-operational-monitoring-daemon)
- [3 Security Server Initial Configuration](#3-security-server-initial-configuration)
  - [3.1 Prerequisites](#31-prerequisites)
  - [3.2 Reference Data](#32-reference-data)
  - [3.3 Configuration](#33-configuration)
    - [3.3.1 Initialization](#331-initialization)
    - [3.3.2 Certificates and registration](#332-certificates-and-registration)
  - [3.4 Configuring Firewall](#34-configuring-firewall)
    - [3.4.1 Accepting Connections](#341-accepting-connections)
  - [3.5 Configuring Configuration Backup Encryption](#35-configuring-configuration-backup-encryption)
  - [3.6 Enabling ACME Support and EC Keys](#36-enabling-acme-support-and-ec-keys)
    - [3.6.1 ACME](#361-acme)
    - [3.6.2 EC keys](#362-ec-keys)
  - [3.7 System DID Registration](#37-system-did-registration)
- [4 Installation Error handling](#4-installation-error-handling)
  - [4.1 Locale Not Available](#41-locale-not-available)
  - [4.2 Database Setup Failed](#42-database-setup-failed)
  - [4.3 Different Versions of xroad-\* Packages after Successful Upgrade](#43-different-versions-of-xroad--packages-after-successful-upgrade)
  - [4.4 ERROR: Upgrade Supported from X.Y.Z or Newer](#44-error-upgrade-supported-from-xyz-or-newer)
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

1. <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road 7. Security Server User Guide. Document ID: [UG-SS](ug-ss_x-road_6_security_server_user_guide.md)
2. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md)

## 2 Installation

### 2.1 Prerequisites to Installation

The Security Server is officially supported on the following platforms:

* Ubuntu Server 24.04 and 26.04 Long-Term Support (LTS) operating system on a x86-64 platform.

The software can be installed both on physical and virtualized hardware.


### 2.2 Reference Data

*Note*: The information in empty cells should be determined before the server’s installation, by the person performing the installation.

**Caution**: Data necessary for the functioning of the operating system is not included.


| **Ref** |                                                                                                                      | **Explanation**                                                                                                                                                                                                                                                                            |
|---------|----------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1.0     | Ubuntu 24.04 or 26.04 (x86-64)<br>5 GiB RAM, 3 GB free disk space                                                     | Minimum requirements, including the dataspace services and environmental monitoring (`xroad-monitor`, installed by default). Operational monitoring (`xroad-opmonitor`) is not in the base package: it comes with a country package (see [2.6.2](#262-country-profile)). To install it on the Security Server host, run `sudo apt install xroad-opmonitor`. To install it on another host, see [2.9](#29-installing-an-external-operational-monitoring-daemon).                                                                                                                                                                                   |
| 1.1     | https://artifactory.niis.org/xroad8-snapshot-deb                                                                     | X-Road package repository                                                                                                                                                                                                                                                                  |
| 1.2     | https://artifactory.niis.org/api/gpg/key/public                                                                      | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index) |
| 1.3   | https://pkgs.openbao.org/deb                                                                                         | OpenBao package repository. The Security Server packages need the package `openbao` 2.7.0 or later from it                                                                                                                                                                                 |
| 1.4     |                                                                                                                      | Account name in the user interface                                                                                                                                                                                                                                                         |
| 1.5     | **Inbound ports from external network**                                                                              | Ports for inbound connections from the external network to the Security Server                                                                                                                                                                                                             |
| &nbsp;  | TCP 80                                                                                                               | Incoming ACME challenge requests from ACME servers                                                                                                                                                                                                                                         |
| &nbsp;  | TCP 5500                                                                                                             | Message exchange between Security Servers                                                                                                                                                                                                                                                  |
| &nbsp;  | TCP 5577                                                                                                             | Querying of OCSP responses between Security Servers                                                                                                                                                                                                                                        |
| &nbsp;  | TCP 7183                                                                                                             | DID documents, fetched by the Central Server and by other Security Servers. Default; chosen at installation, see [2.6.3](#263-did-and-dsp-ports)                                                                                                                                           |
| &nbsp;  | TCP 7184                                                                                                             | Security Token Service, called by the Security Server itself through its public hostname                                                                                                                                                                                                   |
| &nbsp;  | TCP 7185                                                                                                             | Credentials API, called by other Security Servers to verify membership credentials and by the Central Server to deliver issued credentials                                                                                                                                                 |
| &nbsp;  | TCP 8183                                                                                                             | Dataspace Protocol messages from other Security Servers. Default; chosen at installation, see [2.6.3](#263-did-and-dsp-ports)                                                                                                                                                              |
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
| 1.13    | &lt;host name or IP address&gt;:&lt;port&gt;                                                                         | Host and port of the remote database server (remote database only), see [2.6.4](#264-remote-database)                                                                                                                                                                                     |
| 1.14    | &lt;master user name&gt; and &lt;password&gt;                                                                        | Master user of the remote database server and its password (remote database only), see [2.6.4](#264-remote-database)                                                                                                                                                                      |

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
| Out                 | Security Server                                          | Remote PostgreSQL server                                 | 5432 (default)                    | tcp          | Remote database only, see [2.6.4](#264-remote-database)                                                                                                                               |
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

\* Chosen at installation, see [2.6.3](#263-did-and-dsp-ports) for details.

The table below lists the open ports for Security Server components, and explains how each port is used. Open these ports in the firewall only to the sources listed in the table above.

| **Component**           | **Ports**  | **Protocol** | **Note**                                                                                                                                                                                                     |
|-------------------------|------------|--------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Proxy                   | 5500       | tcp          | Receives service request messages from other Security Servers.                                                                                                                                               |
| Proxy                   | 5577       | tcp          | Serves the OCSP responses of the Security Server's authentication certificates to other Security Servers.                                                                                                    |
| Proxy                   | 8080, 8443 | tcp          | Receives requests from client information systems over HTTP and HTTPS. Internal network only.                                                                                                                |
| Proxy                   | other      | tcp          | Health check interface for monitoring systems. Disabled by default, the default port is 5588 when it is enabled. Internal network only.                                                                      |
| Admin service           | 4000       | tcp          | User interface and management REST API. Internal network only.                                                                                                                                               |
| Admin service           | 80         | tcp          | Receives ACME HTTP challenge requests from the ACME server when certificates are ordered with ACME.                                                                                                          |
| Dataspace identity hub  | 7183       | tcp          | Serves the Security Server's DID documents, which the Central Server and other Security Servers fetch to verify its identity and signed tokens. Chosen at installation, see [2.6.3](#263-did-and-dsp-ports). |
| Dataspace identity hub  | 7184       | tcp          | Security Token Service, which the control plane uses to get signed identity tokens for its outgoing Dataspace Protocol messages. Reached through the Security Server's own public hostname.                  |
| Dataspace identity hub  | 7185       | tcp          | Serves the Credentials API that other Security Servers query for the X-Road membership credential, and the Central Server's Issuer Service delivers issued credentials to it.                             |
| Dataspace control plane | 8183       | tcp          | Dataspace Protocol endpoint for catalog requests, contract negotiations and transfer processes with other Security Servers. Chosen at installation, see [2.6.3](#263-did-and-dsp-ports).                     |

The table below lists the open ports for Security Server components utilizing the _loopback_ interface. A loopback interface is a virtual network interface on a computer, facilitating self-communication for processes and applications. This enables local communication and the ports must be accessible locally.

| **Component**                 | **Ports** | **Protocol** | **Note**                                                   |
|-------------------------------|-----------|--------------|------------------------------------------------------------|
| PostgreSQL database           | 5432      | tcp          | Default PostgreSQL port. Local database only               |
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
* a Java 25 runtime. The X-Road packages depend on `openjdk-25-jre-headless` (or another package that provides `java25-runtime-headless` or `java25-runtime`). `apt` installs it from the Ubuntu archive together with the X-Road packages, so no extra step is needed. An older Java version is not enough;
* the package `openbao` 2.7.0 or later, from the OpenBao package repository (**reference data: 1.3**). The package `xroad-secret-store-local` depends on it. Add the repository in section [2.5](#25-setup-package-repositories). Without it, `apt` installs `xroad-secret-store-remote` instead of the local secret store and shows no error (see [4.5](#45-openbao-package-not-found));
* if the Security Server is separated from other networks by a firewall and/or NAT, the necessary connections to and from the Security Server are allowed (**reference data: 1.5; 1.6; 1.7; 1.8**). The enabling of auxiliary services which are necessary for the functioning and management of the operating system (such as DNS, NTP, and SSH) stay outside the scope of this guide;
* the DID port (default 7183), the credentials port 7185, the Security Token Service port 7184 and the DSP port (default 8183) are allowed for inbound connections (**reference data: 1.5**). The DID and DSP ports are chosen at installation, see [2.6.3 DID and DSP ports](#263-did-and-dsp-ports);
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

Update package repository metadata:
```bash
sudo apt update
```

### 2.6 Security Server Installation

To use a database on another host, first do steps 1 to 3 of [2.6.4 Remote database](#264-remote-database). Without them, the command below installs a local PostgreSQL server.

Issue the following command to install the Security Server packages:

```bash
sudo apt install xroad-securityserver
```

To use a country profile, install a country package instead. See [2.6.2 Country profile](#262-country-profile).

Upon the first installation of the packages, the system asks for the following information. The questions come in this order:

* The database server connection string, in the format `<host>:<port>`. The dialog is titled `Configuring xroad-secret-store-local`. The suggested default is the local database, `127.0.0.1:5432`. For a remote database, enter its host name or IP address and port, see [2.6.4 Remote database](#264-remote-database).

* The Common Name of the owner of the TLS certificate of the `xroad-proxy` service (*Subject Common Name*) and its alternative names (*subjectAltName*) (**reference data: 1.9; 1.12**). This certificate is used for securing the HTTPS access point of information systems and the internal connections to the Security Server. The name and IP addresses detected from the system are suggested as default values.

    * The *Subject Common Name* must be entered in the format:

            server.domain.tld

    * All IP addresses and domain names in use must be entered as alternative names in the format:

            IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld

* The decentralized identifier (DID) port and the Dataspace Protocol (DSP) port, on the first installation only. The defaults are 7183 and 8183. See [2.6.3 DID and DSP ports](#263-did-and-dsp-ports).

* The account name of the user who will be granted the rights to perform all activities in the user interface (**reference data: 1.4**). The user must exist in the operating system, see [2.4](#24-preparing-os).

* The Common Name of the owner of the **user interface's and management REST API's** self-signed TLS certificate (*Subject Common Name*) and its alternative names (*subjectAltName*) (**reference data: 1.9; 1.11**). The certificate is used for securing connections to the user interface and to the management REST API.
  The name and IP addresses detected from the operating system are suggested as default values. The formats are the same as for the certificate above.

* The memory allocation configuration for the Java Virtual Machine (JVM) used by the proxy service.
  Allowed values are:
    * *d* - default, adds `-Xms100m -Xmx512m` config to the JVM options in `XROAD_PROXY_PARAMS` in `/etc/xroad/services/local.properties` file;

    * *r* - recommended, adds recommended Xms and Xmx values based on total memory in current server to the JVM options in `XROAD_PROXY_PARAMS` in `/etc/xroad/services/local.properties` file;

    * `<initialSize>[k|m|g] <maxSize>[k|m|g]` - custom values, which will be transformed to `-Xms<initialSize>[k|m|g] -Xmx<maxSize>[k|m|g]`.

  Note that in all cases `/etc/xroad/services/local.properties` file is updated so that `XROAD_PROXY_PARAMS` property contains new memory configs in the end of any other already present options there.

Four more questions about an OpenBao cluster (`xroad-common/secret-store-join`, `xroad-common/secret-store-node-address`, `xroad-common/secret-store-node-host` and `xroad-common/secret-store-disable-standby-reads`) have low priority, so `apt` does not ask them with the default settings. They are for the nodes of a Central Server cluster. A Security Server needs no answer to them.

The default dialog frontend of `apt` shows every default value filled in. With the Readline frontend (`DEBIAN_FRONTEND=readline`), the prompts for the DID port and the DSP port do not fill in their defaults: an empty answer is not valid, so type both ports.

To answer the questions in advance, preseed the answers before the installation, as described for the ports in [2.6.3 DID and DSP ports](#263-did-and-dsp-ports). The account name and the database server have these keys:

```bash
echo "xroad-proxy-ui-api xroad-common/username string <username>" | sudo debconf-set-selections
echo "xroad-proxy xroad-common/database-host string <host>:<port>" | sudo debconf-set-selections
```

#### 2.6.1 Provisioning TLS certificates

TLS certificates for the user interface, the information system access point and gRPC services are automatically provisioned at the application startup, using OpenBao PKI secrets engine (package `xroad-secret-store-local`).  

#### 2.6.2 Country profile

A country profile is a set of default values for system parameters that fit the rules of one country. The profiles are part of the product. A server without a country package uses only the default values of X-Road.

The profile files are in the X-Road source code, in the directory `src/lib/properties-core/src/main/resources/xroad-config/country-profile/`. There is one YAML file for each profile, named `<CC>.yaml`, where `<CC>` is the upper case country code. The files define the values of the profiles.

To use a country profile, install the country package `xroad-securityserver-<cc>` in place of the base package `xroad-securityserver`. Here `<cc>` is the lower case country code. To list the available country packages, run:

```bash
apt-cache search xroad-securityserver-
```

Then install the package of your country. For example:

```bash
sudo apt install xroad-securityserver-<cc>
```

A country package installs `xroad-securityserver` and `xroad-opmonitor`, so no other package is needed. The country profile switches operational monitoring on. The same command adds a country profile to a server that has only the base package. Only one country package can be installed on a server. On the first installation of a country package, the X-Road services are restarted so that they load the profile.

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

#### 2.6.3 DID and DSP ports

The Security Server serves the documents of its decentralized identifiers (DIDs) on the DID port and the Dataspace Protocol (DSP) on the DSP port. The defaults are 7183 for the DID port and 8183 for the DSP port.

The DIDs carry the address under which the Security Server is registered, together with the DID port. Register the Security Server under a DNS name that contains only ASCII characters, not an IP address: the dataspace TLS certificate supports only DNS names as subject alternative names.

The ports are chosen once, on the first installation, before the services start. A DID cannot change its port after it is bound, so the installation never asks for the ports again and never changes them later.

The identity hub (`xroad-ds-identity-hub`) listens on the stored DID port, and the control plane (`xroad-ds-control-plane`) listens on the stored DSP port. Each service reads its key when it starts. When a key has no row, the service uses the default port.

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

A node that was installed first and made a secondary later, as described in the [External Load Balancer Installation Guide](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md), has port rows in its own local database when ports other than the defaults were chosen at its installation. The rows are unused once the node uses the database replicated from the primary node.

**Firewall**

The DID port must accept inbound connections from the Central Server and from other Security Servers, which fetch DID documents from it. Other Security Servers send Dataspace Protocol messages to the DSP port. When a port differs from its default, change the firewall rules to match.

#### 2.6.4 Remote database

*This is an optional step.*

By default, the Security Server installs a local PostgreSQL server (package `xroad-database-local`). The Security Server can use a PostgreSQL server on another host instead. The package `xroad-database-remote` is the alternative to `xroad-database-local`; the two packages cannot be installed together. Install `xroad-database-remote` before `xroad-securityserver`, so that the installation does not install a local PostgreSQL server. The same database server holds all the databases of the Security Server: `serverconf`, `messagelog`, `openbao`, the databases of the dataspace services, and `op-monitor` when operational monitoring is installed (see [Annex B](#annex-b-default-database-users)).

**Prerequisites**

* The remote server runs PostgreSQL 15 or later. The version check in step 3 shows the version.
* The remote server accepts connections from the Security Server on the address and port that you give at the installation prompt (**reference data: 1.13**), and the firewall of the database host allows them (default port 5432).
* A database administrator role of the remote server, called the *master user* in this guide (**reference data: 1.14**). It is `postgres` by default and can have any name. The server needs no role named `postgres`. The installer uses the master user to create the databases and the database roles of the Security Server, and the installation step of the secret store (OpenBao) uses it too. The installer does not check the attributes of the master user.
  * Give the master user the attributes `CREATEDB` and `CREATEROLE` only, not `SUPERUSER`. X-Road 8 does not support creating the databases by hand.
  * If `CREATEDB` is missing, the database creation step stops with a permission error. If `CREATEROLE` is missing, the step stops with `permission denied to create role`.
  * If the roles of the Security Server already exist, for example after a reinstallation, on PostgreSQL 16 and later the master user also needs `ADMIN OPTION` on them. A superuser has it already.

**Installation**

1. Install the package `xroad-database-remote`:

   ```bash
   sudo apt install xroad-database-remote
   ```

2. Create the property file with the credentials of the master user (**reference data: 1.14**):

   ```bash
   sudo touch /etc/xroad.properties
   sudo chown root:root /etc/xroad.properties
   sudo chmod 600 /etc/xroad.properties
   ```

   Edit `/etc/xroad.properties`. Replace the parameter values with your own:

   ```properties
   postgres.connection.user = <master user, postgres by default>
   postgres.connection.password = <master user password>
   ```

   If the file `/etc/xroad/xroad.properties` exists, the installer reads it and not `/etc/xroad.properties`. In that case, put the two properties in `/etc/xroad/xroad.properties`.

   Without the password, the installer looks for a PostgreSQL server on the Security Server itself and fails when the database is remote. The installer also accepts a connection user in the format `username@hostname`, which some managed database services require.

3. Check the connection to the database server and the versions. For the application level backup and restore to work, the PostgreSQL client on the Security Server must have the same or a later major version than the remote database server. The package `xroad-database-remote` installs `postgresql-client` of the Ubuntu release. Compare the versions:

   ```bash
   psql --version
   PGPASSWORD=<master user password> psql -h <database host> -p <port> -U <master user> -d postgres -tAc 'show server_version'
   ```

   If the connection fails, check the address, the port, the firewall and the credentials of the master user. If the server is newer than the client, install a newer `postgresql-client` package (see https://www.postgresql.org/download/linux/ubuntu/).

   To connect with SSL, create the file `/etc/xroad/db_libpq.env` with the libpq environment variables. See section [23](ug-ss_x-road_6_security_server_user_guide.md#23-passing-additional-parameters-to-psql) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. Only the installation, backup and restore scripts read this file. The running X-Road services and OpenBao do not read it, so it does not set SSL for their connections.

4. Install the Security Server as described at the start of [2.6](#26-security-server-installation). When the system asks for the database server connection string, enter `<database host>:<port>` (**reference data: 1.13**). To preseed the answer, see the key `xroad-common/database-host` in [2.6](#26-security-server-installation).

The installer creates the databases, the database roles and their schemas on the remote server, and writes the connection properties of the databases to `/etc/xroad/db.properties` (see [Annex A](#annex-a-security-server-default-database-properties)). For each database that it creates, it also adds the properties `<database>.database.admin_user` and `<database>.database.admin_password` to the property file of step 2, next to the credentials of the master user. These properties hold the credentials of the administrator role of the database. The OpenBao database credentials are in `/etc/openbao/xroad-openbao.env` instead (see [Annex C](#annex-c-xroad-secret-store-local-default-configuration)).

Keep the `postgres.connection.user` and `postgres.connection.password` properties in the property file after the installation. Package upgrades and reconfiguration use the master user to check the database server, and they fail without these properties.

If the database setup fails, the installation stops with an error message. For the messages and the fixes, see [4.2](#42-database-setup-failed).

### 2.7 Post-Installation Checks

The installation is successful if system services are started and the user interface is responding.

* Ensure from the command line that X-Road services are in the `running` state (example output follows):
  ```bash
  sudo systemctl list-units "xroad-*"

  UNIT                           LOAD   ACTIVE SUB     DESCRIPTION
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
  The units `xroad-ds-identity-hub` and `xroad-ds-control-plane` are `active` after the installation, but their ports (7181, 7183, 7184, 7185, 8181, 8183 and 8185) are not open yet. They open during the initial configuration of the Security Server ([section 3](#3-security-server-initial-configuration)). Do not look for these listeners at this stage.
* Ensure that the Security Server user interface at https://SECURITYSERVER:4000/ (**reference data: 1.9; 1.7**) can be opened in a Web browser. To log in, use the account name chosen during the installation (**reference data: 1.4**). While the user interface is still starting up, the Web browser may display a connection refused -error.

### 2.8 Installing the Support for Environmental Monitoring

The support for environmental monitoring functionality on a Security Server is provided by package xroad-monitor that is installed by default. The package installs and starts the `xroad-monitor` process that will gather and make available the monitoring information.

### 2.9 Installing an External Operational Monitoring Daemon

A standalone operational monitoring daemon runs on a host that is not the Security Server. This section describes how to install it on Ubuntu. For RHEL, see section 2.12 of the [Security Server Installation Guide for RHEL](ig-ss_x-road_v6_security_server_installation_guide_for_rhel.md#212-installing-an-external-operational-monitoring-daemon). The configuration of the daemon is in section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. This section does not repeat it.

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

The installation creates the database `op-monitor` and its database roles in the local PostgreSQL server on 127.0.0.1 and writes the connection properties to `/etc/xroad/db.properties` (see [Annex A](#annex-a-security-server-default-database-properties)). A remote database for the daemon is not covered by this guide. Section [2.6.4](#264-remote-database) is about the databases of the Security Server only.

The daemon cannot run before the host is configured, so it fails to start and systemd restarts it again and again. Continue with section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide.

**Verification**

* Ensure that the package is installed and that the database properties of the daemon exist. The command prints the property names only:

  ```bash
  sudo systemctl list-units --all "xroad-*" "postgresql@*"
  sudo grep -E '^xroad\.db\.op-monitor\.hibernate\.' /etc/xroad/db.properties | cut -d= -f1
  ```

  The first command must list `xroad-opmonitor.service` as `loaded`. Until the host is configured, the daemon stops with the error `op-monitor is not configured` and systemd starts it again after a short time. Its state therefore changes between `active` (`running`) and `activating` (`auto-restart`), and it is not `failed`. To see the error, run `sudo journalctl -u xroad-opmonitor`. The two units `xroad-secret-store-local.service` and `xroad-secret-store-remote.service` are listed as `not-found`. The daemon unit names them as optional dependencies, and this host has neither package. The name of the PostgreSQL unit depends on the release: `postgresql@16-main.service` on Ubuntu 24.04 and `postgresql@18-main.service` on Ubuntu 26.04. Example output on Ubuntu 24.04:

  ```text
    UNIT                              LOAD      ACTIVE   SUB     DESCRIPTION
    postgresql@16-main.service        loaded    active   running PostgreSQL Cluster 16-main
    xroad-base.service                loaded    active   exited  X-Road initialization
    xroad-opmonitor.service           loaded    active   running X-Road opmonitor daemon
  ● xroad-secret-store-local.service  not-found inactive dead    xroad-secret-store-local.service
  ● xroad-secret-store-remote.service not-found inactive dead    xroad-secret-store-remote.service
  ```

  Example output on Ubuntu 26.04:

  ```text
    UNIT                              LOAD      ACTIVE   SUB     DESCRIPTION
    postgresql@18-main.service        loaded    active   running PostgreSQL Cluster 18-main
    xroad-base.service                loaded    active   exited  X-Road initialization
    xroad-opmonitor.service           loaded    active   running X-Road opmonitor daemon
  ● xroad-secret-store-local.service  not-found inactive dead    xroad-secret-store-local.service
  ● xroad-secret-store-remote.service not-found inactive dead    xroad-secret-store-remote.service
  ```

  The second command must list six property names, as in [Annex A](#annex-a-security-server-default-database-properties).

## 3 Security Server Initial Configuration

During the initial configuration, the X-Road membership information of the Security Server owner and the software token PIN are set. Then the server certificates are created and registered. After the authentication certificate is registered, the Security Server registers its system DID.

The steps in this section do not depend on the operating system.

### 3.1 Prerequisites

* The Security Server owner is a member of an X-Road 8 instance. The Central Server of the instance runs X-Road 8 and has credential issuers in its global configuration.
* The Security Server is registered under a DNS name that contains only ASCII characters (**reference data: 2.6**), see [2.6.3](#263-did-and-dsp-ports).
* The installation in section [2](#2-installation) is complete and the checks in [2.7](#27-post-installation-checks) pass.

### 3.2 Reference Data

ATTENTION: Reference items 2.1 - 2.3 in the reference data are provided to the Security Server owner by the X-Road central's administrator.

The Security Server code, the software token PIN and the DNS name are determined during the installation at the latest, by the person performing the installation.

| Ref | | Explanation |
|-----|-----------------------------------------------------------|---------------------------------------------------------------------------|
| 2.1 | &lt;global configuration anchor file&gt; or &lt;URL&gt; | Global configuration anchor file |
| 2.2 | E.g.<br>COM - commercial | Member class of the Security Server's owner |
| 2.3 | &lt;Security Server owner register code&gt; | Member code of the Security Server's owner |
| 2.4 | &lt;choose Security Server identifier name&gt; | Security Server's code |
| 2.5 | &lt;choose PIN for software token&gt; | Software token's PIN |
| 2.6 | &lt;DNS name of the Security Server, ASCII characters only&gt; | Address under which the Security Server is registered |

In the examples of this guide, the Security Server owner is the member `DEV/COM/222`: the X-Road instance is `DEV`, the member class is `COM` and the member code is `222`.

### 3.3 Configuration

#### 3.3.1 Initialization

To perform the initial configuration, open the address

```
https://SECURITYSERVER:4000/
```

in a Web browser (**reference data: 1.9; 1.7**). To log in, use the account name chosen during the installation (**reference data: 1.4**).

Upon first log-in, the system asks for the following information in three steps.

1. The global configuration anchor file (**reference data: 2.1**). The step is skipped when an anchor is already imported, for example after an upgrade from X-Road 7.

    **Please verify the anchor hash value with the published value.**

2. The owner member and the Security Server code. If the configuration is successfully downloaded, the system asks for:
    * the Security Server owner's member class (**reference data: 2.2**);
    * the Security Server owner's member code (**reference data: 2.3**). If the member class and member code are correct, the system displays the name of the owner as registered in the X-Road Central Server;
    * the Security Server code (**reference data: 2.4**). The Security Server administrator chooses it. It must be unique across all the Security Servers of the same X-Road member.

3. The software token PIN (**reference data: 2.5**) and the checkbox "Enable token autologin".
    * The PIN protects the keys that are stored in the software token. Store the PIN in a secure place: when the PIN is lost, it is no longer possible to use or recover the private keys in the token.
    * While the token is logged in, the signer keeps the PIN in OpenBao (`xroad-secret-store-local`).
    * The checkbox is not checked by default. When it is checked, the signer logs in to the software token by itself when it starts.
    * When it is not checked, the token stays logged in across restarts of the `xroad-signer` service until you log out. After a logout, log in to the token again in the user interface.

After the last step, the Security Server is initialized.

#### 3.3.2 Certificates and registration

After the initialization, complete the following steps in the user interface. Log in to the software token first, if it is logged out.

1. Dataspace TLS certificate. Open **Keys and certificates**, tab **Dataspace TLS Certificate**. Generate the key and a certificate signing request. In the request, use the DNS name (**reference data: 2.6**) as the subject alternative name. Have a certification authority sign the request. Upload the certificate. The ports 7181, 7183, 7184, 7185, 8181, 8183 and 8185 are not open before the initial configuration is done, see [2.7](#27-post-installation-checks). Check them afterwards with `sudo ss -tln`.
2. Authentication and signing keys. In the tab **SIGN and AUTH Keys**, add one AUTH key and one SIGN key in the software token. Generate a certificate signing request for each key, have the certification authority sign it and import the certificates. See the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\] for the details.
3. Registration. Register the authentication certificate and enter the DNS name (**reference data: 2.6**) as the address of the Security Server. The Central Server administrator must approve the registration request. After the approval, activate the authentication certificate.
4. Timestamping service. In **System Parameters**, add a timestamping service.

The Security Server is ready when the authentication certificate shows as registered. The system DID registration follows, see [3.7](#37-system-did-registration).

### 3.4 Configuring Firewall

Protect the Security Server from unwanted access with a firewall (hardware or software). The firewall can filter incoming and outgoing connections, depending on the security requirements of the environment.

**An incorrect firewall configuration can leave the Security Server open to exploits and attacks. This can compromise the Security Server and the data that passes through it.**

Allow incoming traffic to specific ports only from defined sources, using IP filtering. Define the access for the ports `8080`, `8443` and `4000` with special care. The ports `8080` and `8443` are the default client ports for X-Road queries. The port `4000` serves the user interface. A country package can change the client ports, see [2.6.2](#262-country-profile).

Look over the list of ports in [2.2 Reference Data](#22-reference-data). Define firewall rules for specific hosts according to the port descriptions.

#### 3.4.1 Accepting Connections

The database property `xroad.proxy.client-proxy.connector-host` sets the interface on which the Security Server listens for connections from client information systems. The default value in the default X-Road packages is `0.0.0.0`: the Security Server accepts connections from any host. A country package can set another default.

To change the value, edit the property in **System Parameters** in the user interface, or run

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.proxy.client-proxy.connector-host <address> --yes
```

Then restart the service `xroad-proxy`:

```bash
sudo systemctl restart xroad-proxy
```

### 3.5 Configuring Configuration Backup Encryption

The Security Server can encrypt its configuration backups automatically. It uses The GNU Privacy Guard (https://www.gnupg.org) for backup encryption and verification. Backups are always signed. Backup encryption is initially off.

The settings are database properties of the auxiliary service:

| Property | Value |
|----------|-------|
| `xroad.auxiliary-service.backup.encryption-enabled` | `true` turns encryption on. |
| `xroad.auxiliary-service.backup.encryption-keyids` | A comma-separated list of the identifiers of additional encryption keys. Optional. |

Set the properties in the user interface (**System Parameters**) or with the database property script:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.auxiliary-service.backup.encryption-enabled true --yes
sudo /usr/share/xroad/scripts/db_property.sh set xroad.auxiliary-service.backup.encryption-keyids <keyid1>,<keyid2> --yes
```

The auxiliary service reads the values when it starts. Restart it after each change:

```bash
sudo systemctl restart xroad-auxiliary-service
```

To check the setting, call `GET /api/v1/diagnostics/backup-encryption-status` of the management REST API. The file name of a backup made in the user interface or with the management REST API is `conf_backup_<date>.gpg`. The file name of a scheduled backup is `ss-automatic-backup-<date>.gpg`. Both names are used whether encryption is on or off, because backups are always signed. The file name does not show whether the backup is encrypted.

When encryption is on, backups are encrypted with the Security Server's backup encryption key and the keys in `xroad.auxiliary-service.backup.encryption-keyids`. Import additional encryption keys into the keyring in `/etc/xroad/gpghome`. It is recommended to set up at least one additional key. Otherwise the backups are unusable if the private key of the Security Server is lost. The Security Server administrator must check that the keys are strong enough. There are no automatic checks.

To add an additional key, do the following steps.

1. Copy the public key file to the Security Server. The user `xroad` must be able to read it.
2. Import the key:

    ```bash
    sudo -u xroad gpg --homedir /etc/xroad/gpghome --import <public-key-file>
    ```

3. Show the fingerprint line of the key:

    ```bash
    sudo -u xroad gpg --homedir /etc/xroad/gpghome --list-keys --with-colons <keyid> | grep '^fpr'
    ```

    The fingerprint is the tenth field, separated by colons, of the first `fpr` line.

4. Set the owner trust of the key to ultimate. Without the owner trust, GPG refuses the key and the backup fails with the message `There is no assurance this key belongs to the named user`:

    ```bash
    echo '<fingerprint>:6:' | sudo -u xroad gpg --homedir /etc/xroad/gpghome --import-ownertrust
    ```

5. List the key in `xroad.auxiliary-service.backup.encryption-keyids`, for example `backup.key1@example.org,backup.key2@example.org`.
6. Restart the auxiliary service.

**Warning.** All keys listed in `xroad.auxiliary-service.backup.encryption-keyids` must be present in the GPG keyring and trusted or the backup fails.

Any of these keys can decrypt the backups. This is useful to verify the consistency of encrypted backups. It also lets you decrypt the backups if the backup encryption key of the Security Server is lost.

To verify a backup archive outside the Security Server, export the backup encryption public key of the Security Server and import it into an external GPG keyring. The backup encryption key is generated during the initialization, so this works only after the Security Server is initialized.

To export the key, run:

```bash
sudo gpg --homedir /etc/xroad/gpghome --armor --output server-public-key.gpg --export DEV/COM/222/SS1
```

Here `DEV/COM/222/SS1` is the Security Server identifier.

Move the key file to the external host and import it into the GPG keyring:

```bash
gpg --homedir /your_gpg_homedir_here --import server-public-key.gpg
```

### 3.6 Enabling ACME Support and EC Keys

#### 3.6.1 ACME

The Automated Certificate Management Environment (ACME) protocol enables automated management of the authentication and signing certificates of the Security Server. ACME is off until the database property `xroad.acme` is set. Its value is a JSON or YAML document with the external account binding (EAB) credentials for each certification authority and each member, for example:

```json
{"eab-credentials":{"certificate-authorities":{"<CA name>":{"mac-key-base64-encoded":true,"members":{"DEV:COM:222":{"auth-kid":"<key id>","auth-mac-key":"<MAC key>","sign-kid":"<key id>","sign-mac-key":"<MAC key>"}}}}}}
```

Set the property with the database property script:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.acme '<document>' --yes
```

The certification authority must also be approved for ACME in the global configuration by the Central Server administrator.

The ACME server sends challenge requests to TCP port 80 of the Security Server. The port is closed by default. To open it, set `xroad.proxy-ui-api.acme-challenge-port-enabled` to `true`. The property `xroad.proxy-ui-api.acme-challenge-port` sets another port (default `80`). Restart the service `xroad-proxy-ui-api` after changing these two properties.

#### 3.6.2 EC keys

The Security Server uses RSA keys for authentication and signing certificates by default. To use EC keys, set the following database properties to `EC` in **System Parameters** or with the database property script:

| Property | Default |
|----------|---------|
| `xroad.proxy-ui-api.authentication-key-algorithm` | `RSA` |
| `xroad.proxy-ui-api.signing-key-algorithm` | `RSA` |

Restart the service `xroad-proxy-ui-api` after the change. The certification authority must issue certificates for EC keys.

### 3.7 System DID Registration

When the authentication certificate is registered and its key is usable, the Security Server sends the request to register its system DID to the Central Server automatically. No manual step is needed. Only a standalone Security Server or the primary node of a cluster sends the request. The registration needs a few global configuration refreshes.

For the registration states and the actions after a failed registration, see the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\], [chapter 27](ug-ss_x-road_6_security_server_user_guide.md#27-dataspace-publication).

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

  Install PostgreSQL 15 or newer, or use a remote database server of version 15 or newer, see [2.6.4](#264-remote-database).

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

### 4.4 ERROR: Upgrade Supported from X.Y.Z or Newer

The following error message may come up during the Security Server upgrade:

`ERROR: Upgrade supported from <version> or newer`

In some packages the message reads `ERROR: Upgrade supported from version <version> or newer`.

The currently installed X-Road version is older than the minimum version for a direct upgrade. Upgrade the Security Server to the minimum version first and then to the target version. The minimum version is 7.8.0. For the upgrade steps, see the [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md).

### 4.5 OpenBao Package Not Found

The package `xroad-secret-store-local` needs the package `openbao` from the OpenBao package repository. If the repository is not added, `apt` does not stop when it installs `xroad-securityserver`: it selects the package `xroad-secret-store-remote` instead, which does not need OpenBao. The Security Server then does not use the local OpenBao secret store of this guide. To check which package is selected before the installation, run `apt-cache policy openbao`. The line `Candidate:` must show a version of 2.7.0 or later. If it shows `(none)`, add the repository as in [2.5](#25-setup-package-repositories) and run `sudo apt-get update` before the installation.

If `apt` stops with a message that the package `openbao` is not installable, for example

```
xroad-secret-store-local : Depends: openbao (>= 2.7.0) but it is not installable
```

then the OpenBao package repository is not added, or the repository has no version 2.7.0 or later for the platform. Add the repository as in [2.5](#25-setup-package-repositories), run `sudo apt-get update` and run the installation command again, for example:

```bash
sudo apt install xroad-securityserver
```

### 4.6 Java 25 Not Available

If `apt` stops with a message that the package `openjdk-25-jre-headless` is not installable, for example

```
xroad-base : Depends: openjdk-25-jre-headless but it is not installable or
                      java25-runtime-headless but it is not installable or
                      java25-runtime but it is not installable
```

then the package repositories of the operating system do not offer Java 25. On Ubuntu 24.04, the package is in the `universe` component of the `noble-updates` and `noble-security` repositories: check that they are enabled. Then run `sudo apt-get update` and run the installation command again, for example `sudo apt install xroad-securityserver`.

### 4.7 Invalid DID or DSP Port

The installation asks for the DID port and the DSP port, see [2.6.3](#263-did-and-dsp-ports). A port must be a number from 1024 to 65535, and the two ports must be different. If an answer is not valid, the installation shows the message "Invalid DID or DSP port, please fix issues" with one of the following texts and asks again:

* `The DID port '<value>' is not a number from 1024 to 65535.`
* `The DSP port '<value>' is not a number from 1024 to 65535.`
* `The DID port and the DSP port must be different, both are '<value>'.`

If the answers are preseeded and the installation does not ask for them, it stops with one of the following messages and then with `Failed to store the DID and DSP ports. ABORTING.`:

* `FATAL: Invalid DID port '<value>': expected a number from 1024 to 65535.`
* `FATAL: Invalid DSP port '<value>': expected a number from 1024 to 65535.`
* `FATAL: The DID port and the DSP port must be different, both are '<value>'.`
* `FATAL: the DID port and the DSP port must be different, both are '<value>' (xroad.dsp.did-port=<value>, xroad.dsp.dsp-port=<value>)` (the two stored values are equal)
* `FATAL: failed to store xroad.dsp.did-port=<value> in the database`
* `FATAL: failed to store xroad.dsp.dsp-port=<value> in the database`
* `FATAL: Failed to store the DID port '<value>' and the DSP port '<value>'.`

Correct the preseeded answers and run `sudo apt-get -f install`. A stored port is never changed by the installation, see [2.6.3](#263-did-and-dsp-ports).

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

The installation of the package `xroad-opmonitor` writes the operational monitoring block. With a remote database, the host and port in the connection URLs are the database server connection string that was given at the installation (see [2.6.4](#264-remote-database)). The database of OpenBao is not in this file: its connection settings are in `/etc/openbao/xroad-openbao.env` (see [Annex C](#annex-c-xroad-secret-store-local-default-configuration)).

The credentials of the database administrator roles are not in this file. They are in the property file described in [2.6.4](#264-remote-database).

## Annex B Default Database Users

| User             | Database   | Privileges               | Description                                                                              |
|------------------|------------|--------------------------|------------------------------------------------------------------------------------------|
| serverconf       | serverconf | TEMPORARY,CONNECT        | The database user used to read/write the serverconf database during application runtime. |
| serverconf_admin | serverconf | CREATE,TEMPORARY,CONNECT | The database user used to create/update the serverconf schema.                           |
| messagelog       | messagelog | TEMPORARY,CONNECT        | The database user used to read/write the messagelog database during application runtime. |
| messagelog_admin | messagelog | CREATE,TEMPORARY,CONNECT | The database user used to create/update the messagelog schema.                           |
| opmonitor        | op-monitor | TEMPORARY,CONNECT        | The database user used to read/write the op-monitor database during application runtime. |
| opmonitor_admin  | op-monitor | CREATE,TEMPORARY,CONNECT | The database user used to create/update the op-monitor schema.                           |
| ds-control-plane | ds-control-plane | TEMPORARY,CONNECT  | The database user used to read/write the dataspace control plane database during application runtime. |
| ds-control-plane_admin | ds-control-plane | CREATE,TEMPORARY,CONNECT | The database user used to create/update the dataspace control plane schema.        |
| ds-identity-hub  | ds-identity-hub | TEMPORARY,CONNECT   | The database user used to read/write the dataspace identity hub database during application runtime. |
| ds-identity-hub_admin | ds-identity-hub | CREATE,TEMPORARY,CONNECT | The database user used to create/update the dataspace identity hub schema.         |
| openbao          | openbao    | CREATE,TEMPORARY,CONNECT | The database user for local OpenBao (package `xroad-secret-store-local`)              |
| postgres         | ALL        | ALL                      | PostgreSQL database default superuser, also the default master user.                     |

If a database role already exists and its password differs from the one stored in `db.properties`, the installation stops with the message "Logging in as database role '<role>' failed". Set the stored password in `db.properties` to match the role and rerun the installation.

For the role `openbao`, the stored password is in `/etc/openbao/xroad-openbao.env`. The file holds it twice: as the value of the key `BAO_PG_PASSWORD`, and as the password part of the key `BAO_PG_CONNECTION_URL` (`postgres://<role>:<password>@<host>:<port>/<database>?search_path=<schema>`). OpenBao uses the connection URL. The password in the URL must be URL-encoded, so the two values can differ. If you change the stored password, change both, then restart OpenBao:

```bash
sudo systemctl restart openbao
```

The installer creates the databases and the database roles itself, using the master user. The attributes of the master user and the `admin_user` properties are described in [2.6.4](#264-remote-database).

## Annex C `xroad-secret-store-local` default configuration

Local Secret Store uses OpenBao for secrets storage. The default configuration files are located in `/etc/openbao/`, except the OpenBao configuration file.<br/>
Files:<br/>
`/usr/share/xroad/openbao/xroad-openbao.hcl` - OpenBao configuration file, shipped by the package. Contains the loopback listener and the storage options. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. A Security Server is a single node and has no node configuration file. `/usr/share/xroad/scripts/secret-store-cluster-config.sh --single-node` removes `/etc/xroad-secret-store/node.hcl` if it exists.<br/>
`xroad-openbao.env` - OpenBao database connection and credentials. Owner `openbao:xroad`, mode `640`.<br/>
`root-token` - root OpenBao token.<br/>
`unseal-keys` - OpenBao unseal keys.


