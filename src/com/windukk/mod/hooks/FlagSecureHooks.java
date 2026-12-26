package com.windukk.mod.hooks;

import Z.ve;
import com.windukk.hook.HookMethod;

public class FlagSecureHooks extends HookMethod {
    public void afterHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        if (ve.a()) {
            hookMethodParam.setResult(0);
        }
    }
}
