package com.wap.android;
import android.content.Context; import android.media.AudioAttributes; import android.media.SoundPool;
import com.wap.render.Audio;
import java.io.ByteArrayOutputStream; import java.io.File; import java.io.FileOutputStream; import java.util.Random;
/** Sonidos sintetizados al iniciar: no hay archivos de audio en la APK. */
final class Sounds implements Audio {
    private final SoundPool pool; private final int[] ids = new int[15]; private final long[] lastT = new long[15]; private static final int RATE = 22050;
    Sounds(Context ctx) {
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        float[][] d = {{.09f,.7f,520,140},{.38f,1,120,28},{.9f,1,90,16},{.07f,.25f,300,200},{.12f,.15f,1500,700},{.1f,0,300,620},{.08f,.1f,900,300},{.18f,0,620,1240},{.5f,.8f,180,40},{.04f,0,700,700},{.6f,1,260,22},{1.1f,1,900,300},{.5f,1,1400,400},{1.4f,1,0,0},{.28f,1,0,0}}; // viento (HURRICANE); zumbido eléctrico (ELECTRIC SPARK) // escopeta estruendosa; agua (ola que rompe); chorro (ACUA BLAST)
        for (int i = 0; i < d.length; i++) {
            try { File f = new File(ctx.getCacheDir(), "s" + i + ".wav"); try (FileOutputStream o = new FileOutputStream(f)) { o.write(wav(d[i][0], d[i][1], d[i][2], d[i][3], i)); } ids[i] = pool.load(f.getPath(), 1); }
            catch (Exception e) { ids[i] = 0; }
        }
    }
    private static byte[] wav(float dur, float noise, float f0, float f1, int seed) throws Exception {
        int n = (int) (dur * RATE); Random r = new Random(seed); ByteArrayOutputStream b = new ByteArrayOutputStream(44 + n * 2);
        le(b, 0x46464952, 4); le(b, 36 + n * 2, 4); le(b, 0x45564157, 4); le(b, 0x20746D66, 4); le(b, 16, 4); le(b, 1, 2); le(b, 1, 2); le(b, RATE, 4); le(b, RATE * 2, 4); le(b, 2, 2); le(b, 16, 2); le(b, 0x61746164, 4); le(b, n * 2, 4);
        double ph = 0; float hold = 0;
        if (seed == 13) { // viento: ruido grave que sube y baja (aullido)
            float lp = 0;
            for (int i = 0; i < n; i++) { float t = i / (float) n, env = (float) Math.sin(Math.PI * t), how = .5f + .5f * (float) Math.sin(t * 14 + Math.sin(t * 5) * 2);
                lp += (r.nextFloat() * 2 - 1 - lp) * (.04f + .08f * how); float v = Math.max(-1, Math.min(1, lp * 5 * env)); le(b, (int) (v * 26000) & 0xFFFF, 2); }
            return b.toByteArray();
        }
        if (seed == 14) { // electricidad: zumbido de 120 Hz cuadrado con chasquidos
            for (int i = 0; i < n; i++) { float t = i / (float) n, env = t < .05f ? t / .05f : 1 - t * .7f; double ph = i * 120.0 / RATE; float sq = (ph % 1) < .5 ? .5f : -.5f, buzz = sq * (.6f + .4f * (float) Math.sin(i * 2 * Math.PI * 60 / RATE));
                float crack = r.nextFloat() < .02f ? (r.nextFloat() - .5f) * 1.6f : (r.nextFloat() - .5f) * .25f; float v = Math.max(-1, Math.min(1, (buzz + crack) * env)); le(b, (int) (v * 22000) & 0xFFFF, 2); }
            return b.toByteArray();
        }
        if (seed == 11 || seed == 12) { // agua: ruido suavizado que crece y rompe en chapoteo; el chorro es más corto, rápido y brillante
            boolean jet = seed == 12; float lp = 0, lp2 = 0;
            for (int i = 0; i < n; i++) { float t = i / (float) n, at = jet ? .06f : .18f, env = t < at ? t / at : (float) Math.pow(1 - (t - at) / (1 - at), jet ? 2.2 : 1.4), wob = .7f + .3f * (float) Math.sin(t * (jet ? 90 : 40) + Math.sin(t * 13) * 3);
                float wn = r.nextFloat() * 2 - 1, k = jet ? .35f + .3f * (1 - t) : .08f + .25f * (1 - t); lp += (wn - lp) * k; lp2 += (lp - lp2) * .5f;
                float v = (lp2 * 2.6f + (r.nextFloat() < .004f * (1 - t) ? (r.nextFloat() - .5f) * 1.2f : 0)) * env * wob; v = Math.max(-1, Math.min(1, v)); le(b, (int) (v * 30000) & 0xFFFF, 2); }
            return b.toByteArray();
        }
        for (int i = 0; i < n; i++) {
            float t = i / (float) n, f = f0 + (f1 - f0) * t, env = seed == 10 ? (float) Math.pow(1 - t, 1.6) * 1.7f : (1 - t) * (1 - t); ph += 2 * Math.PI * f / RATE;
            if (i % Math.max(1, (int) (RATE / (f * 2 + 1))) == 0) hold = r.nextFloat() * 2 - 1;
            float tone = (float) Math.signum(Math.sin(ph)) * .6f, v = (tone * (1 - noise) + hold * noise) * env * .8f;
            v = Math.max(-1, Math.min(1, v)); le(b, (int) (v * 32000) & 0xFFFF, 2);
        }
        return b.toByteArray();
    }
    private static void le(ByteArrayOutputStream b, int v, int n) { for (int i = 0; i < n; i++) b.write(v >> (8 * i) & 255); }
    @Override public void play(int id) {
        long t = System.nanoTime(); if (t - lastT[id] < 45_000_000L || ids[id] == 0) return; lastT[id] = t;
        float vol = id == BLAST || id == WATER || id == JET ? 1 : .7f; pool.play(ids[id], vol, vol, 1, 0, 1);
    }
    void release() { pool.release(); }
}
