"""Đọc JSON do Macrobenchmark xuất ra (benchmarkData.json) thành các hàng số liệu."""
from __future__ import annotations

import json
from pathlib import Path


def parse_benchmark_json(path: Path) -> list[dict]:
    """Mỗi phần tử: {test, metric, unit, runs:[...]}. Số liệu ở `metrics` (min/median/max/runs) và `sampledMetrics`."""
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    rows: list[dict] = []
    for b in data.get("benchmarks", []):
        name = b.get("name", "")
        for section, kind in (("metrics", "metric"), ("sampledMetrics", "sampled")):
            for mname, m in (b.get(section) or {}).items():
                runs = m.get("runs")
                if runs is None:
                    continue
                if kind == "sampled":
                    # runs là danh sách danh sách mẫu (mỗi lượt một danh sách)
                    flat = [[float(x) for x in r] for r in runs]
                else:
                    flat = [float(x) for x in runs]
                rows.append({"test": name, "metric": mname, "kind": kind, "runs": flat})
    return rows
