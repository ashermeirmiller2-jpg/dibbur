#!/usr/bin/env python3
"""
Export a fine-tuned NVIDIA NeMo Parakeet TDT 0.6B v3 (.nemo) checkpoint
(e.g., your Yeshivish/Hebrew/English Parakeet B1.0) into an INT8 ONNX bundle
ready for 1-tap import into the Dibbur Android app (sherpa-onnx nemo_transducer).

Usage (in Colab / GPU / Linux with nemo_toolkit + onnxruntime installed):
    python3 export_parakeet_b1_to_sherpa.py \
        --nemo /path/to/parakeet-b1.nemo \
        --out dibbur-parakeet-b1-int8.tar.bz2
"""
import argparse
import os
import shutil
import subprocess
import tarfile
import tempfile
from pathlib import Path


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--nemo", required=True, help="Path to fine-tuned Parakeet TDT .nemo file")
    parser.add_argument("--out", default="dibbur-parakeet-b1-int8.tar.bz2", help="Output .tar.bz2 archive")
    args = parser.parse_args()

    work_dir = Path(tempfile.mkdtemp(prefix="dibbur_export_"))
    try:
        # Step 1: Export encoder.onnx, decoder.onnx, joiner.onnx, tokens.txt via sherpa-onnx official exporter
        import nemo.collections.asr as nemo_asr
        import onnx
        from onnxruntime.quantization import QuantType, quantize_dynamic

        print(f"Loading NeMo model: {args.nemo}")
        model = nemo_asr.models.ASRModel.restore_from(args.nemo, map_location="cpu")
        model.eval()

        # Export tokens.txt
        tokens_path = work_dir / "tokens.txt"
        vocab = model.tokenizer.vocab
        with open(tokens_path, "w", encoding="utf-8") as f:
            for idx, tok in enumerate(vocab):
                f.write(f"{tok} {idx}\n")
            f.write(f"<blk> {len(vocab)}\n")

        # Export FP32 ONNX components
        raw_dir = work_dir / "fp32"
        raw_dir.mkdir()
        model.export(str(raw_dir / "model.onnx"))

        # Quantize encoder/decoder/joiner to INT8 (~620MB total for Android)
        out_dir = work_dir / "dibbur-parakeet-b1-int8"
        out_dir.mkdir()
        shutil.copy(tokens_path, out_dir / "tokens.txt")

        for part in ("encoder", "decoder", "joiner"):
            matches = list(raw_dir.glob(f"*{part}*.onnx"))
            if not matches:
                raise FileNotFoundError(f"Expected *{part}*.onnx in {raw_dir}")
            src = matches[0]
            dst = out_dir / f"{part}.int8.onnx"
            print(f"Quantizing {src.name} -> {dst.name}")
            quantize_dynamic(
                model_input=str(src),
                model_output=str(dst),
                weight_type=QuantType.QUInt8,
            )

        print(f"Packing {args.out}...")
        with tarfile.open(args.out, "w:bz2") as tar:
            tar.add(out_dir, arcname=out_dir.name)
        print(f"Done! Import {args.out} in Dibbur -> Settings -> On-Device Model -> Import Local File.")
    finally:
        shutil.rmtree(work_dir, ignore_errors=True)


if __name__ == "__main__":
    main()
