package com.google.inject.spi;

import com.google.inject.Key;

/** Lifetime of an annotated argument to one injected constructor or initializer method. */
public interface InjectionArgumentScope extends AutoCloseable {
    @FunctionalInterface
    interface Resolution<T, E extends Exception> {
        T get() throws E;
    }

    /** Resolve the argument through its original Guice injection point. */
    <T, E extends Exception> T obtain(Key<?> key, Resolution<T, E> resolution) throws E;

    /** Called after invocation, including when argument resolution or the invocation fails. */
    @Override void close();
}
