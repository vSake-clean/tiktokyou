package c;

import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ni.shikatu.kotlin.jvm.internal.IntCompanionObject;

public final class e {

    /* renamed from: a, reason: collision with root package name */
    public final String f33a;

    /* renamed from: b, reason: collision with root package name */
    public final long f34b;

    /* renamed from: c, reason: collision with root package name */
    public final int f35c;
    public final List d;
    public final Map e;
    public final List f;

    public e(String str, long j, int i, ArrayList arrayList, LinkedHashMap linkedHashMap, List list) {
        this.f33a = str;
        this.f34b = j;
        this.f35c = i;
        this.d = Collections.unmodifiableList(arrayList);
        String str2 = ((d) arrayList.get(0)).f32c;
        this.e = Collections.unmodifiableMap(linkedHashMap);
        this.f = Collections.unmodifiableList(list);
    }

    public static e a(byte[] bArr) throws IOException {
        f fVar = new f(new String(bArr, StandardCharsets.UTF_8));
        Serializable root = fVar.b(IntCompanionObject.MAX_VALUE);
        fVar.a();
        if (!(root instanceof Map)) {
            throw new IOException("manifest.json must be an object");
        }
        Map map = (Map) root;
        if (!"full".equals(b(map, "payloadType"))) {
            throw new IOException("Only full .ttydyn payloads are supported");
        }
        String variant = b(map, "variant");
        if (!variant.equals("debug") && !variant.equals("release")) {
            throw new IOException("variant must be debug or release");
        }
        long dynamicVersion = a(map, "dynamicVersion");
        long stableApiVersion = a(map, "stableApiVersion");
        if (dynamicVersion < 0 || stableApiVersion < 0 || stableApiVersion > 2147483647L) {
            throw new IOException("Invalid numeric manifest field");
        }
        ArrayList<d> dexFiles = new ArrayList<>();
        Object entries = map.get("dexFiles");
        if (entries == null) {
            String sha256 = a(b(map, "targetDexSha256"), "targetDexSha256");
            long size = a(map, "targetSize");
            if (size <= 0) {
                throw new IOException("Invalid targetSize");
            }
            dexFiles.add(new d(size, "classes.dex", sha256));
        } else {
            if (!(entries instanceof List) || ((List) entries).isEmpty()) {
                throw new IOException("dexFiles must be a non-empty array");
            }
            int index = 1;
            for (Object entry : (List) entries) {
                if (!(entry instanceof Map)) {
                    throw new IOException("dexFiles entries must be objects");
                }
                Map dex = (Map) entry;
                String expected = index == 1 ? "classes.dex" : "classes" + index + ".dex";
                String name = b(dex, "name");
                if (!name.equals(expected)) {
                    throw new IOException("dexFiles must be sequential; expected " + expected);
                }
                if (!name.equals(b(dex, "payload"))) {
                    throw new IOException("Full payload name must match " + name);
                }
                String sha256 = a(b(dex, "targetSha256"), name + ".targetSha256");
                long size = a(dex, "targetSize");
                if (size <= 0) {
                    throw new IOException("Invalid " + name + ".targetSize");
                }
                dexFiles.add(new d(size, name, sha256));
                index++;
            }
        }
        Object hashes = map.get("hashes");
        if (!(hashes instanceof Map)) {
            throw new IOException("hashes must be an object");
        }
        LinkedHashMap<String, String> hashMap = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) hashes).entrySet()) {
            if (!(entry.getKey() instanceof String) || !(entry.getValue() instanceof String)) {
                throw new IOException("hashes must map names to SHA-256 strings");
            }
            hashMap.put((String) entry.getKey(), a((String) entry.getValue(), "hashes." + entry.getKey()));
        }
        Object commands = map.get("commands");
        List<String> commandList = Collections.emptyList();
        if (commands != null) {
            if (!(commands instanceof List)) {
                throw new IOException("commands must be an array");
            }
            commandList = new ArrayList<>();
            for (Object command : (List) commands) {
                if (!(command instanceof String) || ((String) command).trim().isEmpty()) {
                    throw new IOException("commands must contain non-empty strings");
                }
                commandList.add((String) command);
            }
        }
        return new e(variant, dynamicVersion, (int) stableApiVersion, dexFiles, hashMap, commandList);
    }

    public static String b(Map map, String str) throws IOException {
        Object obj = map.get(str);
        if (obj instanceof String) {
            String str2 = (String) obj;
            if (!str2.isEmpty()) {
                return str2;
            }
        }
        throw new IOException(new StringBuilder().append("Missing/invalid ").append(str).toString());
    }

    public static long a(Map map, String str) throws IOException {
        Object obj = map.get(str);
        if (obj instanceof Long) {
            return ((Long) obj).longValue();
        }
        throw new IOException(new StringBuilder().append("Missing/invalid ").append(str).toString());
    }

    public static String a(String str, String str2) throws IOException {
        if (str.length() == 64 && str.matches("[0-9a-fA-F]{64}")) {
            return str.toLowerCase(Locale.ROOT);
        }
        throw new IOException(new StringBuilder().append("Invalid SHA-256 in ").append(str2).toString());
    }
}
