"""Kiểm thử kế hoạch chạy, ghi CSV và báo cáo bằng dữ liệu SYNTHETIC (chỉ để thử công cụ, không phải số đo thật)."""
import csv
import json
from pathlib import Path

import pytest

from benchmark import report, runner
from benchmark.config import ConfigError, RunConfig, validate
from benchmark.logcat_parse import count_failures, parse_am_start, parse_fully_drawn


def cfg(**kw) -> RunConfig:
    base = dict(device_serial="X", datasets={"D02": "fixtures/D02"}, dataset_id="D02", apk_dir=Path("apk"), scenarios=["S03", "S05"],
                repetitions=6, warmup=1, seed=2026)
    base.update(kw)
    return RunConfig(**base)


def test_plan_is_counterbalanced_and_deterministic():
    plan = runner.build_plan(cfg())
    assert plan == runner.build_plan(cfg())  # cùng seed → cùng kế hoạch
    for scen in ("S03", "S05"):
        first = [t.flavor for t in plan if t.scenario == scen and t.flavor and t.block >= 0][::2]  # flavor đứng đầu mỗi khối
        # 7 khối (1 warm-up + 6): số khối B-trước và O-trước chênh nhau không quá 1
        assert abs(first.count("baseline") - first.count("optimized")) <= 1
    real = [t for t in plan if not t.warmup and t.scenario == "S03"]
    assert len(real) == 12 and sorted({t.iteration for t in real}) == [1, 2, 3, 4, 5, 6]
    assert all(t.iteration == 0 for t in plan if t.warmup)


def test_every_block_has_both_flavors():
    plan = runner.build_plan(cfg())
    blocks = {}
    for t in plan:
        blocks.setdefault((t.scenario, t.block), []).append(t.flavor)
    assert all(sorted(v) == ["baseline", "optimized"] for v in blocks.values())


def test_config_validation():
    with pytest.raises(ConfigError):
        validate(cfg(cache_state="bogus"))
    with pytest.raises(ConfigError):
        validate(cfg(build_type="release", opt_config="O1"))
    with pytest.raises(ConfigError):
        validate(cfg(sample_interval_s=0.1))


def test_logcat_parsers():
    assert parse_am_start("Status: ok\nTotalTime: 812\nWaitTime: 830\nThisTime: 400") == {"total_ms": 812, "wait_ms": 830, "this_ms": 400}
    log = "12-17 ActivityTaskManager: Fully drawn vn.edu.lumagallery.baseline/vn.edu.lumagallery.app.MainActivity: +1s234ms"
    assert parse_fully_drawn(log, "vn.edu.lumagallery.baseline") == 1234
    assert parse_fully_drawn(log, "vn.edu.lumagallery.optimized") is None
    f = count_failures("OutOfMemoryError: x\nANR in vn.edu.lumagallery.baseline\n", "vn.edu.lumagallery.baseline")
    assert f == {"crash": 0, "anr": 1, "oom": 1}


def make_synthetic_run(tmp: Path) -> Path:
    base = dict.fromkeys(runner.CSV_COLUMNS, "")
    base.update(run_id="SYNTHETIC-test", device_model="fake", dataset_id="D02")
    rec = runner.Recorder(tmp, base)
    for flavor, pss in (("baseline", 400), ("optimized", 250)):
        for it in range(1, 6):
            t = runner.Trial("S03", flavor, it, it, False)
            rec.add(t, "pss_peak_mib", pss + it, "MiB")
            rec.add(t, "frame_p95_ms", 20 if flavor == "baseline" else 12, "ms")
    rec.add(runner.Trial("S03", "baseline", 0, 0, True), "pss_peak_mib", 999, "MiB", status="warmup")
    rec.add(runner.Trial("S03", "optimized", 1, 1, False), "cpu_time_ms", None, "ms", status="na", reason="không đọc được")
    rec.write_csv()
    return tmp


def test_report_excludes_synthetic_by_default(tmp_path):
    run = make_synthetic_run(tmp_path / "run")
    assert report.main(["--input", str(run), "--output", str(tmp_path / "out")]) == 2  # toàn bộ là SYNTHETIC → không có dữ liệu


def test_report_with_synthetic_flag_computes_and_marks(tmp_path):
    run = make_synthetic_run(tmp_path / "run")
    out = tmp_path / "out"
    assert report.main(["--input", str(run), "--output", str(out), "--allow-synthetic"]) == 0
    md = (out / "summary.md").read_text(encoding="utf-8")
    assert "SYNTHETIC" in md
    data = json.loads((out / "summary.json").read_text(encoding="utf-8"))
    pss = next(c for c in data["comparison"] if c["metric"] == "pss_peak_mib")
    assert pss["baseline_median"] == 403 and pss["optimized_median"] == 253
    assert pss["reduction_percent"] == pytest.approx((403 - 253) / 403 * 100)
    # warm-up (999) không lọt vào median; N/A không bị tính thành 0
    assert all(c["baseline_median"] != 999 for c in data["comparison"])
    cpu = [r for r in data["summary"] if r["metric"] == "cpu_time_ms"][0]
    assert cpu["n_ok"] == 0 and cpu["n_na_or_failed"] == 1 and cpu["median"] is None
    assert (out / "box_S03.png").is_file()


def test_csv_has_all_plan_columns(tmp_path):
    run = make_synthetic_run(tmp_path / "run")
    with (run / "results.csv").open(encoding="utf-8") as f:
        header = next(csv.reader(f))
    assert header == runner.CSV_COLUMNS and len(header) == 22
