// SPDX-License-Identifier: Apache-2.0
package com.google.inject.gee;

import com.google.inject.Key;
import com.google.inject.spi.Dependency;

/** An instance binding can redirect dependencies whose injection declarations were enhanced before injector creation. */
public interface InjectionPointBindingOverrides {
    Key<?> key(Dependency<?> dependency);
}
