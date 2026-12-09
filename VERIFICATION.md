# Verification log — Live Translator v1 (2026-12-09)

## What was verified on this VM
- JDK 17 installed via apt (`openjdk-17-openjdk-amd64`, 17.0.21.1) — `java -version` OK.
- Android SDK assembled from direct Google downloads (sdkmanager could not
  fetch the remote manifest through this VM's proxy, so packages were taken
  from `repository2-1.xml`): cmdline-tools 11076708, platform-tools r37.0.4,
  build-tools 35.0.0 (Pkg.Revision=35.0.0 confirmed), platforms android-35
  (android-35-ext15). Licenses written locally (not in the repo).
- Web prototype: `node --check` on the extracted inline script — OK;
  HTML parsed with Python html.parser — OK.
- GitHub Actions workflow YAML: `python3 -c yaml.safe_load` — OK.
- Kotlin sources: brace/paren balance checked per file (all balanced);
  no TODO/FIXME markers; no API key anywhere in the tree (only the
  placeholder text `AIza…` in the Settings hint and the empty-string default).
- Launcher adaptive icon XMLs + vector foreground present
  (`mipmap-anydpi-v26/ic_launcher[.xml|_round.xml]`,
  `drawable/ic_launcher_foreground.xml`).

## What was NOT verified
- **Local APK build: FAILED on this VM (environment, not code)** — two
  attempts, both died before compilation, at Gradle daemon startup:
  1. `NoUsableDaemonFoundException` — daemon started (pid 6634) but the
     client could not connect to it.
  2. `--no-daemon` retry: "The first result from the daemon was empty. The
     daemon process may have died" — the single-use daemon died at startup.
  Root cause: this VM has only ~130-280 MB free RAM (7.5/7.8 GB used by
  other processes) and the Gradle daemon wants a 1-2 GB heap; plus a
  home-dir mismatch (daemon registry under /root/.gradle while
  GRADLE_USER_HOME is /home/hatch/.gradle) so `./gradlew --stop` cannot see
  the stale daemon. The build never reached Kotlin compilation, so no code
  error was found. One gradlew bug WAS found and fixed during this: the
  wrapper unzipped Gradle to `dists/gradle-8.7/` but looked for it under
  `dists/gradle-8.7-bin/gradle-8.7/` — fixed, Gradle 8.7 now runs.
  The reliable route remains the GitHub Actions workflow (fresh runner,
  JDK 17 + setup-android), which is the documented path in the README.
- **Live translation with a real key**: no API key exists in this workspace
  (by design — never invented, never searched for). Needs Magdy's key in the
  app's Settings on his phone, or in the web prototype page.
- **On-device behaviour**: speakerphone routing, echo cancellation,
  dual-session auto-detect, 10-minute reconnect — code-reviewed only,
  not run on a phone.

## Design decisions recorded
- Pair picked once (AR<->PT / AR<->EN / EN<->PT); per turn the app runs TWO
  parallel Live Translate sessions (one per target language) on the same mic
  stream, echoTargetLanguage=false, so the session matching the spoken
  language stays silent and the other one translates. A turn is committed
  only from the session that produced translated text.
- Translated audio plays at full AudioTrack volume with speakerphone forced
  on (AudioManager MODE_IN_COMMUNICATION + speakerphone) during a session,
  restored on stop.
- Arabic output is Modern Standard Arabic (not Egyptian dialect) — stated in
  README + Settings notes.
- Costs: a pair runs two sessions, so paid usage counts for both directions.
