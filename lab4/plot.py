import os
import re

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "results")
COLORS = {0: "#666666", 1: "#4C72B0", 2: "#55A868", 4: "#f47230"}
NAMES = {0: "Level 0: только запуск и подключение", 1: "Level 1: без Combiner", 2: "Level 2: с Combiner"}


def read_times():
    out = {}
    for line in open(os.path.join(R, "times.txt"), encoding="utf-8"):
        m = re.match(r"level=(\d+) p=(\d+) ms=(\S+)", line)
        out.setdefault(int(m[1]), {})[int(m[2])] = [int(x) for x in m[3].split(",")]
    return out


def read_shuffle(level):
    text = open(os.path.join(R, f"level-{level}.txt"), encoding="utf-8").read()
    return int(re.search(r"shuffle=(\d+)", text)[1])


def mean(values):
    return sum(values) / len(values)


def times():
    fig, ax = plt.subplots(figsize=(7.5, 4.5))
    for level, points in read_times().items():
        xs = sorted(points)
        ys = [mean(points[p]) for p in xs]
        errors = [[y - min(points[p]) for p, y in zip(xs, ys)], [max(points[p]) - y for p, y in zip(xs, ys)]]
        ax.errorbar(xs, ys, yerr=errors, fmt="o-" if level else ":", color=COLORS[level], capsize=3, label=NAMES[level])
        print(f"level={level} " + " ".join(f"P={p}: {y:.0f}" for p, y in zip(xs, ys)))
    ax.set_xscale("log", base=2)
    ax.set_xticks(xs)
    ax.set_xticklabels(xs)
    ax.set_ylim(0, None)
    ax.set_xlabel("P: партиций (и столько же Map-воркеров)")
    ax.set_ylabel("время, мс (среднее, min–max)")
    ax.set_title("Время выполнения от числа партиций")
    ax.legend(fontsize=8)
    ax.grid(alpha=0.3)
    fig.tight_layout()
    fig.savefig(os.path.join(R, "times.png"), dpi=120)


def shuffle():
    levels = [1, 2, 4]
    ys = [read_shuffle(level) for level in levels]
    fig, ax = plt.subplots(figsize=(6.5, 4.3))
    bars = ax.bar([f"Level {level}" for level in levels], ys, color=[COLORS[level] for level in levels])
    ax.bar_label(bars)
    ax.set_yscale("log")
    ax.set_ylim(100, 100_000)
    ax.set_ylabel("записей в shuffle (лог. шкала)")
    ax.set_title("Количество записей в журнале shuffle")
    ax.grid(alpha=0.3, axis="y")
    fig.tight_layout()
    fig.savefig(os.path.join(R, "shuffle.png"), dpi=120)


if __name__ == "__main__":
    times()
    shuffle()
