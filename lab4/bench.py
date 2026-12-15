import argparse
import contextlib
import os
import sys
import time

import harness

ROOT = os.path.dirname(os.path.abspath(__file__))
R = os.path.join(ROOT, "results")
CMD = ["java", "-cp", os.path.join(ROOT, "student-java", "build", "classes", "java", "main"), "Main"]
LEVELS = [0, 1, 2]
PARTITIONS = [1, 2, 4, 8, 16]
RUNS = 5


def run(level, p):
    args = argparse.Namespace(seed=404, partitions=p, map_workers=p, timeout=120, cmd=CMD)
    start, cpu_start = time.perf_counter(), time.process_time()
    error = harness.run(args, level)
    ms, cpu_ms = (time.perf_counter() - start) * 1000, (time.process_time() - cpu_start) * 1000
    if error:
        sys.exit(f"level={level} p={p}: {error}")
    return ms, cpu_ms


# harness.py doesn't print time, so it is measured here; level 0 is only JVM start, dataset generation and PING.
# The broker lives in this process, so cpu is CPU time of the broker
def times():
    results = {(level, p): [] for level in LEVELS for p in PARTITIONS}
    for i in range(RUNS):
        print(f"run {i + 1}/{RUNS}", flush=True)
        for level, p in results:
            with contextlib.redirect_stdout(None):
                results[level, p].append(run(level, p))

    with open(os.path.join(R, "times.txt"), "w", encoding="utf-8") as out:
        for (level, p), values in results.items():
            ms, cpu = (",".join(f"{x:.0f}" for x in column) for column in zip(*values))
            print(f"level={level} p={p} ms={ms} cpu={cpu}", file=out)


def shuffle():
    for level in [1, 2, 4]:
        with open(os.path.join(R, f"level-{level}.txt"), "w", encoding="utf-8") as out:
            with contextlib.redirect_stdout(out):
                run(level, 4)


if __name__ == "__main__":
    os.makedirs(R, exist_ok=True)
    with contextlib.redirect_stdout(None):
        run(1, 4)  # warmup
    times()
    shuffle()
