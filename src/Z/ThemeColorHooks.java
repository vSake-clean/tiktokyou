package Z;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import com.windukk.hook.HookBridge;
import com.windukk.hook.HookMethod;
import com.windukk.mod.hooks.SimpleModeHooks;

/**
 * The parts of the app colour (Z.zh) that depend on TikTok's own classes.
 *
 * TikTok 48 reads most of its colours straight out of the theme: X.04Ct.LIZJ resolves an attribute and takes the
 * number from the TypedValue, so none of the getColor hooks see it. The androidx helpers the mod used to hook by name
 * are renamed (DrawableCompat is X.00h4, ContextCompat X.00Yg); ImageViewCompat, ResourcesCompat and
 * ContextCompat.getColor were folded into the platform calls Z.zh hooks anyway.
 */
final class ThemeColorHooks {
    private ThemeColorHooks() {
    }

    static void install() {
        hook("theme attributes", () -> HookBridge.hookMethod(
                Resources.Theme.class.getMethod("resolveAttribute", int.class, TypedValue.class, boolean.class),
                new AttributeHook()));
        hook("theme colours", () -> HookBridge.hookMethod(
                Class.forName("X.04Ct").getMethod("LIZJ", int.class, Context.class), new ColorHook()));
        hook("colour lists", () -> HookBridge.hookMethod(
                Class.forName("X.00Yg").getMethod("LIZIZ", int.class, Context.class), new nh()));
        hook("drawable tint", () -> {
            Class<?> compat = Class.forName("X.00h4");
            HookBridge.hookMethod(compat.getMethod("LIZ", Drawable.class, int.class), new dh());
            HookBridge.hookMethod(compat.getMethod("LIZIZ", Drawable.class, ColorStateList.class), new SimpleModeHooks());
        });
    }

    interface Hook {
        void run() throws Throwable;
    }

    /** One that fails must not take the others with it. */
    private static void hook(String what, Hook hook) {
        try {
            hook.run();
        } catch (Throwable th) {
            g7.a(6, "App colour: cannot hook " + what, th);
        }
    }

    /**
     * Logs once that a hook really runs, and whether the app colour is on. As an error on purpose: once started,
     * TikTok drops every info line of its process, so an "I" here never reaches logcat.
     */
    private static void seen(boolean[] seen, String what) {
        if (!seen[0]) {
            seen[0] = true;
            android.util.Log.e("TTU_AppColour", "not an error: first " + what + ", app colour " + (on() ? "on" : "off"));
        }
    }

    private static boolean on() {
        return ac.a() != null && ac.a().g();
    }

    static final class AttributeHook extends HookMethod {
        final boolean[] seen = new boolean[1];

        @Override
        public void afterHookedMethod(HookMethod.HookMethodParam p) {
            TypedValue v = (TypedValue) p.args[1];
            if (v == null || v.type < TypedValue.TYPE_FIRST_COLOR_INT || v.type > TypedValue.TYPE_LAST_COLOR_INT
                    || !Boolean.TRUE.equals(p.getResult())) {
                return;
            }
            seen(seen, "theme attribute");
            if (on()) {
                v.data = zh.a(v.data);
            }
        }
    }

    static final class ColorHook extends HookMethod {
        final boolean[] seen = new boolean[1];

        @Override
        public void afterHookedMethod(HookMethod.HookMethodParam p) {
            Object color = p.getResult();
            if (!(color instanceof Integer)) {
                return;
            }
            seen(seen, "theme colour");
            if (on()) {
                int before = ((Integer) color).intValue();
                int after = zh.a(before);
                if (after != before) {
                    p.setResult(Integer.valueOf(after));
                }
            }
        }
    }
}
