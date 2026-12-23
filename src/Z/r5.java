package Z;

import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.windukk.hook.HookMethod;
import com.windukk.mod.hooks.FontHooks;
import java.util.Map;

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
