import java.io.IOException;
import java.io.File;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class Benchmark
{
    private static class Configuration
    {
        final int loadPercent;
        final HashPolicy.Function hash;
        final HashPolicy.Probing probing;

        Configuration(int loadPercent, HashPolicy.Function hash, HashPolicy.Probing probing)
        {
            this.loadPercent = loadPercent;
            this.hash = hash;
            this.probing = probing;
        }
    }

    private static class Result implements Comparable<Result>
    {
        long collisions;
        long indexingNanos;
        long totalSearchNanos;
        long minSearchNanos = Long.MAX_VALUE;
        long maxSearchNanos;
        int documentCount;
        int termCount;
        int queryHits;
        long documentMatches;

        @Override
        public int compareTo(Result other)
        {
            return Long.compare(indexingNanos, other.indexingNanos);
        }
    }

    private static Result measure(File corpus, Set<String> stopWords, List<String> queries,
                                  Configuration configuration) throws IOException
    {
        HashPolicy policy = new HashPolicy(configuration.loadPercent, configuration.hash,
                configuration.probing);
        Result result = new Result();
        long startNanos = System.nanoTime();
        InvertedIndex index = InvertedIndex.build(corpus, stopWords, policy);
        result.indexingNanos = System.nanoTime() - startNanos;
        result.collisions = policy.collisions;

        long warmupMatches = 0;
        for (int i = 0; i < queries.size(); i++)
        {
            String query = queries.get(i);
            InvertedIndex.Postings postings = index.get(query);
            if (postings != null)
            {
                warmupMatches += postings.size();
            }
        }

        for (int i = 0; i < queries.size(); i++)
        {
            String query = queries.get(i);
            long searchStartNanos = System.nanoTime();
            InvertedIndex.Postings postings = index.get(query);
            long searchNanos = System.nanoTime() - searchStartNanos;

            result.totalSearchNanos += searchNanos;
            result.minSearchNanos = Math.min(result.minSearchNanos, searchNanos);
            result.maxSearchNanos = Math.max(result.maxSearchNanos, searchNanos);
            if (postings != null)
            {
                result.queryHits++;
                result.documentMatches += postings.size();
            }
        }

        if (result.documentMatches != warmupMatches)
        {
            throw new IllegalStateException("Inconsistent query pass.");
        }
        result.documentCount = index.documentCount();
        result.termCount = index.size();
        return result;
    }

    private static List<Configuration> buildConfigurations()
    {
        int[] loadPercentages =
        {
            50, 80
        };
        List<Configuration> configurations = new ArrayList<>();
        HashPolicy.Function[] functions = HashPolicy.Function.values();
        HashPolicy.Probing[] methods = HashPolicy.Probing.values();
        for (int loadIndex = 0; loadIndex < loadPercentages.length; loadIndex++)
        {
            for (int hashIndex = 0; hashIndex < functions.length; hashIndex++)
            {
                for (int probeIndex = 0; probeIndex < methods.length; probeIndex++)
                {
                    configurations.add(new Configuration(loadPercentages[loadIndex],
                            functions[hashIndex], methods[probeIndex]));
                }
            }
        }
        return configurations;
    }

    private static void printResults(List<Configuration> configurations, Result[][] runs,
                                     int queryCount)
    {
        System.out.println("load_pct,hash,probing,collisions,index_ms,avg_ns,min_ns,max_ns,"
                + "documents,terms,queries,hits,matches");
        for (int configIndex = 0; configIndex < configurations.size(); configIndex++)
        {
            Configuration configuration = configurations.get(configIndex);
            Result[] trials = runs[configIndex];
            Arrays.sort(trials);

            // Use the middle run for all the numbers in this row.
            Result medianRun = trials[1];
            System.out.printf(Locale.ENGLISH, "%d,%s,%s,%d,%.3f,%.1f,%d,%d,%d,%d,%d,%d,%d%n",
                    configuration.loadPercent, configuration.hash, configuration.probing,
                    medianRun.collisions, medianRun.indexingNanos / 1e6,
                    (double) medianRun.totalSearchNanos / queryCount,
                    medianRun.minSearchNanos, medianRun.maxSearchNanos,
                    medianRun.documentCount, medianRun.termCount, queryCount,
                    medianRun.queryHits, medianRun.documentMatches);
        }
    }

    public static void run(File root) throws IOException
    {
        File corpus = new File(root, "bbc");
        Set<String> stopWords = InvertedIndex.readStopWords(new File(root, "stop_words_en.txt"));
        List<String> queries = new ArrayList<>();
        Scanner input = new Scanner(new File(root, "1000.txt"), "UTF-8");
        try
        {
            while (input.hasNextLine())
            {
                String query = input.nextLine().trim();
                if (!query.isEmpty())
                {
                    queries.add(query);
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
        if (queries.isEmpty())
        {
            throw new IOException("The query list is empty.");
        }

        List<Configuration> configurations = buildConfigurations();
        Result[][] runs = new Result[configurations.size()][3];
        Result baseline = null;
        for (int round = 0; round < 3; round++)
        {
            for (int offset = 0; offset < configurations.size(); offset++)
            {
                int configIndex = (offset + round * 3) % configurations.size();
                Configuration configuration = configurations.get(configIndex);
                Result result = measure(corpus, stopWords, queries, configuration);

                if (baseline == null)
                {
                    baseline = result;
                }
                if (result.documentCount != baseline.documentCount
                        || result.termCount != baseline.termCount
                        || result.queryHits != baseline.queryHits
                        || result.documentMatches != baseline.documentMatches)
                {
                    throw new IllegalStateException("Configurations returned different results.");
                }

                runs[configIndex][round] = result;
                System.err.printf(Locale.ENGLISH, "Round %d: %d%% %s/%s %.1f ms%n",
                        round + 1, configuration.loadPercent, configuration.hash,
                        configuration.probing, result.indexingNanos / 1e6);
            }
        }
        printResults(configurations, runs, queries.size());
    }
}
