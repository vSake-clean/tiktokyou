package Z;

import android.content.Context;
import com.windukk.mod.Main;
import ni.shikatu.kotlin.ResultKt;

/* compiled from: r8-map-id-9a3bd5816f49de565e4b1b1e12a9f081c139b58e946e6e3e4ea0fe81ad4e3139 */
/* loaded from: D:\Miha\Projects\reverse\tiktokyou\build\extract\TikTok_You-5.2_47.9.3\apk\assets\tty\bundled\classes.dex */
public final class a0 implements Runnable {
    @Override
    public final void run() {
        try {
            Object obj;
            try {
                obj = ResultCompat.constructor(Main.getApplicationContext());
            } catch (Throwable th) {
                obj = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            if (ResultCompat.isFailure(obj)) {
                obj = null;
            }
            Context context = (Context) obj;
            if (context == null) {
                return;
            }
            b0.a.getClass();
            if (ac.b == null) {
                ac.a(context.getApplicationContext());
            }
            ac.a.getClass();
            if (!ac.e().t) {
                b0.a(context);
                b0.c.set(false);
                b0.b.removeCallbacks(b0.g);
                return;
            }
            b0.a(context, "heartbeat");
            b0.b(context);
        } catch (Throwable th2) {
            g7.a(6, g7.a("Heartbeat failed", new Object[0]), th2);
        } finally {
            if (b0.c.get()) {
                b0.b.postDelayed(this, 300000L);
            }
        }
    }
}
