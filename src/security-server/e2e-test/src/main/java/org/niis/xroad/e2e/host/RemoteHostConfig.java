/*
 * The MIT License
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
package org.niis.xroad.e2e.host;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Settings of the {@code remote} environment mode: the machines the e2e program reaches over SSH and how it
 * logs in to them. Built from the {@code test-framework.remote.*} properties, given here by their name without
 * that prefix. The same address serves the test JVM and the SSH connection.
 */
public final class RemoteHostConfig {

    public static final String PROPERTY_PREFIX = "test-framework.remote.";

    public static final String CS_HOST = "cs-host";
    public static final String CA_HOST = "ca-host";
    public static final String SS0_HOST = "ss0-host";
    public static final String SS1_HOST = "ss1-host";
    public static final String OPMON_HOST = "opmon-host";
    public static final String IS_HOST = "is-host";
    public static final String SSH_USER = "ssh-user";
    public static final String IDENTITY_FILE = "identity-file";
    public static final String KNOWN_HOSTS_FILE = "known-hosts-file";
    public static final String SSH_CONFIG_FILE = "ssh-config-file";
    public static final String SSH_COMMAND = "ssh-command";

    private static final List<String> REQUIRED = List.of(CS_HOST, CA_HOST, SS0_HOST, SS1_HOST, SSH_USER, KNOWN_HOSTS_FILE);

    private final Map<String, String> addresses;
    private final HostTargets hostTargets;
    private final SshHostShell hostShell;

    private RemoteHostConfig(Map<String, String> addresses, HostTargets hostTargets, SshHostShell hostShell) {
        this.addresses = addresses;
        this.hostTargets = hostTargets;
        this.hostShell = hostShell;
    }

    /**
     * Builds the settings from the properties that are set, by name without the prefix. Fails with the full
     * name of every missing required property.
     */
    public static RemoteHostConfig of(Map<String, String> properties) {
        var missing = REQUIRED.stream().filter(name -> value(properties, name) == null)
                .map(name -> PROPERTY_PREFIX + name).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Missing required properties for env-mode remote: " + String.join(", ", missing));
        }
        var targets = new HashMap<String, String>();
        targets.put("ss0", value(properties, SS0_HOST));
        targets.put("ss1", value(properties, SS1_HOST));
        targets.put("aux", value(properties, CS_HOST));
        putIfSet(targets, "opmon", value(properties, OPMON_HOST));

        var addresses = new HashMap<>(targets);
        addresses.put("ca", value(properties, CA_HOST));
        putIfSet(addresses, "is", value(properties, IS_HOST));

        return new RemoteHostConfig(Map.copyOf(addresses), new HostTargets(targets), new SshHostShell(
                Objects.requireNonNullElse(value(properties, SSH_COMMAND), SshHostShell.DEFAULT_COMMAND),
                value(properties, SSH_USER),
                path(value(properties, IDENTITY_FILE)),
                path(value(properties, KNOWN_HOSTS_FILE)),
                path(value(properties, SSH_CONFIG_FILE)),
                true));
    }

    /**
     * Returns the host shell targets by logical host name ({@code ss0}, {@code ss1}, {@code aux}, {@code opmon}).
     */
    public HostTargets hostTargets() {
        return hostTargets;
    }

    /**
     * Returns the SSH host shell; every remote command runs through {@code sudo}.
     */
    public SshHostShell hostShell() {
        return hostShell;
    }

    /**
     * Returns the address of the logical host; fails when the host is not configured.
     */
    public String address(String env) {
        var address = addresses.get(env);
        if (address == null) {
            throw new IllegalArgumentException("Unknown remote environment: " + env);
        }
        return address;
    }

    private static String value(Map<String, String> properties, String name) {
        var value = properties.get(name);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void putIfSet(Map<String, String> target, String key, String value) {
        if (value != null) {
            target.put(key, value);
        }
    }

    private static Path path(String value) {
        return value == null ? null : Path.of(value);
    }
}
