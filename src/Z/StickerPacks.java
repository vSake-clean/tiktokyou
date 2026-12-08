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
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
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
                    p.stickers.add(st.getJSONObject(j));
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
        } catch (Throwable th) {
            g7.a(6, "Sticker packs: cannot read " + f, th);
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
            g7.a(6, "Sticker packs: cannot save " + f, th);
        }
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
        return true;
    }

    static synchronized void removeAt(Pack p, int index) {
        if (index >= 0 && index < p.stickers.size()) {
            p.stickers.remove(index);
            save();
        }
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
    static JSONObject fromStickerItem(StickerItem item) throws Exception {
        StickerBase base = item != null ? item.stickerBase : null;
        if (base == null || base.id == null) {
            return null;
        }
        JSONObject o = new JSONObject();
        o.put("id", base.id.longValue());
        putOpt(o, "name", base.title);
        putOpt(o, "type", base.stickerType);
        putOpt(o, "set", item.setId);
        UrlModel image = urlModel(base.image);
        UrlModel thumb = urlModel(base.thumbnail);
        putOpt(o, "static", urlStruct(null, thumb != null ? thumb : image, null, null));
        if (image != null) {
            putOpt(o, "anim", urlStruct(null, image, null, base.image.uri));
        }
        return hasImage(o) ? o : null;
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
                o.has("orig") ? Long.valueOf(o.optLong("orig")) : null, null);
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
                g7.a(5, "Sticker packs: bad sticker " + o, th);
            }
        }
        return list;
    }

    /** The pack as TikTok's set info: our id and name, the first sticker as the tab icon. */
    static StickerSetInfo toSetInfo(Pack p) throws Exception {
        StickerSetInfo info = new StickerSetInfo();
        set(info, "setId", Long.valueOf(p.id));
        set(info, "name", p.name);
        set(info, "viewerHasAdded", Boolean.TRUE);
        JSONObject first;
        synchronized (StickerPacks.class) {
            first = p.stickers.isEmpty() ? null : p.stickers.get(0);
        }
        String icon = first != null ? thumbUrl(first) : null;
        if (icon != null) {
            UrlModel m = new UrlModel();
            ArrayList<String> urls = new ArrayList<>();
            urls.add(icon);
            m.setUrlList(urls);
            set(info, "iconUrl", new StickerUrlStruct(m, m, m, null));
        }
        return info;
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

    static Method flowFactory;
    static java.lang.reflect.Constructor<?> successCtor;

    /**
     * Puts each pack's stickers into the host repository's per-set cache (X.0kKx.LJIIL, set id -> state flow), the
     * same place TikTok's own packs load into, so a pack page shows them without asking the server.
     */
    static void publish(List<Pack> list) {
        try {
            Object repo = Class.forName("X.0DN0").getMethod("LJI").invoke(null);
            if (repo == null) {
                return;
            }
            @SuppressWarnings("unchecked")
            Map<Long, Object> cache = (Map<Long, Object>) get(repo, "LJIIL");
            if (flowFactory == null) {
                flowFactory = Class.forName("X.03Xp").getMethod("LIZ", Object.class);
                successCtor = Class.forName("X.0E4q").getConstructor(Object.class, boolean.class);
            }
            for (Pack p : list) {
                Object value = successCtor.newInstance(toSetStickers(p), Boolean.FALSE);
                Object flow = cache.get(p.id);
                if (flow == null) {
                    cache.put(p.id, flowFactory.invoke(null, value));
                } else {
                    flow.getClass().getMethod("setValue", Object.class).invoke(flow, value);
                }
            }
        } catch (Throwable th) {
            g7.a(6, "Sticker packs: cannot publish packs", th);
        }
    }
}
