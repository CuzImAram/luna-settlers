package de.uniks.stp25.settletp.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Very small helper – a thread-unsafe LRU cache with a fixed maximum number of entries. The
 * implementation is based on {@link LinkedHashMap}’s access-order mode and therefore adds only a
 * few bytes compared to a plain HashMap while giving us an automatic eviction policy.
 */
class LruCache<K, V> extends LinkedHashMap<K, V> {

    private final int maxEntries;

    LruCache(int maxEntries) {
        super(Math.max(4, maxEntries), 0.75f, true); // accessOrder = true
        this.maxEntries = maxEntries;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > maxEntries;
    }
}

