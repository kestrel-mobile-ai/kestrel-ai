# Compiling models for the Google Tensor TPU

Turns an uncompiled LiteRT-LM bundle (`.litertlm`) into one that runs on a Pixel's TPU
(Tensor G5 = Pixel 10, Tensor G6 = Pixel 11), using only Google's public tools.

**Status:** packaging verified (unpack → rebuild round trip of Gemma 4 E2B). The compile step
needs the Google Tensor compiler, which is still gated (see Requirements) and is untested here.

## How it works

A `.litertlm` file is a container of several TFLite models plus metadata and a tokenizer.
For Gemma 4 E2B (`gemma-4-E2B-it_NPU_Uncompiled.litertlm`, 2.6 GB):

| Section | Size | On the TPU in Google's G6 build |
|---|---|---|
| embedder | 107 MB | no |
| aux | small | no |
| per_layer_embedder | 1.39 GB | no |
| **prefill_decode** (text decoder) | 798 MB | **yes** (1.26 GB compiled) |
| **vision_encoder** | 146 MB | **yes** (405 MB compiled) |
| vision_adapter, end_of_vision | small | no |
| **audio_encoder_hw** | 150 MB | changed (109 MB) |
| audio_adapter, end_of_audio | small | no |
| LlmMetadata, tokenizer | — | — |

Google's own G6 build also adds an MTP drafter (speculative decoding) that is not in the
uncompiled file, so a build from this pipeline may decode somewhat slower.

`compile_litertlm_tensor.py`:
1. unpacks the bundle with `litert-lm-builder unpack` (one file per section + `model.toml`),
2. compiles the chosen sections with `ai_edge_litert.aot.aot_compile` for the Tensor target,
   passing Google's compiler options file when the model ships one,
3. points `model.toml` at the compiled files and rebuilds with `litert-lm-builder`.

## Requirements

- Linux x86_64, Python 3.10–3.13. RAM: ~16 GB for 2B models, 64 GB for ~4B, ~128 GB for 12B.
- `pip install ai-edge-litert==2.4.0 litert-lm-builder==0.20.0`
- The **Google Tensor ML SDK compiler**. As of Nov 2026 the pip package
  `ai-edge-litert-sdk-google-tensor` tries to download it from a public URL that returns 404,
  so it is only available through the beta:
  1. sign up at https://services.google.com/fb/forms/tensor_ml_sdk_experimental_access
  2. download `litert_plugin_compiler.tar.gz` from Google's e-mail (do not commit it)
  3. `GOOGLE_TENSOR_SDK_BETA=/abs/path/litert_plugin_compiler.tar.gz pip install --no-cache-dir ai-edge-litert-sdk-google-tensor==2.4.0`
- Keep `ai-edge-litert`, `ai-edge-litert-sdk-google-tensor` and the app's
  `litert-npu-runtime-google-tensor` on the same release (2.4.0, matching LiteRT-LM 0.20.0).

## Example: Gemma 4 E2B for Pixel 11

Inputs from https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm:
`gemma-4-E2B-it_NPU_Uncompiled.litertlm` and `gemma-4-E2B-it_w8a16_Google_Tensor_G6.pb`
(8-bit weights; `..._w4a16_w48a16_...pb` is Google's 4-bit-weight variant).

```bash
python3 compile_litertlm_tensor.py \
  --input gemma-4-E2B-it_NPU_Uncompiled.litertlm \
  --target Tensor_G6 \
  --extra-options gemma-4-E2B-it_w8a16_Google_Tensor_G6.pb \
  --sections prefill_decode,vision_encoder,audio_encoder_hw \
  --large-model-support \
  --output gemma-4-E2B-it_kestrel_Google_Tensor_G6.litertlm
```

Test on the phone with Kestrel AI: Models → **+** → import the file, accelerator **NPU**,
then benchmark against the published `gemma-4-E2B-it_Google_Tensor_G6.litertlm`.

## Roadmap

1. Reproduce Google's Gemma 4 E2B G6 build (validates this pipeline).
2. 4-bit test on a small QAT model (is int4 coherent on the G6 with SDK 6.x?).
3. Gemma 4 E4B, then Qwen 3 4B (standard attention; Qwen 3.5's linear-attention layers are not
   expected to compile).
4. Gemma 4 12B from `google/gemma-4-12B-it-qat-q4_0-unquantized` (needs a ~128 GB RAM machine).

New models (not just recompiles) also need exporting from Hugging Face to TFLite with
`litert-torch` before this step.
