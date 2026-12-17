"""Thống kê cho báo cáo. Giữ đơn giản và kiểm chứng được; N/A khi dữ liệu thiếu (không mặc định 0)."""
from __future__ import annotations

import math
from dataclasses import dataclass


def median(xs: list[float]) -> float | None:
    s = sorted(xs)
    n = len(s)
    if n == 0:
        return None
    return s[n // 2] if n % 2 else (s[n // 2 - 1] + s[n // 2]) / 2


def quantile(xs: list[float], q: float) -> float | None:
    """Nội suy tuyến tính (phương pháp 7 của R/numpy)."""
    s = sorted(xs)
    if not s:
        return None
    if len(s) == 1:
        return s[0]
    pos = (len(s) - 1) * q
    lo, hi = math.floor(pos), math.ceil(pos)
    return s[lo] + (s[hi] - s[lo]) * (pos - lo)


@dataclass
class Summary:
    n: int
    median: float | None
    q1: float | None
    q3: float | None
    minimum: float | None
    maximum: float | None

    @property
    def iqr(self) -> float | None:
        return None if self.q1 is None or self.q3 is None else self.q3 - self.q1


def summarize(xs: list[float]) -> Summary:
    xs = [x for x in xs if x is not None and not math.isnan(x)]
    return Summary(len(xs), median(xs), quantile(xs, 0.25), quantile(xs, 0.75), min(xs) if xs else None, max(xs) if xs else None)


def percent_reduction(baseline: float | None, optimized: float | None) -> float | None:
    """(median B − median O) / median B × 100. Số âm là tăng. N/A nếu B không dương hoặc thiếu."""
    if baseline is None or optimized is None or baseline <= 0:
        return None
    return (baseline - optimized) / baseline * 100.0
