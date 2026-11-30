plugins {
  id("xroad.java-conventions")
  id("xroad.java-exec-conventions")
  id("xroad.quarkus-application-conventions")
  id("xroad.edc-owned-jetty-conventions")
}

configurations.named("runtimeClasspath") {
  // jnats is unused, pulled in by EDC core-lib
  exclude(group = "io.nats", module = "jnats")
}

dependencies {
  implementation(platform(libs.quarkus.bom))

  implementation(project(":service:ds-control-plane:ds-control-plane-db"))

  implementation(project(":service:ds-control-plane:ds-ext-sample"))
  implementation(project(":service:ds-control-plane:ds-xroad-control-plane-policy"))
  implementation(project(":service:ds-control-plane:ds-xroad-callback-webhook"))
  implementation(project(":service:ds-control-plane:ds-xroad-catalog"))
  implementation(project(":service:ds-control-plane:ds-xroad-dataplane-store"))
  implementation(project(":service:ds-control-plane:ds-xroad-dataplane-signaling-api"))
  implementation(project(":service:ds-control-plane:ds-xroad-asset-access-api"))
  implementation(project(":service:ds-control-plane:ds-xroad-agreement-grant-api"))
  implementation(project(":service:ds-control-plane:ds-xroad-provisioning-api"))
  implementation(project(":service:ds-control-plane:ds-xroad-contract-negotiation-store"))
  implementation(project(":service:ds-control-plane:ds-xroad-dsp-record-cleaner"))

  implementation(project(":lib:bootstrap-edc-quarkus"))
  implementation(project(":lib:properties-quarkus"))
  implementation(project(":lib:properties-core"))
  implementation(project(":lib:rpc-core"))
  implementation(project(":lib:serverconf-impl"))
  implementation(project(":lib:vault-quarkus"))
  implementation(project(":service:configuration-client:configuration-client-rpc-client"))

  implementation(libs.bundles.quarkus.containerized)

  runtimeOnly(libs.edc.core.controlplane) {
    // EDC ships two mutually-exclusive state-machine drivers: classic Manager
    // (control-plane-{contract,transfer}-manager) and task-based (control-plane-
    // {contract,transfer}-task-executor). We use the task-based driver
    // (TaskPollExecutor below), so the Manager modules are excluded to prevent
    // dual state-machine execution (duplicate state transitions, duplicate
    // protocol message sends, 409s on verification/finalization).
    exclude("org.eclipse.edc", "control-plane-contract-manager")
    exclude("org.eclipse.edc", "control-plane-transfer-manager")
  }
  runtimeOnly(libs.edc.core.controlplane.contract.tasks)
  runtimeOnly(libs.edc.core.controlplane.transfer.tasks)
  runtimeOnly(libs.edc.core.tasks)
  runtimeOnly(libs.edc.core.dsp.virtual)
  runtimeOnly(libs.edc.core.dps)
  runtimeOnly(libs.edc.core.dps.oauth)
  runtimeOnly(libs.edc.core.connector)
  runtimeOnly(libs.edc.core.cel)
  runtimeOnly(libs.edc.core.runtime)
  runtimeOnly(libs.edc.core.token)
  runtimeOnly(libs.edc.core.jersey)
  runtimeOnly(project(":lib:edc-jetty-tls"))
  runtimeOnly(libs.edc.core.policy.monitor)
  runtimeOnly(libs.edc.api.observability)
  runtimeOnly(libs.edc.configuration.filesystem)

  runtimeOnly(project(":service:ds-control-plane:ds-control-plane-tasks-store-poll-executor"))
  runtimeOnly(project(":lib:edc-vault-quarkus"))
  runtimeOnly(project(":lib:edc-issuer-data"))
  runtimeOnly(project(":lib:edc-did-web"))

  runtimeOnly(libs.edc.dataplane.signaling)
  runtimeOnly(libs.edc.core.participantcontext.connector.classic)

  runtimeOnly(project(":lib:rpc-quarkus"))
  runtimeOnly(libs.edc.core.sql.bootstrapper)
  // Inlined virtual-controlplane-feature-dcp-bom contents (DCP bundle)
  runtimeOnly(libs.bundles.edc.dcp)

  testImplementation(project(":service:ds-control-plane:ds-control-plane-tasks-store-poll-executor"))
  testImplementation(testFixtures(project(":lib:bootstrap-edc-quarkus")))
  testImplementation(libs.smallrye.config.yaml)
  testImplementation(libs.smallrye.config.core)
  testImplementation(libs.junit.jupiter.params)
  testImplementation(libs.assertj.core)
}
