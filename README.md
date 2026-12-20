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

## Course

CME2201 - Data Structures, Assignment 1
