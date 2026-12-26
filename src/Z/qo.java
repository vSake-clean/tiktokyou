package Z;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.Video;
import com.windukk.mod.Main;
import com.windukk.stable.RemoteConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.function.BooleanSupplier;

public abstract class qo {
    public static volatile long h;
    public static long i;
    public static volatile boolean k;
    public static Future n;
    public static yo r;
    public static po u;
    public static final Handler a = new Handler(Looper.getMainLooper());
    public static final ExecutorService b = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public final Thread newThread(Runnable runnable) {
            return qo.a(runnable);
        }
    });
    public static final Map c = Collections.synchronizedMap(new no(16));
    public static final Map d = Collections.synchronizedMap(new no(16));
    public static final Map e = Collections.synchronizedMap(new no(2));
    public static volatile String f = "";
    public static volatile String g = "";
    public static s2 j = new s2();
    public static String l = "";
    public static long m = -1;
    public static final Runnable o = new Runnable() {
        @Override
        public final void run() {
            qo.b();
        }
    };
    public static final Object p = new Object();
    public static long q = Long.MIN_VALUE;
    public static String[] s = new String[0];
    public static String[] t = new String[0];

    public static  Thread a(Runnable runnable) {
        Thread thread = new Thread(runnable, "ttmod-audio-skip");
        thread.setDaemon(true);
        return thread;
    }

    public static synchronized void b() {
        synchronized (qo.class) {
            final String str = f;
            if (a() && !str.isEmpty() && !str.equals(g)) {
                Future future = n;
                if (future != null) {
                    future.cancel(true);
                }
                n = b.submit(new Runnable() {
                    @Override
                    public final void run() {
                        qo.c(str);
                    }
                });
            }
        }
    }

    public static void c(final String str) {
        try {
            long version = so.b + (ns.c << 32);
            List local = so.a();
            List remote = ns.b().getBoolean("remote_enabled", true) ? ns.a() : Collections.EMPTY_LIST;
            ArrayList spans = new ArrayList();
            if (!local.isEmpty() || !remote.isEmpty()) {
                to fingerprint = (to) e.get(str);
                boolean needed = !remote.isEmpty();
                for (Object item : local) {
                    if (!str.equals(((ro) item).c)) {
                        needed = true;
                    }
                }
                if (needed && fingerprint == null) {
                    Video video = (Video) c.get(str);
                    if (video == null) {
                        Object service = com.windukk.mod.e.b.a(com.windukk.mod.e.a.a(), new Class[0]).invoke(null, (Object[]) null);
                        Aweme aweme = service != null ? (Aweme) com.windukk.mod.e.c.a(service.getClass(), new Class[]{String.class}).invoke(service, str) : null;
                        video = aweme != null ? aweme.getVideo() : null;
                    }
                    if (video == null) {
                        if (!Thread.currentThread().isInterrupted() && str.equals(f)) {
                            k = true;
                        }
                        return;
                    }
                    if (video.getDuration() > 600000) {
                        d.put(str, new oo(version, spans));
                        return;
                    }
                    short[] samples = wo.a(video, new BooleanSupplier() {
                        @Override
                        public final boolean getAsBoolean() {
                            return qo.b(str);
                        }
                    });
                    fingerprint = uo.a(samples, 0, samples.length);
                    e.put(str, fingerprint);
                }
                for (Object item : local) {
                    ro banner = (ro) item;
                    if (str.equals(banner.c)) {
                        spans.add(new po(banner.d, banner.d + banner.g.b, banner.a));
                    }
                }
                if (fingerprint != null) {
                    yo matcher;
                    synchronized (p) {
                        matcher = a(version, local, remote);
                    }
                    String[] ids = s;
                    String[] sources = t;
                    if (Thread.currentThread().isInterrupted() || !str.equals(f)) {
                        throw new CancellationException();
                    }
                    for (Object item : matcher.a(fingerprint)) {
                        xo match = (xo) item;
                        if (!str.equals(sources[match.a])) {
                            spans.add(new po(match.b, match.c, ids[match.a]));
                        }
                    }
                }
            }
            if (Thread.currentThread().isInterrupted() || !str.equals(f)) {
                return;
            }
            spans.sort(new Comparator() {
                @Override
                public final int compare(Object obj, Object obj2) {
                    return Long.compare(((po) obj).a, ((po) obj2).a);
                }
            });
            ArrayList merged = new ArrayList();
            for (Object item : spans) {
                po span = (po) item;
                po previous = merged.isEmpty() ? null : (po) merged.get(merged.size() - 1);
                if (previous != null && span.a <= previous.b) {
                    previous.b = Math.max(previous.b, span.b);
                    previous.c.addAll(span.c);
                } else {
                    merged.add(span.a());
                }
            }
            d.put(str, new oo(version, merged));
        } catch (CancellationException e2) {
        } catch (Throwable th) {
            if (!Thread.currentThread().isInterrupted()) {
                g7.a(6, g7.a("Audio banner scan failed aid=%s", new Object[]{str}), th);
            }
        }
    }

    public static long d(String str) {
        long j2 = str.equals(f) ? h : 0L;
        try {
            Object invoke = com.windukk.mod.t.b.a(com.windukk.mod.t.a.a(), new Class[0]).invoke(null, null);
            if (invoke != null && str.equals(com.windukk.mod.t.f.a(invoke.getClass(), new Class[0]).invoke(invoke, null))) {
                j2 = ((Number) com.windukk.mod.t.e.a(invoke.getClass(), new Class[0]).invoke(invoke, null)).longValue();
                if (Boolean.TRUE.equals(com.windukk.mod.t.g.a(invoke.getClass(), new Class[0]).invoke(invoke, null))) {
                    com.windukk.mod.t.h.a(invoke.getClass(), new Class[0]).invoke(invoke, null);
                }
                return j2;
            }
            return j2;
        } catch (Throwable th) {
            String decrypt = "Audio banner editor pause failed";
            Object obj = g7.a;
            g7.a(6, String.valueOf(decrypt), th);
            return j2;
        }
    }

    public static boolean a() {
        if (RemoteConfig.isFeatureEnabled("audio_banner_skip")) {
            if (Main.getApplicationContext().getSharedPreferences("audio_banners", 0).getBoolean("enabled", false)) {
                return true;
            }
            if (ac.a() != null && ac.e().d) {
                return true;
            }
        }
        return false;
    }

    public static  boolean b(String str) {
        return (str.equals(f) && a() && !str.equals(g)) ? false : true;
    }

    public static synchronized void b(String str, po poVar, long j2, long j3) {
        synchronized (qo.class) {
            if (u == poVar) {
                u = null;
                if (str.equals(f) && !str.equals(g) && a() && j3 == so.b + (ns.c << 32)) {
                    try {
                        Object invoke = com.windukk.mod.t.b.a(com.windukk.mod.t.a.a(), new Class[0]).invoke(null, null);
                        if (invoke != null && str.equals(com.windukk.mod.t.f.a(invoke.getClass(), new Class[0]).invoke(invoke, null))) {
                            long longValue = ((Number) com.windukk.mod.t.d.a(invoke.getClass(), new Class[0]).invoke(invoke, null)).longValue();
                            long longValue2 = ((Number) com.windukk.mod.t.e.a(invoke.getClass(), new Class[0]).invoke(invoke, null)).longValue();
                            if (longValue > 0 && Math.abs(longValue - j2) <= 1000 && j.a(poVar.a, poVar.b, longValue2)) {
                                com.windukk.mod.t.c.a(invoke.getClass(), Float.TYPE).invoke(invoke, Float.valueOf(Math.min(100.0f, (((float) poVar.b) * 100.0f) / ((float) longValue))));
                                s2 s2Var = j;
                                long j4 = poVar.a;
                                long j5 = poVar.b;
                                s2Var.a = j4;
                                s2Var.b = j5;
                                final LinkedHashSet linkedHashSet = new LinkedHashSet(poVar.c);
                                final long currentTimeMillis = System.currentTimeMillis();
                                b.execute(new Runnable() {
                                    @Override
                                    public final void run() {
                                        qo.a(linkedHashSet, currentTimeMillis);
                                    }
                                });
                                kt ktVar = kt.l;
                                jt.b(str);
                            }
                        }
                    } catch (Throwable th) {
                        String decrypt = "Audio banner seek failed";
                        Object obj = g7.a;
                        g7.a(6, String.valueOf(decrypt), th);
                    }
                }
            }
        }
    }

    public static synchronized void a(long position, final long duration, final String str) {
        if (str == null || str.isEmpty() || duration <= 0) {
            return;
        }
        if (!str.equals(f)) {
            Future future = n;
            if (future != null) {
                future.cancel(true);
            }
            a.removeCallbacks(o);
            f = str;
            l = "";
            j = new s2();
            u = null;
        }
        s2 s2Var = j;
        long last = s2Var.c;
        boolean restarted = last >= duration - 1500 && position + 1500 < last && position < 1000;
        if (restarted || position < s2Var.a - 500) {
            s2Var.a = -1L;
        }
        s2Var.c = position;
        h = position;
        if (!a() || str.equals(g)) {
            return;
        }
        final long version = so.b + (ns.c << 32);
        oo plan = (oo) d.get(str);
        if (plan != null && plan.a == version) {
            if (u != null) {
                return;
            }
            for (Object item : plan.b) {
                final po poVar = (po) item;
                if (j.a(poVar.a, poVar.b, position)) {
                    u = poVar;
                    a.post(new Runnable() {
                        @Override
                        public final void run() {
                            qo.b(str, poVar, duration, version);
                        }
                    });
                    return;
                }
            }
            return;
        }
        long now = SystemClock.elapsedRealtime();
        boolean changed = !str.equals(l) || m != version;
        boolean retry = false;
        Future running = n;
        if (running != null && running.isDone()) {
            if (k) {
                retry = c.containsKey(str) || now - i >= 1000;
            } else {
                retry = now - i >= 30000;
            }
        }
        if (!changed && !retry) {
            return;
        }
        l = str;
        m = version;
        i = now;
        k = false;
        a.removeCallbacks(o);
        a.postDelayed(o, changed ? 450L : 0L);
    }

    public static yo a(long j2, List list, List list2) {
        yo yoVar = r;
        if (yoVar != null && q == j2) {
            return yoVar;
        }
        ArrayList arrayList = new ArrayList(list2.size() + list.size());
        int size = list2.size() + list.size();
        String[] strArr = new String[size];
        String[] strArr2 = new String[size];
        Iterator it = list.iterator();
        while (it.hasNext()) {
            ro roVar = (ro) it.next();
            strArr[arrayList.size()] = roVar.a;
            strArr2[arrayList.size()] = roVar.c;
            arrayList.add(roVar.g);
        }
        Iterator it2 = list2.iterator();
        while (it2.hasNext()) {
            ms msVar = (ms) it2.next();
            strArr[arrayList.size()] = "remote:" + msVar.a;
            arrayList.add(msVar.b);
        }
        r = yo.a(arrayList);
        s = strArr;
        t = strArr2;
        q = j2;
        list.size();
        list2.size();
        for (to toVar : r.a) {
        }
        return r;
    }

    public static void a(String str) {
        Future future;
        g = str;
        synchronized (qo.class) {
            if (!str.isEmpty() && (future = n) != null) {
                future.cancel(true);
            }
            l = "";
        }
    }

    public static void a(Set set, long j2) {
        synchronized (so.class) {
            if (set != null) {
                if (!set.isEmpty() && j2 > 0) {
                    try {
                        HashSet hashSet = new HashSet(set);
                        List<ro> a2 = so.a();
                        ArrayList arrayList = new ArrayList(a2.size());
                        boolean z = false;
                        for (ro roVar : a2) {
                            if (hashSet.contains(roVar.a)) {
                                arrayList.add(new ro(roVar.a, roVar.b, roVar.c, roVar.d, j2, roVar.g));
                                z = true;
                            } else {
                                arrayList.add(roVar);
                            }
                        }
                        if (z) {
                            so.a(arrayList, false);
                        }
                    } catch (Throwable th) {
                        String decrypt = "Audio banner trigger timestamp update failed";
                        Object obj = g7.a;
                        g7.a(6, String.valueOf(decrypt), th);
                    }
                }
            }
        }
    }
}
