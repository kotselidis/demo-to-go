package io.smallrye.mutiny.groups;

import io.smallrye.mutiny.Uni;
import java.util.function.Supplier;

public final class UniCreate {

    public <T> Uni<T> item(T value) {
        return Uni.item(value);
    }

    public <T> Uni<T> item(Supplier<? extends T> work) {
        return Uni.work(work::get);
    }

    public Uni<Void> voidItem() {
        return Uni.item(null);
    }

    public <T> Uni<T> nullItem() {
        return Uni.item(null);
    }

    public <T> Uni<T> failure(Throwable why) {
        return Uni.work(() -> {
            if (why instanceof Exception e) {
                throw e;
            }
            throw (Error) why;
        });
    }
}
