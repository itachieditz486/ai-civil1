package uk.aicompanion.ai;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import uk.aicompanion.core.ActionValidator;

import java.util.LinkedHashMap;
import java.util.Map;

/** Turns raw model text into a validated action; anything malformed is rejected. */
public final class ActionJson {
    private ActionJson() { }

    public static ActionValidator.Result parse(String modelText) {
        if (modelText == null) return new ActionValidator.Result(null, "empty reply");
        String t = modelText.trim();
        int a = t.indexOf('{'), b = t.lastIndexOf('}');
        if (a < 0 || b <= a) return new ActionValidator.Result(null, "no JSON object in reply");
        try {
            JsonElement el = JsonParser.parseString(t.substring(a, b + 1));
            if (!el.isJsonObject()) return new ActionValidator.Result(null, "not a JSON object");
            JsonObject o = el.getAsJsonObject();
            Map<String, Object> map = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonElement v = e.getValue();
                map.put(e.getKey(), v.isJsonPrimitive() && v.getAsJsonPrimitive().isString() ? v.getAsString() : v.toString());
            }
            // Non-string values for "action"/"say" arrive as strings of JSON; "say" length/shape is re-checked.
            return ActionValidator.validate(map);
        } catch (Exception e) {
            return new ActionValidator.Result(null, "malformed JSON");
        }
    }
}
