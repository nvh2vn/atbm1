"""Phân tích `adb shell dumpsys meminfo [-a] PACKAGE`.

Định dạng thay đổi giữa các bản Android, nên parser trả về `None` (kèm lý do) thay vì 0 khi không đọc được.
Số liệu là KiB; chuyển sang MiB khi báo cáo (chia 1024).
"""
from __future__ import annotations

import re
from dataclasses import dataclass, field


class MeminfoParseError(ValueError):
    pass


@dataclass
class Meminfo:
    total_pss_kib: int
    total_rss_kib: int | None = None
    swap_pss_kib: int | None = None
    java_heap_kib: int | None = None
    native_heap_kib: int | None = None
    graphics_kib: int | None = None
    code_kib: int | None = None
    stack_kib: int | None = None
    private_other_kib: int | None = None
    system_kib: int | None = None
    summary: dict[str, int] = field(default_factory=dict)


_SUMMARY_KEYS = {
    "Java Heap": "java_heap_kib",
    "Native Heap": "native_heap_kib",
    "Graphics": "graphics_kib",
    "Code": "code_kib",
    "Stack": "stack_kib",
    "Private Other": "private_other_kib",
    "System": "system_kib",
}


def parse_meminfo(text: str) -> Meminfo:
    """Đọc phần "App Summary" (ổn định nhất) và dòng TOTAL. Ném MeminfoParseError nếu không thấy TOTAL PSS."""
    if "No process found" in text or not text.strip():
        raise MeminfoParseError("Không có tiến trình (app chưa chạy?)")
    summary: dict[str, int] = {}
    in_summary = False
    total_pss = rss = swap = None
    for raw in text.splitlines():
        line = raw.strip()
        if line.startswith("App Summary"):
            in_summary = True
            continue
        if in_summary:
            if line.startswith("Objects") or line.startswith("SQL") or not line:
                in_summary = False if line.startswith("Objects") else in_summary
            m = re.match(r"^(Java Heap|Native Heap|Code|Stack|Graphics|Private Other|System):\s+(\d+)", line)
            if m:
                summary[m.group(1)] = int(m.group(2))
            m = re.match(r"^TOTAL PSS:\s+(\d+)\s+TOTAL RSS:\s+(\d+)(?:\s+TOTAL SWAP PSS:\s+(\d+))?", line)
            if m:
                total_pss, rss = int(m.group(1)), int(m.group(2))
                swap = int(m.group(3)) if m.group(3) else None
    if total_pss is None:
        # Bản cũ: dòng "TOTAL  <pss> ..." trong bảng
        for raw in text.splitlines():
            m = re.match(r"^\s*TOTAL\s+(\d+)\s", raw)
            if m:
                total_pss = int(m.group(1))
                break
    if total_pss is None:
        raise MeminfoParseError("Không thấy TOTAL PSS trong đầu ra dumpsys meminfo")
    info = Meminfo(total_pss_kib=total_pss, total_rss_kib=rss, swap_pss_kib=swap, summary=summary)
    for label, attr in _SUMMARY_KEYS.items():
        if label in summary:
            setattr(info, attr, summary[label])
    return info
