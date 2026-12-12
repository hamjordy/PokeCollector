"""Read-only CUDA/PyTorch diagnostic for the user's Windows scanner host.

This script does not install packages, download weights, or start inference.
"""
from __future__ import annotations

import importlib.util
import json
import platform
import sys


report = {
    "python": sys.version.split()[0],
    "platform": platform.platform(),
    "torch_installed": importlib.util.find_spec("torch") is not None,
    "torch_version": None,
    "cuda_build": None,
    "cuda_available": False,
    "gpu_name": None,
    "next_step": None,
}

if report["torch_installed"]:
    try:
        import torch

        report["torch_version"] = torch.__version__
        report["cuda_build"] = torch.version.cuda
        report["cuda_available"] = bool(torch.cuda.is_available())
        if report["cuda_available"]:
            report["gpu_name"] = torch.cuda.get_device_name(0)
            report["next_step"] = "CUDA is visible to PyTorch; model/license checks remain."
        else:
            report["next_step"] = (
                "PyTorch is installed but CUDA is unavailable; check the PyTorch wheel, "
                "NVIDIA driver, and CUDA compatibility."
            )
    except Exception as exc:  # diagnostic only; avoid a traceback wall on Windows
        report["next_step"] = f"PyTorch import failed: {type(exc).__name__}: {exc}"
else:
    report["next_step"] = (
        "PyTorch is not installed in this local smoke-test environment. "
        "No GPU inference dependencies have been installed yet."
    )

print(json.dumps(report, indent=2))
