# TEST_REPORT

| Level | Result |
|---|---|
| Compiled | Only the Minecraft-independent `core` package, with javac 21 in the sandbox. **The full mod was never compiled** (no network, so no Gradle/Loom/Minecraft dependencies). Expect to fix compile errors in `uk.aicompanion.mc` (Mojang-mapped names written from memory) and in `ai`. |
| Unit-tested | 11 tests in `CoreTest` (parser EN/AR, STOP precedence, group addressees, non-commands ignored, action validator accept/reject/clip, witness rules, bounded memory) all pass, run through a small JUnit shim because JUnit was unavailable offline. |
| Integration-tested with real mod binaries | No. Original Unstable Kingdoms JAR not supplied; VexBot never loaded. |
| Verified in a running world | No. |

Untested: Gradle build, mod loading, chat hook, VexBot follow/stop, OpenRouter calls, profile store file I/O
(needs Gson), persistence across restart, every acceptance item involving Unstable Kingdoms.
