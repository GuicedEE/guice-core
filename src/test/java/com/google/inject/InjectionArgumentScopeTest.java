package com.google.inject;

import com.google.inject.spi.InjectionArgumentScope;
import com.google.inject.spi.TypeEncounter;
import com.google.inject.spi.TypeListener;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InjectionArgumentScopeTest {
    @Retention(RetentionPolicy.RUNTIME) @interface Temporary {}
    static class First {}
    static class Last {}
    static class Broken {
        @Inject Broken(@Temporary First first, @Temporary Last last, String missing) {
            fail("Argument resolution should fail before invoking the constructor");
        }
    }

    @Test void closesResolvedArgumentsInReverseOrderWhenALaterProviderFails() {
        List<Class<?>> released = new ArrayList<>();
        var injector = Guice.createInjector(binder -> {
            binder.bind(String.class).toProvider(() -> { throw new IllegalStateException("unavailable"); });
            binder.bindListener(type -> type.getRawType() == Broken.class, new TypeListener() {
                @Override public <I> void hear(TypeLiteral<I> type, TypeEncounter<I> encounter) {
                    encounter.bindArgumentScope(Temporary.class, () -> new InjectionArgumentScope() {
                        private Class<?> resolved;
                        @Override public <T, E extends Exception> T obtain(Key<?> key, Resolution<T, E> resolution) throws E {
                            T value = resolution.get();
                            resolved = key.getTypeLiteral().getRawType();
                            return value;
                        }
                        @Override public void close() { released.add(resolved); }
                    });
                }
            });
        });
        var error = assertThrows(ProvisionException.class, () -> injector.getInstance(Broken.class));
        assertEquals("unavailable", error.getCause().getMessage());
        assertEquals(List.of(Last.class, First.class), released);
    }
}
