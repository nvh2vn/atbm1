"""Kiểm thử parser.

LƯU Ý (SYNTHETIC): các mẫu dưới đây được viết tay theo định dạng trong mã nguồn AOSP
(frameworks/base/core/java/android/app/ActivityThread.java, dumpMemInfoTable) để kiểm thử logic parser.
Chưa có log thu từ thiết bị thật. Khi có thiết bị, thêm mẫu thật vào benchmark/tests/fixtures/ và đổi nhãn.
Không dùng các mẫu này làm số liệu báo cáo.
"""
import pytest

from benchmark.parsers.meminfo import MeminfoParseError, parse_meminfo
from benchmark.parsers.proc_cpu import parse_proc_stat_cpu_ticks, ticks_to_ms
from benchmark.stats import percent_reduction, quantile, summarize

SYNTHETIC_MEMINFO = """Applications Memory Usage (in Kilobytes):
Uptime: 100 Realtime: 100

** MEMINFO in pid 1234 [vn.edu.lumagallery.baseline] **
                   Pss  Private  Private  SwapPss      Rss     Heap     Heap     Heap
                 Total    Dirty    Clean    Dirty    Total     Size    Alloc     Free
                ------   ------   ------   ------   ------   ------   ------   ------
  Native Heap    30000    29900        0        0    31000    40000    35000     5000
  Dalvik Heap     8000     7900        0        0     9000    12000     9000     3000
        TOTAL   250000   200000    20000        5   300000    52000    44000     8000

 App Summary
                       Pss(KB)                        Rss(KB)
                        ------                         ------
           Java Heap:     8000                          9000
         Native Heap:    30000                         31000
                Code:    20000                         40000
               Stack:      500                           500
            Graphics:   150000                        150000
       Private Other:    12000
              System:    29500
             Unknown:                                    1000

           TOTAL PSS:   250000            TOTAL RSS:   300000       TOTAL SWAP PSS:        5
"""


def test_parse_meminfo_summary():
    m = parse_meminfo(SYNTHETIC_MEMINFO)
    assert m.total_pss_kib == 250000
    assert m.total_rss_kib == 300000
    assert m.swap_pss_kib == 5
    assert m.java_heap_kib == 8000
    assert m.native_heap_kib == 30000
    assert m.graphics_kib == 150000
    assert m.system_kib == 29500


def test_parse_meminfo_falls_back_to_total_row():
    m = parse_meminfo("        TOTAL   12345   10000    2000        0    13000    10000     9000     1000\n")
    assert m.total_pss_kib == 12345
    assert m.total_rss_kib is None


def test_parse_meminfo_errors_are_explicit_not_zero():
    with pytest.raises(MeminfoParseError):
        parse_meminfo("No process found for: foo")
    with pytest.raises(MeminfoParseError):
        parse_meminfo("garbage")


def test_proc_stat_with_spaces_in_name():
    line = "4321 (luma gallery) S 1 4321 4321 0 -1 4194560 1000 0 0 0 150 50 0 0 20 0 30 0 100 1000000 5000 18446744073709551615"
    assert parse_proc_stat_cpu_ticks(line) == 200
    assert ticks_to_ms(200) == 2000.0


def test_stats():
    s = summarize([1, 2, 3, 4, 5])
    assert s.median == 3 and s.q1 == 2 and s.q3 == 4 and s.iqr == 2
    assert quantile([10], 0.9) == 10
    assert summarize([]).median is None


def test_percent_reduction_rules():
    assert percent_reduction(100, 70) == pytest.approx(30.0)
    assert percent_reduction(100, 120) == pytest.approx(-20.0)
    assert percent_reduction(0, 5) is None
    assert percent_reduction(None, 5) is None
