plugins {
  id("xroad.java-conventions")
  id("xroad.test-fixtures-conventions")
}

dependencies {
  annotationProcessor(libs.hibernate.jpamodelgen)
  annotationProcessor(libs.mapstructProcessor)
  annotationProcessor(libs.lombokMapstructBinding)

  api(project(":common:common-db-identifiers"))
  api(project(":central-server:admin-service:core-api"))
  api(project(":common:common-api-throttling"))

  api(libs.springBoot.starterWeb)
  api(libs.springBoot.starterSecurity)
  api(libs.springBoot.starterCache)
  api(libs.springBoot.starterValidation)
  api("org.springframework.data:spring-data-commons")
  api("jakarta.transaction:jakarta.transaction-api")
  api("jakarta.persistence:jakarta.persistence-api")

  implementation(libs.apache.commonsCompress)
  implementation(libs.mapstruct)
  implementation("org.springframework:spring-tx")
  implementation(project(":lib:rpc-spring"))
  implementation(project(":lib:properties-core"))
  implementation(project(":lib:properties-spring"))
  implementation(project(":lib:ds-identity-core"))
  implementation(project(":service:ds-issuer-service:ds-issuer-service-provisioning-protocol"))
  implementation(project(":service:signer:signer-common"))

  testImplementation(project(":common:common-test"))
  testImplementation(testFixtures(project(":common:common-admin-api")))
  testImplementation(libs.springBoot.starterTest)
  testImplementation(testFixtures(project(":lib:properties-core")))
  testImplementation(libs.systemStubs)
  testImplementation(libs.h2database)
  testImplementation("org.springframework.security:spring-security-test")
  testImplementation("org.liquibase:liquibase-core")
  testImplementation(libs.xmlunit.core)
  testImplementation(libs.xmlunit.assertj3)
  testImplementation(project(":tool:liquibase-executor"))
  testImplementation(project(":lib:vault-spring"))
  testImplementation(libs.postgresql)
  testImplementation(libs.hibernate.hikaricp)
  testImplementation(libs.testcontainers.core)
  testImplementation(libs.testcontainers.postgresql)

  testFixturesImplementation(libs.liquibase.core)
}

sourceSets {
  main {
    java.srcDirs(
      "src/main/java",
      layout.buildDirectory.dir("generated/sources/annotationProcessor/java/main")
    )
  }
}

tasks.test {
  inputs.dir("../ui/src/locales")
}

tasks.withType<JavaCompile>().configureEach {
  options.compilerArgs.add("-Amapstruct.unmappedTargetPolicy=ERROR")
}
