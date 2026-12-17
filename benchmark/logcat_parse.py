"""Đọc logcat/am start để lấy TTID, TTFD và dấu hiệu crash/OOM."""
from __future__ import annotations

import re


def parse_am_start(text: str) -> dict:
    """`am start -W` in TotalTime/WaitTime (ms). TotalTime ≈ TTID của hoạt động."""
    out = {}
    for key, name in (("TotalTime", "total_ms"), ("WaitTime", "wait_ms"), ("ThisTime", "this_ms")):
        m = re.search(rf"{key}:\s*(\d+)", text)
        if m:
            out[name] = int(m.group(1))
    if "Error" in text and "Status: ok" not in text:
        out["error"] = text.strip()[:200]
    return out


def parse_fully_drawn(text: str, package: str) -> float | None:
    """Dòng ActivityTaskManager: `Fully drawn vn.edu.lumagallery.baseline/...MainActivity: +1s234ms`."""
    for line in text.splitlines():
        if "Fully drawn" in line and package in line:
            m = re.search(r"\+(?:(\d+)s)?(\d+)ms", line)
            if m:
                return int(m.group(1) or 0) * 1000 + int(m.group(2))
    return None


def count_failures(logcat: str, package: str) -> dict:
    """Đếm crash/ANR/OOM liên quan tới package trong đoạn log của một lượt."""
    crash = len(re.findall(rf"FATAL EXCEPTION.*\n.*Process: {re.escape(package)}", logcat))
    crash += len(re.findall(rf"Fatal signal \d+.*{re.escape(package)}", logcat))
    anr = len(re.findall(rf"ANR in {re.escape(package)}", logcat))
    oom = len(re.findall(r"OutOfMemoryError", logcat))
    return {"crash": crash, "anr": anr, "oom": oom}
