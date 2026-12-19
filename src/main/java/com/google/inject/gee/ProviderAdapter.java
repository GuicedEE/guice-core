// SPDX-License-Identifier: Apache-2.0
package com.google.inject.gee;

import com.google.inject.Provider;

/** Adapts a Guice provider to an additional single-parameter provider interface. */
public interface ProviderAdapter {
    Class<?> providerType();

    /** Returns a lazy provider implementing both the registered interface and Guice Provider. */
    <T> Provider<T> adapt(Provider<T> provider);
}
