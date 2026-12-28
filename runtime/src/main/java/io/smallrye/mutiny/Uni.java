package io.smallrye.mutiny;

import io.smallrye.mutiny.groups.UniAwait;
import io.smallrye.mutiny.groups.UniCreate;
import io.smallrye.mutiny.groups.UniSubscribe;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Something that happens when somebody subscribes to it. */
public final class Uni<T> {

    private final Callable<T> work;

    private Uni(Callable<T> work) {
        this.work = work;
    }

    public static Uni<Void> of(Runnable work) {
        return new Uni<>(() -> {
            work.run();
            return null;
        });
    }

    public static <T> Uni<T> item(T value) {
        return new Uni<>(() -> value);
    }

    public static <T> Uni<T> work(Callable<T> work) {
        return new Uni<>(work);
    }

    public static UniCreate createFrom() {
        return new UniCreate();
    }

    public T now() throws Exception {
        return work.call();
    }

    public UniSubscribe<T> subscribe() {
        return new UniSubscribe<>(this);
    }

    public UniAwait<T> await() {
        return new UniAwait<>(this);
    }

    public <O> Uni<O> chain(Supplier<Uni<? extends O>> next) {
        return new Uni<>(() -> {
            work.call();
            return next.get().now();
        });
    }

    public <O> Uni<O> chain(Function<? super T, Uni<? extends O>> next) {
        return flatMap(next);
    }

    public <O> Uni<O> flatMap(Function<? super T, Uni<? extends O>> next) {
        return new Uni<>(() -> next.apply(work.call()).now());
    }

    public <O> Uni<O> map(Function<? super T, ? extends O> change) {
        return new Uni<>(() -> change.apply(work.call()));
    }

    public Uni<T> invoke(Consumer<? super T> also) {
        return map(v -> {
            also.accept(v);
            return v;
        });
    }

    public Uni<Void> replaceWithVoid() {
        return map(v -> null);
    }
}
