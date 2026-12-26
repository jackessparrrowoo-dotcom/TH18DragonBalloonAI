"""Optional PyTorch structure detector training scaffold for TH18 screenshots.

This script is a clean starting template for players/developers who label their own
Clash of Clans screenshots (e.g. via CVAT / LabelImg) and want to export a lightweight
model to TensorFlow Lite / ONNX for on-device inference.

No pre-trained weights are bundled and no accuracy is claimed.
"""
from __future__ import annotations

from pathlib import Path

CLASSES = [
    "town_hall",
    "gold_storage",
    "elixir_storage",
    "collector_mine",
    "defense",
    "wall",
    "resource_building",
]


def build_model(num_classes: int = len(CLASSES)):
    try:
        import torch.nn as nn
    except ImportError as exc:
        raise RuntimeError(
            "PyTorch is optional and not installed. Run: pip install torch torchvision"
        ) from exc

    return nn.Sequential(
        nn.Conv2d(3, 16, kernel_size=3, stride=2, padding=1),
        nn.BatchNorm2d(16),
        nn.ReLU(inplace=True),
        nn.Conv2d(16, 32, kernel_size=3, stride=2, padding=1),
        nn.BatchNorm2d(32),
        nn.ReLU(inplace=True),
        nn.Conv2d(32, 64, kernel_size=3, stride=2, padding=1),
        nn.BatchNorm2d(64),
        nn.ReLU(inplace=True),
        nn.AdaptiveAvgPool2d((1, 1)),
        nn.Flatten(),
        nn.Linear(64, num_classes),
    )


def main() -> None:
    out_dir = Path("artifacts")
    out_dir.mkdir(exist_ok=True)
    print(f"TH18 detector training scaffold ready for {len(CLASSES)} classes: {CLASSES}")
    print("Label screenshots into dataset/<class_name>/*.png before running training.")


if __name__ == "__main__":
    main()
