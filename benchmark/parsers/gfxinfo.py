"""Phân tích phần tóm tắt của `dumpsys gfxinfo PACKAGE` (đối chiếu chéo với Macrobenchmark FrameTimingMetric)."""
from __future__ import annotations

import re
from dataclasses import dataclass


@dataclass
class GfxSummary:
    total_frames: int
    janky_frames: int
    janky_percent: float
    p50_ms: float | None
    p90_ms: float | None
    p95_ms: float | None
    p99_ms: float | None
    missed_vsync: int | None = None
    slow_ui_thread: int | None = None
    slow_bitmap_uploads: int | None = None
    slow_issue_draw: int | None = None
    frame_deadline_missed: int | None = None


class GfxParseError(ValueError):
    pass


def parse_gfxinfo(text: str) -> GfxSummary:
    def grab(pattern: str, cast=int):
        m = re.search(pattern, text)
        return cast(m.group(1)) if m else None

    total = grab(r"Total frames rendered:\s+(\d+)")
    if total is None:
        raise GfxParseError("Không thấy 'Total frames rendered' (app chưa vẽ khung nào hoặc định dạng khác)")
    m = re.search(r"Janky frames:\s+(\d+)\s+\(([\d.]+)%\)", text)
    if not m:
        raise GfxParseError("Không thấy 'Janky frames'")
    return GfxSummary(
        total_frames=total,
        janky_frames=int(m.group(1)),
        janky_percent=float(m.group(2)),
        p50_ms=grab(r"50th percentile:\s+(\d+)ms", float),
        p90_ms=grab(r"90th percentile:\s+(\d+)ms", float),
        p95_ms=grab(r"95th percentile:\s+(\d+)ms", float),
        p99_ms=grab(r"99th percentile:\s+(\d+)ms", float),
        missed_vsync=grab(r"Number Missed Vsync:\s+(\d+)"),
        slow_ui_thread=grab(r"Number Slow UI thread:\s+(\d+)"),
        slow_bitmap_uploads=grab(r"Number Slow bitmap uploads:\s+(\d+)"),
        slow_issue_draw=grab(r"Number Slow issue draw commands:\s+(\d+)"),
        frame_deadline_missed=grab(r"Number Frame deadline missed:\s+(\d+)"),
    )
