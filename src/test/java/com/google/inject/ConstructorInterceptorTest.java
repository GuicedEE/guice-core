package com.google.inject;

import com.google.inject.spi.TypeEncounter;
import com.google.inject.spi.TypeListener;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConstructorInterceptorTest {
    static final class Subject {
        final String value;
        @Inject Integer field;
        @Inject Subject(String value) { this.value = value; }
    }

    @Test void interceptsTheActualConstructorBeforeMemberInjection() throws Exception {
        var constructor = Subject.class.getDeclaredConstructor(String.class);
        var injector = Guice.createInjector(binder -> {
            binder.bind(String.class).toInstance("original");
            binder.bind(Integer.class).toInstance(42);
            binder.bindListener(type -> type.getRawType() == Subject.class, new TypeListener() {
                @Override public <I> void hear(TypeLiteral<I> type, TypeEncounter<I> encounter) {
                    encounter.bindConstructorInterceptor(constructor, invocation -> {
                        assertNull(invocation.getThis());
                        assertEquals(constructor, invocation.getConstructor());
                        assertEquals("original", invocation.getArguments()[0]);
                        invocation.getArguments()[0] = "replacement";
                        var target = (Subject) invocation.proceed();
                        assertSame(target, invocation.getThis());
                        assertNull(target.field);
                        return target;
                    });
                    encounter.bindConstructorInterceptor(constructor, invocation -> {
                        assertEquals("replacement", invocation.getArguments()[0]);
                        return invocation.proceed();
                    });
                }
            });
        });
        var first = injector.getInstance(Subject.class);
        assertEquals("replacement", first.value);
        assertEquals(42, first.field);
        assertNotSame(first, injector.getInstance(Subject.class));
    }
}
