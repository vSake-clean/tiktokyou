package Z;

import com.ss.android.ugc.aweme.im.common.model.IMStickerRef;
import com.ss.android.ugc.aweme.im.common.model.StickerItem;
import com.ss.android.ugc.aweme.im.sticker.api.model.GetStickerRequest;
import com.ss.android.ugc.aweme.im.sticker.api.model.GetStickerResp;
import com.ss.android.ugc.aweme.stickerstore.api.StickerApiV2;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 * Keeps the stickers in the user's packs working. TikTok's image addresses are signed and stop loading after a while,
 * and packs made by older versions lack data some sticker kinds need to be sent. This asks TikTok for the stickers by
 * id (the request its own app uses to open a sticker) and stores the fresh copy. A sticker TikTok does not return and
 * whose image no longer loads is marked "gone": it cannot be shown or sent any more.
 */
final class StickerRefresh {
    static final long HOUR = 3600_000L;
    static final long MAX_AGE = 72 * HOUR;
    static final int BATCH = 20;
    static final Pattern EXPIRES = Pattern.compile("[?&]x-expires=(\\d{9,11})");

    static Method request;
    static Object api;

    private StickerRefresh() {
    }

    /** Checks all packs in the background; cheap when nothing is old, so it can run each time the panel opens. */
    static void run() {
        StickerPacks.worker.execute(() -> {
            try {
                long now = System.currentTimeMillis();
                ArrayList<IMStickerRef> refs = new ArrayList<>();
                HashSet<Long> ids = new HashSet<>();
                synchronized (StickerPacks.class) {
                    for (StickerPacks.Pack p : StickerPacks.packs()) {
                        for (JSONObject o : p.stickers) {
                            if (old(o, now) && ids.add(StickerPacks.stickerId(o))) {
                                o.put("asked", now);
                                refs.add(ref(o));
                            }
                        }
                    }
                }
                for (int i = 0; i < refs.size(); i += BATCH) {
                    ask(new ArrayList<>(refs.subList(i, Math.min(i + BATCH, refs.size()))));
                }
            } catch (Throwable th) {
                StickerPacks.error("cannot refresh pack stickers", th);
            }
        });
    }

    static boolean old(JSONObject o, long now) {
        if (now - o.optLong("asked") < HOUR) {
            return false;
        }
        long expires = expires(o);
        return !o.has("item") || now - o.optLong("t") > MAX_AGE || (expires > 0 && expires < now + HOUR);
    }

    /** When the sticker's image address stops working (ms), or 0 when it does not say. */
    static long expires(JSONObject o) {
        String url = StickerPacks.firstUrl(o.optJSONObject(o.has("anim") ? "anim" : "static"));
        Matcher m = url != null ? EXPIRES.matcher(url) : null;
        return m != null && m.find() ? Long.parseLong(m.group(1)) * 1000L : 0L;
    }

    static IMStickerRef ref(JSONObject o) {
        String thirdParty = null;
        if (o.has("item")) {
            try {
                thirdParty = StickerPacks.toStickerItem(o).stickerBase.thirdPartyStickerId;
            } catch (Throwable th) {
            }
        }
        return new IMStickerRef(Integer.valueOf(o.optInt("type")), Long.valueOf(StickerPacks.stickerId(o)), thirdParty);
    }

    static void ask(final List<IMStickerRef> refs) throws Exception {
        if (request == null) {
            api = Class.forName("X.0Fah").getMethod("LIZJ").invoke(null);
            request = StickerApiV2.class.getMethod("LJII", GetStickerRequest.class, String.class, Class.forName("X.03z4"));
        }
        // a suspend function: the answer comes back here, or right away when it did not have to wait
        Object now = request.invoke(api, new GetStickerRequest(refs, false, null), null,
                StickerPacks.continuation((result, failed) -> {
                    if (failed) {
                        StickerPacks.debug("refresh of " + refs.size() + " stickers failed: " + result);
                    } else {
                        store(refs, result);
                    }
                }));
        if (now instanceof GetStickerResp) {
            store(refs, now);
        }
    }

    static void store(List<IMStickerRef> refs, Object result) {
        try {
            List<?> items = result instanceof GetStickerResp ? ((GetStickerResp) result).getStickers() : null;
            int updated = 0;
            HashSet<Long> got = new HashSet<>();
            synchronized (StickerPacks.class) {
                for (int i = 0; items != null && i < items.size(); i++) {
                    Object item = items.get(i);
                    JSONObject fresh = item instanceof StickerItem ? StickerPacks.fromStickerItem((StickerItem) item) : null;
                    if (fresh == null) {
                        continue;
                    }
                    got.add(StickerPacks.stickerId(fresh));
                    for (StickerPacks.Pack p : StickerPacks.packs()) {
                        int at = StickerPacks.indexOf(p, StickerPacks.stickerId(fresh));
                        if (at >= 0) {
                            merge(p.stickers.get(at), fresh);
                            updated++;
                        }
                    }
                }
                if (updated > 0) {
                    StickerPacks.save();
                }
            }
            ArrayList<IMStickerRef> lost = new ArrayList<>();
            StringBuilder missing = new StringBuilder();
            for (IMStickerRef r : refs) {
                if (!got.contains(r.stickerId)) {
                    lost.add(r);
                    missing.append(' ').append(r.stickerId).append("/type ").append(r.stickerType);
                }
            }
            StickerPacks.debug("refreshed " + updated + " of " + refs.size() + " stickers"
                    + (missing.length() > 0 ? ", TikTok did not return:" + missing : ""));
            if (updated > 0) {
                StickerPackHooks.main.post(() -> StickerPacks.publish(StickerPacks.packs()));
            }
            // an error, or an answer without any of many stickers, says nothing about a single one
            boolean answered = result instanceof GetStickerResp && ((GetStickerResp) result).status_code == 0
                    && (!got.isEmpty() || refs.size() <= 3);
            if (answered && !lost.isEmpty()) {
                StickerPackUi.loader.execute(() -> checkLost(lost));
            }
        } catch (Throwable th) {
            StickerPacks.error("cannot store refreshed stickers", th);
        }
    }

    /** Marks the stickers TikTok did not return whose image is refused too; an image that loads clears the mark. */
    static void checkLost(List<IMStickerRef> lost) {
        for (IMStickerRef r : lost) {
            long id = r.stickerId.longValue();
            JSONObject o = StickerPacks.packedSticker(id);
            String url = o != null ? StickerPacks.firstUrl(o.optJSONObject(o.has("anim") ? "anim" : "static")) : null;
            int status = url != null ? StickerPackUi.status(url) : 0;
            boolean dead = status == 403 || status == 404 || status == 410;
            StickerPacks.debug("sticker " + id + " not returned, its image answers " + status);
            if (!dead && status != 200) {
                continue;
            }
            boolean changed = false;
            synchronized (StickerPacks.class) {
                for (StickerPacks.Pack p : StickerPacks.packs()) {
                    int at = StickerPacks.indexOf(p, id);
                    if (at < 0 || p.stickers.get(at).has("gone") == dead) {
                        continue;
                    }
                    try {
                        p.stickers.get(at).put("gone", dead ? Boolean.TRUE : null);
                        changed = true;
                    } catch (org.json.JSONException e) {
                        StickerPacks.error("cannot mark sticker " + id, e);
                    }
                }
                if (changed) {
                    StickerPacks.save();
                }
            }
        }
    }

    /** Takes the images and the original from the fresh copy, and keeps where the sticker came from. */
    static void merge(JSONObject o, JSONObject fresh) throws Exception {
        boolean hadStill = o.has("static");
        o.remove("static");
        o.remove("anim");
        o.remove("gone");
        for (String key : new String[]{"static", "anim", "type", "item", "t"}) {
            if (fresh.has(key)) {
                o.put(key, fresh.get(key));
            }
        }
        if (!o.has("name") && fresh.has("name")) {
            o.put("name", fresh.get("name"));
        }
        // an animated sticker of a TikTok pack also has a still image: the thumbnail
        JSONObject anim = o.optJSONObject("anim");
        if (hadStill && !o.has("static") && anim != null && anim.has("low")) {
            o.put("static", new JSONObject().put("mid", anim.get("low")));
        }
    }
}
