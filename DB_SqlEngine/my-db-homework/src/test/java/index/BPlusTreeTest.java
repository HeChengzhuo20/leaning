package index;

import edu.sustech.cs307.index.BPlusTree;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class BPlusTreeTest {

    private static final int ORDER = 4;

    private BPlusTree<Integer, String> newTree() {
        return new BPlusTree<>(ORDER, Integer::compareTo);
    }

    @Nested
    @DisplayName("Insert & Search")
    class InsertAndSearch {

        @Test
        @DisplayName("empty tree search returns null")
        void testEmptyTree() {
            var tree = newTree();
            assertThat(tree.search(1)).isNull();
            assertThat(tree.size()).isEqualTo(0);
        }

        @Test
        @DisplayName("single insert then search")
        void testSingleInsert() {
            var tree = newTree();
            tree.insert(1, "one");
            assertThat(tree.search(1)).isEqualTo("one");
            assertThat(tree.search(2)).isNull();
            assertThat(tree.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("insert updates existing key")
        void testInsertUpdate() {
            var tree = newTree();
            tree.insert(1, "one");
            tree.insert(1, "uno");
            assertThat(tree.search(1)).isEqualTo("uno");
            assertThat(tree.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("multiple inserts without split")
        void testMultipleInsertsNoSplit() {
            var tree = newTree();
            for (int i = 1; i <= ORDER; i++) {
                tree.insert(i, "v" + i);
            }
            for (int i = 1; i <= ORDER; i++) {
                assertThat(tree.search(i)).isEqualTo("v" + i);
            }
            assertThat(tree.size()).isEqualTo(ORDER);
        }

        @Test
        @DisplayName("insert causes leaf split")
        void testInsertCausesSplit() {
            var tree = newTree();
            for (int i = 1; i <= ORDER + 1; i++) {
                tree.insert(i, "v" + i);
            }
            for (int i = 1; i <= ORDER + 1; i++) {
                assertThat(tree.search(i)).isEqualTo("v" + i);
            }
            assertThat(tree.size()).isEqualTo(ORDER + 1);
        }

        @Test
        @DisplayName("insert causes multi-level split")
        void testInsertCausesMultiLevelSplit() {
            var tree = newTree();
            for (int i = 1; i <= 50; i++) {
                tree.insert(i, "v" + i);
            }
            for (int i = 1; i <= 50; i++) {
                assertThat(tree.search(i)).isEqualTo("v" + i);
            }
            assertThat(tree.size()).isEqualTo(50);
        }
    }

    @Nested
    @DisplayName("Delete")
    class Delete {

        @Test
        @DisplayName("delete from leaf without underflow")
        void testDeleteLeaf() {
            var tree = newTree();
            tree.insert(1, "one");
            tree.insert(2, "two");
            assertThat(tree.delete(1)).isTrue();
            assertThat(tree.search(1)).isNull();
            assertThat(tree.search(2)).isEqualTo("two");
            assertThat(tree.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("delete non-existent key returns false")
        void testDeleteNonExistent() {
            var tree = newTree();
            tree.insert(1, "one");
            assertThat(tree.delete(99)).isFalse();
            assertThat(tree.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("delete causes borrow from left sibling")
        void testDeleteCausesBorrowLeft() {
            var tree = newTree();
            // Fill a leaf to max, force split, then delete to trigger borrow
            for (int i = 1; i <= ORDER + 2; i++) {
                tree.insert(i, "v" + i);
            }
            // Delete one entry; the tree should handle it
            assertThat(tree.delete(1)).isTrue();
            assertThat(tree.search(1)).isNull();
            for (int i = 2; i <= ORDER + 2; i++) {
                assertThat(tree.search(i)).isEqualTo("v" + i);
            }
        }

        @Test
        @DisplayName("delete causes merge")
        void testDeleteCausesMerge() {
            var tree = newTree();
            // Insert enough to create structure, then delete most
            for (int i = 1; i <= 10; i++) {
                tree.insert(i, "v" + i);
            }
            for (int i = 1; i <= 8; i++) {
                assertThat(tree.delete(i)).isTrue();
            }
            assertThat(tree.search(9)).isEqualTo("v9");
            assertThat(tree.search(10)).isEqualTo("v10");
            assertThat(tree.size()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Range Search")
    class RangeSearch {

        @Test
        @DisplayName("closed range")
        void testRangeClosed() {
            var tree = newTree();
            for (int i = 1; i <= 10; i++) tree.insert(i, "v" + i);

            var results = tree.rangeSearch(3, 7, true, true);
            List<Integer> keys = results.stream().map(Map.Entry::getKey).toList();
            assertThat(keys).containsExactly(3, 4, 5, 6, 7);
        }

        @Test
        @DisplayName("open range")
        void testRangeOpen() {
            var tree = newTree();
            for (int i = 1; i <= 10; i++) tree.insert(i, "v" + i);

            var results = tree.rangeSearch(3, 7, false, false);
            List<Integer> keys = results.stream().map(Map.Entry::getKey).toList();
            assertThat(keys).containsExactly(4, 5, 6);
        }
    }

    @Nested
    @DisplayName("Entry Iterator")
    class EntryIterator {

        @Test
        @DisplayName("iterates all entries in sorted order")
        void testEntryIterator() {
            var tree = newTree();
            // Insert out of order
            tree.insert(5, "five");
            tree.insert(2, "two");
            tree.insert(8, "eight");
            tree.insert(1, "one");

            List<String> values = new ArrayList<>();
            var it = tree.entryIterator();
            while (it.hasNext()) {
                values.add(it.next().getValue());
            }
            assertThat(values).containsExactly("one", "two", "five", "eight");
        }

        @Test
        @DisplayName("empty tree iterator has no elements")
        void testEmptyIterator() {
            var tree = newTree();
            assertThat(tree.entryIterator().hasNext()).isFalse();
        }
    }

    @Nested
    @DisplayName("Print")
    class Print {

        @Test
        @DisplayName("print output contains level markers")
        void testPrint() {
            var tree = newTree();
            for (int i = 1; i <= 10; i++) tree.insert(i, "v" + i);
            String out = tree.print();
            assertThat(out).contains("Level 0");
        }

        @Test
        @DisplayName("empty tree print")
        void testPrintEmpty() {
            var tree = newTree();
            assertThat(tree.print()).contains("empty");
        }
    }

    @Test
    @DisplayName("large scale insert and search")
    void testLargeScale() {
        var tree = new BPlusTree<>(50, Integer::compareTo);
        for (int i = 1; i <= 1000; i++) {
            tree.insert(i, "value_" + i);
        }
        assertThat(tree.size()).isEqualTo(1000);
        assertThat(tree.search(500)).isEqualTo("value_500");
        assertThat(tree.search(1)).isEqualTo("value_1");
        assertThat(tree.search(1000)).isEqualTo("value_1000");

        // Range search
        var range = tree.rangeSearch(100, 200, true, true);
        assertThat(range).hasSize(101);
    }
}
