import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Scanner;
import java.util.Set;

public class InvertedIndex
{
    // Separators from delimiters.txt.
    private static final String DELIMITERS =
            "[-+= \r\n 1234567890’'\"(){}<>\\[\\]:,‒–—―…!.«»-‐?"
            + "‘’“”;/⁄␠·&@*\\•^¤¢$€£¥₩₪†‡°¡"
            + "¿¬#№%‰‱¶′§~¨_|¦⁂☞∴‽※]";

    public static class Postings
    {
        private final StringTable<Integer> documents;

        Postings(HashPolicy policy)
        {
            documents = new HashTable<>(policy, 5);
        }

        void add(String document)
        {
            Integer count = documents.getValue(document);
            documents.add(document, count == null ? 1 : count + 1);
        }

        public int size()
        {
            return documents.size();
        }

        public int frequency(String document)
        {
            Integer count = documents.getValue(document);
            return count == null ? 0 : count;
        }

        public Iterator<String> getDocumentIterator()
        {
            return documents.getKeyIterator();
        }
    }

    private final HashPolicy policy;
    private final StringTable<Postings> words;
    private int documentCount;

    public InvertedIndex(HashPolicy policy)
    {
        this.policy = policy;
        words = new HashTable<>(policy, 17);
    }

    public void put(String word, String document)
    {
        String key = word.toLowerCase(Locale.ENGLISH);
        Postings postings = words.getValue(key);
        if (postings == null)
        {
            postings = new Postings(policy);
            words.add(key, postings);
        }
        postings.add(document);
    }

    public Postings get(String word)
    {
        return words.getValue(word.toLowerCase(Locale.ENGLISH));
    }

    public boolean remove(String word)
    {
        return words.remove(word.toLowerCase(Locale.ENGLISH));
    }

    public int size()
    {
        return words.size();
    }

    public int documentCount()
    {
        return documentCount;
    }

    public void indexText(String text, String document, Set<String> stopWords)
    {
        String[] words = text.toLowerCase(Locale.ENGLISH).split(DELIMITERS);
        for (int i = 0; i < words.length; i++)
        {
            String word = words[i];
            if (!word.isEmpty() && !stopWords.contains(word))
            {
                put(word, document);
            }
        }
    }

    public static Set<String> readStopWords(File file) throws IOException
    {
        Set<String> stopWords = new HashSet<>();
        Scanner input = new Scanner(file, "UTF-8");
        try
        {
            while (input.hasNextLine())
            {
                String word = input.nextLine().trim().toLowerCase(Locale.ENGLISH);
                if (!word.isEmpty())
                {
                    stopWords.add(word);
                }
            }
            if (input.ioException() != null)
            {
                throw input.ioException();
            }
        }
        finally
        {
            input.close();
        }
        return stopWords;
    }

    private void indexDirectory(File directory, String prefix, Set<String> stopWords)
            throws IOException
    {
        File[] files = directory.listFiles();
        if (files == null)
        {
            throw new IOException("Cannot read directory: " + directory);
        }
        Arrays.sort(files);
        for (int fileIndex = 0; fileIndex < files.length; fileIndex++)
        {
            File file = files[fileIndex];
            String document = prefix + file.getName();
            if (file.isDirectory())
            {
                if (file.equals(file.getCanonicalFile()))
                {
                    indexDirectory(file, document + "/", stopWords);
                }
            }
            else if (file.isFile() && file.getName().endsWith(".txt"))
            {
                Scanner input = new Scanner(file, "UTF-8");
                try
                {
                    while (input.hasNextLine())
                    {
                        indexText(input.nextLine(), document, stopWords);
                    }
                    if (input.ioException() != null)
                    {
                        throw input.ioException();
                    }
                }
                finally
                {
                    input.close();
                }
                documentCount++;
            }
        }
    }

    public static InvertedIndex build(File corpus, Set<String> stopWords, HashPolicy policy)
            throws IOException
    {
        if (!corpus.isDirectory())
        {
            throw new IOException("Missing corpus directory: " + corpus);
        }
        InvertedIndex index = new InvertedIndex(policy);
        index.indexDirectory(corpus.getCanonicalFile(), "", stopWords);
        if (index.documentCount == 0)
        {
            throw new IOException("No .txt documents in " + corpus);
        }
        return index;
    }
}
