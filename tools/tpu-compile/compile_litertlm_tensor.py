#!/usr/bin/env python3
# Copyright 2026 Kestrel AI contributors
# Licensed under the Apache License, Version 2.0.
"""Compile the TPU parts of an uncompiled LiteRT-LM bundle for a Google Tensor chip.

Pipeline (all official Google tools):
  1. `litert-lm-builder unpack`  -> one .tflite per section + model.toml recipe
  2. `ai_edge_litert.aot.aot_compile` on the chosen sections (Google Tensor target)
  3. point model.toml at the compiled files and `litert-lm-builder toml ... output ...`

Requires Linux x86_64, `ai-edge-litert`, `litert-lm-builder` and the Google Tensor
compiler plugin (`ai-edge-litert-sdk-google-tensor`, installed with GOOGLE_TENSOR_SDK_BETA
pointing at the Tensor ML SDK tarball). See README.md.

Example (Gemma 4 E2B, Pixel 11 / Tensor G6, Google's 8-bit settings):
  python3 compile_litertlm_tensor.py \
    --input gemma-4-E2B-it_NPU_Uncompiled.litertlm \
    --target Tensor_G6 \
    --extra-options gemma-4-E2B-it_w8a16_Google_Tensor_G6.pb \
    --sections prefill_decode,vision_encoder,audio_encoder_hw \
    --large-model-support \
    --output gemma-4-E2B-it_kestrel_Google_Tensor_G6.litertlm
"""

from __future__ import annotations

import argparse
import os
import pathlib
import re
import shutil
import subprocess
import sys
import time

DEFAULT_SECTIONS = "prefill_decode,vision_encoder,audio_encoder_hw"


def run(cmd: list[str], cwd: pathlib.Path | None = None) -> None:
  print("+", " ".join(cmd), flush=True)
  subprocess.run(cmd, check=True, cwd=cwd)


def builder() -> str:
  exe = shutil.which("litert-lm-builder")
  if not exe:
    sys.exit("litert-lm-builder not found: pip install litert-lm-builder")
  return exe


def unpack(src: pathlib.Path, out: pathlib.Path) -> pathlib.Path:
  if out.exists():
    shutil.rmtree(out)
  run([builder(), "unpack", "--input", str(src), "--output", str(out)])
  toml = out / "model.toml"
  if not toml.exists():
    sys.exit(f"unpack produced no model.toml in {out}")
  return toml


def section_files(toml_text: str) -> dict[str, str]:
  """model_type -> data_path for TFLite sections in an unpacked model.toml."""
  files: dict[str, str] = {}
  for block in toml_text.split("[[section]]")[1:]:
    mt = re.search(r'model_type\s*=\s*"([^"]+)"', block)
    dp = re.search(r'data_path\s*=\s*"([^"]+)"', block)
    st = re.search(r'section_type\s*=\s*"([^"]+)"', block)
    if mt and dp and st and st.group(1) == "TFLiteModel":
      files[mt.group(1)] = dp.group(1)
  return files


def compile_section(
    tflite: pathlib.Path, target_name: str, work: pathlib.Path, args: argparse.Namespace
) -> pathlib.Path:
  os.environ.setdefault("GOOGLE_TENSOR_BACKEND_ENABLED", "1")  # before importing LiteRT AOT
  from ai_edge_litert.aot import aot_compile as aot_lib  # pylint: disable=import-outside-toplevel
  from ai_edge_litert.aot.vendors.google_tensor import target as gt_target  # pylint: disable=import-outside-toplevel

  kwargs = {}
  if args.extra_options:
    kwargs["google_tensor_extra_options_path"] = str(pathlib.Path(args.extra_options).resolve())
  if args.large_model_support:
    kwargs["google_tensor_enable_large_model_support"] = True
  if args.enable_4bit:
    kwargs["google_tensor_enable_4bit_compilation"] = True
  if args.truncation_type:
    kwargs["google_tensor_truncation_type"] = args.truncation_type
  if args.sharding_intensity:
    kwargs["google_tensor_sharding_intensity"] = args.sharding_intensity

  out_dir = work / f"compiled_{tflite.stem}"
  out_dir.mkdir(parents=True, exist_ok=True)
  t0 = time.time()
  result = aot_lib.aot_compile(
      str(tflite.resolve()),
      output_dir=str(out_dir / "intermediate"),
      target=gt_target.Target(gt_target.SocModel(target_name)),
      keep_going=False,
      **kwargs,
  )
  print(result.compilation_report(), flush=True)
  result.export(str(out_dir), model_name=tflite.stem)
  produced = sorted(out_dir.glob(f"{tflite.stem}_*{target_name}*.tflite"))
  if not produced:
    sys.exit(f"no compiled output for {tflite.name} in {out_dir}")
  print(f"compiled {tflite.name} in {time.time() - t0:.0f}s -> {produced[0].name}", flush=True)
  return produced[0]


def main() -> None:
  p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
  p.add_argument("--input", required=True, help="uncompiled .litertlm")
  p.add_argument("--output", required=True, help="compiled .litertlm to write")
  p.add_argument("--target", default="Tensor_G6", choices=["Tensor_G5", "Tensor_G6"])
  p.add_argument("--sections", default=DEFAULT_SECTIONS, help="comma-separated model_types to compile")
  p.add_argument("--extra-options", help="Google Tensor compiler options file (.pb) shipped with the model")
  p.add_argument("--large-model-support", action="store_true", help="needed for sections > 2 GB")
  p.add_argument("--enable-4bit", action="store_true")
  p.add_argument("--truncation-type", choices=["auto", "bfloat16", "half", "no_truncation"])
  p.add_argument("--sharding-intensity", choices=["minimal", "moderate", "extensive", "maximum"])
  p.add_argument("--work-dir", default="tpu_compile_work")
  args = p.parse_args()

  src = pathlib.Path(args.input).resolve()
  work = pathlib.Path(args.work_dir).resolve()
  work.mkdir(parents=True, exist_ok=True)
  unpacked = work / "unpacked"
  toml_path = unpack(src, unpacked)
  toml_text = toml_path.read_text()
  files = section_files(toml_text)
  print("sections:", ", ".join(files), flush=True)

  wanted = [s.strip() for s in args.sections.split(",") if s.strip()]
  missing = [s for s in wanted if s not in files]
  if missing:
    sys.exit(f"sections not in bundle: {missing}; available: {list(files)}")

  for model_type in wanted:
    original = unpacked / files[model_type]
    compiled = compile_section(original, args.target, work, args)
    dest = unpacked / compiled.name
    shutil.move(str(compiled), dest)
    toml_text = toml_text.replace(f'data_path = "{files[model_type]}"', f'data_path = "{dest.name}"')

  toml_path.write_text(toml_text)
  out = pathlib.Path(args.output).resolve()
  run([builder(), "toml", "--path", str(toml_path), "output", "--path", str(out)], cwd=unpacked)
  print(f"\nwrote {out} ({out.stat().st_size / 1e9:.2f} GB)")


if __name__ == "__main__":
  main()
