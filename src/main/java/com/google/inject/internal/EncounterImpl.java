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

package com.google.inject.internal;

import static com.google.common.base.Preconditions.checkState;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.inject.Key;
import com.google.inject.MembersInjector;
import com.google.inject.Provider;
import com.google.inject.TypeLiteral;
import com.google.inject.matcher.Matcher;
import com.google.inject.matcher.Matchers;
import com.google.inject.spi.InjectionListener;
import com.google.inject.spi.Message;
import com.google.inject.spi.TypeEncounter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import com.google.inject.spi.InjectionArgumentScope;
import java.lang.annotation.Annotation;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.List;
import java.util.Set;
import org.aopalliance.intercept.ConstructorInterceptor;

/** @author jessewilson@google.com (Jesse Wilson) */
final class EncounterImpl<T> implements TypeEncounter<T> {

    private final Errors errors;
    private final Lookups lookups;
    private List<MembersInjector<? super T>> membersInjectors; // lazy
    private List<InjectionListener<? super T>> injectionListeners; // lazy
    private List<MethodAspect> aspects; // lazy
    private ImmutableListMultimap.Builder<Constructor<?>, ConstructorInterceptor> constructorInterceptors;
    private Set<Method> deferredInitializers;
    private Map<Class<? extends Annotation>, Supplier<? extends InjectionArgumentScope>> argumentScopes;
    private boolean valid = true;

    EncounterImpl(Errors errors, Lookups lookups) {
        this.errors = errors;
        this.lookups = lookups;
    }

    void invalidate() {
        valid = false;
    }

    ImmutableList<MethodAspect> getAspects() {
        return aspects == null ? ImmutableList.<MethodAspect>of() : ImmutableList.copyOf(aspects);
    }

    @Override
    public void bindInterceptor(
            Matcher<? super Method> methodMatcher, org.aopalliance.intercept.MethodInterceptor... interceptors) {
        checkState(valid, "Encounters may not be used after hear() returns.");

        // make sure the applicable aspects is mutable
        if (aspects == null) {
            aspects = Lists.newArrayList();
        }

        aspects.add(new MethodAspect(Matchers.any(), methodMatcher, interceptors));
    }

    @Override
    public void bindArgumentScope(Class<? extends Annotation> marker, Supplier<? extends InjectionArgumentScope> factory) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        if (argumentScopes == null) argumentScopes = new HashMap<>();
        if (argumentScopes.putIfAbsent(Objects.requireNonNull(marker), Objects.requireNonNull(factory)) != null)
            throw new IllegalArgumentException("Argument scope already registered for " + marker.getName());
    }

    Map<Class<? extends Annotation>, Supplier<? extends InjectionArgumentScope>> getArgumentScopes() {
        return argumentScopes == null ? Map.of() : Map.copyOf(argumentScopes);
    }

    @Override
    public void bindConstructorInterceptor(Constructor<?> constructor,
            ConstructorInterceptor interceptor) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        if (constructorInterceptors == null) constructorInterceptors = ImmutableListMultimap.builder();
        constructorInterceptors.put(constructor, interceptor);
    }

    ImmutableListMultimap<Constructor<?>, ConstructorInterceptor> getConstructorInterceptors() {
        return constructorInterceptors == null ? ImmutableListMultimap.of() : constructorInterceptors.build();
    }

    ImmutableSet<MembersInjector<? super T>> getMembersInjectors() {
        return membersInjectors == null
                ? ImmutableSet.<MembersInjector<? super T>>of()
                : ImmutableSet.copyOf(membersInjectors);
    }

    ImmutableSet<InjectionListener<? super T>> getInjectionListeners() {
        return injectionListeners == null
                ? ImmutableSet.<InjectionListener<? super T>>of()
                : ImmutableSet.copyOf(injectionListeners);
    }

    @Override
    public void register(MembersInjector<? super T> membersInjector) {
        checkState(valid, "Encounters may not be used after hear() returns.");

        if (membersInjectors == null) {
            membersInjectors = Lists.newArrayList();
        }

        membersInjectors.add(membersInjector);
    }

    @Override
    public void register(InjectionListener<? super T> injectionListener) {
        checkState(valid, "Encounters may not be used after hear() returns.");

        if (injectionListeners == null) {
            injectionListeners = Lists.newArrayList();
        }

        injectionListeners.add(injectionListener);
    }

    @Override
    public void register(InjectionListener<? super T> listener, Set<Method> initializers) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        for (Method method : initializers) {
            if (method.getParameterCount() != 0) throw new IllegalArgumentException("Initializer takes arguments: " + method);
        }
        register(listener);
        if (!initializers.isEmpty()) {
            if (deferredInitializers == null) deferredInitializers = new HashSet<>();
            deferredInitializers.addAll(initializers);
        }
    }

    Set<Method> getDeferredInitializers() {
        return deferredInitializers == null ? Set.of() : deferredInitializers;
    }

    @Override
    public void addError(String message, Object... arguments) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        errors.addMessage(message, arguments);
    }

    @Override
    public void addError(Throwable t) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        errors.errorInUserCode(t, "An exception was caught and reported. Message: %s", t.getMessage());
    }

    @Override
    public void addError(Message message) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        errors.addMessage(message);
    }

    @Override
    public <T> Provider<T> getProvider(Key<T> key) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        return lookups.getProvider(key);
    }

    @Override
    public <T> Provider<T> getProvider(Class<T> type) {
        return getProvider(Key.get(type));
    }

    @Override
    public <T> MembersInjector<T> getMembersInjector(TypeLiteral<T> typeLiteral) {
        checkState(valid, "Encounters may not be used after hear() returns.");
        return lookups.getMembersInjector(typeLiteral);
    }

    @Override
    public <T> MembersInjector<T> getMembersInjector(Class<T> type) {
        return getMembersInjector(TypeLiteral.get(type));
    }
}
