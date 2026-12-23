package Z;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import ni.shikatu.kotlin.Lazy;
import ni.shikatu.kotlin.LazyKt;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.coroutines.Continuation;
import ni.shikatu.kotlin.coroutines.intrinsics.IntrinsicsKt;
import ni.shikatu.kotlin.coroutines.jvm.internal.Boxing;
import ni.shikatu.kotlin.coroutines.jvm.internal.RestrictedSuspendLambda;
import ni.shikatu.kotlin.coroutines.jvm.internal.SpillingKt;
import ni.shikatu.kotlin.jvm.functions.Function0;
import ni.shikatu.kotlin.jvm.functions.Function2;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.jvm.internal.Ref;
import ni.shikatu.kotlin.ranges.RangesKt;
import ni.shikatu.kotlin.sequences.Sequence;
import ni.shikatu.kotlin.sequences.SequenceScope;
import ni.shikatu.kotlin.sequences.SequencesKt;
import ni.shikatu.kotlin.text.StringsKt;

public final class at extends RestrictedSuspendLambda implements Function2<Object, Object, Object> {
    public final  String A;
    public Lazy a;
    public Object b;
    public Object c;
    public Lazy d;
    public Iterator e;
    public Object f;
    public String g;
    public Object h;
    public Object i;
    public String j;
    public String k;
    public Ref.LongRef l;
    public Object m;
    public Object n;
    public Object o;
    public Object p;
    public boolean q;
    public long r;
    public long s;
    public long t;
    public long u;
    public int v;
    public int w;
    public int x;
    public  Object y;
    public final  List z;

    public at(List list, String str, Continuation continuation) {
        super(2, continuation);
        this.z = list;
        this.A = str;
    }

    public static final Object a() throws ReflectiveOperationException {
        sq sqVar = sq.a;
        Object obj = com.windukk.mod.x.a.a(Class.forName("X.0CPF")).get(null);
        v9 v9Var = com.windukk.mod.y.a;
        Object invoke = v9Var.a(Class.forName(v9Var.a.b), Class.forName("X.0HS4")).invoke(null, obj);
        if (invoke != null) {
            return invoke;
        }
        throw new IllegalStateException("Required value was null.".toString());
    }

    public final Continuation create(Object obj, Continuation continuation) {
        at atVar = new at(this.z, this.A, continuation);
        atVar.y = obj;
        return atVar;
    }

    public final Object invoke(Object obj, Object obj2) {
        return ((at) create((SequenceScope) obj, (Continuation) obj2)).invokeSuspend(Unit.INSTANCE);
    }

    /**
     * Sequence of unread video messages, one batch per page of a conversation. State 1 resumes after a yielded
     * batch: the next page of the same conversation when the last one was full, otherwise the next conversation.
     */
    public final Object invokeSuspend(Object obj) {
        try {
            SequenceScope scope = (SequenceScope) this.y;
            Object suspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
            boolean resumed = this.x == 1;
            if (!resumed && this.x != 0) {
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }
            ResultKt.throwOnFailure(obj);
            Lazy messageQueue;
            Lazy messageIndex;
            Iterator conversations;
            Object inbox = null;
            Object manager = null;
            if (resumed) {
                messageQueue = this.a;
                messageIndex = this.d;
                conversations = this.e;
            } else {
                messageQueue = LazyKt.lazy(new Function0() {
                    public final Object invoke() {
                        try {
                            return at.a();
                        } catch (ReflectiveOperationException sneaky) {
                            throw SneakyThrow.sneakyThrow(sneaky);
                        }
                    }
                });
                inbox = sq.d();
                v9 managerMethod = com.windukk.mod.w0.f;
                e9 ownerField = com.windukk.mod.w0.e;
                Method getManager = managerMethod.a(Class.forName(managerMethod.a.b), new Class[0]);
                manager = getManager.invoke(ownerField.a(Class.forName(ownerField.a.b)).get(inbox), (Object[]) null);
                if (manager == null) {
                    throw new IllegalStateException("Required value was null.".toString());
                }
                final Object indexOwner = manager;
                messageIndex = LazyKt.lazy(new Function0() {
                    public final Object invoke() {
                        try {
                            return at.a(indexOwner);
                        } catch (ReflectiveOperationException sneaky) {
                            throw SneakyThrow.sneakyThrow(sneaky);
                        }
                    }
                });
                conversations = sq.a(inbox, manager, this.z).iterator();
            }
            while (resumed || conversations.hasNext()) {
                Object conversation = null;
                Object coreInfo = null;
                String conversationId;
                Object lastShown;
                String groupName;
                String groupIcon;
                Ref.LongRef cursor;
                boolean group;
                long readIndex;
                long unread;
                long contentReadIndex;
                int members;
                if (resumed) {
                    conversationId = this.g;
                    lastShown = this.h;
                    groupName = this.j;
                    groupIcon = this.k;
                    cursor = this.l;
                    group = this.q;
                    readIndex = this.r;
                    unread = this.s;
                    contentReadIndex = this.t;
                    members = this.v;
                } else {
                    conversation = conversations.next();
                    if (!sq.c(conversation)) {
                        continue;
                    }
                    Object id = sq.b(conversation, "getConversationId");
                    conversationId = id instanceof String && !StringsKt.isBlank((String) id) ? (String) id : null;
                    if (conversationId == null) {
                        continue;
                    }
                    group = Intrinsics.areEqual(sq.b(conversation, "isGroupChat"), Boxing.boxBoolean(true));
                    readIndex = Math.max(sq.a(conversation, "getReadIndex"), sq.a(conversation, "getMinIndex"));
                    unread = Math.max(sq.a(conversation, "getUnreadCount"), sq.a(conversation, "getBadgeCount") - sq.a(conversation, "getReadBadgeCount"));
                    if (!group && unread <= 0 && sq.a(conversation, "getLastMessageIndex") <= readIndex) {
                        continue;
                    }
                    contentReadIndex = sq.a(conversation, "getContentReadIndex");
                    lastShown = sq.b(conversation, "getLastShowMessage");
                    coreInfo = group ? sq.b(conversation, "getCoreInfo") : null;
                    groupName = null;
                    if (group) {
                        Object name = coreInfo != null ? sq.b(coreInfo, "getName") : null;
                        groupName = br.a(conversationId, new String[]{name instanceof String ? (String) name : null});
                        if (groupName == null) {
                            groupName = k7.a("dm_feed_group");
                        }
                    }
                    members = group ? (int) sq.a(conversation, "getMemberCount") : 0;
                    Object icon = coreInfo != null ? sq.b(coreInfo, "getIcon") : null;
                    groupIcon = icon instanceof String && StringsKt.startsWith$default((String) icon, "https://", false, 2, (Object) null) ? (String) icon : null;
                    cursor = new Ref.LongRef();
                    cursor.element = readIndex;
                }
                while (true) {
                    long lastIndex;
                    boolean fullPage;
                    if (resumed) {
                        lastIndex = this.u;
                        fullPage = this.w != 0;
                        resumed = false;
                    } else {
                        Object result;
                        try {
                            Result.Companion companion = Result.Companion;
                            result = ResultCompat.constructor(sq.a(messageIndex.getValue(), conversationId, cursor.element));
                        } catch (Throwable th) {
                            Result.Companion companion2 = Result.Companion;
                            result = ResultCompat.constructor(ResultKt.createFailure(th));
                        }
                        Throwable failure = ResultCompat.exceptionOrNull(result);
                        if (failure != null) {
                            g7.a(6, g7.a("DM index query failed", new Object[0]), failure);
                        }
                        List page = (List) (ResultCompat.isFailure(result) ? null : result);
                        List messages = page;
                        if (messages == null) {
                            int limit = (int) RangesKt.coerceIn(unread, 16L, 2147483647L);
                            Object queried = ((Method) sq.c.getValue()).invoke(messageQueue.getValue(), conversationId, Boxing.boxLong(0L), null, br.a, null, Boxing.boxInt(limit));
                            messages = queried instanceof List ? (List) queried : CollectionsKt.emptyList();
                        }
                        lastIndex = cursor.element;
                        boolean anyMessage = false;
                        for (Object message : CollectionsKt.filterNotNull(messages)) {
                            long index = sq.a(message, "getIndex");
                            if (!anyMessage || index > lastIndex) {
                                lastIndex = index;
                            }
                            anyMessage = true;
                        }
                        fullPage = page != null && page.size() == 24 && lastIndex > cursor.element;
                        Sequence candidates = CollectionsKt.asSequence(messages);
                        if (!fullPage) {
                            candidates = SequencesKt.plus(candidates, lastShown);
                        }
                        ArrayList videos = new ArrayList();
                        Iterator iterator = SequencesKt.filterNotNull(candidates).iterator();
                        while (iterator.hasNext()) {
                            Object message = iterator.next();
                            if (!br.a.contains(Boxing.boxInt((int) sq.a(message, "getMsgType")))) {
                                continue;
                            }
                            long index = sq.a(message, "getIndex");
                            long contentIndex = sq.a(message, "getContentUnreadIndex");
                            if (!Intrinsics.areEqual(sq.b(message, "getConversationId"), conversationId)) {
                                continue;
                            }
                            if (sq.a(message, "getReadStatus") != 0 || index <= 0 || index <= cursor.element) {
                                continue;
                            }
                            if (!group && contentIndex > 0 && contentIndex <= contentReadIndex) {
                                continue;
                            }
                            if (Intrinsics.areEqual(sq.b(message, "isDeleted"), Boxing.boxBoolean(true)) || Intrinsics.areEqual(sq.b(message, "isRecalled"), Boxing.boxBoolean(true))) {
                                continue;
                            }
                            Object localExt = sq.b(message, "getLocalExt");
                            if (localExt instanceof Map && ((Map) localExt).containsKey("ttmod_unsent")) {
                                continue;
                            }
                            long senderId = sq.a(message, "getSender");
                            if (senderId <= 0) {
                                continue;
                            }
                            String sender = String.valueOf(senderId);
                            if (Intrinsics.areEqual(sender, this.A)) {
                                continue;
                            }
                            Object awemeId = ((Method) sq.b.getValue()).invoke(null, message);
                            if (!(awemeId instanceof String)) {
                                continue;
                            }
                            Long number = StringsKt.toLongOrNull((String) awemeId);
                            if (number == null || number.longValue() <= 0) {
                                continue;
                            }
                            long messageId = sq.a(message, "getMsgId");
                            long createdAt = sq.a(message, "getCreatedAt");
                            Object senderInfo = sq.b(message, "getSenderInfo");
                            Object nickname = senderInfo != null ? sq.b(senderInfo, "getSenderNickName") : null;
                            videos.add(new vr(conversationId, messageId, sender, (String) awemeId, createdAt, index, contentIndex, groupName, groupIcon, nickname instanceof String ? (String) nickname : null, members));
                        }
                        if (!Intrinsics.areEqual(sq.a(), this.A)) {
                            throw new IllegalStateException("Check failed.");
                        }
                        List batch = br.a(this.A, videos);
                        this.y = scope;
                        this.a = messageQueue;
                        this.b = SpillingKt.nullOutSpilledVariable(inbox);
                        this.c = SpillingKt.nullOutSpilledVariable(manager);
                        this.d = messageIndex;
                        this.e = conversations;
                        this.f = SpillingKt.nullOutSpilledVariable(conversation);
                        this.g = conversationId;
                        this.h = lastShown;
                        this.i = SpillingKt.nullOutSpilledVariable(coreInfo);
                        this.j = groupName;
                        this.k = groupIcon;
                        this.l = cursor;
                        this.m = SpillingKt.nullOutSpilledVariable(page);
                        this.n = SpillingKt.nullOutSpilledVariable(messages);
                        this.o = SpillingKt.nullOutSpilledVariable(candidates);
                        this.p = SpillingKt.nullOutSpilledVariable(videos);
                        this.q = group;
                        this.r = readIndex;
                        this.s = unread;
                        this.t = contentReadIndex;
                        this.v = members;
                        this.u = lastIndex;
                        this.w = fullPage ? 1 : 0;
                        this.x = 1;
                        if (scope.yield(batch, this) == suspended) {
                            return suspended;
                        }
                    }
                    if (!fullPage) {
                        break;
                    }
                    cursor.element = lastIndex;
                }
            }
            if (!Intrinsics.areEqual(sq.a(), this.A)) {
                throw new IllegalStateException("Check failed.");
            }
            return Unit.INSTANCE;
        } catch (ReflectiveOperationException sneaky) {
            throw SneakyThrow.sneakyThrow(sneaky);
        }
    }

    public static final Object a(Object obj) throws ReflectiveOperationException {
        sq sqVar = sq.a;
        if (com.windukk.mod.w0.h.a().isInstance(obj)) {
            v9 v9Var = com.windukk.mod.w0.i;
            obj = v9Var.a(Class.forName(v9Var.a.b), new Class[0]).invoke(obj, null);
        }
        e9 e9Var = com.windukk.mod.w0.j;
        Object obj2 = e9Var.a(Class.forName(e9Var.a.b)).get(obj);
        v9 v9Var2 = com.windukk.mod.w0.r;
        Object invoke = v9Var2.a(Class.forName(v9Var2.a.b), new Class[0]).invoke(obj2, null);
        if (invoke != null) {
            return invoke;
        }
        throw new IllegalStateException("Required value was null.".toString());
    }
}
