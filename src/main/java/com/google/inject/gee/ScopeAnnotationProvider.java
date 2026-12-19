// SPDX-License-Identifier: Apache-2.0
package com.google.inject.gee;

import com.google.inject.ScopeAnnotation;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** Supplies meta-annotations that mark annotations as Guice scope annotations. */
public interface ScopeAnnotationProvider {
    /** Returns marker types, such as {@code jakarta.inject.Scope}, rather than concrete scopes. */
    List<Class<? extends Annotation>> getScopeAnnotations();

    /** Whether this scope may appear on an abstract type without applying to that type's binding. */
    default boolean allowsAbstractType(Class<? extends Annotation> scope) { return false; }

    /** Whether a scope inherited by Java reflection also applies to the implementation's binding. */
    default boolean inheritsScope(Class<?> implementation, Class<? extends Annotation> scope) { return true; }

    static boolean permitsInheritedScope(Class<?> implementation, Class<? extends Annotation> scope) {
        for (var provider : ServiceLoader.load(ScopeAnnotationProvider.class))
            if (!provider.inheritsScope(implementation, scope)) return false;
        return true;
    }

    static boolean permitsAbstractType(Class<? extends Annotation> scope) {
        for (var provider : ServiceLoader.load(ScopeAnnotationProvider.class))
            if (provider.allowsAbstractType(scope)) return true;
        return false;
    }

    static List<Class<? extends Annotation>> getAllScopeAnnotations() {
        List<Class<? extends Annotation>> out = new ArrayList<>();
        out.add(ScopeAnnotation.class);
        ServiceLoader<ScopeAnnotationProvider> loader = ServiceLoader.load(ScopeAnnotationProvider.class);
        for (ScopeAnnotationProvider scopeAnnotationProvider : loader) {
            out.addAll(scopeAnnotationProvider.getScopeAnnotations());
        }
        return out;
    }
}
