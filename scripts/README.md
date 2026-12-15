# scripts/ — task→script map

All build, packaging, and dev-environment scripts live here. One place, no forwarders.

Run paths are relative to `scripts/` unless noted.

---

## Daily inner loop

| Task | Script | Run from |
|---|---|---|
| Compile everything | `./compile-all.sh` | `scripts/` |
| Compile one module (faster) | `./compile-module.sh <module>` | `scripts/` |
| **Build all local tiers** (infra + Security Server + Central Server) | `./build-images.sh` | `scripts/` |
| Build native DEB/RPM packages | `./build-native-packages.sh -r resolute -r rpm-el9` | `scripts/` |

`build-images.sh` is the one-command local flow: a bare run starts the local registry, builds
the dev-infra images, compiles the full codebase, and builds/pushes the Security Server and
Central Server images to `localhost:5555`. Run it before `gradlew intTest` to ensure the
containerized test tier sees fresh images. Trim tiers you don't need with `--skip-*`; for
granular single-image selection call `images/build-security-server.sh <service...>` directly.

```
./build-images.sh [options]      # bare = infra + security-server + central-server
  --skip-infra      skip the dev-infra tier (openbao, testca, postgres-dev, nginx-cp)
  --skip-ss         skip the Security Server tier (Gradle compile + SS images)
  --skip-cs         skip the Central Server tier (DEB build + CS image)
  -s, --skip-tests  skip tests during the Gradle build
  -b, --no-build    reuse existing artifacts and packages; only rebuild images
  -r, --registry R  target registry (default: localhost:5555)
      --no-registry skip the local-registry guard
```

---

## Image builds — `images/`

| Script | Builds |
|---|---|
| `images/build-security-server.sh` | SS runtime images (`ss-*`); reads `lib/service-config.csv`. For granular single-image selection call this directly, e.g. `images/build-security-server.sh proxy signer` |
| `images/build-central-server.sh` | Central Server dev image |
| `images/build-dev-infra.sh` | Dev-infra images (openbao, testca, postgres-dev, nginx-cp) |
| `images/build-builder.sh [-f] [--no-cache] [--no-push] <release\|all>` | Package-builder toolchain images (`deb-resolute`, `deb-noble`, `rpm-el9`, `rpm-el10`). `-f` skips the registry pull, `--no-cache` builds without cache, `--no-push` builds single-platform images locally and skips the push (used so CI can scan before it pushes) |
| `XROAD_MIRROR_TOKEN=<token> images/test-mirror-layer-leak.sh <image>...` | Layer scan for images built with a package mirror: fails when a layer or the image configuration holds the mirror token, or when the final filesystem keeps the apt TLS override, the mirror source file or the set-aside directory, or lacks the original Ubuntu sources. It also fails when the saved archive lacks the configuration file or a layer file, or holds one with no content, because nothing could then be scanned. It runs its negative control first and scans nothing when the control fails. Exit 0 clean, 1 finding or failed control, 2 usage error or a control probe that could not be built. Runs in CI after each image build when mirrors are on |
| `images/test-mirror-layer-leak-control.sh` | Negative control for the layer scan: builds a probe image with a dummy token, the apt TLS override, a mirror source file, a set-aside directory and no Ubuntu sources, and passes only when the scan reports each, including a token finding on a layer. It fails when the scan could not read the probe image content. The layer scan runs it first; it also runs alone. Exit 0 the scan caught the probe, 1 it did not, 2 the probe could not be built |
| `images/test-secret-store-init.sh [image]` | Container test of the secret store scripts (init, config writer, unseal, cluster bundle) on the dev OpenBao image (default `localhost:5555/openbao-dev:latest`); runs in CI as `secret-store-init-test` |
| `images/test-opmonitor-env.sh [image]` | Container test of op-monitor's native environment file `opmonitor.conf`: which `DB_CONFIG_SOURCE_*` variables it exports with and without the proxy launcher (default image `ubuntu:24.04`); runs in CI as `opmonitor-env-test` |
| `images/test-installer.sh [image]` | Container test (default image `ubuntu:24.04`) of the RHEL paths of the Security Server installer, with `dnf` and `rpm` stand-ins: the serverconf URL pre-seed, the install wiring and the stop when RHEL 9 offers no PostgreSQL 15 client. Also tests the upgrade preflight: the PostgreSQL client check, the database master user check, and the Ubuntu database host check with the container's real debconf. Runs in CI as `installer-test`. |
| `images/test-preflight-repository.sh [image]` | Container test of the upgrade wizard's X-Road 8 repository check on RHEL, with the real `dnf` and `rpm` against local `file://` repositories of dummy noarch packages (default image `rockylinux:9`; needs network access for `rpm-build` and `createrepo_c`): all packages present, an installed package missing, an X-Road 7 version only; runs in CI as `preflight-repository-test` on Rocky Linux 9 and 10 |
| `images/test-setup-serverconf-db.sh [image]` | Container test of the Security Server database setup scripts `setup_serverconf_db.sh` and `setup_messagelog_db.sh`, with stub `psql`, `su` and `liquibase.sh`: which database host the scripts keep or take from the installer answer, what they do on a cluster secondary, and that a re-run changes nothing (default image `ubuntu:24.04`); runs in CI as `setup-serverconf-db-test` |
| `images/test-installer-join.sh [image]` | Container test of the join mode of the Security Server installer, with the real tasks `tasks/export_db_credentials.sh` and `tasks/join_shared_database.sh` and a real PostgreSQL container: node 1 exports its database credentials and node 2 joins from the file. It checks that a bad credential file is rejected before anything is written, that no role password changes, that no password reaches the output or a command line, and that two nodes get their own message log databases (default image `postgres:18`; `INSTALLER_DIR` overrides the installer directory); runs in CI as `installer-join-test` |
| `images/test-installer-node-guard.sh [image]` | Container test of the node guards of the Security Server upgrade wizard, with stub `java`, `psql`, `curl`, `whiptail` and `db_property.sh`: which steps a primary, a master, a secondary, a slave and a node without a type run, and that a re-run on a secondary changes nothing (default image `ubuntu:24.04`); runs in CI as `installer-node-guard-test` |

---

## Native packages — `packages/`

`packages/build-deb.sh` and `packages/build-rpm.sh` run **inside** the builder containers.
`build-native-packages.sh` invokes them via `docker run`; do not run them directly.

---

## Helm charts — `charts/`

| Script | Purpose |
|---|---|
| `charts/publish.sh` | Package + push charts to an OCI registry |
| `charts/test-local.sh` | Local smoke test: package + push to `localhost:5555` |

---

## Dev environments

Both stacks have `dev.sh` for per-module inner-loop work and `start-env.sh` for full bring-up.
The two `dev.sh` files are distinct scripts disambiguated by directory.

### LXD stack — `env-lxd/`

Hosts: macOS (Lima VM) and Linux/WSL2 (direct). See `env-lxd/README.md` for setup and
`env-lxd/docs/linux-wsl-setup.md` for the Linux/WSL2 procedure.

| Script | Purpose |
|---|---|
| `env-lxd/start-env.sh` | Compile + package + provision containers + init |
| `env-lxd/stop-env.sh` | Stop environment and clean up host networking |
| `env-lxd/stop-all-lxd-containers.sh` | Stop all `xrd-*` containers quickly |
| `env-lxd/dev.sh` | Per-module inner loop (build / deploy / both) |
| `env-lxd/scripts/delete-env.sh` | Destroy the containers |
| `env-lxd/scripts/snapshot-containers.sh` | Snapshot containers for fast reset |
| `env-lxd/scripts/restore-containers.sh` | Restore from snapshot |
| `env-lxd/scripts/setup-mac.sh` | One-time macOS provisioning (Lima, LXC, socket_vmnet) |

### Kubernetes / KinD stack — `env-k8s/`

| Script | Purpose |
|---|---|
| `env-k8s/start-env.sh` | Build images → KinD cluster → Helm install → init |
| `env-k8s/delete-env.sh` | Tear down Helm releases + KinD cluster |
| `env-k8s/port-forward.sh` | (Re)start kubectl port-forwards |
| `env-k8s/preflight.sh` | Check required tooling |
| `env-k8s/lint.sh` | ansible-lint + yamllint |
| `env-k8s/dev.sh` | Per-service inner loop (build image + load + rollout) |

```
env-lxd/dev.sh -b -d -m <module>
env-k8s/dev.sh -b -d -m <service>
  -b  build (Gradle / image)
  -d  deploy into the running stack
  -m  module or service name (resolved via lib/service-config.csv)
```

---

## Release tooling — `release/`

| Script | Purpose |
|---|---|
| `release/set-version.sh <x.y.z[-qualifier]> --build-type SNAPSHOT\|RELEASE [--last-supported x.y.z] [--release-date] [--dry-run]` | Sets the product version in every file that carries a copy: Gradle `xroadVersion` and `xroadBuildType`, the Debian changelog, the Helm values and the Security Server and configuration proxy Compose environment templates; `CHANGELOG.md` and the sidecar files change only when `x.y.z` changes. The qualifier is lowercase letters and digits (`rc1`, `beta2`). `--build-type` is required on every write run, also on a `--dry-run`, so that a re-run cannot change the build type by accident; image and chart tags carry `-SNAPSHOT` only for `SNAPSHOT`. After writing, the script runs the `--check` comparison and exits 2, naming the file, when a copy still differs. `--last-supported` also updates the last supported version in the package build scripts and `min-supported-client-version` in the country profiles; without it these stay unchanged. `--release-date` stamps the date on the `CHANGELOG.md` heading and finalises the Debian stanza. `--dry-run` prints the changes and writes none. A second run with the same arguments changes nothing. Non-interactive; runs on macOS and Linux |
| `release/set-version.sh --check` | Takes no other option. Checks every copy against the Gradle `xroadVersion` and `xroadBuildType`: exits 1 and prints one line per copy that disagrees, exits 2 when a Gradle property is missing or invalid, exits 0 when all agree. This check and the test below run in CI as `CI: Version Copies Check` |
| `release/test-set-version.sh` | Shell test of `set-version.sh` and `lib/version-format.sh` on a temporary copy of the real guarded files; the working tree is never changed |
| `release/installer-s3.sh` | Publish installer bundle to S3 |
| `release/installer-artifactory.sh` | Publish installer bundle to Artifactory |

`release/_installer-common.sh` is shared by the two publish scripts; not run directly.

### Version procedure

1. develop: `release/set-version.sh <next> --build-type SNAPSHOT`, for example `8.0.0-rc1`.
2. Release branch `release-<xroadVersion>`: `release/set-version.sh <version> --build-type RELEASE`, for example `8.0.0-rc1`. The branch name must equal `release-<xroadVersion>`, because the verifier-tools publish pipeline compares the two.
3. Right after the cut, develop moves to the next pre-release with the same command as step 1; after RC1 that is `8.0.0-rc2`.
4. Publication, on the release branch: `release/set-version.sh <version> --build-type RELEASE --release-date`, for example `8.0.0`. Add `--last-supported x.y.z` when the oldest supported X-Road 7 version changes.
5. Release checklist, for text the script does not own:
   - for a base version change (`x.y.z`) only: the default `version` in `sidecar/verify.sh` (and its `--version` help text), and the default image tag in `src/security-server/e2e-test/src/intTest/resources/compose.ss0-sidecar.e2e.yaml`;
   - the release link in the core `README.md`;
   - the chart version in the Kubernetes installation guide of the Security Server;
   - the migration note in the Central Server upgrade guide;
   - the decision on the installer `xroad-scripts` folder;
   - `publiccode.yml`, at the final release.

Pre-release package versions use the tilde form (`8.0.0~rc1`), which sorts below the final `8.0.0`. `packages/build-rpm.sh --print-version` prints the RPM version derived from `xroadVersion` and exits.

---

## Shared library — `lib/`

`lib/base-script.sh` is sourced by all scripts (logging, registry guard, module lookup).
`lib/service-config.csv` is the single module→image/Gradle-path map.
`lib/version-format.sh` holds the version rules of the release scripts (validation and the Debian, RPM and image forms).
`lib/test-helpers.sh` holds the result helpers of the shell tests.
None is run directly.
