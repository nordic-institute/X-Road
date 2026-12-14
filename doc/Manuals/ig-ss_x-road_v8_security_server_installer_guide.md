# Security Server Installer Guide <!-- omit in toc -->

**X-ROAD 8**

Version: 1.0
Doc. ID: IG-SS-8-INSTALLER

---

## Version history <!-- omit in toc -->

| Date       | Version | Description     | Author               |
|------------|---------|-----------------|----------------------|
| 08.12.2026 | 1.0     | Initial version | Ovidijus Narkevicius |

## Table of Contents <!-- omit in toc -->

<!-- toc -->
<!-- vim-markdown-toc GFM -->

* [License](#license)
* [1 Introduction](#1-introduction)
  * [1.1 Target Audience](#11-target-audience)
  * [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
  * [1.3 References](#13-references)
* [2 Get the Installer](#2-get-the-installer)
* [3 Interactive Installation](#3-interactive-installation)
* [4 Unattended Installation](#4-unattended-installation)
* [5 Migrating from the Manual Method](#5-migrating-from-the-manual-method)
* [6 Logs and Troubleshooting](#6-logs-and-troubleshooting)
* [7 High Availability](#7-high-availability)

<!-- vim-markdown-toc -->
<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1 Introduction

### 1.1 Target Audience

This guide is for Security Server administrators who install X-Road with the installer script. It assumes a moderate knowledge of Linux server management, computer networks, and X-Road's working principles. For the manual installation steps, see [IG-SS-8](#Ref_IG-SS-8).

### 1.2 Terms and abbreviations

See [TA-TERMS](#Ref_TERMS).

### 1.3 References

1. <a id="Ref_IG-SS-8" class="anchor"></a>\[IG-SS-8\] X-Road 8. Security Server Installation Guide for Ubuntu. Document ID: [IG-SS-8](ig-ss_x-road_v8_security_server_installation_guide.md)
2. <a id="Ref_IG-SS-8-UPGRADE" class="anchor"></a>\[IG-SS-8-UPGRADE\] X-Road 8. Security Server Upgrade Guide: X-Road 7.8 to X-Road 8. Document ID: [IG-SS-8-UPGRADE](ig-ss_x-road_v8_security_server_upgrade_guide.md)
3. <a id="Ref_IG-XLB" class="anchor"></a>\[IG-XLB\] X-Road: External Load Balancer Installation Guide. Document ID: [IG-XLB](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md)
4. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md)

## 2 Get the Installer

The installer supports the following platforms, on the x86-64 architecture only:

* Ubuntu Server 24.04 and 26.04 LTS.
* RHEL, versions 9.x and 10.x.

The requirements check runs before the installer changes anything. A host that fails it stops the installer. NB! On the RHEL family the installer also requires Java 25 as the default `java` version. A host without it fails the requirements check. Install it with `sudo dnf install java-25-openjdk-headless` and select it with `alternatives --config java`. The option `--skip-requirements-check` skips the whole check. The installer then continues on any Debian or RHEL family version and any architecture, without support.

This guide documents the installer scripts published under `1.0.0`. Download and run the bootstrap script as root:

```bash
sudo bash -c "$(curl -sSfL https://artifactory.niis.org/xroad-scripts/1.0.0/get-xroad.sh)"
```

The bootstrap script downloads the installer archive `xroad-installer.tar.gz` from the NIIS Artifactory, extracts it to a temporary directory, and runs `xroad-installer.sh` there. Arguments placed after the quoted script pass through to the installer, for example `-- --skip-requirements-check`.

The archive also holds the library and task scripts the installer uses (`lib/`, `tasks/`), a sample configuration file (`xroad-installer.conf.sample`), and the upgrade wizard `xroad-upgrade.sh` with its own sample configuration file. The upgrade wizard, which upgrades an existing X-Road 7.8 installation, is covered in [IG-SS-8-UPGRADE](#Ref_IG-SS-8-UPGRADE), not this guide.

Command-line options, as printed by `--help`:

```text
--skip-requirements-check   Skip system requirements check
--config-file FILE          Path to a configuration file containing installation settings
-h, --help                  Show this help message
```

A key that is not set in the configuration file is asked for interactively. For `--config-file`, see [Unattended Installation](#4-unattended-installation).

## 3 Interactive Installation

Run the installer as root, without `--config-file`. It asks the following questions in order. A yes/no question defaults to yes and a menu to its first entry, unless stated otherwise.

**Requirements check.** Unless started with `--skip-requirements-check`, the installer checks memory, disk space, the operating system and the CPU architecture.

* Allowed answers: none.
* Default: not applicable.
* Effect: an unsupported operating system or CPU architecture stops the installer. Less than 4864 MiB of RAM (95 % of the 5 GiB minimum), or less than 3 GiB of free disk space, only warns, without stopping the installer. On the RHEL family, a missing Java 25 default also stops it.

**Administrator username and password.** The account used to sign in to the Security Server user interface.

* Allowed answers: any username except `xroad`, which the installer reserves and re-prompts for, then a password, with confirmation.
* Default: username `xrd`.
* Effect: creates the administrator account.

**Database, local or remote.**

* Allowed answers: `local` or `remote`. A remote database also asks for the host and port, the superuser name and the superuser password. Only when the file `/etc/xroad/db_libpq.env` is absent does a yes/no question offer custom libpq connection properties, for example for TLS. A yes answer opens a multi-line input, one property per line such as `PGSSLMODE=verify-full`, ended by an empty line.
* Default: local, with superuser name `postgres`. The libpq yes/no question defaults to yes, and an empty first line ends the input with no properties.
* Effect: a remote answer tests connectivity with `psql` and, on success, checks the PostgreSQL version, stopping the installer below version 15 and otherwise showing a confirmation. On failure it asks whether to continue anyway. A missing `psql` command only warns. A remote answer also installs the `xroad-database-remote` package, writes the superuser credentials to `/etc/xroad.properties`, and writes the libpq properties to `/etc/xroad/db_libpq.env`. On the RHEL family, a local answer installs `postgresql-server` and `postgresql-contrib`, and stops when the installed PostgreSQL is below version 15. A remote answer also installs `postgresql-contrib`.

**Secret store, local or remote.**

* Allowed answers: `local` or `remote`.
* Default: local.
* Effect: none on the host in this installer version. The local secret store package (OpenBao) is a dependency of the Security Server package and is installed with either answer. A remote answer only prints a warning, without asking for details or testing a connection.

**TLS hostname and alternative names.** The Subject Common Name and Subject Alternative Name of the self-signed TLS certificate used for the user interface, the management REST API and the information system access point.

* Allowed answers: a Common Name in the form `server.domain.tld`, and a comma-separated list of alternative names in the form `IP:1.2.3.4,DNS:servername`.
* Default: the Common Name defaults to the output of `hostname -f`, or the short hostname when the full name is longer than 64 characters. The alternative names default to the host's global-scope IP addresses plus its long and short hostname.
* Effect: sets the certificate fields used for these connections.

**DID and DSP ports, first installation only.** The decentralized identifier (DID) port and the Dataspace Protocol (DSP) port.

* Allowed answers: two port numbers, 1024-65535, that differ from each other.
* Default: 7183 for the DID port and 8183 for the DSP port.
* Effect: skipped on a secondary node, on a host without systemd, when `XROAD_IGNORE_DATABASE_SETUP` is set, or when the Security Server is already installed. Cancelling the question, or running without a terminal, keeps the defaults.

**Package variant.** Installs a country profile instead of the base package.

* Allowed answers, RHEL family: the base package, or one of 3 country profiles (`-fi`, `-is`, `-fo`).
* Allowed answers, Ubuntu: the same 4 options, plus `-ee`.
* Default: the base package, with no country profile.
* Effect: installs the country package `xroad-securityserver-<cc>` instead of the base package `xroad-securityserver`.

**Proxy memory.** The Java heap options for the proxy service.

* Allowed answers: `r` (recommended, computed from the host's total memory), `d` (the package default), or `custom`. A `custom` answer opens an input box for a pair `<min> <max>`, such as `512m 1g`.
* Default: `r`. The custom input box defaults to `512m 1g`.
* Effect: sets `-Xms` and `-Xmx` for the proxy service in `/etc/xroad/services/local.properties`.

**Message log.** Whether the message log add-on is on or off.

* Allowed answers: on or off.
* Default: on.
* Effect: turns the message log add-on on or off for the Security Server.

**Start the Security Server now, RHEL family only.** Asked after the package installation, as the last question.

* Allowed answers: yes or no.
* Default: yes.
* Effect: a yes answer runs `systemctl start xroad-proxy`, which starts the proxy service and the services it depends on. A no answer leaves them stopped, for the operator to start later with the same command.

After the message log question, the installer installs the chosen package and applies the settings collected above. On Ubuntu it then starts the services. On the RHEL family it asks the start question above first, and the services start only on a yes answer.

On success, the installer prints the administrator username, the installed package, the message log setting, the log file path, and the user interface address `https://<TLS hostname>:4000/`. On failure, it logs the error, names the step that failed, and exits with a non-zero status. Both outcomes are recorded in the timestamped log file, `xroad-installer-<timestamp>.log`, written in the directory where the installer was started (see [Logs and Troubleshooting](#6-logs-and-troubleshooting) for the full treatment).

## 4 Unattended Installation

Run the installer without an attached terminal, for example from a configuration management tool, by setting every key it would otherwise ask for. There are two ways to set a key, using the same key names:

* **Configuration file.** Pass a file with `--config-file`. The installer sources the file as a shell script, with `set -a`, so every assignment becomes an environment variable. Give an absolute path: the bootstrap changes into a temporary directory before it starts the installer, so a relative path is not found.
* **Environment variables.** Set the keys on the command line of a direct run of `xroad-installer.sh` from the extracted archive. This form does not work through the bootstrap one-liner: the bootstrap starts the installer through an inner `sudo`, which resets the environment, so the keys never reach the installer.

The configuration file form, through the bootstrap:

```bash
sudo bash -c "$(curl -sSfL https://artifactory.niis.org/xroad-scripts/1.0.0/get-xroad.sh)" -- \
  --config-file /root/xroad-installer.conf
```

The environment variable form runs against the extracted archive. This example sets three of the keys. An unattended run sets every key in the table below:

```bash
curl -fsSLO https://artifactory.niis.org/xroad-scripts/1.0.0/xroad-installer.tar.gz
sudo tar -xzf xroad-installer.tar.gz -C /opt/
sudo XROAD_ADMIN_USERNAME=xrd \
     XROAD_ADMIN_PASSWORD='<CHANGE-ME-ADMIN-PASSWORD>' \
     XROAD_DB_TYPE=local \
     bash /opt/xroad-installer/xroad-installer.sh
```

**Set every key.** Unattended mode requires every key in the table below to be set, by either method. A key left unset falls back to the same interactive question. Without a terminal, a yes/no question resolves to No, the DID and DSP ports keep their defaults, and any other question stops the installer (see [Logs and Troubleshooting](#6-logs-and-troubleshooting)). Two questions have no configuration key at all, and both resolve to No without a terminal:

* Whether to start the Security Server now, asked on the RHEL family after the package install. An unattended run on the RHEL family leaves the Security Server stopped, to be started afterwards with `systemctl start xroad-proxy`.
* Whether to continue anyway after a failed remote database connection test. An unattended run stops with "Installation cancelled due to database connection failure."

**Where to keep the file.** The configuration file holds the administrator and database passwords in plain text, and the installer reads it as shell code. Keep it owned by root, mode 600, outside `/etc/xroad`, which the Security Server backup includes, and delete it after installation. Never check it into version control. Single-quote every value, so a password with `$`, a space or `&` is read as written.

| Key                             | Meaning                                                                                                                                                                   | Allowed values                                                                                                                                                                                                                                                                                                                                                              | Default                                                                                             | Interactive question                             |
|---------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------|--------------------------------------------------|
| `XROAD_ADMIN_USERNAME`          | Username of the Security Server administrator account. An account that already exists is kept as it is, and its password is not changed                                   | Any username except the reserved name `xroad`                                                                                                                                                                                                                                                                                                                               | `xrd`                                                                                               | Administrator username and password              |
| `XROAD_ADMIN_PASSWORD`          | Password of the administrator account                                                                                                                                     | Any password                                                                                                                                                                                                                                                                                                                                                                | none, must be set                                                                                   | Administrator username and password              |
| `XROAD_DB_TYPE`                 | Where the configuration database runs                                                                                                                                     | `local` or `remote`                                                                                                                                                                                                                                                                                                                                                         | `local`                                                                                             | Database, local or remote                        |
| `XROAD_DB_CONNECTION_HOST_PORT` | Host and port of a remote database, required when `XROAD_DB_TYPE=remote`                                                                                                  | `<host>:<port>`                                                                                                                                                                                                                                                                                                                                                             | none                                                                                                | Database, local or remote                        |
| `XROAD_DB_USER`                 | Database superuser name                                                                                                                                                   | Any PostgreSQL role name                                                                                                                                                                                                                                                                                                                                                    | `postgres`                                                                                          | Database, local or remote                        |
| `XROAD_DB_PASSWORD`             | Database superuser password                                                                                                                                               | Any password                                                                                                                                                                                                                                                                                                                                                                | none, must be set for a remote database                                                             | Database, local or remote                        |
| `XROAD_DB_LIBPQ_CONTENT`        | Custom libpq connection properties, one `KEY=value` pair per line, read only when `/etc/xroad/db_libpq.env` is absent                                                     | Multi-line libpq properties, for example `PGSSLMODE=verify-full`                                                                                                                                                                                                                                                                                                            | empty, no properties                                                                                | Database, local or remote                        |
| `XROAD_SECRET_STORE_TYPE`       | Where the secret store runs                                                                                                                                               | `local` or `remote`                                                                                                                                                                                                                                                                                                                                                         | `local`                                                                                             | Secret store, local or remote                    |
| `XROAD_TLS_HOSTNAME`            | Subject Common Name of the self-signed TLS certificate                                                                                                                    | A hostname, `server.domain.tld`                                                                                                                                                                                                                                                                                                                                             | the output of `hostname -f`, or the short hostname when it is longer than 64 characters             | TLS hostname and alternative names               |
| `XROAD_TLS_ALT_NAMES`           | Subject Alternative Names of the same certificate                                                                                                                         | Comma-separated list, for example `IP:1.2.3.4,DNS:servername`                                                                                                                                                                                                                                                                                                               | the host's global-scope IP addresses plus its long and short hostname                               | TLS hostname and alternative names               |
| `XROAD_DID_PORT`                | DID port                                                                                                                                                                  | 1024-65535, must differ from the DSP port                                                                                                                                                                                                                                                                                                                                   | `7183`                                                                                              | DID and DSP ports                                |
| `XROAD_DSP_PORT`                | DSP port                                                                                                                                                                  | 1024-65535, must differ from the DID port                                                                                                                                                                                                                                                                                                                                   | `8183`                                                                                              | DID and DSP ports                                |
| `XROAD_SS_PACKAGE`              | Package to install                                                                                                                                                        | `xroad-securityserver`, or a country variant: `-fi`, `-is`, `-fo`, and on Ubuntu only `-ee`                                                                                                                                                                                                                                                                                 | `xroad-securityserver`                                                                              | Package variant                                  |
| `XROAD_REPO_BASE_URL`           | Base URL of the X-Road package repository                                                                                                                                 | A URL                                                                                                                                                                                                                                                                                                                                                                       | `https://artifactory.niis.org`                                                                      | none                                             |
| `XROAD_REPO_GPG_KEY_URL`        | URL of the repository's GPG public key                                                                                                                                    | A URL                                                                                                                                                                                                                                                                                                                                                                       | `https://artifactory.niis.org/api/gpg/key/public`                                                   | none                                             |
| `XROAD_REPO_MAIN`               | Path of the X-Road repository under the base URL                                                                                                                          | A repository path                                                                                                                                                                                                                                                                                                                                                           | `xroad8-snapshot-deb` on Ubuntu, `xroad8-snapshot-rpm` on the RHEL family                           | none                                             |
| `XROAD_TRUSTED_LOCAL_REPO`      | Add the repository named in `XROAD_REPO_URL_OVERRIDE` without GPG checks, for a local development repository only. The installer stops when that override is unset        | `true` or `false`                                                                                                                                                                                                                                                                                                                                                           | `false`                                                                                             | none                                             |
| `OPENBAO_MIRROR`                | URL of a mirror of the OpenBao package repository, used only when `OPENBAO_MIRROR_USER` and a token in `OPENBAO_MIRROR_TOKEN` or `/run/secrets/mirror_token` are also set | A URL                                                                                                                                                                                                                                                                                                                                                                       | the official repository, `https://pkgs.openbao.org/deb` or `https://pkgs.openbao.org/rpm/$basearch` | none                                             |
| `OPENBAO_MIRROR_USER`           | Username for the OpenBao mirror                                                                                                                                           | A string                                                                                                                                                                                                                                                                                                                                                                    | unset                                                                                               | none                                             |
| `XROAD_PROXY_MEM_SETTING`       | Java heap options for the proxy service                                                                                                                                   | `r` (recommended, computed from host memory), `d` (package default), or `"<min> <max>"`, for example `"512m 1g"`. From a key, `r` and `d` print the warning "Failed to apply proxy memory settings" on both families. On Ubuntu the package setup then applies them. On the RHEL family only the `"<min> <max>"` form takes effect, and `r` or `d` keep the package default | `r`                                                                                                 | Proxy memory                                     |
| `XROAD_MESSAGELOG_ENABLED`      | Whether the message log add-on is on                                                                                                                                      | `true` or `false`                                                                                                                                                                                                                                                                                                                                                           | `true`                                                                                              | Message log                                      |
| `XROAD_SKIP_REQUIREMENTS_CHECK` | Skip the system requirements check                                                                                                                                        | `true` or `false`                                                                                                                                                                                                                                                                                                                                                           | `false`                                                                                             | none, same effect as `--skip-requirements-check` |

The installer also reads `XROAD_REPO_URL_OVERRIDE`, which is not in the sample configuration file. It holds a complete repository line and replaces the base URL and the repository path: on Ubuntu the part after `deb`, such as `https://repo.example.org/xroad noble-current main`, and on the RHEL family a repository base URL.

**Sample: local database and local secret store.**

```bash
# /root/xroad-installer.conf
XROAD_ADMIN_USERNAME='xrd'
XROAD_ADMIN_PASSWORD='<CHANGE-ME-ADMIN-PASSWORD>'
XROAD_DB_TYPE=local
XROAD_DB_CONNECTION_HOST_PORT=
XROAD_DB_USER='postgres'
XROAD_DB_PASSWORD='<CHANGE-ME-DB-PASSWORD>'
XROAD_DB_LIBPQ_CONTENT=
XROAD_SECRET_STORE_TYPE=local
XROAD_TLS_HOSTNAME=ss1.example.org
XROAD_TLS_ALT_NAMES=IP:10.0.0.10,DNS:ss1.example.org
XROAD_DID_PORT=7183
XROAD_DSP_PORT=8183
XROAD_SS_PACKAGE=xroad-securityserver
XROAD_REPO_BASE_URL=
XROAD_REPO_GPG_KEY_URL=https://artifactory.niis.org/api/gpg/key/public
XROAD_REPO_MAIN=
XROAD_TRUSTED_LOCAL_REPO=false
OPENBAO_MIRROR=
OPENBAO_MIRROR_USER=
XROAD_PROXY_MEM_SETTING=r
XROAD_MESSAGELOG_ENABLED=true
XROAD_SKIP_REQUIREMENTS_CHECK=false
```

**Sample: remote database and remote secret store.**

```bash
# /root/xroad-installer.conf
XROAD_ADMIN_USERNAME='xrd'
XROAD_ADMIN_PASSWORD='<CHANGE-ME-ADMIN-PASSWORD>'
XROAD_DB_TYPE=remote
XROAD_DB_CONNECTION_HOST_PORT='db1.example.org:5432'
XROAD_DB_USER='postgres'
XROAD_DB_PASSWORD='<CHANGE-ME-DB-PASSWORD>'
XROAD_DB_LIBPQ_CONTENT='PGSSLMODE=verify-full
PGSSLROOTCERT=/etc/xroad/ca.pem'
XROAD_SECRET_STORE_TYPE=remote
XROAD_TLS_HOSTNAME=ss2.example.org
XROAD_TLS_ALT_NAMES=IP:10.0.0.20,DNS:ss2.example.org
XROAD_DID_PORT=7183
XROAD_DSP_PORT=8183
XROAD_SS_PACKAGE=xroad-securityserver
XROAD_REPO_BASE_URL=
XROAD_REPO_GPG_KEY_URL=https://artifactory.niis.org/api/gpg/key/public
XROAD_REPO_MAIN=
XROAD_TRUSTED_LOCAL_REPO=false
OPENBAO_MIRROR=
OPENBAO_MIRROR_USER=
XROAD_PROXY_MEM_SETTING=r
XROAD_MESSAGELOG_ENABLED=true
XROAD_SKIP_REQUIREMENTS_CHECK=false
```

With no terminal attached, this sample currently stops right after the database connection test succeeds, because the test's confirmation uses a message box that needs a terminal. This is a limitation of the installer script, not a configuration error.

The remote secret store is a stub in this installer version: setting `XROAD_SECRET_STORE_TYPE=remote` only prints a warning. There is no connection test and no further configuration key for it.

## 5 Migrating from the Manual Method

This section maps every step of the manual flow in [IG-SS-8](#Ref_IG-SS-8) to what the installer automates and what still needs your own action.

| Section                                                                                      | Automated by the installer                                                                                                                                                                                                                                     | Stays manual                                                                                                                                   |
|----------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| Section 2.1 of [IG-SS-8](#Ref_IG-SS-8), Prerequisites to installation                        | The requirements check reproduces this step.                                                                                                                                                                                                                   | Nothing.                                                                                                                                       |
| Section 2.2 of [IG-SS-8](#Ref_IG-SS-8), Reference data                                       | Nothing. This is a worksheet of values to collect before you start.                                                                                                                                                                                            | Collecting the values, then feeding them into the configuration file or the environment.                                                       |
| Section 2.3 of [IG-SS-8](#Ref_IG-SS-8), Requirements for the Security Server                 | The operating system and the CPU architecture are checked and stop the installer when unmet. RAM and disk space only warn.                                                                                                                                     | Opening the firewall for the server's ports, and creating a NAT record when the server has a private IP address. The installer checks neither. |
| Section 2.4 of [IG-SS-8](#Ref_IG-SS-8), Preparing the operating system                       | Fully automated: creates the `xroad` system user, sets the locale, creates the administrator account.                                                                                                                                                          | Nothing.                                                                                                                                       |
| Section 2.5 of [IG-SS-8](#Ref_IG-SS-8), Setup package repositories                           | Fully automated: adds the X-Road and OpenBao repositories and their GPG keys.                                                                                                                                                                                  | Nothing.                                                                                                                                       |
| Section 2.6 of [IG-SS-8](#Ref_IG-SS-8), Security Server installation                         | Automated end to end. On Ubuntu, the collected answers preseed the package's `debconf` prompts. On the RHEL family, which has no `debconf`, the installer writes the TLS identity and the DID and DSP ports instead, through the package's own helper scripts. | The three sub-steps below.                                                                                                                     |
| Section 2.6.1 of [IG-SS-8](#Ref_IG-SS-8), Provisioning TLS certificates                      | Supplies the TLS hostname and alternative names. The certificates themselves are issued at the first start by the secret store's PKI engine.                                                                                                                   | Nothing.                                                                                                                                       |
| Section 2.6.2 of [IG-SS-8](#Ref_IG-SS-8), Country profile                                    | Installs the chosen country package.                                                                                                                                                                                                                           | Choosing which country profile fits your instance, based on data the installer does not have.                                                  |
| Section 2.6.3 of [IG-SS-8](#Ref_IG-SS-8), DID and DSP ports                                  | Fully automated on a first installation.                                                                                                                                                                                                                       | Nothing, except see [High Availability](#7-high-availability) for secondary nodes.                                                             |
| Section 2.7 of [IG-SS-8](#Ref_IG-SS-8), Post-installation checks                             | Nothing.                                                                                                                                                                                                                                                       | Everything. Run the checks yourself after the installer finishes.                                                                              |
| Section 2.8 of [IG-SS-8](#Ref_IG-SS-8), Installing the support for environmental monitoring  | Nothing directly. The monitoring package is a dependency and is installed either way.                                                                                                                                                                          | Nothing.                                                                                                                                       |
| Section 2.9 of [IG-SS-8](#Ref_IG-SS-8), Installing an external operational monitoring daemon | Nothing, out of the installer's scope.                                                                                                                                                                                                                         | Everything in that section.                                                                                                                    |

**Describing an existing server as a configuration file.** To capture a server's current choices, for an unattended installation of a replacement host or for documentation, read them back from the host:

* `XROAD_ADMIN_USERNAME`: the administrator account, from `getent passwd`.
* `XROAD_DB_TYPE` and `XROAD_DB_CONNECTION_HOST_PORT`: the host and port in the `xroad.db.serverconf.hibernate.connection.url` row of `/etc/xroad/db.properties`. The deciding rule is whether `postgres.connection.password` is set in `/etc/xroad.properties`, or in `/etc/xroad/xroad.properties` when that file exists: set means remote, unset means local. `127.0.0.1:5432` in the connection URL usually means a local database, but a remote database reached through a local tunnel shows the same address.
* `XROAD_TLS_HOSTNAME` and `XROAD_TLS_ALT_NAMES`: from the installed TLS certificate.
* `XROAD_PROXY_MEM_SETTING`: the `-Xms` and `-Xmx` values in `/etc/xroad/services/local.properties`, as a `"<min> <max>"` pair.
* `XROAD_MESSAGELOG_ENABLED`: `/usr/share/xroad/scripts/db_property.sh get xroad.proxy.message-log.enabled`. No row means the message log is on.
* `XROAD_DID_PORT` and `XROAD_DSP_PORT`: the same script with the keys `xroad.dsp.did-port` and `xroad.dsp.dsp-port`. No row means the default (see section 2.6.3 of [IG-SS-8](#Ref_IG-SS-8)). The installer reads the port keys on a first installation only, and ignores them on a host where the Security Server is already installed.

**Upgrading instead of migrating.** Moving an X-Road 7.8 installation to X-Road 8 is not a migration from the manual method: it is a version upgrade, run by a different script, `xroad-upgrade.sh` (see [IG-SS-8-UPGRADE](#Ref_IG-SS-8-UPGRADE)).

## 6 Logs and Troubleshooting

**Log file.** The installer writes a timestamped log file, `xroad-installer-<timestamp>.log`, in the directory it was started from. On a direct run of `xroad-installer.sh`, set `XROAD_INSTALLER_LOG_FILE` to write it to a different path instead. The bootstrap sets that variable itself, so the log always lands in the directory the one-liner was started from. The installer masks the database password wherever it appears in the log, and never writes the administrator password to it.

| Failure                                               | What you see                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | Recovery                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
|-------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Not run as root                                       | "This script must be run as root".                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | Run the installer with `sudo`, as in [Get the Installer](#2-get-the-installer).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Command line or configuration file error              | An unknown option, "Configuration file not found" for a missing `--config-file` path, or a file the installer cannot read.                                                                                                                                                                                                                                                                                                                                                                                                                                                                               | Fix the command line or the configuration file, giving the file as an absolute path, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| Invalid configuration value                           | "Invalid DID port" or "Invalid DSP port" for a port outside 1024-65535, "The DID port and the DSP port must be different", or "Invalid value for XROAD_MESSAGELOG_ENABLED".                                                                                                                                                                                                                                                                                                                                                                                                                              | Correct the value in the configuration file, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Unset key without a terminal                          | An unset key opens its interactive question, which fails with no terminal. For a text question the installer stops with "Installation cancelled by user." or "User selection cancelled." and exits with status 0, so a configuration management tool reports success. Check the log for the success summary. For a choice question it stops with a non-zero status and no message of its own, and the log ends at that question. For a yes/no question it resolves to No with no error, and the log shows only the chosen value. An unset `XROAD_MESSAGELOG_ENABLED` turns the message log off this way. | Set the key (see [Unattended Installation](#4-unattended-installation)), then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Unsupported operating system, version or architecture | The installer reports an unsupported platform and stops before changing anything.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | Run on a platform and version listed in [Get the Installer](#2-get-the-installer), or pass `--skip-requirements-check` to continue without support.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| RHEL family missing the required Java version         | The installer reports that Java 25 is not the default `java` and stops.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | Install and select Java 25 as described in [Get the Installer](#2-get-the-installer), then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Repository setup failed                               | The installer cannot add or refresh the X-Road or OpenBao package repository, or reports "XROAD_TRUSTED_LOCAL_REPO=true requires XROAD_REPO_URL_OVERRIDE to be set".                                                                                                                                                                                                                                                                                                                                                                                                                                     | Check network access to the configured repository and GPG key URLs, correct `XROAD_REPO_BASE_URL`, `XROAD_REPO_MAIN`, `XROAD_REPO_GPG_KEY_URL` or `XROAD_REPO_URL_OVERRIDE` if set, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| Prerequisite package, locale or EPEL install failed   | The installer cannot install a prerequisite package, the system locale, or, on the RHEL family, the EPEL repository.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Resolve the package manager's own error, for example a network or mirror problem, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Admin user creation failed                            | The installer cannot create the administrator account, including for the reserved username `xroad`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | Choose a different, valid username, or resolve the underlying operating-system error, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Remote database connection or version failed          | The installer cannot verify the remote database: the connection test failed and, without a terminal, "Installation cancelled due to database connection failure.", or the PostgreSQL version check failed.                                                                                                                                                                                                                                                                                                                                                                                               | Check the host, port, credentials and that PostgreSQL 15 or later is installed and reachable, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Local database on the RHEL family failed              | "Failed to install local database packages", or "PostgreSQL <version> is not supported. Minimum required version is 15." when the operating system's default PostgreSQL stream is older.                                                                                                                                                                                                                                                                                                                                                                                                                 | Resolve the package manager's error, or enable a PostgreSQL 15 or later module stream with `dnf module enable postgresql:15`, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Security Server package install failed                | The installer reports that the package manager failed to install the Security Server package or a dependency.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | Resolve the package manager's own error, for example a repository, disk space or dependency conflict, then re-run.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Post-install configuration step failed                | The installer cannot write the TLS identity, the DID or DSP port configuration, or the message log setting to the configuration database after the package install.                                                                                                                                                                                                                                                                                                                                                                                                                                      | Check the configuration database connection and the step's error in the log, fix the cause, then re-run. A re-run always redoes the message log setting. On the RHEL family only, a re-run does not redo the TLS identity rows or the DID and DSP port rows, and still reports success: write them by hand with `sudo /usr/share/xroad/scripts/write_tls_config.sh set proxy <hostname> <alt-names> --yes` and the same for `proxy-ui-api` (alternative names in the form `IP:1.2.3.4,DNS:servername`), and with `sudo /usr/share/xroad/scripts/db_property.sh set xroad.dsp.did-port <port> --yes` and `xroad.dsp.dsp-port <port> --yes`, then restart `xroad-proxy`, `xroad-ds-identity-hub`, `xroad-ds-control-plane` and `xroad-proxy-ui-api`. |
| Proxy service failed to start                         | The installer exits with a non-zero status and no error line of its own, after "Starting X-Road Security Server..." on the RHEL family, or on Ubuntu after the message log step when the message log is off. The success summary is not printed.                                                                                                                                                                                                                                                                                                                                                         | Run `systemctl status xroad-proxy` and `journalctl -u xroad-proxy`, fix the cause, then start the service with `systemctl start xroad-proxy`. The packages are installed, so a re-run is not needed.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Installer archive incomplete                          | The installer reports that a required task or library script is missing from the extracted archive, and exits rather than continuing with a partial installer.                                                                                                                                                                                                                                                                                                                                                                                                                                           | Re-run the bootstrap one-liner from [Get the Installer](#2-get-the-installer) to get a fresh, complete archive.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |

**Warnings that do not stop the installer.** These conditions are reported but never stop the run, so they have no row above:

* Less than 4864 MiB of RAM, or less than 3 GiB of free disk space, only warns, without stopping the installer.
* A remote secret store (`XROAD_SECRET_STORE_TYPE=remote`) only prints a warning that it is not fully implemented yet. There is no connection test.

**After the install.** For the state of the Security Server's services once the installer has finished, see section 2.7 of [IG-SS-8](#Ref_IG-SS-8).

## 7 High Availability

A Security Server cluster needs an external load balancer. See the External Load Balancer Installation Guide [IG-XLB](#Ref_IG-XLB).

Section 2.6.3 of [IG-SS-8](#Ref_IG-SS-8) documents the switches for a secondary node, in its "Secondary nodes" paragraph.
