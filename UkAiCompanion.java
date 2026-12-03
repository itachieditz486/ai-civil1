package uk.aicompanion.mc;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import uk.aicompanion.ai.ActionJson;
import uk.aicompanion.ai.OpenRouterClient;
import uk.aicompanion.ai.ProfileStore;
import uk.aicompanion.core.ActionValidator;
import uk.aicompanion.core.CommandParser;
import uk.aicompanion.core.Intent;
import uk.aicompanion.core.NpcProfile;
import uk.aicompanion.core.ParsedCommand;

public final class UkAiCompanion implements ModInitializer {
    public static final String ID = "uk_ai_companion";
    private static final Logger LOG = LoggerFactory.getLogger(ID);
    private static final String UK_VERSION = "1.0.53";

    private static final String SYSTEM_PROMPT =
        "You are a character in a medieval kingdom game. Reply with ONE JSON object only, no prose. "
        + "Allowed: {\"action\":\"say\",\"say\":\"short in-character reply, max 200 chars\"} or "
        + "{\"action\":\"follow\"} or {\"action\":\"stop\"}. Use follow/stop only if the player clearly asked. "
        + "Answer in the player's language (English or Arabic). Stay in character; never mention being an AI.";

    private Config config = new Config();
    private final OpenRouterClient ai = new OpenRouterClient();
    private ProfileStore store;
    private boolean active;      // Unstable Kingdoms 1.0.53 + VexBot present
    private String inactiveWhy = "";
    private int tickCounter;

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        config = Config.load(loader.getConfigDir().resolve(ID + ".json"));
        ai.configure(config.effectiveKey(), config.model, config.minIntervalMs, config.timeoutSeconds);

        var uk = loader.getModContainer("unstablekingdoms");
        if (!config.enabled) inactiveWhy = "disabled in config";
        else if (uk.isEmpty()) inactiveWhy = "Unstable Kingdoms is not installed";
        else if (!UK_VERSION.equals(uk.get().getMetadata().getVersion().getFriendlyString()))
            inactiveWhy = "unsupported Unstable Kingdoms version " + uk.get().getMetadata().getVersion().getFriendlyString();
        else if (!loader.isModLoaded("vexbot")) inactiveWhy = "VexBot is not installed";
        active = inactiveWhy.isEmpty();
        if (!active) LOG.warn("UK AI Companion integration disabled: {}", inactiveWhy);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            store = new ProfileStore(server.getWorldPath(LevelResource.ROOT).resolve(ID).resolve("profiles.json"));
            store.load();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (store != null) store.saveIfDirty(); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (store != null && ++tickCounter % 1200 == 0) store.saveIfDirty();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("ukai").then(Commands.literal("status").executes(ctx -> {
                String s = "UK AI Companion: " + (active ? "active" : "inactive (" + inactiveWhy + ")")
                    + "; API key " + (ai.hasKey() ? "configured" : "missing") + "; model " + ai.model();
                ctx.getSource().sendSuccess(() -> Component.literal(s), false);
                return Command.SINGLE_SUCCESS;
            }))));

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (active && store != null) handleChat(sender.level().getServer(), sender, message);
        });
    }

    // ---- server thread from here (chat event) ----

    private void handleChat(MinecraftServer server, ServerPlayer player, PlayerChatMessage message) {
        ParsedCommand cmd = CommandParser.parse(message.signedContent());
        if (cmd == null) return;
        if (cmd.group()) {
            reply(player, "System", "Group orders are not available: the Unstable Kingdoms army roster API is not verified yet.");
            return;
        }
        ServerPlayer bot = VexBotAdapter.resolve(server, cmd.addressee());
        if (bot == null) return; // not a known NPC: treat as ordinary chat
        String botName = bot.getName().getString();
        if (bot.level() != player.level() || bot.distanceTo(player) > config.maxCommandDistance) {
            reply(player, botName, "(too far away to hear you)");
            return;
        }
        NpcProfile profile = store.get(botName);
        switch (cmd.intent()) {
            case FOLLOW, STOP -> run(player, bot, profile, cmd.intent() == Intent.FOLLOW
                ? ActionValidator.Type.FOLLOW : ActionValidator.Type.STOP, null);
            case GUARD, PATROL, RETURN_HOME ->
                reply(player, botName, "I cannot do that yet: no verified order system exists for it.");
            case UNKNOWN -> askModel(server, player, botName, profile, cmd.body());
        }
    }

    private void askModel(MinecraftServer server, ServerPlayer player, String botName, NpcProfile profile, String body) {
        if (!ai.hasKey()) { reply(player, botName, "(my mind is quiet: no API key is configured)"); return; }
        String prompt = "Character: " + profile.summary() + "\nPlayer says: " + body;
        ai.complete(SYSTEM_PROMPT, prompt).whenComplete((text, err) -> server.execute(() -> {
            if (err != null) { reply(player, botName, "(I could not think of a reply right now)"); return; }
            ActionValidator.Result r = ActionJson.parse(text);
            if (!r.ok()) { reply(player, botName, "(I did not understand myself)"); return; }
            // Re-resolve: the world may have changed while the request was in flight.
            ServerPlayer bot = VexBotAdapter.resolve(server, botName);
            if (bot == null || player.hasDisconnected() || bot.level() != player.level()
                || bot.distanceTo(player) > config.maxCommandDistance) return;
            NpcProfile p = store.get(botName);
            p.remember("Player " + player.getName().getString() + " said: " + body);
            store.markDirty();
            run(player, bot, p, r.action().type(), r.action().say());
        }));
    }

    private void run(ServerPlayer player, ServerPlayer bot, NpcProfile profile, ActionValidator.Type type, String say) {
        String botName = bot.getName().getString();
        String playerName = player.getName().getString();
        switch (type) {
            case SAY -> reply(player, botName, say);
            case FOLLOW -> {
                boolean ok = VexBotAdapter.follow(botName, playerName);
                if (ok) { profile.currentOrder = "follow " + playerName; profile.remember("Ordered to follow " + playerName); store.markDirty(); }
                reply(player, botName, ok ? (say != null && !say.isEmpty() ? say : "Lead on, I follow.") : "I could not follow you.");
            }
            case STOP -> {
                boolean ok = VexBotAdapter.stop(botName);
                if (ok) { profile.currentOrder = "none"; profile.remember("Order cancelled by " + playerName); store.markDirty(); }
                reply(player, botName, ok ? (say != null && !say.isEmpty() ? say : "As you wish.") : "I could not stop.");
            }
        }
    }

    private static void reply(ServerPlayer to, String from, String text) {
        to.sendSystemMessage(Component.literal("<" + from + "> " + text));
    }
}
