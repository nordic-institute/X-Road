# X-Road: Configuration Proxy Manual

Version: 2.19  
Doc. ID: UG-CP

## Version History

| Date       | Version | Description                                                                                                                                                                                   | Author               |
|------------|---------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------|
| 26.11.2014 | 1.0     | Initial version                                                                                                                                                                               |                      |
| 19.01.2015 | 1.1     | License information added                                                                                                                                                                     |                      |
| 07.05.2015 | 1.2     | Configuration properties table added                                                                                                                                                          |                      |
| 26.05.2015 | 1.3     | Token initialization description added                                                                                                                                                        |                      |
| 30.06.2015 | 1.4     | Minor corrections done                                                                                                                                                                        |                      |
| 09.07.2015 | 1.5     | Repository address updated                                                                                                                                                                    |                      |
| 20.09.2015 | 2.0     | Editorial changes made                                                                                                                                                                        |                      |
| 07.06.2017 | 2.1     | System parameter *signature-algorithm-id* replaced with *signature-digest-algorithm-id*                                                                                                       | Cybernetica AS       |
| 05.03.2018 | 2.2     | Added references, terms and abbreviations reference, document link                                                                                                                            | Tatu Repo            |
| 10.04.2018 | 2.3     | Updated chapter "[Installing the Support for Hardware Tokens](#27-installing-the-support-for-hardware-tokens)" with configurable parameters described in the configuration file 'devices.ini' | Cybernetica AS       |
| 14.10.2018 | 2.4     | Update package repository address                                                                                                                                                             | Petteri Kivimäki     |
| 15.11.2018 | 2.5     | Add Ubuntu 18.04 installation instructions                                                                                                                                                    | Jarkko Hyöty         |
| 11.09.2019 | 2.6     | Remove Ubuntu 14.04 support                                                                                                                                                                   | Jarkko Hyöty         |
| 24.06.2020 | 2.7     | Add repository sign key details in section [2.2 Reference data](#22-reference-data)                                                                                                           | Petteri Kivimäki     |
| 18.02.2021 | 2.8     | Add Ubuntu 20.04 in supported platforms                                                                                                                                                       | Petteri Kivimäki     |
| 01.07.2021 | 2.9     | Update 3rd party key server                                                                                                                                                                   | Petteri Kivimäki     |
| 26.09.2022 | 2.10    | Remove Ubuntu 18.04 support                                                                                                                                                                   | Andres Rosenthal     |
| 30.10.2023 | 2.11    | Configuring TLS Certificates                                                                                                                                                                  | Madis Loitmaa        |
| 25.04.2024 | 2.12    | Updated for Ubuntu 24.04                                                                                                                                                                      | Madis Loitmaa        |
| 21.10.2024 | 2.13    | Update for configurable parameters in the `/etc/xroad/devices.ini` after added support for ECDSA keys and addtinal arguments for `confproxy-add-signing-key` to enable EC key creation        | Ovidijus Narkevicius |
| 10.03.2025 | 2.14    | Remove Ubuntu 20.04 from supported platforms and other minor updates                                                                                                                          | Petteri Kivimäki     |
| 20.05.2025 | 2.15    | Minor updates                                                                                                                                                                                 | Eneli Reimets        |
| 30.06.2025 | 2.16    | Update the method of adding X-Road apt repository                                                                                                                                             | Mikk-Erik Bachmann   |
| 10.09.2026 | 2.17    | Document hardware token configuration via the `xroad.signer.modules` database property                                                                                                       | Ričardas Bučiūnas    |
| 07.12.2026 | 2.18    | Document TCP 4000 for the HTTPS-only administration REST API in section [2.2 Reference Data](#22-reference-data)                                                                             | Ričardas Bučiūnas    |
| 16.12.2026 | 2.19    | Install `xroad-registry-proxy` in section [2.5 Installation](#25-installation); check the service, not a cron job, and describe the scheduled update job in section [2.6 Post-Installation Checks](#26-post-installation-checks) | Ovidijus Narkevicius |

## Table of Contents

<!-- vim-markdown-toc GFM -->

- [X-Road: Configuration Proxy Manual](#x-road-configuration-proxy-manual)
  - [Version History](#version-history)
  - [Table of Contents](#table-of-contents)
  - [1 Introduction](#1-introduction)
    - [1.1 Target Audience](#11-target-audience)
    - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
    - [1.3 References](#13-references)
    - [1.4 X-Road Configuration Proxy](#14-x-road-configuration-proxy)
  - [2 Installation](#2-installation)
    - [2.1 Supported Platforms](#21-supported-platforms)
    - [2.2 Reference Data](#22-reference-data)
    - [2.3 Requirements for the Configuration Proxy](#23-requirements-for-the-configuration-proxy)
    - [2.4 Preparing OS](#24-preparing-os)
    - [2.5 Installation](#25-installation)
    - [2.6 Post-Installation Checks](#26-post-installation-checks)
    - [2.7 Installing the Support for Hardware Tokens](#27-installing-the-support-for-hardware-tokens)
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

<!-- vim-markdown-toc -->


## 1 Introduction

### 1.1 Target Audience

The intended audience of this Manual are X-Road system administrators responsible for installing and using the X-Road Configuration Proxy software.

The document is intended for readers with a moderate knowledge of Linux server management, computer networks, and the X-Road working principles.

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

### 1.4 X-Road Configuration Proxy

The Configuration Proxy acts as an intermediary between X-Road servers in the matters of global configuration exchange.

The goal of the Configuration Proxy is to download an X-Road global configuration from a provided configuration source and further distribute it in a secure way. Optionally, the downloaded global configuration may be modified to suit the requirements of the Configuration Proxy owner.

The Configuration Proxy can be configured to mediate several global configurations (from multiple configuration sources).


## 2 Installation

### 2.1 Supported Platforms

The Configuration Proxy runs on the Ubuntu Server 22.04 and 24.04 LTS operating system on a 64-bit platform. The Configuration Proxy's software is distributed as .deb packages through the official X-Road repository at [https://artifactory.niis.org/xroad-release-deb](https://artifactory.niis.org/xroad-release-deb).

The software can be installed both on physical and virtualized hardware (of the latter, Xen and Oracle VirtualBox have been tested).


### 2.2 Reference Data

**Note:** The information in empty cells has to be determined before the server’s installation, by the person performing the installation.

**Caution:** Data necessary for the functioning of the operating system is not included.

| Ref |                                                                       | Explanation                                                                                                                                                                                                                                                                                |
|-----|-----------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1.0 | Ubuntu 22.04 or 24.04 (x86-64), 64bit<br>2GB RAM, 3GB free disk space | Minimum requirements.                                                                                                                                                                                                                                                                      |
| 1.1 | https://artifactory.niis.org/xroad-release-deb                        | X-Road package repository.                                                                                                                                                                                                                                                                 |
| 1.2 | https://artifactory.niis.org/api/gpg/key/public                       | The repository key.<br /><br />Hash: `935CC5E7FA5397B171749F80D6E3973B`<br  />Fingerprint: `A01B FE41 B9D8 EAF4 872F  A3F1 FB0D 532C 10F6 EC5B`<br  />3rd party key server: [Ubuntu key server](https://keyserver.ubuntu.com/pks/lookup?search=0xfb0d532c10f6ec5b&fingerprint=on&op=index) |
| 1.3 | TCP 80, 443                                                           | Global configuration distribution.<br>Ports for inbound connections (from the external network to the Configuration Proxy).                                                                                                                                                                |
| 1.4 | TCP 80, 443                                                           | Global configuration download.<br>Ports for outbound connections (from the Configuration Proxy to the external network).                                                                                                                                                                   |
| 1.5 |                                                                       | Configuration proxy’s public IP address, NAT address.                                                                                                                                                                                                                                      |
| 1.6 | TCP 4000                                                              | HTTPS administration REST API, API key authentication.<br>Port for inbound connections (from the internal network to the Configuration Proxy only). **Must not be accessible from the internet!**                                                                                          |


### 2.3 Requirements for the Configuration Proxy

Minimum recommended hardware parameters:

* the server’s hardware (motherboard, CPU, network interface cards, storage system) must be supported by Ubuntu in general;
* a 64-bit dual-core Intel, AMD or compatible CPU; AES instruction set support is highly recommended;
* 2 GB RAM;
* a 100 Mbps network interface card;
* if necessary, interfaces for the use of hardware tokens.

Requirements to software and settings:

* an installed and configured supported version of Ubuntu x86-64 operating system;
* if the Configuration Proxy is separated from other networks by a firewall and/or NAT, the necessary connections to and from the Security Server must be allowed (reference data: 1.3; 1.4). The enabling of auxiliary services which are necessary for the functioning and management of the operating system (such as DNS, NTP, and SSH) is outside the scope of this guide;
* if the Configuration Proxy is separated from other networks by a firewall, administration REST API connections from the internal network must be allowed (reference data: 1.6);
* if the Configuration Proxy has a private IP address, a corresponding NAT record must be created in the firewall (reference data: 1.5).


### 2.4 Preparing OS

- Set the operating system locale.

  Add the following line to the file /etc/environment: `LC_ALL=en_US.UTF-8`  
  Ensure that the locale is generated: `sudo locale-gen en_US.UTF-8`

### 2.5 Installation

To install the X-Road Configuration Proxy software, follow these steps.

1.  Add the X-Road repository’s signing key to the list of trusted keys (**reference data: 1.2**):

    ```bash
    curl -fsSL https://x-road.eu/gpg/key/public/niis-artifactory-public.gpg | sudo tee /usr/share/keyrings/niis-artifactory-keyring.gpg > /dev/null
    ```
    
2.  Add X-Road package repository (**reference data: 1.1**)
    
    ```bash
    echo "deb [signed-by=/usr/share/keyrings/niis-artifactory-keyring.gpg] https://artifactory.niis.org/xroad-release-deb $(lsb_release -sc)-current main" | sudo tee /etc/apt/sources.list.d/xroad.list > /dev/null
    ```
    
3.  Issue the following commands to install the Configuration Proxy packages:

    ```bash
    sudo apt-get update
    sudo apt-get install xroad-registry-proxy
    ```

    The package `xroad-confproxy` of earlier X-Road versions is now called `xroad-registry-proxy`. A host that has `xroad-confproxy` installed gets the new package in a normal upgrade. See the appendix [X-Road 8 artifact names](ig-cs_x-road_v8_central_server_upgrade_guide.md#x-road-8-artifact-names) of the Central Server upgrade guide.

### 2.6 Post-Installation Checks

The installation is successful if the 'xroad-signer' service is started, the 'xroad-registry-proxy' service is active, and the Configuration Proxy management utilities are available from the command line. Configuration updates run on the Configuration Proxy's own scheduled job, at the interval set by the `xroad.configuration-proxy.update-interval` property (60 seconds by default); there is no separate cron job.

* Check from the command line that the 'xroad-signer' and 'xroad-registry-proxy' services are in the running state (example output follows):
  
  ```bash
  systemctl list-units "xroad*" 

  UNIT                          LOAD   ACTIVE SUB     DESCRIPTION
  xroad-registry-proxy.service  loaded active running X-Road Registry Proxy
  xroad-signer.service          loaded active running X-Road signer
  ```

* Check from the command line that the 'xroad-registry-proxy' service is active (example output follows):

  ```bash
  systemctl is-active xroad-registry-proxy

  active
  ```

* Make sure that the following commands are available from the command line:

  ```bash
  signer-console
  confproxy-view-conf
  confproxy-create-instance
  confproxy-add-signing-key
  confproxy-del-signing-key
  confproxy-generate-anchor
  ```

### 2.7 Installing the Support for Hardware Tokens

To configure support for hardware security tokens (smartcard, USB token, Hardware Security Module), act as follows.

1.  Install the hardware token support module using the following command:

    ```bash
    sudo apt-get install xroad-addon-hwtokens
    ```

2.  Install and configure a PKCS\#11 driver for the hardware token according to the manufacturer's instructions.

3.  Configure the module by adding an entry for it to the `xroad.signer.modules` configuration property, as described below.

4.  After installing and configuring the driver, the `xroad-signer` service must be restarted:

    ```bash
    sudo service xroad-signer restart
    ```

Hardware token (HSM) modules are configured as a single JSON document stored in the `xroad.signer.modules` configuration property, not as a file on disk. The document is a JSON object that maps a module identifier of your own choosing (used as the token's UID) to that module's settings, for example:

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

| Property                                 | Type         | Default Value                                  | Explanation                                                                                                                                                                                                                                                                                                                        |
|-------------------------------------------|--------------|-------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `enabled`                                  | BOOLEAN      | `true`                                          | Indicates whether this module is enabled. Setting `enabled: false` for the reserved module id `softToken` disables the built-in software token instead of a hardware module.                                                                                                                                                    |
| `library`                                  | STRING       |                                                  | The path to the PKCS#11 library of the device driver, as seen by the signer process.                                                                                                                                                                                                                                              |
| `library-cant-create-os-threads`           | BOOLEAN      |                                                  | Indicates whether application threads, which are executing calls to the PKCS#11 library, may not use native operating system calls to spawn new threads (in other words, the library's code may not create its own threads).                                                                                                    |
| `os-locking-ok`                            | BOOLEAN      |                                                  | Indicates whether the PKCS#11 library may use the native operating system threading model for locking.                                                                                                                                                                                                                            |
| `sign-verify-pin`                          | BOOLEAN      | `false`                                          | Indicates whether the PIN should be entered per signing operation.                                                                                                                                                                                                                                                                 |
| `token-id-format`                          | STRING       | `{moduleType}{slotIndex}{serialNumber}{label}`  | Specifies the identifier format used to uniquely identify a token. In certain high availability setups may need to be constrained to support replicated tokens (e.g. by removing the slot index part which may be different for the token replicas).                                                                             |
| `sign-mechanism`                           | STRING       | `CKM_RSA_PKCS`                                  | Specifies the signing mechanism. Supported values: `CKM_RSA_PKCS`, `CKM_RSA_PKCS_PSS`.                                                                                                                                                                                                                                            |
| `rsa-sign-mechanism`                       | STRING       | value of `sign-mechanism`                       | Specifies the signing mechanism for RSA keys, overriding `sign-mechanism`. Supported values: `CKM_RSA_PKCS`, `CKM_RSA_PKCS_PSS`.                                                                                                                                                                                                  |
| `ec-sign-mechanism`                        | STRING       | `CKM_ECDSA`                                     | Specifies the signing mechanism for EC keys. Supported values: `CKM_ECDSA`.                                                                                                                                                                                                                                                       |
| `pub-key-attribute-encrypt`                | BOOLEAN      | `true`                                           | Indicates whether the public key can be used for encryption.                                                                                                                                                                                                                                                                      |
| `pub-key-attribute-verify`                 | BOOLEAN      | `true`                                           | Indicates whether the public key can be used for verification.                                                                                                                                                                                                                                                                    |
| `pub-key-attribute-wrap`                   | BOOLEAN      |                                                  | Indicates whether the public key can be used for wrapping other keys.                                                                                                                                                                                                                                                             |
| `pub-key-attribute-verify-recover`         | BOOLEAN      |                                                  | Indicates whether the public key has the verify-recover attribute.                                                                                                                                                                                                                                                                |
| `pub-key-attribute-trusted`                | BOOLEAN      |                                                  | Indicates whether the public key has the trusted attribute.                                                                                                                                                                                                                                                                       |
| `pub-key-attribute-allowed-mechanisms`     | STRING LIST  |                                                  | Specifies public key allowed mechanisms. Supported values: `CKM_RSA_PKCS`, `CKM_SHA256_RSA_PKCS`, `CKM_SHA384_RSA_PKCS`, `CKM_SHA512_RSA_PKCS`, `CKM_RSA_PKCS_PSS`, `CKM_SHA256_RSA_PKCS_PSS`, `CKM_SHA384_RSA_PKCS_PSS`, `CKM_SHA512_RSA_PKCS_PSS`, `CKM_ECDSA`, `CKM_ECDSA_SHA256`, `CKM_ECDSA_SHA384`, `CKM_ECDSA_SHA512`.       |
| `priv-key-attribute-sensitive`             | BOOLEAN      | `true`                                           | Indicates whether the private key is sensitive.                                                                                                                                                                                                                                                                                   |
| `priv-key-attribute-decrypt`               | BOOLEAN      | `true`                                           | Indicates whether the private key can be used for decryption.                                                                                                                                                                                                                                                                     |
| `priv-key-attribute-sign`                  | BOOLEAN      | `true`                                           | Indicates whether the private key can be used for signing.                                                                                                                                                                                                                                                                        |
| `priv-key-attribute-unwrap`                | BOOLEAN      |                                                  | Indicates whether the private key can be used for unwrapping wrapped keys.                                                                                                                                                                                                                                                        |
| `priv-key-attribute-sign-recover`          | BOOLEAN      |                                                  | Indicates whether the private key has the sign-recover attribute.                                                                                                                                                                                                                                                                 |
| `priv-key-attribute-extractable`           | BOOLEAN      |                                                  | Indicates whether the private key has the extractable attribute.                                                                                                                                                                                                                                                                  |
| `priv-key-attribute-always-sensitive`      | BOOLEAN      |                                                  | Indicates whether the private key has the always-sensitive attribute.                                                                                                                                                                                                                                                             |
| `priv-key-attribute-never-extractable`     | BOOLEAN      |                                                  | Indicates whether the private key has the never-extractable attribute.                                                                                                                                                                                                                                                            |
| `priv-key-attribute-wrap-with-trusted`     | BOOLEAN      |                                                  | Indicates whether the private key has the wrap-with-trusted attribute.                                                                                                                                                                                                                                                            |
| `priv-key-attribute-allowed-mechanisms`    | STRING LIST  |                                                  | Specifies private key allowed mechanisms. Supported values: same as `pub-key-attribute-allowed-mechanisms`.                                                                                                                                                                                                                       |
| `slot-ids`                                 | INTEGER LIST |                                                  | Restricts the module to the given PKCS#11 slot IDs. Useful when a driver reports more slots than there are physical tokens.                                                                                                                                                                                                       |
| `batch-signing-enabled`                    | BOOLEAN      | `true`                                           | Indicates whether batch signing is enabled for this module.                                                                                                                                                                                                                                                                       |
| `read-only`                                | BOOLEAN      | `false`                                          | Indicates whether the module is opened read-only.                                                                                                                                                                                                                                                                                 |

**Note 1:** Only property `library` is mandatory, all the others are optional.
**Note 2:** Properties of the type STRING LIST are JSON arrays of strings, e.g. `["CKM_RSA_PKCS", "CKM_ECDSA"]`.

Set the property with `db_property.sh`, installed at `/usr/share/xroad/scripts/db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set xroad.signer.modules '{"softhsm2":{"library":"/usr/lib/softhsm/libsofthsm2.so","slot-ids":[0]}}' --yes
```

The Configuration Proxy has no admin UI; `db_property.sh` is the supported way to read and write `xroad.signer.modules`. The new value takes effect on the next `xroad-signer` restart — module configuration is read once at signer startup.

**Migrating from a pre-version-8 `devices.ini`:** versions of X-Road before 8 configured hardware tokens in an INI file at `/etc/xroad/devices.ini`. On X-Road 8 this file is no longer read by the signer — do not create it. When upgrading, `migration-cli signer-devices <devices.ini file> <db.properties file>` converts an existing `devices.ini` into the `xroad.signer.modules` document described above; see the version 8 upgrade guide for details.

### 2.8 Configuring TLS Certificates

The installation process creates a self-signed TLS certificate for serving configurations over HTTPS. However, self-signed certificates are not recommended for production use, and should be substituted with certificate issued by a trusted Certificate Authority (CA).

To configure the Configuration Proxy to use a certificate issued by a trusted CA, replace the existing certificate files (`confproxy.crt`) and its associated private key (`confproxy.key`), located in the `/etc/xroad/ssl/` directory.

Reload the nginx service for the certificate change to take effect.

```bash
systemctl reload nginx
```

## 3 Configuration

To start using the Configuration Proxy, a proxy instance configuration needs to be created. Several proxy instances can be configured to mediate multiple global configurations.


### 3.1 Prerequisites

#### 3.1.1 Security Token Activation

The Configuration Proxy uses a security token for storing the key that is used for signing the distributed configuration. The token can be stored either on hard disk (software token) or in hardware. Before the Configuration Proxy can be used, the security token must be initialized and activated.

Initialization of a software token can be done as follows:

```bash
signer-console init-software-token
```

A PIN is prompted, which will be used to log in to the software token afterwards. Initialization of hardware tokens is vendorspecific and is not in scope of this documentation.

Activation of the security token is done by logging in to the token, using the following command:

```bash
signer-console login-token <TOKEN_ID>
```

where &lt;TOKEN_ID&gt; is the identifier of the security token, which can be found with:

```bash
signer-console list-tokens
```

Note, that the identifier of a software token is always „0”.


#### 3.1.2 User Access Privileges

The administrator must execute configuration scripts as the 'xroad' user.


### 3.2 General Configuration

Modify '/etc/xroad/conf.d/local.ini' to contain the following:

```ini
[configuration-proxy]

; Address of the webserver serving the distributed configuration
; address=<public or NAT address>
```

The configuration of this parameter is necessary for generating a correctly formatted configuration anchor file that will need to be uploaded to Central Servers that should receive configurations mediated by this proxy, this process is described in detail in [3.4](#34-proxy-instance-configuration). There are several more system parameters that can be configured in '/etc/xroad/conf.d/local.ini' under the 'configuration-proxy' section, their descriptions and default values can be seen from the following table:

| Parameter                     | Default value                                               | Explanation                                                                                                                                                                                                                                   |
|-------------------------------|-------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| address                       | 0.0.0.0                                                     | The public IP or NAT address (reference data: 1.5) which can be accessed for downloading the distributed global configurations.                                                                                                               |
| configuration-path            | /etc/xroad/confproxy/                                       | Absolute path to the directory containing the configuration files of the proxy instance. The format of the configuration directory is described in [3.2.1](#321-configuration-structure-of-the-instances).                                    |
| generated-conf-path           | /var/lib/xroad/public                                       | Absolute path to the public web server directory where the global configuration files generated by this Configuration Proxy, should be placed for distribution.                                                                               |
| signature-digest-algorithm-id | SHA-512                                                     | ID of the digest algorithm the Configuration Proxy should use when computing global configuration signatures. The possible values are: *SHA-256*, *SHA-384*, *SHA-512*.                                                                       |
| hash-algorithm-uri            | http://www.w3.org/2001/04/xmlenc#sha512                     | URI identifying the algorithm the Configuration Proxy should use to calculate hash values for the global configuration file. The possible values are:<br>http://www.w3.org/2001/04/xmlenc#sha256,<br>http://www.w3.org/2001/04/xmlenc#sha512. |
| download-script               | /usr/share/xroad/scripts/download_instance_configuration.sh | Absolute path to the location of the script that initializes the global configuration download procedure.                                                                                                                                     |

The Configuration Proxy is periodically started by a cron job. It reads the properties described above, from the configuration file before executing each proxy instance configured in 'configuration-path', generating new global configuration directories using algorithms as defined by 'signature-digest-algorithm-id' and 'hash-algorithm-uri'. The generated directories are subsequently placed in 'generated-conf-path' for distribution.


#### 3.2.1 Configuration Structure of the Instances

Each global configuration that is to be mediated by the Configuration Proxy requires a proxy instance to be configured. The configuration of a proxy instance consists of a set of configuration files, including

* a trusted anchor .xml of the configuration being mediated;
* a configuration .ini file;
* verification certificates for the configured signing keys.

The following example file tree shows configured proxy instances named PROXY1 and PROXY2:

```bash
<configuration-path>/
|-PROXY1/
| |-cert_QWERTY123.pem
| |-cert_321YTREWQ.pem
| |-conf.ini
| \-anchor.xml
|-PROXY2/
| |-cert_1234567890.pem
| |-conf.ini
| \-anchor.xml
\-...
```

The configuration of proxy instances is described in [3.4](#34-proxy-instance-configuration).


### 3.3 Proxy Instance Reference Data

**ATTENTION:** The names in the angle brackets&lt;&gt; are chosen by the X-Road Configuration Proxy administrator.

| Ref |                           | Explanation                                                                                                                               |
|-----|---------------------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| 2.1 | &lt;PROXY_NAME&gt;        | Name of the proxy instance being configured                                                                                               |
| 2.2 | &lt;SECURITY_TOKEN_ID&gt; | ID of a security token (as defined by prerequisites [3.1](#31-prerequisites))                                                             |
| 2.3 | &lt;ANCHOR_FILENAME&gt;   | Filename of the generated anchor .xml file that the Configuration Proxy clients will need to use for downloading the global configuration |


### 3.4 Proxy Instance Configuration

1)  Create configuration files for the new proxy instance by invoking the 'confproxy-create-instance -p &lt;PROXY_NAME&gt;' command. Afterwards, use the 'confproxy-view-conf -p &lt;PROXY_NAME&gt;' command to verify that the operation has been successfully completed (example output follows):

```bash
confproxy-create-instance -p PROXY

Populating 'conf.ini' with default values.
Done.

confproxy-view-conf -p PROXY

Configuration for proxy 'PROXY'
Validity interval: 600 s.
anchor.xml
================================================
'anchor.xml' could not be loaded: IOError: /etc/xroad/confproxy/PROXY/anchor.xml (No such file or directory)
Configuration URLs
================================================
http://1.2.3.4/PROXY/conf
https://1.2.3.4/PROXY/conf
Signing keys and certificates
================================================
active-signing-key-id:
    NOT CONFIGURED (add 'active-signing-key-id' to 'conf.ini')
```

2) Generate a signing key and a self signed certificate for the newly created proxy instance using the following command:

```bash
confproxy-add-signing-key -p <PROXY_NAME> -t <SECURITY_TOKEN_ID> [-a <RSA|EC>]
```

Note: **-a** parameter is optional and can be used to specify the key algorithm(since version 7.6.0). If not provided, the default value is RSA. If keys are using EC algorithm and consumers of the Configuration Proxy are using older X-Road instances then they will fail to verify global configuration signatures.

If no active signing key is configured for the proxy instance, then the new key should be set as the currently active key (example output follows):

```bash
confproxy-add-signing-key -p PROXY -t 0

Generated key with ID QWERTY123
No active key configured, setting new key as active in conf.ini
Saved self-signed certificate to cert_QWERTY123.pem
confproxy-view-conf -p PROXY
...
Signing keys and certificates
================================================
active-signing-key-id:
QWERTY123 (Certificate: /etc/xroad/confproxy/PROXY/cert_QWERTY123.pem)
```
Alternatively, one may add an existing key using the '–k &lt;KEY_ID&gt;' argument:

```bash
confproxy-add-signing-key -p PROXY -k QWERTY123

No active key configured, setting new key as active in conf.ini
Saved self-signed certificate to cert_QWERTY123.pem
```

3) To define which global configuration this proxy instance should distribute, download the source anchor from an X-Road Central Server and save it as '/etc/xroad/confproxy/&lt;PROXY_NAME&gt;/anchor.xml'.

4) The Configuration Proxy should be operational at this point. The periodic cron job (once a minute) should download the global configuration defined in '/etc/xroad/confproxy/&lt;PROXY_NAME&gt;/anchor.xml' and generate a directory for distribution. The output of 'confproxy-view-conf -p &lt;PROXY_NAME&gt;' should be similar to the following:

```bash
confproxy-view-conf -p PROXY

Configuration for proxy 'PROXY'
Validity interval: 600 s.
anchor.xml
================================================
Instance identifier: AA
Generated at: UTC 2014-11-17 09:28:56
Hash: 3A:3D:B2:A4:D3:FC:E8:08:7E:EA:8A:92:5C:6E:92:0C:70:C8
Configuration URLs
================================================
http://1.2.3.4/PROXY/conf
https://1.2.3.4/PROXY/conf
Signing keys and certificates
================================================
active-signing-key-id:
QWERTY123 (Certificate: /etc/xroad/confproxy/PROXY/cert_QWERTY123.pem)
```

5) To let clients download the generated global configuration an anchor file needs to be generated using the following command:

```bash
confproxy-generate-anchor -p <PROXY_NAME> -f <ANCHOR_FILENAME>
```

If generation was successful the output should be simply:

```bash
confproxy-generate-anchor -p PROXY -f /home/xroad/anchor.xml

Generated anchor xml to '/home/xroad/anchor.xml'
```

6) To make sure that the global configuration is being distributed correctly use the '/usr/share/xroad/scripts/download_instance_configuration.sh' script, giving it &lt;ANCHOR_FILENAME&gt; and the path, which should hold the downloaded files, as arguments (example output follows):

```bash
mkdir test_download
confproxy-download-conf -a anchor.xml -d test_download/

... - Downloading configuration from http://1.2.3.4/PROXY/conf
... - Downloading content from http://1.2.3.4/PROXY/123/AA/shared-params.xml
... - Saving SHARED-PARAMETERS to test_download/AA/shared-params.xml
... - Saving content to file test_download/AA/shared-params.xml
... - Downloading content from http://1.2.3.4/PROXY/123/AA/private-params.xml
... - Saving PRIVATE-PARAMETERS to test_download/AA/private-params.xml
... - Saving content to file test_download/AA/private-params.xml
```
If the proxy instance has been configured correctly, the 'test_download' directory should contain the downloaded global configuration files.


### 3.5 Additional Configuration

#### 3.5.1 Changing the Validity Interval

There is an additional property in the configuration file of the proxy instance (/etc/xroad/confproxy/&lt;PROXY_NAME&gt;/conf.ini) that determines the validity interval of the generated global configuration for a given instance.

The default value is 10 minutes (600 seconds). The property is set by modifying the following field in the configuration file:

```ini
[configuration-proxy]
...
validity-interval-seconds=600
```

Notice that when the Configuration Proxy instance is started, it deletes all the previously generated global configuration directories that are older than the currently configured validity interval for that instance.


#### 3.5.2 Deleting the Signing Keys

Should a signing key need to be deleted, the following command can be used:

```bash
confproxy-del-signing-key -p <PROXY_NAME> -k <SIGNING_KEY_ID>
```

where &lt;SIGNING_KEY_ID&gt; can be found in the output of 'confproxy-view-conf' (example output follows):

```bash
confproxy-del-signing-key -p PROXY -k QWERTY123

Deleted key from signer
Deleted key from conf.ini
Deleted self-signed certificate 'cert_QWERTY123.pem'
```

Attempts to delete the active signing key will be unsuccessful.


#### 3.5.3 Changing the Active Signing Key

Additional signing keys can be added with the following command:

```bash
confproxy-add-signing-key -p <PROXY_NAME> -t <SECURITY_TOKEN_ID>
```

Keys added in this manner will be marked as inactive keys ('signing-key-id-\*=&lt;KEY_ID&gt;') in the proxy instance configuration file (/etc/xroad/confproxy/&lt;PROXY_NAME&gt;/conf.ini). In case the current active signing key has to be replaced by one of the additional keys, the configuration file of the proxy instance will need to be modified, changing the following lines:

```ini
[configuration-proxy]
...
active-signing-key-id=QWERTY123
signing-key-id-1=QWERTY123
signing-key-id-2=321YTREWQ
```

to the following ones:

```ini
[configuration-proxy]
...
active-signing-key-id=321YTREWQ
signing-key-id-1=QWERTY123
signing-key-id-2=321YTREWQ
```

After the change the key 'QWERTY123' may be deleted if necessary.
