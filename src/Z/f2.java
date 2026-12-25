package Z;

import com.windukk.hook.HookMethod;

import android.content.Context;
import com.ss.android.ugc.profile.business.ur.platform.business.BioUserWebSiteComponent;
import com.windukk.mod.Main;
import java.util.concurrent.ConcurrentHashMap;
/* compiled from: r8-map-id-9a3bd5816f49de565e4b1b1e12a9f081c139b58e946e6e3e4ea0fe81ad4e3139 */
/* loaded from: D:\Miha\Projects\reverse\tiktokyou\build\extract\TikTok_You-5.2_47.9.3\apk\assets\tty\bundled\classes.dex */
class f2 extends HookMethod {

    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        BioUserWebSiteComponent component = (BioUserWebSiteComponent) hookMethodParam.thisObject;
        Context context;
        try {
            Object value = se.a(component.getClass(), "getContext", new Class[0]).invoke(component, (Object[]) null);
            context = value instanceof Context ? (Context) value : Main.getApplicationContext();
        } catch (Throwable th) {
            context = Main.getApplicationContext();
        }
        String url = null;
        try {
            Object user = t7.b.a(component.getClass()).get(component);
            if (user != null) {
                Object bioUrl = se.a(user.getClass(), "getBioUrl", new Class[0]).invoke(user, (Object[]) null);
                if (bioUrl instanceof String && h2.a((String) bioUrl, false) != null) {
                    url = (String) bioUrl;
                } else {
                    Object secureUrl = se.a(user.getClass(), "getBioSecureUrl", new Class[0]).invoke(user, (Object[]) null);
                    if (secureUrl instanceof String) {
                        url = (String) secureUrl;
                    }
                }
            }
        } catch (Throwable th) {
            g7.a(6, "Failed to resolve profile bio url", th);
        }
        if (h2.a(context, url, false)) {
            hookMethodParam.setResult((Object) null);
        }
    }
}
