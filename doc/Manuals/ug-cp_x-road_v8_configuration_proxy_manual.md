# X-Road 8: Registry Proxy Manual

Version: 1.3  
Doc. ID: UG-CP-8

## Version History

| Date       | Version | Description     | Author          |
|------------|---------|-----------------|-----------------|
| 11.12.2026 | 1.0     | Initial version | Justas Samuolis |
| 21.12.2026 | 1.1     | The log file is named `registry-proxy.log` | Justas Samuolis |
| 23.12.2026 | 1.2     | Updated the references to the X-Road 8: System Parameters User Guide | Eneli Reimets   |
| 29.12.2026 | 1.3     | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace | Egidijus Milierius |

## Table of Contents

<!-- vim-markdown-toc GFM -->

- [X-Road 8: Registry Proxy Manual](#x-road-8-registry-proxy-manual)
  - [Version History](#version-history)
  - [Table of Contents](#table-of-contents)
  - [License](#license)
  - [1 Introduction](#1-introduction)
    - [1.1 Target Audience](#11-target-audience)
    - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
    - [1.3 References](#13-references)
    - [1.4 X-Road Registry Proxy](#14-x-road-registry-proxy)
  - [2 Installation](#2-installation)
    - [2.1 Supported Platforms](#21-supported-platforms)
    - [2.2 Reference Data](#22-reference-data)
    - [2.3 Requirements for the Registry Proxy](#23-requirements-for-the-registry-proxy)
    - [2.4 Preparing OS](#24-preparing-os)
    - [2.5 Installation](#25-installation)
    - [2.6 Post-Installation Checks](#26-post-installation-checks)
    - [2.7 Hardware Tokens](#27-hardware-tokens)
    - [2.8 Configuring TLS Certificates](#28-configuring-tls-certificates)
  - [3 Configuration](#3-configuration)
    - [3.1 Prerequisites](#31-prerequisites)
      - [3.1.1 Security Token Activation](#311-security-token-activation)
      - [3.1.2 User Access Privileges](#312-user-access-privileges)
    - [3.2 General Configuration](#32-general-configuration)
      - [3.2.1 Configuration Structure of the Instances](#321-configuration-structure-of-the-instances)
    - [3.3 Proxy Instance Reference Data](#33-proxy-instance-reference-data)
    - [3.4 Proxy Instance Configuration](#34-proxy-instance-configuration)
    - [3.5 Additional Configuration](#35-additional-configuration)
      - [3.5.1 Changing the Validity Interval](#351-changing-the-validity-interval)
      - [3.5.2 Deleting the Signing Keys](#352-deleting-the-signing-keys)
      - [3.5.3 Changing the Active Signing Key](#353-changing-the-active-signing-key)
    - [3.6 Administration REST API](#36-administration-rest-api)
      - [3.6.1 Managing API Keys](#361-managing-api-keys)
      - [3.6.2 Sending Requests](#362-sending-requests)
      - [3.6.3 Endpoints](#363-endpoints)

<!-- vim-markdown-toc -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1 Introduction

### 1.1 Target Audience

The intended audience of this manual are X-Road system administrators responsible for installing and using the X-Road 8 Registry Proxy software.

The document is intended for readers with a moderate knowledge of Linux server management, computer networks, and the X-Road working principles.

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).
2. <a id="Ref_UG-SYSPAR-8" class="anchor"></a>\[UG-SYSPAR-8\] X-Road 8: System Parameters User Guide. Document ID: [UG-SYSPAR-8](ug-syspar_x-road_v8_system_parameters.md).

### 1.4 X-Road Registry Proxy

The Registry Proxy acts as an intermediary between X-Road servers in the matters of global configuration exchange.

The goal of the Registry Proxy is to download an X-Road global configuration from a provided configuration source and further distribute it in a secure way. Optionally, the downloaded global configuration may be modified to suit the requirements of the Registry Proxy owner.

The Registry Proxy can be configured to mediate several global configurations (from multiple configuration sources).

The Registry Proxy keeps its service settings in a PostgreSQL database. The settings of each proxy instance are in the file `conf.ini` of the instance. The signing keys are managed by the X-Road signer service.

## 2 Installation

### 2.1 Supported Platforms

The Registry Proxy runs on the Ubuntu Server 24.04 and 26.04 LTS operating system on a 64-bit platform. Ubuntu is the only supported operating system, because the Registry Proxy is distributed only as .deb packages.

The software can be installed both on physical and virtualized hardware.

### 2.2 Reference Data

**Note:** The information in empty cells has to be determined before the server’s installation, by the person performing the installation.

**Caution:** Data necessary for the functioning of the operating system is not included.

| Ref | Value | Explanation |
|-----|-------|-------------|
| 1.0 | Ubuntu 24.04 or 26.04 (x86-64), 64bit<br>2 GB RAM, 3 GB free disk space | Minimum requirements. |
| 1.1 | https://artifactory.niis.org/xroad8-snapshot-deb | X-Road package repository. |
| 1.2 | https://artifactory.niis.org/api/gpg/key/public | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index) |
| 1.3 | https://pkgs.openbao.org/deb | OpenBao package repository. |
| 1.4 | TCP 80, 443 | Global configuration distribution.<br>Ports for inbound connections (from the external network to the Registry Proxy). |
| 1.5 | TCP 80, 443 | Global configuration download and software updates.<br>Ports for outbound connections (from the Registry Proxy to the external network). |
| 1.6 | | Registry Proxy’s public IP address, NAT address or DNS name. |
| 1.7 | TCP 4000 | HTTPS administration REST API, API key authentication.<br>Port for inbound connections (from the internal network to the Registry Proxy only). **Must not be accessible from the internet!** |
| 1.8 | PostgreSQL 15 or newer, TCP 5432 | The Registry Proxy database. A local database accepts connections on the loopback interface only. |
| 1.9 | TCP 8200 | OpenBao secret store. A local secret store accepts connections on the loopback interface only. |
| 1.10 | <by default, the server’s host name is the common name and its IP addresses and names are the alternative names; the installation asks for them> | The TLS certificate for the global configuration distribution. The same names are used in the TLS certificate of the administration REST API (reference data: 1.7). |

The signer service listens on TCP 5560 on the loopback interface. The ports 5432, 5560 and 8200 are for the internal communication of the server and do not need a firewall rule.

### 2.3 Requirements for the Registry Proxy

Minimum recommended hardware parameters:

* the server’s hardware (motherboard, CPU, network interface cards, storage system) must be supported by Ubuntu in general;
* a 64-bit dual-core Intel, AMD or compatible CPU; AES instruction set support is highly recommended;
* 2 GB RAM;
* a 100 Mbps network interface card;
* if necessary, interfaces for the use of hardware tokens.

Requirements to software and settings:

* an installed and configured supported version of Ubuntu x86-64 operating system;
* a server that is used only for the Registry Proxy. The Registry Proxy cannot be installed together with a Registry or a Connector;
* if the Registry Proxy is separated from other networks by a firewall and/or NAT, the firewall must allow two connections. The clients of the Registry Proxy connect to it (reference data: 1.4). The Registry Proxy connects to the configuration source (reference data: 1.5). The enabling of auxiliary services which are necessary for the functioning and management of the operating system (such as DNS, NTP, and SSH) is outside the scope of this guide;
* if the Registry Proxy is separated from other networks by a firewall, administration REST API connections from the internal network must be allowed (reference data: 1.7);
* if the Registry Proxy has a private IP address, a corresponding NAT record must be created in the firewall (reference data: 1.6).

### 2.4 Preparing OS

- Ensure that the packages `locales` and `lsb-release` are present:

  ```bash
  sudo apt install -y locales lsb-release
  ```

- Generate the locale `en_US.UTF-8`. The installation of the X-Road packages sets `LC_ALL=en_US.UTF-8` in the file `/etc/environment`.

  ```bash
  sudo locale-gen en_US.UTF-8
  ```

### 2.5 Installation

To install the X-Road Registry Proxy software, follow these steps.

1.  Add the X-Road repository’s signing key to the list of trusted keys (**reference data: 1.2**):

    ```bash
    sudo curl -fsSL -o /usr/share/keyrings/xroad-keyring.asc https://artifactory.niis.org/api/gpg/key/public
    ```

2.  Add the X-Road package repository (**reference data: 1.1**):

    ```bash
    echo "deb [signed-by=/usr/share/keyrings/xroad-keyring.asc] https://artifactory.niis.org/xroad8-snapshot-deb $(lsb_release -sc)-current main" | sudo tee /etc/apt/sources.list.d/xroad.list > /dev/null
    ```

3.  Add the OpenBao package repository (**reference data: 1.3**):

    ```bash
    curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc | sudo tee /usr/share/keyrings/openbao-keyring.asc > /dev/null
    echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb/ stable main" | sudo tee /etc/apt/sources.list.d/openbao.list > /dev/null
    ```

4.  Update the package repository metadata and install the Registry Proxy packages:

    ```bash
    sudo apt update
    sudo apt install xroad-registry-proxy
    ```

    While nginx is installed, apt can print the following messages:

    ```
    Job for nginx.service failed.
    See "systemctl status nginx.service" and "journalctl -xeu nginx.service" for details.
    invoke-rc.d: initscript nginx, action "reload" failed.
    ```

    The site configuration of the Registry Proxy and its TLS certificate do not exist yet at that moment. Check the state of nginx as described in [2.6 Post-Installation Checks](#26-post-installation-checks).

Upon the first installation of the Registry Proxy software, the system asks for the following information.

- The database server (reference data: 1.8). The package `xroad-secret-store-local` asks this question first. The prompt is "Insert database server connection string". The default value is `127.0.0.1:5432`. With the local database, accept the default value. OpenBao and the Registry Proxy use this database server.

  The package `apt-utils` (part of a standard Ubuntu installation) must be installed for this question. Without `apt-utils`, the installation does not ask the question and can print the following warning:

  ```
  Warning: the database address question xroad-common/database-host is not available. OpenBao uses 127.0.0.1:5432 and the Central Server database checks are skipped. Install apt-utils or preseed xroad-common/database-host and xroad-common/skip-cs-db-migrations.
  ```

  With the local database, the address `127.0.0.1:5432` is correct and the Registry checks do not apply to the Registry Proxy. Ignore the warning; no action is necessary.

- The TLS certificate subject name for the global configuration distribution over HTTPS (reference data: 1.10). The prompt is "Insert TLS certificate subject name for Global configuration distribution over HTTPS". The host name detected from the operating system is suggested as the default value, in the format `/CN=<host name>`.

  The certificate owner’s Distinguished Name must be entered in the format: `/CN=server.domain.tld`.

- The TLS certificate subject alternative names for the global configuration distribution over HTTPS (reference data: 1.10). The prompt is "Insert TLS certificate subject alternative names for Global configuration distribution over HTTPS". The IP addresses and the full and short host names detected from the operating system are suggested as the default value, in the format `IP:<IP address>,DNS:<full host name>,DNS:<short host name>`.

  All IP addresses and domain names in use must be entered as alternative names in the format: `IP:1.2.3.4,IP:4.3.2.1,DNS:servername,DNS:servername2.domain.tld`

The installer asks the two TLS questions at the first installation. It asks them again when you run `sudo dpkg-reconfigure xroad-registry-proxy`. The installation script stores the answers as the settings `xroad.configuration-proxy.tls.certificate-provisioning.common-name`, `xroad.configuration-proxy.tls.certificate-provisioning.alt-names` and `xroad.configuration-proxy.tls.certificate-provisioning.ip-subject-alt-names`. The OpenBao secret store issues the certificate of the administration REST API (TCP 4000) with these names. The same answers are also used for the self-signed certificate of the global configuration distribution.

The Registry Proxy issues the REST API certificate only when OpenBao has none. The installation script creates the self-signed certificate of the global configuration distribution only when one of its files `confproxy.crt`, `confproxy.key` or `confproxy.p12` is missing. New answers do not replace an existing certificate. To change the certificate of the global configuration distribution, see [2.8 Configuring TLS Certificates](#28-configuring-tls-certificates).

### 2.6 Post-Installation Checks

The installation is successful if the `xroad-signer` and `xroad-registry-proxy` services are started, the supporting services are running, and the Registry Proxy management utilities are available from the command line.

* Check from the command line that the X-Road, OpenBao, nginx and PostgreSQL services are in the expected state (example output follows). The services `xroad-base` and `xroad-secret-store-local` run once at the system start, therefore their state `exited` is normal. The line for `xroad-secret-store-remote.service` is expected, because the remote secret store is not installed.

  ```bash
  systemctl list-units 'xroad*' openbao.service nginx.service postgresql@*.service --all --no-pager

    UNIT                              LOAD      ACTIVE   SUB     DESCRIPTION
    nginx.service                     loaded    active   running A high performance web server and a reverse proxy server
    openbao.service                   loaded    active   running "OpenBao - A tool for managing secrets"
    postgresql@16-main.service        loaded    active   running PostgreSQL Cluster 16-main
    xroad-base.service                loaded    active   exited  X-Road initialization
    xroad-registry-proxy.service      loaded    active   running X-Road Registry Proxy
    xroad-secret-store-local.service  loaded    active   exited  X-Road OpenBao Auto Init Service
  ● xroad-secret-store-remote.service not-found inactive dead    xroad-secret-store-remote.service
    xroad-signer.service              loaded    active   running X-Road signer
  ```

* Make sure that the following commands are available from the command line (expected output follows):

  ```bash
  for c in signer-console confproxy-view-conf confproxy-create-instance confproxy-add-signing-key confproxy-del-signing-key confproxy-generate-anchor confproxy-activate-signing-key confproxy-download-conf confproxy-generate-api-key confproxy-list-api-keys confproxy-revoke-api-key; do command -v $c || echo "MISSING $c"; done

  /usr/bin/signer-console
  /usr/bin/confproxy-view-conf
  /usr/bin/confproxy-create-instance
  /usr/bin/confproxy-add-signing-key
  /usr/bin/confproxy-del-signing-key
  /usr/bin/confproxy-generate-anchor
  /usr/bin/confproxy-activate-signing-key
  /usr/bin/confproxy-download-conf
  /usr/bin/confproxy-generate-api-key
  /usr/bin/confproxy-list-api-keys
  /usr/bin/confproxy-revoke-api-key
  ```

### 2.7 Hardware Tokens

To configure support for hardware security tokens (smartcard, USB token, Hardware Security Module), act as follows.

1.  Install and configure a PKCS\#11 driver for the hardware token according to the manufacturer's instructions.

2.  Configure the module by adding an entry for it to the `xroad.signer.modules` configuration property, as described below.

3.  After installing and configuring the driver, the `xroad-signer` service must be restarted:

    ```bash
    sudo systemctl restart xroad-signer
    ```

Hardware token (HSM) modules are configured as a single JSON document stored in the `xroad.signer.modules` configuration property, not as a file on disk. The document is a JSON object that maps a module type of your own choosing to that module's settings. The module type is not the token ID: it becomes part of the token ID only through the `{moduleType}` placeholder of `token-id-format`. The signer encodes the formatted ID in hexadecimal, and `signer-console list-tokens` prints that ID as `<TOKEN_ID>`. For example:

```json
{
  "softhsm2": {
    "library": "/usr/lib/softhsm/libsofthsm2.so",
    "os-locking-ok": true,
    "library-cant-create-os-threads": true,
    "slot-ids": [0],
    "token-id-format": "1"
  }
}
```

All possible properties of a module entry are described in the next table.

| Property | Type | Default Value | Explanation |
|----------|------|---------------|-------------|
| `enabled` | BOOLEAN | `true` | Indicates whether this module is enabled. Setting `enabled: false` for the reserved module id `softToken` disables the built-in software token instead of a hardware module. |
| `library` | STRING | | The path to the PKCS#11 library of the device driver, as seen by the signer process. |
| `library-cant-create-os-threads` | BOOLEAN | | Indicates whether application threads, which are executing calls to the PKCS#11 library, may not use native operating system calls to spawn new threads (in other words, the library's code may not create its own threads). |
| `os-locking-ok` | BOOLEAN | | Indicates whether the PKCS#11 library may use the native operating system threading model for locking. |
| `sign-verify-pin` | BOOLEAN | `false` | Indicates whether the PIN should be entered per signing operation. |
| `token-id-format` | STRING | `{moduleType}{slotIndex}{serialNumber}{label}` | Specifies the identifier format used to uniquely identify a token. In certain high availability setups may need to be constrained to support replicated tokens (e.g. by removing the slot index part which may be different for the token replicas). |
| `sign-mechanism` | STRING | `CKM_RSA_PKCS` | Specifies the signing mechanism. Supported values: `CKM_RSA_PKCS`, `CKM_RSA_PKCS_PSS`. |
| `rsa-sign-mechanism` | STRING | value of `sign-mechanism` | Specifies the signing mechanism for RSA keys, overriding `sign-mechanism`. Supported values: `CKM_RSA_PKCS`, `CKM_RSA_PKCS_PSS`. |
| `ec-sign-mechanism` | STRING | `CKM_ECDSA` | Specifies the signing mechanism for EC keys. Supported values: `CKM_ECDSA`. |
| `pub-key-attribute-encrypt` | BOOLEAN | `true` | Indicates whether the public key can be used for encryption. |
| `pub-key-attribute-verify` | BOOLEAN | `true` | Indicates whether the public key can be used for verification. |
| `pub-key-attribute-wrap` | BOOLEAN | | Indicates whether the public key can be used for wrapping other keys. |
| `pub-key-attribute-verify-recover` | BOOLEAN | | Indicates whether the public key has the verify-recover attribute. |
| `pub-key-attribute-trusted` | BOOLEAN | | Indicates whether the public key has the trusted attribute. |
| `pub-key-attribute-allowed-mechanisms` | STRING LIST | | Specifies public key allowed mechanisms. Supported values: `CKM_RSA_PKCS`, `CKM_SHA256_RSA_PKCS`, `CKM_SHA384_RSA_PKCS`, `CKM_SHA512_RSA_PKCS`, `CKM_RSA_PKCS_PSS`, `CKM_SHA256_RSA_PKCS_PSS`, `CKM_SHA384_RSA_PKCS_PSS`, `CKM_SHA512_RSA_PKCS_PSS`, `CKM_ECDSA`, `CKM_ECDSA_SHA256`, `CKM_ECDSA_SHA384`, `CKM_ECDSA_SHA512`. |
| `priv-key-attribute-sensitive` | BOOLEAN | `true` | Indicates whether the private key is sensitive. |
| `priv-key-attribute-decrypt` | BOOLEAN | `true` | Indicates whether the private key can be used for decryption. |
| `priv-key-attribute-sign` | BOOLEAN | `true` | Indicates whether the private key can be used for signing. |
| `priv-key-attribute-unwrap` | BOOLEAN | | Indicates whether the private key can be used for unwrapping wrapped keys. |
| `priv-key-attribute-sign-recover` | BOOLEAN | | Indicates whether the private key has the sign-recover attribute. |
| `priv-key-attribute-extractable` | BOOLEAN | | Indicates whether the private key has the extractable attribute. |
| `priv-key-attribute-always-sensitive` | BOOLEAN | | Indicates whether the private key has the always-sensitive attribute. |
| `priv-key-attribute-never-extractable` | BOOLEAN | | Indicates whether the private key has the never-extractable attribute. |
| `priv-key-attribute-wrap-with-trusted` | BOOLEAN | | Indicates whether the private key has the wrap-with-trusted attribute. |
| `priv-key-attribute-allowed-mechanisms` | STRING LIST | | Specifies private key allowed mechanisms. Supported values: same as `pub-key-attribute-allowed-mechanisms`. |
| `slot-ids` | INTEGER LIST | | Restricts the module to the given PKCS#11 slot IDs. Useful when a driver reports more slots than there are physical tokens. |
| `batch-signing-enabled` | BOOLEAN | `true` | Indicates whether batch signing is enabled for this module. |
| `read-only` | BOOLEAN | `false` | Indicates whether the module is opened read-only. |

**Note 1:** Only property `library` is mandatory, all the others are optional.

**Note 2:** Properties of the type STRING LIST are JSON arrays of strings, e.g. `["CKM_RSA_PKCS", "CKM_ECDSA"]`.

Set the property with `db_property.sh`, installed at `/usr/share/xroad/scripts/db_property.sh`. The command takes the JSON document as one argument. For a long document, write it to a file first and give the content of the file to the command:

1.  Write the JSON document to a file, for example `/etc/xroad/signer-modules.json`. The document can have line breaks and indentation:

    ```bash
    sudo nano /etc/xroad/signer-modules.json
    ```

2.  Store the content of the file in the `xroad.signer.modules` property:

    ```bash
    sudo /usr/share/xroad/scripts/db_property.sh set xroad.signer.modules "$(sudo cat /etc/xroad/signer-modules.json)" --yes
    ```

3.  Check the stored value:

    ```bash
    sudo /usr/share/xroad/scripts/db_property.sh get xroad.signer.modules
    ```

The signer reads only the property. The file is an input for the command; after a change to the file, run the `set` command again.

The Registry Proxy has no admin UI; `db_property.sh` is the supported way to read and write `xroad.signer.modules`. To read or remove the property, use the `get` and `remove` commands. [3.2 General Configuration](#32-general-configuration) shows both commands. The signer reads the module configuration once at startup.

### 2.8 Configuring TLS Certificates

The installation process creates a self-signed TLS certificate for serving configurations over HTTPS. However, self-signed certificates are not recommended for production use, and should be substituted with a certificate issued by a trusted Certification Authority (CA).

To configure the Registry Proxy to use a certificate issued by a trusted CA, replace the existing certificate file (`confproxy.crt`) and its associated private key (`confproxy.key`), located in the `/etc/xroad/ssl/` directory. This replaces only the certificate that nginx serves on port 443. The certificate of the administration REST API (TCP 4000) does not change.

The certificate file must hold the full certificate chain. The private key must not be encrypted. Do not delete the file `confproxy.p12` in the same directory. If one of the files `confproxy.crt`, `confproxy.key` and `confproxy.p12` is missing, the package scripts create all three again.

Only the `xroad` user and group can read the directory, therefore use `sudo` to copy the files:

```bash
sudo cp <certificate file> /etc/xroad/ssl/confproxy.crt
sudo cp <private key file> /etc/xroad/ssl/confproxy.key
```

Reload the nginx service for the certificate change to take effect.

```bash
sudo systemctl reload nginx
```

The reload is asynchronous. Wait a few seconds, then check that nginx serves the new certificate by printing its subject:

```bash
echo | openssl s_client -connect localhost:443 2>/dev/null | openssl x509 -noout -subject

subject=CN = cp.example.org
```

## 3 Configuration

To start using the Registry Proxy, a proxy instance needs to be created. Several proxy instances can be configured to mediate multiple global configurations.

**Note:** The sample outputs in this chapter omit the version banner, the `LogManager error ... audit-log-filter` line and the Java `WARNING` lines that the command line tools print before their own output.

### 3.1 Prerequisites

#### 3.1.1 Security Token Activation

The Registry Proxy uses a security token for storing the key that is used for signing the distributed configuration. The token can be a software token or a hardware token. The signer keeps the keys of the software token as PKCS#12 key stores in the database of the Registry Proxy. Before the Registry Proxy can be used, the security token must be initialized and activated.

Check the state of the tokens:

```bash
sudo -u xroad signer-console list-tokens

Token: 0 (NOT_INITIALIZED, writable, unavailable, inactive)
```

The identifier of a software token is always `0`. Initialization of hardware tokens is vendor-specific and is not in scope of this documentation. For the configuration of a hardware token module, see [2.7 Hardware Tokens](#27-hardware-tokens).

Initialize the software token. Run the command in an interactive terminal. The command asks for a PIN, which is used to log in to the software token afterwards, and asks for it again to confirm:

```bash
sudo -u xroad signer-console init-software-token

PIN:
retype PIN:
```

The token is now initialized, but it is not active:

```bash
sudo -u xroad signer-console list-tokens

Token: 0 (OK, writable, available, inactive)
```

Activate the token by logging in to it. Run the command in an interactive terminal. The command asks for the PIN of the token:

```bash
sudo -u xroad signer-console login-token <TOKEN_ID>

PIN:
```

where `<TOKEN_ID>` is the identifier of the security token, as printed by `list-tokens`. For the software token, use `0`. After the login, the token is active:

```bash
sudo -u xroad signer-console list-tokens

Token: 0 (OK, writable, available, active)
```

The signer service stores the PIN of the token in the OpenBao secret store, therefore the token becomes active again after the signer service is restarted.

The `xroad-registry-proxy` service can also initialize and activate the software token at its start, so that the setup can be scripted. Set the PIN in the setting `xroad.configuration-proxy.auto-init-soft-token` (see [3.2 General Configuration](#32-general-configuration) for `db_property.sh`) and restart the service. The PIN on the command line is visible in the shell history and in the process list. Clear the shell history entry after the command, or read the PIN from a file that only you can read, for example `"$(cat <PIN_FILE>)"`.

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.configuration-proxy.auto-init-soft-token '<PIN>' --yes
sudo systemctl restart xroad-registry-proxy
```

At the start, the service checks the software token. If the token is not initialized, the service initializes it with the PIN and logs in to it. The signer stores the PIN in the OpenBao secret store. After the start, the token is active:

```bash
sudo -u xroad signer-console list-tokens

Token: 0 (OK, writable, available, active)
```

The value of the setting is an initial value. The service reads it only while the software token is not initialized. If the token is already initialized, the service ignores the value, also when it is not the PIN of the token. The database keeps the value as plain text in the table `configuration_properties` until you remove it. After the first start, remove the row. The token stays active, because the signer keeps the PIN in OpenBao:

```bash
sudo /usr/share/xroad/scripts/db_property.sh remove xroad.configuration-proxy.auto-init-soft-token --yes
```

The setting does not initialize hardware tokens. A failure of the initialization is logged as an error with the text `Failed to initialize soft token`.

#### 3.1.2 User Access Privileges

The administrator must run the Registry Proxy command line tools (`confproxy-*`, `signer-console`) as the `xroad` user, for example `sudo -u xroad confproxy-view-conf -p PROXY`. The configuration files of the proxy instances are owned by the `xroad` user.

The settings of the Registry Proxy are changed with `db_property.sh`, and the service is restarted with `systemctl`. Both need `sudo`.

### 3.2 General Configuration

The Registry Proxy keeps its settings in the database, as rows with the key prefix `xroad.configuration-proxy.`. Set a value as root with `db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.configuration-proxy.address cp.example.org --yes
```

Print a value with the `get` command. To return to the default value, delete the row with the `remove` command. The `list` command prints all rows.

```bash
sudo /usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address

cp.example.org
```

The `remove` command asks for confirmation. Without the option `--yes` it fails when the shell has no terminal. The following example removes the row of the setting `update-interval`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh remove xroad.configuration-proxy.update-interval --yes
```

The command line tools, such as `confproxy-view-conf`, read the value when they are started. The `xroad-registry-proxy` service reads the values when it is started, so restart the service after changing a setting:

```bash
sudo systemctl restart xroad-registry-proxy
```

The value of `address` is necessary for generating the configuration anchor file. The clients that download the configuration mediated by this proxy need this anchor. This process is described in detail in [3.4](#34-proxy-instance-configuration).

Several more settings can be configured. The most commonly used are described in the following table. The full list is in chapter 5 of the System Parameters User Guide \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\].

| Setting (prefix `xroad.configuration-proxy.`) | Default value | Explanation |
|-----------------------------------------------|---------------|-------------|
| `address` | `0.0.0.0` | The public IP address, NAT address or DNS name (reference data: 1.6) which can be accessed for downloading the distributed global configurations. The address is used in the configuration URLs of the proxy instances and in the generated anchors. With the default value `0.0.0.0`, the setting is not set: the proxy instances have no configuration URLs, and the generation of the anchor fails. |
| `update-interval` | `60s` | Time between two runs of the job that downloads the global configurations and generates the distributed directories, for example `60s`. |
| `signature-digest-algorithm-id` | `SHA-512` | Identifier of the digest algorithm used when computing global configuration signatures. The possible values are:<br>`SHA-256`,<br>`SHA-384`,<br>`SHA-512`. A value that is not the identifier of a known algorithm makes the generation of the global configuration fail. |
| `hash-algorithm-uri` | `http://www.w3.org/2001/04/xmlenc#sha512` (SHA-512) | URI identifying the algorithm used to calculate hash values for the global configuration files. The possible values are:<br>`http://www.w3.org/2001/04/xmlenc#sha256`,<br>`http://www.w3.org/2001/04/xmldsig-more#sha384`,<br>`http://www.w3.org/2001/04/xmlenc#sha512`. A value that is not a URI of a known algorithm, for example `SHA-256`, makes the generation of the global configuration fail. |
| `minimum-global-configuration-version` | `2` | The lowest global configuration version that the Registry Proxy generates for its clients. The Registry Proxy generates the versions from the newest one down to this one. The possible values are 1 to 7. A value below 2 works as 2. |
| `auto-init-soft-token` | not set | The initial PIN of the software token. The service initializes and activates the token with it at its start, if the token is not initialized (see [3.1.1](#311-security-token-activation)). |
| `instances` | `{}` | A JSON object of the proxy instances that the service creates at its start (see [3.4](#34-proxy-instance-configuration)). |

#### 3.2.1 Configuration Structure of the Instances

Each global configuration that is to be mediated by the Registry Proxy requires a proxy instance to be configured. The configuration of a proxy instance is stored in the directory `/etc/xroad/confproxy/<PROXY_NAME>` and consists of a set of configuration files, including

* the configuration anchor .xml of the source of the configuration being mediated;
* a configuration .ini file;
* verification certificates for the configured signing keys.

The following example file tree shows configured proxy instances named PROXY1 and PROXY2:

```bash
/etc/xroad/confproxy/
|-PROXY1/
| |-cert_<KEY_ID_1>.pem
| |-cert_<KEY_ID_2>.pem
| |-conf.ini
| \-anchor.xml
|-PROXY2/
| |-cert_<KEY_ID_3>.pem
| |-conf.ini
| \-anchor.xml
\-...
```

The file `anchor.xml` is the configuration anchor of the source of the mediated configuration. Each file `cert_<KEY_ID>.pem` is the self-signed verification certificate of the signing key `<KEY_ID>`. The file `conf.ini` holds the validity interval and the identifiers of the signing keys. For example, the file `conf.ini` of PROXY1, with two signing keys of which the first one is active:

```ini
validity-interval-seconds = 600
active-signing-key-id = <KEY_ID_1>
signing-key-id-1 = <KEY_ID_1>
signing-key-id-2 = <KEY_ID_2>
```

The configuration of proxy instances is described in [3.4](#34-proxy-instance-configuration).

### 3.3 Proxy Instance Reference Data

**ATTENTION:** The names in the angle brackets &lt;&gt; are placeholders. Replace them with the values of your Registry Proxy.

| Ref | | Explanation |
|-----|---|-------------|
| 2.1 | &lt;PROXY_NAME&gt; | Name of the proxy instance being configured. |
| 2.2 | &lt;TOKEN_ID&gt; | ID of a security token (as defined by prerequisites [3.1](#31-prerequisites)). |
| 2.3 | &lt;KEY_ID&gt; | ID of a signing key, as printed by `confproxy-add-signing-key` and `confproxy-view-conf`. |
| 2.4 | &lt;SOURCE_ANCHOR_FILENAME&gt; | Filename of the configuration anchor .xml file of the source of the global configuration that the proxy instance mediates. The anchor is downloaded from the source Registry. |
| 2.5 | &lt;ANCHOR_FILENAME&gt; | Filename of the generated anchor .xml file that the Registry Proxy clients will need to use for downloading the global configuration. |

### 3.4 Proxy Instance Configuration

1. Set the `address` setting as described in [3.2 General Configuration](#32-general-configuration), if it is not set yet.

2. Create the configuration files for the new proxy instance with the `confproxy-create-instance -p <PROXY_NAME>` command. Afterwards, use the `confproxy-view-conf -p <PROXY_NAME>` command to verify that the operation has been successfully completed (example output follows):

   ```bash
   sudo -u xroad confproxy-create-instance -p PROXY

   Generating configuration directory for instance 'PROXY' ...
   Populating 'conf.ini' with default values ...
   Done.

   sudo -u xroad confproxy-view-conf -p PROXY

   Configuration for proxy 'PROXY'
   Validity interval: 600 s.

   anchor.xml
   ==================================================
   'anchor.xml' could not be loaded: [<ERROR_ID>] anchor_load_error: 'anchor.xml' don't exist

   Configuration URLs
   ==================================================
   http://cp.example.org/PROXY/conf
   https://cp.example.org/PROXY/conf

   Signing keys and certificates
   ==================================================
   active-signing-key-id:
   	NOT CONFIGURED (add 'active-signing-key-id' to 'conf.ini')
   ```

3. Generate a signing key and a self-signed certificate for the newly created proxy instance using the following command:

   ```bash
   sudo -u xroad confproxy-add-signing-key -p <PROXY_NAME> -t <TOKEN_ID> [-a <RSA|EC>] [-ak]
   ```

   The `-a` option is optional and specifies the key algorithm. If it is not provided, the default value is RSA. If the keys use the EC algorithm and consumers of the Registry Proxy use older X-Road versions, the consumers fail to verify the global configuration signatures. The `-ak` option marks the new key as the active key. The first key of a proxy instance is always marked as active. On a proxy instance that already has an active key, the option activates the new key before the clients can have an anchor that lists it. Clients with the old anchor then reject the configuration. Add such a key without `-ak` and activate it as described in [3.5.3](#353-changing-the-active-signing-key).

   To add a key that already exists in the signer, give its ID with the `-k` (`--key-id`) option instead of the `-t` option. The command creates a self-signed certificate for the key.

   If no active signing key is configured for the proxy instance, the new key is set as the currently active key (example output follows):

   ```bash
   sudo -u xroad confproxy-add-signing-key -p PROXY -t 0

   Generated key with ID <KEY_ID>
   Saved self-signed certificate to cert_<KEY_ID>.pem
   No active key configured, setting new key as active in conf.ini
   Added key to conf.ini
   ```

4. To define which global configuration this proxy instance should distribute, download the source anchor from a Registry and save it as `/etc/xroad/confproxy/<PROXY_NAME>/anchor.xml`. The anchor of the internal configuration source can be downloaded from the Registry user interface, or with the `GET /api/v1/configuration-sources/INTERNAL/anchor/download` request of the Registry REST API. The anchor file must be readable by the `xroad` user:

   ```bash
   sudo cp <SOURCE_ANCHOR_FILENAME> /etc/xroad/confproxy/<PROXY_NAME>/anchor.xml
   sudo chown xroad:xroad /etc/xroad/confproxy/<PROXY_NAME>/anchor.xml
   sudo chmod 640 /etc/xroad/confproxy/<PROXY_NAME>/anchor.xml
   ```

5. The Registry Proxy should be operational at this point. To start the first download of the global configuration without waiting for the next update, restart the service. Then look for the lines `Successfully distributed global configuration version <N>` in the log file `/var/log/xroad/registry-proxy.log`:

   ```bash
   sudo systemctl restart xroad-registry-proxy
   sudo grep 'Successfully distributed' /var/log/xroad/registry-proxy.log | tail -n 10
   ```

   The service logs one line for each global configuration version it distributes, from the newest version down to the value of `minimum-global-configuration-version`.

   From now on, the service downloads the global configuration defined in `/etc/xroad/confproxy/<PROXY_NAME>/anchor.xml` and generates a directory for distribution at every update interval. The output of `confproxy-view-conf -p <PROXY_NAME>` should be similar to the following:

   ```bash
   sudo -u xroad confproxy-view-conf -p PROXY

   Configuration for proxy 'PROXY'
   Validity interval: 600 s.

   anchor.xml
   ==================================================
   Instance identifier: DEV
   Generated at:        2026-12-10T14:19:23.542Z
   Hash:                <ANCHOR_HASH>

   Configuration URLs
   ==================================================
   http://cp.example.org/PROXY/conf
   https://cp.example.org/PROXY/conf

   Signing keys and certificates
   ==================================================
   active-signing-key-id:
   	<KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<KEY_ID>.pem)
   signing-key-id-*:
   	<KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<KEY_ID>.pem)
   ```

6. To let clients download the generated global configuration, an anchor file needs to be generated using the following command:

   ```bash
   sudo -u xroad confproxy-generate-anchor -p <PROXY_NAME> -f <ANCHOR_FILENAME>
   ```

   The `xroad` user must be able to write the file, for example to its home directory `/var/lib/xroad`. If the generation was successful, the output is (example output follows):

   ```bash
   sudo -u xroad confproxy-generate-anchor -p PROXY -f /var/lib/xroad/PROXY-anchor.xml

   Generated anchor xml to '/var/lib/xroad/PROXY-anchor.xml'
   ```

7. To make sure that the global configuration is being distributed correctly, use the `confproxy-download-conf` command, giving it the &lt;ANCHOR_FILENAME&gt; and the path of an existing directory, which should hold the downloaded files, as arguments (example output follows). The command prints the anchor file under the label "Destination directory". This is the anchor path that was given with `-a`; the downloaded files are written to the directory given with `-d`.

   ```bash
   sudo -u xroad mkdir /var/lib/xroad/test_download
   sudo -u xroad confproxy-download-conf -a /var/lib/xroad/PROXY-anchor.xml -d /var/lib/xroad/test_download

   Downloading configuration using anchor from: /var/lib/xroad/PROXY-anchor.xml
   Destination directory: /var/lib/xroad/PROXY-anchor.xml
   Successfully downloaded configuration to: /var/lib/xroad/test_download
   ```

   If the proxy instance has been configured correctly, the `test_download` directory contains the downloaded global configuration files:

   ```bash
   sudo find /var/lib/xroad/test_download -type f
   ```

**Creating the proxy instances at startup**

Instead of steps 2 to 4, the `xroad-registry-proxy` service can create the proxy instances at its start, so that the setup can be scripted. The setting `xroad.configuration-proxy.instances` holds a JSON object. Each name in the object is the name of a proxy instance, and its value is the configuration of the instance:

| Property | Description |
|----------|-------------|
| `tokenId` | ID of the security token that holds the new signing key. The service generates the key and a self-signed certificate on this token. |
| `signingKeyId` | ID of an existing key of the signer. Use it instead of `tokenId`. The service creates a self-signed certificate for the key. |
| `sourceAnchorFileUri` | The location of the configuration anchor .xml file of the source of the global configuration (reference data: 2.4). The value is an `http` or `https` URL, a `file` URI or a file path. |
| `keyAlgorithm` | `RSA` or `EC`. The default is `RSA`. Used with `tokenId`. |
| `validityInterval` | The validity interval of the proxy instance in seconds. The default is `600`. |

Give either `tokenId` or `signingKeyId`; `sourceAnchorFileUri` is necessary. The token must be active when the service creates the instance. The service initializes the token with the setting `auto-init-soft-token` (see [3.1.1](#311-security-token-activation)) before it creates the instances, so both settings can be set before one restart. The anchor file of the following example is readable by the `xroad` user:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.configuration-proxy.instances '{"PROXY":{"tokenId":"0","sourceAnchorFileUri":"file:///var/lib/xroad/source-anchor.xml"}}' --yes
sudo systemctl restart xroad-registry-proxy
```

The log file `/var/log/xroad/registry-proxy.log` shows the creation of the instance (timestamps omitted):

```bash
sudo grep AutoInstanceCreator /var/log/xroad/registry-proxy.log | tail -n 3

INFO  [main] [,] o.n.x.c.c.j.AutoInstanceCreator - [PROXY] Creating instance...
INFO  [main] [,] o.n.x.c.c.j.AutoInstanceCreator - [PROXY] Instance created.
INFO  [main] [,] o.n.x.c.c.j.AutoInstanceCreator - [PROXY] Proxy anchor generated at: /etc/xroad/confproxy/PROXY/proxy_anchor.xml
```

The log can also have `WARN` lines of `ConfigurationDownloader` about a connection failure. They also appear while the service distributes the global configuration successfully.

The service creates the instance directory with the source anchor as `anchor.xml`, one signing key that is the active key, its certificate and `conf.ini`. It also generates the anchor for the clients of the Registry Proxy as `proxy_anchor.xml` in the instance directory:

```bash
sudo ls -l /etc/xroad/confproxy/PROXY

total 16
-rw-r----- 1 xroad xroad 2534 Dec 11 12:24 anchor.xml
-rw-r----- 1 xroad xroad 1005 Dec 11 12:24 cert_<KEY_ID>.pem
-rw-r----- 1 xroad xroad  158 Dec 11 12:24 conf.ini
-rw-r----- 1 xroad xroad 2453 Dec 11 12:24 proxy_anchor.xml

sudo cat /etc/xroad/confproxy/PROXY/conf.ini

validity-interval-seconds = 600
signing-key-id-1 = <KEY_ID>
active-signing-key-id = <KEY_ID>
```

The output of `confproxy-view-conf` shows the configured instance:

```bash
sudo -u xroad confproxy-view-conf -p PROXY

Configuration for proxy 'PROXY'
Validity interval: 600 s.

anchor.xml
==================================================
Instance identifier: DEV
Generated at:        2026-12-10T14:19:23.542Z
Hash:                <ANCHOR_HASH>

Configuration URLs
==================================================
http://cp.example.org/PROXY/conf
https://cp.example.org/PROXY/conf

Signing keys and certificates
==================================================
active-signing-key-id:
	<KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<KEY_ID>.pem)
signing-key-id-*:
	<KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<KEY_ID>.pem)
```

At the next start, the service does not create the instance again. It logs a `WARN` line. The files of the instance and the signing key do not change, and the log has no `ERROR` line:

```bash
sudo grep AutoInstanceCreator /var/log/xroad/registry-proxy.log | tail -n 1

WARN  [main] [,] o.n.x.c.c.j.AutoInstanceCreator - [PROXY] Instance already exists. Skipping
```

The setting can stay in the database. If the setting is removed, the service creates nothing and logs `No instances configured for auto instance creation`. The service also skips an instance and logs a `WARN` line when neither `tokenId` nor `signingKeyId` is given, or when the token is not active. In that case, fix the setting or activate the token and restart the service. If the creation fails, the service logs `Instance creation failed` as an `ERROR`. The service creates the file `conf.ini` of the instance first. If the creation fails after that step, the next start logs `Instance already exists` and skips the instance. To create the instance again, remove the directory `/etc/xroad/confproxy/<PROXY_NAME>` and restart the service.

### 3.5 Additional Configuration

#### 3.5.1 Changing the Validity Interval

There is an additional property in the configuration file of the proxy instance (`/etc/xroad/confproxy/<PROXY_NAME>/conf.ini`) that determines the validity interval of the generated global configuration for a given instance.

The default value is 10 minutes (600 seconds). The property is set by modifying the following field in the configuration file, as the `xroad` user:

```ini
validity-interval-seconds = 600
```

For example, edit the file with `sudo -u xroad nano /etc/xroad/confproxy/<PROXY_NAME>/conf.ini`. The new value is used at the next update of the proxy instance, the service does not need a restart. The `confproxy-view-conf` command shows the configured value:

```bash
sudo -u xroad confproxy-view-conf -p PROXY | grep 'Validity interval'

Validity interval: 300 s.
```

The `expire-date` header of the generated global configuration is the generation time plus the validity interval. In the following example, the validity interval was changed from 600 to 300 seconds. The first value was generated at 10:44:43 UTC, before the change. The second value was generated at 10:45:43 UTC, after the change:

```bash
curl -s 'http://cp.example.org/PROXY/conf?version=2' | grep -a -m1 '^expire-date'

expire-date: 2026-12-11T10:54:43.188Z

curl -s 'http://cp.example.org/PROXY/conf?version=2' | grep -a -m1 '^expire-date'

expire-date: 2026-12-11T10:50:43.185Z
```

#### 3.5.2 Deleting the Signing Keys

Should a signing key need to be deleted, the following command can be used:

```bash
sudo -u xroad confproxy-del-signing-key -p <PROXY_NAME> -k <KEY_ID>
```

where &lt;KEY_ID&gt; can be found in the output of `confproxy-view-conf` (example output follows):

```bash
sudo -u xroad confproxy-del-signing-key -p PROXY -k <KEY_ID>

Deleted key from 'conf.ini'.
Deleted self-signed certificate 'cert_<KEY_ID>.pem'

Deleted key from signer
```

The command does not refuse to delete the active signing key. Before deleting a key, make sure that it is not the active key, as described in [3.5.3](#353-changing-the-active-signing-key).

The command also deletes the key from the signer, not only from the proxy instance. A key added to more than one proxy instance (with the `-k` option or the `signingKeyId` setting) is then lost for all of them, and they can no longer sign. Before deleting a key, run `confproxy-view-conf -p <PROXY_NAME>` for each of the other proxy instances and make sure that none of them uses the key. The REST API delete request in [3.6.3](#363-endpoints) works the same way.

#### 3.5.3 Changing the Active Signing Key

Additional signing keys can be added with the following command:

```bash
sudo -u xroad confproxy-add-signing-key -p <PROXY_NAME> -t <TOKEN_ID>
```

Keys added without the `-ak` option are inactive. They are listed in the proxy instance configuration file as `signing-key-id-*` (example output follows):

```bash
sudo -u xroad confproxy-add-signing-key -p PROXY -t 0

Generated key with ID <NEW_KEY_ID>
Saved self-signed certificate to cert_<NEW_KEY_ID>.pem
Added key to conf.ini
```

Before the new key becomes the active key, the clients must get a new anchor. The anchor lists the verification certificates of all keys of the proxy instance, active and inactive. The clients accept only the certificates that are listed in their anchor. A client with the old anchor rejects the configuration that is signed with the new key.

1. Generate the new anchor with the command in step 6 of [3.4 Proxy Instance Configuration](#34-proxy-instance-configuration).
2. Give the new anchor to the parties that download the configuration from this Registry Proxy.
3. Make the new key the active key, as described below.

To replace the active signing key with one of the additional keys, use the following command:

```bash
sudo -u xroad confproxy-activate-signing-key -p <PROXY_NAME> -k <KEY_ID>
```

Example output, followed by the view of the configuration, which shows the new active key:

```bash
sudo -u xroad confproxy-activate-signing-key -p PROXY -k <NEW_KEY_ID>

Key with ID '<NEW_KEY_ID>' marked as active signing key

sudo -u xroad confproxy-view-conf -p PROXY

...
Signing keys and certificates
==================================================
active-signing-key-id:
	<NEW_KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<NEW_KEY_ID>.pem)
signing-key-id-*:
	<OLD_KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<OLD_KEY_ID>.pem)
	<NEW_KEY_ID> (Certificate: /etc/xroad/confproxy/PROXY/cert_<NEW_KEY_ID>.pem)
```

The command updates the `active-signing-key-id` line of `/etc/xroad/confproxy/<PROXY_NAME>/conf.ini`. Do not edit the line by hand. The generated global configuration is signed with the new active key at the next update. The `verification-certificate-hash` header of the generated global configuration is the base64 encoded hash of the DER encoded verification certificate of the signing key. The hash uses the algorithm named in `hash-algorithm-id` of the header (SHA-512 by default). After the next update, the header is equal to the hash of the certificate `cert_<NEW_KEY_ID>.pem`. The following example uses SHA-512:

```bash
sudo openssl x509 -in /etc/xroad/confproxy/PROXY/cert_<NEW_KEY_ID>.pem -outform DER | openssl dgst -sha512 -binary | base64 -w0

<CERTIFICATE_HASH>

curl -s 'http://cp.example.org/PROXY/conf?version=2' | grep -a verification-certificate-hash

verification-certificate-hash: <CERTIFICATE_HASH>; hash-algorithm-id=http://www.w3.org/2001/04/xmlenc#sha512
```

After the switch, the key `<OLD_KEY_ID>` may be deleted if necessary, as described in [3.5.2](#352-deleting-the-signing-keys).

### 3.6 Administration REST API

The Registry Proxy has an administration REST API for managing the signing keys of the proxy instances and for downloading their anchors. The API serves HTTPS only, on TCP port 4000, under the base path `/api` (reference data: 1.7). Every request needs an API key. Network access to the port must be limited to the internal network.

The API cannot create a proxy instance. Create instances with `confproxy-create-instance`, as described in [3.4 Proxy Instance Configuration](#34-proxy-instance-configuration).

#### 3.6.1 Managing API Keys

Run the API key commands as the `xroad` user.

The only role that can be given to an API key is `SYSTEM_ADMINISTRATOR`, and it gives access to all endpoints. Create an API key with the `confproxy-generate-api-key` command. The command prints the key once. The Registry Proxy stores only a hash of the key, so the key cannot be shown again. Store it in a safe place.

```bash
sudo -u xroad confproxy-generate-api-key -r SYSTEM_ADMINISTRATOR

New API key was created.
API key: <API_KEY>
    ID: 1
    Roles: XROAD_SYSTEM_ADMINISTRATOR
```

List the API keys with the `confproxy-list-api-keys` command. The list shows the key IDs and roles, not the key values. When there are no keys, the command prints `No API keys found`.

```bash
sudo -u xroad confproxy-list-api-keys

Found 2 API keys:
API key ID: 1
    Roles: XROAD_SYSTEM_ADMINISTRATOR

API key ID: 2
    Roles: XROAD_SYSTEM_ADMINISTRATOR
```

Revoke an API key with the `confproxy-revoke-api-key` command and the key ID. A revoked key is rejected at once, with no restart.

```bash
sudo -u xroad confproxy-revoke-api-key -i 2

API key revoked.
```

If the ID does not exist, the command prints `API key with ID <ID> not found.`

The API key value is replaced with `<API_KEY>` in the output above.

#### 3.6.2 Sending Requests

Send the API key in the `Authorization` header:

```
Authorization: X-Road-ApiKey token=<API_KEY>
```

The OpenBao secret store of the server issues the TLS certificate of the API. The host names in the certificate come from the answers to the two TLS questions of the installation, see [2.5 Installation](#25-installation). The issuer is an internal Certification Authority that curl does not trust. Without an option, curl stops with `SSL certificate problem: self-signed certificate in certificate chain`.

Use `-k` to skip the verification of the certificate, as in the examples below. To verify the certificate, follow these rules:

* Use `--cacert` with the certificate of the internal Certification Authority.
* Use a host name from the certificate in the URL. A connection to `localhost` fails the verification, because the certificate does not contain that name.

The following example lists the proxy instances. The request and the response of the other endpoints are in JSON, with the exception of the anchor download. The names of the JSON properties use the snake case form.

```bash
curl -k -s -H "Authorization: X-Road-ApiKey token=<API_KEY>" https://cp.example.org:4000/api/v1/instances

{"available_instances":["PROXY"]}
```

If the API key is missing from the request, or is not valid, the API answers with the HTTP status 401 and a JSON body. The `message` property tells the reason. The `-i` option of curl shows the status and the headers:

```bash
curl -k -s -i https://cp.example.org:4000/api/v1/instances

HTTP/2 401
authorization: X-Road-ApiKey
content-length: 119
content-type: application/json

{"code":"authentication_failed","error":"Authentication failed","message":"Invalid X-Road-Apikey authorization header"}
```

A key that has been revoked, or that never existed, gets the same status. The `message` is `Unknown API key`.

#### 3.6.3 Endpoints

All paths are relative to `https://<host>:4000/api/v1/instances`. `<PROXY_NAME>` is the name of the proxy instance and `<KEY_ID>` is the ID of a signing key.

| Method | Path | Description |
|--------|------|-------------|
| GET | `/` | List the names of the proxy instances. |
| GET | `/<PROXY_NAME>` | Get the proxy instance: the name, the configuration path, the anchor information or the anchor error, the validity interval, the signing keys (each with an `active` flag) and the `configured` flag. |
| POST | `/<PROXY_NAME>/signing-key` | Add a signing key. The response is the proxy instance. |
| PATCH | `/<PROXY_NAME>/signing-key/<KEY_ID>/set-active` | Make the signing key the active key. The response is the proxy instance. |
| DELETE | `/<PROXY_NAME>/signing-key/<KEY_ID>` | Delete an inactive signing key. The response is the proxy instance. |
| GET | `/<PROXY_NAME>/anchor` | Download the generated anchor as an XML file. |

The request body of the add signing key endpoint is a JSON object with the properties below. Give exactly one of `token_id` and `key_id`.

| Property | Description |
|----------|-------------|
| `token_id` | ID of the security token to create the key on. The endpoint generates a new key and a self-signed certificate. |
| `key_id` | ID of an existing key of the signer. The endpoint creates a self-signed certificate for the key. |
| `key_algorithm` | `RSA` or `EC`. The default is `RSA`. Used with `token_id`. |
| `as_active` | `true` makes the new key the active key. The default is `false`. |

The following example adds a key to the token `0` and makes it the active key. The proxy instance already has an active key, so the new key is active before the clients can have an anchor that lists it. Clients with the old anchor then reject the configuration. To avoid this, omit `as_active` and activate the key as described in [3.5.3](#353-changing-the-active-signing-key). The response lists the signing keys of the proxy instance, with the new key marked active. The example shows placeholders for the key IDs and the anchor hash:

```bash
curl -k -s -X POST -H "Authorization: X-Road-ApiKey token=<API_KEY>" -H "Content-Type: application/json" -d '{"token_id":"0","key_algorithm":"RSA","as_active":true}' https://cp.example.org:4000/api/v1/instances/PROXY/signing-key

{"name":"PROXY","configuration_path":"/etc/xroad/confproxy/PROXY","anchor":{"instance_identifier":"DEV","generated_at":"2026-12-10T14:19:23.542Z","hash":"<ANCHOR_HASH>"},"anchor_error":null,"validity_interval":600,"signing_keys_and_certs":[{"active":false,"key":"<OLD_KEY_ID>","cert":"(Certificate: /etc/xroad/confproxy/PROXY/cert_<OLD_KEY_ID>.pem)"},{"active":true,"key":"<NEW_KEY_ID>","cert":"(Certificate: /etc/xroad/confproxy/PROXY/cert_<NEW_KEY_ID>.pem)"}],"configured":true}
```

As with the command line, the generated global configuration is signed with the new active key at the next update. Check the configuration with the procedure in [3.5.3](#353-changing-the-active-signing-key).

The anchor endpoint returns the XML file in the response body, and the file name in the `Content-Disposition` header. Save the body with the `-o` option of curl:

```bash
curl -k -s -o anchor.xml -H "Authorization: X-Road-ApiKey token=<API_KEY>" https://cp.example.org:4000/api/v1/instances/PROXY/anchor
```

Errors have the JSON body of the 401 example above, with the `code`, `error` and `message` properties, except the status 429. The list of the status codes is not complete. The main status codes are:

| Status | Cause |
|--------|-------|
| 400 | The add signing key request has none of `token_id` and `key_id`, or both. |
| 401 | The API key is missing or is not valid. |
| 404 | The proxy instance does not exist, or the key to delete does not exist. |
| 429 | The client IP address sent too many requests. The body is `{"status":429}`. |
| 500 | The key to activate does not exist or has no valid certificate, the signer fails, or the anchor cannot be generated. |

A REST request to delete the active key fails. Make another key active first.
