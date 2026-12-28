package io.smallrye.mutiny.groups;

import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.subscription.Cancellable;
import java.util.function.Consumer;

public final class UniSubscribe<T> {

    private final Uni<T> to;

    public UniSubscribe(Uni<T> to) {
        this.to = to;
    }

    public Cancellable with(Consumer<? super T> done, Consumer<? super Throwable> failed) {
        T value;
        try {
            value = to.now();
        } catch (Throwable e) {
            failed.accept(e);
            return () -> { };
        }
        done.accept(value);
        return () -> { };
    }

    public Cancellable with(Consumer<? super T> done) {
        return with(done, e -> org.jboss.logging.Logger.getLogger("Mutiny").error("Mutiny had to drop the following exception", e));
    }
}
