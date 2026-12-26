package Z;

import java.util.List;
import java.util.Map;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.coroutines.Continuation;
import ni.shikatu.kotlin.coroutines.intrinsics.IntrinsicsKt;
import ni.shikatu.kotlin.coroutines.jvm.internal.RestrictedSuspendLambda;
import ni.shikatu.kotlin.coroutines.jvm.internal.SpillingKt;
import ni.shikatu.kotlin.jvm.functions.Function1;
import ni.shikatu.kotlin.jvm.functions.Function2;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.sequences.Sequence;
import ni.shikatu.kotlin.sequences.SequenceScope;
import ni.shikatu.kotlin.sequences.SequencesKt;

public final class zs extends RestrictedSuspendLambda implements Function2<Object, Object, Object> {
    public Object a;
    public Object b;
    public int c;
    public  Object d;
    public final  List e;
    public final  Object f;
    public final  Object g;

    public zs(List list, Object obj, Object obj2, Continuation continuation) {
        super(2, continuation);
        this.e = list;
        this.f = obj;
        this.g = obj2;
    }

    public static final Object a(Object obj, vr vrVar) throws ReflectiveOperationException {
        sq sqVar = sq.a;
        return sq.a(obj, vrVar);
    }

    public final Continuation create(Object obj, Continuation continuation) {
        zs zsVar = new zs(this.e, this.f, this.g, continuation);
        zsVar.d = obj;
        return zsVar;
    }

    public final Object invoke(Object obj, Object obj2) {
        return ((zs) create((SequenceScope) obj, (Continuation) obj2)).invokeSuspend(Unit.INSTANCE);
    }

    public final Object invokeSuspend(Object obj) {
        try {
            SequenceScope scope = (SequenceScope) this.d;
            Object suspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
            int state = this.c;
            if (state < 0 || state > 3) {
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }
            ResultKt.throwOnFailure(obj);
            if (state == 0) {
                final Object repository = this.f;
                Sequence known = SequencesKt.mapNotNull(CollectionsKt.asSequence(this.e), new Function1() {
                    public final Object invoke(Object item) {
                        try {
                            return zs.a(repository, (vr) item);
                        } catch (ReflectiveOperationException sneaky) {
                            throw SneakyThrow.sneakyThrow(sneaky);
                        }
                    }
                });
                this.d = scope;
                this.c = 1;
                if (scope.yieldAll(known, this) == suspended) {
                    return suspended;
                }
            }
            List conversations = (List) this.a;
            if (state <= 1) {
                v9 listMethod = com.windukk.mod.w0.c;
                conversations = (List) listMethod.a(Class.forName(listMethod.a.b), new Class[0]).invoke(this.f, (Object[]) null);
                this.d = scope;
                this.a = SpillingKt.nullOutSpilledVariable(conversations);
                this.c = 2;
                if (scope.yieldAll(CollectionsKt.filterNotNull(conversations), this) == suspended) {
                    return suspended;
                }
            }
            if (state <= 2) {
                v9 mapMethod = com.windukk.mod.w0.g;
                Map groups = (Map) mapMethod.a(Class.forName(mapMethod.a.b), new Class[0]).invoke(this.g, (Object[]) null);
                Sequence groupChats = SequencesKt.filter(CollectionsKt.asSequence(CollectionsKt.filterNotNull(groups.values())), new Function1() {
                    public final Object invoke(Object item) {
                        try {
                            return Boolean.valueOf(zs.a(item));
                        } catch (ReflectiveOperationException sneaky) {
                            throw SneakyThrow.sneakyThrow(sneaky);
                        }
                    }
                });
                this.d = SpillingKt.nullOutSpilledVariable(scope);
                this.a = SpillingKt.nullOutSpilledVariable(conversations);
                this.b = SpillingKt.nullOutSpilledVariable(groups);
                this.c = 3;
                if (scope.yieldAll(groupChats, this) == suspended) {
                    return suspended;
                }
            }
            return Unit.INSTANCE;
        } catch (ReflectiveOperationException sneaky) {
            throw SneakyThrow.sneakyThrow(sneaky);
        }
    }

    public static final boolean a(Object obj) throws ReflectiveOperationException {
        sq sqVar = sq.a;
        return Intrinsics.areEqual(sq.b(obj, "isGroupChat"), Boolean.TRUE);
    }
}
