"""Kịch bản điều khiển bằng `adb shell input` (chuẩn hóa theo tọa độ tương đối màn hình, không sleep ngẫu nhiên).

Kịch bản đa chạm (chụm: S06, S08, S19) và kéo chọn (S16) cần UiAutomator: chạy trong module `macrobenchmark/`.
CHƯA KIỂM CHỨNG TRÊN THIẾT BỊ: các tọa độ dựa trên bố cục trong docs/design (lưới 3 cột, thanh nổi ở đáy).
"""
from __future__ import annotations

import re
import time
from dataclasses import dataclass
from typing import Callable

from benchmark.adb_client import Adb


@dataclass
class Ctx:
    adb: Adb
    package: str
    width: int
    height: int
    duration_s: float
    sleep: Callable[[float], None] = time.sleep

    # ---- tọa độ tương đối ----
    def x(self, f: float) -> int: return int(self.width * f)
    def y(self, f: float) -> int: return int(self.height * f)

    def swipe(self, x1: float, y1: float, x2: float, y2: float, ms: int = 250) -> None:
        self.adb.shell(f"input swipe {self.x(x1)} {self.y(y1)} {self.x(x2)} {self.y(y2)} {ms}")

    def tap(self, xf: float, yf: float) -> None:
        self.adb.shell(f"input tap {self.x(xf)} {self.y(yf)}")

    def back(self) -> None:
        self.adb.shell("input keyevent KEYCODE_BACK")

    def photo_tiles(self) -> list[tuple[int, int]]:
        """Tâm các ô ảnh đang hiển thị, theo thứ tự trên→dưới, trái→phải (qua uiautomator dump)."""
        xml = self.adb.shell("uiautomator dump /dev/tty", timeout=30, check=False)
        pts = []
        for m in re.finditer(r'content-desc="(?:Ảnh|Video), [^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
            x1, y1, x2, y2 = map(int, m.groups())
            if x2 - x1 > 30 and y2 - y1 > 30:
                pts.append(((x1 + x2) // 2, (y1 + y2) // 2))
        return sorted(set(pts), key=lambda p: (p[1], p[0]))


def scroll_for(ctx: Ctx, seconds: float, down_ratio: float = 1.0) -> int:
    """Vuốt liên tục theo chu kỳ cố định. Trả về số lần vuốt (ghi lại để so lượng công việc)."""
    n = 0
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        ctx.swipe(0.5, 0.78, 0.5, 0.22, 220)
        n += 1
        ctx.sleep(0.05)
    return n


def s03_scroll(ctx: Ctx) -> dict:
    return {"swipes": scroll_for(ctx, ctx.duration_s)}


def s04_scroll_back_forth(ctx: Ctx) -> dict:
    """Cuộn xuống 10 lần rồi quay lại đúng 10 lần, lặp tới hết thời lượng."""
    swipes = 0
    end = time.monotonic() + ctx.duration_s
    while time.monotonic() < end:
        for _ in range(10):
            ctx.swipe(0.5, 0.78, 0.5, 0.22, 220); swipes += 1
        for _ in range(10):
            ctx.swipe(0.5, 0.22, 0.5, 0.78, 220); swipes += 1
    return {"swipes": swipes}


def s05_open_and_swipe(ctx: Ctx, count: int = 30) -> dict:
    opened = 0
    for _ in range(count):
        tiles = ctx.photo_tiles()
        if not tiles:
            break
        x, y = tiles[min(len(tiles) - 1, opened % 6)]
        ctx.adb.shell(f"input tap {x} {y}")
        ctx.sleep(0.8)
        for _ in range(3):
            ctx.swipe(0.85, 0.5, 0.15, 0.5, 180)
            ctx.sleep(0.25)
        ctx.back()
        ctx.sleep(0.5)
        ctx.swipe(0.5, 0.6, 0.5, 0.4, 200)  # nhích lưới để ô khác lộ ra
        opened += 1
    return {"opened": opened}


def s07_open_back_cycles(ctx: Ctx, cycles: int = 50) -> dict:
    """Mở/đóng ảnh nhiều vòng, xen kẽ Home→quay lại và xoay màn hình (kiểm tra xu hướng PSS/leak)."""
    done = 0
    for i in range(cycles):
        tiles = ctx.photo_tiles()
        if not tiles:
            break
        x, y = tiles[0]
        ctx.adb.shell(f"input tap {x} {y}")
        ctx.sleep(0.7)
        ctx.back()
        ctx.sleep(0.4)
        if i % 10 == 9:
            ctx.adb.shell("input keyevent KEYCODE_HOME")
            ctx.sleep(1.0)
            ctx.adb.shell(f"monkey -p {ctx.package} -c android.intent.category.LAUNCHER 1")
            ctx.sleep(1.0)
        if i % 25 == 24:
            ctx.adb.shell("settings put system user_rotation 1")
            ctx.sleep(0.8)
            ctx.adb.shell("settings put system user_rotation 0")
            ctx.sleep(0.8)
        done += 1
    return {"cycles": done}


def s13_hero_open_close(ctx: Ctx, count: int = 30) -> dict:
    opened = 0
    for i in range(count):
        tiles = ctx.photo_tiles()
        if not tiles:
            break
        x, y = tiles[i % len(tiles)]
        ctx.adb.shell(f"input tap {x} {y}")
        ctx.sleep(0.9)
        ctx.back()
        ctx.sleep(0.6)
        opened += 1
    return {"opened": opened}


def s14_open_swipe_down_close(ctx: Ctx, count: int = 50) -> dict:
    done = 0
    for _ in range(count):
        tiles = ctx.photo_tiles()
        if not tiles:
            break
        x, y = tiles[0]
        ctx.adb.shell(f"input tap {x} {y}")
        ctx.sleep(0.8)
        ctx.swipe(0.5, 0.35, 0.5, 0.85, 260)  # kéo xuống để đóng
        ctx.sleep(0.7)
        done += 1
    return {"cycles": done}


def s15_scrubber(ctx: Ctx, repeats: int = 5) -> dict:
    """Kéo thanh thời gian ở mép phải từ trên xuống dưới trong 2 giây rồi ngược lại."""
    ctx.swipe(0.5, 0.78, 0.5, 0.22, 200)  # cuộn một chút để thanh kéo xuất hiện
    ctx.sleep(0.3)
    for _ in range(repeats):
        ctx.swipe(0.985, 0.16, 0.985, 0.84, 2000)
        ctx.sleep(0.6)
        ctx.swipe(0.985, 0.84, 0.985, 0.16, 2000)
        ctx.sleep(0.6)
    return {"drags": repeats * 2}


def s17_viewer_fast_swipe(ctx: Ctx, swipes: int = 50) -> dict:
    tiles = ctx.photo_tiles()
    if not tiles:
        return {"swipes": 0}
    ctx.adb.shell(f"input tap {tiles[0][0]} {tiles[0][1]}")
    ctx.sleep(0.9)
    for _ in range(swipes):
        ctx.swipe(0.9, 0.5, 0.1, 0.5, 120)
        ctx.sleep(0.1)
    ctx.back()
    return {"swipes": swipes}


def s18_filmstrip(ctx: Ctx, repeats: int = 5) -> dict:
    tiles = ctx.photo_tiles()
    if not tiles:
        return {"drags": 0}
    ctx.adb.shell(f"input tap {tiles[0][0]} {tiles[0][1]}")
    ctx.sleep(0.9)
    for _ in range(repeats):
        ctx.swipe(0.85, 0.855, 0.15, 0.855, 600)  # dải thumbnail nằm trên thanh hành động
        ctx.sleep(0.5)
    ctx.back()
    return {"drags": repeats}


# Kịch bản chạy được bằng adb. Các kịch bản khác (S06, S08, S16, S19) nằm trong module Macrobenchmark.
ADB_SCENARIOS: dict[str, Callable[[Ctx], dict]] = {
    "S03": s03_scroll,
    "S04": s04_scroll_back_forth,
    "S05": s05_open_and_swipe,
    "S07": s07_open_back_cycles,
    "S13": s13_hero_open_close,
    "S14": s14_open_swipe_down_close,
    "S15": s15_scrubber,
    "S17": s17_viewer_fast_swipe,
    "S18": s18_filmstrip,
}
STARTUP_SCENARIOS = {"S01", "S02"}
