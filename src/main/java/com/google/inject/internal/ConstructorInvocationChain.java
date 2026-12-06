package com.google.inject.internal;

import com.google.inject.spi.InterceptedConstruction;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.aopalliance.intercept.ConstructorInterceptor;
import org.aopalliance.intercept.MethodInterceptor;

/** Per-construction state. The construction proxy still selects and instantiates any enhanced class. */
final class ConstructorInvocationChain<T> implements InterceptedConstruction {
    private final ConstructionProxy<T> proxy;
    private final List<ConstructorInterceptor> interceptors;
    private final Object[] arguments;
    private int next;
    private T target;
    private Map<MethodInterceptor, MethodInterceptor> replacements;

    @Override public void setMethodInterceptor(MethodInterceptor registered, MethodInterceptor replacement) {
        if (next > interceptors.size()) throw new IllegalStateException("Construction has already started");
        if (replacements == null) replacements = new IdentityHashMap<>();
        replacements.put(Objects.requireNonNull(registered), Objects.requireNonNull(replacement));
    }

    ConstructorInvocationChain(ConstructionProxy<T> proxy, List<ConstructorInterceptor> interceptors, Object[] arguments) {
        this.proxy = proxy;
        this.interceptors = interceptors;
        this.arguments = arguments;
    }

    T construct() throws InvocationTargetException {
        try {
            return getConstructor().getDeclaringClass().cast(proceed());
        } catch (Throwable failure) {
            throw new InvocationTargetException(failure);
        }
    }

    @Override public Object proceed() throws Throwable {
        if (next < interceptors.size()) return interceptors.get(next++).construct(this);
        if (next != interceptors.size()) throw new IllegalStateException("Constructor has already been invoked");
        next++;
        try {
            return target = replacements == null ? proxy.newInstance(arguments) : proxy.newInstance(replacements, arguments);
        } catch (InvocationTargetException failure) {
            throw failure.getCause();
        }
    }

    @Override public Object[] getArguments() { return arguments; }
    @Override public Object getThis() { return target; }
    @Override public Constructor<T> getConstructor() { return proxy.getConstructor(); }
    @Override public Constructor<T> getStaticPart() { return getConstructor(); }
}
