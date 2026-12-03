package uk.aicompanion.mc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/uk_ai_companion.json. The key may instead come from env OPENROUTER_API_KEY (preferred). */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean enabled = true;
    public String apiKey = "";
    public String model = "openai/gpt-4o-mini";
    public long minIntervalMs = 1500;
    public int timeoutSeconds = 15;
    public int maxCommandDistance = 32;

    public static Config load(Path file) {
        Config c = new Config();
        try {
            if (Files.exists(file)) {
                Config read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Config.class);
                if (read != null) c = read;
            } else {
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(c), StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
            c = new Config(); // unreadable config -> safe defaults, no key
        }
        c.maxCommandDistance = Math.max(4, Math.min(64, c.maxCommandDistance));
        return c;
    }

    public String effectiveKey() {
        String env = System.getenv("OPENROUTER_API_KEY");
        return env != null && !env.isBlank() ? env.trim() : (apiKey == null ? "" : apiKey.trim());
    }
}
