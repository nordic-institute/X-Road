# Security Server Installer Guide <!-- omit in toc -->

**X-ROAD 8**

Version: 1.0
Doc. ID: IG-SS-8-INSTALLER

---

## Version history <!-- omit in toc -->

| Date       | Version | Description     | Author      |
|------------|---------|-----------------|-------------|
| 07.12.2026 | 1.0     | Initial version | X-Road team |

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## Table of Contents <!-- omit in toc -->

- [License](#license)
- [Introduction](#introduction)
  - [Target audience](#target-audience)
  - [Terms and abbreviations](#terms-and-abbreviations)
- [References](#references)
- [Get the installer](#get-the-installer)
- [Interactive installation](#interactive-installation)
- [Unattended installation](#unattended-installation)
- [Migrating from the manual method](#migrating-from-the-manual-method)
- [Logs and troubleshooting](#logs-and-troubleshooting)
- [High availability](#high-availability)

## Introduction

### Target audience

This guide is for Security Server system administrators who install X-Road software with the installer script. It assumes a moderate knowledge of Linux server management, computer networks, and the X-Road working principles. For the manual package installation steps, see the Security Server Installation Guide, under [References](#references).

### Terms and abbreviations

See X-Road terms and abbreviations documentation ([TA-TERMS](../terms_x-road_docs.md)).

## References

1. [Security Server Installation Guide for Ubuntu](ig-ss_x-road_v8_security_server_installation_guide.md)
2. [Security Server Upgrade Guide: X-Road 7.8 to X-Road 8](ig-ss_x-road_v8_security_server_upgrade_guide.md)
3. [X-Road Terms and Abbreviations](../terms_x-road_docs.md)

## Get the installer

The installer supports the following platforms, on the x86-64 architecture only:

* Ubuntu Server 24.04 and 26.04 LTS.
* RHEL, Rocky Linux, AlmaLinux and Oracle Linux, versions 9.x and 10.x.

The requirements check runs before the installer changes anything. A host outside this list stops the installer. On the RHEL family, the installer also requires Java 25 as the default `java` version; a host without it stops. Install it with `sudo dnf install jre-25-headless` and select it with `alternatives --config java`. The option `--skip-requirements-check` skips the whole check; the installer then continues on any Debian or RHEL family version and any architecture, without support.

This guide documents the installer scripts published under `0.0.1-beta`. Download and run the bootstrap script as root:

```bash
sudo bash -c "$(curl -sSfL https://artifactory.niis.org/xroad-scripts/0.0.1-beta/get-xroad.sh)"
```

The bootstrap script downloads the installer archive `xroad-installer.tar.gz` from the NIIS Artifactory, extracts it to a temporary directory, and runs `xroad-installer.sh` from there. Command-line arguments added after the quoted script pass through to the installer, for example `-- --skip-requirements-check`.

The archive also holds the library and task scripts the installer uses (`lib/`, `tasks/`), a sample configuration file (`xroad-installer.conf.sample`), and the upgrade wizard `xroad-upgrade.sh` with its own sample configuration file. The upgrade wizard upgrades an existing X-Road 7.8 installation; it is covered by the Security Server Upgrade Guide, under [References](#references), not by this guide.

Command-line options, as printed by `--help`:

```
--skip-requirements-check   Skip system requirements check
--config-file FILE          Path to a configuration file containing installation settings
-h, --help                  Show this help message
```

A key that is not set in the configuration file is asked for interactively. For `--config-file`, see [Unattended installation](#unattended-installation).

## Interactive installation

Run the installer as root, without `--config-file`. It asks the following questions, in order. A yes/no question defaults to yes, and a menu defaults to its first entry, unless the entry below says otherwise.

**Requirements check.** Unless started with `--skip-requirements-check`, the installer checks memory, disk space, the operating system and the CPU architecture.

- Allowed answers: none; this step only reports.
- Default: not applicable.
- Effect: an unsupported operating system or CPU architecture stops the installer. Less than 4864 MiB of RAM (95 % of the 5 GiB minimum), or less than 3 GiB of free disk space, only warns; the installer continues. On the RHEL family, a missing Java 25 default also stops the installer.

**Administrator username and password.** The account used to sign in to the Security Server user interface.

- Allowed answers: any username except `xroad`, which the installer reserves and re-prompts for; then a password with confirmation.
- Default: username `xrd`.
- Effect: creates the administrator account.

**Database, local or remote.**

- Allowed answers: `local` or `remote`. A remote database also asks for the host and port, the superuser name and the superuser password. Then, only when the file `/etc/xroad/db_libpq.env` is absent, a yes/no question offers custom libpq connection properties, for example for TLS. A yes answer opens a multi-line input, one property per line such as `PGSSLMODE=verify-full`, ended by an empty line.
- Default: local; superuser name `postgres`; the libpq yes/no question defaults to yes, and an empty first line ends the input with no properties.
- Effect: a remote answer runs a connectivity test with `psql`. On success, the installer checks the PostgreSQL version, and a version below 15 stops the installer; then it shows a confirmation. On failure, it asks whether to continue anyway; a missing `psql` command only warns. A remote answer also installs the `xroad-database-remote` package, writes the superuser credentials to `/etc/xroad.properties`, and writes the libpq properties to `/etc/xroad/db_libpq.env`. On the RHEL family, a local answer installs `postgresql-server` and `postgresql-contrib` and stops when the installed PostgreSQL is below version 15; a remote answer also installs `postgresql-contrib`. The answer sets where the Security Server stores its configuration data.

**Secret store, local or remote.**

- Allowed answers: `local` or `remote`.
- Default: local.
- Effect: none on the host in this installer version. The local secret store package (OpenBao) is a dependency of the Security Server package and is installed with either answer. A remote answer only prints a warning. Unlike the database question, it does not ask for connection details and does not test a connection.

**TLS hostname and alternative names.** The Subject Common Name and Subject Alternative Name of the self-signed TLS certificate used for the user interface, the management REST API and the information system access point.

- Allowed answers: a Common Name in the form `server.domain.tld`, and a comma-separated list of alternative names in the form `IP:1.2.3.4,DNS:servername`.
- Default: the Common Name defaults to the output of `hostname -f`, or the short hostname when the full name is longer than 64 characters. The alternative names default to the host's global-scope IP addresses plus its long and short hostname.
- Effect: sets the certificate fields used for these connections.

**DID and DSP ports, first installation only.** The decentralized identifier (DID) port and the Dataspace Protocol (DSP) port.

- Allowed answers: two port numbers, 1024-65535, that differ from each other.
- Default: 7183 for the DID port and 8183 for the DSP port.
- Effect: skipped on a secondary node, on a host without systemd, when `XROAD_IGNORE_DATABASE_SETUP` is set, or when the Security Server is already installed. Cancelling the question, or running without a terminal, keeps the defaults.

**Package variant.** Installs a country profile instead of the base package.

- Allowed answers, RHEL family: the base package, or one of 3 country profiles (`-fi`, `-is`, `-fo`).
- Allowed answers, Ubuntu: the same 4 options, plus `-ee`.
- Default: the base package, with no country profile.
- Effect: installs the country package `xroad-securityserver-<cc>` instead of the base package `xroad-securityserver`. A country profile sets country-specific defaults for system parameters.

**Proxy memory.** The Java heap options for the proxy service.

- Allowed answers: `r` (recommended, computed from the host's total memory), `d` (the package default), or `custom`. A `custom` answer opens an input box for a pair `<min> <max>`, such as `512m 1g`.
- Default: `r`; the custom input box defaults to `512m 1g`.
- Effect: sets `-Xms` and `-Xmx` for the proxy service in `/etc/xroad/services/local.properties`.

**Message log.** Whether the message log add-on is on or off.

- Allowed answers: on or off.
- Default: on.
- Effect: turns the message log add-on on or off for the Security Server.

**Start the Security Server now, RHEL family only.** Asked after the package installation, as the last question.

- Allowed answers: yes or no.
- Default: yes.
- Effect: a yes answer runs `systemctl start xroad-proxy`, which starts the proxy service and the services it depends on. A no answer leaves them stopped, for the operator to start later with the same command.

After the message log question, the installer installs the chosen package, passes the TLS Common Name and alternative names to the package setup, writes the DID and DSP ports to the configuration database, applies the message log setting, and, on Ubuntu, starts the services. On the RHEL family, the installer then asks the start question above, and the services start only on a yes answer.

On success, the installer prints the administrator username, the installed package, the message log setting, the log file path, and the user interface address `https://<TLS hostname>:4000/`. On failure, the installer logs the error, names the step that failed, and exits with a non-zero status. Both outcomes are recorded in the timestamped log file, `xroad-installer-<timestamp>.log`, written in the directory where the installer was started. The full treatment of this log file is in [Logs and troubleshooting](#logs-and-troubleshooting).

## Unattended installation

_To be written._

## Migrating from the manual method

_To be written._

## Logs and troubleshooting

_To be written._

## High availability

_To be written._
