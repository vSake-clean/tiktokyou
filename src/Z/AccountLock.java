package Z;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.windukk.hook.HookBridge;
import com.windukk.hook.HookMethod;
import com.windukk.mod.Main;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.function.Predicate;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * SakeTok: an optional password for changing the TikTok account (the last card of the settings home, off by default).
 *
 * Every way to another account ends in one of three host methods: X.14Dw.LIZLLL (switch: the account list, the double
 * tap on the profile tab, notifications, login approval), X.15KS.LIZ ("Add account") and BaseLoginService.logout. Only
 * a logout the user asked for ("user_logout") is stopped: an expired session has to be able to end.
 *
 * Only a salted PBKDF2 hash is kept, in a preference file of its own, so neither "Reset settings" nor Z.Backup touch it.
 */
public final class AccountLock {
    static final String PREFS = "saketok_account_lock";
    static final int MIN_LENGTH = 4;
    static final int MAX_LENGTH = 64;
    static final int ROUNDS = 100000;
    static final int TRIES = 5;
    static final long WAIT = 30000;
    /** Any positive code: TikTok then shows the text that comes with it instead of "no network". */
    static final Integer CANCELED = 1;

    private static fc open;

    private AccountLock() {
    }

    // ---- the password ----

    static SharedPreferences prefs() {
        return Main.getApplicationContext().getSharedPreferences(PREFS, 0);
    }

    static boolean on() {
        return prefs().contains("hash");
    }

    static String hash(String password, String salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt.getBytes(StandardCharsets.UTF_8), ROUNDS, 160);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return new BigInteger(1, key).toString(16);
        } finally {
            spec.clearPassword();
        }
    }

    static void save(SharedPreferences p, String password) throws Exception {
        byte[] random = new byte[16];
        new SecureRandom().nextBytes(random);
        String salt = new BigInteger(1, random).toString(16);
        p.edit().clear().putString("salt", salt).putString("hash", hash(password, salt)).commit();
    }

    /** Milliseconds until the next try, after too many wrong ones. */
    static long waiting(SharedPreferences p, long now) {
        long left = p.getLong("until", 0) - now;
        // more than WAIT: the clock was turned back
        return left <= 0 ? 0 : Math.min(left, WAIT);
    }

    static boolean check(SharedPreferences p, String typed, long now) throws Exception {
        if (waiting(p, now) > 0) {
            return false;
        }
        byte[] right = p.getString("hash", "").getBytes(StandardCharsets.UTF_8);
        if (MessageDigest.isEqual(right, hash(typed, p.getString("salt", "")).getBytes(StandardCharsets.UTF_8))) {
            p.edit().remove("tries").remove("until").commit();
            return true;
        }
        int tries = p.getInt("tries", 0) + 1;
        if (tries >= TRIES) {
            p.edit().remove("tries").putLong("until", now + WAIT).commit();
        } else {
            p.edit().putInt("tries", tries).commit();
        }
        return false;
    }

    // ---- the hooks ----

    interface Hook {
        void run() throws Exception;
    }

    interface Canceled {
        void run(Object[] args) throws Exception;
    }

    public static void install() {
        hook("switch account", () -> {
            Class<?> result = load("X.14E6");
            final Method failed = result.getMethod("LIZ", Integer.class, String.class);
            Method change = load("X.14Dw").getDeclaredMethod("LIZLLL",
                    load("com.ss.android.ugc.aweme.user.SignificantUserInfo"), Bundle.class, result);
            guard(change, args -> true, args -> {
                if (args[2] != null) {
                    failed.invoke(args[2], CANCELED, k7.a("account_lock_canceled"));
                }
            });
        });
        hook("add account", () -> {
            Class<?> result = load("X.0PVh");
            final Method canceled = result.getMethod("LIZIZ");
            Method add = load("X.15KS").getDeclaredMethod("LIZ", load("X.02LM"), String.class, String.class,
                    Bundle.class, result);
            guard(add, args -> true, args -> {
                if (args[4] != null) {
                    canceled.invoke(args[4]);
                }
            });
        });
        hook("log out", () -> {
            Method logout = load("com.ss.android.ugc.aweme.services.BaseLoginService").getDeclaredMethod("logout",
                    String.class, String.class, Bundle.class, load("X.14FC"));
            guard(logout, args -> "user_logout".equals(args[1]), args -> { });
        });
        // compiled code of these two could have the switch built in, past the hook
        hook("callers of switch account", () -> {
            for (String name : new String[]{"com.ss.android.ugc.aweme.services.LoginService:switchAccount",
                    "com.ss.android.ugc.aweme.account.switchaccount.ProfileTabDoubleClickHandlerImpl:LIZIZ"}) {
                String[] caller = name.split(":");
                for (Method m : load(caller[0]).getDeclaredMethods()) {
                    if (m.getName().equals(caller[1])) {
                        HookBridge.deoptimizeMethod(m);
                    }
                }
            }
        });
    }

    private static Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(name, true, AccountLock.class.getClassLoader());
    }

    private static void hook(String what, Hook hook) {
        try {
            hook.run();
        } catch (Throwable th) {
            g7.a(6, "Account password: cannot hook " + what, th);
        }
    }

    /** Asks for the password before the method runs; it runs only after the right one. */
    private static void guard(final Method method, final Predicate<Object[]> when, final Canceled canceled) {
        HookBridge.hookMethod(method, new HookMethod() {
            @Override
            public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                if (!on() || !when.test(p.args)) {
                    return;
                }
                final Object self = p.thisObject;
                final Object[] args = p.args.clone();
                p.setResult(null);
                new Handler(Looper.getMainLooper()).post(() -> ask((Activity) f3.f.get(), k7.a("account_lock_ask_text"), () -> {
                    try {
                        HookBridge.invokeOriginalMethod(method, self, args);
                    } catch (InvocationTargetException e) {
                        g7.a(6, "Account password: " + method.getName() + " failed", e.getCause());
                    } catch (Throwable th) {
                        g7.a(6, "Account password: cannot go on with " + method.getName(), th);
                    }
                }, () -> {
                    try {
                        canceled.run(args);
                    } catch (Throwable th) {
                        g7.a(6, "Account password: cannot cancel " + method.getName(), th);
                    }
                }, null));
            }
        });
    }

    // ---- the sheets ----

    static ec field(fc s, String hint) {
        ec field = new ec(s);
        field.b.setHint(hint);
        field.b.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_LENGTH)});
        field.b.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        // the password input type brings its own font
        field.b.setTypeface(fc.f());
        field.b.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        return field;
    }

    static void error(ec field, String text) {
        field.e.setText(text);
        field.e.setVisibility(View.VISIBLE);
    }

    /** Exactly one of the two runs, always once the sheet is gone. */
    static void ask(final Activity a, String text, final Runnable right, final Runnable canceled,
                    final Runnable changed) {
        // no screen to ask on, or the question is already on it: nothing happens without the password
        if (a == null || a.isFinishing() || a.isDestroyed()
                || (open != null && open.b.isShowing() && !open.a.isDestroyed())) {
            canceled.run();
            return;
        }
        final fc s = new fc(a).b((CharSequence) k7.a("account_lock_ask")).a((CharSequence) text);
        s.w = true;
        final boolean[] done = new boolean[1];
        s.x = () -> {
            if (!done[0]) {
                canceled.run();
            }
        };
        final ec field = field(s, k7.a("account_lock_password"));
        s.a().addView(field.b());
        final TextView go = s.a(k7.a("account_lock_unlock"), (Runnable) null);
        go.setOnClickListener(v -> {
            long wait = waiting(prefs(), System.currentTimeMillis());
            if (wait > 0) {
                error(field, String.format(k7.a("account_lock_wait"), (wait + 999) / 1000));
                return;
            }
            final String typed = field.b.getText().toString();
            if (typed.isEmpty()) {
                return;
            }
            fc.a(go, false);
            StickerPacks.worker.execute(() -> {
                boolean ok = false;
                try {
                    ok = check(prefs(), typed, System.currentTimeMillis());
                } catch (Throwable th) {
                    g7.a(6, "Account password: cannot check it", th);
                }
                final boolean good = ok;
                Backup.ui(a, () -> {
                    fc.a(go, true);
                    if (!good) {
                        field.b.setText("");
                        error(field, k7.a("account_lock_wrong"));
                    } else if (s.b.isShowing()) {
                        done[0] = true;
                        s.c(right);
                    }
                });
            });
        });
        onDone(field, go);
        if (Build.VERSION.SDK_INT >= 29 && a.getSystemService(KeyguardManager.class).isDeviceSecure()) {
            s.d(k7.a("account_lock_forgot"), () -> PhoneLock.ask(a, () -> {
                prefs().edit().clear().commit();
                StickerPackUi.toast(a, k7.a("account_lock_removed"));
                if (changed != null) {
                    changed.run();
                }
            }));
        }
        s.d(k7.a("filter_cancel"), null);
        s.B.add((Runnable) () -> field.a());
        open = s;
        if (!s.g()) {
            done[0] = true;
            canceled.run();
        }
    }

    private static void onDone(ec field, View button) {
        field.b.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE && button.isEnabled()) {
                button.performClick();
            }
            return true;
        });
    }

    /** The phone's own screen lock, for a forgotten password. A class of its own: Android 10 and newer only. */
    static final class PhoneLock {
        static void ask(Activity a, final Runnable unlocked) {
            try {
                BiometricPrompt.Builder prompt = new BiometricPrompt.Builder(a).setTitle(k7.a("account_lock"))
                        .setDescription(k7.a("account_lock_forgot_text"));
                if (Build.VERSION.SDK_INT >= 30) {
                    prompt.setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL);
                } else {
                    prompt.setDeviceCredentialAllowed(true);
                }
                prompt.build().authenticate(new CancellationSignal(), a.getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                                unlocked.run();
                            }
                        });
            } catch (Throwable th) {
                g7.a(6, "Account password: cannot ask for the screen lock", th);
            }
        }
    }

    // ---- the settings card ----

    static View card(final Activity a, hi ui) {
        LinearLayout card = ui.c();
        card.setClipToOutline(true);
        final TextView state = new TextView((Context) a);
        final Runnable changed = () -> state.setText(k7.a(on() ? "account_lock_on" : "account_lock_off"));
        changed.run();
        card.addView(ui.a("ic_lock", k7.a("account_lock"), state, () -> {
            if (on()) {
                manage(a, changed);
            } else {
                create(a, changed);
            }
        }));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = hi.a(a, 8.0f);
        card.setLayoutParams(lp);
        return card;
    }

    static void manage(final Activity a, final Runnable changed) {
        fc s = new fc(a).b((CharSequence) k7.a("account_lock")).a((CharSequence) k7.a("account_lock_text"));
        s.d(k7.a("account_lock_change"),
                () -> ask(a, k7.a("account_lock_current"), () -> create(a, changed), () -> { }, changed));
        s.d(k7.a("account_lock_disable"), () -> ask(a, k7.a("account_lock_current"), () -> {
            prefs().edit().clear().commit();
            StickerPackUi.toast(a, k7.a("account_lock_removed"));
            changed.run();
        }, () -> { }, changed));
        s.d(k7.a("filter_cancel"), null);
        s.g();
    }

    static void create(final Activity a, final Runnable changed) {
        final fc s = new fc(a).b((CharSequence) k7.a("account_lock")).a((CharSequence) k7.a("account_lock_text"));
        s.w = true;
        final ec first = field(s, k7.a("account_lock_new"));
        final ec second = field(s, k7.a("account_lock_repeat"));
        LinearLayout fields = s.a();
        // the first one without its line for errors, both are shown under the second
        fields.addView(first.a);
        fields.addView(second.b());
        first.b.setImeOptions(EditorInfo.IME_ACTION_NEXT | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        final TextView save = s.a(k7.a("filter_save"), (Runnable) null);
        save.setOnClickListener(v -> {
            final String password = first.b.getText().toString();
            if (password.length() < MIN_LENGTH) {
                error(second, String.format(k7.a("account_lock_short"), MIN_LENGTH));
                return;
            }
            if (!password.equals(second.b.getText().toString())) {
                error(second, k7.a("account_lock_differs"));
                return;
            }
            fc.a(save, false);
            StickerPacks.worker.execute(() -> {
                try {
                    save(prefs(), password);
                    Backup.ui(a, () -> s.c(() -> {
                        StickerPackUi.toast(a, k7.a("account_lock_saved"));
                        changed.run();
                    }));
                } catch (Throwable th) {
                    g7.a(6, "Account password: cannot save it", th);
                    Backup.ui(a, () -> {
                        fc.a(save, true);
                        error(second, k7.a("account_lock_failed"));
                    });
                }
            });
        });
        onDone(second, save);
        s.d(k7.a("filter_cancel"), null);
        s.B.add((Runnable) () -> first.a());
        s.g();
    }
}
