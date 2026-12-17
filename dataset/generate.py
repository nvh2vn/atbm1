#!/usr/bin/env python3
"""Sinh bộ dữ liệu thử nghiệm xác định (seed cố định) cho Luma Gallery.

Ảnh được sinh bằng thủ tục (nhiễu nhiều tầng + màu), KHÔNG phải ảnh chụp thật. Mỗi ảnh khác nhau
(không phải một ảnh nhân bản) để cache không "ăn gian". Ghi manifest.json (sha256, kích thước, ngày, album).

Ví dụ:
    py -3 dataset/generate.py --id D02 --count 1000 --seed 2026 --output fixtures/D02
    py -3 dataset/generate.py --id D05 --edge --seed 2026 --output fixtures/D05
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import time
from concurrent.futures import ProcessPoolExecutor
from dataclasses import asdict, dataclass
from datetime import datetime, timedelta
from pathlib import Path

import numpy as np
from PIL import Image

# Cơ cấu mặc định: 30% 1080p, 50% 12MP, 20% khác (PLAN mục 8).
MIX = [
    (0.30, (1920, 1080)),
    (0.50, (4000, 3000)),
    (0.08, (3840, 2160)),
    (0.07, (3000, 4000)),   # dọc
    (0.05, (1280, 720)),
]
ALBUM_SPLIT = [("Camera", 0.80), ("Download", 0.12), ("Zalo", 0.08)]
BASE_DIR = "Pictures/LumaBench"  # đường dẫn tương đối trên thiết bị (dưới /sdcard)


@dataclass
class Entry:
    fixture_id: str
    relative_path: str
    sha256: str
    width: int
    height: int
    mime: str
    bytes: int
    date: str          # ISO 8601, cũng là EXIF DateTimeOriginal và mtime
    album: str
    exif_orientation: int
    kind: str          # photo | png_alpha | huge | rotated | corrupt


def procedural(width: int, height: int, seed: int) -> Image.Image:
    """Ảnh thủ tục: tổng các lớp nhiễu ở nhiều tỉ lệ + gradient, rồi phóng lên kích thước đích."""
    rng = np.random.default_rng(seed)
    small_w, small_h = max(64, width // 8), max(64, height // 8)
    acc = np.zeros((small_h, small_w, 3), dtype=np.float32)
    amp = 1.0
    for octave in range(5):
        gw, gh = 2 << octave, 2 << octave
        layer = rng.random((gh + 1, gw + 1, 3), dtype=np.float32)
        im = Image.fromarray((layer * 255).astype(np.uint8)).resize((small_w, small_h), Image.BICUBIC)
        acc += amp * np.asarray(im, dtype=np.float32) / 255.0
        amp *= 0.55
    acc /= acc.max()
    # gradient nền + vài "vật thể" để có cạnh
    yy, xx = np.mgrid[0:small_h, 0:small_w].astype(np.float32)
    hue = rng.random(3).astype(np.float32)
    grad = (yy / small_h)[..., None] * hue + (xx / small_w)[..., None] * (1 - hue)
    img = np.clip(0.65 * acc + 0.35 * grad, 0, 1)
    for _ in range(int(rng.integers(2, 6))):
        cx, cy = rng.random() * small_w, rng.random() * small_h
        r = (0.05 + rng.random() * 0.2) * min(small_w, small_h)
        mask = ((xx - cx) ** 2 + (yy - cy) ** 2) < r * r
        img[mask] = img[mask] * 0.4 + rng.random(3).astype(np.float32) * 0.6
    base = Image.fromarray((img * 255).astype(np.uint8))
    out = base.resize((width, height), Image.BICUBIC)
    # nhiễu hạt nhẹ để JPEG không quá "sạch"
    noise = (rng.standard_normal((height // 4 + 1, width // 4 + 1, 1)) * 6).astype(np.float32)
    n_img = Image.fromarray(np.clip(128 + noise[..., 0], 0, 255).astype(np.uint8)).resize((width, height), Image.NEAREST)
    arr = np.asarray(out, dtype=np.int16) + (np.asarray(n_img, dtype=np.int16)[..., None] - 128)
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))


def make_exif(date: datetime, orientation: int = 1) -> Image.Exif:
    exif = Image.Exif()
    exif[0x0112] = orientation
    exif[0x010F] = "LumaBench"
    exif[0x0110] = "Synthetic"
    sub = exif.get_ifd(0x8769)
    stamp = date.strftime("%Y:%m:%d %H:%M:%S")
    sub[0x9003] = stamp
    sub[0x9004] = stamp
    exif[0x0132] = stamp
    return exif


def sha256_of(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def pick_size(rng: np.random.Generator) -> tuple[int, int]:
    r = rng.random()
    acc = 0.0
    for p, size in MIX:
        acc += p
        if r < acc:
            return size
    return MIX[-1][1]


def pick_album(rng: np.random.Generator) -> str:
    r = rng.random()
    acc = 0.0
    for name, p in ALBUM_SPLIT:
        acc += p
        if r < acc:
            return name
    return ALBUM_SPLIT[0][0]


def make_dates(count: int, rng: np.random.Generator, end: datetime, days: int = 1100) -> list[datetime]:
    """Ngày giảm dần, gom thành cụm (nhiều ảnh cùng ngày) như thư viện thật."""
    dates: list[datetime] = []
    day = end
    while len(dates) < count:
        n = int(1 + rng.integers(0, 12) * rng.random())
        t = day.replace(hour=22, minute=0, second=0)
        for _ in range(n):
            if len(dates) >= count:
                break
            t -= timedelta(minutes=int(3 + rng.integers(0, 90)))
            dates.append(t)
        day -= timedelta(days=int(1 + rng.integers(0, 6)))
        if (end - day).days > days:
            day = end - timedelta(days=int(rng.integers(0, days)))
    return dates


def write_jpeg(args: tuple) -> dict:
    out_path, w, h, seed, date_iso, orientation, quality = args
    date = datetime.fromisoformat(date_iso)
    img = procedural(w, h, seed)
    Path(out_path).parent.mkdir(parents=True, exist_ok=True)
    img.save(out_path, "JPEG", quality=quality, exif=make_exif(date, orientation).tobytes())
    ts = date.timestamp()
    os.utime(out_path, (ts, ts))
    return {"path": out_path}


def build_regular(out: Path, ds_id: str, count: int, seed: int, workers: int, end: datetime) -> list[Entry]:
    rng = np.random.default_rng(seed)
    dates = make_dates(count, rng, end)
    jobs, meta = [], []
    for i in range(count):
        w, h = pick_size(rng)
        album = pick_album(rng)
        rel = f"{BASE_DIR}/{ds_id}/{album}/IMG_{ds_id}_{i:05d}.jpg"
        jobs.append((str(out / rel), w, h, int(rng.integers(0, 2**31 - 1)), dates[i].isoformat(), 1, 85))
        meta.append((rel, w, h, dates[i], album))
    run_jobs(jobs, workers, label=ds_id)
    return finalize(out, ds_id, meta, kind="photo", mime="image/jpeg", orient=[1] * count)


def run_jobs(jobs: list[tuple], workers: int, label: str) -> None:
    t0 = time.time()
    done = 0
    if workers <= 1:
        for j in jobs:
            write_jpeg(j)
            done += 1
            progress(label, done, len(jobs), t0)
    else:
        with ProcessPoolExecutor(max_workers=workers) as ex:
            for _ in ex.map(write_jpeg, jobs, chunksize=4):
                done += 1
                progress(label, done, len(jobs), t0)
    print()


def progress(label: str, done: int, total: int, t0: float) -> None:
    if done % 25 == 0 or done == total:
        el = time.time() - t0
        eta = el / done * (total - done)
        print(f"\r[{label}] {done}/{total}  {el:5.0f}s  còn ~{eta:5.0f}s", end="", flush=True)


def finalize(out: Path, ds_id: str, meta: list, kind: str, mime: str, orient: list[int]) -> list[Entry]:
    entries = []
    for i, (rel, w, h, date, album) in enumerate(meta):
        p = out / rel
        entries.append(Entry(f"{ds_id}-{i:05d}", rel, sha256_of(p), w, h, mime, p.stat().st_size, date.isoformat(), album, orient[i], kind))
    return entries


def build_edge(out: Path, ds_id: str, seed: int, end: datetime) -> list[Entry]:
    """D05: EXIF xoay, PNG alpha, ảnh rất lớn, ảnh hỏng. (Video cần ffmpeg, xem README.)"""
    rng = np.random.default_rng(seed)
    entries: list[Entry] = []
    n = 0

    def add(rel: str, w: int, h: int, date: datetime, album: str, orient: int, kind: str, mime: str):
        nonlocal n
        p = out / rel
        entries.append(Entry(f"{ds_id}-{n:05d}", rel, sha256_of(p), w, h, mime, p.stat().st_size, date.isoformat(), album, orient, kind))
        n += 1

    base = f"{BASE_DIR}/{ds_id}"
    d = end
    # EXIF orientation 6 và 8 (ảnh dọc lưu ngang), mỗi loại 4 ảnh, 3 kích thước
    for orient in (6, 8, 3):
        for k in range(4):
            d -= timedelta(hours=7)
            rel = f"{base}/Camera/ROT{orient}_{k:02d}.jpg"
            write_jpeg((str(out / rel), 4000, 3000, int(rng.integers(0, 2**31 - 1)), d.isoformat(), orient, 85))
            add(rel, 4000, 3000, d, "Camera", orient, "rotated", "image/jpeg")
    # PNG có alpha (trong thư mục Screenshots để thử lọc ảnh chụp màn hình)
    for k in range(6):
        d -= timedelta(hours=5)
        rel = f"{base}/Screenshots/Screenshot_{k:02d}.png"
        im = procedural(1080, 2400, int(rng.integers(0, 2**31 - 1))).convert("RGBA")
        a = np.asarray(im).copy()
        a[:, :, 3] = np.where(np.arange(a.shape[0])[:, None] % 200 < 120, 255, 90)
        (out / rel).parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(a).save(out / rel, "PNG")
        ts = d.timestamp(); os.utime(out / rel, (ts, ts))
        add(rel, 1080, 2400, d, "Screenshots", 1, "png_alpha", "image/png")
    # Ảnh rất lớn: 50 MP (≈190 MiB nếu giải mã nguyên), 8165×6124
    for k in range(3):
        d -= timedelta(days=1)
        rel = f"{base}/Camera/HUGE_{k:02d}.jpg"
        write_jpeg((str(out / rel), 8165, 6124, int(rng.integers(0, 2**31 - 1)), d.isoformat(), 1, 80))
        add(rel, 8165, 6124, d, "Camera", 1, "huge", "image/jpeg")
    # Ảnh hỏng: JPEG bị cắt cụt
    for k in range(2):
        d -= timedelta(days=1)
        rel = f"{base}/Download/CORRUPT_{k:02d}.jpg"
        tmp = out / rel
        write_jpeg((str(tmp), 3000, 2000, int(rng.integers(0, 2**31 - 1)), d.isoformat(), 1, 85))
        data = tmp.read_bytes()
        tmp.write_bytes(data[: len(data) // 3])
        ts = d.timestamp(); os.utime(tmp, (ts, ts))
        add(rel, 3000, 2000, d, "Download", 1, "corrupt", "image/jpeg")
    # Một ít ảnh thường để lẫn
    for k in range(8):
        d -= timedelta(hours=11)
        rel = f"{base}/Camera/IMG_{ds_id}_{k:05d}.jpg"
        w, h = pick_size(rng)
        write_jpeg((str(out / rel), w, h, int(rng.integers(0, 2**31 - 1)), d.isoformat(), 1, 85))
        add(rel, w, h, d, "Camera", 1, "photo", "image/jpeg")
    entries.extend(make_videos(out, ds_id, rng, end, n))
    return entries


def estimate_gb(count: int) -> float:
    # ~1.0 MB trung bình mỗi ảnh theo cơ cấu mặc định (ước lượng thô; kiểm tra bằng --dry-run)
    return count * 1.0 / 1024


def make_videos(out: Path, ds_id: str, rng: np.random.Generator, end: datetime, start_index: int, count: int = 3) -> list[Entry]:
    """Video ngắn bằng ffmpeg (nếu có). Mẫu thử testsrc2, H.264 720p 4 giây. Không có ffmpeg thì bỏ qua."""
    ff = shutil.which("ffmpeg")
    if not ff:
        print("Không tìm thấy ffmpeg: bỏ qua video (kịch bản S10 sẽ không chạy).")
        return []
    entries: list[Entry] = []
    d = end - timedelta(days=40)
    for k in range(count):
        d -= timedelta(days=2)
        rel = f"{BASE_DIR}/{ds_id}/Camera/VID_{ds_id}_{k:02d}.mp4"
        p = out / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        src = ["testsrc2", "mandelbrot", "gradients"][k % 3]
        spec = f"{src}=size=1280x720:rate=30"
        r = subprocess.run([ff, "-y", "-loglevel", "error", "-f", "lavfi", "-i", spec, "-t", "4", "-c:v", "libx264",
                            "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(p)], capture_output=True, text=True)
        if r.returncode != 0 or not p.is_file():
            print("ffmpeg lỗi:", r.stderr[:200])
            continue
        ts = d.timestamp(); os.utime(p, (ts, ts))
        entries.append(Entry(f"{ds_id}-{start_index + k:05d}", rel, sha256_of(p), 1280, 720, "video/mp4", p.stat().st_size,
                             d.isoformat(), "Camera", 1, "video"))
    return entries


def main() -> int:
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8")
        except Exception:
            pass
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--id", required=True, help="Mã bộ dữ liệu, ví dụ D02")
    ap.add_argument("--count", type=int, default=0, help="Số ảnh (bỏ qua với --edge)")
    ap.add_argument("--edge", action="store_true", help="Sinh bộ biên D05")
    ap.add_argument("--seed", type=int, default=2026)
    ap.add_argument("--output", required=True, type=Path)
    ap.add_argument("--workers", type=int, default=max(1, (os.cpu_count() or 2) - 1))
    ap.add_argument("--end-date", default="2026-12-01", help="Ngày mới nhất (ISO)")
    ap.add_argument("--max-gb", type=float, default=0, help="Từ chối nếu ước lượng vượt giá trị này (0 = không giới hạn)")
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    if not a.edge and a.count <= 0:
        ap.error("--count phải > 0 (hoặc dùng --edge)")
    est = estimate_gb(a.count) if not a.edge else 0.7
    free = shutil.disk_usage(a.output.parent if a.output.parent.exists() else Path(".")).free / 2**30
    print(f"Ước lượng ~{est:.1f} GB, ổ còn trống {free:.1f} GB")
    if a.max_gb and est > a.max_gb or est * 1.5 > free:
        print("Từ chối: không đủ dung lượng an toàn hoặc vượt --max-gb", file=sys.stderr)
        return 2
    if a.dry_run:
        return 0
    if a.output.exists() and any(a.output.iterdir()):
        print(f"Từ chối: {a.output} đã có dữ liệu. Xóa thủ công nếu muốn sinh lại.", file=sys.stderr)
        return 2
    a.output.mkdir(parents=True, exist_ok=True)
    end = datetime.fromisoformat(a.end_date)
    entries = build_edge(a.output, a.id, a.seed, end) if a.edge else build_regular(a.output, a.id, a.count, a.seed, a.workers, end)
    manifest = {
        "dataset_id": a.id,
        "seed": a.seed,
        "generator": "dataset/generate.py",
        "synthetic": True,
        "note": "Ảnh sinh bằng thủ tục, không phải ảnh chụp thật.",
        "base_dir": BASE_DIR,
        "count": len(entries),
        "total_bytes": sum(e.bytes for e in entries),
        "entries": [asdict(e) for e in entries],
    }
    body = json.dumps(manifest, ensure_ascii=False, indent=1)
    (a.output / "manifest.json").write_text(body, encoding="utf-8")
    print(f"Xong: {len(entries)} tệp, {manifest['total_bytes'] / 2**20:.0f} MiB. manifest sha256="
          f"{hashlib.sha256(body.encode()).hexdigest()[:16]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
