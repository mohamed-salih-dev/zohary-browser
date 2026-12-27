# Zohary/VEXORA state - after build 21

Build 29 shipped: package com.mohamed.salih.vexora, 1.0/vc29, sha256 f056d8cb..., tag v1.0-b29, same key 8a49bea4. Also sent: full Android Studio project zip (vexora-project-1.0-b29.zip, 576 KB) + dependency list + keystore facts (keystore.jks, alias zohary, password only in GitHub secret KEYSTORE_PASSWORD).
Contents: competition select (no chip strip), country always in competition name, sections of 4 + «شاهد المزيد»,
priority order (Egypt, Saudi, England, Spain, Italy, Germany, France, then the rest),
speech language auto-detected from live DOM + manual override persisted, read-aloud in top toolbar + menu.
Source: /home/sandbox/zohary, versionCode 29 -> next build 30 (bump versionCode + RELEASE_NUMBER).
zohary_updates still EMPTY; nothing published since code 12. Waiting on parent's answer to restore.

Build recipe: fresh /tmp/zrepo, git init -b main, push --force to
https://x-access-token:${TOKEN}@github.com/mohamed-salih-dev/zohary-browser.git (token /tmp/gh_token),
poll /actions/runs/<id>, download from releases/tags/v<versionName>-b<code>.
Transient Maven 429 -> rerun the run instead of pushing again.
XML strings: escape apostrophes (\\') in values-fr / values-en or aapt fails.

Verify each build: apksigner --print-certs, aapt2 dump badging (versionCode/versionName),
unzip + python count of Arabic strings in resources.arsc and classes in dex,
key absent from APK (read football_key from zohary_config via ANON_PUBLIC in Updates.kt, never print it).
Android build tools: /home/sandbox/android-sdk/build-tools/36.0.0.

Renders: headless google-chrome on /tmp/mock/*.html -> /downloads/*.png, inspect with tools read.


OPEN: user reports translation fails entirely (screen + page) and mic never asks. Services verified OK from here with the app request shape; diff 20 vs 23 shows no translate change. Need his exact «الترجمة وقفت: ...» line if 24 still fails. Mic: RECORD_AUDIO is in the APK; Android 11/Xiaomi auto-denies after refusals, so the settings tap is the fix path.

TODO next build (build 26):
- Tap-a-block-then-read: inject a click listener in the page that marks the block (visible outline), store the start node, readArticle starts there and runs to the end of the article, clear on navigation/reload, and the bar says which block it is reading from.
- If translation still misbehaves, ask parent for the «الترجمة وقفت: ...» line; the request now logs tl=<target>.

OPEN: waiting on a screenshot of the speech line - «مفيهوش خدمة تحويل كلام» = phone has no speech service (device limit, not a bug); «(كود N)» = fix that failure.
TODO next: tap-a-block-to-start-reading.

STILL PENDING: tap-a-block-to-start-reading (marker, start node, clear on navigation, bar names the block).

HARDENING in place: core/Integrity.kt (pinned cert digest in 4 parts, full-screen block, no way past), proguard now obfuscates app classes (kept: Application, MainActivity, Integrity, @JavascriptInterface, Unity, protobuf, coil, okhttp, Compose runtime). APK 5,036,473 B.
STILL PENDING: tap-a-block-to-start-reading; bookmarks export/import if he wants them carried to the new package.

SIGNING KEY: /home/sandbox/zohary/keystore.jks (PKCS12, alias zohary, cert 8a49bea4...). Password file: /home/sandbox/.zohary_store_pass (workspace home, 25 bytes). Also in GitHub secrets KEYSTORE_PASSWORD / KEYSTORE_B64. Stored in the vault as "VEXORA release keystore"; copy_url given to parent 27 Dec 05:45.
