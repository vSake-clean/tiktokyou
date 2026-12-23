package com.windukk.stable;

import a.g;
import a.i;
import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.windukk.hook.HookBridge;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;

public final class StableBootstrap {

    /* renamed from: a, reason: collision with root package name */
    public static boolean f49a;

    static {
    }

    public static void a(final i iVar, final g gVar) {
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public final void run() {
                StableBootstrap.b(iVar, gVar);
            }
        }, 10000L);
    }

    public static  void b(i iVar, g gVar) {
        try {
            iVar.a(gVar);
            Log.i("TTModBootstrap", "Dynamic module health confirmed (" + gVar.e + ")");
        } catch (IOException e) {
            Log.e("TTModBootstrap", "Cannot confirm dynamic module health", e);
        }
    }

    public static synchronized void start(Application application, Context context) {
        if (f49a) {
            return;
        }
        f49a = true;
        a.n.f23a = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        try {
            String process = NativeCrashGuard.a(application);
            NativeCrashGuard.d = process.equals(context.getPackageName());
            String name = process.replaceAll("[^A-Za-z0-9._-]", "_");
            File directory = new File(new File(context.getFilesDir(), "tty_crash"), "native");
            if (directory.isDirectory() || directory.mkdirs()) {
                NativeCrashGuard.f44c = new File(directory, "pending_" + name + ".txt");
                NativeCrashGuard.f43b = new File(directory, "startup_" + name);
                File javaReport = new File(directory, "java_" + name + ".txt");
                HashMap startup = NativeCrashGuard.f43b.isFile() ? NativeCrashGuard.c(NativeCrashGuard.f43b) : null;
                boolean hasJavaReport = javaReport.isFile();
                if (hasJavaReport) {
                    NativeCrashGuard.a(context, name, process, javaReport, startup, true);
                }
                if (NativeCrashGuard.f44c.isFile() || (!hasJavaReport && startup != null)) {
                    NativeCrashGuard.a(context, name, process, NativeCrashGuard.f44c, startup, false);
                }
                a.j.a(javaReport, (Runnable) null);
            }
        } catch (Throwable th) {
            Log.e("TTModCrashGuard", "Crash guard boot failed", th);
        }
        i store = new i(context);
        boolean started = false;
        g selection = null;
        try {
            selection = store.m();
            NativeCrashGuard.a(context, store, selection);
            HookBridge.disableHiddenApiRestrictions();
            ClassLoader classLoader = application.getClassLoader();
            a.l.a(context, classLoader, selection.f12b);
            File resources = selection.f13c != null ? new File(selection.f13c, "resources") : null;
            ResourceOverlay.f48a = resources != null && resources.isDirectory() ? resources : null;
            a(application, context, classLoader);
            started = true;
            if (selection.d) {
                a(store, selection);
            } else {
                store.a(selection);
            }
            Log.i("TTModBootstrap", "Dynamic module started from " + selection.f11a + " (" + selection.e + ")");
        } catch (Throwable th) {
            Throwable cause = th;
            if (th instanceof InvocationTargetException && th.getCause() != null) {
                cause = th.getCause();
            }
            Log.e("TTModBootstrap", "Dynamic module startup failed", cause);
            if (!started) {
                a.j.a(Thread.currentThread(), cause);
            }
            if (selection != null) {
                store.a(selection, cause);
            }
        }
        NativeCrashGuard.a(started);
    }

    public static void a(Application application, Context context, ClassLoader classLoader) throws ReflectiveOperationException {
        Class.forName("com.windukk.mod.Main", true, classLoader).getMethod("start", Application.class, Context.class).invoke(null, application, context);
    }
}
