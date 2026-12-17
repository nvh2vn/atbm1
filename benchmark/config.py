"""Đọc và kiểm tra cấu hình chạy. Cấu hình được in ra trước khi chạy và lưu cùng kết quả."""
from __future__ import annotations

import json
from dataclasses import dataclass, field
from pathlib import Path

PKG_BASE = "vn.edu.lumagallery"
CACHE_STATES = ("app-cold", "app-disk-cold", "warm-disk", "warm-memory")
BUILD_TYPES = ("release", "benchmark")


class ConfigError(ValueError):
    pass


@dataclass
class RunConfig:
    device_serial: str | None
    datasets: dict[str, str]                 # dataset_id → thư mục fixtures cục bộ
    dataset_id: str
    apk_dir: Path
    build_type: str = "benchmark"
    scenarios: list[str] = field(default_factory=lambda: ["S03"])
    repetitions: int = 7
    warmup: int = 1
    cache_state: str = "app-cold"
    sample_interval_s: float = 1.5
    seed: int = 2026
    expected_media_count: int | None = None
    opt_config: str = "all"                  # chuỗi "O1,O2,…" hoặc "all"; chỉ build benchmark dùng
    cooldown_s: float = 20.0
    max_battery_temp_c: float = 38.0
    timeouts_s: dict[str, float] = field(default_factory=lambda: {"scenario": 180.0, "startup": 30.0})
    scenario_duration_s: float = 60.0

    @property
    def flavors(self) -> tuple[str, str]:
        return ("baseline", "optimized")

    def package(self, flavor: str) -> str:
        return f"{PKG_BASE}.{flavor}"

    def apk_path(self, flavor: str) -> Path:
        return self.apk_dir / flavor / self.build_type / f"app-{flavor}-{self.build_type}.apk"


def load_config(path: Path) -> RunConfig:
    raw = json.loads(Path(path).read_text(encoding="utf-8"))
    try:
        cfg = RunConfig(
            device_serial=raw.get("deviceSerial"),
            datasets=raw["datasets"],
            dataset_id=raw["datasetId"],
            apk_dir=Path(raw["apkDir"]),
            build_type=raw.get("buildType", "benchmark"),
            scenarios=raw.get("scenarios", ["S03"]),
            repetitions=int(raw.get("repetitions", 7)),
            warmup=int(raw.get("warmup", 1)),
            cache_state=raw.get("cacheState", "app-cold"),
            sample_interval_s=float(raw.get("sampleIntervalSec", 1.5)),
            seed=int(raw.get("seed", 2026)),
            expected_media_count=raw.get("expectedMediaCount"),
            opt_config=raw.get("optConfig", "all"),
            cooldown_s=float(raw.get("cooldownSec", 20)),
            max_battery_temp_c=float(raw.get("maxBatteryTempC", 38.0)),
            scenario_duration_s=float(raw.get("scenarioDurationSec", 60)),
        )
    except KeyError as e:
        raise ConfigError(f"Thiếu khóa bắt buộc trong cấu hình: {e}") from e
    validate(cfg)
    return cfg


def validate(cfg: RunConfig) -> None:
    if cfg.build_type not in BUILD_TYPES:
        raise ConfigError(f"buildType phải là một trong {BUILD_TYPES}")
    if cfg.cache_state not in CACHE_STATES:
        raise ConfigError(f"cacheState phải là một trong {CACHE_STATES}")
    if cfg.dataset_id not in cfg.datasets:
        raise ConfigError(f"datasetId {cfg.dataset_id!r} chưa khai báo trong 'datasets'")
    if cfg.repetitions < 1:
        raise ConfigError("repetitions phải >= 1")
    if cfg.repetitions < 5:
        # Cho phép (pilot), nhưng người dùng cần biết đây không đủ cho kết quả chính thức.
        pass
    if cfg.sample_interval_s < 0.5:
        raise ConfigError("sampleIntervalSec quá nhỏ (< 0.5s) sẽ làm nhiễu phép đo")
    if cfg.build_type == "release" and cfg.opt_config.lower() != "all":
        raise ConfigError("Build release luôn dùng toàn bộ kỹ thuật; dùng buildType=benchmark để ablation")
