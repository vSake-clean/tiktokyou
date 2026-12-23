package com.windukk.mod.hooks;

import Z.g7;
import android.view.View;
import com.windukk.hook.HookMethod;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import ni.shikatu.kotlin.Metadata;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

@Metadata(d1 = {"\u0000\u0017\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000*\u0001\u0000\b\n\u0018\u00002\u00020\u0001J\u0010\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u0014¨\u0006\u0006¸\u0006\u0000"}, d2 = {"ni/shikatu/extensions/HookUtilsKt$before$1", "Lcom/windukk/hook/HookMethod;", "beforeHookedMethod", "", "param", "Lcom/windukk/hook/HookMethod$HookMethodParam;", "ttmod:mod_release"}, k = 1, mv = {2, 4, 0}, xi = 48)

public final class DmFeedHooks$before$8 extends HookMethod {
    final  Field a;
    final  Field b;
    final  Method c;

    public DmFeedHooks$before$8(Field field, Field field2, Method method) {
        this.a = field;
        this.b = field2;
        this.c = method;
    }

    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        try {
            Object tab = this.a.get(hookMethodParam.args[1]);
            if (tab instanceof View && Intrinsics.areEqual(this.b.get(this.c.invoke(tab, (Object[]) null)), "FRIENDS_TAB") && DmFeedHooks.p()) {
                hookMethodParam.setResult((Object) null);
            }
        } catch (Throwable th) {
            g7.a(6, g7.a("Unhandled hook exception on " + hookMethodParam.method.getName(), new Object[0]), th);
        }
    }
}
