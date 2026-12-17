"""Bao ADB: gọi `adb` bằng subprocess, không dùng root, không xóa dữ liệu hệ thống."""
from __future__ import annotations

import os
import shutil
import subprocess
from dataclasses import dataclass
from pathlib import Path


class AdbError(RuntimeError):
    pass


def find_adb() -> str:
    """Tìm adb: ANDROID_HOME/ANDROID_SDK_ROOT, vị trí SDK mặc định trên Windows, rồi PATH."""
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        root = os.environ.get(var)
        if root:
            c = Path(root) / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")
            if c.is_file():
                return str(c)
    local = os.environ.get("LOCALAPPDATA")
    if local:
        c = Path(local) / "Android" / "Sdk" / "platform-tools" / "adb.exe"
        if c.is_file():
            return str(c)
    found = shutil.which("adb")
    if found:
        return found
    raise AdbError("Không tìm thấy adb. Đặt ANDROID_HOME hoặc thêm platform-tools vào PATH.")


@dataclass
class Device:
    serial: str
    state: str
    model: str = ""


class Adb:
    def __init__(self, serial: str | None = None, adb_path: str | None = None, timeout: float = 60.0):
        self.adb = adb_path or find_adb()
        self.serial = serial
        self.timeout = timeout

    # ---- cấp thấp ----
    def _base(self) -> list[str]:
        return [self.adb] + (["-s", self.serial] if self.serial else [])

    def run(self, *args: str, timeout: float | None = None, check: bool = True, text: bool = True) -> subprocess.CompletedProcess:
        cmd = self._base() + list(args)
        try:
            r = subprocess.run(cmd, capture_output=True, text=text, timeout=timeout or self.timeout,
                               encoding="utf-8" if text else None, errors="replace" if text else None)
        except subprocess.TimeoutExpired as e:
            raise AdbError(f"adb quá thời gian ({timeout or self.timeout}s): {' '.join(args)}") from e
        if check and r.returncode != 0:
            raise AdbError(f"adb {' '.join(args)} lỗi ({r.returncode}): {(r.stderr or r.stdout).strip()[:300]}")
        return r

    def shell(self, command: str, timeout: float | None = None, check: bool = True) -> str:
        return self.run("shell", command, timeout=timeout, check=check).stdout

    # ---- thiết bị ----
    def devices(self) -> list[Device]:
        out = subprocess.run([self.adb, "devices", "-l"], capture_output=True, text=True, timeout=30,
                             encoding="utf-8", errors="replace").stdout
        return parse_devices(out)

    def getprop(self, key: str) -> str:
        return self.shell(f"getprop {key}", check=False).strip()

    def pid_of(self, package: str) -> int | None:
        out = self.shell(f"pidof {package}", check=False).strip()
        return int(out.split()[0]) if out and out.split()[0].isdigit() else None

    def is_installed(self, package: str) -> bool:
        return f"package:{package}" in self.shell(f"pm list packages {package}", check=False)

    def package_version(self, package: str) -> str:
        out = self.shell(f"dumpsys package {package}", check=False)
        for line in out.splitlines():
            line = line.strip()
            if line.startswith("versionName="):
                return line.split("=", 1)[1]
        return ""

    def force_stop(self, package: str) -> None:
        self.shell(f"am force-stop {package}")

    def start_main(self, package: str, extras: dict[str, str] | None = None, wait: bool = True) -> str:
        cmd = f"am start {'-W ' if wait else ''}-n {package}/vn.edu.lumagallery.app.MainActivity"
        for k, v in (extras or {}).items():
            cmd += f" --es {k} '{v}'"
        return self.shell(cmd)

    def install(self, apk: Path, reinstall: bool = True) -> None:
        self.run("install", *(["-r"] if reinstall else []), str(apk), timeout=300)

    def grant_media_permissions(self, package: str) -> None:
        for p in ("READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_EXTERNAL_STORAGE", "ACCESS_MEDIA_LOCATION"):
            self.shell(f"pm grant {package} android.permission.{p}", check=False)

    def push(self, local: Path, remote: str) -> None:
        self.run("push", str(local), remote, timeout=3600)

    def pull(self, remote: str, local: Path) -> None:
        self.run("pull", remote, str(local), timeout=600)

    def media_scan(self, remote_dir: str) -> None:
        """Yêu cầu hệ thống quét thư mục (Android 11+ không cần root)."""
        self.shell(f"content call --uri content://media/ --method scan_volume --arg external_primary", check=False)
        self.shell(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://{remote_dir}", check=False)

    def screen_size(self) -> tuple[int, int]:
        out = self.shell("wm size")
        for line in out.splitlines():
            if "size:" in line:
                w, h = line.split(":")[-1].strip().split("x")
                return int(w), int(h)
        raise AdbError(f"Không đọc được wm size: {out!r}")

    def free_bytes(self, path: str = "/sdcard") -> int:
        out = self.shell(f"df -k {path}", check=False).strip().splitlines()
        if len(out) >= 2:
            parts = out[-1].split()
            for tok in parts[1:]:
                if tok.isdigit():
                    # cột: total used available ...
                    nums = [int(t) for t in parts[1:] if t.isdigit()]
                    if len(nums) >= 3:
                        return nums[2] * 1024
        return -1


def parse_devices(text: str) -> list[Device]:
    out = []
    for line in text.splitlines()[1:]:
        line = line.strip()
        if not line or line.startswith("*"):
            continue
        parts = line.split()
        model = next((p.split(":", 1)[1] for p in parts if p.startswith("model:")), "")
        out.append(Device(parts[0], parts[1] if len(parts) > 1 else "", model))
    return out
