package togo.java.util.concurrent;

import java.util.concurrent.TimeUnit;

public interface ScheduledExecutorService extends ExecutorService {

    ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit);

    ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long first, long every, TimeUnit unit);

    ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long first, long every, TimeUnit unit);
}
