# UK AI Companion (early vertical slice, v0.1.0)

Server-side Fabric add-on for Minecraft 1.21.11. Requires Fabric Loader >=0.19.3, Java 21, Fabric API,
Unstable Kingdoms 1.0.53 and VexBot >=3.1.15 (installed separately). If any is missing or a different UK
version is installed, the add-on disables itself and logs why.

## What works (as written, not yet run in game)
- Chat "Name, order" addressing in English and Arabic; only the addressed NPC reacts, ordinary chat is untouched.
- `follow me` / `stop` run through VexBot's real follow API, verified by reading VexBot's state back.
- Anything else the NPC is asked is sent asynchronously to OpenRouter; the reply must be a strict JSON action
  (`say`, `follow`, `stop`) or it is rejected. Replies go only to the commanding player.
- Per-NPC persistent profile (traits, bounded memories, current order) in `<world>/uk_ai_companion/profiles.json`,
  atomic writes, corrupt files set aside.
- `/ukai status`.

## Not implemented (blocked, see INTEGRATION_MAP.md)
Guard/patrol/home orders, group orders, recruitment, witness reactions in the world, equipment/kits, autonomy,
in-game config screen.

## Build
1. Put your VexBot JAR in `libs/` (compile-only, never bundled).
2. Set `fabric_api_version` in `gradle.properties` (unverified placeholder) and check `loom_version`.
3. `gradle build` (Java 21). JAR is in `build/libs/`. On GitHub: set repo variable `VEXBOT_JAR_URL`, push.

## Configure OpenRouter
Prefer the environment variable `OPENROUTER_API_KEY`. Otherwise edit `config/uk_ai_companion.json` (`apiKey`).
The key is never logged or printed. Change `model` to any OpenRouter model id.
