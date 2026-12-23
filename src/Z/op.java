package Z;

import java.util.HashMap;
import java.util.Map;
import ni.shikatu.kotlinx.serialization.json.JsonArray;
import ni.shikatu.kotlinx.serialization.json.JsonElement;
import ni.shikatu.kotlinx.serialization.json.JsonElementKt;
import ni.shikatu.kotlinx.serialization.json.JsonNull;
import ni.shikatu.kotlinx.serialization.json.JsonObject;
import ni.shikatu.kotlinx.serialization.json.JsonPrimitive;

public final class op {
    public final sp a;
    public final Map b;
    public final HashMap c;

    public op(sp spVar, Map map) {
        this.a = spVar;
        this.b = map;
        HashMap values = new HashMap(map);
        JsonElement overridesElement = spVar.b != null ? (JsonElement) spVar.b.get("overrides") : null;
        JsonObject overrides = overridesElement instanceof JsonObject ? (JsonObject) overridesElement : null;
        if (overrides != null) {
            Object setElement = overrides.get("set");
            if (setElement instanceof JsonObject) {
                for (Object entryObject : ((JsonObject) setElement).entrySet()) {
                    Map.Entry entry = (Map.Entry) entryObject;
                    String key = (String) entry.getKey();
                    JsonElement element = (JsonElement) entry.getValue();
                    if (element == JsonNull.INSTANCE) {
                        if (values.containsKey(key)) {
                            values.put(key, null);
                        }
                        continue;
                    }
                    Object parsed = null;
                    if (element instanceof JsonPrimitive) {
                        JsonPrimitive primitive = (JsonPrimitive) element;
                        if (primitive.isString()) {
                            parsed = primitive.getContent();
                        } else {
                            parsed = JsonElementKt.getBooleanOrNull(primitive);
                            if (parsed == null) {
                                Long number = JsonElementKt.getLongOrNull(primitive);
                                if (number == null) {
                                    parsed = JsonElementKt.getDoubleOrNull(primitive);
                                } else if (-2147483648L <= number.longValue() && number.longValue() <= 2147483647L) {
                                    parsed = Integer.valueOf((int) number.longValue());
                                } else {
                                    parsed = number;
                                }
                            }
                        }
                    }
                    if (parsed == null) {
                        continue;
                    }
                    // An override is accepted only when it fits the type of the built-in value.
                    Object current = values.get(key);
                    Object accepted = null;
                    if (current instanceof Boolean) {
                        accepted = parsed instanceof Boolean ? parsed : null;
                    } else if (current instanceof String) {
                        accepted = parsed instanceof String ? parsed : null;
                    } else if (current instanceof Integer) {
                        accepted = parsed instanceof Integer ? parsed : null;
                    } else if (current instanceof Long) {
                        if (parsed instanceof Integer) {
                            accepted = Long.valueOf(((Number) parsed).intValue());
                        } else if (parsed instanceof Long) {
                            accepted = parsed;
                        }
                    } else if (current instanceof Double) {
                        if (parsed instanceof Number) {
                            double number = ((Number) parsed).doubleValue();
                            accepted = Math.abs(number) <= Double.MAX_VALUE ? Double.valueOf(number) : null;
                        }
                    } else if (current instanceof Float) {
                        if (parsed instanceof Number) {
                            float number = ((Number) parsed).floatValue();
                            accepted = Math.abs(number) <= Float.MAX_VALUE ? Float.valueOf(number) : null;
                        }
                    }
                    if (accepted != null) {
                        values.put(key, accepted);
                    }
                }
            }
            Object removeElement = overrides.get("remove");
            if (removeElement instanceof JsonArray) {
                for (Object element : (JsonArray) removeElement) {
                    if (element instanceof JsonPrimitive && ((JsonPrimitive) element).isString()) {
                        values.remove(((JsonPrimitive) element).getContent());
                    }
                }
            }
        }
        this.c = values;
    }
}
