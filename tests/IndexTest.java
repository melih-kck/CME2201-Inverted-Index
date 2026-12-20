import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class IndexTest {
    static Stream<HashPolicy> policies() {
        var cases = Stream.<HashPolicy>builder();
        for (int load : new int[]{50, 80}) {
            for (var function : HashPolicy.Function.values()) {
                for (var probing : HashPolicy.Probing.values()) {
                    cases.add(new HashPolicy(load, function, probing));
                }
            }
        }
        return cases.build();
    }

    @ParameterizedTest
    @MethodSource("policies")
    void growthAndRehashPreserveOnlyLiveEntries(HashPolicy policy) {
        var table = new HashTable<Integer>(policy, 3);
        for (int i = 0; i < 100; i++) table.add("term" + i, i);
        for (int i = 0; i < 100; i += 2) assertTrue(table.remove("term" + i));
        table.resize(211);
        assertEquals(50, table.size());
        for (int i = 0; i < 100; i++) {
            assertEquals(i % 2 == 0 ? null : Integer.valueOf(i), table.getValue("term" + i));
        }
    }

    @ParameterizedTest
    @MethodSource("policies")
    void deletingFirstCollisionDoesNotBreakLookupOrDuplicateKeys(HashPolicy policy) {
        var table = new HashTable<Integer>(policy, 11);
        String first = "a";
        String other = "l";
        assertEquals(policy.hashMod(first, 11), policy.hashMod(other, 11));
        table.add(first, 1);
        table.add(other, 2);
        assertTrue(table.remove(first));
        assertEquals(2, table.getValue(other));
        table.add(other, 3);
        assertEquals(1, table.size());
        assertEquals(3, table.getValue(other));
        table.add(first, 4);
        assertEquals(2, table.size());
        assertEquals(4, table.getValue(first));
        assertEquals(3, table.getValue(other));
    }

    private HashPolicy policy() {
        return new HashPolicy(50, HashPolicy.Function.PAF, HashPolicy.Probing.DH);
    }

    @Test
    void emptyCorpusIsRejected(@TempDir Path empty) {
        assertThrows(IOException.class, () -> InvertedIndex.build(empty.toFile(), Set.of(), policy()));
    }

    @Test
    void punctuationAndCaseAreNormalizedBeforeFiltering() {
        var index = new InvertedIndex(policy());
        index.indexText("The GRAPH,graph! the", "one", Set.of("the"));
        index.indexText("Graph", "two", Set.of("the"));
        assertEquals(1, index.size());
        assertNull(index.get("the"));
        var hits = index.get("graph");
        assertEquals(2, hits.size());
        assertEquals(2, hits.frequency("one"));
        assertEquals(1, hits.frequency("two"));
        assertEquals(0, hits.frequency("missing"));
        assertTrue(index.remove("graph"));
        assertFalse(index.remove("graph"));
        assertNull(index.get("graph"));
    }
}
