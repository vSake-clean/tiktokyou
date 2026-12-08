package Z;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

/**
 * SakeTok: prepares a colour emoji font to sit in front of any typeface (see Z.EmojiFont).
 *
 * Minikin always draws a character with the first font family that has it, so an emoji font placed first would
 * also take digits, '#', '©' and other symbols that are only emoji when followed by U+FE0F. This rewrites the
 * font's cmap: emoji with emoji presentation (everything from U+1F000, the BMP Emoji_Presentation=Yes list,
 * ZWJ, keycap and FE0F) stay in the normal format 12 table; every other character the font covers is reachable
 * only as "character + FE0F" through a format 14 table, the way emoji fonts mark emoji-style variants. The
 * rest of the font is copied unchanged (glyph ids and GSUB ligatures for sequences keep working).
 *
 * Pure Java, no Android classes, so it can be tested on a PC.
 */
public final class EmojiFontFile {
    /** BMP code points with Emoji_Presentation=Yes (Unicode emoji-data), inclusive ranges. */
    static final int[] BMP_EMOJI = {
            0x231A, 0x231B, 0x23E9, 0x23EC, 0x23F0, 0x23F0, 0x23F3, 0x23F3, 0x25FD, 0x25FE, 0x2614, 0x2615,
            0x2648, 0x2653, 0x267F, 0x267F, 0x2693, 0x2693, 0x26A1, 0x26A1, 0x26AA, 0x26AB, 0x26BD, 0x26BE,
            0x26C4, 0x26C5, 0x26CE, 0x26CE, 0x26D4, 0x26D4, 0x26EA, 0x26EA, 0x26F2, 0x26F3, 0x26F5, 0x26F5,
            0x26FA, 0x26FA, 0x26FD, 0x26FD, 0x2705, 0x2705, 0x270A, 0x270B, 0x2728, 0x2728, 0x274C, 0x274C,
            0x274E, 0x274E, 0x2753, 0x2755, 0x2757, 0x2757, 0x2795, 0x2797, 0x27B0, 0x27B0, 0x27BF, 0x27BF,
            0x2B1B, 0x2B1C, 0x2B50, 0x2B50, 0x2B55, 0x2B55};
    static final int FE0F = 0xFE0F;

    /** Result of {@link #process}: the new font and what went where. */
    public static final class Result {
        public final byte[] font;
        public final int emoji;
        public final int variants;

        Result(byte[] font, int emoji, int variants) {
            this.font = font;
            this.emoji = emoji;
            this.variants = variants;
        }
    }

    private EmojiFontFile() {
    }

    static boolean keepInBase(int cp) {
        if (cp >= 0x1F000 || cp == 0x200D || cp == 0x20E3 || cp == FE0F) {
            return true;
        }
        for (int i = 0; i < BMP_EMOJI.length; i += 2) {
            if (cp >= BMP_EMOJI[i] && cp <= BMP_EMOJI[i + 1]) {
                return true;
            }
        }
        return false;
    }

    static boolean isVariationSelector(int cp) {
        return (cp >= 0xFE00 && cp <= 0xFE0F) || (cp >= 0xE0100 && cp <= 0xE01EF);
    }

    public static Result process(byte[] font) throws IOException {
        if (font.length < 12) {
            throw new IOException("File too short to be a font");
        }
        int version = s32(font, 0);
        if (version == 0x74746366) {
            throw new IOException("Font collections (.ttc) are not supported");
        }
        if (version == 0x774F4646 || version == 0x774F4632) {
            throw new IOException("WOFF fonts are not supported");
        }
        if (version != 0x00010000 && version != 0x4F54544F && version != 0x74727565) {
            throw new IOException("Not a TrueType/OpenType font");
        }
        int numTables = u16(font, 4);
        if (12 + 16 * numTables > font.length) {
            throw new IOException("Broken table directory");
        }
        int cmapOff = -1;
        int cmapLen = 0;
        for (int i = 0; i < numTables; i++) {
            int rec = 12 + 16 * i;
            if (s32(font, rec) == 0x636D6170) {
                cmapOff = s32(font, rec + 8);
                cmapLen = s32(font, rec + 12);
            }
        }
        if (cmapOff < 0 || cmapOff + cmapLen > font.length) {
            throw new IOException("The font has no cmap table");
        }
        TreeMap<Integer, Integer> map = readCmap(font, cmapOff, cmapLen);
        TreeMap<Integer, Integer> base = new TreeMap<>();
        TreeMap<Integer, Integer> variants = new TreeMap<>();
        int emoji = 0;
        for (Map.Entry<Integer, Integer> e : map.entrySet()) {
            int cp = e.getKey();
            if (keepInBase(cp)) {
                base.put(cp, e.getValue());
                if (cp >= 0x1F000) {
                    emoji++;
                }
            } else if (cp > 0x20 && !isVariationSelector(cp)) {
                variants.put(cp, e.getValue());
            }
        }
        if (emoji == 0) {
            throw new IOException("This font has no emoji");
        }
        byte[] cmap = buildCmap(base, variants);
        return new Result(rebuild(font, numTables, cmap), base.size(), variants.size());
    }

    // ---- cmap reading ----------------------------------------------------------------------------

    static TreeMap<Integer, Integer> readCmap(byte[] f, int off, int len) throws IOException {
        int n = u16(f, off + 2);
        TreeMap<Integer, Integer> map = new TreeMap<>();
        // 32-bit subtables first, then BMP ones; the first mapping of a code point wins
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) {
                int rec = off + 4 + 8 * i;
                int platform = u16(f, rec);
                int encoding = u16(f, rec + 2);
                int sub = off + s32(f, rec + 4);
                boolean unicode = platform == 0 || (platform == 3 && (encoding == 1 || encoding == 10));
                if (!unicode || sub < off || sub + 4 > off + len) {
                    continue;
                }
                int format = u16(f, sub);
                if (pass == 0 && format == 12) {
                    readFormat12(f, sub, map);
                } else if (pass == 1 && format == 4) {
                    readFormat4(f, sub, map);
                }
            }
        }
        if (map.isEmpty()) {
            throw new IOException("The font has no Unicode cmap (format 4 or 12)");
        }
        return map;
    }

    static void readFormat12(byte[] f, int sub, TreeMap<Integer, Integer> map) {
        int groups = s32(f, sub + 12);
        for (int g = 0; g < groups; g++) {
            int p = sub + 16 + 12 * g;
            int start = s32(f, p);
            int end = s32(f, p + 4);
            int gid = s32(f, p + 8);
            for (int cp = start; cp <= end && cp <= 0x10FFFF; cp++) {
                int glyph = gid + (cp - start);
                if (glyph != 0) {
                    map.putIfAbsent(cp, glyph);
                }
            }
        }
    }

    static void readFormat4(byte[] f, int sub, TreeMap<Integer, Integer> map) {
        int segCount = u16(f, sub + 6) / 2;
        int ends = sub + 14;
        int starts = ends + 2 * segCount + 2;
        int deltas = starts + 2 * segCount;
        int ranges = deltas + 2 * segCount;
        for (int s = 0; s < segCount; s++) {
            int end = u16(f, ends + 2 * s);
            int start = u16(f, starts + 2 * s);
            int delta = u16(f, deltas + 2 * s);
            int rangePos = ranges + 2 * s;
            int range = u16(f, rangePos);
            for (int cp = start; cp <= end && cp != 0xFFFF; cp++) {
                int glyph;
                if (range == 0) {
                    glyph = (cp + delta) & 0xFFFF;
                } else {
                    int addr = rangePos + range + 2 * (cp - start);
                    if (addr + 2 > f.length) {
                        continue;
                    }
                    glyph = u16(f, addr);
                    if (glyph != 0) {
                        glyph = (glyph + delta) & 0xFFFF;
                    }
                }
                if (glyph != 0) {
                    map.putIfAbsent(cp, glyph);
                }
            }
        }
    }

    // ---- cmap writing ----------------------------------------------------------------------------

    static byte[] buildCmap(TreeMap<Integer, Integer> base, TreeMap<Integer, Integer> variants) {
        Buf f12 = new Buf();
        Buf groups = new Buf();
        int count = 0;
        int start = -1;
        int prev = -2;
        int startGid = 0;
        int prevGid = 0;
        for (Map.Entry<Integer, Integer> e : base.entrySet()) {
            int cp = e.getKey();
            int gid = e.getValue();
            if (cp == prev + 1 && gid == prevGid + 1) {
                prev = cp;
                prevGid = gid;
                continue;
            }
            if (start >= 0) {
                groups.u32(start).u32(prev).u32(startGid);
                count++;
            }
            start = cp;
            prev = cp;
            startGid = gid;
            prevGid = gid;
        }
        if (start >= 0) {
            groups.u32(start).u32(prev).u32(startGid);
            count++;
        }
        f12.u16(12).u16(0).u32(16 + groups.size()).u32(0).u32(count).bytes(groups.toByteArray());

        // format 14: one record for FE0F. Default UVS: every emoji kept in the base cmap (so "emoji + FE0F" also
        // stays with this font); non-default UVS: the characters that are emoji only with FE0F.
        Buf ranges = new Buf();
        int rangeCount = 0;
        int rStart = -1;
        int rPrev = -2;
        for (int cp : base.keySet()) {
            if (cp == FE0F || cp == 0x200D || cp == 0x20E3) {
                continue;
            }
            if (cp == rPrev + 1 && cp - rStart < 256) {
                rPrev = cp;
                continue;
            }
            if (rStart >= 0) {
                ranges.u24(rStart).u8(rPrev - rStart);
                rangeCount++;
            }
            rStart = cp;
            rPrev = cp;
        }
        if (rStart >= 0) {
            ranges.u24(rStart).u8(rPrev - rStart);
            rangeCount++;
        }
        Buf nonDefault = new Buf();
        for (Map.Entry<Integer, Integer> e : variants.entrySet()) {
            nonDefault.u24(e.getKey()).u16(e.getValue());
        }
        int header14 = 10 + 11;
        int defaultOff = header14;
        int defaultLen = 4 + ranges.size();
        int nonDefaultOff = variants.isEmpty() ? 0 : defaultOff + defaultLen;
        Buf f14 = new Buf();
        int len14 = header14 + defaultLen + (variants.isEmpty() ? 0 : 4 + nonDefault.size());
        f14.u16(14).u32(len14).u32(1).u24(FE0F).u32(defaultOff).u32(nonDefaultOff);
        f14.u32(rangeCount).bytes(ranges.toByteArray());
        if (!variants.isEmpty()) {
            f14.u32(variants.size()).bytes(nonDefault.toByteArray());
        }

        // encoding records sorted by platform, then encoding: (0,5) format 14, (3,10) format 12
        int off12 = 4 + 2 * 8;
        int off14 = off12 + f12.size();
        while (off14 % 4 != 0) {
            off14++;
        }
        Buf cmap = new Buf();
        cmap.u16(0).u16(2);
        cmap.u16(0).u16(5).u32(off14);
        cmap.u16(3).u16(10).u32(off12);
        cmap.bytes(f12.toByteArray());
        while (cmap.size() < off14) {
            cmap.u8(0);
        }
        cmap.bytes(f14.toByteArray());
        return cmap.toByteArray();
    }

    // ---- sfnt rebuild ----------------------------------------------------------------------------

    static byte[] rebuild(byte[] font, int numTables, byte[] cmap) throws IOException {
        int[] tags = new int[numTables];
        int[] sums = new int[numTables];
        byte[][] data = new byte[numTables][];
        for (int i = 0; i < numTables; i++) {
            int rec = 12 + 16 * i;
            tags[i] = s32(font, rec);
            sums[i] = s32(font, rec + 4);
            int off = s32(font, rec + 8);
            int len = s32(font, rec + 12);
            if (tags[i] == 0x636D6170) {
                data[i] = cmap;
                sums[i] = checksum(cmap);
            } else {
                if (off < 0 || len < 0 || off + len > font.length) {
                    throw new IOException("Broken table " + i);
                }
                data[i] = new byte[len];
                System.arraycopy(font, off, data[i], 0, len);
            }
        }
        int pow = 1;
        int log = 0;
        while (pow * 2 <= numTables) {
            pow *= 2;
            log++;
        }
        Buf out = new Buf();
        out.u32(s32(font, 0)).u16(numTables).u16(pow * 16).u16(log).u16(numTables * 16 - pow * 16);
        int offset = 12 + 16 * numTables;
        for (int i = 0; i < numTables; i++) {
            out.u32(tags[i]).u32(sums[i]).u32(offset).u32(data[i].length);
            offset += (data[i].length + 3) & ~3;
        }
        int headOff = -1;
        for (int i = 0; i < numTables; i++) {
            if (tags[i] == 0x68656164 && data[i].length >= 12) {
                headOff = out.size();
            }
            out.bytes(data[i]);
            while (out.size() % 4 != 0) {
                out.u8(0);
            }
        }
        byte[] result = out.toByteArray();
        if (headOff >= 0) {
            // head.checkSumAdjustment = 0xB1B0AFBA - checksum of the whole font with the field zeroed
            put32(result, headOff + 8, 0);
            put32(result, headOff + 8, 0xB1B0AFBA - checksum(result));
        }
        return result;
    }

    static void put32(byte[] d, int p, int v) {
        d[p] = (byte) (v >>> 24);
        d[p + 1] = (byte) (v >>> 16);
        d[p + 2] = (byte) (v >>> 8);
        d[p + 3] = (byte) v;
    }

    static int checksum(byte[] d) {
        int sum = 0;
        for (int i = 0; i < d.length; i += 4) {
            int v = 0;
            for (int k = 0; k < 4; k++) {
                v = (v << 8) | (i + k < d.length ? d[i + k] & 0xFF : 0);
            }
            sum += v;
        }
        return sum;
    }

    static int u16(byte[] d, int p) {
        return ((d[p] & 0xFF) << 8) | (d[p + 1] & 0xFF);
    }

    static int s32(byte[] d, int p) {
        return ((d[p] & 0xFF) << 24) | ((d[p + 1] & 0xFF) << 16) | ((d[p + 2] & 0xFF) << 8) | (d[p + 3] & 0xFF);
    }

    /** Minimal big-endian byte builder. */
    static final class Buf {
        private byte[] b = new byte[1024];
        private int n;

        private void need(int k) {
            if (n + k > b.length) {
                byte[] nb = new byte[Math.max(b.length * 2, n + k)];
                System.arraycopy(b, 0, nb, 0, n);
                b = nb;
            }
        }

        Buf u8(int v) {
            need(1);
            b[n++] = (byte) v;
            return this;
        }

        Buf u16(int v) {
            return u8(v >> 8).u8(v);
        }

        Buf u24(int v) {
            return u8(v >> 16).u8(v >> 8).u8(v);
        }

        Buf u32(int v) {
            return u16(v >>> 16).u16(v & 0xFFFF);
        }

        Buf bytes(byte[] d) {
            need(d.length);
            System.arraycopy(d, 0, b, n, d.length);
            n += d.length;
            return this;
        }

        int size() {
            return n;
        }

        byte[] toByteArray() {
            byte[] r = new byte[n];
            System.arraycopy(b, 0, r, 0, n);
            return r;
        }
    }
}
