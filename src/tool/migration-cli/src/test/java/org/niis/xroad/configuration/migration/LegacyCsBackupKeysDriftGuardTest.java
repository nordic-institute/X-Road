/*
 * The MIT License
 *
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package org.niis.xroad.configuration.migration;

import org.junit.jupiter.api.Test;
import org.niis.xroad.common.properties.config.keys.CsBackupConfigKeys;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.configuration.migration.ConfigurationYamlMigrator.PREFIX;

/**
 * Guards the X-Road 7 {@code center.backup-encryption-*} mappings in {@link LegacyConfigPathMapping}
 * against drifting from the key names {@link CsBackupConfigKeys} defines.
 */
class LegacyCsBackupKeysDriftGuardTest {

    @Test
    void legacyEncryptionEnabledKeyMapsToTheCentralServerBackupKey() {
        assertThat(migratedKeys("center.backup-encryption-enabled"))
                .containsExactly(CsBackupConfigKeys.BACKUP_ENCRYPTION_ENABLED.key());
    }

    @Test
    void legacyEncryptionKeyIdsKeyMapsToTheCentralServerBackupKey() {
        assertThat(migratedKeys("center.backup-encryption-keyids"))
                .containsExactly(CsBackupConfigKeys.BACKUP_ENCRYPTION_KEYIDS.key());
    }

    private static Set<String> migratedKeys(String legacyKey) {
        return LegacyConfigPathMapping.map(legacyKey).stream()
                .map(mappedKey -> PREFIX + "." + mappedKey)
                .collect(Collectors.toSet());
    }
}
