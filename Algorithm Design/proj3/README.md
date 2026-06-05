# Closest Pair of Points - Divide and Conquer

## Project Overview

Finds the minimum Euclidean distance between any two distinct points in a 2D plane using an O(n log n) divide-and-conquer algorithm.

## Project Structure

```
closestpair/
  src/                  # Source code
    BruteForce.java     # O(n^2) brute-force solver
    ClosestPair.java    # O(n log n) divide-and-conquer solver
  bin/                  # Compiled class files
  testcases/            # Generated test input files
  output/               # Verification output logs
  time_analysis/        # Time measurement CSV data
  README.md             # This file
  verify.py             # Automated verification script
```

## Compile & Run

### Manual

```bash
# Compile
javac -d bin src/BruteForce.java src/ClosestPair.java

# Run
java -cp bin BruteForce testcases/random_100.txt
java -cp bin ClosestPair testcases/random_100.txt
```

### Automated

```bash
python verify.py
```

The script performs: clean -> compile -> generate test cases -> correctness verification -> time measurement -> summary.

## Input Format

```
n
x1 y1
x2 y2
...
xn yn
```

First line: integer n (number of points). Next n lines: two space-separated floating-point numbers x, y.

## Output Format

A single floating-point number: the minimum distance between any two points, printed with 15 decimal places.

## Algorithm Description

The divide-and-conquer algorithm works as follows:

1. **Pre-sort**: Sort all points by x-coordinate (Px) and by y-coordinate (Py) — O(n log n).
2. **Divide**: Split Px at the median x-coordinate into left and right halves. Split Py accordingly by checking which points belong to each half.
3. **Conquer**: Recursively find the minimum distance δL in the left half and δR in the right half. Let δ = min(δL, δR).
4. **Combine**: Build a "strip" of points whose x-coordinate is within δ of the dividing line. These points are already sorted by y (from Py). For each point in the strip, check at most the next 7 points above it — any pair with a y-difference >= δ can be skipped.
5. Return the minimum of δ and any closer pair found in the strip.

**Why only 7 points?** The strip region of width 2δ can be partitioned into δ×δ boxes. Each box can contain at most one point (otherwise two points in the same box would be within δ of each other, contradicting the minimality of δ). So each point needs to check at most 7 neighboring boxes above it.

**Time complexity**: T(n) = 2T(n/2) + O(n) = O(n log n).

## Test Case Categories

| Category | Purpose | Files |
|----------|---------|-------|
| Random points | General correctness across all quadrants | random_100.txt, random_500.txt, random_1000.txt |
| Collinear points | All points on y = constant, edge case | collinear_200.txt, collinear_500.txt |
| Vertical split | Many points near the dividing x-coordinate | vertical_split_500.txt, vertical_split_1000.txt |
| Duplicate points | Minimum distance = 0 | duplicates_500.txt |
| Large coordinates | Coordinates up to 10^9, numerical stability | large_coords_600.txt, large_coords_1000.txt |
| Worst-case strip | Strip contains many candidates at each level | worstcase_strip_800.txt, worstcase_strip_1000.txt |
| Performance | n = 2^10 to 2^18, verify O(n log n) | perf_1024.txt ... perf_262144.txt |

## Performance

Benchmark (Java, n ≈ 100k): target < 2 seconds. See `time_analysis/time_data.csv` for detailed results.
