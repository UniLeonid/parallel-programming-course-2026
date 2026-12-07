import os

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.lines import Line2D

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "results")
COLORS = {"blocking-200": "#257de0", "blocking-400": "#f47230", "virtual": "#00b894", "virtual-limits-x2": "#00b894"}
NAMES = {"blocking-200": "блокирующая, пул 200", "blocking-400": "блокирующая, пул 400",
         "virtual": "виртуальные потоки", "virtual-limits-x2": "виртуальные потоки, лимиты ×2"}
MARKERS = {"blocking-200": "o", "blocking-400": "s", "virtual": "^", "virtual-limits-x2": "^"}

S2 = os.path.join(R, "stage2")


def read(name):
    out = []
    for line in open(os.path.join(S2, f"{name}.txt"), encoding="utf-8"):
        parts = line.split()
        if len(parts) == 15 and parts[-1] in ("HOLDS", "fails"):
            out.append({"rate": float(parts[0]), "p50": float(parts[2]), "p99": float(parts[3]),
                        "answered": float(parts[7]), "holds": parts[-1] == "HOLDS"})
    return out


def points(ax, name, rows, column, style="-"):
    ax.plot([r["rate"] for r in rows], [r[column] for r in rows], style, color=COLORS[name], lw=2)
    for r in rows:
        ax.plot(r["rate"], r[column], MARKERS[name], ms=8, color=COLORS[name], mew=2,
                mfc=COLORS[name] if r["holds"] else "white")


def status_legend():
    return ([Line2D([], [], marker="o", ls="", color="#666666", ms=8),
             Line2D([], [], marker="o", ls="", color="#666666", mfc="white", mew=2, ms=8)],
            ["HOLDS", "fails"])


def stage2_p99():
    fig, axes = plt.subplots(1, len(NAMES), figsize=(4.2 * len(NAMES), 4.3), sharey=True)
    for ax, name in zip(axes, NAMES):
        rows = read(name)
        ax.axhline(300, color="#666666", lw=1, ls=":")
        points(ax, name, rows, "p99")
        points(ax, name, rows, "p50", ":")
        ax.set_xlim(0, 420)
        ax.set_ylim(200, 320)
        ax.set_title(NAMES[name], fontsize=10)
        ax.set_xlabel("частота, поисков/с")
        ax.grid(alpha=0.3)
    handles, labels = status_legend()
    handles = [Line2D([], [], color="#666666", lw=2), Line2D([], [], color="#666666", lw=2, ls=":"),
               Line2D([], [], color="#666666", lw=1, ls=":")] + handles
    labels = ["p99", "p50", "дедлайн 300 мс"] + labels
    axes[0].legend(handles, labels, fontsize=8, loc="lower left")
    axes[0].set_ylabel("время ответа, мс")
    fig.tight_layout()
    fig.savefig(os.path.join(R, "stage2-p99.png"), dpi=120)


def stage2_answered():
    fig, ax = plt.subplots(figsize=(7.5, 4.5))
    ax.axhline(98, color="#666666", lw=1, ls=":")
    ax.text(415, 97, "порог 98 %", color="#666666", fontsize=8, ha="right", va="top")
    for name in NAMES:
        points(ax, name, read(name), "answered", "--" if name == "virtual-limits-x2" else "-")
    handles, labels = status_legend()
    handles = [Line2D([], [], color=COLORS[name], marker=MARKERS[name], lw=2, ms=8,
                      ls="--" if name == "virtual-limits-x2" else "-") for name in NAMES] + handles
    labels = list(NAMES.values()) + labels
    ax.legend(handles, labels, fontsize=8, loc="center right")
    ax.set_xlim(0, 420)
    ax.set_ylim(0, 102)
    ax.set_xlabel("частота, поисков/с")
    ax.set_ylabel("answered, %")
    ax.set_title("Доля ключей с ответом OK от частоты")
    ax.grid(alpha=0.3)
    fig.tight_layout()
    fig.savefig(os.path.join(R, "stage2-answered.png"), dpi=120)


if __name__ == "__main__":
    stage2_p99()
    stage2_answered()
