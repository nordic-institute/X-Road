# Registry Proxy Upgrade Guide: X-Road 7.8 to X-Road 8 <!-- omit in toc -->

**X-ROAD 8**

Version: 1.0  
Doc. ID: IG-CP-8-UPGRADE

---

## Version history <!-- omit in toc -->

| Date       | Version | Description     | Author          |
|------------|---------|-----------------|-----------------|
| 14.12.2026 | 1.0     | Initial version | Justas Samuolis |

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

This guide walks you through upgrading an existing X-Road 7.8 Registry Proxy to X-Road 8. There is no Registry Proxy upgrade wizard. The procedure in this guide uses `migration-cli.jar` and the package manager directly.

The upgrade is in place, on the same host. The host name, the address and the TLS certificate of the host stay the same, so the anchor URLs stay the same. The clients of the Registry Proxy do nothing.

### What this guide covers

- A single Registry Proxy host installed from native packages (DEB on Ubuntu), with the local database that the X-Road 8 package installs
- Step-by-step manual procedure
- The software token of the signer, including the case where auto-login is switched on
- Post-upgrade verification
- Rollback

### What this guide does not cover

- **Container and Kubernetes deployments**
- **A remote database**
- **An upgrade to a new host.** This guide upgrades the host that runs the X-Road 7.8 Registry Proxy.
- **The operating system upgrade.** A host that runs Ubuntu 22.04 must first upgrade the operating system to Ubuntu 24.04.
- **Registry upgrades** — see the [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md)
- **Connector upgrades** — see the [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
- Upgrade from X-Road versions older than 7.8.x — must first be brought to 7.8.x

### Disclaimer

Pre-release X-Road 8 software may behave differently from the final X-Road 8.0 release. **Registry Proxy upgrades are operator-driven**; gaps in the procedure may exist and should be reported as GitHub issues.

## Prerequisites

| Requirement | Notes |
|---|---|
| Operating system | Ubuntu Server 24.04 LTS or 26.04 LTS. On Ubuntu 22.04, upgrade the operating system to 24.04 first. |
| Current X-Road version | 7.8.x (any patch level). Earlier versions must first be upgraded to 7.8.x. |
| Database | The local database that the `xroad-confproxy` package installs. A remote database is not covered. |
| Java | Java 25 must be installable from the OS package repositories (the X-Road 8 packages depend on it). Step 7 installs it before the package upgrade, because `migration-cli.jar` needs it. |
| Network reachability | Outbound HTTPS to `https://artifactory.niis.org` (X-Road 8 packages, GPG key, migration CLI), `https://pkgs.openbao.org` (OpenBao packages) and `https://openbao.org` (OpenBao signing key, step 4) |
| Root / sudo access | Required for all steps |
| Host snapshot | A way to take a snapshot of the host (LXD, hypervisor, cloud provider). The snapshot is the rollback path. |

Verify the current version:

```bash
dpkg-query -W -f='${Version}\n' xroad-confproxy
```

The output must begin with `7.8.`.

Verify the operating system:

```bash
lsb_release -rs
```

The output must be `24.04` or `26.04`. On `22.04`, upgrade the operating system to 24.04 first.

## Before you start

1. **Take a host snapshot** (LXD, hypervisor, cloud provider). There is no backup tool for the Registry Proxy, so the snapshot is the rollback path — see [Rollback](#rollback).
2. **Save the items that a rollback and the verification need.** Copy them off the host:
   - the archive of `/etc/xroad` that step 2 creates;
   - the anchor of each proxy instance of this host, as step 3 generates it;
   - the value of `address` in the `[configuration-proxy]` section of `/etc/xroad/conf.d/local.ini`, as step 3 reads it;
   - the soft token PIN, in your password store. The `keyconf` sub-command in step 9 asks for it.
3. **Find out which software token case applies.** Run these commands on the X-Road 7.8 host, before the package upgrade:

   ```bash
   dpkg-query -W -f='${db:Status-Abbrev} ${Version}\n' xroad-autologin
   ls -l /usr/share/xroad/autologin/custom-fetch-pin.sh /etc/xroad/autologin
   ```

   The host has a PIN source when the script `/usr/share/xroad/autologin/custom-fetch-pin.sh` or the file `/etc/xroad/autologin` exists. The package `xroad-autologin` keeps its PIN in `/etc/xroad/autologin`. In that case the `signer-token-pins` sub-command in step 9 runs, switches auto-login on, and the signer logs in to the software token by itself. Otherwise the host has no PIN source. The signer does not log in by itself, and you log in to the token by hand (step 12). The upgrade of the packages in step 8 removes the `xroad-autologin` package, so run the commands before step 8.
4. **Stage the migration-CLI artifact.** Use the `migration-cli.jar` that is published with the X-Road 8 release you install. This command set downloads the published jar and checks its checksum:
   ```bash
   curl -fsSL https://artifactory.niis.org/xroad-scripts/0.0.1-beta/migration-cli.jar       -o /var/tmp/migration-cli.jar
   curl -fsSL https://artifactory.niis.org/xroad-scripts/0.0.1-beta/migration-cli.jar.sha256 -o /var/tmp/migration-cli.jar.sha256
   ( cd /var/tmp && awk '{print $1"  migration-cli.jar"}' migration-cli.jar.sha256 | sha256sum -c - )
   chmod 600 /var/tmp/migration-cli.jar
   ```

   The `0.0.1-beta` jar matches X-Road 8 Beta 2 only. For any later build, use the jar built from the same commit, as described below.

   If no jar is published for your release yet, build it from the same commit as the X-Road 8 packages. Run `./gradlew :tool:migration-cli:shadowJar` in the `src/` directory of the X-Road source tree. The jar is created under `src/tool/migration-cli/build/libs/`. Copy it to `/var/tmp/migration-cli.jar` on the Registry Proxy host and run `chmod 600` on it. A jar you built has no published checksum, so skip the checksum check.

### Upgrade order and mixed versions

Upgrade a Registry Proxy no later than the Registry of its main instance. This is the rule of Annex B in the [Protocol for Downloading Configuration](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

X-Road supports mixed versions: an X-Road 8 Registry Proxy can run while its source is still on X-Road 7.8. In that case the X-Road 8 Registry Proxy cannot get configuration version 7 from its source. For each cycle it writes this warning to its log, with the stack trace of the failure:

```
Failed to distribute global configuration version 7
```

The Registry Proxy then tries the older versions. Each version that it distributes gets this line:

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

Confirm the output begins with `7.8.`. Stop here if it does not.

**2. Snapshot /etc/xroad.**

```bash
TS=$(date +%Y-%m-%d_%H%M%S)
tar -czf "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" -C /etc xroad
chmod 600 "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz"
mv "/var/tmp/xroad-pre-v8-backup-${TS}.tar.gz" /var/lib/xroad/
```

**3. Save the anchors and the address.** Generate the anchor of each proxy instance of this host and keep the file. Replace `<PROXY_NAME>` with the name of the instance.

```bash
sudo -u xroad confproxy-generate-anchor -p <PROXY_NAME> -f /var/lib/xroad/anchor-<PROXY_NAME>-7.8.xml
```

Then print the address of this host from the `[configuration-proxy]` section:

```bash
sed -n '/^\[configuration-proxy\]/,/^\[/p' /etc/xroad/conf.d/local.ini
```

Write down the value of `address`. X-Road 7.8 builds the anchor URLs from it. Step 10 checks it after the migration. Copy the anchors and the value off the host (see [Before you start](#before-you-start)).

**4. Configure the OpenBao package repository.** The package `xroad-signer` depends on a secret store, and the package `xroad-secret-store-local` depends on OpenBao. Without this repository the installation in step 8 fails.

```bash
curl -fsSL https://openbao.org/assets/openbao-gpg-pub-20240618.asc \
  -o /usr/share/keyrings/openbao-keyring.asc
echo "deb [signed-by=/usr/share/keyrings/openbao-keyring.asc] https://pkgs.openbao.org/deb stable main" \
  > /etc/apt/sources.list.d/openbao.list
apt-get update
```

**5. Stop all X-Road services.**

```bash
mapfile -t SERVICES < <(systemctl list-units --type=service --state=active 'xroad-*' \
  --no-legend --plain | awk '{print $1}')
for s in "${SERVICES[@]}"; do
  systemctl stop "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" || break; sleep 2; done
done
```

The service set typically includes `xroad-signer` and `xroad-base`. X-Road 7.8 runs the Registry Proxy from the cron job `/etc/cron.d/xroad-confproxy`. This step does not stop that job; step 13 deletes it. nginx runs as `nginx`, not as an `xroad-*` unit, so this step does not stop it.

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

**8. Upgrade the Registry Proxy packages.** The package scripts may start the X-Road services. Stop these services again after the installation.

> **Warning.** Do not set `xroad.configuration-proxy.auto-init-soft-token` before `keyconf` has run in step 9. With this property set, the `xroad-confproxy` service initializes a fresh software token with a new PIN when it starts and the token is not initialized. The signer then cannot read the keys of X-Road 7.8.

```bash
apt-get install -y xroad-confproxy xroad-secret-store-local
```

Both packages go in one command, so that a missing OpenBao repository (step 4) makes the installation fail with an error instead of quietly installing the remote secret store.

The package script of `xroad-confproxy` asks the TLS questions at every configuration. It creates a new certificate only when one of the files `/etc/xroad/ssl/confproxy.crt`, `/etc/xroad/ssl/confproxy.key` and `/etc/xroad/ssl/confproxy.p12` is missing. On the host of an X-Road 7.8 Registry Proxy these files exist, so the existing certificate stays. Answer the questions with the values of that certificate. The package script writes the answers to the database. It also converts the parameter `signature-algorithm-id` in `/etc/xroad/conf.d/local.ini` to `signature-digest-algorithm-id`.

Verify the version actually changed:

```bash
dpkg-query -W -f='${Version}\n' xroad-confproxy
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

**9. Run migration-CLI sub-steps.** The migration-CLI is shared between the Connector, the Registry and the Registry Proxy. Pass `--installation=cp` to every sub-command. For a Registry Proxy the tool accepts only the sub-commands `validate`, `ini-to-db`, `keyconf`, `signer-devices` and `signer-token-pins`. It refuses any other sub-command, and it refuses `--node`, before it does any work. A sub-command exits with an error when its source file is missing. The `if` checks in the script skip the optional ones. `keyconf` always needs `/etc/xroad/signer/keyconf.xml`.

`signer-devices` and `ini-to-db` print the list of properties they will write to the database. They then ask `Proceed with migration? [y/N]`. Without a terminal this prompt fails. The script sets `XROAD_MIGRATION_AUTO_CONFIRM=true`, which answers yes. The script prints the property lists so that you can check them afterwards. It writes the values right after it prints each list, so you cannot stop the write. A property that already exists in the database is overwritten, so running the script again overwrites the database values with the values from the files.

`ini-to-db` copies the keys of the `[configuration-proxy]` section as `xroad.configuration-proxy.*` and the keys of the `[signer]` section as `xroad.signer.*`.

Save the following script to a file and run it with `bash`, so that `set -e` does not end your root shell and the soft token PIN does not stay in it. The script stops at the first sub-command that exits with a non-zero status.

```bash
set -euo pipefail
export XROAD_MIGRATION_AUTO_CONFIRM=true

java -jar /var/tmp/migration-cli.jar validate --installation=cp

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

`validate` is of use only after the package upgrade in step 8. It checks that `/etc/xroad/db.properties` exists. When the file is missing, it logs an error and still exits with status 0, so read its output.

After `keyconf` the software token is logged out. Step 12 logs in to it.

`signer-token-pins` needs the secret store settings in its environment. The subshell in the example sources `/etc/xroad/services/secret-store-local.conf` for this, so the secret store token does not stay in your root shell. The tool reads the PIN from the first of these sources that exists:

1. the `<script-path>` argument, if you give one (a script that does not exist is an error, and no other source is tried);
2. `/usr/share/xroad/autologin/custom-fetch-pin.sh`;
3. `/usr/share/xroad/autologin/default-fetch-pin.sh`;
4. the PIN file `/etc/xroad/autologin`, read directly.

The command logs the source it used. If there is no source at all, the command exits with status 1. The `if` check in the example skips the command on a host that has no PIN source (see [Before you start](#before-you-start)). Once the command stores a PIN in the secret store, it sets `xroad.signer.autologin.enabled=true` itself, so there is no extra step for that flag. A run where every PIN is already stored sets the flag only if it was never set.

Review the `keyconf` output. Act on lines marked ❌ and on lines that say a key was skipped. Such a line means that a soft token key file was not migrated; `keyconf` still exits with status 0. To restore the key, put `<keyId>.p12` back under `/etc/xroad/signer/softtoken/` and run `keyconf` again.

The script stops when a sub-command exits with a non-zero status. A failed sub-command often prints a Java stack trace too. Do not proceed if a command printed an exception.

**10. Check the address.** The anchor URLs are built from `xroad.configuration-proxy.address`. Its X-Road 8 default is `0.0.0.0`, and the Registry Proxy builds no URL from it. The `ini-to-db` sub-command in step 9 copies the value from `local.ini` or from an `override-*.ini` file. Print the value:

```bash
/usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address
```

The command must print the value that you saved in step 3, not `0.0.0.0`. If it prints `0.0.0.0` or nothing, `ini-to-db` did not carry the value over. This happens when the address was set only in `/etc/xroad/conf.d/confproxy.ini`, because the script in step 9 does not pass that file to `ini-to-db`. Set the value yourself, and print it again:

```bash
/usr/share/xroad/scripts/db_property.sh set --yes -- xroad.configuration-proxy.address <address-from-step-3>
/usr/share/xroad/scripts/db_property.sh get xroad.configuration-proxy.address
```

**11. Start the Registry Proxy services.**

```bash
for s in xroad-signer xroad-confproxy; do
  systemctl start "$s"
  for _ in {1..30}; do systemctl is-active --quiet "$s" && break; sleep 2; done
done
```

**12. Log in to the software token.** The signer starts with the software token logged out. On a host that has a PIN source (see [Before you start](#before-you-start)), the signer logs in by itself and you skip this step. On a host with no PIN source, log in as user `xroad`. The command asks for the PIN.

```bash
sudo -u xroad signer-console login-token 0
```

Do this after each start of the signer, as on X-Road 7.8.

**13. Delete the leftover X-Road 7.8 files.** The X-Road 8 package does not ship these files. The 7.8 package put them on the host:

```
/etc/cron.d/xroad-confproxy
/etc/xroad/conf.d/confproxy.ini
/etc/xroad/conf.d/override-signer.ini
/etc/xroad/conf.d/confproxy-logback.xml
```

The cron job `/etc/cron.d/xroad-confproxy` runs the 7.8 script `/usr/share/xroad/scripts/confproxy-update.sh` every minute. Delete exactly these four files.

```bash
rm -f /etc/cron.d/xroad-confproxy \
  /etc/xroad/conf.d/confproxy.ini \
  /etc/xroad/conf.d/override-signer.ini \
  /etc/xroad/conf.d/confproxy-logback.xml
```

Next, run the Post-upgrade verification.

## Post-upgrade verification

**1. Check that the expected services are active:**

```bash
systemctl list-units --type=service --state=active 'xroad-*'
```

Expect: `xroad-signer` and `xroad-confproxy`, both running. `xroad-secret-store-local` is active.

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

**5. Check that the Registry Proxy signs and distributes the global configuration.** Wait for the next distribution cycle, then read the log of the service:

```bash
journalctl -u xroad-confproxy | grep -F 'Successfully distributed global configuration version'
```

The output must show new lines after the start of the service. If the source of the Registry Proxy is still on X-Road 7.8, the output has no line for version 7 and the log has the warning that [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions) describes.

**6. Check that the anchor is the same.** Generate the anchor of each proxy instance again and compare it with the file that step 3 of the procedure saved:

```bash
sudo -u xroad confproxy-generate-anchor -p <PROXY_NAME> -f /var/lib/xroad/anchor-<PROXY_NAME>-8.xml
sed -E 's|<generatedAt>[^<]*</generatedAt>||' \
  /var/lib/xroad/anchor-<PROXY_NAME>-7.8.xml > /var/tmp/anchor-<PROXY_NAME>-7.8.cmp
sed -E 's|<generatedAt>[^<]*</generatedAt>||' \
  /var/lib/xroad/anchor-<PROXY_NAME>-8.xml > /var/tmp/anchor-<PROXY_NAME>-8.cmp
diff /var/tmp/anchor-<PROXY_NAME>-7.8.cmp /var/tmp/anchor-<PROXY_NAME>-8.cmp
```

The `diff` command must print nothing. The two anchors differ only in the element `generatedAt`, which holds the time of generation, and the `sed` commands remove it before the comparison. If the `confproxy-generate-anchor` command fails with the message `xroad.configuration-proxy.address has not been configured`, go back to step 10 of the procedure.

## Rollback

The upgrade is destructive once steps 6 (repo switch) and 8 (package install) have run. Once the migration-CLI has run, the configuration data is in the X-Road 8 database.

**Snapshot restore.** Restore the host snapshot that you took in [Before you start](#before-you-start). There is no backup tool for the Registry Proxy, so no other rollback path is supported.

**Before step 6.** Steps 1 to 5 change no X-Road data. To go back, remove `/etc/apt/sources.list.d/openbao.list` and `/usr/share/keyrings/openbao-keyring.asc`, run `apt-get update`, and run `systemctl start` for the services that step 5 stopped.

## Troubleshooting

**Log files:**

- Migration-CLI output: stdout/stderr where you ran it.
- Service logs: `journalctl -u xroad-<service>` and `/var/log/xroad/*.log`.

**Common failure patterns:**

| Symptom | Likely cause | Resolution |
|---|---|---|
| `validate` logs an error about `/etc/xroad/db.properties` | The package upgrade in step 8 did not finish, so the file is missing | Finish the package installation, then run step 9 again |
| The tool refuses to run a sub-command | A sub-command that does not apply to a Registry Proxy, or the option `--node`, was used | Use only `validate`, `ini-to-db`, `keyconf`, `signer-devices` and `signer-token-pins`, each with `--installation=cp` and without `--node` |
| `ini-to-db` or `signer-devices` fails because its file is missing | The script ran the sub-command on a host that has no such file | Run the script of step 9. Its `if` checks skip the files that do not exist |
| `signer-token-pins` exits with status 1 and no PIN source | The host has no PIN source | Skip the sub-command and log in to the token by hand (step 12) |
| `signer-token-pins` reports a missing secret store setting | The secret store settings are not in the environment of the command | Run the command in the subshell of step 9 that sources `/etc/xroad/services/secret-store-local.conf` |
| `xroad.configuration-proxy.address has not been configured` from `confproxy-generate-anchor` | The address is not set, or it is `0.0.0.0` | Do step 10 of the procedure |
| `Failed to distribute global configuration version 7` in the log of `xroad-confproxy` | The source of the Registry Proxy is still on X-Road 7.8 | Expected. See [Upgrade order and mixed versions](#upgrade-order-and-mixed-versions) |
| `Error distributing any global configuration version: …` | The Registry Proxy could not distribute any version | Read the `Failed to distribute global configuration version` lines before it, with their stack traces |
| The signer does not sign after a start | The software token is logged out | Log in as in step 12 |

**Getting help:**

X-Road is an open source project. Open a GitHub issue at <https://github.com/nordic-institute/X-Road/issues> with the migration-CLI output attached. If a `db.properties` file is needed, remove the database password from it first.

## References

1. [Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md)
2. [Security Server Upgrade Guide](ig-ss_x-road_v8_security_server_upgrade_guide.md)
3. [Signer Console Users Guide](ug-sc_x-road_signer-console_user_guide.md)
4. [Protocol for Downloading Configuration](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md)
5. [X-Road Terms and Abbreviations](../terms_x-road_docs.md)
