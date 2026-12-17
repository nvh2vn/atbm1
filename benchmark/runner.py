#!/usr/bin/env python3
"""Công cụ benchmark ngoài cho Luma Gallery (PLAN mục 7). Chạy trên PC, điều khiển Android qua ADB.

    py -3 benchmark/runner.py doctor --serial SERIAL
    py -3 benchmark/runner.py install-fixtures --dataset fixtures/D02 --serial SERIAL            (xem trước, thêm --yes để ghi)
    py -3 benchmark/runner.py validate-fixtures --dataset fixtures/D02 --serial SERIAL
    py -3 benchmark/runner.py run --config benchmark/config.local.json --dry-run
    py -3 benchmark/runner.py run --config benchmark/config.local.json
    py -3 benchmark/report.py --input results/RUN_ID --output results/RUN_ID/report

Không dùng root, không xóa dữ liệu hệ thống. Lỗi app (crash/ANR/OOM) là kết quả, không retry để che.
"""
from __future__ import annotations

import argparse
import csv
import json
import random
import sys
import threading
import time
from dataclasses import dataclass
from datetime import datetime
from pathlib import Path

REPO = Path(__file__).resolve().parents[1]
if str(REPO) not in sys.path:
    sys.path.insert(0, str(REPO))

from benchmark.adb_client import Adb, AdbError, find_adb  # noqa: E402
from benchmark.config import PKG_BASE, RunConfig, load_config  # noqa: E402
from benchmark.logcat_parse import count_failures, parse_am_start, parse_fully_drawn  # noqa: E402
from benchmark.parsers.gfxinfo import GfxParseError, parse_gfxinfo  # noqa: E402
from benchmark.parsers.meminfo import MeminfoParseError, parse_meminfo  # noqa: E402
from benchmark.parsers.proc_cpu import parse_proc_stat_cpu_ticks, ticks_to_ms  # noqa: E402
from benchmark.provenance import device_info, git_commit, sha256_file  # noqa: E402
from benchmark.scenarios.adb_scenarios import ADB_SCENARIOS, STARTUP_SCENARIOS, Ctx  # noqa: E402

CSV_COLUMNS = [
    "run_id", "timestamp", "commit_sha", "apk_sha256", "device_model", "api", "ram_tier", "refresh_rate",
    "dataset_id", "media_count", "flavor", "opt_config", "scenario", "iteration", "cache_state",
    "compilation_mode", "metric", "value", "unit", "status", "reason", "source_file",
]

DEVICE_DIR = "/sdcard/Pictures/LumaBench"


def utf8_streams() -> None:
    for s in (sys.stdout, sys.stderr):
        try:
            s.reconfigure(encoding="utf-8")
        except Exception:
            pass


# ------------------------------------------------------------------ kế hoạch

@dataclass(frozen=True)
class Trial:
    scenario: str
    flavor: str
    iteration: int       # 0 = warm-up; 1..N = đo thật
    block: int
    warmup: bool


def build_plan(cfg: RunConfig) -> list[Trial]:
    """Chạy tuần tự từng khối (cặp baseline/optimized); thứ tự trong khối cân bằng AB/BA theo seed."""
    rng = random.Random(cfg.seed)
    plan: list[Trial] = []
    for scenario in cfg.scenarios:
        total = cfg.warmup + cfg.repetitions
        # Cân bằng: nửa số khối AB, nửa BA, xáo trộn bằng seed cố định.
        orders = [("baseline", "optimized")] * ((total + 1) // 2) + [("optimized", "baseline")] * (total // 2)
        rng.shuffle(orders)
        for i in range(total):
            for flavor in orders[i]:
                plan.append(Trial(scenario, flavor, i - cfg.warmup + 1 if i >= cfg.warmup else 0, i, i < cfg.warmup))
    return plan


def print_plan(cfg: RunConfig, plan: list[Trial]) -> None:
    print("=== KẾ HOẠCH ===")
    print(f"dataset={cfg.dataset_id} build={cfg.build_type} cache={cfg.cache_state} opt={cfg.opt_config}")
    print(f"kịch bản={cfg.scenarios} lặp={cfg.repetitions} (+{cfg.warmup} warm-up, loại khỏi kết quả) seed={cfg.seed}")
    if cfg.repetitions < 5:
        print("CẢNH BÁO: < 5 lượt, chỉ phù hợp pilot, không đủ cho kết quả chính thức.")
    print(f"tổng số lượt: {len(plan)}; thời lượng cuộn/kịch bản: {cfg.scenario_duration_s:.0f}s")
    for t in plan[:8]:
        print(f"  [{t.scenario}] khối {t.block:>2} {t.flavor:<9} lượt {t.iteration}{' (warm-up)' if t.warmup else ''}")
    if len(plan) > 8:
        print(f"  … và {len(plan) - 8} lượt nữa")


# ------------------------------------------------------------------ đo

class MemSampler(threading.Thread):
    """Lấy mẫu `dumpsys meminfo` định kỳ. Mỗi mẫu ghi thời điểm thật và thời gian lệnh (overhead)."""

    def __init__(self, adb: Adb, package: str, interval: float):
        super().__init__(daemon=True)
        self.adb, self.package, self.interval = adb, package, interval
        self.samples: list[dict] = []
        self.errors: list[str] = []
        self._stop = threading.Event()

    def run(self) -> None:
        t0 = time.monotonic()
        while not self._stop.is_set():
            s = time.monotonic()
            try:
                info = parse_meminfo(self.adb.shell(f"dumpsys meminfo {self.package}", timeout=20))
                self.samples.append({
                    "t": round(s - t0, 3), "pss_kib": info.total_pss_kib, "java_kib": info.java_heap_kib,
                    "native_kib": info.native_heap_kib, "graphics_kib": info.graphics_kib,
                    "cmd_s": round(time.monotonic() - s, 3),
                })
            except (MeminfoParseError, AdbError) as e:
                self.errors.append(str(e)[:120])
            self._stop.wait(max(0.0, self.interval - (time.monotonic() - s)))

    def stop(self) -> None:
        self._stop.set()
        self.join(timeout=30)


def cpu_ms(adb: Adb, pid: int | None) -> float | None:
    if pid is None:
        return None
    try:
        return ticks_to_ms(parse_proc_stat_cpu_ticks(adb.shell(f"cat /proc/{pid}/stat", check=False)))
    except (ValueError, AdbError):
        return None


class Recorder:
    def __init__(self, out_dir: Path, base: dict):
        self.out_dir, self.base = out_dir, base
        self.rows: list[dict] = []
        (out_dir / "raw").mkdir(parents=True, exist_ok=True)

    def add(self, trial: Trial, metric: str, value, unit: str, status: str = "ok", reason: str = "", source: str = "", **extra) -> None:
        row = dict(self.base)
        row.update(flavor=trial.flavor, scenario=trial.scenario, iteration=trial.iteration, metric=metric,
                   value="" if value is None else value, unit=unit, status=status, reason=reason, source_file=source,
                   timestamp=datetime.now().isoformat(timespec="seconds"))
        row.update(extra)
        self.rows.append(row)

    def save_raw(self, trial: Trial, name: str, content: str) -> str:
        rel = f"raw/{trial.scenario}_{trial.flavor}_{trial.iteration}_{name}"
        (self.out_dir / rel).write_text(content, encoding="utf-8")
        return rel

    def write_csv(self) -> Path:
        path = self.out_dir / "results.csv"
        with path.open("w", newline="", encoding="utf-8") as f:
            w = csv.DictWriter(f, fieldnames=CSV_COLUMNS)
            w.writeheader()
            for r in self.rows:
                w.writerow({k: r.get(k, "") for k in CSV_COLUMNS})
        return path


def prepare_app(adb: Adb, cfg: RunConfig, flavor: str) -> dict:
    """Đưa app về trạng thái theo cache_state rồi khởi động. Trả về dict thông tin khởi động."""
    pkg = cfg.package(flavor)
    extras: dict[str, str] = {}
    if cfg.build_type == "benchmark" and flavor == "optimized":
        extras["lumaOpt"] = cfg.opt_config
    if cfg.cache_state in ("app-cold", "warm-disk", "app-disk-cold"):
        adb.force_stop(pkg)
        time.sleep(1.0)
    cmd_extras = dict(extras)
    out = adb.shell(
        f"am start -W -n {pkg}/{PKG_BASE}.app.MainActivity"
        + "".join(f" --es {k} '{v}'" for k, v in cmd_extras.items())
        + (" --ez lumaClearCache true" if cfg.cache_state == "app-disk-cold" and cfg.build_type == "benchmark" else "")
    )
    return parse_am_start(out)


def run_trial(adb: Adb, cfg: RunConfig, trial: Trial, rec: Recorder, screen: tuple[int, int]) -> None:
    pkg = cfg.package(trial.flavor)
    adb.shell("logcat -c", check=False)
    started = prepare_app(adb, cfg, trial.flavor)
    time.sleep(2.0)  # chờ dữ liệu đầu tiên
    pid = adb.pid_of(pkg)
    log_after_start = adb.shell("logcat -d -s ActivityTaskManager:I", check=False)

    if trial.scenario in STARTUP_SCENARIOS:
        if "total_ms" in started:
            rec.add(trial, "startup_total_ms", started["total_ms"], "ms", source="am start -W")
        else:
            rec.add(trial, "startup_total_ms", None, "ms", "na", started.get("error", "không đọc được am start"))
        ttfd = parse_fully_drawn(log_after_start, pkg)
        rec.add(trial, "ttfd_ms", ttfd, "ms", "ok" if ttfd is not None else "na",
                "" if ttfd is not None else "không thấy dòng 'Fully drawn' trong logcat", source="logcat")
        rec.add(trial, "pss_after_start_mib", _pss_mib(adb, pkg), "MiB")
        _failures(adb, rec, trial, pkg)
        return

    scenario = ADB_SCENARIOS.get(trial.scenario)
    if scenario is None:
        rec.add(trial, "scenario", None, "", "skipped", f"kịch bản {trial.scenario} không chạy bằng adb (xem module macrobenchmark)")
        return
    ctx = Ctx(adb, pkg, screen[0], screen[1], cfg.scenario_duration_s)

    # --- lượt bộ nhớ: lấy mẫu PSS + CPU, không đọc gfxinfo ---
    sampler = MemSampler(adb, pkg, cfg.sample_interval_s)
    cpu0 = cpu_ms(adb, pid)
    sampler.start()
    t0 = time.monotonic()
    work = scenario(ctx)
    wall = time.monotonic() - t0
    sampler.stop()
    cpu1 = cpu_ms(adb, adb.pid_of(pkg))
    raw = rec.save_raw(trial, "mem.json", json.dumps({"samples": sampler.samples, "errors": sampler.errors, "work": work, "wall_s": wall}, indent=1))
    if sampler.samples:
        pss = [s["pss_kib"] for s in sampler.samples]
        rec.add(trial, "pss_peak_mib", max(pss) / 1024, "MiB", source=raw, reason="max các mẫu quan sát, không phải đỉnh tuyệt đối")
        rec.add(trial, "pss_final_mib", pss[-1] / 1024, "MiB", source=raw)
        rec.add(trial, "pss_mean_mib", sum(pss) / len(pss) / 1024, "MiB", source=raw)
        for key, name in (("java_kib", "java_heap_peak_mib"), ("native_kib", "native_heap_peak_mib"), ("graphics_kib", "graphics_peak_mib")):
            vals = [s[key] for s in sampler.samples if s[key] is not None]
            rec.add(trial, name, max(vals) / 1024 if vals else None, "MiB", "ok" if vals else "na", "" if vals else "không đọc được cột này", source=raw)
        rec.add(trial, "samples_n", len(pss), "count", source=raw)
        rec.add(trial, "sample_cmd_mean_s", sum(s["cmd_s"] for s in sampler.samples) / len(sampler.samples), "s", source=raw, reason="overhead lấy mẫu")
    else:
        rec.add(trial, "pss_peak_mib", None, "MiB", "na", "; ".join(sampler.errors[:2]) or "không có mẫu", source=raw)
    if cpu0 is not None and cpu1 is not None and cpu1 >= cpu0:
        rec.add(trial, "cpu_time_ms", cpu1 - cpu0, "ms", source="/proc/pid/stat", reason="utime+stime trong kịch bản; tiến trình có thể đã đổi pid nếu giá trị lạ")
    else:
        rec.add(trial, "cpu_time_ms", None, "ms", "na", "không đọc được /proc/<pid>/stat hoặc pid đổi")
    for k, v in work.items():
        rec.add(trial, f"work_{k}", v, "count")
    _failures(adb, rec, trial, pkg)

    # --- lượt khung hình: gfxinfo, không lấy mẫu bộ nhớ (tránh nhiễu) ---
    adb.shell(f"dumpsys gfxinfo {pkg} reset", check=False)
    scenario(ctx)
    try:
        g = parse_gfxinfo(adb.shell(f"dumpsys gfxinfo {pkg}", check=False))
        for name, val, unit in (("frame_p50_ms", g.p50_ms, "ms"), ("frame_p90_ms", g.p90_ms, "ms"), ("frame_p95_ms", g.p95_ms, "ms"),
                                ("frame_p99_ms", g.p99_ms, "ms"), ("janky_percent", g.janky_percent, "%"), ("frames_total", g.total_frames, "count")):
            rec.add(trial, name, val, unit, source="dumpsys gfxinfo", reason="đối chiếu chéo; số chính thức từ Macrobenchmark")
    except GfxParseError as e:
        rec.add(trial, "frame_p95_ms", None, "ms", "na", str(e))
    _failures(adb, rec, trial, pkg)


def _pss_mib(adb: Adb, pkg: str) -> float | None:
    try:
        return parse_meminfo(adb.shell(f"dumpsys meminfo {pkg}", timeout=20)).total_pss_kib / 1024
    except (MeminfoParseError, AdbError):
        return None


def _failures(adb: Adb, rec: Recorder, trial: Trial, pkg: str) -> None:
    f = count_failures(adb.shell("logcat -d", check=False, timeout=60), pkg)
    for k, v in f.items():
        rec.add(trial, f"{k}_count", v, "count", source="logcat")


# ------------------------------------------------------------------ lệnh

def cmd_doctor(a) -> int:
    ok = True
    adb_path = find_adb()
    print(f"adb: {adb_path}")
    adb = Adb(a.serial)
    devs = adb.devices()
    if not devs:
        print("LỖI: không có thiết bị nào. Bật USB debugging và cắm máy.")
        return 2
    for d in devs:
        print(f"  thiết bị: {d.serial} [{d.state}] {d.model}")
    if a.serial is None and len(devs) > 1:
        print("LỖI: nhiều thiết bị, hãy truyền --serial")
        return 2
    info = device_info(adb)
    for k, v in info.items():
        print(f"  {k}: {v}")
    free = adb.free_bytes("/sdcard")
    print(f"  dung lượng trống /sdcard: {free / 2**30:.1f} GiB" if free > 0 else "  dung lượng trống: không đọc được")
    if info.get("battery_temp_c") and info["battery_temp_c"] > 40:
        print("CẢNH BÁO: pin nóng, kết quả có thể bị throttling")
    for flavor in ("baseline", "optimized"):
        pkg = f"{PKG_BASE}.{flavor}"
        installed = adb.is_installed(pkg)
        print(f"  {pkg}: {'đã cài, v' + adb.package_version(pkg) if installed else 'CHƯA cài'}")
        ok &= installed
    return 0 if ok else 1


def load_manifest(dataset_dir: Path) -> dict:
    return json.loads((dataset_dir / "manifest.json").read_text(encoding="utf-8"))


def cmd_install_fixtures(a) -> int:
    ds = Path(a.dataset)
    m = load_manifest(ds)
    size_gib = m["total_bytes"] / 2**30
    print(f"Bộ {m['dataset_id']}: {m['count']} tệp, {size_gib:.2f} GiB → {DEVICE_DIR}/{m['dataset_id']}")
    adb = Adb(a.serial)
    free = adb.free_bytes("/sdcard")
    if free > 0:
        print(f"Dung lượng trống trên máy: {free / 2**30:.1f} GiB")
        if free < m["total_bytes"] * 1.5:
            print("LỖI: không đủ dung lượng an toàn (cần ≥ 1,5× kích thước bộ dữ liệu).")
            return 2
    if not a.yes:
        print("Đây mới là bản xem trước. Thêm --yes để thực sự ghi vào /sdcard/Pictures/LumaBench (không đụng ảnh cá nhân).")
        return 0
    target = f"{DEVICE_DIR}/{m['dataset_id']}"
    adb.shell(f"mkdir -p {DEVICE_DIR}")
    adb.push(ds / m["base_dir"] / m["dataset_id"], DEVICE_DIR + "/")
    adb.media_scan(target)
    print("Đã đẩy. Chờ hệ thống quét media (có thể mất vài phút), rồi chạy validate-fixtures.")
    return 0


def cmd_validate_fixtures(a) -> int:
    ds = Path(a.dataset)
    m = load_manifest(ds)
    adb = Adb(a.serial)
    base = f"{DEVICE_DIR}/{m['dataset_id']}"
    n_files = int(adb.shell(f"find {base} -type f | wc -l").strip() or 0)
    print(f"Tệp trên máy: {n_files} / manifest: {m['count']}")
    bad = 0
    if n_files != m["count"]:
        bad += 1
    # sha256 theo lô để tránh dòng lệnh quá dài
    entries = m["entries"]
    mismatches = 0
    for i in range(0, len(entries), 50):
        batch = entries[i:i + 50]
        paths = " ".join(f"'/sdcard/{e['relative_path']}'" for e in batch)
        out = adb.shell(f"sha256sum {paths}", check=False, timeout=300)
        got = {line.split()[1]: line.split()[0] for line in out.splitlines() if len(line.split()) == 2}
        for e in batch:
            if got.get(f"/sdcard/{e['relative_path']}") != e["sha256"]:
                mismatches += 1
    print(f"sha256 sai lệch: {mismatches}")
    bad += mismatches > 0
    q = adb.shell(f"content query --uri content://media/external/file --projection _id --where \"relative_path LIKE 'Pictures/LumaBench/{m['dataset_id']}/%'\"", check=False)
    indexed = len([l for l in q.splitlines() if l.startswith("Row:")])
    print(f"Đã vào MediaStore: {indexed} / {m['count']}")
    if indexed < m["count"] - 2:  # PNG/ảnh hỏng có thể không vào MediaStore như ảnh thường
        bad += 1
    print("KẾT QUẢ:", "ĐẠT" if not bad else "KHÔNG ĐẠT")
    return 0 if not bad else 1


def cmd_run(a) -> int:
    cfg = load_config(Path(a.config))
    plan = build_plan(cfg)
    print_plan(cfg, plan)
    if a.dry_run:
        print("(dry-run: không chạy gì)")
        return 0
    adb = Adb(cfg.device_serial)
    if not adb.devices():
        print("LỖI: không có thiết bị.", file=sys.stderr)
        return 2
    info = device_info(adb)
    shas, versions = {}, {}
    for flavor in cfg.flavors:
        pkg = cfg.package(flavor)
        apk = cfg.apk_path(flavor)
        if not apk.is_file():
            print(f"LỖI: thiếu APK {apk}", file=sys.stderr)
            return 2
        shas[flavor] = sha256_file(apk)
        if not adb.is_installed(pkg):
            print(f"Cài {apk.name}…")
            adb.install(apk)
        adb.grant_media_permissions(pkg)
        versions[flavor] = adb.package_version(pkg)
    run_id = datetime.now().strftime("%Y%m%d-%H%M%S")
    out = REPO / "results" / run_id
    if out.exists():
        print("LỖI: thư mục kết quả đã tồn tại", file=sys.stderr)
        return 2
    base = {
        "run_id": run_id, "commit_sha": git_commit(REPO), "device_model": info["model"], "api": info["api"],
        "ram_tier": info["ram_tier"], "refresh_rate": info["refresh_rate_hz"], "dataset_id": cfg.dataset_id,
        "media_count": cfg.expected_media_count or "", "opt_config": cfg.opt_config, "cache_state": cfg.cache_state,
        "compilation_mode": "release-default", "apk_sha256": "",
    }
    rec = Recorder(out, base)
    (out / "provenance.json").write_text(json.dumps({"device": info, "apk_sha256": shas, "versions": versions, "config": json.loads(Path(a.config).read_text(encoding="utf-8")),
                                                     "plan_size": len(plan)}, indent=1, ensure_ascii=False), encoding="utf-8")
    screen = adb.screen_size()
    for i, trial in enumerate(plan, 1):
        t = adb.shell("dumpsys battery", check=False)
        print(f"[{i}/{len(plan)}] {trial.scenario} {trial.flavor} lượt {trial.iteration}{' (warm-up)' if trial.warmup else ''}")
        rec.base["apk_sha256"] = shas[trial.flavor]
        try:
            run_trial(adb, cfg, trial, rec, screen)
        except AdbError as e:
            rec.add(trial, "trial", None, "", "failed", str(e)[:200])
        # warm-up không đưa vào kết quả: đánh dấu để report loại ra
        if trial.warmup:
            for r in rec.rows:
                if r["scenario"] == trial.scenario and r["flavor"] == trial.flavor and r["iteration"] == 0 and r["status"] == "ok":
                    r["status"] = "warmup"
        time.sleep(cfg.cooldown_s)
    path = rec.write_csv()
    print(f"Xong. Kết quả: {path}")
    return 0


def main(argv=None) -> int:
    utf8_streams()
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    d = sub.add_parser("doctor"); d.add_argument("--serial"); d.set_defaults(fn=cmd_doctor)
    i = sub.add_parser("install-fixtures"); i.add_argument("--dataset", required=True); i.add_argument("--serial"); i.add_argument("--yes", action="store_true"); i.set_defaults(fn=cmd_install_fixtures)
    v = sub.add_parser("validate-fixtures"); v.add_argument("--dataset", required=True); v.add_argument("--serial"); v.set_defaults(fn=cmd_validate_fixtures)
    r = sub.add_parser("run"); r.add_argument("--config", required=True); r.add_argument("--dry-run", action="store_true"); r.set_defaults(fn=cmd_run)
    a = ap.parse_args(argv)
    try:
        return a.fn(a)
    except AdbError as e:
        print(f"LỖI ADB: {e}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
