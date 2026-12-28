package togo.java.util.concurrent;

import java.util.Collection;

public class LinkedBlockingQueue<E> extends LinkedBlockingDeque<E> {

    public LinkedBlockingQueue() {
    }

    public LinkedBlockingQueue(int most) {
        super(most);
    }

    public LinkedBlockingQueue(Collection<? extends E> all) {
        super(all);
    }
}
