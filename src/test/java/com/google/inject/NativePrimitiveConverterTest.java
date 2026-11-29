package com.google.inject;

import com.google.inject.name.Names;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NativePrimitiveConverterTest {
    @Test
    void builtInConvertersPreservePrimitiveParsingAndRejectMalformedIntegers() {
        var values = Map.of(
                Integer.class,
                7,
                Long.class,
                8L,
                Boolean.class,
                true,
                Byte.class,
                (byte) 9,
                Short.class,
                (short) 10,
                Float.class,
                1.5F,
                Double.class,
                2.5D);
        var injector = Guice.createInjector(binder -> {
            values.forEach((type, value) -> binder.bindConstant()
                    .annotatedWith(Names.named(type.getSimpleName()))
                    .to(value.toString()));
            binder.bindConstant().annotatedWith(Names.named("invalid-int")).to("not-a-number");
        });

        values.forEach((type, value) ->
                assertEquals(value, injector.getInstance(Key.get(type, Names.named(type.getSimpleName())))));
        assertThrows(
                ConfigurationException.class,
                () -> injector.getInstance(Key.get(Integer.class, Names.named("invalid-int"))));
        assertNotNull(Guice.class.getResource(
                "/META-INF/native-image/com.guicedee.modules.services/guice/reachability-metadata.json"));
    }
}
