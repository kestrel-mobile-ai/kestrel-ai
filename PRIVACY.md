# Kestrel AI Privacy Policy

**Effective date:** November 29, 2026

Kestrel AI ("the app") is an open-source Android app, published by the Kestrel AI project,
that runs artificial-intelligence models directly on your device. This policy explains what
information the app handles and where it goes. In short: **your conversations, images,
audio, and documents are processed on your phone and are not sent to us or anyone else.**

This policy covers both the Play Store app (`io.github.kestrelmobileai.kestrel`) and the test
builds published on GitHub (`io.github.kestrelmobileai.kestrel.dev`).

## Information we do not collect

We do not operate any servers that receive your data. The app does **not**:

- send your prompts, chats, model responses, photos, videos, audio recordings, or documents
  anywhere;
- collect analytics, usage statistics, crash reports, advertising identifiers, or location;
- show ads or include advertising software;
- require you to create an account with us.

## Information processed on your device

To do what you ask, the app processes the following **only on your device**:

| Data | When | Why |
|---|---|---|
| Text you type | When you chat | To generate a response |
| Photos and videos | Only those you choose to attach or search | Image understanding and media search |
| Camera | Only when you take a photo in the app | To attach it to a chat |
| Microphone audio | Only while you are recording | Speech input and audio understanding |
| Documents (e.g. PDF, text) | Only files you choose | To answer questions about them |
| Calendar | Only when you ask the assistant to read or add events | To complete your request |
| Chat history and settings | Stored in the app's private storage | So your conversations and preferences persist |

This data stays in the app's private storage until you delete it in the app, clear the app's
data, or uninstall the app. Android's device backup may include app data if you have backup
turned on; that backup is handled by your Google account under Google's terms, not by us.

## Network connections the app makes

The app uses the internet only for the following:

1. **Downloading models you choose.** Model files are downloaded from the host listed for each
   model, typically [Hugging Face](https://huggingface.co) or Google servers. Those services
   receive standard request information such as your IP address, as with any download, and
   handle it under their own privacy policies.
2. **Hugging Face sign-in (optional).** Some models require you to accept their license on
   Hugging Face. If you sign in, the app stores the access token Hugging Face issues on your
   device and uses it only to download those models.
3. **Model list.** The app fetches a public list of available models from GitHub
   (`raw.githubusercontent.com`).
4. **Update check.** The app checks GitHub's public API for newer Kestrel AI releases.
5. **Tools you configure (optional).** If you connect external tools, such as MCP servers or
   web-based skills, the app sends them the requests needed to use them. Those services are
   chosen by you and are governed by their own policies.

None of these requests include your chats or files, except where you explicitly send content
to a tool you configured in step 5.

## Third-party models

Models are made by third parties and run entirely on your device. Each model is subject to its
own license terms, which the app shows before you use it. Model outputs can be inaccurate;
please don't rely on them for medical, legal, financial, or safety decisions.

## Children

The app is not directed at children under 13, and we do not knowingly collect information
from anyone, including children.

## Your choices

- Delete individual chats, downloaded models, or your Hugging Face sign-in in the app.
- Revoke camera, microphone, photo, or calendar access at any time in Android Settings.
- Uninstall the app to remove all of its on-device data.

Because we do not collect personal information, we have no personal data about you to
access, correct, export, or delete.

## Open source

The app's source code is public at
[github.com/kestrel-mobile-ai/kestrel-ai](https://github.com/kestrel-mobile-ai/kestrel-ai),
so anyone can verify how it handles data.

## Changes to this policy

If this policy changes, we will update it here and change the effective date above.
Significant changes will also be noted in the app's release notes.

## Contact

Questions about this policy: **kestrel.ai.app@gmail.com**
