package Z;

import android.content.Context;
import android.os.Handler;
import com.windukk.mod.Main;
import java.util.concurrent.atomic.AtomicBoolean;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;

public final class a0 implements Runnable {
    @Override
    public final void run() {
        try {
            Context context;
            try {
                context = Main.getApplicationContext();
            } catch (Throwable th) {
                context = null;
            }
            if (context == null) {
                return;
            }
            b0.a.getClass();
            if (ac.b == null) {
                ac.a(context.getApplicationContext());
            }
            if (b0.c()) {
                b0.a(context, "heartbeat");
                b0.b(context);
            } else {
                b0.a(context);
                b0.c.set(false);
                b0.b.removeCallbacks(b0.g);
            }
        } catch (Throwable th2) {
            g7.a(6, g7.a("Heartbeat failed", new Object[0]), th2);
        } finally {
            if (b0.c.get()) {
                b0.b.postDelayed(this, 300000L);
            }
        }
    }
}
