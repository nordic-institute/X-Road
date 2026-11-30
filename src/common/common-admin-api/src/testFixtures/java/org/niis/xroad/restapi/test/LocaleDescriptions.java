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

import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads the system parameter descriptions out of an admin UI locale file.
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
