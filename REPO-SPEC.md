# Repo spec: what to create, what to set

## Repo
- Name: `silent-chat`
- Owner: `eiad451`
- Visibility: public (needed for GPL-2.0 source availability, and for free unlimited Actions minutes)
- Default branch: `main`

## Files to commit (13)
```
README.md
NOTICE
LICENSE
REPO-SPEC.md
build.sh
.github/workflows/build.yml
.github/release-notes.md
patches/0001-silent-settings.patch
patches/0002-silent-default-theme.patch
overlay/TMessagesProj/src/main/java/org/telegram/ui/SilentDeveloperActivity.java
overlay/TMessagesProj/src/main/java/org/telegram/ui/SilentFaqActivity.java
overlay/TMessagesProj/src/main/assets/silent_glass.attheme
scripts/make_icons.py
```
Unzip `silent-chat-repo.zip` at the repo root and commit. Keep build.sh executable
(`git update-index --chmod=+x build.sh` if it loses the bit).

Never commit: `release.keystore`, `google-services.json`, `build-src/`, `out/`. The workflow
writes the first two from secrets at build time. build.sh writes google-services.json to the repo
root and copies it over `TMessagesProj_App/google-services.json`, because upstream ships its own
file there and the google-services plugin prefers the module-level copy.

## Secrets (Settings, Secrets and variables, Actions, New repository secret)
| Name | Value | Where it comes from |
|---|---|---|
| `TG_API_ID` | `33710666` | my.telegram.org, the app titled Silent Chat |
| `TG_API_HASH` | the 32-character hash | the vault item for my.telegram.org; never paste it in chat |
| `GOOGLE_SERVICES_JSON_B64` | base64 of google-services.json | Firebase silent-chat-26993, apps com.eiad.silentchat and com.eiad.silentchat.beta |
| `RELEASE_KEYSTORE_B64` | base64 of silent-release.jks | the kit sent earlier: `base64 -w0 silent-release.jks` |
| `RELEASE_STORE_PASSWORD` | keystore password | KEYSTORE-PASSWORD.txt in that kit |
| `RELEASE_KEY_ALIAS` | `silentchat` | same |
| `RELEASE_KEY_PASSWORD` | key password | same file |

All free. Nothing here needs a paid account.

## Does this satisfy GPL-2.0 for a published binary?
Yes, with one condition, and the workflow already implements it.

- GPL-2.0 requires that whoever gets the binary can obtain the complete corresponding source:
  the upstream code, our modifications, and the scripts that control compilation. All three
  exist here: the pinned upstream commit is public, patches/ and overlay/ hold every change,
  and build.sh plus scripts/make_icons.py are the build machinery.
- The condition: the upstream commit must stay reachable. Pinning a SHA protects against
  upstream moving, not against upstream disappearing. So every release has a matching source
  release in `eiad451/silent-chat-source` holding `silent-chat-source-<version>.tar.xz`, a
  tarball of the exact patched tree that built that APK, and the release notes name that
  location in the licence line. Each binary then travels with its own complete source, which
  needs no argument. The tarball is deliberately not an asset on the download page.
- Submodules (ffmpeg, BoringSSL, WebRTC and the rest) are inside that tarball, so their
  licences travel with it.
- Two things are deliberately not in the source: the signing keystore and google-services.json.
  Neither is source, a rebuild does not need them, and publishing the keystore would let
  anyone sign an update for his app.

If you would rather not rely on the tarball, the alternative is a full source fork: push the
whole upstream tree (about 1 GB with submodules) into the repo. It works, it costs a 1 GB
repo, every upstream update becomes a merge, and it buys nothing the tarball does not
already give. My recommendation is this small repo.

## What the published build has that the preview did not
- package `com.eiad.silentchat`, so it installs beside Telegram
- developer credit in the Settings footer ("Developed by Eiad Hossam") plus the NOTICE copyright
- owner-only Silent Developer section, gated on user id 7933531187: force update prompt,
  feature flags, debug and logs, developer credit toggle, glass theme default, hide typing,
  local-only deletes
- Settings rows: Channel (@SilentChatOfficial), Report a problem (copies version and device
  model, opens the GitHub issue tracker), Help and FAQ screen
- The developer section carries its own Developer channel row to the same @SilentChatOfficial,
  so a normal user reaches the channel from Help and the owner reaches it from either place
- the glass theme registered as the first built-in theme, so it is one tap away and the
  default for a fresh install
