plugins {
  id("xroad.java-conventions")
}

dependencies {
  implementation(libs.edc.spi.controlplane)
  implementation(libs.edc.spi.core)
  implementation(libs.edc.boot)
  implementation(libs.edc.lib.controlplane)

  implementation(project(":lib:serverconf-core"))
  implementation(project(":lib:globalconf-core"))
  implementation(project(":lib:ds-identity-core"))
  implementation(project(":common:common-domain"))
  implementation(project(":service:ds-control-plane:ds-xroad-control-plane-policy"))

  testImplementation(libs.assertj.core)
  testImplementation(libs.mockito.jupiter)
  testImplementation(libs.logback.classic)
  testImplementation(libs.edc.core.controlplane)
  testImplementation(libs.edc.lib.core)
  testImplementation(libs.edc.core.controlplane.catalog)
}
