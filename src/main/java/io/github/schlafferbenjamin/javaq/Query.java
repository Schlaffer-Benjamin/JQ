package io.github.schlafferbenjamin.javaq;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

import io.github.schlafferbenjamin.javaq.internal.Jq.AbstractIterator;
import io.github.schlafferbenjamin.javaq.internal.Jq.SortedIterable;

/**
 * A lazy, re-iterable sequence of elements supporting LINQ-style query composition.
 *
 * <p>Unlike {@link java.util.stream.Stream}, a {@code Query} is an {@link Iterable} whose
 * intermediate operators defer execution until iteration or a terminal operation occurs, and can
 * generally be iterated more than once.</p>
 *
 * @param <T> the type of elements yielded by this query
 */
@FunctionalInterface
public interface Query<T> extends Iterable<T> {

    /**
     * Filters elements of this query based on a predicate.
     *
     * <p>Evaluation is lazy: elements are tested only as the resulting query is iterated.</p>
     *
     * @param predicate the condition each element must satisfy to be included
     * @return a new lazy {@code Query} containing only elements matching {@code predicate}
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default Query<T> where(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return () -> new AbstractIterator<>() {
            private final Iterator<T> source = iterator();

            @Override
            protected T computeNext() {
                while (source.hasNext()) {
                    T item = source.next();
                    if (predicate.test(item)) {
                        return item;
                    }
                }
                return endOfData();
            }
        };
    }

    /**
     * Projects each element of this query into a new form using {@code selector}.
     *
     * <p>Evaluation is lazy: {@code selector} is applied to each element as it is consumed.</p>
     *
     * @param selector the transformation function applied to each element
     * @param <R>      the type of elements produced by {@code selector}
     * @return a new lazy {@code Query} of transformed elements
     * @throws NullPointerException if {@code selector} is {@code null}
     */
    default <R> Query<R> select(Function<? super T, ? extends R> selector) {
        Objects.requireNonNull(selector, "selector");
        return () -> new AbstractIterator<R>() {
            private final Iterator<T> source = iterator();

            @Override
            protected R computeNext() {
                if (!source.hasNext()) {
                    return endOfData();
                }
                return selector.apply(source.next());
            }
        };
    }

    /**
     * Projects each element of this query to an {@link Iterable} and flattens the resulting
     * sequences into one lazy query.
     *
     * <p>Evaluation is lazy: inner iterables are requested and iterated only as elements are
     * consumed.</p>
     *
     * @param selector a function mapping each element to a non-null {@link Iterable}
     * @param <R>      the element type of the flattened sequence
     * @return a new lazy {@code Query} containing all elements from each inner iterable in order
     * @throws NullPointerException if {@code selector} is {@code null}, or if {@code selector}
     *                              returns {@code null} for an element
     */
    default <R> Query<R> selectMany(Function<? super T, ? extends Iterable<? extends R>> selector) {
        Objects.requireNonNull(selector, "selector");
        return () -> new AbstractIterator<R>() {
            private final Iterator<T> source = iterator();
            private Iterator<? extends R> currentInner = Collections.emptyIterator();

            @Override
            protected R computeNext() {
                while (!currentInner.hasNext()) {
                    if (!source.hasNext()) {
                        return endOfData();
                    }
                    Iterable<? extends R> nextIterable = selector.apply(source.next());
                    Objects.requireNonNull(nextIterable, "selector must not return null");
                    currentInner = nextIterable.iterator();
                }
                return currentInner.next();
            }
        };
    }

    /**
     * Limits this query to at most the first {@code count} elements.
     *
     * <p>Evaluation is lazy and short-circuiting: iteration stops as soon as {@code count}
     * elements have been emitted or this query is exhausted.</p>
     *
     * @param count the maximum number of elements to yield; must be non-negative
     * @return a new lazy {@code Query} yielding at most {@code count} elements
     * @throws IllegalArgumentException if {@code count} is negative
     */
    default Query<T> take(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count must be non-negative");
        }
        return () -> new AbstractIterator<T>() {
            private final Iterator<T> source = iterator();
            private int remaining = count;

            @Override
            protected T computeNext() {
                if (remaining <= 0 || !source.hasNext()) {
                    return endOfData();
                }
                remaining--;
                return source.next();
            }
        };
    }

    /**
     * Materializes all elements of this query into a new mutable {@link List}.
     *
     * @return a {@link List} containing all elements produced by iterating this query
     */
    default List<T> toList() {
        List<T> result = new ArrayList<>();
        for (T item : this) {
            result.add(item);
        }
        return result;
    }

    /**
     * Returns the first element of this query.
     *
     * <p>Short-circuits after reading the first available element.</p>
     *
     * @return the first element in the sequence
     * @throws NoSuchElementException if this query contains no elements
     */
    default T first() {
        Iterator<T> iterator = iterator();
        if (!iterator.hasNext()) {
            throw new NoSuchElementException("Sequence contains no elements");
        }
        return iterator.next();
    }

    /**
     * Returns the first element of this query that satisfies {@code predicate}.
     *
     * <p>Short-circuits as soon as a matching element is found.</p>
     *
     * @param predicate the condition to match against elements in order
     * @return the first element matching {@code predicate}
     * @throws NullPointerException   if {@code predicate} is {@code null}
     * @throws NoSuchElementException if no element matches {@code predicate}
     */
    default T first(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return where(predicate).first();
    }

    /**
     * Returns the first element of this query wrapped in an {@link Optional}, or
     * {@link Optional#empty()} if the query has no elements.
     *
     * <p>Uses {@link Optional#ofNullable(Object)} so a {@code null} first element yields an
     * empty {@code Optional} rather than throwing {@link NullPointerException}.</p>
     *
     * @return an {@link Optional} describing the first element, or {@link Optional#empty()} if empty
     */
    default Optional<T> firstOrDefault() {
        try {
            return Optional.ofNullable(first());
        } catch (NoSuchElementException e) {
            return Optional.empty();
        }
    }

    /**
     * Returns the first element of this query if present, or {@code defaultValue} if the query
     * contains no elements.
     *
     * @param defaultValue the value to return when this query is empty; may be {@code null}
     * @return the first element if present, otherwise {@code defaultValue}
     */
    default T firstOrDefault(T defaultValue) {
        Iterator<T> it = iterator();
        return it.hasNext() ? it.next() : defaultValue;
    }




    /**
     * Sorts the elements of this query in ascending order according to a comparable key.
     *
     * <p>Execution is deferred until the returned query is iterated, at which point elements are
     * materialized and sorted stably.</p>
     *
     * @param keySelector extracts the sort key from each element
     * @param <K>         the comparable key type
     * @return a new {@code Query} whose elements are sorted in ascending key order
     * @throws NullPointerException if {@code keySelector} is {@code null}
     */
    default <K extends Comparable<? super K>> Query<T> orderBy(
            Function<? super T, ? extends K> keySelector) {
        Objects.requireNonNull(keySelector, "keySelector");
        Comparator<T> comparator = Comparator.comparing(keySelector);
        return new OrderedQuery<>(this, comparator);
    }

    /**
     * Sorts the elements of this query in ascending order using the given {@link Comparator}.
     *
     * <p>Execution is deferred until the returned query is iterated.</p>
     *
     * @param comparator the comparator used to order elements
     * @return a new {@code Query} whose elements are sorted according to {@code comparator}
     * @throws NullPointerException if {@code comparator} is {@code null}
     */
    default Query<T> orderBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator, "comparator");
        return new OrderedQuery<>(this, comparator);
    }

    /**
     * Sorts the elements of this query in descending order according to a comparable key.
     *
     * <p>Execution is deferred until the returned query is iterated, at which point elements are
     * materialized and sorted stably in reverse key order.</p>
     *
     * @param keySelector extracts the sort key from each element
     * @param <K>         the comparable key type
     * @return a new {@code Query} whose elements are sorted in descending key order
     * @throws NullPointerException if {@code keySelector} is {@code null}
     */
    default <K extends Comparable<? super K>> Query<T> orderByDescending(
            Function<? super T, ? extends K> keySelector) {
        Objects.requireNonNull(keySelector, "keySelector");
        Comparator<T> comparator = Comparator.<T, K>comparing(keySelector).reversed();
        return new OrderedQuery<>(this, comparator);
    }

    /**
     * Sorts the elements of this query in descending order using the given {@link Comparator}.
     *
     * <p>Execution is deferred until the returned query is iterated.</p>
     *
     * @param comparator the comparator defining ascending order before reversal
     * @return a new {@code Query} whose elements are sorted in reverse comparator order
     * @throws NullPointerException if {@code comparator} is {@code null}
     */
    default Query<T> orderByDescending(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator, "comparator");
        return new OrderedQuery<>(this, comparator.reversed());
    }

    /**
     * Adds an ascending key to the ordering established by an {@code orderBy} method.
     *
     * @param keySelector extracts the secondary sort key from each element
     * @param <K>         the comparable key type
     * @return a query ordered by the existing keys, then by {@code keySelector}
     * @throws IllegalStateException if this query was not returned by an {@code orderBy} method
     * @throws NullPointerException  if {@code keySelector} is {@code null}
     */
    default <K extends Comparable<? super K>> Query<T> thenBy(
            Function<? super T, ? extends K> keySelector) {
        Objects.requireNonNull(keySelector, "keySelector");
        return thenBy(Comparator.comparing(keySelector));
    }

    /**
     * Adds an ascending comparator to the ordering established by an {@code orderBy} method.
     *
     * @param comparator compares elements by the secondary sort key
     * @return a query ordered by the existing keys, then by {@code comparator}
     * @throws IllegalStateException if this query was not returned by an {@code orderBy} method
     * @throws NullPointerException  if {@code comparator} is {@code null}
     */
    default Query<T> thenBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator, "comparator");
        return OrderedQuery.thenBy(this, comparator);
    }



    /**
     * Returns the last element of this query.
     *
     * @return the last element in this sequence
     * @throws NoSuchElementException if this query contains no elements
     */
    default T last() {
        Iterator<T> iterator = iterator();

        if (!iterator.hasNext()) throw new NoSuchElementException("The sequence is empty");

        T lastValue = iterator.next();
        while (iterator.hasNext()) {
            lastValue = iterator.next();
        }
        return lastValue;
    }

    /**
     * Returns the last element of this query that satisfies {@code predicate}.
     *
     * @param predicate the condition each candidate element must satisfy
     * @return the last element matching {@code predicate}
     * @throws NullPointerException   if {@code predicate} is {@code null}
     * @throws NoSuchElementException if no element matches {@code predicate}
     */
    default T last(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return where(predicate).last();
    }

    /**
     * Returns the last element of this query wrapped in an {@link Optional}, or
     * {@link Optional#empty()} if the query contains no elements.
     *
     * <p>Uses {@link Optional#ofNullable(Object)} so a {@code null} last element produces an
     * empty {@code Optional} rather than throwing {@link NullPointerException}.</p>
     *
     * @return an {@link Optional} describing the last element, or {@link Optional#empty()} if empty
     */
    default Optional<T> lastOrDefault() {
        try {
            return Optional.ofNullable(last());
        } catch (NoSuchElementException e) {
            return Optional.empty();
        }
    }

    /**
     * Returns the last element of this query if present, or {@code defaultValue} if the query
     * contains no elements.
     *
     * @param defaultValue the value to return when this query is empty; may be {@code null}
     * @return the last element if present, otherwise {@code defaultValue}
     */
    default T lastOrDefault(T defaultValue) {
        try {
            return last();
        } catch (NoSuchElementException e) {
            return defaultValue;
        }
    }


    /**
     * Skips {@code count} elements from the start when {@code count >= 0}, or skips
     * {@code |count|} elements from the end when {@code count < 0}.
     *
     * @param count number of elements to skip from the start (if non-negative) or from the end
     *              (if negative)
     * @return a lazy query with the specified leading or trailing elements skipped
     */
    default Query<T> skip(int count) {
        if (count >= 0) {
            return skipFromStart(count);
        }
        int dropFromEnd = (count == Integer.MIN_VALUE) ? Integer.MAX_VALUE : -count;
        return skipFromEnd(dropFromEnd);
    }

    private Query<T> skipFromStart(int count) {
        return () -> new AbstractIterator<T>() {
            private Iterator<T> source;
            private int remainingToSkip = count;

            @Override
            protected T computeNext() {
                if (source == null) {
                    source = iterator();
                }

                while (remainingToSkip > 0 && source.hasNext()) {
                    source.next();
                    remainingToSkip--;
                }

                if (!source.hasNext()) {
                    return endOfData();
                }

                return source.next();
            }
        };
    }

    private Query<T> skipFromEnd(int dropFromEnd) {
        return () -> new AbstractIterator<T>() {
            private List<T> buffer;
            private int index;

            @Override
            protected T computeNext() {
                if (buffer == null) {
                    buffer = new ArrayList<>();
                    Iterator<T> it = iterator();
                    while (it.hasNext()) {
                        buffer.add(it.next());
                    }
                }

                int keepUntil = buffer.size() - dropFromEnd;
                if (index >= keepUntil) {
                    return endOfData();
                }

                return buffer.get(index++);
            }
        };
    }




    /**
     * Determines whether this query contains any elements.
     *
     * @return {@code true} if this query contains at least one element; {@code false} otherwise
     */
    default boolean any() {
        return iterator().hasNext();
    }

    /**
     * Determines whether any element of this query satisfies {@code predicate}.
     *
     * <p>Evaluation stops as soon as the first matching element is found.</p>
     *
     * @param predicate the condition to test each element against
     * @return {@code true} if at least one element matches {@code predicate}; {@code false}
     *         otherwise (including when this query is empty)
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default boolean any(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        Iterator<T> iterator = iterator();
        while (iterator.hasNext()) {
            if (predicate.test(iterator.next())) {
                return true;
            }
        }
        return false;
    }


    /**
     * Determines whether all elements of this query satisfy {@code predicate}.
     *
     * <p>Evaluation stops as soon as an element fails {@code predicate}. If this query is empty,
     * returns {@code true}.</p>
     *
     * @param predicate the condition every element must satisfy
     * @return {@code true} if every element matches {@code predicate} or the query is empty;
     *         {@code false} if any element does not match
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default boolean all(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        Iterator<T> iterator = iterator();

        while (iterator.hasNext()) {
            if (!predicate.test(iterator.next())) return false;
        }

        return true;
    }


/**
     * Counts the total number of elements in this query.
     *
     * <p>This is a terminal operation that consumes the entire sequence.</p>
     *
     * @return the number of elements in this query
     */
    default int count() {
        int count = 0;
        Iterator<T> iterator = iterator();
        while (iterator.hasNext()) {
            iterator.next();
            count++;
        }
        return count;
    }

    /**
     * Returns distinct elements from this query by using default equality ({@link Object#equals})
     * and hash codes ({@link Object#hashCode}).
     *
     * <p>Evaluation is lazy: elements are tracked in a {@link HashSet} as the resulting query is
     * iterated, preserving first-seen encounter order.</p>
     *
     * @return a new lazy {@code Query} containing distinct elements in encounter order
     */
    default Query<T> distinct() {
        return () -> new AbstractIterator<>() {
            private final Iterator<T> source = iterator();
            private final Set<T> seen = new HashSet<>();

            @Override
            protected T computeNext() {
                while (source.hasNext()) {
                    T item = source.next();
                    if (seen.add(item)) {
                        return item;
                    }
                }
                return endOfData();
            }
        };
    }

    /**
     * Materializes all distinct elements of this query into a new {@link Set}.
     *
     * <p>Uses a {@link LinkedHashSet} so iteration order of the returned set matches the
     * first-seen encounter order in this query.</p>
     *
     * @return a {@link Set} containing all unique elements produced by iterating this query
     */
    default Set<T> toSet() {
        Set<T> result = new LinkedHashSet<>();
        for (T item : this) {
            result.add(item);
        }
        return result;
    }

    /**
     * Determines whether no elements of this query satisfy {@code predicate}.
     *
     * <p>Evaluation stops as soon as a matching element is found. If this query is empty,
     * returns {@code true}.</p>
     *
     * @param predicate the condition to test each element against
     * @return {@code true} if no element matches {@code predicate} or the query is empty;
     *         {@code false} if any element matches
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default boolean none(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        for (T item : this) {
            if (predicate.test(item)) return false;
        }

        return true;
    }

    /**
     * Determines whether this query contains no elements.
     *
     * @return {@code true} if this query is empty; {@code false} if it contains at least one element
     */
    default boolean none() {
        return !iterator().hasNext();
    }

    /**
     * Returns the only element of this query, and throws an exception if there is not exactly
     * one element in the sequence.
     *
     * @return the single element in this query
     * @throws NoSuchElementException if this query contains no elements
     * @throws IllegalStateException  if this query contains more than one element
     */
    default T single() {
        Iterator<T> iterator = iterator();
        if (!iterator.hasNext()) throw new NoSuchElementException("Sequence contains no elements");

        T singleItem = iterator.next();
        if (iterator.hasNext()) throw new IllegalStateException("Sequence contains more than one element");

        return singleItem;
    }

    /**
     * Returns the only element of this query that satisfies {@code predicate}, and throws an
     * exception if more than one such element exists or if no element matches.
     *
     * @param predicate the condition to match against elements
     * @return the single element matching {@code predicate}
     * @throws NullPointerException   if {@code predicate} is {@code null}
     * @throws NoSuchElementException if no element matches {@code predicate}
     * @throws IllegalStateException  if more than one element matches {@code predicate}
     */
    default T single(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        boolean found = false;
        T match = null;
        for (T item : this) {
            if (predicate.test(item)) {
                if (found) {
                    throw new IllegalStateException("Sequence contains more than one matching element");
                }
                match = item;
                found = true;
            }
        }
        if (!found) {
            throw new NoSuchElementException("Sequence contains no matching element");
        }
        return match;
    }

    /**
     * Concatenates this query with {@code second}, yielding all elements of this query followed
     * by all elements of {@code second}.
     *
     * <p>Evaluation is lazy: elements from {@code second} are consumed only after this query
     * is exhausted.</p>
     *
     * @param second the sequence to append to this query
     * @return a new lazy {@code Query} containing the concatenated elements of both sequences
     * @throws NullPointerException if {@code second} is {@code null}
     */
    default Query<T> concat(Iterable<? extends T> second) {
        Objects.requireNonNull(second, "second");

        return () -> new AbstractIterator<T>() {
            private final Iterator<T> firstIterator = iterator();
            private final Iterator<? extends T> secondIterator = second.iterator();

            @Override
            protected T computeNext() {
                if (firstIterator.hasNext()) return firstIterator.next();
                if (secondIterator.hasNext()) return secondIterator.next();

                return endOfData();
            }
        };
    }

    /**
     * Returns the only element of this query wrapped in an {@link Optional}, or
     * {@link Optional#empty()} if the query contains no elements.
     *
     * <p>Uses {@link Optional#ofNullable(Object)} so a {@code null} single element produces an
     * empty {@code Optional} rather than throwing {@link NullPointerException}.</p>
     *
     * @return an {@link Optional} describing the single element, or {@link Optional#empty()} if empty
     * @throws IllegalStateException if this query contains more than one element
     */
    default Optional<T> singleOrDefault() {
        try {
            return Optional.ofNullable(single());
        } catch (NoSuchElementException e) {
            return Optional.empty();
        }
    }

    /**
     * Returns the only element of this query that satisfies {@code predicate} wrapped in an
     * {@link Optional}, or {@link Optional#empty()} if no element matches.
     *
     * <p>Uses {@link Optional#ofNullable(Object)} so a {@code null} matching element produces an
     * empty {@code Optional} rather than throwing {@link NullPointerException}.</p>
     *
     * @param predicate the condition to match against elements
     * @return an {@link Optional} describing the single matching element, or {@link Optional#empty()}
     *         if none match
     * @throws NullPointerException  if {@code predicate} is {@code null}
     * @throws IllegalStateException if more than one element matches {@code predicate}
     */
    default Optional<T> singleOrDefault(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        try {
            return Optional.ofNullable(single(predicate));
        } catch (NoSuchElementException e) {
            return Optional.empty();
        }
    }

    /**
     * Returns the only element of this query if present, or {@code defaultValue} if the query
     * contains no elements.
     *
     * @param defaultValue the value to return when this query is empty; may be {@code null}
     * @return the single element if present, otherwise {@code defaultValue}
     * @throws IllegalStateException if this query contains more than one element
     */
    default T singleOrDefault(T defaultValue) {
        try {
            return single();
        } catch (NoSuchElementException e) {
            return defaultValue;
        }
    }

    /**
     * Returns the only element of this query that satisfies {@code predicate}, or
     * {@code defaultValue} if no element matches.
     *
     * @param predicate    the condition to match against elements
     * @param defaultValue the value to return when no element matches; may be {@code null}
     * @return the single matching element if found, otherwise {@code defaultValue}
     * @throws NullPointerException  if {@code predicate} is {@code null}
     * @throws IllegalStateException if more than one element matches {@code predicate}
     */
    default T singleOrDefault(Predicate<? super T> predicate, T defaultValue) {
        Objects.requireNonNull(predicate, "predicate");
        try {
            return single(predicate);
        } catch (NoSuchElementException e) {
            return defaultValue;
        }
    }

    /**
     * Bypasses leading elements in this query as long as {@code predicate} returns {@code true},
     * and then yields all remaining elements.
     *
     * <p>Evaluation is lazy: once an element fails {@code predicate}, that element and all
     * subsequent elements are yielded without further predicate checks.</p>
     *
     * @param predicate the condition tested against leading elements
     * @return a new lazy {@code Query} starting at the first element that fails {@code predicate}
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default Query<T> skipWhile(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return () -> new AbstractIterator<T>() {
            private final Iterator<T> source = iterator();
            private boolean skipping = true;

            @Override
            protected T computeNext() {
                while (source.hasNext()) {
                    T item = source.next();
                    if (skipping) {
                        if (!predicate.test(item)) {
                            skipping = false;
                            return item;
                        }
                    } else {
                        return item;
                    }
                }
                return endOfData();
            }
        };
    }

    /**
     * Yields leading elements from this query as long as {@code predicate} returns {@code true},
     * stopping as soon as an element fails the condition.
     *
     * <p>Evaluation is lazy and short-circuiting: no further elements are pulled from the source
     * once {@code predicate} returns {@code false}.</p>
     *
     * @param predicate the condition tested against each element
     * @return a new lazy {@code Query} containing the contiguous prefix of matching elements
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    default Query<T> takeWhile(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");

        return () -> new AbstractIterator<T>() {
            private final Iterator<T> source = iterator();
            private boolean done = false;

            @Override
            protected T computeNext() {
                if (done || !source.hasNext()) return endOfData();

                T item = source.next();
                if (!predicate.test(item)) {
                    done = true;
                    return endOfData();
                }
                return item;
            }
        };
    }

    /**
     * Returns the element at the specified zero-based {@code index} in this query.
     *
     * <p>Short-circuits once the target index is reached.</p>
     *
     * @param index the zero-based index of the element to retrieve
     * @return the element at {@code index}
     * @throws IndexOutOfBoundsException if {@code index} is negative or greater than or equal to
     *                                   the number of elements in this query
     */
    default T elementAt(int index) {
        if (index < 0) {
            throw new IndexOutOfBoundsException("Index must be non-negative: " + index);
        }
        Iterator<T> it = iterator();
        int current = 0;
        while (it.hasNext()) {
            T item = it.next();
            if (current == index) {
                return item;
            }
            current++;
        }
        throw new IndexOutOfBoundsException("Index out of range: " + index);
    }

    /**
     * Returns the element at the specified zero-based {@code index} in this query, or
     * {@code defaultValue} if {@code index} is out of range.
     *
     * <p>Short-circuits once the target index is reached.</p>
     *
     * @param index        the zero-based index of the element to retrieve
     * @param defaultValue the value to return when {@code index} is negative or out of bounds;
     *                     may be {@code null}
     * @return the element at {@code index} if within bounds, otherwise {@code defaultValue}
     */
    default T elementAtOrDefault(int index, T defaultValue) {
        if (index < 0) {
            return defaultValue;
        }
        Iterator<T> it = iterator();
        int current = 0;
        while (it.hasNext()) {
            T item = it.next();
            if (current == index) {
                return item;
            }
            current++;
        }
        return defaultValue;
    }
}

final class OrderedQuery<T> implements Query<T> {
    private final Iterable<T> source;
    private final Comparator<? super T> comparator;

    OrderedQuery(Iterable<T> source, Comparator<? super T> comparator) {
        this.source = Objects.requireNonNull(source, "source");
        this.comparator = Objects.requireNonNull(comparator, "comparator");
    }

    static <T> Query<T> thenBy(Query<T> query, Comparator<? super T> nextComparator) {
        if (!(query instanceof OrderedQuery<?>)) {
            throw new IllegalStateException("thenBy requires a query ordered by orderBy");
        }

        @SuppressWarnings("unchecked")
        OrderedQuery<T> orderedQuery = (OrderedQuery<T>) query;
        return orderedQuery.append(nextComparator);
    }

    private OrderedQuery<T> append(Comparator<? super T> nextComparator) {
        Comparator<T> combined = (first, second) -> {
            int result = comparator.compare(first, second);
            return result != 0 ? result : nextComparator.compare(first, second);
        };
        return new OrderedQuery<>(source, combined);
    }

    @Override
    public Iterator<T> iterator() {
        return new SortedIterable<>(source, comparator).iterator();
    }
}