package com.darkkyoung.bountyhunter.client;

import java.util.LinkedHashMap;
import java.util.function.Supplier;

/** Small render-thread-only cache; bounds memory even during long matches. */
final class HudCache<K, V> {
    private final int limit;
    private final LinkedHashMap<K, V> values = new LinkedHashMap<>(16, 0.75f, true);

    HudCache(int limit) { this.limit = limit; }

    V get(K key, Supplier<V> create) {
        V existing = values.get(key);
        if (existing != null) return existing;
        V value = create.get();
        values.put(key, value);
        if (values.size() > limit) values.pollFirstEntry();
        return value;
    }

    void clear() { values.clear(); }
}
