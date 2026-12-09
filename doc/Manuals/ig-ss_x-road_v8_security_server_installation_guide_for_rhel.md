# Security Server Installation Guide for RHEL <!-- omit in toc -->

**X-ROAD 8**

Version: 1.1
Doc. ID: IG-SS-RHEL-8

---

## Version history <!-- omit in toc -->

| Date       | Version | Description     | Author        |
|------------|---------|-----------------|---------------|
| 06.12.2026 | 1.0     | Initial version | Eneli Reimets |
| 09.12.2026 | 1.1     | Add the remote database setup, the manual creation of the database structure (Annex D) and the master user attributes. Remove the manual reload of the service manager on RHEL 10 | Eneli Reimets |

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
    - [2.7.4 Installing with the Installer Script](#274-installing-with-the-installer-script)
  - [2.8 Post-Installation Checks](#28-post-installation-checks)
    - [2.8.1 Starting the services](#281-starting-the-services)
    - [2.8.2 Checking the installation](#282-checking-the-installation)
  - [2.9 Installing the Support for Environmental Monitoring](#29-installing-the-support-for-environmental-monitoring)
  - [2.10 Installing an External Operational Monitoring Daemon](#210-installing-an-external-operational-monitoring-daemon)
- [3 Security Server Initial Configuration](#3-security-server-initial-configuration)
- [4 Installation Error handling](#4-installation-error-handling)
  - [4.1 PostgreSQL version is too old](#41-postgresql-version-is-too-old)
  - [4.2 Java 25 is not the default Java](#42-java-25-is-not-the-default-java)
  - [4.3 EPEL OpenBao package conflict](#43-epel-openbao-package-conflict)
  - [4.4 Repository or signing key error](#44-repository-or-signing-key-error)
- [Annex A Security Server Default Database Properties](#annex-a-security-server-default-database-properties)
- [Annex B Default Database Users](#annex-b-default-database-users)
- [Annex C `xroad-secret-store-local` default configuration](#annex-c-xroad-secret-store-local-default-configuration)
- [Annex D Create Database Structure Manually](#annex-d-create-database-structure-manually)
  - [D.1 Create the databases](#d1-create-the-databases)
  - [D.2 Store the administrator credentials](#d2-store-the-administrator-credentials)
  - [D.3 Store the connection properties](#d3-store-the-connection-properties)
  - [D.4 Store the connection properties of the secret store](#d4-store-the-connection-properties-of-the-secret-store)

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
3. <a id="Ref_IG-SS-RHEL" class="anchor"></a>\[IG-SS-RHEL\] X-Road 7. Security Server Installation Guide for Red Hat Enterprise Linux. Document ID: [IG-SS-RHEL](ig-ss_x-road_v6_security_server_installation_guide_for_rhel.md)

## 2 Installation

### 2.1 Prerequisites to Installation

The Security Server is officially supported on the following platforms:

* Red Hat Enterprise Linux (RHEL) 9.8 or newer, or RHEL 10.1 or newer, on an x86-64 platform.

The software can be installed both on physical and virtualized hardware.

This guide installs a Security Server with a PostgreSQL database and a local secret store (OpenBao). The database can be local, on the Security Server host, or remote, on another host. See [2.6.1 Local Database Setup](#261-local-database-setup) and [2.6.2 Remote Database Setup](#262-remote-database-setup).

Hardware security tokens (smartcard, USB token, Hardware Security Module) have not been tested on RHEL.


### 2.2 Reference Data

*Note*: The information in empty cells should be determined before the server’s installation, by the person performing the installation.

**Caution**: Data necessary for the functioning of the operating system is not included.


| **Ref** |                                                                                                                      | **Explanation**                                                                                                                                                                                                                                                                            |
|---------|----------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1.0     | RHEL 9.8 or newer, or 10.1 or newer (x86-64)<br>5 GiB RAM, 3 GB free disk space                                      | Minimum requirements, including the dataspace services and environmental and operational monitoring.                                                                                                                                                                                       |
| 1.1     | `https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/<major>/current`                                              | X-Road package repository. `<major>` is the RHEL major version, 9 or 10.                                                                                                                                                                                                                   |
| 1.2     | https://artifactory.niis.org/api/gpg/key/public                                                                      | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index) |
| 1.3     | https://pkgs.openbao.org/rpm                                                                                         | OpenBao package repository                                                                                                                                                                                                                                                                 |
| 1.4     |                                                                                                                      | Account name in the user interface                                                                                                                                                                                                                                                         |
| 1.5     | **Inbound ports from external network**                                                                              | Ports for inbound connections from the external network to the Security Server                                                                                                                                                                                                             |
| &nbsp;  | TCP 80                                                                                                               | Incoming ACME challenge requests from ACME servers                                                                                                                                                                                                                                         |
| &nbsp;  | TCP 5500                                                                                                             | Message exchange between Security Servers                                                                                                                                                                                                                                                  |
| &nbsp;  | TCP 5577                                                                                                             | Querying of OCSP responses between Security Servers                                                                                                                                                                                                                                        |
| &nbsp;  | TCP 7183                                                                                                             | DID documents, fetched by the Central Server and by other Security Servers. Default; chosen at installation, see [2.7.3](#273-did-and-dsp-ports)                                                                                                                                           |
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
| &nbsp;  | TCP 5432                                                                                                             | PostgreSQL connection to the remote database server, only when the database is remote (**reference data: 1.13**). 5432 is the default port                                                                                                                                                 |
| 1.9     |                                                                                                                      | Security Server internal IP address(es) and hostname(s)                                                                                                                                                                                                                                    |
| 1.10    |                                                                                                                      | Security Server public IP address, NAT address                                                                                                                                                                                                                                             |
| 1.11    | &lt;by default, the server’s IP addresses and names are added to the certificate’s Distinguished Name (DN) field&gt; | Information about the user interface TLS certificate                                                                                                                                                                                                                                       |
| 1.12    | &lt;by default, the server’s IP addresses and names are added to the certificate’s Distinguished Name (DN) field&gt; | Information about the services TLS certificate                                                                                                                                                                                                                                             |
| 1.13    |                                                                                                                      | Remote database only: the address and the port of the remote PostgreSQL server in the format `<host>:<port>`. It is one write address, see [2.6.2](#262-remote-database-setup)                                                                                                            |
| 1.14    |                                                                                                                      | Remote database only: the name and the password of the database master user. The default name is `postgres`. See [2.6.2](#262-remote-database-setup) and [Annex B](#annex-b-default-database-users)                                                                                       |

It is strongly recommended to protect the Security Server from unwanted access using a firewall (hardware or software based). The firewall can be applied to both incoming and outgoing connections depending on the security requirements of the environment where the Security Server is deployed. It is recommended to allow incoming traffic to specific ports only from explicitly defined sources using IP filtering. **Special attention should be paid with the firewall configuration since incorrect configuration may leave the Security Server vulnerable to exploits and attacks.**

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
| Out                 | Security Server                                          | Remote database server                                   | 5432                              | tcp          | Only when the database is remote. Target in the internal network. 5432 is the default port, see [2.6.2](#262-remote-database-setup)                                                   |
| In                  | Central Server                                           | Security Server                                          | 7183\*, 7185                      | tcp          |                                                                                                                                                                                       |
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
| PostgreSQL database           | 5432      | tcp          | Default PostgreSQL port. Local database only             |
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

* the server’s hardware (motherboard, CPU, network interface cards, storage system) must be supported by RHEL in general;
* a 64-bit dual-core Intel, AMD or compatible CPU; AES instruction set support is highly recommended;
* 5 GiB RAM. A virtual machine sold as "5 GB" may have less usable memory: 5 GB is about 4.66 GiB, and the kernel reserves some. Check `MemTotal` in `/proc/meminfo` before you install;
* a 100 Mbps network interface card.

Requirements to software and settings:

* an installed and configured RHEL 9.8 or newer, or RHEL 10.1 or newer, x86-64 operating system;
* if the Security Server is separated from other networks by a firewall and/or NAT, the necessary connections to and from the Security Server are allowed (**reference data: 1.5; 1.6; 1.7; 1.8**). The enabling of auxiliary services which are necessary for the functioning and management of the operating system (such as DNS, NTP, and SSH) stay outside the scope of this guide;
* the DID port (default 7183), the credentials port 7185 and the DSP port (default 8183) are allowed for inbound connections (**reference data: 1.5**). The DID and DSP ports are chosen at installation, see [2.7.3 DID and DSP ports](#273-did-and-dsp-ports). The Security Token Service port 7184 is called only by the Security Server itself, see [2.2.1](#221-network-diagram);
* if the Security Server has a private IP address, a corresponding NAT record must be created in the firewall (**reference data: 1.10**).

### 2.4 Preparing OS

* Install Java 25 (OpenJDK). The Security Server packages need Java 25 as the default Java. They install it too, but install it first so that you can check the default Java before the installation:

        sudo dnf install java-25-openjdk-headless

    Check that the output of the following command shows Java version 25:

        java -version

    If it does not, set the default Java to version 25 with *alternatives*:

        sudo alternatives --config java

* Set the operating system locale. Install the English language pack:

        sudo dnf install glibc-langpack-en

    Add the following line to the `/etc/environment` file:

        LC_ALL=en_US.UTF-8


### 2.5 Setup Package Repositories

Install `dnf-plugins-core`, which provides the `dnf config-manager` command:
```bash
sudo dnf install dnf-plugins-core
```

Find the RHEL major version of the host, add the Extra Packages for Enterprise Linux (EPEL) repository and add the X-Road package repository (**reference data: 1.1**). Run the three commands in the same shell session, because the next commands use the variable `RHEL_MAJOR_VERSION`:
```bash
RHEL_MAJOR_VERSION=$(source /etc/os-release; echo ${VERSION_ID%.*})
sudo dnf install https://dl.fedoraproject.org/pub/epel/epel-release-latest-${RHEL_MAJOR_VERSION}.noarch.rpm
sudo dnf config-manager --add-repo https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/${RHEL_MAJOR_VERSION}/current
```

Only the package `crudini` is fetched from EPEL.

Add the X-Road repository’s signing key to the list of trusted keys (**reference data: 1.2**):
```bash
sudo rpm --import https://artifactory.niis.org/api/gpg/key/public
```

Add OpenBao package repository (**reference data: 1.3**):
```bash
sudo mkdir -p /etc/pki/rpm-gpg
sudo curl -fsSL -o /etc/pki/rpm-gpg/openbao-gpg-pub-20240618.asc \
  https://openbao.org/assets/openbao-gpg-pub-20240618.asc

sudo rpm --import /etc/pki/rpm-gpg/openbao-gpg-pub-20240618.asc

sudo tee /etc/yum.repos.d/openbao.repo >/dev/null <<'EOF'
[openbao]
name=openbao
baseurl=https://pkgs.openbao.org/rpm/$basearch
repo_gpgcheck=0
gpgcheck=1
enabled=1
excludepkgs=openbao-hsm*
gpgkey=file:///etc/pki/rpm-gpg/openbao-gpg-pub-20240618.asc
sslverify=1
sslcacert=/etc/pki/tls/certs/ca-bundle.crt
metadata_expire=300
EOF
```

Exclude OpenBao from every EPEL repository, because the EPEL OpenBao packages are not compatible with X-Road:
```bash
for repo_id in $(dnf repolist --all -q | awk '{print $1}' | grep -i epel); do
  sudo dnf config-manager --save --setopt="${repo_id}.exclude=openbao*"
done
```

Update package repository metadata:
```bash
sudo dnf clean all
sudo dnf makecache
```

### 2.6 Database Setup

The Security Server stores its data in PostgreSQL databases. X-Road needs PostgreSQL 15 or later. The databases can be on the Security Server host (local) or on another host (remote). Do one of the two subsections below.

#### 2.6.1 Local Database Setup

When you install the default setup with a local database, install the database before the Security Server packages. If you use the installer script (see [2.7.4](#274-installing-with-the-installer-script)), the installer installs PostgreSQL itself, and only the module stream step below applies.

Only on RHEL 9: enable the `postgresql:16` module stream. The default module stream of RHEL 9 has a PostgreSQL version older than 15.

```bash
sudo dnf module enable postgresql:16
```

On RHEL 10, DNF module streams are not used and the default PostgreSQL version is 16, so this step is not needed.

When you install with the package manager, first install the PostgreSQL packages:

```bash
sudo dnf install postgresql-server postgresql-contrib
```

Then install the package `xroad-database-local`. It initializes the database server and starts it:

```bash
sudo dnf install xroad-database-local
```

Run the two commands separately. If you install the PostgreSQL packages and `xroad-database-local` in one command, the database server does not start.

#### 2.6.2 Remote Database Setup

This section is optional. Use it when PostgreSQL runs on another host. Then do not do the steps of [2.6.1 Local Database Setup](#261-local-database-setup). Set up and operate the database server yourself. The Security Server creates its databases and database roles on the remote server: `serverconf`, `messagelog`, `ds-control-plane`, `ds-identity-hub` and `openbao`, and `op-monitor` when the package `xroad-opmonitor` is installed. The default names of the databases and roles are in [Annex B](#annex-b-default-database-users).

The database server must meet these conditions:

* It runs PostgreSQL 15 or later.
* The Security Server host can connect to it on its PostgreSQL port (**reference data: 1.8; 1.13**).
* You know its write address (**reference data: 1.13**). This is the address and the port of the one server that accepts writes. It can be a primary server, a virtual IP address, a connection pooler or a managed database endpoint. Do not use a standby server, a read-only replica or a list of hosts.
* The package `postgresql-contrib` is installed on it. The database `serverconf` needs the extension `hstore`.
* You have a database master user (**reference data: 1.14**). This is a database role with the attributes CREATEDB and CREATEROLE. It does not need to be a superuser. See [Annex B](#annex-b-default-database-users).

Do these steps in this order, before you install the Security Server packages in [2.7](#27-security-server-installation):

1. Only on RHEL 9: enable the `postgresql:16` module stream. The package `xroad-database-remote` needs a PostgreSQL client of version 15 or later. The default module stream of RHEL 9 has version 13, so the installation of the package fails without this step.

   ```bash
   sudo dnf module enable postgresql:16
   ```

   On RHEL 10, DNF module streams are not used and the default PostgreSQL version is 16, so this step is not needed.

2. Install the package `xroad-database-remote`. It installs the PostgreSQL client. It does not install a database server.

   ```bash
   sudo dnf install xroad-database-remote
   ```

3. Store the user name and the password of the master user (**reference data: 1.14**). Create the file `/etc/xroad.properties`:

   ```bash
   sudo touch /etc/xroad.properties
   sudo chown root:root /etc/xroad.properties
   sudo chmod 600 /etc/xroad.properties
   ```

   Add the following properties to the file:

   ```properties
   postgres.connection.user=<master user>
   postgres.connection.password=<master password>
   ```

   **Keep these properties after the installation.** Upgrades and the reconfiguration of the packages run the database setup with the master user.

   If the master credentials must not be stored on the Security Server, create the database structure yourself as described in [Annex D Create Database Structure Manually](#annex-d-create-database-structure-manually) in place of steps 3 and 5. Then continue with step 4.

4. Check the connection to the database server, the version of the PostgreSQL client and the version of the database server. The command asks for the password of the master user:

   ```bash
   psql --version
   psql (PostgreSQL) 16.4

   psql -h <database host> -p <port> -U <master user> -d postgres -tAc 'show server_version'
   16.4
   ```

   The server version must be 15 or later. For the application level backup and restore to work, the major version of the client must be the same as or later than the major version of the server. If it is earlier, install a later version of the `postgresql` package (see https://www.postgresql.org/download/linux/redhat/). If you used Annex D, log in with the role `serverconf` and the database `serverconf` in place of the master user and the database `postgres`.

5. Write the connection URL of the database `serverconf` to `/etc/xroad/db.properties` before the installation of the Security Server. The setup of the databases `messagelog`, `op-monitor`, `ds-control-plane`, `ds-identity-hub` and `openbao` takes the database host from this URL. The package `xroad-proxy` writes the URL later than the setup of `openbao` and of the dataspace databases. Without the URL, these setups use the local host 127.0.0.1:5432.

   The package `xroad-base` has created the user `xroad` and the directory `/etc/xroad`. Create the file with the owner `xroad:xroad` and the mode 0640:

   ```bash
   sudo touch /etc/xroad/db.properties
   sudo chown xroad:xroad /etc/xroad/db.properties
   sudo chmod 0640 /etc/xroad/db.properties
   ```

   Add the URL with the write address of the database server (**reference data: 1.13**). Add only this property. The setup writes the other database properties itself:

   ```bash
   echo 'xroad.db.serverconf.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/serverconf' | sudo tee -a /etc/xroad/db.properties >/dev/null
   ```

6. Install the Security Server as described in [2.7 Security Server Installation](#27-security-server-installation). The installation creates the databases and the database roles on the remote database server.

### 2.7 Security Server Installation

Install the database first, as described in [2.6.1 Local Database Setup](#261-local-database-setup) or in [2.6.2 Remote Database Setup](#262-remote-database-setup). Then issue the following command to install the Security Server packages:

```bash
sudo dnf install xroad-securityserver
```

To use a country profile, install a country package instead. See [2.7.2 Country profile](#272-country-profile).

Packages for RHEL cannot ask questions during the installation. Instead, use the commands below to set the values that `apt` asks for on Ubuntu.

* Add an X-Road system administrator user (**reference data: 1.4**) whom all roles in the user interface are granted to. Add the user with the command

        sudo xroad-add-admin-user <username>

    User roles are discussed in detail in X-Road Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. Do not use the user name `xroad`, it is reserved for the X-Road system user.

* Optional: set the memory allocation of the Java Virtual Machine (JVM) used by the proxy service. For example, to apply the recommended values for the total memory of the server:

        sudo /usr/share/xroad/scripts/proxy_memory_helper.sh apply-recommended

    The script `proxy_memory_helper.sh` is described in section [21.1](ug-ss_x-road_6_security_server_user_guide.md#211-updating-proxy-services-memory-allocation-command-line-arguments) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

* Optional, before the first start of the services: set the names of the TLS certificates (see [2.7.1 Provisioning TLS certificates](#271-provisioning-tls-certificates)) and the DID and DSP ports (see [2.7.3 DID and DSP ports](#273-did-and-dsp-ports)). Without these commands, the packages use the default names and the default ports.

When these steps are done, start the services as described in [2.8.1 Starting the services](#281-starting-the-services).

#### 2.7.1 Provisioning TLS certificates

TLS certificates for the user interface, the information system access point and gRPC services are automatically provisioned at the application startup, using OpenBao PKI secrets engine (package `xroad-secret-store-local`).

The installation stores the default names for the certificates of the **user interface and management REST API** (`proxy-ui-api`) and of the **HTTPS access point of information systems** (`proxy`) (**reference data: 1.9; 1.11; 1.12**). The *Subject Common Name* is the name from the command `hostname -f`. The alternative names (*subjectAltName*) are the IP addresses and the hostnames that are detected from the operating system.

To use other names, run the following commands once for each of the two modules before the first start of the services. Replace the example values with your own values:

```bash
sudo /usr/share/xroad/scripts/write_tls_config.sh set proxy-ui-api server.domain.tld "IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld" --yes
sudo /usr/share/xroad/scripts/write_tls_config.sh set proxy server.domain.tld "IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld" --yes
```

* The *Subject Common Name* is a hostname in the format `server.domain.tld`.
* All IP addresses and domain names in use must be entered as alternative names in the format `IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld`.
* The option `--yes` replaces the names that the installation stored.

The TLS certificate for the dataspace services is not set at installation. It is enrolled later, with ACME or with a certificate signing request (CSR) in the user interface.

#### 2.7.2 Country profile

A country profile is a set of default values for system parameters that fit the rules of one country. The profiles are part of the product. A server without a country package uses only the default values of X-Road.

The profile files are in the X-Road source code, in the directory `src/lib/properties-core/src/main/resources/xroad-config/country-profile/`. There is one YAML file for each profile, named `<CC>.yaml`, where `<CC>` is the upper case country code. The files define the values of the profiles.

To use a country profile, install the country package `xroad-securityserver-<cc>` in place of the base package `xroad-securityserver`. Here `<cc>` is the lower case country code. To list the available country packages, run:

```bash
dnf search xroad-securityserver-
```

The country packages for RHEL are `xroad-securityserver-fi`, `xroad-securityserver-fo` and `xroad-securityserver-is`. There is no country package for Estonia. Install the package of your country. For example:

```bash
sudo dnf install xroad-securityserver-<cc>
```

A country package installs `xroad-securityserver` and `xroad-opmonitor`, so no other package is needed. The country profile switches operational monitoring on. The same command adds a country profile to a server that has only the base package. Only one country package can be installed on a server. On the first installation of a country package, the X-Road services that run are restarted so that they load the profile. A service that does not run loads the profile when it starts.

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

Choose the ports before the services start for the first time. They can still change until the DIDs are bound. A DID cannot change its port after it is bound.

The identity hub (`xroad-ds-identity-hub`) listens on the stored DID port, and the control plane (`xroad-ds-control-plane`) listens on the stored DSP port. Each service reads its key when it starts. When a key has no row, the service uses the default port.

Each port must be a number from 1024 to 65535, and the DID port must differ from the DSP port. A port that equals its default is not stored, because a missing row means the default.

**RPM packages**

The packages for RHEL do not ask for the ports. They store no port rows, so the services use the defaults 7183 and 8183. To use other ports, write the rows before the first start of the services. The keys are `xroad.dsp.did-port` and `xroad.dsp.dsp-port`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.dsp.did-port 7190 --yes
sudo /usr/share/xroad/scripts/db_property.sh set xroad.dsp.dsp-port 8190 --yes
```

The commands do not check the values. Use values that follow the rules above.

If the services already run with the defaults, restart the services that read the rows. Do this before the server is registered and its DIDs are bound:

```bash
sudo systemctl restart xroad-ds-identity-hub xroad-ds-control-plane xroad-proxy-ui-api
```

**The ports cannot change after the DIDs are bound.** This rule includes a hand edit of the stored value. The server does not block such an edit. A bound DID keeps the old DID port. Once the Security Server has published its DSP base URL, the published DSP base URL keeps the old DSP port. The identity hub and the control plane listen on the new ports, so peers cannot reach them. For a DSP port edit, the Security Server then shows the mismatch signal `dsp_base_url_mismatch` (see section [27.2](ug-ss_x-road_6_security_server_user_guide.md#272-host-status-and-mismatch-signals) of the Security Server User Guide). For a DID port edit, it shows no signal. Set the ports once, before the DIDs are bound.

**Firewall**

The DID port must accept inbound connections from the Central Server and from other Security Servers, which fetch DID documents from it. Other Security Servers send Dataspace Protocol messages to the DSP port. When a port differs from its default, change the firewall rules to match.

#### 2.7.4 Installing with the Installer Script

The X-Road installer script is a second way to install the Security Server. It asks the same questions on RHEL and on Ubuntu and does the installation steps for you. Use it instead of the package manager route in sections [2.5](#25-setup-package-repositories) and [2.7](#27-security-server-installation), not together with it.

The installer does these steps:

* sets the operating system locale and installs the English language pack `glibc-langpack-en`, EPEL, `dnf-plugins-core`, `crudini` and the other tools that it needs;
* adds the X-Road and OpenBao package repositories;
* installs the PostgreSQL packages for a local database. For a remote database, it installs the package `xroad-database-remote`, stores the master user, checks the connection and the PostgreSQL version, and writes the connection URL of the database `serverconf` (see [2.6.2](#262-remote-database-setup));
* creates the X-Road system administrator user, installs the Security Server package and stores the TLS names, the DID and DSP ports and the message log setting;
* asks if it must start `xroad-proxy`.

The installer supports the platforms in section [2.1](#21-prerequisites-to-installation): RHEL 9.8 or newer, and RHEL 10.1 or newer. It needs a terminal, because it asks a question for each setting that you did not put in the configuration file.

**Prerequisites**

Do these steps before you run the installer. The installer does not do them.

* Install Java 25 and make it the default Java, as described in section [2.4 Preparing OS](#24-preparing-os). The installer stops if the default Java is not version 25.

* Only on RHEL 9 and only for a local database: enable the `postgresql:16` module stream, as described in section [2.6.1 Local Database Setup](#261-local-database-setup). The installer installs PostgreSQL itself, so it needs no other step from that section. For a remote database, the installer enables the module stream itself, and you need no step from [2.6.2 Remote Database Setup](#262-remote-database-setup) except the conditions of the database server.

* Install `tar` and the `curl` command. The bootstrap script needs them. Many hosts have the package `curl-minimal`, which conflicts with the package `curl` but gives the same command. Ask for the command, not for a package:

        sudo dnf install tar /usr/bin/curl

**Run the installer**

The installer needs one setting that it cannot ask for: the address of the X-Road package repository, in the key `XROAD_REPO_URL_OVERRIDE`. Write this key to a configuration file. Then download the bootstrap script `get-xroad.sh` and run it with the full path of the configuration file. A relative path does not work. The script downloads the installer, changes to the directory of the installer and runs `xroad-installer.sh` with `sudo`. The installer asks for every other setting in the terminal.

```bash
echo "XROAD_REPO_URL_OVERRIDE='https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/<major>/current'" > xroad-installer.conf
curl -fsSL -O https://artifactory.niis.org/xroad-scripts/0.0.1-beta/get-xroad.sh
bash get-xroad.sh --config-file "$PWD/xroad-installer.conf"
```

Replace `<major>` with the RHEL major version of the host, 9 or 10 (**reference data: 1.1**). It is the same repository as in section [2.5](#25-setup-package-repositories). The installer imports the signing key of the X-Road repository from its default address, so the file needs no key setting.

The installer writes a log file `xroad-installer-<timestamp>.log` to the directory that you ran the command in.

At the end, the installer asks if it must start the Security Server. This question does not have a configuration key. When you answer yes, it starts `xroad-proxy`. The installer does not start the dataspace services `xroad-ds-control-plane` and `xroad-ds-identity-hub`.

Remove the configuration file when the installer is done:

```bash
rm xroad-installer.conf
```

**Unattended installation**

To make the installation repeatable, put the other settings in the configuration file too. The installer then asks only the question at the end about the start of the Security Server.

The installer reads the file as a shell script. Write a value that contains a space or a special character in single quotes. A value in single quotes cannot contain a single quote, so do not use a password that contains `'`. A key that you do not set is asked for in the terminal, with one exception: when you set `XROAD_DB_TYPE` in the file, the installer does not ask for the remote database keys. Then set all the required remote database keys in the file too.

The file holds the password of the administrator user, and for a remote database the password of the master user, in plain text. Create the file with mode 0600, so that only `root` can read it. The commands below create the file in the home directory of `root` and write the example values to it. Replace the example values with your own values. See the table below the example.

```bash
sudo install -m 0600 /dev/null /root/xroad-installer.conf
sudo tee /root/xroad-installer.conf >/dev/null <<'EOF'
XROAD_ADMIN_USERNAME=xrd
XROAD_ADMIN_PASSWORD='<admin password>'
XROAD_DB_TYPE=local
XROAD_SECRET_STORE_TYPE=local
XROAD_TLS_HOSTNAME=server.domain.tld
XROAD_TLS_ALT_NAMES=IP:1.2.3.4,DNS:server.domain.tld
XROAD_DID_PORT=7183
XROAD_DSP_PORT=8183
XROAD_SS_PACKAGE=xroad-securityserver
XROAD_PROXY_MEM_SETTING='512m 1g'
XROAD_MESSAGELOG_ENABLED=true
XROAD_REPO_URL_OVERRIDE='https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/<major>/current'
EOF
```

For a remote database, replace the line `XROAD_DB_TYPE=local` with the following lines. The password follows the rule for single quotes above. The installer keeps the master user in `/etc/xroad.properties` after the installation.

```bash
XROAD_DB_TYPE=remote
XROAD_DB_CONNECTION_HOST_PORT=db.domain.tld:5432
XROAD_DB_USER=<master user>
XROAD_DB_PASSWORD='<master password>'
```

| Key                        | Meaning                                                                                                                                                                                                                                                                                                                                | Default                           |
|----------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------|
| `XROAD_ADMIN_USERNAME`     | The user name of the system administrator user (**reference data: 1.4**). All roles in the user interface are granted to this user. Do not use `xroad`, it is reserved for the X-Road system user.                                                                                                                                     | `xrd` when asked in the terminal  |
| `XROAD_ADMIN_PASSWORD`     | The password of the administrator user. It is the password for the login to the user interface.                                                                                                                                                                                                                                        | not set, asked in the terminal    |
| `XROAD_DB_TYPE`            | The type of the database: `local` for PostgreSQL on the Security Server host, `remote` for PostgreSQL on another host (see [2.6.2 Remote Database Setup](#262-remote-database-setup)). With `remote`, the installer enables the module stream `postgresql:16` on RHEL 9, installs `xroad-database-remote`, stores the master user in `/etc/xroad.properties`, checks the connection and the PostgreSQL version, and writes the connection URL of `serverconf` to `/etc/xroad/db.properties` before it installs the Security Server. It keeps the master user in `/etc/xroad.properties`: do not remove it, see [2.6.2](#262-remote-database-setup).                                                                                                                                                                                                                                | asked in the terminal             |
| `XROAD_DB_CONNECTION_HOST_PORT` | Remote database only. The write address of the database server in the format `<host>:<port>` (**reference data: 1.13**). Required with `XROAD_DB_TYPE=remote`: the installer stops when it is not set. | none |
| `XROAD_DB_USER`            | Remote database only. The name of the database master user (**reference data: 1.14**). Required with `XROAD_DB_TYPE=remote`. The role needs the attributes CREATEDB and CREATEROLE, see [Annex B](#annex-b-default-database-users). | none |
| `XROAD_DB_PASSWORD`        | Remote database only. The password of the database master user (**reference data: 1.14**). Required with `XROAD_DB_TYPE=remote`. | none |
| `XROAD_DB_LIBPQ_CONTENT`   | Remote database only, optional. The content of the file `/etc/xroad/db_libpq.env`, which sets libpq environment variables, one on each line. The installer writes the file only when it does not exist. | none |
| `XROAD_SECRET_STORE_TYPE`  | The type of the secret store. This guide covers only the secret store on the Security Server host. Use `local`.                                                                                                                                                                                                                        | asked in the terminal             |
| `XROAD_TLS_HOSTNAME`       | The *Subject Common Name* of the TLS certificates of the user interface and of the information system access point, in the format `server.domain.tld` (**reference data: 1.9; 1.11; 1.12**). See [2.7.1 Provisioning TLS certificates](#271-provisioning-tls-certificates).                                                            | asked in the terminal             |
| `XROAD_TLS_ALT_NAMES`      | The alternative names (*subjectAltName*) of the TLS certificates, for example `IP:1.2.3.4,DNS:server.domain.tld`. Set this key together with `XROAD_TLS_HOSTNAME`: when one of the two keys is not set, the installer asks for the missing one.                                                                                        | asked in the terminal             |
| `XROAD_DID_PORT`           | The DID port, a number from 1024 to 65535. It must differ from the DSP port. The installer applies it on the first installation only. See [2.7.3 DID and DSP ports](#273-did-and-dsp-ports).                                                                                                                                           | 7183                              |
| `XROAD_DSP_PORT`           | The DSP port, a number from 1024 to 65535. It must differ from the DID port. The installer applies it on the first installation only.                                                                                                                                                                                                  | 8183                              |
| `XROAD_SS_PACKAGE`         | The Security Server package to install. Use `xroad-securityserver`, or a country package: `xroad-securityserver-fi`, `xroad-securityserver-fo` or `xroad-securityserver-is`. See [2.7.2 Country profile](#272-country-profile).                                                                                                        | asked in the terminal             |
| `XROAD_PROXY_MEM_SETTING`  | The memory allocation of the Java Virtual Machine (JVM) of the proxy service, as a minimum and a maximum such as `'512m 1g'`. In the file, only this form works. The choices for the recommended values and for the default values are available only when you answer the question in the dialog: leave the key out to get the dialog. | asked in the terminal             |
| `XROAD_MESSAGELOG_ENABLED` | Turns the message log on (`true`) or off (`false`). The message log records the exchanged messages for non-repudiation.                                                                                                                                                                                                                | `true` when asked in the terminal |
| `XROAD_REPO_URL_OVERRIDE`  | The address of the X-Road package repository. Set it to the same repository as in section [2.5](#25-setup-package-repositories), with `<major>` replaced by the RHEL major version of the host, 9 or 10 (**reference data: 1.1**). The installer default is the repository root, which does not hold the packages for RHEL.            | none                              |

Run the installer with this file, then remove the file, because it holds the password of the administrator user:

```bash
curl -fsSL -O https://artifactory.niis.org/xroad-scripts/0.0.1-beta/get-xroad.sh
bash get-xroad.sh --config-file /root/xroad-installer.conf
sudo rm /root/xroad-installer.conf
```

**After the installation**

Start the dataspace services. When you did not let the installer start `xroad-proxy`, start it too. The command in section [2.8.1 Starting the services](#281-starting-the-services) starts all three services. It does no harm when `xroad-proxy` already runs. Then do the checks in section [2.8.2 Checking the installation](#282-checking-the-installation).

### 2.8 Post-Installation Checks

#### 2.8.1 Starting the services

The packages for RHEL enable the X-Road services but do not start them. The installation starts only the services of the database and of the secret store: `postgresql`, `openbao` and `xroad-secret-store-local`. With a remote database, there is no local `postgresql` service. The dataspace services `xroad-ds-control-plane` and `xroad-ds-identity-hub` do not start together with `xroad-proxy`. Start the three services with one command:

```bash
sudo systemctl start xroad-proxy xroad-ds-control-plane xroad-ds-identity-hub
```

#### 2.8.2 Checking the installation

The installation is successful if system services are started and the user interface is responding.

* Ensure from the command line that X-Road services, OpenBao and PostgreSQL are in the `running` state (example output follows):
  ```bash
  sudo systemctl list-units "xroad-*" openbao.service postgresql.service

  UNIT                              LOAD   ACTIVE SUB     DESCRIPTION
  openbao.service                  loaded active running OpenBao
  postgresql.service               loaded active running PostgreSQL database server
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

The support for environmental monitoring functionality on a Security Server is provided by package xroad-monitor that is installed by default. The package enables the `xroad-monitor` service. The service starts together with `xroad-proxy` and runs the process that will gather and make available the monitoring information.

### 2.10 Installing an External Operational Monitoring Daemon

A standalone operational monitoring daemon runs on a host that is not the Security Server. This section describes how to install it on RHEL. For Ubuntu, see section 2.10 of the [Security Server Installation Guide for Ubuntu](ig-ss_x-road_v8_security_server_installation_guide.md#210-installing-an-external-operational-monitoring-daemon). The configuration of the daemon is in section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\]. This section does not repeat it.

**Prerequisites**

* The host runs RHEL 9.8 or newer, or RHEL 10.1 or newer, on an x86-64 platform (see [2.1](#21-prerequisites-to-installation)). The packages install Java 25 as a dependency. The host has the settings of section [2.4](#24-preparing-os), including Java 25 as the default Java, and on RHEL 9 the `postgresql:16` module stream (see [2.6.1](#261-local-database-setup)). The host needs no X-Road administrator user, no OpenBao and no secret store.
* The database of the daemon is a local PostgreSQL 15 or later, installed in step 2 below.
* The host has the same X-Road version as the Security Server that it serves.

**Installation**

1. Set up the package repositories as described in section [2.5](#25-setup-package-repositories). Skip the two steps that concern OpenBao: adding the OpenBao package repository and excluding OpenBao from the EPEL repositories. The host needs no OpenBao.

2. Install the PostgreSQL packages:

   ```bash
   sudo dnf install postgresql-server postgresql-contrib
   ```

3. Install the X-Road packages with a separate command:

   ```bash
   sudo dnf install xroad-opmonitor xroad-database-local
   ```

The installation creates the database `op-monitor` and its database roles in the local PostgreSQL server on 127.0.0.1 and writes the connection properties to `/etc/xroad/db.properties` (see [Annex A](#annex-a-security-server-default-database-properties)).

The Security Server connects to the daemon on TCP port 2081 (**reference data: 1.8**). Open this port in firewalld on the host of the daemon, only for the address of the Security Server (see [2.2](#22-reference-data)). 2081 is the default port. If you set a different `xroad.op-monitor.rpc.port` in \[[UG-SS](#Ref_UG-SS)\] 15.3.1, open that port.

The installation enables the service `xroad-opmonitor` but does not start it. The daemon cannot run before the host is configured, so its first start fails. Continue with section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide.

**Verification**

* Ensure that the package is installed and that the database properties of the daemon exist. The command prints the property names only:

  ```bash
  sudo systemctl list-units --all "xroad-*" "postgresql*"
  sudo grep -E '^xroad\.db\.op-monitor\.hibernate\.' /etc/xroad/db.properties | cut -d= -f1
  ```

  The first command must list `xroad-opmonitor.service` as `loaded`. The installation does not start the daemon, so its state is `inactive` until the host is configured. Example output:

  ```text
  UNIT                    LOAD   ACTIVE   SUB     DESCRIPTION
  postgresql.service      loaded active   running PostgreSQL database server
  xroad-base.service      loaded inactive dead    X-Road initialization
  xroad-opmonitor.service loaded inactive dead    X-Road opmonitor daemon
  ```

  The second command must list six property names, as in [Annex A](#annex-a-security-server-default-database-properties).

## 3 Security Server Initial Configuration

Refer to X-Road 7. Security Server Installation Guide for RHEL [IG-SS-RHEL](#Ref_IG-SS-RHEL), section "Security Server Initial Configuration". Configure backup encryption as described in section [13.4](ug-ss_x-road_6_security_server_user_guide.md#134-backup-encryption-configuration) of the Security Server User Guide \[[UG-SS](#Ref_UG-SS)\].

## 4 Installation Error handling

This section lists the installation errors that are specific to X-Road 8 on RHEL. For the other installation errors, refer to X-Road 7. Security Server Installation Guide for RHEL [IG-SS-RHEL](#Ref_IG-SS-RHEL), section "Installation Error handling".

### 4.1 PostgreSQL version is too old

The installation of the package `xroad-database-local`, the setup of the databases on a remote database server, or the installer stops with a message like the following:

```
ERROR: PostgreSQL version 13 is not supported. Minimum required version is 15.
```

The version number in the message is the PostgreSQL version that is installed on the host. X-Road needs PostgreSQL 15 or later. On RHEL 9 the default PostgreSQL version is 13.

The failed installation leaves the host in an incomplete state. Start the installation again on a clean host, and enable the `postgresql:16` module stream before you install PostgreSQL, as described in section [2.6.1 Local Database Setup](#261-local-database-setup).

With a remote database, the version in the message can also be the version of the database server. Use a database server with PostgreSQL 15 or later (see [2.6.2 Remote Database Setup](#262-remote-database-setup)).

On RHEL 9, the installation of the package `xroad-database-remote` can fail because `dnf` reports that the package needs `postgresql >= 15`. The PostgreSQL client of the default module stream is too old. Enable the `postgresql:16` module stream as in step 1 of [2.6.2 Remote Database Setup](#262-remote-database-setup) and install the package again.

On RHEL 10 the default PostgreSQL version is 16. A local database does not cause this error there. With a remote database, only an old database server causes it.

### 4.2 Java 25 is not the default Java

The package installation prints the following message:

```
Cannot find supported java version. Please set system default java installation with 'alternatives' command.
```

The installer stops with one of the following messages. The first message shows that another Java version is the default. The second message shows that Java is not installed.

```
Java 25 is NOT the default version (Found: <first line of the output of java -version>). Please use 'alternatives --config java' to set it.
Java is not installed. Java 25 is required (can be installed using 'sudo dnf install java-25-openjdk-headless').
```

Install Java 25, check the default Java version and set it with *alternatives* if needed, as described in section [2.4 Preparing OS](#24-preparing-os).

### 4.3 EPEL OpenBao package conflict

`dnf` selects the `openbao` package from an EPEL repository instead of the OpenBao repository, or reports a conflict between the two. The EPEL OpenBao packages are not compatible with X-Road.

Exclude OpenBao from every EPEL repository with the commands in section [2.5 Setup Package Repositories](#25-setup-package-repositories), including the update of the repository metadata. Then run the installation again.

The exclusion does not remove an EPEL `openbao` package that is already installed. To see the repository that the installed package comes from, run:

```bash
dnf info --installed openbao
```

If the line `From repo` names an EPEL repository, remove the package and run the installation again, so that `dnf` installs `openbao` from the OpenBao repository:

```bash
sudo dnf remove openbao
```

Do this only on a host where `xroad-secret-store-local` is not installed. `dnf remove` also removes the packages that need `openbao`, and `xroad-secret-store-local` is one of them.

### 4.4 Repository or signing key error

`dnf` cannot download the repository metadata (for example, the error `Status code: 404`), or it cannot verify a package signature (for example, the error `Public key ... is not installed` or `GPG check FAILED`).

Check the following, as described in section [2.5 Setup Package Repositories](#25-setup-package-repositories):

* The X-Road repository URL contains the RHEL major version of the host, `https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/<major>/current`. If the variable `RHEL_MAJOR_VERSION` was empty in the shell session of the `dnf config-manager --add-repo` command, the URL is wrong. Remove the wrong repository file from `/etc/yum.repos.d/` and run the command again. When you use the installer, the same URL is set with `XROAD_REPO_URL_OVERRIDE`.
* The X-Road signing key is imported, as in the repository key step.
* The OpenBao signing key is imported, as in the OpenBao repository step.

Then update the repository metadata:

```bash
sudo dnf clean all
sudo dnf makecache
```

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
| master user      | all databases | role attributes CREATEDB and CREATEROLE | The database master user: the database role named by `postgres.connection.user` in `/etc/xroad.properties`, `postgres` by default. It needs no superuser attribute. |

If a database role already exists and its password differs from the one stored in `db.properties`, the installation stops with the message "Logging in as database role '<role>' failed". Set the stored password in `db.properties` to match the role and rerun the installation.

For the role `openbao`, the stored password is not in `db.properties`. It is in `/etc/openbao/xroad-openbao.env` (see [Annex C](#annex-c-xroad-secret-store-local-default-configuration)).

The master user is the database role named by `postgres.connection.user` in `/etc/xroad.properties`. The default is `postgres`. The package setup scripts and the installer use it to create the databases, the roles and the schemas above. It needs the role attributes CREATEDB and CREATEROLE. It does not need to be a superuser, and no role named `postgres` is required. If the roles already exist, on PostgreSQL 16 and later the master user also needs ADMIN OPTION on them. A superuser grants it with `GRANT "<role>" TO "<master user>" WITH ADMIN OPTION;`. When you create the database structure yourself as in [Annex D](#annex-d-create-database-structure-manually), the Security Server needs no master user.

## Annex C `xroad-secret-store-local` default configuration

Local Secret Store uses OpenBao for secrets storage. The default configuration files are located in `/etc/openbao/`, except the OpenBao configuration file.<br/>
Files:<br/>
`/usr/share/xroad/openbao/xroad-openbao.hcl` - OpenBao configuration file, shipped by the package. Contains the loopback listener and the storage options. Owner `root:root`, mode `644`, in a directory with owner `root:root` and mode `755`. Do not edit it. A Security Server is a single node and has no node configuration file. `/usr/share/xroad/scripts/secret-store-cluster-config.sh --single-node` removes `/etc/xroad-secret-store/node.hcl` if it exists.<br/>
`xroad-openbao.env` - OpenBao database connection and credentials. Owner `openbao:xroad`, mode `640`.<br/>
`root-token` - root OpenBao token.<br/>
`unseal-keys` - OpenBao unseal keys.

## Annex D Create Database Structure Manually

Use this annex when the Security Server must not store the credentials of a database master user. You create the databases, the database roles and the schemas on the database server. Then you give the Security Server the connection properties. This annex replaces steps 3 and 5 of [2.6.2 Remote Database Setup](#262-remote-database-setup). Do steps 1 and 2 of that section first, and step 4 after this annex.

The Security Server uses these databases:

* `serverconf` for the Security Server configuration (required)
* `messagelog` for the message records (required)
* `ds-control-plane` and `ds-identity-hub` (required)
* `openbao` for the secrets of the local secret store (required)
* `op-monitor` for the operational monitoring data (only when you install the package `xroad-opmonitor`)

The databases can be on one database server or on several servers. By default, the database, the runtime role and the schema have the same name. The name of the owner role is the database name with the suffix `_admin`. Only `op-monitor` differs: its roles and schema are named `opmonitor`. The database `openbao` has one role only. You can use other names. When several Security Servers share one database server, each Security Server needs its own database names and role names.

| Database           | Owner role               | Runtime role       | Schema             | hstore |
|--------------------|--------------------------|--------------------|--------------------|--------|
| `serverconf`       | `serverconf_admin`       | `serverconf`       | `serverconf`       | yes    |
| `messagelog`       | `messagelog_admin`       | `messagelog`       | `messagelog`       | no     |
| `op-monitor`       | `opmonitor_admin`        | `opmonitor`        | `opmonitor`        | no     |
| `ds-control-plane` | `ds-control-plane_admin` | `ds-control-plane` | `ds-control-plane` | no     |
| `ds-identity-hub`  | `ds-identity-hub_admin`  | `ds-identity-hub`  | `ds-identity-hub`  | no     |
| `openbao`          | `openbao`                | `openbao`          | `openbao`          | no     |

For each password use only letters, digits, `_` and `-`. The examples contain placeholders only: replace each value in angle brackets.

### D.1 Create the databases

Install the package `postgresql-contrib` on the database server. The extension `hstore` is part of it:

```bash
sudo dnf install postgresql-contrib
```

Log in to the database server with a superuser or with a role that has the attributes CREATEDB and CREATEROLE:

```bash
psql -h <database host> -p <port> -U <login user> -d postgres
```

Run the commands of each database in the same `psql` session, in the order shown. `<login user>` is the role of that session. When a database already exists on the server, create only the missing objects.

**serverconf**

```sql
CREATE DATABASE "serverconf" ENCODING 'UTF8';
CREATE ROLE "serverconf_admin" LOGIN PASSWORD '<serverconf_admin password>';
CREATE ROLE "serverconf" LOGIN PASSWORD '<serverconf password>';
GRANT "serverconf_admin" TO "<login user>";
GRANT "serverconf" TO "<login user>";
\c "serverconf"
REVOKE ALL ON DATABASE "serverconf" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "serverconf" TO "serverconf_admin";
GRANT TEMPORARY, CONNECT ON DATABASE "serverconf" TO "serverconf";
CREATE SCHEMA IF NOT EXISTS "serverconf" AUTHORIZATION "serverconf_admin";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "serverconf_admin";
GRANT USAGE ON SCHEMA public TO "serverconf";
CREATE EXTENSION IF NOT EXISTS hstore SCHEMA public;
```

**messagelog**

```sql
CREATE DATABASE "messagelog" ENCODING 'UTF8';
CREATE ROLE "messagelog_admin" LOGIN PASSWORD '<messagelog_admin password>';
CREATE ROLE "messagelog" LOGIN PASSWORD '<messagelog password>';
GRANT "messagelog_admin" TO "<login user>";
GRANT "messagelog" TO "<login user>";
\c "messagelog"
REVOKE ALL ON DATABASE "messagelog" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "messagelog" TO "messagelog_admin";
GRANT TEMPORARY, CONNECT ON DATABASE "messagelog" TO "messagelog";
CREATE SCHEMA IF NOT EXISTS "messagelog" AUTHORIZATION "messagelog_admin";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "messagelog_admin";
GRANT USAGE ON SCHEMA public TO "messagelog";
```

**op-monitor** (only with the package `xroad-opmonitor`)

```sql
CREATE DATABASE "op-monitor" ENCODING 'UTF8';
CREATE ROLE "opmonitor_admin" LOGIN PASSWORD '<opmonitor_admin password>';
CREATE ROLE "opmonitor" LOGIN PASSWORD '<opmonitor password>';
GRANT "opmonitor_admin" TO "<login user>";
GRANT "opmonitor" TO "<login user>";
\c "op-monitor"
REVOKE ALL ON DATABASE "op-monitor" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "op-monitor" TO "opmonitor_admin";
GRANT TEMPORARY, CONNECT ON DATABASE "op-monitor" TO "opmonitor";
CREATE SCHEMA IF NOT EXISTS "opmonitor" AUTHORIZATION "opmonitor_admin";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "opmonitor_admin";
GRANT USAGE ON SCHEMA public TO "opmonitor";
```

**ds-control-plane**

```sql
CREATE DATABASE "ds-control-plane" ENCODING 'UTF8';
CREATE ROLE "ds-control-plane_admin" LOGIN PASSWORD '<ds-control-plane_admin password>';
CREATE ROLE "ds-control-plane" LOGIN PASSWORD '<ds-control-plane password>';
GRANT "ds-control-plane_admin" TO "<login user>";
GRANT "ds-control-plane" TO "<login user>";
\c "ds-control-plane"
REVOKE ALL ON DATABASE "ds-control-plane" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "ds-control-plane" TO "ds-control-plane_admin";
GRANT TEMPORARY, CONNECT ON DATABASE "ds-control-plane" TO "ds-control-plane";
CREATE SCHEMA IF NOT EXISTS "ds-control-plane" AUTHORIZATION "ds-control-plane_admin";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "ds-control-plane_admin";
GRANT USAGE ON SCHEMA public TO "ds-control-plane";
```

**ds-identity-hub**

```sql
CREATE DATABASE "ds-identity-hub" ENCODING 'UTF8';
CREATE ROLE "ds-identity-hub_admin" LOGIN PASSWORD '<ds-identity-hub_admin password>';
CREATE ROLE "ds-identity-hub" LOGIN PASSWORD '<ds-identity-hub password>';
GRANT "ds-identity-hub_admin" TO "<login user>";
GRANT "ds-identity-hub" TO "<login user>";
\c "ds-identity-hub"
REVOKE ALL ON DATABASE "ds-identity-hub" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "ds-identity-hub" TO "ds-identity-hub_admin";
GRANT TEMPORARY, CONNECT ON DATABASE "ds-identity-hub" TO "ds-identity-hub";
CREATE SCHEMA IF NOT EXISTS "ds-identity-hub" AUTHORIZATION "ds-identity-hub_admin";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "ds-identity-hub_admin";
GRANT USAGE ON SCHEMA public TO "ds-identity-hub";
```

**openbao** (one role)

```sql
CREATE DATABASE "openbao" ENCODING 'UTF8';
CREATE ROLE "openbao" LOGIN PASSWORD '<openbao password>';
GRANT "openbao" TO "<login user>";
\c "openbao"
REVOKE ALL ON DATABASE "openbao" FROM PUBLIC;
GRANT CREATE, TEMPORARY, CONNECT ON DATABASE "openbao" TO "openbao";
CREATE SCHEMA IF NOT EXISTS "openbao" AUTHORIZATION "openbao";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "openbao";
```

### D.2 Store the administrator credentials

The Security Server uses the owner roles to run the database migrations at the installation and at the upgrades. The file `/etc/xroad.properties` is the same file as in step 3 of [2.6.2 Remote Database Setup](#262-remote-database-setup). Create it and add the owner roles. Do not add the properties `postgres.connection.user` and `postgres.connection.password`:

```bash
sudo touch /etc/xroad.properties
sudo chown root:root /etc/xroad.properties
sudo chmod 600 /etc/xroad.properties
```

```properties
serverconf.database.admin_user = serverconf_admin
serverconf.database.admin_password = <serverconf_admin password>
messagelog.database.admin_user = messagelog_admin
messagelog.database.admin_password = <messagelog_admin password>
op-monitor.database.admin_user = opmonitor_admin
op-monitor.database.admin_password = <opmonitor_admin password>
ds-control-plane.database.admin_user = ds-control-plane_admin
ds-control-plane.database.admin_password = <ds-control-plane_admin password>
ds-identity-hub.database.admin_user = ds-identity-hub_admin
ds-identity-hub.database.admin_password = <ds-identity-hub_admin password>
```

Add the two `op-monitor` properties only when you install the package `xroad-opmonitor`. If you used other role names, use your own.

### D.3 Store the connection properties

The package `xroad-base` has created the user `xroad` and the directory `/etc/xroad`. Create the file `/etc/xroad/db.properties` with the owner `xroad:xroad` and the mode 0640:

```bash
sudo touch /etc/xroad/db.properties
sudo chown xroad:xroad /etc/xroad/db.properties
sudo chmod 0640 /etc/xroad/db.properties
```

The connection URL format is `jdbc:postgresql://<database host>:<port>/<database name>`. Use the write address of the database server (**reference data: 1.13**). Add the following properties. If you used other database names, role names or schema names, use your own values:

```properties
xroad.db.serverconf.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/serverconf
xroad.db.serverconf.hibernate.connection.username = serverconf
xroad.db.serverconf.hibernate.connection.password = <serverconf password>
xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema = serverconf,public

xroad.db.messagelog.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/messagelog
xroad.db.messagelog.hibernate.connection.username = messagelog
xroad.db.messagelog.hibernate.connection.password = <messagelog password>
xroad.db.messagelog.hibernate.hikari.dataSource.currentSchema = messagelog,public

xroad.db.op-monitor.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/op-monitor
xroad.db.op-monitor.hibernate.connection.username = opmonitor
xroad.db.op-monitor.hibernate.connection.password = <opmonitor password>
xroad.db.op-monitor.hibernate.hikari.dataSource.currentSchema = opmonitor,public

xroad.db.ds-control-plane.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/ds-control-plane
xroad.db.ds-control-plane.hibernate.connection.username = ds-control-plane
xroad.db.ds-control-plane.hibernate.connection.password = <ds-control-plane password>
xroad.db.ds-control-plane.hibernate.hikari.dataSource.currentSchema = ds-control-plane,public

xroad.db.ds-identity-hub.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/ds-identity-hub
xroad.db.ds-identity-hub.hibernate.connection.username = ds-identity-hub
xroad.db.ds-identity-hub.hibernate.connection.password = <ds-identity-hub password>
xroad.db.ds-identity-hub.hibernate.hikari.dataSource.currentSchema = ds-identity-hub,public
```

Add the `op-monitor` properties only when you install the package `xroad-opmonitor`. The property `currentSchema` is required. If it is missing, the setup uses the schema `public`. The setup adds the schema parameter to the `ds-control-plane` and `ds-identity-hub` URLs itself.

### D.4 Store the connection properties of the secret store

The local secret store reads its database connection from `/etc/openbao/xroad-openbao.env`. Install the package `openbao` first. Then create the file with the owner `openbao:xroad` and the mode 0640, and install the Security Server only after that:

```bash
sudo dnf install openbao
sudo touch /etc/openbao/xroad-openbao.env
sudo chown openbao:xroad /etc/openbao/xroad-openbao.env
sudo chmod 0640 /etc/openbao/xroad-openbao.env
```

Add the following properties. The password is part of the URL and is not encoded, so it must not contain other characters than letters, digits, `_` and `-`:

```properties
BAO_PG_USER=openbao
BAO_PG_PASSWORD=<openbao password>
BAO_PG_HOST=<database host>
BAO_PG_PORT=<port>
BAO_PG_DATABASE=openbao
BAO_PG_SCHEMA=openbao
BAO_PG_CONNECTION_URL=postgres://openbao:<openbao password>@<database host>:<port>/openbao?search_path=openbao
```

Then do step 4 and step 6 of [2.6.2 Remote Database Setup](#262-remote-database-setup).
