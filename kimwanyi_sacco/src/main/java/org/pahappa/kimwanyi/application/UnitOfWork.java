package org.pahappa.kimwanyi.application;

import java.util.function.Supplier;

/** Runs a use case so that everything it changes is saved, or nothing is. */
public interface UnitOfWork {

    <T> T run(Supplier<T> work);

    default void execute(Runnable work) {
        run(() -> {
            work.run();
            return null;
        });
    }
}
