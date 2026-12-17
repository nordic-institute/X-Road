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

package org.niis.xroad.migration.utils;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * The product the migration tool runs on. Each type states three rules, and the tool asks the type instead of
 * deciding per product: the {@code db.properties} keys that hold the database settings, the sub-commands the type
 * accepts, and whether the {@code --node} option applies.
 */
@Getter
@RequiredArgsConstructor
public enum InstallationType {
    SECURITY_SERVER("ss", "Security Server",
            new DbKeys(
                    "xroad.db.serverconf.hibernate.connection.url",
                    "xroad.db.serverconf.hibernate.connection.username",
                    "xroad.db.serverconf.hibernate.connection.password",
                    "xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema"),
            CommandRule.any(),
            true),
    CENTRAL_SERVER("cs", "Central Server",
            new DbKeys(
                    "spring.datasource.url",
                    "spring.datasource.username",
                    "spring.datasource.password",
                    "spring.datasource.hikari.data-source-properties.currentSchema"),
            CommandRule.only("validate", "keyconf", "signer-token-pins", "node-name", "signer-devices", "ini-to-db"),
            true),
    CONFIGURATION_PROXY("cp", "Configuration Proxy",
            new DbKeys(
                    "xroad.db.confproxy.hibernate.connection.url",
                    "xroad.db.confproxy.hibernate.connection.username",
                    "xroad.db.confproxy.hibernate.connection.password",
                    "xroad.db.confproxy.hibernate.hikari.dataSource.currentSchema"),
            CommandRule.only("validate", "ini-to-db", "keyconf", "signer-devices", "signer-token-pins"),
            false);

    private final String code;
    private final String displayName;
    private final DbKeys dbKeys;
    private final CommandRule commandRule;
    private final boolean nodeOptionApplicable;

    public boolean allowsCommand(String commandName) {
        return commandRule.allows(commandName);
    }

    /**
     * The {@code db.properties} keys of one installation type.
     */
    public record DbKeys(String url, String username, String password, String schema) {
    }

    /**
     * The sub-commands an installation type accepts: all of them, or an explicit list.
     */
    public record CommandRule(boolean unrestricted, List<String> names) {

        static CommandRule any() {
            return new CommandRule(true, List.of());
        }

        static CommandRule only(String... names) {
            return new CommandRule(false, List.of(names));
        }

        public boolean allows(String commandName) {
            return unrestricted || names.contains(commandName);
        }

        public String describe() {
            return unrestricted ? "all commands" : String.join(", ", names);
        }
    }
}
