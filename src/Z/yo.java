package Z;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.concurrent.CancellationException;

public final class yo {
    public final to[] a;
    public final long[] b;
    public final int[] c;
    public final long[] d;

    public yo(to[] toVarArr, long[] jArr, int[] iArr, long[] jArr2) {
        this.c = iArr;
        this.d = jArr2;
        this.a = toVarArr;
        this.b = jArr;
    }

    public static yo a(ArrayList arrayList) {
        int i;
        int i2;
        long[] jArr;
        int i3;
        long[] jArr2;
        int min = Math.min(arrayList.size(), 32767);
        to[] toVarArr = new to[min];
        long[] jArr3 = new long[1024];
        int[] iArr = new int[uo.d];
        long[] jArr4 = new long[1024];
        int i4 = 0;
        Integer num = 0;
        int i5 = 0;
        int i6 = 0;
        int i7 = 0;
        while (true) {
            if (i5 < min) {
                to toVar = (to) arrayList.get(i5);
                if (toVar == null) {
                    i = min;
                } else if (uo.a(toVar)) {
                    toVarArr[i5] = toVar;
                    HashMap hashMap = new HashMap();
                    int i8 = toVar.b >= 2000 ? 3 : 1;
                    int i9 = i4;
                    while (i9 < toVar.a.length / 6) {
                        Integer num2 = num;
                        if (toVar.b >= 2000) {
                            int i10 = 0;
                            while (i10 < 4) {
                                int b = uo.b(toVar, i9, i10, 1000);
                                if (b < 0) {
                                    i3 = min;
                                    jArr2 = jArr3;
                                } else {
                                    int i11 = (-1) - b;
                                    i3 = min;
                                    int intValue = ((Integer) hashMap.getOrDefault(Integer.valueOf(i11), num2)).intValue();
                                    jArr2 = jArr3;
                                    if (intValue < 12) {
                                        hashMap.put(Integer.valueOf(i11), Integer.valueOf(intValue + 1));
                                        i7++;
                                        if (i7 == jArr4.length) {
                                            jArr4 = Arrays.copyOf(jArr4, i7 * 2);
                                        }
                                        long[] jArr5 = jArr4;
                                        jArr5[i7] = ((long) iArr[b] << 32) | ((long) i5 << 16) | i9;
                                        iArr[b] = i7;
                                        jArr4 = jArr5;
                                    }
                                }
                                i10++;
                                min = i3;
                                jArr3 = jArr2;
                            }
                        }
                        int i12 = min;
                        jArr3 = jArr3;
                        int i13 = 0;
                        while (i13 < 6) {
                            int i14 = 0;
                            while (i14 < 2) {
                                int a = uo.a(toVar, i9, i13, i14);
                                if (a < 0) {
                                    i2 = i13;
                                    jArr = jArr4;
                                } else {
                                    i2 = i13;
                                    int intValue2 = ((Integer) hashMap.getOrDefault(Integer.valueOf(a), num2)).intValue();
                                    jArr = jArr4;
                                    if (intValue2 < 12) {
                                        hashMap.put(Integer.valueOf(a), Integer.valueOf(intValue2 + 1));
                                        if (i6 == jArr3.length) {
                                            jArr3 = Arrays.copyOf(jArr3, i6 * 2);
                                        }
                                        long[] jArr6 = jArr3;
                                        jArr6[i6] = ((long) a << 32) | ((long) i5 << 16) | i9;
                                        i6++;
                                        jArr3 = jArr6;
                                    }
                                }
                                i14++;
                                i13 = i2;
                                jArr4 = jArr;
                            }
                            i13++;
                        }
                        i9 += i8;
                        num = num2;
                        min = i12;
                    }
                    i = min;
                } else {
                    i = min;
                }
                i5++;
                num = num;
                min = i;
                i4 = 0;
            } else {
                long[] copyOf = Arrays.copyOf(jArr3, i6);
                Arrays.sort(copyOf);
                return new yo(toVarArr, copyOf, iArr, Arrays.copyOf(jArr4, i7 + 1));
            }
        }
    }

    public static boolean b(xo xoVar, xo xoVar2) {
        return !(xoVar.e && xoVar2.e) && (Math.min(xoVar.c, xoVar2.c) - Math.max(xoVar.b, xoVar2.b)) * 2 > Math.min(xoVar.c - xoVar.b, xoVar2.c - xoVar2.b);
    }

    public final ArrayList a(to toVar) {
        to toVar2;
        ArrayList arrayList = new ArrayList();
        if (this.b.length == 0) {
            return arrayList;
        }
        int length = this.a.length;
        com.windukk.mod.hooks.audioskip.a[] aVarArr = new com.windukk.mod.hooks.audioskip.a[length];
        int[] iArr = new int[(toVar.a.length / 6) + 5];
        a(toVar, aVarArr, 1000);
        int i = 0;
        while (i < this.a.length) {
            com.windukk.mod.hooks.audioskip.a aVar = aVarArr[i];
            if (aVar == null) {
                toVar2 = toVar;
            } else {
                toVar2 = toVar;
                a(toVar2, i, aVar, iArr, 1000, false, arrayList);
                for (int i2 = 800; i2 <= 1250; i2 += 25) {
                    if (i2 != 1000) {
                        a(toVar2, i, aVarArr[i], iArr, i2, false, arrayList);
                    }
                }
            }
            i++;
            toVar = toVar2;
        }
        yo yoVar = this;
        to toVar3 = toVar;
        int i3 = 800;
        while (yoVar.d.length > 1 && i3 <= 1250) {
            if (i3 != 1000) {
                for (int i4 = 0; i4 < length; i4++) {
                    com.windukk.mod.hooks.audioskip.a aVar2 = aVarArr[i4];
                    if (aVar2 != null) {
                        aVar2.b = 0;
                    }
                }
                a(toVar3, aVarArr, i3);
                int i5 = 0;
                while (i5 < yoVar.a.length) {
                    com.windukk.mod.hooks.audioskip.a aVar3 = aVarArr[i5];
                    if (aVar3 != null) {
                        yoVar.a(toVar3, i5, aVar3, iArr, i3, true, arrayList);
                    }
                    i5++;
                    yoVar = this;
                }
            }
            i3 += (i3 < 900 || i3 >= 1150) ? 10 : 25;
            yoVar = this;
        }
        arrayList.sort(new Comparator() {
            @Override
            public final int compare(Object obj, Object obj2) {
                return yo.a((xo) obj, (xo) obj2);
            }
        });
        return arrayList;
    }

    public static  int a(xo xoVar, xo xoVar2) {
        long j = xoVar.b;
        long j2 = xoVar2.b;
        return j != j2 ? Long.compare(j, j2) : Integer.compare(xoVar.a, xoVar2.a);
    }

    /**
     * Looks for template {@code index} in the fingerprint {@code source}, assuming the audio plays at rate / 1000.
     * Every hit is a (source frame << 16 | template frame) pair that votes for a start offset; the best offsets are
     * then scored, refined to the exact rate and added to {@code matches} unless a better overlapping match exists.
     */
    public final void a(to source, int index, com.windukk.mod.hooks.audioskip.a hits, int[] votes, int rate, boolean strict, ArrayList matches) {
        to template = this.a[index];
        if (rate != 1000 && template.b < 2000) {
            return;
        }
        int templateFrames = template.a.length / 6;
        int needed = strict ? 5 : Math.min(24, templateFrames / 2);
        if (hits.b < needed) {
            return;
        }
        int[] unused = uo.a;
        int half = rate / 2;
        int length = ((templateFrames + 3) * 1000 + half) / rate;
        int span = length - 3;
        int sourceFrames = source.a.length / 6;
        if (sourceFrames < length - 5) {
            return;
        }
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException();
        }
        int offsets = sourceFrames - span + 5;
        Arrays.fill(votes, 0, offsets, 0);
        boolean found = false;
        for (int i = 0; i < hits.b; i++) {
            int hit = hits.a[i];
            int frame = hit & 65535;
            int start = (hit >>> 16) - (((frame + 2) * 1000 + half) / rate - 2);
            int quarter = 1 << (frame * 4 / templateFrames + 16);
            for (int offset = Math.max(0, start + 1); offset <= start + 3 && offset < offsets; offset++) {
                int vote = (votes[offset] | quarter) + 1;
                votes[offset] = vote;
                if ((vote & 65535) >= needed && (!strict || Integer.bitCount(vote >>> 16) >= 3)) {
                    found = true;
                }
            }
        }
        if (!found) {
            return;
        }
        int accepted = 0;
        for (int attempt = 0; attempt < 24 && accepted < 8; attempt++) {
            int bestVotes = needed - 1;
            int best = -1;
            for (int offset = 0; offset < offsets; offset++) {
                int vote = votes[offset];
                int count = vote & 65535;
                if (count > bestVotes && (!strict || Integer.bitCount(vote >>> 16) >= 3)) {
                    bestVotes = count;
                    best = offset;
                }
            }
            if (best < 0) {
                return;
            }
            int position = best - 2;
            int score = uo.a(source, template, position, rate, strict);
            int matchedRate = rate;
            if (rate != 1000 && score > 0) {
                long count = 0;
                long sumTemplate = 0;
                long sumSource = 0;
                long sumTemplateSquared = 0;
                long sumProduct = 0;
                for (int i = 0; i < hits.b; i++) {
                    int hit = hits.a[i];
                    int templateFrame = hit & 65535;
                    int sourceFrame = hit >>> 16;
                    if (Math.abs(sourceFrame - position - (((templateFrame + 2) * 1000 + half) / rate - 2)) <= 3) {
                        long x = templateFrame;
                        long y = sourceFrame;
                        sumTemplate += x;
                        sumSource += y;
                        sumTemplateSquared += x * x;
                        sumProduct += x * y;
                        count++;
                    }
                }
                int exactRate = rate;
                long slope = sumProduct * count - sumSource * sumTemplate;
                if (count >= 6 && slope > 0) {
                    exactRate = (int) Math.round((count * sumTemplateSquared - sumTemplate * sumTemplate) * 1000.0d / slope);
                    exactRate = Math.max(800, Math.min(1250, Math.max(rate - 13, Math.min(rate + 13, exactRate))));
                }
                int middle = (templateFrames / 2 + 2) * 1000;
                int exactHalf = exactRate / 2;
                int exactPosition = (half + middle) / rate - 2 + position - ((middle + exactHalf) / exactRate - 2);
                int exactScore = uo.a(source, template, exactPosition, exactRate, strict);
                if (exactScore >= score && exactPosition >= -2 && ((templateFrames + 3) * 1000 + exactHalf) / exactRate - 3 + exactPosition <= sourceFrames + 2) {
                    score = exactScore;
                    position = exactPosition;
                    matchedRate = exactRate;
                }
            }
            int skip;
            if (score > 0) {
                long startMs = Math.max(0L, (long) (position * 256) * 1000 / 11025);
                long endMs = (template.b * 1000 + matchedRate / 2) / matchedRate + startMs;
                xo match = new xo(index, startMs, endMs, score, rate == 1000);
                boolean covered = false;
                for (Object item : matches) {
                    xo other = (xo) item;
                    if (b(other, match) && other.d >= match.d) {
                        covered = true;
                        break;
                    }
                }
                if (!covered) {
                    for (int i = matches.size() - 1; i >= 0; i--) {
                        if (b((xo) matches.get(i), match)) {
                            matches.remove(i);
                        }
                    }
                    matches.add(match);
                }
                accepted++;
                skip = Math.max(8, span / 2);
            } else {
                skip = 3;
            }
            Arrays.fill(votes, Math.max(0, best - skip), Math.min(offsets, best + skip + 1), 0);
        }
    }

    public final void a(to toVar, com.windukk.mod.hooks.audioskip.a[] aVarArr, int i) {
        int i2;
        int i3;
        int i4;
        long j;
        char c;
        char c2;
        boolean z = i != 1000;
        int i5 = Math.abs(i + (-1000)) <= 150 ? 1 : 0;
        int i6 = 0;
        while (true) {
            int i7 = 6;
            if (i6 >= toVar.a.length / 6) {
                return;
            }
            if ((i6 & 255) == 0 && Thread.currentThread().isInterrupted()) {
                throw new CancellationException();
            }
            long j2 = 65535;
            int i8 = 65535;
            char c3 = 16;
            int i9 = 2;
            char c4 = ' ';
            if (z) {
                int i10 = i5;
                while (i10 < 4) {
                    int b = uo.b(toVar, i6, i10, i);
                    if (b >= 0) {
                        int i11 = this.c[b];
                        while (i11 != 0) {
                            long j3 = this.d[i11];
                            int i12 = i5;
                            int i13 = ((int) (j3 >>> 16)) & i8;
                            if (aVarArr[i13] == null) {
                                aVarArr[i13] = new com.windukk.mod.hooks.audioskip.a();
                            }
                            aVarArr[i13].a(i6, (int) (j3 & 65535));
                            i11 = (int) (this.d[i11] >>> 32);
                            i8 = i8;
                            i5 = i12;
                            i10 = i10;
                        }
                    }
                    i10++;
                    i8 = i8;
                    i5 = i5;
                }
                i2 = i5;
                i3 = 1;
            } else {
                i2 = i5;
                int i14 = 65535;
                i3 = 1;
                int i15 = 0;
                while (i15 < i7) {
                    int i16 = 0;
                    while (i16 < i9) {
                        int a = uo.a(toVar, i6, i15, i16);
                        if (a >= 0) {
                            i4 = i14;
                            int length = this.b.length;
                            j = j2;
                            long j4 = (long) a << c4;
                            int i17 = 0;
                            while (i17 < length) {
                                int i18 = (i17 + length) >>> 1;
                                char c5 = c3;
                                if (this.b[i18] < j4) {
                                    i17 = i18 + 1;
                                } else {
                                    length = i18;
                                }
                                c3 = c5;
                            }
                            c = c3;
                            while (true) {
                                long[] jArr = this.b;
                                if (i17 >= jArr.length) {
                                    c2 = c4;
                                    break;
                                }
                                long j5 = jArr[i17];
                                c2 = c4;
                                if (((int) (j5 >> c2)) == a) {
                                    int i19 = ((int) (j5 >>> c)) & i4;
                                    if (aVarArr[i19] == null) {
                                        aVarArr[i19] = new com.windukk.mod.hooks.audioskip.a();
                                    }
                                    aVarArr[i19].a(i6, (int) (j5 & j));
                                    i17++;
                                    c4 = c2;
                                } else {
                                    break;
                                }
                            }
                        } else {
                            i4 = i14;
                            j = j2;
                            c = c3;
                            c2 = c4;
                        }
                        i16++;
                        c4 = c2;
                        i14 = i4;
                        j2 = j;
                        c3 = c;
                        i9 = 2;
                    }
                    i15++;
                    c3 = c3;
                    i7 = 6;
                    i9 = 2;
                }
            }
            i6 += z ? 2 : i3;
            i5 = i2;
        }
    }
}
