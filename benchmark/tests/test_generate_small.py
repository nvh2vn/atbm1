"""Kiểm tra bộ sinh dữ liệu ở quy mô nhỏ: xác định (seed), manifest đúng schema, EXIF ngày khớp."""
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
GEN = ROOT / "dataset" / "generate.py"


def run_gen(out: Path, count=6, seed=7):
    # ảnh nhỏ để test nhanh: dùng --count nhỏ; cơ cấu mặc định gồm ảnh 12MP nhưng 6 ảnh vẫn chạy vài giây
    r = subprocess.run([sys.executable, "-I", str(GEN), "--id", "D99", "--count", str(count), "--seed", str(seed),
                        "--output", str(out), "--workers", "1"], capture_output=True, text=True)
    assert r.returncode == 0, r.stderr + r.stdout


def test_manifest_and_determinism(tmp_path):
    a, b = tmp_path / "a", tmp_path / "b"
    run_gen(a)
    run_gen(b)
    ma = json.loads((a / "manifest.json").read_text(encoding="utf-8"))
    mb = json.loads((b / "manifest.json").read_text(encoding="utf-8"))
    assert ma["count"] == 6 and ma["synthetic"] is True
    # cùng seed → cùng nội dung (sha256) và cùng ngày
    assert [e["sha256"] for e in ma["entries"]] == [e["sha256"] for e in mb["entries"]]
    assert [e["date"] for e in ma["entries"]] == [e["date"] for e in mb["entries"]]
    # ngày giảm dần (thứ tự hiển thị mới → cũ)
    dates = [e["date"] for e in ma["entries"]]
    assert dates == sorted(dates, reverse=True)
    # EXIF DateTimeOriginal khớp manifest
    e0 = ma["entries"][0]
    img = Image.open(a / e0["relative_path"])
    assert img.size == (e0["width"], e0["height"])
    stamp = img.getexif().get_ifd(0x8769)[0x9003]
    assert stamp.replace(":", "-", 2).replace(" ", "T") == e0["date"][:19]


def test_different_seed_gives_different_content(tmp_path):
    a, b = tmp_path / "a", tmp_path / "b"
    run_gen(a, seed=1)
    run_gen(b, seed=2)
    ha = [e["sha256"] for e in json.loads((a / "manifest.json").read_text(encoding="utf-8"))["entries"]]
    hb = [e["sha256"] for e in json.loads((b / "manifest.json").read_text(encoding="utf-8"))["entries"]]
    assert set(ha).isdisjoint(hb)
    assert len(set(ha)) == len(ha)  # ảnh trong một bộ không trùng nhau
