package io.smallrye.mutiny.groups;

import io.smallrye.mutiny.Uni;
import java.time.Duration;

public final class UniAwait<T> {

    private final Uni<T> of;

    public UniAwait(Uni<T> of) {
        this.of = of;
    }

    public T indefinitely() {
        try {
            return of.now();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new java.util.concurrent.CompletionException(e);
        }
    }

    public T atMost(Duration time) {
        return indefinitely();
    }
}
