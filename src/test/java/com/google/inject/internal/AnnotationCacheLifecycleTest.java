package com.google.inject.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.inject.BindingAnnotation;
import com.google.inject.Key;
import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.ref.WeakReference;
import org.junit.jupiter.api.Test;

/** Marker binding annotations are generated and cached per annotation type; a retired type must be collectable. */
class AnnotationCacheLifecycleTest {
    @BindingAnnotation
    @Retention(RetentionPolicy.RUNTIME)
    public @interface Marker {
        String value() default "generation";
    }

    private static final class GenerationLoader extends ClassLoader {
        GenerationLoader() {
            super(AnnotationCacheLifecycleTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals(Marker.class.getName())) return super.loadClass(name, resolve);
            try (InputStream bytes = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                byte[] code = bytes.readAllBytes();
                return defineClass(name, code, 0, code.length);
            } catch (IOException failure) {
                throw new ClassNotFoundException(name, failure);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static WeakReference<ClassLoader> bindWithMarker() throws Exception {
        var loader = new GenerationLoader();
        var type = (Class<? extends Annotation>) loader.loadClass(Marker.class.getName());
        Annotation first = Annotations.generateAnnotation(type);
        assertEquals(first, Annotations.generateAnnotation(type));
        assertEquals(Key.get(String.class, type), Key.get(String.class, type));
        return new WeakReference<>(loader);
    }

    @Test
    void retiredGenerationLoaderIsNotPinnedByGeneratedAnnotations() throws Exception {
        var generation = bindWithMarker();
        for (int attempt = 0; attempt < 50 && generation.get() != null; attempt++) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull(generation.get());
    }
}
