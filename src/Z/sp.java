package Z;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.collections.SetsKt;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.text.StringsKt;
import ni.shikatu.kotlinx.serialization.json.Json;
import ni.shikatu.kotlinx.serialization.json.JsonArray;
import ni.shikatu.kotlinx.serialization.json.JsonElement;
import ni.shikatu.kotlinx.serialization.json.JsonElementKt;
import ni.shikatu.kotlinx.serialization.json.JsonObject;
import ni.shikatu.kotlinx.serialization.json.JsonPrimitive;

public final class sp {
    public final String a;
    public final JsonObject b;
    public final long c;
    public final long d;
    public final List e;

    public sp(String str) {
        this.a = str;
        JsonObject root = null;
        if (str != null) {
            Object result;
            try {
                Result.Companion companion = Result.Companion;
                JsonElement element = Json.Default.parseToJsonElement(str);
                result = ResultCompat.constructor(element instanceof JsonObject ? (JsonObject) element : null);
            } catch (Throwable th) {
                Result.Companion companion2 = Result.Companion;
                result = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            root = (JsonObject) (ResultCompat.isFailure(result) ? null : result);
        }
        this.b = root;
        JsonElement policyElement = root != null ? (JsonElement) root.get("update_policy") : null;
        JsonObject policy = policyElement instanceof JsonObject ? (JsonObject) policyElement : null;
        Long snoozeDays = a(policy, "snooze_days");
        this.c = snoozeDays != null && 1 <= snoozeDays.longValue() && snoozeDays.longValue() < 31 ? snoozeDays.longValue() : 3L;
        Long minDynamic = a(policy, "min_dynamic");
        this.d = minDynamic != null && minDynamic.longValue() > 0 ? minDynamic.longValue() : 0L;
        JsonElement phrasesElement = root != null ? (JsonElement) root.get("caption_ad_phrases") : null;
        JsonArray phrases = phrasesElement instanceof JsonArray ? (JsonArray) phrasesElement : null;
        List valid = null;
        if (phrases != null && phrases.size() <= 64) {
            ArrayList accepted = new ArrayList();
            for (Object phraseObject : phrases) {
                if (!(phraseObject instanceof JsonPrimitive) || !((JsonPrimitive) phraseObject).isString()) {
                    continue;
                }
                String phrase = StringsKt.trim(((JsonPrimitive) phraseObject).getContent()).toString();
                if (1 <= phrase.length() && phrase.length() < 161) {
                    accepted.add(phrase);
                }
            }
            if (accepted.size() == phrases.size()) {
                valid = CollectionsKt.distinct(accepted);
            }
        }
        this.e = valid;
    }

    public static Long a(JsonObject jsonObject, String str) {
        JsonElement jsonElement = jsonObject != null ? (JsonElement) jsonObject.get(str) : null;
        JsonPrimitive jsonPrimitive = jsonElement instanceof JsonPrimitive ? (JsonPrimitive) jsonElement : null;
        if (jsonPrimitive != null) {
            if (jsonPrimitive.isString()) {
                jsonPrimitive = null;
            }
            if (jsonPrimitive != null) {
                return JsonElementKt.getLongOrNull(jsonPrimitive);
            }
        }
        return null;
    }

    public static String a(JsonObject jsonObject, String str, int i) {
        String content;
        String obj;
        int length;
        JsonElement jsonElement = jsonObject != null ? (JsonElement) jsonObject.get(str) : null;
        JsonPrimitive jsonPrimitive = jsonElement instanceof JsonPrimitive ? (JsonPrimitive) jsonElement : null;
        if (jsonPrimitive != null) {
            if (!jsonPrimitive.isString()) {
                jsonPrimitive = null;
            }
            if (jsonPrimitive != null && (content = jsonPrimitive.getContent()) != null && (obj = StringsKt.trim(content).toString()) != null && 1 <= (length = obj.length()) && length <= i) {
                return obj;
            }
        }
        return null;
    }

    public static String a(String str, Set set) {
        Object obj;
        if (str != null) {
            try {
                Result.Companion companion = Result.Companion;
                obj = ResultCompat.constructor(new URI(str));
            } catch (Throwable th) {
                Result.Companion companion2 = Result.Companion;
                obj = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            if (ResultCompat.isFailure(obj)) {
                obj = null;
            }
            URI uri = (URI) obj;
            if (uri != null) {
                if (Intrinsics.areEqual(uri.getScheme(), "https") && set.contains(uri.getHost()) && Intrinsics.areEqual(uri.getRawAuthority(), uri.getHost()) && uri.getPort() == -1) {
                    return str;
                }
                return null;
            }
        }
        return null;
    }

    public final String a(String str, String str2) {
        String str3;
        String str4;
        Set of = SetsKt.setOf((Intrinsics.areEqual(str, "telegram") ? "t.me" : "ttyou.app"));
        JsonObject jsonObject = this.b;
        JsonElement jsonElement = jsonObject != null ? (JsonElement) jsonObject.get("links") : null;
        String a = a(a(jsonElement instanceof JsonObject ? (JsonObject) jsonElement : null, str, 512), of);
        return a == null ? str2 : a;
    }

    public static final String a(sp spVar, Locale locale, JsonObject jsonObject, String str, int i) {
        JsonElement jsonElement = jsonObject != null ? (JsonElement) jsonObject.get(str) : null;
        JsonObject jsonObject2 = jsonElement instanceof JsonObject ? (JsonObject) jsonElement : null;
        if (jsonObject2 == null) {
            return null;
        }
        String languageTag = locale.toLanguageTag();
        String a = a(jsonObject2, languageTag, i);
        if (a != null) {
            return a;
        }
        String language = locale.getLanguage();
        String a2 = a(jsonObject2, language, i);
        return a2 == null ? a(jsonObject2, "en", i) : a2;
    }
}
