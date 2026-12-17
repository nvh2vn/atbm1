#!/usr/bin/env python3
"""Tạo báo cáo từ dữ liệu thô đã có (CHỈ ĐỌC, không sửa dữ liệu).

    py -3 benchmark/report.py --input results/RUN_ID --output results/RUN_ID/report

Ghi: summary.csv, summary.json, summary.md và biểu đồ PNG. Bỏ lượt warm-up. Hàng gắn SYNTHETIC bị loại
(trừ khi --allow-synthetic, chỉ để kiểm thử công cụ; báo cáo sẽ ghi rõ). Không tính % với mẫu N/A hoặc B <= 0.
"""
from __future__ import annotations

import argparse
import csv
import json
import sys
from collections import defaultdict
from pathlib import Path

REPO = Path(__file__).resolve().parents[1]
if str(REPO) not in sys.path:
    sys.path.insert(0, str(REPO))

from benchmark.stats import percent_reduction, summarize  # noqa: E402

KEY_METRICS = ["pss_peak_mib", "pss_final_mib", "cpu_time_ms", "frame_p95_ms", "janky_percent", "startup_total_ms", "ttfd_ms"]


def read_rows(path: Path, allow_synthetic: bool) -> tuple[list[dict], int]:
    rows, dropped = [], 0
    with path.open(encoding="utf-8", newline="") as f:
        for r in csv.DictReader(f):
            if r["run_id"].startswith("SYNTHETIC") and not allow_synthetic:
                dropped += 1
                continue
            rows.append(r)
    return rows, dropped


def summarize_rows(rows: list[dict]) -> list[dict]:
    groups: dict[tuple, list[dict]] = defaultdict(list)
    for r in rows:
        groups[(r["scenario"], r["metric"], r["flavor"])].append(r)
    out = []
    for (scen, metric, flavor), rs in sorted(groups.items()):
        ok = [float(r["value"]) for r in rs if r["status"] == "ok" and r["value"] != ""]
        na = sum(1 for r in rs if r["status"] in ("na", "failed"))
        s = summarize(ok)
        out.append({
            "scenario": scen, "metric": metric, "flavor": flavor, "unit": rs[0]["unit"], "n_ok": s.n, "n_na_or_failed": na,
            "median": s.median, "q1": s.q1, "q3": s.q3, "iqr": s.iqr, "min": s.minimum, "max": s.maximum,
        })
    return out


def compare(summary: list[dict]) -> list[dict]:
    by = {(r["scenario"], r["metric"], r["flavor"]): r for r in summary}
    out = []
    for (scen, metric, flavor), r in sorted(by.items()):
        if flavor != "baseline":
            continue
        o = by.get((scen, metric, "optimized"))
        if o is None:
            continue
        out.append({
            "scenario": scen, "metric": metric, "unit": r["unit"],
            "baseline_median": r["median"], "optimized_median": o["median"],
            "reduction_percent": percent_reduction(r["median"], o["median"]),
            "n_baseline": r["n_ok"], "n_optimized": o["n_ok"],
        })
    return out


def fmt(v, nd=2):
    return "N/A" if v is None else f"{v:.{nd}f}"


def write_markdown(path: Path, comparison: list[dict], summary: list[dict], prov: dict | None, dropped: int, synthetic: bool) -> None:
    lines = ["# Báo cáo benchmark", ""]
    if synthetic:
        lines += ["> **SYNTHETIC**: dữ liệu giả lập chỉ để kiểm thử công cụ. KHÔNG dùng trong báo cáo.", ""]
    if prov:
        d = prov.get("device", {})
        lines += [f"- Thiết bị: {d.get('manufacturer', '')} {d.get('model', '')}, API {d.get('api', '?')}, RAM {d.get('ram_tier', '?')}, {d.get('refresh_rate_hz', '?')} Hz",
                  f"- APK sha256: {json.dumps(prov.get('apk_sha256', {}))}", ""]
    if dropped:
        lines.append(f"- Đã loại {dropped} hàng SYNTHETIC.\n")
    lines += ["Công thức: giảm % = (median Baseline − median Optimized) / median Baseline × 100; số âm nghĩa là Optimized tăng.", "",
              "| Kịch bản | Chỉ số | Baseline (median) | Optimized (median) | Giảm % | n B/O |", "|---|---|---:|---:|---:|---:|"]
    for c in comparison:
        lines.append(f"| {c['scenario']} | {c['metric']} ({c['unit']}) | {fmt(c['baseline_median'])} | {fmt(c['optimized_median'])} | {fmt(c['reduction_percent'], 1)} | {c['n_baseline']}/{c['n_optimized']} |")
    lines += ["", "## Chi tiết (median, IQR, min–max)", "", "| Kịch bản | Chỉ số | Flavor | n | median | IQR | min | max | N/A hoặc lỗi |", "|---|---|---|---:|---:|---:|---:|---:|---:|"]
    for r in summary:
        lines.append(f"| {r['scenario']} | {r['metric']} | {r['flavor']} | {r['n_ok']} | {fmt(r['median'])} | {fmt(r['iqr'])} | {fmt(r['min'])} | {fmt(r['max'])} | {r['n_na_or_failed']} |")
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def make_charts(rows: list[dict], input_dir: Path, out_dir: Path, scale: str = "linear") -> list[str]:
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    colors = {"baseline": "#C0504D", "optimized": "#0F8C7E"}
    made = []
    scenarios = sorted({r["scenario"] for r in rows})
    for scen in scenarios:
        metrics = [m for m in KEY_METRICS if any(r["scenario"] == scen and r["metric"] == m and r["status"] == "ok" for r in rows)]
        if not metrics:
            continue
        fig, axes = plt.subplots(1, len(metrics), figsize=(3.2 * len(metrics), 3.8), squeeze=False)
        for ax, metric in zip(axes[0], metrics):
            data, labels = [], []
            for flavor in ("baseline", "optimized"):
                vals = [float(r["value"]) for r in rows if r["scenario"] == scen and r["metric"] == metric and r["flavor"] == flavor and r["status"] == "ok" and r["value"] != ""]
                data.append(vals); labels.append(f"{flavor}\n(n={len(vals)})")
            bp = ax.boxplot([d if d else [float("nan")] for d in data], tick_labels=labels, patch_artist=True, showfliers=True)
            for patch, flavor in zip(bp["boxes"], ("baseline", "optimized")):
                patch.set_facecolor(colors[flavor]); patch.set_alpha(0.55)
            for i, d in enumerate(data, 1):
                ax.scatter([i] * len(d), d, s=12, color="#222", zorder=3)
            unit = next((r["unit"] for r in rows if r["metric"] == metric), "")
            ax.set_title(f"{metric} ({unit})", fontsize=9)
            ax.set_ylim(bottom=0)  # trục bắt đầu từ 0, không gây hiểu lầm
        fig.suptitle(f"Kịch bản {scen}", fontsize=11)
        fig.tight_layout()
        p = out_dir / f"box_{scen}.png"
        fig.savefig(p, dpi=140); plt.close(fig); made.append(p.name)
    # Đường PSS theo thời gian: mọi lượt, hai flavor cùng một hình
    for scen in scenarios:
        fig, ax = plt.subplots(figsize=(7, 3.8))
        drew = False
        for flavor in ("baseline", "optimized"):
            for f in sorted((input_dir / "raw").glob(f"{scen}_{flavor}_*_mem.json")):
                it = f.name.split("_")[2]
                if it == "0":
                    continue  # warm-up
                data = json.loads(f.read_text(encoding="utf-8"))
                xs = [s["t"] for s in data["samples"]]; ys = [s["pss_kib"] / 1024 for s in data["samples"]]
                if xs:
                    ax.plot(xs, ys, color=colors[flavor], alpha=0.5, lw=1); drew = True
        if drew:
            ax.plot([], [], color=colors["baseline"], label="baseline"); ax.plot([], [], color=colors["optimized"], label="optimized")
            ax.set_xlabel("Thời gian (s)"); ax.set_ylabel("PSS (MiB)"); ax.set_ylim(bottom=0); ax.legend()
            ax.set_title(f"PSS theo thời gian, kịch bản {scen} (mỗi đường một lượt)")
            fig.tight_layout(); p = out_dir / f"pss_timeline_{scen}.png"; fig.savefig(p, dpi=140); made.append(p.name)
        plt.close(fig)
    return made


def main(argv=None) -> int:
    for s in (sys.stdout, sys.stderr):
        try: s.reconfigure(encoding="utf-8")
        except Exception: pass
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--input", required=True, type=Path)
    ap.add_argument("--output", required=True, type=Path)
    ap.add_argument("--allow-synthetic", action="store_true")
    a = ap.parse_args(argv)
    csv_path = a.input / "results.csv"
    if not csv_path.is_file():
        print(f"Không thấy {csv_path}", file=sys.stderr); return 2
    rows, dropped = read_rows(csv_path, a.allow_synthetic)
    rows = [r for r in rows if r["status"] != "warmup"]
    if not rows:
        print("Không có dữ liệu hợp lệ để báo cáo.", file=sys.stderr); return 2
    summary = summarize_rows(rows)
    comparison = compare(summary)
    a.output.mkdir(parents=True, exist_ok=True)
    with (a.output / "summary.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(summary[0].keys())); w.writeheader(); w.writerows(summary)
    (a.output / "summary.json").write_text(json.dumps({"summary": summary, "comparison": comparison}, indent=1, ensure_ascii=False), encoding="utf-8")
    prov_path = a.input / "provenance.json"
    prov = json.loads(prov_path.read_text(encoding="utf-8")) if prov_path.is_file() else None
    synthetic = any(r["run_id"].startswith("SYNTHETIC") for r in rows)
    write_markdown(a.output / "summary.md", comparison, summary, prov, dropped, synthetic)
    charts = make_charts(rows, a.input, a.output)
    print(f"Đã ghi {len(summary)} dòng tóm tắt, {len(comparison)} so sánh, {len(charts)} biểu đồ vào {a.output}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
