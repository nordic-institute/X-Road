# Security Server Upgrade Guide: X-Road 7.8 to X-Road 8 <!-- omit in toc -->

**X-ROAD 8**

Version: 1.16
Doc. ID: IG-SS-8-UPGRADE

---

## Version history <!-- omit in toc -->

| Date       | Version | Description                                                                                                         | Author             |
|------------|---------|---------------------------------------------------------------------------------------------------------------------|--------------------|
| 19.05.2026 | 1.0     | Initial version                                                                                                     | Egidijus Milierius |
| 06.07.2026 | 1.1     | Added missing information regarding auxiliary-service, reformatting tables                                          | Marc David         |
| 19.10.2026 | 1.2     | Added the operational monitoring changes: settings migration, add-on flag, op-monitor package upgrade and TLS files | Eneli Reimets      |
| 17.11.2026 | 1.3     | Country package settings edits, combined package upgrade command, batch signing prompt for country profiles         | Ričardas Bučiūnas  |
| 18.11.2026 | 1.4     | Added the DID and DSP port choice in the upgrade wizard                                                             | Justas Samuolis    |
| 27.11.2026 | 1.5     | Update supported Ubuntu versions                                                                                    | Petteri Kivimäki   |
| 23.11.2026 | 1.6     | Added the chapter [Upgrading External Operational Monitoring Daemon Host](#upgrading-external-operational-monitoring-daemon-host) | Eneli Reimets      |
| 30.11.2026 | 1.7     | Added the note on member DID publication                                   | Justas Samuolis    |
| 02.12.2026 | 1.8     | Preflight, resume, PIN migration and cleanup behaviour, memory, disk and port prerequisites, dataspace post-upgrade steps, identity hub host, dataspace TLS certificate and ACME challenge port, rollback, log files, release-neutral wording, identity hub host and PostgreSQL host rules, migration-CLI jar download and check on every resume | Andres Rosenthal   |
| 08.12.2026 | 1.9     | Meaning of the credential status values `PENDING` and `ERROR`: retries without an attempt limit | Justas Samuolis    |
| 08.12.2026 | 1.10    | Added the appendix [X-Road 8 artifact names](#x-road-8-artifact-names); the Registry Proxy unit name in the unit lists | Egidijus Milierius |
| 11.12.2026 | 1.11    | Corrected step 2 of the dataspace post-upgrade steps: the registered address is the identity hub host, and the Security Server itself calls the Security Token Service; added the unusable registered address as a cause of the `UNKNOWN` host status | Andres Rosenthal   |
| 14.12.2026 | 1.12    | Corrected the appendix [X-Road 8 artifact names](#x-road-8-artifact-names): the upgrade on Debian and on Red Hat, and the command `xroad-registry-proxy` | Egidijus Milierius |
| 16.12.2026 | 1.13    | Download addresses of the 8.0.0-rc1 upgrade wizard and migration-CLI jar; removed the notes on the beta jar | Eneli Reimets      |
| 17.12.2026 | 1.14    | PostgreSQL client 15 or newer for a remote database: on RHEL 9 enable the `postgresql:16` module stream before the upgrade, new preflight check, master user prerequisite for a remote database | Eneli Reimets      |
| 17.12.2026 | 1.15    | Added the database master user and Ubuntu database host answer preflight checks and their manual and failure-table entries | Eneli Reimets      |
| 21.12.2026 | 1.16    | The Security Server log files are named after the services: troubleshooting and the log file rows in the appendix [X-Road 8 artifact names](#x-road-8-artifact-names) | Justas Samuolis    |

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## Table of Contents <!-- omit in toc -->

- [License](#license)
- [Overview](#overview)
  - [What this guide covers](#what-this-guide-covers)
  - [What this guide does not cover](#what-this-guide-does-not-cover)
  - [Disclaimer](#disclaimer)
- [Prerequisites](#prerequisites)
- [Before you start](#before-you-start)
- [Upgrade with the wizard](#upgrade-with-the-wizard)
  - [Get the wizard](#get-the-wizard)
  - [Interactive mode](#interactive-mode)
  - [Unattended mode (env vars)](#unattended-mode-env-vars)
  - [Unattended mode (config file)](#unattended-mode-config-file)
  - [What the wizard does](#what-the-wizard-does)
  - [Preflight](#preflight)
  - [Migration-CLI sub-steps](#migration-cli-sub-steps)
  - [Edits in the country package settings file](#edits-in-the-country-package-settings-file)
  - [Operational monitoring](#operational-monitoring)
  - [Operator choices](#operator-choices)
  - [Secrets in unattended mode](#secrets-in-unattended-mode)
  - [Resuming after a failed run](#resuming-after-a-failed-run)
  - [Cleanup](#cleanup)
- [Manual upgrade procedure](#manual-upgrade-procedure)
- [Post-upgrade verification](#post-upgrade-verification)
- [Post-upgrade Dataspace](#post-upgrade-dataspace)
- [Rollback](#rollback)
- [Upgrading External Operational Monitoring Daemon Host](#upgrading-external-operational-monitoring-daemon-host)
- [Troubleshooting](#troubleshooting)
- [X-Road 8 artifact names](#x-road-8-artifact-names)
- [References](#references)

## Overview

This guide walks you through upgrading an existing X-Road 7.8 Security Server to X-Road 8 using the official upgrade wizard (`xroad-upgrade.sh`). It also documents the equivalent manual procedure for situations where the wizard cannot be used, and provides rollback guidance.

### What this guide covers

- Single Security Server instances installed from native packages (DEB on Ubuntu, RPM on RHEL)
- Both interactive (whiptail) and unattended (env-var / config-file) execution modes
- Step-by-step manual procedure as an alternative to the wizard
- Post-upgrade verification
- Rollback options
- Upgrading an external operational monitoring daemon host, see [Upgrading External Operational Monitoring Daemon Host](#upgrading-external-operational-monitoring-daemon-host)

### What this guide does not cover

- **Central Server upgrades** — see [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md)
- **Security Server cluster upgrades** — see chapter 7 "Upgrading a clustered X-Road Security Server installation" of the [External Load Balancer Installation Guide](LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md#7-upgrading-a-clustered-x-road-security-server-installation). Native Security Server clusters are not supported in this release. The chapter describes a workaround procedure. A cluster is upgraded in two phases. First, upgrade every node to X-Road 8, primary first. The nodes keep the X-Road 7 layout. Then move the nodes one by one to the shared database and OpenBao.
- **Container or Kubernetes deployments** — not covered by this guide
- Upgrade from X-Road versions older than 7.8.x — must first be brought to 7.8.x

### Disclaimer

This document applies to the X-Road 8 pre-release packages. Pre-release software may behave differently from the final X-Road 8.0 release.

## Prerequisites

Before starting, confirm the following on the Security Server:

| Requirement              | Notes                                                                                                                                                                                                                                          |
|--------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Operating system         | Ubuntu Server 24.04 / 26.04 LTS, or RHEL 9 / 10. A 7.8 host on Ubuntu 22.04 is not supported: upgrade the operating system to 24.04 first (X-Road 7.8 supports 24.04), check that X-Road 7.8 and PostgreSQL 15 or newer work, and then run the wizard.|
| Current X-Road version   | 7.8.x (any patch level). Earlier versions must first be upgraded to 7.8.x.                                                                                                                                                                     |
| PostgreSQL major version | 15 or newer. The wizard verifies this automatically. |
| PostgreSQL client on RHEL 9 | Only for a host with a remote database (`xroad-database-remote`). The package must be version 15 or newer, and the default `postgresql` client package of RHEL 9 is version 13. Before the upgrade, enable the module stream: `sudo dnf module enable postgresql:16`. The wizard does not enable it, and the preflight stops when the client is missing, see [Preflight](#preflight). On RHEL 10 and Ubuntu the default client is new enough. |
| Master user for a remote database | Only for a host with a remote database. The upgrade creates the databases `openbao`, `ds-control-plane` and `ds-identity-hub` with the master user. The file `/etc/xroad/xroad.properties`, or `/etc/xroad.properties` when the first one does not exist, must contain `postgres.connection.user` and `postgres.connection.password`. If you removed them after the X-Road 7 installation, add them back before the upgrade. The preflight stops when the password is missing, see [Preflight](#preflight). |
| Memory                   | At least 5 GiB of RAM. A 5 GiB virtual machine passes, because the check allows for the memory the kernel reserves. X-Road 8 runs more services than 7.8, and on a smaller host the kernel can stop services after the upgrade.                |
| Disk space               | At least 3072 MiB free on `/` and on `/var`.                                                                                                                                                                                                   |
| Network reachability     | Outbound HTTPS to `https://artifactory.niis.org` (X-Road 8 packages, GPG key, migration CLI, bootstrap script) and `https://pkgs.openbao.org` (OpenBao packages).                                                                              |
| Root / sudo access       | Required for all steps                                                                                                                                                                                                                         |
| Backup                   | A current backup of the Security Server (configuration, databases, signer keys) is **strongly recommended** — see [Before you start](#before-you-start). The wizard also creates an automatic `/etc/xroad` snapshot before any on-disk change. |

Verify your current X-Road version:

```bash
# Ubuntu / Debian
dpkg-query -W -f='${Version}\n' xroad-proxy

# RHEL
rpm -q --queryformat '%{VERSION}\n' xroad-proxy
```

The output must begin with `7.8.`.

If this Security Server uses an external operational monitoring daemon host, first do step 1 of [Upgrading from X-Road 7](#upgrading-from-x-road-7), then start the wizard.

**Network ports.** Open the ports below on the firewall, as in the reference data of the [Security Server Installation Guide](ig-ss_x-road_v8_security_server_installation_guide.md#22-reference-data). X-Road 7.8 hosts already allow most of them. The dataspace ports are new: 7183, 7184, 7185 and 8183 for inbound connections, and 7183, 7184, 7185, 8183, 6183, 6185 and 6187 for outbound connections.

| Direction | Ports | Purpose |
|-----------|-------|---------|
| In, from the external network | TCP 80 | Incoming ACME challenge requests from ACME servers |
| In, from the external network | TCP 5500 | Message exchange between Security Servers |
| In, from the external network | TCP 5577 | Querying of OCSP responses between Security Servers |
| In, from the external network | TCP 7183 | DID documents, fetched by the Central Server and by other Security Servers. Default; chosen by the wizard, see [Operator choices](#operator-choices) |
| In, from the external network | TCP 7184 | Security Token Service, called by the Security Server itself through its public hostname |
| In, from the external network | TCP 7185 | Credentials API, called by other Security Servers to verify membership credentials and by the Central Server to deliver issued credentials |
| In, from the external network | TCP 8183 | Dataspace Protocol messages from other Security Servers. Default; chosen by the wizard, see [Operator choices](#operator-choices) |
| Out, to the external network | TCP 5500 | Message exchange between Security Servers |
| Out, to the external network | TCP 5577 | Querying of OCSP responses between Security Servers |
| Out, to the external network | TCP 7183, 7185, 8183 | DID documents, credentials API and Dataspace Protocol messages of other Security Servers (defaults shown) |
| Out, to the external network | TCP 7184 | Security Token Service of the Security Server itself, reached through its public hostname |
| Out, to the external network | TCP 4001 | Authentication certificate registration requests to the Central Server |
| Out, to the external network | TCP 80, 443 | Downloading global configuration from the Central Server |
| Out, to the external network | TCP 6183, 6185, 6187 | Issuer Service of the Central Server: issuer DID document, membership credential requests and credential status lists |
| Out, to the external network | TCP 80, 443 | Most common OCSP and time-stamping services |
| Out, to the external network | TCP 80, 443 | Communication with ACME servers |
| Out, to the external network | TCP 587 | Communication with mail servers |
| In, from the internal network | TCP 4000 | User interface and management REST API. Must not be accessible from the internet |
| In, from the internal network | TCP 8080, 8443 | Information system access points. Must not be accessible from the external network without strong authentication |
| In, from the internal network | TCP *other* | Health check interface for monitoring systems. Disabled by default; the default port is 5588 when it is enabled |
| Out, to the internal network | TCP 80, 443, *other* | Producer information system endpoints |
| Out, to the internal network | TCP 2081 | gRPC connection to the operational data monitoring daemon, only when the daemon runs on another host |

The Central Server fetches the DID documents on the DID port, so the DID port must accept connections from the Central Server and from other Security Servers. When the wizard stores a DID or DSP port that differs from its default, change the firewall rules to match.

**Wizard preflight limits.** The wizard checks the disk, V8 repository, PostgreSQL client, database master user, memory, PostgreSQL and operating system before it changes anything (see [What the wizard does](#what-the-wizard-does)). Two limits matter for the prerequisites:
- The GPG key check uses plain `curl` on both operating systems, and so does the package index check on Ubuntu. `curl` does not read the `apt` or `dnf` proxy settings. On RHEL the package index check runs `dnf repoquery`, which uses the `dnf` proxy settings. On a host that reaches the repository only through an `apt` or `dnf` proxy, the key check (and on Ubuntu also the index check) reports a problem even though the package download would work.
- The PostgreSQL check connects to the `serverconf` database with the user name and password of the V7-format `/etc/xroad/db.properties`, and it reads `/etc/xroad/db_libpq.env` as the services do: `PGHOST` and `PGPORT` there win over the host and port of the JDBC URL. The `crudini` tool and the `psql` client must be installed. When the JDBC URL lists several hosts, the check uses the first host and its port, as the X-Road packages do. Step 9 needs the same connection after the services stop, so the wizard blocks early when PostgreSQL cannot be reached.

## Before you start

1. **Take a full backup.** The upgrade migrates configuration and signer state in place. A pre-upgrade backup is your safety net. Use the standard Security Server backup tooling (see the [Security Server User Guide](#references)) and copy the archive off the host. The wizard additionally writes a timestamped `xroad-pre-v8-backup-*.tar.gz` to `/var/lib/xroad/` before mutating any files, but that snapshot only covers `/etc/xroad` — your full backup also covers the databases and message log.

2. **Notify users and pause inbound traffic.** Services will be stopped for the duration of the upgrade.

3. **Take a host snapshot if possible** (LXD, hypervisor snapshot, cloud-provider snapshot). This is the cleanest rollback path — see [Rollback](#rollback).

4. **Decide on execution mode** — interactive for hands-on upgrades, unattended for Ansible or automated runs.

5. **Have these values ready** (you will pass them to the wizard):
   - `XROAD_MIGRATION_CLI_URL` — URL to `migration-cli.jar`. The release sets the default, so set this value only to override it. If you build the jar yourself, build it from the same commit as the X-Road 8 packages: run `./gradlew :tool:migration-cli:shadowJar` in the `src/` directory of the X-Road source tree and publish the jar from `src/tool/migration-cli/build/libs/` where the Security Server can download it. Publish the checksum file next to the jar, at the same URL followed by `.sha256` (`<URL>.sha256`): step 2 downloads it and stops when it is missing or does not match the jar. Create it with `sha256sum migration-cli.jar > migration-cli.jar.sha256`.
   - `XROAD_REPO_BASE_URL` — base URL of the X-Road 8 package repository (default: `https://artifactory.niis.org`).
   - `XROAD_REPO_MAIN` — repository name for your distribution. Defaults: `xroad8-snapshot-deb` on Ubuntu, `xroad8-snapshot-rpm` on RHEL. On RHEL the wizard adds `/rhel/<major>/current` to the repository name.
   - `OPENBAO_MIRROR` and `OPENBAO_MIRROR_USER` — only if you use a private OpenBao mirror; leave empty for the official `pkgs.openbao.org`.

## Upgrade with the wizard

### Get the wizard

The recommended way to run the wizard on a host with internet access is the one-liner bootstrap:

```bash
sudo bash -c "$(curl -sSfL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/upgrade-xroad.sh)"
```

The bootstrap downloads `xroad-installer.tar.gz`, extracts it to a temporary directory, and invokes `xroad-upgrade.sh` from there. The wizard writes its log file `xroad-upgrade-<timestamp>.log` into the current directory. To pass arguments, add `-- <args>` after the quoted script, as in the unattended example below; the `--` becomes the shell's `$0` and is not forwarded. For example, add `-- --config-file /path/to/xroad-upgrade.conf` to run unattended (see [Unattended mode (config file)](#unattended-mode-config-file)).

**Offline / air-gapped alternative.** Download the installer tarball on a host with network access and copy it to the target Security Server:

```bash
curl -fsSLO https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/xroad-installer.tar.gz
sudo tar -xzf xroad-installer.tar.gz -C /opt/
sudo bash /opt/xroad-installer/xroad-upgrade.sh
```

The wizard expects the bundled helper scripts under `lib/` and the migration task scripts under `tasks/migration/`, relative to the extracted directory.

### Interactive mode

Run the wizard as root. It prompts for confirmation at the version gate, before each migration CLI sub-step, for the soft token PIN, for the two operator choices (batch signing, strict identifier checks), and for the DID and DSP ports. The wizard does not ask about batch signing when the country profile already enables it, see [Operator choices](#operator-choices).

```bash
sudo bash /opt/xroad-installer/xroad-upgrade.sh
```

To pre-set values for non-interactive parameters, export them before invocation. Set `XROAD_MIGRATION_CLI_URL` only to override the default of the release:

```bash
sudo XROAD_REPO_BASE_URL='https://artifactory.niis.org' \
     XROAD_REPO_MAIN='xroad8-snapshot-deb' \
     bash /opt/xroad-installer/xroad-upgrade.sh
```

### Unattended mode (env vars)

Set `XROAD_UPGRADE_UNATTENDED=true`. The wizard automatically sets `XROAD_UPGRADE_CONFIRMED=yes` and `XROAD_MIGRATION_UNATTENDED=true`, suppressing all whiptail dialogs.

```bash
sudo XROAD_UPGRADE_UNATTENDED=true \
     XROAD_REPO_BASE_URL='https://artifactory.niis.org' \
     XROAD_REPO_MAIN='xroad8-snapshot-deb' \
     XROAD_MIGRATION_SOFTTOKEN_PIN='<pin>' \
     bash /opt/xroad-installer/xroad-upgrade.sh
```

See [Secrets in unattended mode](#secrets-in-unattended-mode) for the PIN and keystore password handling.

### Unattended mode (config file)

Place a configuration file with the same variables and pass it via `--config-file`. Automation frameworks (Ansible, Salt, Puppet, etc.) should invoke the wizard with `XROAD_UPGRADE_UNATTENDED=true` and a `--config-file` — there is no separate automation path.

```bash
# /etc/xroad/xroad-upgrade.conf
XROAD_UPGRADE_UNATTENDED=true
# Set only to override the migration-cli.jar URL of the release
#XROAD_MIGRATION_CLI_URL=
XROAD_REPO_BASE_URL=https://artifactory.niis.org
XROAD_REPO_MAIN=xroad8-snapshot-deb
XROAD_REPO_GPG_KEY_URL=
# Optional: override the full repo URL (overrides XROAD_REPO_BASE_URL + XROAD_REPO_MAIN)
XROAD_REPO_URL_OVERRIDE=
OPENBAO_MIRROR=
OPENBAO_MIRROR_USER=
XROAD_SS_PACKAGE=xroad-connector
# Delete obsolete V7 config files after a successful upgrade. Empty means "ask"
# (interactive) or "yes" (unattended). Set to "no" to keep them for review.
XROAD_DELETE_OBSOLETE_FILES=
# DID port and DSP port, 1024-65535, different from each other. A port that is not set is asked
# (interactive) or uses the default 7183 or 8183 (unattended). A port that is already stored is kept.
#XROAD_DID_PORT=7183
#XROAD_DSP_PORT=8183
# Continue on a server with less than 5 GiB of RAM (warns instead of failing)
#XROAD_SKIP_RAM_CHECK=yes
```

```bash
sudo bash /opt/xroad-installer/xroad-upgrade.sh \
  --config-file /etc/xroad/xroad-upgrade.conf
```

Or via the bootstrap one-liner:

```bash
sudo bash -c "$(curl -sSfL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/upgrade-xroad.sh)" -- \
  --config-file /etc/xroad/xroad-upgrade.conf
```

### What the wizard does

The wizard runs these steps in order. Steps 1, 1a and 1b are checks and questions; they change nothing in the X-Road installation. They make two housekeeping changes: an interactive run first installs `whiptail` (`newt` on RHEL) when it is missing, and step 1 of a fresh run removes the leftover wizard markers of an earlier attempt (`phase-*.done`, `step-*.done`, `step-*.declined` and `upgrade.done` in `/var/lib/xroad-upgrade`). Each step exits non-zero on failure; the wizard then halts and the services are left in whatever state the failing step produced (the per-step failure hint in the wizard log explains the precise state). Step numbers 4 and 5 are not used. A failure in step 1, 1a or 1b makes only those two housekeeping changes. Steps 2 and 3 only write the downloaded JAR and the `/etc/xroad` snapshot. Steps 6, 6a, 6b and 7 change the server: they add the OpenBao repository, write the state records and stop the X-Road services, so a failure there leaves those changes in place. No step up to 7 touches the installed packages, so X-Road 7.8 is still installed. To undo the changes, see [Rollback](#rollback).

The manual procedure uses the same step numbers. After a failure once step 10 has finished, re-run the wizard: it resumes at the failed step, see [Resuming after a failed run](#resuming-after-a-failed-run).

| #   | Step                                 | What it does                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
|-----|--------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1   | **Version gate**                     | Reads installed `xroad-proxy` version; continues for 7.8.x (a fresh run) or for an 8.x server with an interrupted upgrade (a resume), and stops otherwise. In interactive mode it asks for confirmation; in unattended mode it relies on `XROAD_UPGRADE_CONFIRMED=yes`. The wizard then classifies the run as fresh or resumed, see [Resuming after a failed run](#resuming-after-a-failed-run).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| 1a  | **Preflight**                        | Checks disk, V8 repository, PostgreSQL client, database master user, memory, PostgreSQL, ACME keystore and operating system, lists all problems at once and writes nothing. See [Preflight](#preflight). While the migration phase is pending, it then asks for the ACME account keystore password when the keystore needs one, see [Secrets in unattended mode](#secrets-in-unattended-mode).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| 1b  | **Choose DID and DSP ports**         | Only while the DID and DSP port phase is pending. Asks for the ports, or reads `XROAD_DID_PORT` and `XROAD_DSP_PORT`. An invalid port stops the wizard here, before any change. See [Operator choices](#operator-choices).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| 2   | **Download migration CLI**           | Fetches `migration-cli.jar` (and `migration-cli.jar.sha256`) from `XROAD_MIGRATION_CLI_URL`, verifies the SHA-256, writes the JAR to `/var/tmp/migration-cli.jar` (mode 600). Every run that still has to run step 12 does this step, a fresh run and a resume alike. A resume downloads the JAR and checks it again even when `/var/tmp/migration-cli.jar` exists, and replaces that file. A resume whose migration phase is finished does not download the JAR. When step 2 fails, it deletes `/var/tmp/migration-cli.jar` and `/var/tmp/migration-cli.jar.sha256`, so a later run never uses a JAR that failed a check.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| 3   | **Back up /etc/xroad**               | Snapshots `/etc/xroad` to `/var/lib/xroad/xroad-pre-v8-backup-<timestamp>.tar.gz` readable only by root (mode 600). A repeated run of a failed first attempt keeps the existing snapshot. A resumed run (after step 10) skips this step.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| 6   | **OpenBao repository setup**         | Adds the OpenBao apt/yum repository so the 8.0 packages can pull in OpenBao dependencies.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| 6a  | **Record op-monitor state**          | Before the services stop, records once in `/var/lib/xroad-upgrade/op-monitor.state` whether the X-Road 7.8 operational monitoring add-on is enabled (its add-on configuration file is present) and whether the `xroad-opmonitor` package is installed. A resumed run reuses the stored state.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| 6b  | **Record country package**           | Before the services stop, records once in `/var/lib/xroad-upgrade/country-package.state` which country package (`xroad-connector-<cc>`) is installed, or `none`. A resumed run reuses the stored state. The step stops when more than one country package is installed.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| 7   | **Stop X-Road services**             | Discovers all active `xroad-*` units via `systemctl` and stops each one, waiting up to 60 s per service to reach inactive state.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| 8   | **Switch to V8 repository**          | Backs up the existing X-Road sources file(s) with a `.v7.bak.<timestamp>` suffix, writes the V8 sources file, imports the V8 GPG key, refreshes package metadata.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| 8a  | **Migrate db.properties**            | Rewrites `/etc/xroad/db.properties` in place to the V8 `xroad.db.*` key prefix. It also adds the port `:5432` to the first host of the `serverconf`, `messagelog` and `op-monitor` database URLs when that host has no port or an empty port. Other hosts, the path and the options stay. Original is preserved at `/etc/xroad/db.properties.bak`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| 9   | **Fix duplicate identifiers**        | Runs `fix_serverconf_identifier_duplicates.sh`: removes duplicate rows from the `serverconf.identifier` table before the package upgrade runs the database schema migration. Fresh runs only; a resumed run skips it. When it fails, fix the rows by hand and re-run the wizard.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| 10  | **Upgrade packages**                 | Masks the X-Road units that the packages would start (see [Manual upgrade procedure](#manual-upgrade-procedure) for the list), then runs `apt-get install -y` on Ubuntu and `yum update -y` on RHEL for the package named by `XROAD_SS_PACKAGE` (default `xroad-connector`). `xroad-secret-store-local` is not masked, because the TLS migration needs OpenBao. When `xroad-opmonitor` was installed in 7.8, it is installed in the same command and the step fails unless it is at 8.x afterwards, so the proxy and op-monitor are upgraded together. The country package recorded in step 6b is handled the same way, so the server keeps its country profile. The package upgrade removes `xroad-autologin` and its default fetch-PIN script. This step starts the `packages` phase marker: from here on a failed run resumes, see [Resuming after a failed run](#resuming-after-a-failed-run). |
| 11  | **Migrate TLS to secret store**      | Reads `/etc/xroad/ssl/*.crt` and matching keys for `internal`, `proxy-ui-api`, `center-admin-service` and `management-service`, then writes them to OpenBao under `xrd-secret/tls/{internal,admin-service,management-service}`. Missing pairs are skipped. `opmonitor.crt` and its key are not migrated: a local op-monitor uses the shared internal gRPC identity.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| 12  | **Run migration CLI**                | Runs the migration-CLI sub-steps (see [Migration-CLI sub-steps](#migration-cli-sub-steps)) with sentinel-based idempotency under `/var/lib/xroad-upgrade/`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| 12a | **Write op-monitor flag**            | Writes `xroad.proxy.addon.op-monitor.enabled` as `true` or `false` from the state recorded in step 6a, only when the property has no value yet. See [Operational monitoring](#operational-monitoring).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| 12b | **Store DID and DSP ports**          | Runs `write_dsp_ports.sh`: writes the ports chosen in step 1b (see [Operator choices](#operator-choices)) as `xroad.dsp.did-port` and `xroad.dsp.dsp-port`, before the services start. A port equal to its default is not written, an existing row is kept, and a secondary node is skipped. Step 10 keeps `xroad-ds-identity-hub` and `xroad-ds-control-plane` from starting until step 13.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| 13  | **Start X-Road services**            | Unmasks the units masked in step 10, reloads systemd and runs `systemctl preset` for each. Then starts `xroad-signer`, `xroad-ds-identity-hub`, `xroad-ds-control-plane`, `xroad-proxy`, `xroad-opmonitor`, `xroad-monitor`, `xroad-proxy-ui-api`, `xroad-auxiliary-service` in that order, waiting for each to reach active state. Services whose unit files are not installed (for example an absent op-monitor on a minimal installation) are skipped with a warning.                                                                                                                                                                                                                                                                                                                                                                                                             |
| 14  | **Clean up obsolete V7 files**       | Removes V7 files that V8 no longer reads, purges leftover package configuration and deletes the wizard state. See [Cleanup](#cleanup) for the full list. Interactive mode shows the paths and prompts; unattended deletes by default unless `XROAD_DELETE_OBSOLETE_FILES` says no.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |

### Preflight

Step 1a runs right after the version gate and writes nothing. It lists all problems at once, so you can fix them in one pass. On a resumed run it skips the checks of the phases that are already done.

| Check | What it requires |
|-------|------------------|
| Helper scripts | `lib/dsp_ports.sh` and the OpenBao mirror helper are present in the installer directory. |
| Disk | At least 3072 MiB free on `/` and on `/var`. |
| V8 repository | The repository has 8.x of `xroad-connector` for the OS codename and architecture, and the repository GPG key is reachable. The same check covers `xroad-opmonitor` and the installed country package, when they are installed, and names each missing package. The key check and, on Ubuntu, the index check use plain `curl`, so an `apt` proxy is not used. On RHEL the index check runs `dnf repoquery` and uses the `dnf` proxy settings. |
| PostgreSQL client | Packages phase only, and only on RHEL 9 with `xroad-database-remote` installed. Fails when `dnf` sees no PostgreSQL client of version 15 or newer. The message names the `dnf module enable postgresql:16` command. When the host has the `postgresql-server` package, the message warns that the stream change also upgrades the local PostgreSQL server, whose existing data directory cannot start with the new major version. The check changes nothing; run the command yourself, then re-run the wizard. |
| Memory | At least 5 GiB. The wizard compares `MemTotal` with 95% of 5 GiB, so a 5 GiB virtual machine passes. An unreadable `/proc/meminfo` counts as low memory. The check belongs to the services-start phase: it runs on a fresh run and on a resume that has not started the services yet, so a resumed run checks the memory before the services start. |
| PostgreSQL | Checked for the services-start phase only. Connects to the `serverconf` database with the full user name from the V7-format `db.properties` and the settings of `/etc/xroad/db_libpq.env`. Needs major version 15 or newer, the `psql` client and `crudini`. The wizard stops when PostgreSQL cannot be reached, because step 9 needs the same connection. |
| Database master user | Checked for the packages phase only, so on a fresh run only: a resumed run starts after the package step. The check reads the host list in the `serverconf` URL of `/etc/xroad/db.properties`. When any host in the list is not `localhost`, `127.*`, `::1` or `[::1]`, the wizard treats the database as remote. The upgrade creates the databases `openbao`, `ds-control-plane` and `ds-identity-hub` on it with the database master user. The effective properties file is `/etc/xroad/xroad.properties` when it exists, otherwise `/etc/xroad.properties`. This file must then have `postgres.connection.user` and a non-empty `postgres.connection.password`. A properties file that you create must have owner `root` and mode 600. The check does not read `/etc/xroad/db_libpq.env` and does not connect to the database. On Ubuntu, one more rule applies, also to a local database: the stored apt answer `xroad-common/database-host` must name the same database as the `db.properties` URL. The wizard compares the answer with the host list of the URL entry by entry, in the same order, and each entry has a host and a port. The names `localhost`, `127.*` and `::1` count as the same host, and a URL host without a port means port 5432. The first host of the answer must also have a port, in the form `host:port`. The Ubuntu packages create the databases on the host in the answer, and use the URL only when the answer is empty. X-Road 7.8 copied the URL host list into the answer, and X-Road 8 does not. When the answer differs, run `echo 'xroad-proxy xroad-common/database-host string <host list>' \| debconf-set-selections` with the full host list of the URL, for example `db1.example.org:5432,db2.example.org:5432`, then run the wizard again. The command that the wizard prints has the full host list, and it adds `:5432` to a first host that has no port. The wizard only reads the answer, and it reports nothing when no answer is stored. |
| ACME keystore | Information or warning only. |
| Operating system | Ubuntu 24.04 or 26.04, or RHEL 9 or 10 (RHEL-compatible Rocky Linux, AlmaLinux and Oracle Linux at the same major versions). Any other release is listed as a problem. |

Low memory is handled as follows:
- **Interactive:** after the other checks, a "Low memory" yes/no prompt. Declining exits with code 130. A fresh run has changed nothing. On a resume, add memory and re-run the wizard to continue.
- **Unattended** (`XROAD_MIGRATION_UNATTENDED=true`, which the wizard sets when `XROAD_UPGRADE_UNATTENDED=true`): the wizard fails, unless `XROAD_SKIP_RAM_CHECK` is set to a true value. With that value it prints a warning and continues. The values `true`, `yes`, `1` and `on` count as true, and `false`, `no`, `0` and `off` as false. Any other value stops the run. Use it only when you have sized the host yourself.

On success the wizard prints `X-Road 8.0 upgrade completed successfully!` and the path of its log file.

### Migration-CLI sub-steps

Step 12 invokes `migration-cli.jar` for the sub-commands listed below. Each sub-step is gated by a sentinel file under `/var/lib/xroad-upgrade/step-<id>.done`, so re-running the wizard after a fix skips already-completed sub-steps automatically. Sub-steps whose source file is absent are skipped with an info log.

In interactive mode each sub-step asks for confirmation first. A sub-step that you decline is skipped, and the wizard goes on without writing its sentinel. It writes `/var/lib/xroad-upgrade/step-<id>.declined` instead, and cleanup keeps the source file of that sub-step, see [Cleanup](#cleanup). If step 12 fails later, a resume asks about the declined sub-step again. Once step 12 has finished, a resume does not run step 12 again, so the declined sub-step is not offered again and deleting its `step-<id>.done` does nothing. To run it then, run its sub-command by hand, as in step 12 of the [Manual upgrade procedure](#manual-upgrade-procedure). After step 14 the source files of several sub-steps are deleted; take them from the step 3 snapshot of `/etc/xroad`.

| Sub-step                                  | What it migrates                                                                                                                                                                                                                             |
|-------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `validate`                                | Read-only sanity check: prerequisites and configuration database connectivity. Nothing is written.                                                                                                                                           |
| `configuration-anchor`                    | The configuration anchor XML (path from `local.ini` `proxy.configuration-anchor-file`, default `/etc/xroad/configuration-anchor.xml`) into the configuration database.                                                                       |
| `signer-devices`                          | HSM / signer module declarations from `devices.ini` (path from `local.ini` `signer.device-configuration-file`, default `/etc/xroad/devices.ini`) into the configuration database under the signer scope.                                     |
| `ini-to-db` (per file)                    | Each `override-*.ini` then `local.ini` from `/etc/xroad/conf.d/` into the configuration database. `override-securityserver-*.ini` (the X-Road 7 country package settings) is skipped: X-Road 8 ships the country values inside the product. Edits made in this file are not migrated, see [Edits in the country package settings file](#edits-in-the-country-package-settings-file).                                                                                                                                            |
| `properties-to-db` (ssl)                  | The SSL properties file (path from `local.ini` `proxy-ui-api.ssl-properties`, default `/etc/xroad/ssl.properties`) into the configuration database.                                                                                             |
| `keyconf`                                 | The signer keyconf (keys, certificates, soft token credentials) from `/etc/xroad/signer` into the configuration database. Prompts for the soft token PIN; in unattended mode `XROAD_MIGRATION_SOFTTOKEN_PIN` must be set.                    |
| `signer-token-pins`                       | Soft token PINs into the OpenBao secret store, from the first source that exists: `/usr/share/xroad/autologin/custom-fetch-pin.sh`, `/usr/share/xroad/autologin/default-fetch-pin.sh`, or the PIN file `/etc/xroad/autologin`. The package upgrade in step 10 removes `xroad-autologin` and its default script, so the PIN file is usually the source. The format is one PIN (token 0) or `tokenId:pin` lines. A PIN that is already stored is kept. After storing a PIN the sub-step sets `xroad.signer.autologin.enabled=true`. Skipped with the log line `No token PIN source found` when none of the three exists. |
| `file-to-db` (acme)                       | The contents of `/etc/xroad/conf.d/acme.yml` into the configuration database under key `xroad.acme`, with the `account-keystore-password` line stripped first.                                                         |
| `acme-account-keys`                       | Every alias in the X-Road 7 ACME account keystore (`acme.p12`) into the OpenBao secret store: the key pair plus the alias's existing certificate expiry, carried forward as the rotation-due timestamp. The certificate itself is discarded. PKCS12 lowercases aliases at write time, so the original case is recovered by matching client identifiers configured in the configuration database; an alias with no matching client is skipped (logged), the rest of the batch still migrates. Runs only when the keystore password is known, see [Secrets in unattended mode](#secrets-in-unattended-mode). |
| `file-to-db` (mail)                       | The contents of `/etc/xroad/conf.d/mail.yml` into the configuration database under key `xroad.mail-notification`.                                                                                                       |
| `pgp-keys`                                | Message-log archive PGP keys from the GPG home directory (per `message-log.archive-gpg-home-directory` in `local.ini`, default `/etc/xroad/gpghome`) into the OpenBao secret store.                                                          |
| `messagelog-key-mappings`                 | The message-log archive encryption key mapping file (path from `local.ini` `message-log.archive-encryption-keys-config`; no default) into the configuration database.                                                                        |
| `messagelog-db-encryption-keys`           | The X-Road 7 message-log database encryption key from a PKCS#12 keystore (settings from `local.ini` `[message-log]`: `messagelog-keystore`, `messagelog-keystore-password`, `messagelog-key-id`) into the OpenBao secret store.              |
| `set-property` (batch signing)            | Sets `xroad.proxy.batch-signing-enabled=true` only if the operator chose to preserve the X-Road 7 behavior. The wizard does not ask about batch signing when the country profile already enables it. See [Operator choices](#operator-choices).                                                                                       |
| `set-property` (strict identifier checks) | Sets `xroad.proxy.strict-identifier-checks=false` if the operator chose to preserve the X-Road 7 behavior. See [Operator choices](#operator-choices).                                                                                        |

`account-keystore-password` is not carried into the `xroad.acme` database value: X-Road 8 has no code path that reads it back out, so the wizard writes a scrubbed copy of `acme.yml` to the database and leaves the file on disk unchanged. If you inspect `xroad.acme` after migration and expect to see that field, this is why it's missing.

Inspect the wizard log for any Java stack traces. Migration-CLI sub-commands sometimes return exit 0 even after an internal exception; the wizard scans the output and treats any line matching `Error `, `Caused by:`, `Exception in `, or `<Class>Exception:` as a failure.

### Edits in the country package settings file

An X-Road 7.8 country package keeps its settings in `/etc/xroad/conf.d/override-securityserver-<cc>.ini`. X-Road 8 takes these values from the country profile in the product. The wizard installs the country package that step 6b recorded, so the server keeps its country profile.

The wizard does not migrate edits that you made in `override-securityserver-*.ini`. The wizard skips this file and writes a warning to the log. Step 14 can remove the file, and the `/etc/xroad` snapshot from step 3 keeps a copy.

Enter each edited value again as a system parameter, in the admin UI (**Settings > System Parameters**) or from the command line:

```bash
/usr/share/xroad/scripts/db_property.sh set <system parameter name> <value>
```

A system parameter that you set takes precedence over the country profile. The **Source** column of the admin UI then shows `Database` for it. For the installation of a country package and the order of precedence, see section 2.7.2 of the [Security Server Installation Guide](ig-ss_x-road_v8_security_server_installation_guide.md#272-country-profile).

### Operational monitoring

X-Road 8 stores operational monitoring data and answers monitoring queries over gRPC only. The REST interface of the operational monitoring daemon and its port 2080 are gone, so the proxy and the operational monitoring daemon must be upgraded together: an X-Road 8 proxy cannot use an X-Road 7.8 daemon. The wizard upgrades the local `xroad-opmonitor` package in step 10 when it was installed in 7.8. A daemon on another host is not upgraded by the wizard. To upgrade it, see [Upgrading External Operational Monitoring Daemon Host](#upgrading-external-operational-monitoring-daemon-host).

A query to a stopped or unreachable operational monitoring daemon fails only after the channel deadline (`xroad.common-rpc.channel.op-monitor.deadline-after`, 60 seconds by default), not immediately.

The `ini-to-db` sub-step migrates the X-Road 7.8 `[op-monitor]`, `[op-monitor-service]` and `[op-monitor-buffer]` settings as follows.

| X-Road 7.8 setting                                                                                                                                                   | Result                                                                                                           |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------|
| `[op-monitor]` `grpc-port`                                                                                                                                           | Mapped to `xroad.op-monitor.rpc.port` and `xroad.common-rpc.channel.op-monitor.port`.                            |
| `[op-monitor]` `grpc-client-timeout`                                                                                                                                 | Mapped to `xroad.common-rpc.channel.op-monitor.deadline-after`.                                                  |
| `[op-monitor-buffer]` `size`, `max-records-in-message`, `sending-interval-seconds`                                                                                   | Mapped to `xroad.proxy.addon.op-monitor.buffer.size`, `.max-records-in-message` and `.sending-interval-seconds`. |
| `[op-monitor]` `keep-records-for-days`, `clean-interval`, `max-records-in-payload`, `records-available-timestamp-offset-seconds`, `health-statistics-period-seconds` | Kept under the same names with the prefix `xroad.op-monitor.`.                                                   |
| `[op-monitor]` `host`                                                                                                                                                | Mapped by its value, see below.                                                                                  |
| `[op-monitor]` `port`, `scheme`, `tls-certificate`, `client-tls-certificate`, `xroad-tls-ciphers`                                                                    | Dropped. X-Road 8 has no REST connection.                                                                        |
| `[op-monitor-service]` and `[op-monitor-buffer]` `socket-timeout-seconds`, `connection-timeout-seconds`                                                              | Dropped. The channel deadline `deadline-after` replaces the HTTP timeouts.                                       |

`max-records-in-payload` keeps its X-Road 7.8 value. X-Road 8 also limits the size of a query response with `xroad.common-rpc.channel.op-monitor.max-inbound-message-size` (16 MiB by default); a larger response fails. The response size depends on the number and the size of the records, and a full response also includes all records of its last timestamp second, so neither the default nor a migrated value of `max-records-in-payload` guarantees that every response fits. A monitoring client that repeats a failed query from the same position does not progress until the response fits. The available settings and their limits are described in the [operational monitoring system parameters](../OperationalMonitoring/Manuals/ug-opmonsyspar_x-road_operational_monitoring_system_parameters_Y-1099-1.md).

The effective 7.8 `host` value is the last one set in the `override-*.ini` files in name order, then `local.ini`. A value set only in the package file `op-monitor.ini` is not migrated. An IPv6 address in square brackets, such as `[::1]`, is migrated without the brackets.

| `host` value | Result |
|---|---|
| Absent, or `127.0.0.1` | The X-Road 8 defaults apply: channel host and listener address `127.0.0.1`. |
| A wildcard address such as `0.0.0.0` or `::` | `xroad.op-monitor.rpc.listen-address` is set to the value. The channel host keeps its default. |
| Another loopback address such as `::1`, or an address of this server | The channel host and `xroad.op-monitor.rpc.listen-address` are set to the value. The IP subject alternative name (SAN) setting `xroad.common-rpc.certificate-provisioning.ip-subject-alt-names` is set to `127.0.0.1` and the value. |
| A name that resolves to an address of this server, or only to loopback addresses, such as `localhost` | The channel host and the DNS SAN setting `xroad.common-rpc.certificate-provisioning.alt-names` are set to the value. The listener address is set to the value too, except for a name that resolves only to loopback addresses of which one is `127.0.0.1`, such as `localhost`. |
| A remote address, or a name that resolves only to remote addresses | Only the channel host is set. |
| A name that cannot be resolved, or that resolves to a remote address and also to this server or to a loopback address | Ambiguous. Only the channel host is set and a `[WARN]` line is written to the wizard log. |

For an ambiguous `host` value, the wizard log file has a line of the form `[<timestamp>] [WARN] op-monitor host '<name>' …`. If the daemon runs on this Security Server, follow the instructions in the line: it names the command to run and the services to restart. If the daemon runs on an external host, no change is needed.

The certificate SAN settings are configuration rows. The migration writes only these rows; it does not copy or modify certificate files. The internal gRPC services of the Security Server share these provisioning settings: each service requests its own certificate with them from the local secret store when it starts and when the certificate is refreshed. The IP SAN setting always contains `127.0.0.1`, which the internal services connect to by default. The migration does not change the common name of the certificates.

Operational monitoring on and off:

- In X-Road 7.8 the add-on package `xroad-addon-opmonitoring` turns the monitoring on. In X-Road 8 the property `xroad.proxy.addon.op-monitor.enabled` (default `false`; the EE, FI, IS and FO country profiles set it to `true`) does. Step 6a records the 7.8 state and step 12a writes the property: `true` when the add-on was enabled, otherwise `false`. A value that already exists is kept.
- Resetting `/var/lib/xroad-upgrade` removes the recorded state. A rerun then records the state again from the already upgraded server, where the 7.8 add-on is gone, so monitoring that was enabled in 7.8 is recorded as disabled. If the property was not written yet, set it by hand as in the [manual procedure](#manual-upgrade-procedure), step 12a.

The op-monitor TLS files of X-Road 7.8 are not migrated. A daemon on the Security Server host uses the shared internal gRPC identity of the Security Server, and an external daemon needs a new TLS identity, see [Upgrading External Operational Monitoring Daemon Host](#upgrading-external-operational-monitoring-daemon-host).

### Operator choices

Two semantics changed between X-Road 7 and X-Road 8. The wizard asks once for each (interactive) or applies a documented default (unattended). The wizard also asks for the DID and DSP ports, described last.

**Batch signing** (`xroad.proxy.batch-signing-enabled`).

- X-Road 7 behavior: enabled. The signer batches multiple message signatures into a single signing operation.
- X-Road 8 default: disabled. Each message is signed separately.
- Interactive prompt default: disabled (X-Road 8 default).
- Unattended default: disabled (X-Road 8 default).
- Choose "Yes" only if you intentionally rely on the X-Road 7 batching behavior.
- The wizard does not ask about batch signing when the country profile already enables it. It writes a log message and records the step as done. An unattended run needs no setting. To disable batch signing afterwards, set `xroad.proxy.batch-signing-enabled` to `false` as a system parameter.

**Strict identifier checks** (`xroad.proxy.strict-identifier-checks`).

- What it validates: X-Road identifier fields (instance, member class, member code, subsystem, etc.). The allowed character set consists of `A–Z`, `a–z`, `0–9`, and the following characters: '()+,-.=?. Any other character (including spaces, slashes, brackets, or accented characters) makes the identifier invalid.
- X-Road 7 behavior: disabled. Invalid characters produce a warning in the proxy log; the request continues.
- X-Road 8 default: enabled. Invalid characters cause the request to fail with `INVALID_CLIENT_IDENTIFIER`.
- Interactive prompt default: keep disabled (preserve X-Road 7 behavior). Choose "No" to opt into the stricter X-Road 8 default.
- Unattended default: keep disabled (preserve X-Road 7 behavior), so an automated upgrade does not silently break clients that were already sending identifiers that the V8 stricter rules would reject. Audit your traffic and flip the property to `true` once you have verified that no client identifiers contain disallowed characters.

**DID and DSP ports** (`xroad.dsp.did-port`, `xroad.dsp.dsp-port`).

- What they set: the port on which the server serves the documents of its decentralised identifiers (DIDs), and the port for the Dataspace Protocol (DSP).
- Defaults: 7183 for the DID port and 8183 for the DSP port. Each port is a number from 1024 to 65535, and the two ports must be different.
- Interactive prompt: the wizard asks for each port in step 1b, right after the preflight and before it changes anything, with the default filled in. An invalid answer is asked again, and cancelling the question keeps the default.
- Pre-set values: `XROAD_DID_PORT` and `XROAD_DSP_PORT`, set in the `--config-file` (`xroad-upgrade.conf`, see `xroad-upgrade.conf.sample`). A port that is set is not asked. An invalid value stops the wizard before it changes anything.
- Unattended default: with `XROAD_UPGRADE_UNATTENDED=true` the wizard does not ask, and a port that is not set uses its default.
- Storage: step 12b writes the chosen ports to the configuration database before the services start. A port equal to its default is not written, because a missing row means the default. A port that already has a row keeps the existing value.
- Secondary node: the wizard does not ask and writes nothing when `/etc/xroad/conf.d/node.ini` has the value `secondary` (the legacy value `slave` also counts) for `type` in the `[node]` section, or when `XROAD_IGNORE_DATABASE_SETUP` is set. The primary node owns the rows. See [2.7.3 DID and DSP ports](ig-ss_x-road_v8_security_server_installation_guide.md#273-did-and-dsp-ports) in the Security Server Installation Guide.
- Choose the ports now. A port cannot change after its DID is bound, and the upgraded server is already registered, so its DIDs are bound soon after X-Road 8 starts.

### Secrets in unattended mode

Three migration sub-steps require credentials. The wizard does not prescribe how to supply them; choose whichever method fits your secret-management practice.

| Variable                                       | Required when                                                                   | Used by                                  |
|------------------------------------------------|---------------------------------------------------------------------------------|------------------------------------------|
| `XROAD_MIGRATION_SOFTTOKEN_PIN`                | A soft token keystore exists at `/etc/xroad/signer/softtoken/.softtoken.p12`    | `keyconf` sub-step                       |
| `XROAD_MIGRATION_MESSAGELOG_KEYSTORE_PASSWORD` | `message-log.messagelog-keystore` in `local.ini` points to an existing keystore | `messagelog-db-encryption-keys` sub-step |
| `XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD`       | `/etc/xroad/ssl/acme.p12` exists. A value you set is kept; otherwise it comes from the old `acme.yml` | `acme-account-keys` sub-step |

If your X-Road 7 keystore password was supplied via the `ACCOUNT_KEYSTORE_PASSWORD` environment variable rather than `acme.yml`'s `account-keystore-password` field, export `ACCOUNT_KEYSTORE_PASSWORD` in the shell running the wizard — the wizard falls back to it when `acme.yml` doesn't have the field, matching X-Road 7's own lookup order.

Common delivery options:

- Place the values in a sibling env file with `chmod 600` and `source` it from your Ansible / shell wrapper just before invoking the wizard.
- Add them to the `--config-file` (also `chmod 600`).
- Pass them on the invocation line itself.

The migration step unsets each secret variable in its own process right after the sub-step that uses it. A value that you set in the environment or in the config file stays in the wizard's environment until the wizard ends. An ACME keystore password that you type in step 1a is passed only to step 12; the other steps do not see it.

**ACME keystore with no known password.** When `acme.p12` exists and no password is found (no `XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD`, no `account-keystore-password` in `acme.yml`, no `ACCOUNT_KEYSTORE_PASSWORD`):
- an interactive run asks for the password in step 1a;
- an unattended run skips the `acme-account-keys` sub-step with a warning.

The `xroad.acme` database value never holds `account-keystore-password`: the migration strips that line. When the account keys are not migrated, X-Road 8 registers new ACME accounts with the external account binding (EAB) credentials from `xroad.acme`, so check that the EAB values are set there if your certificate authority requires them.

### Resuming after a failed run

The wizard records its progress under `/var/lib/xroad-upgrade/`:
- `phase-<name>.done` markers for the phases `packages`, `tls`, `migration`, `op-monitor-flag`, `dsp-ports`, `services-start` and `cleanup`;
- `step-<id>.done` sentinels for the migration-CLI sub-steps.

At the start, the wizard decides what kind of run this is, from the installed version and the markers:

| State | What the wizard does |
|-------|----------------------|
| `xroad-proxy` is 7.8.x | A fresh run. Markers left from an earlier attempt are removed, with a warning. |
| 8.x and `/var/lib/xroad-upgrade/upgrade.done` exists | Prints that the server is already upgraded and exits with 0. |
| 8.x and `phase-packages.done` exists | A resume. It asks "Resume the interrupted upgrade to 8.0?", then asks for the ACME keystore password and the ports again when they are still needed. Finished phases and sub-steps are skipped. |
| 8.x and no `phase-packages.done` | The wizard stops, because it has no record that its package step finished. Either the package step stopped half-way, see the recovery steps below, or the server was upgraded by other means. In the second case, finish the upgrade by hand with the [manual procedure](#manual-upgrade-procedure). |

**Package step stopped half-way.** A failure in step 10 (a package script error, running out of memory, a lost SSH session) can leave `xroad-proxy` at 8.x with no `phase-packages.done`. The wizard then refuses to run, and re-running only step 10 fails because the package version did not change. The refusal message and the step 10 failure hint list these recovery steps:
1. Finish the package installation. On Ubuntu run `sudo dpkg --configure -a`, then `sudo apt-get -f install`. On RHEL run `sudo dnf upgrade -y "xroad-*"`.
2. Check that every X-Road package is installed at 8.x. On Ubuntu, each installed package in the output of `dpkg -l "xroad-*"` must start with `ii`. On RHEL, `rpm -qa "xroad-*"` must list only 8.x versions. If not, do not go on: fix the package error first.
3. Run `sudo touch /var/lib/xroad-upgrade/phase-packages.done`, then re-run the wizard with the same arguments. It resumes after the package step.

A failure hint in the wizard log ends with "re-run the wizard: it resumes at this step". After fixing the cause, re-run the wizard with the same arguments. Only three prompts exit with code 130 and no failure message when you decline: the upgrade confirmation (version gate), the low-memory question and the soft token PIN entry. The other prompts do not stop the wizard:
- A declined migration sub-step is skipped, and cleanup keeps its source file, see [Cleanup](#cleanup).
- A declined cleanup keeps the files.
- A cancelled DID or DSP port question keeps the default port.
- A cancelled ACME keystore password question skips the ACME account key migration.

**Unattended resume.** Set `XROAD_UPGRADE_UNATTENDED=true`. `XROAD_MIGRATION_UNATTENDED` alone does not make the run unattended. An unattended resume asks nothing:
- Run it with the same config file and supply the secrets again: the soft token PIN while the `keyconf` sub-step is pending, and the other secrets that the pending sub-steps need.
- A port that is not in the config file gets its default. The wizard does not remember ports that you typed in an earlier interactive run, unless step 12b stored them.
- A sub-step that you declined in an earlier interactive run runs now.
- A failure ends with exit 1 and a message in the wizard log.
- Cleanup deletes the obsolete files unless `XROAD_DELETE_OBSOLETE_FILES` is set to `no`, `false`, `0`, `n` or a value that the wizard does not recognise.

Do not remove `/var/lib/xroad-upgrade` after the package step. The wizard then sees 8.x without `phase-packages.done` and refuses to continue. Remove it only before step 10 has upgraded the packages, or after a snapshot restore to 7.8:

```bash
sudo rm -rf /var/lib/xroad-upgrade
```

The reset also removes the operational monitoring state recorded in step 6a and the country package recorded in step 6b. See [Operational monitoring](#operational-monitoring).

### Cleanup

Step 14 removes the V7 leftovers. The files below are removed whatever the migration result, except the source file of a migration sub-step that you declined: cleanup keeps that file and prints a warning, see **Declined sub-steps** below.
- the `*.ini` files in `/etc/xroad/conf.d/`, except `node.ini`, which keeps the node type;
- `/etc/xroad/devices.ini` and `/etc/xroad/configuration-anchor.xml`;
- in `/etc/xroad/conf.d/`: `confclient-logback.xml`, `confclient-logback-service.xml`, `confproxy-logback.xml`, `op-monitor-logback.xml`, `proxy-logback.xml`, `proxy-ui-api-logback.xml`, `proxy-ui-api-logback-access.xml`, `signer-logback.xml` and `signer-console-logback.xml`;
- in `/etc/xroad/conf.d/addons/`: `messagelog-archiver-logback.xml` and `monitor-logback.xml`;
- `/etc/xroad/conf.d/acme.yml`, `/etc/xroad/conf.d/mail.yml` and `/etc/xroad/db.properties.bak`.

These files hold secrets that were migrated. The wizard removes each one only after its migration finished, and otherwise keeps it with a warning:
- the PIN files `/etc/xroad/autologin` and `/usr/share/xroad/autologin/custom-fetch-pin.sh`, only when both of these hold: the migration CLI reported `Token PIN migration status: SUCCESS` or `PARTIAL_SUCCESS`, and the restarted `xroad-signer` logged `Autologin successful for token` in its current run. When the cleanup is going to delete the files, the wizard polls for that line for about 2 minutes. When the proof is missing, the wizard keeps both files and prints a warning. Check the signer, then delete the files by hand, see check 5 in [Post-upgrade verification](ig-cs_x-road_v8_central_server_upgrade_guide.md#post-upgrade-verification) of the Central Server Upgrade Guide. The status `SKIPPED` keeps the files;
- the contents of the soft token directory `/etc/xroad/signer`, when `step-keyconf.done` exists. The directory itself stays, because the X-Road 8 signer package owns it;
- `/etc/xroad/ssl/proxy-ui-api.key` and `/etc/xroad/ssl/proxy-ui-api.p12`, when the TLS phase is done and both `/etc/xroad/ssl/proxy-ui-api.crt` and `/etc/xroad/ssl/proxy-ui-api.key` exist (a keystore without a key file was not migrated, so it stays);
- `/etc/xroad/ssl/acme.p12`, when the `acme-account-keys` sub-step is done;
- the message log keystore named in `local.ini` `[message-log]` `messagelog-keystore`, when the `messagelog-db-encryption-keys` sub-step is done.

The wizard deletes the files of this list before it purges the packages. If the purge fails, step 14 stops, but these secret files are already gone.

**Declined sub-steps.** A migration sub-step that you declined leaves `/var/lib/xroad-upgrade/step-<id>.declined`. Cleanup then keeps the source file of that sub-step and prints a warning, because its content is not in the configuration database:
- `configuration-anchor.xml`, for the `configuration-anchor` sub-step;
- `devices.ini`, for the `signer-devices` sub-step;
- the file `/etc/xroad/conf.d/<name>.ini`, for the `ini-to-db` sub-step of that file;
- `acme.yml`, for the `file-to-db` sub-step of the ACME settings;
- `mail.yml`, for the `file-to-db` sub-step of the mail settings.

These key locations stay, because X-Road 8 uses them:
- `/etc/xroad/gpghome`: the X-Road 8 backup and restore scripts sign and verify with this GPG home. The PGP keys of the message log archive are copied to OpenBao, but the directory stays;
- `/etc/xroad/ssl/internal.key` and `/etc/xroad/ssl/internal.crt`: the message log archive transfer script uses them by default;
- `/usr/local/share/ca-certificates/openbao.crt` (Ubuntu) or `/etc/pki/ca-trust/source/anchors/openbao.crt` (RHEL): the copy of the local secret store's TLS certificate in the system trust store. The wizard never removes it, the directory `/etc/xroad/ssl` or any `.crt` file in that directory.

The step also purges the `xroad-*` packages that are in the dpkg state `rc` (removed, configuration left; Ubuntu only), and deletes the wizard state: `step-*.done`, `step-*.declined`, `phase-*.done`, `country-package.state`, `op-monitor.state`, `/var/tmp/migration-cli.jar` and its `.sha256`. The `upgrade.done` file stays as the record of the upgrade.

When `XROAD_DELETE_OBSOLETE_FILES` has a value, that value decides, in an interactive run too, and the wizard ignores its case. The values `yes`, `true`, `1` and `y` delete. The values `no`, `false`, `0` and `n` keep the files. Any other value keeps the files and prints a warning. When the variable is empty, an interactive run shows a list with the exact paths and asks first, and an unattended run deletes.

**Kept secrets.** When the files are kept (you decline, or `XROAD_DELETE_OBSOLETE_FILES` says no or has an unrecognised value), the wizard prints the warning "Obsolete V7 files were kept. These hold the token PIN or private keys: <paths>. Move them off this host or delete them once you have verified the upgrade." It names the PIN files and the key files that are still on the host. The warning is printed before the completion message.

**Move the backup off the host.** The wizard prints this message once for each pre-upgrade backup it finds in `/var/lib/xroad` or `/etc/xroad`: "The pre-upgrade backup of /etc/xroad was kept: <path>. It holds the token PIN and the private keys. Move it off this host or delete it." The backup is not removed by the cleanup. Move it to a safe place or delete it.

## Manual upgrade procedure

Use this procedure if the wizard is unavailable, or if you need fine-grained control. The steps mirror what the wizard does internally. Run all commands as root.

**1. Verify version.**

```bash
# Ubuntu
dpkg-query -W -f='${Version}\n' xroad-proxy
# RHEL
rpm -q --queryformat '%{VERSION}\n' xroad-proxy
```

Confirm the output begins with `7.8.`. Stop here if it does not.

**1a. Check the prerequisites.** The wizard runs these checks in its preflight (see [Preflight](#preflight)). Run them yourself and fix every problem before step 2.

```bash
# Disk: at least 3072 MiB free on / and on /var
df -BM --output=target,avail / /var
# Memory: MemTotal must be at least 4980736 kB (95% of 5 GiB)
grep MemTotal /proc/meminfo
```

Check the PostgreSQL version. Read the serverconf JDBC URL, the user and the database name from `/etc/xroad/db.properties` and connect to the serverconf database:

```bash
PGPASSWORD='<serverconf-password>' \
  psql -w -h <host> -p <port> -U <serverconf-user> -d <serverconf-database> \
  -tAc 'SHOW server_version_num'
```

The numeric server version divided by 10000 must be 15 or more.

On RHEL 9 with `xroad-database-remote` installed, check that `dnf` sees a PostgreSQL client of version 15 or newer:

```bash
dnf -q repoquery --qf '%{version}' --whatprovides 'postgresql >= 15'
```

If the command prints nothing, enable the `postgresql:16` module stream before step 2, see [Prerequisites](#prerequisites).

Also check that the V8 repository is reachable and has `xroad-connector` 8.x for your OS codename and architecture.

Check the database master user. When any host in the host list of the `serverconf` URL of `/etc/xroad/db.properties` is not `localhost`, `127.*`, `::1` or `[::1]`, the database is remote. The effective properties file then needs `postgres.connection.user` and `postgres.connection.password` for the database master user. The file is `/etc/xroad/xroad.properties` when it exists, otherwise `/etc/xroad.properties`. A properties file that you create must have owner `root` and mode 600. On Ubuntu, also read the stored apt answer:

```bash
echo 'GET xroad-common/database-host' | sudo debconf-communicate
```

The answer must name the same hosts and ports as the host list of the `db.properties` URL, entry by entry and in the same order, and its first host must have a port. A URL host without a port counts as port 5432. If the answer differs, set it to the full host list of the URL with `echo 'xroad-proxy xroad-common/database-host string <host list>' | sudo debconf-set-selections`, for example `db1.example.org:5432,db2.example.org:5432`. Give the first host a port, also when the URL has none.

**1b. Choose the DID and DSP ports.** Decide the two ports now, see [Operator choices](#operator-choices). The defaults are 7183 and 8183. Step 12b writes them.

**2. Download the migration-CLI artifact and verify checksum.**

```bash
curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar       -o /var/tmp/migration-cli.jar
curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar.sha256 -o /var/tmp/migration-cli.jar.sha256
( cd /var/tmp && awk '{print $1"  migration-cli.jar"}' migration-cli.jar.sha256 | sha256sum -c - )
chmod 600 /var/tmp/migration-cli.jar
```

If you build the jar yourself, build it from the same commit as the packages, see [Before you start](#before-you-start). A jar you built has no published checksum, so skip the checksum check.

**3. Snapshot /etc/xroad.**

```bash
TS=$(date +%Y-%m-%d_%H%M%S)
tar -czf "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" -C /etc xroad
chmod 600 "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz"
mv "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" /var/lib/xroad/
```

**6. Configure the OpenBao package repository.**

```bash
# Ubuntu
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc \
  -o /usr/share/keyrings/openbao-keyring.asc
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb stable main" \
  > /etc/apt/sources.list.d/openbao.list
apt-get update

# RHEL
rpm --import https://openbao.org/assets/openbao-gpg-pub-20240618.asc
tee /etc/yum.repos.d/openbao.repo <<'EOF'
[openbao]
name=OpenBao
baseurl=https://pkgs.openbao.org/rpm
enabled=1
gpgcheck=1
gpgkey=https://openbao.org/assets/openbao-gpg-pub-20240618.asc
EOF
dnf makecache
```

**6a. Record the operational monitoring state.** Before the services are stopped, note whether the X-Road 7.8 operational monitoring add-on is enabled and whether the daemon package is installed:

```bash
test -f /usr/share/xroad/jlib/addon/proxy/opmonitoring.conf && echo "add-on enabled" || echo "add-on not enabled"
# Ubuntu
dpkg-query -W -f='${Status}\n' xroad-opmonitor
# RHEL
rpm -q xroad-opmonitor
```

**6b. Record the country package.** Before the services are stopped, note which country package, if any, is installed:

```bash
# Ubuntu
dpkg-query -W -f='${Package} ${Status}\n' 'xroad-securityserver-*' | grep 'install ok installed'
# RHEL
rpm -qa 'xroad-securityserver-*'
```

In step 10, install the package with the same country code under its X-Road 8 name, `xroad-connector-<cc>`.

**7. Stop all X-Road services.**

```bash
mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
  --no-legend --plain | awk '{print $1}')
for s in "${SERVICES[@]}"; do
  systemctl stop "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
done
```

**8. Switch the X-Road package repository from V7 to V8.**

```bash
# Ubuntu
TS=$(date +%Y%m%d-%H%M%S)
mv /etc/apt/sources.list.d/xroad.list /etc/apt/sources.list.d/xroad.list.v7.bak."$TS"
curl -fsSL https://artifactory.niis.org/api/gpg/key/public \
  -o /usr/share/keyrings/xroad-keyring.asc
CODENAME=$(lsb_release -sc)
echo "deb [signed-by=/usr/share/keyrings/xroad-keyring.asc] https://artifactory.niis.org/xroad8-snapshot-deb ${CODENAME}-current main" \
  > /etc/apt/sources.list.d/xroad.list
apt-get update

# RHEL
TS=$(date +%Y%m%d-%H%M%S)
for repo in /etc/yum.repos.d/xroad*.repo; do
  [ -f "$repo" ] && mv "$repo" "${repo}.v7.bak.${TS}"
done
RHEL_MAJOR_VERSION=$(source /etc/os-release; echo ${VERSION_ID%.*})
yum-config-manager --add-repo "https://artifactory.niis.org/xroad8-snapshot-rpm/rhel/${RHEL_MAJOR_VERSION}/current"
rpm --import https://artifactory.niis.org/api/gpg/key/public
yum makecache
```

**8a. Migrate db.properties to V8 format.** Prefix every `key = value` line with `xroad.db.` (comments, blank lines, and already-prefixed lines pass through). Then add the port `:5432` to the first host of the `serverconf`, `messagelog` and `op-monitor` database URLs when that host has no port or an empty port. The X-Road 8 package scripts read the port of the first host and fail without it. Other hosts, the path and the options stay as they are. Keep a `.bak` of the original.

```bash
cp -p /etc/xroad/db.properties /etc/xroad/db.properties.bak
sed -E -i '/^[[:space:]]*([#!]|xroad\.db\.|$)/b; s/^([[:space:]]*)([^=[:space:]]+)([[:space:]]*=)/\1xroad.db.\2\3/' \
  /etc/xroad/db.properties
sed -E -i 's~^([[:space:]]*xroad\.db\.(serverconf|messagelog|op-monitor)\.hibernate\.connection\.url[[:space:]]*=[[:space:]]*jdbc:postgresql://)(\[[^]/?;&#,[:space:]]*\]|[^][/?;&#,:[:space:]]+):?(([,/?;&#[:space:]].*)?)$~\1\3:5432\4~' \
  /etc/xroad/db.properties
```

For example, `jdbc:postgresql://db1.example.org/serverconf?ssl=true&sslmode=require` becomes `jdbc:postgresql://db1.example.org:5432/serverconf?ssl=true&sslmode=require`, and `jdbc:postgresql://db1.example.org,db2.example.org:5433/serverconf` becomes `jdbc:postgresql://db1.example.org:5432,db2.example.org:5433/serverconf`.

**9. Fix duplicate identifiers.** Run the wizard's `tasks/migration/fix_serverconf_identifier_duplicates.sh` from the extracted installer (see [Get the wizard](#get-the-wizard)) as root. It removes duplicate rows from the `serverconf.identifier` table, before the package upgrade runs the database schema migration. If it fails, fix the rows by hand.

**10. Mask the X-Road units and upgrade the Security Server package.** Mask the units on both Ubuntu and RHEL, so that the package scripts do not start them before the migration. `xroad-secret-store-local` is not masked, because the TLS migration in step 11 needs OpenBao. Masking a unit that is not installed is harmless.

```bash
UNITS=(xroad-base xroad-signer xroad-confclient xroad-registry-proxy xroad-proxy xroad-proxy-ui-api
       xroad-monitor xroad-opmonitor xroad-auxiliary-service xroad-ds-identity-hub xroad-ds-control-plane)
systemctl mask "${UNITS[@]/%/.service}"
```

Then upgrade the packages. If the `xroad-opmonitor` package is installed, upgrade it in the same command so that the proxy and the operational monitoring daemon are upgraded together. Do the same with the country package found in step 6b (shown below as `xroad-connector-<cc>`). The package upgrade removes `xroad-autologin` and its default fetch-PIN script.

```bash
# Ubuntu
DEBIAN_FRONTEND=noninteractive apt-get install -y xroad-connector
# Ubuntu, when xroad-opmonitor is installed
DEBIAN_FRONTEND=noninteractive apt-get install -y xroad-connector xroad-opmonitor
# RHEL
dnf install -y xroad-connector
# RHEL, when xroad-opmonitor is installed
dnf install -y xroad-connector xroad-opmonitor
# Ubuntu, when a country package is installed
DEBIAN_FRONTEND=noninteractive apt-get install -y xroad-connector xroad-connector-<cc>
# RHEL, when a country package is installed
dnf install -y xroad-connector xroad-connector-<cc>
# Ubuntu, when xroad-opmonitor and a country package are installed
DEBIAN_FRONTEND=noninteractive apt-get install -y xroad-connector xroad-opmonitor xroad-connector-<cc>
# RHEL, when xroad-opmonitor and a country package are installed
dnf install -y xroad-connector xroad-opmonitor xroad-connector-<cc>
```

Verify the version actually changed:

```bash
# Ubuntu
dpkg-query -W -f='${Version}\n' xroad-connector
# RHEL
rpm -q --queryformat '%{VERSION}\n' xroad-connector
```

The output must now begin with `8.`.

**11. Migrate TLS material to the local secret store.** For each existing pair `/etc/xroad/ssl/{internal,proxy-ui-api,center-admin-service,management-service}.{crt,key}` write a JSON `{"certificate": "...", "privateKey": "..."}` payload to `POST <secret-store>/v1/xrd-secret/tls/<path>`, where `<path>` is `internal`, `admin-service` (used for both `proxy-ui-api` and `center-admin-service`), or `management-service`. Do not migrate `opmonitor.crt` and its key. Secret-store address and root token come from `/etc/xroad/services/secret-store-local.conf` (`XROAD_SECRET_STORE_{SCHEME,HOST,PORT,TOKEN}`).

**12. Run migration-CLI sub-steps.** A sub-command exits with an error when its source file is missing. The `if` checks in the script skip the optional ones. The Security Server needs no `--installation` option.

Every sub-command that writes properties or file contents to the database (`signer-devices`, `ini-to-db`, `properties-to-db`, `file-to-db`, `messagelog-key-mappings` and `set-property`) prints the list of properties it will write. It then asks `Proceed with migration? [y/N]`. Without a terminal this prompt fails. The script sets `XROAD_MIGRATION_AUTO_CONFIRM=true`, which answers yes. It writes the values right after it prints each list, so you cannot stop the write. A property that already exists in the database is overwritten, so running the script again overwrites the database values with the values from the files.

Save the following script to a file and run it with `bash`, so that `set -e` does not end your root shell and the secrets do not stay in it. The script stops at the first sub-command that exits with a non-zero status. It skips `override-securityserver-*.ini`, as the wizard does: X-Road 8 ships the country values inside the product, see [Edits in the country package settings file](#edits-in-the-country-package-settings-file).

```bash
set -euo pipefail
export XROAD_MIGRATION_AUTO_CONFIRM=true
CLI="java -jar /var/tmp/migration-cli.jar"
DB=/etc/xroad/db.properties

$CLI validate

if [ -f /etc/xroad/configuration-anchor.xml ]; then
  $CLI configuration-anchor /etc/xroad/configuration-anchor.xml "$DB"
fi

if [ -f /etc/xroad/devices.ini ]; then
  $CLI signer-devices /etc/xroad/devices.ini "$DB"
fi

for ini in /etc/xroad/conf.d/override-*.ini /etc/xroad/conf.d/local.ini; do
  case "$ini" in */override-securityserver-*.ini) continue ;; esac
  if [ -f "$ini" ]; then
    $CLI ini-to-db "$ini" "$DB"
  fi
done

if [ -f /etc/xroad/ssl.properties ]; then
  $CLI properties-to-db /etc/xroad/ssl.properties "$DB"
fi

# keyconf: always; the soft token PIN is needed only when a soft token keystore exists
if [ -f /etc/xroad/signer/softtoken/.softtoken.p12 ]; then
  read -rsp 'Soft token PIN: ' XROAD_MIGRATION_SOFTTOKEN_PIN; echo
  export XROAD_MIGRATION_SOFTTOKEN_PIN
fi
$CLI keyconf /etc/xroad/signer "$DB"
unset XROAD_MIGRATION_SOFTTOKEN_PIN

# signer-token-pins: only if a PIN source exists; the subshell keeps the secret store token out of this shell
if [ -f /usr/share/xroad/autologin/custom-fetch-pin.sh ] \
   || [ -f /usr/share/xroad/autologin/default-fetch-pin.sh ] \
   || [ -f /etc/xroad/autologin ]; then
  ( source /etc/xroad/services/secret-store-local.conf
    $CLI signer-token-pins )
fi

# acme.yml without the keystore password line, which X-Road 8 never reads
if [ -f /etc/xroad/conf.d/acme.yml ]; then
  ACME_YML=$(mktemp)
  grep -vE '^account-keystore-password:' /etc/xroad/conf.d/acme.yml > "$ACME_YML" || true
  $CLI file-to-db "$ACME_YML" "$DB" xroad.acme
  rm -f "$ACME_YML"
fi

# acme-account-keys: only when the keystore password (account-keystore-password in acme.yml) is known
if [ -f /etc/xroad/ssl/acme.p12 ]; then
  read -rsp 'ACME keystore password (empty to skip): ' XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD; echo
  if [ -n "$XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD" ]; then
    export XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD
    ( source /etc/xroad/services/secret-store-local.conf
      $CLI acme-account-keys /etc/xroad/ssl/acme.p12 "$DB" )
  fi
  unset XROAD_MIGRATION_ACME_KEYSTORE_PASSWORD
fi

if [ -f /etc/xroad/conf.d/mail.yml ]; then
  $CLI file-to-db /etc/xroad/conf.d/mail.yml "$DB" xroad.mail-notification
fi
```

The sub-steps below depend on your message log settings in `local.ini`. Run the ones that apply by hand, with the values from `[message-log]`. They write to the secret store, so source `/etc/xroad/services/secret-store-local.conf` in a subshell as in the script:

```bash
CLI="java -jar /var/tmp/migration-cli.jar"
$CLI pgp-keys /etc/xroad/conf.d/local.ini
$CLI messagelog-key-mappings <mapping-file> /etc/xroad/db.properties
XROAD_MIGRATION_MESSAGELOG_KEYSTORE_PASSWORD='<pw>' \
  $CLI messagelog-db-encryption-keys <keystore-path> <key-id>
```

Inspect the output of each command. **Treat any Java stack trace as a failure even if the process exits 0** — do not proceed if a step printed an exception. The wizard looks for the patterns `Error `, `Caused by:`, `Exception in ` and `<Class>Exception:` in the output, and the same patterns are reliable signals here.

Then apply the operator choices documented in [Operator choices](#operator-choices) via `set-property`, for example to preserve the X-Road 7 strict-identifier-checks behavior:

```bash
java -jar /var/tmp/migration-cli.jar set-property /etc/xroad/db.properties xroad.proxy.strict-identifier-checks false
```

**12a. Write the operational monitoring flag.** Set `xroad.proxy.addon.op-monitor.enabled` to `true` if the add-on was enabled in step 6a, otherwise to `false`. `--if-absent` keeps an existing value.

```bash
/usr/share/xroad/scripts/db_property.sh set xroad.proxy.addon.op-monitor.enabled true --if-absent
```

**12b. Write the DID and DSP ports.** Skip this step on a secondary node. Set the ports chosen in step 1b. A port equal to its default (7183 or 8183) needs no row, and `--if-absent` keeps an existing value. Each port is a number from 1024 to 65535, and the two ports must be different. The example uses 7190 and 8190:

```bash
/usr/share/xroad/scripts/db_property.sh set xroad.dsp.did-port 7190 --if-absent
/usr/share/xroad/scripts/db_property.sh set xroad.dsp.dsp-port 8190 --if-absent
```

Write the ports before `xroad-ds-identity-hub`, `xroad-ds-control-plane` and `xroad-proxy-ui-api` start, which is in step 13 because step 10 keeps them masked: a port cannot change after its DID is bound.

**13. Start X-Road services.** First unmask the units masked in step 10. Then reload systemd and apply the vendor presets.

```bash
UNITS=(xroad-base xroad-signer xroad-confclient xroad-registry-proxy xroad-proxy xroad-proxy-ui-api
       xroad-monitor xroad-opmonitor xroad-auxiliary-service xroad-ds-identity-hub xroad-ds-control-plane)
systemctl unmask "${UNITS[@]/%/.service}"
systemctl daemon-reload
for u in "${UNITS[@]}"; do systemctl preset "$u.service" || true; done
```

Then start the services:

```bash
for s in xroad-signer xroad-ds-identity-hub xroad-ds-control-plane xroad-proxy xroad-opmonitor xroad-monitor xroad-proxy-ui-api xroad-auxiliary-service; do
  systemctl cat "$s" >/dev/null 2>&1 || { echo "skip $s (not installed)"; continue; }
  systemctl start "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
done
```

**14. Clean up obsolete V7 files.** Once you have verified the upgrade (see [Post-upgrade verification](#post-upgrade-verification)) the following V7 files can be deleted — X-Road 8 no longer reads them. The list is the same as in [Cleanup](#cleanup).

First check which migration sub-steps you skipped. Do not delete the source file of a skipped sub-step: the configuration database does not have its content. The commands below delete `configuration-anchor.xml`, `devices.ini`, the `*.ini` files, `acme.yml` and `mail.yml`, so leave out of the commands the file of each skipped sub-step.

Note the message log keystore path next, because the later command deletes `local.ini`:

```bash
crudini --get /etc/xroad/conf.d/local.ini message-log messagelog-keystore 2>/dev/null || true
```

```bash
find /etc/xroad/conf.d -maxdepth 1 -name '*.ini' ! -name node.ini -delete
rm -f /etc/xroad/devices.ini /etc/xroad/configuration-anchor.xml
cd /etc/xroad/conf.d
rm -f confclient-logback.xml confclient-logback-service.xml confproxy-logback.xml op-monitor-logback.xml \
  proxy-logback.xml proxy-ui-api-logback.xml proxy-ui-api-logback-access.xml signer-logback.xml signer-console-logback.xml
rm -f addons/messagelog-archiver-logback.xml addons/monitor-logback.xml
rm -f acme.yml mail.yml /etc/xroad/db.properties.bak
rm -f /var/tmp/migration-cli.jar /var/tmp/migration-cli.jar.sha256
# Ubuntu: purge the removed xroad-* packages that left their configuration
dpkg-query -W -f='${db:Status-Abbrev} ${Package}\n' 'xroad-*' | awk '$1=="rc" {print $2}' | xargs -r dpkg --purge
```

`node.ini` stays, because it holds the node type. Delete the files that hold migrated secrets only when their migration finished:
- the PIN files `/etc/xroad/autologin` and `/usr/share/xroad/autologin/custom-fetch-pin.sh`, after `signer-token-pins` reported `Token PIN migration status: SUCCESS` or `PARTIAL_SUCCESS` and the signer logged `Autologin successful for token` since its last start (see check 5 in [Post-upgrade verification](ig-cs_x-road_v8_central_server_upgrade_guide.md#post-upgrade-verification) of the Central Server Upgrade Guide);
- the contents of the soft token directory `/etc/xroad/signer`, after `keyconf` succeeded. Empty the directory and keep it, because the X-Road 8 signer package owns it: `find /etc/xroad/signer -mindepth 1 -delete`;
- `/etc/xroad/ssl/proxy-ui-api.key` and `/etc/xroad/ssl/proxy-ui-api.p12`, after step 11 stored the TLS pair, which needs both `/etc/xroad/ssl/proxy-ui-api.crt` and `/etc/xroad/ssl/proxy-ui-api.key` (a keystore without a key file was not migrated, so keep it);
- `/etc/xroad/ssl/acme.p12`, after `acme-account-keys` succeeded;
- the message log keystore (the path you noted above), after `messagelog-db-encryption-keys` succeeded.

The pre-upgrade backup `/var/lib/xroad/xroad-pre-v8-backup-*.tar.gz` holds the token PIN and the private keys. Move it off this host or delete it.

## Post-upgrade verification

**1. Check all expected services are active:**

```bash
systemctl list-units --type=service --state=active 'xroad-*'
```

You should see `xroad-signer`, `xroad-ds-identity-hub`, `xroad-ds-control-plane`, `xroad-proxy`, `xroad-monitor`, `xroad-proxy-ui-api`, `xroad-auxiliary-service`, and `xroad-opmonitor` when the local operational monitoring daemon is used. It is normal for `xroad-confclient` to be stopped when it is not in the list, because it runs once and exits.

**2. Confirm the package version:**

```bash
# Ubuntu
dpkg-query -W -f='${db:Status-Abbrev} ${Package} ${Version}\n' 'xroad-*' | awk '$1!="rc" && $1!="un" && $1!="pn"'
# RHEL
rpm -qa 'xroad-*'
```

On Ubuntu, the filter hides only the lines with the status `rc` (removed, configuration files remain), `un` (known but not installed) and `pn` (purged). It does not hide a half-configured package (`iF`) or a package on hold (`hi`), so such a line is printed next to the `ii` lines (installed). Investigate every line that is not `ii`. The version in every line must begin with `8.`.

**3. Open the admin UI** at `https://<server>:4000/` and sign in. Verify clients, certificates, and global configuration are intact.

**4. Send a test request** through the Security Server (use your existing client tooling) and confirm a successful response.

**5. Inspect the upgrade log** for any warnings. The log file is written to the working directory from which the wizard was invoked, named `xroad-upgrade-<timestamp>.log` (the bootstrap one-liner places it next to where you ran the `curl ... | sudo bash` command).

**6. Check the dataspace publication.** The SYSTEM DID and the Dataspace Protocol (DSP) base URL of the Security Server are published on their own. The member DIDs wait until the management Security Server offers the management service `memberDidReg`. The operator of the management Security Server does that step once for the instance, with the Service Administrator role; the other Security Servers need no action. See [Enable memberDidReg on the management Security Server](ig-cs_x-road_v8_central_server_upgrade_guide.md#enable-memberdidreg-on-the-management-security-server) in the Central Server Upgrade Guide for the step and the symptoms.

## Post-upgrade Dataspace

X-Road 8 adds the dataspace services `xroad-ds-identity-hub` and `xroad-ds-control-plane`. After the upgrade, the server creates its dataspace participant contexts, gets its membership credentials from the Central Server and publishes its identity. Check this after the services are up.

**1. ACME challenges on port 80.** The admin service listens on port 80 for ACME challenge requests only when `xroad.proxy-ui-api.acme-challenge-port-enabled` is `true`. The default is `false`; the FI country profile sets it to `true`. Enable it if you use ACME and the challenge must arrive on port 80. Set it to `true` before you order the dataspace TLS certificate from an ACME authority in step 3. Set it as a system parameter in the admin UI (**Settings > System Parameters**) or from the command line, then restart `xroad-proxy-ui-api`:

```bash
/usr/share/xroad/scripts/db_property.sh set xroad.proxy-ui-api.acme-challenge-port-enabled true
systemctl restart xroad-proxy-ui-api
```

Port 80 must also be open, see [Prerequisites](#prerequisites).

**2. Identity hub host.** The decentralised identifiers (DIDs) of the server always use the registered address and the DID port. The identity hub host is the host in two URLs: the credential service URL, which the server publishes in its DID document, and the Security Token Service URL. It is also the default subject alternative name (SAN) of the dataspace TLS certificate. The identity hub host is always the registered address from global configuration, normalised to lower case. The server refuses an IPv6 address, because the host of a DID must be a DNS name. The registered address must contain only ASCII characters, because the DIDs carry it as registered. The registered address must not include a port. The server refuses a non-ASCII registered address and a registered address with a port. The participant contexts that are not bound yet show `participant_contexts[].identity_status` `REJECTED`. The participant contexts that are already bound keep `OK`.

There is no setting for the identity hub host. Other parties reach the credential service at the registered address. The Security Server itself calls the Security Token Service through its registered address. Both ports must answer at that address. The registered address must be a DNS name, because the dataspace TLS certificate does not support IP addresses as SANs. Provisioning starts only when the server has a registered address, because the DIDs always carry it. Without a registered address, `server.host_status` is `UNKNOWN`. See the [user guide](ug-ss_x-road_6_security_server_user_guide.md#272-host-status-and-mismatch-signals).

**3. Dataspace TLS certificate.** The identity hub and the control plane serve HTTPS on the ports 7183, 7184, 7185 and 8183 (or the ports you chose) with one dataspace TLS certificate. An upgraded server has none, and the server does not order the first one by itself. Until the server has one, these ports stay closed, the Central Server cannot fetch the DID document, and no membership credential is issued. The log files `/var/log/xroad/ds-identity-hub.log` and `/var/log/xroad/ds-control-plane.log` then say "Connector TLS certificate is not available yet". The services write this message to these files, not to the journal. Check the state, as an administrator:

```
GET /api/v1/ds-tls-certificate
```

On an upgraded server the answer is `"key_generated": false` and has no `certificate`. In the admin UI, the same state is on **Keys and certificates > Dataspace TLS Certificate**. Both ways start with a new key, which stays on the server:

- UI: **Re-create key**.
- API: `POST /api/v1/ds-tls-certificate/key`. The answer is 201.

Then get the certificate in one of two ways. Both use the identity hub host from step 2 as the host name `<public_hostname>`. Read it from the enrollment status, in the field `public_hostname`:

```
GET /api/v1/ds-tls-certificate/enrollment-status
```

The host must be a DNS name. The certificate must carry `<public_hostname>` as a DNS name, and the server does not support IP addresses as SANs.

**Order from an ACME certification authority.** This works when global configuration lists a dataspace TLS certification authority with an ACME server. Check `acme_available` and the names in `acme_cas` in the same answer. When `acme_available` is `true`, order the certificate:

- UI: **Order certificate**. The button shows only when the key exists and `acme_available` is `true`. Pick the certification authority and keep the filled-in names.
- API: `POST /api/v1/ds-tls-certificate/acme-order` with the body `{"ca_name": "<name from acme_cas>", "distinguished_name": "CN=<public_hostname>", "subject_alt_name": "<public_hostname>"}`. The call waits for the ACME server and answers 200 with the certificate details.

The ACME order uses the HTTP-01 challenge on port 80. It needs `xroad.proxy-ui-api.acme-challenge-port-enabled` set to `true` and a restart of `xroad-proxy-ui-api`, both done before the order, see step 1. Port 80 must also be reachable. `acme_available` does not check this setting, so without it the order fails at the challenge. The server then renews the certificate by itself.

**Sign a request with an approved certification authority.** Use this when no ACME authority is available, or when a specific authority must sign the certificate.

1. Generate the certificate signing request (CSR) and save it:
   - UI: **Generate CSR**, with the distinguished name and the subject alternative name.
   - API: `POST /api/v1/ds-tls-certificate/csr` with the body `{"name": "CN=<public_hostname>", "subject_alt_name": "<public_hostname>"}`. The answer is 200 with the CSR.
2. Have the dataspace TLS certification authority sign the CSR out of band. The certificate must carry `<public_hostname>` as a DNS name.
3. Upload the certificate, in PEM format, leaf certificate first:
   - UI: **Upload certificate**.
   - API: `POST /api/v1/ds-tls-certificate/certificate` as `multipart/form-data` with the file in the field `certificate`. The answer is 200 with the certificate details. The upload fails when the certificate is expired or its public key does not match the key on the server.

Do not create the key again after you have sent the CSR: the signed certificate fits only the key that made the CSR.

After the certificate is stored, the ports open within about 20 seconds. Check that the server listens on them:

```bash
ss -ltn '( sport = :7183 or sport = :7184 or sport = :7185 or sport = :8183 )'
```

Replace 7183 and 8183 with your DID and DSP ports when they differ from the defaults. The credentials reach `ISSUED` and the publication reaches `PUBLISHED` within a few minutes, see the next step.

**4. Provisioning status.** Call the admin REST API, as an administrator:

```
GET /api/v1/dataspace/provisioning-status
```

Expect:
- `participant_contexts[].credential_status` is `ISSUED` for every participant context. `ABSENT` means no credential request was made yet: the participant context does not exist, or global configuration lists no credential issuer. `ABSENT` also means that the last credential request was issued, but the identity hub holds no credential for the member. `PENDING` means a credential request is in flight, or is retried because the member sign certificate is not usable yet. `ERROR` means the last credential request failed. There is no limit on the number of requests: the identity hub sends a new request after a pause that grows with each finished request of the participant context, from 20 seconds to at most 15 minutes. After you fix the cause, the server requests the credential again by itself within about 15 minutes. You do not need to delete the member client and add it again. The 15 minutes do not apply to a credential that the identity hub holds. The identity hub renews an `EXPIRED` credential by itself. The identity hub checks an `UNUSABLE` credential again by itself (not one that is still being issued), and the status changes when a check gives a new result. A `REVOKED` credential does not change by itself, and the server requests no new credential for it. If `ABSENT`, `PENDING` or `ERROR` stays, see [Troubleshooting](#troubleshooting).
- `server.publication_state` is `PUBLISHED`. The states are `NOT_SENT`, `SUBMITTED` (accepted by the Central Server, not yet in global configuration), `PUBLISHED` and `REJECTED`. `server.publication_reason` gives the reason when it is not `PUBLISHED`.
- `server.host_status` is not `UNKNOWN`. While it is `UNKNOWN`, the server has no usable registered address and no participant context is bound. The causes are: this Security Server is not registered yet, or the Security Server owner is not initialised; or global configuration is unavailable (the registered address cannot be read); or the registered address is known but cannot be used (it is not ASCII, it is an IPv6 address, or it is not a valid host name). A registered address with a port does not show `UNKNOWN`: the host status is `OK`, or `DIFFERS` when participant contexts are already bound at another host, but the server refuses provisioning for all participant contexts. The participant contexts that are not bound yet show `identity_status` `REJECTED`. The participant contexts that are already bound keep `OK`, although they are not provisioned either. See the [user guide](ug-ss_x-road_6_security_server_user_guide.md#272-host-status-and-mismatch-signals) for the host status values. Fix the cause.

## Rollback

The upgrade migrates configuration files and signer state in place, the package set is replaced, and TLS material is copied into the local secret store. Once steps 8–12 have run, the only fully-supported rollback paths are:

**Snapshot restore (recommended).** If you took a host snapshot before the upgrade (LXD, hypervisor, or cloud-provider), restore it. This reverts the filesystem, services, and databases to their pre-upgrade state in one step.

```bash
# LXD example
lxc stop <container>
lxc restore <container> <pre-upgrade-snapshot-name>
lxc start <container>
```

**Restore `/etc/xroad` and the databases from backup.** If no snapshot is available, restore the pre-upgrade Security Server backup (configuration, databases, signer keys) on top of a freshly-reinstalled X-Road 7.8 host, then downgrade or reinstall the V7 packages from a known-good 7.8.x repository. The wizard's automatic `/var/lib/xroad/xroad-pre-v8-backup-*.tar.gz` covers `/etc/xroad` only — the databases and message log must come from your own backup.

**The wizard halts before destructive change when preflight fails.** Steps 1 to 7 (version gate, preflight, port choice, migration-CLI download, /etc/xroad backup, OpenBao repo setup, op-monitor state and country package recording, service stop) all run before the V8 repository switch and package upgrade. If any of them fails, the host can be returned to its pre-upgrade state without a rollback procedure:

- Remove the OpenBao sources file added in step 6 if you want to undo the repo change.
- Restart services with `systemctl start xroad-signer xroad-proxy xroad-opmonitor xroad-monitor xroad-proxy-ui-api`.
- `sudo rm -rf /var/lib/xroad-upgrade` resets the wizard state so a future re-run starts fresh. This is safe only while the packages are still 7.8, see [Resuming after a failed run](#resuming-after-a-failed-run).

If step 8a succeeded but a later step failed, restore `/etc/xroad/db.properties.bak` over `/etc/xroad/db.properties`, as long as the packages are not upgraded.

**If step 8 or a later step failed while the packages are still 7.8,** restore the V7 package repository:

- Ubuntu: copy the oldest `/etc/apt/sources.list.d/xroad.list.v7.bak.<timestamp>` over `/etc/apt/sources.list.d/xroad.list`, then run `apt-get update`. Use the oldest file, because a newer one can already hold the V8 repository.
- RHEL: copy each `/etc/yum.repos.d/xroad*.repo.v7.bak.<timestamp>` back to the same name without the `.v7.bak.<timestamp>` suffix. Then remove the V8 repository file that step 8 added with `dnf config-manager --add-repo <V8 repository URL>`. The URL is `XROAD_REPO_URL_OVERRIDE` when that is set, else `<XROAD_REPO_BASE_URL>/<XROAD_REPO_MAIN>`; the wizard log line `Adding V8 X-Road repository: <URL>` shows it. For a URL that ends in `.repo`, the file has the name of the downloaded file. For any other URL, dnf names the file after the URL and writes the URL as its `baseurl`: find it with `grep -l '<V8 repository URL>' /etc/yum.repos.d/*.repo`.

**If step 10 started,** the X-Road units can still be masked. Before you run `systemctl start`, set the `UNITS` list as in [step 10 of the manual procedure](#manual-upgrade-procedure), unmask the units and reload systemd:

```bash
systemctl unmask "${UNITS[@]/%/.service}"
systemctl daemon-reload
```

The upgrade does not support a package-level downgrade as a primary rollback strategy.

## Upgrading External Operational Monitoring Daemon Host

An external operational monitoring daemon runs on a host that is not the Security Server. This chapter describes how to upgrade an X-Road 7 external daemon host. The upgrade wizard does not upgrade this host. To install a new external host and to configure the daemon, see section [15.3](ug-ss_x-road_6_security_server_user_guide.md#153-external-operational-monitoring-daemon) of the [Security Server User Guide](ug-ss_x-road_6_security_server_user_guide.md).

### Upgrading from X-Road 7

This section describes how to upgrade an X-Road 7.8 external operational monitoring daemon host and its Security Server together. X-Road 8 does not read `op-monitor.ini` or `local.ini`: the external host gets a settings file and a new TLS identity.

The monitoring gap starts in step 1 and ends in step 4. Without a running daemon, the Security Server buffers the operational monitoring records in memory, drops the oldest records when the buffer is full, and loses the buffered records at the proxy restart. Do steps 2 to 4 without a pause.

**Prerequisites**

- The external host gets the same X-Road 8 version as the Security Server.
- Java 25 is the default Java on the external host.
- The external host has PostgreSQL 15 or later on 127.0.0.1.
- You have saved the effective `[op-monitor]` values of the X-Road 7 daemon from `/etc/xroad/conf.d/local.ini` and `/etc/xroad/conf.d/op-monitor.ini`, including a package manager backup copy such as `op-monitor.ini.rpmsave`. The package upgrade does not keep an edited `op-monitor.ini` in use.

**Steps**

1. **External host.** Stop the X-Road 7 daemon and keep it from starting again:

   ```bash
   systemctl disable --now xroad-opmonitor
   ```

2. **Security Server.** Upgrade the Security Server with the wizard, as described in [Upgrade with the wizard](#upgrade-with-the-wizard). Then read the channel host and port that the wizard migrated:

   ```bash
   /usr/share/xroad/scripts/db_property.sh get xroad.common-rpc.channel.op-monitor.host
   /usr/share/xroad/scripts/db_property.sh get xroad.common-rpc.channel.op-monitor.port
   ```

   A command that exits with status 1 has no row: the default value (`127.0.0.1` or `2081`) applies. If the wizard log file has a `[WARN] op-monitor host` line, see [Operational monitoring](#operational-monitoring). The channel host must be an address on which the external daemon listens, and the channel port must be the listening port of the daemon. If they are not, for example because the X-Road 7 `host` was absent or only in `op-monitor.ini` and the channel host is `127.0.0.1`, also do step 6 of section 15.3.1 in step 4.

3. **External host.** Do these actions in this order:

   1. Switch the X-Road package repository from X-Road 7 to X-Road 8, as in step 8 of the [Manual upgrade procedure](#manual-upgrade-procedure).

   2. **Required: prefix the database keys.** Copy the file `/etc/xroad/db.properties`, then rename the unprefixed `op-monitor.hibernate.*` keys to `xroad.db.op-monitor.hibernate.*`:

      ```bash
      cp -p /etc/xroad/db.properties /root/db.properties.x7
      sed -E -i 's/^([[:space:]]*)op-monitor\.hibernate\./\1xroad.db.op-monitor.hibernate./' /etc/xroad/db.properties
      ```

      Do this before the package upgrade. If you skip it, the upgrade of the `xroad-opmonitor` package on Ubuntu stops with an error. On RHEL the upgrade finishes, but the daemon has a wrong database password. To roll back to X-Road 7, restore the copy `/root/db.properties.x7` over `/etc/xroad/db.properties`.

   3. Upgrade the packages in one transaction that also removes the X-Road 7 `xroad-confclient`, which the external host does not need. On Ubuntu:

      ```bash
      DEBIAN_FRONTEND=noninteractive apt-get install -y --purge xroad-opmonitor xroad-database-local xroad-confclient-
      ```

      On RHEL, write the transaction into a file and run it with `dnf shell`:

      ```bash
      cat > /root/opmonitor-upgrade.dnf <<'EOT'
      remove xroad-confclient
      install xroad-opmonitor xroad-database-local
      run
      EOT
      dnf shell -y /root/opmonitor-upgrade.dnf
      ```

      The upgraded daemon stays disabled and stopped. The transaction keeps `/etc/xroad/db.properties` and the database.

   4. Do steps 2 to 5 of section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide. The certificate must carry the address that the Security Server uses to connect to this host: the channel host from step 2 if it is an address of this host, otherwise the address that step 4 sets. Write the settings file from the saved X-Road 7 values, as shown in **Settings carry-over** below. The upload of the daemon CA to the Security Server, which is part of step 3 there, is step 4 here.

      **Firewall:** open the listening port of the daemon (2081 by default). Do not use the X-Road 7 port 2080: the daemon does not listen on it.

   5. Enable the daemon so that it starts after a reboot:

      ```bash
      systemctl enable --now xroad-opmonitor
      ```

4. **Security Server.** Do steps 3 (the upload of the daemon CA), 6, 7 and 8 of section [15.3.1](ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of the Security Server User Guide, in this order. Skip step 6 when the channel host and port from step 2 are already the address and the listening port of the external daemon: the wizard has set them and the add-on flag. The monitoring gap ends when the proxy has restarted.

5. **Verify.** In the Security Server user interface, open **Diagnostics** > **Traffic** and run a query. The query must return the records of a test request sent after step 4. On the external host, check that `systemctl is-active xroad-opmonitor` prints `active`. Then delete the key copy:

   ```bash
   rm /root/db.properties.x7
   ```

**Settings carry-over**

Write these X-Road 7 `[op-monitor]` values in the settings file. Do not copy `op-monitor.ini` or `local.ini`: an `.ini` file is not valid as a settings file.

| X-Road 7 setting | Settings file |
|---|---|
| `host` | `xroad.op-monitor.rpc.listen-address` |
| `grpc-port` | `xroad.op-monitor.rpc.port` (2081 by default) |
| `keep-records-for-days`, `clean-interval`, `max-records-in-payload`, `records-available-timestamp-offset-seconds`, `health-statistics-period-seconds` | The same names with the prefix `xroad.op-monitor.` |

The daemon does not use the X-Road 7 REST, TLS and HTTP-timeout settings. If you raised the X-Road 7 timeouts, raise `xroad.common-rpc.channel.op-monitor.deadline-after` on the Security Server instead.

After the verify step, the X-Road 7 op-monitor key files and the `*.ini` files are no longer used.

## Troubleshooting

**Log files:**

- Wizard log: `xroad-upgrade-<timestamp>.log` in the directory where the wizard was invoked (overridable via `XROAD_INSTALLER_LOG_FILE`).
- Migration-CLI output: captured in the wizard log.
- Service logs: `/var/log/xroad/*.log`, for example `signer.log`, `proxy.log`, `confclient.log`, `ds-identity-hub.log` and `ds-control-plane.log`. Several log files have new names in X-Road 8: see the appendix [X-Road 8 artifact names](#x-road-8-artifact-names).
- Unit start failures and console output: the systemd journal, for example `journalctl -u xroad-signer`.

**Sentinel files (resume after partial failure):**

```bash
ls /var/lib/xroad-upgrade/
```

Each `step-<id>.done` represents a completed migration-CLI sub-step, and each `phase-<name>.done` a completed phase. A `step-<id>.done` matters only while `phase-migration.done` is missing: deleting it then makes the wizard run that sub-step again. Once the migration phase is done, step 12 does not run again, so deleting a sentinel does not make the wizard run the sub-step again (it only makes step 14 keep that sub-step's secret files), and a sub-step that you declined is not offered again. Do not delete the directory after the package step: the wizard then refuses to continue, see [Resuming after a failed run](#resuming-after-a-failed-run).

**Common failure patterns:**

| Symptom | Likely cause | Resolution |
|---|---|---|
| `requires X-Road 7.8.x. Detected version: …` | Server is not on 7.8.x | Bring the server to 7.8.x first |
| `migration-cli.jar sha256 verification failed`, or `curl failed to download migration-cli checksum` | Corrupt or partial download, wrong URL, or no `<URL>.sha256` file next to a self-built jar | Confirm `XROAD_MIGRATION_CLI_URL` and that `<URL>.sha256` is published next to the jar, then re-run. Step 2 deletes the downloaded jar and its checksum file when a check fails. The next run, a fresh run or a resume, downloads and checks the jar again, also with a new `XROAD_MIGRATION_CLI_URL`. |
| `Could not connect to PostgreSQL at <host>:<port>` (preflight) | Auth or networking issue against the serverconf DB, or the `psql` client is missing (`The psql client is not installed …`) | Confirm `db.properties` credentials, that PostgreSQL is running, that the configured host and port are reachable, and that `psql` is installed |
| `The stored apt answer xroad-common/database-host is <answer>, but the serverconf URL in /etc/xroad/db.properties names the database <host list>` (preflight, Ubuntu) | The stored apt answer names another database host list than the `serverconf` URL. The wizard compares the two lists entry by entry, in order. The Ubuntu packages create the `openbao`, `ds-control-plane` and `ds-identity-hub` databases on the host in the answer, so they would be on another server than `serverconf` | Run the `debconf-set-selections` command that the message prints, then re-run the wizard |
| `The stored apt answer xroad-common/database-host is <answer>, which has no port` (preflight, Ubuntu) | The first host of the answer has no port. The Ubuntu packages read the port from the answer and fail with an invalid port | Run the `debconf-set-selections` command that the message prints, then re-run the wizard |
| `The serverconf database host <host> is not on this host, so the upgrade treats the database as remote` (preflight) | The database is remote, and `/etc/xroad/xroad.properties` (or `/etc/xroad.properties` when the first does not exist) has no `postgres.connection.password`. The package step would create the new databases through the local socket instead of on the remote host | Add `postgres.connection.user` and `postgres.connection.password` of the database master user to the file named in the message. A new file needs owner `root` and mode 600. Then re-run the wizard |
| `Secret store config not found at /etc/xroad/services/secret-store-local.conf` (TLS migration step) | `xroad-secret-store-local` is not installed or the package install step did not complete | Re-run from the failed step; verify the package was installed by step 10 |
| `Connection to <secret-store> failed` (TLS migration step) | OpenBao is not running or not reachable | Verify `systemctl status` for the OpenBao service and that the host/port in `secret-store-local.conf` is correct |
| `Unattended mode: export XROAD_MIGRATION_SOFTTOKEN_PIN before running` | `keyconf` sub-step needs the soft token PIN | Supply the PIN via env, config file, or env file (see [Secrets in unattended mode](#secrets-in-unattended-mode)) |
| `Migration CLI step '<step>' reported an error: …` | The migration-CLI itself printed a stack trace | Inspect the log; fix the underlying issue (for example a malformed `local.ini`); re-run the wizard — completed sub-steps are skipped |
| `Service <name> did not stop within 60 seconds` | A service is stuck or has long-running connections | Investigate with `systemctl status <name>`; once stopped manually, re-run the wizard. This happens before the package step, so the wizard starts again from the beginning |
| `xroad-database-remote needs a PostgreSQL client of version 15 or newer, and dnf offers none on this RHEL 9 host` (preflight) | The host has no PostgreSQL client of version 15 or newer, because the `postgresql:16` module stream is not enabled, or the package repositories are not reachable | Run `sudo dnf module enable postgresql:16`, check that the repositories are reachable, and re-run the wizard. When the message also names `postgresql-server`, handle the local PostgreSQL server first, because the stream change upgrades it |
| `Package manager reported success but xroad-connector version did not change` | V8 repository has no package for your CPU architecture, or the repo URL points to a wrong distribution | Verify `XROAD_REPO_BASE_URL` and `XROAD_REPO_MAIN`, confirm packages exist for your `dpkg --print-architecture` / `uname -m` |
| PIN migration skipped: `No token PIN source found (checked … custom-fetch-pin.sh, … default-fetch-pin.sh and /etc/xroad/autologin)` | None of the three PIN sources exists, so `signer-token-pins` did nothing. The package upgrade removes `xroad-autologin` and its default script, so a PIN file that was lost or never created leaves no source | Restore `/etc/xroad/autologin` or the custom script from the `/etc/xroad` backup, or log in to the token by hand after the upgrade. |
| `The migration CLI at <URL> does not read the token PIN file /etc/xroad/autologin, which is the only source of the token PIN on this host` (step 2) | The host has only the PIN file `/etc/xroad/autologin`, no custom fetch-PIN script, and the downloaded `migration-cli.jar` cannot read the PIN file. The wizard removes the downloaded jar and stops. On a fresh run it stops before it changes the system. On a resume, the earlier steps have already changed the system | Set `XROAD_MIGRATION_CLI_URL` to the `migration-cli.jar` of the X-Road 8 release you are upgrading to (with its `.sha256` file), see [Before you start](#before-you-start), and re-run the wizard |
| `X-Road <8.x> is installed, but /var/lib/xroad-upgrade has no record that this wizard finished its package step` | The package step stopped half-way, or the server was upgraded by other means | For a stopped package step, follow the recovery steps in [Resuming after a failed run](#resuming-after-a-failed-run) |
| `Package upgrade failed. V8 repo is active.` (step 10) | A package script failed, memory ran out, or the connection dropped | If the Connector package is still at 7.8, fix the cause and re-run the wizard. If it is 8.x, follow the recovery steps in [Resuming after a failed run](#resuming-after-a-failed-run) |
| `participant_contexts[].credential_status` stays `ABSENT`, `PENDING` or `ERROR`, or `server.publication_state` stays `NOT_SENT` or `SUBMITTED` | The server has no dataspace TLS certificate, so the DID port and the other dataspace ports are closed (`GET /api/v1/ds-tls-certificate` shows `"key_generated": false` or no `certificate`), or the identity hub host is unknown or not reachable by the Central Server, or global configuration does not list a credential issuer yet, or the member sign certificate is not usable yet | Give the server a dataspace TLS certificate, see step 3 of [Post-upgrade Dataspace](#post-upgrade-dataspace). Then read `server.host_status` and `server.publication_reason` in the provisioning status. Check the identity hub host (step 2), the DID port 7183 (or your chosen port) from the Central Server, and the log files `/var/log/xroad/ds-identity-hub.log` and `/var/log/xroad/ds-control-plane.log`. Check that the member sign certificate is active and that its OCSP response is good. After you fix any cause, the next credential request follows by itself within about 15 minutes: there is no limit on the number of requests, and the pause between requests grows with each finished request of the participant context, from 20 seconds to at most 15 minutes. You do not need to delete the member client and add it again. See [Post-upgrade Dataspace](#post-upgrade-dataspace) |
| `server.publication_state` is `REJECTED` | The Central Server refused the published values with a final reason | Read `server.publication_reason`, fix the cause and check the status again |
| A log file such as `/var/log/xroad/confclient.log` or `/var/log/xroad/opmonitor.log` is empty or missing, or your log shipping and alert rules find nothing | Several log files have new names, for example `confclient.log` and `opmonitor.log`. The old log files stay on the disk and get no new lines | Change your log shipping, monitoring and alert rules to the new names in the appendix [X-Road 8 artifact names](#x-road-8-artifact-names). Archive or delete the old log files when you no longer need them |

**Getting help:**

X-Road is an open source project. Open a GitHub issue at <https://github.com/nordic-institute/X-Road/issues> with the wizard log attached and the contents of `/var/lib/xroad-upgrade/`.

## X-Road 8 artifact names

X-Road 8 renames the Security Server, the Central Server and the Configuration Proxy. The `xroad-` package prefix stays, so repository filters and `xroad-*` patterns keep working. Country suffixes stay ISO codes.

On an upgrade from X-Road 7.x on Debian and Ubuntu, each old package name is shipped once more in X-Road 8.0 as an empty transitional package. It depends on the renamed package at the same version. `apt upgrade` installs the renamed package. `apt-get upgrade` never installs a new package, so it holds the transitional package back; install the renamed package by name instead. Remove the transitional package after the upgrade.

On Red Hat Enterprise Linux, there are no transitional packages. The renamed package obsoletes the old package, so `yum update` replaces it.

The renamed systemd units keep their old names as aliases through X-Road 8.x, so `systemctl restart xroad-center` and similar commands still work. The command `/usr/bin/xroad-confproxy` has no alias. Use the new names in your own scripts and documentation.

| Kind | Old name | New name |
|---|---|---|
| Package | `xroad-securityserver` | `xroad-connector` |
| Package | `xroad-securityserver-{ee,fi,fo,is}` | `xroad-connector-{ee,fi,fo,is}` |
| Package | `xroad-centralserver` | `xroad-registry` |
| Package | `xroad-centralserver-monitoring` | `xroad-registry-monitoring` |
| Package | `xroad-center` | `xroad-registry-core` |
| Package | `xroad-center-management-service` | `xroad-registry-management-service` |
| Package | `xroad-center-registration-service` | `xroad-registry-registration-service` |
| Package | `xroad-confproxy` | `xroad-registry-proxy` |
| systemd unit | `xroad-center.service` | `xroad-registry-core.service` |
| systemd unit | `xroad-center-management-service.service` | `xroad-registry-management-service.service` |
| systemd unit | `xroad-center-registration-service.service` | `xroad-registry-registration-service.service` |
| systemd unit | `xroad-confproxy.service` | `xroad-registry-proxy.service` |
| Command | `/usr/bin/xroad-confproxy` | `/usr/bin/xroad-registry-proxy` |
| Log file | `/var/log/xroad/configuration_client.log` | `/var/log/xroad/confclient.log` |
| Log file | `/var/log/xroad/op-monitor.log` | `/var/log/xroad/opmonitor.log` |
| Log files | `/var/log/xroad/clientproxy_access.log` and `serverproxy_access.log` | `/var/log/xroad/clientproxy-access.log` and `serverproxy-access.log` |
| Log file | `/var/log/xroad/proxy_ui_api_access.log` | `/var/log/xroad/proxy-ui-api-access.log` |
| Log file | `/var/log/xroad/proxy_ui_api.log` | `/var/log/xroad/proxy-ui-api.log` |
| Log file | `/var/log/xroad/messagelog-archiver.log` | `/var/log/xroad/message-log-archiver.log` |
| Log file, 8.0.0-rc1 name | `/var/log/xroad/auxiliary_service.log` | `/var/log/xroad/auxiliary-service.log` |
| Log file | `/var/log/xroad/confproxy.log` | `/var/log/xroad/registry-proxy.log` |
| Container image | `ss-<component>` | `connector-<component>` |
| Container image | `ss-baseline-*` | `connector-baseline-*` |
| Container image | `configuration-proxy` | `registry-proxy` |
| Container image | `baseline-configuration-proxy` | `baseline-registry-proxy` |
| Container image | `central-server-dev` | `registry-dev` |
| Container image | Sidecar image `xroad-security-server-sidecar`, published as `xroad8-security-server-sidecar` | `xroad-connector-sidecar` |
| Helm chart | `security-server` | `connector` |
| Helm chart | `configuration-proxy` | `registry-proxy` |
| Helm chart | `central-server` (development only) | `registry` |

## References

1. [Security Server Installation Guide for Ubuntu / RHEL](ig-ss_x-road_v8_security_server_installation_guide.md)
2. [Security Server User Guide](ug-ss_x-road_6_security_server_user_guide.md)
3. [X-Road Terms and Abbreviations](../terms_x-road_docs.md)
