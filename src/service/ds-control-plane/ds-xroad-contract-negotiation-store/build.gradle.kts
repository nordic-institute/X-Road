plugins {
  id("xroad.java-conventions")
  id("xroad.jboss-test-logging-conventions")
}

dependencies {
  implementation(libs.edc.sql.contract.negotiation)
  implementation(libs.edc.spi.core)
  implementation(libs.edc.lib.core)
  implementation(libs.edc.sql.lease)
  implementation(libs.edc.sql.lease.spi)

  testImplementation(libs.assertj.core)
  testImplementation(libs.mockito.jupiter)
  testImplementation(libs.edc.junit)
  testImplementation(libs.edc.spi.controlplane)
  testImplementation(libs.postgresql)
  testImplementation(libs.testcontainers.junit)
  testImplementation(libs.testcontainers.postgresql)
  testImplementation(testFixtures(libs.edc.spi.controlplane))
  testImplementation(testFixtures(libs.edc.sql.test.fixtures))
  testImplementation(testFixtures(project(":service:ds-control-plane:ds-control-plane-db")))
}

// Feeds the canary test the version catalog's live "edc" pin as a generated test resource, so the recorded
// expectation in the test is compared against catalog reality instead of a second hardcoded copy of the pin.
val generateEdcVersionFixture = tasks.register("generateEdcVersionFixture") {
  val edcVersion = libs.versions.edc.get()
  val outputDir = layout.buildDirectory.dir("generated/resources/edcVersionFixture")
  inputs.property("edcVersion", edcVersion)
  outputs.dir(outputDir)
  doLast {
    outputDir.get().file("edc-version.txt").asFile.apply {
      parentFile.mkdirs()
      writeText(edcVersion)
    }
  }
}

sourceSets {
  test {
    resources.srcDir(generateEdcVersionFixture)
  }
}
