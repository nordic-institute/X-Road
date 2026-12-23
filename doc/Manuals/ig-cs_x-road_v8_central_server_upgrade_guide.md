# Central Server Upgrade Guide: X-Road 7.8 to X-Road 8 <!-- omit in toc -->

**X-ROAD 8**

Version: 1.15
Doc. ID: IG-CS-8-UPGRADE

---

## Version history <!-- omit in toc -->

| Date       | Version | Description                                    | Author             |
|------------|---------|------------------------------------------------|--------------------|
| 19.05.2026 | 1.0     | Initial version                                | Egidijus Milierius |
| 11.11.2026 | 1.1     | Carry the node name before the package upgrade | Ričardas Bučiūnas  |
| 12.11.2026 | 1.2     | Keep db.properties; add `--installation=cs`    | Ričardas Bučiūnas  |
| 24.11.2026 | 1.3     | Close the gaps found on a test upgrade         | Andres Rosenthal   |
| 27.11.2026 | 1.4     | Update supported Ubuntu versions               | Petteri Kivimäki   |
| 27.11.2026 | 1.5     | Fix steps 11 and 13 and checks 2, 5 and 8; add step 14, a troubleshooting row and the autologin purge; move the cleanup after the verification | Andres Rosenthal   |
| 30.11.2026 | 1.6     | Added the memberDidReg step                    | Justas Samuolis    |
| 08.12.2026 | 1.7     | Added the appendix [X-Road 8 artifact names](#x-road-8-artifact-names) | Egidijus Milierius |
| 08.12.2026 | 1.8     | Used the Registry package and unit names after the package upgrade | Egidijus Milierius |
| 10.12.2026 | 1.9     | Add the cluster upgrade path and the known issues | Ričardas Bučiūnas  |
| 11.12.2026 | 1.10    | Fix the cluster path: 7.8.3 only, node settings, rollback, Issuer Service restart, troubleshooting | Ričardas Bučiūnas  |
| 12.12.2026 | 1.11    | Add the software token login and the Issuer Service set-up to the single-node path | Ričardas Bučiūnas  |
| 14.12.2026 | 1.12    | Corrected the appendix [X-Road 8 artifact names](#x-road-8-artifact-names): the upgrade on Debian and on Red Hat, and the command `xroad-registry-proxy`; marked the X-Road 7.8 names in the version checks and in the service stop step | Egidijus Milierius |
| 16.12.2026 | 1.13    | Download addresses of the 8.0.0-rc1 migration-CLI jar; removed the note on the beta jar | Eneli Reimets      |
| 21.12.2026 | 1.14    | The log and logback files of `xroad-registry-core`, `xroad-registry-registration-service` and `xroad-registry-management-service` are named after the services: step 13, troubleshooting and the appendix [X-Road 8 artifact names](#x-road-8-artifact-names) | Justas Samuolis    |
| 22.12.2026 | 1.15    | Migrated values such as `yes`, `1` and `on` of `backup-encryption-enabled` now turn backup encryption on: step 11 | Justas Samuolis    |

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
- [Manual upgrade procedure](#manual-upgrade-procedure)
- [Log in the software token](#log-in-the-software-token)
- [Set up the Issuer Service](#set-up-the-issuer-service)
- [Enable memberDidReg on the management Security Server](#enable-memberdidreg-on-the-management-security-server)
- [Post-upgrade verification](#post-upgrade-verification)
- [Clean up after verification](#clean-up-after-verification)
- [Upgrade a Central Server cluster](#upgrade-a-central-server-cluster)
  - [Cluster prerequisites](#cluster-prerequisites)
  - [Before the window](#before-the-window)
  - [In the window](#in-the-window)
  - [After the upgrade](#after-the-upgrade)
  - [Join a fresh node to an upgraded node](#join-a-fresh-node-to-an-upgraded-node)
  - [Rollback of a cluster](#rollback-of-a-cluster)
- [Known issues](#known-issues)
- [Rollback](#rollback)
- [Troubleshooting](#troubleshooting)
- [X-Road 8 artifact names](#x-road-8-artifact-names)
- [References](#references)

## Overview

This guide walks you through upgrading an existing X-Road 7.8 Central Server to X-Road 8. There is no Central Server upgrade wizard; the procedure documented here drives `migration-cli.jar` and the package manager directly.

### What this guide covers

- Single-node Central Server instances installed from native packages (DEB on Ubuntu)
- Central Server clusters installed from native packages, upgraded from X-Road 7.8.3 ([Upgrade a Central Server cluster](#upgrade-a-central-server-cluster))
- Step-by-step manual procedure
- Logging in the software token and setting up the Issuer Service after the upgrade
- Enabling the `memberDidReg` management service on the management Security Server
- Post-upgrade verification
- Rollback options

### What this guide does not cover

- **Security Server upgrades** — see [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
- **Setting up a new cluster** — see the [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md).
- Upgrade from X-Road versions older than 7.8.3 — must first be brought to 7.8.3

### Disclaimer

Pre-release X-Road 8 software may behave differently from the final X-Road 8.0 release. **Central Server upgrades are operator-driven**; gaps in the procedure may exist and should be reported as GitHub issues.

## Prerequisites

| Requirement | Notes |
|---|---|
| Operating system | Ubuntu Server 24.04 LTS |
| Current X-Road version | 7.8.3. Earlier versions, including 7.8.0 to 7.8.2, must first be upgraded to 7.8.3. |
| PostgreSQL major version | 15 or newer for the `centerui` database |
| Java | Java 25 must be installable from the OS package repositories (the X-Road 8 packages depend on it). [Step 8](#step-8) installs it before the package upgrade, because `migration-cli.jar` needs it. |
| Network reachability | Outbound HTTPS to `https://artifactory.niis.org` (X-Road 8 packages, GPG key, migration CLI), `https://pkgs.openbao.org` (OpenBao packages) and `https://openbao.org` (OpenBao signing key, [step 5](#step-5)) |
| Hardware | See the hardware requirements in [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#23-requirements-to-the-central-server) section 2.3. |
| Root / sudo access | Required for all steps |
| Backup | A current backup of the Central Server (configuration, `centerui` database, signer keys) is **mandatory** |

Verify the current version:

```bash
dpkg-query -W -f='${Version}\n' xroad-center
```

The output must begin with `7.8.3`. The package `xroad-center` is the 7.8 name of `xroad-registry-core`.

## Before you start

1. **Take a full backup.** Use the standard Central Server backup tooling, capture both the `centerui` database and `/etc/xroad/`. Copy the archive off the host. There is no automatic pre-upgrade snapshot for the Central Server upgrade.
2. **Take a host snapshot if possible** (LXD, hypervisor, cloud-provider). This is the only fully-supported rollback path — see [Rollback](#rollback).
3. **Notify federated members.** Global configuration distribution will be unavailable while the Central Server is stopped. Plan a maintenance window.
4. **Stage the migration-CLI artifact.** Use the `migration-cli.jar` that is published with the X-Road 8 release you install. This command set downloads the published jar and checks its checksum:
   ```bash
   curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar       -o /var/tmp/migration-cli.jar
   curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar.sha256 -o /var/tmp/migration-cli.jar.sha256
   ( cd /var/tmp && awk '{print $1"  migration-cli.jar"}' migration-cli.jar.sha256 | sha256sum -c - )
   chmod 600 /var/tmp/migration-cli.jar
   ```

   If no jar is published for your release yet, build it from the same commit as the X-Road 8 packages. Run `./gradlew :tool:migration-cli:shadowJar` in the `src/` directory of the X-Road source tree. The jar is created under `src/tool/migration-cli/build/libs/`. Copy it to `/var/tmp/migration-cli.jar` on the Central Server and run `chmod 600` on it. A jar you built has no published checksum, so skip the checksum check.

## Manual upgrade procedure

Run all commands as root.

<a id="step-1" class="anchor"></a>**1. Verify version.**

```bash
dpkg-query -W -f='${Version}\n' xroad-center
```

Confirm the output begins with `7.8.3`. Stop here if it does not. `xroad-center` is the 7.8 name of the package `xroad-registry-core`.

<a id="step-2" class="anchor"></a>**2. Snapshot /etc/xroad.**

```bash
TS=$(date +%Y-%m-%d_%H%M%S)
tar -czf "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" -C /etc xroad
chmod 600 "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz"
mv "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" /var/lib/xroad/
```

<a id="step-3" class="anchor"></a>**3. Back up db.properties.** Keep a `.bak` of the original. Do not edit `/etc/xroad/db.properties`: X-Road 8 reads it in the same format as X-Road 7.8.

```bash
cp -p /etc/xroad/db.properties /etc/xroad/db.properties.bak
```

<a id="step-4" class="anchor"></a>**4. Verify PostgreSQL version.** Read the `centerui` JDBC URL from the `spring.datasource.url` key in `/etc/xroad/db.properties`. Read the `psql` user and password from the `spring.datasource.username` and `spring.datasource.password` keys in the same file. Then connect:

```bash
PGPASSWORD='<centerui-password>' \
  psql -w -h <host> -p <port> -U <centerui-user> -d postgres \
  -tAc 'SHOW server_version_num'
```

The numeric server version divided by 10000 must be ≥ 15.

<a id="step-5" class="anchor"></a>**5. Configure the OpenBao package repository.**

```bash
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc \
  -o /usr/share/keyrings/openbao-keyring.asc
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb stable main" \
  > /etc/apt/sources.list.d/openbao.list
apt-get update
```

<a id="step-6" class="anchor"></a>**6. Stop all Central Server services.**

```bash
mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
  --no-legend --plain | awk '{print $1}')
for s in "${SERVICES[@]}"; do
  systemctl stop "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
done
```

The Central Server service set of X-Road 7.8 typically includes `xroad-center`, `xroad-center-management-service`, `xroad-center-registration-service` and `xroad-signer`. These are the 7.8 unit names. nginx runs as `nginx`, not as an `xroad-*` unit, so this step does not stop it.

<a id="step-7" class="anchor"></a>**7. Switch the X-Road package repository from V7 to V8.**

```bash
TS=$(date +%Y%m%d-%H%M%S)
mv /etc/apt/sources.list.d/xroad.list /etc/apt/sources.list.d/xroad.list.v7.bak."$TS"
curl -fsSL https://artifactory.niis.org/api/gpg/key/public \
  -o /usr/share/keyrings/xroad-keyring.asc
CODENAME=$(lsb_release -sc)
echo "deb [signed-by=/usr/share/keyrings/xroad-keyring.asc] https://artifactory.niis.org/xroad8-snapshot-deb ${CODENAME}-current main" \
  > /etc/apt/sources.list.d/xroad.list
apt-get update
```

<a id="step-8" class="anchor"></a>**8. Carry the node name.** Install Java 25 on the X-Road 7.8 host. `migration-cli.jar`, staged in [Before you start](#before-you-start), is compiled for Java 25, and the X-Road 7.8 packages install only Java 21.

```bash
apt-get install -y openjdk-25-jre-headless
java -version 2>&1 | head -n 1
```

The first line of the output must report version 25. If it reports another version, run `update-alternatives --config java`, choose the Java 25 entry and check again.

Then carry the node name from X-Road 7 into `node.ini`. The option `--installation=cs` tells the tool that the host is a Central Server. The tool then reads the `spring.datasource.*` keys of `db.properties`, and it refuses sub-commands that apply only to a Security Server.

```bash
java -jar /var/tmp/migration-cli.jar node-name --installation=cs /etc/xroad/conf.d/local.ini /etc/xroad/conf.d/node.ini
[ -f /etc/xroad/conf.d/node.ini ] && chown xroad:xroad /etc/xroad/conf.d/node.ini
```

Run the `node-name` sub-command before the package upgrade in [step 9](#step-9), so that the package scripts, the TLS step and the first start of the Central Server services see the node name. X-Road 7.8 keeps the node name in `[center] ha-node-name` of `/etc/xroad/conf.d/local.ini`. X-Road 8 reads it from the `name` key of the `[node]` section in `/etc/xroad/conf.d/node.ini`. The sub-command creates `node.ini` if it does not exist and keeps its other keys, such as `[node] type`. It changes nothing when `ha-node-name` is empty or missing, and when `node.ini` already holds the same name. It stops without writing anything when the name is not valid (it must start with a letter or a digit, contain only letters, digits, `_` and `-`, and be at most 63 characters long, so a host name with dots is not valid) or when `node.ini` holds a different name. If the name is not valid, choose a valid name and set it in `[node] name` of `node.ini` yourself. The data stored under the old name is not moved. The X-Road 7.8 package scripts give the `xroad` user ownership of the files in `/etc/xroad/conf.d`. The `chown` line gives a newly created `node.ini` the same owner.

<a id="step-9" class="anchor"></a>**9. Upgrade the Central Server packages.** The package scripts may start the X-Road services. A service that starts now uses the node name from [step 8](#step-8). Stop these services again after the installation.

```bash
DEBIAN_FRONTEND=noninteractive apt-get install -y xroad-registry xroad-secret-store-local
```

Both packages go in one command, so that a missing OpenBao repository ([step 5](#step-5)) makes the installation fail with an error instead of quietly installing the remote secret store.

Verify the version actually changed:

```bash
dpkg-query -W -f='${Version}\n' xroad-registry-core
```

The output must now begin with `8.`.

Stop every active X-Road service except `xroad-secret-store-local`, which [step 10](#step-10) needs:

```bash
mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
  --no-legend --plain | awk '{print $1}' | grep -v '^xroad-secret-store-local\.service$')
for s in "${SERVICES[@]}"; do
  systemctl stop "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
done
```

<a id="step-10" class="anchor"></a>**10. Migrate TLS material to the local secret store.** Source `/etc/xroad/services/secret-store-local.conf` to get `XROAD_SECRET_STORE_{SCHEME,HOST,PORT,TOKEN}`, then for each existing pair `/etc/xroad/ssl/{internal,center-admin-service,management-service}.{crt,key}` write a JSON `{"certificate": "...", "privateKey": "..."}` payload to `POST <secret-store>/v1/xrd-secret/tls/<path>`, where `<path>` is `internal`, `admin-service/<node>` (for `center-admin-service`), or `management-service/<node>`.

`<node>` is the name of this Central Server node. Read it with `crudini --get /etc/xroad/conf.d/node.ini node name`, which gives the `name` key of the `[node]` section that [step 8](#step-8) filled in from X-Road 7. If the key is not set, use `node_0`. The name must start with a letter or a digit, contain only letters, digits, `_` and `-`, and be at most 63 characters long. For example, the node name `node_1` gives the admin service key path `tls/admin-service/node_1`.

The Security Server wizard script `migrate_tls_to_secret_store.sh` shows the same request format, but it writes to the Security Server paths `tls/admin-service` and `tls/management-service`. Do not copy its paths: the Central Server reads `tls/admin-service/<node>` and `tls/management-service/<node>`.

The migrated user interface and management services certificates keep their X-Road 7 names. To get certificates with the names stored in the configuration database, delete the key and restart the services as described in [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#262-provisioning-tls-certificates-for-management-services-and-user-interface) section 2.6.2. After the management services certificate is replaced, the management Security Server must trust the new certificate.

The following script is a tested example of this step. Save it to a file and run it with `bash`, so that `set -e` does not end your root shell and the secret store token does not stay in it. The script skips a certificate pair that does not exist. It exits with a non-zero status when a request returns an HTTP status other than 200 or 204. The node name is read from `node.ini`, with `node_0` as the default.

```bash
set -euo pipefail
set +u; source /etc/xroad/services/secret-store-local.conf; set -u
ADDR="${XROAD_SECRET_STORE_SCHEME}://${XROAD_SECRET_STORE_HOST}:${XROAD_SECRET_STORE_PORT}"
NODE=$(crudini --get /etc/xroad/conf.d/node.ini node name 2>/dev/null || true)
NODE=${NODE:-node_0}
declare -A TARGET=([internal]="internal" [center-admin-service]="admin-service/$NODE" [management-service]="management-service/$NODE")
for name in internal center-admin-service management-service; do
  crt=/etc/xroad/ssl/$name.crt; key=/etc/xroad/ssl/$name.key
  [[ -f $crt && -f $key ]] || { echo "skip $name"; continue; }
  code=$(python3 -I -c 'import json, sys; print(json.dumps({"certificate": open(sys.argv[1]).read(), "privateKey": open(sys.argv[2]).read()}))' "$crt" "$key" \
    | curl -s -o /dev/null -w '%{http_code}' --connect-timeout 5 -X POST \
        -H "Content-Type: application/json" -H "X-Vault-Token: $XROAD_SECRET_STORE_TOKEN" \
        --data-binary @- "$ADDR/v1/xrd-secret/tls/${TARGET[$name]}")
  echo "$name -> xrd-secret/tls/${TARGET[$name]}: HTTP $code"
  [[ $code == 200 || $code == 204 ]] || exit 1
done
```

<a id="step-11" class="anchor"></a>**11. Run migration-CLI sub-steps.** The migration-CLI is shared between Security Server and Central Server. A sub-command exits with an error when its source file is missing. The `if` checks in the script skip the optional ones. `keyconf` always needs `/etc/xroad/signer/keyconf.xml`. Pass `--installation=cs` to every sub-command.

`signer-devices` and `ini-to-db` print the list of properties they will write to the database. They then ask `Proceed with migration? [y/N]`. Without a terminal this prompt fails. The script sets `XROAD_MIGRATION_AUTO_CONFIRM=true`, which answers yes. The script prints the property lists so that you can check them afterwards. It writes the values right after it prints each list, so you cannot stop the write. A property that already exists in the database is overwritten, so running the script again overwrites the database values with the values from the files.

`ini-to-db` copies the value of `backup-encryption-enabled` as it is. In X-Road 7.8, only the value `true` turned backup encryption on. In X-Road 8, the values `true`, `t`, `1`, `y`, `yes` and `on` turn it on, in any letter case. A migrated value such as `yes`, `1` or `on` now turns backup encryption on. After the migration, check the value with `/usr/share/xroad/scripts/db_property.sh get xroad.backups.backup-encryption-enabled`, and correct it if you do not want encryption.

Save the following script to a file and run it with `bash`, so that `set -e` does not end your root shell and the soft token PIN does not stay in it. The script stops at the first sub-command that exits with a non-zero status. It reads the node name from `node.ini` with `crudini`, as the script in [step 10](#step-10) does, with `node_0` as the default.

```bash
set -euo pipefail
export XROAD_MIGRATION_AUTO_CONFIRM=true

NODE=$(crudini --get /etc/xroad/conf.d/node.ini node name 2>/dev/null || true)
NODE=${NODE:-node_0}

java -jar /var/tmp/migration-cli.jar validate --installation=cs

# devices.ini: HSM/signer module declarations
if [ -f /etc/xroad/devices.ini ]; then
  java -jar /var/tmp/migration-cli.jar signer-devices --installation=cs /etc/xroad/devices.ini /etc/xroad/db.properties
fi

# ini-to-db: every override-*.ini, then local.ini
for ini in /etc/xroad/conf.d/override-*.ini /etc/xroad/conf.d/local.ini; do
  if [ -f "$ini" ]; then
    java -jar /var/tmp/migration-cli.jar ini-to-db --installation=cs "$ini" /etc/xroad/db.properties
  fi
done

# keyconf: signer state (soft token PIN required)
read -rsp 'Soft token PIN: ' XROAD_MIGRATION_SOFTTOKEN_PIN; echo
export XROAD_MIGRATION_SOFTTOKEN_PIN
java -jar /var/tmp/migration-cli.jar keyconf --installation=cs --node "$NODE" /etc/xroad/signer /etc/xroad/db.properties
unset XROAD_MIGRATION_SOFTTOKEN_PIN

# signer-token-pins: only if a PIN source exists; the subshell keeps the secret store token out of this shell
if [ -f /usr/share/xroad/autologin/custom-fetch-pin.sh ] \
   || [ -f /usr/share/xroad/autologin/default-fetch-pin.sh ] \
   || [ -f /etc/xroad/autologin ]; then
  ( source /etc/xroad/services/secret-store-local.conf
    java -jar /var/tmp/migration-cli.jar signer-token-pins --installation=cs --node "$NODE" )
fi
```

With `--node <node>`, `keyconf` writes the signer keys and certificates under the node name, so the signer on this node sees only its own keys and certificates, and `signer-token-pins` stores the PINs in the secret store under `signer/token-pins/<node>/<tokenId>`. Without `--node`, the node name is `node_0`. If the name is not valid, migration-CLI stops before it writes anything. Tokens that already have a PIN under this node name are skipped, so it is safe to run the step again.

`signer-token-pins` needs the secret store settings in its environment. The subshell in the example sources `/etc/xroad/services/secret-store-local.conf` for this, so the secret store token does not stay in your root shell. The full form of the command is `signer-token-pins --installation=cs [--node <name>] [--db-properties <path>] [<script-path>]`. `--db-properties` defaults to `/etc/xroad/db.properties`, which on X-Road 8 holds the `spring.datasource.*` keys. The upgrade of the packages in [step 9](#step-9) removes `xroad-autologin` and its fetch-pin script, so the command does not depend on them. It reads the PIN from the first of these sources that exists:

1. the `<script-path>` argument, if you give one (a script that does not exist is an error, and no other source is tried);
2. `/usr/share/xroad/autologin/custom-fetch-pin.sh`;
3. `/usr/share/xroad/autologin/default-fetch-pin.sh`;
4. the PIN file `/etc/xroad/autologin`, read directly.

The command logs the source it used. A script prints, and the PIN file holds, either one PIN (for token 0) or lines of the form `tokenId:pin`. A single PIN that contains `:` is read as a `tokenId:pin` line, so a PIN of that kind is not migrated correctly. If there is no source at all, the command exits with status 1 and names the four locations it checked. The `if` check in the example skips the command on a server that never used autologin. Once the command stores a PIN, it sets `xroad.signer.autologin.enabled=true` itself, so there is no extra step for that flag. A run where every PIN is already stored exits with status 0 and sets the flag only if it was never set, so a run that stopped before it could set the flag is completed by a re-run, and a value you set on purpose is kept. The command exits with a non-zero status when a token fails.

Review the `keyconf` output. On the first run, `keyconf` usually finds the soft token that the signer created during the package upgrade in [step 9](#step-9). It sets the PIN hash on that token and logs `✅ PIN hash set on existing token 0`. If the signer did not start in [step 9](#step-9), `keyconf` creates the token and logs `✅ Token 0 saved` instead. When you run the step again, the PIN hash is already set, and `keyconf` logs `⚠ Token 0 already exists`. That message is expected only on a repeated run. If you see `⚠ Token 0 already exists` on the first run, `keyconf` did not set the PIN hash: stop, and use a `migration-cli.jar` built from the same commit as the X-Road 8 packages (see [Before you start](#before-you-start)). If the soft token was never initialized in X-Road 7.8, `keyconf` logs `⚠ Token 0 was not initialized in 7.8, its PIN hash was not set`. The token stays uninitialized, as it was in X-Road 7.8. Also act on lines marked ❌ and on lines that say a key was skipped. Such a line means that a soft token key file was not migrated; `keyconf` still exits with status 0. To restore the key, put `<keyId>.p12` back under `/etc/xroad/signer/softtoken/` and run `keyconf` again. Running `keyconf` again is safe: it saves only the items that are not yet in the database.

The script stops when a sub-command exits with a non-zero status. A failed sub-command often prints a Java stack trace too. Do not proceed if a command printed an exception. The Security Server wizard looks for the patterns `Error `, `Caused by:`, `Exception in ` and `<Class>Exception:` in the output, and the same patterns are reliable signals here.

<a id="step-12" class="anchor"></a>**12. Start Central Server services.** The loop starts only the Central Server units.

```bash
for s in xroad-signer xroad-registry-core xroad-registry-management-service xroad-registry-registration-service xroad-ds-issuer-service; do
  systemctl start "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
done
```

On a single server, next [log in the software token](#log-in-the-software-token) if the server had no PIN source, [set up the Issuer Service](#set-up-the-issuer-service) and [enable `memberDidReg`](#enable-memberdidreg-on-the-management-security-server), in the three sections that follow. Then run the [Post-upgrade verification](#post-upgrade-verification). On a cluster, go back to the procedure in [Upgrade a Central Server cluster](#upgrade-a-central-server-cluster) instead. Steps [13](#step-13) and [14](#step-14) follow it, under [Clean up after verification](#clean-up-after-verification).

## Log in the software token

Do this after [step 12](#step-12), only on a server that had no PIN source in [step 11](#step-11): no `/usr/share/xroad/autologin/custom-fetch-pin.sh`, no `/usr/share/xroad/autologin/default-fetch-pin.sh` and no `/etc/xroad/autologin`, so the server did not use autologin in X-Road 7.8. On such a server the `signer-token-pins` command did not run, the secret store holds no PIN and the signer starts with the software token logged out. A server that had a PIN source needs no login. Do not log in by hand on such a server, because [check 5](#check-5) of the [Post-upgrade verification](#post-upgrade-verification) must see the autologin.

1. Open the Central Server admin UI at `https://<server>:4000/` and sign in.
2. Select **Global Configuration** and the **Internal Configuration** sub-tab. In the **Signing Keys** section, expand the software token (token 0), click **Log in** and enter the **Token PIN**.
3. The token is logged in when its **Log in** button is replaced by **Log out**.

The login stores the PIN for the signer. It does not turn on autologin: after each restart of the signer, including the restarts in [step 14](#step-14), log in again, unless `xroad.signer.autologin.enabled` is `true`. Do the login on every node that had no PIN source (see [cluster step 7](#cluster-step-7) of [Upgrade a Central Server cluster](#upgrade-a-central-server-cluster)).

## Set up the Issuer Service

The upgrade sets up no Issuer Service. It sets no Issuer Service host, gives the Issuer Service no TLS certificate and does not initialize it. The Central Server serves no Issuer Service port until you do the actions below. Do them once, as in section 4.5 of the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#45-setting-up-the-issuer-service): on the server, or on any one node of a cluster. The software token of that server or node must be logged in ([Log in the software token](#log-in-the-software-token)). Do these actions in this order:

1. Set the issuer host (section 4.5.2 of the User Guide, or `PUT /api/v1/issuer-service/host` as in section 4.5.6). The host cannot change after the identity is bound. The name must lead to the Issuer Service ports 6183, 6185 and 6187 of the Central Server ([IG-CS](ig-cs_x-road_8_central_server_installation_guide.md) lists the ports).
   - On a single server there is no load balancer. Use a dedicated DNS name that points to the server, for example `cs.example.org`, not the server's own host name. The host cannot change after the identity is bound, and a dedicated name keeps a later move to a cluster possible (section 4.5.2 of the User Guide).
   - On a cluster, use the DNS name of the cluster, never the name of a node. The name must lead to the ports of the nodes ([Before the window](#before-the-window)).
2. Restart the Issuer Service: `systemctl restart xroad-ds-issuer-service`. On a cluster, restart it on every node, one node at a time. Every node reads the host from the shared database, and the restart makes sure that no node keeps a state from before the host was set.
3. Get the dataspace TLS certificate for the host (section 4.5.3 of the User Guide). On a cluster, use a certificate signing request and see the known issue about certificate renewal.
4. Initialize the Issuer Service (section 4.5.4 of the User Guide) and wait until the initialization ends. Once the identity is bound, the Initialize button stays disabled.

## Enable memberDidReg on the management Security Server

After the upgrade, the upgraded Central Server serves the new management service `memberDidReg`. A Security Server sends the Decentralised Identifiers (DIDs) of its members to the Central Server with this service, through the management Security Server. The management Security Server offers `memberDidReg` only after you do the following three actions on it. The Service Administrator of the management Security Server does them in its admin UI (see "Access rights" in section 4.2.3 of the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#423-configuring-the-management-services-in-the-management-services-connector)). Do them once, after the Central Server services start ([step 12](#step-12) of the [Manual upgrade procedure](#manual-upgrade-procedure)). Each change takes effect within about one minute, the cache period of the Security Server configuration.

1. Refresh the management services WSDL service description. The upgraded Central Server serves it with `memberDidReg`. See section 6.2 "Refreshing a service description" of the [Security Server User Guide](ug-ss_x-road_6_security_server_user_guide.md#62-refreshing-a-service-description). A refresh keeps the address, the timeout and the TLS setting of the existing management services. The new service gets the placeholder address `INSERT_MANAGEMENT_SERVICE_ADDRESS_HERE`, the timeout of 60 seconds, **Verify TLS certificate** on, and no access rights.
2. Set the address of the `memberDidReg` service. Replace the placeholder address with the address that the other management services use. Give `memberDidReg` the same timeout and **Verify TLS certificate** setting as the other management services, or select **Apply to All in WSDL** for these parameters as in step 4 of section 4.2.3 of the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#423-configuring-the-management-services-in-the-management-services-connector).
3. Grant the global group `security-server-owners` access to `memberDidReg`. The group is already a service client of the management service provider subsystem. In the **Service Clients** tab of that subsystem, select the row of `security-server-owners`, click **Add service**, select only `memberDidReg` and save.

Note the following:

- **Symptom.** The symptom appears only after the Issuer Service is set up and the Security Servers have their credentials. Until then, the member DIDs stay unsent and show no reason. After that, and until you do the actions, the upgraded Security Servers show their member DIDs as not sent (`NOT_SENT`) with a `SEND_FAILURE` reason. The reason is `server.clientproxy.access_denied` before the refresh. After the refresh, it is `server.serverproxy.access_denied` until the access right is granted. The state is visible in the Security Server REST API (`GET /api/v1/dataspace/provisioning-status`) and in the admin service log `/var/log/xroad/proxy-ui-api.log`. The Security Servers try again on their own, with a longer pause after each failure, up to 5 minutes. No action on them is needed. This is expected until the actions are done, not a fault. The member DIDs are published when the access right is in place and the next try succeeds.
- **SYSTEM values.** The SYSTEM DID and the Dataspace Protocol (DSP) base URL of each Security Server are published without this step.
- **Rate limit.** Member DIDs are published gradually. All `memberDidReg` requests of the instance come from the IP address of the management Security Server, so they share one limit with each other and with the other management requests, for example `clientReg`. The management service accepts 10 requests per minute per IP address by default. For N Security Servers, publishing takes about N/10 minutes plus the retry pauses. To raise the limit, change the database property `xroad.management-service.rate-limit-requests-per-minute`. In the Central Server admin UI, open the **System Parameters** view (Settings), search for the property and change its value. Or run `sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.management-service.rate-limit-requests-per-minute <value>`. The management service reads the value once at startup, so restart it with `sudo systemctl restart xroad-registry-management-service`. For the meaning of the value, see the parameter `rate-limit-requests-per-minute` in section 4.1.6 "Center parameters: `[management-service]`" of the [System Parameters](ug-syspar_x-road_v6_system_parameters.md#416-center-parameters-management-service) guide.
- **Legacy calls.** Keep legacy (unnegotiated) calls allowed during the upgrade window. Do not set `legacyProtocolDisabled` on the Central Server, or `xroad.proxy.legacy-protocol-disabled` on a Security Server, until every upgraded Security Server has published its SYSTEM values and its member DIDs. While legacy calls are refused, a call to a server or member that has no published DID fails with `legacy_call_refused`.

## Post-upgrade verification

<a id="check-1" class="anchor"></a>**1. Check all expected services are active:**

```bash
systemctl list-units --type=service --state=active 'xroad-*'
```

Expect: `xroad-signer`, `xroad-registry-core`, `xroad-registry-management-service`, `xroad-registry-registration-service` and `xroad-ds-issuer-service`, all running. `xroad-secret-store-local` and `xroad-base` are active (exited). It is normal for `xroad-confclient` to be stopped, because it runs once and exits.

<a id="check-2" class="anchor"></a>**2. Confirm the package version:**

```bash
dpkg-query -W -f='${db:Status-Abbrev} ${Package} ${Version}\n' 'xroad-*' | awk '$1!="rc" && $1!="un" && $1!="pn"'
```

The filter hides only the lines with the status `rc` (removed, configuration files remain), `un` (known but not installed) and `pn` (purged). It does not hide a half-configured package (`iF`) or a package on hold (`hi`), so such a line is printed next to the `ii` lines (installed). Investigate every line that is not `ii`. The version in every line must begin with `8.`.

<a id="check-3" class="anchor"></a>**3. Open the Central Server admin UI** at `https://<server>:4000/` and sign in. Verify that the member list, global configuration sources, trusted anchors, and approved CAs/timestamping services are intact.

<a id="check-4" class="anchor"></a>**4. Verify global configuration distribution.** Trigger or wait for the configuration distribution cycle and confirm that Security Servers in your federation can still fetch global configuration from this Central Server.

<a id="check-5" class="anchor"></a>**5. Verify that the signer token is logged in without a manual login.** Do not log in to the token by hand before this check. Skip it only on a server that had no PIN source in [step 11](#step-11). On such a server, the token login of [Log in the software token](#log-in-the-software-token) is the token check.

```bash
journalctl -u xroad-signer _SYSTEMD_INVOCATION_ID="$(systemctl show -p InvocationID --value xroad-signer)" \
  | grep -F 'Autologin successful for token'
```

The command shows only the messages of the latest signer start. The output must have one line for each token that has a PIN. If a token has no line, keep the PIN files and investigate the signer log.

<a id="check-6" class="anchor"></a>**6. Verify that the Central Server services own ports 4001 and 4002.**

```bash
ss -ltnp 'sport = :4001 or sport = :4002'
```

The process of each listening socket must be `java`. If it is `nginx`, an X-Road 7.8 nginx site still holds the port.

<a id="check-7" class="anchor"></a>**7. Verify that the management and registration services did not restart.**

```bash
systemctl show -p NRestarts xroad-registry-management-service xroad-registry-registration-service
```

Both lines must show `NRestarts=0`.

<a id="check-8" class="anchor"></a>**8. Verify that a management request succeeds.** Send one real management request from a Security Server, for example the registration of its authentication certificate, or the publication of its data space, which must reach `PUBLISHED`.

## Clean up after verification

Run steps [13](#step-13) and [14](#step-14) only after checks [1](#check-1) to [8](#check-8) of the [Post-upgrade verification](#post-upgrade-verification) pass. Run them as root.

<a id="step-13" class="anchor"></a>**13. Clean up obsolete V7 config files.** Keep `/etc/xroad/conf.d/node.ini`; it holds the node name. Delete the other `.ini` files in `/etc/xroad/conf.d` with this command. Do not use a wildcard such as `rm /etc/xroad/conf.d/*.ini` here: it deletes `node.ini`, and the signer then loses the node name.

```bash
find /etc/xroad/conf.d -maxdepth 1 -name '*.ini' ! -name node.ini -print -delete
```

Delete these files and this directory too:

```
/etc/xroad/devices.ini
/etc/xroad/signer            (directory)
/etc/xroad/conf.d/confclient-logback.xml
/etc/xroad/conf.d/confclient-logback-service.xml
/etc/xroad/conf.d/signer-logback.xml
/etc/xroad/conf.d/signer-console-logback.xml
/etc/xroad/db.properties.bak
/etc/xroad/autologin                                 (plaintext token PIN file)
/usr/share/xroad/autologin/custom-fetch-pin.sh       (if it is still present)
/etc/xroad/ssl/management-service.crt
/etc/xroad/ssl/management-service.key
/etc/xroad/ssl/management-service.p12
```

Delete exactly these four logback files. Do not delete logback files with a wildcard. The three files `registry-core-logback.xml`, `registry-registration-service-logback.xml` and `registry-management-service-logback.xml` in `/etc/xroad/conf.d` stay: the X-Road 8 services read them at every start, and a service fails to start without its file.

The package upgrade in [step 9](#step-9) already replaced the logback files of the three Registry services. The new files and the logs that the services write are:

| Service | New logback file in `/etc/xroad/conf.d` | New log files in `/var/log/xroad` | Old logback file |
|---|---|---|---|
| `xroad-registry-core` | `registry-core-logback.xml` | `registry-core.log` | `centralserver-admin-service-logback.xml` |
| `xroad-registry-registration-service` | `registry-registration-service-logback.xml` | `registry-registration-service.log` and `registry-registration-service-access.log` | `centralserver-registration-service-logback.xml` |
| `xroad-registry-management-service` | `registry-management-service-logback.xml` | `registry-management-service.log` and `registry-management-service-access.log` | `centralserver-management-service-logback.xml` |

The old logback files are no longer used. If you did not edit an old file, the upgrade deleted it. If you edited it, the upgrade kept it with the suffix `.dpkg-bak`, for example `/etc/xroad/conf.d/centralserver-admin-service-logback.xml.dpkg-bak`, and the service uses the new default file. Apply your edits again to the new file, then restart the service. Do this before you purge the transitional packages `xroad-center`, `xroad-center-registration-service` and `xroad-center-management-service`: `apt purge` deletes their `.dpkg-bak` files. `apt remove` keeps them. The old log files `centralserver-admin-service.log`, `centralserver-registration-service.log`, `centralserver-registration-service-access.log`, `centralserver-management-service.log` and `centralserver-management-service-access.log` in `/var/log/xroad`, and their rotated files, stay on the disk. Archive or delete them when you no longer need them.

Delete `/etc/xroad/autologin` and `custom-fetch-pin.sh` only after [check 5](#check-5) passes: the PIN is now in the secret store, and these files are the plaintext copy. Delete the three `management-service` files only after checks [6](#check-6) to [8](#check-8) pass: [step 10](#step-10) moved that TLS to the secret store. Do not remove the 7.8 nginx sites for ports 4001 and 4002 by hand. The package upgrade removes them.

Then purge the `xroad-autologin` package. The package upgrade in [step 9](#step-9) removed it, but the package manager still lists it with the status `rc` (removed, configuration files remain). The package has no configuration files of its own, so the purge does not touch `/etc/xroad/autologin`. It prints a warning and changes nothing when the package is not known on this server.

```bash
dpkg --purge xroad-autologin
```

<a id="step-14" class="anchor"></a>**14. Restart the Central Server services and check them.** Run this after [step 13](#step-13). The restart makes every service read its configuration files again, so a file that [step 13](#step-13) deleted by mistake shows up now and not at the next reboot.

```bash
for s in xroad-signer xroad-registry-core xroad-registry-management-service xroad-registry-registration-service xroad-ds-issuer-service; do
  systemctl restart "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
done
sleep 30
systemctl list-units --type=service --state=failed 'xroad-*' --no-legend --plain
systemctl show -p Id -p NRestarts xroad-signer xroad-registry-core xroad-registry-management-service xroad-registry-registration-service xroad-ds-issuer-service
```

The `sleep 30` gives a service that crashes soon after its start time to reach `failed` or to raise `NRestarts` before the two commands read them.

The command `systemctl list-units --state=failed` must print nothing: no X-Road unit has failed. Every unit in the `NRestarts` list must show `NRestarts=0`. If a unit failed or restarted, read its log with `journalctl -u <unit> -b`. If the log has a logback `FileNotFoundException`, see [Troubleshooting](#troubleshooting).

Then repeat checks [1](#check-1), [5](#check-5) and [7](#check-7) of the [Post-upgrade verification](#post-upgrade-verification). [Check 5](#check-5) then shows the autologin of the restarted signer, which reads the PIN from the secret store only.

## Upgrade a Central Server cluster

This section upgrades an X-Road 7.8.3 Central Server cluster to an X-Road 8 cluster. The X-Road 7 cluster has two or more nodes. Each node has its own `[center] ha-node-name`, and all nodes use one shared database ([IG-CSHA](ig-csha_x-road_6_ha_installation_guide.md)). After the upgrade each node keeps its node name, and the OpenBao cluster has one member for each node. Do not run the single-node procedure alone on every node: the nodes share one database and one OpenBao cluster.

There are two ways to get an X-Road 8 cluster:

- **Upgrade all nodes in one maintenance window** (this section, from [Cluster prerequisites](#cluster-prerequisites)). Every node is upgraded from its 7.8.3 installation.
- **Upgrade one node and join fresh nodes** ([Join a fresh node to an upgraded node](#join-a-fresh-node-to-an-upgraded-node)). Use it for a standalone 7.8.3 server that you want to grow into a cluster. It is also the fallback when a node cannot be upgraded: the new node then has the node name of the node that it replaces.

Report each difference between this guide and your upgrade as a GitHub issue.

### Cluster prerequisites

| Requirement | Notes |
|---|---|
| Operating system | Ubuntu Server 24.04 on every node |
| Current X-Road version | 7.8.3 on every node |
| PostgreSQL major version | 15 or newer for the shared database |
| Node-to-node reachability | The nodes reach each other on TCP ports 8200 and 8201 ([IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster)) |
| Database address | Every node uses one database address, the write address of the database ([IG-CSHA section 3.1.1](ig-csha_x-road_6_ha_installation_guide.md#311-database-requirements)). Replace a list of hosts with the one write address before the window (see the check below). |
| Node names | Every node has a valid node name in `[center] ha-node-name` of `/etc/xroad/conf.d/local.ini` (see [step 8](#step-8)). The names are different on every node. Fix a name that does not follow the rule of [step 8](#step-8) before the window, for example to `node_1` and `node_2`. |
| Database credentials | `/etc/xroad.properties` on every node holds the database master user password and the Central Server database admin credentials ([IG-CSHA section 4](ig-csha_x-road_6_ha_installation_guide.md#4-general-installation-of-ha-support), item 4). Every package upgrade needs them. |

Check the database address on every node:

```bash
grep '^spring.datasource.url' /etc/xroad/db.properties
```

The URL holds one `host:port`, without a comma, and it is the same on every node. A list of hosts, such as `db1:5432,db2:5432`, is not the write address: the upgrade continues with a list, but OpenBao uses only the first host and so does not follow a failover ([IG-CSHA section 3.1.3](ig-csha_x-road_6_ha_installation_guide.md#313-installer-checks-of-the-database)).

### Before the window

1. **Compare the node settings.** The migration of [step 11](#step-11) runs on node 1 only, and it discards the local settings of the other nodes. Compare these files of node 1 with those of every other node, for example with `diff` on a copy of each file:
   - `/etc/xroad/conf.d/local.ini`
   - every `/etc/xroad/conf.d/override-*.ini`
   - `/etc/xroad/devices.ini`

   Write down each value that is different on a node. In [cluster step 5](#cluster-step-5), you set each of these values for that node only.
2. **Take backups and a snapshot.** Take a backup of the shared `centerui` database once, and a backup of `/etc/xroad/` of every node. Take a snapshot of all nodes and of the database hosts at the same time, so that a restore brings back one consistent state ([Rollback of a cluster](#rollback-of-a-cluster)).
3. **Stage the migration-CLI artifact.** Stage the same `migration-cli.jar` on every node, as in [Before you start](#before-you-start).
4. **Choose the DNS name of the cluster**, for example `cs.example.org`. It is the host of the Issuer Service ([After the upgrade](#after-the-upgrade)). The name must lead to the Issuer Service ports 6183, 6185 and 6187 of the nodes, for example through a load balancer that forwards these three TCP ports to every node ([IG-CS](ig-cs_x-road_8_central_server_installation_guide.md) lists the ports).
5. **Run steps [1](#step-1) to [5](#step-5) on every node.** Do them before the window starts.

### In the window

Run all commands as root. Upgrade one node at a time. Node 1 is the node you upgrade first, and node 2 and every further node follow it. In the examples, node 1 is `node_1` on `cs1.example.org` and node 2 is `node_2` on `cs2.example.org`. In this section, "step N" is a step of the [single-node procedure](#manual-upgrade-procedure) and "cluster step N" is one of the steps below.

<a id="cluster-step-1" class="anchor"></a>

#### 1. Stop the Central Server services on every node

Run [step 6](#step-6) on every node, node 2 and further nodes included. A 7.8.3 service must not run against the database while node 1 changes it. A node that is not upgraded yet and restarts writes the old OpenBao access policy back ([IG-CSHA section 4.2](ig-csha_x-road_6_ha_installation_guide.md#42-root-token-file-and-unseal-keys-on-every-node)).

<a id="cluster-step-2" class="anchor"></a>

#### 2. Upgrade node 1

Run steps [7](#step-7) to [12](#step-12) on node 1 with these changes:

- Before [step 9](#step-9), preseed the database address, so that the secret store step creates the OpenBao database on the shared database and not on `127.0.0.1:5432`. Use the write address of the database ([IG-CSHA section 3.1.3](ig-csha_x-road_6_ha_installation_guide.md#313-installer-checks-of-the-database)):
  ```bash
  debconf-set-selections <<< 'xroad-registry-core xroad-common/skip-cs-db-migrations boolean false'
  debconf-set-selections <<< 'xroad-registry-core xroad-common/database-host string <write_address_host>:<write_address_port>'
  ```
- Run the migration-CLI script of [step 11](#step-11) as it is. Node 1 is the only node that runs `ini-to-db` and `signer-devices`: both write settings that all nodes share, and the last node that runs them wins. The values in `local.ini`, `override-*.ini` and `devices.ini` of the other nodes are not migrated and are lost when [step 13](#step-13) deletes the files. In [cluster step 5](#cluster-step-5), set the values that differ for each node only.

<a id="cluster-step-3" class="anchor"></a>

#### 3. Make OpenBao on node 1 reachable and export the cluster bundle

Do this after [step 12](#step-12) on node 1. Replace `<node_address>` with the IPv4 address of node 1 and `<node_host>` with its DNS name. Follow steps 1 and 2 of [IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster). The first script asks no question. It prints `Generating OpenBao TLS certificates for X-Road...` when it creates a certificate and `Updating OpenBao certificate trust...` when it installs the certificate as trusted, and it restarts OpenBao itself. After either line, restart the X-Road services of node 1 with `systemctl restart xroad-base`, as step 1 of section 4.3 says, and do the health check below after the restart:

```bash
/usr/share/xroad/scripts/secret-store-cluster-config.sh --node-address <node_address> --node-host <node_host>
/usr/share/xroad/scripts/secret-store-cluster-bundle.sh export /run/xroad-openbao-join.tar
```

Then check that node 1 is healthy. The services need some time to start, so the command waits for each service of [step 14](#step-14) to become active for up to one minute. After it, the list of failed units must be empty:

```bash
for s in xroad-signer xroad-registry-core xroad-registry-management-service xroad-registry-registration-service xroad-ds-issuer-service; do
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
  echo "$s: $(systemctl is-active "$s")"
done
systemctl list-units --type=service --state=failed 'xroad-*' --no-legend --plain
```

Every line before the list must end with `active`, and the list must print nothing.

<a id="cluster-step-4" class="anchor"></a>

#### 4. Prepare node 2

Run these items on node 2, in this order.

1. Run steps [7](#step-7) and [8](#step-8) of the [single-node procedure](#manual-upgrade-procedure). [Step 8](#step-8) carries the node name of node 2 into `node.ini`.
2. Copy `/etc/xroad/db.properties` from node 1 to node 2. The file of the upgraded node 1 holds the credentials of the Issuer Service database role, which the file of node 2 does not have. The command is the one of [IG-CSHA section 4.2](ig-csha_x-road_6_ha_installation_guide.md#42-root-token-file-and-unseal-keys-on-every-node) for the root token file, with other file names. Run it on node 1. The content does not appear in the command line, and the copy is owned by `xroad:xroad` with the mode `0640`:
   ```bash
   sudo cat /etc/xroad/db.properties | ssh <admin>@<target-node> \
     'sudo sh -c "umask 077 \
       && cat > /etc/xroad/db.properties.new \
       && test -s /etc/xroad/db.properties.new \
       && chown xroad:xroad /etc/xroad/db.properties.new \
       && chmod 0640 /etc/xroad/db.properties.new \
       && mv /etc/xroad/db.properties.new /etc/xroad/db.properties"'
   ```
   Node 2 also needs the database admin credentials of node 1. Read the two lines on node 1:
   ```bash
   grep -E '^centerui\.database\.admin_(user|password)[[:space:]]*=' /etc/xroad.properties
   ```
   Then, on node 2, replace the lines with the same keys in `/etc/xroad.properties` by these two lines. Keep the owner `root:root` and the mode `600`. Edit the file in an editor, so that the values do not appear in a command line or the shell history.
3. Copy the cluster bundle to node 2, as in step 3 of [IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster).
4. Import the bundle. Node 2 does not have the X-Road 8 packages yet, so it runs the bundle script that the bundle carries. The import refuses to overwrite the files of an earlier import, so the `check` command runs first: when it succeeds, the node already holds the bundle files and you skip the import.
   ```bash
   bundle=/run/xroad-openbao-join.tar
   tar -xOf "$bundle" secret-store-cluster-bundle.sh | bash -s -- check \
     || tar -xOf "$bundle" secret-store-cluster-bundle.sh | bash -s -- import "$bundle"
   rm -f "$bundle"
   ```
   The bundle holds the root token of the cluster, so node 2 needs no copy of the root token file ([IG-CSHA section 4.2](ig-csha_x-road_6_ha_installation_guide.md#42-root-token-file-and-unseal-keys-on-every-node)). Delete `/run/xroad-openbao-join.tar` on node 1 as well.
5. Answer the join questions, as in item 7 of step 4 of [IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster). Replace `<node_address>` with the IPv4 address of node 2 and `<node_host>` with its DNS name:
   ```bash
   debconf-set-selections <<< 'xroad-registry-core xroad-common/secret-store-join boolean true'
   debconf-set-selections <<< 'xroad-registry-core xroad-common/secret-store-node-address string <node_address>'
   debconf-set-selections <<< 'xroad-registry-core xroad-common/secret-store-node-host string <node_host>'
   ```

<a id="cluster-step-5" class="anchor"></a>

#### 5. Upgrade node 2

Run steps [9](#step-9) to [12](#step-12) on node 2 with these changes:

- [Step 9](#step-9) joins the OpenBao cluster of node 1 and creates no OpenBao database. Do not preseed the database questions of [cluster step 2](#cluster-step-2).
- [Step 10](#step-10) uses the node name of node 2, so the keys go to `tls/admin-service/node_2` and `tls/management-service/node_2`. A Central Server has no `/etc/xroad/ssl/internal.crt` and `internal.key` files, so the script skips the `internal` pair and the shared path `tls/internal` does not change.
- In the [step 11](#step-11) script, remove the `signer-devices` block and the `ini-to-db` loop. Node 1 already wrote these shared settings. Keep `validate`, `keyconf` and `signer-token-pins`. They use the node name of node 2.
- The management service certificate of node 2 is its own certificate. The management Security Server must trust it as well as the one of node 1 (see [cluster step 8](#cluster-step-8)).
- After [step 12](#step-12), set each value that you wrote down for node 2 ([Before the window](#before-the-window), item 1) for node 2 only, one command for each value:
  ```bash
  /usr/share/xroad/scripts/db_property.sh set --node node_2 --yes -- <key> <value>
  ```
  - `<key>` is the X-Road 8 property name: `xroad.` and the new path of the setting. It is not the INI name (`section.key`). The command stores the key as you give it, so an INI name creates a setting that nothing reads. For example, `generated-conf-dir` in the `[center]` section becomes `xroad.admin-service.global-conf-generator.generated-conf-dir`. For a setting that node 1 also has, copy the name from the property list that `ini-to-db` printed in [step 11](#step-11) on node 1. The list shows names and no values.
  - `<value>` is the value as it is in the INI file.
  - A difference in `devices.ini` is not in that list: `signer-devices` writes all modules as one property, `xroad.signer.modules`, with a JSON value. For a node with other modules, set `xroad.signer.modules` to the JSON of the modules of that node, in the same form as the shared setting that node 1 wrote (`db_property.sh get xroad.signer.modules`).

<a id="cluster-step-6" class="anchor"></a>

#### 6. Upgrade every further node

Repeat cluster steps [4](#cluster-step-4) and [5](#cluster-step-5) on each further node, one node after the other, with its own node name and address. [Cluster step 4](#cluster-step-4) deletes the bundle file on node 1, and the export refuses to overwrite a file that exists. Before [cluster step 4](#cluster-step-4) for each further node, export the bundle on node 1 again, with the export command of [cluster step 3](#cluster-step-3):

```bash
/usr/share/xroad/scripts/secret-store-cluster-bundle.sh export /run/xroad-openbao-join.tar
```

<a id="cluster-step-7" class="anchor"></a>

#### 7. Log in the software token on every node that had no PIN source

A node that had no PIN source in [step 11](#step-11) has no PIN in the secret store, so its signer starts with the software token logged out. After [step 12](#step-12), do [Log in the software token](#log-in-the-software-token) on every such node. A node that had a PIN source needs no login.

<a id="cluster-step-8" class="anchor"></a>

#### 8. Set the TLS names of every node

Do this when Security Servers or users reach the nodes by the cluster DNS name. An upgraded node keeps the TLS names of its X-Road 7 installation, which hold the host name of the node and not the cluster name. Follow the steps of [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#262-provisioning-tls-certificates-for-management-services-and-user-interface) section 2.6.2 on every node, for both certificates (`admin-service` and `management-service`), with the `--node` form of the commands. Use the node name of the node as `<node_name>`, for example `node_2`:

```bash
for service in admin-service management-service; do
  /usr/share/xroad/scripts/db_property.sh set --node <node_name> --yes -- "xroad.${service}.tls.certificate-provisioning.common-name" cs2.example.org
  /usr/share/xroad/scripts/db_property.sh set --node <node_name> --yes -- "xroad.${service}.tls.certificate-provisioning.alt-names" cs2.example.org,cs.example.org
  /usr/share/xroad/scripts/db_property.sh set --node <node_name> --yes -- "xroad.${service}.tls.certificate-provisioning.ip-subject-alt-names" <node_address>
done
```

Then delete the keys `xrd-secret/tls/admin-service/<node_name>` and `xrd-secret/tls/management-service/<node_name>` with the root token of the node in `/etc/openbao/root-token`, and restart `xroad-registry-core`, `xroad-registry-management-service` and `xroad-registry-registration-service`, as in steps 2 and 3 of section 2.6.2. Every node has the root token file: node 1 has its own, and a node that joined with the bundle of [cluster step 4](#cluster-step-4) has the one of the bundle. The management Security Server must trust the management service certificate of every node, because each node has its own. After [cluster step 8](#cluster-step-8), add the certificate of every node as an internal TLS certificate on the management Security Server, as the paragraph about the management service TLS certificate in [IG-CSHA section 4](ig-csha_x-road_6_ha_installation_guide.md#4-general-installation-of-ha-support) says. Do the same for a node when its certificate changes later.

<a id="cluster-step-9" class="anchor"></a>

#### 9. Verify the cluster

Do these checks after the last node is upgraded and cluster steps [7](#cluster-step-7) and [8](#cluster-step-8) are done:

1. On every node, run the checks [1](#check-1) to [7](#check-7) of the [Post-upgrade verification](#post-upgrade-verification). [Check 5](#check-5) applies only to a node that had a PIN source; on a node that had none, [cluster step 7](#cluster-step-7) is its token check. [Check 8](#check-8) is not a command on a node: a Security Server sends its request to one node. Run it once for the cluster, with the registration of the authentication certificate of a Security Server of a member that exists in your instance (for example `DEV/COM/222`). Do not use the publication of a data space for it: it needs the Issuer Service, which you set up after [cluster step 9](#cluster-step-9).
2. On every node, check the node name in `node.ini`:
   ```bash
   crudini --get /etc/xroad/conf.d/node.ini node name
   ```
   - On a node that you upgraded from 7.8.3 and that had a `ha-node-name`, the name must be equal to `[center] ha-node-name` in `local.ini`. Do this check while `local.ini` still exists: before [cluster step 10](#cluster-step-10) when you upgrade all nodes, and before [step 13](#step-13) of the single-node procedure in the join path:
     ```bash
     crudini --get /etc/xroad/conf.d/local.ini center ha-node-name
     ```
   - On a new X-Road 8 node, the name must be the name that you chose when you joined the node: the name of the retired node that it replaces, or the new name. The node has no `local.ini`.
   - On a former standalone server that had no `ha-node-name`, the name must be `node_0`.
3. On every node, read the cluster status ([IG-CSHA section 5](ig-csha_x-road_6_ha_installation_guide.md#5-monitoring-ha-state-on-a-node)). The output on every node lists all nodes, and `all_nodes_ok` is `true`. Compare the outputs of the nodes.
4. On every node, check OpenBao ([IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster), step 5). Every node shows `"ha_enabled":true` and `"sealed":false`, and `"is_self"` is `true` on one node only.

<a id="cluster-step-10" class="anchor"></a>

#### 10. Clean up

Run steps [13](#step-13) and [14](#step-14) on every node, after [cluster step 9](#cluster-step-9) passes.

### After the upgrade

The upgrade sets up no Issuer Service on any node. Do the actions of [Set up the Issuer Service](#set-up-the-issuer-service) once, on any node, with the rules for a cluster in that list. Use the DNS name of the cluster as the host. The software token of that node must be logged in ([cluster step 7](#cluster-step-7)).

The issuer key is in the shared secret store, so every node reads it with its own client token.

Then enable `memberDidReg` as in [Enable memberDidReg on the management Security Server](#enable-memberdidreg-on-the-management-security-server).

### Join a fresh node to an upgraded node

Use this way for a standalone 7.8.3 server, or when a node cannot be upgraded.

1. Upgrade the standalone server with the single-node procedure above. If other nodes still run 7.8.3, do [cluster step 1](#cluster-step-1) for them first: a 7.8.3 service must not run against the database while node 1 changes it. The shared database must meet the conditions of [IG-CSHA section 3.1.1](ig-csha_x-road_6_ha_installation_guide.md#311-database-requirements) (PostgreSQL 15 or newer, one write address). If the 7.8.3 server uses a local database, move it to a remote database first ([IG-CSHA Appendix B](ig-csha_x-road_6_ha_installation_guide.md#appendix-b-central-server-ha-migration)). Keep the node name of the server. A server that has no `[center] ha-node-name` in X-Road 7.8.3 has no node name in `node.ini` after the upgrade. Before item 2, add these lines to `/etc/xroad/conf.d/node.ini` and restart the X-Road services with `systemctl restart xroad-base`:
   ```ini
   [node]
   name=node_0
   ```
   The name `node_0` is the name that the keys and certificates of the server already have ([IG-CSHA section 4](ig-csha_x-road_6_ha_installation_guide.md#4-general-installation-of-ha-support), item 2). Do not skip this: it turns the server into node 1 of the cluster.
2. Install each further node as a new X-Road 8 node, with the workflow in [IG-CSHA section 3.3](ig-csha_x-road_6_ha_installation_guide.md#33-workflow-for-upgrading-an-existing-x-road-central-server-to-an-ha-configuration), from item 4 on. Give a node that replaces a retired X-Road 7 node the node name of that node. A new name leaves the data of the retired node in the database, with the old `centralServerAddress` value, and `all_nodes_ok` stays `false`.
3. If the new node has the node name of a retired X-Road 7 node, activate its configuration signing keys. The database keeps the data of the old node under that name. Its old keys are the active keys, so the new keys are created inactive. Activate each new key as in section 5.4.2 of the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#542-activating-a-configuration-signing-key). The old keys stay in the database; removing them is optional.
4. Set the TLS names of node 1 as in [cluster step 8](#cluster-step-8), and set up the Issuer Service as in [After the upgrade](#after-the-upgrade).
5. Run the checks of [cluster step 9](#cluster-step-9) on every node.

### Rollback of a cluster

Restore the snapshots of all nodes and of the database hosts together. A restore of one node alone leaves the database, the OpenBao cluster and the other nodes in different states. A node that is rebuilt on its own joins the OpenBao cluster again as in [IG-CSHA section 4.3](ig-csha_x-road_6_ha_installation_guide.md#43-joining-the-openbao-cluster).
1. Stop every node and every database host before you restore any of them. A database host that still runs hands its newer state to the restored hosts. If the database cluster uses a separate store for its leader election, for example etcd, stop all its members too.
2. Restore the snapshots of all nodes, all database hosts and all members of the leader election store, from the same time.
3. Start the database hosts and wait until the database cluster has a leader that accepts writes. Then start the nodes.

The data of OpenBao is in the shared PostgreSQL database, so the database snapshot also restores OpenBao. A load balancer in front of the nodes keeps no state. Take the Central Server nodes out of it during the restore.

If a managed database service has no snapshot that you can restore together with the nodes, restore the backup of the `centerui` database that you took before the window. The upgrade of node 1 also created the OpenBao database `openbao`, the OpenBao database role and the Issuer Service database role `ds-issuer-service` in the shared database server, and the restore does not remove them. Drop the database `openbao` before you run the upgrade again. Drop both roles too:

- The OpenBao role is named `openbao`. On a managed database service, the connection user can have a suffix after the name, for example `openbao@<server>`. The name of the role is the part before the `@`. The role also exists when the database is gone, so check the list of roles in the database server.
- An existing role keeps its password. The restored node has no `/etc/openbao/xroad-openbao.env` file, so the secret store step generates a new password that does not match the old role, and the step fails.
- The role `ds-issuer-service` has the same problem: the old `db.properties` has no credentials for it, and the package script stops when the role exists (see [Troubleshooting](#troubleshooting)).

## Known issues

- **`ini-to-db` and `signer-devices` store settings that all nodes share.** On a cluster, they run on node 1 only. The values of the other nodes are not migrated ([Before the window](#before-the-window)).
- **A 7.8.3 node name that breaks the X-Road 8 rule is not converted.** An example is a name with dots. Set a valid name in `[node] name` of `node.ini` yourself. The data stored under the old name is not moved.
- **Certificate renewal with ACME does not work on a cluster.** Every node tries to renew the certificate of the cluster DNS name, and the challenge can reach the wrong node. Get the certificate with a certificate signing request and import it on any node (section 4.5.3 of the [Central Server User Guide](ug-cs_x-road_6_central_server_user_guide.md#453-getting-a-dataspace-tls-certificate)). All nodes use it. Renew it by hand before it expires. If the approved CA has an ACME directory URL, turn off the renewal job and restart the admin service on every node:
  ```bash
  /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.dataspace.issuer.acme-renewal-active false
  systemctl restart xroad-registry-core
  ```
- **An Issuer Service on a node that is not ready can delay credential issuance by several minutes.** The readiness answer of the Issuer Service covers the database and the TLS certificate only. It does not tell whether the node is initialized or has global configuration, and the issuance work comes from the shared database, not from a load balancer. When you add a node to a running cluster, keep `xroad-ds-issuer-service` stopped on that node until the node has generated its first global configuration (the node shows `OK` in the cluster status, [IG-CSHA section 5](ig-csha_x-road_6_ha_installation_guide.md#5-monitoring-ha-state-on-a-node)). Then start it. Another node takes the work over, so no credential is lost.
- **A node that is installed fresh under an X-Road 7 node name gets inactive configuration signing keys.** This happens in the join alternative. Activate the new keys ([Join a fresh node to an upgraded node](#join-a-fresh-node-to-an-upgraded-node), item 3).

## Rollback

The upgrade is destructive once steps [7](#step-7) (repo switch) and [9](#step-9) (package install) have run. Once the migration-CLI has executed against the `centerui` database, the schema and configuration data are V8.

**Snapshot restore (recommended).** Restore the host snapshot taken in [Before you start](#before-you-start).

**Restore /etc/xroad and the centerui database from backup.** If no snapshot is available, restore the pre-upgrade backup on top of a freshly-reinstalled 7.8 Central Server. The `/var/lib/xroad/xroad-pre-v8-backup-*.tar.gz` written in [step 2](#step-2) covers `/etc/xroad/` only; the database must come from your standard CS backup. The `node-name` sub-command in [step 8](#step-8) may have written `/etc/xroad/conf.d/node.ini`; the backup does not contain it, so delete that file when you restore over a tree that already has it.

**The procedure halts before destructive change when preflight fails.** Steps [1](#step-1)–[6](#step-6) can be undone without a rollback procedure: remove the OpenBao sources file, and `systemctl start` the services. X-Road 8 does not support a package-level downgrade as a primary rollback strategy.

**The package installation in [step 9](#step-9) changes `/etc/xroad/db.properties`.** Steps [1](#step-1)–[6](#step-6) do not change it. To get the original file back, copy `/etc/xroad/db.properties.bak` from [step 3](#step-3) over it.

## Troubleshooting

**Log files:**

- Migration-CLI output: stdout/stderr where you ran it.
- Service logs: `journalctl -u xroad-<service>` and `/var/log/xroad/*.log`.

**Common failure patterns:**

| Symptom | Likely cause | Resolution |
|---|---|---|
| The version check of [step 1](#step-1) does not show `7.8.3` | Server is not on 7.8.3 | Bring the server to 7.8.3 first |
| `migration-cli.jar sha256 verification failed` | Corrupt or partial download | Re-download the JAR and re-verify |
| `Could not connect to PostgreSQL at …` | Auth or networking issue against the centerui DB | Confirm `db.properties` credentials, that PostgreSQL is running, and the configured host/port is reachable |
| `Connection to <secret-store> failed` (TLS migration step) | OpenBao is not running or not reachable | Verify `systemctl status` for the OpenBao service and the host/port in `/etc/xroad/services/secret-store-local.conf` |
| `Migration CLI step '<step>' reported an error: …` | The migration-CLI printed a stack trace | Inspect the log; fix the underlying issue; re-run the [step 11](#step-11) script. A lone sub-command lacks the auto-confirm setting, the node name and the PIN |
| Services fail after the [step 13](#step-13) cleanup, with a logback `FileNotFoundException` in `journalctl -u <unit>` | One of `registry-core-logback.xml`, `registry-registration-service-logback.xml` or `registry-management-service-logback.xml` in `/etc/xroad/conf.d` is missing. The X-Road 8 services need these files, and [step 13](#step-13) must not delete them | Restore only the missing files from the package archives, as root: `d=$(mktemp -d) && cd "$d" && apt-get download -o APT::Sandbox::User=root xroad-registry-core xroad-registry-registration-service xroad-registry-management-service`, then `for deb in "$d"/xroad-registry-*_*.deb; do tar -x --skip-old-files -C / --wildcards './etc/xroad/conf.d/registry-*-logback.xml' -f <(dpkg-deb --fsys-tarfile "$deb"); done`. The command keeps every file that exists and gives the restored files the owner and mode of the package. Then run `systemctl reset-failed` and repeat [step 14](#step-14) |
| The new logs `/var/log/xroad/registry-registration-service.log`, `registry-registration-service-access.log`, `registry-management-service.log` or `registry-management-service-access.log` are empty or missing, or your log shipping and alert rules find nothing | The registration and management services now write these files; the old `centralserver-registration-service*.log` and `centralserver-management-service*.log` files stay on the disk and get no new lines | Change your log shipping, monitoring and alert rules to the new names. Archive or delete the old log files when you no longer need them |
| The new log `/var/log/xroad/registry-core.log` is empty or missing, or your log shipping and alert rules find nothing | `xroad-registry-core` now writes `registry-core.log`; the old `centralserver-admin-service.log` stays on the disk and gets no new lines | Change your log shipping, monitoring and alert rules to the new name. Archive or delete the old log file when you no longer need it |
| `setup_ds_issuerservice_db.sh` stops with `Database role ds-issuer-service exists but its credentials in /etc/xroad/db.properties are missing or invalid` | The node has no `db.properties` of an upgraded node, or a rollback left the role in the database | On a node 2 or a further node, copy `/etc/xroad/db.properties` from node 1 ([cluster step 4](#cluster-step-4), item 2). After a rollback, drop the role ([Rollback of a cluster](#rollback-of-a-cluster)) |
| `Joining the OpenBao cluster requires a node address: set xroad-common/secret-store-node-address` | The join answers of [cluster step 4](#cluster-step-4), item 5, are missing or have no node address | Preseed `xroad-registry-core xroad-common/secret-store-node-address string <node_address>` and install again |
| `Refusing to overwrite <file>` and `Nothing was imported` from `secret-store-cluster-bundle.sh` | The target of the export exists, or the node already holds files of an earlier import | Delete the old bundle file on node 1 before the export. On the importing node, run the `check` command first, as in [cluster step 4](#cluster-step-4), item 4: when it succeeds, the node already has the bundle |
| `Package manager reported success but xroad-registry-core version did not change` | V8 repository has no package for your architecture, or wrong repo URL | Verify the repo configuration and confirm packages exist for your architecture |

**Getting help:**

X-Road is an open source project. Open a GitHub issue at <https://github.com/nordic-institute/X-Road/issues> with the migration-CLI output attached. If a `db.properties` file is needed, remove the database password from it first.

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
| Log file | `/var/log/xroad/confproxy.log` | `/var/log/xroad/registry-proxy.log` |
| Log file | `/var/log/xroad/centralserver-admin-service.log` | `/var/log/xroad/registry-core.log` |
| Logback file | `/etc/xroad/conf.d/centralserver-admin-service-logback.xml` | `/etc/xroad/conf.d/registry-core-logback.xml` |
| Log files | `/var/log/xroad/centralserver-registration-service.log` and `centralserver-registration-service-access.log` | `/var/log/xroad/registry-registration-service.log` and `registry-registration-service-access.log` |
| Logback file | `/etc/xroad/conf.d/centralserver-registration-service-logback.xml` | `/etc/xroad/conf.d/registry-registration-service-logback.xml` |
| Log files | `/var/log/xroad/centralserver-management-service.log` and `centralserver-management-service-access.log` | `/var/log/xroad/registry-management-service.log` and `registry-management-service-access.log` |
| Logback file | `/etc/xroad/conf.d/centralserver-management-service-logback.xml` | `/etc/xroad/conf.d/registry-management-service-logback.xml` |
| Log file | `/var/log/xroad/configuration_client.log` | `/var/log/xroad/confclient.log` |
| Log file, 8.0.0-rc1 name | `/var/log/xroad/auxiliary_service.log` | `/var/log/xroad/auxiliary-service.log` |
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

1. [Central Server Installation Guide](ig-cs_x-road_8_central_server_installation_guide.md)
2. [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
3. [Central Server High Availability Installation Guide](ig-csha_x-road_6_ha_installation_guide.md)
4. [X-Road Terms and Abbreviations](../terms_x-road_docs.md)
