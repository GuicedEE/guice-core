package com.google.inject.gee;

import com.google.inject.BindingAnnotation;
import com.google.inject.TypeLiteral;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

public interface BindingAnnotationProvider {
    List<Class<? extends Annotation>> getBindingAnnotations();

    /** Resolves qualifiers whose default attributes depend on the injected field or parameter. */
    default Annotation atInjectionPoint(Annotation qualifier, AnnotatedElement point) {
        return qualifier;
    }

    /** Returns a single binding annotation for a supported compound injection point, or null. */
    default Annotation combineInjectionPointBindings(TypeLiteral<?> type, AnnotatedElement point,
            List<Annotation> qualifiers) {
        return null;
    }

    /** Returns a binding annotation for a field or parameter in the type being injected, or null. */
    default Annotation bindingAtInjectionPoint(TypeLiteral<?> owner, TypeLiteral<?> type, AnnotatedElement point,
            List<Annotation> qualifiers) {
        return qualifiers.size() > 1 ? combineInjectionPointBindings(type, point, qualifiers) : null;
    }

    static List<Class<? extends Annotation>> getAllBindingAnnotations() {
        List<Class<? extends Annotation>> out = new ArrayList<>();
        out.add(BindingAnnotation.class);
        ServiceLoader<BindingAnnotationProvider> loader = ServiceLoader.load(BindingAnnotationProvider.class);
        for (BindingAnnotationProvider bindingAnnotationProvider : loader) {
            out.addAll(bindingAnnotationProvider.getBindingAnnotations());
        }
        return out;
    }
}
