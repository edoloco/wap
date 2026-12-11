package com.wap.render;
/** Dibujos en pixel art de la mascota (PET), hechos por Eduardo: cada letra es un color de PAL; el punto es transparente. */
public final class PetArt {
    private PetArt() {}
    static final String KEYS = "KWabcdefghijk";
    static final int[] PAL = {0xFF000000, 0xFF5F574F, 0xFF008751, 0xFFC2C3C7, 0xFF9E9E9E, 0xFFFFFFFF, 0xFF00E436, 0xFF99E550, 0xFFFBF236, 0xFFFF004D, 0xFFD9A066, 0xFF29ADFF, 0xFF015533};
    /** Gema, etapa 1. */
    public static final String[] G1 = {"..KK..", ".KWWK.", "KWaabK", "KcaabK", ".KcbK.", "..KK.."};
    /** Gema, etapa 2. */
    public static final String[] G2 = {"...KK...", "..KWWK..", ".KWKKcK.", "KWKaaKbK", "KWKaaKbK", ".KcKKbK.", "..KcbK..", "...KK..."};
    /** Familia núcleo, etapa 3. */
    public static final String[] A3 = {".KKKKKK.", "KWWWWWdK", "KWWKKdcK", "KWKaeKcK", "KdKaaKbK", "KdcKKcdK", "KcbbbdbK", ".KKKKKK."};
    /** Familia núcleo, etapa 4: chip con patas. */
    public static final String[] A4 = {"...K.K.K..", "..KKKKKK..", "KKWWWWWdKK", ".KWWKKdcK.", "KKWKaeKcKK", ".KdKaaKbK.", "KKdcKKcdKK", ".KcbbbdbK.", "..KKKKKK..", "...K.K.K.."};
    /** Familia núcleo, etapa 5: procesador. */
    public static final String[] A5 = {"..i.i.i.i.i...", "..i.i.i.i.i...", "iiKKKKKKKKKKii", "..KWWWcccccK..", "iiKWWWcccbdKii", "..KWcaaaadbK..", "iiKcaakkaabKii", "..KbaakkaabK..", "iiKbbaaaabbKii", "..KbdbbbbWWK..", "iiKdbbbbWWWKii", "..KKKKKKKKKK..", "..i.i.i.i.i...", "..i.i.i.i.i..."};
    /** Familia placa, etapa 3. */
    public static final String[] B3 = {".KKKK.....", "KafaaK....", "KafaaKKKK.", "KafdaafaaK", "KafKaadaaK", "KffaaaKaaK", "KafggafffK", "KafaaaaaaK", ".KKKKKKKK."};
    /** Familia placa, etapa 4: con módulo de expansión. */
    public static final String[] B4 = {"........KKK.", ".......KKWKK", "KKKKKKKKWWWK", "KafafaKKKWKK", "KafafaKKKKKK", "KafafaaaaKKK", "KffafdadaaK.", "KaaafKfKffK.", "KaaaaaaaaaK.", "KfffffffaaK.", "KaaaaaafaaK.", "KKKKKKKKKKK."};
    /** Familia placa, etapa 5: con patas de chip. */
    public static final String[] B5 = {"KKKKKKK....", "KafafaK....", "KafafaKKKK.", "KafafaaaaKK", "KffafdadaaK", "KaaafKfKffK", "KaaaaaaaaaK", "KfffffffaaK", "KaaaaaafaaK", "KKKKKKKKKKK", "K.K.K.K.K.K", "K.K.K.K.K.K"};
    /** Familia memoria, etapa 3: disco. */
    public static final String[] C3 = {"..KKKKKK..", ".KKKKKKKK.", "KKKKKKKKKK", "KKKKhdKKKK", "KKKKhhKKKK", "KKKKKKKKKK", ".KKKKKKKK.", "..KKKKKK.."};
    /** Familia memoria, etapa 4: tarjeta SD. */
    public static final String[] C4 = {".KKKKKKKK", ".KKKKKKKK", ".KKKKKKKK", ".KKKKKKKK", ".KKdKKdKK", ".KKhKKhKK", "KKKKKKKKK", "KKKKKKKKK", "KKKKKKKKK", "KKKKKKKKK", "KiKiKiKiK", "KiKiKiKiK"};
    /** Familia memoria, etapa 5: RAM. */
    public static final String[] C5 = {"KKKKKKKKKKKKKK", "KKKKKKKKKKKKKK", "KKjjjjjjjjjjKK", "KKjjjjjjjjjjKK", "KKjjKdjjKdjjKK", "KKjjKKjjKKjjKK", "KKjjjjjjjjjjKK", "KKKKKKKKKKKKKK", ".KKKKKKKKKKKK.", ".iKiKiKiKiKiK."};
    /** Dibujo de la etapa (1 a 5) y la familia (0 núcleo, 1 placa, 2 memoria). */
    static String[] of(int stage, int fam) { if (stage <= 1) return G1; if (stage == 2) return G2; String[][][] f = {{A3, A4, A5}, {B3, B4, B5}, {C3, C4, C5}}; return f[Math.max(0, Math.min(2, fam))][Math.min(5, stage) - 3]; }
    /** Dibuja el sprite con su centro abajo en (cx, by), cada pixel de c × c; glitch > 0 corre filas al azar (virus). */
    public static void draw(Gfx g, String[] s, float cx, float by, float c, int glitch, int tint) {
        int h = s.length, w = s[0].length(); float x0 = cx - w * c / 2, y0 = by - h * c;
        for (int y = 0; y < h; y++) { String r = s[y]; float dx = glitch > 0 && ((y * 7 + glitch) % 5 == 0) ? ((glitch + y) % 3 - 1) * c : 0;
            for (int x = 0; x < w; ) { char ch = r.charAt(x); if (ch == '.') { x++; continue; } int x1 = x; while (x1 < w && r.charAt(x1) == ch) x1++;
                int col = PAL[KEYS.indexOf(ch)]; if (tint != 0) col = Renderer.mix(col, tint | 0xFF000000, (tint >>> 24) / 255f);
                g.rect(x0 + x * c + dx, y0 + y * c, (x1 - x) * c, c, col); x = x1; } }
    }
}
