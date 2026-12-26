package Z;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import com.windukk.mod.Main;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Search in all of the user's packs. In the sticker panel it is one more tab after the packs: it shows every sticker,
 * a tap on it asks for a word, and the page then shows what matches, ready to be sent like from any pack.
 */
final class StickerSearch {
    /** The tab's set id: below every pack id, so the hooks that keep our ids from the server cover it too. */
    static final long ID = -2000000000L;
    /** What the open panel shows; empty for everything. */
    static volatile String query = "";

    static final class Hit {
        final StickerPacks.Pack pack;
        final JSONObject sticker;

        Hit(StickerPacks.Pack pack, JSONObject sticker) {
            this.pack = pack;
            this.sticker = sticker;
        }
    }

    private StickerSearch() {
    }

    /** Lower case, without accents, so "zolw" finds "Żółw". */
    static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT)
                .replace('ł', 'l').replaceAll("\\s+", " ").trim();
    }

    /** Every sticker with all the words, once: matching names first, then its other texts, then the pack's name. */
    static ArrayList<Hit> find(String text) {
        String q = plain(text);
        String[] words = q.isEmpty() ? new String[0] : q.split(" ");
        List<ArrayList<Hit>> ranks = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ranks.add(new ArrayList<>());
        }
        HashSet<Long> seen = new HashSet<>();
        synchronized (StickerPacks.class) {
            for (StickerPacks.Pack p : StickerPacks.packs()) {
                for (JSONObject o : p.stickers) {
                    int rank = rank(o, p.name, words);
                    if (rank >= 0 && seen.add(StickerPacks.stickerId(o))) {
                        ranks.get(rank).add(new Hit(p, o));
                    }
                }
            }
        }
        ArrayList<Hit> all = ranks.get(0);
        all.addAll(ranks.get(1));
        all.addAll(ranks.get(2));
        return all;
    }

    static int rank(JSONObject o, String pack, String[] words) {
        if (words.length == 0) {
            return 0;
        }
        String s = plain(o.optString("label") + " " + o.optString("name"));
        if (hasAll(s, words)) {
            return 0;
        }
        s += " " + plain(texts(o));
        if (hasAll(s, words)) {
            return 1;
        }
        return hasAll(s + " " + plain(pack), words) ? 2 : -1;
    }

    static boolean hasAll(String text, String[] words) {
        for (String w : words) {
            if (!text.contains(w)) {
                return false;
            }
        }
        return true;
    }

    /** What TikTok itself says about the sticker: its expressions (words and emoji), title, description and tags. */
    static String texts(JSONObject o) {
        StringBuilder b = new StringBuilder();
        add(b, o.optJSONArray("expr"));
        if (o.has("item")) {
            try {
                JSONObject item = new JSONObject(o.optString("item"));
                JSONObject base = item.optJSONObject("base");
                b.append(base != null ? base.optString("title") : "").append(' ').append(item.optString("description"))
                        .append(' ');
                add(b, item.optJSONArray("tags"));
            } catch (Exception e) {
            }
        }
        return b.toString();
    }

    static void add(StringBuilder b, JSONArray a) {
        for (int i = 0; a != null && i < a.length(); i++) {
            b.append(a.optString(i)).append(' ');
        }
    }

    // ---- the tab in the panel ----

    /** The tab's page as a pack, without the stickers TikTok no longer has. */
    static StickerPacks.Pack pack() {
        StickerPacks.Pack p = new StickerPacks.Pack();
        p.id = ID;
        p.name = k7.a("sticker_search");
        for (Hit h : find(query)) {
            if (!h.sticker.has("gone")) {
                p.stickers.add(h.sticker);
            }
        }
        return p;
    }

    static boolean hasStickers() {
        for (StickerPacks.Pack p : StickerPacks.packs()) {
            if (!p.stickers.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static void open(Context context) {
        final Activity a = StickerPackUi.activity(context);
        if (a == null) {
            StickerPacks.debug("no activity for the search sheet in " + context);
            return;
        }
        ask(a, query, text -> {
            String before = query;
            query = text;
            int found = pack().stickers.size();
            StickerPacks.debug("search: " + found + " stickers");
            if (found == 0) {
                query = before;
                StickerPackUi.toast(a, k7.a("sticker_search_none"));
                return;
            }
            StickerPacks.publish(StickerPacks.packs());
        });
    }

    static void ask(Activity a, String initial, StickerPackUi.NameListener listener) {
        StickerPackUi.ask(a, k7.a("sticker_search"), k7.a("sticker_search_desc"), k7.a("sticker_search_hint"), initial,
                k7.a("sticker_search_go"), true, listener);
    }

    static String icon;

    /** The tab's icon: the magnifier in SakeTok's colour, drawn once to a file the image loader can open. */
    static synchronized String icon() {
        if (icon != null) {
            return icon;
        }
        try {
            Context context = Main.appContext;
            File f = new File(StickerPacks.file(context).getParentFile(), "search_tab.png");
            if (!f.isFile()) {
                f.getParentFile().mkdirs();
                Bitmap glass;
                try (InputStream in = com.windukk.stable.ResourceOverlay.open(context, "mod_icons/cp_inbox_search.png")) {
                    glass = BitmapFactory.decodeStream(in);
                }
                Bitmap out = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                paint.setColorFilter(new PorterDuffColorFilter(0xFF8A12FB, PorterDuff.Mode.SRC_IN));
                new Canvas(out).drawBitmap(glass, null, new RectF(20, 20, 124, 124), paint);
                File tmp = new File(f.getPath() + ".tmp");
                try (FileOutputStream to = new FileOutputStream(tmp)) {
                    out.compress(Bitmap.CompressFormat.PNG, 100, to);
                }
                tmp.renameTo(f);
            }
            icon = android.net.Uri.fromFile(f).toString();
        } catch (Throwable th) {
            StickerPacks.error("no search icon", th);
            return StickerPacks.placeholder();
        }
        return icon;
    }
}
