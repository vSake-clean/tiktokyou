package Z;

import com.bytedance.lobby.google.GoogleAuth;
import com.ss.android.ugc.aweme.account.login.authorize.AuthorizeActivity;
import com.ss.android.ugc.aweme.account.login.googleonetap.GoogleOneTapService;
import com.ss.android.ugc.aweme.account.login.passkey.CredentialManagerService;
import com.windukk.hook.HookBridge;
import com.windukk.hook.ReplaceMethod;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

/**
 * Google login. Play services refuse this app ("not registered to use OAuth2.0", they compare the
 * APK signature), so every path through them is reported as unavailable. TikTok then falls back to
 * its own GoogleWebAuth, which signs in inside a browser tab and does not look at the signature.
 */
public abstract class y {
    private interface Target {
        Method find() throws Exception;
    }

    public static void a() {
        off("GoogleAuth", () -> GoogleAuth.class.getMethod("isAvailable"));
        off("GoogleOneTap", () -> h9.a.a(GoogleOneTapService.class, String.class, WeakReference.class));
        // SakeTok: "does this phone support Credential Manager" - the third path, missed upstream
        off("CredentialManager", () -> CredentialManagerService.class.getMethod("LJJIJIL"));
        try {
            HookBridge.deoptimizeMethod(AuthorizeActivity.class.getDeclaredMethod("onCreate", android.os.Bundle.class));
        } catch (Throwable th) {
            g7.a(5, "Google login: cannot deoptimize AuthorizeActivity", th);
        }
    }

    private static void off(String name, Target target) {
        try {
            HookBridge.hookMethod(target.find(), ReplaceMethod.returnConstant(Boolean.FALSE));
        } catch (Throwable th) {
            g7.a(6, "Google login: cannot switch off " + name, th);
        }
    }
}
