package Z;

import java.util.concurrent.TimeUnit;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.collections.SetsKt;
import ni.shikatu.kotlin.coroutines.Continuation;
import ni.shikatu.kotlin.jvm.functions.Function0;
import ni.shikatu.kotlin.jvm.functions.Function1;
import ni.shikatu.kotlin.jvm.functions.Function2;
import ni.shikatu.kotlin.sequences.SequencesKt;

public abstract class tr {
    public static final Unit a(long j, final Function0 function0) {
        ur.r.schedule(new Runnable() {
            @Override
            public final void run() {
                tr.b(function0);
            }
        }, j, TimeUnit.MILLISECONDS);
        return Unit.INSTANCE;
    }

    public static final void b(Function0 function0) {
        function0.invoke();
    }

    public static final boolean c(Function0 function0) {
        Object result;
        try {
            Result.Companion companion = Result.Companion;
            boolean loaded = false;
            String uid = sq.a();
            if (uid != null) {
                as page = new ft(uid, SequencesKt.sequence(new at(CollectionsKt.emptyList(), uid, (Continuation) null)), SetsKt.emptySet(), ur.s).a(function0);
                loaded = page != null && page.a != null && !page.a.isEmpty();
            }
            result = ResultCompat.constructor(Boolean.valueOf(loaded));
        } catch (Throwable th) {
            Result.Companion companion2 = Result.Companion;
            result = ResultCompat.constructor(ResultKt.createFailure(th));
        }
        Throwable failure = ResultCompat.exceptionOrNull(result);
        if (failure != null) {
            g7.a(6, g7.a("DM startup preload failed", new Object[0]), failure);
        }
        return ((Boolean) (ResultCompat.isFailure(result) ? Boolean.FALSE : result)).booleanValue();
    }

    public static void a(final Function0 function0) {
        new tq(new Function2() {
            public final Object invoke(Object obj, Object obj2) {
                return tr.a(((Long) obj).longValue(), (Function0) obj2);
            }
        }, function0, new Function0() {
            public final Object invoke() {
                return Boolean.valueOf(tr.c(function0));
            }
        }, new Function1() {
            public final Object invoke(Object obj) {
                return tr.a(((Boolean) obj).booleanValue());
            }
        }).a(0);
    }

    public static final Unit a(boolean z) {
        return Unit.INSTANCE;
    }
}
