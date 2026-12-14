plugins {
    id("xroad.java-conventions")
    id("xroad.int-test-conventions")
}

dependencies {
    intTestImplementation(project(":tool:api-test-core"))
    intTestImplementation(project(":security-server:openapi-model"))
    intTestImplementation(project(":service:ds-identity-hub:ds-identity-hub-provisioning-protocol"))
    intTestImplementation(project(":service:ds-issuer-service:ds-issuer-service-provisioning-protocol"))
    intTestImplementation(libs.bouncyCastle.bcpkix)
    intTestImplementation(libs.junit.jupiter.params)
    intTestImplementation(libs.postgresql)
}

intTestComposeEnv {
    env("XROAD_SECRET_STORE_ROOT_TOKEN", "root-token")
    env("XROAD_SECRET_STORE_TOKEN", "system-test-xroad-token")
    env("CENTERUI_STUB_DB_PASSWORD", "centerui_stub_admin_secret")

    images(
        "OPENBAO_DEV_IMG" to "openbao-dev",
        "POSTGRES_DEV_IMG" to "postgres-dev",
        "CA_IMG" to "testca-dev",
        "DB_INIT_IMG" to "connector-db-init",
        "CONFIGURATION_CLIENT_IMG" to "connector-configuration-client",
        "MONITOR_IMG" to "connector-monitor",
        "SIGNER_IMG" to "connector-signer",
        "PROXY_IMG" to "connector-proxy",
        "PROXY_UI_IMG" to "connector-proxy-ui-api",
        "AUXILIARY_SERVICE_IMG" to "connector-auxiliary-service",
        "OP_MONITOR_IMG" to "connector-op-monitor",
        "DS_CONTROL_PLANE_IMG" to "ds-control-plane",
        "DS_IDENTITY_HUB_IMG" to "ds-identity-hub",
        "DS_ISSUER_SERVICE_IMG" to "ds-issuer-service",
        "DS_GATEWAY_IMG" to "ds-gateway-dev"
    )
}

val copyMainComposeFile by tasks.registering(Copy::class) {
    description = "Copies main compose.yaml and required files to build directory"
    group = "verification"

    from("../../../development/docker/security-server/compose.yaml") {
        rename { "compose.main.yaml" }
    }
    into("build/resources/intTest")
}

intTestPhasedSuite {
    phasedSuiteClass = "SsApiPhasedSuite"
    productName = "Security Server"
}

intTestShadowJar {
    archiveBaseName("security-server-api-test")
    mainClass("org.niis.xroad.ss.test.api.ConsoleApiTestRunner")
}

tasks.named("shadowJar") {
    dependsOn(copyMainComposeFile)
}
