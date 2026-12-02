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
package org.niis.xroad.restapi.test;

import lombok.experimental.UtilityClass;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reads the system parameter descriptions out of an admin UI locale file and checks them against a property catalogue.
 */
@UtilityClass
public class LocaleDescriptions {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /**
     * Returns the {@code systemParameters.configurableProperties.descriptions} subtree of the locale file
     * as flat dotted property name to description text pairs.
     */
    public Map<String, String> descriptions(Path localeFile) {
        var flat = new TreeMap<String, String>();
        flatten("", MAPPER.readTree(localeFile)
                .path("systemParameters").path("configurableProperties").path("descriptions"), flat);
        return flat;
    }

    /**
     * Asserts that the {@code *.json} files in {@code localesDir} are exactly {@code expectedLocaleFiles} and that
     * every locale describes exactly the {@code catalogueKeys}: a missing, blank or extra description fails the
     * assertion with the locale file and the key named. An empty {@code catalogueKeys} also fails.
     */
    public void assertDescriptionsMatchCatalogue(Path localesDir, Set<String> expectedLocaleFiles,
                                                 Set<String> catalogueKeys) throws IOException {
        assertThat(catalogueKeys).as("catalogue keys").isNotEmpty();

        var localeFiles = new TreeMap<String, Path>();
        try (Stream<Path> files = Files.list(localesDir)) {
            files.filter(file -> file.getFileName().toString().endsWith(".json"))
                    .forEach(file -> localeFiles.put(file.getFileName().toString(), file));
        }
        assertThat(localeFiles.keySet()).as("locale files in %s", localesDir.toAbsolutePath())
                .containsExactlyInAnyOrderElementsOf(expectedLocaleFiles);

        var problems = new ArrayList<String>();
        localeFiles.forEach((name, file) -> {
            var descriptions = descriptions(file);
            catalogueKeys.stream()
                    .filter(key -> descriptions.getOrDefault(key, "").isBlank())
                    .sorted()
                    .forEach(key -> problems.add(name + ": missing description for " + key));
            descriptions.keySet().stream()
                    .filter(key -> !catalogueKeys.contains(key))
                    .forEach(key -> problems.add(name + ": description for a key not in the catalogue: " + key));
        });
        assertThat(problems).as("locale descriptions that differ from the catalogue").isEmpty();
    }

    private void flatten(String prefix, JsonNode node, Map<String, String> target) {
        if (node.isObject()) {
            node.properties().forEach(entry -> flatten(join(prefix, entry.getKey()), entry.getValue(), target));
        } else if (!node.isMissingNode()) {
            target.put(prefix, node.asString());
        }
    }

    private String join(String prefix, String name) {
        return prefix.isEmpty() ? name : prefix + "." + name;
    }
}
