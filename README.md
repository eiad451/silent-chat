# Silent Chat for Android

A Telegram client with its own identity: package `com.eiad.silentchat`, the Silent Chat name
and icon, a built-in glass theme set as the default, an owner-only developer section, and
support/updates rows. The messaging core is upstream Telegram Android, unmodified: same
MTProto, same cryptography, same login.

Developer: Eiad Hossam - Updates: t.me/SilentInkCo - Issues: https://github.com/eiad451/silent-chat/issues - Site: https://silent-ink.pages.dev

Copyright © 2026 Eiad Hossam (branding, additions, this distribution). The Telegram for Android
client this is built from is GPL-2.0, Copyright (C) 2013-2026 Nikolai Kudryavtsev and Telegram
contributors; see COPYRIGHT, NOTICE and LICENSE.

## Disclosure

Silent Chat is an unofficial client that uses the Telegram API and is part of the Telegram
ecosystem. It is not affiliated with, endorsed by or produced by Telegram, and it uses no
Telegram logo or trademark. Sponsored messages in channels are shown exactly as Telegram
provides them: this app does not block, hide or alter them, and it does not interfere with
read receipts, typing status, self-destructing content or any other basic Telegram feature.

## What is in this repository

This repo does not vendor Telegram's source. It pins the upstream commit and carries only
what we change:

```
build.sh                                clones upstream at the pinned commit, applies everything, builds
patches/0001-silent-settings.patch      settings rows, handlers, developer credit in the footer
patches/0002-silent-default-theme.patch registers the glass theme as the first built-in theme
overlay/                                files added or replaced whole
  TMessagesProj/src/main/java/org/telegram/ui/SilentDeveloperActivity.java
  TMessagesProj/src/main/java/org/telegram/ui/SilentFaqActivity.java
  TMessagesProj/src/main/assets/silent_glass.attheme
scripts/make_icons.py                   draws the icon set into the checkout (artwork is code)
.github/workflows/build.yml
```

Pinned upstream: `4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7` (Telegram Android 13.4.6).

## Build

Locally, with the seven environment variables from the secrets table in REPO-SPEC.md:

```bash
./build.sh
```

Output lands in `out/`: the APK, `silent-chat-source.tar.gz` (the exact patched source tree),
and `SHA256SUMS.txt`.

On GitHub, push a tag:

```bash
git tag v13.4.6.1 && git push origin v13.4.6.1
```

The workflow builds it and publishes the APK, the source tarball and the checksums as a
release.

## Licence

GPL-2.0, inherited from Telegram for Android. See LICENSE and NOTICE. Every release ships the
corresponding source for that exact binary. Silent Chat is an unofficial client and is not
affiliated with Telegram.
