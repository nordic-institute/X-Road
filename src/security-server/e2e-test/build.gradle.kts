import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
  id("xroad.java-conventions")
  id("xroad.int-test-conventions")
}

dependencies {
  testImplementation(libs.assertj.core)

  intTestImplementation(libs.junit.jupiter.params)
  intTestImplementation(project(":tool:api-test-core"))
  intTestImplementation(project(":lib:asic-core"))
  intTestImplementation(project(":common:common-test"))
  intTestImplementation(project(":common:common-message"))
  intTestImplementation(project(":lib:globalconf-impl"))
  intTestImplementation(project(":lib:properties-core"))
  intTestImplementation(project(":lib:vault-core"))
  intTestImplementation(project(":lib:ds-identity-core"))
  intTestImplementation(project(":service:op-monitor:op-monitor-core")) {
    exclude(group = "org.jboss.slf4j", module = "slf4j-jboss-logmanager")
  }
  // Brings the issuer provisioning gRPC stub, and grpc-nettyShaded (the Netty gRPC transport) transitively
  // through its own api(project(":lib:rpc-core")).
  intTestImplementation(project(":service:ds-issuer-service:ds-issuer-service-provisioning-protocol"))
}

intTestComposeEnv {
  env("XROAD_SECRET_STORE_ROOT_TOKEN", "root-token")
  env("XROAD_SECRET_STORE_TOKEN", "system-test-xroad-token")

  images(
    "CS_IMG" to "registry-dev",
    "POSTGRES_DEV_IMG" to "postgres-dev",
    "OPENBAO_DEV_IMG" to "openbao-dev",
    "DB_INIT_IMG" to "connector-db-init",
    "CONFIGURATION_CLIENT_IMG" to "connector-configuration-client",
    "MONITOR_IMG" to "connector-monitor",
    "SIGNER_IMG" to "connector-signer",
    "SIGNER_HSM_IMG" to "ss-signer-with-hsm",
    "SOFTTOKEN_SIGNER_IMG" to "connector-softtoken-signer",
    "PROXY_IMG" to "connector-proxy",
    "PROXY_UI_IMG" to "connector-proxy-ui-api",
    "AUXILIARY_SERVICE_IMG" to "connector-auxiliary-service",
    "OP_MONITOR_IMG" to "connector-op-monitor",
    "CA_IMG" to "testca-dev",
    "MESSAGE_LOG_ARCHIVER_IMG" to "connector-message-log-archiver",
    "DS_CONTROL_PLANE_IMG" to "ds-control-plane",
    "DS_IDENTITY_HUB_IMG" to "ds-identity-hub",
    "SIDECAR_IMG" to "xroad-connector-sidecar",
    "DS_GATEWAY_IMG" to "ds-gateway-dev"
  )
}

intTestShadowJar {
  archiveBaseName("e2e-test")
  mainClass("org.niis.xroad.e2e.ConsoleE2ETestRunner")
}

val copyComposeFiles by tasks.registering(Copy::class) {
  description = "Copies compose files and related resources to build directory for e2e tests"
  group = "verification"

  from("../../../development/docker/security-server/compose.yaml") {
    rename { "compose.main.yaml" }
  }
  from("../../../development/hurl") {
    into("hurl")
  }
  into("build/resources/intTest")
}

val e2eEnvMode = providers.gradleProperty("e2e.env-mode").getOrElse("compose")
val e2eSs0Stack = providers.gradleProperty("e2e.ss0-stack").getOrElse("default")
val e2eAclMode = providers.gradleProperty("e2e.acl-mode").orNull

tasks.register<Test>("e2eTest") {
  // Only the harness-managed compose stack needs the generated env and copied compose files. Pre-provisioned
  // targets (lxd, k8s, and any future deployment mode) attach to an environment that already exists.
  if (e2eEnvMode == "compose") {
    dependsOn(provider { tasks.named("generateIntTestEnv") })
    dependsOn(provider { tasks.named("copyComposeFiles") })
  }
  useJUnitPlatform()

  description = "Runs the e2e test suite in scenario order. The target environment is selected by " +
      "-Pe2e.env-mode (default 'compose': harness-boots the shared aux/ss0/ss1 stack via the " +
      "LauncherSessionListener SPI; 'lxd': attaches to a pre-provisioned LXD environment; 'remote': attaches to " +
      "pre-provisioned machines over SSH; 'k8s': " +
      "attaches to a pre-provisioned kind cluster). In 'compose' mode, -Pe2e.ss0-stack selects ss0's " +
      "stack shape ('default': today's per-service stack; 'sidecar': one full-sidecar " +
      "container in its place), ignored otherwise. -Pe2e.acl-mode runs the ACL parity scenarios with no fail-fast " +
      "and writes one verdict per row to build/test-results/e2eTest/acl-parity-<mode>-verdicts.tsv: 'legacy' " +
      "runs without the Issuer Service, so every call is unnegotiated, 'dsp' negotiates every call through " +
      "the data space protocol, 'dsp-refusal' negotiates every call and makes ss0 refuse X-Road 7 style calls once the " +
      "subsystem pool is registered (needs the default ss0 stack); unset, the parity class is skipped. " +
      "Pass --tests <pattern> to run a single class/method directly (IDE-friendly)."
  group = "verification"

  testClassesDirs = sourceSets["intTest"].output.classesDirs
  classpath = sourceSets["intTest"].runtimeClasspath

  // Select only the E2eSuite by default so the topology boots exactly once per run: the suite itself
  // discovers and runs every scenario class. An unfiltered scan of testClassesDirs would otherwise let
  // the Jupiter engine run each scenario class a second time alongside the suite engine's own run of it.
  val suiteClass = "E2eSuite"
  val singleTestFromCli = gradle.startParameter.taskRequests.any { request ->
    request.args.any { it == "--tests" || it.startsWith("--tests=") }
  }
  include(if (singleTestFromCli) "**/*Test.class" else "**/$suiteClass.class")
  doFirst {
    val testFilter = filter as org.gradle.api.internal.tasks.testing.filter.DefaultTestFilter
    val patterns = testFilter.commandLineIncludePatterns + testFilter.includePatterns
    val targetsSuite = patterns.any { it.substringBefore('*').trimEnd('.').substringAfterLast('.') == suiteClass }
    when {
      // Naming the suite via --tests (e.g. the IDE gutter run on the suite class) must behave like the
      // unfiltered run: select the suite class and drop the test-name filter. Otherwise Gradle matches the
      // filter against the suite's nested scenario classes by their own names and strips every one of them.
      targetsSuite -> {
        setIncludes(setOf("**/$suiteClass.class"))
        testFilter.setCommandLineIncludePatterns(emptyList())
        testFilter.setIncludePatterns()
      }
      patterns.isNotEmpty() -> setIncludes(setOf("**/*Test.class"))
    }
  }

  systemProperty("test-framework.env-mode", e2eEnvMode)
  systemProperty("test-framework.ss0-stack", e2eSs0Stack)
  e2eAclMode?.let {
    systemProperty("test-framework.acl-mode", it)
    systemProperty("test-framework.acl-verdicts-file",
        layout.buildDirectory.file("test-results/e2eTest/acl-parity-$it-verdicts.tsv").get().asFile.path)
    systemProperty("test-framework.fail-fast.threshold", "0")
  }

  jvmArgs("-XX:MaxMetaspaceSize=200m")

  // The JDK's own InetAddress resolver ignores platform-specific DNS configuration (e.g. macOS
  // /etc/resolver), so *.lxd names are otherwise unresolvable from a locally run test JVM.
  providers.gradleProperty("e2e.lxd-hosts-file").orNull?.let {
    jvmArgs("-Djdk.net.hosts.file=$it")
  }

  maxHeapSize = "256m"
  maxParallelForks = 1
  setForkEvery(0)

  testLogging {
    showStackTraces = true
    showExceptions = true
    showCauses = true
    showStandardStreams = true
  }
}

tasks.named<Checkstyle>("checkstyleIntTest") {
  dependsOn(provider { tasks.named("generateIntTestEnv") })
  dependsOn(provider { tasks.named("copyComposeFiles") })
}

tasks.named<ShadowJar>("shadowJar") {
  dependsOn(provider { tasks.named("copyComposeFiles") })
}

