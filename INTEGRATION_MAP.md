# INTEGRATION_MAP

Evidence used: VexBot 3.1.15 JAR (class signatures dumped from the real bytecode), the VexBot Kits ZIP
(709 files, JSON item maps), and the analysis report. **`UnstableKingdoms-1.0.53.jar` was NOT supplied**, so
everything that depends on its internals is marked BLOCKED. Method *bodies* of VexBot were not decompiled
(no decompiler in the sandbox); only signatures are verified.

| Feature | Verified item | Status |
|---|---|---|
| Resolve an NPC by name | `vexbot.bot.BotManager.resolveTrackedBotPlayer(MinecraftServer,String) -> ServerPlayer` | Used. Assumes UK NPCs are VexBot bots (suggested by `Bots`/`VexBotBridge`, **unverified**). If not, the name does not resolve and chat is ignored. |
| Follow me | `BotManager.setFollowTarget(String,String)`, `getFollowTarget(String)` | Used; success is judged by reading VexBot's state back. |
| Stop / cancel | `BotManager.clearFollowTarget(String)` | Used; verified by `getFollowTarget == null`. |
| Guard / patrol / return home | none verified (`Guards`, `Jobs` unread) | BLOCKED. NPC says it cannot. |
| Group orders (army, empire) | none verified (`Army`, `RoyalArmy`, `Factions` unread) | BLOCKED. Parser recognises the addressee; player is told it is unavailable. |
| Recruitment | candidate `Hiring.hire(...)`, `Npcs$Npc.companionOf` (signatures only) | BLOCKED: semantics unknown. Not implemented. |
| Witness reactions | `WitnessModel` logic written and unit-tested | BLOCKED: no hook into UK's incident/guard code; nothing calls it yet. |
| Kits / equipment | `KitManager.exists/load/apply(ServerPlayer,ItemStack[])` exist | NOT used: whether `apply` overwrites (deletes) inventory is unknown. |
| Autonomy (work, patrol, socialise) | none | NOT implemented. |
| UK NPC identity / personality | `Npcs.get(server,String,Kind)`, `Npcs$Npc` fields | BLOCKED. Profiles are add-on-owned and keyed by NPC name, traits derived from the name. |
| OpenRouter | own client (`java.net.http`, async) | Implemented. |
| In-game key screen | none | NOT implemented. Key via env `OPENROUTER_API_KEY` or config file. |

## What is needed to unblock
Upload `UnstableKingdoms-1.0.53.jar` (177 MB may exceed the limit; alternatively upload the extracted
`dev/unstablekingdoms/game/*.class` and `bots/*.class`, which are far smaller). The first things to trace:
`bots/VexBotBridge`, `bots/Bots`, `game/Guards`, `game/Factions`, `game/Army`, `game/Hiring`, `game/Npcs`.
