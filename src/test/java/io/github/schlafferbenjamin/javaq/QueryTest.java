package io.github.schlafferbenjamin.javaq;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class QueryCoreOperatorsTest {

    @Test
    void testSelectManyFlattensAndSkipsEmptyInnerIterables() {
        List<String> flattened = JQ.<List<String>>of(
                        List.of("a", "b"),
                        List.of(),
                        List.of("c"),
                        List.of("d", "e")
                )
                .selectMany(list -> list)
                .toList();

        assertEquals(List.of("a", "b", "c", "d", "e"), flattened);
    }

    @Test
    void testSelectManyEmptyAndNullGuards() {
        assertEquals(List.of(), JQ.<List<Integer>>of().selectMany(list -> list).toList());
        assertThrows(NullPointerException.class, () -> JQ.of(List.of(1)).selectMany(null));
        assertThrows(NullPointerException.class, () ->
                JQ.of(1, 2).selectMany(x -> null).toList()
        );
    }

    @Test
    void testCount() {
        assertEquals(0, JQ.of().count());
        assertEquals(4, JQ.of(10, 20, 30, 40).count());
        assertEquals(2, JQ.of(1, 2, 3, 4, 5).where(n -> n % 2 == 0).count());
    }

    @Test
    void testDistinctPreservesFirstSeenOrderAndHandlesEmpty() {
        List<Integer> distinctItems = JQ.of(3, 1, 2, 3, 2, 4, 1)
                .distinct()
                .toList();

        assertEquals(List.of(3, 1, 2, 4), distinctItems);
        assertEquals(List.of(), JQ.<Integer>of().distinct().toList());
    }

    void testToSetPreservesEncounterOrderAndDeduplicates() {
        Set<String> result = JQ.of("b", "a", "b", "c", "a")
                .toSet();

        assertEquals(Set.of("a", "b", "c"), result);
        assertEquals(List.of("b", "a", "c"), List.copyOf(result));
        assertTrue(JQ.of().toSet().isEmpty());
    }

    @Test
    void testFromOf() {
        List<Integer> ints = List.of(1, 2, 3, 4);

        int amount = JQ.fromof(ints, 4,2,3,4,2)
        .where(x -> x > 3)
        .orderBy(x -> x)
        .distinct()
        .count();

        System.out.println(amount);

        assertEquals(amount, 1);
    }

    @Test
    void testThenByAddsSecondarySortKeys() {
        record Row(String group, int age, String name) {}

        List<Row> rows = List.of(
                new Row("B", 1, "B1"),
                new Row("A", 2, "A2"),
                new Row("A", 1, "A1a"),
                new Row("A", 1, "A1z"),
                new Row("B", 0, "B0")
        );

        List<Row> result = JQ.from(rows)
                .orderBy(Row::group)
                .thenBy(Row::age)
                .thenBy(Comparator.comparing(Row::name).reversed())
                .toList();

        assertEquals(List.of(
                new Row("A", 1, "A1z"),
                new Row("A", 1, "A1a"),
                new Row("A", 2, "A2"),
                new Row("B", 0, "B0"),
                new Row("B", 1, "B1")
        ), result);

        System.out.println(result);
    }

    @Test
    void testThenByRequiresPriorOrdering() {
        assertThrows(IllegalStateException.class, () -> JQ.of(2, 1).thenBy(x -> x));
    }
}