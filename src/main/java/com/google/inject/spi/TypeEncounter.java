/*
 * Copyright (C) 2009 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.inject.spi;

import com.google.inject.Key;
import com.google.inject.MembersInjector;
import com.google.inject.Provider;
import com.google.inject.TypeLiteral;
import com.google.inject.matcher.Matcher;
import java.lang.annotation.Annotation;
import java.util.function.Supplier;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Set;
import org.aopalliance.intercept.ConstructorInterceptor;
import org.aopalliance.intercept.MethodInterceptor;

/**
 * Context of an injectable type encounter. Enables reporting errors, registering injection
 * listeners and binding method and constructor interceptors for injectable type {@code I}. It is an error to use an
 * encounter after the {@link TypeListener#hear(TypeLiteral, TypeEncounter) hear()} method has
 * returned.
 *
 * @param <I> the injectable type encountered
 * @since 2.0
 */
public interface TypeEncounter<I> {

    /**
     * Records an error message for type {@code I} which will be presented to the user at a later
     * time. Unlike throwing an exception, this enable us to continue configuring the Injector and
     * discover more errors. Uses {@link String#format(String, Object[])} to insert the arguments into
     * the message.
     */
    void addError(String message, Object... arguments);

    /**
     * Records an exception for type {@code I}, the full details of which will be logged, and the
     * message of which will be presented to the user at a later time. If your type listener calls
     * something that you worry may fail, you should catch the exception and pass it to this method.
     */
    void addError(Throwable t);

    /** Records an error message to be presented to the user at a later time. */
    void addError(Message message);

    /**
     * Returns the provider used to obtain instances for the given injection key. The returned
     * provider will not be valid until the injector has been created. The provider will throw an
     * {@code IllegalStateException} if you try to use it beforehand.
     */
    <T> Provider<T> getProvider(Key<T> key);

    /**
     * Returns the provider used to obtain instances for the given injection type. The returned
     * provider will not be valid until the injector has been created. The provider will throw an
     * {@code IllegalStateException} if you try to use it beforehand.
     */
    <T> Provider<T> getProvider(Class<T> type);

    /**
     * Returns the members injector used to inject dependencies into methods and fields on instances
     * of the given type {@code T}. The returned members injector will not be valid until the main
     * injector has been created. The members injector will throw an {@code IllegalStateException} if
     * you try to use it beforehand.
     *
     * @param typeLiteral type to get members injector for
     */
    <T> MembersInjector<T> getMembersInjector(TypeLiteral<T> typeLiteral);

    /**
     * Returns the members injector used to inject dependencies into methods and fields on instances
     * of the given type {@code T}. The returned members injector will not be valid until the main
     * injector has been created. The members injector will throw an {@code IllegalStateException} if
     * you try to use it beforehand.
     *
     * @param type type to get members injector for
     */
    <T> MembersInjector<T> getMembersInjector(Class<T> type);

    /**
     * Registers a members injector for type {@code I}. Guice will use the members injector after its
     * performed its own injections on an instance of {@code I}.
     */
    void register(MembersInjector<? super I> membersInjector);

    /**
     * Registers an injection listener for type {@code I}. Guice will notify the listener after all
     * injections have been performed on an instance of {@code I}.
     */
    void register(InjectionListener<? super I> listener);

    /**
     * Runs a listener after injection and gives it responsibility for the listed zero-argument
     * initializer methods. Guice skips their ordinary member calls for this encountered type.
     */
    default void register(InjectionListener<? super I> listener, Set<Method> initializers) {
        if (!initializers.isEmpty()) throw new UnsupportedOperationException("Deferred initializers are unavailable");
        register(listener);
    }

    /**
     * Binds method interceptor[s] to methods matched in type {@code I} and its supertypes. A method
     * is eligible for interception if:
     *
     * <ul>
     *   <li>Guice created the instance the method is on
     *   <li>Neither the enclosing type nor the method is final
     *   <li>And the method is package-private or more accessible
     * </ul>
     *
     * @param methodMatcher matches methods the interceptor should apply to. For example: {@code
     *     annotatedWith(Transactional.class)}.
     * @param interceptors to bind
     */
    void bindInterceptor(Matcher<? super Method> methodMatcher, MethodInterceptor... interceptors);

    /**
     * Opens a fresh scope for each matching constructor or initializer parameter. Guice resolves
     * the parameter at its usual position and closes the scopes in reverse order after the call.
     */
    default void bindArgumentScope(Class<? extends Annotation> marker, Supplier<? extends InjectionArgumentScope> factory) {
        throw new UnsupportedOperationException("Invocation argument scopes are unavailable");
    }

    /**
     * Intercepts construction through this exact constructor of the encountered type.
     * Interceptors run in registration order after argument injection and before member injection.
     * The invocation exposes mutable arguments and the target once the constructor returns.
     * Guice supplies an {@link InterceptedConstruction} for installing target-specific method
     * callbacks before allocation.
     * Return the instance to receive member injection. Returning null short-circuits provisioning.
     *
     * @param constructor constructor on the encountered type
     * @param interceptor AOP Alliance interceptor for this construction point
     */
    default void bindConstructorInterceptor(Constructor<?> constructor,
            ConstructorInterceptor interceptor) {
        throw new UnsupportedOperationException("Constructor interception is unavailable");
    }
}
