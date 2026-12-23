package Z;

import android.media.MediaCodec;
import android.media.MediaCrypto;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.SystemClock;
import android.view.Surface;
import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.Video;
import com.windukk.mod.Main;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import ni.shikatu.kotlin.collections.CollectionsKt;

public abstract class wo {
    public static short[] a(Video video, BooleanSupplier booleanSupplier) throws Throwable {
        v4 v4Var = v4.a;
        ArrayList a = v4Var.a((Aweme) null, video);
        ArrayList a2 = v4Var.a(video);
        ArrayList arrayList = new ArrayList();
        int size = a2.size();
        int i = 0;
        while (i < size) {
            Object obj = a2.get(i);
            i++;
            if (((o3) obj).b()) {
                arrayList.add(obj);
            }
        }
        List sortedWith = CollectionsKt.sortedWith(CollectionsKt.plus(a, arrayList), new bs());
        v4 v4Var2 = v4.a;
        List plus = CollectionsKt.plus(v4Var2.b(video), v4Var2.c(video));
        ArrayList arrayList2 = new ArrayList();
        for (Object obj2 : plus) {
            ci ciVar = ((o3) obj2).f;
            if (ciVar == ci.a || ciVar == ci.c) {
                arrayList2.add(obj2);
            }
        }
        List sortedWith2 = CollectionsKt.sortedWith(arrayList2, new cs());
        ArrayList arrayList3 = new ArrayList();
        Iterator it = sortedWith.iterator();
        while (it.hasNext()) {
            CollectionsKt.addAll(arrayList3, v4.d((o3) it.next()));
        }
        List distinct = CollectionsKt.distinct(arrayList3);
        ArrayList arrayList4 = new ArrayList();
        Iterator it2 = sortedWith2.iterator();
        while (it2.hasNext()) {
            CollectionsKt.addAll(arrayList4, v4.d((o3) it2.next()));
        }
        List distinct2 = CollectionsKt.distinct(arrayList4);
        List distinct3 = CollectionsKt.distinct(CollectionsKt.plus(CollectionsKt.plus(CollectionsKt.plus(CollectionsKt.take(distinct, 2), CollectionsKt.take(distinct2, 1)), CollectionsKt.drop(distinct, 2)), CollectionsKt.drop(distinct2, 1)));
        Throwable e = new IOException("No video audio URL");
        File createTempFile = File.createTempFile("banner_audio_", ".media", Main.getApplicationContext().getCacheDir());
        try {
            long elapsedRealtime = SystemClock.elapsedRealtime() + 60000;
            for (int i2 = 0; i2 < Math.min(3, distinct3.size()); i2++) {
                if (Thread.currentThread().isInterrupted() || booleanSupplier.getAsBoolean()) {
                    throw new CancellationException();
                }
                if (SystemClock.elapsedRealtime() <= elapsedRealtime) {
                    try {
                        a((String) distinct3.get(i2), createTempFile, booleanSupplier, elapsedRealtime);
                        return a(createTempFile, booleanSupplier, elapsedRealtime);
                    } catch (CancellationException e2) {
                        throw e2;
                    } catch (Exception e3) {
                        e = e3;
                    }
                } else {
                    throw new IOException("Audio timeout");
                }
            }
            throw e;
        } finally {
            createTempFile.delete();
        }
    }

    public static void a(String str, File file, BooleanSupplier booleanSupplier, long deadline) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(str).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(3000);
        connection.setRequestProperty("User-Agent", "TikTok");
        connection.setRequestProperty("Accept-Encoding", "identity");
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            long length = connection.getContentLengthLong();
            if (length > 50331648L) {
                throw new IOException("Audio source too large");
            }
            try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(file)) {
                byte[] buffer = new byte[32768];
                int total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (Thread.currentThread().isInterrupted() || booleanSupplier.getAsBoolean()) {
                        throw new CancellationException();
                    }
                    if (SystemClock.elapsedRealtime() > deadline) {
                        throw new IOException("Audio timeout");
                    }
                    total += read;
                    if (total > 50331648) {
                        throw new IOException("Audio source too large");
                    }
                    output.write(buffer, 0, read);
                }
                if (total == 0 || (length > 0 && total != length)) {
                    throw new IOException("Incomplete audio source");
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Decodes the audio track of a file to mono 11025 Hz 16-bit samples, at most ten minutes of them. */
    public static short[] a(File file, BooleanSupplier cancelled, long deadline) throws IOException {
        MediaExtractor extractor = new MediaExtractor();
        MediaCodec decoder = null;
        boolean started = false;
        try {
            extractor.setDataSource(file.getAbsolutePath());
            MediaFormat track = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat format = extractor.getTrackFormat(i);
                String mime = format.getString("mime");
                if (mime != null && mime.startsWith("audio/")) {
                    extractor.selectTrack(i);
                    track = format;
                    break;
                }
            }
            if (track == null) {
                throw new IOException("No audio track");
            }
            if (track.containsKey("durationUs") && track.getLong("durationUs") > 600000000L) {
                throw new IOException("Video exceeds analysis limit");
            }
            decoder = MediaCodec.createDecoderByType(track.getString("mime"));
            decoder.configure(track, (Surface) null, (MediaCrypto) null, 0);
            decoder.start();
            started = true;
            int sampleRate = track.getInteger("sample-rate");
            int channels = track.getInteger("channel-count");
            int encoding = 2;
            short[] samples = new short[110250];
            int count = 0;
            boolean firstBuffer = true;
            boolean inputDone = false;
            boolean outputDone = false;
            double sum = 0.0d;
            double filled = 0.0d;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            while (!outputDone) {
                if (Thread.currentThread().isInterrupted() || cancelled.getAsBoolean()) {
                    throw new CancellationException();
                }
                if (SystemClock.elapsedRealtime() > deadline) {
                    throw new IOException("Audio decode timeout");
                }
                if (!inputDone) {
                    int inputIndex = decoder.dequeueInputBuffer(10000L);
                    if (inputIndex >= 0) {
                        ByteBuffer input = decoder.getInputBuffer(inputIndex);
                        if (input == null) {
                            throw new IOException("Missing decoder input");
                        }
                        input.clear();
                        int size = extractor.readSampleData(input, 0);
                        if (size < 0) {
                            decoder.queueInputBuffer(inputIndex, 0, 0, 0L, 4);
                            inputDone = true;
                        } else {
                            decoder.queueInputBuffer(inputIndex, 0, size, extractor.getSampleTime(), 0);
                            extractor.advance();
                        }
                    }
                }
                int outputIndex = decoder.dequeueOutputBuffer(info, 10000L);
                if (outputIndex == -2) {
                    MediaFormat format = decoder.getOutputFormat();
                    sampleRate = format.getInteger("sample-rate");
                    channels = format.getInteger("channel-count");
                    if (format.containsKey("pcm-encoding")) {
                        encoding = format.getInteger("pcm-encoding");
                    }
                    if (encoding != 2 && encoding != 4) {
                        throw new IOException("Unsupported PCM encoding");
                    }
                    continue;
                }
                if (outputIndex < 0) {
                    continue;
                }
                ByteBuffer pcm = decoder.getOutputBuffer(outputIndex);
                if (info.size > 0 && pcm != null) {
                    if (sampleRate < 11025 || channels < 1 || channels > 8) {
                        throw new IOException("Unsupported audio format");
                    }
                    pcm.position(info.offset);
                    pcm.limit(info.offset + info.size);
                    pcm.order(ByteOrder.LITTLE_ENDIAN);
                    if (firstBuffer && info.presentationTimeUs > 0) {
                        if (info.presentationTimeUs > 5000000) {
                            throw new IOException("Audio timestamp offset");
                        }
                        int silence = (int) (info.presentationTimeUs * 11025 / 1000000);
                        for (int i = 0; i < silence; i++) {
                            samples = ensureRoom(samples, count);
                            samples[count++] = 0;
                        }
                    }
                    firstBuffer = false;
                    int frames = pcm.remaining() / ((encoding == 4 ? 4 : 2) * channels);
                    for (int frame = 0; frame < frames; frame++) {
                        double value = 0.0d;
                        for (int channel = 0; channel < channels; channel++) {
                            value += encoding == 4 ? pcm.getFloat() : pcm.getShort() / 32768.0d;
                        }
                        if (info.presentationTimeUs + frame * 1000000L / sampleRate < 0) {
                            continue;
                        }
                        value /= channels;
                        double remaining = 11025.0d;
                        while (remaining > 1.0E-6d) {
                            double part = Math.min(remaining, sampleRate - filled);
                            sum += value * part;
                            filled += part;
                            remaining -= part;
                            if (filled >= sampleRate - 1.0E-6d) {
                                samples = ensureRoom(samples, count);
                                samples[count++] = (short) (int) Math.max(-32768L, Math.min(32767L, Math.round(sum / sampleRate * 32767.0d)));
                                sum = 0.0d;
                                filled = 0.0d;
                            }
                        }
                    }
                }
                outputDone = (info.flags & 4) != 0;
                decoder.releaseOutputBuffer(outputIndex, false);
            }
            return Arrays.copyOf(samples, count);
        } finally {
            try {
                if (decoder != null) {
                    try {
                        if (started) {
                            decoder.stop();
                        }
                    } finally {
                        decoder.release();
                    }
                }
            } finally {
                extractor.release();
            }
        }
    }

    // Inlined at both uses in the bytecode.
    private static short[] ensureRoom(short[] samples, int count) {
        if (count >= 6615000) {
            throw new IllegalStateException("Audio exceeds analysis limit");
        }
        return count == samples.length ? Arrays.copyOf(samples, Math.min(6615000, samples.length * 2)) : samples;
    }
}
