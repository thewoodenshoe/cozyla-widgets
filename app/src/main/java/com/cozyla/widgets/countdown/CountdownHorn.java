package com.cozyla.widgets.countdown;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

final class CountdownHorn {
    static final int RATE = 24000;

    private CountdownHorn() {
    }

    static void play(Context context, BroadcastReceiver.PendingResult result) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                Vibrator vibrator = app.getSystemService(Vibrator.class);
                if (vibrator != null && vibrator.hasVibrator()) {
                    long[] pattern = {0, 400, 160, 700};
                    if (Build.VERSION.SDK_INT >= 26) {
                        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                    } else {
                        vibrator.vibrate(pattern, -1);
                    }
                }
            } catch (RuntimeException e) {
                Log.w("Countdown", "Vibration unavailable", e);
            }
            try {
                sound(alert(app));
            } catch (RuntimeException e) {
                Log.w("Countdown", "Timer alert unavailable", e);
            } finally {
                if (result != null) {
                    result.finish();
                }
            }
        }, "CountdownHorn").start();
    }

    private static short[] alert(Context context) {
        try (InputStream input = context.getAssets().open("countdown_alert.pcm")) {
            return readAlert(input);
        } catch (IOException unavailable) {
            return samples();
        }
    }

    // Local builds may include raw mono PCM. Bound playback to fit the receiver lifetime.
    static short[] readAlert(InputStream input) throws IOException {
        byte[] bytes = new byte[8 * RATE * 2];
        int length = 0;
        while (length < bytes.length) {
            int read = input.read(bytes, length, bytes.length - length);
            if (read < 0) {
                break;
            }
            length += read;
        }
        if (length == 0 || length % 2 != 0 || input.read() != -1) {
            return samples();
        }
        short[] pcm = new short[length / 2];
        ByteBuffer.wrap(bytes, 0, length).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
        return pcm;
    }

    private static void sound(short[] data) {
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.length * 2)
                .build();
        try {
            if (track.write(data, 0, data.length) != data.length) {
                Log.w("Countdown", "Incomplete timer audio buffer");
                return;
            }
            track.play();
            SystemClock.sleep(data.length * 1000L / RATE + 250);
        } finally {
            track.release();
        }
    }

    // Two brass-like notes with a short attack and release, separated by a rest.
    static short[] samples() {
        short[] data = new short[RATE * 14 / 10];
        for (int i = 0; i < data.length; i++) {
            double t = (double) i / RATE;
            double envelope = t < .56 ? Math.min(t / .02, (.4 - t) / .06)
                    : Math.min((t - .56) / .02, (1.4 - t) / .1);
            double wave = horn(t * 2 * Math.PI * 392) + horn(t * 2 * Math.PI * 494);
            data[i] = (short) (8200 * Math.max(0, Math.min(1, envelope)) * wave);
        }
        return data;
    }

    private static double horn(double phase) {
        return Math.sin(phase) + .48 * Math.sin(2 * phase) + .26 * Math.sin(3 * phase)
                + .11 * Math.sin(4 * phase);
    }
}
