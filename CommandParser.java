package uk.aicompanion.core;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses chat lines of the form "Yassine, follow me" / "ياسين، اتبعني".
 * Pure logic: no Minecraft or network dependencies.
 * A line that does not start with "Addressee," is NOT a command and returns null,
 * so ordinary chat is never swallowed.
 */
public final class CommandParser {
    private static final Pattern ADDRESS =
        Pattern.compile("^\\s*([\\p{L}][\\p{L}\\p{N} _'\\-]{0,40}?)\\s*[,\\u060C:]\\s*(.+?)\\s*$", Pattern.DOTALL);

    private static final List<String> GROUP_ALIASES = List.of(
        "my great army", "my army", "my empire", "my civilization", "my civilisation",
        "جيشي العظيم", "جيشي", "امبراطوريتي", "إمبراطوريتي", "حضارتي");

    private static final List<String> FOLLOW = List.of("follow me", "come with me", "escort me", "اتبعني", "تعال معي", "رافقني");
    private static final List<String> STOP = List.of("stop", "cancel", "halt", "stand down", "at ease", "توقف", "إلغاء", "الغ", "قف");
    private static final List<String> GUARD = List.of("guard this", "guard here", "hold this", "احرس");
    private static final List<String> PATROL = List.of("patrol", "دورية", "تجول");
    private static final List<String> HOME = List.of("return to the castle", "go home", "return home", "ارجع", "عد إلى القلعة");

    private CommandParser() { }

    public static ParsedCommand parse(String raw) {
        if (raw == null || raw.length() > 300) return null;
        Matcher m = ADDRESS.matcher(raw);
        if (!m.matches()) return null;
        String who = m.group(1).trim();
        String body = m.group(2).trim();
        if (who.isEmpty() || body.isEmpty()) return null;
        String whoNorm = norm(who);
        boolean group = GROUP_ALIASES.stream().anyMatch(a -> norm(a).equals(whoNorm));
        return new ParsedCommand(who, group, body, intentOf(body));
    }

    static Intent intentOf(String body) {
        String b = norm(body);
        // STOP is checked first so "stop following me" cancels instead of following.
        if (containsAny(b, STOP)) return Intent.STOP;
        if (containsAny(b, FOLLOW)) return Intent.FOLLOW;
        if (containsAny(b, HOME)) return Intent.RETURN_HOME;
        if (containsAny(b, PATROL)) return Intent.PATROL;
        if (containsAny(b, GUARD)) return Intent.GUARD;
        return Intent.UNKNOWN;
    }

    private static boolean containsAny(String hay, List<String> needles) {
        for (String n : needles) if (hay.contains(norm(n))) return true;
        return false;
    }

    /** Lower-case, strip Arabic diacritics/tatweel, unify alef forms. */
    static String norm(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        t = t.replaceAll("[\\u064B-\\u065F\\u0640]", "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا');
        return t.replaceAll("\\s+", " ").trim();
    }
}
