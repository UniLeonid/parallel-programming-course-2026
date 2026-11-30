import os
import re

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "results")
COLORS = {"static": "#4C72B0", "forkjoin": "#55A868"}
NAMES = {"static": "static", "forkjoin": "Fork/Join"}

S1 = os.path.join(R, "stage1")


def read_ms(name):
    out = {}
    for line in open(os.path.join(S1, f"{name}.txt"), encoding="utf-8"):
        m = re.match(r"Q(\d+) \S+ \S+ \d+ count=\d+ ms=(\d+)", line)
        if m:
            out[int(m[1])] = float(m[2])
    return out


def read_counts(name, query):
    for line in open(os.path.join(S1, f"{name}.counts.txt"), encoding="utf-8"):
        m = re.match(r"Q(\d+) counts=\[(.*)\]", line)
        if m and int(m[1]) == query:
            return [int(x) for x in m[2].split(",") if x.strip()]
    raise ValueError(f"no counts for Q{query} in {name}")


SPEEDUP_THRESHOLD = 1


def p_threads():
    return int(open(os.path.join(S1, "P.txt")).read().strip())


def runs(pattern):
    return sorted(int(m[1]) for f in os.listdir(S1) if (m := re.fullmatch(pattern + r"\.txt", f)))


def stage1_speedup():
    seq = read_ms("naive")
    queries = sorted(seq)
    fig, axes = plt.subplots(1, len(queries), figsize=(5 * len(queries), 4.3))
    for ax, q in zip(axes, queries):
        xs = runs(r"static-(\d+)")
        ax.plot(xs, xs, "k--", lw=1, label="идеал y = x")
        best = 0
        for impl in ["static", "forkjoin"]:
            name = (lambda t: f"static-{t}") if impl == "static" else (lambda t: f"forkjoin-{t}-{SPEEDUP_THRESHOLD}")
            ys = [seq[q] / read_ms(name(t))[q] for t in xs]
            best = max(best, *ys)
            ax.plot(xs, ys, "o-", color=COLORS[impl], label=NAMES[impl])
        ax.set_xscale("log", base=2)
        ax.set_xticks(xs)
        ax.set_xticklabels(xs)
        ax.set_ylim(0, max(8, best * 1.2))
        ax.set_title(f"Q{q}: последовательно {seq[q]:.0f} мс")
        ax.set_xlabel("потоки")
        ax.set_ylabel("ускорение")
        ax.grid(alpha=0.3)
    axes[0].legend(fontsize=8, loc="upper left")
    fig.tight_layout()
    fig.savefig(os.path.join(R, "stage1-speedup.png"), dpi=120)


def stage1_threshold():
    p = p_threads()
    xs = runs(rf"forkjoin-{p}-(\d+)")
    ys = [read_ms(f"forkjoin-{p}-{t}")[6] for t in xs]
    fig, ax = plt.subplots(figsize=(6.5, 4.3))
    ax.plot(xs, ys, "o-", color=COLORS["forkjoin"])
    ax.set_xscale("log", base=2)
    ax.set_yscale("log")
    ax.set_xticks(xs)
    ax.set_xticklabels(xs)
    ax.set_xlabel("порог деления: первых рейсов в задаче")
    ax.set_ylabel("время запроса, мс (медиана)")
    ax.set_title(f"Fork/Join, Q6, {p} потоков")
    ax.grid(alpha=0.3, which="both")
    fig.tight_layout()
    fig.savefig(os.path.join(R, "stage1-threshold.png"), dpi=120)


def stage1_work():
    p = p_threads()
    impls = [(f"static-{p}", "static", "static"),
             (f"forkjoin-{p}-{SPEEDUP_THRESHOLD}", "forkjoin", "Fork/Join")]
    fig, axes = plt.subplots(1, len(impls), figsize=(5 * len(impls), 3.8), sharey=True)
    for ax, (name, impl, title) in zip(axes, impls):
        routes = sorted(read_counts(name, 6), reverse=True)
        ax.bar(range(len(routes)), [x / 1e6 for x in routes], color=COLORS[impl])
        ax.set_title(f"{title}: max/min = {max(routes) / max(1, min(routes)):.2f}")
        ax.set_xlabel("поток (по убыванию работы)")
        ax.set_xticks([])
        ax.grid(alpha=0.3, axis="y")
    axes[0].set_ylabel("маршрутов, млн")
    fig.suptitle(f"Сколько маршрутов перебрал каждый поток в Q6")
    fig.tight_layout()
    fig.savefig(os.path.join(R, "stage1-work.png"), dpi=120)


if __name__ == "__main__":
    stage1_speedup()
    stage1_threshold()
    stage1_work()
