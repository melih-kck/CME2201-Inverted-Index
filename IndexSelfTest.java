import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class IndexSelfTest
{
    private static void check(boolean condition, String message)
    {
        if (!condition)
        {
            throw new IllegalStateException(message);
        }
    }

    private static void checkPolicy(HashPolicy policy)
    {
        int expectedHash = policy.function == HashPolicy.Function.SSF ? 22 : 3318;
        check(policy.hashMod("CaR", 10007) == expectedHash, "car hash");

        StringTable<Integer> table = new HashTable<>(policy, 3);
        for (int i = 0; i < 80; i++)
        {
            table.add("k" + i, i);
        }
        for (int i = 0; i < 80; i += 2)
        {
            check(table.remove("k" + i), "remove after growth");
        }

        table.resize(199);
        for (int i = 0; i < 80; i++)
        {
            Integer storedValue = table.getValue("k" + i);
            if (i % 2 == 0)
            {
                check(storedValue == null, "deleted key after rehash");
            }
            else
            {
                check(storedValue != null && storedValue == i, "retained value after rehash");
            }
        }

        // A new key should still fit when every slot is marked as deleted.
        StringTable<Integer> deletedTable = new HashTable<>(policy, 5);
        String[] keys =
        {
            "a", "b", "c", "d", "e"
        };
        for (int i = 0; i < keys.length; i++)
        {
            String key = keys[i];
            deletedTable.add(key, 1);
            check(deletedTable.remove(key), "delete key");
        }
        check(deletedTable.getValue("new") == null, "lookup after all slots were deleted");
        deletedTable.add("new", 2);
        check(deletedTable.getValue("new") == 2, "reuse removed slot");

        StringTable<Integer> chain = new HashTable<>(policy, 11);
        chain.add("a", 1);
        chain.add("l", 2);
        chain.remove("a");
        chain.add("l", 3);
        Iterator<String> keysInChain = chain.getKeyIterator();
        check(chain.size() == 1 && chain.getValue("l") == 3, "update after removed slot");
        check(keysInChain.hasNext() && keysInChain.next().equals("l"), "iterate over live key");
        check(!keysInChain.hasNext(), "iterator exhausted");

        InvertedIndex index = new InvertedIndex(policy);
        index.put("Cat", "business/001.txt");
        index.put("CAT", "business/001.txt");
        index.put("cat", "tech/001.txt");
        index.put("act", "tech/002.txt");

        InvertedIndex.Postings cat = index.get("cAt");
        check(cat.size() == 2, "document count");
        check(cat.frequency("business/001.txt") == 2, "business document frequency");
        check(cat.frequency("tech/001.txt") == 1, "tech document frequency");
        check(index.remove("CAT"), "remove term");
        check(index.get("cat") == null, "lookup after removal");
        check(!index.remove("cat"), "remove missing term");
        check(index.get("act").frequency("tech/002.txt") == 1, "probe chain after removal");
        index.put("cat", "sport/001.txt");
        check(index.get("cat").size() == 1 && index.size() == 2, "reinsert term");
    }

    private static void checkStopWords()
    {
        HashPolicy policy = new HashPolicy(50, HashPolicy.Function.PAF, HashPolicy.Probing.DH);
        InvertedIndex index = new InvertedIndex(policy);
        Set<String> stopWords = new HashSet<>();
        stopWords.add("don't");
        stopWords.add("t");
        stopWords.add("the");
        String document = "sample.txt";
        index.indexText("don't DON’T ‘Don’ the O’Neil,cat123dog!!", document, stopWords);

        check(index.get("don").frequency(document) == 3, "split straight and curly apostrophes");
        check(index.get("t") == null && index.get("the") == null, "filter after splitting");
        check(index.get("o").frequency(document) == 1 && index.get("neil").frequency(document) == 1,
                "split the name");
        check(index.get("cat").frequency(document) == 1 && index.get("dog").frequency(document) == 1,
                "split punctuation and digits");
        check(index.size() == 5, "skip empty pieces");
    }

    public static void main(String[] args)
    {
        checkStopWords();

        int[] loadPercentages =
        {
            50, 80
        };
        HashPolicy.Function[] functions = HashPolicy.Function.values();
        HashPolicy.Probing[] methods = HashPolicy.Probing.values();
        for (int loadIndex = 0; loadIndex < loadPercentages.length; loadIndex++)
        {
            for (int hashIndex = 0; hashIndex < functions.length; hashIndex++)
            {
                for (int probeIndex = 0; probeIndex < methods.length; probeIndex++)
                {
                    checkPolicy(new HashPolicy(loadPercentages[loadIndex],
                            functions[hashIndex], methods[probeIndex]));
                }
            }
        }
        System.out.println("All eight configurations passed.");
    }
}
