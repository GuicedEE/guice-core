package com.google.inject;

import com.google.inject.name.Named;
import com.google.inject.name.Names;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeNamedBindingTest {
    @Test
    void namedKeysRetainDistinctAnnotationValues() throws Exception {
        var json = Key.get(String.class, Names.named("JSON"));
        var javascript = Key.get(String.class, Names.named("Javascript"));
        var injector = Guice.createInjector(binder -> {
            binder.bind(json).toInstance("json");
            binder.bind(javascript).toInstance("javascript");
        });

        assertNotEquals(json, javascript);
        assertEquals("json", injector.getInstance(json));
        assertEquals("javascript", injector.getInstance(javascript));
        assertEquals(String.class, Named.class.getDeclaredMethod("value").getReturnType());
        try (var resource = Guice.class.getResourceAsStream(
                "/META-INF/native-image/com.guicedee.modules.services/guice/reachability-metadata.json")) {
            assertNotNull(resource);
            var metadata = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
            var entry = """
                    {"type": "com.google.inject.name.Named",
                     "methods": [{"name": "value", "parameterTypes": []}]}
                    """;
            assertTrue(metadata.replaceAll("\\s+", "").contains(entry.replaceAll("\\s+", "")));
        }
    }
}
