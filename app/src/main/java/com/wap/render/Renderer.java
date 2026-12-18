package com.wap.render;
import com.wap.core.*;
import java.util.ArrayList;
import java.util.Random;
/** Dibuja el mundo: mapa por baldosas, robots, proyectiles, partículas e interfaz de partida. */
public final class Renderer {
    public static final int PAPER = 0xFFFFFFFF, GRID = 0xFFDCE7F2, INK = RobotArt.INK;
    static final int DIRT = 0xFF8214FF, DIRT2 = 0xFF4A00A8;
    static final int BG = 256; final int[] bg = new int[BG * BG]; boolean bgNew = true;
    void paintBg() {
        for (int y = 0; y < BG; y++) for (int x = 0; x < BG; x++) {
            int c = 0xFFC7D2E0, gx = x % 128, gy = y % 128;
            if (gx < 2 || gy < 2) c = 0xFFADBACC; else if (gx == 2 || gy == 2) c = 0xFFDCE4EE;
            else if (gx > 20 && gx < 108 && gy > 20 && gy < 108) c = 0xFFBDC9D9;
            if (y > 150 && y < 178) c = (x / 12 + y / 12) % 2 == 0 ? 0xFFB3C0D2 : 0xFFA8B6CA;
            if ((gx - 10) * (gx - 10) + (gy - 10) * (gy - 10) < 7) c = 0xFF9AA9BE;
            bg[y * BG + x] = c;
        }
    }
    static final class P { float x, y, vx, vy, life, max, rot, vr, size, g = .2f; int kind, slot, color; boolean ground; }
    public final RobotArt.View[] views = {new RobotArt.View(), new RobotArt.View(), new RobotArt.View(), new RobotArt.View(), new RobotArt.View()};
    /** Equipos en pantalla: si hay equipos, la flecha y los nombres usan el color del equipo. */
    public boolean teams;
    final ArrayList<P> ps = new ArrayList<>(); final ArrayList<float[]> beams = new ArrayList<>(); final ArrayList<float[]> booms = new ArrayList<>();
    /** Relámpagos de ELECTRIC THUNDER: x0, y0, x1, y1, vida, semilla. bolted: destello suave de pantalla (lo dibuja App). */
    final ArrayList<float[]> bolts = new ArrayList<>(); public int bolted;
    final Random r = new Random(7); final int[] px = new int[Terrain.TILE * Terrain.TILE];
    public float camX = 900, camY = 500, shake; public float zoom = 3; float vx0, vy0, vw, vh; boolean first = true;

    final Recolor white = new Recolor();
    /** Mapa que se está dibujando (los de batalla y las bases tienen distinto tamaño). */
    Terrain T = new Terrain(1, 1);
    void size(Terrain t) {
        T = t; int n = t.TW * t.TH; if (loaded.length == n) return;
        loaded = new boolean[n]; fresh = new boolean[n]; hasB = new boolean[n]; hasF = new boolean[n]; okB = new boolean[n]; okF = new boolean[n];
    }
    public void reset(World w) { size(w.t); java.util.Arrays.fill(okB, false); java.util.Arrays.fill(okF, false); ps.clear(); beams.clear(); booms.clear(); first = true; for (int i = 0; i < T.TW * T.TH; i++) w.t.dirty[i] = true; bgNew = true; java.util.Arrays.fill(loaded, false); }
    static int hash(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ h >> 13) * 1274126177; return h ^ h >> 16; }
    boolean[] loaded = new boolean[0];
    static boolean air(Terrain t, int x, int y) { int k = t.at(x, y); return k == 0 || k == Terrain.DEBRIS || k == Terrain.DECOR; }
    static int tone(int c, float m, int add) {
        return 0xFF000000 | Math.min(255, (int) ((c >> 16 & 255) * m) + add) << 16 | Math.min(255, (int) ((c >> 8 & 255) * m) + add) << 8 | Math.min(255, (int) ((c & 255) * m) + add);
    }
    /** Plataformas planas en pixel art: color liso, contorno negro de 1 píxel y un brillo de 1 píxel arriba. */
    /** Capas del editor: fondo más claro; encima más oscuro, apenas translúcido y con borde. Devuelve si hay algo en el cuadro. */
    boolean fillLayer(int[] a, int tx, int ty, boolean front) {
        final int S = Terrain.TILE; int q = 0; boolean any = false;
        for (int wy = ty * S; wy < ty * S + S; wy++) for (int wx = tx * S; wx < tx * S + S; wx++) {
            int c = 0;
            if (wx < T.W && wy < T.H) { int v = a[wy * T.W + wx];
                if (v != 0) { any = true; // color plano: el fondo más claro, lo de encima más oscuro
                    c = front ? Level.frontTone(v) : Level.backTone(v); if (marks) c = mark(c, front ? "SOBRE" : "FONDO", wx, wy);
                    if (front) c = c & 0xFFFFFF | 0xF0000000; } }
            pxL[q++] = c;
        }
        return any;
    }
    final int[] pxL = new int[Terrain.TILE * Terrain.TILE]; boolean[] fresh = new boolean[0], hasB = fresh, hasF = fresh, okB = fresh, okF = fresh;
    /** Dibuja una capa (fondo o encima) en los cuadros visibles. */
    void layerPass(Gfx g, Terrain t, boolean front, float x0, float y0) {
        int[] a = front ? t.front : t.back; if (a == null) return; int S = Terrain.TILE; boolean[] has = front ? hasF : hasB, ok = front ? okF : okB;
        for (int ty = Math.max(0, (int) (y0 / S)); ty <= Math.min(T.TH - 1, (int) ((y0 + vh) / S)); ty++)
            for (int tx = Math.max(0, (int) (x0 / S)); tx <= Math.min(T.TW - 1, (int) ((x0 + vw) / S)); tx++) {
                int id = ty * T.TW + tx; boolean d = fresh[id] || !ok[id];
                if (d) { has[id] = fillLayer(a, tx, ty, front); ok[id] = true; }
                if (has[id]) g.tile((front ? 200000 : 100000) + id, pxL, S, d, tx * S, ty * S);
            }
    }
    /** En el editor de niveles: acero, fondo y sobre llevan su nombre repetido en diagonal, como marca de agua. */
    public boolean marks;
    static int mark(int c, String word, int x, int y) {
        final int K = 2, L = 7 * K + 14, wl = word.length() * 6 * K + 8 * K; // letras de 2 px, filas cada 28 px, espacio entre palabras
        float u = (x - y) * .7071f, v = (x + y) * .7071f; // texto que sube hacia la derecha
        int row = (int) Math.floor(v / L), gy = (int) Math.floor((v - row * L) / K); if (gy < 0 || gy > 6) return c;
        float pu = u + row * wl * .5f; int col = (int) Math.floor((pu % wl + wl) % wl / K), li = col / 6, gx = col % 6;
        if (li >= word.length() || !PixelFont.bit(word.charAt(li), gx, gy)) return c;
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, lum = (r * 3 + g * 6 + b) / 10;
        if (lum > 110) { r = r * 80 / 100; g = g * 80 / 100; b = b * 80 / 100; } else { r += (255 - r) * 20 / 100; g += (255 - g) * 20 / 100; b += (255 - b) * 20 / 100; }
        return c & 0xFF000000 | r << 16 | g << 8 | b;
    }
    void fillTile(Terrain t, int tx, int ty) {
        final int S = Terrain.TILE; int q = 0;
        for (int wy = ty * S; wy < ty * S + S; wy++) for (int wx = tx * S; wx < tx * S + S; wx++) {
            int c = 0, k = t.at(wx, wy);
            if (wx >= T.W || wy >= T.H || k == 0 || k == Terrain.DECOR || k == Terrain.KINETIC) c = 0; // las piezas que se mueven se dibujan aparte
            else if (Terrain.isProp(k)) c = 0;
            else if (k == Terrain.DEBRIS) c = t.tex[wy * T.W + wx] & 0xFFFFFF | 0x80000000;
            else if (air(t, wx - 1, wy) || air(t, wx + 1, wy) || air(t, wx, wy - 1) || air(t, wx, wy + 1) || Terrain.isProp(t.at(wx, wy - 1))) c = INK;
            else if (k == Terrain.STEEL) { c = t.tex[wy * T.W + wx]; if (marks) c = mark(c, "ACERO", wx, wy); } // plano; en el editor, con su marca de agua
            else if (!Terrain.isProp(k) && air(t, wx, wy - 2)) c = tone(t.tex[wy * T.W + wx], 1.25f, 30);
            else c = t.tex[wy * T.W + wx];
            px[q++] = c;
        }
    }
    P part(int kind, float x, float y, float vx, float vy, float life, float size, int color) {
        if (ps.size() > (lite ? 220 : 500)) ps.remove(0);
        P p = new P(); p.kind = kind; p.x = x; p.y = y; p.vx = vx; p.vy = vy; p.life = p.max = life; p.size = size; p.color = color;
        p.rot = r.nextFloat() * 6.28f; p.vr = (r.nextFloat() - .5f) * .5f; ps.add(p); return p;
    }
    static final int LABEL = 48, SQUARE = 0, SMOKE = 1, ARMOR = 2, BONE = 3, FIRE = 4, CHUNK = 5, SPARK = 6, EMBER = 7, TRAIL = 8, DUST = 9, NUM = 10;
    public void consume(World w, boolean reduceMotion) {
        for (Fx f : w.fx) switch (f.type) {
            case Fx.EXPLODE: { // fogonazo, bola de fuego, onda roja, chispas, brasas y humo oscuro
                int st = (int) f.b;
                booms.add(new float[]{f.x, f.y, f.a, 0, r.nextFloat() * 6, st});
                if (!reduceMotion) shake = Math.min(14, shake + f.a * .14f);
                int n = (int) Math.min(34, 6 + f.a * .6f);
                if (st > 0) { // halo de luz celeste o verde, sin humo ni fuego
                    int c1 = st == 1 ? 0xFF7FE8FF : 0xFF8CFF6A, c2 = 0xFFFFFFFF;
                    for (int i = 0; i < n; i++) { float a = r.nextFloat() * 6.28f, v = 1.5f + r.nextFloat() * 3.5f; P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 12 + r.nextInt(12), 1, i % 3 == 0 ? c2 : c1); p.g = 0; }
                    for (int i = 0; i < n / 4; i++) { float a = r.nextFloat() * 6.28f, v = r.nextFloat() * 3 + 1; part(SQUARE, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 1, 30 + r.nextInt(30), 1.5f + r.nextFloat() * 2, r.nextBoolean() ? DIRT : DIRT2); }
                    break;
                }
                for (int i = 0; i < n; i++) { float a = r.nextFloat() * 6.28f, v = 2 + r.nextFloat() * (3 + f.a * .12f); P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 1, 14 + r.nextInt(16), 1, i % 3 == 0 ? 0xFFFFF4B0 : 0xFFFFA22E); p.g = .12f; }
                for (int i = 0; i < n / 3; i++) { float a = r.nextFloat() * 6.28f, v = r.nextFloat() * 2.5f; P p = part(EMBER, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 1.5f, 40 + r.nextInt(40), 1.5f + r.nextFloat() * 2, 0xFFFF6A1A); p.g = .05f; }
                for (int i = 0; i < 3 + n / 5; i++) { float a = r.nextFloat() * 6.28f, d = r.nextFloat() * f.a * .5f; P p = part(SMOKE, f.x + (float) Math.cos(a) * d, f.y + (float) Math.sin(a) * d, (float) Math.cos(a) * .4f, -.25f, 50 + r.nextInt(40), f.a * (.2f + r.nextFloat() * .2f), 0x7A1A1C24); p.g = 0; }
                for (int i = 0; i < n / 4; i++) { float a = r.nextFloat() * 6.28f, v = r.nextFloat() * 4 + 1; part(SQUARE, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 1, 30 + r.nextInt(30), 1.5f + r.nextFloat() * 2, r.nextBoolean() ? DIRT : DIRT2); }
                break; }
            case Fx.CHIPS: for (int i = 0; i < f.a; i++) part(SQUARE, f.x, f.y, (r.nextFloat() - .5f) * 4, -r.nextFloat() * 3, 24, 1.6f, DIRT2); break;
            case Fx.SMOKE: { P p = part(f.a > 0 ? FIRE : SMOKE, f.x, f.y, 0, -.2f, f.a > 0 ? 14 : 30, f.a > 0 ? 3 : 2.5f, f.a > 0 ? 0xFFFF8A1A : 0x5A3A3E48); p.g = 0; break; }
            case Fx.FLASH: { if (f.b < 0) { P q = part(TRAIL, f.x, f.y, 0, 0, 8, 5, 0xFFFFD27A); q.g = 0; break; } // misil del dron: solo un destello
                RobotArt.View v = view(f.who); v.label = Wpn.ALL[(int) f.b].label; v.labelT = LABEL; if (v.shotT <= 0) v.shotT = 12; break; }
            case Fx.WOOD: { // astillas del color de la madera
                int n = Math.min(26, 5 + (int) f.a / 18), c = (int) f.b, d = RobotArt.mixDark(c);
                for (int i = 0; i < n; i++) {
                    float a = r.nextFloat() * 6.28f, v = 1.2f + r.nextFloat() * 3.5f;
                    P p = part(CHUNK, f.x + (r.nextFloat() - .5f) * 14, f.y + (r.nextFloat() - .5f) * 14, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 2, 90 + r.nextInt(60), 2 + r.nextFloat() * 4, i % 3 == 0 ? d : c); p.slot = r.nextInt(99);
                }
                for (int i = 0; i < 5; i++) { P p = part(DUST, f.x, f.y, (r.nextFloat() - .5f) * 1.5f, -r.nextFloat(), 26, 3, 0x66E8D8C0); p.g = 0; }
                break; }
            case Fx.PROP: {
                int kind = (int) f.c, n = (int) (f.a * f.b / 110) + 6;
                int[] tone = kind == Terrain.METAL ? new int[]{0xFF8D99A8, 0xFFB4BFCC} : kind == Terrain.STONE ? new int[]{0xFF9C9488, 0xFF7A7369} : kind == Terrain.COMPUTER ? new int[]{0xFF2C323F, 0xFF46F08A} : new int[]{0xFFCB8C3C, 0xFF96601F};
                for (int i = 0; i < n; i++) {
                    float a = r.nextFloat() * 6.28f, v = 1.5f + r.nextFloat() * 4;
                    P p = part(CHUNK, f.x + r.nextFloat() * f.a, f.y + r.nextFloat() * f.b, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 2.5f, 110 + r.nextInt(70), 3 + r.nextFloat() * 5, tone[i % 2]); p.slot = r.nextInt(99);
                }
                if (kind == Terrain.COMPUTER) for (int i = 0; i < 14; i++) part(SQUARE, f.x + 32, f.y + 30, (r.nextFloat() - .5f) * 7, -r.nextFloat() * 5, 26, 1.5f, 0xFFFFE23A);
                break; }
            case Fx.STOMP: {
                for (int i = 0; i < 10; i++) { float a = i * .628f; P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * 3, (float) Math.sin(a) * 1.6f - 1, 12, 1, 0xFFFFFFFF); p.g = 0; }
                RobotArt.View v = view(f.who); v.label = f.a > 0 ? "¡BARRIDA!" : "¡PISADO!"; v.labelT = LABEL; break; }
            case Fx.GRAB: { RobotArt.View v = view(f.who); v.label = "¡PUNCH!"; v.labelT = LABEL;
                for (int i = 0; i < 12; i++) { float a = i * .52f; P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * 3.5f, (float) Math.sin(a) * 3.5f, 12, 1, 0xFFFFFFFF); p.g = 0; }
                booms.add(new float[]{f.x, f.y, 20, 0, 0, 3}); break; }
            case Fx.SLAM: {
                booms.add(new float[]{f.x, f.y, 14 + f.a * 14, 0, 0}); if (!reduceMotion) shake = Math.min(14, shake + 3 + f.a * 6);
                for (int i = 0; i < 12; i++) { P p = part(SPARK, f.x, f.y, (r.nextFloat() - .5f) * 7, -r.nextFloat() * 5, 16, 1, 0xFFFFFFFF); p.g = .15f; }
                break; }
            case Fx.CHARGE: { RobotArt.View v = view(f.who); v.label = f.a > 0 ? (Wpn.ALL[(int) f.b].trap ? "TRAMPA LISTA" : "CARGADO") : Wpn.ALL[(int) f.b].label; v.labelT = LABEL; break; }
            case Fx.LASSO: { RobotArt.View v = view(f.who); v.label = f.a == 1 ? "¡ATRAPADO!" : f.a == 2 ? "¡SALTA!" : "¡LIBRE!"; v.labelT = LABEL;
                for (int i = 0; i < 10; i++) { float a = i * .628f; P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * 3, (float) Math.sin(a) * 3, 12, 1, f.a > 0 ? 0xFF7FE8FF : 0xFFFFFFFF); p.g = 0; }
                break; }
            case Fx.TRAP: {
                if (f.a == 0) booms.add(new float[]{f.x, f.y - 6, 22, 0, 0, 3});
                else if (f.a == 2) { for (int i = 0; i < 5; i++) { float an = r.nextFloat() * 6.28f; P p = part(SPARK, f.x, f.y, (float) Math.cos(an) * 1.5f, (float) Math.sin(an) * 1.5f, 10 + r.nextInt(6), 1, 0xFFD9B8FF); p.g = 0; } } // absorbido por la trampa
                else if (f.a == 3) { RobotArt.View v = view(f.who); v.label = "¡LIBRE!"; v.labelT = LABEL; for (int i = 0; i < 14; i++) { float an = i * .45f; P p = part(SPARK, f.x, f.y, (float) Math.cos(an) * 3, (float) Math.sin(an) * 3, 16, 1.2f, 0xFFD9B8FF); p.g = .05f; } }
                else { RobotArt.View v = view(f.who); v.label = "¡ATRAPADO!"; v.labelT = LABEL; booms.add(new float[]{f.x, f.y - 30, 46, 0, 0, 1}); if (!reduceMotion) shake = Math.min(14, shake + 6); }
                break; }
            case Fx.SPLASH: for (int i = 0; i < 6 + (int) f.a * 2; i++) { float a = -1.57f + (r.nextFloat() - .5f) * 1.6f, v = 1 + r.nextFloat() * f.a * .5f; P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * 10, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 24 + r.nextInt(12), 1.5f, r.nextBoolean() ? 0xFFBFE4FF : 0xFF7FB8FF); p.g = .18f; } break;
            case Fx.WALL: { P p = part(DUST, f.x, f.y, 0, -.3f, 14, 2, 0x88E2E7EE); p.g = 0; break; }
            case Fx.HOOK: if (f.a == 0) { RobotArt.View v = view(f.who); v.label = "GANCHO"; v.labelT = LABEL; } break;
            case Fx.HIT: for (int i = 0; i < 7; i++) { float a = r.nextFloat() * 6.28f, v = 2 + r.nextFloat() * 3; P p = part(SPARK, f.x, f.y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 10 + r.nextInt(6), 1, 0xFFFFE9A0); p.g = .1f; } break;
            case Fx.ARMOR: { P p = part(ARMOR, f.x, f.y, f.c, f.d, 170, 1, RobotArt.COLOR[f.who]); p.slot = (int) f.a; p.g = .22f; break; }
            case Fx.DEATH: {
                for (int k : new int[]{0, 0, 0, 0, 1, 1, 1, 1, 2, 3, 3, 4, 4}) {
                    float a = r.nextFloat() * 6.28f, v = 2 + r.nextFloat() * 5;
                    P p = part(BONE, f.x + r.nextFloat() * 16 - 8, f.y + r.nextFloat() * 30 - 15, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 3, 150, 1, INK); p.slot = k;
                }
                booms.add(new float[]{f.x, f.y, 36, 0, 0}); break; }
            case Fx.ARC: { // ELECTRIC ARC: arco curvo azul hasta el blanco (la curva sube y baja como un puente)
                arcs.add(new float[]{f.x, f.y, f.c, f.d, 14, r.nextInt(1000), f.a}); bolted = 12;
                for (int i = 0; i < 12; i++) { float an = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 3; P p = part(SPARK, f.c, f.d, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 12 + r.nextInt(8), 1, r.nextBoolean() ? 0xFF8FD8FF : 0xFFFFFFFF); p.g = .05f; }
                booms.add(new float[]{f.c, f.d, 24, 0, 0, 1}); break; }
            case Fx.BOLT: bolts.add(new float[]{f.x, f.y, f.c, f.d, 10, r.nextInt(1000), f.b}); bolted = 12;
                if (f.b == 1) for (int i = 0; i < 10; i++) { P p = part(EMBER, f.c + (r.nextFloat() - .5f) * 12, f.d - 2, (r.nextFloat() - .5f) * 4, -1 - r.nextFloat() * 3, 20 + r.nextInt(10), 1.4f, r.nextBoolean() ? 0xFFFFB03A : 0xFFFF5A10); p.g = .12f; }
                break;
            case Fx.BURN: // QUEMADO: 0 se prende (aviso), 1 se apaga (vapor), 2 pierde 1
                if (f.a == 0) { RobotArt.View v = view(f.who); v.label = "¡QUEMADO!"; v.labelT = LABEL; for (int i = 0; i < 8; i++) { P p = part(EMBER, f.x + (r.nextFloat() - .5f) * 14, f.y, (r.nextFloat() - .5f) * 2, -1 - r.nextFloat() * 2, 22, 1.3f, 0xFFFF7A1A); p.g = 0; } }
                else if (f.a == 1) for (int i = 0; i < 7; i++) { P p = part(SMOKE, f.x + (r.nextFloat() - .5f) * 16, f.y + (r.nextFloat() - .5f) * 20, (r.nextFloat() - .5f) * .6f, -.6f - r.nextFloat() * .6f, 30, 2.6f, 0x99E8EEF2); p.g = 0; } // vapor
                else { P p = part(NUM, f.x + (r.nextFloat() - .5f) * 14, f.y, (r.nextFloat() - .5f) * .3f, -.7f, 34, 1, 0xFFFF6A2A); p.g = 0; for (int i = 0; i < 2; i++) { P q = part(SMOKE, f.x, f.y, (r.nextFloat() - .5f) * .5f, -.5f, 26, 1.8f, 0x66303030); q.g = 0; } }
                break;
            case Fx.FIRE: // madera: 0 se prende, 1 la apagan (vapor), 2 se consumió (humo)
                for (int i = 0; i < (f.a == 0 ? 4 : 6); i++) { P p = f.a == 0 ? part(EMBER, f.x, f.y, (r.nextFloat() - .5f) * 1.5f, -1 - r.nextFloat(), 18, 1.2f, 0xFFFF8A2A) : part(SMOKE, f.x + (r.nextFloat() - .5f) * 12, f.y - 4, (r.nextFloat() - .5f) * .5f, -.5f - r.nextFloat() * .5f, 34, 2.6f, f.a == 1 ? 0x99E8EEF2 : 0x88383838); p.g = 0; }
                break;
            case Fx.QUAKE: // EARTHQUAKE: 0 tiembla todo, 1 bota a un rival
                if (f.a == 1) { RobotArt.View v = view(f.who); v.label = "¡TEMBLOR!"; v.labelT = LABEL; }
                else { if (!reduceMotion) shake = 14; for (int i = 0; i < 30; i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * 640, f.y - r.nextFloat() * 4, (r.nextFloat() - .5f) * 1.5f, -r.nextFloat() * 1.2f, 30 + r.nextInt(20), 3, 0x88A8A098); p.g = 0; } }
                break;
            case Fx.ROCKS: { // la roca se rompe en piedritas grises (adorno) y polvo
                int n = (int) (8 + 6 * f.a);
                for (int i = 0; i < n; i++) { float an = -1.57f + (r.nextFloat() - .5f) * 2.8f, v = 1 + r.nextFloat() * 2.8f; P p = part(SQUARE, f.x, f.y - 2, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 26 + r.nextInt(18), 1.4f + r.nextFloat() * 1.6f * f.a, r.nextInt(3) == 0 ? 0xFF5E6068 : r.nextBoolean() ? 0xFF8E9096 : 0xFFB4B6BC); p.g = .2f; }
                for (int i = 0; i < 4; i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * 16, f.y - 2, (r.nextFloat() - .5f), -.4f, 26, 3.5f, 0x889A9A9E); p.g = 0; }
                if (!reduceMotion) shake = Math.min(14, shake + 2 * f.a); break; }
            case Fx.GUST: // viento: 0 se disuelve, 2 pulso del remolino, 3 bala tragada, otro: GUST DASH (a = hacia dónde mira)
                for (int i = 0; i < (f.a == 3 ? 4 : f.a == 0 || f.a == 2 ? 8 : 12); i++) { float an = r.nextFloat() * 6.28f, v = f.a == 2 ? -2 : 1 + r.nextFloat() * 2; P p = part(TRAIL, f.x + (float) Math.cos(an) * (f.a == 2 ? 40 : 6), f.y + (float) Math.sin(an) * (f.a == 2 ? 26 : 6), (float) Math.cos(an) * v - (f.a == 1 || f.a == -1 ? f.a * 3 : 0), (float) Math.sin(an) * v * .6f, 14 + r.nextInt(8), 1.2f, 0xCCF2F6FA); p.g = 0; }
                break;
            case Fx.SHOCK: { RobotArt.View v = view(f.who); v.label = f.a == 0 ? "¡ELECTROCUTADO!" : "¡DERRETIDO!"; v.labelT = LABEL; // combos
                for (int i = 0; i < 14; i++) { float an = r.nextFloat() * 6.28f, sp2 = 1 + r.nextFloat() * 3; P p = part(f.a == 0 ? SPARK : SQUARE, f.x, f.y, (float) Math.cos(an) * sp2, (float) Math.sin(an) * sp2, 14 + r.nextInt(8), 1.2f, f.a == 0 ? (r.nextBoolean() ? 0xFF8FD8FF : 0xFFFFFFFF) : (r.nextBoolean() ? 0xFFBFE6FF : 0xFFFF8A2A)); p.g = .05f; }
                if (f.a == 0) booms.add(new float[]{f.x, f.y, 30, 0, 0, 1}); break; }
            case Fx.TELE: // TELEPORT ORB: 0 se va (implosión), 1 llega (anillo), 2 no cupo (se apaga)
                for (int i = 0; i < (f.a == 2 ? 8 : 22); i++) { float an = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 3; float sx = f.a == 0 ? f.x + (float) Math.cos(an) * 26 : f.x, sy = f.a == 0 ? f.y + (float) Math.sin(an) * 26 : f.y;
                    P p = part(SPARK, sx, sy, (float) Math.cos(an) * v * (f.a == 0 ? -1 : 1), (float) Math.sin(an) * v * (f.a == 0 ? -1 : 1), 12 + r.nextInt(8), 1.2f, r.nextBoolean() ? 0xFFC77DFF : 0xFF7FF0FF); p.g = 0; }
                if (f.a == 1) { booms.add(new float[]{f.x, f.y, 30, 0, 0, 3}); RobotArt.View v = view(f.who); v.label = "¡TELETRANSPORTE!"; v.labelT = LABEL; } break;
            case Fx.SPRING: if (f.a == 1) { RobotArt.View v = view(f.who); if (v != null) { v.label = "¡BOING!"; v.labelT = LABEL; } }
                for (int i = 0; i < (f.a == 1 ? 8 : 5); i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * 20, f.y - 2, (r.nextFloat() - .5f) * 2, -r.nextFloat() * .8f, 22, 2.5f, 0x88C8C0B0); p.g = 0; } break;
            case Fx.SNOW: // SNOWBALL: 0 se deshace (b = tamaño), 1 atascado, 2 forcejea, 3 libre
                if (f.a == 1) { RobotArt.View v = view(f.who); v.label = "¡ATASCADO!"; v.labelT = LABEL; }
                else if (f.a == 3) { RobotArt.View v = view(f.who); v.label = "¡LIBRE!"; v.labelT = LABEL; }
                { int n = f.a == 0 ? 14 + (int) (f.b * 1.5f) : f.a == 2 ? 5 : f.a == 3 ? 14 : 10; for (int i = 0; i < n; i++) { float an = -1.57f + (r.nextFloat() - .5f) * 3.4f, v = .8f + r.nextFloat() * (f.a == 0 ? 3 : 2); P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * (f.a == 0 ? f.b : 16), f.y + (r.nextFloat() - .5f) * 8, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 24 + r.nextInt(16), 1.4f + r.nextFloat() * 1.6f, r.nextInt(3) == 0 ? 0xFFCFE6F5 : 0xFFFFFFFF); p.g = .18f; } }
                break;
            case Fx.HOLE: // BLACK HOLE BOMB: 0 se abre, 1 se cierra con un destello
                if (f.a == 0) { booms.add(new float[]{f.x, f.y, 40, 0, 0, 3}); if (!reduceMotion) shake = Math.min(14, shake + 4); }
                else { booms.add(new float[]{f.x, f.y, 26, 0, 0, 3}); for (int i = 0; i < 18; i++) { float an = i * .35f, v = 2 + r.nextFloat() * 3; P p = part(SPARK, f.x, f.y, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 14, 1.2f, i % 2 == 0 ? 0xFFE07DFF : 0xFFFFFFFF); p.g = 0; } }
                break;
            case Fx.LAVA: // LAVA BUCKET: 0 se vuelca (gotas de lava), 1 se enfría (vapor)
                if (f.a == 0) for (int i = 0; i < 16; i++) { float an = -1.57f + (r.nextFloat() - .5f) * 2.4f, v = 1 + r.nextFloat() * 3; P p = part(EMBER, f.x, f.y - 2, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 20 + r.nextInt(14), 1.6f, r.nextBoolean() ? 0xFFFF8A1A : 0xFFFFD23A); p.g = .2f; }
                else { P p = part(SMOKE, f.x + (r.nextFloat() - .5f) * 6, f.y - 3, (r.nextFloat() - .5f) * .4f, -.5f, 26, 2.2f, 0x77B8B0A8); p.g = 0; }
                break;
            case Fx.FREEZE: // hielo + agua: se congela de golpe
                for (int i = 0; i < 26; i++) { float an = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 2.5f; P p = part(SQUARE, f.x + (float) Math.cos(an) * 14, f.y + (float) Math.sin(an) * 14, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 20 + r.nextInt(12), 1.3f, r.nextBoolean() ? 0xFFFFFFFF : 0xFFBFE6FF); p.g = .1f; }
                booms.add(new float[]{f.x, f.y, 30, 0, 0, 1}); break;
            case Fx.TESLA: for (int i = 0; i < 10; i++) { float an = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 2; P p = part(SPARK, f.x, f.y - Shot.TESLA_H, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 12 + r.nextInt(6), 1, 0xFF9FD0FF); p.g = 0; }
                for (int i = 0; i < 5; i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * 18, f.y - 2, (r.nextFloat() - .5f), -.4f, 22, 2.5f, 0x88A8A098); p.g = 0; } break;
            case Fx.SAND: for (int i = 0; i < 30; i++) { float an = r.nextFloat() * 6.28f, v = .5f + r.nextFloat() * 1.5f; P p = part(DUST, f.x + (float) Math.cos(an) * 30, f.y + (float) Math.sin(an) * 20, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 30, 3, 0x88D8B878); p.g = 0; } break;
            case Fx.MUD: for (int i = 0; i < 12; i++) { float an = -1.57f + (r.nextFloat() - .5f) * 2.6f, v = 1 + r.nextFloat() * 2.5f; P p = part(SQUARE, f.x, f.y - 2, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 22 + r.nextInt(12), 1.3f + r.nextFloat(), r.nextBoolean() ? 0xFF5A3C20 : 0xFF8E6A44); p.g = .2f; } break; // salpica barro
            case Fx.STEAM: for (int i = 0; i < (f.a >= 1 ? 14 : 3); i++) { P p = part(SMOKE, f.x + (r.nextFloat() - .5f) * 30, f.y - r.nextFloat() * 8, (r.nextFloat() - .5f) * .8f, -.5f - r.nextFloat() * .8f, 34, 2.6f + r.nextFloat() * 2, f.a == 2 ? 0x998A3CC4 : 0x99F4F8FC); p.g = 0; } break; // vapor del ICE WALL (2: morado del TOXIC FOG)
            case Fx.POISON: for (int i = 0; i < 40; i++) { float an = r.nextFloat() * 6.28f, v = .6f + r.nextFloat() * 2.4f; P p = part(SQUARE, f.x + (float) Math.cos(an) * 20, f.y + (float) Math.sin(an) * 20, (float) Math.cos(an) * v, (float) Math.sin(an) * v - .6f, 26 + r.nextInt(18), 1 + r.nextFloat(), r.nextInt(3) == 0 ? 0xFFFFD0F6 : 0xFFE03CC8); p.g = .12f; } break; // revienta en pixelitos de agua
            case Fx.SOAK: { RobotArt.View v = view(f.who); v.label = "¡MOJADO!"; v.labelT = LABEL; break; }
            case Fx.WHIRL: // HURRICANE: 0 se levanta (polvo), 1 ráfaga, 2 atrapó a alguien
                if (f.a == 2) { RobotArt.View v = view(f.who); v.label = "¡AL AIRE!"; v.labelT = LABEL; }
                else for (int i = 0; i < (f.a == 0 ? 18 : 6); i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * 70, f.y - r.nextFloat() * 6, (r.nextFloat() - .5f) * 3, -r.nextFloat() * 1.5f, 30, 3, 0x88C8C0B0); p.g = 0; }
                break;
            case Fx.ZAP: // ELECTRIC SPARK: 0 zumbido al avanzar, 1 impacto de lleno, 2 chispa que aturde
                for (int i = 0; i < (f.a == 1 ? 18 : f.a == 2 ? 5 : 2); i++) { float an = r.nextFloat() * 6.28f, v = (f.a == 1 ? 2 : 1) + r.nextFloat() * 2; P p = part(SPARK, f.x, f.y, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 10 + r.nextInt(8), 1, r.nextBoolean() ? 0xFFFFE65A : 0xFFFFFFFF); p.g = .05f; }
                if (f.a == 1) booms.add(new float[]{f.x, f.y, 26, 0, 0, 1});
                break;
            case Fx.POWDER: // ICE SPIKES: 0 la aguja estalla en polvo blanco, 1 se forma la aguja
                for (int i = 0; i < (f.a == 0 ? 30 : 6); i++) { float an = -1.57f + (r.nextFloat() - .5f) * (f.a == 0 ? 3.6f : 6), v = f.a == 0 ? .6f + r.nextFloat() * 2.4f : .5f; P p = part(f.a == 0 && i % 3 == 0 ? DUST : SQUARE, f.x + (r.nextFloat() - .5f) * 10, f.y - 2, (float) Math.cos(an) * v, (float) Math.sin(an) * v, 30 + r.nextInt(20), f.a == 0 && i % 3 == 0 ? 4 : 1.2f, r.nextInt(3) == 0 ? 0xFFBFE8FF : 0xFFFFFFFF); p.g = .03f; }
                break;
            case Fx.JET: { // ACUA BLAST: el chorro revienta en gotas blancas (solo adorno); a = 1 si dio en alguien
                float dir = f.b == 0 ? 1 : f.b;
                for (int i = 0; i < 6; i++) { float a = -1.57f - dir * (.2f + r.nextFloat() * 1.2f), v = 1 + r.nextFloat() * 2.5f;
                    P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * 8, f.y + (r.nextFloat() - .5f) * 8, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 22 + r.nextInt(16), .8f + r.nextFloat() * .9f, r.nextInt(3) == 0 ? 0xFFBFE4FF : 0xFFFFFFFF); p.g = .14f; }
                { P p = part(SMOKE, f.x, f.y, -dir * r.nextFloat(), -.3f, 20, 2, 0x55FFFFFF); p.g = 0; }
                break; }
            case Fx.WAVE: { // la ola rompe en gotas finas: solo adorno
                int n = 34 + (int) f.a; float dir = f.b == 0 ? 1 : f.b;
                for (int i = 0; i < n; i++) { float a = -1.57f + dir * (.3f + r.nextFloat() * 1.1f) * (r.nextFloat() < .2f ? -1 : 1), v = 1.2f + r.nextFloat() * 4.2f;
                    P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * 20, f.y + (r.nextFloat() - .5f) * f.a * .8f, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 1, 26 + r.nextInt(18), .7f + r.nextFloat() * .9f, r.nextInt(3) == 0 ? 0xFFFFFFFF : r.nextBoolean() ? 0xFFBFE4FF : 0xFF5FA8F0); p.g = .16f; }
                for (int i = 0; i < 6; i++) { P p = part(SMOKE, f.x + (r.nextFloat() - .5f) * 24, f.y, dir * r.nextFloat(), -.4f, 22, 2.2f, 0x55DDF0FF); p.g = 0; } // bruma
                break; }
            case Fx.CRUMBLE: { // el pilar se deshace en tierra: solo adorno
                int n = 10 + (int) (f.a * .6f); float hw = Math.max(6, f.b / 2);
                for (int i = 0; i < n; i++) { P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * hw * 2, f.y + (r.nextFloat() - .5f) * f.a, (r.nextFloat() - .5f) * 2.2f, -r.nextFloat() * 1.5f, 30 + r.nextInt(20), 1.2f + r.nextFloat() * 1.6f, r.nextInt(3) == 0 ? 0xFF65666E : r.nextBoolean() ? 0xFF94959A : 0xFFAEADA8); p.g = .2f; }
                for (int i = 0; i < 5; i++) { P p = part(DUST, f.x + (r.nextFloat() - .5f) * hw * 2, f.y + f.a / 2 - 2, (r.nextFloat() - .5f), -.3f, 26, 3, 0x889A9A9E); p.g = 0; }
                break; }
            case Fx.ICE: if (f.a == 3) { for (int i = 0; i < 8; i++) { float an = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 2; P p = part(SQUARE, f.x, f.y, (float) Math.cos(an) * v, (float) Math.sin(an) * v - 1, 20, 1.3f, r.nextBoolean() ? 0xFFFFFFFF : 0xFF9AD8FF); } break; } // el cristal se rompe
            { int n = f.a == 2 ? 26 : f.a == 1 ? 14 : 5; for (int i = 0; i < n; i++) { P p = part(SQUARE, f.x + (r.nextFloat() - .5f) * 30, f.y + (r.nextFloat() - .5f) * 40, (r.nextFloat() - .5f) * (f.a == 2 ? 6 : 2), -r.nextFloat() * (f.a == 2 ? 4 : 1.5f), 30, f.a == 2 ? 2.4f : 1.4f, r.nextBoolean() ? 0xFFE6F6FF : 0xFF9AD8FF); } break; }
            case Fx.BEAM: beams.add(new float[]{f.x, f.y, f.c, f.d, f.b == 1 ? 12 : 3, f.b}); break;
            case Fx.JUMP: for (int i = 0; i < 6; i++) { P p = part(DUST, f.x + r.nextFloat() * 14 - 7, f.y - 1, (r.nextFloat() - .5f) * 2, -.2f, 16, 2.2f, 0x88E2E7EE); p.g = 0; } break;
            case Fx.SLIDE: { P p = part(DUST, f.x, f.y - 2, -f.a * .6f, -.3f, 14, 2.4f, 0x88E2E7EE); p.g = 0; break; }
            case Fx.SPAWN: RobotArt.assemble(views[(int) f.a]); break;
            default:
        }
        w.fx.clear();
    }
    void stepFx(World w) {
        for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            if (--p.life <= 0) { ps.remove(i); continue; }
            if (p.ground) continue;
            p.vy += p.g; float nx = p.x + p.vx, ny = p.y + p.vy;
            if (p.kind == SMOKE || p.kind == FIRE || p.kind == DUST || p.kind == TRAIL || p.kind == NUM) { p.x = nx; p.y = ny; p.vx *= .96f; p.vy *= .96f; continue; }
            if (p.kind == SPARK || p.kind == EMBER) { if (w.t.solid((int) nx, (int) ny)) { p.vx *= -.3f; p.vy *= -.3f; } else { p.x = nx; p.y = ny; } p.vx *= .97f; continue; }
            if (w.t.solid((int) nx, (int) ny)) {
                if (p.kind == ARMOR || p.kind == BONE || p.kind == CHUNK) { if (w.t.solid((int) p.x, (int) ny)) { p.vy *= -.35f; p.vx *= .6f; if (Math.abs(p.vy) < 1) p.ground = true; } else p.vx *= -.5f; }
                else ps.remove(i);
                continue;
            }
            p.x = nx; p.y = ny; p.rot += p.vr;
        }
        for (int i = booms.size() - 1; i >= 0; i--) { float[] b = booms.get(i); if (++b[3] > BOOM_T) booms.remove(i); }
        for (int i = beams.size() - 1; i >= 0; i--) if (--beams.get(i)[4] <= 0) beams.remove(i);
        for (int i = bolts.size() - 1; i >= 0; i--) if (--bolts.get(i)[4] <= 0) bolts.remove(i); for (int i = arcs.size() - 1; i >= 0; i--) if (--arcs.get(i)[4] <= 0) arcs.remove(i);
        if (bolted > 0) bolted--;
        shake *= .86f;
    }
    static final int BOOM_T = 24;
    /** Estelas de luz detrás de los proyectiles. */
    /** Las estelas solo van detrás de lo lento: en lo rápido se veían como puntitos. */
    void trails(World w) {
        for (Robot o : w.robots) if (o.alive() && o.wet && w.tick % 12 == o.id * 6) { P p = part(DUST, o.px + o.facing * 4, o.py - 46, (r.nextFloat() - .5f) * .3f, -.6f, 40, 1.4f, 0x99E8F6FF); p.g = 0; } // burbujas
        for (Robot o : w.robots) if (o.alive() && o.beamT > 0 && w.tick % 2 == 0) { float a = r.nextFloat() * 6.28f, v = 1 + r.nextFloat() * 2.5f; P p = part(SPARK, o.beamX, o.beamY, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 10, 1, r.nextBoolean() ? 0xFFFFB040 : 0xFF8FE9FF); p.g = 0; }
        for (Shot s : w.shots) {
            if (s.wait > 0) continue;
            float sp = (float) Math.hypot(s.vx, s.vy);
            if (s.w.fan) { // el viento arrastra partículas sueltas
                for (P p : ps) if (p.kind != ARMOR && p.kind != BONE && Math.abs(p.x - s.x) < 16 && Math.abs(p.y - s.y) < 16) { p.vx += s.vx * .12f; p.vy += s.vy * .12f; p.ground = false; }
                if (w.tick % 2 == 0) { P q = part(DUST, s.x, s.y, s.vx * .3f, s.vy * .3f, 14, 2.5f, 0x40FFFFFF); q.g = 0; }
                continue;
            }
            if (s.w.trap && s.stuck && s.hops > Shot.TRAP_OPEN && s.hops < Shot.TRAP_END) { // viento inverso hacia la trampa
                float cx = s.x, cy = s.y - 10;
                for (P p : ps) { float dx = cx - p.x, dy = cy - p.y, d = (float) Math.hypot(dx, dy); if (d < Shot.TRAP_R && d > 2 && p.kind != ARMOR && p.kind != BONE) { p.vx += dx / d * .35f; p.vy += dy / d * .35f; p.ground = false; } }
                for (int i = 0; i < 2; i++) { float a = r.nextFloat() * 6.28f, d = Shot.TRAP_R * (.6f + r.nextFloat() * .4f); P q = part(TRAIL, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d * .7f, -(float) Math.cos(a) * 2.6f, -(float) Math.sin(a) * 1.8f, 30, 2.2f, 0xFFBFF4FF); q.g = 0; }
                continue;
            }
            if (s.w.look == Wpn.GAS) { // chispas como gas
                for (int i = 0; i < 3; i++) { P q = part(TRAIL, s.x + (r.nextFloat() - .5f) * 10, s.y + (r.nextFloat() - .5f) * 10, (r.nextFloat() - .5f) * .8f, (r.nextFloat() - .5f) * .8f - .1f, 22 + r.nextInt(14), 3 + r.nextFloat() * 4, i == 0 ? 0xFFFFE07A : 0xFFFF8A2A); q.g = 0; }
                continue;
            }
            if (s.w.look == Wpn.RAY) { P q = part(TRAIL, s.x, s.y, 0, 0, 26, 21, 0xFF6FDDFF); q.g = 0; P q2 = part(TRAIL, s.x, s.y, 0, 0, 16, 9, 0xFFFFFFFF); q2.g = 0; continue; } // Kamehameha
            if (sp > 5 && !s.w.trail || lite && (w.tick & 1) == 1) continue;
            int c; float z;
            switch (s.w.look) {
                case Wpn.ROCKET: c = 0xFFFF8A2A; z = 4; if (w.tick % 2 == 0) { P q = part(SMOKE, s.x, s.y, 0, -.1f, 40, 2.2f, 0x50404650); q.g = 0; } break;
                case Wpn.NUKE: c = 0xFFFFD040; z = 6; break;
                case Wpn.ORB: c = 0xFF3FD8FF; z = 3; break;
                case Wpn.PLASMA: c = 0xFFFFC23A; z = 8; break;
                case Wpn.FIREBALL: c = 0xFFFF7A1A; z = 6; break;
                case Wpn.SPARK: c = s.w.element == Wpn.E_PLASMA ? 0xFFB25BFF : s.w.element == Wpn.E_ELEC ? 0xFFFFE65A : 0xFFFF9A2A; z = 2; break;
                case Wpn.SHARD: c = 0xFFCFEFFF; z = 1.4f; break;
                case Wpn.MISSILE: c = 0xFFFF9A3A; z = 1.6f; if (w.tick % 2 == 0) { P q = part(SMOKE, s.x, s.y, 0, -.1f, 22, 1.4f, 0x40404650); q.g = 0; } break;
                default: continue;
            }
            if (s.w.tint != 0) c = Recolor.of(c, s.w.tint);
            P p = part(TRAIL, s.x, s.y, (r.nextFloat() - .5f) * .4f, (r.nextFloat() - .5f) * .4f, 18, z * s.w.size, c); p.g = 0;
            if (s.w.trail) { P q = part(TRAIL, s.x - s.vx * .5f, s.y - s.vy * .5f, 0, 0, 26, z * s.w.size * .7f, c); q.g = 0; } // estela larga y pareja
        }
    }
    public void tick(World w) {
        feedStep(); trails(w);
        for (Robot o : w.robots) if (o.dashT > 0 && o.alive()) { P p = part(TRAIL, o.px + (r.nextFloat() - .5f) * 14, o.py - o.h * r.nextFloat(), -o.dashVx * .2f, -o.dashVy * .2f, 10, 1.3f, 0xCCF2F6FA); p.g = 0; } // GUST DASH: estela de viento
        for (Robot o : w.robots) if (o.soakT > 0 && o.alive() && true) { float sd = r.nextBoolean() ? 1 : -1; P p = part(SQUARE, o.px + sd * (7 + r.nextFloat() * 6), o.py - o.h * (.2f + .7f * r.nextFloat()), sd * r.nextFloat() * .4f, .8f, 30, 2 + r.nextFloat(), r.nextBoolean() ? 0xFF3F8FE0 : 0xFF7FC4F0); p.g = .15f; } // MOJADO: gotas azules que caen del cuerpo
        stepFx(w);
        for (int i = 0; i < w.robots.length; i++) {
            Robot o = w.robots[i]; RobotArt.update(views[i], o, w);
        }
    }
    void camera(World w, int who) {
        Robot me = w.robots[who];
        float tx = me.px + me.facing * vw * .1f + me.vx * 12, ty = me.py - 36;
        if (me.piloting()) { Shot d = me.droneShot; tx = d.x + (float) Math.cos(d.ang) * vw * .15f; ty = d.y + (float) Math.sin(d.ang) * vh * .12f; } // la cámara sigue al dron
        if (w.run != null && !first && w.run.roomAt(me.px, me.py - 20) < 0) return; // base: el que cae al precipicio sale de cuadro; la cámara no lo sigue
        if (first) { camX = tx; camY = ty; first = false; }
        camX += (tx - camX) * .1f; camY += (ty - camY) * .12f;
        if (w.run != null) { baseCamera(w, me, tx, ty); return; }
        camX = Math.max(vw / 2f, Math.min(T.W - vw / 2f, camX)); camY = Math.max(vh / 2f, Math.min(T.H - vh / 2f, camY));
    }
    /** Bases: la cámara no sale de las habitaciones (no se asoma a la pared ni al precipicio) y no sigue al que cae. */
    void baseCamera(World w, Robot me, float tx, float ty) {
        BaseRun run = w.run; int at = run.roomAt(me.px, me.py - 20);
        if (at < 0) return;
        int[] r = run.rooms.get(at);
        float lx = run.neighbor(at, -1, 0) ? -1e9f : r[0] + vw / 2f, hx = run.neighbor(at, 1, 0) ? 1e9f : r[0] + r[2] - vw / 2f;
        float ly = run.neighbor(at, 0, -1) ? -1e9f : r[1] + vh / 2f, hy = run.neighbor(at, 0, 1) ? 1e9f : r[1] + r[3] - vh / 2f;
        if (lx > hx) { lx = hx = r[0] + r[2] / 2f; } if (ly > hy) { ly = hy = r[1] + r[3] / 2f; }
        camX = Math.max(lx, Math.min(hx, camX)); camY = Math.max(ly, Math.min(hy, camY));
        camX = Math.max(vw / 2f, Math.min(T.W - vw / 2f, camX)); camY = Math.max(vh / 2f, Math.min(T.H - vh / 2f, camY));
    }
    /** Bajo las habitaciones sin piso: negro (ahí se cae y se pierde la vida). */
    void pits(Gfx g, World w) {
        BaseRun run = w.run;
        for (int i = 0; i < run.rooms.size(); i++) { int[] r = run.rooms.get(i); if (!run.neighbor(i, 0, 1)) g.rect(r[0] - 1, r[1] + r[3], r[2] + 2, Base.PAD * Base.CELL + 4, 0xFF000000); }
    }
    /** El mundo se dibuja suavizado, con zoom libre; solo la interfaz queda en pixel art. */
    // ---------- BASES
    /** Fondos de las bases: cielo y siluetas en dos planos que se mueven más lento que el mapa. */
    void scenery(Gfx g, int kind, float x0, float y0) {
        int sky0 = kind == 1 ? 0xFF8EC9F0 : kind == 2 ? 0xFF7FD0F5 : 0xFF2B3A66, sky1 = kind == 1 ? 0xFFD8EFFA : kind == 2 ? 0xFFFCE9C4 : 0xFF6E5A8C;
        int bands = 8; for (int i = 0; i < bands; i++) g.rect(x0, y0 + vh * i / bands, vw, vh / bands + 1, mix(sky0, sky1, i / (float) (bands - 1)));
        float hz = y0 + vh * .62f; // horizonte
        if (kind == 2) { // playa: sol, mar con olas y arena
            g.circle(x0 + vw * .78f, y0 + vh * .22f, 22, 0xFFFFF1B0, 0, 0);
            g.rect(x0, hz, vw, vh * .2f, 0xFF2E8FCB); g.rect(x0, hz, vw, 2, 0xFFBDE8FF);
            float off = -(x0 * .3f) % 40; for (float x = x0 + off - 40; x < x0 + vw + 40; x += 40) g.line(x, hz + 10, x + 16, hz + 10, 0x88FFFFFF, 1.2f);
            g.rect(x0, hz + vh * .2f, vw, vh * .2f, 0xFFF0D28C);
            for (int i = 0; i < 6; i++) { float px = x0 - (x0 * .25f) % 300 + i * 300; palm(g, px + 60, hz + vh * .2f); }
        } else if (kind == 1) { // bosque: montañas lejanas y pinos
            float off = -(x0 * .15f) % 260; for (float x = x0 + off - 260; x < x0 + vw + 260; x += 260) g.poly(new float[]{x, hz, x + 130, hz - 70, x + 260, hz}, 0xFF9DB6C8, 0, 0);
            g.rect(x0, hz, vw, vh, 0xFF5E8C3A);
            float o2 = -(x0 * .35f) % 46; for (float x = x0 + o2 - 46; x < x0 + vw + 46; x += 46) { float hh = 46 + (hash((int) Math.floor((x + x0 * .35f) / 46), 3) & 15); g.poly(new float[]{x, hz + 6, x + 15, hz - hh, x + 30, hz + 6}, 0xFF2F6B3A, 0, 0); g.rect(x + 13, hz + 2, 4, 8, 0xFF5B3A22); }
        } else { // ciudad: edificios con ventanas
            float off = -(x0 * .18f) % 70; for (float x = x0 + off - 70; x < x0 + vw + 70; x += 70) { int k = hash((int) Math.floor((x + x0 * .18f) / 70), 9); float hh = 60 + (k & 63); g.rect(x, hz - hh, 60, hh + vh, 0xFF3A3F66); }
            float o2 = -(x0 * .38f) % 58; for (float x = x0 + o2 - 58; x < x0 + vw + 58; x += 58) {
                int k = hash((int) Math.floor((x + x0 * .38f) / 58), 5); float hh = 40 + (k & 63); g.rect(x, hz - hh + 30, 48, hh + vh, 0xFF22264A);
                for (float wy = hz - hh + 38; wy < hz + 20; wy += 10) for (float wx = x + 6; wx < x + 44; wx += 9) if ((hash((int) wx, (int) wy) & 3) != 0) g.rect(wx, wy, 4, 5, 0xFFFFD56B);
            }
        }
    }
    void palm(Gfx g, float x, float y) {
        g.poly(new float[]{x - 2, y, x + 2, y, x + 8, y - 50, x + 5, y - 50}, 0xFF8A6A3A, 0, 0);
        for (int i = 0; i < 5; i++) { float a = -2.6f + i * .55f, cx = x + 6, cy = y - 50; g.poly(new float[]{cx, cy, cx + (float) Math.cos(a) * 26, cy + (float) Math.sin(a) * 26 + 6, cx + (float) Math.cos(a + .2f) * 20, cy + (float) Math.sin(a + .2f) * 20}, 0xFF3F9A4A, 0, 0); }
    }
    static int mix(int a, int b, float k) {
        int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k), gg = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k), bb = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }
    /** Bases: paredes (lo que no es habitación), piezas fijas de la grilla, escarcha y puertas del jefe; solo lo que se ve. */
    void baseCells(Gfx g, World w, float x0, float y0, boolean back) {
        BaseRun run = w.run; final int C = Base.CELL; int wall = run.wallColor();
        int cx0 = (int) Math.floor(x0 / C), cy0 = (int) Math.floor(y0 / C), cx1 = (int) ((x0 + vw) / C), cy1 = (int) ((y0 + vh) / C);
        if (back) { // FONDO: detrás de los disparos y de todo
            if (!run.backs.isEmpty()) for (int cy = cy0; cy <= cy1; cy++) for (int cx = cx0; cx <= cx1; cx++) { Integer bk = run.backs.get(Base.key(cx, cy)); if (bk != null) backPiece(g, cx * C, cy * C, bk); }
            return; }
        for (int cy = cy0; cy <= cy1; cy++) { // paredes, en tiras por fila
            int start = Integer.MIN_VALUE;
            for (int cx = cx0; cx <= cx1 + 1; cx++) {
                boolean isWall = cx <= cx1 && run.roomAt(cx * C + 1, cy * C + 1) < 0 && !run.pitAt(cx * C + 1, cy * C + 1);
                if (isWall && start == Integer.MIN_VALUE) start = cx;
                if (!isWall && start != Integer.MIN_VALUE) { g.rect(start * C, cy * C, (cx - start) * C, C, wall); g.rect(start * C, cy * C, (cx - start) * C, 1, tone(wall, 1.2f, 10)); start = Integer.MIN_VALUE; }
            }
        }
        for (int cy = cy0; cy <= cy1; cy++) for (int cx = cx0; cx <= cx1; cx++) {
            int[] v = run.cells.get(Base.key(cx, cy)); if (v == null) continue;
            if (v[0] == Base.T_BACK) { backPiece(g, cx * C, cy * C, v[1]); continue; }
            kinPiece(g, cx * C, cy * C, v[0], v[1]);
            if (run.frost.contains(Base.key(cx, cy))) { g.rect(cx * C, cy * C, C, 6, 0xDDEEF6FF); g.rect(cx * C, cy * C + 6, C, 3, 0x88EEF6FF); }
        }
        for (int[] d : run.doors) { g.rect(d[0], d[1], d[2], d[3], INK); g.rect(d[0] + 1, d[1] + 1, d[2] - 2, d[3] - 2, 0xFF8D99A8); }
    }
    /** Piezas que se mueven y enemigos. */
    void baseThings(Gfx g, World w) {
        BaseRun run = w.run;
        for (BaseRun.Kin k : run.kin) { if (!k.on) continue; kinPiece(g, k.x(), k.y(), k.mat, k.color); }
        for (BaseRun.Foe f : run.foes) if (f.alive) {
            float cy = f.y - f.h / 2;
            if (f.rot != 0) { g.save(); g.translate(f.x, cy); g.rotate(f.rot); g.translate(-f.x, -cy); foe(g, f, w.tick); g.restore(); } else foe(g, f, w.tick); // lanzado: gira
            if (f.frozenT > 0) { float hw = f.hw + 4, top = f.y - f.h - 6; g.rrect(f.x - hw, top, hw * 2, f.y - top + 1, 3, 0x9ACDEBFF, 0xFFEAF8FF, 1.2f); g.line(f.x - hw + 3, top + 4, f.x - hw + 9, top + 10, 0xCCFFFFFF, 1.2f); } // cubo de hielo
            if (f.stunT > 0) for (int i = 0; i < 3; i++) { double a2 = w.tick * .2 + i * 2.1; g.circle(f.x + (float) Math.cos(a2) * (f.hw + 2), f.y - f.h - 4 + (float) Math.sin(a2) * 3, 1.8f, 0xFFFFD93D, 0, 0); } // estrellitas: aturdido
            if (f.lassoT > 0) g.circle(f.x, cy, f.hw + 5, 0, 0xAAFF8A3D, 1.5f); // atado al rayo
        }
        for (BaseRun.Bullet b : run.bullets) if (b.kind == 1) { g.rrect(b.x - 2.5f, b.y - 9, 5, 11, 2, 0xFFD6DCE6, INK, .8f); g.rect(b.x - 2.5f, b.y - 2, 5, 2, 0xFFE8323C); }
    }
    /** FONDO: pared de atrás, oscura y sin borde (no choca). */
    static void backPiece(Gfx g, float x, float y, int color) {
        final int S = Base.CELL; int c = tone(color | 0xFF000000, .55f, 0);
        g.rect(x, y, S, S, c); g.rect(x, y, S, 1, tone(c, 1.15f, 6)); g.rect(x, y, 1, S, tone(c, 1.1f, 4));
        for (int i = 0; i < 6; i++) { int h = hash(i, (int) (x * 3 + y)); g.rect(x + 3 + (h & 25), y + 3 + (h >> 5 & 25), 1, 1, tone(c, .75f, 0)); }
    }
    static void kinPiece(Gfx g, float x, float y, int mat, int color) {
        final int S = Base.CELL;
        switch (mat) {
            case Base.T_PANEL: g.rect(x, y, S, S, INK); g.rect(x + 1, y + 1, S - 2, S - 2, 0xFF8214FF); g.rect(x + 1, y + 1, S - 2, 2, 0xFFB46BFF); break;
            case Base.T_STEEL: g.rect(x, y, S, S, INK); g.rect(x + 1, y + 1, S - 2, S - 2, 0xFF3A3F55); g.rect(x + 1, y + 1, S - 2, 2, 0xFF5A6180); for (int i = 0; i < 4; i++) g.rect(x + (i % 2 == 0 ? 5 : S - 7), y + (i < 2 ? 5 : S - 7), 2, 2, 0xFF8D99A8); break;
            case Base.T_WOOD: g.rect(x, y, S, S, INK); g.rect(x + 1, y + 1, S - 2, S - 2, color); for (int j = 8; j < S; j += 8) g.rect(x + 1, y + j, S - 2, 1, tone(color, .78f, 0)); break;
            default: g.rect(x, y, S, S, INK); g.rect(x + 1, y + 1, S - 2, S - 2, color); g.rect(x + 1, y + 1, S - 2, 2, tone(color, 1.25f, 30));
                for (int i = 0; i < 14; i++) { int h = hash(i, (int) (x * 7 + y)); g.rect(x + 2 + (h & 27), y + 4 + (h >> 5 & 25), 1, 1, tone(color, .7f, 0)); }
        }
    }
    /** Enemigos: dron de ataque, torreta de un ojo, badpal de dos ojos y la máquina del jefe. */
    static void foe(Gfx g, BaseRun.Foe f, int tick) {
        boolean flash = f.hurtT > 0 && f.hurtT % 4 < 2; int body = flash ? 0xFFFFFFFF : 0xFF7D8699, dark = flash ? 0xFFFFFFFF : 0xFF4A5164;
        float x = f.x, y = f.y;
        switch (f.type) {
            case BaseRun.DRONE: {
                float cy = y - 8, rot = (tick % 6) * 1.2f;
                g.line(x - 15, cy - 9, x - 4, cy - 6, INK, 1.2f); g.line(x + 15, cy - 9, x + 4, cy - 6, INK, 1.2f);
                g.line(x - 15 - 5 * (float) Math.cos(rot), cy - 10, x - 15 + 5 * (float) Math.cos(rot), cy - 10, 0xFF2C323F, 1.5f); g.line(x + 15 - 5 * (float) Math.cos(rot), cy - 10, x + 15 + 5 * (float) Math.cos(rot), cy - 10, 0xFF2C323F, 1.5f);
                g.rrect(x - 11, cy - 7, 22, 13, 5, body, INK, 1.2f); g.rect(x - 5, cy + 5, 10, 3, dark);
                g.circle(x + (float) Math.cos(f.aim) * 3, cy + (float) Math.sin(f.aim) * 2, 3, 0xFFFF3030, INK, .8f); break; }
            case BaseRun.TURRET: {
                g.rrect(x - 10, y - 6, 20, 6, 2, dark, INK, 1.2f);
                g.circle(x, y - 8, 8, body, INK, 1.2f); g.rect(x - 8, y - 8, 16, 3, body);
                float ex = x + (float) Math.cos(f.aim) * 3, ey = y - 9 + (float) Math.sin(f.aim) * 2;
                g.circle(ex, ey, 3.6f, 0xFF1A1A1A, 0, 0); g.circle(ex, ey, 2.2f, 0xFFFF2A2A, 0, 0); break; }
            case BaseRun.BADPAL: {
                boolean sit = f.sitting(); float top = y - (sit ? 12 : 18), step = sit ? 0 : (float) Math.sin(tick * .3f) * 2;
                if (!sit) { g.line(x - 4, top + 11, x - 5 + step, y, INK, 2); g.line(x + 4, top + 11, x + 5 - step, y, INK, 2); }
                g.rrect(x - 9, top, 18, 12, 4, 0xFF5E8C3A, INK, 1.2f);
                for (int s = -1; s <= 1; s += 2) { float ex = x + f.dir * 2 + s * 4; g.circle(ex, top + 5, 2.6f, 0xFFF2F2F2, INK, .7f); g.circle(ex + f.dir, top + 5, 1.2f, sit ? 0xFFFF3030 : 0xFF2A2A2A, 0, 0); } break; }
            default: { // jefe: prensa con orugas y un visor
                float top = y - f.h;
                g.rrect(x - 30, y - 14, 60, 14, 6, 0xFF2C323F, INK, 1.5f); for (int i = 0; i < 5; i++) g.circle(x - 22 + i * 11, y - 7, 3.5f, 0xFF5A6180, INK, .8f);
                g.rrect(x - 26, top + 10, 52, f.h - 24, 5, flash ? 0xFFFFFFFF : 0xFFB5482E, INK, 1.5f);
                g.rect(x - 26, top + 10, 52, 5, 0xFF8E1F2A);
                g.rrect(x - 18 + f.dir * 4, top + 20, 36, 10, 3, 0xFF1A1A1A, INK, 1);
                g.rect(x - 12 + f.dir * 6, top + 23, 12, 4, 0xFFFF3030);
                g.rrect(x - 34, top, 68, 12, 3, body, INK, 1.5f); // la prensa
                g.rect(x + f.dir * 26 - 4, top + 34, 8, 8, dark);
            }
        }
    }
    void baseLights(Gfx g, World w) {
        for (BaseRun.Bullet b : w.run.bullets) {
            if (b.kind == 0) { g.glow(b.x, b.y, 7, 0xCCFF4A6A); g.circle(b.x, b.y, 2.2f, 0xFFFFE0E8, 0, 0); }
            else if (b.kind == 1) { g.glow(b.x, b.y - 4, 5, 0x99FFA22E); }
            else { g.glow(b.x, b.y, 10, 0xAAFFC83D); g.rect(b.x - 6, b.y - 6, 12, 8, 0x88FFF1B0); }
        }
    }
    /** La vista del personaje que causó el efecto; los enemigos de las bases (who = -1) usan una de sobra que no se dibuja. */
    final RobotArt.View spare = new RobotArt.View();
    RobotArt.View view(int who) { return who >= 0 && who < views.length && views[who] != null ? views[who] : spare; }
    public void drawWorld(Gfx g, World w, int who) {
        whoNow = who;
        if (T != w.t) { boolean grew = T.TW * T.TH != w.t.TW * w.t.TH; size(w.t); if (grew) { for (int i = 0; i < w.t.dirty.length; i++) w.t.dirty[i] = true; bgNew = true; } }
        zoom = g.h() / 280f * zoomMul; vw = g.w() / zoom; vh = g.h() / zoom;
        if (freeCam) { // editor: se puede llevar cualquier borde o esquina del mapa hasta el centro de la pantalla
            float mx = vw * .45f, my = vh * .45f, lx = vw / 2f - mx, hx = T.W - vw / 2f + mx, ly = vh / 2f - my, hy = T.H - vh / 2f + my;
            camX = lx > hx ? T.W / 2f : Math.max(lx, Math.min(hx, camX)); camY = ly > hy ? T.H / 2f : Math.max(ly, Math.min(hy, camY));
        }
        else camera(w, who);
        float x0 = camX - vw / 2f, y0 = camY - vh / 2f; vx0 = x0; vy0 = y0;
        g.clear(0xFFC7D2E0);
        g.save(); g.scale(zoom, zoom);
        float sx = shake > .3f ? (r.nextFloat() - .5f) * shake : 0, sy = shake > .3f ? (r.nextFloat() - .5f) * shake : 0;
        g.translate(-x0 + sx, -y0 + sy);
        if (w.run != null && w.run.base.bg != 0) scenery(g, w.run.base.bg, x0, y0); // bases: bosque, playa o ciudad
        else {
            if (bgNew) paintBg();
            float bx0 = x0 * .55f, by0 = y0 * .55f;
            for (int q = (int) Math.floor(by0 / BG); q * BG < by0 + vh; q++) for (int k = (int) Math.floor(bx0 / BG); k * BG < bx0 + vw; k++) { g.tile(-1, bg, BG, bgNew, x0 + k * BG - bx0, y0 + q * BG - by0); bgNew = false; }
        }
        int S = Terrain.TILE, budget = 3; Terrain t = w.t; boolean cells = t.tex == null; // bases: se dibujan sus cuadros, no hay mapa de colores
        if (!cells) for (int ty = Math.max(0, (int) (y0 / S)); ty <= Math.min(T.TH - 1, (int) ((y0 + vh) / S)); ty++) // qué cuadros se rehacen este cuadro
            for (int tx = Math.max(0, (int) (x0 / S)); tx <= Math.min(T.TW - 1, (int) ((x0 + vw) / S)); tx++) {
                int id = ty * T.TW + tx; boolean d = t.dirty[id] && (!loaded[id] || budget-- > 0); // como mucho 3 relieves por cuadro
                fresh[id] = d; if (d) { t.dirty[id] = false; loaded[id] = true; }
            }
        layerPass(g, t, false, x0, y0); // fondo: detrás de todo
        for (Bonus b : w.bonus) crate(g, b.x, b.y, b.kind);
        if (cells) baseCells(g, w, x0, y0, true); // bases: paredes y FONDO, detrás de los disparos
        for (Shot s : w.shots) look(g, s, false);
        if (cells) baseCells(g, w, x0, y0, false);
        else for (int ty = Math.max(0, (int) (y0 / S)); ty <= Math.min(T.TH - 1, (int) ((y0 + vh) / S)); ty++)
            for (int tx = Math.max(0, (int) (x0 / S)); tx <= Math.min(T.TW - 1, (int) ((x0 + vw) / S)); tx++) {
                int id = ty * T.TW + tx; boolean d = fresh[id];
                if (d) fillTile(t, tx, ty);
                g.tile(id, px, S, d, tx * S, ty * S);
            }
        for (Prop p : w.props) if (!p.gone && p.x < x0 + vw && p.x + p.w > x0 && p.y < y0 + vh && p.y + p.h > y0) { prop(g, p); damage(g, p); }
        for (World.Pillar p : w.pillars) if (p.wait == 0 && p.h > 0) pillar(g, w, p); // GROUND BENDER: opaco, con el terreno
        for (int[] m : w.muds) { float k = Math.min(1, Math.min(m[2] / 8f, (World.MUD_LIFE - m[2]) / 30f)); // MUD BALL: charco de barro irregular
            int n = 16; float[] p = new float[n * 2], q = new float[n * 2];
            for (int i = 0; i < n; i++) { float an = i * 6.2832f / n, rr = World.MUD_W * k * (.7f + .45f * World.Pillar.jag(m[0], i)); p[2 * i] = m[0] + (float) Math.cos(an) * rr; p[2 * i + 1] = m[1] - 1 + (float) Math.sin(an) * rr * (.12f + .08f * World.Pillar.jag(m[1], i)); q[2 * i] = m[0] - 4 + (p[2 * i] - m[0]) * .55f; q[2 * i + 1] = m[1] - 2 + (p[2 * i + 1] - m[1] + 1) * .5f; }
            g.poly(p, 0xEE5A3C20, 0xFF3A2410, 1); g.poly(q, 0x998E6A44, 0, 0);
            for (int i = 0; i < 3; i++) { float mt = ((m[2] + i * 17) % 40) / 40f; g.circle(m[0] - 16 + i * 14, m[1] - 2 - mt * 3, 1.5f, alpha(0xFF8E6A44, 1 - mt), 0, 0); } }
        for (int[] l : w.lavas) { float k = Math.max(0, (l[2] - (World.LAVA_LIFE - 80)) / 80f); // LAVA BUCKET: lava sobre el suelo que se va oscureciendo al enfriarse
            g.poly(ellipse(l[0], l[1] - 1.8f, 3.6f, 2.6f), mix(0xFFFF5A10, 0xFF2A2624, k), 0, 0); if ((l[0] + l[1]) % 3 == 0) g.circle(l[0] + (float) Math.sin(l[2] * .15f + l[0]) * 1f, l[1] - 1.5f, 1.4f, mix(0xFFFFD23A, 0xFF4A3A30, k), 0, 0); }
        if (w.run != null) baseThings(g, w);
        for (P p : ps) if (p.kind == CHUNK) {
            g.save(); g.translate(p.x, p.y); g.rotate(p.rot); float z = p.size, k = p.slot % 3 * .2f + .6f;
            g.poly(new float[]{-z, -z * k, z * .7f, -z, z, z * .4f, -z * .3f, z * k}, p.color, 0x66141414, .5f); g.restore();
        }
        for (P p : ps) if (p.kind == ARMOR || p.kind == BONE) { g.save(); g.translate(p.x, p.y); g.rotate(p.rot); if (p.kind == ARMOR) RobotArt.piece(g, p.slot, p.color); else RobotArt.bonePiece(g, p.slot); g.restore(); }
        for (int i = 0; i < w.robots.length; i++) {
            Robot o = w.robots[i];
            if (o.finalT > 0) { // última vida: blanco y brillando cada vez más
                float k = 1 - o.finalT / (float) Robot.FINAL;
                g.save(); g.translate(o.px, o.py - 27); g.rotate(-o.facing * .5f * Math.min(1, k * 1.6f)); g.translate(-o.px, -(o.py - 27)); // gira un poco hacia atrás
                RobotArt.draw(white.whiten(g, Math.min(1, .35f + k)), views[i], o, RobotArt.COLOR[i]); g.restore();
                g.additive(true); float pul = (float) Math.sin(o.finalT * (.25f + k * .6f)) * .5f + .5f;
                g.glow(o.px, o.py - 27, 30 + 50 * k + 8 * pul, (int) (120 + 135 * k * (.6f + .4f * pul)) << 24 | 0xFFFFFF); g.additive(false); continue; }
            if (!o.alive()) continue;
            if (o.rope != 0) { float hx = o.px + o.facing * 12, hy = o.py - 33; g.line(hx, hy, o.rx, o.ry, INK, 1.1f); g.circle(o.rx, o.ry, 2.4f, 0xFFFFFFFF, INK, .7f); }
            RobotArt.draw(g, views[i], o, RobotArt.COLOR[i]);
            if (o.frozenT > 0) iceCube(g, o); // congelado: dentro de un cubo de hielo
            if (o.snowT > 0) snowPile(g, o); // atascado en nieve
        }
        for (Robot o : w.robots) if (o.alive() && o.finalT == 0) laserSight(g, w, o); // RIFLE: mira láser roja
        for (Shot s : w.shots) if (s.w.cursor && !s.dead && s.owner == whoNow) xCursor(g, w, s); // ROCK PILAR: la X solo la ve quien la maneja
        for (Shot s : w.shots) if (s.w.bubble && !s.dead) { boolean sk = s.sucked != null; if (sk) { float k = Math.max(.05f, s.suckR / s.suckR0); g.save(); g.translate(s.x, s.y); g.scale(k, k); g.translate(-s.x, -s.y); } bubble(g, s, w); if (sk) g.restore(); } // las burbujas van delante de quien atrapan
        for (Robot o : w.robots) if (o.caged != null && o.alive()) cage(g, o, w.tick); // ROBOT TRAP: esfera de energía alrededor del atrapado
        for (Shot s : w.shots) if (s.w.poison && !s.dead && s.iceT == 0) { boolean sk = s.sucked != null; if (sk) { float k = Math.max(.05f, s.suckR / s.suckR0); g.save(); g.translate(s.x, s.y); g.scale(k, k); g.translate(-s.x, -s.y); } poisonBlob(g, s); if (sk) g.restore(); } // POISON WATER: delante de quien está adentro
        for (float[] l : w.leaves) leaf(g, l, w.tick); // hojitas de las lianas de madera
        for (float[] p : w.portals) portal(g, w, p); // PORTAL GUN
        for (Robot o : w.robots) if (o.alive() && o.staticT > 0) staticSphere(g, o, w.tick); // STATIC FIELD
        for (Shot s : w.shots) if (s.w.aqua && !s.dead && s.iceT == 0) aquaBlob(g, s); // ACUA BENDER: cuerpo de agua azul, translúcido
        for (Shot s : w.shots) if (s.w.sand && !s.dead) sandCloud(g, s); // SAND STORM: tapa la vista
        for (int[] f : w.fogs) { // TOXIC FOG: niebla morada espesa encima de todo: no deja ver lo que hay adentro
            float k = Math.min(1, Math.min(f[3] / 15f, (World.FOG_LIFE - f[3]) / 40f)); if (k <= 0) continue;
            for (int i = 0; i < 5; i++) { float a = f[3] * .02f + i * 1.257f + f[0] * .01f, rr = f[2] * (.55f + .12f * (i % 3)); g.circle(f[0] + (float) Math.cos(a) * f[2] * .35f, f[1] + (float) Math.sin(a) * f[2] * .25f, rr, alpha(i % 2 == 0 ? 0xFF5E2380 : 0xFF7A35A0, .78f * k), 0, 0); }
            g.circle(f[0], f[1], f[2] * .6f, alpha(0xFF4A1A66, .85f * k), 0, 0); }
        woodCracks(g, w);
        water(g, w, x0, y0);
        for (P p : ps) {
            float k = p.life / p.max;
            if (p.kind == SQUARE) g.rect(p.x, p.y, p.size, p.size, p.color);
            else if (p.kind == SMOKE) g.circle(p.x, p.y, p.size * (1.6f - .8f * k), (int) ((p.color >>> 24) * Math.min(1, k * 1.6f)) << 24 | p.color & 0xFFFFFF, 0, 0);
            else if (p.kind == DUST) g.circle(p.x, p.y, p.size * (2 - k), (int) ((p.color >>> 24) * k) << 24 | p.color & 0xFFFFFF, 0, 0);
            else if (p.kind == NUM) { PixelFont.tiny(g, "-1", p.x + .7f, p.y + .7f, alpha(0xFF2A0A04, Math.min(1, k * 2)), 0); PixelFont.tiny(g, "-1", p.x, p.y, alpha(p.color, Math.min(1, k * 2)), 0); } // QUEMADO: -1
        }
        g.additive(true); // de aquí en adelante, luces
        if (w.run != null) baseLights(g, w);
        for (int[] p : w.powders) { float k = 1 - p[2] / (float) World.POWDER_LIFE; g.glow(p[0], p[1] - 8, World.POWDER_R * (1.1f - .3f * k), alpha(0xFFE8F6FF, .55f * k)); } // polvo que congela
        for (int[] l : w.lavas) { float k = 1 - Math.max(0, (l[2] - (World.LAVA_LIFE - 80)) / 80f); if (k > 0 && (l[0] + l[1]) % 3 == 0) g.glow(l[0], l[1] - 2, 9 + (float) Math.sin(l[2] * .2f + l[0]) * 1.5f, alpha(0xFFFF6A10, .55f * k)); }
        for (Robot o : w.robots) if (o.alive() && o.whipT > 0) whip(g, o, w.tick);
        for (Robot o : w.robots) if (o.alive() && o.flyT > 0) flyFlames(g, o, w.tick); // FLAME FLY
        for (Robot o : w.robots) if (o.alive() && (o.zapT > 0 || o.voltT > 0)) { float k = o.voltT > 0 && o.voltT < Robot.VOLT_RUN ? 1 : .55f; g.glow(o.px, o.py - 27, 30 + (w.tick % 3) * 3, alpha(0xFFFFE23A, .45f * k)); // brillo eléctrico
            if (o.voltT > 0 && o.voltT < Robot.VOLT_RUN) for (int i = 1; i <= 4; i++) g.glow(o.px - o.voltVx * i * 9, o.py - 27 - o.voltVy * i * 9, 20 - i * 3, alpha(0xFFFFF27A, .4f - i * .08f)); } // estela del VOLT RUSH
        for (int[] f : w.fires) tongue(g, f[0], f[1] + 3, Math.min(4, 2 + f[2] / 25f) - (float) Math.sin(f[2] * .2f + f[0]) * .4f, f[2], f[0] * 7 + f[1], .5f); // madera ardiendo
        for (int i = 0; i < w.robots.length; i++) { Robot o = w.robots[i]; if (o.burnT > 0 && o.alive()) for (int q = 0; q < 3; q++) { int a = w.tick + q * 9; tongue(g, o.px - 7 + q * 7, o.py - o.h * (.35f + .25f * (q % 2)), 2.2f + .8f * (float) Math.sin(a * .25f), a, i * 31 + q, .55f); } } // QUEMADO: llamitas encima
        for (P p : ps) {
            float k = p.life / p.max;
            switch (p.kind) {
                case FIRE: g.glow(p.x, p.y, p.size * 2.2f * k + 1, alpha(p.color, k)); break;
                case TRAIL: g.glow(p.x, p.y, p.size * (.4f + .8f * k), alpha(p.color, k * .9f)); break;
                case EMBER: g.glow(p.x, p.y, p.size * 2, alpha(p.color, k)); g.rect(p.x - .5f, p.y - .5f, 1, 1, alpha(0xFFFFE0A0, k)); break;
                case SPARK: g.line(p.x, p.y, p.x - p.vx * 1.8f, p.y - p.vy * 1.8f, alpha(p.color, k), .9f); if (!lite) g.glow(p.x, p.y, 3, alpha(p.color, k * .6f)); break;
                default:
            }
        }
        for (float[] b : beams) {
            boolean gs = b[5] == 1; float k = gs ? b[4] / 12 : b[4] / 3; int c = gs ? 0xFF3F8BFF : 0xFFFF2A4A;
            g.line(b[0], b[1], b[2], b[3], alpha(c, .3f * k), gs ? 9 * k : 5); g.line(b[0], b[1], b[2], b[3], alpha(c, .8f * k), gs ? 4 * k : 2); g.line(b[0], b[1], b[2], b[3], alpha(0xFFFFFFFF, k), gs ? 1.6f * k : .8f);
            g.glow(b[2], b[3], gs ? 14 : 7, alpha(c, k));
        }
        for (float[] b : bolts) bolt(g, b);
        for (float[] b : arcs) arc(g, b);
        for (float[] b : booms) boom(g, b);
        world = w;
        for (Shot sh : w.shots) look(g, sh, true);
        for (Robot o : w.robots) if (o.alive() && o.beamT > 0) proton(g, o.px + o.facing * 16, o.py - 31, o.beamX, o.beamY, w.tick); // rayo continuo
        for (Robot o : w.robots) if (o.alive() && o.lassoT > 0) { // atrapado por el Proton Ray: lazo
            float cy = o.py - 28;
            for (int i = 0; i < 2; i++) { float rr = 11 + i * 4 + (float) Math.sin((w.tick + i * 9) * .3f) * 1.5f; g.save(); g.translate(o.px, cy + (i == 0 ? -6 : 8)); g.scale(1, .35f); g.circle(0, 0, rr, 0, 0xCCFF8A1A, 2.2f); g.circle(0, 0, rr, 0, 0xEEFFE6B0, .8f); g.restore(); }
        }
        g.additive(false);
        if (w.run != null) pits(g, w);
        layerPass(g, t, true, x0, y0); // encima de todo
        for (int i = 0; i < fresh.length; i++) fresh[i] = false;
        g.restore();
        lastW = w; lastWho = who;
    }
    World lastW; int lastWho, uw = 320, uh = 190;
    /** Nombres y flecha del rival, dibujados en la capa de interfaz (pixel art) de escala s. */
    public void overlay(Gfx g, int s) {
        if (lastW == null) return;
        uw = (g.w() + s - 1) / s; uh = (g.h() + s - 1) / s; // tamaño de la capa de interfaz
        labels(g, lastW, s); pointer(g, lastW, lastWho, s); feedDraw(g);
    }
    /** Nombres de los jugadores (en línea se dibujan sobre cada personaje). */
    public String[] names = {"PLAYER 1", "PLAYER 2"}; public boolean showNames;
    /** Editor de niveles: cámara libre y zoom propio. */
    public boolean freeCam; public float zoomMul = 1;
    public float vwNow() { return vw; }
    /** Agua: celeste translúcido desde la superficie hacia abajo, con una línea ondulada. */
    void water(Gfx g, World w, float x0, float y0) {
        if (w.water < 0) return; float top = w.water;
        g.rect(x0, top, vw, T.H - top, 0x553C8CFF);
        int n = (int) (vw / 6) + 2; float[] q = new float[(n + 2) * 2]; int k = 0;
        for (int i = 0; i <= n; i++) { float x = x0 + i * 6; q[k++] = x; q[k++] = top + (float) Math.sin(x * .07f + w.tick * .08f) * 1.4f; }
        q[k++] = x0 + n * 6; q[k++] = top + 6; float[] wave = java.util.Arrays.copyOf(q, k);
        g.poly(wave, 0x6687C4FF, 0, 0);
        for (int i = 0; i + 3 < (n + 1) * 2; i += 2) g.line(q[i], q[i + 1], q[i + 2], q[i + 3], 0xCCE8F6FF, 1.2f);
    }
    /** Modo liviano: si el teléfono no alcanza a dibujar a tiempo, menos partículas y luces más simples. */
    public boolean lite;
    /** Avisos de bajas arriba de la pantalla. */
    public final ArrayList<String> feedMsg = new ArrayList<>(); final ArrayList<int[]> feedInfo = new ArrayList<>(); static final int FEED_T = 300;
    public void feed(String msg, int color) { feedMsg.add(0, msg); feedInfo.add(0, new int[]{FEED_T, color}); while (feedMsg.size() > 3) { feedMsg.remove(3); feedInfo.remove(3); } }
    public void feedClear() { feedMsg.clear(); feedInfo.clear(); }
    void feedStep() { for (int i = feedInfo.size() - 1; i >= 0; i--) if (--feedInfo.get(i)[0] <= 0) { feedMsg.remove(i); feedInfo.remove(i); } }
    void feedDraw(Gfx g) {
        float cx = uw / 2f;
        for (int i = 0; i < feedMsg.size(); i++) {
            int[] f = feedInfo.get(i); if (f[0] < 20 && f[0] % 4 < 2) continue;
            String m = feedMsg.get(i); float tw = PixelFont.width(m, 8); int x = Math.round(cx - tw / 2 - 5), y = 40 + i * 15, w = Math.round(tw + 10);
            g.rect(x, y, w, 13, 0xE6101330); g.rect(x, y, 2, 13, f[1]); g.rect(x + w - 2, y, 2, 13, f[1]); g.rect(x, y + 12, w, 1, INK);
            PixelFont.draw(g, m, cx, y + 10, 8, 0xFFFFF4D6, 0, 0xFF101330);
        }
    }
    static final int OUT = INK; static final float OW = 1.1f;
    /** Objetos del escenario dibujados en vector, encima del mapa. */
    void prop(Gfx g, Prop p) {
        float x = p.x, y = p.y, w = p.w, h = p.h;
        switch (p.kind) {
            case Terrain.COMPUTER: {
                g.rrect(x + .5f, y + .5f, w - 1, h - 1, 5, 0xFF6B6B6B, OUT, OW);
                g.rrect(x + 3, y + 3, w - 6, h - 6, 4, 0xFF5A5A5A, 0, 0);
                g.rrect(x + 6, y + 6, w - 12, 22, 2, 0xFF8A8A8A, OUT, OW * .8f);
                g.rect(x + 9, y + 9, w - 18, 16, 0xFF4E4E4E);
                float[] q = new float[22]; int ph = (p.x / 7 + (int) (p.hp * 3)) % 9;
                for (int i = 0; i < 11; i++) { q[i * 2] = x + 10 + i * (w - 20) / 10f; q[i * 2 + 1] = y + 17 + (float) Math.sin(i * 1.3 + ph) * 4 * (i % 3 == 1 ? 1.4f : .7f); }
                for (int i = 0; i < 10; i++) g.line(q[i * 2], q[i * 2 + 1], q[i * 2 + 2], q[i * 2 + 3], 0xFF2EE85A, 1.1f);
                int[] tone = {0xFFFFE23A, 0xFFFF2FD2, 0xFF2FC6FF, 0xFF3DDC97};
                for (int i = 0; i < 4; i++) { g.rect(x + 25 + i * 4, y + 33, 3, 3, tone[i]); g.rect(x + 25 + i * 4, y + 37, 3, 3, tone[(i + 2) % 4]); }
                reel(g, x + 15, y + 47); reel(g, x + w - 15, y + 47);
                break; }
            case Terrain.CRATE: {
                g.rect(x, y, w, h, OUT); g.rect(x + 1, y + 1, w - 2, h - 2, 0xFFCB8C3C);
                g.rect(x + 1, y + 1, w - 2, 4, 0xFFE3AD62); g.rect(x + 1, y + h - 5, w - 2, 4, 0xFFA66D29);
                g.line(x + 5, y + 6, x + w - 5, y + h - 6, 0xFF7D4E18, 2.6f); g.line(x + w - 5, y + 6, x + 5, y + h - 6, 0xFF7D4E18, 2.6f);
                g.rect(x + 1, y + 1, 4, h - 2, 0xFFB57A35); g.rect(x + w - 5, y + 1, 4, h - 2, 0xFFB57A35);
                break; }
            case Terrain.METAL: {
                g.rrect(x + .5f, y + .5f, w - 1, h - 1, 2, 0xFF8D99A8, OUT, OW);
                g.rect(x + 2, y + 2, w - 4, 3, 0xFFC1CBD7); g.rect(x + 2, y + h - 5, w - 4, 3, 0xFF5F6B7A);
                for (int i = 0; i < 4; i++) g.circle(x + (i % 2 == 0 ? 6 : w - 6), y + (i < 2 ? 8 : h - 8), 1.6f, 0xFFDDE3EA, OUT, .6f);
                break; }
            case Terrain.STONE: {
                g.rrect(x + .5f, y + .5f, w - 1, h - 1, 4, 0xFF9C9488, OUT, OW);
                g.rrect(x + 3, y + 3, w - 6, 6, 3, 0xFFB8B0A3, 0, 0);
                g.line(x + 4, y + h / 2, x + w - 4, y + h / 2, 0xFF5B554D, 1); g.line(x + w / 3, y + 4, x + w / 3, y + h / 2, 0xFF5B554D, 1); g.line(x + 2 * w / 3, y + h / 2, x + 2 * w / 3, y + h - 4, 0xFF5B554D, 1);
                break; }
            default:
        }
    }
    /** Carrete de cinta: círculo blanco con tres ventanas negras. */
    void reel(Gfx g, float x, float y) {
        g.circle(x, y, 9, 0xFFFFFFFF, OUT, OW);
        for (int i = 0; i < 3; i++) { double a = i * 2.094 - 1.57; g.circle(x + (float) Math.cos(a) * 4.6f, y + (float) Math.sin(a) * 4.6f, 2.1f, OUT, 0, 0); }
        g.circle(x, y, 1.4f, OUT, 0, 0);
    }
    /** Grietas según la resistencia que le queda al objeto. */
    void damage(Gfx g, Prop p) {
        if (p.hitT > 0) g.rect(p.x, p.y, p.w, p.h, 0x70FFFFFF);
        float k = 1 - p.hp / p.max; if (k <= .05f) return;
        int n = 1 + (int) (k * 5), h = p.x * 31 + p.y;
        for (int i = 0; i < n; i++) {
            h = h * 1103515245 + 12345;
            float x = p.x + (h >>> 8 & 255) / 255f * p.w, y = p.y + (h >>> 16 & 255) / 255f * p.h, a = (h >>> 3 & 63) / 10f, l = p.w * (.25f + k * .3f);
            float mx = x + (float) Math.cos(a) * l * .5f, my = y + (float) Math.sin(a) * l * .5f, ex = mx + (float) Math.cos(a + .8f) * l * .5f, ey = my + (float) Math.sin(a + .8f) * l * .5f;
            mx = Math.max(p.x, Math.min(p.x + p.w, mx)); my = Math.max(p.y, Math.min(p.y + p.h, my)); ex = Math.max(p.x, Math.min(p.x + p.w, ex)); ey = Math.max(p.y, Math.min(p.y + p.h, ey));
            g.line(x, y, mx, my, 0xDD141414, 1); g.line(mx, my, ex, ey, 0xDD141414, .8f);
        }
    }
    /** Nombres sobre los personajes, en la pantalla para que se lean nítidos. */
    /** Nombres sobre los personajes, con la fuente de pixel art, en la capa de interfaz de escala s. */
    void labels(Gfx g, World w, int s) {
        float lw = uw, k = zoom / s;
        for (int i = 0; i < w.robots.length; i++) {
            Robot o = w.robots[i]; RobotArt.View v = views[i];
            if (!o.alive()) continue;
            if (showNames) { // nombre sobre el personaje
                String n = names[i]; float nw = PixelFont.width(n, 8); int ny = Math.round((o.py - o.h - 2 - vy0) * k), nx = Math.round(Math.max(nw / 2 + 3, Math.min(lw - nw / 2 - 3, (o.px - vx0) * k)));
                g.rect(nx - nw / 2 - 2, ny - 8, nw + 4, 1, RobotArt.COLOR[i]);
                PixelFont.draw(g, n, nx, ny, 8, RobotArt.COLOR[i] == 0xFF2A2A2A ? 0xFFFFF4D6 : RobotArt.mixLight(RobotArt.COLOR[i]), 0, INK);
            }
            if (v.labelT <= 0 || v.labelT < 8 && v.labelT % 2 == 0) continue;
            float tw = PixelFont.width(v.label, 8); int ly = Math.round((o.py - o.h - 10 - (showNames ? 12 / k : 0) - (LABEL - v.labelT) / 6f - vy0) * k), lx = Math.round(Math.max(tw / 2 + 3, Math.min(lw - tw / 2 - 3, (o.px - vx0) * k)));
            g.rect(lx - tw / 2 - 2, ly - 9, tw + 4, 11, INK); g.rect(lx - tw / 2 - 2, ly + 2, tw + 4, 1, RobotArt.COLOR[i]);
            PixelFont.draw(g, v.label, lx, ly, 8, 0xFFFFF4D6, 0, 0);
        }
    }
    /** Flechas en el borde hacia cada rival que está fuera de la pantalla. */
    void pointer(Gfx g, World w, int who, int s) {
        Robot me = w.robots[who];
        for (Robot e : w.robots) {
            if (e == me || !e.alive() || e.team == me.team) continue;
            float k = zoom / s, lw = uw, lh = uh, sx = (e.px - vx0) * k, sy = (e.py - 30 - vy0) * k, m = 14;
            if (sx > 0 && sx < lw && sy > 0 && sy < lh) continue;
            float cx = lw / 2f, cy = lh / 2f, dx = sx - cx, dy = sy - cy, q = Math.min((lw / 2f - m) / Math.max(1, Math.abs(dx)), (lh / 2f - m) / Math.max(1, Math.abs(dy)));
            g.save(); g.translate(Math.round(cx + dx * q), Math.round(cy + dy * q)); g.rotate((float) Math.atan2(dy, dx));
            g.poly(new float[]{7,0, -5,-6, -2,0, -5,6}, RobotArt.COLOR[e.id], INK, 1); g.restore();
        }
    }
    /** Grietas en los trozos de madera dañados. */
    void woodCracks(Gfx g, World w) {
        if (w.woodDmg == null) return;
        int a = Math.max(0, (int) (vx0 / Terrain.FRAG) - 1), b = Math.min(T.FW - 1, (int) ((vx0 + vw) / Terrain.FRAG) + 1);
        int c = Math.max(0, (int) (vy0 / Terrain.FRAG) - 1), d = Math.min(T.FH - 1, (int) ((vy0 + vh) / Terrain.FRAG) + 1);
        for (int j = c; j <= d; j++) for (int i = a; i <= b; i++) {
            int f = j * T.FW + i, dmg = w.woodDmg[f]; if (dmg <= 0) continue;
            float k = dmg / (float) World.WOOD_HP; int x = w.t.fragX(f), y = w.t.fragY(f), h = hash(i, j);
            for (int n = 0; n < 2 + (int) (k * 4); n++) {
                float ang = (h >> n * 3 & 7) * .785f + n, len = 4 + k * 9;
                float x1 = x + (float) Math.cos(ang) * len, y1 = y + (float) Math.sin(ang) * len;
                if (w.t.at((int) x1, (int) y1) != Terrain.WOOD || w.t.at(x, y) != Terrain.WOOD) continue;
                g.line(x, y, x1, y1, 0xAA1A1208, 1.1f); g.line(x1, y1, x1 + (float) Math.cos(ang + 1) * len * .5f, y1 + (float) Math.sin(ang + 1) * len * .5f, 0x881A1208, .8f);
            }
        }
    }
    World world; int whoNow = -1;
    static int alpha(int c, float k) { return (int) (Math.max(0, Math.min(1, k)) * (c >>> 24)) << 24 | c & 0xFFFFFF; }
    /** Explosión de luz: fogonazo blanco, bola de fuego, núcleo amarillo y onda roja que se abre. */
    void boom(Gfx g, float[] b) {
        float t = b[3], k = t / BOOM_T, R = b[2], x = b[0], y = b[1];
        int st = b.length > 5 ? (int) b[5] : 0;
        if (st > 0) { // halo circular de luz
            int c = st == 1 ? 0xFF6FDDFF : st == 2 ? 0xFF8CFF6A : 0xFFFFFFFF;
            if (t < 5) g.glow(x, y, R * 1.7f, alpha(0xFFFFFFFF, 1 - t / 5));
            g.glow(x, y, R * (.6f + .5f * k), alpha(c, (1 - k) * (1 - k)));
            float rr = R * (.3f + 1.1f * (float) Math.sqrt(k));
            g.circle(x, y, rr, 0, alpha(c, (1 - k) * .5f), Math.max(.5f, R * .5f * (1 - k)));
            g.circle(x, y, rr, 0, alpha(0xFFFFFFFF, (1 - k) * .9f), Math.max(.4f, R * .14f * (1 - k)));
            return;
        }
        if (t < 5) g.glow(x, y, R * 1.9f, alpha(0xFFFFFFFF, 1 - t / 5));
        g.glow(x, y, R * (.75f + .55f * k), alpha(0xFFFF6A1A, (float) Math.pow(1 - k, 1.3)));
        g.glow(x, y, R * (.45f + .25f * k), alpha(0xFFFFE27A, (1 - k) * (1 - k)));
        float rr = R * (.35f + 1.05f * (float) Math.sqrt(k)), wd = Math.max(.5f, R * .32f * (1 - k));
        g.circle(x, y, rr, 0, alpha(0xFFFF2A2A, (1 - k) * .55f), wd * 2.2f);
        g.circle(x, y, rr, 0, alpha(0xFFFF6A4A, (1 - k) * .9f), wd);
    }
    /** Luz propia de cada proyectil. */
    final Recolor recolor = new Recolor();
    /** Para las herramientas: dibuja un disparo completo (cuerpo y luz). */
    public void drawShot(Gfx g, Shot s) { look(g, s, false); look(g, s, true); }
    /** Para las herramientas: solo el cuerpo (light = false) o solo la luz (light = true). */
    public void drawShotPart(Gfx g, Shot s, boolean light) { look(g, s, light); }
    /** Dibuja el cuerpo o la luz de un disparo con el aspecto de armas.txt: color, tamaño, luz y dibujo propio. */
    void look(Gfx g, Shot s, boolean light) {
        Wpn w = s.w; if (s.wait > 0) return;
        if (s.iceT > 0) { if (!light) frozenWater(g, s); return; } // hielo + agua: plataforma congelada
        if (light && !w.light) return;
        Gfx gg = w.tint != 0 ? recolor.with(g, w.tint) : g; float sc = w.size * (s.sucked != null ? Math.max(.05f, s.suckR / s.suckR0) : 1); boolean sz = sc != 1; // tragado: se encoge hasta desaparecer en el centro
        if (sz) { g.save(); g.translate(s.x, s.y); g.scale(sc, sc); g.translate(-s.x, -s.y); }
        if (!light && w.art != null) { // dibujo propio, mirando hacia donde vuela (sin quedar de cabeza al ir a la izquierda)
            float a = w.drone ? s.ang : (float) Math.atan2(s.vy, s.vx); boolean left = Math.cos(a) < 0;
            float tilt = 0, bob = 0; if (w.artBob) { tilt = (float) Math.sin(s.age * .11f) * .06f; bob = (float) Math.sin(s.age * .16f) * 1.05f; } // se mece como el dron
            g.save(); g.translate(s.x, s.y); g.rotate((left ? a - (float) Math.PI : a) + tilt); if (left) g.scale(-1, 1); if (bob != 0) g.translate(0, bob);
            Wpn.Art[] fr = w.frames != null && w.frames.length > 1 ? w.frames[(s.age / Math.max(1, w.artRate)) % w.frames.length] : w.art;
            for (Wpn.Art p : fr) g.shape(p.polys, p.fill, p.eo, p.stroke, p.stroke == 0 ? 0 : p.sw);
            g.restore();
        } else if (light) shotLight(gg, s); else shot(gg, s);
        if (sz) g.restore();
    }
    void shotLight(Gfx g, Shot s) {
        if (s.wait > 0) return;
        float sp = (float) Math.hypot(s.vx, s.vy);
        switch (s.w.look) {
            case Wpn.BULLET: g.line(s.x, s.y, s.x - s.vx * 1.6f, s.y - s.vy * 1.6f, 0x99FFC24A, 2.2f); g.line(s.x, s.y, s.x - s.vx * .9f, s.y - s.vy * .9f, 0xFFFFFFFF, .8f); g.glow(s.x, s.y, 4, 0x99FFD27A); break;
            case Wpn.ROCKET: { float nx = s.vx / Math.max(1, sp), ny = s.vy / Math.max(1, sp); g.glow(s.x - nx * 9, s.y - ny * 9, 7 + (s.age % 3), 0xEEFF8A2A); g.glow(s.x - nx * 8, s.y - ny * 8, 3, 0xFFFFF0C0); break; }
            case Wpn.FLAME: { float k = s.life > 0 && s.w.fuse > 0 ? s.life / (float) s.w.fuse : 1; g.glow(s.x, s.y, 4 + 9 * (1 - k * .5f), alpha(k > .6f ? 0xFFFFD040 : 0xFFFF6A10, .9f * Math.min(1, k * 2.5f))); break; }
            case Wpn.LEMON: g.glow(s.x, s.y, 8, 0xCCFFE23A); g.save(); g.translate(s.x, s.y); g.rotate((float) Math.atan2(s.vy, s.vx)); g.scale(1.5f, 1); g.circle(0, 0, 2.2f, 0xFFFFFDE0, 0, 0); g.restore(); break;
            case Wpn.FIREBALL: g.glow(s.x, s.y, 14 + s.age / 2 % 2 * 2, 0xEEFF6A10); g.glow(s.x, s.y, 7, 0xFFFFE07A); break;
            case Wpn.PILLAR: tongue(g, s.x, s.y, s.tongueStage(), s.age, (int) s.x, 1); break; // lengua de fuego en 5 etapas, hecha de fuego como el napalm
            case Wpn.JET: break;
            case Wpn.LAVAF: g.glow(s.x, s.y - 3, 9, 0xBBFF7A1A); break;
            case Wpn.LAVA: g.glow(s.x, s.y - 4, 6, 0x88FF7A1A); break;
            case Wpn.TESLA: if (s.bPhase == 1) { int ph = s.hops % Shot.TESLA_EVERY; float k = ph < 8 ? 1 - ph / 8f : .25f + .1f * (float) Math.sin(s.hops * .6f); g.glow(s.x, s.y - Shot.TESLA_H, 10 + 10 * k, alpha(0xFF9FD0FF, .5f + .5f * k));
                java.util.Random q = new java.util.Random(s.hops / 3 * 13L + s.owner); for (int i = 0; i < 2; i++) { float an = q.nextFloat() * 6.28f, x1 = s.x + (float) Math.cos(an) * 9, y1 = s.y - Shot.TESLA_H + (float) Math.sin(an) * 9; g.line(s.x, s.y - Shot.TESLA_H, (s.x + x1) / 2 + (q.nextFloat() - .5f) * 5, (s.y - Shot.TESLA_H + y1) / 2 + (q.nextFloat() - .5f) * 5, 0xCCE0F0FF, .8f); } } break;
            case Wpn.HOLE: if (s.w.hole) { float R = 20 * Math.min(1, s.age / 10f); for (int i = 0; i < 8; i++) { float an = i * .785f + s.age * .1f; g.glow(s.x + (float) Math.cos(an) * R * 1.7f, s.y + (float) Math.sin(an) * R * .7f, 9, 0x44FF7AE0); } } else g.glow(s.x, s.y, 7, 0x88B04FD8); break;
            case Wpn.TELE: g.glow(s.x, s.y, 16, 0xAAC77DFF); g.glow(s.x, s.y, 7, 0xEEFFFFFF); for (int i = 1; i <= 3; i++) g.glow(s.x - s.vx * i * 1.3f, s.y - s.vy * i * 1.3f, 7 - i * 1.5f, alpha(0xFF7FF0FF, .4f - i * .1f)); break;
            case Wpn.SNOW: case Wpn.SAND: case Wpn.SPRING: break;
            case Wpn.SHARD: g.glow(s.x, s.y, 11, 0x669AD8FF); break;
            case Wpn.BREEZE: g.glow(s.x, s.y, 7, 0x44CFEFFF); break;
            case Wpn.ZAP: { float d = Math.signum(s.vx == 0 ? 1 : s.vx); g.glow(s.x, s.y, 18, 0xBBFFE040); g.glow(s.x - d * 18, s.y, 14, 0x88FFD23A); g.glow(s.x - d * 34, s.y, 9, 0x55FFD23A); g.glow(s.x, s.y, 7, 0xEEFFFFFF); break; }
            case Wpn.NEEDLE: g.glow(s.x, s.y, 9, 0x449AD8FF); break;
            case Wpn.BOOMER: { int c = boomColor(s); g.glow(s.x, s.y, 16, alpha(c, .7f)); g.glow(s.x, s.y, 7, 0xCCFFFFFF);
                for (int i = 1; i <= 3; i++) g.glow(s.x - s.vx * i * 1.6f, s.y - s.vy * i * 1.6f, 9 - i * 2, alpha(c, .35f - i * .08f)); break; } // estela de plasma
            case Wpn.PLASMA: g.glow(s.x, s.y, 20 + s.age / 3 % 2 * 2, 0xEEFFC23A); g.glow(s.x, s.y, 9, 0xFFFFF6C0); g.circle(s.x, s.y, 4, 0xFFFFFFFF, 0, 0); break;
            case Wpn.LIGHT: g.glow(s.x, s.y, 11, 0xEE58D2FF); g.glow(s.x, s.y, 5, 0xFFE8FBFF); g.circle(s.x, s.y, 2.2f, 0xFFFFFFFF, 0, 0); break;
            case Wpn.GREEN: g.glow(s.x, s.y, 13, 0xCC5CFF3A); g.circle(s.x, s.y, 5, 0xFF46D62A, 0, 0); g.circle(s.x - 1.5f, s.y - 1.5f, 2, 0xFFD8FFC0, 0, 0); break;
            case Wpn.BLASER: { float n = Math.max(1, sp), ux = s.vx / n, uy = s.vy / n; for (int i = 0; i <= 4; i++) g.glow(s.x - ux * i * 6, s.y - uy * i * 6, 7, 0x5560FF4A); break; } // halo parejo a lo largo de la barra
            case Wpn.RAY: g.glow(s.x, s.y, 16, 0xEE6FDDFF); g.glow(s.x, s.y, 7, 0xFFFFFFFF); break;
            case Wpn.GAS: g.glow(s.x, s.y, 7, 0xAAFF9A2A); break;
            case Wpn.WIND: break;
            case Wpn.TRAP: {
                int t = s.stuck ? s.hops : 0; g.glow(s.x, s.y - 6.5f, 8, trapLight(s) & 0xFFFFFF | 0xCC000000);
                if (t > Shot.TRAP_OPEN && t < Shot.TRAP_END) { // haz de luz en triángulo: punta en la trampa, base ancha y brillante arriba
                    float k = Math.min(1, (t - Shot.TRAP_OPEN) / 12f) * Math.min(1, (Shot.TRAP_END - t) / 12f), pulse = 1 + .08f * (float) Math.sin(t * .35f);
                    float ty = s.y - 15, H = 150 * k, W = 46 * pulse; int N = 10;
                    for (int q = 0; q < N; q++) {
                        float a0 = q / (float) N, a1 = (q + 1) / (float) N, y0 = ty - H * a0, y1 = ty - H * a1, w0 = W * a0, w1 = W * a1;
                        g.poly(new float[]{s.x - w0, y0, s.x + w0, y0, s.x + w1, y1, s.x - w1, y1}, alpha(0xFFD9B8FF, k * (.10f + .45f * a1)), 0, 0);
                        g.poly(new float[]{s.x - w0 * .45f, y0, s.x + w0 * .45f, y0, s.x + w1 * .45f, y1, s.x - w1 * .45f, y1}, alpha(0xFFFFFFFF, k * (.08f + .4f * a1)), 0, 0);
                    }
                    g.save(); g.translate(s.x, ty - H); g.scale(1, .3f); g.glow(0, 0, W * 1.25f, alpha(0xFFF0E2FF, k)); g.restore(); // base brillante arriba
                    g.line(s.x - W, ty - H, s.x + W, ty - H, alpha(0xFFFFFFFF, k), 2.2f);
                    g.glow(s.x, s.y - 8, 14 * pulse, alpha(0xFFB25BFF, .6f * k));
                }
                break; }
            case Wpn.ORB: g.glow(s.x, s.y, 9, 0xEE3FD8FF); g.circle(s.x, s.y, 2, 0xFFFFFFFF, 0, 0); break;
            case Wpn.NUKE: g.glow(s.x, s.y, 14 + s.age / 4 % 2 * 3, 0xAAFFD040); break;
            case Wpn.SPARK: { int e = s.w.element; g.glow(s.x, s.y, e == Wpn.E_ELEC ? 7 : 5, e == Wpn.E_PLASMA ? 0xEEA64CFF : e == Wpn.E_ELEC ? 0xEEFFE040 : 0xEEFF9A2A); g.circle(s.x, s.y, 1.2f, e == Wpn.E_PLASMA ? 0xFFF0DDFF : 0xFFFFF0C0, 0, 0); break; }
            case Wpn.DIRT: g.glow(s.x, s.y, 12, 0xEEB98CFF); g.glow(s.x, s.y, 5, 0xFFFFFFFF); break;
            case Wpn.MINE: if (s.age / 12 % 2 == 0) g.glow(s.x, s.y - 1, 6, 0xEEFF2A2A); break;
            case Wpn.FIREWORK: { g.glow(s.x, s.y, 10, 0xAAFFB040); for (int i = 1; i <= 4; i++) g.glow(s.x - s.vx * i * 1.6f, s.y - s.vy * i * 1.6f + (i % 2) * 2, 7 - i, alpha(0xFFFFD27A, .6f - i * .12f)); break; }
            case Wpn.FWSPARK: { int c = FW_COLORS[(System.identityHashCode(s) >>> 4) % FW_COLORS.length]; float k = s.life > 0 ? Math.min(1, s.life / 25f) : 1; g.glow(s.x, s.y, 9, alpha(c, .85f * k)); break; }
            case Wpn.SEEKER: seekerFlame(g, s); break;
            case Wpn.ICEB: { g.glow(s.x, s.y, 18, 0x55CFEFFF); if (s.trail != null) for (int i = 3; i < s.trailN; i += 4) g.glow(s.trail[2 * i], s.trail[2 * i + 1], 12 - i * .5f, alpha(0xFFBFE8FF, .35f - i * .02f)); break; } // como el FLAMER: bolas de fuego que brillan, amarillas en la punta y naranjas en la cola
            case Wpn.DRONE: { g.glow(s.x, s.y, 12, 0x30FFFFFF); boolean low = s.life > 0 && s.life < 120; if (s.age / (low ? 4 : 10) % 2 == 0) g.glow(s.x, s.y - 4, 5, low ? 0xEEFF3A3A : 0xEE6AFF6A); break; } // luz: verde; roja y rápida si se acaba la batería
            case Wpn.MISSILE: { float n = Math.max(1, sp); g.glow(s.x - s.vx / n * 4, s.y - s.vy / n * 4, 4 + (s.age % 2), 0xEEFF8A2A); break; }
            case Wpn.GRENADE: if (s.age % 8 < 4) g.glow(s.x, s.y - 4, 3, 0xCCFFB02A); break;
            default:
        }
    }
    /** Bonus: píldoras de colores para curar, caja de balas para recargar. */
    /** Relámpago quebrado entre dos puntos: varias capas (halo celeste, núcleo blanco) que parpadean y se apagan. */
    void bolt(Gfx g, float[] b) {
        float k = b[4] / 10f; java.util.Random q = new java.util.Random((long) b[5] + (long) b[4] / 3); // cambia de forma cada pocos cuadros
        float x0 = b[0], y0 = b[1], dx = b[2] - b[0], dy = b[3] - b[1], len = (float) Math.hypot(dx, dy); int n = Math.max(3, (int) (len / 14));
        float[] p = new float[(n + 1) * 2]; for (int i = 0; i <= n; i++) { float t = i / (float) n, off = i == 0 || i == n ? 0 : (q.nextFloat() - .5f) * 16; p[2 * i] = x0 + dx * t - dy / Math.max(1, len) * off; p[2 * i + 1] = y0 + dy * t + dx / Math.max(1, len) * off; }
        boolean fire = b.length > 6 && b[6] == 1, yel = b.length > 6 && b[6] == 2; int outer = fire ? 0xFFFF7A1A : yel ? 0xFFFFD23A : 0xFF6FC8FF, core = fire ? 0xFFFFF0B0 : yel ? 0xFFFFFBE0 : 0xFFFFFFFF, gl = fire ? 0xFFFFB060 : yel ? 0xFFFFE680 : 0xFFBFE8FF; fire |= yel;
        for (int i = 0; i < n; i++) { g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], alpha(outer, .45f * k), (fire ? 10 : 7) * k); }
        for (int i = 0; i < n; i++) { g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], alpha(core, k), fire ? 3 : 2f); }
        g.glow(b[2], b[3], (fire ? 26 : 18) * k, alpha(gl, k)); g.glow(x0, y0, 10 * k, alpha(gl, k));
    }
    final java.util.ArrayList<float[]> arcs = new java.util.ArrayList<>();
    /** Arco eléctrico azul: curva (bezier) que sube entre los dos puntos, quebrada y que cambia de forma; se apaga en 14 cuadros. */
    void arc(Gfx g, float[] b) {
        float k = b[4] / 14f; if (k <= 0) return; java.util.Random q = new java.util.Random((long) b[5] + (long) b[4] / 2 * 7);
        int st = b.length > 6 ? (int) b[6] : 0, glowC = st == 1 ? 0xFFFFE04A : st == 2 ? 0xFFA9B8FF : 0xFF6FC8FF, twig = st == 1 ? 0xFFFFF09A : st == 2 ? 0xFFC8D4FF : 0xFF8FD8FF, halo = st == 1 ? 0xFFFFF2B0 : 0xFFBFE8FF; // 1: CHAIN LIGHTNING (amarillo, casi recto), 2: TESLA COIL
        float x0 = b[0], y0 = b[1], x1 = b[2], y1 = b[3], d = (float) Math.hypot(x1 - x0, y1 - y0), cx = (x0 + x1) / 2, cy = st == 0 ? Math.min(y0, y1) - 30 - d * .25f : (y0 + y1) / 2 - 6 - d * .06f; int n = 14; float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) { float t = i / (float) n, u = 1 - t, j = i == 0 || i == n ? 0 : (q.nextFloat() - .5f) * 10; p[2 * i] = u * u * x0 + 2 * u * t * cx + t * t * x1 + j; p[2 * i + 1] = u * u * y0 + 2 * u * t * cy + t * t * y1 + (q.nextFloat() - .5f) * 8 * (i == 0 || i == n ? 0 : 1); }
        for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], alpha(glowC, .45f * k), 9 * k);
        for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], alpha(0xFFFFFFFF, k), 2.4f);
        for (int b2 = 0; b2 < 3; b2++) { int i = 2 + q.nextInt(n - 4); g.line(p[2 * i], p[2 * i + 1], p[2 * i] + (q.nextFloat() - .5f) * 26, p[2 * i + 1] + (q.nextFloat() - .3f) * 22, alpha(twig, k), 1.3f); } // ramitas
        g.glow(x1, y1, 22 * k, alpha(halo, k)); g.glow(x0, y0, 10 * k, alpha(halo, k));
    }
    /** GROUND BENDER: roca gris con matices (pedido del usuario: sin puntos). Caras en bandas diagonales según la posición en el mundo,
     *  y el borde solo donde la roca toca el aire: los pilares que se montan uno sobre otro se ven como una sola pieza. */
    static final int[] EARTH_TONES = {0xFFAEADA8, 0xFF94959A, 0xFF7C7D84, 0xFF65666E};
    void pillar(Gfx g, World w, World.Pillar p) {
        int[] TONES = p.color == 0 ? EARTH_TONES : pillarTones(p.color);
        int top = p.top(), seed = p.kind * 131 + p.x; float sh = p.life < 60 && (p.life / 4) % 2 == 0 ? 1 : 0; // tiembla antes de deshacerse
        float ox = p.x + sh;
        for (int r = 0; r < p.h; r++) {
            int y = top + r, c = 0;
            while (c < p.w) {
                if (!p.m[r * p.w + c]) { c++; continue; }
                int tone = face(p.x + c, y), c0 = c; while (c < p.w && p.m[r * p.w + c] && face(p.x + c, y) == tone) c++;
                g.rect(ox + c0, y, c - c0, 1.6f, TONES[tone]); // 1.6: sin rayas entre filas
            }
        }
        for (int r = 0; r < p.h; r++) for (int c = 0; c < p.w; c++) { // borde: solo donde la roca (de cualquier pilar) toca el aire
            if (!p.m[r * p.w + c]) continue; int x = p.x + c, y = top + r;
            if (!rock(w, x - 1, y) || !rock(w, x + 1, y) || !rock(w, x, y - 1) || !rock(w, x, y + 1) && w.t.at(x, y + 1) == 0) g.rect(ox + c, y, 1.3f, 1.3f, 0xFF2C2D33);
        }
        for (int k = 0; k < 2 + p.kind; k++) { // grietas finas
            int r0 = (int) (p.maxH * (.2f + .6f * World.Pillar.jag(seed, 900 + k))) - (p.maxH - p.h), c0 = (int) (p.w * (.3f + .4f * World.Pillar.jag(seed, 950 + k)));
            int r1 = r0 + 6 + (int) (8 * World.Pillar.jag(seed, 990 + k)), c1 = c0 + (World.Pillar.jag(seed, 970 + k) > .5f ? 4 : -4);
            if (r0 >= 0 && r1 < p.h && c1 >= 0 && c1 < p.w && p.m[r0 * p.w + c0] && p.m[r1 * p.w + c1]) g.line(ox + c0, top + r0, ox + c1, top + r1, 0x99404148, 1);
        }
        if (p.h < p.maxH) for (int i = 0; i < 4; i++) { float a = (p.h * 7 + i * 41 + seed) % 100 / 100f; g.rect(ox - 5 + a * (p.w + 10), p.base - 2 - (p.h + i * 5) % 9, 3, 3, TONES[i % 4]); } // piedritas que saltan al subir
    }
    /** ROCK PILAR: cuatro tonos del color de la plataforma de donde salió (de más claro a más oscuro). */
    static int[] pillarTones(int c) { int[] t = new int[4]; float[] f = {1.15f, 1f, .84f, .68f}; for (int i = 0; i < 4; i++) t[i] = shade(c, f[i]); return t; }
    static int shade(int c, float f) { int r = Math.min(255, (int) ((c >> 16 & 255) * f)), gg = Math.min(255, (int) ((c >> 8 & 255) * f)), b = Math.min(255, (int) ((c & 255) * f)); return 0xFF000000 | r << 16 | gg << 8 | b; }
    /** RIFLE: línea roja (como en Liero) desde la mano hacia la mira, hasta el terreno o un personaje. Se ve si el RIFLE es el arma que está usando o si apunta con X. */
    void laserSight(Gfx g, World w, Robot o) {
        if (o.piloting() || o.frozenT > 0 || o.bubble != null) return;
        int slot = -1; Wpn cur = o.loadout[Math.max(0, Math.min(Robot.SLOTS - 1, o.lastSlot))];
        if (cur != null && cur.sight) slot = o.lastSlot; else if (o.aiming) for (int i = 0; i < Robot.SLOTS; i++) if (o.loadout[i] != null && o.loadout[i].sight) { slot = i; break; }
        if (slot < 0 || o.reload[slot] > 0) return;
        float a = (float) Math.toRadians(-o.aim - o.loadout[slot].angle), dx = (float) Math.cos(a) * o.facing, dy = (float) Math.sin(a);
        float x0 = o.px + o.facing * 14, y0 = o.py - (o.h != Robot.STAND_H ? 13 : 32), x = x0, y = y0; boolean hit = false;
        for (int i = 0; i < 260 && !hit; i++) { x += dx * 3; y += dy * 3; if (w.t.solid((int) x, (int) y)) break; for (Robot e : w.robots) if (e != o && e.alive() && e.hits(x, y)) { hit = true; break; } }
        int c = hit ? 0xFFFF2020 : 0xFFE0102A; float k = .5f + .15f * (float) Math.sin(w.tick * .3f);
        g.line(x0, y0, x, y, alpha(c, k * .45f), 2.2f); g.line(x0, y0, x, y, alpha(c, k + .2f), .8f);
        g.circle(x, y, hit ? 2.4f : 1.6f, alpha(0xFFFF4040, .95f), 0, 0); g.glow(x, y, hit ? 9 : 5, alpha(0xFFFF2020, .8f));
    }
    /** ROCK PILAR: la X que maneja su dueño, con una línea punteada hasta el suelo donde saldrá el pilar. */
    void xCursor(Gfx g, World w, Shot s) {
        int gx = (int) s.x, gy = (int) s.y, n = 0; boolean in = w.t.solid(gx, gy);
        if (in) { while (n < 300 && w.t.solid(gx, gy - 1)) { gy--; n++; } } else while (n < 400 && !w.t.solid(gx, gy + 1)) { gy++; n++; }
        boolean ok = in || n < 400; float k = s.age / 6 % 2 == 0 ? 1 : .75f;
        if (ok && !in) for (int y = (int) s.y + 10; y < gy - 2; y += 6) g.rect(s.x - .6f, y, 1.2f, 3, alpha(0xFFFFFFFF, .55f));
        if (ok) { g.poly(ellipse(gx, gy, World.XPILAR_W / 2f, 3), alpha(0xFFFF4A2A, .45f * k), alpha(0xFFFFFFFF, .7f), .8f); }
        float r = 8;
        g.line(s.x - r, s.y - r, s.x + r, s.y + r, 0xFF1A1A1A, 4.2f); g.line(s.x - r, s.y + r, s.x + r, s.y - r, 0xFF1A1A1A, 4.2f);
        int c = ok ? 0xFFFF4A2A : 0xFF9A9A9A; g.line(s.x - r, s.y - r, s.x + r, s.y + r, alpha(c, k), 2.4f); g.line(s.x - r, s.y + r, s.x + r, s.y - r, alpha(c, k), 2.4f);
    }
    /** SEEKER FLAMER: la lengua es una fila de llamas del FLAMER (las mismas bolas de fuego que brillan) por su recorrido: en la punta, nuevas y amarillas; en la cola, viejas, naranjas y más grandes. */
    void seekerFlame(Gfx g, Shot s) {
        int n = s.trail == null ? 1 : Math.max(1, s.trailN);
        for (int i = n - 1; i >= 0; i--) { float k = 1 - i / (float) Shot.TRAIL; // k: como la vida que le queda a una llama del FLAMER
            float x = i == 0 ? s.x : s.trail[2 * i], y = (i == 0 ? s.y : s.trail[2 * i + 1]) - (1 - k) * 5, j = (float) Math.sin(s.age * .7f + i * 1.9f) * (1 - k) * 2.5f;
            g.glow(x + j, y, 4 + 9 * (1 - k * .5f), alpha(k > .6f ? 0xFFFFD040 : 0xFFFF6A10, .9f * Math.min(1, k * 2.5f)));
            if (i % 2 == 1) g.glow(x - j, y + (1 - k) * 3, 3 + 6 * (1 - k * .5f), alpha(0xFFFF6A10, .7f * Math.min(1, k * 2.5f))); }
    }
    /** ACUA BENDER: un cuerpo de agua como la burbuja del POISON WATER, pero azul y más chico. */
    public static final float AQUA_R = 18;
    /** El agua se nota desplazándose: el frente es redondo y grande, y atrás se estira en una colita (como "<" al ir a la derecha), más larga mientras más rápido va. */
    void aquaBlob(Gfx g, Shot s) {
        float sp = (float) Math.hypot(s.vx, s.vy), ux = sp > .1f ? s.vx / sp : 1, uy = sp > .1f ? s.vy / sp : 0, R = AQUA_R, t = s.age;
        // la colita sigue el camino recorrido (Shot.trail): se curva como una gota que se arrastra
        float L = R * (.6f + 2.2f * Math.min(1, sp / 5f)); int m = 1; float[] cx = new float[Shot.TRAIL + 2], cy = new float[Shot.TRAIL + 2], cd = new float[Shot.TRAIL + 2];
        cx[0] = s.x; cy[0] = s.y; float acc = 0;
        if (s.trail != null) for (int i = 1; i < s.trailN && acc < L; i++) { float dx = s.trail[2 * i] - cx[m - 1], dy = s.trail[2 * i + 1] - cy[m - 1], dd = (float) Math.hypot(dx, dy); if (dd < .5f) continue;
            if (acc + dd > L) { float f = (L - acc) / dd; dx *= f; dy *= f; dd = L - acc; } acc += dd; cx[m] = cx[m - 1] + dx; cy[m] = cy[m - 1] + dy; cd[m] = acc; m++; }
        if (m < 2) { cx[1] = s.x - ux * L; cy[1] = s.y - uy * L; cd[1] = L; m = 2; acc = L; } // recién lanzado: recta hacia atrás
        float tot = Math.max(1, acc);
        int nf = 18, n = nf + 2 * m; float[] p = new float[n * 2], q = new float[n * 2]; int k = 0;
        for (int i = 0; i < nf; i++) { float a = -1.5708f + i * 3.1416f / (nf - 1), rr = R * (1 + .07f * (float) Math.sin(3 * a + t * .3f)); // frente redondo
            float lx = (float) Math.cos(a) * rr * 1.05f, ly = (float) Math.sin(a) * rr; p[2 * k] = s.x + lx * ux - ly * uy; p[2 * k + 1] = s.y + lx * uy + ly * ux; k++; }
        for (int side = 1; side >= -1; side -= 2) for (int jj = 0; jj < m; jj++) { int j = side > 0 ? jj : m - 1 - jj; // un borde hasta la punta y el otro de vuelta
            int a0 = Math.max(0, j - 1), a1 = Math.min(m - 1, j + 1); float tx = cx[a0] - cx[a1], ty = cy[a0] - cy[a1], tn = (float) Math.hypot(tx, ty); if (tn < .01f) { tx = ux; ty = uy; tn = 1; }
            float nx = -ty / tn, ny = tx / tn, f = cd[j] / tot, hw = R * (float) Math.pow(1 - f, 1.3f) * (j == m - 1 ? 0 : 1);
            p[2 * k] = cx[j] + nx * hw * side; p[2 * k + 1] = cy[j] + ny * hw * side; k++; }
        for (int i = 0; i < n; i++) { q[2 * i] = s.x + (p[2 * i] - s.x) * .58f + ux * R * .12f - 2; q[2 * i + 1] = s.y + (p[2 * i + 1] - s.y) * .58f + uy * R * .12f - 3; }
        g.poly(p, 0x663C8CE0, 0xCC7AB8F2, 1.6f); g.poly(q, 0x22B8DCFF, 0, 0);
        float hx = s.x + ux * R * .3f, hy = s.y + uy * R * .3f;
        g.circle(hx - uy * R * .35f - 3, hy + ux * R * .35f * 0 - R * .35f, 3.4f, 0x99FFFFFF, 0, 0); g.circle(hx - 1, hy - R * .5f, 1.5f, 0xAAFFFFFF, 0, 0); // brillo
        for (int i = 0; i < 4; i++) { float a = t * .05f + i * 1.6f, rr = R * (.15f + .13f * i); g.circle(s.x + (float) Math.cos(a) * rr, s.y + (float) Math.sin(a * 1.3f) * rr, 1.5f, 0x88D0EEFF, 0, 0); } // burbujitas
        if (s.trail != null) for (int i = 6; i < s.trailN; i += 2) { float kk = i / (float) Shot.TRAIL; g.circle(s.trail[2 * i] + (float) Math.sin(i * 2.1f + t * .2f) * 4, s.trail[2 * i + 1] + kk * 6, 1.6f * (1 - kk) + .5f, alpha(0xFF9FD4FF, .8f * (1 - kk)), 0, 0); } // gotitas que deja atrás
    }
    /** FLAME FLY: dos lenguas de fuego (las llamas del FLAMER) a los lados, girando con el personaje como hélices. */
    void flyFlames(Gfx g, Robot o, int tick) {
        float cx = o.px, cy = o.py - 16, a0 = tick * .32f * o.facing, fade = Math.min(1, o.flyT / 20f);
        for (int side = 0; side < 2; side++) for (int k = 12; k >= 0; k--) { float kk = 1 - k / 13f, a = a0 + side * 3.1416f - k * .15f * o.facing, r = 12 + k * 2.1f;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r - (1 - kk) * 3;
            g.glow(x, y, 4 + 9 * (1 - kk * .5f), alpha(kk > .6f ? 0xFFFFD040 : 0xFFFF6A10, .9f * fade * Math.min(1, kk * 2.5f))); }
        g.glow(cx, cy, 26, alpha(0xFFFF7A1A, .25f * fade));
    }
    /** MOTHER EARTH: liana verde que crece por su camino, con hojitas a los lados y un brote en la punta. */
    void vine(Gfx g, Shot s) {
        if (s.vine == null || s.vineN < 1) return; int n = s.vineN; float[] v = s.vine;
        for (int i = 0; i + 1 < n; i++) g.line(v[2 * i], v[2 * i + 1], v[2 * i + 2], v[2 * i + 3], 0xFF1F4A16, Shot.VINE_W * 2 + 2.4f);
        for (int i = 0; i + 1 < n; i++) g.line(v[2 * i], v[2 * i + 1], v[2 * i + 2], v[2 * i + 3], i % 4 < 2 ? 0xFF4F9134 : 0xFF3E7A2A, Shot.VINE_W * 2);
        if (n > 0) g.line(v[2 * n - 2], v[2 * n - 1], s.x, s.y, 0xFF4F9134, Shot.VINE_W * 2);
        for (int i = 2; i < n; i += Shot.LEAF_EVERY) { int i0 = Math.max(0, i - 1); float x = v[2 * i], y = v[2 * i + 1], tx = x - v[2 * i0], ty = y - v[2 * i0 + 1], tn = Math.max(.01f, (float) Math.hypot(tx, ty)), nx = -ty / tn, ny = tx / tn;
            int side = i / Shot.LEAF_EVERY % 2 == 0 ? 1 : -1; float lx = x + nx * side * (Shot.VINE_W + 2), ly = y + ny * side * (Shot.VINE_W + 2), sw = (float) Math.sin(s.age * .15f + i) * 1.2f, la = (float) Math.atan2(ny * side, nx * side);
            float ex = lx + nx * side * 5 + sw, ey = ly + ny * side * 5; g.line(x, y, lx, ly, 0xFF2F6420, 1.4f); g.poly(ellipseRot(ex, ey, 6.5f, 3.2f, la), 0xFF6CC04A, 0xFF2F6420, .9f); g.line(lx, ly, ex + (float) Math.cos(la) * 5, ey + (float) Math.sin(la) * 5, 0xFF3E7A2A, .7f); } // hojitas con su nervio
        float a = s.ang; g.poly(ellipseRot(s.x, s.y, 5.5f, 4, a), 0xFF7CC94A, 0xFF1F4A16, 1); g.circle(s.x + (float) Math.cos(a) * 3, s.y + (float) Math.sin(a) * 3, 1.6f, 0xFFB8E87A, 0, 0);
    }
    static final int[] FW_COLORS = {0xFFFF3B5C, 0xFFFFD23A, 0xFF4CD9FF, 0xFF7CFF5A, 0xFFC86BFF, 0xFFFF8A2A};
    /** FIREWORKS: cohete rojo con punta y varilla, que deja chispitas. */
    void firework(Gfx g, Shot s) {
        float sp = Math.max(.01f, (float) Math.hypot(s.vx, s.vy)), a = (float) Math.atan2(s.vy, s.vx);
        g.save(); g.translate(s.x, s.y); g.rotate(a); g.rect(-14, -.6f, 8, 1.2f, 0xFFB08850); g.rect(-7, -2.4f, 8, 4.8f, 0xFFE0283C); g.rect(-5, -2.4f, 2, 4.8f, 0xFFFFFFFF); g.poly(new float[]{1, -2.4f, 5, 0, 1, 2.4f}, 0xFFFFD23A, 0, 0); g.restore();
        for (int i = 0; i < 5; i++) { int h = hash(i, s.age); g.rect(s.x - s.vx / sp * (8 + i * 3) + ((h & 7) - 3.5f), s.y - s.vy / sp * (8 + i * 3) + ((h >> 3 & 7) - 3.5f), 1.5f, 1.5f, i % 2 == 0 ? 0xFFFFE27A : 0xFFFF8A2A); }
    }
    /** WHIRLPOOL: remolino azul con brazos en espiral que giran y espuma que se va al centro. */
    void whirlpool(Gfx g, Shot s) {
        if (s.bPhase == 0) { g.circle(s.x, s.y, 7, 0xCC2A82EA, 0xFF8FD8FF, 1.4f); float a = s.age * .4f; g.line(s.x, s.y, s.x + (float) Math.cos(a) * 6, s.y + (float) Math.sin(a) * 6, 0xFFFFFFFF, 1.2f); return; }
        float k = Math.min(1, Math.min(s.whirlAge / 12f, (Shot.WHIRL_LIFE - s.whirlAge) / 20f)), R = Shot.WHIRL_CORE + 18, t = s.whirlAge * .12f;
        g.circle(s.x, s.y, R * k, alpha(0xFF2E7BEF, .28f * k), alpha(0xFF8FD8FF, .5f * k), 1.2f); g.circle(s.x, s.y, R * .55f * k, alpha(0xFF1E5FC8, .35f * k), 0, 0);
        for (int arm = 0; arm < 3; arm++) { float prevX = s.x, prevY = s.y; for (int i = 1; i <= 14; i++) { float f = i / 14f, a = t + arm * 2.094f + f * 4.2f, r = R * f * k, px = s.x + (float) Math.cos(a) * r, py = s.y + (float) Math.sin(a) * r * .8f;
            g.line(prevX, prevY, px, py, alpha(i % 3 == 0 ? 0xFFFFFFFF : 0xFF8FD8FF, (.9f - f * .5f) * k), 2.2f - f); prevX = px; prevY = py; } }
        for (int i = 0; i < 8; i++) { float f = 1 - ((s.whirlAge * .02f + i / 8f) % 1), a = t * 1.6f + i * .785f + f * 3, r = R * f * k; g.circle(s.x + (float) Math.cos(a) * r, s.y + (float) Math.sin(a) * r * .8f, 1.6f, alpha(0xFFFFFFFF, .85f * k), 0, 0); }
    }
    /** AIR CANNON: anillo de aire visto de lado (óvalo blanco) con líneas de viento detrás. */
    void airRing(Gfx g, Shot s) {
        float a = (float) Math.atan2(s.vy, s.vx), k = s.life > 0 ? Math.min(1, s.life / 10f) : 1, r = Shot.AIR_R * (.7f + .3f * Math.min(1, s.age / 8f));
        g.poly(ellipseRot(s.x, s.y, 7, r, a), alpha(0xFFFFFFFF, .18f * k), alpha(0xFFFFFFFF, .85f * k), 2.2f); g.poly(ellipseRot(s.x - (float) Math.cos(a) * 5, s.y - (float) Math.sin(a) * 5, 5, r * .75f, a), 0, alpha(0xFFCFEFFF, .6f * k), 1.4f);
        for (int i = -2; i <= 2; i++) { float ox = -(float) Math.sin(a) * i * r * .35f, oy = (float) Math.cos(a) * i * r * .35f, L = 18 + (2 - Math.abs(i)) * 8; g.line(s.x + ox - (float) Math.cos(a) * 8, s.y + oy - (float) Math.sin(a) * 8, s.x + ox - (float) Math.cos(a) * (8 + L), s.y + oy - (float) Math.sin(a) * (8 + L), alpha(0xFFFFFFFF, .45f * k), 1.2f); }
    }
    /** PORTAL GUN: óvalo de luz morado o naranjo con un remolino adentro; sin su pareja se ve apagado. */
    void portal(Gfx g, World w, float[] p) {
        int c = p[3] == 0 ? 0xFF9A4CFF : 0xFFFF8A2A; boolean on = w.partner(p) != null; float k = Math.min(1, p[4] / 30f) * (on ? 1 : .55f), t = w.tick * .15f;
        g.glow(p[0], p[1], 34, alpha(c, .35f * k)); g.poly(ellipseRot(p[0], p[1], World.PORTAL_RY, World.PORTAL_RX, 1.5708f), alpha(0xFF10061C, .3f * k), alpha(c, k), 3);
        for (int i = 0; i < 6; i++) { float a = t + i * 1.047f, f = ((w.tick * .03f + i / 6f) % 1); g.circle(p[0] + (float) Math.cos(a) * World.PORTAL_RX * f, p[1] + (float) Math.sin(a) * World.PORTAL_RY * f, 1.5f, alpha(c, k), 0, 0); }
        g.poly(ellipseRot(p[0], p[1], World.PORTAL_RY + 3, World.PORTAL_RX + 3, 1.5708f), 0, alpha(0xFFFFFFFF, .35f * k), 1);
    }
    /** STATIC FIELD: esfera amarilla translúcida con chispas que corren por el borde. */
    void staticSphere(Gfx g, Robot o, int tick) {
        float cx = o.px, cy = o.py - o.h / 2f, R = o.staticR(), k = Math.min(1, o.staticT / 20f);
        g.circle(cx, cy, R, alpha(0xFFFFE23A, .12f * k), alpha(0xFFFFF27A, .6f * k), 1.4f); g.glow(cx, cy, R, alpha(0xFFFFE23A, .2f * k));
        for (int j = 0; j < 4; j++) { int h = hash(j * 31 + o.id, tick / 2); float a0 = (h & 1023) / 1023f * 6.283f; float px = cx + (float) Math.cos(a0) * R, py = cy + (float) Math.sin(a0) * R;
            for (int i = 1; i <= 5; i++) { float a = a0 + i * .16f, rr = R + (((h >>> (i * 3)) & 7) - 3.5f) * 1.6f, nx = cx + (float) Math.cos(a) * rr, ny = cy + (float) Math.sin(a) * rr; g.line(px, py, nx, ny, alpha(0xFFFFFFFF, .9f * k), 1.3f); g.line(px, py, nx, ny, alpha(0xFFFFE23A, .5f * k), 2.6f); px = nx; py = ny; } }
    }
    void leaf(Gfx g, float[] l, int tick) {
        float nx = l[2], ny = l[3], lx = l[0] + nx * (Shot.VINE_W + 2), ly = l[1] + ny * (Shot.VINE_W + 2), sw = (float) Math.sin(tick * .05f + l[0] * .1f) * .8f, la = (float) Math.atan2(ny, nx);
        float ex = lx + nx * 5 + sw, ey = ly + ny * 5; g.line(l[0], l[1], lx, ly, 0xFF2F6420, 1.4f); g.poly(ellipseRot(ex, ey, 6.5f, 3.2f, la), 0xFF6CC04A, 0xFF2F6420, .9f); g.line(lx, ly, ex + (float) Math.cos(la) * 5, ey + (float) Math.sin(la) * 5, 0xFF3E7A2A, .7f);
    }
    static float[] ellipseRot(float x, float y, float rx, float ry, float a) { int n = 10; float[] p = new float[n * 2]; float c = (float) Math.cos(a), s = (float) Math.sin(a);
        for (int i = 0; i < n; i++) { float t = i * 6.2832f / n, ex = (float) Math.cos(t) * rx, ey = (float) Math.sin(t) * ry; p[2 * i] = x + ex * c - ey * s; p[2 * i + 1] = y + ex * s + ey * c; } return p; }
    /** ICE BRICE: brisa helada de partículas blancas y celestes que siguen su recorrido. */
    void iceBreeze(Gfx g, Shot s) {
        int n = s.trail == null ? 0 : s.trailN; int t = s.age;
        for (int i = 0; i < n; i++) { float k = i / (float) Shot.TRAIL, x = s.trail[2 * i], y = s.trail[2 * i + 1], sp = 4 + 10 * k;
            for (int j = 0; j < 3; j++) { int h = hash(i * 7 + j, t / 3 + i); float ox = ((h & 255) / 255f - .5f) * sp * 2, oy = ((h >> 8 & 255) / 255f - .5f) * sp * 2, z = 1 + (h >> 16 & 1);
                g.rect(Math.round(x + ox), Math.round(y + oy), z, z, alpha((h >> 17 & 3) == 0 ? 0xFFBFE8FF : 0xFFFFFFFF, .95f - k * .7f)); } }
        for (int j = 0; j < 7; j++) { int h = hash(j, t / 2); float ox = ((h & 255) / 255f - .5f) * 12, oy = ((h >> 8 & 255) / 255f - .5f) * 12; g.rect(Math.round(s.x + ox), Math.round(s.y + oy), 2, 2, j % 3 == 0 ? 0xFFBFE8FF : 0xFFFFFFFF); }
        g.circle(s.x, s.y, 2.2f, 0xFFFFFFFF, 0, 0);
    }
    static boolean rock(World w, int x, int y) { for (World.Pillar q : w.pillars) if (q.wait == 0 && q.at(x, y)) return true; return false; }
    /** Cara de la roca en el punto del mundo (x, y): bandas diagonales, cada una con su matiz de gris. */
    static int face(int x, int y) { int band = (int) Math.floor((x - y * .55f) / 11f); return (int) (World.Pillar.jag(17, band) * 4); }
    /** Lengua de fuego (dibujo del usuario): etapa 1 bolita, 2 llama chica, 3 columna ondulada, 4 bulbo abajo y chispas sueltas arriba, 5 alta, delgada y ondulada.
     *  Borde rojo oscuro, rojo-naranjo por fuera, naranjo al medio y amarillo adentro; el borde se mece (ondas) con el tiempo. */
    void tongue(Gfx g, float x, float y, float stage, int age, int seed, float sc) {
        if (stage <= .05f) return; // hecha de bolas de fuego que brillan, como el napalm (se dibuja en la pasada de luces)
        int st = Math.min(5, (int) Math.ceil(stage)); float f = stage - (st - 1), H = (Shot.TONGUE_H[st - 1] + (Shot.TONGUE_H[st] - Shot.TONGUE_H[st - 1]) * f) * sc;
        float W = (st == 4 ? 8.5f : st == 5 ? 6 : 7) * sc, ph = age * .35f + seed * .9f; int n = Math.max(3, (int) (H / 4));
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n, c = x + (float) Math.sin(t * 4.2f + ph) * (1.2f + 2.6f * t) * sc, yy = y - H * t;
            float fl = .85f + .15f * (float) Math.sin(age * .9f + i * 2.3f + seed), rad = Math.max(1.5f, W * (1.15f - .85f * t) * fl) + 2;
            g.glow(c, yy, rad + 3, alpha(t < .3f ? 0xFFFFD040 : t < .65f ? 0xFFFF8A1E : 0xFFFF4A10, .85f * (1 - .45f * t)));
        }
        g.glow(x, y - 2, W + 3, 0xFFFFF0B0); // la base, blanca de caliente
        if (st >= 4) for (int i = 0; i < 3; i++) { float a = ((age + i * 7 + seed) % 20) / 20f; g.glow(x + (float) Math.sin(i * 2.1f + seed + age * .1f) * 4 * sc, y - H - 2 - a * 12 * sc, (4 - a * 3) * sc + 1, alpha(0xFFFF8A1E, 1 - a)); } // chispas sueltas arriba
    }
    /** HURRICANE: embudo de viento gris claro, angosto abajo y ancho arriba, con bandas que giran y polvo. */
    void hurricane(Gfx g, Shot s) { // hecho de muchas partículas chicas y transparentes que giran subiendo por el embudo (pedido del usuario)
        float H = s.hurrH(); if (H < 4) return; float W = Shot.HURR_W / 2 * 1.4f;
        for (int i = 0; i < 420; i++) {
            float t = ((s.age * (1.4f + (i % 5) * .25f) + i * 37) % 200) / 200f; // altura: suben y vuelven a empezar abajo
            float a = s.age * (.28f + (i % 7) * .02f) + i * 2.399f, hw = 6 + (W - 6) * (float) Math.pow(t, .75f), cx = s.x + (float) Math.sin(t * 5 + s.age * .05f) * 7 * t;
            float px = cx + (float) Math.cos(a) * hw, py = s.y - H * t + (float) Math.sin(a) * hw * .22f, front = (float) Math.sin(a) * .5f + .5f; // adelante más claras, atrás más tenues
            int c = i % 9 == 0 ? 0xFF7A5C40 : i % 3 == 0 ? 0xFF8C96A2 : i % 3 == 1 ? 0xFFC4CCD4 : 0xFFF6F9FC; float sz = i % 9 == 0 ? 2.6f : 1.6f + front * 1.6f;
            g.rect(px - sz / 2, py - sz / 2, sz + (i % 3 == 0 ? 2.5f : 0), sz, alpha(c, (.35f + .55f * front) * Math.min(1, H / 60)));
        }
        for (int i = 0; i < 10; i++) { float t = ((s.age * 2 + i * 21) % 100) / 100f, a = s.age * .35f + i * 1.7f, hw = 6 + (W - 6) * (float) Math.pow(t, .75f); // hilos de viento
            g.line(s.x + (float) Math.cos(a) * hw, s.y - H * t + (float) Math.sin(a) * hw * .22f, s.x + (float) Math.cos(a + .7f) * hw, s.y - H * t + (float) Math.sin(a + .7f) * hw * .22f, 0x66FFFFFF, 1); }
    }
    /** TSUNAMI: ola que crece de chica a grande con la cresta enroscada hacia adelante. */
    void wave(Gfx g, Shot s) {
        float x = s.x, y = s.y, h = s.waveH(), d = s.vx >= 0 ? 1 : -1, ww = 10 + h * .55f, sw = (float) Math.sin(s.age * .5f) * 1.5f;
        float[] body = {x - d * ww, y, x - d * ww * .55f, y - h * .45f, x - d * ww * .1f, y - h * .85f, x + d * ww * .25f, y - h - sw, x + d * ww * .55f, y - h * .9f, x + d * ww * .6f, y - h * .7f + sw, x + d * ww * .35f, y - h * .72f, x + d * ww * .3f, y - h * .45f, x + d * ww * .5f, y};
        g.poly(body, 0xEE2F7FD8, 0xFF16407A, 1);
        g.poly(new float[]{x - d * ww * .5f, y, x - d * ww * .25f, y - h * .5f, x + d * ww * .05f, y - h * .8f, x + d * ww * .1f, y - h * .5f, x + d * ww * .2f, y}, 0xCC5FA8F0, 0, 0);
        g.line(x - d * ww * .1f, y - h * .85f, x + d * ww * .25f, y - h - sw, 0xFFFFFFFF, 2.2f); g.line(x + d * ww * .25f, y - h - sw, x + d * ww * .58f, y - h * .72f + sw, 0xFFFFFFFF, 2.2f); // espuma de la cresta
        for (int i = 0; i < 3; i++) g.circle(x + d * ww * (.2f + i * .15f), y - h * (.95f - i * .08f) + sw, 1.6f, 0xFFFFFFFF, 0, 0);
        g.rect(x - ww - 4, y - 1, ww * 2 + 8, 2, 0x55BFE4FF);
    }
    /** TORNADO GUN: embudo gris oscuro en franjas, quebrado en zigzag, con aros blancos que giran, polvo y chispas moradas. */
    void tornado(Gfx g, Shot s) {
        float x = s.x, y = s.y, t0 = s.age; int n = 12;
        g.rect(x - 12, y - 1, 24, 2, 0x33000000); // sombra en el piso
        float[] cx = new float[n + 1], hw = new float[n + 1], cy = new float[n + 1];
        for (int i = 0; i <= n; i++) { float t = i / (float) n; cy[i] = y - t * 46; hw[i] = 1.5f + t * t * 9 + t * 7;
            cx[i] = x + (float) Math.sin(t * 3.8f - 1.2f + Math.sin(t0 * .09f) * .5f) * (3 + t * 9) + (float) Math.sin(t0 * .5f + t * 9) * t * 1.2f; }
        for (int i = n - 1; i >= 0; i--) { // franjas de abajo hacia arriba (la de arriba tapa a la de abajo)
            float bh = cy[i] - cy[i + 1] + 1, l = Math.min(cx[i] - hw[i], cx[i + 1] - hw[i + 1]), r = Math.max(cx[i] + hw[i], cx[i + 1] + hw[i + 1]);
            int band = (int) (i + t0 * .35f) % 3;
            g.rect(l, cy[i + 1], r - l, bh, band == 0 ? 0xFF55536A : band == 1 ? 0xFF46445A : 0xFF5F5D76);
            float sp = ((t0 * 1.6f + i * 7) % (r - l)); g.rect(l + sp, cy[i + 1], Math.min(4, r - l - sp), 1.5f, 0xFF7C7A94); // franja clara que da la vuelta
            g.rect(l, cy[i + 1] + bh - 1.2f, r - l, 1.2f, 0xFF35344A); }
        g.poly(new float[]{cx[0] - 2.5f, y - 3, cx[0] + 2.5f, y - 3, cx[0], y + 1}, 0xFFD6DCE6, 0, 0); // punta que toca el suelo
        for (int k = 0; k < 3; k++) { // aros de viento blanco que giran alrededor
            float t = .25f + k * .3f + (float) Math.sin(t0 * .07f + k) * .06f; int ii = Math.min(n, (int) (t * n)); float rx = hw[ii] + 5, ry = 3 + k, ph = t0 * .32f + k * 2.1f;
            for (int q = 0; q < 7; q++) { float a0 = ph + q * .3f, a1 = a0 + .3f;
                if (Math.sin(a0) < -.2f) continue; // la parte de atrás queda escondida
                g.line(cx[ii] + (float) Math.cos(a0) * rx, cy[ii] + (float) Math.sin(a0) * ry, cx[ii] + (float) Math.cos(a1) * rx, cy[ii] + (float) Math.sin(a1) * ry, 0xEEE4E8F0, 2f); } }
        for (int q = 0; q < 4; q++) { float a = t0 * .45f + q * 1.57f, d = 6 + q * 2; // polvo y pedacitos que vuelan abajo
            g.rect(x + (float) Math.cos(a) * d, y - 4 - q * 3 + (float) Math.sin(a) * 2, 2, 2, 0xCCD6DCE6); }
        if ((s.age / 3) % 9 == 0) { float bx = cx[n / 2], by = cy[n / 2]; // chispa morada adentro
            g.line(bx - 3, by - 10, bx + 2, by - 3, 0xFFE040FF, 1); g.line(bx + 2, by - 3, bx - 2, by + 3, 0xFFE040FF, 1); g.line(bx - 2, by + 3, bx + 3, by + 9, 0xFFE040FF, 1); }
    }
    /** FREEZEE FLOW: cubo de hielo celeste, translúcido, con brillo y grietas según los disparos. */
    void iceCube(Gfx g, Robot o) {
        float w = 34, h = o.h + 10, x = o.px - w / 2, y = o.py - h + 2;
        g.rect(x, y, w, h, 0x7088D8FF); g.rect(x, y, w, 2, 0xCCFFFFFF); g.rect(x, y, 2, h, 0xAAE6F8FF); g.rect(x + w - 2, y, 2, h, 0x885AB0E8); g.rect(x, y + h - 2, w, 2, 0x885AB0E8);
        g.line(x + 6, y + 6, x + 12, y + 18, 0xAAFFFFFF, 1.4f); g.line(x + 8, y + 5, x + 16, y + 9, 0x88FFFFFF, 1);
        for (int i = 0; i < o.iceHits; i++) { float cx = x + 5 + (i * 11) % (w - 10), cy = y + 8 + (i * 17) % (h - 16); g.line(cx, cy, cx + 6 - (i % 2) * 12, cy + 7, 0xEEFFFFFF, .9f); g.line(cx, cy, cx + 3, cy - 6, 0xEEFFFFFF, .9f); }
    }
    /** BOOBLE SEAL: burbuja transparente con brillo; con alguien adentro es grande, tiembla y muestra grietas según los disparos. */
    /** Esfera morada de energía de ROBOT TRAP alrededor del robot atrapado; las grietas crecen con cada botón. */
    void cage(Gfx g, Robot r, int tick) {
        float cx = r.px, cy = r.py - r.h / 2f, R = r.h * .62f, pulse = 1 + .04f * (float) Math.sin(tick * .3f);
        g.circle(cx, cy, R * pulse, 0x33A64CFF, alpha(0xFFD9B8FF, .9f), 1.6f);
        g.glow(cx, cy, R * 1.15f, 0x30A64CFF);
        for (int i = 0; i < 5; i++) { float a = i * 1.257f + tick * .07f; g.line(cx + (float) Math.cos(a) * R * .9f, cy + (float) Math.sin(a) * R * .9f, cx + (float) Math.cos(a + .4f) * R * .98f, cy + (float) Math.sin(a + .4f) * R * .98f, 0xCCF0E2FF, 1.2f); }
        for (int i = 0; i < r.cageHits; i++) { float a = i * 2.4f; g.line(cx + (float) Math.cos(a) * R * .55f, cy + (float) Math.sin(a) * R * .55f, cx + (float) Math.cos(a) * R, cy + (float) Math.sin(a) * R, 0xFFFFFFFF, 1); } // grietas: cuánto falta para salir
    }
    static int boomColor(Shot s) { int c = s.owner >= 0 && s.owner < RobotArt.COLOR.length ? RobotArt.COLOR[s.owner] : 0xFFB04FD8; return mix(c, 0xFFFFFFFF, .25f); }
    /** POISON WATER: cuerpo de agua magenta y traslúcido que se deforma y vuelve a ser redondo, como agua en el espacio. */
    /** Hielo + agua: bloque de hielo (la burbuja) o columna (el géiser) con caras y brillo; tiembla antes de romperse. */
    void frozenWater(Gfx g, Shot s) {
        float sh = s.iceT < 50 && (s.iceT / 4) % 2 == 0 ? 1 : 0, x = s.ix + sh, y = s.iy, w = s.iw, h = s.ih;
        g.rrect(x, y, w, h, 4, 0xEECBEBFF, 0xFF2F8FD8, 1.6f);
        g.poly(new float[]{x + 3, y + 3, x + w - 3, y + 3, x + w * .6f, y + h * .4f, x + w * .2f, y + h * .35f}, 0x99FFFFFF, 0, 0);
        g.line(x + w * .2f, y + h * .35f, x + 4, y + h - 3, 0xFF7FC4F0, 1); g.line(x + w * .6f, y + h * .4f, x + w - 4, y + h - 3, 0xFF7FC4F0, 1);
        if (s.w.poison) for (int i = 0; i < 4; i++) g.circle(x + w * (.2f + .2f * i), y + h * (.55f + .1f * (i % 2)), 1.6f, 0x99D46AE0, 0, 0); // veneno atrapado
        if (s.iceT < 90) for (int i = 0; i < (90 - s.iceT) / 15; i++) { float cx = x + 6 + (i * 13) % Math.max(1, w - 12), cy = y + 5 + (i * 19) % Math.max(1, h - 10); g.line(cx, cy, cx + 5, cy + 6, 0xEEFFFFFF, .9f); }
    }
    /** SAND STORM: nube de arena espesa y arremolinada, encima de todo (tapa la vista). */
    void sandCloud(Gfx g, Shot s) {
        float k = Math.min(1, Math.min(s.age / 20f, (Shot.SAND_LIFE - s.age) / 30f)), R = Shot.SAND_R; if (k <= 0) return;
        for (int i = 0; i < 7; i++) { float an = s.age * .045f + i * .898f, rr = R * (.5f + .1f * (i % 3)); g.circle(s.x + (float) Math.cos(an) * R * .38f, s.y + (float) Math.sin(an) * R * .25f, rr, alpha(i % 2 == 0 ? 0xFFB89458 : 0xFFD8B878, .55f * k), 0, 0); }
        g.circle(s.x, s.y, R * .62f, alpha(0xFFA88448, .8f * k), 0, 0);
        for (int i = 0; i < 60; i++) { float an = i * 2.39996f + s.age * (.05f + (i % 5) * .012f), rr = R * (.15f + .95f * ((i * 37) % 100) / 100f); g.rect(s.x + (float) Math.cos(an) * rr, s.y + (float) Math.sin(an) * rr * .7f, 1.3f, 1.3f, alpha(i % 3 == 0 ? 0xFF7A5A2A : 0xFFF0D8A0, k)); }
    }
    /** SNOWBALL: nieve alrededor de las piernas del atascado. */
    void snowPile(Gfx g, Robot o) {
        float k = Math.min(1, o.snowT / 40f), H = o.h * .45f * (.5f + .5f * k), y = o.py;
        g.poly(new float[]{o.px - 17, y, o.px - 14, y - H * .6f, o.px - 8, y - H, o.px, y - H * .85f, o.px + 8, y - H, o.px + 14, y - H * .55f, o.px + 17, y}, 0xFFF4FAFF, 0xFF8FB4CC, 1.2f);
        g.circle(o.px - 6, y - H * .7f, 3, 0xFFFFFFFF, 0, 0); g.circle(o.px + 7, y - H * .5f, 2.4f, 0xFFDCEAF4, 0, 0);
    }
    /** FIRE WHIP: cuerda de fuego que ondula desde la mano hasta la punta. */
    void whip(Gfx g, Robot o, int tick) {
        float x0 = o.px + o.facing * 14, y0 = o.py - 31, x1 = o.whipX, y1 = o.whipY, dx = x1 - x0, dy = y1 - y0, L = Math.max(1, (float) Math.hypot(dx, dy)), nx = -dy / L, ny = dx / L; int n = 16;
        float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) { float t = i / (float) n, wv = (float) Math.sin(t * 9 - tick * .55f) * 5 * t * (1 - t) * 4 * .6f; p[2 * i] = x0 + dx * t + nx * wv; p[2 * i + 1] = y0 + dy * t + ny * wv + t * t * 6; }
        for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0x88FF5A10, 7);
        for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xFFFFA02A, 3);
        for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xFFFFF0B0, 1.1f);
        g.glow(p[2 * n], p[2 * n + 1], 12, 0xDDFF8A1A); g.glow(p[2 * n], p[2 * n + 1], 5, 0xFFFFFFE0);
    }
    void poisonBlob(Gfx g, Shot s) { blob(g, s, Shot.POISON_R, 0x55E03CC8, 0xCCF27AE6, 0x22FFB8F4, 0x88FFD0F6); }
    /** Burbuja de agua que se deforma (POISON WATER rosada; ACUA BENDER azul): relleno, borde, reflejo y burbujitas. */
    void blob(Gfx g, Shot s, float R, int fill, int edge, int inner, int dots) {
        int n = 24; float[] p = new float[n * 2], q = new float[n * 2]; float t = s.age, wob = .5f + .5f * (float) Math.sin(t * .045f); // a ratos casi redonda
        for (int i = 0; i < n; i++) { float a = i * 6.2832f / n, rr = R * (1 + wob * (.13f * (float) Math.sin(3 * a + t * .09f) + .08f * (float) Math.sin(5 * a - t * .13f) + .05f * (float) Math.sin(2 * a + t * .05f)));
            p[2 * i] = s.x + (float) Math.cos(a) * rr; p[2 * i + 1] = s.y + (float) Math.sin(a) * rr * (1 - .06f * wob); q[2 * i] = s.x + (float) Math.cos(a) * rr * .7f - 4; q[2 * i + 1] = s.y + (float) Math.sin(a) * rr * .7f - 5; }
        g.poly(p, fill, edge, 1.6f); g.poly(q, inner, 0, 0);
        g.circle(s.x - R * .35f, s.y - R * .4f, 4, 0x99FFFFFF, 0, 0); g.circle(s.x - R * .15f, s.y - R * .55f, 1.8f, 0xAAFFFFFF, 0, 0); // brillo
        for (int i = 0; i < 4; i++) { float a = t * .03f + i * 1.6f, rr = R * (.2f + .15f * i); g.circle(s.x + (float) Math.cos(a) * rr, s.y + (float) Math.sin(a * 1.3f) * rr, 1.6f, dots, 0, 0); } // burbujitas adentro
    }
    void bubble(Gfx g, Shot s, World w) {
        Robot r = s.held >= 0 ? w.robots[s.held] : null; int hits = r != null ? r.bubbleHits : 0;
        float rad = r != null ? Shot.BUBBLE_R + (float) Math.sin(s.age * .2f) * 1.2f : 9 + (float) Math.sin(s.age * .3f) * .8f, sh = hits > 0 ? (float) Math.sin(s.age * 1.7f) * hits * .25f : 0;
        float cx = s.x + sh, cy = s.y;
        g.circle(cx, cy, rad, 0x305FD0FF, 0xCC9AE6FF, Math.max(1, rad / 14));
        g.circle(cx - rad * .4f, cy - rad * .45f, rad * .18f, 0xBBFFFFFF, 0, 0); g.circle(cx + rad * .35f, cy + rad * .4f, rad * .08f, 0x88FFFFFF, 0, 0);
        for (int i = 0; i < hits; i++) { double a = i * 2.4 + 1; float x0 = cx + (float) Math.cos(a) * rad * .95f, y0 = cy + (float) Math.sin(a) * rad * .95f; // grietas
            g.line(x0, y0, x0 - (float) Math.cos(a + .4) * rad * .3f, y0 - (float) Math.sin(a + .4) * rad * .3f, 0xEEFFFFFF, .8f); }
    }
    void crate(Gfx g, float x, float y, int kind) {
        if (kind == 0) { pill(g, x - 2, y - 5, -.5f, 0xFFE8323C, 0xFFFFD23D); pill(g, x + 3, y - 10, .6f, 0xFF2F7BFF, 0xFFFFFFFF); return; }
        if (kind == 2) { // caja de arma: caja naranja con un cañón y un "?"
            g.rect(x - 9, y - 17, 18, 17, INK); g.rect(x - 8, y - 16, 16, 15, 0xFFE07A20); g.rect(x - 8, y - 16, 16, 2, 0xFFFFB45A); g.rect(x - 8, y - 3, 16, 2, 0xFF9A4A10);
            g.rect(x - 6, y - 11, 9, 3, 0xFF2A2F3A); g.rect(x - 6, y - 8, 3, 4, 0xFF2A2F3A); g.rect(x + 3, y - 12, 2, 5, 0xFF2A2F3A); // arma
            g.rect(x + 4, y - 15, 3, 1, 0xFFFFF4D6); g.rect(x + 6, y - 14, 1, 2, 0xFFFFF4D6); g.rect(x + 5, y - 12, 1, 1, 0xFFFFF4D6); g.rect(x + 5, y - 10, 1, 1, 0xFFFFF4D6); return; }
        // vida extra: caja con la cabeza del robot y un "+"
        g.rect(x - 9, y - 17, 18, 17, INK); g.rect(x - 8, y - 16, 16, 15, 0xFF2A9D6A); g.rect(x - 8, y - 16, 16, 2, 0xFF6FE0A8); g.rect(x - 8, y - 3, 16, 2, 0xFF1C6B48);
        g.circle(x - 1, y - 8, 4.6f, 0xFFB9C2CE, INK, .9f); g.circle(x - 2.4f, y - 9.6f, 1.3f, 0xFFFFFFFF, 0, 0); g.rect(x - 4, y - 4, 6, 2, 0xFFFFFFFF);
        g.rect(x + 4, y - 15, 3, 1, 0xFFFFF4D6); g.rect(x + 5, y - 16, 1, 3, 0xFFFFF4D6);
    }
    /** Cápsula de dos colores, al estilo de los juegos de píldoras. */
    void pill(Gfx g, float x, float y, float rot, int a, int b) {
        g.save(); g.translate(Math.round(x), Math.round(y)); g.rotate(rot);
        g.rrect(-7, -3, 14, 6, 3, INK, 0, 0); g.rrect(-6, -2, 6, 4, 2, a, 0, 0); g.rrect(0, -2, 6, 4, 2, b, 0, 0);
        g.rect(-5, -2, 3, 1, 0xFFFFFFFF); g.restore();
    }
    /** Luz de la trampa: roja parpadeante; al terminar pasa de rojo a verde, cada vez más rápido. */
    static int trapLight(Shot s) {
        int t = s.stuck ? s.hops : 0;
        if (t < Shot.TRAP_END) return s.age / 8 % 2 == 0 ? 0xFFFF2A2A : 0xFF5A1010;
        float k = (t - Shot.TRAP_END) / (float) (Shot.TRAP_BOOM - Shot.TRAP_END); int rate = k < .5f ? 8 : k < .8f ? 4 : 2;
        if (s.age / rate % 2 != 0) return 0xFF102010;
        return 0xFF000000 | (int) (255 * (1 - k)) << 16 | (int) (42 + 213 * k) << 8 | 42;
    }
    /** Rayo de protones como el de los cazafantasmas: dos hebras naranja y roja que se retuercen, con arcos eléctricos celestes. */
    /** GEYSER: dos chorros de agua que se trenzan al subir (como el PROTON RAY), azules y translúcidos, con espuma blanca que sube por los bordes,
     *  una corona de espuma arriba, gotas que caen y salpicadura en el suelo. */
    void geyserWater(Gfx g, Shot s, float H) {
        float x0 = s.x, y0 = s.y; int n = Math.max(8, (int) (H / 4)), tk = s.hops;
        for (int strand = 0; strand < 2; strand++) {
            float[] q = new float[(n + 1) * 2];
            for (int i = 0; i <= n; i++) { float t = i / (float) n, env = 3 + 5 * t; q[2 * i] = x0 + env * (float) Math.sin(t * H / 16f - tk * .45f + strand * Math.PI); q[2 * i + 1] = y0 - H * t; }
            int[] cs = strand == 0 ? new int[]{0xCC1E64C8, 0xE03C96F0, 0xFF8FD0FF} : new int[]{0xB81A50B0, 0xD82E80E0, 0xFF6FB8F8};
            for (int i = 0; i < n; i++) { float t = i / (float) n, w0 = 11 + 6 * t; g.line(q[2 * i], q[2 * i + 1], q[2 * i + 2], q[2 * i + 3], cs[0], w0); }
            for (int i = 0; i < n; i++) { float t = i / (float) n, w0 = 6 + 4 * t; g.line(q[2 * i], q[2 * i + 1], q[2 * i + 2], q[2 * i + 3], cs[1], w0); }
            for (int i = 0; i < n; i++) g.line(q[2 * i] - 1.5f, q[2 * i + 1], q[2 * i + 2] - 1.5f, q[2 * i + 3], cs[2], 1.6f); // brillo
        }
        for (int i = 0; i < 46; i++) { // espuma que sube por los bordes del chorro
            float t = ((tk * (.022f + .012f * World.Pillar.jag(i, 3)) + World.Pillar.jag(i, 1)) % 1f), side = i % 2 == 0 ? -1 : 1, env = 3 + 5 * t;
            float cx = x0 + env * (float) Math.sin(t * H / 16f - tk * .45f + (i % 4 < 2 ? 0 : Math.PI)) + side * (6 + 4 * t) * (.6f + .5f * World.Pillar.jag(i, 4)), cy = y0 - H * t;
            g.circle(cx, cy, 1 + 1.8f * World.Pillar.jag(i, 5), alpha(0xFFFFFFFF, .65f + .35f * World.Pillar.jag(i, 6)), 0, 0); }
        float top = y0 - H; // corona de espuma
        for (int i = 0; i < 14; i++) { float a = i * .449f + tk * .05f, rr = 5 + 7 * World.Pillar.jag(i, 7); g.circle(x0 + (float) Math.cos(a) * rr * 1.3f, top + (float) Math.sin(a) * rr * .5f, 3 + 3 * World.Pillar.jag(i, 8 + tk / 6 % 3), i % 4 == 0 ? 0xFFD8F0FF : 0xFFFFFFFF, 0, 0); }
        for (int i = 0; i < 12; i++) { float t = ((tk + i * 7) % 26) / 26f, dir = World.Pillar.jag(i, 9) - .5f; // gotas que caen desde arriba
            g.circle(x0 + dir * 60 * t, top - 4 - 18 * t + 30 * t * t, 1.5f, alpha(i % 3 == 0 ? 0xFF6FB8F8 : 0xFFFFFFFF, 1 - t * .6f), 0, 0); }
        for (int i = 0; i < 8; i++) { float t = ((tk + i * 5) % 16) / 16f, dir = i % 2 == 0 ? -1 : 1; g.circle(x0 + dir * (6 + 14 * t), y0 - 2 - 8 * t + 10 * t * t, 1.6f, alpha(0xFFFFFFFF, 1 - t), 0, 0); } // salpica en el suelo
    }
    void proton(Gfx g, float x0, float y0, float x1, float y1, int tick) { proton(g, x0, y0, x1, y1, tick, 0xFFFF7A14, 0xFFFF3A1A, 0xFFFFE9B8); }
    /** Rayo trenzado del PROTON RAY; c0, c1 y core: colores de las dos hebras y del centro (el GEYSER lo usa celeste y vertical). */
    void proton(Gfx g, float x0, float y0, float x1, float y1, int tick, int c0, int c1, int core) {
        float dx = x1 - x0, dy = y1 - y0, L = Math.max(1, (float) Math.hypot(dx, dy)), nx = -dy / L, ny = dx / L; int n = Math.max(6, (int) (L / 5));
        for (int strand = 0; strand < 2; strand++) {
            float[] q = new float[(n + 1) * 2];
            for (int i = 0; i <= n; i++) {
                float t = i / (float) n, env = (float) Math.sin(Math.PI * Math.min(1, t * 1.15f)) * (2.5f + 3.5f * t); // se abre hacia la punta
                float o = env * (float) Math.sin(t * L / 13f - tick * .55f + strand * Math.PI) + (strand == 0 ? 0 : env * .3f * (float) Math.sin(t * L / 5f + tick));
                q[i * 2] = x0 + dx * t + nx * o; q[i * 2 + 1] = y0 + dy * t + ny * o;
            }
            int c = strand == 0 ? c0 : c1;
            for (int i = 0; i < n; i++) {
                float ax = q[i * 2], ay = q[i * 2 + 1], bx = q[i * 2 + 2], by = q[i * 2 + 3];
                g.line(ax, ay, bx, by, alpha(c, .28f), strand == 0 ? 8 : 6);
                g.line(ax, ay, bx, by, alpha(c, .9f), strand == 0 ? 3.2f : 2.2f);
                if (strand == 0) g.line(ax, ay, bx, by, core, 1.1f);
            }
        }
        for (int k = 0; k < 3; k++) { // arcos eléctricos que saltan alrededor
            float a = r.nextFloat() * .7f, b = Math.min(1, a + .15f + r.nextFloat() * .3f), px = x0 + dx * a, py = y0 + dy * a; int m = 5;
            for (int i = 1; i <= m; i++) {
                float t = a + (b - a) * i / m, o = (r.nextFloat() - .5f) * 16, qx = x0 + dx * t + nx * o, qy = y0 + dy * t + ny * o;
                g.line(px, py, qx, qy, k == 0 ? 0xEE8FE9FF : 0xAAD8FAFF, k == 0 ? 1.1f : .7f); px = qx; py = qy;
            }
        }
        g.glow(x0, y0, 10, 0xDDFF9A2A); g.glow(x0, y0, 4, 0xFFFFF0C8); g.glow(x1, y1, 12 + r.nextFloat() * 4, 0xBBFF8A2A);
    }
    /** Guante de box del color del traje de quien lo lanza. */
    static void glove(Gfx g, float x, float y, int dir, int c) {
        int lite = RobotArt.mixLight(c), dark = RobotArt.mixDark(c);
        g.save(); g.translate(x, y); g.scale(dir, 1);
        g.rrect(-9, -3.4f, 5, 6.8f, 1.5f, 0xFFF2F2F2, 0, 0); // puño elástico
        g.rrect(-5, -6, 11, 12, 5.5f, c, 0, 0);
        g.rrect(-2, -6.6f, 6, 4.4f, 2.2f, c, 0, 0); // pulgar arriba
        g.rrect(-3.5f, -4.8f, 7, 3, 1.5f, lite, 0, 0);
        g.line(-4, 3, 4, 3, dark, 1);
        g.restore();
    }
    /** Dron: cuerpo del color del piloto, dos rotores que giran, luz que parpadea y una antena; mira hacia donde va. */
    /** Dron: se mece en el aire, las hélices giran, se inclina al virar y la luz de cola parpadea más rápido cuando se le acaba la batería. */
    void drone(Gfx g, Shot s) {
        int col = RobotArt.COLOR[s.owner]; float c = (float) Math.cos(s.ang); boolean left = c < 0; int t = s.age;
        float bob = (float) Math.sin(t * .16f) * .7f, tilt = (float) Math.sin(t * .11f) * .06f; // meneo suave de estar flotando
        g.save(); g.translate(s.x, s.y); g.rotate((left ? s.ang - (float) Math.PI : s.ang) + tilt); g.scale(left ? -1.5f : 1.5f, 1.5f); g.translate(0, bob);
        g.line(-8, -4, 8, -4, 0xFF1A1A20, 1.4f); // brazos de los rotores
        for (int k = -1; k <= 1; k += 2) {
            float x = k * 8, ph = t * .55f + k * 1.3f;
            g.poly(ellipse(x, -6, 6.5f, 1.1f), 0x30E8EEF8, 0, 0); // disco borroso de la hélice
            for (int b = 0; b < 2; b++) { float w = 6 * (float) Math.cos(ph + b * 1.5708f); g.line(x - w, -6, x + w, -6, b == 0 ? 0xE0E8EEF8 : 0x90C8D0E0, 1.1f); } // dos aspas que se cruzan
            g.line(x, -5.5f, x, -4, 0xFF1A1A20, 1); g.circle(x, -6, .8f, 0xFF1A1A20, 0, 0);
        }
        g.rrect(-7, -4, 14, 7, 3, col, 0xFF000000, .9f); // cuerpo
        g.rrect(-5.5f, -3, 6, 1.4f, .7f, 0x40FFFFFF, 0, 0); // brillo del cuerpo
        float scan = (float) Math.sin(t * .09f) * .9f; // la cámara mira de un lado a otro
        g.rrect(1.5f, -2.5f, 5, 3.5f, 1.5f, 0xFF2A2F3A, 0, 0); g.circle(4 + scan * .6f, -.8f, 1, 0xFF7FE0FF, 0, 0); g.circle(3.7f + scan * .6f, -1.1f, .35f, 0xFFFFFFFF, 0, 0);
        int per = s.life > 0 && s.life < 120 ? 8 : s.life > 0 && s.life < 300 ? 18 : 36; // con poca batería parpadea más rápido
        boolean on = t % per < per / 2; g.circle(-6.2f, -.5f, .9f, on ? (s.life > 0 && s.life < 120 ? 0xFFFF3030 : 0xFF40FF70) : 0xFF303038, 0, 0);
        float sw = (float) Math.sin(t * .2f) * .6f; g.line(-5, 3, -6.5f + sw, 6, 0xFF1A1A20, 1); g.line(5, 3, 6.5f + sw, 6, 0xFF1A1A20, 1); // patas que cuelgan y se balancean
        g.restore();
    }
    static float[] ellipse(float cx, float cy, float rx, float ry) { float[] p = new float[24]; for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; p[2 * i] = cx + rx * (float) Math.cos(a); p[2 * i + 1] = cy + ry * (float) Math.sin(a); } return p; }
    void shot(Gfx g, Shot s) {
        if (s.wait > 0 && s.w.look != Wpn.NEEDLE) return;
        Wpn w = s.w; float a = (float) Math.atan2(s.vy, s.vx);
        switch (w.look) {
            case Wpn.ROCKET: g.save(); g.translate(s.x, s.y); g.rotate(a); g.poly(new float[]{-6,-2, 3,-2, 7,0, 3,2, -6,2}, 0xFFFF2A1A, 0, 0); g.poly(new float[]{-6,-2, 3,-2, 5,-1, -6,-1}, 0xFFFF8A6A, 0, 0); g.poly(new float[]{-6,-1.4f, -11,0, -6,1.4f}, 0xFFFFB020, 0, 0); g.restore(); break;
            case Wpn.GRENADE: g.circle(s.x, s.y, 3.1f, 0xFF2F7A3B, 0, 0); g.circle(s.x - 1, s.y - 1, 1.2f, 0xFF6BBF6E, 0, 0); g.rect(s.x - 1, s.y - 4.6f, 2, 2, 0xFF5A5A5A); break;
            case Wpn.MINE: g.circle(s.x, s.y, 4, 0xFF4A4A4A, 0, 0); g.circle(s.x - 1.2f, s.y - 1.2f, 1.4f, 0xFF7A7A7A, 0, 0); if (s.age / 12 % 2 == 0) g.circle(s.x, s.y - 1, 1.3f, 0xFFFF2020, 0, 0); break;
            case Wpn.CRATE: crate(g, s.x, s.y + 4, 0); break;
            case Wpn.FLAME: break;
            case Wpn.SPIKE: { for (int i = 0; i < 4; i++) { float c = i * .785f + s.age * .2f; g.line(s.x - (float) Math.cos(c) * 4.5f, s.y - (float) Math.sin(c) * 4.5f, s.x + (float) Math.cos(c) * 4.5f, s.y + (float) Math.sin(c) * 4.5f, INK, 1); } break; }
            case Wpn.TRAP: {
                int t = s.stuck ? s.hops : 0; float k = t <= Shot.TRAP_OPEN ? 0 : t < Shot.TRAP_END ? Math.min(1, (t - Shot.TRAP_OPEN) / 10f) : Math.max(0, 1 - (t - Shot.TRAP_END) / 10f);
                float cy = s.y - 7.5f; // bola de metal oscuro; al abrirse, se separan los hemisferios y asoma el núcleo morado
                g.circle(s.x, cy, 7.5f, 0xFF1C1A26, INK, 1);
                if (k > 0) { g.glow(s.x, cy, 6 + 4 * k, alpha(0xFFB25BFF, .9f * k)); g.rect(s.x - 7, cy - 1 - k * 1.5f, 14, 2 + k * 3, alpha(0xFFE6CCFF, k)); }
                g.circle(s.x - 2.4f, cy - 2.6f - k * 1.5f, 2.2f, 0xFF4A4660, 0, 0); // brillo
                g.line(s.x - 7, cy - k * 1.5f, s.x + 7, cy - k * 1.5f, 0xFF0C0C12, 1); g.line(s.x - 7, cy + k * 1.5f, s.x + 7, cy + k * 1.5f, 0xFF0C0C12, 1);
                g.circle(s.x, cy, 1.8f, trapLight(s), 0, 0); break; }
            case Wpn.GLOVE: glove(g, s.x, s.y, s.vx > 0 ? 1 : -1, RobotArt.COLOR[s.owner]); break;
            case Wpn.DRONE: drone(g, s); break;
            case Wpn.SEEKER: break; // todo es luz (seekerFlame)
            case Wpn.ICEB: iceBreeze(g, s); break;
            case Wpn.VINE: vine(g, s); break;
            case Wpn.FIREWORK: firework(g, s); break;
            case Wpn.FWSPARK: { int c = FW_COLORS[(System.identityHashCode(s) >>> 4) % FW_COLORS.length]; float k = s.life > 0 ? Math.min(1, s.life / 25f) : 1; g.line(s.x, s.y, s.x - s.vx * 2.5f, s.y - s.vy * 2.5f, alpha(c, .7f * k), 1.6f); g.circle(s.x, s.y, 1.8f, alpha(0xFFFFFFFF, k), 0, 0); break; }
            case Wpn.WHIRLPOOL: whirlpool(g, s); break;
            case Wpn.AIRRING: airRing(g, s); break;
            case Wpn.PORTAL: { g.circle(s.x, s.y, 4, 0xFFFFFFFF, 0, 0); g.circle(s.x, s.y, 6, 0, s.owner >= 0 && s.owner < world.robots.length && world.robots[s.owner].portalNext == 1 ? 0xFFFF8A2A : 0xFF9A4CFF, 2); break; }
            case Wpn.AQUA: break; // se dibuja encima de los personajes, como el POISON WATER
            case Wpn.XPILAR: break; // la X se dibuja aparte (solo para su dueño)
            case Wpn.MISSILE: g.save(); g.translate(s.x, s.y); g.rotate(a); g.poly(new float[]{-3.5f,-1, 1.5f,-1, 3.5f,0, 1.5f,1, -3.5f,1}, 0xFFD8D8E0, 0x99000000, .5f); g.restore(); break;
            case Wpn.PILLAR: break; // lengua de fuego: va en la pasada de luces (como el napalm)
            case Wpn.ICE: { float k = s.life > 0 && w.fuse > 0 ? s.life / (float) w.fuse : 1; g.circle(s.x, s.y, 1.2f + (1 - k) * 2.2f, alpha(0xFFE6F6FF, .9f * Math.min(1, k * 2)), 0, 0); break; }
            case Wpn.TORNADO: tornado(g, s); break;
            case Wpn.WAVE: wave(g, s); break;
            case Wpn.JET: { float k = s.life > 0 && s.w.fuse > 0 ? s.life / (float) s.w.fuse : 1, rad = 2.6f + Math.min(4, s.age * .2f); // gota del chorro: crece al abrirse
                g.line(s.x - s.vx * 1.3f, s.y - s.vy * 1.3f, s.x, s.y, alpha(0xFF9AD0FF, .8f * k), rad * 1.2f);
                g.circle(s.x, s.y, rad, alpha(0xFF3F8FE0, .9f * Math.min(1, k * 2)), 0, 0); g.circle(s.x - rad * .3f, s.y - rad * .3f, rad * .45f, alpha(0xFFFFFFFF, Math.min(1, k * 2)), 0, 0); break; }
            case Wpn.HURRI: hurricane(g, s); break;
            case Wpn.BLASER: { float n = Math.max(1, (float) Math.hypot(s.vx, s.vy)), ux = s.vx / n, uy = s.vy / n; // BOUNCY LASER: barra pareja, como el Gemini Laser
                g.line(s.x - ux * 24, s.y - uy * 24, s.x + ux * 2, s.y + uy * 2, 0xFF2E9A1E, 6.5f); g.line(s.x - ux * 24, s.y - uy * 24, s.x + ux * 2, s.y + uy * 2, 0xFF8CFF6A, 4.5f); break; }
            case Wpn.IWALL: { if (s.wallH <= 0) break; // ICE WALL: pilar de hielo, mismo estilo que el cubo de ICE THROW
                float hw = Shot.WALL_W / 2f, top = s.y - s.wallH, x0 = s.x - hw;
                if (s.bPhase == 1) for (int i = 1; i <= 3; i++) g.rect(x0 - s.vx * i * 1.2f, top, Shot.WALL_W, s.wallH, alpha(0xFFBFE6FF, .16f / i)); // estela
                g.rrect(x0, top, Shot.WALL_W, s.wallH, 3, 0xEECBEBFF, 0xFF2F8FD8, 1.6f);
                g.poly(new float[]{x0 + 2, top + 2, x0 + Shot.WALL_W - 2, top + 2, x0 + hw * 1.3f, top + 12, x0 + hw * .5f, top + 10}, 0xCCFFFFFF, 0, 0);
                for (int i = 0; i < 3; i++) { float yy = top + 14 + i * (s.wallH - 18) / 3f; g.line(x0 + 3, yy + 8, x0 + Shot.WALL_W - 4, yy, 0xFF7FC4F0, 1); } // caras
                g.line(x0 + hw * .5f, top + 10, x0 + 3, s.y - 3, 0xFF7FC4F0, 1); g.line(x0 + hw * 1.3f, top + 12, x0 + Shot.WALL_W - 3, s.y - 3, 0xFF7FC4F0, 1);
                g.rect(x0 + 4, top + 6, 2, s.wallH * .5f, 0x88FFFFFF); break; }
            case Wpn.POISON: break; // se dibuja delante de los robots
            case Wpn.VACUUM: { float k = Math.min(1, Math.min(s.age / 10f, (Shot.VAC_LIFE - s.age) / 15f)); // agujero negro morado que traga
                for (int i = 0; i < 26; i++) { float t = ((s.age * 2 + i * 13) % 60) / 60f, an = i * 2.4f + s.age * .12f + t * 3, rr = (34 - 26 * t) * k; // partículas que caen en espiral
                    g.rect(s.x + (float) Math.cos(an) * rr - 1, s.y + (float) Math.sin(an) * rr * .6f - 1, 2, 2, alpha(i % 3 == 0 ? 0xFFE0A0FF : 0xFF9A4CE0, (.3f + .7f * t) * k)); }
                g.poly(ellipse(s.x, s.y, 22 * k, 9 * k), 0, alpha(0xFFB46BFF, .7f * k), 2); // anillo
                g.circle(s.x, s.y, 12 * k, 0xFF3A1060, 0, 0); g.circle(s.x, s.y, 9 * k, 0xFF14041E, 0, 0); g.circle(s.x, s.y, 6 * k, 0xFF000000, 0, 0); break; }
            case Wpn.FEATHER: { g.save(); g.translate(s.x, s.y); g.rotate(a); // pluma cortante
                g.poly(new float[]{9, 0, 3, -3, -6, -2.5f, -9, 0, -6, 2.5f, 3, 3}, 0xFFF4F6F8, 0xFF7A8A98, 1); g.line(-10, 0, 9, 0, 0xFF8A9AA8, .8f); for (int i = -6; i < 6; i += 3) { g.line(i, 0, i - 2, -2.5f, 0xFFB8C4D0, .6f); g.line(i, 0, i - 2, 2.5f, 0xFFB8C4D0, .6f); } g.restore(); break; }
            case Wpn.GEYSER: { int[] pal = {0xFFFFFFFF, 0xFFBFE4FF, 0xFF7FC4F0, 0xFF3F8FE0, 0xFF2A6CC0}; // hecho de píxeles blancos, celestes y azules
                if (s.bPhase == 0) { for (int i = 0; i < 9; i++) g.rect(s.x - 4 + (i % 3) * 3, s.y - 4 + (i / 3) * 3, 3, 3, pal[1 + (i + s.age / 3) % 4]); }
                else if (s.bPhase == 1) { float k = s.hops / (float) Shot.GEY_WAIT; // el suelo burbujea más y más
                    for (int i = 0; i < 16 + (int) (30 * k); i++) { float t = ((s.hops * (1 + 2 * k) + i * 7) % 18) / 18f; g.rect(s.x - 12 + World.Pillar.jag(i, 7) * 24, s.y - 2 - t * (4 + 12 * k), 1.2f, 1.2f, pal[(i + s.hops / 4) % 5]); }
                    for (int i = 0; i < 8; i++) g.rect(s.x - 12 + i * 3, s.y - 2, 3, 2, pal[2 + (i + s.hops / 6) % 3]); }
                else { float k = Math.min(1, s.hops / 6f) * Math.min(1, (Shot.GEY_SPOUT - s.hops) / 8f), H = Shot.GEY_H * k; // columna de pixel art (dibujo de Eduardo): cuadros celestes, azul lavanda y blancos
                    if (H >= 4) geyserWater(g, s, H); } // chorro de agua trenzado (estilo PROTON RAY), azul y con espuma
                break; }
            case Wpn.CLOUD: { float k = Math.min(1, Math.min(s.age / 15f, (Shot.CLOUD_LIFE - s.age) / 20f)); // nube verde con lluvia ácida
                for (int i = 0; i < 32; i++) { float t = ((s.age * 7 + i * 37) % 100) / 100f; float rx = s.x - Shot.CLOUD_W + ((i * 29) % (int) (Shot.CLOUD_W * 2)); g.line(rx, s.y + 8 + t * 180, rx - 1.5f, s.y + 16 + t * 180, alpha(i % 3 == 0 ? 0xFFD8FF6A : 0xFF7EE04A, .85f * k), 1.2f); }
                int[] cx = {-22, -8, 8, 22, 0}, cy = {2, -6, -6, 2, -12}, cr = {12, 15, 15, 12, 11};
                for (int i = 0; i < 5; i++) g.circle(s.x + cx[i], s.y + cy[i], cr[i] * k, alpha(0xFF3E6E2C, k), 0, 0);
                for (int i = 0; i < 5; i++) g.circle(s.x + cx[i] - 2, s.y + cy[i] - 3, cr[i] * .7f * k, alpha(0xFF6FB048, k), 0, 0);
                for (int i = 0; i < 3; i++) { float t = ((s.age + i * 11) % 30) / 30f; g.circle(s.x - 14 + i * 14, s.y - 4 - t * 6, 2.2f * (1 - t) * k, alpha(0xFFC8FF7A, (1 - t) * k), 0, 0); } break; } // burbujas de ácido
            case Wpn.MUD: { g.circle(s.x, s.y, 5.5f, 0xFF6B4A2A, INK, 1); g.circle(s.x - 2, s.y - 2, 2, 0xFF8E6A44, 0, 0); break; }
            case Wpn.BOULDER: { float R = Shot.BOULDER_R; g.save(); g.translate(s.x, s.y); g.rotate(s.spin); // peñasco que rueda
                float[] p = new float[20]; for (int i = 0; i < 10; i++) { float ra = i * .628f, k = .86f + .14f * ((i * 7 % 5) / 5f); p[2 * i] = (float) Math.cos(ra) * R * k; p[2 * i + 1] = (float) Math.sin(ra) * R * k; }
                g.poly(p, 0xFF7E7468, INK, 1.4f); g.circle(-R * .3f, -R * .3f, R * .35f, 0xFF9E9488, 0, 0); g.line(-R * .4f, R * .2f, R * .3f, R * .5f, 0xFF4E463E, 1.2f); g.line(R * .1f, -R * .6f, R * .5f, -R * .1f, 0xFF4E463E, 1); g.restore(); break; }
            case Wpn.MAGNET: { // imán proyectil: herradura que gira hacia donde va, con su campo
                for (int i = 1; i <= 2; i++) { float rr = 10 + i * 8 + (s.age % 16) * .5f; g.poly(ellipse(s.x, s.y, rr, rr * .7f), 0, alpha(0xFF8FD8FF, .35f / i), 1); }
                g.save(); g.translate(s.x, s.y); g.rotate(a + 1.5708f); g.rect(-7, -7, 4, 11, 0xFFD83A3A); g.rect(3, -7, 4, 11, 0xFF3A6AD8); g.rect(-7, 2, 14, 4, 0xFF8E9096); g.rect(-7, -9, 4, 2.5f, 0xFFE8E8EC); g.rect(3, -9, 4, 2.5f, 0xFFE8E8EC); g.restore(); break; }
            case Wpn.LAVA: { // balde de metal con lava que hierve arriba, girando
                g.save(); g.translate(s.x, s.y); g.rotate(s.age * .18f * Math.signum(s.vx == 0 ? 1 : s.vx));
                g.poly(new float[]{-6, -5, 6, -5, 4.5f, 6, -4.5f, 6}, 0xFF8E9096, INK, 1); g.rect(-6, -5.5f, 12, 2.4f, 0xFFFF7A1A); g.rect(-4, -5.5f, 3, 1.2f, 0xFFFFE07A);
                g.line(-5, -4, 5, -4, 0x66000000, .6f); g.line(-6, -5, -3, -9, 0xFF5E6068, .8f); g.line(6, -5, 3, -9, 0xFF5E6068, .8f); g.line(-3, -9, 3, -9, 0xFF5E6068, .8f); g.restore(); break; }
            case Wpn.LAVAF: { float k = Math.min(1, (Shot.LAVA_FLOW - s.age) / 20f); g.circle(s.x, s.y - 2.5f, 3.6f * k + .5f, 0xFFFF6A10, 0, 0); g.circle(s.x, s.y - 3, 2 * k, 0xFFFFD23A, 0, 0); break; }
            case Wpn.SNOW: { float R = s.size; g.save(); g.translate(s.x, s.y); g.rotate(s.spin); // bola de nieve que crece rodando
                g.circle(0, 0, R, 0xFFF4FAFF, 0xFF8FB4CC, 1.2f); g.circle(-R * .25f, -R * .3f, R * .55f, 0xFFFFFFFF, 0, 0);
                for (int i = 0; i < 5; i++) { float an = i * 1.256f; g.circle((float) Math.cos(an) * R * .6f, (float) Math.sin(an) * R * .6f, R * .12f + .4f, 0xFFD2E4F0, 0, 0); } g.restore();
                g.poly(ellipse(s.x, s.y + R - 1, R * .8f, 2), 0x44203040, 0, 0); break; }
            case Wpn.TESLA: { // torre: base de metal, bobina de cobre y esfera arriba
                float top = s.y - Shot.TESLA_H, sh = s.bPhase == 1 && s.hops > Shot.TESLA_LIFE - 40 && (s.hops / 4) % 2 == 0 ? 1 : 0;
                g.save(); g.translate(sh, 0);
                g.poly(new float[]{s.x - 9, s.y, s.x + 9, s.y, s.x + 6, s.y - 6, s.x - 6, s.y - 6}, 0xFF5E6068, INK, 1);
                g.rect(s.x - 3.5f, top + 6, 7, Shot.TESLA_H - 12, 0xFF3A3C44);
                for (int i = 0; i < 7; i++) { float yy = top + 8 + i * (Shot.TESLA_H - 16) / 6f; g.rrect(s.x - 5.5f, yy - 1.2f, 11, 2.4f, 1.2f, i % 2 == 0 ? 0xFFD08A3A : 0xFFB06A28, 0, 0); }
                g.poly(new float[]{s.x - 7, top + 6, s.x + 7, top + 6, s.x + 4, top + 3, s.x - 4, top + 3}, 0xFF8E9096, INK, .8f);
                g.circle(s.x, top, 5, 0xFFB8C4D8, INK, 1); g.circle(s.x - 1.5f, top - 1.5f, 1.8f, 0xFFFFFFFF, 0, 0); g.restore(); break; }
            case Wpn.HOLE: if (s.w.hole) { // el agujero negro: disco negro con anillo de acreción magenta que gira y luz que cae hacia adentro
                    float k = Math.min(1, Math.min(s.age / 10f, (Shot.HOLE_LIFE - s.age) / 12f + .15f)), R = 20 * k;
                    for (int i = 0; i < 3; i++) { g.save(); g.translate(s.x, s.y); g.rotate(s.age * (.08f + i * .03f) + i); g.scale(1, .42f); g.circle(0, 0, R * (1.5f + i * .45f), 0, alpha(i == 0 ? 0xFFFF7AE0 : 0xFFB04FD8, .75f - i * .2f), 2.4f - i * .6f); g.restore(); }
                    for (int i = 0; i < 14; i++) { float t = ((s.age * 3 + i * 23) % 60) / 60f, an = i * .449f + t * 4, rr = R * (1 + 3.2f * (1 - t)); g.rect(s.x + (float) Math.cos(an) * rr, s.y + (float) Math.sin(an) * rr * .7f, 1.4f, 1.4f, alpha(0xFFF0C8FF, t)); }
                    g.circle(s.x, s.y, R, 0xFF000000, alpha(0xFFFFB8F0, .9f), 1.4f);
                } else { g.circle(s.x, s.y, 4.2f, 0xFF15101C, 0xFFB04FD8, 1.2f); g.circle(s.x, s.y, 1.6f, s.age / 6 % 2 == 0 ? 0xFFFF7AE0 : 0xFF6A2A8A, 0, 0); } // la bomba
                break;
            case Wpn.TELE: { float pu = 1 + .15f * (float) Math.sin(s.age * .5f); // orbe de plasma con anillos que giran
                for (int i = 0; i < 2; i++) { g.save(); g.translate(s.x, s.y); g.rotate(s.age * (i == 0 ? .2f : -.25f)); g.scale(1, .4f); g.circle(0, 0, 8 * pu, 0, i == 0 ? 0xCCC77DFF : 0xCC7FF0FF, 1.2f); g.restore(); }
                g.circle(s.x, s.y, 4.2f, 0xFFE8D0FF, 0xFF8A3CC4, 1); break; }
            case Wpn.SAND: break; // se dibuja encima de los robots (tapa la vista)
            case Wpn.SPRING: { // resorte: base de metal, espiral y tapa (se comprime al lanzar)
                float c = s.spin > 0 ? (s.spin > 8 ? 1 - (12 - s.spin) / 4f * .7f : .3f + (8 - s.spin) / 8f * .7f) : 1, H = 5 + 12 * c, b = s.y + 1;
                g.rrect(s.x - 11, b - 4, 22, 4, 1.4f, 0xFF4A4C54, INK, 1);
                for (int i = 0; i < 4; i++) { float y0 = b - 4 - i * H / 4f, y1 = b - 4 - (i + 1) * H / 4f; g.line(s.x - 7, y0, s.x + 7, (y0 + y1) / 2, 0xFFB4BFCC, 1.8f); g.line(s.x + 7, (y0 + y1) / 2, s.x - 7, y1, 0xFF8D99A8, 1.8f); }
                g.rrect(s.x - 10, b - 7.5f - H, 20, 3.5f, 1.4f, s.bPhase == 1 && s.hops >= Shot.SPRING_ARM ? 0xFFE84A3A : 0xFF8E9096, INK, 1); break; }
            case Wpn.FOG: for (int i = 0; i < 4; i++) { float fa = s.age * .3f + i * 1.57f; g.circle(s.x - Math.signum(s.vx) * i * 5 + (float) Math.cos(fa) * 3, s.y + (float) Math.sin(fa) * 3, 7 - i, 0xBB8A3CC4, 0, 0); } break; // vapor morado que avanza
            case Wpn.ROCK: { // roca gris irregular (tamaño propio de cada una)
                float rr = 8 * s.size; int sd = (int) (s.size * 97); float[] p = new float[18];
                for (int i = 0; i < 9; i++) { float ra = i * .698f + s.age * .04f, k = .78f + .22f * (((sd * 31 + i * 17) % 10) / 10f); p[2 * i] = s.x + (float) Math.cos(ra) * rr * k; p[2 * i + 1] = s.y + (float) Math.sin(ra) * rr * k; }
                g.poly(p, 0xFF8E9096, INK, 1.2f); g.circle(s.x - rr * .3f, s.y - rr * .3f, rr * .35f, 0xFFB4B6BC, 0, 0); g.line(s.x - rr * .2f, s.y + rr * .1f, s.x + rr * .4f, s.y + rr * .35f, 0xFF5E6068, 1); break; }
            case Wpn.CUBE: { // ICE THROW: cubo de hielo con caras y brillo
                float h = Shot.CUBE_HALF;
                if (s.bPhase == 1) for (int i = 1; i <= 3; i++) g.rect(s.x - h - s.vx * i * .9f, s.y - h - s.vy * i * .9f, h * 2, h * 2, alpha(0xFFBFE6FF, .18f / i)); // estela
                g.rrect(s.x - h, s.y - h, h * 2, h * 2, 3, 0xEECBEBFF, 0xFF2F8FD8, 1.6f);
                g.poly(new float[]{s.x - h + 2, s.y - h + 2, s.x + h - 2, s.y - h + 2, s.x + h * .3f, s.y - h * .3f, s.x - h * .5f, s.y - h * .4f}, 0xCCFFFFFF, 0, 0);
                g.line(s.x - h * .5f, s.y - h * .4f, s.x - h + 2, s.y + h - 2, 0xFF7FC4F0, 1); g.line(s.x + h * .3f, s.y - h * .3f, s.x + h - 2, s.y + h - 2, 0xFF7FC4F0, 1); g.line(s.x - h * .5f, s.y - h * .4f, s.x + h * .3f, s.y - h * .3f, 0xFF7FC4F0, 1);
                g.rect(s.x - h * .2f, s.y + h * .2f, 3, 3, 0xAAFFFFFF); break; }
            case Wpn.NEEDLE: { // estalactita de hielo: crece colgando y cae con la punta hacia abajo
                float k = s.wait > 0 ? 1 - s.wait / 14f : 1, L = 26 * (.3f + .7f * k), hw = 4.5f * (.5f + .5f * k);
                g.poly(new float[]{s.x - hw, s.y - L * .35f, s.x + hw, s.y - L * .35f, s.x + hw * .5f, s.y + L * .2f, s.x, s.y + L * .65f, s.x - hw * .5f, s.y + L * .2f}, 0xEEE4F6FF, 0xFF2F8FD8, 1.1f);
                g.line(s.x - hw * .4f, s.y - L * .3f, s.x, s.y + L * .55f, 0xFFFFFFFF, 1); g.line(s.x + hw * .5f, s.y - L * .3f, s.x + hw * .2f, s.y + L * .2f, 0xFF7FC4F0, .8f); break; }
            case Wpn.BREEZE: for (int i = 0; i < 3; i++) { float an = s.age * .25f + i * 2.094f + s.owner, rr = 2 + i * 1.2f; g.circle(s.x + (float) Math.cos(an) * rr, s.y + (float) Math.sin(an * 1.3f) * rr * .7f, 1 + (i % 2) * .4f, i == 0 ? 0xFFBFE8FF : 0xFFFFFFFF, 0, 0); } break; // brisa helada: puntitos blancos que suben girando
            case Wpn.ZAP: { // rayito: un rayo corto como el de THUNDERBOLT, que cambia de forma cada 2 cuadros, con ramitas
                float d = Math.signum(s.vx == 0 ? 1 : s.vx); java.util.Random q = new java.util.Random(s.age / 2 * 31L + s.owner); int n = 6; float L = 38;
                float[] p = new float[(n + 1) * 2]; for (int i = 0; i <= n; i++) { p[2 * i] = s.x - d * L * (1 - i / (float) n); p[2 * i + 1] = s.y + (i == n ? 0 : (q.nextFloat() - .5f) * 12 * (i == 0 ? .3f : 1)); }
                for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0x88FFD23A, 6);
                for (int b = 0; b < 2; b++) { int k = 2 + q.nextInt(3); float bx = p[2 * k], by = p[2 * k + 1], ex = bx + d * (6 + q.nextFloat() * 8), ey = by + (q.nextBoolean() ? -1 : 1) * (6 + q.nextFloat() * 8); g.line(bx, by, ex, ey, 0xFFFFE65A, 1.6f); } // ramitas
                for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xFFFFF4B0, 2.6f);
                for (int i = 0; i < n; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xFFFFFFFF, 1.1f);
                break; }
            case Wpn.BOOMER: { // bumerán de plasma del color del jugador: dos brazos que giran
                int c = boomColor(s); g.save(); g.translate(s.x, s.y); g.rotate(s.spin);
                float[] arm = {-11, -3, 0, -2.5f, 11, -3, 12.5f, 0, 0, 4.5f, -12.5f, 0};
                g.poly(arm, alpha(c, .9f), 0xFFFFFFFF, 1.2f); g.poly(new float[]{-8, -1.2f, 0, -.8f, 8, -1.2f, 0, 2}, 0xEEFFFFFF, 0, 0);
                g.restore(); break; }
            case Wpn.SHARD: { // cristal de hielo en triángulo, como el dibujo: punta hacia adelante y caras por dentro
                g.save(); g.translate(s.x, s.y); g.rotate(a);
                g.poly(new float[]{12, 0, -7, -8, -7, 8}, 0xEECFEFFF, 0xFF2F8FD8, 1.4f);
                g.line(-7, -8, 2, 1.2f, 0xFF5FB0EE, 1.1f); g.line(-7, 8, 2, -1.2f, 0xFF5FB0EE, 1.1f); g.line(-2, -4.5f, -2, 4.5f, 0xFF5FB0EE, 1);
                g.poly(new float[]{12, 0, 2, -3.2f, 2, 0}, 0xFFFFFFFF, 0, 0); g.restore(); break; }
            case Wpn.FIREBALL: g.circle(s.x, s.y, 4.5f, 0xFFFF6A10, 0, 0); g.circle(s.x - 1, s.y - 1, 2.6f, 0xFFFFD23A, 0, 0); break;
            case Wpn.DIRT: case Wpn.LEMON: case Wpn.PLASMA: case Wpn.ORB: case Wpn.BUBBLE: break; // pura luz (la burbuja se dibuja aparte, delante)
            case Wpn.NUKE: g.save(); g.translate(s.x, s.y); g.rotate(a); g.poly(new float[]{-8,-3.4f, 5,-3.4f, 9,0, 5,3.4f, -8,3.4f}, 0xFFFFD020, 0, 0); g.poly(new float[]{-8,-3.4f, 5,-3.4f, 7,-1.6f, -8,-1.6f}, 0xFFFFF09A, 0, 0); g.circle(-1, .8f, 1.8f, 0xFF8A5A10, 0, 0); g.restore(); break;
            case Wpn.SPARK: break;
            default:
        }
    }
}
