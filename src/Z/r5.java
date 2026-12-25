package Z;

import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.windukk.hook.HookMethod;
import com.windukk.mod.hooks.FontHooks;
import java.util.Map;

/* compiled from: r8-map-id-9a3bd5816f49de565e4b1b1e12a9f081c139b58e946e6e3e4ea0fe81ad4e3139 */
/* loaded from: D:\Miha\Projects\reverse\tiktokyou\build\extract\TikTok_You-5.2_47.9.3\apk\assets\tty\bundled\classes.dex */
public class r5 extends HookMethod {
    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        Object[] args = hookMethodParam.args;
        Aweme aweme = args.length >= 2 && args[1] instanceof Aweme ? (Aweme) args[1] : null;
        Object self = hookMethodParam.thisObject;
        Boolean marked = self != null ? (Boolean) FontHooks.a.get(self) : null;
        if (aweme != null && m5.a(aweme, marked != null && marked.booleanValue())) {
            hookMethodParam.setResult((Object) null);
        }
    }
}
