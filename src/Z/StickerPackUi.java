package Z;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.windukk.mod.Main;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/**
 * SakeTok: the sticker pack sheets. "Add to pack" opens from a long-pressed sticker (Z.StickerPackHooks);
 * Appearance > Sticker packs lists the user's packs (rename, order, delete, reorder or remove stickers) and
 * TikTok's packs with a hide switch each.
 */
public final class StickerPackUi {
    interface NameListener {
        void done(String name);
    }

    static final LruCache<String, Bitmap> images = new LruCache<>(96);
    static final ExecutorService loader = Executors.newFixedThreadPool(3);

    private StickerPackUi() {
    }

    static Activity activity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    static String count(StickerPacks.Pack p) {
        int gone = StickerPacks.gone(p);
        return String.format(k7.a("sticker_pack_count"), p.stickers.size())
                + (gone > 0 ? " · " + String.format(k7.a("sticker_gone_count"), gone) : "");
    }

    static JSONObject first(StickerPacks.Pack p) {
        synchronized (StickerPacks.class) {
            return p.stickers.isEmpty() ? null : p.stickers.get(0);
        }
    }

    // ---- views ----

    /** A sticker image from TikTok's CDN, loaded off the main thread and kept in a small memory cache. */
    static ImageView image(Activity a, String url, float dp) {
        ImageView v = new ImageView(a);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setLayoutParams(new LinearLayout.LayoutParams(Main.dp(dp), Main.dp(dp)));
        if (url != null) {
            load(v, url, Main.dp(dp) * 2);
        }
        return v;
    }

    static void load(final ImageView v, final String url, final int px) {
        Bitmap cached = images.get(url);
        if (cached != null) {
            v.setImageBitmap(cached);
            return;
        }
        v.setTag(url);
        loader.execute(() -> {
            final Bitmap bitmap = fetch(url, px);
            if (bitmap == null) {
                return;
            }
            images.put(url, bitmap);
            v.post(() -> {
                if (url.equals(v.getTag())) {
                    v.setImageBitmap(bitmap);
                }
            });
        });
    }

    /** The HTTP status of an image address, 0 when there is no answer (no network, bad address). */
    static int status(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            return c.getResponseCode();
        } catch (Throwable th) {
            return 0;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    static Bitmap fetch(String url, int px) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setInstanceFollowRedirects(true);
            if (c.getResponseCode() != 200) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            InputStream in = c.getInputStream();
            try {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    if (out.size() > 8 * 1024 * 1024) {
                        return null;
                    }
                }
            } finally {
                in.close();
            }
            byte[] data = out.toByteArray();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= px && o.outHeight / (sample * 2) >= px) {
                sample *= 2;
            }
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (Throwable th) {
            StickerPacks.error("cannot load " + url, th);
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    static final class Row {
        LinearLayout view;
        TextView sub;
    }

    /** A sheet row: leading view, title with an optional second line, trailing view. */
    static Row row(fc s, View lead, String title, String sub, View trail, Runnable click) {
        Row r = new Row();
        LinearLayout row = s.e();
        if (lead != null) {
            row.addView(lead);
        }
        LinearLayout text = new LinearLayout(s.a);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView t = s.a(14.0f, true, s.h);
        t.setText(title);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        text.addView(t, new LinearLayout.LayoutParams(-1, -2));
        TextView second = s.a(13.0f, false, s.i);
        second.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Main.dp(4.0f);
        text.addView(second, lp);
        second.setText(sub != null ? sub : "");
        second.setVisibility(sub != null ? View.VISIBLE : View.GONE);
        row.addView(text, fc.h());
        if (trail != null) {
            row.addView(trail);
        }
        if (click != null) {
            s.a(row, click);
        }
        r.view = row;
        r.sub = second;
        return r;
    }

    static View icon(fc s, String asset) {
        return s.a(s.k, asset);
    }

    static void addList(fc s, LinearLayout rows, int count, int scrollFrom, float height) {
        s.a().addView(count > scrollFrom ? s.a(rows, height) : rows);
    }

    static void toast(Context context, String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    // ---- "Add to pack" ----

    static void showAdd(Context context, final JSONObject sticker) {
        showAdd(context, sticker, null);
    }

    /** onAdded runs once, the first time the sticker goes into a pack (it then leaves TikTok's favourites). */
    static void showAdd(Context context, final JSONObject sticker, final Runnable onAdded) {
        final boolean[] once = {false};
        final Runnable added = () -> {
            if (onAdded != null && !once[0]) {
                once[0] = true;
                onAdded.run();
            }
        };
        final Activity a = activity(context);
        if (a == null) {
            StickerPacks.debug("no activity for the add sheet in " + context);
            return;
        }
        StickerPacks.debug("add sheet for sticker " + StickerPacks.stickerId(sticker));
        final fc s = new fc(a).b((CharSequence) k7.a("sticker_pack_add"));
        String name = sticker.optString("name", "");
        if (name.length() > 0) {
            s.a((CharSequence) name);
        }
        ImageView preview = image(a, StickerPacks.thumbUrl(sticker), 72.0f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Main.dp(72.0f), Main.dp(72.0f));
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        plp.topMargin = Main.dp(16.0f);
        s.o.addView(preview, 0, plp);
        s.o.setVisibility(View.VISIBLE);
        LinearLayout rows = s.a(8);
        List<StickerPacks.Pack> packs = StickerPacks.packs();
        for (final StickerPacks.Pack p : packs) {
            final ImageView check = s.a(StickerPacks.contains(p, sticker));
            JSONObject f = first(p);
            final Row[] row = new Row[1];
            row[0] = row(s, image(a, f != null ? StickerPacks.thumbUrl(f) : null, 32.0f), p.name, count(p), check, () -> {
                boolean isIn = StickerPacks.toggle(p, sticker);
                s.a(check, isIn);
                row[0].sub.setText(count(p));
                StickerPackHooks.refresh();
                if (isIn) {
                    added.run();
                }
            });
            rows.addView(row[0].view);
        }
        rows.addView(row(s, icon(s, "cp_inbox_add"), k7.a("sticker_pack_new"), null, null,
                () -> s.c(() -> askName(a, k7.a("sticker_pack_new"), null, n -> {
                    StickerPacks.Pack p = StickerPacks.create(n);
                    StickerPacks.toggle(p, sticker);
                    StickerPackHooks.refresh();
                    added.run();
                    toast(a, String.format(k7.a("sticker_pack_added"), n));
                }))).view);
        addList(s, rows, packs.size(), 5, 0.45f);
        s.d(k7.a("sticker_pack_done"), null);
        s.g();
    }

    static void askName(Activity a, String title, String initial, final NameListener listener) {
        ask(a, title, null, k7.a("sticker_pack_name"), initial, k7.a("filter_save"), false, listener);
    }

    /** A sheet with one text field; the listener gets the trimmed text once the sheet is closed. */
    static void ask(Activity a, String title, String description, String hint, String initial, String button,
                    final boolean emptyAllowed, final NameListener listener) {
        final fc s = new fc(a).b((CharSequence) title);
        if (description != null) {
            s.a((CharSequence) description);
        }
        s.w = true;
        final ec field = new ec(s);
        field.b.setHint(hint);
        field.b.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        if (initial != null) {
            field.b.setText(initial);
        }
        field.b.setSelection(field.b.getText().length());
        s.a().addView(field.b());
        final TextView save = s.a(button, (Runnable) null);
        s.d(k7.a("filter_cancel"), null);
        final Runnable check = () -> fc.a(save, emptyAllowed || field.b.getText().toString().trim().length() > 0);
        field.b.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                check.run();
            }
        });
        check.run();
        save.setOnClickListener(v -> {
            final String name = field.b.getText().toString().trim();
            if (name.length() == 0 && !emptyAllowed) {
                return;
            }
            s.c(() -> listener.done(name));
        });
        s.B.add((Runnable) () -> field.a());
        s.g();
    }

    // ---- Appearance > Sticker packs ----

    public static LinearLayout card(final Context context, final hi hiVar) {
        LinearLayout card = hiVar.c();
        final TextView mine = new TextView(context);
        final TextView tiktok = new TextView(context);
        final Runnable update = () -> {
            mine.setText(String.valueOf(StickerPacks.packs().size()));
            tiktok.setText(hiddenSummary());
        };
        card.addView(hiVar.a("ic_list", k7.a("sticker_packs_mine"), mine, () -> {
            Activity a = activity(context);
            if (a != null) {
                showPacks(a, update);
            }
        }));
        card.addView(hiVar.a("ic_tiktok", k7.a("sticker_packs_tiktok"), tiktok, () -> {
            Activity a = activity(context);
            if (a != null) {
                showTikTok(a, update);
            }
        }));
        update.run();
        return card;
    }

    static String hiddenSummary() {
        StickerPacks.ensureLoaded();
        synchronized (StickerPacks.class) {
            if (StickerPacks.hideAll) {
                return k7.a("sticker_packs_all_hidden");
            }
            int n = 0;
            for (StickerPacks.Known k : StickerPacks.known.values()) {
                if (StickerPacks.hidden.contains(k.id)) {
                    n++;
                }
            }
            return n == 0 ? "" : String.format(k7.a("sticker_packs_hidden_count"), n);
        }
    }

    static void showPacks(final Activity a, final Runnable changed) {
        StickerRefresh.run();
        final fc s = new fc(a).b((CharSequence) k7.a("sticker_packs_mine"));
        List<StickerPacks.Pack> packs = StickerPacks.packs();
        if (packs.isEmpty()) {
            s.a((CharSequence) k7.a("sticker_pack_empty"));
        }
        LinearLayout rows = s.a(8);
        for (final StickerPacks.Pack p : packs) {
            JSONObject f = first(p);
            rows.addView(row(s, image(a, f != null ? StickerPacks.thumbUrl(f) : null, 32.0f), p.name, count(p), s.i(),
                    () -> s.c(() -> showPack(a, p, changed))).view);
        }
        rows.addView(row(s, icon(s, "cp_inbox_add"), k7.a("sticker_pack_new"), null, null,
                () -> s.c(() -> askName(a, k7.a("sticker_pack_new"), null, n -> {
                    StickerPacks.create(n);
                    changed.run();
                    showPacks(a, changed);
                }))).view);
        if (StickerSearch.hasStickers()) {
            rows.addView(row(s, icon(s, "cp_inbox_search"), k7.a("sticker_search"), null, null,
                    () -> s.c(() -> StickerSearch.ask(a, "", q -> showFound(a, q, changed)))).view);
        }
        addList(s, rows, packs.size(), 5, 0.5f);
        s.d(k7.a("sticker_pack_done"), null);
        s.g();
    }

    /** Re-runs after a change: saves are done, the panel follows, the settings row count too. */
    static Runnable after(final Activity a, final StickerPacks.Pack p, final Runnable changed, final boolean reopen) {
        return () -> {
            StickerPackHooks.refresh();
            changed.run();
            if (reopen) {
                showPack(a, p, changed);
            }
        };
    }

    static void showPack(final Activity a, final StickerPacks.Pack p, final Runnable changed) {
        final fc s = new fc(a).b((CharSequence) p.name);
        s.a((CharSequence) (count(p) + (p.stickers.isEmpty() ? "" : "\n" + k7.a("sticker_pack_edit_hint"))));
        LinearLayout box = s.a(8);
        final List<JSONObject> stickers;
        synchronized (StickerPacks.class) {
            stickers = new java.util.ArrayList<>(p.stickers);
        }
        if (!stickers.isEmpty()) {
            box.addView(grid(s, a, stickers, true, i -> s.c(() -> stickerActions(a, p, i, stickers.get(i), changed))));
        }
        List<StickerPacks.Pack> packs = StickerPacks.packs();
        int index = packs.indexOf(p);
        box.addView(row(s, icon(s, "cp_inbox_add"), k7.a("sticker_pack_pick"), null, null,
                () -> s.c(() -> showPicker(a, p, changed))).view);
        box.addView(row(s, icon(s, "ic_pencil"), k7.a("sticker_pack_rename"), null, null,
                () -> s.c(() -> askName(a, k7.a("sticker_pack_rename"), p.name, n -> {
                    StickerPacks.rename(p, n);
                    after(a, p, changed, true).run();
                }))).view);
        if (index > 0) {
            box.addView(row(s, icon(s, "ic_chevron_updown"), k7.a("sticker_pack_up"), null, null, () -> {
                StickerPacks.move(p, -1);
                s.c(after(a, p, changed, true));
            }).view);
        }
        if (index >= 0 && index < packs.size() - 1) {
            box.addView(row(s, icon(s, "ic_chevron_updown"), k7.a("sticker_pack_down"), null, null, () -> {
                StickerPacks.move(p, 1);
                s.c(after(a, p, changed, true));
            }).view);
        }
        box.addView(row(s, icon(s, "ic_trash"), k7.a("sticker_pack_delete"), null, null,
                () -> s.c(() -> confirmDelete(a, p, changed))).view);
        int gone = StickerPacks.gone(p);
        if (gone > 0) {
            box.addView(row(s, icon(s, "ic_close"), String.format(k7.a("sticker_gone_remove"), gone), null, null,
                    () -> s.c(() -> {
                        toast(a, String.format(k7.a("sticker_gone_removed"), StickerPacks.removeGone(p)));
                        after(a, p, changed, true).run();
                    })).view);
        }
        s.a().addView(s.a(box, 0.6f));
        s.d(k7.a("sticker_pack_back"), () -> showPacks(a, changed));
        s.g();
    }

    /** What the search found in all packs; a tap opens the sticker in its pack. */
    static void showFound(final Activity a, String query, final Runnable changed) {
        final java.util.ArrayList<StickerSearch.Hit> hits = StickerSearch.find(query);
        if (hits.isEmpty()) {
            toast(a, k7.a("sticker_search_none"));
            showPacks(a, changed);
            return;
        }
        final fc s = new fc(a).b((CharSequence) (query.isEmpty() ? k7.a("sticker_search") : query));
        s.a((CharSequence) String.format(k7.a("sticker_pack_count"), hits.size()));
        java.util.ArrayList<JSONObject> stickers = new java.util.ArrayList<>();
        for (StickerSearch.Hit h : hits) {
            stickers.add(h.sticker);
        }
        LinearLayout box = s.a(8);
        box.addView(grid(s, a, stickers, false, i -> s.c(() -> {
            StickerPacks.Pack p = hits.get(i).pack;
            int at = StickerPacks.indexOf(p, StickerPacks.stickerId(hits.get(i).sticker));
            if (at >= 0) {
                stickerActions(a, p, at, hits.get(i).sticker, changed);
            }
        })));
        s.a().addView(hits.size() > 12 ? s.a(box, 0.6f) : box);
        s.d(k7.a("sticker_pack_back"), () -> showPacks(a, changed));
        s.g();
    }

    /** Stickers four to a line; in a pack the first one, framed, is the pack's icon in the tab row. */
    static View grid(final fc s, final Activity a, List<JSONObject> stickers, boolean markFirst,
                     final java.util.function.IntConsumer click) {
        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        fc.a(grid, 8);
        LinearLayout line = null;
        for (int i = 0; i < stickers.size(); i++) {
            if (i % 4 == 0) {
                line = new LinearLayout(a);
                line.setOrientation(LinearLayout.HORIZONTAL);
                fc.a(line, 8);
                grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
            }
            final int index = i;
            final JSONObject sticker = stickers.get(i);
            FrameLayout cell = new FrameLayout(a);
            cell.setBackground(cellBackground(s, markFirst && i == 0));
            int pad = Main.dp(8.0f);
            cell.setPadding(pad, pad, pad, pad);
            ImageView img = image(a, StickerPacks.thumbUrl(sticker), 56.0f);
            cell.addView(img, new FrameLayout.LayoutParams(-1, Main.dp(56.0f)));
            if (sticker.has("gone")) {
                img.setAlpha(0.35f);
                TextView mark = s.a(16.0f, true, 0xFFFF9500);
                mark.setText("!");
                cell.addView(mark, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END));
            }
            cell.setOnClickListener(v -> click.accept(index));
            line.addView(cell, new LinearLayout.LayoutParams(0, -2, 1.0f));
        }
        if (line != null) {
            for (int i = stickers.size() % 4; i != 0 && i < 4; i++) {
                line.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1.0f));
            }
        }
        return grid;
    }

    static GradientDrawable cellBackground(fc s, boolean selected) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(s.g);
        bg.setCornerRadius(Main.dp(14.0f));
        if (selected) {
            bg.setStroke(Main.dp(2.0f), s.e);
        }
        return bg;
    }

    /**
     * Adding without a long-press: the user's TikTok favourites and the TikTok packs opened in the panel, as a
     * grid; a tap adds or removes the sticker, a coloured frame marks the ones in the pack.
     */
    static void showPicker(final Activity a, final StickerPacks.Pack p, final Runnable changed) {
        final fc s = new fc(a).b((CharSequence) k7.a("sticker_pack_pick"));
        List<Object[]> groups = StickerPacks.available();
        s.a((CharSequence) k7.a(groups.isEmpty() ? "sticker_pack_pick_empty" : "sticker_pack_pick_desc"));
        LinearLayout box = s.a(8);
        java.util.HashSet<Long> shown = new java.util.HashSet<>();
        int total = 0;
        for (Object[] group : groups) {
            @SuppressWarnings("unchecked")
            List<JSONObject> stickers = (List<JSONObject>) group[1];
            java.util.ArrayList<JSONObject> fresh = new java.util.ArrayList<>();
            for (JSONObject sticker : stickers) {
                if (total < 400 && shown.add(StickerPacks.stickerId(sticker))) {
                    fresh.add(sticker);
                    total++;
                }
            }
            if (fresh.isEmpty()) {
                continue;
            }
            TextView title = s.a(13.0f, true, s.i);
            title.setText((String) group[0]);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
            tlp.topMargin = Main.dp(8.0f);
            box.addView(title, tlp);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            fc.a(grid, 8);
            LinearLayout line = null;
            for (int i = 0; i < fresh.size(); i++) {
                if (i % 4 == 0) {
                    line = new LinearLayout(a);
                    line.setOrientation(LinearLayout.HORIZONTAL);
                    fc.a(line, 8);
                    grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
                }
                final JSONObject sticker = fresh.get(i);
                final FrameLayout cell = new FrameLayout(a);
                cell.setBackground(cellBackground(s, StickerPacks.contains(p, sticker)));
                int pad = Main.dp(8.0f);
                cell.setPadding(pad, pad, pad, pad);
                cell.addView(image(a, StickerPacks.thumbUrl(sticker), 56.0f), new FrameLayout.LayoutParams(-1, Main.dp(56.0f)));
                cell.setOnClickListener(v -> {
                    boolean added = StickerPacks.toggle(p, sticker);
                    cell.setBackground(cellBackground(s, added));
                    StickerPackHooks.refresh();
                    changed.run();
                });
                line.addView(cell, new LinearLayout.LayoutParams(0, -2, 1.0f));
            }
            for (int i = fresh.size() % 4; i != 0 && i < 4; i++) {
                line.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1.0f));
            }
            box.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        }
        if (total > 0) {
            s.a().addView(s.a(box, 0.65f));
        }
        s.d(k7.a("sticker_pack_back"), () -> showPack(a, p, changed));
        s.g();
    }

    static void stickerActions(final Activity a, final StickerPacks.Pack p, final int index, JSONObject sticker,
                               final Runnable changed) {
        final fc s = new fc(a).b((CharSequence) p.name);
        String name = StickerPacks.title(sticker);
        if (sticker.has("gone")) {
            name += (name.isEmpty() ? "" : "\n") + k7.a("sticker_gone");
        }
        if (name.length() > 0) {
            s.a((CharSequence) name);
        }
        ImageView preview = image(a, StickerPacks.thumbUrl(sticker), 72.0f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Main.dp(72.0f), Main.dp(72.0f));
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        plp.topMargin = Main.dp(16.0f);
        s.o.addView(preview, 0, plp);
        s.o.setVisibility(View.VISIBLE);
        int size = p.stickers.size();
        LinearLayout rows = s.a(8);
        if (index > 0) {
            rows.addView(row(s, icon(s, "ic_star"), k7.a("sticker_pack_first"), null, null, () -> {
                StickerPacks.moveSticker(p, index, 0);
                s.c(after(a, p, changed, true));
            }).view);
            rows.addView(row(s, icon(s, "ic_cp_arrow_left"), k7.a("sticker_pack_left"), null, null, () -> {
                StickerPacks.moveSticker(p, index, index - 1);
                s.c(after(a, p, changed, true));
            }).view);
        }
        if (index < size - 1) {
            ImageView right = (ImageView) icon(s, "ic_cp_arrow_left");
            right.setRotation(180.0f);
            rows.addView(row(s, right, k7.a("sticker_pack_right"), null, null, () -> {
                StickerPacks.moveSticker(p, index, index + 1);
                s.c(after(a, p, changed, true));
            }).view);
        }
        rows.addView(row(s, icon(s, "ic_trash"), k7.a("sticker_pack_remove"), null, null, () -> {
            StickerPacks.removeAt(p, index);
            s.c(after(a, p, changed, true));
        }).view);
        rows.addView(row(s, icon(s, "ic_pencil"), k7.a("sticker_label"), null, null,
                () -> s.c(() -> ask(a, k7.a("sticker_label"), k7.a("sticker_label_desc"), k7.a("sticker_label_hint"),
                        StickerPacks.title(sticker), k7.a("filter_save"), true, n -> {
                            StickerPacks.label(StickerPacks.stickerId(sticker), n);
                            showPack(a, p, changed);
                        }))).view);
        s.a().addView(rows);
        s.d(k7.a("sticker_pack_back"), () -> showPack(a, p, changed));
        s.g();
    }

    static void confirmDelete(final Activity a, final StickerPacks.Pack p, final Runnable changed) {
        fc s = new fc(a).b((CharSequence) k7.a("sticker_pack_delete_title"))
                .a((CharSequence) String.format(k7.a("sticker_pack_delete_desc"), p.name));
        s.b(k7.a("sticker_pack_delete"), () -> {
            StickerPacks.delete(p);
            StickerPackHooks.refresh();
            changed.run();
            showPacks(a, changed);
        });
        s.d(k7.a("filter_cancel"), () -> showPack(a, p, changed));
        s.g();
    }

    static void showTikTok(final Activity a, final Runnable changed) {
        final fc s = new fc(a).b((CharSequence) k7.a("sticker_packs_tiktok"));
        final List<StickerPacks.Known> known = StickerPacks.known();
        s.a((CharSequence) k7.a(known.isEmpty() ? "sticker_packs_tiktok_empty" : "sticker_packs_tiktok_desc"));
        final LinearLayout rows = s.a(8);
        final ImageView all = s.a(StickerPacks.hideAll);
        final ImageView[] checks = new ImageView[known.size()];
        final View[] views = new View[known.size()];
        final Runnable sync = () -> {
            boolean everything = StickerPacks.hideAll;
            for (int i = 0; i < checks.length; i++) {
                s.a(checks[i], everything || StickerPacks.isHidden(known.get(i).id));
                fc.a(views[i], !everything);
            }
        };
        rows.addView(row(s, icon(s, "ic_eye_closed"), k7.a("sticker_packs_hide_all"), null, all, () -> {
            boolean hide = !StickerPacks.hideAll;
            StickerPacks.setHideAll(hide);
            s.a(all, hide);
            sync.run();
            StickerPackHooks.refresh();
            changed.run();
        }).view);
        for (int i = 0; i < known.size(); i++) {
            final StickerPacks.Known k = known.get(i);
            checks[i] = s.a(false);
            views[i] = row(s, image(a, k.icon, 32.0f), k.name, null, checks[i], () -> {
                boolean hide;
                synchronized (StickerPacks.class) {
                    hide = !StickerPacks.hidden.contains(k.id);
                }
                StickerPacks.setHidden(k.id, hide);
                sync.run();
                StickerPackHooks.refresh();
                changed.run();
            }).view;
            rows.addView(views[i]);
        }
        sync.run();
        addList(s, rows, known.size() + 1, 6, 0.5f);
        s.d(k7.a("sticker_pack_done"), null);
        s.g();
    }
}
