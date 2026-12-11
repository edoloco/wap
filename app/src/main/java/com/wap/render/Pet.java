package com.wap.render;
import com.wap.core.Input;
/**
 * PET: la mascota WAP (primera versión, para ir probando ideas).
 * La primera vez muestra el arranque: pantalla negra con texto tipo BIOS, la gema latiendo y "mantén apretado para darle energía".
 * Después vive en su escritorio con cuatro medidores (energía, temperatura, limpieza y ánimo) que cambian con el tiempo real,
 * aunque el juego esté cerrado, pero nunca se muere: sin energía queda en "pantalla azul" hasta que le das una batería.
 * Crece con la experiencia: etapas 1 y 2 (gema), y desde la 3 se separa en tres familias según lo que más comió
 * (chips: núcleo; baterías y módulos: placa; RAM: memoria), hasta la etapa 5. Las piezas se ganan peleando en WAP.
 */
public final class Pet {
    final App a;
    // ---------- Estado (se guarda en la Store con claves "pet.*")
    public boolean exists; public String name = "WAP"; public int stage = 1, fam = -1; public float energy = 80, temp = 30, clean = 80, mood = 70, xp; long last;
    static final String[] ITEMS = {"BATERÍA", "DISIPADOR", "RAM", "CHIP", "ANTIVIRUS", "MÓDULO"};
    static final String[] ITEM_DO = {"+ENERGÍA", "ENFRÍA", "+MEMORIA", "+RAPIDEZ", "LIMPIA Y CURA", "+ELEMENTO"};
    public static final int BAT = 0, FAN = 1, RAM = 2, CHIP = 3, AV = 4, MOD = 5;
    public final int[] inv = {3, 2, 2, 2, 1, 0}, ate = new int[6];
    /** Experiencia para pasar de cada etapa a la siguiente (índice = etapa actual). */
    static final int[] NEXT = {0, 60, 150, 300, 500, 0};
    static final int MAX_STAGE = 5;
    /** Cuánto cambian los medidores por hora (con el juego cerrado o abierto). */
    static final float E_H = 6, C_H = 4, M_H = 5;

    // ---------- Pantalla
    public static final int INTRO = 0, HOME = 1, FEED = 2, NAME = 3;
    public int view = INTRO, t, introT, charge, actT, act = -1, petT, evoT, evoFrom; boolean holding; float bob; String msg = ""; int msgT;
    /** Reloj: en las pruebas se puede adelantar. */
    long now() { return System.currentTimeMillis() + skew; } public long skew;

    Pet(App a) { this.a = a; load(); }
    void load() {
        Store s = a.st; exists = s.get("pet.existe", "0").equals("1"); if (!exists) return;
        name = s.get("pet.nombre", "WAP"); stage = num(s.get("pet.etapa", "1"), 1); fam = num(s.get("pet.familia", "-1"), -1);
        energy = fl(s.get("pet.energia", "80")); temp = fl(s.get("pet.temp", "30")); clean = fl(s.get("pet.limpieza", "80")); mood = fl(s.get("pet.animo", "70")); xp = fl(s.get("pet.xp", "0"));
        last = lg(s.get("pet.ultimo", "" + now()));
        String[] iv = s.get("pet.inv", "").split(","), at = s.get("pet.comio", "").split(",");
        for (int i = 0; i < 6; i++) { if (iv.length == 6) inv[i] = num(iv[i], inv[i]); if (at.length == 6) ate[i] = num(at[i], 0); }
    }
    public void save() {
        if (!exists) return; Store s = a.st;
        s.put("pet.existe", "1"); s.put("pet.nombre", name); s.put("pet.etapa", "" + stage); s.put("pet.familia", "" + fam);
        s.put("pet.energia", "" + energy); s.put("pet.temp", "" + temp); s.put("pet.limpieza", "" + clean); s.put("pet.animo", "" + mood); s.put("pet.xp", "" + xp); s.put("pet.ultimo", "" + last);
        StringBuilder iv = new StringBuilder(), at = new StringBuilder(); for (int i = 0; i < 6; i++) { if (i > 0) { iv.append(','); at.append(','); } iv.append(inv[i]); at.append(ate[i]); }
        s.put("pet.inv", iv.toString()); s.put("pet.comio", at.toString());
    }
    static int num(String s, int d) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; } }
    static float fl(String s) { try { return Float.parseFloat(s.trim()); } catch (Exception e) { return 50; } }
    static long lg(String s) { try { return Long.parseLong(s.trim()); } catch (Exception e) { return System.currentTimeMillis(); } }
    static float cl(float v) { return Math.max(0, Math.min(100, v)); }

    /** Al entrar desde el menú: la intro si no hay mascota; si hay, pone al día los medidores por el tiempo que pasó. */
    void enter() { load(); t = 0; act = -1; evoT = 0; if (!exists) { view = INTRO; introT = 0; charge = 0; } else { view = HOME; catchUp(); } }
    /** El tiempo real que pasó desde la última vez (como máximo 3 días, para no castigar tanto). */
    public void catchUp() {
        long n = now(); float h = Math.max(0, Math.min(72, (n - last) / 3600000f)); last = n; if (h <= 0) return;
        boolean cared = energy > 50 && clean > 50 && mood > 50;
        energy = cl(energy - E_H * h); clean = cl(clean - C_H * h); mood = cl(mood - M_H * h * (clean <= 0 ? 2 : 1)); temp = 30 + (temp - 30) * (float) Math.pow(.5, h); // se enfría solo, hacia 30
        if (cared && h >= 1) grow(Math.min(30, 10 * (int) h), false); // bien cuidado mientras no estabas: un poco de experiencia
        save();
    }
    boolean sick() { return clean <= 0; } boolean hot() { return temp >= 80; } boolean blue() { return energy <= 0; }
    boolean night() { int hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); return hr >= 22 || hr < 7; }

    // ---------- Tick (60 por segundo)
    void tick(int keys, int press) {
        t++; if (msgT > 0) msgT--; bob = (float) Math.sin(t * .08f);
        if (view == INTRO) { introTick(keys); return; }
        if (view == NAME) return;
        if (t % 60 == 0) { catchUp(); }
        if (evoT > 0) { if (--evoT == 0) { say("¡" + name + " EVOLUCIONÓ! ETAPA " + stage); a.au.play(Audio.BIG); } return; }
        if (actT > 0 && --actT == 0) act = -1;
        if (petT > 0) petT--;
        if (view == FEED && (press & Input.B) != 0) { view = HOME; a.focus = 0; return; }
        a.navList(press);
    }
    void say(String m) { msg = m; msgT = 150; }
    /** Arranque: 0-200 texto BIOS; luego la gema late y espera energía (mantener A o tocar la gema); al llenarse destella y pide nombre. */
    void introTick(int keys) {
        introT++;
        if (introT < 230) return;
        boolean h = holding || (keys & Input.A) != 0;
        if (charge < 100) { if (h) { charge++; if (charge % 10 == 0) a.au.play(Audio.MENU); if (charge == 100) { a.au.play(Audio.BIG); introT = 10000; } } else if (charge > 0 && t % 3 == 0) charge--; return; }
        if (introT == 10000 + 90) { view = NAME; askName(); }
    }
    void askName() {
        Runnable born = () -> { exists = true; stage = 1; fam = -1; energy = 80; temp = 30; clean = 80; mood = 70; xp = 0; last = now(); save(); view = HOME; a.focus = 0; say("¡HOLA, " + name + "!"); };
        if (a.dev == null) { name = "WAP"; born.run(); return; }
        a.dev.askText("Nombre de tu WAP", "", 12, n -> { name = n == null || n.trim().isEmpty() ? "WAP" : App.clean(n).toUpperCase(); born.run(); });
    }
    void down(float x, float y) { holding = true; if (view == HOME && evoT == 0 && overPet(x, y)) pet(); }
    void up() { holding = false; }

    // ---------- Acciones
    public void feed(int i) {
        if (inv[i] <= 0) { say("NO TIENES " + ITEMS[i] + ": GÁNALAS PELEANDO EN WAP"); return; }
        inv[i]--; ate[i]++;
        switch (i) {
            case BAT: energy = cl(energy + 35); break;
            case FAN: temp = Math.max(20, temp - 30); break;
            case RAM: mood = cl(mood + 10); break;
            case CHIP: energy = cl(energy + 10); break;
            case AV: clean = 100; break;
            case MOD: mood = cl(mood + 15); break;
        }
        act = 0; actT = 50; a.au.play(Audio.PICK); say(name + " COMIÓ " + ITEMS[i]);
        grow(i == AV ? 4 : 12, true); save();
    }
    void wash() {
        if (blue()) { say("NO RESPONDE: DALE UNA BATERÍA"); return; }
        clean = cl(clean + 40); act = 1; actT = 70; a.au.play(Audio.WATER); say("¡LIMPIO!"); grow(5, true); save();
    }
    void play() {
        if (blue()) { say("NO RESPONDE: DALE UNA BATERÍA"); return; }
        if (night()) { say(name + " ESTÁ EN REPOSO: ES DE NOCHE"); return; }
        if (energy < 10) { say("TIENE MUY POCA ENERGÍA PARA JUGAR"); return; }
        mood = cl(mood + 20); energy = cl(energy - 8); temp = Math.min(100, temp + 12); act = 2; actT = 90; a.au.play(Audio.JUMP); say("¡A JUGAR!"); grow(8, true); save();
    }
    void pet() { if (petT > 0 || blue()) return; petT = 40; mood = cl(mood + 4); a.au.play(Audio.MENU); save(); }
    /** Suma experiencia; al llenarla evoluciona (en la etapa 2 elige la familia según lo que más comió). */
    void grow(float n, boolean show) {
        if (stage >= MAX_STAGE) return;
        if (sick()) n *= .5f; xp += n;
        if (xp >= NEXT[stage]) {
            xp -= NEXT[stage]; evoFrom = stage; stage++;
            if (stage == 3) { int chips = ate[CHIP], board = ate[BAT] + ate[MOD], mem = ate[RAM]; fam = chips >= board && chips >= mem ? 0 : board >= mem ? 1 : 2; }
            if (show) evoT = 150; else say(name + " EVOLUCIONÓ MIENTRAS NO ESTABAS");
        }
    }
    /** Premio por pelear en WAP: piezas al azar (más si ganó). */
    public String reward(boolean win) {
        if (!exists) return null; load();
        java.util.Random r = new java.util.Random(); int n = win ? 2 : 1; StringBuilder s = new StringBuilder();
        for (int k = 0; k < n; k++) { int i = r.nextInt(100) < 8 ? MOD : r.nextInt(5); inv[i]++; if (s.length() > 0) s.append(" Y "); s.append(ITEMS[i]); }
        energy = cl(energy - 5); temp = Math.min(100, temp + 8); grow(win ? 10 : 5, false); save();
        return name + " GANÓ " + s;
    }

    // ---------- Dibujo
    float petX, petY, petC; int petW, petH;
    boolean overPet(float x, float y) { return x > petX - petW * petC / 2 - 10 && x < petX + petW * petC / 2 + 10 && y > petY - petH * petC - 10 && y < petY + 10; }
    void draw(Gfx g) {
        float W = a.W, H = a.H;
        if (view == INTRO || view == NAME) { intro(g, W, H); return; }
        desk(g, W, H);
        String[] spr = PetArt.of(stage, fam);
        if (evoT > 0) { int k = evoT / (evoT > 60 ? 10 : 4); spr = k % 2 == 0 ? spr : PetArt.of(evoFrom, fam); }
        petW = spr[0].length(); petH = spr.length; petC = Math.max(3, Math.min(9, (float) Math.floor(Math.min(W * .3f, H * .38f) / Math.max(petW, petH))));
        petX = W / 2; petY = H - Math.min(30, H * .11f) - 30;
        float hop = act == 2 ? Math.abs((float) Math.sin(actT * .25f)) * 26 : petT > 0 ? Math.abs((float) Math.sin(petT * .25f)) * 10 : 0;
        boolean sleep = night() && !blue();
        float py = petY - hop - (sleep || blue() ? 0 : bob * 2);
        // sombra
        g.rect(petX - petW * petC * .4f, petY + 2, petW * petC * .8f, 4, 0x55000000);
        int tint = hot() ? 0x55FF3020 : sleep ? 0x55101330 : 0;
        PetArt.draw(g, spr, petX, py, petC, sick() ? t / 6 : 0, tint);
        if (evoT > 0 && (evoT / 5) % 2 == 0) g.rect(0, 0, W, H, 0x40FFFFFF);
        // efectos
        if (act == 0) for (int i = 0; i < 6; i++) { float k = (50 - actT) / 50f; g.rect(petX - 30 + i * 12, py - petH * petC - 10 - k * 30 + (i % 2) * 6, 4, 4, i % 2 == 0 ? App.GOLD : App.MINT); }
        if (act == 1) for (int i = 0; i < 10; i++) { float ang = i * .63f + t * .1f, rr = petW * petC * .55f; g.circle(petX + (float) Math.cos(ang) * rr, py - petH * petC / 2 + (float) Math.sin(ang) * rr * .6f, 3 + i % 3, 0xCCBFE8FF, 0xFFFFFFFF, 1); }
        if (petT > 0) { float k = (40 - petT) / 40f; heart(g, petX + petW * petC * .4f, py - petH * petC - 6 - k * 16); }
        if (hot()) for (int i = 0; i < 3; i++) { float k = ((t + i * 20) % 60) / 60f; g.circle(petX - 12 + i * 12, py - petH * petC - k * 24, 3 + k * 4, (int) ((1 - k) * 160) << 24 | 0xFFFFFF, 0, 0); }
        if (sick()) a.txtS(g, "VIRUS", petX + petW * petC / 2 + 6, py - petH * petC + 6, 8, App.RED, -1);
        if (sleep) a.txtS(g, "Z z", petX + petW * petC / 2 + 4, py - petH * petC - 4 - (t / 20 % 3) * 3, 12, App.CREAM, -1);
        // nombre y etapa
        a.txtS(g, name, W / 2, 44, 16, App.GOLD, 0);
        a.txt(g, stage < 3 ? "ETAPA " + stage + " · GEMA" : "ETAPA " + stage + " · " + FAM[fam], W / 2, 56, 8, App.MUTE, 0);
        meters(g, W, H);
        if (blue()) bsod(g, W, H);
        if (view == FEED) feedMenu(g, W, H); else buttons(g, W, H);
        if (msgT > 0 && view != FEED) { float tw = Math.min(W - 10, PixelFont.width(msg, 8) + 14); float my = H - Math.min(30, H * .11f) - 16; g.rect(W / 2 - tw / 2, my - 10, tw, 14, 0xE01B1F4A); a.txt(g, msg, W / 2, my, 8, App.CREAM, 0); }
    }
    static final String[] FAM = {"NÚCLEO", "PLACA", "MEMORIA"};
    void heart(Gfx g, float x, float y) { int c = App.PINK; g.rect(x, y, 3, 3, c); g.rect(x + 4, y, 3, 3, c); g.rect(x - 1, y + 2, 9, 3, c); g.rect(x + 1, y + 5, 5, 2, c); g.rect(x + 2, y + 7, 3, 1, c); }
    /** El escritorio: una placa madre oscura con pistas. */
    void desk(Gfx g, float W, float H) {
        g.clear(0xFF0E1A16);
        for (int i = 0; i < 14; i++) { float y = 8 + i * (H / 14); int c = 0xFF16302A; g.rect(0, y, W, 1, c); if (i % 3 == 0) g.rect((i * 53) % W, y - 3, 6, 6, 0xFF1F4038); }
        for (int i = 0; i < 9; i++) { float x = (i * 71 + 20) % W; g.rect(x, 0, 1, H, 0xFF13261F); }
        g.rect(0, H * .74f + 6, W, H * .26f, 0x30000000);
    }
    void meters(Gfx g, float W, float H) {
        String[] l = {"ENERGÍA", "TEMP.", "LIMPIEZA", "ÁNIMO"}; float[] v = {energy, temp, clean, mood};
        float bw = Math.min(110, (W - 30) / 4), x0 = W / 2 - bw * 2 - 6, y = 6;
        for (int i = 0; i < 4; i++) {
            float x = x0 + i * (bw + 4); boolean bad = i == 1 ? v[i] >= 80 : v[i] < 25;
            int c = i == 1 ? (v[i] >= 80 ? App.RED : v[i] >= 60 ? App.GOLD : App.SKY) : v[i] > 50 ? App.MINT : v[i] > 25 ? App.GOLD : App.RED;
            a.txt(g, l[i], x + 1, y + 7, 8, bad && t / 20 % 2 == 0 ? App.RED : App.CREAM, -1);
            g.rect(x, y + 10, bw, 6, App.DEEP); g.rect(x + 1, y + 11, (bw - 2) * v[i] / 100f, 4, c);
        }
        if (stage < MAX_STAGE) { float x = x0, w = bw * 4 + 12; g.rect(x, y + 20, w, 2, App.DEEP); g.rect(x, y + 20, w * Math.min(1, xp / NEXT[stage]), 2, App.PURPLE); }
    }
    void bsod(Gfx g, float W, float H) {
        g.rect(0, H * .24f, W, H * .3f, 0xE01E3AA8);
        a.txt(g, ":(  " + name + " SE QUEDÓ SIN ENERGÍA", W / 2, H * .33f, 8, App.CREAM, 0);
        a.txt(g, "DALE UNA BATERÍA PARA REINICIARLO", W / 2, H * .33f + 12, 8, App.CREAM, 0);
    }
    void buttons(Gfx g, float W, float H) {
        String[] l = {"ALIMENTAR", "LIMPIAR", "JUGAR", "VOLVER"};
        Runnable[] r = {() -> { view = FEED; a.focus = 0; }, this::wash, this::play, () -> a.go(App.HOME)};
        float gap = 4, bw = (W - 12 - gap * 3) / 4, bh = Math.min(30, H * .11f), y = H - bh - 6;
        for (int i = 0; i < 4; i++) a.fat(g, 6 + i * (bw + gap), y, bw, bh, l[i], i, i == 3 ? 0xFF4A5590 : App.BLUE, r[i]);
    }
    void feedMenu(Gfx g, float W, float H) {
        float pw = Math.min(W - 16, 420), ph = H * .42f, x = W / 2 - pw / 2, y = H - ph - 6;
        a.box(g, x, y, pw, ph, 0xF01B1F4A, App.BLUE, App.DEEP);
        a.txtS(g, "¿QUÉ LE DAS?", W / 2, y + 12, 8, App.GOLD, 0);
        float cw = (pw - 16 - 8) / 3, ch = (ph - 40 - 4) / 2;
        for (int i = 0; i < 6; i++) {
            final int k = i; float bx = x + 8 + (i % 3) * (cw + 4), by = y + 18 + (i / 3) * (ch + 4);
            a.fat(g, bx, by, cw, ch, ITEMS[i] + " x" + inv[i] + "\n" + ITEM_DO[i], i, inv[i] > 0 ? (i == MOD ? 0xFF6A2FB0 : App.BLUE) : 0xFF3A3F66, () -> { feed(k); view = HOME; a.focus = 0; });
        }
        a.fat(g, x + 8, y + ph - 18, pw - 16, 14, "CERRAR", 6, 0xFF4A5590, () -> { view = HOME; a.focus = 0; });
    }
    /** El arranque: texto tipo BIOS y la gema que espera su energía. */
    void intro(Gfx g, float W, float H) {
        g.clear(0xFF000000);
        String[] bios = {"WAP BIOS V2.0  (C) 2002", "PROBANDO MEMORIA ...... OK", "DETECTANDO HARDWARE ...", "1 NÚCLEO ENCONTRADO", "SIN ENERGÍA"};
        int chars = introT / 2, y = 14;
        for (String l : bios) { if (chars <= 0) break; String s = l.substring(0, Math.min(l.length(), chars)); chars -= l.length() + 6; a.txt(g, s, 8, y, 8, l.startsWith("SIN") ? App.RED : 0xFFB8C4B8, -1); y += 11; }
        if (introT < 200) { if (t / 15 % 2 == 0) g.rect(8 + 0, y - 7, 5, 8, 0xFFB8C4B8); return; }
        float k = Math.min(1, (introT - 200) / 30f), pulse = .5f + .5f * (float) Math.sin(t * (.06f + charge * .002f));
        String[] spr = PetArt.G1; petW = spr[0].length(); petH = spr.length; petC = Math.max(6, (float) Math.floor(H * .32f / petH)); petX = W / 2; petY = H * .66f;
        int glow = (int) (k * (40 + 120 * pulse * (.3f + charge / 140f))) << 24 | 0x00E436;
        float gr = petW * petC * (.6f + charge / 200f); for (int i = 4; i >= 1; i--) g.circle(petX, petY - petH * petC / 2, gr * (.5f + i * .2f), ((glow >>> 24) / (2 + i)) << 24 | 0x00E436, 0, 0);
        int tint = charge >= 100 ? 0 : (int) ((1 - charge / 100f) * 200) << 24 | 0x000000;
        if (k > 0) PetArt.draw(g, spr, petX, petY, petC, 0, tint);
        if (introT >= 10000) { int f = introT - 10000; if (f < 30) g.rect(0, 0, W, H, (int) ((1 - f / 30f) * 255) << 24 | 0xFFFFFF); a.txtS(g, "ENCENDIDO", W / 2, H * .88f, 16, App.MINT, 0); return; }
        if (introT >= 230) {
            g.rect(W / 2 - 60, H * .8f, 120, 6, 0xFF1A1A1A); g.rect(W / 2 - 59, H * .8f + 1, 118 * charge / 100f, 4, App.MINT);
            if (t / 30 % 2 == 0 || charge > 0) a.txt(g, "MANTÉN APRETADA LA GEMA PARA DARLE ENERGÍA", W / 2, H * .8f + 18, 8, App.CREAM, 0);
        }
        a.btn(0, 0, W, H, () -> { }); // tocar no hace nada más: lo que cuenta es mantener (down/up)
    }
}
