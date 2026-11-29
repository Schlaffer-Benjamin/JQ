/**
 * My first dependency
 * @Author Schlaffer-Benjamin
 * @Description This is JQ. A LinQ made for Java.
 * I am aware that there are official methods doing this exact things,
 * like stream api but who cares?
 * If a C# programmer tries Java let them have this. It's gonna make it easier for
 * them to learn the syntax differences and then worry about this
 */

package io.github.schlafferbenjamin.javaq;

import java.util.List;
import java.util.Objects;

public final class JQ {
    private JQ() {};


    public static <T> Query<T> from(Iterable<T> source) {
        Objects.requireNonNull(source, "source");
        return source::iterator;
    }

    @SafeVarargs
    public static <T> Query<T> of(T... items) {
        Objects.requireNonNull(items, "items");
        return () -> List.of(items).iterator();
    }

    /**
     * Takes an already iterable objects, plus other items and adds them.
     * @param <T>
     * @param source
     * @param items
     * @return
     */
    @SafeVarargs
    public static <T> Query<T> fromof(Iterable<T> source, T... items) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(items, "items");

        return () -> {
            java.util.Iterator<T> sourceIterator = source.iterator();
            return new java.util.Iterator<T>() {
                private int itemIndex;

                @Override
                public boolean hasNext() {
                    return sourceIterator.hasNext() || itemIndex < items.length;
                }

                @Override
                public T next() {
                    if (sourceIterator.hasNext()) {
                        return sourceIterator.next();
                    }
                    if (itemIndex < items.length) {
                        return items[itemIndex++];
                    }
                    throw new java.util.NoSuchElementException();
                }

                @Override
                public void remove() {
                    throw new UnsupportedOperationException("remove");
                }
            };
        };
    }

    public static void help() {
        System.out.println("=== Help for JQ methods ===");
        System.out.println("Entry points (JQ):");
        System.out.println("  from(iterable)           - Wraps an Iterable into a lazy Query");
        System.out.println("  of(items...)             - Creates a lazy Query from varargs elements");
        System.out.println("  help()                   - Prints this summary of available methods");
        System.out.println();
        System.out.println("Query filtering & projection:");
        System.out.println("  where(predicate)         - Lazily filters elements matching predicate");
        System.out.println("  select(selector)         - Lazily transforms each element");
        System.out.println("  selectMany(selector)     - Lazily maps each element to an Iterable and flattens");
        System.out.println("  distinct()               - Lazily yields unique elements (preserves first seen)");
        System.out.println("  concat(second)           - Lazily appends elements from second Iterable");
        System.out.println();
        System.out.println("Query slicing & ordering:");
        System.out.println("  take(count)              - Lazily yields at most the first count elements");
        System.out.println("  skip(count)              - Lazily skips count from start (>=0) or |count| from end (<0)");
        System.out.println("  orderBy(key | comp)      - Defers and stably sorts ascending by key or Comparator");
        System.out.println("  orderByDescending(k | c) - Defers and stably sorts descending by key or Comparator");
        System.out.println();
        System.out.println("Query element lookup:");
        System.out.println("  first() / first(pred)    - Returns first element (or first matching predicate)");
        System.out.println("  firstOrDefault()         - Returns Optional of first element (empty if none)");
        System.out.println("  firstOrDefault(default)  - Returns first element or defaultValue if empty");
        System.out.println("  last() / last(pred)      - Returns last element (or last matching predicate)");
        System.out.println("  lastOrDefault()          - Returns Optional of last element (empty if none)");
        System.out.println("  lastOrDefault(default)   - Returns last element or defaultValue if empty");
        System.out.println("  single() / single(pred)  - Returns the single element (throws if 0 or >1)");
        System.out.println();
        System.out.println("Query quantifiers & materialization:");
        System.out.println("  any() / any(predicate)   - Checks if any element exists or matches predicate");
        System.out.println("  all(predicate)           - Checks if all elements match predicate (true if empty)");
        System.out.println("  none() / none(predicate) - Checks if no element exists or matches predicate");
        System.out.println("  count()                  - Returns the number of elements in the sequence");
        System.out.println("  toList()                 - Materializes all elements into a mutable ArrayList");
        System.out.println("  toSet()                  - Materializes elements into a LinkedHashSet");
    }

}