package com.wap.core;
/** Un proyectil en vuelo. */
public final class Shot {
    public Wpn w; public int owner, age, hops, life, wait; public float x, y, vx, vy; public boolean stuck, dead;
    /** Dron: controles de su piloto en este cuadro y el anterior, enfriamiento de los misiles y rumbo. */
    public int ctl, ctlPrev, cool; public float ang;
    /** Cuánto gira el dron por cuadro (radianes) y cada cuántos cuadros dispara un misil. */
    public static final float DRONE_TURN = .085f; public static final int DRONE_COOL = 12;
    /** FLAME TOWER: distancia entre llamas. BOOBLE SEAL: radio con alguien adentro, golpes para romperla, daño cada cuántos cuadros. */
    public static final float TOWER_GAP = 24, BUBBLE_R = 32; public static final int BUBBLE_HITS = 7, BUBBLE_TICK = 20;
    /** BOOBLE SEAL: a quién tiene atrapado (-1 nadie). */
    /** PLASMA BOOMERANG: vuela como un bumerán: sale hacia la mira girando, se curva hacia arriba (fase 0 de ida, 1 de vuelta por el otro lado de la curva)
     *  y al final busca a quien lo lanzó (fase 2). Si choca con una pared se devuelve. No le hace daño a él. Pega una vez por fase a cada uno. */
    public int bPhase, bHits; public float bcx, bcy, bx0, spin; public final java.util.ArrayList<Object> bFoes = new java.util.ArrayList<>();
    /** Largo de la curva (adelante), ancho (hacia arriba) y velocidad. */
    public static final float BOOM_OUT = 210, BOOM_R = 80, BOOM_V = 7; public static final int BOOM_MAX = 420;
    float bux, buy, bth; // dirección de lanzamiento y avance por la curva (0 a pi)
    void boomerMove(World g) {
        if (age == 1) { float n = Math.max(.01f, (float) StrictMath.hypot(vx, vy)); bux = vx / n; buy = vy / n; bcx = x; bcy = y; bth = 0; ang = bux >= 0 ? 1 : -1; }
        int dir = ang < 0 ? -1 : 1; spin += .5f * dir;
        float ox = x, oy = y;
        if (bPhase < 2) {
            float px = dir > 0 ? buy : -buy, py = dir > 0 ? -bux : bux; // perpendicular hacia arriba (girada hacia el lado de la curva)
            if (py > 0) { px = -px; py = -py; }
            float A = BOOM_OUT, B = BOOM_R, sp = (float) StrictMath.hypot(A * StrictMath.cos(bth), B * .5f * StrictMath.sin(bth));
            bth += BOOM_V / Math.max(30, sp);
            float al = A * (float) StrictMath.sin(Math.min(bth, (float) Math.PI)), pe = B * .5f * (1 - (float) StrictMath.cos(Math.min(bth, (float) Math.PI)));
            x = bcx + bux * al + px * pe; y = bcy + buy * al + py * pe;
            if (bPhase == 0 && bth >= Math.PI / 2) { bPhase = 1; bHits = 0; bFoes.clear(); }
            if (bth >= Math.PI || g.t.solid((int) x, (int) y)) { if (g.t.solid((int) x, (int) y)) { x = ox; y = oy; g.fx(Fx.TRAP, x, y, 1, owner); } bPhase = 2; bHits = 0; bFoes.clear(); }
        } else {
            Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null;
            if (o == null || !o.alive()) { dead = true; g.fx(Fx.TRAP, x, y, 2, owner); return; }
            float dx = o.px - x, dy = o.py - o.h / 2f - y, d = (float) StrictMath.hypot(dx, dy);
            if (d < 14) { dead = true; g.fx(Fx.TRAP, x, y, 2, owner); return; } // lo atrapa de vuelta
            x += dx / d * BOOM_V * 1.15f; y += dy / d * BOOM_V * 1.15f;
        }
        vx = x - ox; vy = y - oy;
        if (age > BOOM_MAX) { dead = true; return; }
        for (Robot r : g.robots) { if (!r.alive() || r.id == owner || (bHits & 1 << r.id) != 0) continue;
            if (Math.abs(r.px - x) < Robot.HW + 6 && y > r.py - r.h - 6 && y < r.py + 4) { bHits |= 1 << r.id; r.damage(g, w.dmg, Math.signum(vx == 0 ? dir : vx) * w.knock, -1.5f, owner, x, y); } }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && !bFoes.contains(f) && Math.abs(f.x - x) < f.hw + 6 && y > f.top() - 6 && y < f.y + 4) { bFoes.add(f); g.run.hurtAt(g, f, w.dmg); }
    }
    /** ICE THROW: cubo de hielo mediano delante de quien lo lanza. Quieto, cae al suelo. Al empujarlo (de lado, desde abajo saltando o cayéndole encima)
     *  sale disparado al lado contrario; al chocar con un rival se rompe y le quita 100 (no al que lo empujó); contra una pared se rompe. */
    public static final float CUBE_HALF = 14, CUBE_V = 10; public static final int CUBE_IDLE = 600, CUBE_FLY = 120;
    void cubeMove(World g) {
        float hc = CUBE_HALF;
        if (age == 1) { Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; int f = o != null && o.facing < 0 ? -1 : 1;
            if (o != null) { x = o.px + f * (Robot.HW + hc + 6); y = o.py - o.h / 2f; } if (g.t.solid((int) x, (int) y)) { x = o != null ? o.px : x; } vx = vy = 0; held = -1; bPhase = 0; g.fx(Fx.ICE, x, y, 1, owner); }
        if (bPhase == 0) { // quieto: cae y espera que lo empujen
            if (age > CUBE_IDLE) { shatter(g); return; }
 // queda suspendido en el aire: se puede empujar en las 4 direcciones
            if (g.wet(y - hc * .2f)) y -= 1.5f; // en el agua flota: sube hasta quedar medio hundido
            for (Robot r : g.robots) {
                if (!r.alive() || Math.abs(r.px - x) > hc + Robot.HW + 2 || r.py < y - hc - 1 || r.py - r.h > y + hc + 1) continue;
                int dx = 0, dy = 0; float sx = Math.signum(x - r.px);
                if (r.py <= y - hc + 5 && r.vy > 1) dy = 1; // le cae encima: sale hacia abajo
                else if (r.py - r.h >= y + hc - 7 && r.vy < -1) dy = -1; // lo golpea saltando desde abajo: sale hacia arriba
                else if (sx * r.vx > .3f) dx = (int) sx; // lo empuja de lado
                else { if (r.py > y - hc + 5 && r.py - r.h < y + hc - 7) r.px = Math.round(x - sx * (hc + Robot.HW + 1)); continue; } // quieto al lado: no lo atraviesa
                vx = dx * CUBE_V; vy = dy * CUBE_V; bPhase = 1; held = r.id; hops = 0; g.fx(Fx.ICE, x, y, 0, r.id); break;
            }
            return;
        }
        if (++hops > CUBE_FLY) { shatter(g); return; }
        for (int k = 0; k < 2; k++) { x += vx / 2; y += vy / 2;
            float fx = x + Math.signum(vx) * hc, fy = y + Math.signum(vy) * hc;
            if (g.t.solid((int) fx, (int) fy) || g.t.solid((int) (vx != 0 ? fx : x - hc + 2), (int) (vy != 0 ? fy : y - hc + 2)) || g.t.solid((int) (vx != 0 ? fx : x + hc - 2), (int) (vy != 0 ? fy : y + hc - 2))) { x -= vx / 2; y -= vy / 2; shatter(g); return; }
            for (Robot r : g.robots) if (r.alive() && r.id != held && Math.abs(r.px - x) < hc + Robot.HW && r.py > y - hc && r.py - r.h < y + hc) {
                r.damage(g, w.dmg, Math.signum(vx) * w.knock, vy != 0 ? Math.signum(vy) * 3 : -2, held, x, y); shatter(g); return; }
            if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < hc + f.hw && f.y > y - hc && f.top() < y + hc) { g.run.hurtAt(g, f, w.dmg); shatter(g); return; }
        }
    }
    /** ICE WALL: pilar de hielo (26 × 72) que sale del suelo con vapor y es sólido. Tiene física: cae y se desliza.
     *  Al empujarlo arranca y acelera solo hasta la velocidad del ICE THROW; contra una pared se rompe; a un rival lo golpea (100) y se rompe. */
    public static final int WALL_W = 26, WALL_H = 72, WALL_LIFE = 600; public static final float WALL_ACC = .25f;
    public int wallH; float wpx, wpy; int wph = -1; boolean placed; // placed: lo puso el ICE BRICE donde chocó (no junto a su dueño)
    public void wallPaint(World g, boolean on) {
        int x0 = Math.round(on ? x : wpx) - WALL_W / 2, b = Math.round(on ? y : wpy), hh = on ? wallH : wph; if (hh <= 0) return;
        for (int yy = b - hh; yy < b; yy++) for (int xx = x0; xx < x0 + WALL_W; xx++) { int k = g.t.at(xx, yy); if (on) { if (k == 0 || k == Terrain.DEBRIS || k == Terrain.DECOR) g.t.set(xx, yy, Terrain.KINETIC); } else if (k == Terrain.KINETIC) g.t.set(xx, yy, 0); }
        if (on) { wpx = x; wpy = y; wph = wallH; }
    }
    void wallMove(World g) {
        if (age == 1) { Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; int f = o != null && o.facing < 0 ? -1 : 1;
            if (o != null && !placed) { x = o.px + f * (Robot.HW + WALL_W / 2 + 10); y = o.py - 30; }
            int n = 0; while (n < 200 && !g.t.solid((int) x, (int) y + 1)) { y++; n++; } while (g.t.solid((int) x, (int) y) && n-- > -60) y--; y += 1; // base en el suelo
            vx = vy = 0; held = -1; bPhase = 0; g.fx(Fx.STEAM, x, y, 1, owner); }
        if (age > WALL_LIFE) { wallPaint(g, false); dead = true; g.fx(Fx.ICE, x, y - WALL_H / 2f, 2, owner); g.fx(Fx.STEAM, x, y, 0, owner); return; }
        wallPaint(g, false);
        if (wallH < WALL_H) { wallH = Math.min(WALL_H, wallH + 6); if (age % 3 == 0) g.fx(Fx.STEAM, x, y, 0, owner);
            for (Robot r : g.robots) if (r.alive() && Math.abs(r.px - x) < WALL_W / 2 + Robot.HW && r.py > y - wallH - 3 && r.py - r.h < y) r.py = Math.round(y - wallH); } // lo sube encima
        int hw = WALL_W / 2;
        if (g.wet(y - wallH * .4f)) { vy = 0; if (!g.t.solid((int) x, (int) (y - wallH - 2))) y -= 1.5f; } // el muro de hielo flota: sube hasta quedar con un 40 % bajo el agua
        else if (!g.t.solid((int) x - hw + 2, (int) y) && !g.t.solid((int) x + hw - 2, (int) y)) { vy = Math.min(8, vy + .4f); for (int k = 0; k < (int) Math.ceil(vy); k++) { if (g.t.solid((int) x, (int) y)) { vy = 0; break; } y++; } } else vy = 0; // cae
        if (bPhase == 0) { // quieto: lo empujan caminando contra él
            for (Robot r : g.robots) { if (!r.alive() || r.py <= y - wallH + 2 || r.py - r.h >= y) continue; float d = r.px - x;
                boolean pushR = d < 0 && -d <= hw + Robot.HW + 2 && (r.prev & Input.RIGHT) != 0, pushL = d > 0 && d <= hw + Robot.HW + 2 && (r.prev & Input.LEFT) != 0;
                if (pushR || pushL) { vx = pushR ? 1.5f : -1.5f; bPhase = 1; held = r.id; g.fx(Fx.ICE, x, y - WALL_H / 2f, 0, r.id); break; } }
        } else { // deslizándose: acelera hasta la velocidad del ICE THROW
            vx = Math.signum(vx) * Math.min(CUBE_V, Math.abs(vx) + WALL_ACC); int dir = vx > 0 ? 1 : -1;
            for (int k = 0; k < (int) Math.ceil(Math.abs(vx)); k++) {
                float step = Math.min(1, Math.abs(vx) - k), fx2 = x + dir * (hw + step);
                boolean wall = false; for (int yy = (int) y - wallH + 2; yy < (int) y - 3; yy += 6) if (g.t.solid((int) fx2, yy) && g.t.at((int) fx2, yy) != Terrain.KINETIC) { wall = true; break; }
                if (wall) { dead = true; g.fx(Fx.ICE, x, y - WALL_H / 2f, 2, held); g.fx(Fx.ICE, x, y - WALL_H / 4f, 2, held); return; }
                x += dir * step;
                for (Robot r : g.robots) if (r.alive() && r.id != held && Math.abs(r.px - x) < hw + Robot.HW && r.py > y - wallH && r.py - r.h < y) { r.damage(g, w.dmg, dir * w.knock, -2, held, x, y - 30); dead = true; g.fx(Fx.ICE, x, y - WALL_H / 2f, 2, held); g.fx(Fx.ICE, x, y - WALL_H / 4f, 2, held); return; }
                if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < hw + f.hw && f.y > y - wallH && f.top() < y) { g.run.hurtAt(g, f, w.dmg); dead = true; g.fx(Fx.ICE, x, y - WALL_H / 2f, 2, held); return; }
            }
            for (Robot r : g.robots) if (r.alive() && Math.abs(r.px - x) < hw + Robot.HW && Math.abs(r.py - (y - wallH)) < 4) r.px += Math.round(vx); // lleva al que va encima
        }
        wallPaint(g, true);
    }
    /** POISON WATER: burbuja de agua envenenada que flota despacio y se deforma; dura 10 s y revienta. Quien está adentro (no quien la lanzó) se mueve muy lento y pierde 5 por segundo. */
    public static final float POISON_R = 34; public static final int POISON_LIFE = 600, POISON_TICK = 60, POISON_DMG = 5;
    void poisonMove(World g) {
        if (age > POISON_LIFE) { dead = true; for (Robot r : g.robots) if (r.goo) { r.goo = false; r.soak(g); } g.fx(Fx.POISON, x, y, 0, owner); return; }
        float nx = x + vx, ny = y + (float) StrictMath.sin(age * .05f) * .3f;
        if (!g.t.solid((int) (nx + Math.signum(vx) * POISON_R * .8f), (int) ny)) x = nx; else vx = 0;
        if (!g.t.solid((int) x, (int) (ny + POISON_R * .8f)) && !g.t.solid((int) x, (int) (ny - POISON_R * .8f))) y = ny;
        vx *= .985f; vy = 0;
    }
    /** VACUUM: avanza un poco, se queda 4 s y chupa balas (de cualquiera), niebla y fuego cercanos. */
    public static final float VAC_R = 90; public static final int VAC_LIFE = 240;
    void vacuumMove(World g) {
        if (age > VAC_LIFE) { dead = true; g.fx(Fx.GUST, x, y, 0, owner); return; }
        if (!g.t.solid((int) (x + vx), (int) y)) x += vx; vx *= .9f; if (age % 50 == 1) g.fx(Fx.GUST, x, y, 2, owner);
        absorb(g, VAC_R, VAC_R * .45f, 1.2f);
        pullBodies(g, VAC_R, .7f, 30, 1);
        for (int i = g.fogs.size() - 1; i >= 0; i--) { int[] f = g.fogs.get(i); if ((f[0] - x) * (f[0] - x) + (f[1] - y) * (f[1] - y) < VAC_R * VAC_R) { f[0] += Math.signum(x - f[0]) * 3; f[1] += Math.signum(y - f[1]) * 3; if (Math.abs(f[0] - x) < 10 && Math.abs(f[1] - y) < 10) g.fogs.remove(i); } } // chupa la niebla
        for (int i = g.fires.size() - 1; i >= 0; i--) { int[] f = g.fires.get(i); if (Math.abs(f[0] - x) < VAC_R && Math.abs(f[1] - y) < VAC_R) { g.fires.remove(i); g.fx(Fx.FIRE, f[0], f[1], 1, -1); } } // y el fuego
        for (Robot r : g.robots) if (r.burnT > 0 && Math.abs(r.px - x) < VAC_R && Math.abs(r.py - r.h / 2f - y) < VAC_R) r.douse(g);
        swallowLists(g, VAC_R * .6f);
    }
    /** GEYSER: cae al suelo y queda burbujeando 2 s; luego sale un chorro hacia arriba que lanza y moja a quien esté encima. */
    public static final int GEY_WAIT = 120, GEY_SPOUT = 45; public static final float GEY_H = 150;
    void geyserMove(World g) {
        if (bPhase == 0) { vy += .3f; float nx = x + vx, ny = y + vy;
            if (g.t.solid((int) nx, (int) y)) { vx = 0; nx = x; }
            if (g.t.solid((int) nx, (int) ny) || age > 200) { x = nx; while (!g.t.solid((int) x, (int) y + 1) && y < g.t.H - 2) y++; while (g.t.solid((int) x, (int) y) && y > 2) y--; bPhase = 1; hops = 0; vx = vy = 0; g.fx(Fx.SPLASH, x, y, 2, owner); return; }
            x = nx; y = ny; return; }
        hops++;
        if (bPhase == 1) { if (hops >= GEY_WAIT) { bPhase = 2; hops = 0; g.fx(Fx.WAVE, x, y - 20, 30, owner).b = 0; } return; }
        if (hops > GEY_SPOUT) { dead = true; g.fx(Fx.JET, x, y - GEY_H, 0, owner); return; }
        for (Robot r : g.robots) if (r.alive() && Math.abs(r.px - x) < 18 && r.py > y - GEY_H && r.py - r.h < y + 2 && (bHits & 1 << r.id) == 0) {
            bHits |= 1 << r.id; if (r.id != owner) r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - 20); r.vy = -13; r.grounded = false; if (r.id != owner) { r.thrownT = 40; r.thrownBy = owner; } r.soak(g); }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.thrownT == 0 && Math.abs(f.x - x) < 18 + f.hw && f.y > y - GEY_H && f.top() < y + 2) g.run.launchFoe(g, f, 0, w.dmg);
    }
    /** RAIN CLOUD: nube verde sobre el rival más cercano que lo sigue 5 s; su lluvia ácida moja y quita vida (w.dmg cada CLOUD_TICK) a quien esté debajo (no a quien la lanzó) y apaga el fuego. */
    public static final int CLOUD_TICK = 15;
    public static final int CLOUD_LIFE = 300; public static final float CLOUD_W = 34;
    public static final float CLOUD_SEEK = 400;
    void cloudMove(World g) {
        Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null;
        if (age == 1) { ang = o != null && o.facing < 0 ? -1 : 1; if (o != null) { x = o.px + ang * 30; y = o.py - 110; } }
        if (age > CLOUD_LIFE) { dead = true; g.fx(Fx.STEAM, x, y, 1, owner); return; }
        if (blownT > 0) blownT--; else {
        Robot t = null; float best = CLOUD_SEEK; for (Robot r : g.robots) if (r.alive() && r.id != owner) { float d = Math.abs(r.px - x) + Math.abs(r.py - 110 - y) * .5f; if (d < best) { best = d; t = r; } }
        if (t != null) { float tx = t.px, ty = t.py - 110; x += Math.max(-3.5f, Math.min(3.5f, tx - x)); y += Math.max(-3, Math.min(3, ty - y)); held = t.id; } // sigue al rival más cercano
        else if (!g.t.solid((int) (x + ang * 30), (int) y)) x += ang * 2.5f; } // si no hay nadie cerca, va derecho hacia donde se disparó
        for (Robot r : g.robots) if (r.alive() && r.id != owner && Math.abs(r.px - x) < CLOUD_W && r.py > y && r.py < y + 260 && g.sight(x, y + 10, r.px, r.py - r.h)) { r.soak(g);
            if (age % CLOUD_TICK == 0) { float ovx = r.vx, ovy = r.vy; r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - r.h); r.vx = ovx; r.vy = ovy; } } // lluvia ácida: quita de a poco, sin empujar
        if (g.run != null && age % CLOUD_TICK == 0) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < CLOUD_W && f.y > y && f.y < y + 260) g.run.hurtAt(g, f, w.dmg);
        for (int i = g.fires.size() - 1; i >= 0; i--) { int[] f = g.fires.get(i); if (Math.abs(f[0] - x) < CLOUD_W && f[1] > y && f[1] < y + 260) g.fires.remove(i); }
    }
    /** BOULDER: roca grande que rueda por el suelo (sube escalones chicos, cae por los bordes), golpea una vez a cada rival y rompe madera y cajas. */
    public static final float BOULDER_R = 16; public static final int BOULDER_LIFE = 360;
    void boulderMove(World g) {
        float R = BOULDER_R; if (age == 1) { ang = vx >= 0 ? 1 : -1; Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; if (o != null) { ang = o.facing < 0 ? -1 : 1; x = o.px + ang * (Robot.HW + R + 4); y = o.py - R; } }
        int dir = ang < 0 ? -1 : 1; spin += dir * .25f;
        if (age > BOULDER_LIFE) { dead = true; g.fx(Fx.ROCKS, x, y, 2, owner); return; }
        vy = Math.min(8, vy + .35f); for (int k = 0; k < (int) Math.ceil(vy); k++) { if (g.t.solid((int) x, (int) (y + R)) || g.t.solid((int) (x - R * .6f), (int) (y + R - 2)) || g.t.solid((int) (x + R * .6f), (int) (y + R - 2))) { vy = 0; break; } y++; }
        for (int k = 0; k < 4; k++) { float nx = x + dir;
            if (g.t.solid((int) (nx + dir * R), (int) (y + R * .4f)) || g.t.solid((int) (nx + dir * R), (int) y)) { int up = 0; while (up < 10 && (g.t.solid((int) (nx + dir * R), (int) (y + R * .4f - up)))) up++; // escalón: lo sube
                if (up >= 10 || g.t.solid((int) (nx + dir * R), (int) (y - R * .5f - up))) { g.hitWood(nx + dir * R, y, 30); if (g.t.solid((int) (nx + dir * R), (int) y)) { dead = true; g.fx(Fx.ROCKS, x, y, 2.5f, owner); return; } } else y -= up; }
            x = nx; }
        for (Robot r : g.robots) if (r.alive() && r.id != owner && (bHits & 1 << r.id) == 0 && Math.abs(r.px - x) < R + Robot.HW && r.py > y - R && r.py - r.h < y + R) { bHits |= 1 << r.id; r.damage(g, w.dmg, dir * w.knock, -3, owner, x, y); }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && !bFoes.contains(f) && Math.abs(f.x - x) < R + f.hw && f.y > y - R && f.top() < y + R) { bFoes.add(f); g.run.hurtAt(g, f, w.dmg); }
        for (Prop p : g.props) if (!p.gone && x + R > p.x && x - R < p.x + p.w && y + R > p.y && y - R < p.y + p.h) g.hurt(p, 60); // rompe cajas
        vx = dir * 4;
    }
    /** MAGNET: imán proyectil que va hacia el rival más cercano (dobla de a poco); en el camino atrae y se traga las balas, misiles y bombas (armas normales) de los rivales. Al pegar quita 20. */
    public static final float MAG_R = 120, MAG_V = 4.2f; public static final int MAG_LIFE = 360;
    void magnetMove(World g) {
        if (age > MAG_LIFE) { dead = true; g.fx(Fx.ZAP, x, y, 1, owner); return; }
        float tx = 0, ty = 0, best = 1e9f;
        for (Robot r : g.robots) if (r.alive() && r.id != owner) { float d = (float) StrictMath.hypot(r.px - x, r.py - r.h / 2f - y); if (d < best) { best = d; tx = r.px; ty = r.py - r.h / 2f; } }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive) { float fy = (f.y + f.top()) / 2f, d = (float) StrictMath.hypot(f.x - x, fy - y); if (d < best) { best = d; tx = f.x; ty = fy; } }
        if (age == 1 && vx == 0 && vy == 0) vx = MAG_V;
        if (best < 1e9f) { float dx = tx - x, dy = ty - y, d = Math.max(1, (float) StrictMath.hypot(dx, dy)); vx += dx / d * .35f; vy += dy / d * .35f; } // busca al más cercano
        float sp = (float) StrictMath.hypot(vx, vy); if (sp > MAG_V) { vx = vx / sp * MAG_V; vy = vy / sp * MAG_V; }
        float nx = x + vx, ny = y + vy; if (g.t.solid((int) nx, (int) ny)) { dead = true; g.fx(Fx.ZAP, x, y, 1, owner); return; } x = nx; y = ny;
        for (Robot r : g.robots) if (r.alive() && r.id != owner && r.hits(x, y)) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); dead = true; g.fx(Fx.ZAP, x, y, 1, owner); return; }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.hit(x, y, 6)) { g.run.hurtAt(g, f, w.dmg); dead = true; g.fx(Fx.ZAP, x, y, 1, owner); return; }
        for (Shot o : g.shots) if (o != this && !o.dead && o.wait == 0 && o.owner != owner && o.w.element == Wpn.E_NORMAL && !o.w.cube && !o.w.trap) {
            float dx = x - o.x, dy = y - o.y, d = (float) StrictMath.hypot(dx, dy); if (d > MAG_R) continue;
            if (d < 20) { o.dead = true; g.fx(Fx.ZAP, o.x, o.y, 2, owner); continue; }
            o.vx += dx / d * 2.4f; o.vy += dy / d * 2.4f; o.stuck = false; }
    }
    /** Baja hasta el suelo: queda en el último píxel libre sobre él. */
    void settle(World g) { int n = 0; while (n < 260 && !g.t.solid((int) x, (int) y + 1) && y < g.t.H - 2) { y++; n++; } while (g.t.solid((int) x, (int) y) && y > 2) y--; }
    /** Cae (con gravedad) hasta tocar el suelo; true al aterrizar. */
    boolean land(World g) {
        vy = Math.min(9, vy + .3f); float nx = x + vx, ny = y + vy;
        if (g.t.solid((int) nx, (int) y)) { vx = 0; nx = x; }
        if (g.t.solid((int) nx, (int) ny) || age > 240) { x = nx; settle(g); vx = vy = 0; return true; }
        x = nx; y = ny; if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true; return false;
    }
    // ---------- LAVA BUCKET
    /** El balde se vuelca: dos ríos de lava, uno hacia cada lado (la pendiente decide hacia dónde corren). */
    void lavaPour(World g) { settle(g); for (int d = -1; d <= 1; d += 2) g.spawn(w.splinter, owner, x, y, d, 0); g.fx(Fx.LAVA, x, y, 0, owner); }
    public static final int LAVA_FLOW = 110;
    /** La punta del río de lava: corre pegada al suelo, prefiere bajar, sube escalones de 3 px y se detiene contra una pared. Va dejando lava (World.lavas). */
    void lavaFlowMove(World g) {
        if (age == 1) { ang = vx >= 0 ? 1 : -1; settle(g); bcx = x; bcy = y; g.lavaAt(x, y, owner); }
        if (age > LAVA_FLOW || g.wet(y)) { dead = true; return; }
        int dir = ang < 0 ? -1 : 1;
        if (!g.t.solid((int) x, (int) y + 1)) { vy = Math.min(6, vy + .4f); for (int k = 0; k < (int) Math.ceil(vy); k++) { if (g.t.solid((int) x, (int) y + 1)) { vy = 0; break; } y++; drip(g); } } // al caer deja un hilo continuo
        else { vy = 0;
            if (hops == 0 && age % 6 == 0) { int a = Shot.ground(g, x + dir * 8, y), b = Shot.ground(g, x - dir * 8, y); if (b > 0 && a > 0 && b > a) { ang = -ang; dir = -dir; hops = 1; } } // la pendiente baja al otro lado: da la vuelta (una vez)
            for (int k = 0; k < (age % 2 == 0 ? 2 : 1); k++) {
                if (g.t.solid((int) x + dir, (int) y)) { int up = 0; while (up < 4 && g.t.solid((int) x + dir, (int) y - up)) up++; if (up >= 4) { if (hops == 0) { ang = -ang; dir = -dir; hops = 1; } else { dead = true; return; } break; } y -= up; }
                x += dir; drip(g); if (!g.t.solid((int) x, (int) y + 1)) break; } }
        if (age % 4 == 0) g.igniteWood(x + dir * 4, y + 2, 6);
    }
    /** La lava queda en una línea continua: un trozo cada 2 px recorridos (bcx, bcy: dónde quedó el último). */
    void drip(World g) { if (Math.abs(x - bcx) + Math.abs(y - bcy) >= 2) { g.lavaAt(x, y, owner); bcx = x; bcy = y; } }
    // ---------- SNOWBALL
    public static final int SNOW_LIFE = 320; public static final float SNOW_R0 = 6, SNOW_R1 = 22;
    /** Rueda por el suelo y crece; al tocar a un rival le pega más mientras más recorrió y lo deja atascado en nieve. Contra una pared se deshace. */
    void snowMove(World g) {
        Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null;
        if (age == 1) { ang = o != null && o.facing < 0 ? -1 : vx < 0 ? -1 : 1; if (o != null) { x = o.px + ang * (Robot.HW + 10); y = o.py - SNOW_R0 - 1; } size = SNOW_R0; }
        float R = size; int dir = ang < 0 ? -1 : 1; spin += dir * .3f * 6 / R;
        if (age > SNOW_LIFE) { snowBurst(g); return; }
        vy = Math.min(8, vy + .35f); for (int k = 0; k < (int) Math.ceil(vy); k++) { if (g.t.solid((int) x, (int) (y + R)) || g.t.solid((int) (x - R * .6f), (int) (y + R - 2)) || g.t.solid((int) (x + R * .6f), (int) (y + R - 2))) { vy = 0; break; } y++; }
        for (int k = 0; k < 3; k++) { float nx = x + dir;
            if (g.t.solid((int) (nx + dir * R), (int) (y + R * .5f)) || g.t.solid((int) (nx + dir * R), (int) y)) { int up = 0; while (up < 8 && g.t.solid((int) (nx + dir * R), (int) (y + R * .5f - up))) up++;
                if (up >= 8 || g.t.solid((int) (nx + dir * R), (int) (y - R * .5f - up))) { snowBurst(g); return; } y -= up; }
            if (g.t.solid((int) x, (int) (y - R))) { y += 1; }
            x = nx; hops++; }
        float nr = Math.min(SNOW_R1, SNOW_R0 + hops * .06f); if (nr > size) { float d = nr - size; int up = 0; while (up < (int) Math.ceil(d) + 1 && g.t.solid((int) x, (int) (y + nr))) { y--; up++; } size = nr; R = nr; } // crece y no se hunde
        float dmg = Math.min(60, w.dmg + hops * .12f);
        for (Robot r : g.robots) if (r.alive() && r.id != owner && Math.abs(r.px - x) < R + Robot.HW && r.py > y - R && r.py - r.h < y + R) {
            if (r.burnT > 0) r.douse(g); r.damage(g, dmg, dir * w.knock * (.6f + R / SNOW_R1), -2, owner, x, y); r.snowIn(g); snowBurst(g); return; }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < R + f.hw && f.y > y - R && f.top() < y + R) { g.run.hurtAt(g, f, dmg); g.run.freeze(g, f); snowBurst(g); return; }
        for (Prop p : g.props) if (!p.gone && x + R > p.x && x - R < p.x + p.w && y + R > p.y && y - R < p.y + p.h) { g.hurt(p, dmg); snowBurst(g); return; }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    void snowBurst(World g) { dead = true; g.fx(Fx.SNOW, x, y, 0, owner).b = size; }
    // ---------- TESLA COIL
    public static final int TESLA_LIFE = 360, TESLA_EVERY = 40; public static final float TESLA_R = 180, TESLA_H = 36;
    /** Cae y se planta en el suelo; cada TESLA_EVERY cuadros lanza un rayo al rival (o enemigo) más cercano que esté a la vista. */
    void teslaMove(World g) {
        if (bPhase == 0) { if (land(g)) { bPhase = 1; hops = 0; g.fx(Fx.TESLA, x, y, 0, owner); } return; }
        if (!g.t.solid((int) x, (int) y + 1)) { bPhase = 0; return; } // le quitaron el suelo: vuelve a caer
        if (++hops > TESLA_LIFE) { dead = true; g.fx(Fx.ZAP, x, y - TESLA_H, 1, owner); return; }
        if (hops % TESLA_EVERY != 0) return;
        float tx = x, ty = y - TESLA_H, best = TESLA_R; Robot tr = null; BaseRun.Foe tf = null;
        for (Robot r : g.robots) if (r.alive() && r.id != owner) { float d = (float) StrictMath.hypot(r.px - tx, r.py - r.h / 2f - ty); if (d < best && g.sight(tx, ty, r.px, r.py - r.h / 2f)) { best = d; tr = r; } }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive) { float fy = (f.y + f.top()) / 2f, d = (float) StrictMath.hypot(f.x - tx, fy - ty); if (d < best && g.sight(tx, ty, f.x, fy)) { best = d; tf = f; tr = null; } }
        if (tr == null && tf == null) return;
        float ex = tr != null ? tr.px : tf.x, ey = tr != null ? tr.py - tr.h / 2f : (tf.y + tf.top()) / 2f;
        if (tr != null) { float ovx = tr.vx, ovy = tr.vy; tr.damage(g, w.dmg, 0, 0, owner, ex, ey); tr.vx = ovx; tr.vy = ovy; tr.knockT = 0; tr.zap(Robot.ZAP_T / 2); } // aturde sin empujar: sigue a su alcance
        else { g.run.hurtAt(g, tf, w.dmg); tf.stunT = Math.max(tf.stunT, Robot.BOLT_STUN / 2); }
        Fx f = g.fx(Fx.ARC, tx, ty, 2, owner); f.c = ex; f.d = ey; f.b = 1;
    }
    // ---------- BLACK HOLE BOMB
    public static final int HOLE_LIFE = 120; public static final float HOLE_R = 130;
    /** El agujero negro: 2 s chupando rivales, balas, cajas y enemigos; en el centro quita vida. */
    void holeMove(World g) {
        if (age == 1) g.fx(Fx.HOLE, x, y, 0, owner);
        if (age > HOLE_LIFE) { dead = true; g.fx(Fx.HOLE, x, y, 1, owner); return; }
        float k = Math.min(1, age / 10f) * Math.min(1, (HOLE_LIFE - age) / 10f + .2f);
        pullBodies(g, HOLE_R, 1.6f * k, 34, w.dmg);
        absorb(g, HOLE_R, HOLE_R * .55f, 1.4f * k);
        if (age % 4 == 0) for (Prop p : g.props) if (!p.gone) { float dx = x - (p.x + p.w / 2f), dy = y - (p.y + p.h / 2f), d = (float) StrictMath.hypot(dx, dy); if (d < HOLE_R && d > 8) g.push(p, dx / d * 1.4f, dy / d * 1.4f - .3f); if (d < 30) g.hurt(p, 20); }
        swallowLists(g, HOLE_R * .6f);
        for (int i = g.fogs.size() - 1; i >= 0; i--) { int[] f = g.fogs.get(i); if ((f[0] - x) * (f[0] - x) + (f[1] - y) * (f[1] - y) < HOLE_R * HOLE_R) { f[0] += Math.signum(x - f[0]) * 3; f[1] += Math.signum(y - f[1]) * 3; if (Math.abs(f[0] - x) < 10 && Math.abs(f[1] - y) < 10) g.fogs.remove(i); } }
    }
    /** Lo que absorbe un agujero (VACUUM o BLACK HOLE BOMB): a los jugadores y enemigos los atrae y, cerca del centro, les quita vida (dmg cada 1/6 s);
     *  no se los traga. */
    void pullBodies(World g, float R, float pull, float core, float dmg) {
        for (Robot r : g.robots) { if (!r.alive() || r.id == owner || r.caged != null || r.whirl != null || r.bubble != null) continue;
            float dx = x - r.px, dy = y - (r.py - r.h / 2f), d = (float) StrictMath.hypot(dx, dy); if (d > R || d < 1) continue;
            float p = (.2f + (1 - d / R)) * pull; r.vx = Math.max(-7, Math.min(7, r.vx + dx / d * p)); r.vy = Math.max(-7, Math.min(7, r.vy + dy / d * p - .25f * pull)); if (dy < -6) r.grounded = false;
            if (d < core && age % 10 == 0) { float ovx = r.vx, ovy = r.vy; r.damage(g, dmg, 0, 0, owner, r.px, r.py - r.h / 2f); r.vx = ovx; r.vy = ovy; } }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) { if (!f.alive || f.bubble != null) continue;
            float dx = x - f.x, dy = y - (f.y - f.h / 2), d = (float) StrictMath.hypot(dx, dy); if (d > R) continue;
            float p = (.3f + 2 * (1 - d / R)) * pull * .6f; f.x += Math.signum(dx) * Math.min(p, Math.abs(dx) * .5f); if (f.type == BaseRun.DRONE) f.y += Math.signum(dy) * Math.min(p, Math.abs(dy) * .5f);
            if (d < core + f.h / 2 && age % 10 == 0) g.run.hurtAt(g, f, dmg); }
    }
    /** Las armas (balas, bombas, misiles, burbujas, torres, resortes…) que entran en la zona de adentro se van en espiral al centro y desaparecen ahí. Afuera, las atrae. */
    void absorb(World g, float R, float Rin, float pull) {
        for (Shot o : g.shots) { if (o == this || o.dead || o.wait > 0 || o.sucked != null || o.w.vacuum || o.w.hole || o.iceT > 0) continue;
            float dx = x - o.x, dy = y - o.y, d = (float) StrictMath.hypot(dx, dy); if (d > R) continue;
            if (d < Rin || d < 14) { o.suckIn(g, this, d, (float) StrictMath.atan2(o.y - y, o.x - x)); continue; }
            o.vx += dx / d * pull; o.vy += dy / d * pull; o.stuck = false; }
    }
    /** Fuego, lava, barro y polvo helado cerca del centro también se los traga. */
    void swallowLists(World g, float R) {
        for (int i = g.fires.size() - 1; i >= 0; i--) { int[] f = g.fires.get(i); if (Math.abs(f[0] - x) < R && Math.abs(f[1] - y) < R) { g.fires.remove(i); g.fx(Fx.FIRE, f[0], f[1], 1, -1); } }
        for (int i = g.lavas.size() - 1; i >= 0; i--) { int[] l = g.lavas.get(i); if (Math.abs(l[0] - x) < R && Math.abs(l[1] - y) < R) g.lavas.remove(i); }
        for (int i = g.muds.size() - 1; i >= 0; i--) { int[] m = g.muds.get(i); if (Math.abs(m[0] - x) < R && Math.abs(m[1] - y) < R) g.muds.remove(i); }
        for (int i = g.powders.size() - 1; i >= 0; i--) { int[] p = g.powders.get(i); if (Math.abs(p[0] - x) < R && Math.abs(p[1] - y) < R) g.powders.remove(i); }
    }
    /** Absorbido por un agujero: suelta lo que tenga (burbuja, trampa, muro de hielo) y desde ahora gira hacia el centro hasta desaparecer. */
    public Shot sucked; public float suckR, suckR0, suckA;
    void suckIn(World g, Shot by, float d, float a) {
        if (w.bubble) { if (held >= 0) { Robot r = g.robots[held]; if (r.bubble == this) { r.bubble = null; r.vy = -2.5f; } held = -1; } foeHeld = false; }
        if (w.trap) trapRelease(g);
        if (w.iwall) wallPaint(g, false);
        if (w.tele) { Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; if (o != null && o.tpShot == this) o.tpShot = null; }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.bubble == this) f.bubble = null;
        sucked = by; suckR = suckR0 = Math.max(4, d); suckA = a; stuck = false;
    }
    void suckStep(World g) {
        if (sucked.dead) { dead = true; return; }
        suckA += .35f + 6 / Math.max(6, suckR); suckR -= Math.max(1.5f, suckR * .1f);
        float nx = sucked.x + (float) StrictMath.cos(suckA) * suckR, ny = sucked.y + (float) StrictMath.sin(suckA) * suckR * .6f; vx = nx - x; vy = ny - y; x = nx; y = ny;
        if (suckR <= 2) { dead = true; g.fx(Fx.TRAP, sucked.x, sucked.y, 2, sucked.owner); }
    }
    // ---------- TELEPORT ORB
    public static final int TELE_LIFE = 70;
    /** Vuela derecho; al chocar (o al volver a disparar, o al acabarse) lleva a su dueño hasta donde está. */
    void teleMove(World g) {
        Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null;
        if (o == null || !o.alive() || o.tpShot != this) { dead = true; return; }
        if (age > TELE_LIFE) { teleport(g); return; }
        for (int k = 0; k < 2; k++) { float ox = x, oy = y; x += vx / 2; y += vy / 2;
            if (g.t.solid((int) x, (int) y)) { x = ox; y = oy; teleport(g); return; }
            for (Robot r : g.robots) if (r.alive() && r.id != owner && r.hits(x, y)) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); x = ox - Math.signum(vx) * 14; teleport(g); return; }
            if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.hit(x, y, 4)) { g.run.hurtAt(g, f, w.dmg); x = ox - Math.signum(vx) * 14; teleport(g); return; } }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) { dead = true; o.tpShot = null; }
    }
    // ---------- WHIRLPOOL: viaja un momento y se queda girando WHIRL_LIFE cuadros
    public static final int WHIRL_LIFE = 240, WHIRL_FLY = 24, WHIRL_TICK = 15; public static final float WHIRL_R = 110, WHIRL_CORE = 34; public int whirlAge;
    void whirlMove(World g) {
        if (bPhase == 0) {
            boolean stop = age > WHIRL_FLY;
            for (int k = 0; k < 2 && !stop; k++) { float ox = x, oy = y; x += vx / 2; y += vy / 2;
                if (g.t.solid((int) x, (int) y)) { x = ox; y = oy; stop = true; }
                for (Robot r : g.robots) if (r.alive() && r.id != owner && r.hits(x, y)) stop = true; }
            if (stop) { bPhase = 1; whirlAge = 0; vx = vy = 0; while (g.t.solid((int) x, (int) y + 8) && y > 0) y -= 1; g.fx(Fx.SPLASH, x, y, 5, owner); }
            return;
        }
        if (++whirlAge > WHIRL_LIFE) { dead = true; g.fx(Fx.WAVE, x, y, 30, owner).b = 0; return; }
        for (Robot r : g.robots) { if (!r.alive() || r.id == owner || r.caged != null || r.bubble != null || r.whirl != null || r.frozenT > 0) continue;
            float dx = x - r.px, dy = y - (r.py - r.h / 2f), d = (float) StrictMath.hypot(dx, dy); if (d > WHIRL_R || d < 1) continue;
            if (d < WHIRL_CORE) { r.vx = r.vx * .55f + dx * .12f - dy / d * 1.2f; r.vy = r.vy * .55f + dy * .12f + dx / d * 1.2f - .4f; r.grounded = false; } // adentro lo atrapa girando en el centro
            else { float k = 1 - d / WHIRL_R, p = .25f + .6f * k, tg = .1f + .25f * k; // afuera lo atrae (y lo hace girar un poco)
                r.vx = Math.max(-5, Math.min(5, r.vx + dx / d * p - dy / d * tg)); r.vy = Math.max(-5, Math.min(5, r.vy + dy / d * p + dx / d * tg - .25f)); if (dy < -4) r.grounded = false; }
            if (d < WHIRL_CORE) { r.douse(g); r.soak(g); if (whirlAge % WHIRL_TICK == 0) { float ovx = r.vx, ovy = r.vy; r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - r.h / 2f); r.vx = ovx; r.vy = ovy; } } }
        for (Shot o : g.shots) { if (o == this || o.dead || o.wait > 0 || o.iceT > 0 || o.sucked != null || o.w.whirl || o.w.cursor) continue;
            if (o.w.pillar || o.w.tesla || o.w.hole || o.w.lavaFlow || o.w.spring || o.w.trap || o.w.wave || o.w.geyser || o.w.strike || o.w.quake || o.w.cube || o.w.iwall || o.w.boomer || o.w.hurricane || o.w.poison || o.w.cloud || o.w.sand || o.w.portal) continue;
            float dx = x - o.x, dy = y - o.y, d = (float) StrictMath.hypot(dx, dy); if (d > WHIRL_R || d < 1) continue;
            float k = 1 - d / WHIRL_R; o.vx += dx / d * .25f * k - dy / d * .45f * k; o.vy += dy / d * .25f * k + dx / d * .45f * k; } // los disparos giran alrededor
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) { if (!f.alive || f.bubble != null) continue; float dx = x - f.x, dy = y - (f.y - f.h / 2), d = (float) StrictMath.hypot(dx, dy); if (d > WHIRL_R) continue;
            f.x += Math.signum(dx) * Math.min(1.2f, Math.abs(dx) * .3f); if (d < WHIRL_CORE + f.h / 2 && whirlAge % WHIRL_TICK == 0) g.run.hurtAt(g, f, w.dmg); }
        if (whirlAge % 4 == 0) for (int i = 0; i < g.fires.size(); i++) { int[] f = g.fires.get(i); if (Math.abs(f[0] - x) < WHIRL_CORE + 10 && Math.abs(f[1] - y) < WHIRL_CORE + 10) g.fires.remove(i--); } // apaga la madera
    }
    // ---------- AIR CANNON: anillo de aire que empuja fuerte una vez a cada rival que atraviesa
    public static final float AIR_R = 30, AIR_PUSH = 13;
    void airMove(World g) {
        float sp = Math.max(.01f, (float) StrictMath.hypot(vx, vy)), ux = vx / sp, uy = vy / sp;
        for (int k = 0; k < 3; k++) { x += vx / 3; y += vy / 3; if (g.t.solid((int) x, (int) y)) { g.blow(this, x - ux * 10, y - uy * 10, ux * 30, uy * 30, 44, owner); g.fx(Fx.SMOKE, x, y, 1, owner); dead = true; return; } }
        for (Robot r : g.robots) if (r.alive() && r.id != owner && (bHits & 1 << r.id) == 0 && Math.abs(r.px - x) < AIR_R + Robot.HW && r.py > y - AIR_R && r.py - r.h < y + AIR_R) {
            bHits |= 1 << r.id; r.damage(g, w.dmg, ux * w.knock, uy * w.knock - 3, owner, x, y); r.vx = ux * AIR_PUSH + r.vx * .2f; r.vy = Math.min(r.vy, uy * AIR_PUSH - 4.5f); r.grounded = false; r.douse(g); }
        g.blow(this, x, y, ux * 36, uy * 36, AIR_R + 8, owner); // y todo lo demás: disparos, niebla, arena, cajas, enemigos
        if (life > 0 && --life == 0) { dead = true; g.fx(Fx.SMOKE, x, y, 0, owner); }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    // ---------- PORTAL GUN: el disparo deja un portal donde choca (o donde se acaba)
    void portalShotMove(World g) {
        for (int k = 0; k < 2; k++) { float ox = x, oy = y; x += vx / 2; y += vy / 2;
            if (g.t.solid((int) x, (int) y)) { float sp = Math.max(.01f, (float) StrictMath.hypot(vx, vy)); g.placePortal(owner, ox - vx / sp * 12, oy - vy / sp * 12); dead = true; return; }
            for (Robot r : g.robots) if (r.alive() && r.id != owner && r.hits(x, y)) { g.placePortal(owner, ox, oy); dead = true; return; } }
        if (life > 0 && --life == 0) { g.placePortal(owner, x, y); dead = true; return; }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    /** Espera para volver a pasar por un portal (disparos). */
    public int portalCd;
    /** Lleva al dueño al orbe: busca cerca un lugar donde quepa; si no hay, el orbe se apaga sin moverlo. */
    public void teleport(World g) {
        dead = true; Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; if (o == null) return; if (o.tpShot == this) o.tpShot = null;
        if (!o.alive()) return;
        int bx = Math.round(x), by = Math.round(y + o.h / 2f);
        int[] dys = {0, -6, 6, -12, 12, -20, 20, -30, 30, -42}, dxs = {0, -10, 10, -20, 20};
        for (int dx : dxs) for (int dy : dys) if (o.fits(g, bx + dx, by + dy)) {
            g.fx(Fx.TELE, o.px, o.py - o.h / 2f, 0, owner);
            o.px = bx + dx; o.py = by + dy; o.vx *= .3f; o.vy = 0; o.rope = 0; o.slideT = 0; o.grounded = false;
            g.fx(Fx.TELE, o.px, o.py - o.h / 2f, 1, owner); return; }
        g.fx(Fx.TELE, x, y, 2, owner); // no cabe: se apaga
    }
    // ---------- SAND STORM
    public static final int SAND_LIFE = 420, SAND_TICK = 30; public static final float SAND_R = 56;
    public int blownT; // el viento la está llevando (también a RAIN CLOUD): no sigue su camino
    /** Nube de arena que avanza lenta a media altura sobre el suelo; tapa la vista y raspa (2 cada medio segundo) a quien esté adentro. */
    void sandMove(World g) {
        Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null;
        if (age == 1) { ang = o != null && o.facing < 0 ? -1 : vx < 0 ? -1 : 1; if (o != null) { x = o.px + ang * 64; y = o.py - 40; } vx = ang * w.speed; vy = 0; }
        if (age > SAND_LIFE) { dead = true; g.fx(Fx.SAND, x, y, 0, owner); return; }
        if (blownT > 0) blownT--;
        else if (!g.t.solid((int) (x + Math.signum(vx) * SAND_R * .6f), (int) y)) x += vx;
        int gy = Shot.ground(g, x, y + 20); if (gy < 0) { int n = 0; gy = (int) y; while (n < 140 && !g.t.solid((int) x, gy + 1)) { gy++; n++; } }
        float want = gy - 40; if (Math.abs(want - y) > 1 && !g.t.solid((int) x, (int) (y + Math.signum(want - y) * 30))) y += Math.signum(want - y);
        if (age % SAND_TICK != 0) return;
        for (Robot r : g.robots) if (r.alive() && r.id != owner && StrictMath.hypot(r.px - x, r.py - r.h / 2f - y) < SAND_R + 6) { float ovx = r.vx, ovy = r.vy; r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - r.h / 2f); r.vx = ovx; r.vy = ovy; }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < SAND_R + f.hw && Math.abs((f.y + f.top()) / 2f - y) < SAND_R) g.run.hurtAt(g, f, w.dmg);
    }
    // ---------- SPRING MINE
    public static final int SPRING_LIFE = 900, SPRING_ARM = 25; public static final float SPRING_V = 15.5f;
    /** Resorte pegado al suelo: a quien lo pisa lo lanza muy alto. Al rival le quita un poco y lo deja sin control un momento; a su dueño, solo lo impulsa. */
    void springMove(World g) {
        if (bPhase == 0) { if (land(g)) { bPhase = 1; hops = 0; g.fx(Fx.SPRING, x, y, 0, owner); } return; }
        if (!g.t.solid((int) x, (int) y + 1)) { bPhase = 0; return; }
        hops++; if (spin > 0) spin--;
        if (age > SPRING_LIFE) { dead = true; g.fx(Fx.ROCKS, x, y - 3, .5f, owner); return; }
        if (hops < SPRING_ARM) return;
        for (Robot r : g.robots) if (r.alive() && r.springCd == 0 && r.vy >= 0 && Math.abs(r.px - x) < 10 + Robot.HW && Math.abs(r.py - 1 - y) < 5 && r.caged == null && r.bubble == null && r.whirl == null) {
            if (r.id != owner) { r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - 4); r.thrownT = Math.max(r.thrownT, 30); r.thrownBy = owner; r.vx = Math.signum(r.px - x + .1f) * 1.5f; }
            r.vy = -SPRING_V; r.grounded = false; r.springCd = 20; spin = 12; g.fx(Fx.SPRING, x, y, 1, r.id); }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.thrownT == 0 && Math.abs(f.x - x) < 10 + f.hw && Math.abs(f.y - 1 - y) < 6) { g.run.launchFoe(g, f, 0, w.dmg); spin = 12; g.fx(Fx.SPRING, x, y, 1, -1); }
    }
    // ---------- Combo hielo + agua: POISON WATER o el chorro de GEYSER se congelan en una plataforma sólida por un rato
    public static final int ICE_PLAT = 360;
    public int iceT, ix, iy, iw, ih;
    public void freezeWater(World g, int by) {
        if (iceT > 0) return; iceT = ICE_PLAT; vx = vy = 0;
        if (w.poison) { iw = Math.round(POISON_R * 2); ih = Math.round(POISON_R); ix = Math.round(x) - iw / 2; iy = Math.round(y) - ih / 2; }
        else { iw = 20; ih = 96; ix = Math.round(x) - iw / 2; iy = Math.round(y) - ih + 1; }
        for (Robot r : g.robots) if (r.alive() && r.px + Robot.HW > ix && r.px - Robot.HW < ix + iw && r.py > iy && r.py - r.h < iy + ih) { // quien estaba adentro queda encima (y, en el veneno, congelado)
            r.py = iy; r.vy = 0; r.goo = false; if (w.poison && r.id != owner) r.chill(g, by); }
        paintIce(g, true); g.fx(Fx.FREEZE, ix + iw / 2f, iy + ih / 2f, w.poison ? 0 : 1, by);
    }
    void iceStep(World g) {
        if (--iceT <= 0) { paintIce(g, false); dead = true; g.fx(Fx.ICE, ix + iw / 2f, iy + ih / 2f, 2, owner); g.fx(Fx.ICE, ix + iw / 2f, iy + ih / 4f, 2, owner); return; }
        if (iceT % 10 == 0) paintIce(g, true);
    }
    void paintIce(World g, boolean on) {
        for (int yy = iy; yy < iy + ih; yy++) for (int xx = ix; xx < ix + iw; xx++) { int k = g.t.at(xx, yy);
            if (on) { if (k == 0 || k == Terrain.DEBRIS || k == Terrain.DECOR) g.t.set(xx, yy, Terrain.KINETIC); } else if (k == Terrain.KINETIC) g.t.set(xx, yy, 0); }
    }
    void shatter(World g) { dead = true; g.fx(Fx.ICE, x, y, 2, held >= 0 ? held : owner); } // se rompe en píxeles blancos
    /** El fuego derrite la plataforma de agua congelada: el veneno vuelve a ser burbuja; el chorro y el cuerpo de agua se deshacen en agua. */
    public void thaw(World g) {
        if (iceT == 0) return; paintIce(g, false); iceT = 0; g.fx(Fx.STEAM, ix + iw / 2f, iy + ih / 2f, 1, owner);
        if (!w.poison) { dead = true; g.fx(Fx.WAVE, ix + iw / 2f, iy + ih, 16, owner).b = 0; }
    }
    /** El fuego derrite un cubo, un muro de hielo o una bola de nieve: se vuelve agua que moja a quien esté cerca. */
    public void melt(World g) {
        if (dead) return; if (w.iwall) wallPaint(g, false); dead = true;
        float cy = w.iwall ? y - wallH / 2f : y; g.fx(Fx.STEAM, x, cy, 1, owner); g.fx(Fx.WAVE, x, w.iwall ? y : cy + 10, 16, owner).b = 0;
        for (Robot r : g.robots) if (r.alive() && Math.abs(r.px - x) < 36 && Math.abs(r.py - r.h / 2f - cy) < 46) { r.douse(g); r.soak(g); }
    }
    /** HURRICANE: tornado grande (4 robots de alto, 3 de ancho) delante de quien lo lanza; se levanta, atrae y eleva a los rivales cercanos. */
    public static final int HURR_LIFE = 210, HURR_GROW = 25; public static final float HURR_H = 4 * Robot.STAND_H, HURR_W = 78;
    public float hurrH() { return HURR_H * Math.min(1, age / (float) HURR_GROW) * (age > HURR_LIFE - 20 ? Math.max(0, (HURR_LIFE - age) / 20f) : 1); }
    void hurricaneMove(World g) {
        if (age == 1) { // se levanta en el suelo, delante
            Robot o = owner >= 0 && owner < g.robots.length ? g.robots[owner] : null; ang = o != null ? (o.facing < 0 ? -1 : 1) : vx >= 0 ? 1 : -1; if (o != null) { x = o.px + ang * 70; y = o.py - 30; } // delante, hacia donde mira
            int n = 0; while (n < 260 && !g.t.solid((int) x, (int) y + 1)) { y++; n++; } while (g.t.solid((int) x, (int) y) && n-- > -60) y--;
            g.fx(Fx.WHIRL, x, y, 0, owner);
        }
        int dir = ang < 0 ? -1 : 1;
        if (age > HURR_LIFE) { dead = true; for (Robot r : g.robots) if (r.whirl == this) r.unwhirl(g, this); return; }
        if (!g.t.solid((int) (x + dir * (HURR_W / 2 + 2)), (int) y - 10)) x += dir * .4f; // avanza despacio
        if (age % 60 == 0) g.fx(Fx.WHIRL, x, y, 1, owner);
        float h = hurrH();
        for (Robot r : g.robots) {
            if (!r.alive() || r.id == owner || r.whirl != null || r.invuln > 0 || r.thrownT > 0 || r.caged != null) continue;
            float dx = x - r.px; if (Math.abs(dx) > HURR_W / 2 + 40 || r.py < y - h - 10 || r.py - r.h > y) continue;
            r.vx += Math.signum(dx) * .8f; // lo atrae
            if (Math.abs(dx) < HURR_W / 2 - 4 && h > HURR_H * .5f) { r.whirl = this; r.whirlY = r.py; r.whirlA = 0; r.damage(g, w.dmg, 0, 0, owner, r.px, r.py - 30); g.fx(Fx.WHIRL, r.px, r.py - 30, 2, r.id); }
        }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.thrownT == 0 && Math.abs(f.x - x) < HURR_W / 2 + 10 && f.y > y - h && f.top() < y) g.run.launchFoe(g, f, g.rng.i(2) == 0 ? -1 : 1, w.dmg);
    }
    public float size = 1; public boolean alt; // size: tamaño propio (rocas del EARTHQUAKE); alt: rayo azul del ELECTRIC ARC
    public int held = -1, skip = -1; public boolean foeHeld; // skip: las chispas no vuelven a pegarle al que recibió el rayito de lleno // foeHeld: la burbuja lleva a un enemigo de la base
    public void step(World g) {
        if (wait > 0) { wait--; return; } // cargas del Death Ray que salen después
        age++;
        if (sucked != null) { suckStep(g); return; } // tragado por un agujero
        if (iceT > 0) { iceStep(g); return; } // POISON WATER o GEYSER congelados: plataforma de hielo
        if (w.drone) { droneMove(g); return; }
        if (w.trap) { trapMove(g); return; }
        if (w.pillar) { pillarMove(g); return; }
        if (w.bubble) { bubbleMove(g); return; }
        if (w.tornado) { tornadoMove(g); return; }
        if (w.strike) { if (wait == 0) { g.strike(this); dead = true; } return; }
        if (w.wave) { waveMove(g); return; }
        if (w.boomer) { boomerMove(g); return; }
        if (w.hurricane) { hurricaneMove(g); return; }
        if (w.cube) { cubeMove(g); return; }
        if (w.iwall) { wallMove(g); return; }
        if (w.poison) { poisonMove(g); return; }
        if (w.quake) { g.earthquake(this); dead = true; return; }
        if (w.vacuum) { vacuumMove(g); return; }
        if (w.geyser) { geyserMove(g); return; }
        if (w.cloud) { cloudMove(g); return; }
        if (w.boulder) { boulderMove(g); return; }
        if (w.magnet) { magnetMove(g); return; }
        if (w.lavaFlow) { lavaFlowMove(g); return; }
        if (w.snow) { snowMove(g); return; }
        if (w.tesla) { teslaMove(g); return; }
        if (w.hole) { holeMove(g); return; }
        if (w.tele) { teleMove(g); return; }
        if (w.whirl) { whirlMove(g); return; }
        if (w.airRing) { airMove(g); return; }
        if (w.portal) { portalShotMove(g); return; }
        if (w.sand) { sandMove(g); return; }
        if (w.spring) { springMove(g); return; }
        if (w.feather) { if (age == 1) ang = vy * 4 + (x % 3); vy = (float) StrictMath.sin(age * .22f + ang) * 2.2f + .3f; } // la pluma planea ondulando
        if (w.fog && age % 4 == 0) g.fog(x, y, 20, owner); // el vapor deja niebla por donde pasa
        if (w.rock && wait == 0 && g.t.solid((int) x, (int) (y + 8 * size))) { g.fx(Fx.ROCKS, x, y + 4 * size, size, owner); dead = true; return; } // la roca grande se rompe al tocar el suelo con su borde
        if (w.rock && wait == 0) { float rr = 8 * size; for (Robot r : g.robots) if (r.alive() && r.id != owner && Math.abs(r.px - x) < rr + Robot.HW && y + rr > r.py - r.h && y - rr < r.py) { hitRobot(g, r); return; } } // rocas grandes: pegan con todo su tamaño
        if (w.zap && age % 15 == 1) g.fx(Fx.ZAP, x, y, 0, owner); // suena a electricidad mientras avanza
        if (w.fan) for (Shot o : g.shots) if (o != this && !o.w.fan && o.wait == 0 && Math.abs(o.x - x) < 12 && Math.abs(o.y - y) < 12) { o.vx += vx * .14f; o.vy += vy * .14f; o.stuck = false; } // el ventilador desvía balas
        if (w.fan && g.run != null) g.run.fan(g, x, y, vx, vy); // en las bases, también a los enemigos y sus balas
        if (w.accel != 0) { float s = (float) StrictMath.hypot(vx, vy); if (s > .01f && s < 14) { vx += vx / s * w.accel; vy += vy / s * w.accel; } }
        if (w.jitter != 0 && age % 6 == 0) { float a = g.rng.r(-w.jitter, w.jitter), c = (float) StrictMath.cos(a), n = (float) StrictMath.sin(a), t = vx * c - vy * n; vy = vx * n + vy * c; vx = t; }
        if (w.smoke && age % 2 == 0) g.fx(Fx.SMOKE, x, y, 0, 0);
        if (w.look == Wpn.FLAME && age % 3 == 0 && w.burn) g.fx(Fx.SMOKE, x, y - 3, 1, 0);
        if (w.dropEvery > 0 && age % w.dropEvery == 0) g.spawn(w.splinter, owner, x, y, 0, 1.5f);
        if (!stuck) {
            if (g.wet(y)) { // bajo el agua: menos gravedad y más roce; el fuego se apaga
                if (w.look == Wpn.FLAME) { dead = true; return; }
                vy += w.grav * .4f; vx *= w.drag * .985f; vy *= w.drag * .985f;
            } else { vy += w.grav; vx *= w.drag; vy *= w.drag; }
        }
        if (w.sticky) {
            if (w.trigger > 0 && age > 40) for (Robot r : g.robots) if (r.alive() && near(r, w.trigger)) { explode(g); return; }
            if (w.burn) for (Robot r : g.robots) if (r.alive() && age % 6 == 0 && near(r, 14)) { r.damage(g, w.dmg * 3, 0, -.2f, owner, x, y); g.burnChance(r, owner, .2f); }
        }
        if (life > 0 && --life == 0) { explode(g); return; }
        if (stuck) { if (!g.t.solid((int) x, (int) y + 2) && !g.t.solid((int) x, (int) y - 2) && !g.t.solid((int) x - 2, (int) y) && !g.t.solid((int) x + 2, (int) y)) stuck = false; return; }
        float sp = Math.abs(vx) + Math.abs(vy); int n = Math.max(1, (int) (sp / 3) + 1);
        float dx = vx / n, dy = vy / n;
        for (int i = 0; i < n; i++) {
            float ox = x, oy = y; x += dx; y += dy;
            if (w.impact) for (Robot r : g.robots) if (r.alive() && (r.id != owner || (age > 8 && !w.safe)) && r.id != skip && r.hits(x, y)) {
                if (hitRobot(g, r)) return;
                dead = w.fuse == 0 || w.look == Wpn.BULLET || w.look == Wpn.FLAME; if (dead) return;
            }
            if (w.fan) continue;
            if (g.t.solid((int) x, (int) y)) {
                if (w.ice) { g.t.frost((int) x, (int) y, 4); dead = true; return; } // deja escarcha
                if (w.spike) { x = ox; y = oy; needleAt(g, x, y); dead = true; return; } // ICE SPIKES: al chocar forma la aguja
                if (w.needle) { x = ox; y = oy; g.frostPowder(x, y, owner); dead = true; return; } // la aguja cae y estalla en polvo blanco
                if (w.fog) { x = ox; y = oy; fogCloud(g); dead = true; return; }
                if (w.mud) { x = ox; y = oy; g.mudAt(x, y, owner); dead = true; return; } // la bola de barro deja un charco
                if (w.lava) { x = ox; y = oy; lavaPour(g); dead = true; return; } // LAVA BUCKET: se vuelca y corre la lava
                if (w.rock) { x = ox; y = oy; g.fx(Fx.ROCKS, x, y, size, owner); dead = true; return; } // la roca se rompe en piedritas
                if (w.tower != null) { towers(g, ox, oy); dead = true; return; }
                if (!w.sticky && w.radius == 0) g.hitProp(x, y, w.dmg, vx, vy);
                if (w.sticky) { stuck = true; x = ox; y = oy; vx = vy = 0; return; }
                if (w.bounce > 0) {
                    boolean hx = g.t.solid((int) (ox + dx), (int) oy), hy = g.t.solid((int) ox, (int) (oy + dy));
                    x = ox; y = oy;
                    if (hx || !hy) { vx = -vx * w.bounce; dx = -dx; }
                    if (hy || !hx) { vy = -vy * w.bounce; dy = -dy; }
                    if (w.hops > 0) { g.explode(x, y, w.radius, w.dmg, w.dig, w.knock, owner); if (++hops >= w.hops) { dead = true; return; } vy = Math.min(vy, -4.5f); }
                    if (w.maxBounce > 0 && ++hops >= w.maxBounce) { explode(g); return; }
                    if (w.hopUp && hy) { vy = Math.min(vy, -4.6f); g.fx(Fx.FIRE, x, y + 2, 0, owner); } // BOUNCY FIREBALL: cada rebote salta parejo y suelta chispas
                    if (Math.abs(vy) < .5f && Math.abs(vx) < .3f) { vx = vy = 0; }
                    return;
                }
                if (w.radius > 0 || w.addDirt > 0 || w.splinter != null) { x = ox; y = oy; explode(g); return; }
                if (w.dig > 0) g.t.carve((int) x, (int) y, w.dig);
                if (!g.pillars.isEmpty()) g.carvePillars((int) x, (int) y, Math.max(3, w.dig));
                if (w.look == Wpn.BULLET) g.fx(Fx.CHIPS, x, y, 4, 0);
                dead = true; return;
            }
        }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    /**
     * Dron: siempre avanza; la cruceta elige hacia dónde gira (las 8 direcciones), A dispara misiles y B lo explota.
     * Explota al tocar el suelo o a alguien, al recibir un disparo o una explosión, o cuando se le acaba la batería (mecha).
     */
    private void droneMove(World g) {
        Robot o = g.robots[owner];
        if (w.cursor) { cursorMove(g, o); return; }
        if (w.seeker || w.aqua || w.breeze || w.vine) { tongueMove(g, o); return; }
        if (o.droneShot != this || !o.alive()) { explode(g); return; } // sin piloto, explota
        int in = ctl, dx = ((in & Input.RIGHT) != 0 ? 1 : 0) - ((in & Input.LEFT) != 0 ? 1 : 0), dy = ((in & Input.DOWN) != 0 ? 1 : 0) - ((in & Input.UP) != 0 ? 1 : 0);
        if (dx != 0 || dy != 0) {
            float d = (float) StrictMath.atan2(dy, dx) - ang;
            while (d > 3.14159265f) d -= 6.2831853f; while (d < -3.14159265f) d += 6.2831853f;
            ang += Math.max(-DRONE_TURN, Math.min(DRONE_TURN, d));
        }
        float c = (float) StrictMath.cos(ang), s = (float) StrictMath.sin(ang), sp = w.speed * (g.wet(y) ? .6f : 1);
        vx = c * sp; vy = s * sp;
        if (cool > 0) cool--;
        if ((in & Input.A) != 0 && cool == 0 && w.splinter != null) {
            cool = DRONE_COOL; float ms = w.splinter.speed;
            g.spawn(w.splinter, owner, x + c * 8, y + s * 8, c * ms, s * ms);
            g.fx(Fx.FLASH, x + c * 8, y + s * 8, (float) StrictMath.toDegrees(ang), owner).b = -1;
        }
        if ((in & Input.B) != 0 && (ctlPrev & Input.B) == 0 && age > 6) { explode(g); return; }
        if (life > 0 && --life == 0) { explode(g); return; }
        int n = (int) (sp / 2) + 1;
        for (int i = 0; i < n; i++) {
            x += vx / n; y += vy / n;
            if (g.t.solid((int) x, (int) y)) { explode(g); return; }
            for (Robot r : g.robots) if (r.alive() && (r.id != owner || age > 45) && r.hits(x, y)) { explode(g); return; }
        }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    /** Recorrido de la lengua de fuego y del cuerpo de agua (para dibujar su cola): las últimas TRAIL posiciones. */
    public static final int TRAIL = 14; public float[] trail; public int trailN;
    /** Cómo gira la lengua o el cuerpo de agua por cuadro: más que el dron. Cada cuánto vuelve a pegarle al mismo. */
    public static final float TONGUE_TURN = .16f; public static final int TONGUE_HIT = 10;
    int[] hitCd;
    /** SEEKER FLAMER y ACUA BENDER: se manejan como el dron (la cruceta gira, B termina), pero no explotan: pasan a través de los rivales pegándoles
     *  cada TONGUE_HIT cuadros. La lengua quema y prende la madera; el cuerpo de agua empuja fuerte, moja y apaga. Al chocar con una pared se deshacen. */
    private void tongueMove(World g, Robot o) {
        if (trail == null) { trail = new float[TRAIL * 2]; hitCd = new int[g.robots.length]; if (w.vine) vineStart(g, o); }
        if (o.droneShot != this || !o.alive()) { fade(g); return; }
        int in = ctl, dx = ((in & Input.RIGHT) != 0 ? 1 : 0) - ((in & Input.LEFT) != 0 ? 1 : 0), dy = ((in & Input.DOWN) != 0 ? 1 : 0) - ((in & Input.UP) != 0 ? 1 : 0);
        if (dx != 0 || dy != 0) { float d = (float) StrictMath.atan2(dy, dx) - ang; while (d > 3.14159265f) d -= 6.2831853f; while (d < -3.14159265f) d += 6.2831853f; ang += Math.max(-TONGUE_TURN, Math.min(TONGUE_TURN, d)); }
        if (w.seeker && g.wet(y)) { g.evaporate(x, y, owner); fade(g); return; } // la lengua se apaga en el agua
        if (w.breeze && g.wet(y)) { g.freezeSea(x, BREEZE_SEA); fade(g); return; }
        if (w.vine && age % 2 == 0) vineAdd(x, y); // la brisa congela el agua que toca
        float c = (float) StrictMath.cos(ang), sn = (float) StrictMath.sin(ang), sp = w.speed * (w.aqua && g.wet(y) ? 1.3f : 1);
        vx = c * sp; vy = sn * sp;
        if ((in & Input.B) != 0 && (ctlPrev & Input.B) == 0 && age > 6) { fade(g); return; }
        if (life > 0 && --life == 0) { fade(g); return; }
        for (int k = 0; k < g.robots.length; k++) if (hitCd[k] > 0) hitCd[k]--;
        int n = (int) (sp / 2) + 1;
        for (int i = 0; i < n; i++) {
            x += vx / n; y += vy / n;
            if (g.t.solid((int) x, (int) y)) { x -= vx / n; y -= vy / n;
                if (w.seeker) { g.igniteWood(x + c * 4, y + sn * 4, 8); explode(g); return; } // revienta como el NAPALM
                if (w.breeze) { iceWallAt(g, x - c * (WALL_W / 2f + 2), y - sn * 4); fade(g); return; } // contra lo sólido: muro de hielo
                if (w.vine) { vineAdd(x, y); fade(g); return; } // la liana se pega a lo sólido y queda
                g.hitProp(x + c * 3, y + sn * 3, w.dmg * 3, vx, vy); fade(g); return; }
            float pad = w.aqua ? 16 : 6; // el cuerpo de agua es más grande
            for (Robot r : g.robots) if (r.alive() && r.id != owner && hitCd[r.id] == 0 && Math.abs(r.px - x) < Robot.HW + pad && y > r.py - r.h - pad && y < r.py + pad) {
                hitCd[r.id] = TONGUE_HIT;
                if (w.seeker) { g.burnChance(r, owner, .5f); explode(g); return; } // revienta como el NAPALM
                if (w.breeze) { r.chill(g, owner); g.fx(Fx.ICE, r.px, r.py - r.h / 2f, 1, owner); fade(g); return; } // lo congela
                if (w.vine) { hitCd[r.id] = 60; r.launch(g, c >= 0 ? 1 : -1, owner, w.dmg); g.fx(Fx.STOMP, x, y, 1, owner); continue; } // la liana lo saca volando y sigue creciendo
                r.douse(g); r.launch(g, c >= 0 ? 1 : -1, owner, w.dmg); r.soak(g); fade(g); return; // el cuerpo de agua revienta en gotas y lo lanza, como las otras armas de agua
            }
            if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.hit(x, y, w.aqua ? 14 : 6)) { if (w.seeker) { explode(g); return; } if (w.breeze) { g.run.freeze(g, f); fade(g); return; } if (w.vine) { if (age % 20 == 0) g.run.hurtAt(g, f, w.dmg); continue; } g.run.hurtAt(g, f, w.dmg); fade(g); return; }
        }
        if (w.seeker && age % 3 == 0) g.fx(Fx.SMOKE, x - c * 6, y - sn * 6, 1, 0);
        if (w.breeze && age % 5 == 0) for (int k = 0; k < g.fires.size(); k++) { int[] f = g.fires.get(k); if (Math.abs(f[0] - x) < 22 && Math.abs(f[1] - y) < 22) g.fires.remove(k--); } // la brisa helada apaga la madera
        System.arraycopy(trail, 0, trail, 2, TRAIL * 2 - 2); trail[0] = x; trail[1] = y; trailN = Math.min(TRAIL, trailN + 1);
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    /** La lengua o el cuerpo de agua se deshacen (sin explotar). */
    void fade(World g) {
        if (dead) return; dead = true;
        if (w.seeker) { g.fx(Fx.FIRE, x, y, 1, owner); g.igniteWood(x, y, 10); }
        else if (w.breeze) { g.fx(Fx.ICE, x, y, 2, owner); g.fx(Fx.STEAM, x, y, 0, owner); }
        else if (w.vine) { vineAdd(x, y); g.vineWood(this); g.fx(Fx.CRUMBLE, x, y, 6, owner).b = 6; }
        else { int dr = vx < 0 ? -1 : 1; g.fx(Fx.WAVE, x, y, 60, owner).b = dr; g.fx(Fx.WAVE, x, y - 8, 40, owner).b = -dr; for (int k = 0; k < 3; k++) { g.fx(Fx.SPLASH, x + (k - 1) * 10, y + 4, 8, owner); g.fx(Fx.JET, x, y + (k - 1) * 8, 1, owner).b = k == 1 ? -dr : dr; } for (Robot r : g.robots) if (r.alive() && Math.abs(r.px - x) < 30 && Math.abs(r.py - r.h / 2f - y) < 34) { r.douse(g); if (r.id != owner) r.soak(g); } }
    }
    /** MOTHER EARTH: el camino de la liana (puntos cada 2 cuadros), su grosor y dónde nace: en el suelo frente al personaje, creciendo hacia arriba. */
    public float[] vine; public int vineN; public static final int VINE_W = 3, VINE_MAX = 400, LEAF_EVERY = 4;
    void vineAdd(float px, float py) { if (vine == null) vine = new float[VINE_MAX * 2]; if (vineN >= VINE_MAX) return; if (vineN > 0 && Math.abs(vine[2 * vineN - 2] - px) + Math.abs(vine[2 * vineN - 1] - py) < 2) return; vine[2 * vineN] = px; vine[2 * vineN + 1] = py; vineN++; }
    void vineStart(World g, Robot o) {
        int gx = (int) (o.px + o.facing * 30), gy = (int) o.py - 6, n = 0;
        while (n < 160 && !g.t.solid(gx, gy + 1)) { gy++; n++; }
        if (g.t.solid(gx, gy)) while (gy > 0 && g.t.solid(gx, gy)) gy--;
        x = gx; y = gy; ang = -1.5708f; vineAdd(x, y + 4); vineAdd(x, y); g.fx(Fx.CRUMBLE, x, y, 6, owner).b = 6;
    }
    /** ICE BRICE: radio de agua del nivel que congela. */
    public static final int BREEZE_SEA = 22;
    /** Levanta un muro de hielo (el del ICE WALL) en ese punto: cae hasta el suelo. */
    void iceWallAt(World g, float wx, float wy) {
        int i = Wpn.index("ICE WALL"); if (!Wpn.ALL[i].iwall) return;
        Shot s = g.spawn(Wpn.ALL[i], owner, wx, wy, 0, 0); if (s != null) s.placed = true;
    }
    /** ROCK PILAR: la X atraviesa todo y se mueve con la cruceta (sin inercia); A levanta el pilar en el suelo bajo ella, B la cancela. Solo la ve su dueño. */
    public static final float XPILAR_V = 6;
    private void cursorMove(World g, Robot o) {
        if (o.droneShot != this || !o.alive()) { dead = true; return; }
        if (age == 1) { x = o.px + o.facing * 70; y = o.py - 30; }
        int in = ctl, dx = ((in & Input.RIGHT) != 0 ? 1 : 0) - ((in & Input.LEFT) != 0 ? 1 : 0), dy = ((in & Input.DOWN) != 0 ? 1 : 0) - ((in & Input.UP) != 0 ? 1 : 0);
        float k = dx != 0 && dy != 0 ? .7071f : 1; x = Math.max(4, Math.min(g.t.W - 4, x + dx * XPILAR_V * k)); y = Math.max(4, Math.min(g.t.H - 4, y + dy * XPILAR_V * k)); vx = vy = 0;
        if ((in & Input.A) != 0 && (ctlPrev & Input.A) == 0 && age > 4) { g.rockPilar(this); dead = true; return; }
        if ((in & Input.B) != 0 && (ctlPrev & Input.B) == 0 && age > 4) { dead = true; return; }
        if (life > 0 && --life == 0) dead = true;
    }
    private boolean near(Robot r, int d) { return Math.abs(r.px - x) < d && y > r.py - r.h - d && y < r.py + d; }
    private boolean hitRobot(World g, Robot r) {
        if (w.douses()) r.douse(g); // agua, hielo o viento apagan al quemado
        if (w.element == Wpn.E_WATER) r.soak(g); // las armas de agua dejan MOJADO
        if (w.element == Wpn.E_FIRE) g.burnChance(r, owner, .3f); // el fuego, al azar, deja quemado
        if (w.spike) { needleAt(g, r.px, r.py - r.h); dead = true; return true; }
        if (w.fog) { fogCloud(g); dead = true; return true; }
        if (w.mud) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); g.mudAt(r.px, r.py - 2, owner); dead = true; return true; }
        if (w.lava) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); g.burnChance(r, owner, .6f); x = r.px; y = r.py - 4; lavaPour(g); dead = true; return true; }
        if (w.rock) { r.damage(g, w.dmg, Math.signum(r.px - x + .1f) * w.knock, -1, owner, x, y); g.fx(Fx.ROCKS, x, y, size, owner); dead = true; return true; }
        if (w.needle) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, 1, owner, x, y); g.frostPowder(x, y, owner); dead = true; return true; } // de lleno: 100
        if (w.zap) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); r.zap(Robot.ZAP_T); x -= Math.signum(vx) * 6; int n0 = g.shots.size(); explode(g); for (int i = n0; i < g.shots.size(); i++) g.shots.get(i).skip = r.id; g.fx(Fx.ZAP, x, y, 1, owner); return true; } // de lleno: 100 y suelta chispas
        if (w.stun > 0 && r.sparkImm > 0) { dead = true; return true; } // de las chispas, una por vez
        if (w.stun > 0) { r.sparkImm = 20; r.damage(g, w.dmg, Math.signum(vx) * w.knock, -1, owner, x, y); if (w.element == Wpn.E_ELEC) r.zap(Math.max(w.stun, Robot.ZAP_T)); else r.stunT = Math.max(r.stunT, w.stun); g.fx(Fx.ZAP, x, y, 2, owner); dead = true; return true; } // chispa: aturde
        if (w.shard) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -.5f, owner, x, y); r.iceShard(g, owner); g.fx(Fx.ICE, x, y, 3, owner); dead = true; return true; } // ICE SHOTTER: con 3 se congela
        if (w.lasso) { r.lasso(g, owner); dead = true; return true; }
        if (w.ice) { r.chill(g, owner); dead = true; return true; } // brisa helada: enfría; mucho rato seguido, lo congela
        if (w.punch) { r.launch(g, vx > 0 ? 1 : -1, owner, w.dmg); dead = true; return true; } // Cannon Punch: lo lanza en el sentido del golpe
        if (w.look == Wpn.FWSPARK) { r.damage(g, w.dmg, Math.signum(vx) * w.knock, -.3f, owner, x, y); g.fx(Fx.FIRE, x, y, 0, owner); dead = true; return true; } // chispa de color: se apaga al quemar
        if (w.radius > 0) { explode(g); return true; }
        float s = Math.max(1, (float) StrictMath.hypot(vx, vy)), k = Math.max(w.knock, s * .05f); // lo rápido empuja un poco
        r.damage(g, w.dmg, vx / s * k, vy / s * k - .15f, owner, x, y);
        return false;
    }
    /** Robot Trap: una bola que se abre y lanza un haz de luz; atrae todo, absorbe lo que está cerca o toca el haz y atrapa al robot que toca.
     *  Atrapar quita TRAP_CATCH; adentro se pierden 3 por segundo; se sale apretando A o B TRAP_HITS veces. */
    public static final int TRAP_OPEN = 45, TRAP_END = 260, TRAP_BOOM = 350, TRAP_HOLD = 600, TRAP_HITS = 10, TRAP_TICK = 20; public static final float TRAP_R = 100, TRAP_CATCH = 50;
    public int holdT;
    /** ¿(px, py) está dentro del haz de luz (triángulo que sube desde la bola) o pegado a la bola? */
    public boolean inTrapBeam(float px, float py, float pad) {
        float ty = y - 15, H = 150; if (Math.abs(px - x) < 12 + pad && Math.abs(py - (y - 7)) < 12 + pad) return true;
        if (py > ty || py < ty - H) return false;
        return Math.abs(px - x) < 46 * (ty - py) / H + 6 + pad;
    }
    /** Suelta a quien tenga atrapado. */
    void trapRelease(World g) { for (Robot r : g.robots) if (r.caged == this) { r.caged = null; r.cageImm = 60; r.vy = -4; } }
    /** La trampa no se pega: rebota en paredes y techos y siempre termina en el suelo. */
    private void trapMove(World g) {
        if (stuck) { if (g.t.solid((int) x, (int) y + 2)) { trap(g); return; } stuck = false; } // si le quitan el suelo, vuelve a caer
        vy = Math.min(9, vy + w.grav);
        float sp = Math.abs(vx) + Math.abs(vy); int n = Math.max(1, (int) (sp / 2) + 1);
        for (int i = 0; i < n; i++) {
            float ox = x; x += vx / n;
            if (g.t.solid((int) x, (int) y - 4)) { x = ox; vx = 0; }
            float oy = y; y += vy / n;
            if (g.t.solid((int) x, (int) y)) { y = oy; if (vy > 0) { stuck = true; vx = vy = 0; return; } vy = 0; }
        }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    private void trap(World g) {
        int t = ++hops;
        if (t == TRAP_OPEN) g.fx(Fx.TRAP, x, y, 0, owner);
        if (t > TRAP_OPEN && t < TRAP_END) {
            for (Robot r : g.robots) {
                if (!r.alive() || r.invuln > 0 || r.caged != null || r.cageImm > 0) continue; // atrae a todos, también a quien la puso
                float dx = x - r.px, dy = y - (r.py - 20), d = (float) StrictMath.hypot(dx, dy);
                if (d > TRAP_R) continue;
                float p = .4f + 3 * (1 - d / TRAP_R);
                r.vx += Math.signum(dx) * Math.min(p, Math.abs(dx) * .5f + .1f); if (dy < -10) r.vy = Math.min(r.vy, 0) - .2f; // hacia el centro
                if (inTrapBeam(r.px, r.py - r.h / 2f, 4) || inTrapBeam(r.px, r.py - 4, 4)) { // lo tocó el haz: queda atrapado
                    r.caged = this; r.cageHits = 0; r.bubble = null; r.lassoT = 0; r.rope = 0; r.vx = r.vy = 0;
                    g.fx(Fx.TRAP, x, y, 1, r.id); r.damage(g, TRAP_CATCH, 0, 0, owner, r.px, r.py - 30);
                }
            }
            for (Shot o : g.shots) if (o != this && !o.w.trap && !o.w.iwall && !o.w.poison && !o.w.cube && o.wait == 0 && !o.dead) {
                float dx = x - o.x, dy = y - 8 - o.y, d = (float) StrictMath.hypot(dx, dy);
                if (d < 14) { o.dead = true; g.fx(Fx.TRAP, o.x, o.y, 2, owner); continue; } // absorbido
                if (inTrapBeam(o.x, o.y, 0) && d > 1) { o.vx = dx / d * 5; o.vy = dy / d * 5; o.stuck = false; } // el haz lo chupa
                else if (d < TRAP_R && d > 1) { o.vx += dx / d * .5f; o.vy += dy / d * .5f; o.stuck = false; }
            }
            if (g.run != null) g.run.trapPull(g, x, y, owner); // y los enemigos de la base
            for (Prop p : g.props) if (!p.gone) { // y también las cajas
                float dx = x - (p.x + p.w / 2f), dy = y - (p.y + p.h / 2f), d = (float) StrictMath.hypot(dx, dy);
                if (d < 22 + p.w / 2f || inTrapBeam(p.x + p.w / 2f, p.y + p.h / 2f, p.w / 2f)) { if (hops % 6 == 0) g.hurt(p, 40); } // absorbida de a poco
                if (d < TRAP_R + p.w / 2f && d > 8 && hops % 4 == 0) g.push(p, dx / d * 1.2f, dy / d * 1.2f - .3f);
            }
        }
        boolean holding = false; for (Robot r : g.robots) if (r.caged == this) holding = true;
        if (holding && t >= TRAP_END - 2) { hops--; if (++holdT >= TRAP_HOLD) { trapRelease(g); hops = TRAP_END; } } // con alguien adentro, sigue abierta (hasta 10 s)
        if (t >= TRAP_BOOM) { trapRelease(g); dead = true; g.explode(x, y - 3, 12, 6, 6, .8f, owner); }
    }
    /** FLAME TOWER: llamas a cada lado sobre el piso, una tras otra hacia afuera, hasta que se acaba el suelo o hay una pared. */
    void towers(World g, float x0, float y0) {
        g.fx(Fx.EXPLODE, x0, y0, 14, owner);
        int dir = vx >= 0 ? 1 : -1; float gy = y0; // solo hacia donde iba la bola
        for (int k = 0; k <= 7; k++) {
            float px = x0 + dir * k * TOWER_GAP; int y = ground(g, px, gy); if (y < 0) break; gy = y;
            Shot f = g.spawn(w.tower, owner, px, y, 0, 0); f.wait = k * 4; f.life = w.tower.fuse;
        }
    }
    /** Primer suelo bajo (x, cerca de y): busca 26 px arriba y 40 abajo; -1 si no hay o es una pared. */
    static int ground(World g, float x, float y) {
        int ix = (int) x; if (ix < 0 || ix >= g.t.W) return -1;
        for (int yy = (int) y - 26; yy < (int) y + 40; yy++) if (!g.t.solid(ix, yy) && g.t.solid(ix, yy + 1)) return yy + 1;
        return -1;
    }
    /** Lengua de fuego de FLAME TOWER: crece en 5 etapas (como el dibujo del usuario), se mece arriba y al final se encoge. */
    public static final float[] TONGUE_H = {0, 10, 20, 34, 48, 62};
    public float tongueStage() { float up = 1 + age / 6f, down = life > 0 ? life / 3f : 5; return Math.max(0, Math.min(5, Math.min(up, down))); }
    public float tongueH() { float s = tongueStage(); int i = (int) s; return i >= 5 ? TONGUE_H[5] : TONGUE_H[i] + (TONGUE_H[i + 1] - TONGUE_H[i]) * (s - i); }
    /** Llama de FLAME TOWER: sube del piso y quema a quien esté encima (no al que la lanzó). */
    private void pillarMove(World g) {
        if (life > 0 && --life == 0) { dead = true; return; }
        if (g.wet(y - 4)) { dead = true; return; }
        int top = (int) (y - tongueH()); if (age % 6 == 1) for (Robot r : g.robots) if (r.alive() && r.id != owner && Math.abs(r.px - x) < 9 && r.py > top && r.py - r.h < y + 2) { r.damage(g, w.dmg, 0, -1.2f, owner, x, y - 20); g.burnChance(r, owner, .35f); }
        if (age % 4 == 0) g.igniteWood(x, y + 2, 6);
        if (age % 5 == 0) g.fx(Fx.SMOKE, x, y - tongueH(), 1, 0); // humo, como el napalm
    }
    /** BOOBLE SEAL: avanza lento, sube flotando y atrapa al primero que toca; con alguien adentro sube despacio y le quita vida. */
    private void bubbleMove(World g) {
        if (life > 0 && --life == 0) { pop(g); return; }
        if (held < 0) {
            vx *= .99f; vy = Math.max(-.7f, vy - .012f);
            float nx = x + vx, ny = y + vy;
            if (g.t.solid((int) nx, (int) ny - 8)) { vy = 0; ny = y; } if (g.t.solid((int) nx + (vx > 0 ? 8 : -8), (int) ny)) { vx = 0; nx = x; }
            x = nx; y = ny;
            if (!foeHeld && g.run != null) g.run.bubbleCatch(g, this);
            if (!foeHeld) for (Robot r : g.robots) if (r.alive() && r.bubble == null && (r.id != owner || age > 40) && Math.abs(r.px - x) < 18 && y > r.py - r.h - 14 && y < r.py + 8) {
                held = r.id; r.bubble = this; r.soak(g); r.bubbleHits = 0; r.vx = r.vy = 0; r.rope = 0; g.fx(Fx.LASSO, x, y, 1, r.id); y = r.py - r.h / 2f; x = r.px; life = 600; break; }
            if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
            return;
        }
        Robot r = g.robots[held];
        if (!r.alive() || r.bubble != this) { pop(g); return; }
        if (!g.t.solid((int) x, (int) (y - BUBBLE_R - 2)) && !g.t.solid((int) x - 14, (int) (y - BUBBLE_R + 4)) && !g.t.solid((int) x + 14, (int) (y - BUBBLE_R + 4))) y -= .35f; // sube despacio hasta el techo
        r.px = Math.round(x); r.py = Math.round(y + r.h / 2f); r.vx = r.vy = 0;
        if (age % BUBBLE_TICK == 0) r.damage(g, w.dmg, 0, 0, owner, x, y);
    }
    /** TORNADO GUN: corre pegado al piso; sube escalones chicos, cae si no hay suelo y se deshace contra una pared. */
    private void tornadoMove(World g) {
        if (life > 0 && --life == 0) { dead = true; return; }
        int dir = vx >= 0 ? 1 : -1; float nx = x + vx;
        if (g.t.solid((int) nx + dir * 6, (int) y - 4)) { // escalón: sube hasta 10 px
            int up = 0; while (up <= 10 && g.t.solid((int) nx + dir * 6, (int) y - 4 - up)) up++;
            if (up > 10) { dead = true; g.fx(Fx.SMOKE, x, y - 10, 1, 0); return; } y -= up;
        }
        x = nx;
        if (!g.t.solid((int) x, (int) y + 1)) { vy = Math.min(6, vy + .35f); y += vy; while (g.t.solid((int) x, (int) y)) { y--; vy = 0; } } else { vy = 0; while (g.t.solid((int) x, (int) y)) y--; }
        if (age % 3 == 0) g.fx(Fx.SMOKE, x - dir * 4, y - 2, 0, 0);
        for (Robot r : g.robots) if (r.alive() && r.id != owner && r.thrownT == 0 && Math.abs(r.px - x) < 14 && r.py > y - 46 && r.py - r.h < y) { // lo lanza para cualquier lado
            r.launch(g, g.rng.i(2) == 0 ? -1 : 1, owner, w.dmg); r.vx *= g.rng.r(.5f, 1.3f); r.vy = -g.rng.r(6, 11); }
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    /** TSUNAMI: ola que corre pegada al suelo, crece de chica a grande y rompe (al final o al tocar a alguien): ahí golpea. */
    public static final int WAVE_GROW = 50;
    public float waveH() { return 8 + 36 * Math.min(1, age / (float) WAVE_GROW); }
    private void waveMove(World g) {
        int dir = vx >= 0 ? 1 : -1; float nx = x + vx; boolean wall = false;
        if (g.t.solid((int) nx + dir * 6, (int) y - 4)) { int up = 0; while (up <= 10 && g.t.solid((int) nx + dir * 6, (int) y - 4 - up)) up++; if (up > 10) wall = true; else y -= up; }
        if (!wall) x = nx;
        if (!g.t.solid((int) x, (int) y + 1)) { vy = Math.min(6, vy + .35f); y += vy; while (g.t.solid((int) x, (int) y)) { y--; vy = 0; } } else { vy = 0; while (g.t.solid((int) x, (int) y)) y--; }
        float h = waveH(); boolean touch = false;
        for (Robot r : g.robots) if (r.alive() && r.id != owner && Math.abs(r.px - x) < 14 && r.py > y - h && r.py - r.h < y) touch = true;
        if (g.run != null && age > 6) for (BaseRun.Foe f : g.run.foes) if (f.alive && Math.abs(f.x - x) < 14 + f.hw && f.y > y - h && f.top() < y) touch = true;
        if (wall || touch || life <= 1 || age >= w.fuse) { breakWave(g, dir, h); return; }
        if (age % 4 == 0) g.fx(Fx.SPLASH, x - dir * 6, y - 2, 0, 0);
        if (x < 0 || y < 0 || x > g.t.W || y > g.t.H) dead = true;
    }
    void breakWave(World g, int dir, float h) {
        dead = true; float x0 = x - 12, x1 = x + dir * 34; if (x1 < x0) { float t = x0; x0 = x1; x1 = t; }
        for (Robot r : g.robots) if (r.alive() && r.id != owner && r.px > x0 - 8 && r.px < x1 + 8 && r.py > y - h - 10 && r.py - r.h < y + 4) { r.damage(g, w.dmg, dir * w.knock, -2.5f, owner, x, y - h / 2); r.vx += dir * 3; r.soak(g); }
        if (g.run != null) for (BaseRun.Foe f : g.run.foes) if (f.alive && f.x > x0 - 8 && f.x < x1 + 8 && f.y > y - h - 10 && f.top() < y + 4) { g.run.hurtAt(g, f, w.dmg); g.run.pushFoe(f, dir, w.knock); }
        g.fx(Fx.WAVE, x + dir * 10, y - h * .6f, h, owner).b = dir; // rompe en gotas finas (solo adorno) y suena a agua
    }
    /** La burbuja revienta y suelta a quien tenía. */
    public void pop(World g) {
        dead = true; g.fx(Fx.LASSO, x, y, 0, held < 0 ? owner : held);
        if (held >= 0) { Robot r = g.robots[held]; if (r.bubble == this) { r.bubble = null; r.vy = -2.5f; } held = -1; }
    }
    /** ICE SPIKES: forma una aguja de hielo arriba del punto (si está pegado al suelo, más arriba) que cuelga un momento y cae. */
    public void needleAt(World g, float px, float py) {
        int yy = (int) py, up = 0; while (up < 60 && !g.t.solid((int) px, yy - 1) && (up < 12 || g.t.solid((int) px, yy + 14))) { yy--; up++; }
        Shot n = g.spawn(w.splinter, owner, px, yy, 0, 0); if (n != null) n.wait = 14;
        g.fx(Fx.POWDER, px, yy, 1, owner);
    }
    /** TOXIC FOG: donde choca se abre una nube grande. */
    void fogCloud(World g) { g.fog(x, y, 44, owner); for (int k = 0; k < 4; k++) g.fog(x + (k % 2 == 0 ? -1 : 1) * 30, y + (k < 2 ? -18 : 14), 30, owner); g.fx(Fx.STEAM, x, y, 2, owner); }
    public void explode(World g) {
        if (w.aqua || w.breeze) { fade(g); return; } if (w.cursor) { dead = true; return; } // no explotan: se deshacen (la lengua de fuego revienta como el NAPALM)
        if (w.spike) { needleAt(g, x, y); dead = true; return; }
        if (w.fog) { fogCloud(g); dead = true; return; }
        dead = true;
        if (w.addDirt > 0) { g.t.addDirt((int) x, (int) y, w.addDirt); g.fx(Fx.CHIPS, x, y, 16, 0); return; }
        if (w.radius > 0) g.explode(x, y, w.radius, w.dmg, w.dig, w.knock, owner, w.boomStyle);
        if (w.splinter != null && w.splinter.hole) { g.spawn(w.splinter, owner, x, y - 4, 0, 0); return; } // BLACK HOLE BOMB: queda el agujero
        if (w.rain) { // MISILE RAIN: si estalla subiendo o en el techo, suelta misiles chicos que caen (sigue siendo lluvia aunque no haya espacio)
            if (vy < 1) for (int i = 0; i < w.nSplinter; i++) g.spawn(w.splinter, owner, x + (i - 1) * 6, y + 6, g.rng.r(-1.2f, 1.2f) + vx * .2f, g.rng.r(.5f, 1.5f));
            return;
        }
        if (w.splinter != null && w.nSplinter > 0) for (int i = 0; i < w.nSplinter; i++) {
            float a = g.rng.r(0, 6.283f), v = w.splinter.speed * g.rng.r(.5f, 1.1f);
            g.spawn(w.splinter, owner, x, y - 2, (float) StrictMath.cos(a) * v, (float) StrictMath.sin(a) * v - 1);
        }
    }
}
