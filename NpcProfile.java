package uk.aicompanion.core;

import java.util.ArrayList;
import java.util.List;

/** Add-on-owned data for one NPC. Original Unstable Kingdoms data is never touched. */
public final class NpcProfile {
    public static final int CURRENT_VERSION = 1;
    public static final int MAX_MEMORIES = 24;
    public static final int MAX_MEMORY_LEN = 160;

    public int version = CURRENT_VERSION;
    public String name;
    /** Derived once from the name, so two NPCs differ deterministically and stay stable. */
    public int boldness;      // 0..9
    public int warmth;        // 0..9
    public int curiosity;     // 0..9
    public String currentOrder = "none";
    public List<String> memories = new ArrayList<>();

    public NpcProfile() { }

    public static NpcProfile create(String name) {
        NpcProfile p = new NpcProfile();
        p.name = name;
        int h = name.toLowerCase(java.util.Locale.ROOT).hashCode();
        p.boldness = Math.floorMod(h, 10);
        p.warmth = Math.floorMod(h / 10, 10);
        p.curiosity = Math.floorMod(h / 100, 10);
        return p;
    }

    public void remember(String text) {
        if (text == null || text.isBlank()) return;
        String t = text.length() > MAX_MEMORY_LEN ? text.substring(0, MAX_MEMORY_LEN) : text;
        memories.add(t);
        while (memories.size() > MAX_MEMORIES) memories.remove(0);
    }

    /** Compact text for prompts. */
    public String summary() {
        int from = Math.max(0, memories.size() - 5);
        return "name=" + name + "; bold=" + boldness + "; warm=" + warmth + "; curious=" + curiosity
            + "; order=" + currentOrder + "; recent=" + memories.subList(from, memories.size());
    }

    /** Fix up anything loaded from disk so it respects bounds. */
    public NpcProfile sanitize() {
        if (memories == null) memories = new ArrayList<>();
        while (memories.size() > MAX_MEMORIES) memories.remove(0);
        if (currentOrder == null) currentOrder = "none";
        boldness = Math.max(0, Math.min(9, boldness));
        warmth = Math.max(0, Math.min(9, warmth));
        curiosity = Math.max(0, Math.min(9, curiosity));
        version = CURRENT_VERSION;
        return this;
    }
}
