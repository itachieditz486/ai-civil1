package uk.aicompanion.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import uk.aicompanion.core.NpcProfile;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Persists add-on profiles in its own file. Atomic writes; a corrupt file is set aside, never crashes. */
public final class ProfileStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, NpcProfile>>() { }.getType();
    public static final int MAX_PROFILES = 2000;

    private final Path file;
    private final Map<String, NpcProfile> profiles = new LinkedHashMap<>();
    private boolean dirty;

    public ProfileStore(Path file) { this.file = file; }

    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }

    public void load() {
        profiles.clear();
        if (!Files.exists(file)) return;
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, NpcProfile> loaded = GSON.fromJson(json, MAP_TYPE);
            if (loaded != null) {
                for (Map.Entry<String, NpcProfile> e : loaded.entrySet()) {
                    if (e.getValue() != null && e.getValue().name != null && profiles.size() < MAX_PROFILES) {
                        profiles.put(key(e.getKey()), e.getValue().sanitize());
                    }
                }
            }
        } catch (Exception ex) {
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis()),
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { }
            profiles.clear();
        }
    }

    public NpcProfile get(String name) {
        NpcProfile p = profiles.get(key(name));
        if (p == null) {
            if (profiles.size() >= MAX_PROFILES) return NpcProfile.create(name); // not stored: bounded
            p = NpcProfile.create(name);
            profiles.put(key(name), p);
            dirty = true;
        }
        return p;
    }

    public void markDirty() { dirty = true; }

    public void saveIfDirty() {
        if (!dirty) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(profiles, MAP_TYPE), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException ignored) {
            // keep dirty=true so the next attempt retries
        }
    }
}
