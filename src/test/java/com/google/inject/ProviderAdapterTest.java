package com.google.inject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProviderAdapterTest {
    @Test
    void jakartaProviderRequiresAnAdapterEvenWhenItsApiIsPresent() {
        Injector injector = Guice.createInjector(binder -> binder.bind(String.class).toInstance("bound"));

        assertEquals("bound", injector.getInstance(new Key<Provider<String>>() {}).get());
        assertThrows(ConfigurationException.class,
                () -> injector.getInstance(new Key<jakarta.inject.Provider<String>>() {}));
    }
}
