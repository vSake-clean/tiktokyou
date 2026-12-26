package Z;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.widget.LinearLayout;
import com.windukk.mod.Main;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SakeTok: the sticker packs and the mod settings in one .zip the user saves and opens with the system file picker
 * (the last card of the settings home).
 *
 * Inside: saketok.json (format, date, settings, packs) and the user's own files (fonts, audio samples of skipped
 * ads). Left out: ids of the phone and the account, friends picked for streaks, and state the mod keeps for itself.
 * Restoring never deletes anything: settings are overwritten, packs with the same name are filled up.
 */
final class Backup {
    static final int REQUEST_SAVE = 1011;
    static final int REQUEST_OPEN = 1012;
    static final int FORMAT = 1;
    static final long MAX_SIZE = 64L * 1024 * 1024;
    static final String MANIFEST = "saketok.json";
    static final String SETTINGS = "ttmod_settings";
    static final String AUDIO = "audio_banners";
    /** Files and folders under files/ that belong to the user. */
    static final String[] FILES = {"fonts/", "audio_banner_thumbs/", "audio_banners_v1.bin"};
    static final Set<String> SKIP = new HashSet<>(Arrays.asList(
            "random_android_id", "spoofed_device_id", "crashes", "last_payload", "startup_consent_accepted",
            "update_notice_snooze_until", "auto_streak_nudge_last_run_date", "auto_streak_recipients_all",
            "auto_streak_recipients_excluded"));

    static final class Data {
        JSONObject root;
        final Map<String, byte[]> files = new LinkedHashMap<>();
        int packs;
        int stickers;
        int settings;
    }

    private Backup() {
    }

    // ---- the card ----

    static View card(final sf a, hi ui) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable background = new GradientDrawable();
        background.setColor(ui.b ? hi.e : -1);
        background.setCornerRadius(hi.a(a, 16.0f));
        card.setBackground(background);
        card.setClipToOutline(true);
        card.addView(ui.a(ui.b("ic_download"), k7.a("backup_save"), 0, v -> save(a)));
        card.addView(ui.a(ui.b("ic_refresh"), k7.a("backup_restore"), 1, v -> open(a)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = hi.a(a, 8.0f);
        card.setLayoutParams(lp);
        return card;
    }

    static void save(Activity a) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE,
                "SakeTok-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".zip");
        start(a, intent, REQUEST_SAVE);
    }

    static void open(Activity a) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // some file managers do not know a .zip as application/zip
        intent.setType("*/*");
        start(a, intent, REQUEST_OPEN);
    }

    static void start(Activity a, Intent intent, int request) {
        try {
            a.startActivityForResult(intent, request);
        } catch (Throwable th) {
            StickerPacks.error("backup: no file picker", th);
            StickerPackUi.toast(a, k7.a("backup_failed"));
        }
    }

    /** From the settings home's onActivityResult. */
    static boolean result(final sf a, int request, int code, Intent intent) {
        if (request != REQUEST_SAVE && request != REQUEST_OPEN) {
            return false;
        }
        final Uri uri = code == Activity.RESULT_OK && intent != null ? intent.getData() : null;
        if (uri == null) {
            return true;
        }
        final boolean saving = request == REQUEST_SAVE;
        StickerPacks.worker.execute(() -> {
            try {
                if (saving) {
                    byte[] zip = build(a);
                    try (OutputStream out = a.getContentResolver().openOutputStream(uri, "wt")) {
                        if (out == null) {
                            throw new IOException("cannot write " + uri);
                        }
                        out.write(zip);
                    }
                    ui(a, () -> StickerPackUi.toast(a, k7.a("backup_saved")));
                } else {
                    final Data data;
                    try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                        data = read(in);
                    }
                    ui(a, () -> ask(a, data));
                }
            } catch (Throwable th) {
                StickerPacks.error("backup: " + (saving ? "save" : "read") + " failed", th);
                ui(a, () -> StickerPackUi.toast(a, k7.a(saving ? "backup_failed" : "backup_bad_file")));
            }
        });
        return true;
    }

    static void ui(final Activity a, final Runnable action) {
        a.runOnUiThread(() -> {
            if (!a.isFinishing() && !a.isDestroyed()) {
                action.run();
            }
        });
    }

    static void ask(final sf a, final Data data) {
        String date = DateFormat.getDateInstance(DateFormat.LONG).format(new Date(data.root.optLong("date")));
        fc s = new fc(a).b((CharSequence) k7.a("backup_restore")).a((CharSequence) String.format(
                k7.a("backup_content"), date, data.packs, data.stickers, data.settings));
        s.b(k7.a("backup_all"), () -> restore(a, data, true));
        if (data.packs > 0) {
            s.d(k7.a("backup_only_packs"), () -> restore(a, data, false));
        }
        s.d(k7.a("filter_cancel"), () -> { });
        s.g();
    }

    static void restore(final sf a, final Data data, final boolean settings) {
        StickerPacks.worker.execute(() -> {
            try {
                final int added = StickerPacks.importPacks(data.root.optJSONObject("packs"));
                if (settings) {
                    apply(a, data);
                }
                ui(a, () -> {
                    StickerPackUi.toast(a, String.format(k7.a("backup_restored"), added));
                    StickerPackHooks.refresh();
                    StickerRefresh.run();
                    if (settings) {
                        // the settings are read once at start: show the "restart the app" bar
                        a.c();
                    }
                });
            } catch (Throwable th) {
                StickerPacks.error("backup: restore failed", th);
                ui(a, () -> StickerPackUi.toast(a, k7.a("backup_failed")));
            }
        });
    }

    // ---- writing ----

    static byte[] build(Context context) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("app", Main.MOD_VERSION);
        root.put("date", System.currentTimeMillis());
        JSONObject prefs = new JSONObject();
        for (String name : new String[]{SETTINGS, AUDIO}) {
            prefs.put(name, encode(context.getSharedPreferences(name, 0).getAll()));
        }
        root.put("settings", prefs);
        root.put("packs", StickerPacks.exportPacks());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(root.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (String name : FILES) {
                File f = new File(context.getFilesDir(), name);
                if (!name.endsWith("/")) {
                    add(zip, name, f);
                    continue;
                }
                File[] list = f.listFiles();
                for (int i = 0; list != null && i < list.length; i++) {
                    add(zip, name + list[i].getName(), list[i]);
                }
            }
        }
        return bytes.toByteArray();
    }

    static void add(ZipOutputStream zip, String name, File f) throws IOException {
        if (!f.isFile() || f.length() > MAX_SIZE / 4) {
            return;
        }
        zip.putNextEntry(new ZipEntry("files/" + name));
        try (InputStream in = new FileInputStream(f)) {
            copy(in, zip, MAX_SIZE);
        }
        zip.closeEntry();
    }

    /** SharedPreferences values with their type, so an int does not come back as a long. */
    static JSONObject encode(Map<String, ?> all) throws Exception {
        JSONObject out = new JSONObject();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            Object v = e.getValue();
            if (v == null || SKIP.contains(e.getKey())) {
                continue;
            }
            JSONArray pair = new JSONArray();
            if (v instanceof Boolean) {
                pair.put("b").put(v);
            } else if (v instanceof Integer) {
                pair.put("i").put(v);
            } else if (v instanceof Long) {
                pair.put("l").put(v);
            } else if (v instanceof Float) {
                pair.put("f").put(((Float) v).doubleValue());
            } else if (v instanceof String) {
                pair.put("s").put(v);
            } else if (v instanceof Set) {
                pair.put("S").put(new JSONArray((Set<?>) v));
            } else {
                continue;
            }
            out.put(e.getKey(), pair);
        }
        return out;
    }

    // ---- reading ----

    static Data read(InputStream in) throws Exception {
        if (in == null) {
            throw new IOException("no stream");
        }
        Data data = new Data();
        long left = MAX_SIZE;
        try (ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                String name = e.getName();
                if (e.isDirectory() || !(MANIFEST.equals(name) || (name.startsWith("files/") && allowed(name.substring(6))))) {
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                left -= copy(zip, out, left);
                if (MANIFEST.equals(name)) {
                    data.root = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                } else {
                    data.files.put(name.substring(6), out.toByteArray());
                }
            }
        }
        if (data.root == null || data.root.optInt("format") < 1 || data.root.optInt("format") > FORMAT) {
            throw new IOException("not a SakeTok backup");
        }
        JSONObject packs = data.root.optJSONObject("packs");
        JSONArray list = packs != null ? packs.optJSONArray("packs") : null;
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONArray stickers = list.getJSONObject(i).optJSONArray("stickers");
            data.packs++;
            data.stickers += stickers != null ? stickers.length() : 0;
        }
        JSONObject settings = data.root.optJSONObject("settings");
        JSONObject main = settings != null ? settings.optJSONObject(SETTINGS) : null;
        data.settings = main != null ? main.length() : 0;
        return data;
    }

    /** Only the user's files, directly in their folder: a crafted zip must not write anywhere else. */
    static boolean allowed(String name) {
        for (String f : FILES) {
            if (f.endsWith("/")) {
                String rest = name.startsWith(f) ? name.substring(f.length()) : "";
                if (rest.length() > 0 && !rest.contains("/") && !rest.contains("\\") && !rest.startsWith(".")) {
                    return true;
                }
            } else if (f.equals(name)) {
                return true;
            }
        }
        return false;
    }

    static long copy(InputStream in, OutputStream out, long limit) throws IOException {
        byte[] buf = new byte[16384];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > limit) {
                throw new IOException("backup too large");
            }
            out.write(buf, 0, n);
        }
        return total;
    }

    static void apply(Context context, Data data) throws Exception {
        for (Map.Entry<String, byte[]> e : data.files.entrySet()) {
            File f = new File(context.getFilesDir(), e.getKey());
            f.getParentFile().mkdirs();
            File tmp = new File(f.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(e.getValue());
            }
            if (!tmp.renameTo(f)) {
                tmp.delete();
                throw new IOException("cannot write " + f);
            }
        }
        JSONObject settings = data.root.optJSONObject("settings");
        for (String name : new String[]{SETTINGS, AUDIO}) {
            JSONObject values = settings != null ? settings.optJSONObject(name) : null;
            if (values == null) {
                continue;
            }
            SharedPreferences.Editor editor = context.getSharedPreferences(name, 0).edit();
            for (Iterator<String> it = values.keys(); it.hasNext(); ) {
                String key = it.next();
                JSONArray pair = values.optJSONArray(key);
                if (pair == null || SKIP.contains(key)) {
                    continue;
                }
                if ("emoji_style".equals(key) && pair.optInt(1) == EmojiStyle.NOTO && !EmojiFont.installed(context)) {
                    // that font is downloaded on each phone after the user agrees
                    continue;
                }
                put(editor, key, pair);
            }
            if (!editor.commit()) {
                throw new IOException("cannot save " + name);
            }
        }
    }

    static void put(SharedPreferences.Editor editor, String key, JSONArray pair) throws Exception {
        switch (pair.getString(0)) {
            case "b":
                editor.putBoolean(key, pair.getBoolean(1));
                break;
            case "i":
                editor.putInt(key, pair.getInt(1));
                break;
            case "l":
                editor.putLong(key, pair.getLong(1));
                break;
            case "f":
                editor.putFloat(key, (float) pair.getDouble(1));
                break;
            case "s":
                editor.putString(key, pair.getString(1));
                break;
            case "S":
                HashSet<String> set = new HashSet<>();
                JSONArray a = pair.getJSONArray(1);
                for (int i = 0; i < a.length(); i++) {
                    set.add(a.getString(i));
                }
                editor.putStringSet(key, set);
                break;
            default:
                break;
        }
    }
}
