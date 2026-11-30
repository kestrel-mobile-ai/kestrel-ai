<p align="center"><img src="docs/branding/readme-banner.png" alt="Kestrel AI: private AI that runs on your phone" width="800"></p>

# Kestrel AI

Private, on-device AI for Android, tuned for Google Pixel phones and their Tensor TPU.

Kestrel AI runs language and vision models entirely on your phone: chat, image understanding,
audio, and documents, with no cloud account and no usage analytics. It uses
[LiteRT-LM](https://developers.google.com/edge/litert-lm/overview) to run models on the CPU,
GPU, or the Tensor TPU/NPU where supported.

> **Status:** early development (v0.1.0). Expect rough edges.

## Goals

- **Fast on Pixel:** first-class Tensor TPU support, with a clear indicator of which processor
  a model is actually running on.
- **Documents:** chat with long PDFs using on-device search, not just the first few pages.
- **Multimodal:** images, audio, and text in one conversation.
- **Private by default:** nothing leaves the device except model downloads you start.

## Performance on Pixel 11 Pro (Tensor G6)

Same model, same app build, benchmark of 256 prompt tokens and 256 generated tokens, 3 runs:

| Gemma 4 E2B | TPU | GPU | TPU advantage |
|---|---|---|---|
| Prefill (reading the prompt) | 4,295 tok/s | 767 tok/s | 5.6x |
| Decode (writing the answer) | 31.7 tok/s | 17.0 tok/s | 1.9x |
| Time to first token | 0.09 s | 0.39 s | 4.2x |
| Model load (first / later) | 1.2 s / 1.2 s | 24 s / 2.1 s | 20x / 1.8x |

Other TPU models on the same phone: Gemma 3 1B (Google build, 1,280-token context) 2,618 / 23.8
tok/s; Gemma 3 1B community build (4,096 context) 1,148 / 14.3 tok/s.

### What it took to run on the Pixel 11 TPU

Upstream Gallery cannot run these TPU models from source. Kestrel AI:

1. Bundles Google's Tensor NPU dispatch runtime
   (`com.google.ai.edge.litert:litert-npu-runtime-google-tensor`).
2. Uses LiteRT-LM 0.20.0, whose LiteRT (2.4.0) matches that runtime. With LiteRT-LM 0.18.1 the
   mismatch made warmup fail with "Failed to allocate tensors".
3. Enables LiteRT-LM's `useHwCacheUpdateForNpu` and `useHwMaskingForNpu`. Without them every
   generated token round-trips the KV cache through the CPU: a short reply took 2.6 minutes
   instead of 0.84 seconds.

## Building

Requirements: JDK 21, Android SDK (platform 37, build-tools 36).

```bash
cd Android/src
./gradlew :app:assembleDebug
# APK: Android/src/app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected phone with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
Play Store builds are covered in [docs/PLAY_RELEASE.md](docs/PLAY_RELEASE.md).
Builds target 64-bit ARM (`arm64-v8a`) only.

## Relationship to Google AI Edge Gallery

Kestrel AI is an independent fork of
[Google AI Edge Gallery](https://github.com/google-ai-edge/gallery), licensed under Apache 2.0.
It is not affiliated with or endorsed by Google. See [NOTICE](NOTICE) and the original
[upstream README](docs/UPSTREAM_README.md).

Kotlin package names (`com.google.ai.edge.gallery`) are intentionally unchanged to keep merging
upstream improvements easy.

| Build | App ID | Name | Signing |
|---|---|---|---|
| Release (Play Store) | `io.github.kestrelmobileai.kestrel` | Kestrel AI | private upload key |
| Debug / GitHub test builds | `io.github.kestrelmobileai.kestrel.dev` | Kestrel AI Dev | shared public dev key |

## Privacy

Kestrel AI collects no analytics and sends no chats or files off your device. See the [Privacy Policy](PRIVACY.md).

## Contact

Project email: kestrel.ai.app@gmail.com. Bugs and feature requests: please open a GitHub issue.

## License

Apache License 2.0. See [LICENSE](LICENSE). Individual models are subject to their own licenses.
