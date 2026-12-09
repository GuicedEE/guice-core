package com.google.inject.internal;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.inject.Key;
import com.google.inject.spi.Dependency;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The warn-once registry must not retain a retired generation's classes. */
class ProvisionWarningLifecycleTest {
    public static final class Generation {}

    private static final class GenerationLoader extends ClassLoader {
        GenerationLoader() {
            super(ProvisionWarningLifecycleTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals(Generation.class.getName())) return super.loadClass(name, resolve);
            try (InputStream bytes = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                byte[] code = bytes.readAllBytes();
                return defineClass(name, code, 0, code.length);
            } catch (IOException failure) {
                throw new ClassNotFoundException(name, failure);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static WeakReference<ClassLoader> warnAboutGeneration() throws Exception {
        var loader = new GenerationLoader();
        var type = loader.loadClass(Generation.class.getName());
        var field = InternalProvisionException.class.getDeclaredField("warnedDependencies");
        field.setAccessible(true);
        var warned = (Set<Dependency<?>>) field.get(null);
        assertTrue(warned.add(Dependency.get(Key.get(type))));
        return new WeakReference<>(loader);
    }

    @Test
    void retiredGenerationLoaderIsNotPinnedByTheWarnOnceRegistry() throws Exception {
        var generation = warnAboutGeneration();
        for (int attempt = 0; attempt < 50 && generation.get() != null; attempt++) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull(generation.get());
    }
}
