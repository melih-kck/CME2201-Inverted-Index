# Inverted Index

Search a collection of text files from the terminal. A custom hash table maps each word to a second table that counts its occurrences in each document.

## Run

```bash
javac -encoding UTF-8 *.java
java Main search data
```

Try this query with the two sample documents included in the repository.

```text
> get graph
2 documents found
2-graphs.txt
1-mazes.txt
```

The number before each file name is the term frequency. Results are sorted by frequency, then by file name. Try `remove graph` and repeat the search to see how the in-memory index changes. Type `quit` to exit.

## Compare hash tables

```bash
java IndexSelfTest
java Main benchmark data
```

The benchmark compares eight combinations of hash function (SSF or PAF), collision handling (linear probing or double hashing), and load threshold (50% or 80%). It checks that the configurations return consistent results and reports collisions and timings.

The bundled data is a smoke test. For a larger experiment, put UTF-8 text files under `data/bbc/`, list excluded words in `data/stop_words_en.txt`, and enter one query per line in `data/1000.txt`. The sample query file contains four terms.

## Benchmark results

![Median indexing times for eight hash table configurations](docs/benchmark.png)

On this Windows machine, PAF with linear probing and a 50% load threshold built the index in 2.57 seconds. SSF with the same settings took 58.95 seconds. Each configuration indexed 27,418 terms and returned 10,848 document matches across 1,000 queries.

[View the CSV](docs/benchmark.csv) for collision counts and lookup timings. Each row reports the run with the median build time out of three. The full BBC corpus and query set are separate from the small example in this repository. Timings depend on the machine and file cache.

## JUnit 5 tests

[IndexTest.java](tests/IndexTest.java) runs separately from the application. Tests cover collisions, deletion, growth and rehashing across all eight policies, plus empty input and term frequencies.

Use JDK 17 and Bash (including Git Bash on Windows). From the repository root, run the following commands in a temporary copy if you want to keep build artifacts out of your working tree.

```bash
curl -fsSL --retry 3 -o junit.jar https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/junit-platform-console-standalone-1.11.4.jar
echo "b016ef6b1c3454d6d7c2c88ce081dabf289699686af6622d6e4e2e1b54b4a2fc  junit.jar" | sha256sum -c -
javac -encoding UTF-8 -cp junit.jar -d test-classes *.java tests/*.java
java -jar junit.jar execute --class-path test-classes --scan-class-path --fail-if-no-tests
```

GitHub Actions runs these tests alongside the existing console checks on pushes and pull requests.

## Course

CME2201 - Data Structures, Assignment 1
