package com.wap.core;
import java.util.ArrayList;
/** Estado completo de una partida. Avanza con step(entradas) a 60 ticks por segundo, sin leer el reloj ni el dispositivo. */
public final class World {
    /** Versión de las reglas: dos teléfonos solo juegan en línea si coincide. */
    public static final int RULES = 56;
    /** Versión de reglas para jugar en línea: incluye las armas de armas.txt, así ambos teléfonos deben tener las mismas. */
    public static int rules() { return Wpn.signature == 0 ? RULES : RULES ^ Wpn.signature & 0x7FFFFF00; }
    public final Terrain t; public final Rng rng;
    /** Base en juego (modo BASES); null en las batallas. */
    public BaseRun run; public int tick, bonusT = 400;
    public final Robot[] robots;
    /** Equipo ganador al terminar (-1 si nadie). winner es un robot de ese equipo. */
    public int winnerTeam = -1;
    public final ArrayList<Shot> shots = new ArrayList<>(); public final ArrayList<Bonus> bonus = new ArrayList<>(); public final ArrayList<Prop> props = new ArrayList<>();
    /** GROUND BENDER: pilares de tierra (choca como pieza KINETIC; el Renderer los dibuja). */
    public final ArrayList<Pillar> pillars = new ArrayList<>();
    public static final class Pillar {
        public final int x, w, maxH, base, owner, kind, dir; public int h, wait, life = PILLAR_LIFE, solid, color; final float dmg, knock; // color: el de la plataforma (ROCK PILAR); 0 = tierra de siempre
        /** Forma del pilar, w × maxH; la fila 0 es la punta. Al subir se ve la parte de arriba (h filas). Los disparos la van rompiendo como tierra. */
        public final boolean[] m;
        Pillar(int x, int base, int w, int maxH, int wait, int owner, float dmg, float knock, int dir, int kind) {
            this.x = x; this.base = base; this.w = w; this.maxH = maxH; this.wait = wait; this.owner = owner; this.dmg = dmg; this.knock = knock; this.dir = dir; this.kind = kind;
            m = new boolean[w * maxH]; int seed = kind * 131 + 7;
            for (int r = 0; r < maxH; r++) {
                float t = r / (float) (maxH - 1), l, rr; // t: 0 en la punta, 1 en el suelo
                if (kind == 0) { float hw = w * .5f * (.5f + .5f * Math.min(1, t * 2.4f)); l = w * .5f - hw; rr = w * .5f + hw; } // roca chica, ancha y quebrada
                else if (kind == 1) { l = 1 + (1 - t) * w * .42f; rr = w - 1 - (1 - t) * w * .08f; } // roca inclinada
                else { float c = w * .5f + (float) StrictMath.sin(t * 3.6f + .6f) * w * .16f, hw = w * (.16f + .34f * (float) StrictMath.pow(t, .7)); l = c - hw; rr = c + hw; } // aguja alta y ondulada
                float jl = (jag(seed, r / 5) - .5f) * 2.4f, jr = (jag(seed + 9, r / 5) - .5f) * 2.4f;
                if (r < 5) { float k = (5 - r) * (kind == 2 ? 1.1f : 1.6f); if (jag(seed + 3, r) > .5f) l += k; else rr -= k; } // punta rota, dispareja
                for (int c = 0; c < w; c++) if (c >= l + jl && c < rr + jr) { m[r * w + (dir < 0 ? w - 1 - c : c)] = true; solid++; }
            }
        }
        public int top() { return base - h; }
        public boolean at(int px, int py) { int c = px - x, r = py - (base - h); return c >= 0 && c < w && r >= 0 && r < h && m[r * w + c]; }
        /** Primer píxel de tierra de la columna px (o -1). */
        public int surface(int px) { for (int py = base - h; py < base; py++) if (at(px, py)) return py; return -1; }
        public static float jag(int a, int b) { int q = a * 73856093 ^ b * 19349663; q ^= q >>> 13; q *= 0x5bd1e995; q ^= q >>> 15; return (q & 0xFFFF) / 65535f; }
    }
    public static final int PILLAR_LIFE = 420, PILLAR_RISE = 4;
    public final ArrayList<Fx> fx = new ArrayList<>(); public Fx lastFx;
    public boolean finished; public int winner = -1;

    /** Altura del agua (-1: sin agua). Bajo el agua se cae más lento y se corre más despacio. */
    public int water = -1;
    /** Vida máxima de todos los personajes (para probar el equilibrio). Se llama antes del primer paso. */
    /** Modo desarrollador (solo fuera de línea): personaje invencible y personaje con balas infinitas (-1 nadie). */
    public int godId = -1, ammoId = -1; public static final int EVERYONE = -2; // EVERYONE: en línea, las opciones del anfitrión valen para los dos
    /** Modo desarrollador: velocidad de los personajes y de las armas (1 = normal). Se avanza de a pasos enteros. */
    public float robotRate = 1, shotRate = 1; float rAcc, sAcc;
    /** Premios: cuántos puede haber a la vez y cuáles salen (bits: 1 cápsulas, 2 vida extra, 4 caja de arma). */
    public int bonusMax = 4, bonusKinds = 7;
    public void setMaxHp(int v) { v = Math.max(25, Math.min(1000, v)); for (Robot r : robots) { r.maxHp = v; r.hp = v; } }
    public World(int seed, int lives, Wpn[] a, Wpn[] b) { this(seed, lives, a, b, null); }
    /** Partida en un nivel guardado (o aleatorio si level es null). */
    public World(int seed, int lives, Wpn[] a, Wpn[] b, Level level) { this(seed, lives, new Wpn[][]{a, b}, new int[]{0, 1}, level); }
    /**
     * BASES: solo (online = false: el jugador 0 y un rival que no juega) o en línea (el jugador 2 juega la base
     * reflejada y se encuentran en la sala del jefe). Sin premios al azar: solo los que se pusieron en el editor.
     */
    public World(int seed, int lives, Wpn[][] loads, Base base, boolean online) {
        rng = new Rng(seed); run = new BaseRun(base, online); t = base.build(online, run); run.world = this; run.startLives = lives;
        robots = new Robot[2];
        for (int i = 0; i < 2; i++) { robots[i] = new Robot(i, lives); robots[i].team = i; System.arraycopy(loads[i], 0, robots[i].loadout, 0, Robot.SLOTS); robots[i].px = -9999; }
        for (int[] q : t.props) props.add(new Prop(q));
        robots[0].spawnAt(this);
        if (online) robots[1].spawnAt(this); else { robots[1].lives = -1; robots[1].deadT = Integer.MAX_VALUE; robots[1].py = -9999; }
        robots[0].facing = 1; robots[1].facing = -1;
        woodDmg = new int[t.FW * t.FH]; bonusMax = 0;
        for (float[] p : run.prizes) { Bonus b = new Bonus(); b.kind = (int) p[0]; b.x = p[1]; b.y = p[2]; b.life = Integer.MAX_VALUE; bonus.add(b); }
    }
    /** Partida con varios robots (2 a 5). teams[i] es el equipo de cada uno. */
    public World(int seed, int lives, Wpn[][] loads, int[] teams, Level level) {
        t = new Terrain(); rng = new Rng(seed);
        if (level != null) { level.apply(t); water = level.water; } else t.generate(rng);
        int n = loads.length; robots = new Robot[n];
        for (int i = 0; i < n; i++) { robots[i] = new Robot(i, lives); robots[i].team = teams[i]; System.arraycopy(loads[i], 0, robots[i].loadout, 0, Robot.SLOTS); robots[i].px = -9999; }
        for (int[] q : t.props) props.add(new Prop(q));
        for (Robot r : robots) r.spawnAt(this);
        for (Robot r : robots) { Robot o = nearest(r, false); if (o != null) r.facing = o.px < r.px ? -1 : 1; }
        woodDmg = new int[t.FW * t.FH];
    }
    /** El robot vivo más cercano (enemigo si enemies). */
    public Robot nearest(Robot r, boolean enemies) {
        Robot best = null; float bd = 1e9f;
        for (Robot o : robots) { if (o == r || !o.alive() || o.px < -1000 || enemies && o.team == r.team) continue; float d = Math.abs(o.px - r.px) + Math.abs(o.py - r.py); if (d < bd) { bd = d; best = o; } }
        return best;
    }
    /** Termina cuando queda un solo equipo con vidas. */
    void checkEnd() {
        if (run != null) { run.checkEnd(this); return; }
        int team = -1; boolean many = false;
        for (Robot r : robots) if (r.lives >= 0) { if (team < 0) team = r.team; else if (r.team != team) many = true; }
        if (many) return;
        finished = true; winnerTeam = team; winner = -1;
        for (Robot r : robots) if (r.team == team) { winner = r.id; break; }
    }
    /** Editor: agrega un objeto ya puesto en el mapa. */
    public void addProp(int[] q) { if (q != null) props.add(new Prop(q)); }
    /** Editor: quita los objetos que toca un círculo. */
    public void removeProps(int cx, int cy, int r) {
        for (Prop p : props) if (!p.gone) {
            float nx = Math.max(p.x, Math.min(cx, p.x + p.w)), ny = Math.max(p.y, Math.min(cy, p.y + p.h));
            if ((nx - cx) * (nx - cx) + (ny - cy) * (ny - cy) <= r * r) { p.gone = true; t.erase(p.x, p.y, p.w, p.h); t.props.removeIf(q -> q[0] == p.x && q[1] == p.y); }
        }
        props.removeIf(p -> p.gone);
    }
    /** ¿Está bajo el agua ese punto? */
    public boolean wet(float y) { return water >= 0 && y > water; }
    public Fx fx(int type, float x, float y, float a, int who) {
        Fx f = new Fx(); f.type = type; f.x = x; f.y = y; f.a = a; f.who = who; if (fx.size() < 800) fx.add(f); lastFx = f; return f;
    }
    /** Busca un lugar libre lejos del rival. */
    /** Lugar libre lo más lejos posible del robot más cercano. */
    public int[] freeSpot(Robot self) {
        if (run != null && self != null) return run.spawnFor(this, self.id);
        int[] best = {300, 300}; float bd = -1;
        for (int n = 0; n < 60; n++) {
            int x = 40 + rng.i(t.W - 80), y = 40 + rng.i(t.H - 120);
            boolean ok = true;
            for (int a = -12; a <= 12 && ok; a += 6) for (int b = -60; b <= 0 && ok; b += 6) if (t.solid(x + a, y + b)) ok = false;
            if (!ok) continue;
            while (y < t.H - 20 && !t.solid(x, y) && !t.solid(x - 7, y) && !t.solid(x + 7, y)) y++;
            float d = 900;
            for (Robot o : robots) if (o != null && o != self && o.px > -1000 && o.lives >= 0) d = Math.min(d, (float) StrictMath.hypot(x - o.px, y - o.py));
            d += rng.r(0, 200);
            if (d > bd) { bd = d; best[0] = x; best[1] = y - 1; }
        }
        return best;
    }
    public Shot spawn(Wpn w, int owner, float x, float y, float vx, float vy) {
        if (shots.size() > 600) return null;
        Shot s = new Shot(); s.w = w; s.owner = owner; s.x = x; s.y = y; s.vx = vx; s.vy = vy; s.life = w.fuse; shots.add(s); return s;
    }
    public void explode(float x, float y, int r, float dmg, int dig, float knock, int owner) { explode(x, y, r, dmg, dig, knock, owner, 0); }
    /** style: 0 fuego, 1 celeste (Death Ray), 2 verde (Bouncy Laser). */
    /** Un disparo que toca un dron lo hace explotar (sus propios misiles no). Vale para todas las armas: cada una con el tamaño de su cuerpo. */
    void droneHits() {
        for (int i = 0; i < shots.size(); i++) {
            Shot d = shots.get(i); if (!d.w.drone || d.w.cursor || d.dead) continue;
            for (int j = 0; j < shots.size(); j++) {
                Shot o = shots.get(j); if (o == d || o.dead || o.wait > 0 || o.w.fan || o.w.cursor || o.iceT > 0 || o.owner == d.owner && (o.w == d.w.splinter || o.w.drone)) continue;
                if (d.w.breeze && (o.w.poison || o.w.aqua || o.w.geyser)) continue; // la brisa helada congela el agua (ver iceWater), no se deshace en ella
                if (touches(o, d.x, d.y)) {
                    if (o.w.drone) killDrone(o);
                    else if (!o.w.pillar && !o.w.hurricane && !o.w.tornado && !o.w.wave && !o.w.cloud && !o.w.poison && !o.w.hole && !o.w.geyser && !o.w.tesla && !o.w.sand && !o.w.vacuum && !o.w.iwall && !o.w.cube && !o.w.boomer) { if (o.w.radius > 0) o.explode(this); else o.dead = true; }
                    killDrone(d); break; }
            }
        }
    }
    /** ¿El cuerpo del disparo (o lo que creó: tornado, nube, chorro...) toca el punto (px, py)? */
    boolean touches(Shot o, float px, float py) {
        float dx = Math.abs(px - o.x), dy = py - o.y;
        if (o.w.hurricane) return dx < Shot.HURR_W / 2 && dy < 2 && dy > -o.hurrH();
        if (o.w.tornado) return dx < 18 && dy < 4 && dy > -44;
        if (o.w.cloud) return dx < Shot.CLOUD_W && dy > -16 && dy < 260;
        if (o.w.geyser) return o.bPhase == 2 ? dx < 14 && dy < 2 && dy > -Shot.GEY_H : dx < 8 && Math.abs(dy) < 8;
        if (o.w.poison) return dx * dx + dy * dy < Shot.POISON_R * Shot.POISON_R;
        if (o.w.wave) return dx < 30 && dy < 4 && dy > -50;
        if (o.w.boulder) return dx * dx + dy * dy < (Shot.BOULDER_R + 4) * (Shot.BOULDER_R + 4);
        if (o.w.snow || o.w.rock) return dx * dx + dy * dy < (8 * o.size + 4) * (8 * o.size + 4);
        if (o.w.sand) return dx < 34 && Math.abs(dy) < 26;
        if (o.w.hole) return dx * dx + dy * dy < 30 * 30;
        if (o.w.bubble) return dx * dx + dy * dy < (Shot.BUBBLE_R * .6f) * (Shot.BUBBLE_R * .6f);
        if (o.w.aqua) return dx * dx + dy * dy < 18 * 18;
        if (o.w.whirl) return o.bPhase == 1 ? dx * dx + dy * dy < (Shot.WHIRL_CORE + 8) * (Shot.WHIRL_CORE + 8) : dx < 9 && Math.abs(dy) < 9;
        if (o.w.airRing) return dx < Shot.AIR_R && Math.abs(dy) < Shot.AIR_R;
        if (o.w.seeker || o.w.breeze) return dx < 10 && Math.abs(dy) < 10;
        return dx < 7 && Math.abs(dy) < 7;
    }
    /** Destruye un dron (la lengua de fuego y el cuerpo de agua se deshacen; la X del ROCK PILAR no es un objeto: no se toca). */
    public void killDrone(Shot d) { if (d.dead || d.w.cursor) return; if (d.w.aqua || d.w.breeze) d.fade(this); else d.explode(this); }
    /** Golpe que no es un disparo (rayos, látigo, lazo, pilares...): si toca un dron, lo destruye. */
    public boolean hitDrone(float x, float y, float r, int by) {
        boolean any = false;
        for (int i = 0; i < shots.size(); i++) { Shot d = shots.get(i); if (d.w.drone && !d.w.cursor && !d.dead && Math.abs(d.x - x) < r && Math.abs(d.y - y) < r) { killDrone(d); any = true; } }
        return any;
    }
    boolean anyDrone() { for (Shot d : shots) if (d.w.drone && !d.w.cursor && !d.dead) return true; return false; }
    public void explode(float x, float y, int r, float dmg, int dig, float knock, int owner, int style) {
        for (int i = 0; i < shots.size(); i++) { Shot d = shots.get(i); if (d.w.drone && !d.w.cursor && !d.dead && StrictMath.hypot(d.x - x, d.y - y) < r + 6) killDrone(d); } // la explosión alcanza a los drones
        if (anyIce) meltIce(x, y, Math.max(r, dig), false); // las explosiones rompen el hielo
        if (dig > 0) t.carve((int) x, (int) y, dig);
        if (!pillars.isEmpty()) carvePillars((int) x, (int) y, Math.max(dig, r / 2));
        fx(Fx.EXPLODE, x, y, r, owner).b = style;
        if (!fogs.isEmpty()) igniteFogs(x, y, r * .8f, owner); // combo: las explosiones encienden la niebla
        blastWood(x, y, Math.max(r, dig), Math.max(dmg, 8));
        if (run != null && owner >= 0) run.blast(this, x, y, r, dmg);
        for (int i = 0; i < props.size(); i++) {
            Prop p = props.get(i); if (p.gone) continue;
            float nx = Math.max(p.x, Math.min(x, p.x + p.w)), ny = Math.max(p.y, Math.min(y, p.y + p.h)), d = (float) StrictMath.hypot(nx - x, ny - y);
            if (d < r) {
                float k = 1 - d / r, cx = p.x + p.w / 2f - x, cy = p.y + p.h / 2f - y, n = Math.max(1, (float) StrictMath.hypot(cx, cy));
                push(p, cx / n * knock * 3 * k, cy / n * knock * 3 * k - knock * k);
                hurt(p, dmg * (.4f + .6f * k));
            }
        }
        float reach = r + 14;
        for (Robot o : robots) if (o.alive()) {
            float dx = o.px - x, dy = o.py - 27 - y, d = (float) StrictMath.hypot(dx, dy);
            if (d < reach) {
                float f = 1 - d / reach, nd = Math.max(1, d);
                o.damage(this, dmg * (.35f + .65f * f), dx / nd * knock * (.4f + f), dy / nd * knock * (.4f + f) - knock * .35f, owner, x, y);
            }
        }
    }
    /** Daña el objeto en ese punto, si hay uno. */
    public boolean hitProp(float x, float y, float d) { return hitProp(x, y, d, 0, 0); }
    /** Daña el objeto en ese punto y lo empuja en la dirección del golpe (vx, vy). */
    // ---------- Madera: cada trozo aguanta WOOD_HP y al romperse sale en astillas de su color
    public static final int WOOD_HP = 22; public int[] woodDmg;
    // ---------- Fuego: robots quemados y madera que arde
    /** Madera ardiendo: {x, y, edad} sobre un píxel de madera. Quema su trozo de a poco y pasa a los vecinos; agua, hielo y viento la apagan. */
    public final ArrayList<int[]> fires = new ArrayList<>();
    /** Elemento del daño que se está aplicando (para los combos: eléctrico contra MOJADO, fuego contra congelado); -1 si no viene de un arma. */
    public int dmgElem = -1;
    /** MUD BALL: charcos de barro {x, y, edad, dueño}: quien los pisa (no quien los lanzó) camina lento y salta bajo. */
    public final ArrayList<int[]> muds = new ArrayList<>(); public static final int MUD_LIFE = 480, MUD_W = 34;
    public void mudAt(float x, float y, int owner) {
        int yy = (int) y; int n = 0; while (n < 120 && !t.solid((int) x, yy + 1)) { yy++; n++; } while (t.solid((int) x, yy) && yy > 2) yy--;
        muds.add(new int[]{(int) x, yy, 0, owner}); fx(Fx.MUD, x, yy, 0, owner);
    }
    void stepMuds() {
        for (int i = 0; i < muds.size(); i++) { int[] m = muds.get(i); if (++m[2] > MUD_LIFE) { muds.remove(i--); continue; }
            for (Robot r : robots) if (r.alive() && r.id != m[3] && r.grounded && Math.abs(r.px - m[0]) < MUD_W && Math.abs(r.py - 1 - m[1]) < 6) r.mudT = 3; }
    }
    /** TOXIC FOG: niebla morada {x, y, radio, edad, dueño}: tapa la vista 7 s y quita 5 por segundo a quien esté adentro (no a quien la lanzó). */
    public final ArrayList<int[]> fogs = new ArrayList<>(); public static final int FOG_LIFE = 420;
    /** {x, y, radio, edad, dueño, encendida (cuadros desde que la tocó el fuego, 0 = no), quién la encendió}. */
    public void fog(float x, float y, int r, int owner) { if (fogs.size() < 80) fogs.add(new int[]{(int) x, (int) y, r, 0, owner, 0, -1}); }
    /** Combo fuego + niebla: la niebla que toca el fuego se enciende y a los pocos cuadros explota; la explosión enciende la de al lado (reacción en cadena). */
    public void igniteFogs(float x, float y, float r, int by) {
        for (int[] f : fogs) if (f[5] == 0) { float d = f[2] + r; if ((f[0] - x) * (f[0] - x) + (f[1] - y) * (f[1] - y) < d * d) { f[5] = 1; f[6] = by; } }
    }
    public static final int FOG_FUSE = 6;
    void stepFogs() {
        for (int i = 0; i < fogs.size(); i++) if (++fogs.get(i)[3] > FOG_LIFE) fogs.remove(i--);
        for (Shot s : shots) if (!s.dead && s.wait == 0 && s.w.element == Wpn.E_FIRE && !s.w.whip) igniteFogs(s.x, s.y - (s.w.pillar ? s.tongueH() / 2 : 0), 4, s.owner);
        if (tick % 4 == 0) { for (int[] f : fires) igniteFogs(f[0], f[1], 4, -1); for (int[] l : lavas) igniteFogs(l[0], l[1] - 3, 4, l[3]); for (Robot r : robots) if (r.burnT > 0 && r.alive()) igniteFogs(r.px, r.py - r.h / 2f, 10, r.burnBy); }
        java.util.ArrayList<int[]> boom = null;
        for (int i = 0; i < fogs.size(); i++) { int[] f = fogs.get(i); if (f[5] > 0 && ++f[5] >= FOG_FUSE) { fogs.remove(i--); if (boom == null) boom = new java.util.ArrayList<>(); boom.add(f); } }
        if (boom != null) for (int[] f : boom) explode(f[0], f[1], Math.max(16, f[2] * 3 / 4), 8, 0, 1.6f, f[6], 0);
        if (tick % 60 != 0) return;
        for (Robot r : robots) { if (!r.alive()) continue; int by = -2; float cy = r.py - r.h / 2f;
            for (int[] f : fogs) if (f[4] != r.id && (r.px - f[0]) * (r.px - f[0]) + (cy - f[1]) * (cy - f[1]) < (f[2] + 8) * (f[2] + 8)) { by = f[4]; break; }
            if (by != -2) { float ovx = r.vx, ovy = r.vy; r.damage(this, 5, 0, 0, by, r.px, cy); r.vx = ovx; r.vy = ovy; } }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive) for (int[] q : fogs) if (Math.abs(f.x - q[0]) < q[2] + f.hw && Math.abs((f.y + f.top()) / 2f - q[1]) < q[2]) { run.hurtAt(this, f, 5); break; }
    }
    /** LAVA BUCKET: lava sobre el suelo {x, y, edad, dueño}: quema a quien la pisa (no a su dueño) y prende la madera; al enfriarse queda roca negra
     *  (en las bases, donde el terreno no cambia, solo se apaga). El agua y el hielo la enfrían de inmediato. */
    public final ArrayList<int[]> lavas = new ArrayList<>(); public static final int LAVA_LIFE = 300, LAVA_TICK = 15, LAVA_MAX = 400;
    public void lavaAt(float x, float y, int owner) {
        for (int i = Math.max(0, lavas.size() - 40); i < lavas.size(); i++) { int[] l = lavas.get(i); if (Math.abs(l[0] - x) < 2 && Math.abs(l[1] - y) < 2) return; }
        if (lavas.size() < LAVA_MAX) lavas.add(new int[]{(int) x, (int) y, 0, owner});
    }
    void stepLavas() {
        for (int i = 0; i < lavas.size(); i++) { int[] l = lavas.get(i); l[2]++;
            boolean cool = l[2] > LAVA_LIFE || wet(l[1]);
            if (!cool) for (Shot s : shots) if (!s.dead && s.wait == 0 && (s.w.element == Wpn.E_WATER || s.w.element == Wpn.E_ICE) && Math.abs(s.x - l[0]) < 14 && Math.abs(s.y - l[1]) < 16) { cool = true; break; }
            if (cool) { lavas.remove(i--); coolLava(l); continue; }
            if (l[2] % 20 == 0) igniteWood(l[0], l[1] + 2, 5); }
        if (tick % LAVA_TICK != 0) return;
        for (Robot r : robots) { if (!r.alive()) continue;
            for (int[] l : lavas) if (l[3] != r.id && Math.abs(r.px - l[0]) < Robot.HW + 4 && r.py > l[1] - 6 && r.py - r.h < l[1] + 2) { int pe = dmgElem; dmgElem = Wpn.E_FIRE; r.damage(this, 3, 0, -1.5f, l[3], r.px, r.py - 4); dmgElem = pe; burnChance(r, l[3], .3f); break; } }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive) for (int[] l : lavas) if (Math.abs(f.x - l[0]) < f.hw + 4 && f.y > l[1] - 6 && f.top() < l[1] + 2) { run.hurtAt(this, f, 3); break; }
    }
    /** La lava se enfría: un montoncito de roca negra (tierra oscura, se puede romper) sobre el suelo. */
    void coolLava(int[] l) {
        if ((l[0] + l[1]) % 4 == 0) fx(Fx.LAVA, l[0], l[1], 1, -1);
        if (t.locked) return;
        for (int dy = -3; dy <= 0; dy++) for (int dx = -2; dx <= 2; dx++) if (dx * dx + (dy + 1.5f) * (dy + 1.5f) <= 6.5f && t.at(l[0] + dx, l[1] + dy) == 0) { // costra pareja: los trozos seguidos forman una línea de roca
            float j = Pillar.jag(l[0] + dx, l[1] + dy); t.put(l[0] + dx, l[1] + dy, Terrain.EARTH, j < .45f ? 0xFF1C1A1B : j < .8f ? 0xFF2B2728 : j < .95f ? 0xFF3C3533 : 0xFF6A2A14, true); } // basalto, con alguna brasa
        t.markArea(l[0] - 6, l[1] - 8, l[0] + 6, l[1] + 1);
    }
    /** FIRE WHIP: látigo de fuego desde la mano; arriba y abajo cambian su ángulo. El primero que toca recibe daño (a ratos) y es tirado hacia quien lo usa. */
    public static final int WHIP_L = 120;
    public void whip(Robot r, Wpn w, float hx, float hy) {
        int ud = ((r.prev & Input.DOWN) != 0 ? 1 : 0) - ((r.prev & Input.UP) != 0 ? 1 : 0);
        r.whipA = Math.max(-60, Math.min(60, r.whipA + ud * 3));
        float a = (float) StrictMath.toRadians(r.whipA), dx = (float) StrictMath.cos(a) * r.facing, dy = (float) StrictMath.sin(a), cx = hx, cy = hy;
        int pe = dmgElem; dmgElem = Wpn.E_FIRE;
        try {
            for (int i = 0; i < WHIP_L / 4; i++) {
                cx += dx * 4; cy += dy * 4;
                if (t.solid((int) cx, (int) cy)) { igniteWood(cx, cy, 6); if (anyIce) meltIce(cx, cy, 8, true); break; }
                if (hitDrone(cx, cy, 7, r.id)) break;
                Robot hit = null; for (Robot o : robots) if (o != r && o.alive() && o.team != r.team && o.hits(cx, cy)) { hit = o; break; }
                if (hit != null) {
                    float side = Math.signum(r.px - hit.px + .1f);
                    if (hit.whipCd == 0) { hit.whipCd = 10; hit.damage(this, w.dmg, side * .6f, -.5f, r.id, cx, cy); burnChance(hit, r.id, .12f); }
                    if (Math.abs(r.px - hit.px) > 34 && hit.thrownT == 0 && hit.frozenT == 0) { hit.vx = Math.max(-5, Math.min(5, hit.vx + side * 1.1f)); if (!hit.grounded) hit.vy = Math.min(hit.vy, 2); } // lo tira hacia ti
                    break; }
                if (run != null && tick % 10 == 0 && run.hurtFoe(this, cx, cy, w.dmg * 2, 0)) break;
            }
            if (!fogs.isEmpty()) igniteFogs(cx, cy, 6, r.id);
        } finally { dmgElem = pe; }
        r.whipT = 3; r.whipX = cx; r.whipY = cy;
    }
    /** CHAIN LIGHTNING: rayo que alcanza al blanco más cercano (rival, enemigo o caja de metal) y salta al siguiente; cada salto pega 2/3 de lo anterior. */
    public static final float CHAIN_R0 = 260, CHAIN_R = 190; public static final int CHAIN_MAX = 5;
    public void chainLightning(Wpn w, int owner, float hx, float hy, float dx, float dy, int facing) {
        dmgElem = Wpn.E_ELEC; try { chain0(w, owner, hx, hy, dx, dy, facing); } finally { dmgElem = -1; }
    }
    void chain0(Wpn w, int owner, float hx, float hy, float dx, float dy, int facing) {
        float cx = hx, cy = hy, dmg = w.dmg, R = CHAIN_R0; int done = 0; ArrayList<Object> seen = new ArrayList<>();
        for (int k = 0; k < CHAIN_MAX; k++) {
            float best = R, tx = 0, ty = 0; Object tgt = null;
            for (Robot r : robots) if (r.alive() && r.id != owner && (done & 1 << r.id) == 0) { float ex = r.px, ey = r.py - r.h / 2f, d = (float) StrictMath.hypot(ex - cx, ey - cy);
                if (d < best && (k > 0 || (ex - hx) * facing > -16) && sight(cx, cy, ex, ey)) { best = d; tgt = r; tx = ex; ty = ey; } }
            if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive && !seen.contains(f)) { float ex = f.x, ey = (f.y + f.top()) / 2f, d = (float) StrictMath.hypot(ex - cx, ey - cy);
                if (d < best && (k > 0 || (ex - hx) * facing > -16) && sight(cx, cy, ex, ey)) { best = d; tgt = f; tx = ex; ty = ey; } }
            for (Prop p : props) if (!p.gone && (p.kind == Terrain.METAL || p.kind == Terrain.COMPUTER) && !seen.contains(p)) { float ex = p.x + p.w / 2f, ey = p.y + p.h / 2f, d = (float) StrictMath.hypot(ex - cx, ey - cy); // el metal conduce
                if (d < best && (k > 0 || (ex - hx) * facing > -16) && sight(cx, cy, ex, ey)) { best = d; tgt = p; tx = ex; ty = ey; } }
            if (tgt == null) { if (k == 0) bolt(ALL_ET != null ? ALL_ET : w, owner, hx, hy, dx, dy); return; } // nada cerca: sale como ELECTRIC THUNDER
            if (tgt instanceof Robot) { Robot r = (Robot) tgt; done |= 1 << r.id; r.damage(this, dmg, Math.signum(tx - cx + .1f) * w.knock, -1, owner, tx, ty); r.zap(k == 0 ? Robot.ZAP_T : Robot.ZAP_T * 2 / 3); }
            else if (tgt instanceof BaseRun.Foe) { BaseRun.Foe f = (BaseRun.Foe) tgt; seen.add(f); run.hurtAt(this, f, dmg); f.stunT = Math.max(f.stunT, Robot.BOLT_STUN / 2); }
            else { seen.add(tgt); hurt((Prop) tgt, dmg); }
            Fx f = fx(Fx.ARC, cx, cy, 1, owner); f.c = tx; f.d = ty; f.b = facing; segDrones(cx, cy, tx, ty, owner);
            cx = tx; cy = ty; dmg *= .66f; R = CHAIN_R;
        }
    }
    /** Viento: todas las armas de viento empujan lo que tienen cerca: niebla, arena, nubes, los otros disparos, los personajes, los enemigos y las cajas. */
    void windPush() {
        for (int i = 0; i < shots.size(); i++) { Shot s = shots.get(i); if (s.dead || s.wait > 0 || s.w.element != Wpn.E_WIND || s.w.vacuum) continue;
            if (s.w.hurricane) { blow(s, s.x, s.y - s.hurrH() / 2, 0, -4, Shot.HURR_W / 2 + 10, s.owner); continue; } // el huracán levanta lo que tiene alrededor
            float sp = Math.abs(s.vx) + Math.abs(s.vy); if (sp < .5f) continue;
            blow(s, s.x, s.y, s.vx, s.vy, s.w.tornado ? 40 : 30, s.owner); }
        for (Robot r : robots) if (r.alive() && r.dashT > 0) blow(null, r.px, r.py - r.h / 2f, r.dashVx, r.dashVy, 50, r.id); // GUST DASH
    }
    /** Cuánto empuja el viento a los personajes por cuadro (y el máximo de velocidad que les da) y a los otros disparos. */
    public static final float WIND_BOT = .045f, WIND_BOT_MAX = 4.5f, WIND_SHOT = .09f;
    void blow(Shot src, float x, float y, float vx, float vy, float R, int owner) {
        for (int[] f : fogs) if (Math.abs(f[0] - x) < R + f[2] * .5f && Math.abs(f[1] - y) < R + f[2] * .5f) { f[0] += Math.round(vx * .4f); f[1] += Math.round(vy * .4f); }
        for (int i = 0; i < shots.size(); i++) { Shot o = shots.get(i); if (o == src || o.dead || o.wait > 0 || o.iceT > 0 || o.sucked != null || Math.abs(o.x - x) > R + 30 || Math.abs(o.y - y) > R + 30) continue;
            if (o.w.sand || o.w.cloud) { o.x += vx * .35f; o.y += vy * .35f; o.blownT = 60; continue; }
            if (o.w.element == Wpn.E_WIND || o.w.cursor || Math.abs(o.x - x) > R || Math.abs(o.y - y) > R) continue;
            if (o.w.drone || o.w.poison || o.w.bubble) { o.x += vx * .12f; o.y += vy * .12f; continue; } // los que se mueven solos: se corren un poco
            if (o.w.pillar || o.w.tesla || o.w.hole || o.w.lavaFlow || o.w.spring || o.w.trap || o.w.wave || o.w.geyser || o.w.strike || o.w.quake || o.w.cube || o.w.iwall || o.w.boomer || o.w.magnet || o.w.boulder) continue; // estructuras y armas con recorrido propio
            o.vx += vx * WIND_SHOT; o.vy += vy * WIND_SHOT; } // las balas, bombas y chispas se desvían
        int team = owner >= 0 && owner < robots.length ? robots[owner].team : -9;
        if (src == null || !src.w.airRing) for (Robot r : robots) if (r.alive() && r.id != owner && r.team != team && Math.abs(r.px - x) < R + Robot.HW && r.py > y - R && r.py - r.h < y + R && r.bubble == null && r.frozenT == 0) {
            r.vx = Math.max(-WIND_BOT_MAX, Math.min(WIND_BOT_MAX, r.vx + vx * WIND_BOT)); if (vy < 0 && !r.grounded) r.vy += vy * WIND_BOT * .6f; }
        if (run != null && tick % 2 == 0) run.fan(this, x, y, vx * .5f, vy * .5f);
        for (Prop p : props) if (!p.gone && x + R > p.x && x - R < p.x + p.w && y + R > p.y && y - R < p.y + p.h) push(p, vx * .015f, vy * .015f);
    }
    /** Combo hielo + agua: algo de hielo que toca una burbuja de POISON WATER o el chorro de un GEYSER los congela en una plataforma. */
    void iceWater() {
        for (Shot s : shots) { if (s.dead || s.iceT > 0) continue; boolean pool = s.w.poison || s.w.aqua || s.w.whirl && s.bPhase == 1, gey = s.w.geyser && s.bPhase == 2; if (!pool && !gey) continue;
            int by = -1; boolean hit = false;
            for (Shot o : shots) if (o != s && !o.dead && o.wait == 0 && o.w.element == Wpn.E_ICE && !o.w.iwall && !o.w.cube && o.iceT == 0) {
                boolean in = pool ? (o.x - s.x) * (o.x - s.x) + (o.y - s.y) * (o.y - s.y) < (Shot.POISON_R + 4 + o.size) * (Shot.POISON_R + 4 + o.size) : Math.abs(o.x - s.x) < 14 + o.size && o.y > s.y - Shot.GEY_H && o.y < s.y + 2;
                if (in) { by = o.owner; hit = true; if (o.w.snow) o.snowBurst(this); else o.dead = true; break; } }
            if (!hit) for (int[] p : powders) if (pool ? (p[0] - s.x) * (p[0] - s.x) + (p[1] - s.y) * (p[1] - s.y) < (Shot.POISON_R + POWDER_R) * (Shot.POISON_R + POWDER_R) : Math.abs(p[0] - s.x) < POWDER_R && p[1] > s.y - Shot.GEY_H && p[1] < s.y + 4) { by = p[3]; hit = true; break; }
            if (hit) s.freezeWater(this, by);
        }
    }
    /** ICE SPIKES: polvo blanco donde cayó la aguja {x, y, edad, dueño}: congela a quien lo toque (no a quien la lanzó). */
    public final ArrayList<int[]> powders = new ArrayList<>(); public static final int POWDER_LIFE = 45, POWDER_R = 26;
    public void frostPowder(float x, float y, int owner) { powders.add(new int[]{(int) x, (int) y, 0, owner}); fx(Fx.POWDER, x, y, 0, owner); }
    /** POISON WATER: marca quién está dentro de una burbuja (se mueve muy lento) y le quita 5 por segundo; al salir queda MOJADO. */
    void stepGoo() {
        for (Robot r : robots) {
            boolean in = false; Shot by = null;
            if (r.alive()) for (Shot s : shots) if (s.w.poison && !s.dead && s.iceT == 0 && s.sucked == null && s.owner != r.id) { float dx = r.px - s.x, dy = r.py - r.h / 2f - s.y; if (dx * dx + dy * dy < (Shot.POISON_R + 6) * (Shot.POISON_R + 6)) { in = true; by = s; break; } }
            if (r.goo && !in && r.alive()) r.soak(this);
            r.goo = in;
            if (in && tick % Shot.POISON_TICK == 0) { float ovx = r.vx, ovy = r.vy; r.damage(this, Shot.POISON_DMG, 0, 0, by.owner, r.px, r.py - r.h); r.vx = ovx; r.vy = ovy; } // de a 5 cada segundo, sin empujón (si no, flotando saldría disparado)
        }
    }
    void stepPowders() {
        for (int i = 0; i < powders.size(); i++) { int[] p = powders.get(i);
            if (++p[2] > POWDER_LIFE) { powders.remove(i--); continue; }
            for (Robot r : robots) if (r.alive() && r.id != p[3] && Math.abs(r.px - p[0]) < POWDER_R && r.py > p[1] - POWDER_R && r.py - r.h < p[1] + 8) r.chill(this, p[3]);
            if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive && f.frozenT == 0 && Math.abs(f.x - p[0]) < POWDER_R + f.hw && f.y > p[1] - POWDER_R && f.top() < p[1] + 8) run.freeze(this, f);
            for (Robot r : robots) if (r.burnT > 0 && Math.abs(r.px - p[0]) < POWDER_R && r.py > p[1] - POWDER_R && r.py - r.h < p[1] + 8) r.douse(this);
        }
    }
    public static final int FIRE_MAX = 60, FIRE_BITE = 8, FIRE_SPREAD = 110; // la madera se quema de a poco y el fuego se pasa lento
    /** Prende la madera que haya a r píxeles de (x, y), si no hay ya un fuego ahí. */
    public void igniteWood(float x, float y, int r) {
        if (fires.size() >= FIRE_MAX || wet(y)) return;
        int[] p = woodNear((int) x, (int) y, r); if (p == null) return;
        for (int[] f : fires) if (Math.abs(f[0] - p[0]) < 14 && Math.abs(f[1] - p[1]) < 14) return;
        fires.add(new int[]{p[0], p[1], 0}); fx(Fx.FIRE, p[0], p[1], 0, -1);
    }
    int[] woodNear(int x, int y, int r) {
        if (t.at(x, y) == Terrain.WOOD) return new int[]{x, y};
        for (int d = 2; d <= r; d += 2) for (int k = 0; k < 8; k++) { int xx = x + (int) (d * DIR8[k][0]), yy = y + (int) (d * DIR8[k][1]); if (t.at(xx, yy) == Terrain.WOOD) return new int[]{xx, yy}; }
        return null;
    }
    static final float[][] DIR8 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {.7f, .7f}, {-.7f, .7f}, {.7f, -.7f}, {-.7f, -.7f}};
    public void burnChance(Robot r, int by, float p) { if (r.burnT == 0 && rng.f() < p) r.ignite(this, by); else if (r.burnT > 0) r.burnBy = by; }
    void stepBurns() {
        boolean any = !fires.isEmpty(); for (Robot r : robots) any |= r.burnT > 0; if (!any) return;
        for (Shot s : shots) if (s.w.douses() && s.wait == 0) { // agua, hielo y viento apagan (también el que reventó en este cuadro)
            if (s.w.element == Wpn.E_WIND) { int st = run != null ? Base.CELL : Terrain.FRAG; for (int i = fires.size() - 1; i >= 0; i--) { int[] f = fires.get(i); if (Math.abs(f[0] - s.x) < 22 && Math.abs(f[1] - s.y) < 22 && tick % 10 == 0) igniteWood(f[0] + Math.signum(s.vx) * st, f[1], st / 2); } } // combo: el viento esparce el fuego de la madera
            else for (int i = fires.size() - 1; i >= 0; i--) { int[] f = fires.get(i); if (Math.abs(f[0] - s.x) < 22 && Math.abs(f[1] - s.y) < 22) { fires.remove(i); fx(Fx.FIRE, f[0], f[1], 1, -1); } }
            for (Robot r : robots) if (r.burnT > 0 && Math.abs(r.px - s.x) < 20 && s.y > r.py - r.h - 14 && s.y < r.py + 10) r.douse(this);
        }
        for (Robot r : robots) if (r.burnT > 0) {
            if (!r.alive() || r.wet) { r.douse(this); continue; }
            if (--r.burnT % Robot.BURN_TICK == 0) { r.damage(this, 1, 0, 0, r.burnBy, r.px, r.py - r.h); fx(Fx.BURN, r.px, r.py - r.h - 6, 2, r.id); }
            if (r.burnT == 0) r.douse(this);
        }
        int step = run != null ? Base.CELL : Terrain.FRAG;
        for (int i = 0; i < fires.size(); i++) {
            int[] f = fires.get(i); f[2]++;
            if (t.at(f[0], f[1]) != Terrain.WOOD) { int[] p = woodNear(f[0], f[1], 6); if (p == null || wet(f[1])) { fires.remove(i--); fx(Fx.FIRE, f[0], f[1], 2, -1); continue; } f[0] = p[0]; f[1] = p[1]; }
            if (f[2] % FIRE_BITE == 0) hitWood(f[0], f[1], 1); // se quema de a poco
            if (f[2] % FIRE_SPREAD == FIRE_SPREAD / 2) for (int k = 0; k < 4; k++) igniteWood(f[0] + DIR8[k][0] * step, f[1] + DIR8[k][1] * step, step / 3); // pasa a la madera vecina
            if (f[2] % 30 == 0) for (Robot r : robots) if (r.alive() && Math.abs(r.px - f[0]) < 14 && f[1] > r.py - r.h - 8 && f[1] < r.py + 6) burnChance(r, -1, .35f); // tocar madera ardiendo quema
        }
    }
    public boolean hitWood(float x, float y, float d) {
        int ix = (int) x, iy = (int) y; if (run != null) return run.woodHit(this, ix, iy, d); if (t.at(ix, iy) != Terrain.WOOD) return false;
        hurtWood(t.frag(ix, iy), d); return true;
    }
    void hurtWood(int f, float d) {
        if (t.locked) return;
        woodDmg[f] += Math.max(1, Math.round(d));
        if (woodDmg[f] >= WOOD_HP) breakWood(f);
    }
    /** Rompe un trozo: quita sus píxeles y lanza astillas del mismo color. */
    void breakWood(int f) {
        int cx = f % t.FW, cy = f / t.FW, n = 0, color = 0; long sx = 0, sy = 0;
        int x0 = (cx - 1) * Terrain.FRAG, y0 = (cy - 1) * Terrain.FRAG, x1 = (cx + 2) * Terrain.FRAG, y1 = (cy + 2) * Terrain.FRAG;
        for (int y = Math.max(0, y0); y < Math.min(t.H, y1); y++) for (int x = Math.max(0, x0); x < Math.min(t.W, x1); x++) {
            int i = y * t.W + x; if (t.m[i] != Terrain.WOOD || t.frag(x, y) != f) continue;
            t.m[i] = 0; n++; sx += x; sy += y; color = t.tex[i];
        }
        woodDmg[f] = 0;
        if (n == 0) return;
        t.markArea(x0, y0, x1, y1);
        Fx e = fx(Fx.WOOD, sx / (float) n, sy / (float) n, n, -1); e.b = color;
    }
    /** Daño de explosión a los trozos de madera dentro del radio. */
    void blastWood(float x, float y, int r, float dmg) {
        if (run != null) { run.woodBlast(this, x, y, r, dmg); return; } // bases: la madera se rompe por cuadro
        if (woodDmg == null) return;
        java.util.TreeSet<Integer> hit = new java.util.TreeSet<>();
        for (int yy = (int) y - r; yy <= y + r; yy += 3) for (int xx = (int) x - r; xx <= x + r; xx += 3)
            if ((xx - x) * (xx - x) + (yy - y) * (yy - y) <= r * r && t.at(xx, yy) == Terrain.WOOD) hit.add(t.frag(xx, yy));
        for (int f : hit) { float d = (float) StrictMath.hypot(t.fragX(f) - x, t.fragY(f) - y); hurtWood(f, dmg * 1.6f * (.5f + .5f * Math.max(0, 1 - d / (r + 10)))); } // las explosiones astillan fuerte
    }
    public boolean hitProp(float x, float y, float d, float vx, float vy) {
        if (hitWood(x, y, d)) return true;
        for (int i = 0; i < props.size(); i++) {
            Prop p = props.get(i);
            if (!p.gone && p.has(x, y)) { float n = Math.max(1, (float) StrictMath.hypot(vx, vy)), f = .6f + d * .12f; push(p, vx / n * f, vy / n * f); hurt(p, d); return true; }
        }
        return false;
    }
    void push(Prop p, float ix, float iy) { if (p.gone) return; float m = p.mass(); p.vx += ix / m; p.vy += iy / m; p.moving = true; }
    /** ¿Cabe el objeto en (x, y)? Choca con el mapa y con los robots. */
    private boolean fits(Prop p, int x, int y) {
        for (int i = x; i < x + p.w; i += 2) if (t.solid(i, y) || t.solid(i, y + p.h - 1)) return false;
        for (int j = y; j < y + p.h; j += 2) if (t.solid(x, j) || t.solid(x + p.w - 1, j)) return false;
        if (t.solid(x + p.w - 1, y + p.h - 1)) return false;
        for (Robot r : robots) if (r.alive() && r.px + Robot.HW > x && r.px - Robot.HW < x + p.w && r.py > y && r.py - r.h < y + p.h) return false;
        return true;
    }
    /** Física de cajas: gravedad, roce y choques. Al caer fuerte se dañan. */
    void moveProps() {
        for (int i = 0; i < props.size(); i++) {
            Prop p = props.get(i); if (p.gone || !p.moving) continue;
            t.lift(p.x, p.y, p.w, p.h, p.kind);
            p.vy = Math.min(9, p.vy + .3f); p.vx = Math.max(-9, Math.min(9, p.vx));
            p.fx += p.vx; int tx = Math.round(p.fx), s = tx > p.x ? 1 : -1;
            while (p.x != tx) { if (fits(p, p.x + s, p.y)) p.x += s; else { p.vx *= -.25f; p.fx = p.x; break; } }
            p.fy += p.vy; int ty = Math.round(p.fy); boolean ground = false; float hitV = p.vy; s = ty > p.y ? 1 : -1;
            while (p.y != ty) { if (fits(p, p.x, p.y + s)) p.y += s; else { if (s > 0) ground = true; p.vy = 0; p.fy = p.y; break; } }
            if (!ground && !fits(p, p.x, p.y + 1)) ground = true;
            if (ground) { p.vx *= .82f; if (hitV > 5) hurt(p, (hitV - 5) * 6); }
            if (!p.gone) t.stamp(p.x, p.y, p.w, p.h, p.kind);
            if (ground && Math.abs(p.vx) < .08f && p.vy == 0) { p.moving = false; p.vx = 0; p.fx = p.x; p.fy = p.y; }
        }
    }
    void hurt(Prop p, float d) {
        if (p.gone || d <= 0) return;
        p.hp -= d; p.hitT = 6;
        if (p.hp <= 0) shatter(p);
    }
    private void shatter(Prop p) {
        p.gone = true; t.erase(p.x, p.y, p.w, p.h);
        Fx f = fx(Fx.PROP, p.x, p.y, p.w, 0); f.b = p.h; f.c = p.kind;
    }
    /** Lo que se queda sin apoyo cae y se rompe. */
    void support() {
        for (int i = 0; i < props.size(); i++) {
            Prop p = props.get(i); if (p.gone) continue;
            boolean held = false;
            for (int x = p.x + 3; x < p.x + p.w && !held; x += 6) held = t.solid(x, p.y + p.h + 1);
            if (!held) { p.moving = true; } // sin apoyo: cae
        }
    }
    /** Proton Ray: rayo continuo hacia adelante; si alcanza al rival lo atrapa con el lazo. */
    public static final int PROTON_RANGE = 230;
    public void proton(Robot r, float x, float y, float dx, float dy) {
        float cx = x, cy = y, n = Math.max(.01f, (float) StrictMath.hypot(dx, dy)); dx = dx / n * 3; dy = dy / n * 3;
        for (int i = 0; i < PROTON_RANGE / 3; i++) {
            float nx = cx + dx, ny = cy + dy;
            if (t.solid((int) nx, (int) ny)) break;
            cx = nx; cy = ny; boolean hit = false;
            if (hitDrone(cx, cy, 7, r.id)) break;
            for (Robot o : robots) if (o != r && o.alive() && o.team != r.team && o.hits(cx, cy)) { o.lasso(this, r.id); hit = true; }
            if (!hit && run != null && run.lassoFoe(this, cx, cy, r.id)) hit = true; // también atrapa enemigos de la base
            if (hit) break;
        }
        r.beamT = 3; r.beamX = cx; r.beamY = cy;
    }
    /** ELECTRIC THUNDER: relámpago de largo alcance (unos 330 px) que se corta en el terreno; al primero que toca lo aturde y le quita vida. */
    /** EARTHQUAKE: tiembla; caen 4 rocas grises (dos por lado, de distintos tamaños) dentro de la vista de quien lo activa,
     *  y los rivales que estén pisando el suelo en ese rango salen volando. */
    public static final float QUAKE_R = 320;
    public void earthquake(Shot s) {
        Robot o = s.owner >= 0 && s.owner < robots.length ? robots[s.owner] : null; if (o == null) return;
        fx(Fx.QUAKE, o.px, o.py, 0, s.owner);
        float[][] rk = {{-1, 90, 2.4f, 0}, {1, 150, 1.6f, 8}, {-1, 230, 1.9f, 16}, {1, 280, 2.8f, 24}}; // {lado, distancia, tamaño, espera}
        int side = o.facing < 0 ? -1 : 1;
        for (float[] q : rk) {
            float x = o.px + q[0] * side * (q[1] + rng.r(-15, 15)); int y = o.py - 60, up = 0; while (up < 220 && !t.solid((int) x, y - 1)) { y--; up++; } y += 6; // desde arriba de la vista o bajo el techo
            Shot r = spawn(s.w.splinter, s.owner, x, y, 0, 0); if (r != null) { r.wait = (int) q[3]; r.size = q[2]; }
        }
        for (Robot r : robots) if (r.alive() && r.id != s.owner && r.grounded && Math.abs(r.px - o.px) < QUAKE_R && Math.abs(r.py - o.py) < 160) { // pisando el suelo: el temblor lo bota
            r.thrownT = 45; r.thrownBy = s.owner; r.vy = -7; r.vx = Math.signum(r.px - o.px + .1f) * 3.5f; r.grounded = false; fx(Fx.QUAKE, r.px, r.py, 1, r.id); }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive && f.thrownT == 0 && Math.abs(f.x - o.px) < QUAKE_R && Math.abs(f.y - o.py) < 160) run.launchFoe(this, f, f.x > o.px ? 1 : -1, 0);
    }
    /** ELECTRIC ARC: si hay un rival o enemigo cerca y a la vista, el rayo lo alcanza en un arco curvo (30 y aturde); si no, cae como THUNDERBOLT pero azul. */
    public static final float ARC_R = 300;
    public void electricArc(Wpn w, int owner, float hx, float hy, float dx, float dy, int facing) {
        dmgElem = Wpn.E_ELEC; try { electricArc0(w, owner, hx, hy, dx, dy, facing); } finally { dmgElem = -1; }
    }
    void electricArc0(Wpn w, int owner, float hx, float hy, float dx, float dy, int facing) {
        float best = ARC_R; Robot tr = null; BaseRun.Foe tf = null;
        for (Robot r : robots) if (r.alive() && r.id != owner) { float d = (float) StrictMath.hypot(r.px - hx, r.py - r.h / 2f - hy); if (d < best && sight(hx, hy, r.px, r.py - r.h / 2f)) { best = d; tr = r; } }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive) { float fy = (f.y + f.top()) / 2f, d = (float) StrictMath.hypot(f.x - hx, fy - hy); if (d < best && sight(hx, hy, f.x, fy)) { best = d; tf = f; tr = null; } }
        if (tr == null && tf == null) { bolt(ALL_ET != null ? ALL_ET : w, owner, hx, hy, dx, dy); return; } // nada cerca: como ELECTRIC THUNDER (azul), hacia donde apuntas
        float tx = tr != null ? tr.px : tf.x, ty = tr != null ? tr.py - tr.h / 2f : (tf.y + tf.top()) / 2f;
        if (tr != null) { tr.damage(this, w.dmg, Math.signum(tx - hx + .1f) * w.knock, -1.5f, owner, tx, ty); tr.zap(Robot.ZAP_T); }
        else { run.hurtAt(this, tf, w.dmg); tf.stunT = Math.max(tf.stunT, Robot.BOLT_STUN); }
        Fx f = fx(Fx.ARC, hx, hy, 0, owner); f.c = tx; f.d = ty; f.b = facing; segDrones(hx, hy, tx, ty, owner);
    }
    /** Los rayos que saltan (ELECTRIC ARC, CHAIN LIGHTNING) destruyen los drones en su camino. */
    void segDrones(float x0, float y0, float x1, float y1, int by) { if (!anyDrone()) return; float d = (float) StrictMath.hypot(x1 - x0, y1 - y0); int n = Math.max(1, (int) (d / 6)); for (int i = 0; i <= n; i++) hitDrone(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, 8, by); }
    static Wpn ALL_ET; static { int i = Wpn.index("ELECTRIC THUNDER"); ALL_ET = i >= 0 ? Wpn.ALL[i] : null; }
    static Wpn ALL_TB; static { int i = Wpn.index("THUNDERBOLT"); ALL_TB = i >= 0 ? Wpn.ALL[i] : null; }
    /** ¿Se ve (x1, y1) desde (x0, y0)? Sin terreno sólido en el medio. */
    public boolean sight(float x0, float y0, float x1, float y1) {
        float d = (float) StrictMath.hypot(x1 - x0, y1 - y0); int n = (int) (d / 4);
        for (int i = 1; i < n; i++) { float k = i / (float) n; if (t.solid((int) (x0 + (x1 - x0) * k), (int) (y0 + (y1 - y0) * k))) return false; }
        return true;
    }
    /** THUNDERBOLT: dos rayos caen al lado del que lo lanza (adelante y atrás) y luego dos más lejos. */
    public void thunderbolt(Wpn w, int owner, float x, float y, int facing) {
        int[][] at = {{42, 0}, {-42, 0}, {118, 20}, {-118, 20}}; // {distancia, espera}
        for (int[] a : at) { Shot s = spawn(w, owner, x + a[0] * facing, y - 40, 0, 0); if (s != null) s.wait = a[1]; }
    }
    /** Un rayo de fuego que cae del cielo hasta el suelo en x: daña y aturdece un momento a quien esté en la columna, y estalla con fuego abajo. */
    public void strike(Shot s) {
        Wpn w = s.w; int x = (int) s.x, top = Math.max(0, (int) s.y - 240), y = (int) s.y - 40;
        if (run != null) { int ri = run.roomAt(x, s.y); if (ri >= 0) top = Math.max(top, run.rooms.get(ri)[1]); } // en las bases, desde el techo de la habitación
        while (y > top && !t.solid(x, y - 1)) y--; int y0 = y; // desde el techo (o bien arriba)
        y = Math.max(y, (int) s.y - 40); while (y < t.H - 1 && y < s.y + 260 && !t.solid(x, y + 1)) y++;
        for (Robot r : robots) if (r.alive() && r.id != s.owner && Math.abs(r.px - x) < 12 && r.py > y0 && r.py - r.h < y + 2) { r.zap(Robot.ZAP_T); r.damage(this, w.dmg, Math.signum(r.px - x + .1f) * w.knock, -2, s.owner, x, r.py - 27); }
        if (run != null) for (int k = y0; k < y; k += 8) if (run.boltFoe(this, x, k, w.dmg)) break;
        if (anyDrone()) for (int k = y0; k < y; k += 10) hitDrone(x, k, 12, s.owner);
        explode(x, y, 14, w.dmg * .5f, 6, 1.2f, s.owner);
        Fx f = fx(Fx.BOLT, x, y0, 0, s.owner); f.c = x; f.d = y; f.b = s.alt ? 0 : 2; // b = 2: rayo amarillo (THUNDERBOLT); 0: azul (ELECTRIC ARC)
        fx(Fx.FLASH, x, y, 1, s.owner);
    }
    /** GROUND BENDER: tres pilares de tierra (chico, mediano y grande) que se levantan uno tras otro hacia adelante. */
    public void bend(Wpn w, int owner, float x, float y, int facing) {
        int[][] p = {{40, 30, 28, 0}, {80, 30, 48, 8}, {126, 30, 80, 16}}; // {distancia, ancho, alto, espera}
        for (int k = 0; k < p.length; k++) { int[] q = p[k];
            int cx = (int) x + q[0] * facing, gy = (int) y - 30, n = 0; while (n < 160 && !t.solid(cx, gy + 1)) { gy++; n++; } if (n >= 160) continue;
            while (t.solid(cx, gy) && gy > y - 60 - (pillars.isEmpty() ? 0 : 140)) gy--; // la superficie (sobre otro pilar, su cima)
            Pillar np = new Pillar(cx - q[1] / 2, gy + 1, q[1], q[2], q[3], owner, w.dmg, w.knock, facing, k);
            for (Pillar under : pillars) if (under.wait == 0 && under.h == under.maxH && under.at(cx, gy + 1)) { fuse(under, np); break; } // encima de otro pilar: se unen en una sola roca
            pillars.add(np);
        }
        fx(Fx.SLAM, x + facing * 30, y, 1, owner);
    }
    /** El pilar de abajo ensancha su punta hasta la base del de arriba, para que se vean como una sola pieza. */
    void fuse(Pillar under, Pillar top) {
        int nl = Integer.MAX_VALUE, nr = Integer.MIN_VALUE, br = top.maxH - 1; // la base del nuevo, en x del mundo
        for (int c = 0; c < top.w; c++) if (top.m[br * top.w + c]) { nl = Math.min(nl, top.x + c); nr = Math.max(nr, top.x + c); }
        if (nl > nr) return; int K = Math.min(under.h, 18), kl = under.x + under.w, kr = under.x - 1;
        for (int c = 0; c < under.w; c++) if (under.m[(K - 1) * under.w + c]) { kl = Math.min(kl, under.x + c); kr = Math.max(kr, under.x + c); }
        if (kl > kr) { kl = nl; kr = nr; }
        for (int r = 0; r < K; r++) {
            float f = r / (float) K; int l = Math.round(nl + (kl - nl) * f), rr = Math.round(nr + (kr - nr) * f);
            for (int wx = Math.max(l, under.x); wx <= Math.min(rr, under.x + under.w - 1); wx++) { int i = r * under.w + wx - under.x; if (!under.m[i]) { under.m[i] = true; under.solid++; } }
        }
        paintPillar(under, true); under.life = Math.max(under.life, PILLAR_LIFE + top.wait + top.maxH / PILLAR_RISE + 1); // y se deshacen juntos
    }
    void paintPillar(Pillar p, boolean on) {
        for (int r = 0; r < p.h; r++) for (int c = 0; c < p.w; c++) { if (!p.m[r * p.w + c]) continue; int px = p.x + c, py = p.base - p.h + r, k = t.at(px, py);
            if (on) { if (k == 0 || k == Terrain.DEBRIS || k == Terrain.DECOR) t.set(px, py, Terrain.KINETIC); } else if (k == Terrain.KINETIC) t.set(px, py, 0); }
    }
    void stepPillars() {
        for (int i = 0; i < pillars.size(); i++) {
            Pillar p = pillars.get(i);
            if (p.wait > 0) { p.wait--; continue; }
            if (p.h < p.maxH) { // sube: el que toca sale lanzado y se daña
                paintPillar(p, false); p.h = Math.min(p.maxH, p.h + PILLAR_RISE); paintPillar(p, true);
                for (Robot r : robots) { if (!r.alive()) continue; int s = -1; for (int c = r.px - Robot.HW + 2; c <= r.px + Robot.HW - 2; c++) { int q = p.surface(c); if (q >= 0 && (s < 0 || q < s)) s = q; }
                    if (s < 0 || r.py <= s - 3 || r.py - r.h >= p.base) continue;
                    r.py = s; if (r.id != p.owner && r.thrownT == 0) { r.launch(this, p.dir, p.owner, p.dmg); r.vy = -9; } else if (r.id == p.owner) r.vy = Math.min(r.vy, -4); }
                if (run != null) for (BaseRun.Foe f : run.foes) { if (!f.alive) continue; int s = p.surface((int) f.x); if (s >= 0 && f.y > s - 3 && f.top() < p.base) { f.y = s; run.launchFoe(this, f, p.dir, p.dmg); } }
                if (anyDrone()) for (int c = 0; c < p.w; c += 6) { int q = p.surface(p.x + c); if (q >= 0) hitDrone(p.x + c, q - 2, 8, p.owner); }
                if (p.h == p.maxH) fx(Fx.SLAM, p.x + p.w / 2f, p.base, 0, p.owner);
                continue;
            }
            if (--p.life > 0 && p.solid > p.m.length / 12) continue;
            paintPillar(p, false); // se deshace en tierra (solo adorno)
            fx(Fx.CRUMBLE, p.x + p.w / 2f, p.base - p.h / 2f, p.h, -1).b = p.w;
            pillars.remove(i--);
        }
    }
    /** Un disparo o explosión que cava: los pilares de tierra se rompen como tierra. */
    public void carvePillars(int cx, int cy, int rad) {
        for (Pillar p : pillars) {
            if (p.wait > 0 || cx + rad < p.x || cx - rad >= p.x + p.w || cy + rad < p.top() || cy - rad >= p.base) continue;
            int n = 0;
            for (int py = cy - rad; py <= cy + rad; py++) for (int px = cx - rad; px <= cx + rad; px++) {
                if ((px - cx) * (px - cx) + (py - cy) * (py - cy) > rad * rad || !p.at(px, py)) continue;
                p.m[(py - p.top()) * p.w + px - p.x] = false; p.solid--; n++; if (t.at(px, py) == Terrain.KINETIC) t.set(px, py, 0);
            }
            if (n > 0) fx(Fx.CRUMBLE, cx, cy, Math.min(24, rad * 2), -1).b = Math.min(24, rad * 2);
        }
    }
    public void bolt(Wpn w, int owner, float x, float y, float dx, float dy) {
        int pe = dmgElem; dmgElem = Wpn.E_ELEC; try { bolt0(w, owner, x, y, dx, dy); } finally { dmgElem = pe; }
    }
    void bolt0(Wpn w, int owner, float x, float y, float dx, float dy) {
        float cx = x, cy = y;
        for (int i = 0; i < 110; i++) {
            cx += dx * 3; cy += dy * 3;
            Robot hit = null; for (Robot r : robots) if (r.id != owner && r.alive() && r.hits(cx, cy)) { hit = r; break; }
            if (hit != null) { hit.zap(Robot.ZAP_T); hit.damage(this, w.dmg, dx * w.knock, -.5f, owner, cx, cy); break; }
            if (hitDrone(cx, cy, 7, owner)) break;
            if (run != null && run.boltFoe(this, cx, cy, w.dmg)) break;
            if (t.solid((int) cx, (int) cy)) { fx(Fx.CHIPS, cx, cy, 3, 0); break; }
        }
        Fx f = fx(Fx.BOLT, x, y, 0, owner); f.c = cx; f.d = cy;
    }
    public void beam(Wpn w, int owner, float x, float y, float dx, float dy) {
        float cx = x, cy = y; int n = w.pierce ? 300 : 240; boolean hit = false;
        for (int i = 0; i < n; i++) {
            cx += dx * 3; cy += dy * 3;
            boolean droneHit = false; for (int k = 0; k < shots.size(); k++) { Shot d = shots.get(k); if (d.w.drone && !d.w.cursor && !d.dead && Math.abs(d.x - cx) < 6 && Math.abs(d.y - cy) < 6) { killDrone(d); droneHit = true; } }
            if (droneHit && !w.pierce) break;
            if (!hit && run != null && run.hurtFoe(this, cx, cy, w.dmg, 1)) { hit = true; if (!w.pierce) break; }
            if (!hit) for (Robot r : robots) if (r.id != owner && r.alive() && r.hits(cx, cy)) {
                r.damage(this, w.dmg, dx * w.knock, dy * w.knock - .2f, owner, cx, cy); hit = true; if (!w.pierce) { i = n; }
            }
            if (t.solid((int) cx, (int) cy)) {
                if (t.at((int) cx, (int) cy) == 2) break;
                if (Terrain.isProp(t.at((int) cx, (int) cy)) || t.at((int) cx, (int) cy) == Terrain.WOOD) { hitProp(cx, cy, w.dmg, dx, dy); break; }
                if (w.pierce) { if (i % 4 == 0) { t.carve((int) cx, (int) cy, w.dig); if (!pillars.isEmpty()) carvePillars((int) cx, (int) cy, Math.max(2, w.dig)); } }
                else { t.carve((int) cx, (int) cy, w.dig); if (!pillars.isEmpty()) carvePillars((int) cx, (int) cy, Math.max(2, w.dig)); fx(Fx.CHIPS, cx, cy, 2, 0); break; }
            }
        }
        Fx f = fx(Fx.BEAM, x, y, 0, owner); f.c = cx; f.d = cy; f.b = w.pierce ? 1 : 0;
    }

    // ---------- Agua y hielo: el fuego derrite el hielo y evapora el agua; el hielo congela el agua
    /** Hay hielo en el mapa (agua congelada del nivel): así no se busca cuando no hay. */
    public boolean anyIce; int water0 = -2;
    /** Cuánto baja el agua del nivel cada vez que se activa fuego bajo ella, y cuánto puede bajar en total. */
    public static final int EVAP = 6, EVAP_MAX = 90;
    /** Grosor del hielo que se forma en la superficie del agua del nivel, y su radio por golpe de hielo. */
    public static final int SEA_ICE = 9, SEA_ICE_R = 12;
    /** Hielo que toca el agua del nivel: congela la superficie alrededor (una placa que flota y se puede pisar). */
    public void freezeSea(float x, int r) {
        if (water < 0 || t.locked || t.tex == null) return;
        int y0 = water - 2, y1 = water + SEA_ICE - 2;
        for (int yy = y0; yy <= y1; yy++) for (int xx = (int) x - r; xx <= x + r; xx++) {
            if (xx < 0 || xx >= t.W || yy < 0 || yy >= t.H) continue; int k = t.at(xx, yy); if (k != 0 && k != Terrain.DEBRIS && k != Terrain.DECOR) continue;
            if (Math.abs(xx - x) > r - (yy == y0 || yy == y1 ? 2 : 0)) continue;
            float j = Pillar.jag(xx / 3, yy); int c = yy <= y0 + 1 ? 0xFFF2FBFF : j < .55f ? 0xFFBFE6F7 : j < .9f ? 0xFFA6D8F0 : 0xFFE4F6FF;
            t.set(xx, yy, Terrain.ICE); t.tex[yy * t.W + xx] = c;
        }
        t.markArea((int) x - r, y0, (int) x + r, y1); anyIce = true;
    }
    /** Derrite (o rompe) el hielo del mapa en ese radio; si water, se vuelve agua: gotas que caen y mojan. */
    public boolean meltIce(float x, float y, int r, boolean water) {
        if (t.tex == null) return false; int n = 0;
        for (int yy = (int) y - r; yy <= y + r; yy++) for (int xx = (int) x - r; xx <= x + r; xx++) if ((xx - x) * (xx - x) + (yy - y) * (yy - y) <= r * r && t.at(xx, yy) == Terrain.ICE) { t.set(xx, yy, 0); n++; }
        if (n == 0) return false;
        t.markArea((int) x - r, (int) y - r, (int) x + r, (int) y + r);
        if (water) { fx(Fx.STEAM, x, y, 0, -1); for (int i = 0; i < 3; i++) fx(Fx.JET, x + rng.r(-r, r), y, 0, -1).b = 90;
            for (Robot o : robots) if (o.alive() && Math.abs(o.px - x) < r + 10 && o.py > y - 10 && o.py - o.h < y + 60) { o.douse(this); o.soak(this); } }
        else fx(Fx.ICE, x, y, 2, -1);
        return true;
    }
    /** El fuego derrite el hielo: el del mapa, los cubos, los muros, las plataformas de agua congelada y las bolas de nieve. */
    void fireIce() {
        for (int i = 0; i < shots.size(); i++) { Shot s = shots.get(i); if (s.dead || s.wait > 0 || s.w.element != Wpn.E_FIRE || s.iceT > 0) continue;
            float fy = s.y - (s.w.pillar ? s.tongueH() / 2 : 0);
            if (anyIce && meltIce(s.x, fy, s.w.seeker ? 8 : 5, true) && !s.w.seeker && !s.w.pillar && s.w.look == Wpn.FLAME) s.dead = true;
            for (int j = 0; j < shots.size(); j++) { Shot o = shots.get(j); if (o.dead || o == s) continue;
                if (o.iceT > 0 && s.x > o.ix - 4 && s.x < o.ix + o.iw + 4 && fy > o.iy - 4 && fy < o.iy + o.ih + 4) { o.thaw(this); continue; }
                if ((o.w.cube || o.w.snow) && Math.abs(o.x - s.x) < Shot.CUBE_HALF + 4 && Math.abs(o.y - fy) < Shot.CUBE_HALF + 4) { o.melt(this); continue; }
                if (o.w.iwall && Math.abs(o.x - s.x) < Shot.WALL_W / 2 + 4 && fy < o.y + 2 && fy > o.y - o.wallH - 4) o.melt(this); }
        }
    }
    /** El hielo que cae al agua del nivel la congela donde toca (los cubos y muros de hielo flotan; no la congelan). */
    void iceSea() {
        if (water < 0) return;
        for (Shot s : shots) { if (s.dead || s.wait > 0 || s.iceT > 0 || s.w.element != Wpn.E_ICE || s.w.cube || s.w.iwall || !wet(s.y) || s.y > water + 24) continue;
            freezeSea(s.x, s.w.ice ? 7 : s.w.snow ? Math.round(s.size) + 8 : SEA_ICE_R); if (s.w.snow) s.melt(this); else if (!s.w.spike) { if (s.w.needle) frostPowder(s.x, water - 4, s.owner); s.dead = true; } }
        for (int[] p : powders) if (p[2] == 1 && Math.abs(p[1] - water) < POWDER_R) freezeSea(p[0], POWDER_R);
    }
    /** Fuego activado dentro de un cuerpo de agua: lo evapora. Burbujas de POISON WATER, cuerpos del ACUA BENDER, el chorro del GEYSER; bajo el agua del nivel, la baja un poco. */
    public void evaporate(float x, float y, int by) {
        boolean any = false;
        for (Shot s : shots) { if (s.dead || s.iceT > 0) continue;
            if (s.w.poison && (s.x - x) * (s.x - x) + (s.y - y) * (s.y - y) < (Shot.POISON_R + 4) * (Shot.POISON_R + 4)) { s.dead = true; any = true; fx(Fx.STEAM, s.x, s.y, 1, by); fx(Fx.STEAM, s.x - 14, s.y + 6, 1, by); }
            else if (s.w.aqua && Math.abs(s.x - x) < 16 && Math.abs(s.y - y) < 16) { s.dead = true; any = true; fx(Fx.STEAM, s.x, s.y, 1, by); }
            else if (s.w.whirl && s.bPhase == 1 && Math.abs(s.x - x) < Shot.WHIRL_CORE + 6 && Math.abs(s.y - y) < Shot.WHIRL_CORE + 6) { s.dead = true; any = true; fx(Fx.STEAM, s.x, s.y, 1, by); }
            else if (s.w.geyser && s.bPhase == 2 && Math.abs(s.x - x) < 16 && y < s.y + 2 && y > s.y - Shot.GEY_H) { s.dead = true; any = true; fx(Fx.STEAM, s.x, y, 1, by); } }
        if (wet(y)) { fx(Fx.STEAM, x, water, 1, by); fx(Fx.STEAM, x + 20, water, 1, by); } // el agua grande del escenario no cambia de nivel: solo echa vapor
        if (any) fx(Fx.SOAK, x, y, 1, by);
    }
    /** FLAME FLY: las dos lenguas de fuego que giran queman lo que tocan (radio FLY_R), prenden la madera y derriten el hielo. */
    public static final float FLY_R = 30;
    public void flyBurn(Robot r) {
        float cx = r.px, cy = r.py - 16;
        for (Robot o : robots) if (o != r && o.alive() && !r.ally(o) && Math.abs(o.px - cx) < FLY_R + Robot.HW && o.py > cy - FLY_R && o.py - o.h < cy + FLY_R) { o.damage(this, r.flyW == null ? 3 : r.flyW.dmg, Math.signum(o.px - cx) * 1.5f, -1, r.id, o.px, o.py - o.h / 2f); burnChance(o, r.id, .3f); }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive && f.hit(cx, cy, FLY_R)) run.hurtAt(this, f, 3);
        igniteWood(cx - FLY_R * .8f, cy, 8); igniteWood(cx + FLY_R * .8f, cy, 8);
        if (anyIce) meltIce(cx, cy, (int) FLY_R, true);
        hitDrone(cx, cy, FLY_R, r.id);
    }
    /** VOLT RUSH: a quien atraviesa (una vez cada uno) lo electrocuta: daño, rayos y un segundo sin moverse. También destruye drones y prende la niebla. */
    public void voltHits(Robot r) {
        float cx = r.px, cy = r.py - r.h / 2f, dmg = r.voltW == null ? 14 : r.voltW.dmg;
        for (Robot o : robots) if (o != r && o.alive() && !r.ally(o) && (r.voltHit & 1 << o.id) == 0 && Math.abs(o.px - cx) < Robot.HW * 2 + 6 && o.py > cy - r.h / 2f - 6 && o.py - o.h < cy + r.h / 2f + 6) {
            r.voltHit |= 1 << o.id; int pe = dmgElem; dmgElem = Wpn.E_ELEC; o.damage(this, dmg, r.voltVx * 1.5f, -1.5f, r.id, o.px, o.py - o.h / 2f); dmgElem = pe; o.zap(Robot.ZAP_T); fx(Fx.ZAP, o.px, o.py - o.h / 2f, 2, r.id); }
        if (run != null) for (BaseRun.Foe f : run.foes) if (f.alive && f.hit(cx, cy, 14) && tick % 6 == 0) { run.hurtAt(this, f, dmg); f.stunT = Math.max(f.stunT, Robot.ZAP_T); }
        hitDrone(cx, cy, 18, r.id); if (tick % 3 == 0) fx(Fx.ZAP, cx, cy, 0, r.id);
    }
    /** Agua sobre la arena del SAND STORM: se vuelve barro que cae y deja charcos (como el MUD BALL). */
    void sandMud() {
        for (int i = 0; i < shots.size(); i++) { Shot s = shots.get(i); if (!s.w.sand || s.dead) continue;
            boolean mud = wet(s.y);
            for (int j = 0; j < shots.size() && !mud; j++) { Shot o = shots.get(j); if (o.dead || o.wait > 0 || o.iceT > 0 || o.w.element != Wpn.E_WATER) continue;
                if (o.w.cloud ? Math.abs(o.x - s.x) < Shot.CLOUD_W + 20 && s.y > o.y && s.y < o.y + 260 : touches(o, s.x, s.y) || Math.abs(o.x - s.x) < 34 && Math.abs(o.y - s.y) < 26) mud = true; }
            if (!mud) continue;
            s.dead = true; Wpn mb = Wpn.ALL[Wpn.index("MUD BALL")]; fx(Fx.SPLASH, s.x, s.y, 5, s.owner);
            for (int k = 0; k < MUD_DROPS; k++) { Shot m = spawn(mb, s.owner, s.x - 30 + k * 60f / (MUD_DROPS - 1), s.y + rng.r(-8, 8), rng.r(-10, 10) / 10f, rng.r(0, 10) / 10f); if (m != null) m.skip = s.owner; }
        }
    }
    public static final int MUD_DROPS = 6;
    // ---------- STATIC FIELD
    /** La esfera electrocuta a quien entra (cada uno, una vez por STATIC_CD) y desvía las balas comunes, que pasan a ser del dueño. */
    public static final int STATIC_CD = 40;
    void staticField(Robot r) {
        r.staticT--; float cx = r.px, cy = r.py - r.h / 2f, R = r.staticR();
        for (int i = 0; i < r.staticCd.length; i++) if (r.staticCd[i] > 0) r.staticCd[i]--;
        for (Robot o : robots) if (o != r && o.alive() && !r.ally(o) && o.id < r.staticCd.length && r.staticCd[o.id] == 0) { float dx = o.px - cx, dy = o.py - o.h / 2f - cy;
            if (dx * dx + dy * dy < (R + 10) * (R + 10)) { r.staticCd[o.id] = STATIC_CD; int pe = dmgElem; dmgElem = Wpn.E_ELEC; o.damage(this, r.staticW == null ? 8 : r.staticW.dmg, Math.signum(dx + .1f) * 2, -1.5f, r.id, o.px, o.py - o.h / 2f); dmgElem = pe; o.zap(Robot.ZAP_T); Fx f = fx(Fx.ARC, cx, cy, 1, r.id); f.c = o.px; f.d = o.py - o.h / 2f; f.b = 1; } }
        for (Shot s : shots) { if (s.dead || s.owner == r.id || s.w.element != Wpn.E_NORMAL || s.w.radius > 0 || s.w.drone || s.w.trap || s.w.spring) continue;
            float dx = s.x - cx, dy = s.y - cy, d2 = dx * dx + dy * dy; if (d2 > R * R || d2 < 1) continue;
            float d = (float) StrictMath.sqrt(d2), nx = dx / d, ny = dy / d, dot = s.vx * nx + s.vy * ny; if (dot >= 0) continue; // ya va saliendo
            s.vx -= 2 * dot * nx; s.vy -= 2 * dot * ny; s.owner = r.id; s.skip = r.id; s.x = cx + nx * (R + 1); s.y = cy + ny * (R + 1); fx(Fx.ZAP, s.x, s.y, 0, r.id); }
        if (run != null && tick % 10 == 0) for (BaseRun.Foe f : run.foes) if (f.alive && f.hit(cx, cy, R)) { run.hurtAt(this, f, 4); f.stunT = Math.max(f.stunT, 30); }
        hitDrone(cx, cy, R, r.id);
    }
    // ---------- PORTAL GUN
    /** Portales {x, y, dueño, color (0 morado, 1 naranjo), vida}: cada personaje tiene a lo más uno de cada color. */
    public final ArrayList<float[]> portals = new ArrayList<>();
    public static final int PORTAL_LIFE = 480, PORTAL_CD = 36; public static final float PORTAL_RX = 12, PORTAL_RY = 24;
    public void placePortal(int owner, float x, float y) {
        if (owner < 0 || owner >= robots.length) return; Robot r = robots[owner]; int c = r.portalNext; r.portalNext ^= 1;
        for (int i = portals.size() - 1; i >= 0; i--) { float[] p = portals.get(i); if ((int) p[2] == owner && (int) p[3] == c) portals.remove(i); }
        portals.add(new float[]{x, y, owner, c, PORTAL_LIFE}); fx(Fx.TELE, x, y, 1, owner);
    }
    public float[] partner(float[] p) { for (float[] q : portals) if (q != p && q[2] == p[2] && q[3] != p[3]) return q; return null; }
    void portalStep() {
        if (portals.isEmpty()) return;
        for (int i = portals.size() - 1; i >= 0; i--) { float[] p = portals.get(i); if (--p[4] <= 0) portals.remove(i); }
        for (Robot r : robots) { if (r.portalCd > 0) { r.portalCd--; continue; } if (!r.alive() || r.caged != null || r.bubble != null || r.frozenT > 0) continue;
            for (float[] p : portals) { float cy = r.py - r.h / 2f; if (Math.abs(r.px - p[0]) > PORTAL_RX || Math.abs(cy - p[1]) > PORTAL_RY) continue;
                float[] q = partner(p); if (q == null) break;
                int bx = Math.round(q[0]), by = Math.round(q[1] + r.h / 2f); boolean done = false;
                int[] dys = {0, -6, 6, -12, 12, -20, 20}, dxs = {0, -10, 10, -20, 20};
                for (int dx : dxs) { for (int dy : dys) if (r.fits(this, bx + dx, by + dy)) { fx(Fx.TELE, r.px, cy, 0, r.id); r.px = bx + dx; r.py = by + dy; r.rope = 0; r.slideT = 0; r.grounded = false; fx(Fx.TELE, r.px, r.py - r.h / 2f, 1, r.id); done = true; break; } if (done) break; }
                r.portalCd = PORTAL_CD; break; } }
        for (Shot s : shots) { if (s.portalCd > 0) { s.portalCd--; continue; } if (s.dead || s.wait > 0 || s.w.portal || s.iceT > 0 || s.w.cursor) continue;
            if (s.w.pillar || s.w.tesla || s.w.hole || s.w.lavaFlow || s.w.spring || s.w.trap || s.w.wave || s.w.geyser || s.w.strike || s.w.quake || s.w.cube || s.w.iwall || s.w.hurricane || s.w.poison || s.w.cloud || s.w.sand || s.w.whirl && s.bPhase == 1 || s.w.tornado) continue;
            for (float[] p : portals) { if (Math.abs(s.x - p[0]) > PORTAL_RX || Math.abs(s.y - p[1]) > PORTAL_RY) continue; float[] q = partner(p); if (q == null) break;
                float sp = Math.max(.01f, (float) StrictMath.hypot(s.vx, s.vy)); s.x = q[0] + s.vx / sp * 6; s.y = q[1] + s.vy / sp * 6; s.portalCd = PORTAL_CD; fx(Fx.TELE, q[0], q[1], 1, s.owner); break; } }
    }
    /** Hojitas de las lianas que quedaron como madera {x, y, nx, ny}: se dibujan mientras la madera donde nacen siga ahí. */
    public final ArrayList<float[]> leaves = new ArrayList<>();
    void leafStep() { if (tick % 20 != 0) return; for (int i = leaves.size() - 1; i >= 0; i--) { float[] l = leaves.get(i); if (t.at((int) l[0], (int) l[1]) != Terrain.WOOD) leaves.remove(i); } }
    /** FLAME FLY al acabarse: una onda de fuego en círculo, hecha de llamas del FLAMER. */
    public static final int RING_N = 28;
    public void fireRing(float x, float y, int owner) {
        Wpn fl = Wpn.ALL[Wpn.index("FLAMER")];
        for (int k = 0; k < RING_N; k++) { float a = k * 6.2831853f / RING_N, c = (float) StrictMath.cos(a), s = (float) StrictMath.sin(a);
            for (int j = 0; j < 2; j++) { Shot sh = spawn(fl, owner, x + c * (8 + j * 6), y + s * (8 + j * 6), c * (4.2f + j * 1.4f), s * (4.2f + j * 1.4f)); if (sh != null) { sh.life = 34 + j * 6; sh.skip = owner; } } } // al que vuela no lo quema
        fx(Fx.FIRE, x, y, 1, owner); fx(Fx.SMOKE, x, y, 1, owner);
    }
    /** MOTHER EARTH: la liana queda en el escenario como madera verde (con hojas de adorno), salvo donde hay alguien o ya hay terreno. */
    public void vineWood(Shot s) {
        if (t.tex == null || t.locked || s.vineN < 2) return;
        int minx = Integer.MAX_VALUE, miny = minx, maxx = Integer.MIN_VALUE, maxy = maxx;
        for (int i = 0; i + 1 < s.vineN; i++) { float x0 = s.vine[2 * i], y0 = s.vine[2 * i + 1], x1 = s.vine[2 * i + 2], y1 = s.vine[2 * i + 3]; float d = (float) StrictMath.hypot(x1 - x0, y1 - y0); int n = Math.max(1, (int) d);
            for (int j = 0; j <= n; j++) { float cx = x0 + (x1 - x0) * j / n, cy = y0 + (y1 - y0) * j / n;
                for (int yy = (int) cy - Shot.VINE_W; yy <= cy + Shot.VINE_W; yy++) for (int xx = (int) cx - Shot.VINE_W; xx <= cx + Shot.VINE_W; xx++) {
                    if ((xx - cx) * (xx - cx) + (yy - cy) * (yy - cy) > Shot.VINE_W * Shot.VINE_W || xx < 0 || yy < 0 || xx >= t.W || yy >= t.H) continue;
                    int k = t.at(xx, yy); if (k != 0 && k != Terrain.DEBRIS && k != Terrain.DECOR) continue;
                    boolean body = false; for (Robot o : robots) if (o.alive() && o.hits(xx, yy)) { body = true; break; } if (body) continue;
                    float j2 = Pillar.jag(xx / 2, yy / 2); t.set(xx, yy, Terrain.WOOD); t.tex[yy * t.W + xx] = j2 < .4f ? 0xFF3E7A2A : j2 < .8f ? 0xFF4F9134 : 0xFF2F6420;
                    minx = Math.min(minx, xx); maxx = Math.max(maxx, xx); miny = Math.min(miny, yy); maxy = Math.max(maxy, yy); } } }
        for (int i = 2; i < s.vineN; i += Shot.LEAF_EVERY) { int i0 = Math.max(0, i - 1); float x = s.vine[2 * i], y = s.vine[2 * i + 1], tx = x - s.vine[2 * i0], ty = y - s.vine[2 * i0 + 1], tn = Math.max(.01f, (float) StrictMath.hypot(tx, ty)), nx = -ty / tn, ny = tx / tn;
            int side = i / Shot.LEAF_EVERY % 2 == 0 ? 1 : -1; if (t.at((int) x, (int) y) == Terrain.WOOD) leaves.add(new float[]{x, y, nx * side, ny * side}); } // hojitas (solo adorno) pegadas a la madera
        if (minx <= maxx) t.markArea(minx - 10, miny - 10, maxx + 10, maxy + 10);
    }
    /** ROCK PILAR: el pilar sale del suelo bajo la X (o de la superficie, si la X quedó dentro de la tierra), del color de esa plataforma. */
    public static final int XPILAR_W = 34, XPILAR_H = 100;
    public void rockPilar(Shot s) {
        int cx = (int) s.x, gy = (int) s.y, n = 0;
        if (t.solid(cx, gy)) { while (n < 300 && t.solid(cx, gy - 1)) { gy--; n++; } gy--; } // dentro de la tierra: sube hasta la superficie
        else { while (n < 400 && !t.solid(cx, gy + 1)) { gy++; n++; } if (n >= 400) { fx(Fx.CRUMBLE, cx, gy, 8, -1).b = 8; return; } } // sin suelo debajo: nada
        Robot o = s.owner >= 0 && s.owner < robots.length ? robots[s.owner] : null; int dir = o != null && o.px > cx ? -1 : 1;
        Pillar np = new Pillar(cx - XPILAR_W / 2, gy + 1, XPILAR_W, XPILAR_H, 0, s.owner, s.w.dmg, s.w.knock, dir, 2);
        np.color = platformColor(cx, gy + 1);
        for (Pillar under : pillars) if (under.wait == 0 && under.h == under.maxH && under.at(cx, gy + 1)) { fuse(under, np); np.color = under.color; break; }
        pillars.add(np); fx(Fx.SLAM, cx, gy, 1, s.owner);
    }
    /** Color de la plataforma más cercana a (x, y) (0 si no hay colores, como en las bases). */
    int platformColor(int x, int y) {
        if (t.tex == null) return 0;
        for (int d = 0; d <= 12; d++) for (int k = -d; k <= d; k++) { int xx = x + k, yy = y + d; if (xx >= 0 && yy >= 0 && xx < t.W && yy < t.H && t.solid(xx, yy) && t.at(xx, yy) != Terrain.KINETIC) return t.tex[yy * t.W + xx] | 0xFF000000; }
        return 0;
    }
    public void step(int[] in) {
        tick++;
        if (run != null) { in = in.clone(); run.pre(this, in); }
        stepGoo();
        rAcc += robotRate; while (rAcc >= 1) { rAcc -= 1; for (int i = 0; i < robots.length; i++) { Robot r = robots[i]; int ox = r.px; boolean og = r.grounded; float ovy = r.vy;
            r.step(this, i < in.length ? in[i] : 0);
            if (r.burnT > 0) { r.burnMove += Math.min(6, Math.abs(r.px - ox)); if (og && r.vy < -2 && ovy >= -2) r.burnMove += Robot.BURN_JUMP; if (r.burnMove >= Robot.BURN_OUT) r.douse(this); } } } // moverse y saltar apaga
        sAcc += shotRate; while (sAcc >= 1) { sAcc -= 1; for (int i = 0; i < shots.size(); i++) { Shot s = shots.get(i); if (!s.dead) { dmgElem = s.w.element; s.step(this); dmgElem = -1; if (s.w.element == Wpn.E_FIRE) igniteWood(s.x, s.y, 5); if (s.dead && s.w.jet && (s.age + i) % 3 == 0) fx(Fx.JET, s.x, s.y, 0, s.owner).b = s.vx >= 0 ? 1 : -1; } } droneHits(); }
        windPush(); iceWater(); sandMud(); leafStep(); portalStep(); for (Robot r : robots) if (r.alive() && r.staticT > 0) staticField(r); fireIce(); iceSea(); if (!lavas.isEmpty() && anyIce && tick % 4 == 0) for (int[] l : lavas) meltIce(l[0], l[1] - 2, 6, true);
        stepBurns(); if (!powders.isEmpty()) stepPowders(); if (!fogs.isEmpty()) stepFogs(); if (!muds.isEmpty()) stepMuds(); if (!lavas.isEmpty()) stepLavas();
        for (Robot r : robots) if (r.soakT > 0) r.soakT--;
        for (int i = shots.size() - 1; i >= 0; i--) if (shots.get(i).dead) shots.remove(i);
        if (--bonusT <= 0 && bonus.size() < bonusMax && (bonusKinds & 7) != 0) {
            bonusT = (500 + rng.i(400)) * 4 / Math.max(4, bonusMax); // con más premios, salen más seguido
            int n = Integer.bitCount(bonusKinds & 7), pick = rng.i(n), kind = 0; for (int k = 0; k < 3; k++) if ((bonusKinds & 1 << k) != 0 && pick-- == 0) { kind = k; break; }
            int[] p = freeSpot(null); Bonus b = new Bonus(); b.x = p[0]; b.y = p[1] - 30; b.kind = kind; bonus.add(b);
        }
        if (!pillars.isEmpty()) stepPillars();
        if (run != null) run.post(this);
        moveProps();
        if (tick % 20 == 0) support();
        for (Prop p : props) if (p.hitT > 0) p.hitT--;
        for (int i = bonus.size() - 1; i >= 0; i--) {
            Bonus b = bonus.get(i); if (--b.life <= 0) { bonus.remove(i); continue; }
            b.vy = Math.min(5, b.vy + .2f); float ny = b.y + b.vy;
            if (t.solid((int) b.x, (int) ny)) b.vy = 0; else b.y = ny;
            for (Robot r : robots) if (r.alive() && Math.abs(r.px - b.x) < 16 && b.y > r.py - r.h - 8 && b.y < r.py + 8) {
                if (b.kind == 0) r.heal(r.maxHp * .4f);
                else if (b.kind == 1) r.lives++; // vida extra
                else { int[] ok = Wpn.enabled(); r.pendWpn = ok.length == 0 ? -1 : ok[rng.i(ok.length)]; r.wpnT = Robot.PEND_TIME; } // caja de arma: el jugador elige dónde ponerla
                fx(Fx.PICK, b.x, b.y, b.kind, r.id); bonus.remove(i); break;
            }
        }
    }
    /** Huella del estado: en el modo online detectará desincronizaciones. */
    public int hash() {
        int h = rng.s ^ tick;
        for (Robot r : robots) h = h * 31 + r.px * 7 + r.py * 13 + (int) (r.hp * 16) + r.lives + Float.floatToIntBits(r.vx) + r.armor;
        h = h * 31 + shots.size() + water;
        if (woodDmg != null) { int s = 0; for (int i = 0; i < woodDmg.length; i++) s += woodDmg[i] * (i + 1); h = h * 31 + s; }
        for (Shot s : shots) h = h * 31 + Float.floatToIntBits(s.x) + 7 * Float.floatToIntBits(s.y);
        for (Prop p : props) h = h * 31 + Float.floatToIntBits(p.hp) + p.x * 17 + p.y * 3;
        for (Robot r : robots) h = h * 31 + r.stunT + 3 * r.thrownT + 5 * Float.floatToIntBits(r.vy) + 7 * r.cageHits + 11 * r.burnT + Float.floatToIntBits(r.burnMove);
        for (int[] f : fires) h = h * 31 + f[0] * 7 + f[1] * 13 + f[2];
        for (int[] p : powders) h = h * 31 + p[0] * 7 + p[1] * 13 + p[2];
        for (int[] p : fogs) h = h * 31 + p[0] * 7 + p[1] * 13 + p[3] + 17 * p[5];
        for (int[] p : lavas) h = h * 31 + p[0] * 7 + p[1] * 13 + p[2];
        for (int[] p : muds) h = h * 31 + p[0] * 7 + p[1] * 13 + p[2];
        for (Robot r : robots) h = h * 31 + (r.whirl != null ? 1 + Float.floatToIntBits(r.whirlY) : 0) + 3 * r.soakT + (r.goo ? 5 : 0);
        if (run != null) h = h * 31 + run.hash();
        for (Pillar p : pillars) h = h * 31 + p.h + 7 * p.life + 13 * p.x + 17 * p.solid;
        return h;
    }
}
