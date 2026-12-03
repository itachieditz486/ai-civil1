package uk.aicompanion.core;

import java.util.Map;
import java.util.Set;

/**
 * Strict validation of an AI-proposed action. AI output is untrusted: unknown action names, unknown
 * keys, wrong types and oversized text are all rejected. Only registered actions can ever run.
 */
public final class ActionValidator {
    public enum Type { SAY, FOLLOW, STOP }

    public record Action(Type type, String say) { }
    public record Result(Action action, String rejection) {
        public boolean ok() { return action != null; }
    }

    private static final Set<String> KEYS = Set.of("action", "say");
    public static final int MAX_SAY = 200;

    private ActionValidator() { }

    public static Result validate(Map<String, Object> raw) {
        if (raw == null) return reject("not a JSON object");
        for (String k : raw.keySet()) if (!KEYS.contains(k)) return reject("unknown field: " + k);
        Object a = raw.get("action");
        if (!(a instanceof String name)) return reject("missing action");
        Type type;
        switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "say" -> type = Type.SAY;
            case "follow" -> type = Type.FOLLOW;
            case "stop" -> type = Type.STOP;
            default -> { return reject("unregistered action: " + clip(name)); }
        }
        Object s = raw.get("say");
        String say = null;
        if (s != null) {
            if (!(s instanceof String str)) return reject("say must be text");
            say = str.replaceAll("[\\p{Cntrl}&&[^\\n]]", "").trim();
            if (say.length() > MAX_SAY) say = say.substring(0, MAX_SAY);
        }
        if (type == Type.SAY && (say == null || say.isEmpty())) return reject("say action needs text");
        return new Result(new Action(type, say), null);
    }

    private static Result reject(String why) { return new Result(null, why); }
    private static String clip(String s) { return s.length() > 24 ? s.substring(0, 24) : s; }
}
