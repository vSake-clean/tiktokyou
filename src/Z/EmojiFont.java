package Z;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import com.windukk.hook.HookBridge;
import com.windukk.hook.HookMethod;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.WeakHashMap;

/**
 * SakeTok: the downloadable Noto Color Emoji set (Appearance > Emoji).
 *
 * The font is fetched once from the googlefonts/noto-emoji repository at a pinned tag, checked against the git
 * blob hash GitHub lists for that tag, rewritten by Z.EmojiFontFile and kept in files/saketok_emoji/noto.ttf.
 * After a restart, every typeface the app draws text with is wrapped in a copy that has this font as its first
 * family and the original typeface (with its own system fallback) behind it, so emoji come from Noto and all
 * other text from the original font. Paint keeps the original Typeface object (getTypeface() and identity
 * checks such as TextView's are unchanged); only the native typeface of the paint is swapped.
 *
 * Needs Android 12 (the fallback form of Typeface.nativeCreateFromArray). Android 13 and newer get the vector
 * COLRv1 build, Android 12 the bitmap one.
 */
public final class EmojiFont {
    static final String TAG = "SakeTokEmoji";
    static final String BASE_URL = "https://github.com/googlefonts/noto-emoji/raw/v2026-09-24-unicode18_0/2D/fonts/";
    public static final String SOURCE = "github.com/googlefonts/noto-emoji";

    /** Font set up at startup, or null when the Noto style is off or not usable. */
    static Font font;
    static FontFamily family;
    static long familyPtr;
    static Method createFromArray;
    static Constructor<Typeface> typefaceCtor;
    static boolean ctorTakesName;
    static Field nativeInstance;
    static Field nativePaint;
    static Method setNativeTypeface;
    static final WeakHashMap<Typeface, Typeface> wrapped = new WeakHashMap<>();
    static Typeface wrappedDefault;

    static final String PROBE = "\uD83E\uDEE9";

    /** A download in progress (one at a time). */
    static volatile boolean downloading;

    private EmojiFont() {
    }

    public static boolean supported() {
        return Build.VERSION.SDK_INT >= 31;
    }

    static boolean colr() {
        return Build.VERSION.SDK_INT >= 33;
    }

    static String url() {
        return BASE_URL + (colr() ? "Noto-COLRv1.ttf" : "NotoColorEmoji.ttf");
    }

    /** Exact size of the pinned file, in bytes. */
    public static long size() {
        return colr() ? 5038236L : 10730124L;
    }

    /** Git blob SHA-1 of the pinned file, as the GitHub contents API lists it for the tag. */
    static String blobSha1() {
        return colr() ? "d1c82373d26e6949d81bbaefa4323f1e19f77262" : "e605743d05f261634f0b3f68a439d9b557d8f335";
    }

    public static File file(Context context) {
        return new File(new File(context.getFilesDir(), "saketok_emoji"), "noto.ttf");
    }

    public static boolean installed(Context context) {
        File f = file(context);
        return f.isFile() && f.length() > 0;
    }

    public static boolean active() {
        return familyPtr != 0;
    }

    // ---- startup --------------------------------------------------------------------------------

    /** Called once from Main.start, after the mod's own font hooks are registered. */
    public static void init(Context context) {
        if (context == null || EmojiStyle.style() != EmojiStyle.NOTO) {
            return;
        }
        if (!supported()) {
            g7.a(5, "Noto emoji needs Android 12 or newer", null);
            return;
        }
        File f = file(context);
        if (!f.isFile()) {
            g7.a(5, "Noto emoji is selected but the font is not downloaded", null);
            return;
        }
        // a native crash cannot be caught: count starts that did not survive STARTUP_OK_MS with the font on
        final File guard = new File(f.getParentFile(), "startup_guard");
        int strikes = readStrikes(guard);
        if (strikes >= 2) {
            guard.delete();
            EmojiStyle.save(EmojiStyle.SYSTEM);
            g7.a(6, "Noto emoji turned off: the app crashed twice right after enabling it", null);
            return;
        }
        writeStrikes(guard, strikes + 1);
        new Handler(Looper.getMainLooper()).postDelayed(guard::delete, STARTUP_OK_MS);
        try {
            // U+1FAE9 (Unicode 16) is missing from older system emoji fonts
            boolean systemHasNew = new Paint().hasGlyph(PROBE);
            Font builtFont = new Font.Builder(f).build();
            FontFamily builtFamily = new FontFamily.Builder(builtFont).build();
            long ptr = (Long) FontFamily.class.getMethod("getNativePtr").invoke(builtFamily);
            if (ptr == 0) {
                throw new IllegalStateException("FontFamily has no native pointer");
            }
            createFromArray = Typeface.class.getDeclaredMethod("nativeCreateFromArray", long[].class, Long.TYPE,
                    Integer.TYPE, Integer.TYPE);
            createFromArray.setAccessible(true);
            try {
                typefaceCtor = Typeface.class.getDeclaredConstructor(Long.TYPE);
            } catch (NoSuchMethodException e) {
                typefaceCtor = Typeface.class.getDeclaredConstructor(Long.TYPE, String.class);
                ctorTakesName = true;
            }
            typefaceCtor.setAccessible(true);
            nativeInstance = Typeface.class.getDeclaredField("native_instance");
            nativeInstance.setAccessible(true);
            nativePaint = Paint.class.getDeclaredField("mNativePaint");
            nativePaint.setAccessible(true);
            setNativeTypeface = Paint.class.getDeclaredMethod("nSetTypeface", Long.TYPE, Long.TYPE);
            setNativeTypeface.setAccessible(true);
            // the font objects must outlive every typeface built from the family
            font = builtFont;
            family = builtFamily;
            familyPtr = ptr;
            Typeface def = wrap(Typeface.DEFAULT);
            if (def == null) {
                throw new IllegalStateException("Could not build the emoji typeface");
            }
            wrappedDefault = def;
            // paints that never set a typeface (or were reset) draw with the native default
            try {
                Method setDefault = Typeface.class.getDeclaredMethod("nativeSetDefault", Long.TYPE);
                setDefault.setAccessible(true);
                setDefault.invoke(null, nativeInstance.getLong(def));
            } catch (Throwable th) {
                g7.a(5, "Noto emoji: could not replace the default typeface", th);
            }
            HookBridge.hookMethod(Paint.class.getMethod("setTypeface", Typeface.class), new Hook());
            Paint probe = new Paint();
            probe.setTypeface(Typeface.DEFAULT);
            g7.a(4, "Noto emoji active (" + f.length() + " bytes, " + (colr() ? "COLRv1" : "CBDT")
                    + "), U+1FAE9 system " + systemHasNew + ", now " + probe.hasGlyph(PROBE)
                    + ", default paint " + new Paint().hasGlyph(PROBE), null);
        } catch (Throwable th) {
            familyPtr = 0;
            g7.a(6, "Noto emoji setup failed", th);
        }
    }

    static final long STARTUP_OK_MS = 20000L;

    static int readStrikes(File guard) {
        try (InputStream in = new java.io.FileInputStream(guard)) {
            return Math.max(0, in.read());
        } catch (Throwable th) {
            return 0;
        }
    }

    static void writeStrikes(File guard, int strikes) {
        try (FileOutputStream out = new FileOutputStream(guard)) {
            out.write(strikes);
            out.getFD().sync();
        } catch (Throwable th) {
            g7.a(5, "Noto emoji: cannot write the startup guard", th);
        }
    }

    /** The typeface with the emoji family in front, cached per base typeface; null if that fails. */
    static Typeface wrap(Typeface base) {
        if (familyPtr == 0) {
            return null;
        }
        if (base == null) {
            base = Typeface.DEFAULT;
        }
        synchronized (wrapped) {
            Typeface t = wrapped.get(base);
            if (t != null) {
                return t;
            }
            try {
                long ni = (Long) createFromArray.invoke(null, new long[]{familyPtr}, nativeInstance.getLong(base),
                        base.getWeight(), base.isItalic() ? 1 : 0);
                if (ni == 0) {
                    return null;
                }
                t = ctorTakesName ? typefaceCtor.newInstance(ni, null) : typefaceCtor.newInstance(ni);
                wrapped.put(base, t);
                return t;
            } catch (Throwable th) {
                g7.a(6, "Noto emoji: wrapping a typeface failed", th);
                return null;
            }
        }
    }

    /** After Paint.setTypeface: point the native paint at the wrapped typeface, keep the Java one. */
    public static final class Hook extends HookMethod {
        @Override
        public void afterHookedMethod(HookMethod.HookMethodParam param) {
            Object obj = param.thisObject;
            if (familyPtr == 0 || !(obj instanceof Paint)) {
                return;
            }
            try {
                Typeface t = wrap(((Paint) obj).getTypeface());
                if (t != null) {
                    setNativeTypeface.invoke(null, nativePaint.getLong(obj), nativeInstance.getLong(t));
                }
            } catch (Throwable th) {
                familyPtr = 0;
                g7.a(6, "Noto emoji: Paint hook failed, turning it off", th);
            }
        }
    }

    // ---- download -------------------------------------------------------------------------------

    public interface Listener {
        void progress(int percent);

        void done(Throwable error);
    }

    /** Downloads, checks and installs the font on a background thread; the listener runs on the main thread. */
    public static void download(final Context context, final Listener listener) {
        if (downloading) {
            return;
        }
        downloading = true;
        final Handler main = new Handler(Looper.getMainLooper());
        final Context app = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        new Thread(() -> {
            Throwable error = null;
            try {
                byte[] data = fetch(percent -> main.post(() -> listener.progress(percent)));
                EmojiFontFile.Result result = EmojiFontFile.process(data);
                save(app, result.font);
                g7.a(4, "Noto emoji downloaded: " + data.length + " bytes, " + result.emoji + " emoji, "
                        + result.variants + " FE0F-only characters", null);
            } catch (Throwable th) {
                error = th;
                g7.a(6, "Noto emoji download failed", th);
            }
            final Throwable err = error;
            main.post(() -> {
                downloading = false;
                listener.done(err);
            });
        }, TAG).start();
    }

    interface Progress {
        void at(int percent);
    }

    static byte[] fetch(Progress progress) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url()).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        connection.setInstanceFollowRedirects(true);
        try {
            int code = connection.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code);
            }
            int expected = (int) size();
            byte[] data = new byte[expected];
            int read = 0;
            int lastPercent = -1;
            try (InputStream in = connection.getInputStream()) {
                while (true) {
                    if (read == expected) {
                        if (in.read() != -1) {
                            throw new IOException("The file is bigger than expected");
                        }
                        break;
                    }
                    int n = in.read(data, read, expected - read);
                    if (n < 0) {
                        throw new IOException("The download stopped at " + read + " of " + expected + " bytes");
                    }
                    read += n;
                    int percent = (int) (read * 100L / expected);
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        progress.at(percent);
                    }
                }
            }
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(("blob " + expected + "\u0000").getBytes("US-ASCII"));
            sha1.update(data);
            if (!blobSha1().equals(hex(sha1.digest()))) {
                throw new IOException("The downloaded file does not match the expected hash");
            }
            return data;
        } finally {
            connection.disconnect();
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte v : bytes) {
            sb.append(Character.forDigit((v >> 4) & 15, 16)).append(Character.forDigit(v & 15, 16));
        }
        return sb.toString();
    }

    static void save(Context context, byte[] font) throws IOException {
        File target = file(context);
        File dir = target.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        File tmp = new File(dir, target.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(font);
            out.getFD().sync();
        }
        if (!tmp.renameTo(target)) {
            tmp.delete();
            throw new IOException("Cannot write " + target);
        }
    }

    public static boolean delete(Context context) {
        File f = file(context);
        return !f.exists() || f.delete();
    }

    /** A grinning face drawn with the downloaded font, for the Appearance row; null if not available. */
    public static Bitmap preview(Context context, int px) {
        if (!supported() || !installed(context) || px <= 0) {
            return null;
        }
        try {
            Typeface t = new Typeface.Builder(file(context)).build();
            Bitmap bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(t);
            paint.setTextSize(px * 0.82f);
            paint.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics m = paint.getFontMetrics();
            new Canvas(bitmap).drawText("\uD83D\uDE00", px / 2.0f, px / 2.0f - (m.ascent + m.descent) / 2.0f, paint);
            return bitmap;
        } catch (Throwable th) {
            return null;
        }
    }
}
