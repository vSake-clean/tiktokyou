package Z;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.windukk.mod.Main;
import com.windukk.stable.RemoteConfig;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.LinkedHashSet;
import java.util.Locale;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.SetsKt;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.text.StringsKt;
import ni.shikatu.kotlinx.serialization.json.JsonElement;
import ni.shikatu.kotlinx.serialization.json.JsonObject;

public abstract class qs {
    public static final pp a = new pp(new ps(RemoteConfig.INSTANCE));
    public static final LinkedHashSet b = new LinkedHashSet();
    public static boolean c;

    public static void a() {
        if (c || RemoteConfig.isRecovering()) {
            return;
        }
        ac.a.getClass();
        if (!ac.e().H) {
            return;
        }
        final Activity activity = (Activity) f3.f.get();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        final sp config = a.a();
        final rp notice = a(config, Locale.getDefault(), System.currentTimeMillis());
        final SharedPreferences prefs = Main.getApplicationContext().getSharedPreferences("tty_notice", 0);
        if (notice != null && !b.contains(notice.a) && !Intrinsics.areEqual(prefs.getString("dismissed", null), notice.a)) {
            final String image = notice.f;
            if (image == null) {
                a(activity, config, notice, prefs, (Bitmap) null);
                return;
            }
            c = true;
            Thread thread = new Thread(new Runnable() {
                @Override
                public final void run() {
                    qs.a(image, activity, config, notice, prefs);
                }
            }, "TTModNoticeImage");
            thread.setDaemon(true);
            thread.start();
            return;
        }
        if (config.d > RemoteConfig.dynamicVersion()) {
            ck.b(false);
        }
    }

    // The notice of a remote config that is due now; inlined into a() in the bytecode.
    private static rp a(sp config, Locale locale, long now) {
        JsonElement element = config.b != null ? (JsonElement) config.b.get("notice") : null;
        if (!(element instanceof JsonObject)) {
            return null;
        }
        JsonObject notice = (JsonObject) element;
        String id = sp.a(notice, "id", 80);
        if (id == null) {
            return null;
        }
        long from = 0;
        if (notice.containsKey("from_ms")) {
            Long value = sp.a(notice, "from_ms");
            if (value == null) {
                return null;
            }
            from = value.longValue();
        }
        long until = Long.MAX_VALUE;
        if (notice.containsKey("until_ms")) {
            Long value = sp.a(notice, "until_ms");
            if (value == null) {
                return null;
            }
            until = value.longValue();
        }
        if (from > now || now >= until) {
            return null;
        }
        Object buttonElement = notice.get("button");
        JsonObject button = buttonElement instanceof JsonObject ? (JsonObject) buttonElement : null;
        String title = sp.a(config, locale, notice, "title", 120);
        if (title == null) {
            return null;
        }
        String body = sp.a(config, locale, notice, "body", 1000);
        if (body == null) {
            return null;
        }
        String buttonText = sp.a(config, locale, button, "text", 60);
        String url = sp.a(sp.a(button, "url", 512), SetsKt.setOf(new String[]{"t.me", "ttyou.app"}));
        String image = sp.a(notice, "image", 512);
        if (image != null) {
            Object result;
            try {
                Result.Companion companion = Result.Companion;
                result = ResultCompat.constructor(new URI(image));
            } catch (Throwable th) {
                Result.Companion companion2 = Result.Companion;
                result = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            URI uri = (URI) (ResultCompat.isFailure(result) ? null : result);
            if (uri == null || !Intrinsics.areEqual(uri.getScheme(), "https") || uri.getHost() == null || StringsKt.isBlank(uri.getHost()) || uri.getRawUserInfo() != null) {
                image = null;
            }
        }
        Long attention = sp.a(notice, "attention_time");
        long attentionTime = attention != null && 1 <= attention.longValue() && attention.longValue() < 301 ? attention.longValue() : 0L;
        return new rp(id, title, body, buttonText, url, image, attentionTime);
    }

    public static final void b(Activity activity, sp spVar, rp rpVar, SharedPreferences sharedPreferences, Bitmap bitmap) {
        c = false;
        Activity activity2 = (Activity) f3.f.get();
        if (activity2 != null) {
            activity = activity2;
        }
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        a(activity, spVar, rpVar, sharedPreferences, bitmap);
    }

    public static void a(Activity activity, final sp spVar, final rp rpVar, final SharedPreferences sharedPreferences, Bitmap bitmap) {
        TextView a2;
        String str;
        if (c) {
            return;
        }
        LinkedHashSet linkedHashSet = b;
        if (linkedHashSet.contains(rpVar.a)) {
            return;
        }
        gt timer = null;
        if (Intrinsics.areEqual(sharedPreferences.getString("dismissed", null), rpVar.a)) {
            return;
        }
        final Context a3 = Main.getApplicationContext();
        final Runnable runnable = new Runnable() {
            @Override
            public final void run() {
                qs.a(sharedPreferences, rpVar);
            }
        };
        final fc a4 = new fc(activity).b(rpVar.b).a((CharSequence) rpVar.c);
        if (bitmap != null) {
            if (a4.p == null) {
                ImageView imageView = new ImageView(a4.a);
                a4.p = imageView;
                imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Main.dp(86.0f), Main.dp(86.0f));
                layoutParams.topMargin = Main.dp(24.0f);
                a4.o.addView(a4.p, 0, layoutParams);
            }
            a4.p.setImageBitmap(bitmap);
            a4.o.setVisibility(0);
            a4.d();
        }
        String a5 = k7.a("ui_hide_close");
        Runnable runnable2 = new Runnable() {
            @Override
            public final void run() {
                qs.a(a4, runnable);
            }
        };
        if (rpVar.e != null && (str = rpVar.d) != null) {
            a4.a(str, new Runnable() {
                @Override
                public final void run() {
                    qs.a(a4, runnable, a3, rpVar);
                }
            });
            a2 = a4.c(a5, runnable2);
        } else {
            a2 = a4.a(a5, runnable2);
        }
        if (rpVar.g > 0) {
            a4.v = false;
            a4.b.setCancelable(false);
            fc.a((View) a2, false);
            timer = new gt(a2, a5, a4, rpVar.g * 1000);
        }
        final gt gtVar = timer;
        a4.x = new Runnable() {
            @Override
            public final void run() {
                qs.a(gtVar, spVar);
            }
        };
        if (a4.g()) {
            if (gtVar != null) {
                gtVar.start();
            }
            c = true;
            linkedHashSet.add(rpVar.a);
        }
    }

    public static final void a(SharedPreferences sharedPreferences, rp rpVar) {
        sharedPreferences.edit().putString("dismissed", rpVar.a).apply();
    }

    public static final void a(Context context, rp rpVar) {
        Object obj;
        try {
            Result.Companion companion = Result.Companion;
            context.startActivity(new Intent("android.intent.action.VIEW", Uri.parse(rpVar.e)).addFlags(268435456));
            obj = ResultCompat.constructor(Unit.INSTANCE);
        } catch (Throwable th) {
            Result.Companion companion2 = Result.Companion;
            obj = ResultCompat.constructor(ResultKt.createFailure(th));
        }
        Throwable th2 = ResultCompat.exceptionOrNull(obj);
        if (th2 != null) {
            g7.a(6, g7.a("Cannot open notice", new Object[0]), th2);
        }
    }

    public static final void a(Runnable runnable, Context context, rp rpVar) {
        runnable.run();
        a(context, rpVar);
    }

    public static final void a(gt gtVar, sp spVar) {
        if (gtVar != null) {
            gtVar.cancel();
        }
        c = false;
        if (spVar != a.a() || spVar.d > RemoteConfig.dynamicVersion()) {
            a();
        }
    }

    public static final void a(fc fcVar, Runnable runnable) {
        if (fcVar.v) {
            fcVar.c(runnable);
        }
    }

    public static final void a(fc fcVar, final Runnable runnable, final Context context, final rp rpVar) {
        if (fcVar.v) {
            fcVar.c(new Runnable() {
                @Override
                public final void run() {
                    qs.a(runnable, context, rpVar);
                }
            });
        } else {
            a(context, rpVar);
        }
    }

    public static final void a(String str, final Activity activity, final sp spVar, final rp rpVar, final SharedPreferences sharedPreferences) {
        Object result;
        try {
            Result.Companion companion = Result.Companion;
            HttpURLConnection connection = (HttpURLConnection) new URL(str).openConnection();
            Bitmap image = null;
            try {
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setInstanceFollowRedirects(true);
                byte[] data = null;
                try (InputStream input = connection.getInputStream()) {
                    ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(2097152, 16384));
                    byte[] buffer = new byte[8192];
                    int total = 0;
                    while (true) {
                        int read = input.read(buffer);
                        if (read < 0) {
                            data = output.toByteArray();
                            break;
                        }
                        total += read;
                        if (total > 2097152) {
                            break;
                        }
                        output.write(buffer, 0, read);
                    }
                }
                if (data != null) {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
                    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        int sample = 1;
                        while (bounds.outWidth / sample > 256 && bounds.outHeight / sample > 256) {
                            sample *= 2;
                        }
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = sample;
                        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                        Bitmap decoded = BitmapFactory.decodeByteArray(data, 0, data.length, options);
                        if (decoded != null && decoded.getWidth() > 0 && decoded.getHeight() > 0) {
                            image = decoded;
                        }
                    }
                }
            } finally {
                connection.disconnect();
            }
            result = ResultCompat.constructor(image);
        } catch (Throwable th) {
            Result.Companion companion2 = Result.Companion;
            result = ResultCompat.constructor(ResultKt.createFailure(th));
        }
        Throwable failure = ResultCompat.exceptionOrNull(result);
        if (failure != null) {
            g7.a(6, g7.a("Notice image load failed", new Object[0]), failure);
        }
        final Bitmap bitmap = (Bitmap) (ResultCompat.isFailure(result) ? null : result);
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public final void run() {
                qs.b(activity, spVar, rpVar, sharedPreferences, bitmap);
            }
        });
    }
}
