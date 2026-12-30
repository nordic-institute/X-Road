# Configuration Proxy Upgrade Guide: X-Road 7.8 to X-Road 8 <!-- omit in toc -->

**X-ROAD 8**

Version: 1.1  
Doc. ID: IG-CP-8-UPGRADE

---

## Version history <!-- omit in toc -->

| Date       | Version | Description     | Author          |
|------------|---------|-----------------|-----------------|
| 14.12.2026 | 1.0     | Initial version | Justas Samuolis |
| 21.12.2026 | 1.1     | The log of `xroad-registry-proxy` is named `registry-proxy.log`: troubleshooting | Justas Samuolis |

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
  - [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions)
- [Manual upgrade procedure](#manual-upgrade-procedure)
- [Post-upgrade verification](#post-upgrade-verification)
- [Rollback](#rollback)
- [Troubleshooting](#troubleshooting)
- [References](#references)

## Overview

This guide walks you through upgrading an existing X-Road 7.8 Configuration Proxy to X-Road 8. There is no Configuration Proxy upgrade wizard. The procedure in this guide uses `migration-cli.jar` and the package manager directly.

The upgrade is in place, on the same host. The host name, the address and the TLS certificate of the host stay the same, so the anchor URLs stay the same. The clients of the Configuration Proxy do nothing.

### What this guide covers

- A single Configuration Proxy host installed from native packages (DEB on Ubuntu), with the local database that the X-Road 8 package installs
- Step-by-step manual procedure
- The software token of the signer, including the case where auto-login is switched on
- Post-upgrade verification
- Rollback

### What this guide does not cover

- **An upgrade to a new host.** This guide upgrades the host that runs the X-Road 7.8 Configuration Proxy.
- **The operating system upgrade.** A host that runs Ubuntu 22.04 must first upgrade the operating system to Ubuntu 24.04.
- **Central Server upgrades** — see the [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md)
- **Security Server upgrades** — see the [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
- Upgrade from X-Road versions older than 7.8.3 — must first be brought to 7.8.3

### Disclaimer

Pre-release X-Road 8 software may behave differently from the final X-Road 8.0 release. **Configuration Proxy upgrades are operator-driven**; gaps in the procedure may exist and should be reported as GitHub issues.

## Prerequisites

| Requirement | Notes |
|---|---|
| Operating system | Ubuntu Server 24.04 LTS or 26.04 LTS. On Ubuntu 22.04, upgrade the operating system to 24.04 first. |
| Current X-Road version | 7.8.3. Earlier versions, including 7.8.0 to 7.8.2, must first be upgraded to 7.8.3. |
| Java | Java 25 must be installable from the OS package repositories (the X-Road 8 packages depend on it). Step 7 installs it before the package upgrade, because `migration-cli.jar` needs it. |
| Network reachability | Outbound HTTPS to `https://artifactory.niis.org` (X-Road 8 packages, GPG key, migration CLI), `https://pkgs.openbao.org` (OpenBao packages) and `https://openbao.org` (OpenBao signing key, step 4) |
| Root / sudo access | Required for all steps |
| Backup | One of two ways: a way to take an instance snapshot (LXD, hypervisor, cloud provider), or a place off the host for the file backup of step 2. |

Verify the current version:

```bash
dpkg-query -W -f='${Version}\n' xroad-confproxy
```

The output must begin with `7.8.3`. The package `xroad-confproxy` is the 7.8 name of `xroad-registry-proxy`.

Verify the operating system:

```bash
lsb_release -rs
```

The output must be `24.04` or `26.04`. On `22.04`, upgrade the operating system to 24.04 first.

## Before you start

1. **Make a backup.** Use one of these two ways:
   - an instance snapshot (LXD, hypervisor, cloud provider), if your platform offers one;
   - the file backup: the archive that [step 2](#manual-upgrade-procedure) of the procedure creates. Copy the archive off the host before step 6.

   [Rollback](#rollback) describes how to go back with each way.
2. **Stage the migration-CLI artifact.** Use the `migration-cli.jar` that is published with the X-Road 8 release you install. This command set downloads the published jar and checks its checksum:
   ```bash
   curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar       -o /var/tmp/migration-cli.jar
   curl -fsSL https://artifactory.niis.org/xroad-scripts/8.0.0-rc1/migration-cli.jar.sha256 -o /var/tmp/migration-cli.jar.sha256
   ( cd /var/tmp && awk '{print $1"  migration-cli.jar"}' migration-cli.jar.sha256 | sha256sum -c - )
   chmod 600 /var/tmp/migration-cli.jar
   ```

### Upgrade order and mixed versions

It is recommended to upgrade a Configuration Proxy after the Central Server of its main instance.

X-Road supports mixed versions: an X-Road 8 Configuration Proxy can run while its source is still on X-Road 7.8. In that case the X-Road 8 Configuration Proxy cannot get configuration version 7 from its source. For each cycle it writes warning and error lines for the failed download, some with a stack trace, then this warning with the stack trace of the failure:

```
Failed to distribute global configuration version 7: [<identifier>] download_error: configuration-client error (exit code 122), download failed
```

The identifier in the brackets is different in each cycle.

The Configuration Proxy then tries the older versions. Each version that it distributes gets this line:

```
Successfully distributed global configuration version <version>
```

The warning for version 7 is expected until the source is upgraded. It is not a fault of the upgrade.

## Manual upgrade procedure

Run all commands as root.

**1. Verify version.**

```bash
dpkg-query -W -f='${Version}\n' xroad-confproxy
```

Confirm the output begins with `7.8.3`. Stop here if it does not. `xroad-confproxy` is the 7.8 name of the package `xroad-registry-proxy`.

**2. Back up the Configuration Proxy files.**

```bash
TS=$(date +%Y-%m-%d_%H%M%S)
FILES="etc/xroad etc/cron.d/xroad-confproxy etc/apt/sources.list.d/xroad.list"
if [ -e /usr/share/xroad/autologin/custom-fetch-pin.sh ]; then
  FILES="$FILES usr/share/xroad/autologin/custom-fetch-pin.sh"
fi
( umask 077 && tar -czf "/var/lib/xroad/xroad-pre-v8-backup-${TS}.tar.gz" -C / $FILES )
```

The archive holds `/etc/xroad`, `/etc/cron.d/xroad-confproxy`, `/etc/apt/sources.list.d/xroad.list` and, when it exists, `/usr/share/xroad/autologin/custom-fetch-pin.sh`.

**3. Save the anchors and the address.** Generate the anchor of each proxy instance of this host and keep the file. Replace `<PROXY_NAME>` with the name of the instance.

```bash
sudo -u xroad confproxy-generate-anchor -p <PROXY_NAME> -f /var/lib/xroad/anchor-<PROXY_NAME>-7.8.xml
```

Then print the address of this host from the `[configuration-proxy]` section:

```bash
sed -n '/^\[configuration-proxy\]/,/^\[/p' /etc/xroad/conf.d/local.ini
```

Write down the value of `address`. X-Road 7.8 builds the anchor URLs from it. Step 10 checks it after the migration. Copy the anchors and the value off the host.

**4. Configure the OpenBao package repository.** The package `xroad-signer` depends on a secret store, and the package `xroad-secret-store-local` depends on OpenBao. Without this repository the installation in step 8 fails.

```bash
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc \
  -o /usr/share/keyrings/openbao-keyring.asc
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb stable main" \
  > /etc/apt/sources.list.d/openbao.list
apt-get update
```

**5. Stop the signer and the cron job.** X-Road 7.8 runs the Configuration Proxy from the cron job `/etc/cron.d/xroad-confproxy`. Delete the cron job and stop the signer:

```bash
rm -f /etc/cron.d/xroad-confproxy
systemctl stop xroad-signer
```

The archive of step 2 holds the cron job file.

**6. Switch the X-Road package repository from V7 to V8.**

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

**7. Install Java 25.** `migration-cli.jar`, staged in [Before you start](#before-you-start), is compiled for Java 25, and the X-Road 7.8 packages install only Java 21.

```bash
apt-get install -y openjdk-25-jre-headless
java -version 2>&1 | head -n 1
```

The first line of the output must report version 25. If it reports another version, run `update-alternatives --config java`, choose the Java 25 entry and check again.

**8. Upgrade the Configuration Proxy packages.** The package scripts may start the X-Road services. Stop these services again after the installation.

```bash
apt-get install -y xroad-registry-proxy xroad-secret-store-local
```

Both packages go in one command, so that a missing OpenBao repository (step 4) makes the installation fail with an error instead of quietly installing the remote secret store.

The installation also installs a local PostgreSQL server. It holds the `confproxy` database of the Configuration Proxy.

The packages can ask up to three questions:

- the database server connection string (default `127.0.0.1:5432`), which `xroad-secret-store-local` asks;
- the TLS certificate subject;
- the TLS certificate alternative names.

A question that an earlier installation already showed is not asked again. If a TLS question appears, answer it with the values of the existing certificate. The proposed default of a TLS question is the value that the earlier installation stored. If no value is stored, the default comes from the host name and the IP addresses of the host. Check the default before you press Enter. The package script of `xroad-registry-proxy` creates a new certificate only when one of the files `/etc/xroad/ssl/confproxy.crt`, `/etc/xroad/ssl/confproxy.key` and `/etc/xroad/ssl/confproxy.p12` is missing. On the host of an X-Road 7.8 Configuration Proxy these files exist, so the existing certificate stays. The package script writes the answers to the database.

Verify the version actually changed:

```bash
dpkg-query -W -f='${Version}\n' xroad-registry-proxy
```

The output must now begin with `8.`.

Stop every active X-Road service except `xroad-secret-store-local`, which the next steps need:

```bash
mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
  --no-legend --plain | awk '{print $1}' | grep -v '^xroad-secret-store-local\.service$')
for s in "${SERVICES[@]}"; do
  systemctl stop "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
done
```

**9. Run migration-CLI sub-steps.** The migration-CLI is shared between the Security Server, the Central Server and the Configuration Proxy. Pass `--installation=cp` to every sub-command. For a Configuration Proxy the tool accepts only the sub-commands `validate`, `ini-to-db`, `keyconf`, `signer-devices` and `signer-token-pins`. It refuses any other sub-command, and it refuses `--node`, before it does any work. A sub-command exits with an error when its source file is missing. The `if` checks in the script below skip the optional ones. `keyconf` always needs `/etc/xroad/signer/keyconf.xml`.

Run `validate` first, before the sub-commands that migrate data:

```bash
java -jar /var/tmp/migration-cli.jar validate --installation=cp
```

`validate` prints two checks: `/etc/xroad/local.ini` (a missing file is not a failure) and `/etc/xroad/db.properties`. When `db.properties` is missing, it logs an error and still exits with status 0, so read its output. Continue only when the output has no error.

`signer-devices` and `ini-to-db` print the list of properties they will write to the database. They then ask `Proceed with migration? [y/N]`. Without a terminal this prompt fails. The script below sets `XROAD_MIGRATION_AUTO_CONFIRM=true`, which answers yes. The script prints the property lists so that you can check them afterwards. It writes the values right after it prints each list, so you cannot stop the write. A property that already exists in the database is overwritten, so running the script again overwrites the database values with the values from the files.

`ini-to-db` copies the keys of the `[configuration-proxy]` section as `xroad.configuration-proxy.*` and the keys of the `[signer]` section as `xroad.signer.*`, with three exceptions. It renames the key `signer.client-timeout` to its X-Road 8 name. It does not copy the keys `signer.device-configuration-file` and `configuration-proxy.download-script`.

Save the following script to a file and run it with `bash`, so that `set -e` does not end your root shell and the soft token PIN does not stay in it. The script stops at the first sub-command that exits with a non-zero status. You need the PIN of the software token when you run the script: it asks for the PIN before the `keyconf` sub-command.

```bash
set -euo pipefail
export XROAD_MIGRATION_AUTO_CONFIRM=true

# ini-to-db: every override-*.ini, then local.ini
for ini in /etc/xroad/conf.d/override-*.ini /etc/xroad/conf.d/local.ini; do
  if [ -f "$ini" ]; then
    java -jar /var/tmp/migration-cli.jar ini-to-db --installation=cp "$ini" /etc/xroad/db.properties
  fi
done

# keyconf: signer state (soft token PIN required)
read -rsp 'Soft token PIN: ' XROAD_MIGRATION_SOFTTOKEN_PIN; echo
export XROAD_MIGRATION_SOFTTOKEN_PIN
java -jar /var/tmp/migration-cli.jar keyconf --installation=cp /etc/xroad/signer /etc/xroad/db.properties
unset XROAD_MIGRATION_SOFTTOKEN_PIN

# devices.ini: HSM/signer module declarations
if [ -f /etc/xroad/devices.ini ]; then
  java -jar /var/tmp/migration-cli.jar signer-devices --installation=cp /etc/xroad/devices.ini /etc/xroad/db.properties
fi

# signer-token-pins: only if a PIN source exists; the subshell keeps the secret store token out of this shell
if [ -f /usr/share/xroad/autologin/custom-fetch-pin.sh ] \
   || [ -f /etc/xroad/autologin ]; then
  ( source /etc/xroad/services/secret-store-local.conf
    java -jar /var/tmp/migration-cli.jar signer-token-pins --installation=cp )
fi
```

After `keyconf` the software token is logged out. Step 12 logs in to it.

`signer-token-pins` needs the secret store settings in its environment. The subshell in the example sources `/etc/xroad/services/secret-store-local.conf` for this, so the secret store token does not stay in your root shell. The tool reads the PIN from the first of these sources that exists:

1. the `<script-path>` argument, if you give one (a script that does not exist is an error, and no other source is tried);
2. `/usr/share/xroad/autologin/custom-fetch-pin.sh`;
3. `/usr/share/xroad/autologin/default-fetch-pin.sh`;
4. the PIN file `/etc/xroad/autologin`, read directly.

The command logs the source it used. If there is no source at all, the command exits with status 1. A host has a PIN source when the script `/usr/share/xroad/autologin/custom-fetch-pin.sh` or the file `/etc/xroad/autologin` exists. The `if` check in the example skips the command on a host that has no PIN source. Once the command stores a PIN in the secret store, it sets `xroad.signer.autologin.enabled=true` itself, so there is no extra step for that flag. A run where every PIN is already stored sets the flag only if it was never set.

Review the `keyconf` output. Act on lines marked ❌ and on lines that say a key was skipped. Such a line means that a soft token key file was not migrated; `keyconf` still exits with status 0. To restore the key, put `<keyId>.p12` back under `/etc/xroad/signer/softtoken/` and run `keyconf` again.

The script stops when a sub-command exits with a non-zero status. A failed sub-command often prints a Java stack trace too. Do not proceed if a command printed an exception.

**10. Check the address.** The anchor URLs are built from `xroad.configuration-proxy.address`. Its X-Road 8 default is `0.0.0.0`, and the Configuration Proxy builds no URL from it. The `ini-to-db` sub-command in step 9 copies the value from `local.ini` or from an `override-*.ini` file. Print the value:

```bash
/usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address
```

The command must print the value that you saved in step 3, not `0.0.0.0`. If it prints `0.0.0.0` or nothing, `ini-to-db` did not carry the value over. This happens when the address was set only in `/etc/xroad/conf.d/confproxy.ini`, because the script in step 9 does not pass that file to `ini-to-db`. Set the value yourself, and print it again:

```bash
/usr/share/xroad/scripts/db_property.sh set --yes -- xroad.configuration-proxy.address <address-from-step-3>
/usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address
```

**11. Start the Configuration Proxy services.**

```bash
for s in xroad-signer xroad-registry-proxy; do
  systemctl start "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
done
```

**12. Log in to the software token.** The signer starts with the software token logged out. On a host that has a PIN source (see step 9), the signer logs in by itself and you skip this step. On a host with no PIN source, log in as user `xroad`. The command asks for the PIN.

```bash
sudo -u xroad signer-console login-token 0
```

Do this after each start of the signer, as on X-Road 7.8.

Until the login, `xroad-registry-proxy` cannot sign. In each cycle it logs `Failed to distribute global configuration version <n>` with `signer.cannot_sign.token_not_active: Token '0' not active` and a stack trace. Only the lines with `signer.cannot_sign.token_not_active` stop after the login. The lines `Failed to distribute global configuration version 7` have another cause and go on after the login; see [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions).

The log can also hold the warning `Unable to download Global Configuration` with `global_conf_download_url_connection_failure`. The HTTPS download attempt from the source fails, and the HTTP attempt that follows it works. The upgrade does not cause it.

Next, run the Post-upgrade verification.

## Post-upgrade verification

Run all commands as root.

**1. Check that the expected services are active:**

```bash
systemctl list-units --type=service --state=active 'xroad-*'
```

Expect: `xroad-signer` and `xroad-registry-proxy`, both running. `xroad-base` and `xroad-secret-store-local` show `active (exited)`. `xroad-confclient` is not active. This is expected on a Configuration Proxy.

**2. Confirm the package versions:**

```bash
dpkg-query -W -f='${db:Status-Abbrev} ${Package} ${Version}\n' 'xroad-*' | awk '$1!="rc" && $1!="un" && $1!="pn"'
```

The filter hides only the lines with the status `rc` (removed, configuration files remain), `un` (known but not installed) and `pn` (purged). It does not hide a half-configured package (`iF`) or a package on hold (`hi`), so such a line is printed next to the `ii` lines (installed). Investigate every line that is not `ii`. The version in every line must begin with `8.`.

**3. Check that the software token is logged in.**

```bash
sudo -u xroad signer-console list-tokens
```

Token 0 must show as logged in. On a host with a PIN source, do not log in by hand before this check. Check that the signer did it:

```bash
journalctl -u xroad-signer _SYSTEMD_INVOCATION_ID="$(systemctl show -p InvocationID --value xroad-signer)" \
  | grep -F 'Autologin successful for token'
```

The command shows only the messages of the latest signer start. The output must have one line for each token that has a PIN. Skip this second command on a host with no PIN source.

**4. Check that the address is still set.**

```bash
/usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address
```

The output must be the value that you saved in step 3 of the procedure.

**5. Check that the Configuration Proxy signs and distributes the global configuration.** Wait for the next distribution cycle, then read the log of the service:

```bash
journalctl -u xroad-registry-proxy | grep -F 'Successfully distributed global configuration version'
```

The output must show new lines after the start of the service. For a proxy instance whose source is still on X-Road 7.8, the output has no line for version 7 from that instance, and the log has the warning that [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions) describes. The lines do not name the proxy instance. On a host with more than one proxy instance, the output can show lines for version 7 that belong to an instance whose source is on X-Road 8.

**6. Check that the anchor is the same.** Generate the anchor of each proxy instance again and compare it with the file that step 3 of the procedure saved:

```bash
sudo -u xroad confproxy-generate-anchor -p <PROXY_NAME> -f /var/lib/xroad/anchor-<PROXY_NAME>-8.xml
sed -E 's|<generatedAt>[^<]*</generatedAt>||' \
  /var/lib/xroad/anchor-<PROXY_NAME>-7.8.xml > /var/tmp/anchor-<PROXY_NAME>-7.8.cmp
sed -E 's|<generatedAt>[^<]*</generatedAt>||' \
  /var/lib/xroad/anchor-<PROXY_NAME>-8.xml > /var/tmp/anchor-<PROXY_NAME>-8.cmp
diff /var/tmp/anchor-<PROXY_NAME>-7.8.cmp /var/tmp/anchor-<PROXY_NAME>-8.cmp
```

The `diff` command must print nothing. The two anchors differ only in the element `generatedAt`, which holds the time of generation, and the `sed` commands remove it before the comparison. If the `confproxy-generate-anchor` command fails with the message `xroad.configuration-proxy.address is not set.`, go back to step 10 of the procedure.

**7. Delete the X-Road 7.8 files.** Do this only when checks 1 to 6 pass. X-Road 8 does not read these files.

The 7.8 packages put these files on the host, and the X-Road 8 packages do not ship them:

```
/etc/xroad/conf.d/confproxy.ini
/etc/xroad/conf.d/override-signer.ini
/etc/xroad/conf.d/confproxy-logback.xml
/etc/xroad/conf.d/common.ini
/etc/xroad/conf.d/signer.ini
/etc/xroad/conf.d/signer-logback.xml
/etc/xroad/conf.d/signer-console-logback.xml
/etc/xroad/conf.d/confclient-logback.xml
/etc/xroad/conf.d/confclient-logback-service.xml
```

> **Note.** The script in step 9 of the procedure does not pass `confproxy.ini`, `common.ini` and `signer.ini` to `ini-to-db`. If you changed a value in one of these files, add it to the database yourself before you delete the file. A key of the `[configuration-proxy]` section has the name `xroad.configuration-proxy.<key>` in the database, a key of the `[signer]` section has the name `xroad.signer.<key>`, and a key of the `[common]` section has the name `xroad.common.<key>`. One key has another name: `client-timeout` of the `[signer]` section is `xroad.common-rpc.channel.signer.deadline-after`. Do not add the keys `download-script` and `device-configuration-file`: X-Road 8 has no such properties. The script in step 9 already copied the values of `override-signer.ini`, so a changed value in that file needs no action.

```bash
/usr/share/xroad/scripts/db_property.sh set --yes -- xroad.configuration-proxy.<key> <value>
```

The migration-CLI has read these files, and a second run of it needs them:

```
/etc/xroad/conf.d/local.ini
/etc/xroad/conf.d/override-*.ini
/etc/xroad/devices.ini
/etc/xroad/signer/keyconf.xml
/etc/xroad/signer/softtoken/*.p12
/etc/xroad/signer/softtoken/.softtoken.p12
/etc/xroad/autologin
/usr/share/xroad/autologin/custom-fetch-pin.sh
```

The files under `/etc/xroad/signer` hold the keys of the software token, and `/etc/xroad/autologin` holds the PIN in plain text. Not every host has all of these files. The command below deletes `override-signer.ini` of the first list through its pattern `/etc/xroad/conf.d/override-*.ini`.

```bash
rm -f /etc/xroad/conf.d/confproxy.ini \
  /etc/xroad/conf.d/confproxy-logback.xml \
  /etc/xroad/conf.d/common.ini \
  /etc/xroad/conf.d/signer.ini \
  /etc/xroad/conf.d/signer-logback.xml \
  /etc/xroad/conf.d/signer-console-logback.xml \
  /etc/xroad/conf.d/confclient-logback.xml \
  /etc/xroad/conf.d/confclient-logback-service.xml \
  /etc/xroad/conf.d/local.ini /etc/xroad/conf.d/override-*.ini \
  /etc/xroad/devices.ini \
  /etc/xroad/signer/keyconf.xml \
  /etc/xroad/signer/softtoken/*.p12 /etc/xroad/signer/softtoken/.softtoken.p12 \
  /etc/xroad/autologin \
  /usr/share/xroad/autologin/custom-fetch-pin.sh
```

The archive of step 2 still holds all of these files, with the keys and the PIN file. Keep the archive in a safe place off the host while a rollback is possible, then delete it.

## Rollback

The upgrade is destructive once steps 6 (repo switch) and 8 (package install) have run. Once the migration-CLI has run, the configuration data is in the X-Road 8 database.

There are two ways to go back. Use the way that matches the backup that you made in [Before you start](#before-you-start).

**Snapshot restore.** Restore the instance snapshot that you took in [Before you start](#before-you-start).

**Restore from the file backup.** This way works in place, on the upgraded host. Run all commands as root. The archive is the file `/var/lib/xroad/xroad-pre-v8-backup-<TS-of-step-2>.tar.gz` that step 2 created. If it is not on the host, copy it back from the place where you saved it.

1. Stop the X-Road 8 services:

   ```bash
   mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
     --no-legend --plain | awk '{print $1}')
   for s in "${SERVICES[@]}"; do
     systemctl stop "$s"
     for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
   done
   ```

2. Remove the X-Road 8 packages and OpenBao with their data.

   > **Note.** The X-Road 8 packages installed OpenBao in step 8. The first block stops it and removes it with the directories `/etc/openbao`, `/opt/openbao` and `/var/lib/xroad-secret-store`. The directory `/etc/openbao` holds its configuration, unseal keys and root token. If OpenBao ran on the host before the upgrade, run only `apt-get purge -y 'xroad-*'` from the first block. Do not stop OpenBao and do not remove its directories.

   ```bash
   systemctl stop openbao
   apt-get purge -y 'xroad-*' openbao \
     && rm -rf /etc/openbao /opt/openbao /var/lib/xroad-secret-store
   ```

   The purge leaves some X-Road 8 files in `/etc/xroad` and the file `/etc/xroad.properties`. Remove them. Step 5 restores the directory `/etc/xroad/globalconf` from the archive.

   ```bash
   rm -rf /etc/xroad/globalconf
   rm -f /etc/xroad/db.properties /etc/xroad/secret-store-client-token /etc/xroad.properties
   ```

   > **Note.** The X-Road 8 packages installed a PostgreSQL server in step 8. The last block of this step removes it with all its data, including the databases `confproxy` and `openbao`. If PostgreSQL was installed on the host before the upgrade, run neither command of the last block: `apt-get purge` removes the server and `rm -rf` removes every database on it, not only the databases of X-Road 8.

   If PostgreSQL was not installed on the host before the upgrade, remove it with its data:

   ```bash
   apt-get purge -y 'postgresql*' \
     && rm -rf /var/lib/postgresql
   ```

3. Put the X-Road 7.8 package repository back and remove the X-Road 8 and OpenBao repository files. Step 6 renamed the X-Road 7.8 file to `/etc/apt/sources.list.d/xroad.list.v7.bak.<TS-of-step-6>`. Use the name that `ls /etc/apt/sources.list.d/xroad.list.v7.bak.*` shows.

   ```bash
   rm /etc/apt/sources.list.d/xroad.list /etc/apt/sources.list.d/openbao.list \
     /usr/share/keyrings/openbao-keyring.asc
   mv /etc/apt/sources.list.d/xroad.list.v7.bak.<TS-of-step-6> /etc/apt/sources.list.d/xroad.list
   apt-get update
   ```

4. Install the X-Road 7.8.3 packages of the Configuration Proxy with the version that begins with `7.8.3`. Run `apt-cache madison xroad-confproxy` to read it; on Ubuntu 24.04 it is `7.8.3-1.ubuntu24.04`. The upgrade removes the `xroad-autologin` package. Add `xroad-autologin=$VER` to the command when the host had that package.

   ```bash
   VER=7.8.3-1.ubuntu24.04
   apt-get install -y xroad-base=$VER xroad-confclient=$VER xroad-nginx=$VER \
     xroad-signer=$VER xroad-confproxy=$VER
   java -version 2>&1 | head -n 1
   ```

   X-Road 7.8.3 needs Java 21. If the first line of the output reports another version, run `update-alternatives --config java` and choose the Java 21 entry.
5. Stop the services again, because the installation can start them. Run the commands of step 1 of this list. Then restore the archive over the installed files:

   ```bash
   tar -xzpf /var/lib/xroad/xroad-pre-v8-backup-<TS-of-step-2>.tar.gz -C /
   ```

6. Start the signer, log in to the software token, and check the distribution:

   ```bash
   systemctl start xroad-signer
   sudo -u xroad signer-console login-token 0
   ```

   If you installed `xroad-autologin` in step 4 of this list, the `xroad-autologin` service logs in to the software token after the signer starts. Skip the login command. The cron job `/etc/cron.d/xroad-confproxy` runs the Configuration Proxy every minute. After two minutes, run this command and check that the files of each proxy instance have a time after the login:

   ```bash
   date
   ls -lR --time-style=full-iso /var/lib/xroad/public
   ```

## Troubleshooting

**Log files:**

- Migration-CLI output: stdout/stderr where you ran it.
- Service logs: `journalctl -u xroad-<service>` and `/var/log/xroad/*.log`.
- Log of `xroad-registry-proxy` and of the `confproxy` command-line tools: `/var/log/xroad/registry-proxy.log`. The 7.8 file `confproxy.log` stays on the disk and gets no new lines. Archive or delete it when you no longer need it. Change your log shipping, monitoring and alert rules to the new name.

**Common failure patterns:**

| Symptom | Likely cause | Resolution |
|---|---|---|
| `validate` logs an error about `/etc/xroad/db.properties` | The package upgrade in step 8 did not finish, so the file is missing | Finish the package installation, then run step 9 again |
| The tool refuses to run a sub-command | A sub-command that does not apply to a Configuration Proxy, or the option `--node`, was used | Use only `validate`, `ini-to-db`, `keyconf`, `signer-devices` and `signer-token-pins`, each with `--installation=cp` and without `--node` |
| `ini-to-db` or `signer-devices` fails because its file is missing | A sub-command was run by hand on a host that has no such file | Run the script of step 9. Its `if` checks skip the files that do not exist |
| `signer-token-pins` exits with status 1 and no PIN source | The host has no PIN source | Skip the sub-command and log in to the token by hand (step 12) |
| `signer-token-pins` reports a missing secret store setting | The secret store settings are not in the environment of the command | Run the command in the subshell of step 9 that sources `/etc/xroad/services/secret-store-local.conf` |
| `xroad.configuration-proxy.address is not set.` from `confproxy-generate-anchor` | The address is not set, or it is `0.0.0.0` | Do step 10 of the procedure |
| `Failed to distribute global configuration version 7` in the log of `xroad-registry-proxy` | The source of the Configuration Proxy is still on X-Road 7.8 | Expected. See [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions) |
| `Error distributing any global configuration version: …` | The Configuration Proxy could not distribute any version | Read the `Failed to distribute global configuration version` lines before it, with their stack traces |
| The signer does not sign after a start | The software token is logged out | Log in as in step 12 |

**Getting help:**

X-Road is an open source project. Open a GitHub issue at <https://github.com/nordic-institute/X-Road/issues> with the migration-CLI output attached. If a `db.properties` file is needed, remove the database password from it first.

## References

1. [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md)
2. [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
3. [Signer Console Users Guide](ug-sc_x-road_signer-console_user_guide.md)
4. [X-Road Terms and Abbreviations](../terms_x-road_docs.md)
