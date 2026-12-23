package Z;

import android.os.SystemClock;
import com.windukk.hook.HookBridge;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import ni.shikatu.kotlin.Lazy;
import ni.shikatu.kotlin.LazyKt;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.jvm.functions.Function0;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

public abstract class fr {
    public static final ConcurrentHashMap a = new ConcurrentHashMap();
    public static final ScheduledExecutorService b = Executors.newSingleThreadScheduledExecutor();
    public static final Lazy c = LazyKt.lazy(new Function0() {
        public final Object invoke() {
            try {
                return fr.b();
            } catch (ReflectiveOperationException sneaky) {
                throw SneakyThrow.sneakyThrow(sneaky);
            }
        }
    });

    public static void a() throws ReflectiveOperationException {
        Class a2 = com.windukk.mod.w0.l.a();
        String decrypt = "setContentReadIndex";
        Class cls = Long.TYPE;
        Method a3 = se.a(a2, decrypt, cls);
        Field a4 = se.a(a2, "readBadgeCount");
        v9 v9Var = com.windukk.mod.w0.s;
        Method a5 = v9Var.a(Class.forName(v9Var.a.b), cls, String.class);
        v9 v9Var2 = com.windukk.mod.w0.n;
        Method a6 = v9Var2.a(Class.forName(v9Var2.a.b), a2, com.windukk.mod.w0.m.a(), Boolean.TYPE);
        HookBridge.hookMethod(a6, new fr$before$1(a3, a4, a5));
    }

    public static final Method b() throws ReflectiveOperationException {
        v9 v9Var = com.windukk.mod.w0.k;
        return v9Var.a(Class.forName(v9Var.a.b), Long.TYPE, String.class);
    }

    public static final void b(String str, vr vrVar) {
        try {
            if (!Intrinsics.areEqual(str, sq.a())) {
                return;
            }
            Object d = sq.d();
            Object a2 = sq.a(d, vrVar);
            if (a2 == null) {
                return;
            }
            long a3 = sq.a(a2, "getContentReadIndex");
            long j = vrVar.f;
            long a4 = sq.a(a2, "getReadIndex");
            long j2 = vrVar.g;
            if (j <= 0 || j <= a4 || !(vrVar.c() || j2 <= 0 || j2 > a3)) {
                return;
            }
            e9 e9Var = com.windukk.mod.w0.e;
            Object obj2 = e9Var.a(Class.forName(e9Var.a.b)).get(d);
            v9 v9Var = com.windukk.mod.w0.f;
            Object invoke = v9Var.a(Class.forName(v9Var.a.b), new Class[0]).invoke(obj2, (Object[]) null);
            final dr drVar = new dr(vrVar.f, vrVar.a);
            final cr crVar = new cr(str, vrVar, a3, sq.a(a2, "getReadBadgeCount"));
            if (a.putIfAbsent(drVar, crVar) != null) {
                return;
            }
            try {
                ((Method) c.getValue()).invoke(invoke, Long.valueOf(vrVar.f), vrVar.a);
                b.schedule(new Runnable() {
                    @Override
                    public final void run() {
                        fr.a(drVar, crVar);
                    }
                }, 30L, TimeUnit.SECONDS);
            } catch (Throwable th) {
                a.remove(drVar, crVar);
                throw th;
            }
        } catch (Throwable th) {
            g7.a(6, g7.a("DM feed mark read failed", new Object[0]), th);
        }
    }

    public static void a(final String str, final vr vrVar) {
        b.execute(new Runnable() {
            @Override
            public final void run() {
                fr.b(str, vrVar);
            }
        });
    }

    public static final void a(dr drVar, cr crVar) {
        a.remove(drVar, crVar);
    }

    public static boolean a(Object obj) {
        if (a.isEmpty()) {
            return false;
        }
        try {
            Object obj2 = se.a((Class) obj.getClass(), "conversation_id").get(obj);
            String str = obj2 instanceof String ? (String) obj2 : null;
            if (str == null) {
                return false;
            }
            Object obj3 = se.a((Class) obj.getClass(), "read_message_index").get(obj);
            if (!(obj3 instanceof Long)) {
                return false;
            }
            dr drVar = new dr(((Long) obj3).longValue(), str);
            cr crVar = (cr) a.get(drVar);
            if (crVar == null) {
                return false;
            }
            Object obj4 = se.a((Class) obj.getClass(), "server_message_id").get(obj);
            if (!(obj4 instanceof Long)) {
                return false;
            }
            long longValue = ((Long) obj4).longValue();
            Object obj5 = se.a((Class) obj.getClass(), "content_read_index").get(obj);
            long longValue2 = obj5 instanceof Long ? ((Long) obj5).longValue() : 0L;
            if (!crVar.f.get() || !Intrinsics.areEqual(crVar.a, sq.a()) || SystemClock.elapsedRealtime() - crVar.e >= 30000) {
                return false;
            }
            vr vrVar = crVar.b;
            return longValue == vrVar.b && longValue2 <= Math.max(crVar.c, vrVar.g) && a.remove(drVar, crVar);
        } catch (Throwable th) {
            return false;
        }
    }
}
