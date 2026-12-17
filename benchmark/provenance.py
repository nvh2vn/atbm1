"""Thu thập nguồn gốc của một lượt chạy: commit, APK, thiết bị, điều kiện đo."""
from __future__ import annotations

import hashlib
import subprocess
from pathlib import Path

from benchmark.adb_client import Adb


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with Path(path).open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def git_commit(repo: Path) -> str:
    try:
        sha = subprocess.run(["git", "rev-parse", "HEAD"], cwd=repo, capture_output=True, text=True, timeout=10).stdout.strip()
        dirty = subprocess.run(["git", "status", "--porcelain"], cwd=repo, capture_output=True, text=True, timeout=10).stdout.strip()
        return sha + ("+dirty" if dirty else "")
    except Exception:
        return "unknown"


def ram_tier(total_kib: int | None) -> str:
    if not total_kib:
        return "unknown"
    gb = total_kib / 1024 / 1024
    return "low(<=3GB)" if gb <= 3.5 else "mid(4-6GB)" if gb <= 6.5 else "high(>=8GB)"


def device_info(adb: Adb) -> dict:
    mem = adb.shell("cat /proc/meminfo", check=False)
    total_kib = None
    for line in mem.splitlines():
        if line.startswith("MemTotal:"):
            total_kib = int(line.split()[1])
    battery = adb.shell("dumpsys battery", check=False)
    temp = level = None
    for line in battery.splitlines():
        line = line.strip()
        if line.startswith("temperature:"):
            temp = int(line.split(":")[1]) / 10.0
        if line.startswith("level:"):
            level = int(line.split(":")[1])
    display = adb.shell("dumpsys display", check=False)
    refresh = None
    import re
    m = re.search(r"fps=([\d.]+)", display)
    if m:
        refresh = float(m.group(1))
    return {
        "model": adb.getprop("ro.product.model"),
        "manufacturer": adb.getprop("ro.product.manufacturer"),
        "api": adb.getprop("ro.build.version.sdk"),
        "build": adb.getprop("ro.build.display.id"),
        "soc": adb.getprop("ro.board.platform"),
        "mem_total_kib": total_kib,
        "ram_tier": ram_tier(total_kib),
        "refresh_rate_hz": refresh,
        "battery_temp_c": temp,
        "battery_level": level,
    }
