package uk.aicompanion.mc;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import vexbot.bot.BotManager;

/**
 * Thin wrapper over the VexBot 3.1.15 methods verified by signature in INTEGRATION_MAP.md:
 *   BotManager.resolveTrackedBotPlayer(MinecraftServer,String) -> ServerPlayer
 *   BotManager.setFollowTarget(String botName, String targetName)
 *   BotManager.clearFollowTarget(String botName)
 *   BotManager.getFollowTarget(String botName) -> String
 * Load this class only after checking FabricLoader.isModLoaded("vexbot"). Server thread only.
 */
final class VexBotAdapter {
    private VexBotAdapter() { }

    static ServerPlayer resolve(MinecraftServer server, String name) {
        return BotManager.resolveTrackedBotPlayer(server, name);
    }

    /** Orders the bot to follow and verifies VexBot's own state afterwards. */
    static boolean follow(String botName, String playerName) {
        BotManager.setFollowTarget(botName, playerName);
        String now = BotManager.getFollowTarget(botName);
        return now != null && now.equalsIgnoreCase(playerName);
    }

    static boolean stop(String botName) {
        BotManager.clearFollowTarget(botName);
        return BotManager.getFollowTarget(botName) == null;
    }
}
