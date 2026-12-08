plugins {
  id("xroad.java-conventions")
  id("xroad.test-fixtures-conventions")
  id("xroad.rpc-schema-generator-conventions")
}

dependencies {
  api(project(":common:common-domain"))
  api(project(":lib:properties-core"))
  api(project(":lib:vault-core"))

  implementation(project(":common:common-core"))

  api(libs.slf4j.api)
  api(libs.grpc.protobuf)
  api(libs.grpc.stub)
  api(libs.grpc.util)
  api(libs.grpc.nettyShaded)
  api(libs.protobuf.javaUtil)
  api(libs.jakarta.annotationApi)

  api(libs.jakarta.cdiApi)
  api(libs.microprofile.config.api)
  api(libs.resilience4j.retry)

  testFixturesImplementation(libs.bouncyCastle.bcpkix)
  testImplementation(testFixtures(project(":lib:properties-core")))
  testImplementation(project(":common:common-test"))
  testImplementation(libs.mockito.jupiter)
  testImplementation(libs.assertj.core)
  testImplementation(libs.junit.jupiter.params)
}
