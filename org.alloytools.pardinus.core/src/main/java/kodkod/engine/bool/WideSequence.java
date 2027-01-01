package kodkod.engine.bool;

import java.util.Iterator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import kodkod.util.ints.AbstractSparseSequence;
import kodkod.util.ints.IndexedEntry;

/** Ordered sparse storage for Boolean matrices with long logical coordinates. */
final class WideSequence<V> extends AbstractSparseSequence<V> {
    private final NavigableMap<Long, V> entries;

    WideSequence() { entries = new TreeMap<>(); }

    private WideSequence(WideSequence<V> original) {
        entries = new TreeMap<>(original.entries);
    }

    private record Cell<V>(long longIndex, V value) implements IndexedEntry<V> {
        public int index() { return Math.toIntExact(longIndex); }
    }

    private IndexedEntry<V> cell(Map.Entry<Long, V> entry) {
        return entry == null ? null : new Cell<>(entry.getKey(), entry.getValue());
    }

    private Iterator<IndexedEntry<V>> iterator(NavigableMap<Long, V> map) {
        var source = map.entrySet().iterator();
        return new Iterator<>() {
            public boolean hasNext() { return source.hasNext(); }
            public IndexedEntry<V> next() { return cell(source.next()); }
            public void remove() { source.remove(); }
        };
    }

    @Override public IndexedEntry<V> first() { return cell(entries.firstEntry()); }
    @Override public IndexedEntry<V> last() { return cell(entries.lastEntry()); }
    @Override public IndexedEntry<V> ceil(long index) { return cell(entries.ceilingEntry(index)); }
    @Override public IndexedEntry<V> ceil(int index) { return ceil((long) index); }
    @Override public Iterator<IndexedEntry<V>> iterator() { return iterator(entries); }
    @Override public Iterator<IndexedEntry<V>> iterator(int from, int to) { return iterator((long) from, to); }
    @Override public Iterator<IndexedEntry<V>> iterator(long from, long to) {
        return from <= to
                ? iterator(entries.subMap(from, true, to, true))
                : iterator(entries.subMap(to, true, from, true).descendingMap());
    }

    @Override public V get(int index) { return get((long) index); }
    @Override public V get(long index) { return entries.get(index); }
    @Override public V put(int index, V value) { return put((long) index, value); }
    @Override public V put(long index, V value) { return entries.put(index, value); }
    @Override public V remove(int index) { return remove((long) index); }
    @Override public V remove(long index) { return entries.remove(index); }
    @Override public boolean containsIndex(long index) { return entries.containsKey(index); }
    @Override public int size() { return entries.size(); }
    @Override public void clear() { entries.clear(); }
    @Override public WideSequence<V> clone() { return new WideSequence<>(this); }
}
