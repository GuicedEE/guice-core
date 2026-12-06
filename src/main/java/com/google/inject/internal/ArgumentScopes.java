package com.google.inject.internal;

import com.google.inject.spi.InjectionArgumentScope;
import java.lang.annotation.Annotation;
import java.lang.reflect.Executable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Parameter positions are matched once, when Guice prepares the injection point. */
final class ArgumentScopes {
    private final List<Supplier<? extends InjectionArgumentScope>> factories;

    private ArgumentScopes(List<Supplier<? extends InjectionArgumentScope>> factories) { this.factories = factories; }

    static ArgumentScopes forMember(Executable member,
            Map<Class<? extends Annotation>, Supplier<? extends InjectionArgumentScope>> registered) {
        if (registered.isEmpty() || member.getParameterCount() == 0) return null;
        List<Supplier<? extends InjectionArgumentScope>> factories = null;
        var parameters = member.getParameters();
        for (int index = 0; index < parameters.length; index++) {
            var parameter = parameters[index];
            for (var annotation : parameter.getAnnotations()) {
                var factory = registered.get(annotation.annotationType());
                if (factory == null) continue;
                if (factories == null) factories = new ArrayList<>(Collections.nCopies(parameters.length, null));
                if (factories.set(index, factory) != null) throw new IllegalArgumentException("Multiple argument scopes on " + parameter);
            }
        }
        return factories == null ? null : new ArgumentScopes(factories);
    }

    final class Call implements AutoCloseable {
        private final List<InjectionArgumentScope> opened = new ArrayList<>();

        Object resolve(int i, SingleParameterInjector<?> parameter, InternalContext context) throws InternalProvisionException {
            var factory = factories.get(i);
            if (factory == null) return parameter.inject(context);
            var scope = factory.get();
            opened.add(scope);
            return parameter.inject(context, scope);
        }

        @Override public void close() {
            Throwable first = null;
            for (int i = opened.size() - 1; i >= 0; i--) {
                try { opened.get(i).close(); }
                catch (RuntimeException | Error failure) {
                    if (first == null) first = failure;
                    else if (first != failure) first.addSuppressed(failure);
                }
            }
            if (first instanceof Error error) throw error;
            if (first instanceof RuntimeException failure) throw failure;
        }
    }

    static Call open(ArgumentScopes scopes) { return scopes == null ? null : scopes.new Call(); }
}
