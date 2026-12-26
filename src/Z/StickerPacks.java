package Z;

import android.content.Context;
import com.ss.android.ugc.aweme.base.model.UrlModel;
import com.ss.android.ugc.aweme.comment.model.CommentStickerStruct;
import com.ss.android.ugc.aweme.im.common.model.SetSticker;
import com.ss.android.ugc.aweme.im.common.model.StickerBase;
import com.ss.android.ugc.aweme.im.common.model.StickerImage;
import com.ss.android.ugc.aweme.im.common.model.StickerItem;
import com.ss.android.ugc.aweme.im.common.model.StickerSubType;
import com.ss.android.ugc.aweme.im.common.model.StickerUrlStruct;
import com.ss.android.ugc.aweme.im.sticker.api.model.StickerSetInfo;
import com.windukk.mod.Main;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SakeTok: the user's own sticker packs, kept on the phone only (files/saketok_stickers/packs.json).
 *
 * A pack is a list of TikTok stickers the user picked by long-pressing them. Each sticker is stored with
 * everything the host needs to show and send it again (its real id, set id, author, type and image URLs),
 * so sending one from a pack is the same as sending it from TikTok's own pack. Packs get negative ids, which
 * TikTok never uses, and show up as extra tabs in the sticker panel (Z.StickerPackHooks).
 *
 * Besides the packs the file keeps which of TikTok's packs the user hid and the TikTok packs seen in the
 * panel, so settings can list them.
 */
public final class StickerPacks {
    /** Pack ids count down from here. */
    static final long FIRST_ID = -1000001L;
    /** The three StickerSubType constants in the order comments number them (0, 1, 2). */
    static final String[] SUB_TYPES = {"REGULAR", "DEFAULT", "CUSTOMIZED"};

    public static final class Pack {
        public long id;
        public String name;
        public final ArrayList<JSONObject> stickers = new ArrayList<>();
    }

    public static final class Known {
        public long id;
        public String name;
        public String icon;
    }

    static final ArrayList<Pack> packs = new ArrayList<>();
    static final HashSet<Long> hidden = new HashSet<>();
    static final LinkedHashMap<Long, Known> known = new LinkedHashMap<>();
    static boolean hideAll;
    static long nextId = FIRST_ID;
    static boolean loaded;

    private StickerPacks() {
    }

    /**
     * Sticker pack events also go to Android/data/<package>/files/saketok_stickers.log, which adb can read (logcat
     * rotates within minutes in TikTok).
     */
    static void debug(String message) {
        g7.a(4, "Sticker packs: " + message, null);
        write(message);
    }

    static void error(String message, Throwable th) {
        g7.a(6, "Sticker packs: " + message, th);
        write(message + (th != null ? "\n" + android.util.Log.getStackTraceString(th) : ""));
    }

    static synchronized void write(String message) {
        try {
            Context context = Main.appContext;
            File dir = context != null ? context.getExternalFilesDir(null) : null;
            if (dir == null) {
                return;
            }
            File f = new File(dir, "saketok_stickers.log");
            if (f.length() > 512 * 1024) {
                f.delete();
            }
            FileWriter w = new FileWriter(f, true);
            try {
                w.write(new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date()) + " " + message + "\n");
            } finally {
                w.close();
            }
        } catch (Throwable th) {
        }
    }

    static File file(Context context) {
        return new File(new File(context.getFilesDir(), "saketok_stickers"), "packs.json");
    }

    static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        Context context = Main.appContext;
        if (context == null) {
            return;
        }
        File f = file(context);
        if (!f.isFile()) {
            return;
        }
        try {
            byte[] data = new byte[(int) f.length()];
            InputStream in = new FileInputStream(f);
            try {
                int off = 0;
                while (off < data.length) {
                    int n = in.read(data, off, data.length - off);
                    if (n < 0) {
                        break;
                    }
                    off += n;
                }
            } finally {
                in.close();
            }
            JSONObject root = new JSONObject(new String(data, StandardCharsets.UTF_8));
            boolean repaired = false;
            nextId = root.optLong("nextId", FIRST_ID);
            hideAll = root.optBoolean("hideAll", false);
            JSONArray list = root.optJSONArray("packs");
            for (int i = 0; list != null && i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                Pack p = new Pack();
                p.id = o.getLong("id");
                p.name = o.optString("name", "");
                JSONArray st = o.optJSONArray("stickers");
                for (int j = 0; st != null && j < st.length(); j++) {
                    JSONObject sticker = st.getJSONObject(j);
                    repaired |= repairFavourite(sticker);
                    p.stickers.add(sticker);
                }
                packs.add(p);
                if (p.id <= nextId) {
                    nextId = p.id - 1;
                }
            }
            JSONArray h = root.optJSONArray("hidden");
            for (int i = 0; h != null && i < h.length(); i++) {
                hidden.add(h.getLong(i));
            }
            JSONArray k = root.optJSONArray("known");
            for (int i = 0; k != null && i < k.length(); i++) {
                JSONObject o = k.getJSONObject(i);
                Known kn = new Known();
                kn.id = o.getLong("id");
                kn.name = o.optString("name", "");
                kn.icon = o.optString("icon", null);
                known.put(kn.id, kn);
            }
            if (repaired) {
                save();
                debug("repaired favourite stickers saved by an older version");
            }
        } catch (Throwable th) {
            error("cannot read " + f, th);
        }
    }

    /**
     * Older versions saved a favourite with the thumbnail as its still image and the full image as its animation, for
     * every sticker type, so a static sticker went out as an animated one and failed to send. This rebuilds it the way
     * TikTok's own converter (X.0Jbd.LJIILL) does: low = thumbnail, mid = image, as the animation only for
     * ANIMATED (2), otherwise as the still image.
     */
    static boolean repairFavourite(JSONObject o) {
        try {
            if (o.has("t") || o.has("src") || o.has("order") || o.has("sub")) {
                return false;
            }
            JSONObject st = o.optJSONObject("static");
            JSONObject an = o.optJSONObject("anim");
            if (st == null || an == null || st.has("low") || st.has("high") || st.has("uri") || an.has("low")
                    || !an.has("uri")) {
                return false;
            }
            JSONObject urls = new JSONObject();
            if (st.has("mid")) {
                urls.put("low", st.getJSONObject("mid"));
            }
            if (an.has("mid")) {
                urls.put("mid", an.getJSONObject("mid"));
            }
            o.remove("static");
            o.remove("anim");
            o.put(o.optInt("type", 1) == 2 ? "anim" : "static", urls);
            o.put("src", "fav");
            return true;
        } catch (Throwable th) {
            error("cannot repair sticker " + o.optLong("id"), th);
            return false;
        }
    }

    static synchronized void save() {
        Context context = Main.appContext;
        if (context == null) {
            return;
        }
        File f = file(context);
        try {
            JSONObject root = new JSONObject();
            root.put("nextId", nextId);
            root.put("hideAll", hideAll);
            JSONArray list = new JSONArray();
            for (Pack p : packs) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                JSONArray st = new JSONArray();
                for (JSONObject s : p.stickers) {
                    st.put(s);
                }
                o.put("stickers", st);
                list.put(o);
            }
            root.put("packs", list);
            JSONArray h = new JSONArray();
            for (Long id : hidden) {
                h.put(id.longValue());
            }
            root.put("hidden", h);
            JSONArray k = new JSONArray();
            for (Known kn : known.values()) {
                JSONObject o = new JSONObject();
                o.put("id", kn.id);
                o.put("name", kn.name);
                if (kn.icon != null) {
                    o.put("icon", kn.icon);
                }
                k.put(o);
            }
            root.put("known", k);
            File dir = f.getParentFile();
            if (dir != null && !dir.isDirectory()) {
                dir.mkdirs();
            }
            File tmp = new File(f.getPath() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            } finally {
                out.close();
            }
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (Throwable th) {
            error("cannot save " + f, th);
        }
    }

    // ---- backup (Z.Backup) ----

    /** The packs and the hidden TikTok packs, as packs.json keeps them. */
    static synchronized JSONObject exportPacks() throws Exception {
        ensureLoaded();
        JSONObject root = new JSONObject();
        JSONArray list = new JSONArray();
        for (Pack p : packs) {
            list.put(new JSONObject().put("name", p.name).put("stickers", new JSONArray(p.stickers)));
        }
        root.put("packs", list);
        root.put("hideAll", hideAll);
        root.put("hidden", new JSONArray(hidden));
        // a copy: the pack's own objects keep changing
        return new JSONObject(root.toString());
    }

    /** Adds the packs of a backup; one with the same name gets the stickers it lacks. Returns how many were added. */
    static synchronized int importPacks(JSONObject root) throws Exception {
        ensureLoaded();
        int added = 0;
        // two packs may share a name: each one of the backup goes into a pack of its own
        ArrayList<Pack> free = new ArrayList<>(packs);
        JSONArray list = root != null ? root.optJSONArray("packs") : null;
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONObject o = list.getJSONObject(i);
            String name = o.optString("name", "");
            Pack pack = null;
            for (Pack p : free) {
                if (name.equals(p.name)) {
                    pack = p;
                    free.remove(p);
                    break;
                }
            }
            if (pack == null) {
                pack = new Pack();
                pack.id = nextId--;
                pack.name = name;
                packs.add(pack);
            }
            JSONArray stickers = o.optJSONArray("stickers");
            for (int j = 0; stickers != null && j < stickers.length(); j++) {
                JSONObject sticker = stickers.optJSONObject(j);
                if (sticker != null && stickerId(sticker) != 0L && !contains(pack, sticker)) {
                    sticker.remove("asked");
                    sticker.remove("gone");
                    pack.stickers.add(sticker);
                    added++;
                }
            }
        }
        JSONArray h = root != null ? root.optJSONArray("hidden") : null;
        for (int i = 0; h != null && i < h.length(); i++) {
            hidden.add(h.getLong(i));
        }
        save();
        debug("restored " + added + " stickers from a backup");
        return added;
    }

    // ---- packs ----

    public static synchronized List<Pack> packs() {
        ensureLoaded();
        return new ArrayList<>(packs);
    }

    static synchronized Pack find(long id) {
        ensureLoaded();
        for (Pack p : packs) {
            if (p.id == id) {
                return p;
            }
        }
        return null;
    }

    static synchronized Pack create(String name) {
        ensureLoaded();
        Pack p = new Pack();
        p.id = nextId--;
        p.name = name;
        packs.add(p);
        save();
        return p;
    }

    static synchronized void delete(Pack p) {
        packs.remove(p);
        save();
    }

    static synchronized void rename(Pack p, String name) {
        p.name = name;
        save();
    }

    /** Moves a pack one place up (-1) or down (+1) in the tab row. */
    static synchronized boolean move(Pack p, int delta) {
        int i = packs.indexOf(p);
        int j = i + delta;
        if (i < 0 || j < 0 || j >= packs.size()) {
            return false;
        }
        packs.remove(i);
        packs.add(j, p);
        save();
        return true;
    }

    static long stickerId(JSONObject s) {
        return s.optLong("id", 0L);
    }

    static synchronized int indexOf(Pack p, long stickerId) {
        for (int i = 0; i < p.stickers.size(); i++) {
            if (stickerId(p.stickers.get(i)) == stickerId) {
                return i;
            }
        }
        return -1;
    }

    static synchronized boolean contains(Pack p, JSONObject sticker) {
        return indexOf(p, stickerId(sticker)) >= 0;
    }

    /** Adds the sticker at the end, or takes it out when the pack already has it. Returns true when added. */
    static synchronized boolean toggle(Pack p, JSONObject sticker) {
        int i = indexOf(p, stickerId(sticker));
        if (i >= 0) {
            p.stickers.remove(i);
            save();
            return false;
        }
        p.stickers.add(sticker);
        save();
        debug("added sticker " + stickerId(sticker) + " to pack " + p.id + " (" + p.stickers.size() + ")");
        cleanFavourites();
        StickerRefresh.run();
        return true;
    }

    static synchronized void removeAt(Pack p, int index) {
        if (index >= 0 && index < p.stickers.size()) {
            p.stickers.remove(index);
            save();
        }
    }

    /** Stickers of the pack that TikTok no longer has (Z.StickerRefresh marks them). */
    static synchronized int gone(Pack p) {
        int n = 0;
        for (JSONObject o : p.stickers) {
            n += o.has("gone") ? 1 : 0;
        }
        return n;
    }

    static synchronized int removeGone(Pack p) {
        int before = p.stickers.size();
        p.stickers.removeIf(o -> o.has("gone"));
        int removed = before - p.stickers.size();
        if (removed > 0) {
            save();
            debug("removed " + removed + " stickers TikTok no longer has from pack " + p.id);
        }
        return removed;
    }

    /** The user's own name for a sticker, in every pack that has it; an empty one takes it away. */
    static synchronized void label(long stickerId, String label) {
        for (Pack p : packs) {
            int i = indexOf(p, stickerId);
            if (i >= 0) {
                try {
                    p.stickers.get(i).put("label", label.isEmpty() ? null : label);
                } catch (org.json.JSONException e) {
                    error("cannot name sticker " + stickerId, e);
                }
            }
        }
        save();
    }

    static String title(JSONObject o) {
        String label = o.optString("label", "");
        return label.isEmpty() ? o.optString("name", "") : label;
    }

    static synchronized void moveSticker(Pack p, int from, int to) {
        if (from < 0 || from >= p.stickers.size() || to < 0 || to >= p.stickers.size() || from == to) {
            return;
        }
        JSONObject s = p.stickers.remove(from);
        p.stickers.add(to, s);
        save();
    }

    // ---- TikTok packs ----

    static synchronized boolean isHidden(long setId) {
        ensureLoaded();
        return hideAll || hidden.contains(setId);
    }

    static synchronized void setHidden(long setId, boolean hide) {
        ensureLoaded();
        if (hide ? hidden.add(setId) : hidden.remove(setId)) {
            save();
        }
    }

    static synchronized void setHideAll(boolean hide) {
        ensureLoaded();
        if (hideAll != hide) {
            hideAll = hide;
            save();
        }
    }

    static synchronized List<Known> known() {
        ensureLoaded();
        return new ArrayList<>(known.values());
    }

    /** Remembers TikTok packs seen in the panel, for the settings list. Saves only when something changed. */
    static synchronized void remember(List<Known> seen) {
        ensureLoaded();
        boolean changed = false;
        for (Known kn : seen) {
            Known old = known.get(kn.id);
            if (old == null || !eq(old.name, kn.name) || !eq(old.icon, kn.icon)) {
                known.put(kn.id, kn);
                changed = true;
            }
        }
        if (changed) {
            save();
        }
    }

    static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    // ---- sticker records ----

    static JSONObject urlModel(UrlModel m) throws Exception {
        if (m == null) {
            return null;
        }
        List<String> urls = m.getUrlList();
        if ((urls == null || urls.isEmpty()) && m.getUri() == null) {
            return null;
        }
        JSONObject o = new JSONObject();
        if (m.getUri() != null) {
            o.put("uri", m.getUri());
        }
        JSONArray a = new JSONArray();
        if (urls != null) {
            for (String u : urls) {
                a.put(u);
            }
        }
        o.put("urls", a);
        o.put("w", m.getWidth());
        o.put("h", m.getHeight());
        return o;
    }

    static UrlModel urlModel(JSONObject o) {
        if (o == null) {
            return null;
        }
        UrlModel m = new UrlModel();
        if (o.has("uri")) {
            m.setUri(o.optString("uri"));
        }
        ArrayList<String> urls = new ArrayList<>();
        JSONArray a = o.optJSONArray("urls");
        for (int i = 0; a != null && i < a.length(); i++) {
            urls.add(a.optString(i));
        }
        m.setUrlList(urls);
        m.setWidth(o.optInt("w"));
        m.setHeight(o.optInt("h"));
        return m;
    }

    static JSONObject urlStruct(UrlModel low, UrlModel mid, UrlModel high, String uri) throws Exception {
        JSONObject o = new JSONObject();
        JSONObject l = urlModel(low);
        JSONObject m = urlModel(mid);
        JSONObject h = urlModel(high);
        if (l == null && m == null && h == null) {
            return null;
        }
        if (l != null) {
            o.put("low", l);
        }
        if (m != null) {
            o.put("mid", m);
        }
        if (h != null) {
            o.put("high", h);
        }
        if (uri != null) {
            o.put("uri", uri);
        }
        return o;
    }

    static StickerUrlStruct imUrlStruct(JSONObject o) {
        if (o == null) {
            return null;
        }
        return new StickerUrlStruct(urlModel(o.optJSONObject("low")), urlModel(o.optJSONObject("mid")),
                urlModel(o.optJSONObject("high")), o.has("uri") ? o.optString("uri") : null);
    }

    static void putOpt(JSONObject o, String key, Object value) throws Exception {
        if (value != null) {
            o.put(key, value);
        }
    }

    static JSONObject fromSetSticker(SetSticker s) throws Exception {
        if (s == null || s.stickerId == null) {
            return null;
        }
        JSONObject o = new JSONObject();
        o.put("id", s.stickerId.longValue());
        putOpt(o, "name", s.name);
        putOpt(o, "type", s.stickerType);
        if (s.stickerSubType != null) {
            o.put("sub", ((Enum<?>) (Object) s.stickerSubType).name());
        }
        putOpt(o, "set", s.setId);
        putOpt(o, "author", s.authorUid);
        putOpt(o, "tier", s.tierId);
        putOpt(o, "order", s.displayOrder);
        putOpt(o, "orig", s.originalStickerId);
        putOpt(o, "tp", s.typingRecommendationId);
        if (s.expressions != null) {
            o.put("expr", new JSONArray(s.expressions));
        }
        StickerUrlStruct st = s.staticUrl;
        if (st != null) {
            putOpt(o, "static", urlStruct(st.lowResolutionUrl, st.midResolutionUrl, st.highResolutionUrl, st.uri));
        }
        StickerUrlStruct an = s.animateUrl;
        if (an != null) {
            putOpt(o, "anim", urlStruct(an.lowResolutionUrl, an.midResolutionUrl, an.highResolutionUrl, an.uri));
        }
        return hasImage(o) ? o : null;
    }

    static UrlModel urlModel(StickerImage img) {
        if (img == null || img.urlList == null || img.urlList.isEmpty()) {
            return null;
        }
        UrlModel m = new UrlModel();
        m.setUri(img.uri);
        m.setUrlList(new ArrayList<>(img.urlList));
        if (img.width != null) {
            m.setWidth(img.width.intValue());
        }
        if (img.height != null) {
            m.setHeight(img.height.intValue());
        }
        return m;
    }

    /** Favourite and recent stickers come as StickerItem: the image becomes the animated URL, the thumbnail the still one. */
    static Method itemConverter;

    static JSONObject fromStickerItem(StickerItem item) throws Exception {
        StickerBase base = item != null ? item.stickerBase : null;
        if (base == null || base.id == null) {
            return null;
        }
        // what TikTok itself sends for a favourite (X.0Jbd.LJIILL: StickerItem -> SetSticker)
        try {
            if (itemConverter == null) {
                itemConverter = Class.forName("X.0Jbd").getMethod("LJIILL", StickerItem.class);
            }
            Object converted = itemConverter.invoke(null, item);
            if (converted instanceof SetSticker) {
                JSONObject o = fromSetSticker((SetSticker) converted);
                if (o != null) {
                    o.put("src", "fav");
                    return keepOriginal(o, item);
                }
            }
        } catch (Throwable th) {
            error("cannot convert favourite " + base.id, th);
        }
        JSONObject o = new JSONObject();
        o.put("id", base.id.longValue());
        putOpt(o, "name", base.title);
        putOpt(o, "type", base.stickerType);
        putOpt(o, "set", item.setId);
        o.put("src", "fav");
        UrlModel image = urlModel(base.image);
        UrlModel thumb = urlModel(base.thumbnail);
        Integer type = base.stickerType;
        putOpt(o, type != null && type.intValue() == 2 ? "anim" : "static", urlStruct(thumb, image, null, null));
        return hasImage(o) ? keepOriginal(o, item) : null;
    }

    /**
     * Adds TikTok's whole StickerItem ("item") and when it was read ("t"). The SetSticker a pack page shows has no
     * room for the third party id, the video or the AI data, and a message without them is refused ("!").
     */
    static JSONObject keepOriginal(JSONObject o, StickerItem item) {
        try {
            o.put("item", vj.a(item));
            o.put("t", System.currentTimeMillis());
        } catch (Throwable th) {
            error("cannot keep the original of sticker " + stickerId(o), th);
        }
        return o;
    }

    static JSONObject fromComment(CommentStickerStruct c) throws Exception {
        if (c == null || c.id == null) {
            return null;
        }
        long id;
        try {
            id = Long.parseLong(c.id.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        JSONObject o = new JSONObject();
        o.put("id", id);
        putOpt(o, "name", c.name);
        putOpt(o, "type", c.stickerType);
        Integer sub = c.stickerSubType;
        if (sub != null && sub.intValue() >= 0 && sub.intValue() < SUB_TYPES.length) {
            o.put("sub", SUB_TYPES[sub.intValue()]);
        }
        putOpt(o, "set", c.setId != null ? c.setId : c.sourceStickerSetId);
        o.put("src", "comment");
        putOpt(o, "author", c.creatorUid);
        putOpt(o, "tier", c.tierId);
        putOpt(o, "order", c.displayOrder);
        if (c.expressions != null) {
            o.put("expr", new JSONArray(c.expressions));
        }
        com.ss.android.ugc.aweme.comment.model.StickerUrlStruct st = c.staticUrl;
        if (st != null) {
            putOpt(o, "static", urlStruct(st.lowResolutionUrl, st.midResolutionUrl, st.highResolutionUrl, st.uri));
        }
        com.ss.android.ugc.aweme.comment.model.StickerUrlStruct an = c.animatedUrl;
        if (an != null) {
            putOpt(o, "anim", urlStruct(an.lowResolutionUrl, an.midResolutionUrl, an.highResolutionUrl, an.uri));
        }
        return hasImage(o) ? o : null;
    }

    static boolean hasImage(JSONObject o) {
        return firstUrl(o.optJSONObject("static")) != null || firstUrl(o.optJSONObject("anim")) != null;
    }

    static String firstUrl(JSONObject struct) {
        if (struct == null) {
            return null;
        }
        for (String key : new String[]{"mid", "low", "high"}) {
            JSONObject m = struct.optJSONObject(key);
            JSONArray a = m != null ? m.optJSONArray("urls") : null;
            if (a != null && a.length() > 0 && a.optString(0).length() > 0) {
                return a.optString(0);
            }
        }
        return null;
    }

    /** A still image of the sticker, for icons and thumbnails. */
    static String thumbUrl(JSONObject s) {
        String u = firstUrl(s.optJSONObject("static"));
        return u != null ? u : firstUrl(s.optJSONObject("anim"));
    }

    static SetSticker toSetSticker(JSONObject o) {
        ArrayList<String> expr = null;
        JSONArray a = o.optJSONArray("expr");
        if (a != null) {
            expr = new ArrayList<>();
            for (int i = 0; i < a.length(); i++) {
                expr.add(a.optString(i));
            }
        }
        StickerSubType sub = null;
        if (o.has("sub")) {
            try {
                sub = Enum.valueOf(StickerSubType.class, o.optString("sub"));
            } catch (Throwable th) {
            }
        }
        return new SetSticker(o.optLong("id"), o.has("name") ? o.optString("name") : null,
                imUrlStruct(o.optJSONObject("static")), imUrlStruct(o.optJSONObject("anim")),
                o.has("order") ? Integer.valueOf(o.optInt("order")) : null,
                o.has("set") ? Long.valueOf(o.optLong("set")) : null,
                o.has("author") ? Long.valueOf(o.optLong("author")) : null,
                o.has("type") ? Integer.valueOf(o.optInt("type")) : null, expr,
                o.has("tier") ? o.optString("tier") : null, sub,
                o.has("orig") ? Long.valueOf(o.optLong("orig")) : null, o.has("tp") ? o.optString("tp") : null);
    }

    static List<SetSticker> toSetStickers(Pack p) {
        ArrayList<SetSticker> list = new ArrayList<>();
        ArrayList<JSONObject> copy;
        synchronized (StickerPacks.class) {
            copy = new ArrayList<>(p.stickers);
        }
        for (JSONObject o : copy) {
            try {
                list.add(toSetSticker(o));
            } catch (Throwable th) {
                error("bad sticker " + o, th);
            }
        }
        return list;
    }

    /** The pack as TikTok's set info: our id and name, the first sticker as the tab icon. */
    static StickerSetInfo toSetInfo(Pack p) throws Exception {
        JSONObject first;
        synchronized (StickerPacks.class) {
            first = p.stickers.isEmpty() ? null : p.stickers.get(0);
        }
        return toSetInfo(p.id, p.name, first != null ? thumbUrl(first) : placeholder());
    }

    static StickerSetInfo toSetInfo(long id, String name, String icon) throws Exception {
        StickerSetInfo info = new StickerSetInfo();
        set(info, "setId", Long.valueOf(id));
        set(info, "name", name);
        set(info, "viewerHasAdded", Boolean.TRUE);
        if (icon != null) {
            UrlModel m = new UrlModel();
            ArrayList<String> urls = new ArrayList<>();
            urls.add(icon);
            m.setUrlList(urls);
            set(info, "iconUrl", new StickerUrlStruct(m, m, m, null));
        }
        return info;
    }

    static String placeholderUrl;

    /** An empty pack's tab shows the SakeTok logo, copied once from the mod assets to a file the image loader can open. */
    static synchronized String placeholder() {
        if (placeholderUrl != null) {
            return placeholderUrl;
        }
        try {
            Context context = Main.appContext;
            File f = new File(file(context).getParentFile(), "empty_pack.png");
            if (!f.isFile()) {
                f.getParentFile().mkdirs();
                InputStream in = com.windukk.stable.ResourceOverlay.open(context, "mod_icons/ic_saketok.png");
                FileOutputStream out = new FileOutputStream(f);
                try {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                } finally {
                    out.close();
                    in.close();
                }
            }
            placeholderUrl = android.net.Uri.fromFile(f).toString();
        } catch (Throwable th) {
            error("no placeholder icon", th);
        }
        return placeholderUrl;
    }

    static final Map<String, Field> FIELDS = new java.util.HashMap<>();

    static Field field(Class<?> cls, String name) throws NoSuchFieldException {
        String key = cls.getName() + '#' + name;
        synchronized (FIELDS) {
            Field f = FIELDS.get(key);
            if (f != null) {
                return f;
            }
            for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
                try {
                    f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    FIELDS.put(key, f);
                    return f;
                } catch (NoSuchFieldException e) {
                }
            }
        }
        throw new NoSuchFieldException(cls.getName() + "." + name);
    }

    static Object get(Object obj, String name) throws Exception {
        return field(obj.getClass(), name).get(obj);
    }

    static void set(Object obj, String name, Object value) throws Exception {
        field(obj.getClass(), name).set(obj, value);
    }

    // ---- showing packs in TikTok's sticker repository ----

    static Object repo() throws Exception {
        return Class.forName("X.0Jfi").getMethod("LJI").invoke(null);
    }

    /** The data of a host state flow holding a result (X.0JeO), or null while it loads or failed. */
    static List<?> data(Object flow) throws Exception {
        if (flow == null) {
            return null;
        }
        Object value = flow.getClass().getMethod("getValue").invoke(flow);
        if (value == null) {
            return null;
        }
        Object data = value.getClass().getMethod("LIZ").invoke(value);
        return data instanceof List ? (List<?>) data : null;
    }

    /** Stickers the host has in memory: the user's TikTok favourites and every TikTok pack opened in the panel. */
    static List<Object[]> available() {
        ArrayList<Object[]> groups = new ArrayList<>();
        try {
            Object repo = repo();
            if (repo == null) {
                return groups;
            }
            HashSet<Long> packed = packedIds();
            ArrayList<JSONObject> fav = new ArrayList<>();
            List<?> items = data(repo.getClass().getMethod("getFavouriteStickersFlow").invoke(repo));
            for (int i = 0; items != null && i < items.size(); i++) {
                Object o = items.get(i);
                JSONObject s = o instanceof StickerItem ? fromStickerItem((StickerItem) o) : null;
                if (s != null && !packed.contains(stickerId(s))) {
                    fav.add(s);
                }
            }
            if (!fav.isEmpty()) {
                groups.add(new Object[]{k7.a("sticker_pack_favourites"), fav});
            }
            Method setFlow = repo.getClass().getMethod("getSetStickersFlow", long.class);
            for (Known k : known()) {
                List<?> set = data(setFlow.invoke(repo, k.id));
                ArrayList<JSONObject> list = new ArrayList<>();
                for (int i = 0; set != null && i < set.size(); i++) {
                    Object o = set.get(i);
                    JSONObject s = o instanceof SetSticker ? fromSetSticker((SetSticker) o) : null;
                    if (s != null && !packed.contains(stickerId(s))) {
                        list.add(s);
                    }
                }
                if (!list.isEmpty()) {
                    groups.add(new Object[]{k.name, list});
                }
            }
            debug("available: " + groups.size() + " groups (favourites " + fav.size() + ")");
        } catch (Throwable th) {
            error("cannot list available stickers", th);
        }
        return groups;
    }

    // ---- a sticker in a pack is no longer a TikTok favourite ----

    /** Sticker ids already sent to TikTok's "remove from favourites" in this run. */
    static final java.util.HashSet<Long> unfavourited = new java.util.HashSet<>();
    static final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor();
    static Method removeFavourite;
    static Object storeHelper;
    static Object emptyContext;

    /**
     * Removes from TikTok's favourites (on the server too, as TikTok's own "Remove" does) every favourite that is in
     * one of the user's packs. Runs after each add and whenever the panel builds its tabs.
     */
    /** Ids of every sticker in the user's packs. */
    static synchronized HashSet<Long> packedIds() {
        HashSet<Long> ids = new HashSet<>();
        for (Pack p : packs) {
            for (JSONObject s : p.stickers) {
                ids.add(stickerId(s));
            }
        }
        return ids;
    }

    /**
     * Whether a DM must send this sticker as a StickerItem. TikTok's SetSticker way only works for a sticker opened
     * from one of its own packs; favourites, stickers taken from a comment and ones without a set go the other way.
     */
    static synchronized boolean sendAsItem(JSONObject o) {
        if (!o.has("set")) {
            return true;
        }
        String src = o.optString("src");
        if ("fav".equals(src) || "comment".equals(src)) {
            return true;
        }
        // saved before "src" existed for comments: its set was never seen in the panel
        return o.has("item") && !known.containsKey(o.optLong("set"));
    }

    static synchronized JSONObject packedSticker(long id) {
        for (Pack p : packs) {
            for (JSONObject s : p.stickers) {
                if (stickerId(s) == id) {
                    return s;
                }
            }
        }
        return null;
    }

    static StickerImage stickerImage(JSONObject m) {
        if (m == null) {
            return null;
        }
        ArrayList<String> urls = new ArrayList<>();
        JSONArray a = m.optJSONArray("urls");
        for (int i = 0; a != null && i < a.length(); i++) {
            urls.add(a.optString(i));
        }
        int w = m.optInt("w");
        int h = m.optInt("h");
        return new StickerImage(m.has("uri") ? m.optString("uri") : null, urls, w > 0 ? Integer.valueOf(w) : null,
                h > 0 ? Integer.valueOf(h) : null, null);
    }

    static java.lang.reflect.Constructor<?> itemCtor;

    /** A pack sticker as the StickerItem TikTok keeps for a favourite (image = mid, thumbnail = low). */
    static StickerItem toStickerItem(JSONObject o) throws Exception {
        if (o.has("item")) {
            try {
                StickerItem item = (StickerItem) vj.a(o.optString("item"), StickerItem.class);
                if (item != null && item.stickerBase != null && item.stickerBase.id != null) {
                    if (item.blockedActions == null) {
                        set(item, "blockedActions", new ArrayList<Object>());
                    }
                    return item;
                }
            } catch (Throwable th) {
                error("cannot read the original of sticker " + stickerId(o), th);
            }
        }
        Integer type = o.has("type") ? Integer.valueOf(o.optInt("type")) : null;
        JSONObject struct = o.optJSONObject(type != null && type.intValue() == 2 ? "anim" : "static");
        if (struct == null) {
            struct = o.optJSONObject("static") != null ? o.optJSONObject("static") : o.optJSONObject("anim");
        }
        JSONObject img = null;
        JSONObject thumb = null;
        if (struct != null) {
            img = struct.optJSONObject("mid");
            if (img == null) {
                img = struct.optJSONObject("high");
            }
            if (img == null) {
                img = struct.optJSONObject("low");
            }
            thumb = struct.optJSONObject("low");
            if (thumb == null) {
                thumb = img;
            }
        }
        StickerBase base = new StickerBase(Long.valueOf(o.optLong("id")), stickerImage(img), stickerImage(thumb), type,
                null, o.has("name") ? o.optString("name") : null, o.has("tp") ? o.optString("tp") : null);
        Object user = o.has("author")
                ? new com.ss.android.ugc.aweme.im.common.model.StickerUserInfo(Long.valueOf(o.optLong("author")), null,
                        null)
                : null;
        if (itemCtor == null) {
            for (java.lang.reflect.Constructor<?> c : StickerItem.class.getDeclaredConstructors()) {
                Class<?>[] t = c.getParameterTypes();
                if (t.length == 24 && t[0] == StickerBase.class) {
                    c.setAccessible(true);
                    itemCtor = c;
                }
            }
        }
        Object[] args = new Object[24];
        args[0] = base;
        args[1] = user;
        args[8] = o.has("set") ? Long.valueOf(o.optLong("set")) : null;
        // blockedActions: Kotlin's default is an empty list, and StickerTemplate.encode fails on null
        args[19] = new ArrayList<Object>();
        return (StickerItem) itemCtor.newInstance(args);
    }

    static boolean isPacked(StickerItem item) {
        StickerBase base = item != null ? item.stickerBase : null;
        return base != null && base.id != null && packedIds().contains(base.id);
    }

    static void cleanFavourites() {
        worker.execute(() -> {
            try {
                HashSet<Long> packed = packedIds();
                if (packed.isEmpty()) {
                    return;
                }
                Object repo = repo();
                Object flow = repo == null ? null : repo.getClass().getMethod("getFavouriteStickersFlow").invoke(repo);
                List<?> items = data(flow);
                if (items == null) {
                    return;
                }
                hideFromFavourites(flow, items, packed);
                for (Object o : new ArrayList<Object>(items)) {
                    StickerBase base = o instanceof StickerItem ? ((StickerItem) o).stickerBase : null;
                    if (base == null || base.id == null || !packed.contains(base.id)) {
                        continue;
                    }
                    synchronized (unfavourited) {
                        if (!unfavourited.add(base.id)) {
                            continue;
                        }
                    }
                    try {
                        unfavourite((StickerItem) o);
                        debug("removing sticker " + base.id + " from TikTok favourites (it is in a pack)");
                    } catch (Throwable th) {
                        error("cannot remove sticker " + base.id + " from favourites", th);
                    }
                }
            } catch (Throwable th) {
                error("cannot clean favourites", th);
            }
        });
    }

    /** Takes packed stickers out of the favourites list the panel shows, right away (not waiting for the server). */
    static void hideFromFavourites(Object flow, List<?> items, HashSet<Long> packed) {
        try {
            ArrayList<Object> kept = new ArrayList<>();
            for (Object o : items) {
                StickerBase base = o instanceof StickerItem ? ((StickerItem) o).stickerBase : null;
                if (base == null || base.id == null || !packed.contains(base.id)) {
                    kept.add(o);
                }
            }
            if (kept.size() == items.size()) {
                return;
            }
            Object target = mutable(flow);
            if (target == null) {
                debug("favourites flow " + flow.getClass().getName() + " cannot be changed");
                return;
            }
            Object value = flow.getClass().getMethod("getValue").invoke(flow);
            boolean more = false;
            try {
                more = Boolean.TRUE.equals(get(value, "LIZIZ"));
            } catch (Throwable th) {
            }
            if (flowFactory == null) {
                success(null);
            }
            target.getClass().getMethod("setValue", Object.class).invoke(target, successCtor.newInstance(kept, more));
            debug("favourites: hid " + (items.size() - kept.size()) + " packed stickers");
        } catch (Throwable th) {
            error("cannot hide packed stickers from favourites", th);
        }
    }

    /** The flow itself when it can be set, or the mutable flow a read-only wrapper holds. */
    static Object mutable(Object flow) throws Exception {
        if (hasSetValue(flow)) {
            return flow;
        }
        for (Class<?> c = flow.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) {
                    continue;
                }
                f.setAccessible(true);
                Object v = f.get(flow);
                if (v != null && v != flow && hasSetValue(v)) {
                    return v;
                }
            }
        }
        return null;
    }

    static boolean hasSetValue(Object o) {
        try {
            o.getClass().getMethod("setValue", Object.class);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /**
     * TikTok's own removal: BasicStickerStoreHelper.removeFavSticker (LJ), a suspend function that posts
     * im/sticker/favorites/update with action REMOVE and then drops the sticker from the favourites list.
     */
    static void unfavourite(StickerItem item) throws Exception {
        if (removeFavourite == null) {
            Class<?> cls = Class.forName("com.ss.android.ugc.aweme.im.sticker.basic.stickerstore.BasicStickerStoreHelper");
            for (Method m : cls.getDeclaredMethods()) {
                Class<?>[] t = m.getParameterTypes();
                if (m.getName().equals("LJ") && t.length == 12 && t[0] == android.view.View.class && t[1] == Long.class) {
                    m.setAccessible(true);
                    removeFavourite = m;
                }
            }
            if (removeFavourite == null) {
                throw new NoSuchMethodException("BasicStickerStoreHelper.LJ (remove favourite)");
            }
            storeHelper = cls.getField("LIZLLL").get(null);
        }
        final StickerBase base = item.stickerBase;
        Object setId = item.setId;
        removeFavourite.invoke(storeHelper, null, base.id, base.thirdPartyStickerId,
                base.stickerType != null ? base.stickerType : Integer.valueOf(0), "favourite_tab",
                setId instanceof Long ? setId : null, null, null, null, null, Boolean.FALSE,
                continuation((result, failed) -> debug("favourite " + base.id
                        + (failed ? " not removed: " + result : " removed"))));
    }

    interface Done {
        void end(Object result, boolean failed);
    }

    /** A Kotlin continuation (X.03z4) with an empty context, for calling TikTok's suspend functions. */
    static Object continuation(final Done done) throws Exception {
        Class<?> cont = Class.forName("X.03z4");
        if (emptyContext == null) {
            Class<?> ctx = Class.forName("kotlin.coroutines.CoroutineContext");
            emptyContext = java.lang.reflect.Proxy.newProxyInstance(ctx.getClassLoader(), new Class[]{ctx},
                    (proxy, m, a) -> {
                        switch (m.getName()) {
                            case "fold":
                                return a[0];
                            case "plus":
                                return a[0];
                            case "minusKey":
                                return proxy;
                            case "equals":
                                return proxy == a[0];
                            case "hashCode":
                                return System.identityHashCode(proxy);
                            case "toString":
                                return "EmptyCoroutineContext";
                            default:
                                return null;
                        }
                    });
        }
        final Object context = emptyContext;
        return java.lang.reflect.Proxy.newProxyInstance(cont.getClassLoader(), new Class[]{cont}, (proxy, m, a) -> {
            switch (m.getName()) {
                case "getContext":
                    return context;
                case "resumeWith":
                    Object r = a != null ? a[0] : null;
                    done.end(r, r != null && r.getClass().getName().startsWith("X.") && r.toString().contains("Failure"));
                    return null;
                case "equals":
                    return proxy == a[0];
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "toString":
                    return "SakeTokContinuation";
                default:
                    return null;
            }
        });
    }

    static Method flowFactory;
    static java.lang.reflect.Constructor<?> successCtor;
    /** Pack id -> the state flow a pack page collects (X.03gj holding an X.0Jfa success with the stickers). */
    static final Map<Long, Object> flows = new java.util.HashMap<>();

    static Object success(Pack p) throws Exception {
        if (flowFactory == null) {
            flowFactory = Class.forName("X.03gi").getMethod("LIZ", Object.class);
            successCtor = Class.forName("X.0Jfa").getConstructor(Object.class, boolean.class);
        }
        return successCtor.newInstance(p != null ? toSetStickers(p) : new ArrayList<SetSticker>(), Boolean.FALSE);
    }

    /**
     * The flow the host gets when a pack page asks the sticker repository for one of our ids
     * (Z.StickerPackHooks hooks getSetStickersFlow), so the page shows the pack without asking the server.
     */
    static Object flow(long id) {
        try {
            synchronized (flows) {
                Object flow = flows.get(id);
                if (flow == null) {
                    flow = flowFactory(success(id == StickerSearch.ID ? StickerSearch.pack() : find(id)));
                    flows.put(id, flow);
                }
                return flow;
            }
        } catch (Throwable th) {
            error("no flow for pack " + id, th);
            return null;
        }
    }

    static Object flowFactory(Object value) throws Exception {
        return flowFactory.invoke(null, value);
    }

    /** Pushes the current stickers into the flows of open pack pages. */
    static void publish(List<Pack> list) {
        try {
            boolean search;
            synchronized (flows) {
                search = flows.containsKey(StickerSearch.ID);
            }
            ArrayList<Pack> pages = new ArrayList<>(list);
            if (search) {
                pages.add(StickerSearch.pack());
            }
            for (Pack p : pages) {
                Object flow;
                synchronized (flows) {
                    flow = flows.get(p.id);
                }
                if (flow != null) {
                    flow.getClass().getMethod("setValue", Object.class).invoke(flow, success(p));
                }
            }
        } catch (Throwable th) {
            error("cannot publish packs", th);
        }
    }
}
