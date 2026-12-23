package c;

import java.util.List;
import java.util.Map;
import util.PkgBridge;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import ni.shikatu.kotlinx.serialization.json.internal.AbstractJsonLexerKt;

public abstract class i {
    public static e a(InputStream inputStream) throws IOException {
        ZipEntry nextEntry;
        ZipInputStream zipInputStream = new ZipInputStream(new BufferedInputStream(inputStream));
        do {
            try {
                nextEntry = zipInputStream.getNextEntry();
                if (nextEntry != null) {
                } else {
                    zipInputStream.close();
                    throw new IOException("Missing manifest.json");
                }
            } catch (Throwable th) {
                try {
                    zipInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } while (!"manifest.json".equals(nextEntry.getName().replace(AbstractJsonLexerKt.STRING_ESC, '/')));
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[8192];
        int i = 0;
        while (true) {
            int read = zipInputStream.read(bArr);
            if (read == -1) {
                e a2 = e.a(byteArrayOutputStream.toByteArray());
                zipInputStream.close();
                return a2;
            }
            i += read;
            if (i <= 524288) {
                byteArrayOutputStream.write(bArr, 0, read);
            } else {
                throw new IOException("manifest.json is too large");
            }
        }
    }

    public static void a(e eVar, String str) throws IOException {
        if (!str.equals(eVar.f33a)) {
            throw new IOException("Variant mismatch: expected " + str + ", package is " + eVar.f33a);
        }
    }

    public static h a(File file, File file2, String str, byte[] bArr) throws GeneralSecurityException, IOException {
        if (file.isFile()) {
            if (!file2.isDirectory() && !file2.mkdirs()) {
                throw new IOException("Cannot create staging directory");
            }
            try (ZipFile zipFile = new ZipFile(file)) {
                LinkedHashMap<String, ZipEntry> a2 = a(zipFile);
                ZipEntry zipEntry = a2.get("manifest.json");
                if (zipEntry == null) {
                    throw new IOException("Missing manifest.json");
                }
                byte[] a3 = a(zipFile, zipEntry, 524288);
                e a4 = e.a(a3);
                LinkedHashSet<String> linkedHashSet2 = new LinkedHashSet<>();
                for (d dVar : (List<d>) a4.d) {
                    linkedHashSet2.add(dVar.f31b);
                }
                LinkedHashSet<String> linkedHashSet3 = new LinkedHashSet<>();
                for (String str2 : a2.keySet()) {
                    if (str2.matches("classes(?:[2-9][0-9]*)?\\.dex")) {
                        linkedHashSet3.add(str2);
                    }
                }
                if (!linkedHashSet3.equals(linkedHashSet2)) {
                    throw new IOException("Package dex payloads do not match manifest");
                }
                a(a4, str);
                a(a4, str);
                if (1797959742 != a4.f35c) {
                    throw new IOException("Stable API mismatch: expected " + 1797959742 + ", package is " + a4.f35c);
                }
                ZipEntry zipEntry2 = a2.get("signature.der");
                if (zipEntry2 == null) {
                    throw new IOException("Missing signature.der");
                }
                a(a3, a(zipFile, zipEntry2, 4096), bArr);
                LinkedHashSet<String> linkedHashSet4 = new LinkedHashSet<>();
                for (String str3 : a2.keySet()) {
                    if (!str3.equals("manifest.json") && !str3.equals("signature.der")) {
                        linkedHashSet4.add(str3);
                    }
                }
                if (!linkedHashSet4.equals(a4.e.keySet())) {
                    throw new IOException("Manifest hashes do not exactly cover payload/resources");
                }
                for (String str4 : linkedHashSet4) {
                    try (InputStream inputStream = zipFile.getInputStream(a2.get(str4))) {
                        g gVar = new g(inputStream);
                        try {
                            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
                            byte[] bArr2 = new byte[65536];
                            while (true) {
                                int read = gVar.read(bArr2);
                                if (read == -1) {
                                    break;
                                }
                                messageDigest.update(bArr2, 0, read);
                            }
                            if (!PkgBridge.a((String) a4.e.get(str4), PkgBridge.b(messageDigest.digest()))) {
                                throw new IOException("Hash mismatch for " + str4);
                            }
                        } catch (NoSuchAlgorithmException e) {
                            throw new AssertionError(e);
                        }
                    }
                }
                ArrayList<File> arrayList = new ArrayList<>();
                for (d dVar : (List<d>) a4.d) {
                    File file3 = new File(file2, dVar.f30a);
                    ZipEntry zipEntry3 = a2.get(dVar.f31b);
                    if (zipEntry3 == null) {
                        throw new IOException("Missing " + dVar.f31b);
                    }
                    a(zipFile.getInputStream(zipEntry3), file3);
                    if (file3.length() != dVar.d) {
                        throw new IOException("Target dex size mismatch for " + dVar.f30a);
                    }
                    try (FileInputStream fileInputStream = new FileInputStream(file3)) {
                        MessageDigest messageDigest2 = MessageDigest.getInstance("SHA-256");
                        byte[] bArr3 = new byte[65536];
                        while (true) {
                            int read2 = fileInputStream.read(bArr3);
                            if (read2 == -1) {
                                break;
                            }
                            messageDigest2.update(bArr3, 0, read2);
                        }
                        if (!PkgBridge.a(dVar.f32c, PkgBridge.b(messageDigest2.digest()))) {
                            throw new IOException("Target dex SHA-256 mismatch for " + dVar.f30a);
                        }
                    } catch (NoSuchAlgorithmException e2) {
                        throw new AssertionError(e2);
                    }
                    arrayList.add(file3);
                }
                PkgBridge.c(arrayList);
                File file4 = new File(file2, "resources");
                for (String str7 : linkedHashSet4) {
                    if (str7.startsWith("resources/")) {
                        String substring = str7.substring("resources/".length());
                        if (substring.isEmpty()) {
                            throw new IOException("Empty resource path");
                        }
                        File a5 = a(file4, substring);
                        a(zipFile.getInputStream(a2.get(str7)), a5);
                        a5.setReadOnly();
                    }
                }
                for (File file5 : arrayList) {
                    file5.setReadOnly();
                }
                Files.write(new File(file2, "manifest.json").toPath(), a3, new OpenOption[0]);
                new File(file2, "manifest.json").setReadOnly();
                return new h(a4, arrayList);
            }
        } else {
            throw new IOException("Package does not exist");
        }
    }

    public static LinkedHashMap a(ZipFile zipFile) throws IOException {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry nextElement = entries.nextElement();
            String replace = nextElement.getName().replace(AbstractJsonLexerKt.STRING_ESC, '/');
            if (!nextElement.isDirectory()) {
                if (!replace.isEmpty() && !replace.startsWith("/") && !replace.contains("\u0000")) {
                    for (String str : replace.split("/", -1)) {
                        if (str.isEmpty() || str.equals(".") || str.equals("..")) {
                            throw new IOException(new StringBuilder().append("Unsafe ZIP entry: ").append(replace).toString());
                        }
                    }
                    if (!replace.equals("manifest.json") && !replace.equals("signature.der") && !replace.matches("classes(?:[2-9][0-9]*)?\\.dex") && !replace.startsWith("resources/")) {
                        throw new IOException(new StringBuilder().append("Unsupported package entry: ").append(replace).toString());
                    }
                    if (nextElement.getSize() <= 134217728) {
                        if (linkedHashMap.put(replace, nextElement) != null) {
                            throw new IOException(new StringBuilder().append("Duplicate package entry: ").append(replace).toString());
                        }
                    } else {
                        throw new IOException(new StringBuilder().append("Entry is too large: ").append(replace).toString());
                    }
                } else {
                    throw new IOException(new StringBuilder().append("Unsafe ZIP entry: ").append(replace).toString());
                }
            }
        }
        return linkedHashMap;
    }

    public static File a(File file, String str) throws IOException {
        File file2 = new File(file, str);
        if (file2.getCanonicalPath().startsWith(file.getCanonicalPath() + File.separator)) {
            File parentFile = file2.getParentFile();
            if (parentFile.isDirectory() || parentFile.mkdirs()) {
                return file2;
            }
            throw new IOException("Cannot create resource directory");
        }
        throw new IOException("Resource path escapes root");
    }

    public static byte[] a(ZipFile zipFile, ZipEntry zipEntry, int limit) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try (InputStream input = zipFile.getInputStream(zipEntry)) {
            int total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > limit) {
                    throw new IOException(zipEntry.getName() + " is too large");
                }
                output.write(buffer, 0, read);
            }
        }
        return output.toByteArray();
    }

    public static void a(InputStream inputStream, File file) throws IOException {
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create output directory");
        }
        try (InputStream input = inputStream; BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(file))) {
            byte[] buffer = new byte[65536];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > 134217728L) {
                    throw new IOException("Entry exceeds size limit");
                }
                output.write(buffer, 0, read);
            }
        }
    }

    public static void a(byte[] bArr, byte[] bArr2, byte[] bArr3) throws GeneralSecurityException, IOException {
        if (bArr3 != null && bArr3.length != 0) {
            PublicKey generatePublic = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(bArr3));
            if ((generatePublic instanceof ECPublicKey) && ((ECPublicKey) generatePublic).getParams().getCurve().getField().getFieldSize() == 256) {
                Signature signature = Signature.getInstance("SHA256withECDSA");
                signature.initVerify(generatePublic);
                signature.update(bArr);
                if (!signature.verify(bArr2)) {
                    throw new IOException("Invalid .ttydyn signature");
                }
                return;
            }
            throw new IOException("Dynamic public key must use ECDSA P-256");
        }
        throw new IOException("No dynamic public key");
    }
}
