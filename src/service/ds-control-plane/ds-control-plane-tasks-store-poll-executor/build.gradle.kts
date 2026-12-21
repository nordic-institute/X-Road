/*
 *  Copyright (c) 2026 Metaform Systems, Inc.
 *
 *  This program and the accompanying materials are made available under the
 *  terms of the Apache License, Version 2.0 which is available at
 *  https://www.apache.org/licenses/LICENSE-2.0
 *
 *  SPDX-License-Identifier: Apache-2.0
 *
 *  Contributors:
 *       Metaform Systems, Inc. - initial API and implementation
 *
 */

plugins {
    id("xroad.java-conventions")
}

dependencies {
    implementation(project(":lib:properties-core"))

    api(libs.edc.spi.core)
    api(libs.edc.spi.controlplane)

    testImplementation(libs.awaitility)
    testImplementation(libs.assertj.core)
    testImplementation(libs.mockito.jupiter)
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.edc.junit)
    testImplementation(libs.edc.lib.core)
    testImplementation(libs.edc.lib.controlplane)
    testImplementation(libs.edc.core.tasks)
    testImplementation(libs.edc.core.controlplane)
    testImplementation(libs.edc.core.controlplane.contract)
    testImplementation(libs.edc.core.controlplane.contract.tasks)
    testImplementation(libs.edc.core.controlplane.transfer)
    testImplementation(libs.edc.core.controlplane.transfer.tasks)
    testImplementation(testFixtures(libs.edc.spi.controlplane))
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.postgresql)
    testImplementation(libs.edc.sql.contract.negotiation)
    testImplementation(libs.edc.sql.transfer.process)
    testImplementation(libs.edc.sql.lease)
    testImplementation(libs.edc.sql.lease.spi)
    testImplementation(libs.edc.sql.tasks.store)
    testImplementation(libs.edc.transaction.local)
    testImplementation(testFixtures(libs.edc.sql.test.fixtures))
    testImplementation(testFixtures(project(":service:ds-control-plane:ds-control-plane-db")))
}

