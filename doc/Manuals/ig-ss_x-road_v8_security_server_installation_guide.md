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
| 07.12.2026 | 1.11    | Corrected requirements and installation steps, added the remote database installation              | Stefan Cvetkovski |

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
- [4 Installation Error handling](#4-installation-error-handling)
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
3. <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS] Security Server Installation Guide for Ubuntu. Document ID: [IG-SS](ig-ss_x-road_v6_security_server_installation_guide.md)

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
| 1.0     | Ubuntu 24.04 or 26.04 (x86-64)<br>5 GiB RAM, 3 GB free disk space                                                     | Minimum requirements, including the dataspace services and environmental monitoring (`xroad-monitor`, installed by default). Operational monitoring (`xroad-opmonitor`) is not in the base package: it comes with a country package (see [2.6.2](#262-country-profile)) or is installed on its own (see [2.9](#29-installing-an-external-operational-monitoring-daemon)).                                                                                                                                                                                   |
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
* a Java 25 runtime. The X-Road packages depend on `openjdk-25-jre-headless` (or another package that provides `java25-runtime-headless` or `java25-runtime`). `apt` installs it from the Ubuntu archive together with the X-Road packages, so no extra step is needed. An older Java version is not enough;
* the package `openbao` 2.7.0 or later, from the OpenBao package repository (**reference data: 1.3**). The package `xroad-secret-store-local` depends on it. Add the repository in section [2.5](#25-setup-package-repositories), otherwise `apt` cannot install it;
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

Issue the following command to install the Security Server packages:

```bash
sudo apt install xroad-securityserver
```

To use a country profile, install a country package instead. See [2.6.2 Country profile](#262-country-profile).

To use a database on another host, install the package `xroad-database-remote` first. See [2.6.4 Remote database](#264-remote-database).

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

The default dialog frontend of `apt` shows every default value filled in. Other frontends, for example `DEBIAN_FRONTEND=readline`, do not fill them in: an empty answer stays empty, so type each value, including the two ports.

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

By default, the Security Server installs a local PostgreSQL server (package `xroad-database-local`). The Security Server can use a PostgreSQL server on another host instead. The package `xroad-database-remote` replaces `xroad-database-local`, and the two packages cannot be installed together. Install `xroad-database-remote` before `xroad-securityserver`, so that the installation does not install a local PostgreSQL server. The same database server holds all the databases of the Security Server: `serverconf`, `messagelog`, `openbao`, the databases of the dataspace services, and `op-monitor` when operational monitoring is installed (see [Annex B](#annex-b-default-database-users)).

Prerequisites:

* The remote server runs PostgreSQL 15 or later. The installation stops with the message "PostgreSQL version N is not supported. Minimum required version is 15." for an older version.
* The remote server accepts connections from the Security Server on the address and port that you give at the installation prompt, and the firewall of the database host allows them (default port 5432).
* A database administrator role of the remote server, called the *master user* in this section. It is `postgres` by default. The installer uses it to create the databases and the database roles of the Security Server. The master user needs the attributes `CREATEDB` and `CREATEROLE`. The secret store (OpenBao) step also needs a role named `postgres`, and the master user must be `postgres` or a member of it that can use `SET ROLE postgres`. See [Annex B](#annex-b-default-database-users).

Steps:

1. Install the package `xroad-database-remote`:

   ```bash
   sudo apt install xroad-database-remote
   ```

2. For the application level backup and restore to work, the PostgreSQL client on the Security Server must have the same or a later major version than the remote database server. The package `xroad-database-remote` installs `postgresql-client` of the Ubuntu release. Compare the versions, and when the server is newer, install a newer `postgresql-client` package (see https://www.postgresql.org/download/linux/ubuntu/):

   ```bash
   psql --version
   psql -h <database host> -p <port> -U <master user> -d postgres -tAc 'show server_version'
   ```

3. Create the property file with the credentials of the master user:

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

   Without the password, the installer looks for a PostgreSQL server on the Security Server itself and fails when the database is remote. The installer also accepts a connection user in the format `username@hostname`, which some managed database services require.

4. Test that the connection to the database works:

   ```bash
   PGPASSWORD=<master user password> psql -h <database host> -p <port> -U <master user> -d postgres -tAc 'show server_version'
   ```

   To connect with SSL, create the file `/etc/xroad/db_libpq.env` with the libpq environment variables. See section [23](ug-ss_x-road_6_security_server_user_guide.md#23-passing-additional-parameters-to-psql) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

5. Install the Security Server as described at the start of [2.6](#26-security-server-installation). When the system asks for the database server connection string, enter `<database host>:<port>`. To preseed the answer, see the key `xroad-common/database-host` in [2.6](#26-security-server-installation).

The installer creates the databases, the database roles and their schemas on the remote server, and writes the connection properties of the databases to `/etc/xroad/db.properties` (see [Annex A](#annex-a-security-server-default-database-properties)). It stores the credentials of the administrator roles that it creates in `/etc/xroad.properties` too, next to the master user credentials. The OpenBao database credentials are in `/etc/openbao/xroad-openbao.env` instead (see [Annex C](#annex-c-xroad-secret-store-local-default-configuration)).

Keep the `postgres.connection.user` and `postgres.connection.password` properties in `/etc/xroad.properties` after the installation. Package upgrades and reconfiguration use the master user to check the database server, and they fail without these properties.

If the database setup fails, the installation stops with "Database setup failed. ABORTING." and one of these messages first. Check the address, the port, the firewall and the credentials of the master user, then run the installation again:

* "Unable to determine PostgreSQL version. Check the address, the port, the firewall and the credentials of the database role...";
* "Creating database '<database>' on '<host>' failed, please check database availability and configuration in /etc/xroad/db.properties and /etc/xroad.properties";
* "Logging in as database role '<role>' failed after database setup...".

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
  The units `xroad-ds-identity-hub` and `xroad-ds-control-plane` are `active` after the installation, but their ports (7181, 7183, 7184, 7185, 8181, 8183 and 8185) are not open yet. They open during the initial configuration of the Security Server (section 3). Do not look for these listeners at this stage.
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

The daemon cannot run before the host is configured, so its first start after the installation fails. Continue with section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide.

**Verification**

* Ensure that the package is installed and that the database properties of the daemon exist. The command prints the property names only:

  ```bash
  sudo systemctl list-units --all "xroad-*" "postgresql@*"
  sudo grep -E '^xroad\.db\.op-monitor\.hibernate\.' /etc/xroad/db.properties | cut -d= -f1
  ```

  The first command must list `xroad-opmonitor.service` as `loaded`. Until the host is configured, the daemon is not active: its state is `activating` (`auto-restart`) or `failed`. The name of the PostgreSQL unit depends on the release: `postgresql@16-main.service` on Ubuntu 24.04 and `postgresql@18-main.service` on Ubuntu 26.04. Example output on Ubuntu 24.04:

  ```text
  UNIT                       LOAD   ACTIVE     SUB          DESCRIPTION
  postgresql@16-main.service loaded active     running      PostgreSQL Cluster 16-main
  xroad-base.service         loaded active     exited       X-Road initialization
  xroad-opmonitor.service    loaded activating auto-restart X-Road opmonitor daemon
  ```

  The second command must list six property names, as in [Annex A](#annex-a-security-server-default-database-properties).

## 3 Security Server Initial Configuration

Refer to X-Road 7. Security Server Installation Guide for Ubuntu [IG-SS](#Ref_IG-SS), section "Security Server Initial Configuration".

## 4 Installation Error handling

Refer to X-Road 7. Security Server Installation Guide for Ubuntu [IG-SS](#Ref_IG-SS), section "Installation Error Handling".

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

The file `/etc/xroad.properties` (or `/etc/xroad/xroad.properties`) holds the database administrator credentials. The installer adds the properties `<database>.database.admin_user` and `<database>.database.admin_password` for each database in `/etc/xroad/db.properties` that it creates, in addition to the properties `postgres.connection.user` and `postgres.connection.password` of the master user (see [2.6.4](#264-remote-database)).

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

The installer creates the databases and the database roles itself, using the master user (see [2.6.4](#264-remote-database)). The master user needs the attributes `CREATEDB` and `CREATEROLE`. It does not need to be a superuser. If `CREATEDB` is missing, the database creation step stops with a permission error.

The installation step of the secret store (OpenBao) also grants its new role to a role named `postgres`. The step then creates a schema that the new role owns. For this, the role `postgres` must exist, and the master user must be `postgres` or a member of the role `postgres` that can use `SET ROLE postgres` (PostgreSQL 16 and later: a membership with the `SET` option, which is the default). The attributes `CREATEDB` and `CREATEROLE` are not enough for this step. Without the membership, the step stops with the message `must be able to SET ROLE "openbao"`.

If the roles already exist, for example after a reinstallation, on PostgreSQL 16 and later the master user needs `ADMIN OPTION` on them. A superuser has it already.

## Annex C `xroad-secret-store-local` default configuration

Local Secret Store uses OpenBao for secrets storage. The default configuration files are located in `/etc/openbao/`, except the OpenBao configuration file.<br/>
Files:<br/>
`/usr/share/xroad/openbao/xroad-openbao.hcl` - OpenBao configuration file, shipped by the package. Contains the loopback listener and the storage options. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. A Security Server is a single node and has no node configuration file. `/usr/share/xroad/scripts/secret-store-cluster-config.sh --single-node` removes `/etc/xroad-secret-store/node.hcl` if it exists.<br/>
`xroad-openbao.env` - OpenBao database connection and credentials. Owner `openbao:xroad`, mode `640`.<br/>
`root-token` - root OpenBao token.<br/>
`unseal-keys` - OpenBao unseal keys.


