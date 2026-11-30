# Publishing Kestrel AI to Google Play

Play builds (`io.github.kestrelmobileai.kestrel`) are signed with a private **upload key**.
Google Play then re-signs them with the app signing key it holds (Play App Signing).
The test builds on GitHub (`...kestrel.dev`) use a separate, public development key.

## 1. Create the upload key (once)

Run this on your own computer (needs a JDK). Choose strong passwords and keep them in a
password manager.

```bash
keytool -genkeypair -v \
  -keystore kestrel-upload.jks \
  -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Kestrel AI"
```

Back up `kestrel-upload.jks` and the passwords somewhere safe and offline. If the upload key is
lost, Play Console can reset it, but that takes a support request.

**Never commit this file** to the repository.

## 2. Add GitHub secrets

In the repository: **Settings > Secrets and variables > Actions > New repository secret**.

| Secret | Value |
|---|---|
| `KESTREL_UPLOAD_KEYSTORE_BASE64` | Output of `base64 -w0 kestrel-upload.jks` (macOS: `base64 -i kestrel-upload.jks`) |
| `KESTREL_UPLOAD_STORE_PASSWORD` | Keystore password |
| `KESTREL_UPLOAD_KEY_ALIAS` | `upload` |
| `KESTREL_UPLOAD_KEY_PASSWORD` | Key password (same as the keystore password if you used one) |

## 3. Build the bundle

**Actions > Play Store bundle > Run workflow.** When it finishes, download the
`kestrel-ai-play-<n>` artifact (kept for 3 days). It contains `app-release.aab`.
Each run uses version code `1000 + run number`, so every upload is higher than the last.

## 4. Upload to Play Console

1. Play Console > Kestrel AI > **Testing > Internal testing > Create new release**.
2. Leave **Play App Signing** on and upload `app-release.aab`.
3. Add yourself as a tester, then install from the opt-in link.

Before the first production release, complete the store listing, the **Data safety** form
(Kestrel collects no data; model downloads go directly to Hugging Face) and the privacy policy
URL: `https://github.com/kestrel-mobile-ai/kestrel-ai/blob/main/PRIVACY.md`.

## Building a release locally

```bash
export KESTREL_UPLOAD_STORE_FILE=/path/to/kestrel-upload.jks
export KESTREL_UPLOAD_STORE_PASSWORD=...
export KESTREL_UPLOAD_KEY_ALIAS=upload
export KESTREL_UPLOAD_KEY_PASSWORD=...
cd Android/src && ./gradlew :app:bundleRelease
```

Without these variables the release build is unsigned and cannot be uploaded.
