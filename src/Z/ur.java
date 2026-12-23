package Z;

import android.os.Looper;
import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.ContentIMConversation;
import com.ss.android.ugc.aweme.feed.model.ContentModel;
import com.ss.android.ugc.aweme.feed.model.IMInfo;
import com.ss.android.ugc.aweme.feed.model.StandardBusinessModel;
import com.ss.android.ugc.aweme.im.contacts.api.model.IMUser;
import com.ss.android.ugc.aweme.profile.model.User;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.TuplesKt;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.collections.MapsKt;
import ni.shikatu.kotlin.collections.SetsKt;
import ni.shikatu.kotlin.coroutines.Continuation;
import ni.shikatu.kotlin.jvm.functions.Function0;
import ni.shikatu.kotlin.jvm.functions.Function1;
import ni.shikatu.kotlin.jvm.functions.Function2;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.jvm.internal.Ref;
import ni.shikatu.kotlin.sequences.SequencesKt;
import ni.shikatu.kotlin.text.StringsKt;

public final class ur {
    public static final ScheduledExecutorService r = Executors.newSingleThreadScheduledExecutor();
    public static final zr s;
    public volatile boolean a;
    public volatile boolean b;
    public volatile boolean c;
    public volatile String f;
    public volatile tq i;
    public boolean j;
    public volatile ft p;
    public Aweme q;
    public volatile Set d = SetsKt.emptySet();
    public volatile Map e = MapsKt.emptyMap();
    public volatile WeakReference g = new WeakReference(null);
    public volatile String h = "dm_feed_loading";
    public final IdentityHashMap k = new IdentityHashMap();
    public final LinkedHashMap l = new LinkedHashMap();
    public final LinkedHashSet m = new LinkedHashSet();
    public final ArrayList n = new ArrayList();
    public final LinkedHashMap o = new LinkedHashMap();

    static {
        qr qrVar = qr.a;
        sq sqVar = sq.a;
        s = new zr(qrVar, new rr(), new sr());
    }

    public static final String b(vr vrVar) {
        return vrVar.a;
    }

    public final void a(final vp vpVar) throws ReflectiveOperationException {
        vp vpVar2;
        this.a = true;
        vp vpVar3 = (vp) this.g.get();
        if (vpVar3 != null) {
            vpVar3.e();
        }
        if (!this.b && this.i == null) {
            String str = this.f;
            sq sqVar = sq.a;
            if (Intrinsics.areEqual(str, sq.a())) {
                vpVar.f();
                if (this.c) {
                    if (this.c && this.a && (vpVar2 = (vp) this.g.get()) != null) {
                        vpVar2.g();
                        return;
                    }
                    return;
                }
                final ft ftVar = this.p;
                if (ftVar == null) {
                    return;
                }
                r.execute(new Runnable() {
                    @Override
                    public final void run() {
                        ur.a(ur.this, vpVar, ftVar);
                    }
                });
                return;
            }
        }
        vpVar.a(true);
    }

    public final void b(final String str) {
        tq tqVar;
        if (!this.j && this.d.isEmpty()) {
            a("dm_feed_loading");
            final String str2 = this.f;
            final Ref.ObjectRef objectRef = new Ref.ObjectRef();
            tq tqVar2 = new tq(new Function2() {
                public final Object invoke(Object obj, Object obj2) {
                    return ur.a(((Long) obj).longValue(), (Function0) obj2);
                }
            }, new Function0() {
                public final Object invoke() {
                    return Boolean.valueOf(ur.a(ur.this, objectRef));
                }
            }, new Function0() {
                public final Object invoke() {
                    return Boolean.valueOf(ur.a(ur.this, str2, objectRef));
                }
            }, new Function1() {
                public final Object invoke(Object obj) {
                    return ur.a(ur.this, objectRef, str, ((Boolean) obj).booleanValue());
                }
            });
            objectRef.element = tqVar2;
            this.i = tqVar2;
            Object obj = objectRef.element;
            if (obj == null) {
                tqVar = null;
            } else {
                tqVar = (tq) obj;
            }
            tqVar.a(1);
            return;
        }
        a(str);
    }

    public static final Unit a(long j, final Function0 function0) {
        r.schedule(new Runnable() {
            @Override
            public final void run() {
                ur.a(function0);
            }
        }, j, TimeUnit.MILLISECONDS);
        return Unit.INSTANCE;
    }

    public static final void a(Function0 function0) {
        function0.invoke();
    }

    public static final boolean a(ur urVar, Ref.ObjectRef objectRef) {
        tq tqVar;
        if (!urVar.a) {
            return false;
        }
        tq tqVar2 = urVar.i;
        Object obj = objectRef.element;
        if (obj == null) {
            tqVar = null;
        } else {
            tqVar = (tq) obj;
        }
        return tqVar2 == tqVar;
    }

    public static final boolean a(final ur urVar, String str, final Ref.ObjectRef objectRef) {
        Object result;
        try {
            Result.Companion companion = Result.Companion;
            boolean done = false;
            String uid = sq.a();
            if (!Intrinsics.areEqual(uid, str)) {
                done = true;
            } else if (uid != null) {
                Iterator pages = SequencesKt.takeWhile(SequencesKt.sequence(new at(CollectionsKt.emptyList(), uid, (Continuation) null)), new Function1() {
                    public final Object invoke(Object obj) {
                        return Boolean.valueOf(ur.a(urVar, objectRef, (List) obj));
                    }
                }).iterator();
                while (pages.hasNext()) {
                    if (!((List) pages.next()).isEmpty()) {
                        done = true;
                        break;
                    }
                }
            }
            result = ResultCompat.constructor(Boolean.valueOf(done));
        } catch (Throwable th) {
            Result.Companion companion2 = Result.Companion;
            result = ResultCompat.constructor(ResultKt.createFailure(th));
        }
        Throwable failure = ResultCompat.exceptionOrNull(result);
        if (failure != null) {
            g7.a(6, g7.a("DM inbox retry failed", new Object[0]), failure);
        }
        return ((Boolean) (ResultCompat.isFailure(result) ? Boolean.FALSE : result)).booleanValue();
    }

    public static final boolean a(ur urVar, Ref.ObjectRef objectRef, List list) {
        tq tqVar;
        if (!urVar.a) {
            return false;
        }
        tq tqVar2 = urVar.i;
        Object obj = objectRef.element;
        if (obj == null) {
            tqVar = null;
        } else {
            tqVar = (tq) obj;
        }
        return tqVar2 == tqVar;
    }

    public static final Unit a(ur urVar, Ref.ObjectRef objectRef, String str, boolean z) {
        Unit unit;
        tq tqVar;
        synchronized (urVar) {
            if (urVar.a) {
                tq tqVar2 = urVar.i;
                Object obj = objectRef.element;
                if (obj == null) {
                    tqVar = null;
                } else {
                    tqVar = (tq) obj;
                }
                if (tqVar2 == tqVar) {
                    if (z) {
                        vp vpVar = (vp) urVar.g.get();
                        if (vpVar != null) {
                            vpVar.a();
                        }
                    } else {
                        urVar.i = null;
                        urVar.j = true;
                        urVar.a(str);
                    }
                }
            }
            unit = Unit.INSTANCE;
        }
        return unit;
    }

    public final void a(String str) {
        this.h = str;
        vp vpVar = (vp) this.g.get();
        if (vpVar != null) {
            vpVar.b(str);
        }
    }

    public static final void a(ur urVar, vp vpVar, ft ftVar) {
        try {
            if (urVar.a && urVar.g.get() == vpVar && urVar.p == ftVar && urVar.a(ftVar)) {
                vpVar.c();
            }
        } catch (Throwable th) {
            g7.a(6, g7.a("DM inbox check failed", new Object[0]), th);
        }
    }

    public final boolean a(final ft ftVar) throws ReflectiveOperationException {
        vr vrVar;
        List list;
        String str = this.f;
        if (str == null) {
            return false;
        }
        sq sqVar = sq.a;
        if (!Intrinsics.areEqual(str, sq.a())) {
            return true;
        }
        List emptyList = CollectionsKt.emptyList();
        List list2 = SequencesKt.toList(SequencesKt.flattenSequenceOfIterable(SequencesKt.takeWhile(SequencesKt.sequence(new at(emptyList, str, null)), new Function1() {
            public final Object invoke(Object obj) {
                return Boolean.valueOf(ur.a(ur.this, ftVar, (List) obj));
            }
        })));
        if (!this.a || this.p != ftVar) {
            return false;
        }
        synchronized (this.k) {
            wq wqVar = (wq) this.k.get(this.q);
            vrVar = wqVar != null ? wqVar.a : null;
        }
        if (vrVar != null && sq.a(sq.d(), vrVar) == null) {
            return true;
        }
        synchronized (this.k) {
            list = CollectionsKt.toList(this.n);
        }
        if (this.p == ftVar) {
            List list3 = br.a;
            int indexOf = CollectionsKt.indexOf(list, vrVar);
            HashSet hashSet = CollectionsKt.toHashSet(list);
            HashSet hashSet2 = CollectionsKt.toHashSet(list2);
            if (!(list2 instanceof Collection) || !list2.isEmpty()) {
                Iterator it = list2.iterator();
                while (it.hasNext()) {
                    if (!hashSet.contains((vr) it.next())) {
                        break;
                    }
                }
            }
            List drop = CollectionsKt.drop(list, indexOf + 1);
            if (!(drop instanceof Collection) || !drop.isEmpty()) {
                Iterator it2 = drop.iterator();
                while (it2.hasNext()) {
                    if (!hashSet2.contains((vr) it2.next())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static final boolean a(ur urVar, ft ftVar, List list) {
        return urVar.a && urVar.p == ftVar;
    }

    public static final Unit a(ur urVar, String str, List list) {
        pr prVar;
        urVar.j = true;
        LinkedHashSet b = s.b(list, str);
        synchronized (urVar.k) {
            urVar.n.addAll(list);
            urVar.m.addAll(b);
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            vr vrVar = (vr) it.next();
            if (!b.contains(vrVar.a()) && !urVar.e.containsKey(vrVar.b()) && !linkedHashMap.containsKey(vrVar.b())) {
                wr b2 = vrVar.b();
                String str2 = vrVar.h;
                if (str2 == null) {
                    prVar = urVar.a(vrVar);
                } else {
                    prVar = new pr(str2, (User) null, vrVar.i, vrVar.k, 16);
                }
                linkedHashMap.put(b2, prVar);
            }
        }
        if (!linkedHashMap.isEmpty()) {
            urVar.e = MapsKt.plus(urVar.e, linkedHashMap);
        }
        return Unit.INSTANCE;
    }

    public final pr a(vr vrVar) {
        LinkedHashMap senders = this.o;
        Object cached = senders.get(vrVar.c);
        if (cached == null) {
            String uid = vrVar.c;
            Object result;
            try {
                Result.Companion companion = Result.Companion;
                v9 databaseMethod = m8.c;
                Object database = databaseMethod.a(Class.forName(databaseMethod.a.b), new Class[0]).invoke(null, (Object[]) null);
                Object contacts = null;
                if (database != null) {
                    v9 contactsMethod = m8.d;
                    contacts = contactsMethod.a(Class.forName(contactsMethod.a.b), new Class[0]).invoke(database, (Object[]) null);
                }
                Object contact = contacts != null ? ((Method) sq.g.getValue()).invoke(contacts, uid, null, "im_inbox") : null;
                result = ResultCompat.constructor(contact instanceof IMUser ? (IMUser) contact : null);
            } catch (Throwable th) {
                Result.Companion companion2 = Result.Companion;
                result = ResultCompat.constructor(ResultKt.createFailure(th));
            }
            Throwable failure = ResultCompat.exceptionOrNull(result);
            if (failure != null) {
                g7.a(6, g7.a("DM contact database lookup failed", new Object[0]), failure);
            }
            IMUser imUser = (IMUser) (ResultCompat.isFailure(result) ? null : result);
            if (imUser == null) {
                try {
                    Result.Companion companion3 = Result.Companion;
                    Object contact = ((Method) sq.f.getValue()).invoke(null, uid);
                    result = ResultCompat.constructor(contact instanceof IMUser ? (IMUser) contact : null);
                } catch (Throwable th) {
                    Result.Companion companion4 = Result.Companion;
                    result = ResultCompat.constructor(ResultKt.createFailure(th));
                }
                imUser = (IMUser) (ResultCompat.isFailure(result) ? null : result);
            }
            User user = null;
            if (imUser != null) {
                try {
                    Result.Companion companion5 = Result.Companion;
                    result = ResultCompat.constructor(IMUser.toUser(imUser));
                } catch (Throwable th) {
                    Result.Companion companion6 = Result.Companion;
                    result = ResultCompat.constructor(ResultKt.createFailure(th));
                }
                User converted = (User) (ResultCompat.isFailure(result) ? null : result);
                if (converted != null && Intrinsics.areEqual(converted.uid, uid)) {
                    user = converted;
                }
            }
            String name = br.a(uid, new String[]{imUser != null ? imUser.getRemarkName() : null, imUser != null ? imUser.getNickName() : null, imUser != null ? imUser.getRawNickNameForDisplay() : null, user != null ? user.nickname : null, vrVar.j, imUser != null ? imUser.getUniqueId() : null});
            if (name == null) {
                name = k7.a("dm_feed_unknown_sender");
            }
            if (user != null) {
                user.setNickname(name);
            }
            cached = new pr(name, user, tp.a((Object) imUser), 0, 24);
            senders.put(vrVar.c, cached);
        }
        return (pr) cached;
    }

    public final synchronized uq a(boolean refresh) throws ReflectiveOperationException {
        if (!this.a && this.f == null) {
            this.b = true;
            return new uq(CollectionsKt.emptyList(), false);
        }
        if (Intrinsics.areEqual(Looper.myLooper(), Looper.getMainLooper())) {
            throw new IllegalStateException("Check failed.");
        }
        if (refresh) {
            this.p = null;
            this.c = false;
            this.i = null;
        }
        final String uid = sq.a();
        if (!Intrinsics.areEqual(this.f, uid)) {
            this.f = uid;
            this.j = false;
            this.d = SetsKt.emptySet();
            this.e = MapsKt.emptyMap();
            this.o.clear();
            this.p = null;
            this.c = false;
            this.i = null;
            synchronized (this.k) {
                this.n.clear();
                this.m.clear();
                this.l.clear();
                this.k.clear();
                this.q = null;
                Unit unit = Unit.INSTANCE;
            }
        }
        this.b = false;
        if (uid == null) {
            if (refresh) {
                b("dm_feed_login");
            }
            return new uq(CollectionsKt.emptyList(), false);
        }
        if (refresh) {
            if (this.h != null) {
                a("dm_feed_loading");
            }
            this.o.clear();
            final Set selected = this.d;
            LinkedHashMap sources = new LinkedHashMap();
            for (Object entryObject : this.e.entrySet()) {
                Map.Entry entry = (Map.Entry) entryObject;
                if (selected.contains((wr) entry.getKey())) {
                    sources.put(entry.getKey(), entry.getValue());
                }
            }
            this.e = sources;
            List priority;
            if (selected.isEmpty()) {
                priority = CollectionsKt.emptyList();
            } else {
                priority = SequencesKt.toList(SequencesKt.distinctBy(SequencesKt.filter(CollectionsKt.asSequence(this.n), new Function1() {
                    public final Object invoke(Object obj) {
                        return Boolean.valueOf(ur.a(selected, (vr) obj));
                    }
                }), new Function1() {
                    public final Object invoke(Object obj) {
                        return ur.b((vr) obj);
                    }
                }));
            }
            synchronized (this.k) {
                this.n.clear();
                this.m.clear();
                this.l.clear();
                Unit unit = Unit.INSTANCE;
            }
            this.p = new ft(uid, SequencesKt.sequence(new at(priority, uid, (Continuation) null)), selected, s, new Function1() {
                public final Object invoke(Object obj) {
                    return ur.a(ur.this, uid, (List) obj);
                }
            });
        }
        final ft loader = this.p;
        if (loader == null) {
            return new uq(CollectionsKt.emptyList(), false);
        }
        as page = loader.a(new Function0() {
            public final Object invoke() {
                return Boolean.valueOf(ur.a(loader, ur.this));
            }
        });
        if (page == null) {
            if (refresh && loader == this.p) {
                this.b = true;
            }
            return new uq(CollectionsKt.emptyList(), this.c);
        }
        if (!Intrinsics.areEqual(sq.a(), uid)) {
            throw new IllegalStateException("Check failed.");
        }
        if (loader != this.p) {
            return new uq(CollectionsKt.emptyList(), false);
        }
        IdentityHashMap loaded = new IdentityHashMap();
        for (Object entryObject : page.a.entrySet()) {
            Map.Entry entry = (Map.Entry) entryObject;
            vr message = (vr) entry.getKey();
            Aweme aweme = (Aweme) entry.getValue();
            pr sender = a(message);
            or.a.getClass();
            ContentModel contentModel = aweme.contentModel;
            if (contentModel == null) {
                contentModel = new ContentModel();
                aweme.contentModel = contentModel;
            }
            StandardBusinessModel businessModel = contentModel.standardBusinessModel;
            if (businessModel == null) {
                businessModel = new StandardBusinessModel();
                contentModel.standardBusinessModel = businessModel;
            }
            IMInfo imInfo = new IMInfo();
            User user = sender.b;
            if (user == null) {
                user = new User();
                user.setUid(message.c);
                user.setNickname(sender.a);
            }
            imInfo.user = user;
            imInfo.displayQuickReplyBox = true;
            imInfo.recType = 1;
            ContentIMConversation conversation = new ContentIMConversation();
            conversation.conversationId = message.a;
            conversation.conversationType = message.c() ? 2 : 1;
            String groupName = message.h;
            if (groupName != null && StringsKt.isBlank(groupName)) {
                groupName = k7.a("dm_feed_group");
            }
            conversation.groupName = groupName;
            String groupAvatar = message.i;
            if (groupAvatar != null && StringsKt.isBlank(groupAvatar)) {
                groupAvatar = null;
            }
            conversation.groupAvatarUrl = groupAvatar != null ? groupAvatar : sender.c;
            imInfo.contentIMConversation = conversation;
            businessModel.setImInfo(imInfo);
            loaded.put(aweme, new wq(message, aweme.photoModeImageInfo != null));
            if (!message.c() || message.i != null || sender.c == null) {
                continue;
            }
            // A group without its own picture shows the avatars of its last senders.
            pr group = (pr) this.e.get(message.b());
            if (group == null || group.e != null || Intrinsics.areEqual(group.c, sender.c)) {
                continue;
            }
            group = group.c == null ? pr.a(group, sender.c, (String) null, 27) : pr.a(group, (String) null, sender.c, 15);
            this.e = MapsKt.plus(this.e, TuplesKt.to(message.b(), group));
        }
        if (loader != this.p) {
            return new uq(CollectionsKt.emptyList(), false);
        }
        this.c = !loader.h || !loader.g.isEmpty();
        synchronized (this.k) {
            if (refresh) {
                this.k.clear();
                this.q = null;
            }
            this.m.addAll(page.b);
            this.k.putAll(loaded);
            Unit unit = Unit.INSTANCE;
        }
        if (page.a.isEmpty()) {
            if (refresh) {
                b("dm_feed_empty");
            }
            return new uq(CollectionsKt.emptyList(), false);
        }
        if (refresh) {
            a((String) null);
        }
        return new uq(CollectionsKt.toList(page.a.values()), this.c);
    }

    public static final boolean a(Set set, vr vrVar) {
        return set.contains(vrVar.b());
    }

    public static final boolean a(ft ftVar, ur urVar) {
        return ftVar == urVar.p && urVar.a;
    }

    public final void a(Aweme aweme, String str) {
        vr vrVar;
        String str2 = this.f;
        if (str2 != null && this.a && !StringsKt.isBlank(str) && Intrinsics.areEqual(aweme.aid, str)) {
            synchronized (this.k) {
                if (this.q == aweme) {
                    return;
                }
                wq wqVar = (wq) this.k.get(aweme);
                if (wqVar == null || (vrVar = wqVar.a) == null) {
                    vrVar = null;
                } else {
                    this.q = aweme;
                    long j = vrVar.f;
                    Long l = (Long) this.l.get(vrVar.a);
                    if (j <= (l != null ? l.longValue() : 0L)) {
                        return;
                    } else {
                        this.l.put(vrVar.a, Long.valueOf(vrVar.f));
                    }
                }
                if (vrVar == null) {
                    return;
                }
                fr.a(str2, vrVar);
            }
        }
    }

    public final boolean a(Aweme aweme) {
        boolean containsKey;
        synchronized (this.k) {
            containsKey = this.k.containsKey(aweme);
        }
        return containsKey;
    }
}
