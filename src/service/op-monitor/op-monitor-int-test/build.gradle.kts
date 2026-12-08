plugins {
  id("xroad.java-conventions")
  id("xroad.int-test-conventions")
}

dependencies {
  intTestImplementation(project(":tool:liquibase-executor"))
  intTestImplementation(project(":service:op-monitor:op-monitor-client"))
  intTestImplementation(testFixtures(project(":lib:rpc-core")))
  intTestImplementation(project(":tool:api-test-core"))
  intTestImplementation(project(":lib:vault-quarkus")) {
    exclude(group = "org.jboss.slf4j", module = "slf4j-jboss-logmanager")
  }
  intTestImplementation(libs.liquibase.core)
  intTestImplementation(libs.mockito.core)

  intTestRuntimeOnly(libs.postgresql)
}

intTestComposeEnv {
  env("XROAD_SECRET_STORE_ROOT_TOKEN", "root-token")
  env("XROAD_SECRET_STORE_TOKEN", "system-test-xroad-token")

  images(
    "OPENBAO_DEV_IMG" to "openbao-dev",
    "DB_INIT_IMG" to "connector-db-init",
    "OP_MONITOR_IMG" to "connector-op-monitor"
  )
}

intTestShadowJar {
  archiveBaseName("opmonitor-int-test")
  mainClass("org.niis.xroad.opmonitor.test.ConsoleIntTestRunner")
}

val identityScript = rootProject.file(
  "../deployment/native-packages/src/xroad/common/op-monitor/usr/share/xroad/scripts/generate_opmonitor_rpc_identity.sh"
)

tasks.named<Copy>("processIntTestResources") {
  from(identityScript) {
    into("scripts")
  }
}

tasks.register<Test>("intTest") {
  dependsOn(":service:op-monitor:op-monitor-application:quarkusBuild")
  dependsOn(provider { tasks.named("generateIntTestEnv") })

  useJUnitPlatform()

  description = "Runs integration tests."
  group = "verification"

  testClassesDirs = sourceSets["intTest"].output.classesDirs
  classpath = sourceSets["intTest"].runtimeClasspath

  include("**/*IntTest.class")

  inputs.file(identityScript)
  systemProperty("xroad.opmonitor.identityScript", identityScript.absolutePath)

  testLogging {
    showStackTraces = true
    showExceptions = true
    showCauses = true
    showStandardStreams = true
  }
}

tasks.named<Checkstyle>("checkstyleIntTest") {
  dependsOn(provider { tasks.named("generateIntTestEnv") })
}
