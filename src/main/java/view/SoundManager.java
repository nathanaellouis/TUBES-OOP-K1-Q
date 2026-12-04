package view;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * [Bonus kreativitas] Pemutar lagu dan efek suara.
 *
 * Semua suara dicampur sendiri lalu dikirim ke SATU jalur audio (SourceDataLine) oleh satu thread,
 * jadi banyak efek bisa bunyi bersamaan tanpa kehabisan jalur audio di Windows/Mac.
 * File: assets/audio/*.wav (PCM 16-bit mono 22050 Hz). Kalau perangkat audio tidak ada,
 * game tetap jalan tanpa suara.
 */
public final class SoundManager {
    private static final float RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final int CHUNK = 512;                 // ~23 ms per tulis
    private static final float MUSIC_GAIN = 0.55f;
    private static final float SFX_GAIN = 0.8f;
    private static final float FADE_SECONDS = 0.35f;
    private static final int MAX_SAME_SFX = 3;            // batas efek sama yang bunyi bersamaan

    /** Satu suara yang sedang diputar. */
    private static final class Voice {
        final String name;
        final short[] data;
        final boolean loop;
        final float gain;
        int pos;
        float fade = 1f;
        float fadeStep = 0f;   // > 0 fade in, < 0 fade out

        Voice(String name, short[] data, boolean loop, float gain) {
            this.name = name;
            this.data = data;
            this.loop = loop;
            this.gain = gain;
        }
    }

    private final Map<String, short[]> clips = new HashMap<>();
    private final List<Voice> voices = new ArrayList<>();
    private final Map<String, Integer> savedMusicPos = new HashMap<>();
    private final Object lock = new Object();
    private Voice music;
    private SourceDataLine line;
    private volatile boolean running;
    private volatile boolean enabled;
    private static final boolean LOG = Boolean.getBoolean("nangor.audioLog");

    public SoundManager() {
        this(Path.of("assets", "audio"));
    }

    public SoundManager(Path dir) {
        this(dir, true);
    }

    /** openLine = false hanya untuk pengujian tanpa perangkat audio (campuran dihitung lewat mix()). */
    SoundManager(Path dir, boolean openLine) {
        loadAll(dir);
        if (!openLine) {
            enabled = true;
            return;
        }
        try {
            line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, CHUNK * 2 * 6);
            line.start();
            running = true;
            enabled = true;
            Thread t = new Thread(this::mixLoop, "audio-mixer");
            t.setDaemon(true);
            t.start();
        } catch (Exception | LinkageError e) {
            System.err.println("Audio tidak tersedia, game berjalan tanpa suara: " + e.getMessage());
            line = null;
        }
    }

    private void loadAll(Path dir) {
        File[] files = dir.toFile().listFiles((d, n) -> n.toLowerCase().endsWith(".wav"));
        if (files == null) {
            System.err.println("Folder audio tidak ditemukan: " + dir.toAbsolutePath());
            return;
        }
        for (File f : files) {
            try {
                clips.put(f.getName().substring(0, f.getName().length() - 4), read(f.toPath()));
            } catch (Exception e) {
                System.err.println("Gagal memuat audio " + f + ": " + e.getMessage());
            }
        }
    }

    /** Baca WAV dan ubah ke format mixer (16-bit mono 22050 Hz) kalau perlu. */
    private static short[] read(Path file) throws Exception {
        try (AudioInputStream in0 = AudioSystem.getAudioInputStream(file.toFile());
             AudioInputStream in = in0.getFormat().matches(FORMAT) ? in0 : AudioSystem.getAudioInputStream(FORMAT, in0)) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            in.transferTo(buf);
            ByteBuffer bb = ByteBuffer.wrap(buf.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
            short[] out = new short[bb.remaining() / 2];
            bb.asShortBuffer().get(out);
            return out;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    int loadedCount() {
        return clips.size();
    }

    int activeVoices() {
        synchronized (lock) {
            return voices.size();
        }
    }

    String currentMusic() {
        synchronized (lock) {
            return music == null ? null : music.name;
        }
    }

    /** Putar efek suara sekali. */
    public void play(String name) {
        play(name, 1f);
    }

    public void play(String name, float volume) {
        short[] data = clips.get(name);
        if (LOG) System.out.println("[audio] sfx " + name);
        if (data == null || !enabled) {
            return;
        }
        synchronized (lock) {
            int same = 0;
            for (Voice v : voices) {
                if (v.name.equals(name) && !v.loop) same++;
            }
            if (same >= MAX_SAME_SFX) {
                return;
            }
            voices.add(new Voice(name, data, false, SFX_GAIN * volume));
        }
    }

    /**
     * Ganti lagu latar (diputar berulang). Kalau lagu yang sama sedang diputar, tidak ada yang berubah.
     * resume = lanjut dari posisi terakhir lagu itu (dipakai saat kembali dari pause).
     */
    public void playMusic(String name, boolean resume) {
        short[] data = clips.get(name);
        if (LOG) System.out.println("[audio] music " + name + (resume ? " (lanjut)" : ""));
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            if (music != null && music.name.equals(name) && music.fadeStep >= 0) {
                return;
            }
            stopMusicLocked();
            if (data == null) {
                return;
            }
            Voice v = new Voice(name, data, true, MUSIC_GAIN);
            v.pos = resume ? savedMusicPos.getOrDefault(name, 0) % data.length : 0;
            v.fade = 0f;
            v.fadeStep = 1f / (FADE_SECONDS * RATE);
            music = v;
            voices.add(v);
        }
    }

    public void stopMusic() {
        synchronized (lock) {
            stopMusicLocked();
        }
    }

    private void stopMusicLocked() {
        if (music != null) {
            savedMusicPos.put(music.name, music.pos);
            music.fadeStep = -1f / (FADE_SECONDS * RATE);
            music = null;
        }
    }

    public void shutdown() {
        running = false;
    }

    private void mixLoop() {
        float[] mix = new float[CHUNK];
        byte[] out = new byte[CHUNK * 2];
        while (running) {
            mix(mix);
            for (int i = 0; i < CHUNK; i++) {
                float x = mix[i];
                if (x > 1f) x = 1f;
                if (x < -1f) x = -1f;
                short s = (short) (x * 32767);
                out[2 * i] = (byte) s;
                out[2 * i + 1] = (byte) (s >> 8);
            }
            line.write(out, 0, out.length);   // memblok sampai ada ruang: menjaga tempo
        }
        line.drain();
        line.close();
    }

    /** Campur semua suara aktif ke buffer (satu potong). */
    void mix(float[] mix) {
        java.util.Arrays.fill(mix, 0f);
        synchronized (lock) {
            Iterator<Voice> it = voices.iterator();
            while (it.hasNext()) {
                Voice v = it.next();
                boolean done = false;
                for (int i = 0; i < mix.length; i++) {
                    if (v.pos >= v.data.length) {
                        if (v.loop) {
                            v.pos = 0;
                        } else {
                            done = true;
                            break;
                        }
                    }
                    if (v.fadeStep != 0f) {
                        v.fade += v.fadeStep;
                        if (v.fade >= 1f) {
                            v.fade = 1f;
                            v.fadeStep = 0f;
                        } else if (v.fade <= 0f) {
                            done = true;
                            break;
                        }
                    }
                    mix[i] += v.data[v.pos++] / 32768f * v.gain * v.fade;
                }
                if (done) {
                    it.remove();
                }
            }
        }
    }
}
