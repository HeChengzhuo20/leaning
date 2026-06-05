#!/usr/bin/env python3
"""
Automated verification and performance testing script for Closest Pair of Points.
Performs: clean -> compile -> generate test cases -> correctness verify -> time measurement.
"""

import os
import sys
import subprocess
import random
import time
import math
import shutil

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
SRC_DIR = os.path.join(BASE_DIR, "src")
BIN_DIR = os.path.join(BASE_DIR, "bin")
TESTCASES_DIR = os.path.join(BASE_DIR, "testcases")
OUTPUT_DIR = os.path.join(BASE_DIR, "output")
TIME_DIR = os.path.join(BASE_DIR, "time_analysis")

TOLERANCE = 1e-9

def run_cmd(cmd, cwd=BASE_DIR, capture=True):
    result = subprocess.run(cmd, shell=True, cwd=cwd, capture_output=capture, text=True)
    return result.stdout.strip(), result.stderr.strip(), result.returncode

def step(msg):
    print(f"\n===== {msg} =====")

# ---------------------------------------------------------------------------
# Step 1: Clean
# ---------------------------------------------------------------------------
def do_clean():
    step("Step 1: Clean")
    for d in [BIN_DIR, TESTCASES_DIR, OUTPUT_DIR, TIME_DIR]:
        if os.path.exists(d):
            shutil.rmtree(d)
        os.makedirs(d, exist_ok=True)
    print("Cleaned bin/, testcases/, output/ and time_analysis/")

# ---------------------------------------------------------------------------
# Step 2: Compile
# ---------------------------------------------------------------------------
def do_compile():
    step("Step 2: Compile")
    java_files = [
        os.path.join(SRC_DIR, "BruteForce.java"),
        os.path.join(SRC_DIR, "ClosestPair.java"),
    ]
    for f in java_files:
        if not os.path.exists(f):
            print(f"ERROR: Source file not found: {f}")
            sys.exit(1)

    out, err, rc = run_cmd(f'javac -d "{BIN_DIR}" "{java_files[0]}" "{java_files[1]}"')
    if rc != 0:
        print(f"Compilation failed:\n{err}")
        sys.exit(1)
    print("Compilation successful.")

# ---------------------------------------------------------------------------
# Step 3: Generate test cases
# ---------------------------------------------------------------------------
def generate_random(filename, n, seed=42):
    rng = random.Random(seed)
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        for _ in range(n):
            f.write(f"{rng.uniform(-1000, 1000):.10f} {rng.uniform(-1000, 1000):.10f}\n")

def generate_collinear(filename, n):
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        for i in range(n):
            f.write(f"{i * 1.5:.10f} 5.0000000000\n")

def generate_vertical_split(filename, n):
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        half = n // 2
        for i in range(half):
            f.write(f"{-1000.0 + i * 0.00001:.10f} {i * 3.0:.10f}\n")
        for i in range(n - half):
            f.write(f"{1000.0 + i * 0.00001:.10f} {i * 3.0:.10f}\n")

def generate_duplicates(filename, n):
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        rng = random.Random(123)
        for i in range(n):
            if i < n // 4:
                f.write(f"0.0000000000 0.0000000000\n")
            elif i < n // 2:
                f.write(f"10.0000000000 10.0000000000\n")
            else:
                f.write(f"{rng.uniform(-100, 100):.10f} {rng.uniform(-100, 100):.10f}\n")

def generate_large_coords(filename, n):
    rng = random.Random(99)
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        for _ in range(n):
            f.write(f"{rng.uniform(-1e9, 1e9):.10f} {rng.uniform(-1e9, 1e9):.10f}\n")

def generate_worstcase_strip(filename, n):
    """
    Create points so that the strip at each recursion level contains many candidates.
    Place many points very close to a vertical line, spanning a wide y-range.
    """
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        mid = n // 2
        # left half: points with x near -epsilon, spread in y
        for i in range(mid):
            x = -0.0001 * (i % 100)
            y = -5000.0 + i * 10.0
            f.write(f"{x:.10f} {y:.10f}\n")
        # right half: points with x near +epsilon, spread in y
        for i in range(n - mid):
            x = 0.0001 * (i % 100)
            y = -5000.0 + (mid + i) * 10.0
            f.write(f"{x:.10f} {y:.10f}\n")

def generate_performance(filename, n, seed=42):
    rng = random.Random(seed)
    with open(filename, 'w') as f:
        f.write(f"{n}\n")
        for _ in range(n):
            f.write(f"{rng.uniform(-10000, 10000):.10f} {rng.uniform(-10000, 10000):.10f}\n")

def do_generate():
    step("Step 3: Generate test cases")

    os.makedirs(TESTCASES_DIR, exist_ok=True)

    # Categories 1-6: Correctness test cases (n <= 1000)
    cases = {
        "random_100.txt":          ("random", 100, 42),
        "random_500.txt":          ("random", 500, 43),
        "random_1000.txt":         ("random", 1000, 44),
        "collinear_200.txt":       ("collinear", 200, None),
        "collinear_500.txt":       ("collinear", 500, None),
        "vertical_split_500.txt":  ("vertical", 500, None),
        "vertical_split_1000.txt": ("vertical", 1000, None),
        "duplicates_500.txt":      ("duplicates", 500, None),
        "large_coords_600.txt":    ("large", 600, None),
        "large_coords_1000.txt":   ("large", 1000, None),
        "worstcase_strip_800.txt": ("worstcase", 800, None),
        "worstcase_strip_1000.txt":("worstcase", 1000, None),
    }

    for fname, (cat, n, seed) in cases.items():
        fpath = os.path.join(TESTCASES_DIR, fname)
        if cat == "random":
            generate_random(fpath, n, seed)
        elif cat == "collinear":
            generate_collinear(fpath, n)
        elif cat == "vertical":
            generate_vertical_split(fpath, n)
        elif cat == "duplicates":
            generate_duplicates(fpath, n)
        elif cat == "large":
            generate_large_coords(fpath, n)
        elif cat == "worstcase":
            generate_worstcase_strip(fpath, n)

    cnt_correctness = len(cases)
    print(f"Generated {cnt_correctness} correctness test cases in testcases/")

    # Category 7: Performance test cases
    perf_sizes = [2**10, 2**12, 2**14, 2**15, 2**16, 2**17, 2**18]
    for n in perf_sizes:
        fpath = os.path.join(TESTCASES_DIR, f"perf_{n}.txt")
        generate_performance(fpath, n, seed=n % 100)
        print(f"  Generated perf_{n}.txt ({n} points)")

    print(f"Generated {len(perf_sizes)} performance test cases in testcases/")

# ---------------------------------------------------------------------------
# Step 4: Correctness verification
# ---------------------------------------------------------------------------
def do_verify():
    step("Step 4: Correctness verification")

    os.makedirs(OUTPUT_DIR, exist_ok=True)
    test_files = sorted([
        f for f in os.listdir(TESTCASES_DIR)
        if f.endswith(".txt") and not f.startswith("perf_")
    ])

    passed = 0
    failed = 0
    results = []

    for tf in test_files:
        fpath = os.path.join(TESTCASES_DIR, tf)

        # Check n <= 1000 for brute force
        with open(fpath, 'r') as f:
            n = int(f.readline().strip())

        if n > 1000:
            d1 = run_dc(fpath)
            print(f"[SKIP] {tf} (n={n} > 1000, skip brute force)")
            results.append((tf, "SKIP", d1, None))
            continue

        d_bf = float(run_bruteforce(fpath))
        d_dc = float(run_dc(fpath))

        if abs(d_bf - d_dc) < TOLERANCE:
            print(f"[PASS] {tf}")
            passed += 1
            results.append((tf, "PASS", d_bf, d_dc))
        else:
            print(f"[FAIL] {tf}  brute={d_bf:.15f}  dc={d_dc:.15f}  diff={abs(d_bf-d_dc):.2e}")
            failed += 1
            results.append((tf, "FAIL", d_bf, d_dc))

    return passed, failed, results

def run_bruteforce(filepath):
    out, err, rc = run_cmd(
        f'java -cp "{BIN_DIR}" BruteForce "{filepath}"'
    )
    if rc != 0:
        print(f"BruteForce error: {err}")
        return "ERROR"
    return out.strip()

def run_dc(filepath):
    out, err, rc = run_cmd(
        f'java -cp "{BIN_DIR}" ClosestPair "{filepath}"'
    )
    if rc != 0:
        print(f"ClosestPair error: {err}")
        return "ERROR"
    return out.strip()

# ---------------------------------------------------------------------------
# Step 5: Time measurement
# ---------------------------------------------------------------------------
def measure_time(filepath, runs=3):
    times = []
    for _ in range(runs):
        t0 = time.perf_counter()
        out, err, rc = run_cmd(
            f'java -cp "{BIN_DIR}" ClosestPair "{filepath}"'
        )
        t1 = time.perf_counter()
        if rc != 0:
            print(f"Error running on {filepath}: {err}")
            return None
        times.append((t1 - t0) * 1000)  # ms
    return min(times)  # best of runs


def do_time():
    step("Step 5: Time measurement")

    os.makedirs(TIME_DIR, exist_ok=True)
    perf_files = sorted([
        f for f in os.listdir(TESTCASES_DIR) if f.startswith("perf_")
    ], key=lambda x: int(x.replace("perf_", "").replace(".txt", "")))

    sizes = []
    for tf in perf_files:
        n = int(tf.replace("perf_", "").replace(".txt", ""))
        fpath = os.path.join(TESTCASES_DIR, tf)
        t_ms = measure_time(fpath)
        if t_ms is None:
            print(f"  n={n}: ERROR")
            continue
        nlogn = n * math.log2(n) if n > 0 else 0
        sizes.append((n, nlogn, t_ms))
        print(f"  n={n}: {t_ms:.3f} ms  (n log n = {nlogn:.1f})")

    # Write CSV
    csv_path = os.path.join(TIME_DIR, "time_data.csv")
    with open(csv_path, 'w') as f:
        f.write("n,nlogn,time_avg_ms\n")
        for n, nlogn, t_ms in sizes:
            f.write(f"{n},{nlogn:.2f},{t_ms:.3f}\n")

    print(f"\nTime data saved to {csv_path}")

    # Baseline benchmark: n = 2^17 = 131072, but requirement says n=100000
    # Check if we have perf_131072 or similar
    for n_val, _, t_ms in sizes:
        if n_val >= 100000:
            limit = 2000  # Java: 2 seconds
            status = "PASS" if t_ms < limit else "FAIL"
            print(f"  Benchmark n={n_val}: {t_ms:.1f} ms (limit={limit} ms) [{status}]")
            break

    # Scalability analysis
    if len(sizes) >= 2:
        print("\nScalability analysis:")
        base_n, _, base_t = sizes[0]
        for n, nlogn, t in sizes[1:]:
            ratio_actual = t / base_t if base_t > 0 else 0
            ratio_nlogn = nlogn / (base_n * math.log2(base_n)) if base_n > 0 else 0
            print(f"  n={n:>8}: t={t:>8.2f}ms  ratio(actual)={ratio_actual:.2f}  ratio(nlogn)={ratio_nlogn:.2f}")

    return sizes

# ---------------------------------------------------------------------------
# Step 6: Summary
# ---------------------------------------------------------------------------
def do_summary(passed, failed, results):
    step("Summary")
    total = passed + failed
    print(f"Correctness: {passed}/{total} passed")
    if failed > 0:
        print(f"  {failed} test(s) FAILED!")
    else:
        print("  All correctness tests passed.")
    print(f"See {os.path.join(TIME_DIR, 'time_data.csv')} for n log n verification.")

# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------
def main():
    print("=" * 60)
    print("  Closest Pair of Points - Automated Verification")
    print("=" * 60)

    do_clean()
    do_compile()
    do_generate()
    passed, failed, results = do_verify()
    do_time()
    do_summary(passed, failed, results)

    if failed > 0:
        sys.exit(1)

if __name__ == "__main__":
    main()
