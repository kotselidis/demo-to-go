package togo.java.util.concurrent;

import java.util.Collection;
import java.util.LinkedList;

/** Threads of the browser never interrupt each other in the middle, so a usual list is enough. */
public class ConcurrentLinkedQueue<E> extends LinkedList<E> {

    public ConcurrentLinkedQueue() {
    }

    public ConcurrentLinkedQueue(Collection<? extends E> all) {
        super(all);
    }

    /** What is there now. Others may add something while somebody looks. */
    @Override
    public java.util.Iterator<E> iterator() {
        @SuppressWarnings("unchecked")
        var now = (E[]) toArray();
        return java.util.List.of(now).iterator();
    }
}
