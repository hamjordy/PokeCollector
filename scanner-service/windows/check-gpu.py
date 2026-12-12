"""Read-only CUDA/PyTorch diagnostic for the Windows scanner host.

This script does not install packages, download weights, or start card inference.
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
    "cuda_smoke_test": False,
    "cuda_smoke_test_error": None,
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
            # Exercise an actual CUDA kernel; detection alone is not enough.
            left = torch.randn((512, 512), device="cuda")
            right = torch.randn((512, 512), device="cuda")
            result = left @ right
            torch.cuda.synchronize()
            report["cuda_smoke_test"] = tuple(result.shape) == (512, 512)
            report["next_step"] = (
                "CUDA compute works; model/index licensing and integrity checks remain."
                if report["cuda_smoke_test"]
                else "CUDA operation returned an unexpected result shape."
            )
        else:
            report["next_step"] = (
                "PyTorch is installed but CUDA is unavailable; check the PyTorch wheel, "
                "NVIDIA driver, and CUDA compatibility."
            )
    except Exception as exc:  # diagnostic only; avoid a traceback wall on Windows
        report["cuda_smoke_test_error"] = f"{type(exc).__name__}: {exc}"
        report["next_step"] = f"PyTorch/CUDA diagnostic failed: {type(exc).__name__}: {exc}"
else:
    report["next_step"] = (
        "PyTorch is not installed in this environment. "
        "No GPU inference dependencies have been installed."
    )

print(json.dumps(report, indent=2))
