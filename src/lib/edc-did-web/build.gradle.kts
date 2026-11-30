plugins {
  id("xroad.java-conventions")
}

dependencies {
  implementation(platform(libs.jackson.bom))
  implementation(project(":lib:ds-identity-core"))

  implementation(libs.edc.spi.core)
  implementation(libs.edc.spi.identityhub.did)
  implementation(libs.okhttp)
  implementation("tools.jackson.core:jackson-databind")

  testImplementation(libs.assertj.core)
  testImplementation(libs.mockito.jupiter)
  testImplementation(libs.junit.jupiter.params)
  testImplementation(libs.edc.ih.identity.did.core)
  testImplementation(libs.edc.ih.identity.did.web)
}
