# Security Server e2e test suite

End-to-end tests for the Security Server. A single `e2eTest` task runs the suite
against any target; the target is chosen with the `-Pe2e.env-mode` Gradle
property, which the task forwards as the `test-framework.env-mode` system
property:

| Mode | `-Pe2e.env-mode` | What it talks to |
|------|------------------|------------------|
| Compose (default) | `compose` | Docker Compose stack, brought up by the harness |
| LXD | `lxd` | Pre-provisioned LXD containers, managed externally |

To add a deployment target: add a `case` in `E2eStackSessionListener` (mapping
the mode to its `*EnvSetup`) and run with `-Pe2e.env-mode=<new-mode>`. No Gradle
change is needed unless the new mode also needs the harness to boot a local
stack — only `compose` wires the `generateIntTestEnv`/`copyComposeFiles` deps.

## Running locally — Compose mode

Compose mode is the default. The harness starts the Compose stack, runs the
bootstrap, executes the suite, then tears the stack down.

The stack pulls every image, the signer-with-hsm image (`SIGNER_HSM_IMG`) included, from the local
registry. The harness never builds it. `core/scripts/build-images.sh` pushes it, after it builds
`ss-signer`.

```bash
cd core/src
./gradlew :security-server:e2e-test:e2eTest
```

To run a single test class or method directly:

```bash
./gradlew :security-server:e2e-test:e2eTest --tests "SsProxyMessageFlowTest"
```

### ss0 as a sidecar container

Compose mode also has an ss0-only stack switch, `-Pe2e.ss0-stack`, that swaps ss0 (ss1, the Central
Server stack and hurl are unaffected) from today's per-service stack to one full sidecar container
(embedded PostgreSQL, embedded OpenBao, every service under supervisord):

| `-Pe2e.ss0-stack` | ss0 shape |
|--------------------|-----------|
| `default` | Today's ~17-container per-service stack |
| `sidecar` | One `xroad-security-server-sidecar` container |

The sidecar image is built from tree-built Ubuntu DEBs, not published packages. From
`core/sidecar/`, after `core/scripts/packages/build-deb.sh` (or an equivalent tree build) has
produced DEBs under `core/deployment/native-packages/build/ubuntu26.04`:

```bash
cd core/sidecar
./docker-build.sh --target=full --packages-path=../deployment/native-packages/build/ubuntu26.04
```

This produces the local image `xroad-security-server-sidecar:8.0.0`. The harness resolves the
sidecar image the same way it
resolves every other service image — through the generated `.env` (`SIDECAR_IMG`, tagged
`<registry>/xroad-security-server-sidecar:<tag>`) — so tag the locally built image under that
reference before running the suite:

```bash
# <registry> = core/src/gradle.properties' xroadImageRegistry (localhost:5555)
# <tag>      = its xroadVersion and xroadBuildType joined with a dash (just xroadVersion when
#              xroadBuildType is RELEASE), unless -PxroadImageTag overrides it
docker tag xroad-security-server-sidecar:8.0.0 <registry>/xroad-security-server-sidecar:<tag>
```

Unlike the other e2e services, the sidecar service declares no `pull_policy`, so Compose never
contacts the registry for it: whichever local image already carries that tag wins, however stale,
and a run against an outdated sidecar reads as a genuine result. Re-tag from a fresh build — or
`docker pull` the reference — before every local run. The `xrd-registry` container still has to be
up for the rest of the stack, whose services do pull; `core/scripts/build-images.sh` starts it if it
is not already running.

Then run the suite with the variant selected:

```bash
cd core/src
./gradlew :security-server:e2e-test:e2eTest -Pe2e.ss0-stack=sidecar
```

The batch-signing and op-monitor configuration today's ss0 overlays seed via one-shot psql containers
is seeded here by scripts mounted into the sidecar's first-boot hook directory
(`/etc/xroad/entrypoint.d`, see `core/sidecar/SIDECAR.md`), calling the native `db_property.sh` tool
instead. Messagelog DB and archive operations exec into the single container (psql against the
embedded PostgreSQL, the archiver CLI as the `xroad` user) in place of the multi-container stack's
dedicated `db-messagelog`/`message-log-cli` containers. The suite — bootstrap, registration,
message exchange in both directions, monitoring, batch signing, and the ss0 archive scenario —
passes against the variant. Some test classes skip themselves. Both compose shapes skip these:

- `AclParityTest`: legacy ACL, disabled.
- `OpMonitorHostSmokeTest` and `SsExternalOpMonitorTest`: they need a bare op-monitor host, which only
  the LXD mode has.
- The revocation test in `SsMemberDeprovisioningTest`: disabled.
- `SsStatusListRolloverTest`: it needs `CsIssuerDbOps`, which only the native-host adapters (`LxdEnvSetup`, `RemoteEnvSetup`) implement.

The sidecar variant also skips three classes that need the multi-container stack:

- `SsAgreementTokenKeyPruningTest`: only the multi-container stack runs ss0 with the short
  agreement-token key settings.
- `SsIssuerOutageTest`: the harness cannot stop the Issuer Service and restart ss0's dataspace
  services in the single container.
- `SsOpMonitorAllowListTest`: only the multi-container stack runs ss0 with a separate op-monitor
  service.

The dataspace scenarios that use `DsControlPlaneDbOps` and `DidResolutionOps` run on both compose
shapes; the sidecar variant runs `psql` and `curl` inside its one container for them.

Softtoken-signer coverage is dropped from this variant: the sidecar image has no split-signer
process, so a stack running it can never carry the softtoken-signer feature overlay. The k8s e2e mode
keeps the split enabled on its ss0 and is this feature's documented coverage home; the LXD mode has
never enabled it either.

## Running locally — LXD mode

LXD mode assumes the LXD environment is already running and bootstrapped. The
harness does **not** provision, bootstrap, or tear anything down — that is the
responsibility of the provisioning tooling.

1. Provision and bootstrap the environment:

   ```bash
   cd core/scripts/env-lxd
   ./start-env.sh
   ```

   This runs Ansible (`xroad_dev.yml`) and the hurl bootstrap (`xroad-hurl`
   role), producing a fully federated LXD stack at the `xrd-*.lxd` hosts.
   The playbook gives the Security Servers the same short serverconf cache
   period and globalconf download interval as the compose stack. The tests
   read the cache period from the servers, so an environment provisioned
   before these timers existed still passes, only slower; recreate it
   (`./start-env.sh --recreate`) to get the short timers.

2. Ensure your workstation resolves `xrd-*.lxd` hostnames. On Linux run:

   ```bash
   ./scripts/setup-linux-net.sh apply
   ```

3. Run the suite against the live LXD environment:

   ```bash
   cd core/src
   ./gradlew :security-server:e2e-test:e2eTest -Pe2e.env-mode=lxd
   ```

`-Pe2e.env-mode=lxd` sets the `test-framework.env-mode=lxd` system property and
supports the same `--tests` narrowing as the default run. Address defaults
mirror the Ansible `vars.env` (`xrd-ss0.lxd`, `xrd-ss1.lxd`, etc.) and can be
overridden via environment variables — see `test-framework.lxd.*` properties.

The Central Server database hosts are set with `test-framework.topology.cs-db-hosts`
(`TEST_FRAMEWORK_TOPOLOGY_CS_DB_HOSTS`; comma separated). Unset, the program uses the single
Central Server host `xrd-cs`. With database hosts set, each Central Server database call goes to the
host that is not in recovery, found again on every call. `CsClusterTest` reads the Central Server node
addresses from the high-availability cluster status API and skips when it lists fewer than two nodes. The run command for the two-node cluster
profile is in [`scripts/env-lxd/cluster/README.md`](../../../scripts/env-lxd/cluster/README.md#run-the-e2e-program).

## Running against remote machines — remote mode

`-Pe2e.env-mode=remote` attaches to pre-provisioned machines reached over SSH. It performs the same host
operations as the LXD mode; the topology and Central Server database hosts are set as in LXD mode.
The `test-framework.remote.*` properties (environment variable: upper case, dots and dashes as underscores):

| Property | Meaning |
|---|---|
| `cs-host`, `ca-host`, `ss0-host`, `ss1-host` | required; address of the machine, for the test JVM and for SSH |
| `opmon-host`, `is-host` | optional |
| `ssh-user` | required; the user to log in as, every remote command runs through `sudo` |
| `known-hosts-file` | required; the only source of host keys |
| `identity-file` | optional; with none, the SSH agent (`SSH_AUTH_SOCK`) authenticates |
| `ssh-config-file` | optional; with none, no SSH client configuration file is read |
| `ssh-command` | optional; the `ssh` executable, default `ssh` |
| `proxy-port` | Security Server proxy port, default `8080` |

A missing required property stops the run at start with the list of missing properties. The test JVM
dials only ports 80 (globalconf per node), 4000, 5460 (Issuer Service provisioning, Central Server), 8080, 8443, 7183 and 8888 on these machines; `-Pe2e.lxd-hosts-file` supplies a
hosts file when its name resolution cannot use DNS.

## Compose-only operations

Tests never touch Docker or `lxc` directly: environment-specific operations go
through the `E2eEnvironment` seam and the `MessagelogDbOps`/`MessagelogArchiveOps`
interfaces, each implemented by both `E2eEnvSetup` (Compose) and `LxdEnvSetup`
(LXD). Test methods declare these interfaces as parameters; the harness injects
the active environment.

**Maintenance rule:** if you add a test that needs an in-container operation or
a Compose-only feature overlay (HSM, batch signatures), make it env-aware
through those seams. If it genuinely cannot run on LXD, guard it with

```java
@DisabledIfSystemProperty(named = "test-framework.env-mode", matches = "lxd")
```

so both the Gradle task and the fat-jar CI run skip it. Without either, it will
run in the LXD CI job and fail.

### Op-monitor allowed client names in the Compose overlays

The Compose e2e overlay `compose.ss-opmonitor.e2e.yaml` seeds the test-only allow-list
`xroad.op-monitor.rpc.allowed-client-names` with `proxy,ui` on ss0 using a one-shot psql container.
The seed uses `ON CONFLICT DO NOTHING`, so it does not overwrite an existing row.
The Security Server service images do not include `db_property.sh`, so the overlay uses psql.
`SsOpMonitorAllowListTest` relies on these names.

## CI

All three lanes (compose, lxd, k8s) run as one matrix job group named `e2e`,
defined once in `.github/workflows/_test-e2e.yml` and invoked once from
`build.yaml` — the Actions UI shows a single "e2e" group with one leg per
substrate, not separate jobs. The lxd leg is limited to pull requests and
manual dispatch by a guard inside `_test-e2e.yml` itself (compose and k8s run
on every trigger `build.yaml` runs for).

The matrix has no `needs: build-and-package` edge. Each leg starts with the
pipeline and runs its package-independent prep immediately — lxd tooling
install/init/networking, k8s kind/helm install — so that work overlaps the
build instead of waiting for it. Only once that prep is done does the leg poll
for a readiness marker artifact uploaded by `build-and-package`: lxd waits
for `artifacts-ready` (native packages + the e2e-test fat jar); compose and
k8s wait for `images-ready` (all image pushes, since both deploy run-tagged
images that land later in that job — the compose stack's image refs are baked
into the jar's `.env` at build time). The marker also carries the image
registry and tag,
which the lanes would otherwise get from `needs.build-and-package.outputs.*` —
unavailable without the `needs` edge. Provisioning reuses the DEB/RPM package
artifacts (lxd) or pushed images (k8s) produced by the build job — nothing is
rebuilt from source. A failed leg marks the PR checks red; a failed or
cancelled `build-and-package` fails every waiting leg within minutes instead
of idling out. The suite runs through the shadow jar, e.g.
`java -Dtest-framework.env-mode=lxd -jar e2e-test-1.0.jar` for the lxd leg.

The compose leg runs the ACL parity rows in `dsp` mode. The `Sched: ACL Parity`
workflow (`nightly-acl-parity.yaml`, also on manual dispatch) runs the suite in
`legacy` and `dsp-refusal` mode, one compose leg each, with no fail-fast. The
`legacy` leg runs without the Issuer Service, so every call is unnegotiated. A
mismatching row fails the leg; the job summary lists the mismatching rows, and
the verdicts TSV is in the uploaded report. A TSV that is missing or has no
rows also fails the leg: the parity rows never ran.

To narrow the lxd leg back to manual dispatch only, change its `if:` guard in
`.github/workflows/_test-e2e.yml`:

```yaml
# from:
if: >
  inputs.variant != 'lxd'
  || github.event_name == 'workflow_dispatch'
  || github.event_name == 'pull_request'
# to:
if: >
  inputs.variant != 'lxd'
  || github.event_name == 'workflow_dispatch'
```
