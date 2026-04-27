package net.npaka.mediaplayerex;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import com.keitaiwiki.music.MA3Sampler;
import com.keitaiwiki.music.MLD;
import com.keitaiwiki.music.MLDPlayer;
import com.keitaiwiki.music.Sampler;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MLDMediaPlayer {

    private static final float SAMPLE_RATE = 89515.79F;

    private AudioTrack audioTrack;
    private MLDPlayer mldPlayer;
    private Thread thread;

    private volatile boolean playing = false;
    private volatile boolean looping = false;
    private float volume = 1.0f;

    public static MLDMediaPlayer create(Context ctx, int resId) {
        try {
            byte[] data = readAll(ctx.getResources().openRawResource(resId));

            MLD mld = new MLD(data);
            MA3Sampler sampler = new MA3Sampler();

            MLDPlayer player = new MLDPlayer(mld, (Sampler) sampler, SAMPLE_RATE);

            int min = AudioTrack.getMinBufferSize(
                    (int) SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
            );

            int bufferSize = Math.max(min * 4, 32768);

            AudioTrack track;

            if (Build.VERSION.SDK_INT >= 23) {
                track = new AudioTrack.Builder()
                        .setAudioAttributes(
                                new AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                        .build()
                        )
                        .setAudioFormat(
                                new AudioFormat.Builder()
                                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                        .setSampleRate((int) SAMPLE_RATE)
                                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                                        .build()
                        )
                        .setBufferSizeInBytes(bufferSize)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
            } else {
                track = new AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        (int) SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_STEREO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize,
                        AudioTrack.MODE_STREAM
                );
            }

            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                throw new RuntimeException("AudioTrack init failed");
            }

            MLDMediaPlayer mp = new MLDMediaPlayer();
            mp.audioTrack = track;
            mp.mldPlayer = player;

            return mp;

        } catch (Exception e) {
            throw new RuntimeException("MLD load failed", e);
        }
    }

    // =========================
    // PLAY (FIXED TIMING LOOP)
    // =========================
    public synchronized void start() {
        if (playing) return;

        playing = true;

        thread = new Thread(() -> {

            audioTrack.play();
            mldPlayer.reset();

            final int FRAMES = 1024;

            float[] floatBuf = new float[FRAMES * 2];
            byte[] byteBuf = new byte[FRAMES * 4];

            // 🔥 REAL-TIME CLOCK (THIS FIXES STAGGERING)
            final long frameTimeNs =
                    (long) ((FRAMES / SAMPLE_RATE) * 1_000_000_000L);

            long nextTime = System.nanoTime();

            while (playing) {

                long now = System.nanoTime();

                // 🔥 HARD SYNC TO AUDIO CLOCK
                if (now < nextTime) {
                    SystemClock.sleep((nextTime - now) / 1_000_000L);
                    continue;
                }

                nextTime += frameTimeNs;

                int frames = mldPlayer.render(floatBuf, 0, FRAMES);

                if (frames <= 0) {
                    if (looping) {
                        mldPlayer.reset();
                        nextTime = System.nanoTime();
                        continue;
                    } else {
                        break;
                    }
                }

                int samples = frames * 2;

                // float → PCM16
                for (int i = 0; i < samples; i++) {
                    float s = floatBuf[i] * volume;

                    if (s > 1f) s = 1f;
                    if (s < -1f) s = -1f;

                    short pcm = (short) (s * 32767);

                    byteBuf[i * 2] = (byte) (pcm & 0xff);
                    byteBuf[i * 2 + 1] = (byte) ((pcm >> 8) & 0xff);
                }

                int offset = 0;
                int total = samples * 2;

                while (offset < total && playing) {

                    int w;

                    if (Build.VERSION.SDK_INT >= 23) {
                        w = audioTrack.write(
                                byteBuf,
                                offset,
                                total - offset,
                                AudioTrack.WRITE_BLOCKING
                        );
                    } else {
                        w = audioTrack.write(
                                byteBuf,
                                offset,
                                total - offset
                        );
                    }

                    if (w <= 0) {
                        break;
                    }

                    offset += w;
                }
            }

            try {
                audioTrack.stop();
            } catch (Exception ignored) {}

        }, "MLD-AudioThread");

        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    public boolean isPlaying() {
        return playing;
    }

    // =========================
    // STOP
    // =========================
    public synchronized void stop() {
        playing = false;

        if (thread != null) {
            thread.interrupt();
            thread = null;
        }

        try {
            audioTrack.pause();
            audioTrack.flush();
        } catch (Exception ignored) {}

        if (mldPlayer != null) {
            mldPlayer.reset();
        }
    }

    // =========================
    // RELEASE
    // =========================
    public void release() {
        stop();

        if (audioTrack != null) {
            audioTrack.release();
            audioTrack = null;
        }
    }

    public void setLooping(boolean loop) {
        this.looping = loop;
    }

    public void setVolume(float v) {
        volume = Math.max(0f, Math.min(1f, v));
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int r;
        while ((r = is.read(buf)) != -1) {
            baos.write(buf, 0, r);
        }
        is.close();
        return baos.toByteArray();
    }
}