package Z;

import com.windukk.hook.HookMethod;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import ni.shikatu.kotlin.Metadata;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

@Metadata(d1 = {"\u0000\u0017\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000*\u0001\u0000\b\n\u0018\u00002\u00020\u0001J\u0010\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u0014¨\u0006\u0006¸\u0006\u0000"}, d2 = {"ni/shikatu/extensions/HookUtilsKt$before$1", "Lcom/windukk/hook/HookMethod;", "beforeHookedMethod", "", "param", "Lcom/windukk/hook/HookMethod$HookMethodParam;", "ttmod:mod_release"}, k = 1, mv = {2, 4, 0}, xi = 48)

public final class fr$before$1 extends HookMethod {
    final  Method a;
    final  Field b;
    final  Method c;

    public fr$before$1(Method method, Field field, Method method2) {
        this.a = method;
        this.b = field;
        this.c = method2;
    }

    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        try {
            if (!Intrinsics.areEqual(hookMethodParam.args[2], Boolean.TRUE) || fr.a.isEmpty()) {
                return;
            }
            Object result;
            try {
                Result.Companion companion = Result.Companion;
                Object conversation = hookMethodParam.args[0];
                if (conversation == null) {
                    return;
                }
                Object idValue = se.b(conversation, "getConversationId");
                String conversationId = idValue instanceof String ? (String) idValue : null;
                if (conversationId == null) {
                    return;
                }
                long readIndex = sq.a(conversation, "getReadIndex");
                cr pending = (cr) fr.a.get(new dr(readIndex, conversationId));
                if (pending == null || !Intrinsics.areEqual(pending.a, sq.a()) || !pending.f.compareAndSet(false, true)) {
                    return;
                }
                this.a.invoke(conversation, Long.valueOf(Math.max(pending.c, pending.b.g)));
                this.b.setInt(conversation, (int) pending.d);
                v9 step = com.windukk.mod.w0.o;
                Object target = step.a(Class.forName(step.a.b), new Class[0]).invoke(hookMethodParam.args[1], (Object[]) null);
                step = com.windukk.mod.w0.p;
                target = step.a(Class.forName(step.a.b), new Class[0]).invoke(target, (Object[]) null);
                step = com.windukk.mod.w0.q;
                target = step.a(Class.forName(step.a.b), new Class[0]).invoke(target, (Object[]) null);
                step = com.windukk.mod.w0.r;
                target = step.a(Class.forName(step.a.b), new Class[0]).invoke(target, (Object[]) null);
                long unread = ((Long) this.c.invoke(target, Long.valueOf(readIndex), conversationId)).longValue();
                long count = pending.d;
                long badge = sq.a(conversation, "getBadgeCount");
                if (unread >= 0) {
                    count = Math.max(count, badge - unread);
                }
                this.b.setInt(conversation, (int) count);
                result = ResultCompat.constructor(Unit.INSTANCE);
            } catch (Throwable th) {
                Result.Companion companion2 = Result.Companion;
                result = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            Throwable failure = ResultCompat.exceptionOrNull(result);
            if (failure != null) {
                g7.a(6, g7.a("DM read counters failed", new Object[0]), failure);
            }
        } catch (Throwable th) {
            g7.a(6, g7.a("Unhandled hook exception on " + hookMethodParam.method.getName(), new Object[0]), th);
        }
    }
}
