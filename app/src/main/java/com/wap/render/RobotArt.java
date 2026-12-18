package com.wap.render;
import com.wap.core.*;
/** Personaje vectorial con contorno grueso, según las referencias: cabeza gris, traje de color, hombros blancos y guanteletes grises sobre un esqueleto negro.
 *  Se dibuja a 1 píxel de arte por unidad del mundo, sin suavizado, y cada pieza de armadura puede caer por separado. */
public final class RobotArt {
    public static final int INK = 0xFF141414, WHITE = 0xFFFFFFFF, HEADC = 0xFF9E9E9E, PADC = 0xFFC2C3C7, GLOWC = 0xFFD8F2FF;
    /** Color del traje: el jugador lo cambia en el editor; el rival usa otro. */
    public static final int[] COLOR = {0xFF5E5650, 0xFF1266FF, 0xFF2BAA4A, 0xFFE8B21E, 0xFFB04FD8};
    static final float TH = 10, SH = 10, UA = 6, FA = 6.5f, ANK = 4, SW = .75f, TORSO_LEN = 15, SHOULDER = 11;
    /** Cabeza irregular como en la referencia (no un círculo), suavizada con curvas Catmull-Rom. */
    static final float[] HEAD;
    static {
        float[][] k = {{-4.5f,-14.6f},{.5f,-15.4f},{5,-14.2f},{7.3f,-11},{7.4f,-7},{6.2f,-3.6f},{3.6f,-1.4f},{0,-.9f},{-3.2f,-1.8f},{-5.4f,-4},{-6.6f,-7.6f},{-6.6f,-11.2f}};
        int n = k.length, sub = 4; HEAD = new float[n * sub * 2];
        for (int i = 0; i < n; i++) for (int j = 0; j < sub; j++) {
            float t = j / (float) sub, t2 = t * t, t3 = t2 * t; float[] p0 = k[(i - 1 + n) % n], p1 = k[i], p2 = k[(i + 1) % n], p3 = k[(i + 2) % n];
            for (int d = 0; d < 2; d++) HEAD[(i * sub + j) * 2 + d] = .5f * (2 * p1[d] + (-p0[d] + p2[d]) * t + (2 * p0[d] - 5 * p1[d] + 4 * p2[d] - p3[d]) * t2 + (-p0[d] + 3 * p1[d] - 3 * p2[d] + p3[d]) * t3);
        }
    }
    static final float[] NECK = {-2.4f,-2.2f, .6f,-1.6f, -.4f,2.4f, -3.2f,1.8f};
    static final float[] CHEST = {-5.2f,1, 5.2f,1, 5.6f,5.8f, 3.8f,8.6f, -3.8f,8.6f, -5.6f,5.8f};
    static final float[] BELLY = {-3.4f,8.8f, 3.4f,8.8f, 2.8f,10.6f, -2.8f,10.6f};
    static final float[] HIPS = {-3.6f,-5, 3.6f,-5, 3.8f,1.6f, 2.6f,3, -2.6f,3, -3.8f,1.6f};
    static final float[] TORSO = {-3.4f,0, 3.4f,0, 2.4f,9, -2.4f,9};
    static final float[] PELVIS = {-4.2f,11.4f, 4.2f,11.4f, 3.6f,15.2f, 1,16.6f, -1,16.6f, -3.6f,15.2f};
    static final float[] BRACER = {-.5f,-3.6f, 1.8f,-4.4f, 6.6f,-4.4f, 8,-3, 8,3, 6.6f,4.4f, 1.8f,4.4f, -.5f,3.6f};
    static final float[] HAND = {0,-2.4f, 3.6f,-2.6f, 5,-1.2f, 5,1.2f, 3.6f,2.6f, 0,2.4f};
    static final float[] OPEN = {0,-2, 3,-2.4f, 6.4f,-3.8f, 7.2f,-3, 4.4f,-1.2f, 7.4f,-.6f, 7.4f,.6f, 4.4f,1, 6.8f,3.2f, 6,4, 3,2.4f, 0,2};
    static final float[] THIGH = {-1,-2.8f, 2,-3.4f, 7,-3, 10.4f,-2.4f, 10.2f,2.4f, 6,3.2f, 1,3.4f, -1,2.4f};
    static final float[] SHIN = {.5f,-2.2f, 3,-2.6f, 7,-2.4f, 9.6f,-2.8f, 9.6f,2.8f, 5,2.6f, 1,2.6f};
    static final float[] KNEE = {-1.6f,-2.4f, 1.6f,-2.6f, 2.2f,0, 1.6f,2.4f, -1.6f,2.4f};
    static final float[] FOOT = {-3,-1.6f, 2,-2, 6,0, 7.6f,1.6f, 7.6f,4, -3,4};
    static final float[] SHIN_BONE = {0,-1.8f, SH,-1.1f, SH,1.1f, 0,1.8f}, THIGH_BONE = {0,-2, TH,-1.2f, TH,1.2f, 0,2};

    /** Piezas que se pueden reemplazar con personaje.txt (ver Pieces y el editor de piezas). */
    public static final String[] PARTS = {"cabeza", "craneo", "pecho", "abdomen", "pelvis", "torso", "hombro", "hueso_brazo", "hueso_antebrazo",
        "mano", "mano_abierta", "guantelete", "hueso_muslo", "muslo", "rodilla", "hueso_canilla", "canilla", "bota", "bola", "bola_cabeza"};
    /** Para las herramientas: quien implementa esto recibe cada pieza con la transformación actual en vez de su dibujo. */
    public interface PartSink { void part(String name, int suit, boolean lit); }
    /** Una pieza: la de personaje.txt si existe, si no el dibujo de siempre. c es el color del traje. */
    static void part(Gfx g, String n, int c, boolean lit) { if (g instanceof PartSink) { ((PartSink) g).part(n, c, lit); return; } if (!Pieces.draw(g, n, c, lit)) vec(g, n, c, lit); }
    /** El dibujo vectorial original de cada pieza (también sirve para exportar los PNG iniciales). */
    public static void vec(Gfx g, String n, int c, boolean lit) {
        switch (n) {
            case "cabeza": if (lit) g.grad(HEAD, HEADC, WHITE, -7, 8, INK, SW); else limb(g, HEAD, HEADC); break;
            case "craneo": g.circle(0, -5.5f, 3.4f, INK, 0, 0); break;
            case "pecho": if (lit) g.grad(CHEST, c, 0xFFE8E2DC, -6, 6, INK, SW); else limb(g, CHEST, c); break;
            case "abdomen": limb(g, BELLY, c); break;
            case "pelvis": limb(g, HIPS, PADC); break;
            case "torso": g.rrect(-1.2f, 8, 2.4f, 7, .6f, INK, 0, 0); g.poly(TORSO, INK, 0, 0); g.poly(PELVIS, INK, 0, 0); g.poly(NECK, INK, 0, 0); break;
            case "hombro": g.circle(0, 0, 3.6f, WHITE, INK, SW); break;
            case "hueso_brazo": stick(g, UA, 1.2f); ball(g, 0, 1.6f); ball(g, UA, 1.5f); break;
            case "hueso_antebrazo": stick(g, FA, 1.1f); break;
            case "mano": hand(g, false); break;
            case "mano_abierta": hand(g, true); break;
            case "guantelete": if (lit) g.grad(BRACER, PADC, WHITE, 0, 8, INK, SW); else limb(g, BRACER, PADC); break;
            case "hueso_muslo": g.poly(THIGH_BONE, INK, 0, 0); break;
            case "muslo": limb(g, THIGH, c); break;
            case "rodilla": limb(g, KNEE, INK); break;
            case "hueso_canilla": g.poly(SHIN_BONE, INK, 0, 0); break;
            case "canilla": limb(g, SHIN, c); break;
            case "bota": limb(g, FOOT, INK); g.line(-3, 3.6f, 7.4f, 3.6f, WHITE, SW); break;
            case "bola":
                g.circle(0, 0, 12, c, INK, SW);
                for (int i = -1; i <= 1; i++) { float o = i * 5.5f, h = (float) Math.sqrt(144 - o * o) - .8f; // bandas diagonales del caparazón
                    float ux = .7071f, uy = -.7071f, nx = .7071f, ny = .7071f;
                    g.line(nx * o - ux * h, ny * o - uy * h, nx * o + ux * h, ny * o + uy * h, INK, SW); }
                break;
            case "bola_cabeza": g.circle(0, 0, 4.6f, HEADC, INK, SW); break;
            default:
        }
    }
    /** Círculo blanco del hombro con el radio pedido (la pieza "hombro" está hecha para 3,6). */
    private static void shoulder(Gfx g, float x, float y, float r, int c) { g.save(); g.translate(x, y); g.scale(r / 3.6f, r / 3.6f); part(g, "hombro", c, false); g.restore(); }

    /** Estado de animación solo visual de un robot. */
    public static final class View {
        public float phase; float pel = -22, lean, fx = 4, fy = -ANK, bx = -3, by = -ANK, a1 = 86, a2 = 96, b1 = 94, b2 = 86, flash; int assemble, clock; public int state = -1; public int shotT; boolean open, ball;
        float gFront, gBack; public String label = ""; public int labelT;
        /** Ajustes libres de las articulaciones de la pose actual (ver JOINTS), o null. */
        float[] adj;
    }
    /** Cuadros que se mantiene cada dibujo: a 60 ticks por segundo, 5 equivalen a 12 cuadros por segundo. */
    public static final int HOLD = 5; static final float STRIDE = 19; // carrera: 4 poses, cada una ~3 cuadros a 24 por segundo
    // a1, a2: brazo cercano (el que dispara); b1, b2: brazo lejano.
    //                           fx   fy   bx   by   a1   a2   b1   b2   pel    lean
    static final float[][] RUN_F = {
        { 10,-ANK, -11, -8, 120, 95,  15,-45, -22, 8},   // zancada: brazo lejano adelante
        {  3,-ANK,   5, -9,  60,-30,  35,-55, -19, 14},  // recogida, brazos al pecho
        {-11, -8,   10,-ANK,  10,-40, 125,100, -22, 8},  // zancada contraria
        {  5, -9,    3,-ANK,  45,-50,  55,-25, -19, 14}};
    static final float[] IDLE_A = {5,-ANK,-4,-ANK, 104, 96, 76, 84, -22.5f, 2}, IDLE_B = {5,-ANK,-4,-ANK, 105, 98, 75, 82, -22, 2};
    /** Preparación del disparo en dos poses (agachado con los puños juntos, luego hacia adelante) y postura con ambos brazos al frente. */
    static final float[] MID_F = {6,-ANK,-8,-ANK, 70,-60, 60,-40, -18, 20}, MID2_F = {9,-ANK,-10,-ANK, 35,-45, 25,-30, -19, 10};
    static final float[] STANCE_F = {11,-ANK,-10,-ANK, 0, 0, -6, 4, -20, 4};
    /** Salto: una rodilla arriba, la otra pierna atrás, un puño en alto. */
    static final float[] UP_F = {8,-13,-9,-3, 105,95,-35,-80,-24,4}, DOWN_F = {7,-8,-7,-4, 95,85,-10,-60,-23.5f,4};
    /** Barrida: pierna delantera estirada por el suelo y la otra doblada. */
    static final float[] SLIDE_A = {15,-3,-6,-1, 120,100,-25,-70,-11,-28}, SLIDE_B = {17,-3,-7,-1, 140,125,150,135,-10,-38};
    static final float[] WALL_F = {7,-10,5,-4,-8,-8,160,110,-23.5f,-7}, HOOK_F = {6,-6,-5,-2,-60,-60,120,60,-24,4};
    /** Tras el doble salto, el robot se estira: piernas abajo y brazos arriba. */
    static final float[] STRETCH_F = {2,-5,-1,-4.5f, -96,-92,-84,-88,-25,0};
    /** Poses que se pueden cambiar desde personaje.txt (líneas "pose NOMBRE fx fy bx by a1 a2 b1 b2 pel lean"). */
    public static final String[] POSE_NAMES = {"de_pie_1", "de_pie_2", "correr_1", "correr_2", "correr_3", "correr_4", "preparar_1", "preparar_2", "disparo",
        "salto_subir", "salto_caer", "barrida_1", "barrida_2", "pared", "gancho", "estirar"};
    private static float[][] poseArrays() { return new float[][]{IDLE_A, IDLE_B, RUN_F[0], RUN_F[1], RUN_F[2], RUN_F[3], MID_F, MID2_F, STANCE_F, UP_F, DOWN_F, SLIDE_A, SLIDE_B, WALL_F, HOOK_F, STRETCH_F}; }
    private static final float[][] POSE_DEFAULTS; static { float[][] a = poseArrays(); POSE_DEFAULTS = new float[a.length][]; for (int i = 0; i < a.length; i++) POSE_DEFAULTS[i] = a[i].clone(); }
    /** Los 10 números de una pose (copia), o null si no existe. */
    public static float[] poseValues(String n) { for (int i = 0; i < POSE_NAMES.length; i++) if (POSE_NAMES[i].equals(n)) return poseArrays()[i].clone(); return null; }
    /** Cambia una pose; devuelve false si el nombre no existe o no son 10 números. */
    public static boolean setPose(String n, float[] f) {
        if (f == null || f.length != 10) return false;
        for (int i = 0; i < POSE_NAMES.length; i++) if (POSE_NAMES[i].equals(n)) { System.arraycopy(f, 0, poseArrays()[i], 0, 10); return true; }
        return false;
    }
    /** Vuelve todas las poses a las de siempre. */
    public static void resetPoses() { float[][] a = poseArrays(); for (int i = 0; i < a.length; i++) System.arraycopy(POSE_DEFAULTS[i], 0, a[i], 0, 10); ADJ.clear(); }
    private static float ground(Terrain t, int x, int y) {
        for (int k = -11; k < 13; k++) if (t.solid(x, y + k)) return k;
        return 0;
    }
    private static void pose(View v, float[] f) { v.fx = f[0]; v.fy = f[1]; v.bx = f[2]; v.by = f[3]; v.a1 = f[4]; v.a2 = f[5]; v.b1 = f[6]; v.b2 = f[7]; v.pel = f[8]; v.lean = f[9]; v.adj = ADJ.get(f); }
    /**
     * Articulaciones que se pueden mover y girar libremente en cada pose (personaje.txt: "ajuste POSE ARTICULACIÓN dx dy giro").
     * dx, dy en unidades del juego; giro en grados. Lo que cuelga de una articulación la sigue.
     */
    public static final String[] JOINTS = {"torso", "cabeza", "pecho", "abdomen", "pelvis", "brazo_cercano", "codo_cercano", "mano_cercana",
        "brazo_lejano", "codo_lejano", "mano_lejana", "muslo_cercano", "rodilla_cercana", "pie_cercano", "muslo_lejano", "rodilla_lejana", "pie_lejano"};
    private static final java.util.IdentityHashMap<float[], float[]> ADJ = new java.util.IdentityHashMap<>();
    public static boolean setAdjust(String pose, String joint, float dx, float dy, float rot) {
        int j = java.util.Arrays.asList(JOINTS).indexOf(joint); float[] f = null;
        for (int i = 0; i < POSE_NAMES.length; i++) if (POSE_NAMES[i].equals(pose)) f = poseArrays()[i];
        if (j < 0 || f == null) return false;
        float[] a = ADJ.computeIfAbsent(f, k -> new float[JOINTS.length * 3]); a[j * 3] = dx; a[j * 3 + 1] = dy; a[j * 3 + 2] = rot; return true;
    }
    private static float aj(float[] a, int j, int k) { return a == null ? 0 : a[j * 3 + k]; }
    /** Mueve y gira una pieza dentro de un marco girado en "frame" radianes: el desplazamiento viene en coordenadas de la pose. */
    private static void local(Gfx g, float[] a, int j, float pxl, float pyl, float frame) {
        if (a == null) return; float dx = a[j * 3], dy = a[j * 3 + 1], r = a[j * 3 + 2]; if (dx == 0 && dy == 0 && r == 0) return;
        float c = (float) Math.cos(frame), s = (float) Math.sin(frame);
        g.translate(pxl + dx * c + dy * s, pyl - dx * s + dy * c); g.rotate((float) Math.toRadians(r)); g.translate(-pxl, -pyl);
    }
    /** Avanza la animación. El cuerpo se mueve a 60, pero el dibujo cambia por cuadros, como un sprite. */
    public static void update(View v, Robot r, World g) {
        float sp = Math.abs(r.vx); boolean run = r.grounded && sp > .3f && !r.sliding() && r.rope < 2;
        if (run) v.phase = (v.phase + sp) % (STRIDE * 4);
        int st = r.knockT > 0 || r.finalT > 0 ? 2 : r.thrownT > 0 ? 3 : r.flyT > 0 || r.rollT > 9 && !r.grounded ? 7 : r.rollT > 0 && !r.grounded ? 8 : r.sliding() ? 4 : r.rope >= 2 ? 5 : r.wallDir != 0 ? 6 : !r.grounded ? (r.vy < 1 ? 2 : 3) : run ? 1 : 0;
        boolean act = r.windT > 0 || r.fireT > 0;
        if (act) st = st == 0 ? (r.windT > 3 ? 20 : r.windT > 0 ? 22 : 21) : st + 10;
        if (st % 10 == 4) st = r.slideT > 14 ? 4 : 9;
        v.clock++;
        if (st != v.state || v.clock % HOLD == 0) {
            v.state = st;
            switch (st >= 20 ? st : st % 10) {
                case 20: pose(v, MID_F); break;
                case 22: pose(v, MID2_F); break;
                case 21: pose(v, STANCE_F); break;
                case 4: pose(v, SLIDE_A); break;
                case 9: pose(v, SLIDE_B); break;
                case 8: pose(v, STRETCH_F); break;
                case 6: pose(v, WALL_F); break;
                case 5: {
                    pose(v, HOOK_F);
                    v.a1 = v.a2 = (float) Math.toDegrees(Math.atan2(r.ry - (r.py - 33), (r.rx - r.px) * r.facing));
                    break; }
                case 2: pose(v, UP_F); break;
                case 3: pose(v, DOWN_F); break;
                case 1: pose(v, RUN_F[(int) (v.phase / STRIDE) & 3]); break;
                default: pose(v, v.clock / 25 % 2 == 0 ? IDLE_A : IDLE_B);
            }
            if (st > 9 && st < 20 && !r.sliding() && r.rope < 2) { v.a1 = 0; v.a2 = 0; if (!r.grounded) { v.b1 = 105; v.b2 = 95; } }
            v.open = act && st != 20 && st != 22 && !r.sliding();
            v.ball = st % 10 == 7;
            v.gFront = r.grounded ? ground(g.t, r.px + (int) (v.fx * r.facing), r.py) : 0;
            v.gBack = r.grounded ? ground(g.t, r.px + (int) (v.bx * r.facing), r.py) : 0;
        }
        if (v.flash > 0) v.flash--;
        if (r.hurtT > 8) v.flash = 3;
        if (v.assemble > 0) v.assemble--;
        if (v.labelT > 0) v.labelT--;
        if (v.shotT > 0) v.shotT--;
    }
    private static void bone(Gfx g, float x, float y, float deg) { g.save(); g.translate(x, y); g.rotate((float) Math.toRadians(deg)); }
    private static void stick(Gfx g, float len, float w) { g.rrect(0, -w, len, w * 2, w, INK, 0, 0); }
    private static void ball(Gfx g, float x, float r) { g.circle(x, 0, r, INK, 0, 0); }
    private static void limb(Gfx g, float[] q, int c) { g.poly(q, c, INK, SW); }
    private static void hand(Gfx g, boolean open) {
        limb(g, open ? OPEN : HAND, INK);
        if (!open) for (int i = 0; i < 3; i++) g.rrect(2.6f, -2.2f + i * 1.5f, 2.6f, 1.2f, .5f, WHITE, INK, SW * .5f); // dedos
        else { g.rrect(4, -3.4f, 2.6f, 1.2f, .5f, WHITE, INK, SW * .5f); g.rrect(4.6f, -.6f, 2.6f, 1.2f, .5f, WHITE, INK, SW * .5f); }
    }
    /** Dibuja una pieza suelta, centrada, para los fragmentos que salen volando. */
    public static void piece(Gfx g, int slot, int c) {
        switch (slot) {
            case Robot.HELMET: g.translate(0, 7.8f); part(g, "cabeza", c, false); break;
            case Robot.CHEST: g.translate(0, -5); part(g, "pecho", c, false); break;
            case Robot.BELLY: g.translate(0, -10); part(g, "abdomen", c, false); break;
            case Robot.HIP: g.translate(0, 2); part(g, "pelvis", c, false); break;
            case Robot.SH_F: case Robot.SH_B: shoulder(g, 0, 0, 3.4f, c); break;
            case Robot.BR_F: case Robot.BR_B: g.translate(-4, 0); part(g, "guantelete", c, false); break;
            case Robot.TH_F: case Robot.TH_B: g.translate(-5, 0); part(g, "muslo", c, false); break;
            default: g.translate(-5, 0); part(g, "canilla", c, false);
        }
    }
    /** Hueso suelto para el momento en que el robot se desarma. */
    public static void bonePiece(Gfx g, int kind) {
        switch (kind) {
            case 0: stick(g, 10, 1.4f); ball(g, 10, 1.8f); break;
            case 1: g.translate(-3, 0); stick(g, 6.5f, 1.1f); ball(g, 0, 1.6f); ball(g, 6.5f, 1.6f); break;
            case 2: g.poly(TORSO, INK, 0, 0); break;
            case 3: part(g, "bota", 0xFF5E5650, false); break;
            default: part(g, "mano", 0xFF5E5650, false);
        }
    }
    /** Si es verdadero, se dibuja todo (incluido el cráneo bajo el casco) para exportar la plantilla. */
    public static boolean exportAll;
    private static void arm(Gfx g, float sx, float sy, float d1, float d2, boolean bracer, boolean open, boolean glow, String side, int c, float[] J, int jb) {
        float ex = sx + (float) Math.cos(Math.toRadians(d1)) * UA + aj(J, jb + 1, 0), ey = sy + (float) Math.sin(Math.toRadians(d1)) * UA + aj(J, jb + 1, 1);
        d2 += aj(J, jb + 1, 2);
        g.layer("hueso_brazo_" + side); bone(g, sx, sy, d1); part(g, "hueso_brazo", c, false); g.restore();
        bone(g, ex, ey, d2); part(g, "hueso_antebrazo", c, false); g.layer("mano_" + side.replace("no", "na"));
        g.save(); g.translate(FA, 0); local(g, J, jb + 2, 0, 0, (float) Math.toRadians(d2)); part(g, open ? "mano_abierta" : "mano", c, false); g.restore();
        if (bracer) { g.layer("guantelete_" + side); part(g, "guantelete", c, glow); }
        g.restore(); g.endLayer();
    }
    private static void leg(Gfx g, float hx, float hy, float ax, float ay, boolean th, boolean sn, int c, String side, float[] J, int jb) {
        hx += aj(J, jb, 0); hy += aj(J, jb, 1); ax += aj(J, jb, 0); ay += aj(J, jb, 1); // mover el muslo mueve toda la pierna
        float dx = ax - hx, dy = ay - hy, d = (float) Math.hypot(dx, dy), max = TH + SH - .1f;
        if (d > max) { dx *= max / d; dy *= max / d; d = max; ax = hx + dx; ay = hy + dy; }
        float a = (d * d + TH * TH - SH * SH) / (2 * d), h2 = TH * TH - a * a, h = h2 > 0 ? (float) Math.sqrt(h2) : 0;
        float kx = hx + dx / d * a + dy / d * h, ky = hy + dy / d * a - dx / d * h;
        if (kx < hx + dx / d * a) { kx = hx + dx / d * a - dy / d * h; ky = hy + dy / d * a + dx / d * h; }
        float t = (float) Math.toDegrees(Math.atan2(ky - hy, kx - hx)), s = (float) Math.toDegrees(Math.atan2(ay - ky, ax - kx)), foot = 0;
        if (J != null) { // giros y movimientos libres: cadera → rodilla → pie
            float tr = aj(J, jb, 2); t += tr; s += tr;
            kx = hx + (float) Math.cos(Math.toRadians(t)) * TH + aj(J, jb + 1, 0); ky = hy + (float) Math.sin(Math.toRadians(t)) * TH + aj(J, jb + 1, 1);
            s += aj(J, jb + 1, 2);
            ax = kx + (float) Math.cos(Math.toRadians(s)) * SH + aj(J, jb + 2, 0); ay = ky + (float) Math.sin(Math.toRadians(s)) * SH + aj(J, jb + 2, 1);
            foot = aj(J, jb + 2, 2) + tr + aj(J, jb + 1, 2); // el pie sigue los giros del muslo y la rodilla
        }
        g.layer("bota_" + side); bone(g, ax, ay, (ay < -6.5f ? Math.max(-10, Math.min(55, (s - 90) * -.9f + 28)) : 0) + foot); part(g, "bota", c, false); g.restore();
        g.layer("hueso_canilla_" + side); bone(g, kx, ky, s); part(g, "hueso_canilla", c, false); if (sn) { g.layer("canilla_" + side); part(g, "canilla", c, false); } g.restore();
        g.layer("hueso_muslo_" + side.replace("na", "no")); bone(g, hx, hy, t); part(g, "hueso_muslo", c, false); if (th) { g.layer("muslo_" + side.replace("na", "no")); part(g, "muslo", c, false); } g.restore();
        g.layer("rodilla_" + side); bone(g, kx, ky, s); part(g, "rodilla", c, false); g.restore(); g.endLayer();
    }
    public static void draw(Gfx g, View v, Robot r, int color) {
        if (r.invuln > 0 && r.invuln < 80 && r.invuln / 4 % 2 == 0) return;
        boolean shock = r.zapT > 0 || r.voltT > 0; float jx = 0, jy = 0;
        if (shock) { int q = v.clock * 7919 + r.id * 131; jx = ((q >>> 3) % 5 - 2) * .9f; jy = ((q >>> 7) % 3 - 1) * .7f; } // electrocutado o cargando el VOLT RUSH: vibra
        g.save(); g.translate(r.px + jx, r.py + jy);
        if (r.thrownT > 0) { g.translate(0, -24); g.rotate(-r.facing * (v.clock / 3) * .785f); g.translate(0, 24); } // va girando por el aire
        g.scale(r.facing, 1);
        float ch = r.chargeLevel(); int col = v.flash > 0 ? 0xFFFFD040 : color;
        if (ch > 0) { boolean full = ch >= 1; int rate = full ? 4 : ch > .5f ? 6 : 10; if (v.clock / rate % 2 == 0) col = full ? 0xFFFFF27A : mix(color); }
        drawPose(g, v, r.armor, col, r.py);
        g.restore();
        if (shock) zapArcs(g, v, r);
        if (r.stunT > 0 && r.zapT == 0) for (int k = 0; k < 3; k++) { // estrellas de aturdido (pisotón); lo eléctrico deja ELECTROCUTADO
            double a = (v.clock / 4) * .5 + k * 2.09; int x = Math.round(r.px + (float) Math.cos(a) * 9), y = Math.round(r.py - 57 + (float) Math.sin(a) * 2.5f);
            g.rect(x - 1, y, 3, 1, 0xFFFFE23A); g.rect(x, y - 1, 1, 3, 0xFFFFE23A);
        }
        if (ch > 0) { // carga: chispas que aparecen y desaparecen alrededor del cuerpo, como el Mega Buster
            boolean full = ch >= 1; int n = full ? 9 : 2 + (int) (ch * 5), f = v.clock / 2;
            for (int i = 0; i < n; i++) {
                int h = (f * 73 + i * 151 + r.id * 977) * 2654435 >>> 7; float a = (h & 1023) / 1023f * 6.283f, d = 13 + (h >> 10 & 15);
                int x = Math.round(r.px + (float) Math.cos(a) * d), y = Math.round(r.py - 26 + (float) Math.sin(a) * d * 1.15f), sz = (h >> 14 & 3) == 0 ? 2 : 1;
                int spark = full ? ((h >> 16 & 1) == 0 ? 0xFFFFFFFF : 0xFF7FE3FF) : ((h >> 16 & 1) == 0 ? 0xFFFFE23A : 0xFFFFF7B0);
                g.additive(true); g.glow(x + sz / 2f, y + sz / 2f, sz * 3, spark & 0xFFFFFF | 0xAA000000); g.additive(false); g.rect(x, y, sz, sz, spark);
                if (full && sz == 2) { g.rect(x - 1, y, 1, 1, spark); g.rect(x + 2, y + 1, 1, 1, spark); }
            }
        }
        if (!r.aiming && r.rope == 0 && Math.abs(r.aim) > 3) { // mira libre fuera del frente: dos puntitos indican hacia dónde salen los disparos
            float a = (float) Math.toRadians(r.aim), cx = r.px + r.facing * 6, cy = r.py - 33;
            for (int i = 3; i <= 4; i++) g.rect(Math.round(cx + (float) Math.cos(a) * r.facing * i * 8), Math.round(cy - (float) Math.sin(a) * i * 8), 2, 2, color);
        }
        if (r.aiming && r.rope == 0) { // mira: hacia ahí salen las armas (y el gancho)
            float a = (float) Math.toRadians(r.aim), cx = r.px + r.facing * 6, cy = r.py - 40;
            for (int i = 1; i <= 4; i++) g.rect(Math.round(cx + (float) Math.cos(a) * r.facing * i * 8), Math.round(cy - (float) Math.sin(a) * i * 8), 1, 1, INK);
            int x = Math.round(cx + (float) Math.cos(a) * r.facing * 44), y = Math.round(cy - (float) Math.sin(a) * 44);
            g.rect(x - 3, y, 2, 1, color); g.rect(x + 2, y, 2, 1, color); g.rect(x, y - 3, 1, 2, color); g.rect(x, y + 2, 1, 2, color);
            g.rect(x - 4, y - 1, 1, 3, INK); g.rect(x + 4, y - 1, 1, 3, INK); g.rect(x - 1, y - 4, 3, 1, INK); g.rect(x - 1, y + 4, 3, 1, INK);
        }
    }
    public static int mixLight(int c) { return 0xFF000000 | Math.min(255, (c >> 16 & 255) + 70) << 16 | Math.min(255, (c >> 8 & 255) + 70) << 8 | Math.min(255, (c & 255) + 70); }
    public static int mixDark(int c) { return 0xFF000000 | (c >> 16 & 255) * 3 / 5 << 16 | (c >> 8 & 255) * 3 / 5 << 8 | (c & 255) * 3 / 5; }
    private static int mix(int c) { return 0xFF000000 | ((c >> 16 & 255) + 255) / 2 << 16 | ((c >> 8 & 255) + 255) / 2 << 8 | ((c & 255) + 255) / 2; }
    /** El dibujo en sí, en coordenadas locales mirando a la derecha. */
    public static void drawPose(Gfx g, View v, int ar, int c, int unused) {
        if (v.ball) { drawBall(g, v, ar, c); return; }
        float e = (v.assemble / HOLD * HOLD) / 30f; e *= e;
        boolean on = e < .1f, glow = v.shotT > 6;
        float[] J = v.adj;
        float px = 0, py = v.pel, lr = (float) Math.toRadians(v.lean);
        // el ajuste del torso mueve y gira todo lo de arriba (brazos incluidos), no la pelvis ni las piernas
        float ux = px + aj(J, 0, 0), uy = py + aj(J, 0, 1), ulr = lr + (float) Math.toRadians(aj(J, 0, 2)), sn = (float) Math.sin(ulr), cs = (float) Math.cos(ulr);
        float cx = ux + sn * SHOULDER, cy = uy - cs * SHOULDER, sp = e * 16;
        float ffx = cx + cs * 4.6f + aj(J, 8, 0), ffy = cy + sn * 4.6f + 1 + aj(J, 8, 1), nx = cx - cs * 4.6f + aj(J, 5, 0), ny = cy - sn * 4.6f + 1 + aj(J, 5, 1);
        float tRot = aj(J, 0, 2); // girar el torso o el hombro gira el brazo entero (el antebrazo y la mano lo siguen)
        arm(g, ffx, ffy, v.b1 + tRot + aj(J, 8, 2), v.b2 + tRot + aj(J, 8, 2), (ar >> Robot.BR_F & 1) != 0 && on, false, false, "lejano", c, J, 8);
        if ((ar >> Robot.SH_F & 1) != 0) { g.layer("hombro_lejano"); shoulder(g, ffx + sp * .8f, ffy, 3, c); g.endLayer(); }
        leg(g, px + 2, py + 1, v.fx, v.fy - 1 + v.gFront, (ar >> Robot.TH_F & 1) != 0 && on, (ar >> Robot.SN_F & 1) != 0 && on, c, "lejana", J, 14);
        g.save(); g.translate(ux, uy); g.rotate(ulr); g.translate(0, -TORSO_LEN);
        g.layer("hueso_torso"); part(g, "torso", c, false); // columna, pelvis y cuello inclinado
        if ((ar >> Robot.BELLY & 1) != 0) { g.layer("abdomen"); g.save(); g.translate(0, sp * .3f); local(g, J, 3, 0, 9.7f, ulr); part(g, "abdomen", c, false); g.restore(); }
        boolean lit = v.shotT > 6; // el destello aclara el cuerpo en los primeros cuadros
        if ((ar >> Robot.CHEST & 1) != 0) { g.layer("pecho"); g.save(); g.translate(0, -sp * .3f); local(g, J, 2, 0, 4.8f, ulr); part(g, "pecho", c, lit); g.restore(); }
        if ((ar >> Robot.HELMET & 1) == 0 || exportAll) { g.layer("craneo"); g.save(); local(g, J, 1, 0, 0, ulr); part(g, "craneo", c, false); g.restore(); }
        if ((ar >> Robot.HELMET & 1) != 0) { g.layer("cabeza"); g.save(); g.translate(0, -sp); local(g, J, 1, 0, 0, ulr); g.rotate(-lr * .8f); part(g, "cabeza", c, lit); g.restore(); }
        g.endLayer(); g.restore();
        leg(g, px - 2, py + 1, v.bx, v.by + v.gBack, (ar >> Robot.TH_B & 1) != 0 && on, (ar >> Robot.SN_B & 1) != 0 && on, c, "cercana", J, 11);
        if ((ar >> Robot.HIP & 1) != 0) { g.layer("pelvis"); g.save(); g.translate(px, py); g.rotate(lr); g.translate(0, sp * .5f); local(g, J, 4, 0, -1, lr); part(g, "pelvis", c, false); g.restore(); g.endLayer(); }
        arm(g, nx, ny, v.a1 + tRot + aj(J, 5, 2), v.a2 + tRot + aj(J, 5, 2), (ar >> Robot.BR_B & 1) != 0 && on, v.open, glow, "cercano", c, J, 5);
        if ((ar >> Robot.SH_B & 1) != 0) { g.layer("hombro_cercano"); shoulder(g, nx - sp * .8f, ny, 3.6f, c); g.endLayer(); }
        if (exportAll && v.open) { float d = UA + FA + 5; g.layer("punto_disparo"); g.circle(nx + (float) Math.cos(Math.toRadians(v.a1)) * d, ny + (float) Math.sin(Math.toRadians(v.a1)) * d, 1.2f, 0xFF00E5FF, 0, 0); g.endLayer(); }
        if (v.shotT > 0 && v.open) { float d = UA + FA + 7; muzzle(g, nx + (float) Math.cos(Math.toRadians(v.a1)) * d, ny + (float) Math.sin(Math.toRadians(v.a1)) * d, 2 - (v.shotT - 1) / 4); }
    }
    /** ELECTROCUTADO: rayos que recorren el cuerpo (cambian cada 2 cuadros), amarillos con el centro blanco. */
    static void zapArcs(Gfx g, View v, Robot r) {
        int f = v.clock / 2, n = r.voltT > 0 ? 4 : 3;
        for (int k = 0; k < n; k++) { int h = (f * 73 + k * 151 + r.id * 977) * 2654435 >>> 5;
            float x = r.px - 10 + (h & 15) * 1.3f, y = r.py - 52 + (h >> 4 & 7) * 2; int seg = 5; float[] p = new float[(seg + 1) * 2]; p[0] = x; p[1] = y;
            for (int i = 1; i <= seg; i++) { int q = h >>> (i * 3) ^ i * 2971; x += ((q & 7) - 3.5f) * 2.4f; y += 6 + (q >> 3 & 3) * 2.5f; x = Math.max(r.px - 13, Math.min(r.px + 13, x)); p[2 * i] = x; p[2 * i + 1] = Math.min(r.py - 2, y); }
            for (int i = 0; i < seg; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xEEFFE23A, 2.2f);
            for (int i = 0; i < seg; i++) g.line(p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3], 0xFFFFFFFF, .8f); }
    }
    /** Doble salto: se enrolla como un chanchito de tierra, con el caparazón del color del traje. */
    private static void drawBall(Gfx g, View v, int ar, int c) {
        boolean shell = (ar >> Robot.CHEST & 1) != 0;
        g.save(); g.translate(0, -16); g.rotate((v.clock / HOLD) * 1.2f);
        g.layer("pecho"); part(g, "bola", shell ? c : INK, false);
        if ((ar >> Robot.HELMET & 1) != 0) { g.layer("cabeza"); g.save(); g.translate(6.2f, -7); part(g, "bola_cabeza", c, false); g.restore(); }
        g.layer("hombro_cercano"); shoulder(g, -5.4f, 8, 4.2f, c);
        g.endLayer(); g.restore();
    }
    static final float[] FLAME = {0,-2.5f, 5,-4.5f, 7,-2, 11,-3.5f, 10,-1, 17,0, 10,1.2f, 11,3.4f, 6,2, 3,4, 0,2.5f};
    /** Destello de luz frente a la mano: fogonazo, luz estirada y llama naranja que se apaga. */
    private static void muzzle(Gfx g, float x, float y, int frame) {
        g.save(); g.translate(x, y); g.additive(true);
        if (frame <= 0) { g.glow(3, 0, 13, 0xEEFFF2A0); g.glow(3, 0, 5, 0xFFFFFFFF); }
        else if (frame == 1) { g.save(); g.translate(8, 0); g.scale(2.6f, 1); g.glow(0, 0, 6, 0xEEFFF06A); g.glow(0, 0, 2.6f, 0xFFFFFFFF); g.restore(); }
        else { g.glow(6, 0, 8, 0xCCFF9A1A); g.poly(FLAME, 0xCCFFB31A, 0, 0); }
        g.additive(false); g.restore();
    }
    /** Cuadros de la plantilla: nombre de archivo y pose. */
    public static final String[] FRAMES = {"de_pie_1", "de_pie_2", "correr_1", "correr_2", "correr_3", "correr_4", "preparar_1", "preparar_2", "disparo",
        "salto_subir", "salto_caer", "salto_disparo", "doble_salto", "estirar", "barrida_1", "barrida_2", "pared", "gancho", "lanzado"};
    public static View frame(String n) {
        View v = new View();
        switch (n) {
            case "de_pie_1": pose(v, IDLE_A); break; case "de_pie_2": pose(v, IDLE_B); break;
            case "correr_1": pose(v, RUN_F[0]); break; case "correr_2": pose(v, RUN_F[1]); break; case "correr_3": pose(v, RUN_F[2]); break; case "correr_4": pose(v, RUN_F[3]); break;
            case "preparar_1": pose(v, MID_F); break; case "preparar_2": pose(v, MID2_F); break;
            case "disparo": pose(v, STANCE_F); v.open = true; break;
            case "salto_subir": pose(v, UP_F); break; case "salto_caer": case "lanzado": pose(v, DOWN_F); break;
            case "salto_disparo": pose(v, UP_F); v.a1 = 0; v.a2 = 0; v.b1 = 105; v.b2 = 95; v.open = true; break;
            case "doble_salto": v.ball = true; break; case "estirar": pose(v, STRETCH_F); break;
            case "barrida_1": pose(v, SLIDE_A); break; case "barrida_2": pose(v, SLIDE_B); break;
            case "pared": pose(v, WALL_F); break; case "gancho": pose(v, HOOK_F); break;
            default: throw new IllegalArgumentException(n);
        }
        return v;
    }
    /** Pose de carrera n (0-3), para la portada. */
    public static void runPose(View v, int n) { pose(v, RUN_F[n & 3]); v.open = false; }
    public static View poster() { View v = new View(); pose(v, STANCE_F); v.open = true; return v; }
    public static void assemble(View v) { v.assemble = 30; }
}
