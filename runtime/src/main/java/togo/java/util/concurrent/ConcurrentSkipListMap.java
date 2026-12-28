package togo.java.util.concurrent;

import java.util.Comparator;
import java.util.TreeMap;

public class ConcurrentSkipListMap<K, V> extends TreeMap<K, V> {

    public ConcurrentSkipListMap() {
    }

    public ConcurrentSkipListMap(Comparator<? super K> order) {
        super(order);
    }
}
