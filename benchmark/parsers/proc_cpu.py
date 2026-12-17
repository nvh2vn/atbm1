"""CPU time của tiến trình từ /proc/<pid>/stat (utime + stime, đơn vị clock tick, thường 100 Hz)."""
from __future__ import annotations


def parse_proc_stat_cpu_ticks(text: str) -> int:
    """Trả về utime+stime. Tên tiến trình trong ngoặc có thể chứa khoảng trắng, nên cắt sau ')' cuối."""
    end = text.rfind(")")
    if end < 0:
        raise ValueError("proc stat không hợp lệ")
    fields = text[end + 2:].split()
    # fields[0] là state (trường 3); utime là trường 14, stime trường 15 → chỉ số 11 và 12
    if len(fields) < 13:
        raise ValueError("proc stat thiếu trường")
    return int(fields[11]) + int(fields[12])


def ticks_to_ms(ticks: int, clk_tck: int = 100) -> float:
    return ticks * 1000.0 / clk_tck
