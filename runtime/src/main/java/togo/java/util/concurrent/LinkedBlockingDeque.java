package togo.java.util.concurrent;

import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class LinkedBlockingDeque<E> extends AbstractQueue<E> implements BlockingQueue<E>, Deque<E> {

    private final ArrayDeque<E> all = new ArrayDeque<>();
    private final int most;

    public LinkedBlockingDeque() {
        this(Integer.MAX_VALUE);
    }

    public LinkedBlockingDeque(int most) {
        if (most <= 0) {
            throw new IllegalArgumentException();
        }
        this.most = most;
    }

    public LinkedBlockingDeque(Collection<? extends E> some) {
        this();
        some.forEach(this::add);
    }

    @Override
    public synchronized boolean offerFirst(E e) {
        if (all.size() >= most) {
            return false;
        }
        all.addFirst(e);
        notifyAll();
        return true;
    }

    @Override
    public synchronized boolean offerLast(E e) {
        if (all.size() >= most) {
            return false;
        }
        all.addLast(e);
        notifyAll();
        return true;
    }

    @Override
    public synchronized E pollFirst() {
        E e = all.pollFirst();
        notifyAll();
        return e;
    }

    @Override
    public synchronized E pollLast() {
        E e = all.pollLast();
        notifyAll();
        return e;
    }

    /** @return ms until then, or -1 if it is over */
    private static long left(long end) {
        long ns = end - System.nanoTime();
        return ns <= 0 ? -1 : (ns + 999_999) / 1_000_000;
    }

    public synchronized void putFirst(E e) throws InterruptedException {
        while (!offerFirst(e)) {
            wait();
        }
    }

    public synchronized void putLast(E e) throws InterruptedException {
        while (!offerLast(e)) {
            wait();
        }
    }

    public synchronized E takeFirst() throws InterruptedException {
        while (all.isEmpty()) {
            wait();
        }
        return pollFirst();
    }

    public synchronized E takeLast() throws InterruptedException {
        while (all.isEmpty()) {
            wait();
        }
        return pollLast();
    }

    public synchronized E pollFirst(long time, TimeUnit unit) throws InterruptedException {
        for (long end = System.nanoTime() + unit.toNanos(time), ms; all.isEmpty() && (ms = left(end)) > 0;) {
            wait(ms);
        }
        return pollFirst();
    }

    public synchronized E pollLast(long time, TimeUnit unit) throws InterruptedException {
        for (long end = System.nanoTime() + unit.toNanos(time), ms; all.isEmpty() && (ms = left(end)) > 0;) {
            wait(ms);
        }
        return pollLast();
    }

    @Override
    public boolean offer(E e) {
        return offerLast(e);
    }

    @Override
    public synchronized boolean offer(E e, long time, TimeUnit unit) throws InterruptedException {
        for (long end = System.nanoTime() + unit.toNanos(time), ms; all.size() >= most && (ms = left(end)) > 0;) {
            wait(ms);
        }
        return offer(e);
    }

    @Override
    public void put(E e) throws InterruptedException {
        putLast(e);
    }

    @Override
    public E take() throws InterruptedException {
        return takeFirst();
    }

    @Override
    public E poll() {
        return pollFirst();
    }

    @Override
    public E poll(long time, TimeUnit unit) throws InterruptedException {
        return pollFirst(time, unit);
    }

    @Override
    public E peek() {
        return peekFirst();
    }

    @Override
    public E peekFirst() {
        return all.peekFirst();
    }

    @Override
    public E peekLast() {
        return all.peekLast();
    }

    private static <T> T there(T value) {
        if (value == null) {
            throw new NoSuchElementException();
        }
        return value;
    }

    private static void full(boolean fits) {
        if (!fits) {
            throw new IllegalStateException("Deque full");
        }
    }

    @Override
    public void addFirst(E e) {
        full(offerFirst(e));
    }

    @Override
    public void addLast(E e) {
        full(offerLast(e));
    }

    @Override
    public E removeFirst() {
        return there(pollFirst());
    }

    @Override
    public E removeLast() {
        return there(pollLast());
    }

    @Override
    public E getFirst() {
        return there(peekFirst());
    }

    @Override
    public E getLast() {
        return there(peekLast());
    }

    @Override
    public void push(E e) {
        addFirst(e);
    }

    @Override
    public E pop() {
        return removeFirst();
    }

    @Override
    public synchronized boolean removeFirstOccurrence(Object o) {
        boolean was = all.removeFirstOccurrence(o);
        notifyAll();
        return was;
    }

    @Override
    public synchronized boolean removeLastOccurrence(Object o) {
        boolean was = all.removeLastOccurrence(o);
        notifyAll();
        return was;
    }

    @Override
    public boolean remove(Object o) {
        return removeFirstOccurrence(o);
    }

    @Override
    public boolean contains(Object o) {
        return all.contains(o);
    }

    @Override
    public synchronized void clear() {
        all.clear();
        notifyAll();
    }

    @Override
    public int size() {
        return all.size();
    }

    @Override
    public int remainingCapacity() {
        return most - all.size();
    }

    @Override
    public int drainTo(Collection<? super E> to) {
        return drainTo(to, Integer.MAX_VALUE);
    }

    @Override
    public synchronized int drainTo(Collection<? super E> to, int count) {
        int n = 0;
        for (; n < count && !all.isEmpty(); n++) {
            to.add(all.pollFirst());
        }
        notifyAll();
        return n;
    }

    /** What was there when it was asked for. */
    @Override
    public Iterator<E> iterator() {
        return new ArrayDeque<>(all).iterator();
    }

    @Override
    public Iterator<E> descendingIterator() {
        return new ArrayDeque<>(all).descendingIterator();
    }
}
