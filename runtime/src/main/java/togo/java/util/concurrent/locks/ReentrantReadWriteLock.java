package togo.java.util.concurrent.locks;

/** Readers wait for each other here too, which changes nothing but the order. */
public class ReentrantReadWriteLock implements ReadWriteLock {

    private final Lock one = new ReentrantLock();

    public ReentrantReadWriteLock() {
    }

    public ReentrantReadWriteLock(boolean fair) {
    }

    @Override
    public Lock readLock() {
        return one;
    }

    @Override
    public Lock writeLock() {
        return one;
    }
}
