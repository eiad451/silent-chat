# Silent Chat 13.4.6 - complete corresponding source

GPL-2.0 source for the Silent Chat 13.4.6 binary published at
https://github.com/eiad451/silent-chat/releases/tag/v13.4.6-silent.1

- `silent-chat-source-13.4.6.tar.xz` is the complete corresponding source tree for that exact
  binary: Telegram for Android at upstream commit 4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7,
  with our patches and overlay applied and the package renamed to com.eiad.silentchat.
- It contains no signing keystore, no Firebase configuration and no API hash. The build reads
  those from the environment; see build.sh in https://github.com/eiad451/silent-chat .
- `SOURCE.txt` says where it came from and how to rebuild it.

Upstream copyright: Telegram for Android, Copyright (C) 2013-2026 Nikolai Kudryavtsev and
Telegram contributors, GPL-2.0. Changes for Silent Chat: Copyright (C) 2026 Eiad Hossam.
