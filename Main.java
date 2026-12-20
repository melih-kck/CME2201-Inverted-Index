import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Scanner;
import java.util.Set;

public class Main
{
    private static class Hit implements Comparable<Hit>
    {
        final String document;
        final int frequency;

        Hit(String document, int frequency)
        {
            this.document = document;
            this.frequency = frequency;
        }

        @Override
        public int compareTo(Hit other)
        {
            if (frequency == other.frequency)
            {
                return document.compareTo(other.document);
            }
            return Integer.compare(other.frequency, frequency);
        }
    }

    private static void printResult(InvertedIndex.Postings found)
    {
        if (found == null)
        {
            System.out.println("Not found!");
            return;
        }

        System.out.printf("%d document%s found%n", found.size(), found.size() == 1 ? "" : "s");
        Hit[] hits = new Hit[found.size()];
        Iterator<String> documents = found.getDocumentIterator();
        int i = 0;
        while (documents.hasNext())
        {
            String document = documents.next();
            hits[i] = new Hit(document, found.frequency(document));
            i++;
        }
        Arrays.sort(hits);
        for (int hitIndex = 0; hitIndex < hits.length; hitIndex++)
        {
            Hit hit = hits[hitIndex];
            System.out.println(hit.frequency + "-" + hit.document);
        }
    }

    private static void search(File root) throws IOException
    {
        HashPolicy policy = new HashPolicy(50, HashPolicy.Function.PAF, HashPolicy.Probing.DH);
        Set<String> stopWords = InvertedIndex.readStopWords(new File(root, "stop_words_en.txt"));
        InvertedIndex index = InvertedIndex.build(new File(root, "bbc"), stopWords, policy);

        System.out.printf("Indexed %d documents and %d terms.%n", index.documentCount(), index.size());
        System.out.println("Commands: get WORD | remove WORD | quit");
        Scanner input = new Scanner(System.in);
        while (true)
        {
            System.out.print("> ");
            System.out.flush();
            if (!input.hasNextLine())
            {
                return;
            }
            String line = input.nextLine().trim();
            if (line.equalsIgnoreCase("quit"))
            {
                return;
            }
            String[] commandParts = line.split("\\s+");
            if (commandParts.length == 2 && commandParts[0].equalsIgnoreCase("remove"))
            {
                System.out.println(index.remove(commandParts[1]) ? "Removed." : "Not found!");
            }
            else if (commandParts.length == 2 && commandParts[0].equalsIgnoreCase("get"))
            {
                printResult(index.get(commandParts[1]));
            }
            else if (commandParts.length == 1 && !commandParts[0].isEmpty())
            {
                printResult(index.get(commandParts[0]));
            }
            else
            {
                System.out.println("Use get WORD, remove WORD, or quit.");
            }
        }
    }

    public static void main(String[] args)
    {
        if (args.length != 2 || !(args[0].equals("search") || args[0].equals("benchmark")))
        {
            System.err.println("Usage: java Main <search|benchmark> <assignment-data-folder>");
            System.exit(2);
        }

        try
        {
            File root = new File(args[1]);
            if (args[0].equals("benchmark"))
            {
                Benchmark.run(root);
            }
            else
            {
                search(root);
            }
        }
        catch (IOException exception)
        {
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }
}
