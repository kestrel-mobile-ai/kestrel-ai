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

## Building

Requirements: JDK 21, Android SDK (platform 37, build-tools 36).

```bash
cd Android/src
./gradlew :app:assembleDebug
# APK: Android/src/app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected phone with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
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
