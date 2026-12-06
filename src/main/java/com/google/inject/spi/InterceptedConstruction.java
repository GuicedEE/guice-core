package com.google.inject.spi;

import org.aopalliance.intercept.ConstructorInvocation;
import org.aopalliance.intercept.MethodInterceptor;

/** Guice constructor invocation for an object with target-specific AOP callbacks. */
public interface InterceptedConstruction extends ConstructorInvocation {
    /**
     * Substitutes a method interceptor for this object's lifetime. The registered interceptor
     * is matched by identity. Call before proceeding to allocation. The target's proxy owns
     * the replacement, including for calls on another thread.
     */
    void setMethodInterceptor(MethodInterceptor registered, MethodInterceptor replacement);
}
