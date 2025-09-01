package org.example.cache;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public abstract class AbstractCache<K, V> {
    public enum RefType { SOFT, WEAK }
    private final Map<K, Reference<V>> cache = new ConcurrentHashMap<>();
    private final ReferenceQueue<V> refQueue = new ReferenceQueue<>();
    private final Map<Reference<V>, K> reverse = new ConcurrentHashMap<>();
    private final Function<K, V> loader;
    private volatile RefType refType = RefType.SOFT;

    public AbstractCache(Function<K, V> loader) {
        this.loader = Objects.requireNonNull(loader);
    }

    public void setRefType(RefType type) {
        this.refType = Objects.requireNonNull(type);
    }

    public RefType getRefType() {
        return refType;
    }

    public V load(K key) {
        Objects.requireNonNull(key);
        cleanupStale();
        V value = loader.apply(key);
        putInternal(key, value);
        return value;
    }

    public V get(K key) {
        Objects.requireNonNull(key);
        cleanupStale();

        Reference<V> ref = cache.get(key);
        V val = (ref == null) ? null : ref.get();

        if (val != null) {
            return val;
        }

        V loaded = loader.apply(key);
        putInternal(key, loaded);
        return loaded;
    }

    public int approxSize() {
        cleanupStale();
        return cache.size();
    }

    private void putInternal(K key, V value) {
        Reference<V> ref = (refType == RefType.SOFT)
                ? new SoftReference<>(value, refQueue)
                : new WeakReference<>(value, refQueue);

        Reference<V> old = cache.put(key, ref);
        if (old != null) reverse.remove(old);
        reverse.put(ref, key);
        cleanupStale();
    }

    private void cleanupStale() {
        Reference<? extends V> stale;
        while ((stale = refQueue.poll()) != null) {
            K key = reverse.remove(stale);
            if (key != null) cache.remove(key, stale);
        }
    }
}
