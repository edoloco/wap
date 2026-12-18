package com.wap.render;
import com.wap.core.*;
import com.wap.net.*;
import java.util.ArrayList; import java.util.List;
/** Pantallas y flujo de la aplicación. No conoce Android; recibe entradas y dibuja por Gfx. */
public final class App {
    public static final int TITLE = 0, ARMS = 1, PLAY = 2, PAUSE = 3, OVER = 4, PAINT = 5, LOBBY = 6, EDIT = 7, LEVEL_LIST = 8, RIVALS = 9, LEVEL_SEL = 10, PAD_EDIT = 11, DEV = 12, CUSTOM = 13, BASES = 14, BASE_EDIT = 15, HOME = 16, PET = 17;
    /** Servicios del teléfono para jugar en red. */
    public interface Device { String name(); void listen(boolean on);
        /** Pide un texto con el teclado del teléfono; done recibe el texto o null si se cancela. */
        default void askText(String title, String current, int max, java.util.function.Consumer<String> done) {}
        /** Pide un número con el teclado numérico; done recibe el número o null si se cancela. */
        default void askNumber(String title, int current, java.util.function.Consumer<Integer> done) { askText(title, "" + current, 3, t -> { try { done.accept(t == null ? null : Integer.valueOf(t.trim())); } catch (NumberFormatException e) { done.accept(null); } }); }
        /** WiFi en modo de baja latencia durante la partida en línea (sin ahorro de energía). */
        default void lowLatency(boolean on) {}
        /** Cierra el juego. */
        default void exit() {} }
    static final int[] SWATCH = {0xFF5E5650, 0xFFFF0000, 0xFFFF7A00, 0xFFFFD200, 0xFF19C24A, 0xFF00B8D4, 0xFF1266FF, 0xFF8214FF, 0xFFFF2FA8, 0xFF2A2A2A};
    static final int RED = 0xFFE8323C, INK = RobotArt.INK, WHITE = 0xFFFFFFFF, MUTE = 0xFF9AA6D6, LINE = 0xFFCBD2DC;
    /** Paleta de la interfaz en pixel art. */
    static final int NAVY = 0xFF1B1F4A, BLUE = 0xFF2E4BA8, SKY = 0xFF5FA8FF, GOLD = 0xFFFFC83D, CREAM = 0xFFFFF4D6, MINT = 0xFF3DDC97, PINK = 0xFFFF6FA0, DEEP = 0xFF101330, PURPLE = 0xFF8214FF;
    public float uiScale = 1;
    static final String[] LEVELS = {"FÁCIL", "NORMAL", "DIFÍCIL"}; static final float[] SKILL = {.45f, .9f, 1.6f};
    static final int[] LIVES = {3, 5, 10, 15, 30}; static final int LIVES_MAX = 999; // LIVES: opciones de antes (para leer lo guardado)
    static final String[] DEF = {"GRENADE", "BAZOOKA", "PLASMA CANNON", "PLASMA GUN"};
    static final int SLOTS = Robot.SLOTS;
    static String key(int i) { return "arma" + (i == 3 ? 4 : i); } // conserva lo elegido en versiones anteriores
    public int screen = HOME, keys, last, focus; public boolean padSeen, startKey; public Updater up; public Device dev;
    /** Vida máxima de los personajes (PERSONALIZAR), para probar el equilibrio. */
    int hpMax = 100; static final int HP_MIN = 25, HP_TOP = 1000, HP_STEP = 25;
    /** Modo desarrollador: se activa tocando 10 veces FAN en el menú de armas. Solo fuera de línea. */
    /** Toque en un lugar del menú de la caja de arma: esa combinación + A durante 2 cuadros (viaja como entrada normal, también en línea). */
    int forceIn, forceT;
    int netDev; boolean devMode, devGod, devStill, devAmmo, devDmg; int devSpeed = 100, devShot = 100, devPrizes = 4, devKinds = 7, fanTaps; long fanLast; float devAcc;
    static final int SPEED_MIN = 25, SPEED_MAX = 200, SPEED_STEP = 5;
    /** Números de daño flotando: x, y (mundo), valor, tiempo. */
    final ArrayList<float[]> dmgNums = new ArrayList<>();
    String myName = ""; String[] names = {"PLAYER 1", "PLAYER 2"};
    /** Niveles guardados: archivos de la app. levelName es el elegido para jugar ("" = aleatorio). */
    public Files files = new Files.Memory(); String levelName = ""; final Editor editor = new Editor(this); final BaseEditor baseEd = new BaseEditor(this);
    /** Base que se está jugando (null: batalla), si se prueba desde su editor y la que se lleva a una sala en línea. */
    Base playBase, netBase; boolean testingBase; String baseMenu; int basePage;
    /** Nivel que se está probando desde el editor (al terminar se vuelve al editor). */
    String testing; Level testLevel;
    public String levelName() { return levelName; }
    /** Nivel recibido del otro teléfono en una partida en línea, para ofrecer conservarlo al final. */
    Level received; boolean receivedSaved;
    // ---------- Rivales (solo contra la máquina): cantidad, modo, y por rival dificultad, armas y color o equipo
    static final int MAX_RIVALS = 4;
    static final int[] RIVAL_COLORS = {0xFF1266FF, 0xFFE0302A, 0xFF2BAA4A, 0xFFE8B21E, 0xFFB04FD8, 0xFFFF7A1A, 0xFF23C8C8, 0xFFEDEDED, 0xFF2A2A2A};
    static final int[] TEAM_COLORS = {0xFFE0302A, 0xFF1266FF, 0xFF2BAA4A, 0xFFE8B21E}; static final String[] TEAM_NAMES = {"ROJO", "AZUL", "VERDE", "AMARILLO"};
    int rivals = 1, myTeam; boolean teams;
    final int[] rLevel = {1, 1, 1, 1}, rColor = {0, 1, 2, 3}, rTeam = {1, 1, 1, 1}; final boolean[] rRandom = {true, true, true, true};
    final int[][] rSlots = new int[MAX_RIVALS][SLOTS];
    /** Para la pantalla de armas: -1 son las tuyas; 0..3, las de ese rival. */
    int armsFor = -1;
    public int[] eslots() { return armsFor < 0 ? slots : rSlots[armsFor]; }
    Bot[] bots = new Bot[0];
    void loadRivals() {
        try {
            rivals = Math.max(1, Math.min(MAX_RIVALS, Integer.parseInt(st.get("rivales", "1")))); teams = st.get("equipos", "0").equals("1"); myTeam = Integer.parseInt(st.get("miequipo", "0")) & 3;
            for (int i = 0; i < MAX_RIVALS; i++) {
                String[] p = st.get("rival" + i, "").split(",");
                if (p.length < 8) { rLevel[i] = i == 0 ? level : 1; for (int k = 0; k < SLOTS; k++) rSlots[i][k] = Wpn.index(DEF[k]); continue; }
                rLevel[i] = Integer.parseInt(p[0]) % 3; rColor[i] = Integer.parseInt(p[1]) % RIVAL_COLORS.length; rTeam[i] = Integer.parseInt(p[2]) & 3; rRandom[i] = p[3].equals("1");
                for (int k = 0; k < SLOTS; k++) rSlots[i][k] = Math.floorMod(Integer.parseInt(p[4 + k]), Wpn.ALL.length);
            }
        } catch (Exception e) { }
    }
    void saveRivals() {
        st.put("rivales", "" + rivals); st.put("equipos", teams ? "1" : "0"); st.put("miequipo", "" + myTeam);
        for (int i = 0; i < MAX_RIVALS; i++) { StringBuilder b = new StringBuilder(rLevel[i] + "," + rColor[i] + "," + rTeam[i] + "," + (rRandom[i] ? 1 : 0)); for (int k = 0; k < SLOTS; k++) b.append(',').append(rSlots[i][k]); st.put("rival" + i, b.toString()); }
    }
    int myColor = 0xFF5E5650, me; boolean online, hosting; Lockstep ls; Link link; Lan.Browser browser; Lan.Beacon beacon; java.net.ServerSocket server;
    volatile Link pending; volatile Link.Hello pendHost, pendGuest; volatile String netMsg = ""; String toast = ""; int toastT; volatile boolean busy;
    final Store st; final Audio au; public final TouchPad pad = new TouchPad(); public final Renderer ren = new Renderer();
    public World w; Bot bot; float W = 640, H = 360, u = 1; int cd; int paintRow, level = 1, lives = 10, selSlot = 3, cur, seed = 12345, overT; long frames;
    final int[] slots = new int[SLOTS]; final int[] in = new int[2];
    final ArrayList<float[]> btns = new ArrayList<>(); final ArrayList<Runnable> acts = new ArrayList<>();
    final RobotArt.View hero = RobotArt.poster();

    public App(Store st, Audio au) {
        this.st = st; this.au = au;
        pet = new Pet(this);
        for (int i = 0; i < SLOTS; i++) { slots[i] = Wpn.index(st.get(key(i), DEF[i])); }
        try { myColor = 0xFF000000 | Integer.parseInt(st.get("traje", "5E5650"), 16); } catch (Exception e) { }
        try { armsSort = Math.max(0, Math.min(2, Integer.parseInt(st.get("ordenarmas", "0")))); } catch (Exception e) { }
        try { hpMax = Math.max(HP_MIN, Math.min(HP_TOP, Integer.parseInt(st.get("vidamax", "100")))); } catch (Exception e) { }
        pad.load(st.get("mando", ""));
        String dv = st.get("dev", ""); devMode = dv.startsWith("1"); if (dv.length() >= 5) { devGod = dv.charAt(1) == '1'; devStill = dv.charAt(2) == '1'; devAmmo = dv.charAt(3) == '1'; devDmg = dv.charAt(4) == '1'; }
        try { devSpeed = Math.max(SPEED_MIN, Math.min(SPEED_MAX, Integer.parseInt(st.get("devvel", "100")))); devShot = Math.max(SPEED_MIN, Math.min(SPEED_MAX, Integer.parseInt(st.get("devarmas", "100")))); String[] pz = st.get("devpremios", "4,7").split(","); devPrizes = Math.max(0, Math.min(12, Integer.parseInt(pz[0]))); devKinds = Integer.parseInt(pz[1]) & 7; } catch (Exception e) { }
        myName = clean(st.get("nombre", "")); levelName = st.get("nivel", "");
        try { level = Integer.parseInt(st.get("level", "1")); lives = Integer.parseInt(st.get("vidas", "" + LIVES[Math.max(0, Math.min(LIVES.length - 1, Integer.parseInt(st.get("lives", "2"))))])); lives = Math.max(1, Math.min(LIVES_MAX, lives)); } catch (Exception e) { }
        loadRivals();
    }
    public void seed(int s) { seed = s; }
    public void start() {
        if (playBase != null) { startBase(); return; }
        seed = seed * 1103515245 + 12345; Rng r = new Rng(seed ^ 0x5A5A);
        int n = 1 + rivals; Wpn[][] loads = new Wpn[n][SLOTS]; int[] team = new int[n];
        for (int k = 0; k < SLOTS; k++) loads[0][k] = Wpn.ALL[Wpn.usable(slots[k])];
        int[] en = Wpn.enabled(); for (int i = 1; i < n; i++) for (int k = 0; k < SLOTS; k++) loads[i][k] = Wpn.ALL[rRandom[i - 1] ? en[r.i(en.length)] : Wpn.usable(rSlots[i - 1][k])];
        boolean oneTeam = true; for (int i = 0; i < rivals; i++) oneTeam &= rTeam[i] == myTeam;
        for (int i = 0; i < n; i++) team[i] = !teams ? i : i == 0 ? myTeam : oneTeam ? (myTeam + 1) % 4 : rTeam[i - 1]; // si todos quedan en tu equipo, los rivales pasan al siguiente
        for (int i = 0; i < n; i++) RobotArt.COLOR[i] = teams ? TEAM_COLORS[team[i]] : i == 0 ? myColor : RIVAL_COLORS[rColor[i - 1]];
        if (!teams) for (int i = 1; i < n; i++) { // si un rival se parece a ti o a otro, toma un color libre
            boolean clash = near(RobotArt.COLOR[i], myColor); for (int j = 1; j < i; j++) clash |= RobotArt.COLOR[j] == RobotArt.COLOR[i];
            if (!clash) continue;
            for (int c : RIVAL_COLORS) { boolean ok = !near(c, myColor); for (int j = 0; j < i; j++) ok &= !near(c, RobotArt.COLOR[j]); if (ok) { RobotArt.COLOR[i] = c; break; } }
        }
        me = 0; online = false;
        Level lv = testing != null ? testLevel : levelName.isEmpty() ? null : loadLevel(levelName);
        if (lv == null && testing == null && !levelName.isEmpty()) { levelName = ""; save(); } // el nivel elegido ya no existe
        w = new World(seed, lives, loads, team, lv); w.setMaxHp(hpMax); if (devMode) { w.godId = devGod ? 0 : -1; w.ammoId = devAmmo ? 0 : -1; w.robotRate = devSpeed / 100f; w.shotRate = devShot / 100f; w.bonusMax = devPrizes; w.bonusKinds = devKinds; } devAcc = 0; dmgNums.clear(); ren.reset(w); cd = 90; screen = PLAY; overT = 0;
        bots = new Bot[n]; for (int i = 1; i < n; i++) bots[i] = new Bot(seed + i, i, SKILL[rLevel[i - 1]]);
        String[] nm = new String[n]; nm[0] = or(myName, "PLAYER 1"); for (int i = 1; i < n; i++) nm[i] = "PLAYER " + (i + 1);
        setNames(nm, n > 2); ren.teams = teams;
        pad.clear();
    }
    // ---------- BASES
    /** Juega la base elegida, solo: el jugador con sus 4 armas; sin rivales. */
    void startBase() {
        seed = seed * 1103515245 + 12345; Wpn[][] loads = new Wpn[2][SLOTS];
        for (int k = 0; k < SLOTS; k++) { loads[0][k] = Wpn.ALL[Wpn.usable(slots[k])]; loads[1][k] = loads[0][k]; }
        RobotArt.COLOR[0] = myColor; me = 0; online = false;
        w = new World(seed, lives, loads, playBase, false); w.setMaxHp(hpMax);
        if (devMode) { w.godId = devGod ? 0 : -1; w.ammoId = devAmmo ? 0 : -1; w.robotRate = devSpeed / 100f; w.shotRate = devShot / 100f; }
        devAcc = 0; dmgNums.clear(); ren.reset(w); cd = 90; screen = PLAY; overT = 0; bots = new Bot[2]; ren.teams = false;
        setNames(new String[]{or(myName, "PLAYER 1"), "PLAYER 2"}, false); pad.clear();
    }
    static String baseFile(String name) { return file(name).replace(".wapn", ".wapb"); }
    List<String> baseCache;
    public List<String> baseNames() {
        if (baseCache == null) {
            List<String> l = new ArrayList<>();
            for (String f : files.list()) if (f.endsWith(".wapb")) { Base b = loadBaseFile(f); if (b != null) l.add(b.name); }
            java.util.Collections.sort(l); baseCache = l;
        }
        return new ArrayList<>(baseCache);
    }
    Base loadBaseFile(String f) { try { byte[] d = files.read(f); return d == null ? null : Base.load(d); } catch (Exception e) { return null; } }
    public Base loadBase(String name) { return loadBaseFile(baseFile(name)); }
    public void saveBase(Base b) { files.write(baseFile(b.name), b.save()); baseCache = null; forgetThumb(BASE_TAG + b.name); }
    void deleteBase(String name) { files.delete(baseFile(name)); baseCache = null; forgetThumb(BASE_TAG + name); }
    String unusedBaseName() { List<String> l = baseNames(); for (int i = 1; ; i++) { String n = "BASE " + i; if (!l.contains(n)) return n; } }
    public void openBaseEditor(Base b) { baseEd.open(b); go(BASE_EDIT); }
    /** Sale del editor de bases: la guarda (o la borra) y vuelve a la lista del editor. */
    public void leaveBaseEditor(boolean delete) {
        if (delete) { deleteBase(baseEd.b.name); toast = "BASE BORRADA"; } else { saveBase(baseEd.b); toast = "BASE GUARDADA"; }
        toastT = 120; testingBase = false; playBase = null; go(LEVEL_LIST);
    }
    void testBase() { saveBase(baseEd.b); playBase = baseEd.b; testingBase = true; testing = null; startBase(); }
    void renameBase() {
        if (dev == null) return; final String old = baseEd.b.name;
        dev.askText("Nombre de la base", old, NAME_MAX, n -> {
            if (n == null) return; n = clean(n); if (n.isEmpty() || n.equals(old)) return;
            if (baseNames().contains(n)) { toast = "YA EXISTE UNA BASE CON ESE NOMBRE"; toastT = 150; return; }
            deleteBase(old); baseEd.b.name = n; saveBase(baseEd.b);
        });
    }
    /** Para las pruebas: herramienta del editor de bases (y su opción: material, enemigo o premio) y aplicarla en un punto de la base. */
    public void baseEdTool(int tool, int opt, int move) { baseEd.tool = tool; if (tool == BaseEditor.PIECE) baseEd.mat = opt; if (tool == BaseEditor.ENEMY) baseEd.enemy = opt; if (tool == BaseEditor.PRIZE) baseEd.prize = opt; baseEd.move = move; }
    public void baseEdApply(float x, float y) { baseEd.begin(); baseEd.apply(x, y); baseEd.end(); }
    public Base baseEdBase() { return baseEd.b; }
    public void baseEdUndo() { baseEd.restore(baseEd.undo, baseEd.redo); }
    public void baseEdTest() { testBase(); }
    public void tickN(int n) { for (int i = 0; i < n; i++) tick(); }
    public World world() { return w; }
    public void showFight() { fightT = FIGHT_T - 14; }
    public boolean usesPointers() { return screen == EDIT || screen == PAD_EDIT || screen == BASE_EDIT; }
    static final String BASE_TAG = "\u0002", NEW_BASE = "\u0001BASE";
    /** BASES: las bases creadas en el editor. Tocar una abre un menú chico: jugar solo o llevarla a una sala en línea. */
    void basesScreen(Gfx g) {
        List<String> l = new ArrayList<>(); for (String n : baseNames()) l.add(BASE_TAG + n);
        basePage = grid(g, "BASES", l, basePage, baseMenu, n -> baseMenu = n, l.isEmpty() ? "AÚN NO HAY BASES · CRÉALAS EN EL EDITOR DE NIVELES" : l.size() + (l.size() == 1 ? " BASE" : " BASES"));
        if (toastT > 0) { g.rect(0, 22, W, 14, RED); txtS(g, toast, W / 2, 33, 8, CREAM, 0); }
        if (baseMenu != null) {
            veil(g); String n = baseMenu.substring(1); btns.clear(); acts.clear();
            txtS(g, n, W / 2, H * .3f, fit(n, 24 * u, W - 20), GOLD, 0);
            menu(g, W / 2 - 120 * u, H * .38f, 240 * u, new String[]{"JUGAR", "CREAR SALA EN LÍNEA", "VOLVER"}, new Runnable[]{
                () -> { Base b = loadBase(n); baseMenu = null; if (b != null) { playBase = b; testingBase = false; testing = null; start(); } },
                () -> { Base b = loadBase(n); if (b == null) return; if (!b.canOnline()) { toast = "EN LÍNEA: LA SALA DEL JEFE DEBE IR AL FINAL, A LA DERECHA"; toastT = 200; baseMenu = null; return; } baseMenu = null; netBase = b; openLobby(); },
                () -> baseMenu = null});
        }
    }
    // ---------- Niveles guardados
    static String file(String name) { return name.replaceAll("[^A-Z0-9ÁÉÍÓÚÑÜ _-]", "_") + ".wapn"; }
    /** Nombres de los niveles guardados: se leen una vez (solo la cabecera de cada archivo) y se guardan en memoria. */
    List<String> namesCache;
    void levelsChanged() { namesCache = null; }
    public List<String> levelNames() {
        if (namesCache == null) {
            List<String> l = new ArrayList<>();
            for (String f : files.list()) if (f.endsWith(".wapn")) { byte[] d = files.read(f); String n = d == null ? null : Level.peekName(d); if (n != null) l.add(n); }
            java.util.Collections.sort(l); namesCache = l;
        }
        return new ArrayList<>(namesCache);
    }
    Level loadFile(String f) { try { byte[] d = files.read(f); return d == null ? null : Level.load(d); } catch (Exception e) { return null; } }
    Level loadLevel(String name) { return loadFile(file(name)); }
    /** Guarda el nivel y su captura chica (archivo .wapt), que es lo que muestra SELECCIONA NIVEL. */
    void saveLevel(Level l) {
        files.write(file(l.name), l.save()); forgetThumb(l.name); levelsChanged();
        int[] t = l.snapshot(THUMB, THUMB_H); byte[] b = new byte[t.length * 4];
        for (int i = 0; i < t.length; i++) { b[i * 4] = (byte) (t[i] >> 24); b[i * 4 + 1] = (byte) (t[i] >> 16); b[i * 4 + 2] = (byte) (t[i] >> 8); b[i * 4 + 3] = (byte) t[i]; }
        files.write(thumbFile(l.name), b);
    }
    static String thumbFile(String name) { return file(name).replace(".wapn", ".wapt"); }
    void deleteLevel(String name) { files.delete(file(name)); files.delete(thumbFile(name)); forgetThumb(name); levelsChanged(); }
    String unusedName(String base) { List<String> l = levelNames(); for (int i = 1; ; i++) { String n = base + " " + i; if (!l.contains(n)) return n; } }
    public void openEditor(Level l) { editor.open(l); go(EDIT); }
    /** Sale del editor: guarda (o borra) el nivel y vuelve a la lista. */
    public void leaveEditor(boolean delete) {
        if (delete) { deleteLevel(editor.name); if (editor.name.equals(levelName)) { levelName = ""; save(); } toast = "NIVEL BORRADO"; }
        else { saveLevel(editor.level()); toast = "NIVEL GUARDADO"; }
        toastT = 120; editor.close(); testing = null; go(LEVEL_LIST);
    }
    /** Prueba el nivel contra el rival; al terminar se vuelve al editor. */
    void testLevel() { Level l = editor.level(); saveLevel(l); testLevel = l; testing = l.name; editor.close(); start(); }
    void backToEditor() { if (testingBase && playBase != null) { Base b = playBase; playBase = null; testingBase = false; openBaseEditor(b); return; } Level l = testLevel; testing = null; testLevel = null; openEditor(l); }
    void renameLevel() {
        if (dev == null) return; final String old = editor.name;
        dev.askText("Nombre del nivel", old, NAME_MAX, n -> {
            if (n == null) return; n = clean(n); if (n.isEmpty() || n.equals(old)) return;
            if (levelNames().contains(n)) { toast = "YA EXISTE UN NIVEL CON ESE NOMBRE"; toastT = 150; return; }
            deleteLevel(old); editor.name = n; saveLevel(editor.level()); if (old.equals(levelName)) { levelName = n; save(); }
        });
    }
    /** Cambia el nivel para jugar: aleatorio y después los guardados. */
    public void nextLevel() {
        List<String> l = levelNames(); l.add(0, "");
        int i = l.indexOf(levelName); levelName = l.get((i + 1) % l.size()); save();
    }
    static final String NEW_EMPTY = "\u0001VACIO", NEW_RANDOM = "\u0001AZAR";
    /** EDITOR DE NIVELES: los mismos cuadritos con miniatura; los dos primeros crean un nivel nuevo. */
    void levels(Gfx g) {
        List<String> l = levelNames(); int nl = l.size(); l.add(0, NEW_BASE); l.add(0, NEW_RANDOM); l.add(0, NEW_EMPTY); List<String> bs = baseNames(); for (String n : bs) l.add(BASE_TAG + n);
        levelPage = grid(g, "EDITOR DE NIVELES", l, levelPage, null, n -> {
            if (n.equals(NEW_BASE)) { Base b = Base.empty(unusedBaseName()); saveBase(b); openBaseEditor(b); }
            else if (n.startsWith(BASE_TAG)) { Base b = loadBase(n.substring(1)); if (b != null) openBaseEditor(b); }
            else if (n.equals(NEW_EMPTY)) openEditor(Level.empty(unusedName("NIVEL")));
            else if (n.equals(NEW_RANDOM)) { seed = seed * 1103515245 + 12345; openEditor(Level.random(seed, unusedName("NIVEL"))); }
            else { Level v = loadLevel(n); if (v != null) openEditor(v); }
        }, nl + (nl == 1 ? " NIVEL" : " NIVELES") + " · " + bs.size() + (bs.size() == 1 ? " BASE" : " BASES"));
        if (toastT > 0) { g.rect(0, 22, W, 14, MINT); txtS(g, toast, W / 2, 33, 8, CREAM, 0); }
    }
    int levelPage, selPage;
    /** Con mando, marca el botón elegido en pantallas con muchos botones. */
    void focusBox(Gfx g) {
        if (!padSeen || btns.isEmpty()) return; focus = Math.floorMod(focus, btns.size()); float[] b = btns.get(focus);
        int x = Math.round(b[0]) - 1, y = Math.round(b[1]) - 1, w2 = Math.round(b[2] - b[0]) + 2, h2 = Math.round(b[3] - b[1]) + 2;
        g.rect(x, y, w2, 1, GOLD); g.rect(x, y + h2 - 1, w2, 1, GOLD); g.rect(x, y, 1, h2, GOLD); g.rect(x + w2 - 1, y, 1, h2, GOLD);
    }
    /** Botón chico de texto. */
    void chip(Gfx g, float x, float y, float w, float h, String t, boolean on, Runnable r) {
        box(g, x, y, w, h, on ? GOLD : BLUE, on ? CREAM : SKY, on ? 0xFFB8862A : NAVY); label(g, t, x, y, w, h, on ? DEEP : CREAM, on ? 0 : DEEP); btn(x, y, w, h, r);
    }
    void swatch(Gfx g, float x, float y, float w, float h, int c, String t, Runnable r) {
        box(g, x, y, w, h, c, RobotArt.mixLight(c), RobotArt.mixDark(c)); if (t != null) txtS(g, t, x + w / 2, y + h / 2 + 3.5f, 8, CREAM, 0); btn(x, y, w, h, r);
    }
    /** Pantalla RIVALES: cuántos, modo (todos contra todos o equipos) y por rival dificultad, armas y color o equipo. */
    void rivalsScreen(Gfx g) {
        sky(g);
        float cw = Math.min(W - 8, 400), x0 = (W - cw) / 2, y = 4;
        txtS(g, "RIVALES", W / 2, y + 13, 16, GOLD, 0); y += 22;
        txt(g, "CUÁNTOS", x0, y + 12, 8, CREAM, -1);
        for (int i = 1; i <= MAX_RIVALS; i++) { final int k = i; chip(g, x0 + 50 + (i - 1) * 20, y, 18, 17, "" + i, rivals == i, () -> rivals = k); }
        chip(g, x0 + 140, y, cw - 140, 17, teams ? "MODO  EQUIPOS" : "MODO  TODOS CONTRA TODOS", false, () -> teams = !teams); y += 21;
        if (teams) {
            txt(g, "TU EQUIPO", x0, y + 12, 8, CREAM, -1);
            swatch(g, x0 + 60, y, 80, 17, TEAM_COLORS[myTeam], TEAM_NAMES[myTeam], () -> myTeam = (myTeam + 1) % 4);
            txt(g, "LOS DEL MISMO EQUIPO NO SE HACEN DAÑO", x0 + 148, y + 12, 8, MUTE, -1); y += 21;
        }
        for (int i = 0; i < rivals; i++) {
            final int k = i; float rh = 21;
            box(g, x0, y, cw, rh, 0xE61B1F4A, BLUE, DEEP);
            int col = teams ? TEAM_COLORS[rTeam[i]] : RIVAL_COLORS[rColor[i]];
            swatch(g, x0 + 3, y + 3, teams ? 62 : 18, rh - 6, col, teams ? TEAM_NAMES[rTeam[i]] : null, () -> { if (teams) rTeam[k] = (rTeam[k] + 1) % 4; else rColor[k] = (rColor[k] + 1) % RIVAL_COLORS.length; });
            float lx = x0 + (teams ? 70 : 26);
            txt(g, "PLAYER " + (i + 2), lx, y + 14, 8, GOLD, -1);
            float bx = lx + 56, bw2 = (x0 + cw - 3 - bx) / 2 - 2;
            chip(g, bx, y + 3, bw2, rh - 6, LEVELS[rLevel[i]], false, () -> rLevel[k] = (rLevel[k] + 1) % 3);
            chip(g, bx + bw2 + 4, y + 3, bw2, rh - 6, rRandom[i] ? "ARMAS AL AZAR" : "ARMAS ELEGIDAS", false, () -> { armsFor = k; selSlot = 0; go(ARMS); });
            y += rh + 2;
        }
        float by = H - 22;
        box(g, W / 2 - 60, by, 120, 19, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", W / 2, by + 13, 8, CREAM, 0);
        btn(W / 2 - 60, by, 120, 19, () -> { saveRivals(); go(CUSTOM); });
    }
    // ---------- SELECCIONA NIVEL: cuadritos con miniatura y nombre
    static final int THUMB = 80, THUMB_H = 44;
    final java.util.HashMap<String, int[]> thumbs = new java.util.HashMap<>(); final java.util.HashMap<String, Integer> thumbIds = new java.util.HashMap<>(); final java.util.HashSet<Integer> thumbUp = new java.util.HashSet<>();
    void forgetThumb(String name) { thumbs.remove(name); Integer id = thumbIds.get(name); if (id != null) thumbUp.remove(id); }
    int[] thumb(String name) {
        int[] t = thumbs.get(name); if (t != null) return t;
        t = new int[THUMB * THUMB]; int[] snap = null;
        byte[] b = name.isEmpty() || name.startsWith("\u0001") || name.startsWith(BASE_TAG) ? null : files.read(thumbFile(name)); // la captura guardada junto al nivel
        if (name.startsWith(BASE_TAG) || name.equals(NEW_BASE)) { Base bb = name.equals(NEW_BASE) ? Base.empty("") : loadBase(name.substring(1)); if (bb != null) snap = bb.snapshot(THUMB, THUMB_H); b = null; }
        if (b != null && b.length == THUMB * THUMB_H * 4) { snap = new int[THUMB * THUMB_H]; for (int i = 0; i < snap.length; i++) snap[i] = (b[i * 4] & 255) << 24 | (b[i * 4 + 1] & 255) << 16 | (b[i * 4 + 2] & 255) << 8 | b[i * 4 + 3] & 255; }
        if (snap == null && !name.startsWith(BASE_TAG) && !name.equals(NEW_BASE)) { // niveles guardados antes de esta versión (o el aleatorio): se hace la captura una vez
            Level l = name.isEmpty() ? Level.random(4242, "") : name.equals(NEW_EMPTY) ? Level.empty("") : loadLevel(name);
            if (l != null) { if (!name.isEmpty() && !name.startsWith("\u0001")) saveLevel(l); snap = l.snapshot(THUMB, THUMB_H); }
        }
        if (snap != null) System.arraycopy(snap, 0, t, 0, snap.length);
        thumbs.put(name, t); if (!thumbIds.containsKey(name)) thumbIds.put(name, 1_000_000 + thumbIds.size()); thumbUp.remove(thumbIds.get(name));
        return t;
    }
    void levelSel(Gfx g) {
        List<String> l = levelNames(); l.add(0, "");
        selPage = grid(g, "SELECCIONA NIVEL", l, selPage, levelName, n -> { levelName = n; save(); go(CUSTOM); }, l.size() - 1 == 0 ? "AÚN NO HAY NIVELES GUARDADOS" : (l.size() - 1) + " GUARDADOS + ALEATORIO");
    }
    int gridCols() { return Math.max(3, Math.min(5, (int) ((W - 12) / 96))); }
    int pageOf(String name) { List<String> l = levelNames(); l.add(0, ""); int i = Math.max(0, l.indexOf(name)); return i / (gridCols() * 2); }
    /**
     * Cuadritos con miniatura y nombre, por páginas (2 filas). Se cambia de página con las flechas, tocando los puntitos
     * de abajo o deslizando el dedo a los lados. Devuelve la página actual.
     */
    int grid(Gfx g, String title, List<String> items, int page, String selected, java.util.function.Consumer<String> pick, String info) {
        sky(g);
        txtS(g, title, W / 2, 15, 16, GOLD, 0);
        int cols = gridCols(), per = cols * 2, pages = Math.max(1, (items.size() + per - 1) / per); page = Math.max(0, Math.min(page, pages - 1)); gridPages = pages;
        float cw = Math.min(96, (W - 12) / cols), ch = 62, gw = cw * cols, x0 = (W - gw) / 2, y0 = 32;
        txt(g, info + (pages > 1 ? " · DESLIZA PARA VER MÁS" : ""), W / 2, 28, 8, MUTE, 0);
        for (int k = 0; k < per; k++) {
            int i = page * per + k; if (i >= items.size()) break;
            final String n = items.get(i); float x = x0 + k % cols * cw, y = y0 + k / cols * (ch + 4); boolean sel = n.equals(selected), make = n.startsWith("\u0001"), isBase = n.startsWith(BASE_TAG);
            box(g, x + 2, y, cw - 4, ch, sel ? GOLD : make ? MINT : isBase ? PURPLE : BLUE, sel ? CREAM : make ? 0xFF9CF5C9 : isBase ? 0xFFB46BFF : SKY, sel ? 0xFFB8862A : make ? 0xFF1F8A5B : isBase ? 0xFF4A00A8 : NAVY);
            int[] t = thumb(n.equals(NEW_RANDOM) ? "" : n); int id = thumbIds.get(n.equals(NEW_RANDOM) ? "" : n); boolean fresh = thumbUp.add(id);
            float tx = Math.round(x + cw / 2 - THUMB / 2f), ty = y + 4;
            g.rect(tx - 1, ty - 1, THUMB + 2, THUMB_H + 2, INK); g.tile(id, t, THUMB, fresh, tx, ty);
            if (n.isEmpty()) txtS(g, "?", x + cw / 2, ty + 32, 24, GOLD, 0);
            if (make) { g.rect(tx, ty, THUMB, THUMB_H, 0x88101330); txtS(g, "+", x + cw / 2, ty + 32, 24, MINT, 0); }
            if (isBase) { g.rect(tx, ty, 26, 9, 0xCC4A00A8); txt(g, "BASE", tx + 13, ty + 8, 8, CREAM, 0); }
            String shown = n.isEmpty() ? "ALEATORIO" : n.equals(NEW_EMPTY) ? "NUEVO VACÍO" : n.equals(NEW_RANDOM) ? "NUEVO AL AZAR" : n.equals(NEW_BASE) ? "NUEVA BASE" : isBase ? n.substring(1) : n;
            int fit = (int) ((cw - 8) / 6); if (shown.length() > fit) shown = shown.substring(0, Math.max(3, fit - 1)) + ".";
            txtS(g, shown, x + cw / 2, y + ch - 7, 8, sel ? DEEP : CREAM, 0);
            btn(x + 2, y, cw - 4, ch, () -> pick.accept(n));
        }
        // navegación: flechas, puntitos por página (tocables) y deslizar
        float by = H - 21; final int pg = page;
        if (pages > 1) {
            arrow(g, 6, by, 34, 18, -1, () -> gridGo(-1));
            if (pages <= 12) { float dx = 10, sx = W / 2 - 40 - pages * dx / 2; for (int p = 0; p < pages; p++) { final int q = p; g.rect(Math.round(sx + p * dx), Math.round(by + 6), 6, 6, p == pg ? GOLD : 0xFF4A5590); btn(sx + p * dx - 2, by, dx, 18, () -> gridSet(q)); } }
            else txt(g, (page + 1) + " / " + pages, W / 2 - 40, by + 12, 8, CREAM, 0);
            arrow(g, W - 40 - 96, by, 34, 18, 1, () -> gridGo(1));
        }
        chip(g, W - 98, by, 92, 18, "VOLVER", false, () -> go(screen == LEVEL_SEL ? CUSTOM : TITLE));
        return page;
    }
    int gridPages = 1;
    /** Botón con flecha de pixel art (la fuente no tiene < ni >). */
    void arrow(Gfx g, float x, float y, float w, float h, int dir, Runnable r) {
        chip(g, x, y, w, h, "", false, r);
        int cx = Math.round(x + w / 2), cy = Math.round(y + h / 2 - 1);
        for (int i = 0; i < 5; i++) g.rect(cx + (dir > 0 ? -2 + i : 2 - i), cy - 4 + i, 1, 9 - 2 * i, CREAM);
    }
    void gridSet(int p) { if (screen == LEVEL_SEL) selPage = p; else if (screen == BASES) basePage = p; else levelPage = p; focus = 0; }
    void gridGo(int d) { int p = (screen == LEVEL_SEL ? selPage : screen == BASES ? basePage : levelPage) + d; gridSet(Math.floorMod(p, Math.max(1, gridPages))); au.play(Audio.MENU); }
    // ---------- Deslizar el dedo en las pantallas de cuadritos: el toque se decide al soltar
    float swX0, swX, swTapX, swTapY; boolean swOn;
    boolean gridScreen() { return (screen == LEVEL_SEL || screen == LEVEL_LIST || screen == BASES) && baseMenu == null; }
    /** Para las pruebas: elegir herramienta y aplicarla en un punto del mapa. */
    public void editorTool(int t) { editor.setTool(t); }
    public void editorFill(boolean f) { editor.fill = f; }
    public void setRivals(int n, boolean t) { rivals = n; teams = t; }
    public int selPageNow() { return selPage; }
    public float[] editorWorldAt(float sx, float sy) { return new float[]{editor.wx(sx), editor.wy(sy)}; }
    /** Para las pruebas: deslizar un dedo en pantalla (coordenadas de la pantalla). */
    public void swipe(float x0, float y0, float x1, float y1) { tap(x0, y0); drag(x0, y0); drag(x1, y1); up(); }
    public void saveTestLevel(String n) { Level l = Level.random(n.hashCode(), n); if (n.equals("PLAYA")) l.water = 650; saveLevel(l); }
    public int editorSolidCount() { int c = 0; for (int i = 0; i < editor.w.t.m.length; i += 7) { int k = editor.w.t.m[i]; if (k == Terrain.EARTH || k == Terrain.WOOD) c++; } return c * 7; }
    public void editorApply(int x, int y) { editor.apply(x, y); }
    public World editorWorld() { return editor.w; }
    public boolean devOn() { return devMode; }
    public int armsCur() { return cur; }
    public void devSet(boolean god, boolean still, boolean ammo, boolean dmg, int speed) { devGod = god; devStill = still; devAmmo = ammo; devDmg = dmg; devSpeed = speed; devShot = speed; }
    public void fanTapTest() { for (int i = 0; i < Wpn.ALL.length; i++) if (Wpn.ALL[i].name.equals("FAN")) { frames++; fanTap(i); } }
    public float uiW() { return W; }
    public float uiH() { return H; }
    public int editorCell() { return editor.cellSize; }
    public void editorMat(int m) { editor.mat = m; }
    public long editorUndoBytes() { long b = 0; for (Editor.Snap e : editor.undo) b += e.bytes; for (Editor.Snap e : editor.redo) b += e.bytes; return b; }
    public void editorUndo() { editor.undo(); }
    public void editorRedo() { editor.redo(); }
    public void editorStroke(float x0, float y0, float x1, float y1) { editor.lastX = Float.NaN; editor.strokeTo(x0, y0); editor.strokeTo(x1, y1); editor.end(); }
    public void editorSize(int k) { if (editor.tool == Editor.PIXEL) editor.cellSize = k; else editor.size = k; }
    public void editorPanel(int p) { editor.panel = p; }
    static final int NAME_MAX = 12;
    /** Nombre en mayúsculas, sin saltos de línea y con largo máximo. */
    static String clean(String n) { if (n == null) return ""; n = n.replaceAll("[\\r\\n\\t|]", " ").trim().toUpperCase(); return n.length() > NAME_MAX ? n.substring(0, NAME_MAX) : n; }
    static String or(String n, String d) { n = clean(n); return n.isEmpty() ? d : n; }
    void setNames(String a, String b, boolean show) { setNames(new String[]{a, b}, show); }
    void setNames(String[] n, boolean show) { names = n; ren.names = names; ren.showNames = show; ren.feedClear(); }
    static boolean near(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), l = (a & 255) - (b & 255);
        return r * r + g * g + l * l < 14000;
    }
    // ---------- Partida en red local
    Link.Hello hello(int seedV, int lives) {
        Link.Hello h = new Link.Hello(); h.rules = World.rules(); h.seed = seedV; h.lives = lives; h.color = myColor; h.slots = slots.clone();
        h.name = myName;
        if (netBase != null && seedV != 0) h.base = netBase.save(); // la base viaja en el saludo, como los niveles
        if (devMode && seedV != 0) { h.dev = (devGod ? 1 : 0) | (devAmmo ? 2 : 0) | (devDmg ? 4 : 0) | 8; h.devSpeed = devSpeed; h.devShot = devShot; h.devPrizes = devPrizes; h.devKinds = devKinds; } // solo cuentan las del anfitrión
        if (seedV != 0 && !levelName.isEmpty()) { Level lv = loadLevel(levelName); if (lv != null) h.level = lv.save(); } // el anfitrión manda su nivel
        return h;
    }
    void openLobby() {
        go(LOBBY); netMsg = netBase != null ? "Crea la sala con la base " + netBase.name + ". El otro teléfono se une desde EN LÍNEA; tú juegas la base y él la juega en espejo." : "Busca una sala o crea la tuya. Ambos teléfonos deben estar en la misma red Wi-Fi."; if (dev != null) dev.listen(true);
        try { if (browser == null) browser = new Lan.Browser(); } catch (Exception e) { netMsg = "No se pueden buscar salas en esta red. Igual puedes crear una."; }
    }
    /** Solo para pruebas de escritorio. */
    public void openLobbyForTest() { openLobby(); }
    synchronized void closeLobby() {
        if (browser != null) { browser.close(); browser = null; } if (beacon != null) { beacon.close(); beacon = null; }
        if (server != null) { try { server.close(); } catch (Exception e) { } server = null; }
        hosting = false; busy = false; if (dev != null) dev.listen(false);
    }
    void hostRoom() {
        if (busy) return; busy = true; hosting = true; if (browser != null) { browser.close(); browser = null; }
        final String name = (!myName.isEmpty() ? "Sala de " + myName : dev != null ? dev.name() : "Sala WAP") + (netBase != null ? " · BASE " + netBase.name : "");
        if (server != null) { try { server.close(); } catch (Exception e) { } server = null; } // una sala anterior que quedó abierta
        new Thread(() -> {
            try {
                java.net.ServerSocket ss; try { ss = new java.net.ServerSocket(Link.PORT); } catch (Exception e) { ss = new java.net.ServerSocket(0); }
                Lan.Beacon bc = new Lan.Beacon(name, ss.getLocalPort(), World.rules());
                synchronized (this) {
                    if (!hosting) { bc.close(); ss.close(); return; } // se canceló mientras se abría: no dejar un anuncio huérfano (salía la sala duplicada)
                    if (beacon != null) beacon.close(); server = ss; beacon = bc;
                }
                netMsg = name + " está abierta. Esperando que el otro teléfono se una...";
                Link l = Link.accept(ss);
                synchronized (this) { if (beacon != null) { beacon.close(); beacon = null; } } // ya entró alguien: la sala deja de anunciarse
                seed = seed * 1103515245 + 12345; Link.Hello mine = hello(seed, lives | hpMax << 16); l.send(mine); // la vida máxima del anfitrión va junto a las vidas
                Link.Hello peer = l.readHello();
                if (peer.rules != World.rules()) { l.close(); netMsg = "El otro teléfono tiene otra versión o armas distintas (armas.txt). Instalen el mismo APK en ambos."; busy = false; hosting = false; return; }
                pendHost = mine; pendGuest = peer; pending = l;
            } catch (Exception e) {
                if (hosting) netMsg = "No se pudo abrir la sala en esta red.";
                synchronized (this) { if (beacon != null) { beacon.close(); beacon = null; } } busy = false; hosting = false;
            }
        }, "sala").start();
    }
    void joinRoom(Lan.Room r) {
        if (busy) return;
        if (r.rules != World.rules()) { netMsg = "Esa sala usa otra versión del juego o armas distintas. Instalen el mismo APK en ambos."; return; }
        busy = true; netMsg = "Conectando con " + r.name + "...";
        new Thread(() -> {
            try {
                Link l = Link.connect(r.ip, r.port); Link.Hello host = l.readHello(); Link.Hello mine = hello(0, 0); l.send(mine);
                if (host.rules != World.rules()) { l.close(); netMsg = "Esa sala usa otra versión del juego o armas distintas."; busy = false; return; }
                pendHost = host; pendGuest = mine; pending = l;
            } catch (Exception e) { netMsg = "No se pudo conectar con " + r.name + ". Revisa que estén en la misma red."; busy = false; }
        }, "unirse").start();
    }
    void startOnline() {
        Link l = pending; pending = null; Link.Hello h = pendHost, c = pendGuest; me = hosting ? 0 : 1; closeLobby();
        Wpn[] a = new Wpn[SLOTS], b = new Wpn[SLOTS];
        for (int i = 0; i < SLOTS; i++) { a[i] = Wpn.ALL[Math.floorMod(h.slots[i], Wpn.ALL.length)]; b[i] = Wpn.ALL[Math.floorMod(c.slots[i], Wpn.ALL.length)]; }
        int peer = me == 0 ? c.color : h.color; if (near(peer, myColor)) peer = near(myColor, 0xFF1266FF) ? 0xFFFF0000 : 0xFF1266FF;
        RobotArt.COLOR[me] = myColor; RobotArt.COLOR[1 - me] = peer;
        Level lv = null; received = null; receivedSaved = false;
        if (h.level.length > 0) try { lv = Level.load(h.level); } catch (Exception e) { endOnline("El nivel del otro teléfono no se pudo abrir."); return; }
        if (lv != null && me == 1) { received = lv; receivedSaved = levelNames().contains(lv.name) && java.util.Arrays.equals(loadLevel(lv.name).save(), h.level); } // se descarga solo para esta partida
        int hostHp = h.lives >>> 16; Base hb = null; if (h.base.length > 0) try { hb = Base.load(h.base); } catch (Exception e) { endOnline("La base del otro teléfono no se pudo abrir."); return; }
        w = hb != null ? new World(h.seed, h.lives & 0xFFFF, new Wpn[][]{a, b}, hb, true) : new World(h.seed, h.lives & 0xFFFF, a, b, lv); playBase = null; w.setMaxHp(hostHp == 0 ? 100 : hostHp); netDev = h.dev;
        if ((h.dev & 8) != 0) { w.godId = (h.dev & 1) != 0 ? World.EVERYONE : -1; w.ammoId = (h.dev & 2) != 0 ? World.EVERYONE : -1; w.robotRate = h.devSpeed / 100f; w.shotRate = h.devShot / 100f; w.bonusMax = h.devPrizes; w.bonusKinds = h.devKinds; }
        bot = null; link = l; l.startReader(); ls = new Lockstep(l, me); online = true;
        ren.reset(w); cd = 90; screen = PLAY; overT = 0; pad.clear();
        String hn = or(h.name, "PLAYER 1"), cn = or(c.name, "PLAYER 2"); if (hn.equals(cn)) cn = cn.length() < NAME_MAX - 1 ? cn + " 2" : "PLAYER 2";
        setNames(hn, cn, true); // en línea se ve el nombre de cada uno sobre su personaje
        if (dev != null) dev.lowLatency(true);
        ren.teams = false;
    }
    /** Guarda el nivel recibido (con otro nombre si ya hay uno igual). */
    void keepReceived() {
        Level l = received; if (l == null) return;
        if (levelNames().contains(l.name)) l.name = unusedName(l.name.length() > NAME_MAX - 3 ? l.name.substring(0, NAME_MAX - 3) : l.name);
        saveLevel(l); receivedSaved = true; toast = "NIVEL GUARDADO: " + l.name; endOnline(null); toastT = 200;
    }
    void endOnline(String msg) {
        if (link != null) link.close(); link = null; ls = null; online = false; if (dev != null) dev.lowLatency(false);
        if (msg != null) { toast = msg; toastT = 300; }
        go(TITLE);
    }
    /** Al cerrar la app. */
    public void quit() { if (online) endOnline(null); closeLobby(); }
    public void back() {
        if (screen == PET) { if (pet.view == Pet.FEED) { pet.view = Pet.HOME; focus = 0; } else go(HOME); return; }
        if (screen == TITLE) { go(HOME); return; }
        if (screen == LOBBY) { closeLobby(); go(TITLE); return; }
        if (screen == OVER && online) { endOnline(null); return; }
        if (screen == PAINT) { save(); go(CUSTOM); return; }
        if (screen == CUSTOM) { go(TITLE); return; }
        if (screen == PAD_EDIT) { save(); go(PAINT); return; }
        if (screen == DEV) { save(); go(TITLE); return; }
        if (screen == EDIT) { leaveEditor(false); return; }
        if (screen == BASE_EDIT) { leaveBaseEditor(false); return; }
        if (screen == BASES) { if (baseMenu != null) baseMenu = null; else go(TITLE); return; }
        if (testingBase && (screen == OVER || screen == PAUSE)) { backToEditor(); return; }
        if (screen == LEVEL_LIST) { go(TITLE); return; }
        if (screen == LEVEL_SEL) { go(CUSTOM); return; }
        if (screen == RIVALS) { saveRivals(); go(CUSTOM); return; }
        if (testing != null && (screen == OVER || screen == PAUSE)) { backToEditor(); return; }
        if (screen == PLAY) screen = PAUSE; else if (screen == PAUSE) screen = PLAY; else if (screen == ARMS) { save(); saveRivals(); go(armsFor >= 0 ? RIVALS : TITLE); } else if (screen == OVER) go(TITLE);
    }
    public void pauseNow() { if (screen == PLAY) screen = PAUSE; }
    void save() { st.put("traje", String.format("%06X", myColor & 0xFFFFFF)); st.put("nombre", myName); st.put("nivel", levelName); for (int i = 0; i < SLOTS; i++) st.put(key(i), Wpn.ALL[slots[i]].name); st.put("level", "" + level); st.put("vidas", "" + lives); st.put("vidamax", "" + hpMax); st.put("mando", pad.save()); st.put("dev", (devMode ? "1" : "0") + (devGod ? "1" : "0") + (devStill ? "1" : "0") + (devAmmo ? "1" : "0") + (devDmg ? "1" : "0")); st.put("devvel", "" + devSpeed); st.put("devarmas", "" + devShot); st.put("devpremios", devPrizes + "," + devKinds); }
    public void go(int s) { screen = s; focus = 0; pad.clear(); if (s == PET) pet.enter(); }
    /** La mascota (PET). */
    public Pet pet; String petMsg;
    /** Toques del mando en pantalla, convertidos a la capa de interfaz. */
    public void pointer(int id, float x, float y, boolean down) { if (screen == BASE_EDIT) baseEd.pointer(id, x, y, down); else if (screen == EDIT) editor.pointer(id, x, y, down); else if (screen == PAD_EDIT) pad.editPointer(id, x / uiScale, y / uiScale, down); else pad.pointer(id, x / uiScale, y / uiScale, down); }
    public boolean tap(float x, float y) {
        if (gridScreen()) { swOn = true; swX0 = swX = x; swTapX = x / uiScale; swTapY = y / uiScale; return true; }
        return tapNow(x, y);
    }
    public boolean tapNow(float x, float y) {
        x /= uiScale; y /= uiScale;
        for (int i = btns.size() - 1; i >= 0; i--) { float[] b = btns.get(i); if (x >= b[0] && y >= b[1] && x <= b[2] && y <= b[3]) { au.play(Audio.MENU); acts.get(i).run(); return true; } }
        return false;
    }
    public void tick() {
        frames++;
        int m = keys | (screen == PLAY ? pad.mask() : 0), press = keys & ~last; last = keys;
        if (forceT > 0) { if (screen == PLAY) m = forceIn; forceT--; }
        if (startKey) { startKey = false; if (screen == PLAY || screen == PAUSE) back(); else if (screen == TITLE) start(); }
        if (pending != null) startOnline();
        if (toastT > 0) toastT--;
        if (online && (screen == PLAY || screen == PAUSE || screen == OVER)) {
            if (link.closed && !w.finished) { endOnline(link.error != null ? link.error : "El otro jugador salió de la partida."); return; }
            if (cd > 0) { cd--; return; }
            int mm = screen == PLAY ? m : 0;
            ls.advance(w, mm, () -> { ren.tick(w); sounds(); ren.consume(w, false); });
            if (w.finished && screen != OVER && ++overT > 110) go(OVER);
            if (screen == OVER) navList(press);
            return;
        }
        if (screen == PLAY) {
            if (cd > 0) cd--;
            else {
                { int[] ins = new int[w.robots.length]; ins[0] = m; for (int i = 1; i < ins.length; i++) ins[i] = devMode && devStill || i >= bots.length || bots[i] == null ? 0 : bots[i].think(w);
                    w.step(ins); ren.tick(w); // velocidades del modo desarrollador: dentro de World.step (personajes y armas por separado)
                    sounds();
                    ren.consume(w, false); }
                for (int i = dmgNums.size() - 1; i >= 0; i--) if (++dmgNums.get(i)[3] > 50) dmgNums.remove(i);
                if (w.finished && ++overT > 110) { if (testing == null && !testingBase) petMsg = pet.reward(w.winnerTeam == w.robots[me].team); go(OVER); } // la mascota gana piezas peleando
            }
        } else if (screen == PET) pet.tick(keys, press);
        else if (screen == ARMS) { navArms(press); rollTick(); }
        else if (screen == DEV) { if ((press & Input.B) != 0) back(); }
        else if (screen == PAINT) navPaint(press, keys);
        else if (screen == EDIT) editor.tick(keys, press);
        else if (screen == BASE_EDIT) { baseEd.tick(keys, press); if (toastT > 0) toastT--; }
        else navList(press);
    }
    void sounds() {
        for (Fx f : w.fx) switch (f.type) {
            case Fx.EXPLODE: au.play(f.a > 50 ? Audio.BIG : Audio.BOOM); break;
            case Fx.FLASH: { if (f.b < 0) { au.play(Audio.SHOT); break; } String n = Wpn.ALL[(int) f.b].base; if (n.equals("ACUA BLAST")) { long now = System.nanoTime(); if (now - jetSnd > 380_000_000L) { jetSnd = now; au.play(Audio.JET); } break; } au.play(n.endsWith("SHOTGUN") || n.equals("RIFLE") ? Audio.BLAST : Audio.SHOT); break; }
            case Fx.ARMOR: au.play(Audio.ARMOR); break;
            case Fx.BOLT: au.play(Audio.BLAST); break;
            case Fx.WAVE: au.play(Audio.WATER); break;
            case Fx.WHIRL: if (f.a < 2) au.play(Audio.WIND); break;
            case Fx.ZAP: au.play(f.a == 1 ? Audio.BLAST : Audio.ZAP); break;
            case Fx.POWDER: if (f.a == 0) au.play(Audio.PICK); break;
            case Fx.STEAM: if (f.a >= 1) au.play(Audio.WIND); break;
            case Fx.QUAKE: if (f.a == 0) au.play(Audio.BIG); break;
            case Fx.ARC: if (f.a == 2) au.play(Audio.ZAP); else { au.play(Audio.BLAST); au.play(Audio.ZAP); } break;
            case Fx.TELE: if (f.a != 1) au.play(Audio.ZAP); else au.play(Audio.HOOK); break;
            case Fx.SPRING: au.play(f.a == 1 ? Audio.JUMP : Audio.PICK); break;
            case Fx.SNOW: if (f.a == 0) au.play(Audio.BOOM); else if (f.a == 1) au.play(Audio.PICK); break;
            case Fx.HOLE: au.play(f.a == 0 ? Audio.BIG : Audio.BLAST); break;
            case Fx.LAVA: if (f.a == 0) au.play(Audio.WATER); break;
            case Fx.FREEZE: au.play(Audio.PICK); au.play(Audio.BOOM); break;
            case Fx.TESLA: au.play(Audio.ZAP); break;
            case Fx.SAND: au.play(Audio.WIND); break;
            case Fx.GUST: if (f.a != 3 && f.a != 2) au.play(Audio.WIND); break;
            case Fx.SHOCK: au.play(f.a == 0 ? Audio.ZAP : Audio.PICK); break;
            case Fx.MUD: au.play(Audio.PICK); break;
            case Fx.ROCKS: au.play(Audio.BOOM); break;
            case Fx.POISON: au.play(Audio.WATER); break;
            case Fx.CRUMBLE: au.play(Audio.BOOM); break;
            case Fx.ICE: au.play(f.a == 2 ? Audio.BOOM : Audio.PICK); break;
            case Fx.HIT: au.play(Audio.HURT); if ((online ? (netDev & 4) != 0 : devMode && devDmg) && dmgNums.size() < 40) dmgNums.add(new float[]{f.x, f.y, f.a, 0}); break;
            case Fx.STOMP: case Fx.SLAM: au.play(Audio.BOOM); break;
            case Fx.GRAB: au.play(Audio.HOOK); break;
            case Fx.JUMP: if (f.a == 0) au.play(Audio.JUMP); break;
            case Fx.HOOK: au.play(Audio.HOOK); break;
            case Fx.PICK: au.play(Audio.PICK); if (f.a == 1 && f.who >= 0 && f.who < names.length) { toast = names[f.who] + " GANA UNA VIDA"; toastT = 120; } if (f.a == 3 && f.who == me) { toast = "ARMA LISTA: " + w.robots[f.who].loadout[(int) f.b].label; toastT = 100; } break;
            case Fx.DEATH: { au.play(Audio.DEATH); int d = (int) f.a, k = (int) f.b; // aviso arriba de la pantalla
                ren.feed(k == d || k < 0 ? names[d] + " SE BANEÓ DE LA VIDA" : names[d] + " FUE ELIMINADO POR " + names[k], RobotArt.COLOR[d]); break; }
            case Fx.SPLASH: au.play(Audio.JUMP); break;
            case Fx.LASSO: au.play(f.a == 1 ? Audio.HOOK : Audio.JUMP); break;
            case Fx.TRAP: if (f.a != 2) au.play(f.a == 1 ? Audio.BIG : Audio.PICK); break;
            case Fx.FOE: au.play(Audio.SHOT); break;
            case Fx.FOE_DIE: au.play(f.a == BaseRun.BOSS ? Audio.BIG : Audio.BOOM); break;
            case Fx.DOOR: au.play(Audio.HOOK); if (f.a == 0) { fightT = FIGHT_T; au.play(Audio.BIG); } break;
            case Fx.FIGHT: au.play(Audio.BIG); fightT = FIGHT_T; break;
            case Fx.FALL: au.play(Audio.DEATH); break;
            default:
        }
    }
    void navList(int p) {
        int n = acts.size(); if (n == 0) return;
        if ((p & (Input.DOWN | Input.RIGHT)) != 0) { focus = (focus + 1) % n; au.play(Audio.MENU); }
        if ((p & (Input.UP | Input.LEFT)) != 0) { focus = (focus + n - 1) % n; au.play(Audio.MENU); }
        if ((p & Input.A) != 0 && focus < n) { au.play(Audio.MENU); acts.get(focus).run(); }
        else if ((p & Input.B) != 0) back();
    }
    void channel(int ch, int v) { int s = (2 - ch) * 8, c = myColor; myColor = c & ~(255 << s) | Math.max(0, Math.min(255, v)) << s; }
    int channel(int ch) { return myColor >> (2 - ch) * 8 & 255; }
    /** Editor del mando en pantalla: arrastrar mueve cada control; arriba se elige cruceta o joystick y el tamaño. */
    void padEdit(Gfx g) {
        sky(g); floor(g, 0, H * .93f, W);
        txtS(g, "EDITAR MANDO", 8 * u, 22 * u, 16 * u, GOLD, -1);
        { String t = PixelFont.width("ARRASTRA CADA CONTROL A DONDE QUIERAS", 10 * u) < W - 16 * u ? "ARRASTRA CADA CONTROL A DONDE QUIERAS" : "ARRASTRA LOS CONTROLES"; txt(g, t, 8 * u, 38 * u, 10 * u, CREAM, -1); }
        float bh = 26 * u, gap = 4 * u, fs = 12 * u; float[] cur = {8 * u, 46 * u};
        String[] k = {"CRUCETA", "JOYSTICK"};
        for (int i = 0; i < 2; i++) { final int q = i; boolean on = pad.kind == i;
            float bw = PixelFont.width(k[i], fs) + 14 * u, x = place(cur, bw, bh, gap);
            box(g, x, cur[1], bw, bh, on ? GOLD : BLUE, on ? CREAM : SKY, on ? 0xFFB8862A : NAVY); txtS(g, k[i], x + bw / 2, cur[1] + bh / 2 + 4 * u, fs, on ? INK : CREAM, 0);
            btn(x, cur[1], bw, bh, () -> { pad.kind = q; pad.layout(W, H); save(); }); }
        { float bw = PixelFont.width("RESTABLECER", fs) + 14 * u, x = place(cur, bw, bh, gap);
          box(g, x, cur[1], bw, bh, BLUE, SKY, NAVY); txtS(g, "RESTABLECER", x + bw / 2, cur[1] + bh / 2 + 4 * u, fs, CREAM, 0); btn(x, cur[1], bw, bh, () -> { pad.reset(); save(); }); }
        { float bw = PixelFont.width("LISTO", fs) + 24 * u, x = place(cur, bw, bh, gap);
          box(g, x, cur[1], bw, bh, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", x + bw / 2, cur[1] + bh / 2 + 4 * u, fs, CREAM, 0); btn(x, cur[1], bw, bh, this::back); }
        // tamaño del control elegido
        int sel = pad.editSel; String[] cn = {pad.kind == 1 ? "JOYSTICK" : "CRUCETA", "A", "B", "X"};
        String lt = "TAMAÑO " + cn[sel] + " " + Math.round(pad.size[sel] * 100) + "%"; float lw = PixelFont.width("TAMAÑO JOYSTICK 180%", fs) + 12 * u, sw = 26 * u;
        cur[0] = 8 * u; cur[1] += bh + gap; float y = cur[1], x = cur[0];
        box(g, x, y, sw, bh, BLUE, SKY, NAVY); txtS(g, "-", x + sw / 2, y + bh / 2 + 4 * u, 14 * u, CREAM, 0); btn(x, y, sw, bh, () -> { pad.resize(pad.editSel, pad.size[pad.editSel] - .1f); save(); }); x += sw + gap;
        box(g, x, y, lw, bh, DEEP, NAVY, DEEP); txt(g, lt, x + lw / 2, y + bh / 2 + 4 * u, fs, GOLD, 0); x += lw + gap;
        box(g, x, y, sw, bh, BLUE, SKY, NAVY); txtS(g, "+", x + sw / 2, y + bh / 2 + 4 * u, 14 * u, CREAM, 0); btn(x, y, sw, bh, () -> { pad.resize(pad.editSel, pad.size[pad.editSel] + .1f); save(); });
        pad.visible = true; pad.draw(g, 0, pad.editSel);
    }
    /** Coloca un botón a continuación en la fila; si no cabe, pasa a la fila siguiente. Devuelve su x (y queda en cur[1]). */
    float place(float[] cur, float bw, float bh, float gap) {
        if (cur[0] + bw > W - 8 * u && cur[0] > 8 * u) { cur[0] = 8 * u; cur[1] += bh + gap; }
        float x = cur[0]; cur[0] += bw + gap; return x;
    }
    /** Tamaño de letra que cabe en ese ancho (achica hasta la mitad). */
    float fit(String t, float size, float width) { float f = size; while (f > size * .5f && PixelFont.width(t, f) > width) f -= u; return f; }
    /** Cantidad de vidas: se escribe con el teclado numérico. */
    void askLives() {
        if (dev == null) return;
        dev.askNumber("Cantidad de vidas (1 a " + LIVES_MAX + ")", lives, n -> { if (n != null) { lives = Math.max(1, Math.min(LIVES_MAX, n)); save(); } });
    }
    void askName() {
        if (dev == null) return;
        dev.askText("Tu nombre", myName, NAME_MAX, n -> { if (n != null) { myName = clean(n); save(); } });
    }
    void navPaint(int p, int held) {
        if ((p & Input.DOWN) != 0) paintRow = (paintRow + 1) % 5;
        if ((p & Input.UP) != 0) paintRow = (paintRow + 4) % 5;
        if (paintRow == 4) { // vida máxima
            if ((p & Input.LEFT) != 0) { hpMax = Math.max(HP_MIN, hpMax - HP_STEP); save(); }
            if ((p & Input.RIGHT) != 0) { hpMax = Math.min(HP_TOP, hpMax + HP_STEP); save(); }
            if ((p & (Input.A | Input.B)) != 0) back(); return; }
        if (paintRow == 3) { if ((p & Input.A) != 0) askName(); else if ((p & Input.B) != 0) back(); return; }
        if ((held & Input.LEFT) != 0) channel(paintRow, channel(paintRow) - 3);
        if ((held & Input.RIGHT) != 0) channel(paintRow, channel(paintRow) + 3);
        if ((p & (Input.A | Input.B)) != 0) back();
    }
    /** Arrastre sobre las barras de color. */
    /** Dedo que toca, se mueve o se levanta (el editor dibuja con esto). */
    public void down(float x, float y) { holdDown = true; holdX = x / uiScale; holdY = y / uiScale; if (screen == PET) pet.down(x / uiScale, y / uiScale); }
    /** Dedo apretado en la pantalla y dónde (para los botones que se mantienen, como ALEATORIO). */
    boolean holdDown; float holdX, holdY;
    public void up() {
        holdDown = false;
        if (screen == PET) pet.up();
        if (!swOn) return; swOn = false;
        float dx = (swX - swX0) / uiScale;
        if (gridScreen() && Math.abs(dx) > 30) gridGo(dx < 0 ? 1 : -1); // deslizar: página siguiente o anterior
        else tapNow(swTapX * uiScale, swTapY * uiScale);
    }
    public void drag(float x, float y) {
        if (swOn) { swX = x; return; }
        if (screen == EDIT) return; // el editor usa los gestos de pointer()
        if (screen != PAINT) return;
        x /= uiScale; y /= uiScale;
        for (int i = 0; i < 3; i++) {
            float ty = sliderY(i);
            if (Math.abs(y - ty) < 22 * u && x > sliderX() - 16 * u && x < sliderX() + sliderW() + 16 * u) { paintRow = i; channel(i, (int) ((x - sliderX()) / sliderW() * 255)); }
        }
    }
    float sliderX() { return W * .5f + 24 * u; } float sliderW() { return W * .5f - 60 * u; } float sliderY(int i) { return 66 * u + i * 56 * u; }
    /** Personaje grande en pixel art, para menús. */
    RobotArt.View heroV; float heroX, heroY;
    /** El personaje del menú va suavizado, como en el juego: se dibuja después de la capa de interfaz. */
    void hero(Gfx g, RobotArt.View v, float cx, float by) { heroV = v; heroX = cx; heroY = by; }
    // ---------- Piezas de interfaz en pixel art
    void txt(Gfx g, String s, float x, float y, float size, int c, int align) { PixelFont.draw(g, s, x, y, size, c, align, 0); }
    void txtS(Gfx g, String s, float x, float y, float size, int c, int align) { PixelFont.draw(g, s, x, y, size, c, align, DEEP); }
    /** Caja con esquinas recortadas, brillo arriba y sombra abajo. */
    void box(Gfx g, float x, float y, float w, float h, int fill, int light, int dark) {
        int X = Math.round(x), Y = Math.round(y), Wd = Math.round(w), Hd = Math.round(h);
        g.rect(X, Y, Wd, Hd, INK); // rectángulo con esquinas rectas
        g.rect(X + 1, Y + 1, Wd - 2, Hd - 2, fill); g.rect(X + 2, Y + 1, Wd - 4, 1, light); g.rect(X + 1, Y + Hd - 3, Wd - 2, 2, dark);
    }
    /** Fondo de los menús: cielo nocturno en bandas, con estrellas que titilan. */
    void sky(Gfx g) {
        int[] band = {0xFF101330, 0xFF15193D, 0xFF1B1F4A, 0xFF212863, 0xFF283180, 0xFF2E3B97, 0xFF33459F};
        int bh = (int) Math.ceil(H / band.length);
        for (int i = 0; i < band.length; i++) {
            g.rect(0, i * bh, W, bh, band[i]);
            if (i > 0) for (int x = (i & 1); x < W; x += 2) g.rect(x, i * bh, 1, 1, band[i - 1]);
        }
        for (int i = 0; i < 26; i++) {
            int h = i * 2654435761L > 0 ? (int) (i * 2654435761L >>> 5) : i * 977; int x = Math.floorMod(h, (int) W), y = Math.floorMod(h >> 11, (int) (H * .6f));
            if ((frames / 20 + i) % 7 != 0) g.rect(x, y, 1, 1, i % 3 == 0 ? GOLD : CREAM);
        }
    }
    /** Plataforma del juego, para el suelo de los menús. */
    void floor(Gfx g, float x, float y, float w) {
        int X = Math.round(x), Y = Math.round(y), Wd = Math.round(w);
        g.rect(X, Y, Wd, (int) H - Y, INK); g.rect(X + 1, Y + 1, Wd - 2, (int) H - Y, PURPLE); g.rect(X + 1, Y + 1, Wd - 2, 1, 0xFFB46BFF);
        for (int k = X + 32; k < X + Wd; k += 32) g.rect(k, Y + 1, 1, (int) H - Y, INK);
    }
    void paint(Gfx g) {
        sky(g); floor(g, 0, H * .93f, W * .48f);
        RobotArt.View v = new RobotArt.View();
        hero(g, v, W * .24f, H * .93f);
        txtS(g, "MI PERSONAJE", sliderX(), 28 * u, 20 * u, GOLD, -1);
        String[] n = {"ROJO", "VERDE", "AZUL"}; int[] tone = {0xFFE8323C, 0xFF3DDC97, 0xFF5FA8FF};
        for (int i = 0; i < 3; i++) {
            float y = sliderY(i), x = sliderX(), w = sliderW(), k = channel(i) / 255f;
            txt(g, n[i], x, y - 10 * u, 14 * u, CREAM, -1); txt(g, "" + channel(i), x + w, y - 10 * u, 14 * u, i == paintRow && padSeen ? GOLD : CREAM, 1);
            box(g, x, y - 6 * u, w, 12 * u, DEEP, NAVY, DEEP);
            g.rect(Math.round(x + 1), Math.round(y - 6 * u + 1), Math.round(Math.max(1, (w - 2) * k)), Math.round(12 * u - 4), tone[i]);
            int kx = Math.round(x + w * k), ky = Math.round(y);
            g.rect(kx - 3, ky - 6, 7, 12, INK); g.rect(kx - 2, ky - 5, 5, 10, CREAM); g.rect(kx - 2, ky + 3, 5, 2, 0xFFC9B98F);
        }
        float sz = (sliderW() + 8 * u) / SWATCH.length, y = sliderY(2) + 24 * u;
        for (int i = 0; i < SWATCH.length; i++) {
            final int c = SWATCH[i]; float x = sliderX() + i * sz;
            if (myColor == c) box(g, x - 2, y - 2, sz - 5 * u + 4, 28 * u + 4, GOLD, CREAM, 0xFFB8862A);
            box(g, x, y, sz - 5 * u, 28 * u, c, RobotArt.mixLight(c), RobotArt.mixDark(c));
            btn(x, y, sz - 5 * u, 28 * u, () -> { myColor = c; save(); });
        }
        float ny = y + 40 * u, nh = 30 * u; boolean sel = paintRow == 3 && padSeen; // nombre: se ve sobre el personaje al jugar en línea
        txt(g, "NOMBRE", sliderX(), ny + nh / 2 + 5 * u, 14 * u, CREAM, -1);
        float lbl = PixelFont.width("NOMBRE", 14 * u) + 8 * u, nx = sliderX() + lbl, nw = sliderW() - lbl;
        box(g, nx, ny, nw, nh, sel ? 0xFF2E4BA8 : DEEP, NAVY, DEEP);
        { String nt = myName.isEmpty() ? (PixelFont.width("TOCA PARA ESCRIBIR", 10 * u) <= nw - 12 * u ? "TOCA PARA ESCRIBIR" : "TOCA AQUÍ") : myName + (frames / 30 % 2 == 0 && sel ? "_" : ""); float fs = fit(nt, myName.isEmpty() ? 10 * u : 14 * u, nw - 12 * u);
          txt(g, nt, nx + 6 * u, ny + nh / 2 + fs * .36f, fs, myName.isEmpty() ? MUTE : GOLD, -1); }
        btn(nx, ny, nw, nh, this::askName);
        // vida máxima: para probar el equilibrio del juego
        float vy = ny + nh + 10 * u, vh = 30 * u, bw = 30 * u; boolean vsel = paintRow == 4 && padSeen;
        float vx = sliderX(), vw = sliderW(), mid = vw - 2 * bw - 8 * u;
        box(g, vx, vy, bw, vh, BLUE, SKY, NAVY); txtS(g, "-", vx + bw / 2, vy + vh / 2 + 5 * u, 16 * u, CREAM, 0);
        btn(vx, vy, bw, vh, () -> { hpMax = Math.max(HP_MIN, hpMax - HP_STEP); save(); });
        box(g, vx + bw + 4 * u, vy, mid, vh, vsel ? 0xFF2E4BA8 : DEEP, NAVY, DEEP);
        String vt = "VIDA " + hpMax; float fs = fit(vt, 14 * u, mid - 8 * u);
        txt(g, vt, vx + vw / 2, vy + vh / 2 + fs * .36f, fs, hpMax == 100 ? CREAM : GOLD, 0);
        box(g, vx + vw - bw, vy, bw, vh, BLUE, SKY, NAVY); txtS(g, "+", vx + vw - bw / 2, vy + vh / 2 + 5 * u, 16 * u, CREAM, 0);
        btn(vx + vw - bw, vy, bw, vh, () -> { hpMax = Math.min(HP_TOP, hpMax + HP_STEP); save(); });
        float by = H - 46 * u;
        float mw = sliderW() * .5f - 4 * u; // EDITAR MANDO y LISTO
        box(g, sliderX(), by, mw, 36 * u, BLUE, SKY, NAVY); { String t = "EDITAR MANDO"; txtS(g, t, sliderX() + mw / 2, by + 22 * u, fit(t, 14 * u, mw - 8 * u), CREAM, 0); }
        btn(sliderX(), by, mw, 36 * u, () -> { pad.editSel = 0; go(PAD_EDIT); });
        float lx = sliderX() + mw + 8 * u, lw = sliderW() - mw - 8 * u;
        box(g, lx, by, lw, 36 * u, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", lx + lw / 2, by + 24 * u, 16 * u, CREAM, 0);
        btn(lx, by, lw, 36 * u, this::back);
    }
    static final int COLS = 3, ROWS = 10;
    int armsPage;
    /** Columnas y filas por página de la lista de armas (letra chica). */
    /** Colores de las tarjetas por elemento {relleno, luz, sombra}: normal gris, fuego rojo, agua azul, tierra verde, viento celeste, hielo blanco, eléctrico amarillo, plasma morado. */
    long jetSnd; // ACUA BLAST: el chorro suena seguido, sin repetirse a cada gota
    static final int[][] ELEMENT_COLORS = {{0xFF5A5F70, 0xFF8A90A3, 0xFF33364A}, {0xFFB5302A, 0xFFF0716A, 0xFF6E1512}, {0xFF2456B8, 0xFF6E9CF2, 0xFF12306E},
        {0xFF3E8A3A, 0xFF7CCB6A, 0xFF1F4E1C}, {0xFF2499C2, 0xFF7FD8F2, 0xFF0F5A75}, {0xFFDDE7F2, 0xFFFFFFFF, 0xFF8FA3BA}, {0xFFE8C21E, 0xFFFFEA7A, 0xFF8E6E06}, {0xFF7A3FC4, 0xFFB98AF2, 0xFF3E1A70}};
    /** Tarjetas claras (hielo, eléctrico): letras oscuras. */
    static boolean lightCard(int e) { return e == Wpn.E_ICE || e == Wpn.E_ELEC; }
    int armsCols() { float a = W - (12 * u + 200 * u + 8 * u) - 12 * u; return Math.max(3, Math.min(5, (int) (a / 54))); }
    int armsRows() { return Math.max(3, (int) ((H - 6 * u - 30) / 20)); } // tarjetas más altas: caben dos renglones
    void navArms(int p) {
        int[] L = armsList(); int n = L.length, q = 0; for (int k = 0; k < n; k++) if (L[k] == cur) q = k;
        if ((p & Input.RIGHT) != 0) q = (q + 1) % n;
        if ((p & Input.LEFT) != 0) q = (q + n - 1) % n;
        int cols = armsCols();
        if ((p & Input.DOWN) != 0) q = Math.min(n - 1, q + cols);
        if ((p & Input.UP) != 0) q = Math.max(0, q - cols);
        if ((p & (Input.LEFT | Input.RIGHT | Input.UP | Input.DOWN)) != 0) { cur = L[q]; armsPage = q / (cols * armsRows()); } // la página sigue a la elegida solo al moverse con el mando (antes, cada cuadro devolvía a la página 1)
        if ((p & Input.A) != 0) { eslots()[selSlot] = cur; selSlot = (selSlot + 1) % SLOTS; au.play(Audio.PICK); fanTap(cur); }
        if ((p & Input.B) != 0) back();
    }
    void btn(float x, float y, float w, float h, Runnable r) { btns.add(new float[]{x, y, x + w, y + h}); acts.add(r); }

    /** Etiqueta de la combinación, dibujada con triángulos para no depender de la fuente. */
    public static void combo(Gfx g, int slot, float x, float cy, float s, int c) {
        int dir = slot == 0 ? 2 : slot == 2 ? 0 : slot == 3 ? -1 : 1;
        String b = "A";
        float q = s * .42f;
        if (dir == 0) g.poly(new float[]{x + q, cy - q, x + 2 * q, cy + q * .7f, x, cy + q * .7f}, c, 0, 0);
        if (dir == 2) g.poly(new float[]{x + q, cy + q, x + 2 * q, cy - q * .7f, x, cy - q * .7f}, c, 0, 0);
        if (dir == 1) { g.poly(new float[]{x, cy, x + q, cy - q, x + q, cy + q}, c, 0, 0); g.poly(new float[]{x + 2.8f * q, cy, x + 1.8f * q, cy - q, x + 1.8f * q, cy + q}, c, 0, 0); }
        float tx = dir < 0 ? x : x + (dir == 1 ? 3.3f : 2.5f) * q;
        PixelFont.draw(g, b, tx, cy + 3.5f * PixelFont.scale(s), s, c, -1, 0);
    }
    public void draw(Gfx g) {
        int s = Math.max(1, Math.round(g.h() / 190f)); uiScale = s;
        boolean game = screen == PLAY || screen == PAUSE || screen == OVER;
        if (game) ren.drawWorld(g, w, me); else if (screen == EDIT) ren.drawWorld(g, editor.w, 0); else g.clear(DEEP);
        g.beginPixels((g.w() + s - 1) / s, (g.h() + s - 1) / s); // toda la interfaz va en pixel art
        W = (g.w() + s - 1) / s; H = (g.h() + s - 1) / s; u = H / 360f; pad.layout(W, H); btns.clear(); acts.clear(); heroV = null;
        switch (screen) {
            case HOME: home(g); break;
            case PET: pet.draw(g); break;
            case TITLE: title(g); break;
            case CUSTOM: custom(g); break;
            case BASES: basesScreen(g); focusBox(g); break;
            case BASE_EDIT: baseEd.draw(g); break;
            case ARMS: arms(g); break;
            case PAINT: paint(g); break;
            case PAD_EDIT: padEdit(g); break;
            case DEV: dev(g); break;
            case LOBBY: lobby(g); break;
            case EDIT: editor.draw(g); if (toastT > 0) { g.rect(0, 26, W, 14, MINT); txtS(g, toast, W / 2, 37, 8, CREAM, 0); } break;
            case LEVEL_LIST: levels(g); break;
            case RIVALS: rivalsScreen(g); focusBox(g); break;
            case LEVEL_SEL: levelSel(g); focusBox(g); break;
            default:
                ren.overlay(g, s); if (ren.bolted > 0) g.rect(0, 0, W, H, (int) (ren.bolted * 7) << 24 | 0xF4FAFF); hud(g); if (fightT > 0) fightText(g); // relámpago: destello blanco suave en toda la pantalla
                if (online && ls.stall > 45) txtS(g, "ESPERANDO AL OTRO TELÉFONO...", W / 2, H * .5f, 16 * u, CREAM, 0);
                if (online && ls.desync) txtS(g, "PARTIDA DESINCRONIZADA", W / 2, H - 8 * u, 12 * u, RED, 0);
                if (screen == PLAY) {
                    if (cd > 0) txtS(g, cd > 60 ? "3" : cd > 30 ? "2" : "1", W / 2, H * .42f, 64 * u, GOLD, 0);
                    pad.draw(g, pad.mask()); float x = W / 2 - 18 * u, y = H - 40 * u;
                    if (pad.visible) {
                        box(g, x, y, 36 * u, 28 * u, 0xCC1B1F4A, 0x55FFFFFF, DEEP);
                        g.rect(Math.round(x + 12 * u), Math.round(y + 7 * u), Math.max(1, Math.round(4 * u)), Math.round(13 * u), CREAM); g.rect(Math.round(x + 20 * u), Math.round(y + 7 * u), Math.max(1, Math.round(4 * u)), Math.round(13 * u), CREAM);
                        btn(x - 8 * u, y - 8 * u, 52 * u, 44 * u, () -> screen = PAUSE);
                    }
                } else if (screen == PAUSE) {
                    veil(g); txtS(g, "PAUSA", W / 2, H * .3f, 40 * u, GOLD, 0);
                    if (online) { txt(g, "LA PARTIDA SIGUE MIENTRAS ESTÁS AQUÍ", W / 2, H * .37f, 12 * u, CREAM, 0); menu(g, W / 2 - 120 * u, H * .42f, 240 * u, new String[]{"SEGUIR", "SALIR DE LA PARTIDA"}, new Runnable[]{() -> screen = PLAY, () -> endOnline(null)}); }
                    else if (testing != null || testingBase) menu(g, W / 2 - 110 * u, H * .4f, 220 * u, new String[]{"SEGUIR", "VOLVER AL EDITOR"}, new Runnable[]{() -> screen = PLAY, this::backToEditor});
                    else if (playBase != null) menu(g, W / 2 - 110 * u, H * .4f, 220 * u, new String[]{"SEGUIR", "VOLVER A BASES"}, new Runnable[]{() -> screen = PLAY, () -> { playBase = null; go(BASES); }});
                    else menu(g, W / 2 - 110 * u, H * .4f, 220 * u, new String[]{"SEGUIR", "VOLVER AL MENÚ"}, new Runnable[]{() -> screen = PLAY, () -> go(TITLE)});
                } else {
                    veil(g); boolean win = w.winnerTeam == w.robots[me].team;
                    String big = win ? w.run != null && !online ? "¡BASE SUPERADA!" : "¡GANASTE!" : "PERDISTE";
                    txtS(g, big, W / 2, H * .28f, fit(big, 48 * u, W - 16), win ? GOLD : RED, 0);
                    txt(g, "BAJAS " + w.robots[me].kills + "   MUERTES " + w.robots[me].deaths, W / 2, H * .37f, 14 * u, CREAM, 0);
                    if (petMsg != null && !online) txt(g, petMsg, W / 2, H * .37f + 14 * u, 10 * u, MINT, 0);
                    if (online && received != null && !receivedSaved) { // nivel del otro teléfono: ¿conservarlo?
                        txt(g, "¿QUIERES CONSERVAR EL NIVEL \"" + received.name + "\"?", W / 2, H * .44f, 12 * u, GOLD, 0);
                        menu(g, W / 2 - 110 * u, H * .48f, 220 * u, new String[]{"SÍ, GUARDARLO", "NO, VOLVER AL MENÚ"}, new Runnable[]{this::keepReceived, () -> endOnline(null)});
                    }
                    else if (online) menu(g, W / 2 - 110 * u, H * .44f, 220 * u, new String[]{"VOLVER AL MENÚ"}, new Runnable[]{() -> endOnline(null)});
                    else if (testing != null || testingBase) menu(g, W / 2 - 110 * u, H * .44f, 220 * u, new String[]{"VOLVER AL EDITOR", "JUGAR OTRA VEZ"}, new Runnable[]{this::backToEditor, this::start});
                    else if (playBase != null) menu(g, W / 2 - 110 * u, H * .44f, 220 * u, new String[]{"JUGAR OTRA VEZ", "VOLVER A BASES"}, new Runnable[]{this::start, () -> { playBase = null; go(BASES); }});
                    else menu(g, W / 2 - 110 * u, H * .44f, 220 * u, new String[]{"REVANCHA", "VOLVER AL MENÚ"}, new Runnable[]{this::start, () -> go(TITLE)});
                }
        }
        g.endPixels(0, 0, s);
        drawFine(g);
        if (heroV != null) { float k = Math.min(H * s * .78f / 52, (W * .45f - heroX) * s / 40); /* en pantallas angostas se achica para no tapar los botones */ g.save(); g.translate(heroX * s, heroY * s); g.scale(k, k); RobotArt.drawPose(g, heroV, (1 << Robot.PIECES) - 1, myColor, 0); g.restore(); }
    }
    /** Texto largo partido en líneas que caben en el ancho. */
    void para(Gfx g, String t, float cx, float y, float maxW, int c) {
        StringBuilder line = new StringBuilder();
        for (String word : t.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (PixelFont.width(next, 8) > maxW && line.length() > 0) { txt(g, line.toString(), cx, y, 8, c, 0); y += 10; line = new StringBuilder(word); }
            else line = new StringBuilder(next);
        }
        txt(g, line.toString(), cx, y, 8, c, 0);
    }
    void veil(Gfx g) { g.rect(0, 0, W, H, 0xC0101330); }
    /** Textos que se dibujan más finos que la capa de pixel art (después de ella), para que quepan en su botón. */
    final ArrayList<Object[]> fine = new ArrayList<>(); public int overflow;
    /** Parte un texto en líneas de hasta max píxeles de fuente; un salto de línea manual manda. */
    static List<String> wrap(String text, float max) {
        List<String> lines = new ArrayList<>();
        for (String part : text.split("\n")) {
            StringBuilder cur = new StringBuilder();
            for (String word : part.trim().split(" +")) {
                String next = cur.length() == 0 ? word : cur + " " + word;
                if (PixelFont.width(next, 8) > max && cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(word); } else cur = new StringBuilder(next);
            }
            lines.add(cur.toString());
        }
        return lines;
    }
    /**
     * Texto centrado dentro de un rectángulo. Si no cabe al tamaño normal se achica (en pasos de píxeles enteros de la
     * pantalla, para que siga nítido) hasta que quepa: así las letras nunca se salen del botón.
     */
    void label(Gfx g, String text, float x, float y, float w, float h, int color, int shadow) {
        int s = Math.max(1, Math.round(uiScale)), min = Math.max(1, (int) Math.floor(s * .45f));
        for (int p = s; p >= min; p--) {
            float k = p / (float) s; List<String> lines = wrap(text, (w - 6) / k);
            float lw = 0; for (String l : lines) lw = Math.max(lw, PixelFont.width(l, 8) * k);
            float th = (lines.size() * 10 - 3) * k;
            if (lw <= w - 6 && th <= h - 4 || p == min) {
                if (!(lw <= w - 6 && th <= h - 4)) overflow++;
                float top = y + (h - th) / 2;
                for (int i = 0; i < lines.size(); i++) {
                    float base = top + (7 + i * 10) * k;
                    if (p == s) PixelFont.draw(g, lines.get(i), x + w / 2, base, 8, color, 0, shadow);
                    else fine.add(new Object[]{lines.get(i), x + w / 2, base, p, color, shadow});
                }
                return;
            }
        }
    }
    void drawFine(Gfx g) {
        int s = Math.max(1, Math.round(uiScale));
        for (Object[] t : fine) {
            int p = (Integer) t[3]; float sc = s / (float) p;
            g.save(); g.scale(p, p); PixelFont.draw(g, (String) t[0], (Float) t[1] * sc, (Float) t[2] * sc, 8, (Integer) t[4], 0, (Integer) t[5]); g.restore();
        }
        fine.clear();
    }
    /** Botón grueso con el texto centrado; si no cabe en una línea se parte en dos, y si aún no cabe se achica. */
    void fat(Gfx g, float x, float y, float w, float h, String label, int index, int fill, Runnable act) {
        boolean f = index == focus && padSeen;
        if (f) box(g, x, y, w, h, GOLD, CREAM, 0xFFB8862A); else box(g, x, y, w, h, fill, RobotArt.mixLight(fill), RobotArt.mixDark(fill));
        label(g, label, x, y, w, h, f ? DEEP : CREAM, DEEP);
        btn(x, y, w, h, act);
    }
    void menu(Gfx g, float x, float y, float w, String[] l, Runnable[] a) {
        float h = (l.length > 9 ? 22 : l.length > 8 ? 24 : l.length > 7 ? 26 : l.length > 6 ? 31 : l.length > 5 ? 34 : l.length > 4 ? 37 : 40) * u, gap = (l.length > 8 ? 3 : l.length > 7 ? 4 : l.length > 6 ? 5 : l.length > 4 ? 6 : 9) * u;
        for (int i = 0; i < l.length; i++) {
            boolean f = i == focus && padSeen;
            if (f) box(g, x, y, w, h, RED, 0xFFFF8A8F, 0xFF8E1520); else box(g, x, y, w, h, BLUE, SKY, NAVY);
            label(g, l[i], x, y, w, h, f ? GOLD : CREAM, DEEP);
            btn(x, y, w, h, a[i]); y += h + gap;
        }
    }
    /** Menú de inicio: WAP (el juego de siempre) o PET (la mascota). */
    void home(Gfx g) {
        sky(g); floor(g, 0, H * .92f, W);
        txtS(g, "WAP", W / 2, H * .2f, 48 * u, GOLD, 0);
        txt(g, "WAR ANDROID PET", W / 2, H * .2f + 12 * u, 12 * u, CREAM, 0);
        float bw = Math.min(200 * u, W * .36f), bh = Math.min(120 * u, H * .42f), gap = 16 * u, y = H * .34f, x0 = W / 2 - bw - gap / 2;
        fat(g, x0, y, bw, bh, "", 0, RED, () -> go(TITLE));
        fat(g, x0 + bw + gap, y, bw, bh, "", 1, 0xFF2BAA4A, () -> go(PET));
        RobotArt.runPose(hero, (int) (frames / 8)); hero(g, hero, x0 + bw / 2, y + bh - 20 * u);
        txtS(g, "WAP", x0 + bw / 2, y + bh - 6 * u, 16 * u, focus == 0 && padSeen ? DEEP : CREAM, 0);
        String[] spr = PetArt.of(pet.exists ? pet.stage : 1, pet.fam); float c = Math.max(2, (float) Math.floor(Math.min(bw * .5f, bh * .5f) / Math.max(spr.length, spr[0].length())));
        PetArt.draw(g, spr, x0 + bw * 1.5f + gap, y + bh - 22 * u - (float) Math.abs(Math.sin(frames * .06f)) * 4, c, 0, pet.exists ? 0 : 0x99000000);
        txtS(g, pet.exists ? "PET · " + pet.name : "PET", x0 + bw * 1.5f + gap, y + bh - 6 * u, 16 * u, focus == 1 && padSeen ? DEEP : CREAM, 0);
        fat(g, W / 2 - 60 * u, H - 30 * u, 120 * u, 22 * u, "SALIR", 2, 0xFF4A5590, () -> { save(); if (dev != null) dev.exit(); });
    }
    void title(Gfx g) {
        sky(g); floor(g, 0, H * .92f, W * .46f);
        RobotArt.runPose(hero, (int) (frames / 8)); // portada: corriendo
        hero(g, hero, W * .25f, H * .92f);
        float x = W * .47f, wd = W - x - 6;
        txtS(g, "WAP", x, H * .15f, 48 * u, GOLD, -1);
        List<String> l = new ArrayList<>(java.util.Arrays.asList("JUGAR", "EN LÍNEA\nRED LOCAL", "BASES", "EDITOR DE NIVELES", "ELEGIR 4 ARMAS", "PERSONALIZAR"));
        List<Runnable> a = new ArrayList<>(java.util.Arrays.asList(() -> { playBase = null; testingBase = false; start(); }, () -> { netBase = null; openLobby(); }, () -> { baseMenu = null; go(BASES); }, () -> { levelPage = 0; go(LEVEL_LIST); }, () -> { armsFor = -1; go(ARMS); }, () -> go(CUSTOM)));
        if (devMode) { l.add("DESARROLLADOR"); a.add(() -> go(DEV)); }
        if (up != null) { l.add(up.label()); a.add(() -> up.act()); txt(g, up.version(), W - 4, H - 3, 8, MUTE, 1); }
        l.add("VOLVER"); a.add(() -> go(HOME));
        // botones gorditos: JUGAR ocupa toda la fila; el resto va de a dos, con el texto en dos líneas si no cabe
        int rest = l.size() - 1, rows = 1 + (rest + 1) / 2; float top = H * .19f, gap = 4, rh = Math.min(32, (H - 5 - top - gap * (rows - 1)) / rows), cw = (wd - gap) / 2;
        fat(g, x, top, wd, rh, l.get(0), 0, RED, a.get(0));
        for (int i = 1; i < l.size(); i++) {
            int r = (i - 1) / 2, c = (i - 1) % 2; boolean last = i == l.size() - 1 && c == 0;
            fat(g, x + c * (cw + gap), top + (r + 1) * (rh + gap), last ? wd : cw, rh, l.get(i), i, l.get(i).startsWith("SALIR") ? 0xFF4A5590 : BLUE, a.get(i));
        }
        if (toastT > 0) { g.rect(0, H - 16, W, 16, RED); txtS(g, toast, W / 2, H - 4, 8, CREAM, 0); }
    }
    /** PERSONALIZAR: mi personaje, rivales, nivel y vidas. */
    void custom(Gfx g) {
        sky(g); floor(g, 0, H * .92f, W * .46f);
        hero(g, hero, W * .25f, H * .92f);
        float x = W * .47f, wd = W - x - 6;
        txtS(g, "PERSONALIZAR", x, H * .15f, fit("PERSONALIZAR", 28 * u, wd), GOLD, -1);
        String lv = levelName.isEmpty() ? "ALEATORIO" : levelName;
        String[] l = {"MI PERSONAJE", "RIVALES", "NIVEL\n" + lv, "VIDAS  " + lives, "VOLVER"};
        Runnable[] a = {() -> go(PAINT), () -> go(RIVALS), () -> { selPage = pageOf(levelName); go(LEVEL_SEL); }, this::askLives, () -> go(TITLE)};
        int rows = (l.length + 1) / 2; float top = H * .22f, gap = 4, rh = Math.min(36, (H - 8 - top - gap * (rows - 1)) / rows), cw = (wd - gap) / 2;
        for (int i = 0; i < l.length; i++) {
            int rr = i / 2, c = i % 2; boolean last = i == l.length - 1 && c == 0;
            fat(g, x + c * (cw + gap), top + rr * (rh + gap), last ? wd : cw, rh, l[i], i, i == l.length - 1 ? 0xFF4A5590 : BLUE, a[i]);
        }
        if (toastT > 0) { g.rect(0, H - 16, W, 16, RED); txtS(g, toast, W / 2, H - 4, 8, CREAM, 0); }
    }
    void lobby(Gfx g) {
        sky(g);
        txtS(g, "EN LÍNEA · RED LOCAL", W / 2, 34 * u, 24 * u, GOLD, 0);
        para(g, netMsg, W / 2, 52 * u, W - 20, CREAM);
        List<String> l = new ArrayList<>(); List<Runnable> a = new ArrayList<>();
        if (hosting) { l.add("CANCELAR SALA"); a.add(() -> { closeLobby(); openLobby(); }); }
        else {
            l.add("CREAR SALA"); a.add(this::hostRoom);
            List<Lan.Room> rooms = browser != null ? browser.rooms() : new ArrayList<>();
            if (rooms.isEmpty() && !busy) txt(g, "BUSCANDO SALAS EN TU RED" + "...".substring(0, (int) (frames / 20 % 4)), W / 2, H - 10 * u, 8, MUTE, 0);
            for (int i = 0; i < Math.min(4, rooms.size()); i++) { Lan.Room r = rooms.get(i); l.add("UNIRSE A " + r.name.toUpperCase() + (r.rules != World.rules() ? " (OTRA VERSIÓN O ARMAS)" : "")); a.add(() -> joinRoom(r)); }
        }
        l.add("VOLVER"); a.add(() -> { closeLobby(); go(TITLE); });
        menu(g, W / 2 - 170 * u, 84 * u, 340 * u, l.toArray(new String[0]), a.toArray(new Runnable[0]));
    }
    /** 10 toques seguidos a FAN (sin pausas de más de 1,5 s) encienden o apagan el modo desarrollador. */
    void fanTap(int ix) {
        if (!Wpn.ALL[ix].name.equals("FAN")) { fanTaps = 0; return; }
        fanTaps = frames - fanLast > 90 ? 1 : fanTaps + 1; fanLast = frames;
        if (fanTaps >= 10) { fanTaps = 0; devMode = !devMode; save(); toast = devMode ? "MODO DESARROLLADOR ACTIVADO: MIRA EL MENÚ" : "MODO DESARROLLADOR APAGADO"; toastT = 180; }
        else if (fanTaps >= 6) { toast = (10 - fanTaps) + "..."; toastT = 40; }
    }
    /** Pantalla del modo desarrollador. */
    void dev(Gfx g) {
        sky(g);
        txtS(g, "MODO DESARROLLADOR", 12 * u, 24 * u, 16 * u, GOLD, -1);
        txt(g, "SOLO FUERA DE LÍNEA", W - 12 * u, 22 * u, 10 * u, MUTE, 1);
        float x = 12 * u, wd = W - 24 * u, rh = 26 * u, gap = 5 * u, y = 32 * u, fs = 12 * u;
        // interruptores, de a cuatro por fila
        String[] n = {"INVENCIBLE", "RIVALES QUIETOS", "BALAS INFINITAS", "VER EL DAÑO"}; boolean[] v = {devGod, devStill, devAmmo, devDmg};
        float cw = (wd - gap) / 2;
        for (int i = 0; i < 4; i++) { final int k = i; float bx = x + (i % 2) * (cw + gap), by = y + (i / 2) * (rh + gap);
            toggle(g, bx, by, cw, rh, n[i], v[i], () -> { if (k == 0) devGod = !devGod; else if (k == 1) devStill = !devStill; else if (k == 2) devAmmo = !devAmmo; else devDmg = !devDmg; save(); }); }
        y += 2 * (rh + gap);
        // velocidades por separado
        stepper(g, x, y, wd, rh, "PERSONAJES " + devSpeed + "%", devSpeed == 100, () -> devSpeed = Math.max(SPEED_MIN, devSpeed - SPEED_STEP), () -> devSpeed = 100, () -> devSpeed = Math.min(SPEED_MAX, devSpeed + SPEED_STEP)); y += rh + gap;
        stepper(g, x, y, wd, rh, "ARMAS " + devShot + "%", devShot == 100, () -> devShot = Math.max(SPEED_MIN, devShot - SPEED_STEP), () -> devShot = 100, () -> devShot = Math.min(SPEED_MAX, devShot + SPEED_STEP)); y += rh + gap;
        // premios: cuántos a la vez y cuáles
        stepper(g, x, y, wd, rh, "PREMIOS EN PANTALLA " + devPrizes, devPrizes == 4, () -> devPrizes = Math.max(0, devPrizes - 1), () -> devPrizes = 4, () -> devPrizes = Math.min(12, devPrizes + 1)); y += rh + gap;
        String[] kn = {"CÁPSULAS", "VIDA EXTRA", "CAJA DE ARMA"}; float c3 = (wd - 2 * gap) / 3;
        for (int i = 0; i < 3; i++) { final int bit = 1 << i; toggle(g, x + i * (c3 + gap), y, c3, rh, kn[i], (devKinds & bit) != 0, () -> { devKinds ^= bit; save(); }); }
        y += rh + gap;
        txt(g, "TOCA EL NÚMERO PARA VOLVER A LO NORMAL", x + wd / 2, y + 8, 8, MUTE, 0);
        float by = H - 40 * u, bh = 32 * u;
        box(g, x, by, cw, bh, RED, 0xFFFF8A8F, 0xFF8E1520); txtS(g, "APAGAR MODO", x + cw / 2, by + bh / 2 + 5 * u, fit("APAGAR MODO", 14 * u, cw - 10 * u), CREAM, 0);
        btn(x, by, cw, bh, () -> { devMode = false; save(); toast = "MODO DESARROLLADOR APAGADO"; toastT = 120; go(TITLE); });
        box(g, x + cw + gap, by, cw, bh, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", x + cw + gap + cw / 2, by + bh / 2 + 6 * u, 16 * u, CREAM, 0);
        btn(x + cw + gap, by, cw, bh, this::back);
    }
    void toggle(Gfx g, float bx, float by, float bw, float bh, String name, boolean on, Runnable r) {
        box(g, bx, by, bw, bh, on ? MINT : BLUE, on ? 0xFF9CF5C9 : SKY, on ? 0xFF1F8A5B : NAVY);
        String t = name + (on ? ": SÍ" : ": NO"); txtS(g, t, bx + bw / 2, by + bh / 2 + 4 * u, fit(t, 12 * u, bw - 8 * u), CREAM, 0); btn(bx, by, bw, bh, r);
    }
    /** Fila con − valor +; tocar el valor vuelve a lo normal. */
    void stepper(Gfx g, float x, float y, float wd, float rh, String label, boolean normal, Runnable minus, Runnable reset, Runnable plus) {
        float sw = 36 * u, gap = 5 * u, mw = wd - 2 * sw - 2 * gap;
        box(g, x, y, sw, rh, BLUE, SKY, NAVY); txtS(g, "-", x + sw / 2, y + rh / 2 + 5 * u, 16 * u, CREAM, 0); btn(x, y, sw, rh, () -> { minus.run(); save(); });
        box(g, x + sw + gap, y, mw, rh, DEEP, NAVY, DEEP); txt(g, label, x + wd / 2, y + rh / 2 + 4 * u, fit(label, 12 * u, mw - 8 * u), normal ? CREAM : GOLD, 0); btn(x + sw + gap, y, mw, rh, () -> { reset.run(); save(); });
        box(g, x + wd - sw, y, sw, rh, BLUE, SKY, NAVY); txtS(g, "+", x + wd - sw / 2, y + rh / 2 + 5 * u, 16 * u, CREAM, 0); btn(x + wd - sw, y, sw, rh, () -> { plus.run(); save(); });
    }
    /** ALEATORIO mantenido: sigue sorteando las armas hasta que se suelta (dedo o botón A del mando). */
    public boolean rolling; public float[] rollBox; int rollT;
    void rollTick() {
        if (!rolling) return;
        boolean held = holdDown && rollBox != null && holdX >= rollBox[0] && holdX <= rollBox[2] && holdY >= rollBox[1] && holdY <= rollBox[3] || padSeen && (keys & Input.A) != 0;
        if (!held) { rolling = false; au.play(Audio.PICK); return; }
        if (++rollT % 5 == 0) { randomArms(); au.play(Audio.MENU); }
    }
    /** Orden de la lista de armas: 0 el de siempre, 1 de la A a la Z, 2 por elemento (y dentro, de la A a la Z). */
    public int armsSort; static final String[] SORT_NAMES = {"ORIGINAL", "A-Z", "ELEMENTO"};
    public int[] armsList() {
        int[] L = Wpn.enabled(); if (armsSort == 0) return L;
        Integer[] o = new Integer[L.length]; for (int i = 0; i < L.length; i++) o[i] = L[i];
        java.util.Arrays.sort(o, (x, y) -> { Wpn a = Wpn.ALL[x], b = Wpn.ALL[y]; if (armsSort == 2 && a.element != b.element) return a.element - b.element; return a.label.compareTo(b.label); });
        for (int i = 0; i < L.length; i++) L[i] = o[i]; return L;
    }
    /** Cuatro armas distintas al azar entre las habilitadas. */
    public void randomArms() {
        int[] L = Wpn.enabled(); java.util.List<Integer> pool = new ArrayList<>(); for (int i : L) pool.add(i); java.util.Collections.shuffle(pool, shakeRnd);
        int[] sl = eslots(); for (int i = 0; i < SLOTS && i < pool.size(); i++) sl[i] = pool.get(i);
        cur = sl[0]; selSlot = 0; if (armsFor < 0) save(); else saveRivals();
    }
    void arms(Gfx g) {
        sky(g);
        float m = 12 * u, cw = 200 * u, row = 44 * u, y = 10 * u;
        txtS(g, armsFor < 0 ? "TUS 4 ARMAS" : "ARMAS DE " + "PLAYER " + (armsFor + 2), m, y + 16 * u, 15 * u, GOLD, -1); y += 24 * u;
        for (int i = 0; i < SLOTS; i++) {
            boolean sel = i == selSlot; final int ix = i;
            if (sel) box(g, m, y, cw, row - 5 * u, RED, 0xFFFF8A8F, 0xFF8E1520); else box(g, m, y, cw, row - 5 * u, BLUE, SKY, NAVY);
            combo(g, i, m + 6 * u, y + 17 * u, 14 * u, sel ? GOLD : CREAM);
            txtS(g, Wpn.ALL[Wpn.usable(eslots()[i])].label, m + 46 * u, y + 23 * u, 8, CREAM, -1);
            btn(m, y, cw, row - 5 * u, () -> selSlot = ix); y += row;
        }
        float bx = m, by = H - 48 * u;
        { float rh2 = Math.min(30 * u, by - y - 4 * u); if (rh2 > 14 * u) { // debajo de las armas elegidas: elegirlas al azar
            boolean rl = rolling; box(g, m, y, cw, rh2, rl ? 0xFFB46BFF : PURPLE, rl ? CREAM : 0xFFB46BFF, 0xFF4A00A8); txtS(g, rl ? "SORTEANDO..." : "ALEATORIO", m + cw / 2, y + rh2 / 2 + 5 * u, Math.min(14 * u, rh2 * .5f), CREAM, 0);
            rollBox = new float[]{m, y, m + cw, y + rh2}; btn(m, y, cw, rh2, () -> { randomArms(); rolling = true; rollT = 0; }); y += rh2 + 4 * u; }
          float rh3 = Math.min(24 * u, by - y - 4 * u); if (rh3 > 12 * u) { // cómo se ordena la lista de armas
            String t = "ORDEN: " + SORT_NAMES[armsSort]; box(g, m, y, cw, rh3, BLUE, SKY, NAVY); txtS(g, t, m + cw / 2, y + rh3 / 2 + 4 * u, Math.min(fit(t, 12 * u, cw - 8 * u), rh3 * .5f), CREAM, 0);
            btn(m, y, cw, rh3, () -> { armsSort = (armsSort + 1) % 3; st.put("ordenarmas", "" + armsSort); armsPage = 0; }); } }
        box(g, bx, by, cw, 38 * u, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", bx + cw / 2, by + 24 * u, 16 * u, CREAM, 0);
        if (armsFor >= 0) { // rival: puede volver a armas al azar
            float hw = cw / 2 - 2 * u; box(g, bx, by, hw, 38 * u, MINT, 0xFF9CF5C9, 0xFF1F8A5B); txtS(g, "LISTO", bx + hw / 2, by + 24 * u, 12 * u, CREAM, 0);
            btn(bx, by, hw, 38 * u, () -> { rRandom[armsFor] = false; saveRivals(); go(RIVALS); });
            box(g, bx + hw + 4 * u, by, hw, 38 * u, PURPLE, 0xFFB46BFF, 0xFF4A00A8); txtS(g, "AL AZAR", bx + hw * 1.5f + 4 * u, by + 24 * u, 12 * u, CREAM, 0);
            btn(bx + hw + 4 * u, by, hw, 38 * u, () -> { rRandom[armsFor] = true; saveRivals(); go(RIVALS); });
        } else btn(bx, by, cw, 38 * u, () -> { save(); go(TITLE); });
        // lista de armas en letra chica, por páginas: cabe todo sin encimarse
        float gx = m + cw + 8 * u, gy = 6 * u, areaW = W - gx - m, areaH = H - gy - 30; int[] L = armsList(); int n = L.length;
        if (Wpn.ALL[cur].off) cur = L[0];
        int cols = armsCols(), rowsPP = armsRows(); float gw = areaW / cols, gh = Math.max(13, areaH / rowsPP);
        int per = cols * rowsPP, pages = Math.max(1, (n + per - 1) / per), q0 = 0; for (int k = 0; k < n; k++) if (L[k] == cur) q0 = k;
        if (armsPage >= pages) armsPage = pages - 1;
        for (int q = armsPage * per; q < Math.min(n, (armsPage + 1) * per); q++) {
            final int i = L[q], ix = i, p = q - armsPage * per; float x = gx + p % cols * gw, yy = gy + p / cols * gh;
            boolean c = i == cur, eq = false; for (int s : eslots()) eq |= s == i;
            int[] el = ELEMENT_COLORS[Wpn.ALL[i].element]; // el color de la tarjeta dice el elemento del arma
            if (c) box(g, x, yy, gw - 2, gh - 2, GOLD, CREAM, 0xFFB8862A);
            else box(g, x, yy, gw - 2, gh - 2, el[0], el[1], el[2]);
            if (eq && !c) { g.rect(x, yy, gw - 2, 2, CREAM); g.rect(x, yy + gh - 4, gw - 2, 2, CREAM); g.rect(x, yy, 2, gh - 2, CREAM); g.rect(x + gw - 4, yy, 2, gh - 2, CREAM); } // equipada: marco claro
            String nm = Wpn.ALL[i].label; int tc = c || lightCard(Wpn.ALL[i].element) ? DEEP : CREAM; float cx = x + (gw - 2) / 2;
            float mid = yy + (gh - 2) / 2f;
            if (nm.indexOf(' ') < 0) PixelFont.tiny(g, nm, cx, mid - 3, tc, 0); // una palabra: un renglón, centrado
            else { int sp = nm.indexOf(' '); if (nm.indexOf(' ', sp + 1) > 0) { int best = sp; for (int k = sp; k >= 0; k = nm.indexOf(' ', k + 1)) if (Math.abs(k - nm.length() / 2) < Math.abs(best - nm.length() / 2)) best = k; sp = best; } // dos palabras: una arriba y otra abajo
                PixelFont.tiny(g, nm.substring(0, sp), cx, mid - 6.5f, tc, 0); PixelFont.tiny(g, nm.substring(sp + 1), cx, mid + .5f, tc, 0); }
            btn(x, yy, gw, gh, () -> { cur = ix; eslots()[selSlot] = ix; selSlot = (selSlot + 1) % SLOTS; fanTap(ix); });
        }
        if (pages > 1) { // páginas: flechas y cuál es
            float py = gy + rowsPP * gh + 2, bw2 = 30;
            box(g, gx, py, bw2, 14, armsPage > 0 ? BLUE : DEEP, SKY, NAVY); { float cx = gx + bw2 / 2f, cy = py + 7; g.poly(new float[]{cx - 4, cy, cx + 3, cy - 4, cx + 3, cy + 4}, armsPage > 0 ? CREAM : MUTE, 0, 0); }
            btn(gx, py - 2, bw2 + 6, 18, () -> armsPage = Math.max(0, armsPage - 1));
            box(g, gx + areaW - bw2 - 2, py, bw2, 14, armsPage < pages - 1 ? BLUE : DEEP, SKY, NAVY); { float cx = gx + areaW - bw2 / 2f - 2, cy = py + 7; g.poly(new float[]{cx + 4, cy, cx - 3, cy - 4, cx - 3, cy + 4}, armsPage < pages - 1 ? CREAM : MUTE, 0, 0); }
            btn(gx + areaW - bw2 - 8, py - 2, bw2 + 8, 18, () -> armsPage = Math.min(pages - 1, armsPage + 1));
            PixelFont.tiny(g, "PAGINA " + (armsPage + 1) + "/" + pages, gx + areaW / 2, py + 5, SKY, 0);
        }
        { String d = Wpn.ALL[cur].desc; if (PixelFont.width(d, 8) <= W - gx - 4) txt(g, d, gx + 2, H - 3, 8, SKY, -1); else PixelFont.tiny(g, d, gx + 2, H - 8, SKY, -1); }
        if (devMode) { String t = "MODO DESARROLLADOR"; float tw = PixelFont.width(t, 8) + 8; g.rect(W - tw - 2, H - 13, tw, 12, PURPLE); txt(g, t, W - tw / 2 - 2, H - 4, 8, CREAM, 0); }
        if (toastT > 0) { g.rect(0, H / 2 - 10, W, 20, toast.startsWith("MODO") ? MINT : 0xE0101330); txtS(g, toast, W / 2, H / 2 + 4, 8, CREAM, 0); } // aviso de los toques a FAN
    }
    /** "¡A LUCHAR!" al llegar al jefe: letras grandes que tiemblan, saltan y cambian de color. */
    static final int FIGHT_T = 150; int fightT; final java.util.Random shakeRnd = new java.util.Random();
    void fightText(Gfx g) {
        fightT--; String t = "¡A LUCHAR!"; float k = Math.min(1, (FIGHT_T - fightT) / 10f), out = Math.min(1, fightT / 20f);
        float size = fit(t, 56 * u, W - 20) * (1.5f - .5f * k), cw = PixelFont.width(t, size) / t.length(), x0 = W / 2 - PixelFont.width(t, size) / 2, y = H * .42f;
        int[] cols = {RED, GOLD, CREAM, 0xFFFF7A1A};
        if (out < 1 && fightT % 4 < 2) return; // al final parpadea y se va
        for (int i = 0; i < t.length(); i++) {
            float jx = (shakeRnd.nextFloat() - .5f) * 6 * u, jy = (shakeRnd.nextFloat() - .5f) * 8 * u + (float) Math.sin(fightT * .6f + i) * 3 * u;
            int c = cols[(i + fightT / 3) % cols.length]; String ch = t.substring(i, i + 1);
            txtS(g, ch, x0 + i * cw + cw / 2 + jx, y + jy, size, c, 0);
        }
        if (w != null && w.run != null && w.run.online) { String s2 = "VIDAS Y ENERGÍA RESTABLECIDAS"; txtS(g, s2, W / 2, y + size * .9f, fit(s2, 14 * u, W - 20), fightT % 10 < 5 ? MINT : CREAM, 0); }
    }
    /** Vida del jefe de la base. */
    void bossBar(Gfx g, float x, float y, float wd, BaseRun.Foe b) {
        box(g, x, y, wd, 13, 0xE61B1F4A, RED, DEEP); txt(g, "JEFE", x + 5, y + 10, 8, GOLD, -1);
        float k = Math.max(0, b.hp / b.maxHp), bx = x + 30, bw2 = wd - 36; g.rect(bx, y + 4, bw2, 5, DEEP); g.rect(bx, y + 4, bw2 * k, 5, k > .3f ? RED : GOLD);
    }
    void hud(Gfx g) {
        for (float[] d : dmgNums) { // modo desarrollador: daño de cada golpe
            float x = (d[0] - ren.vx0) * ren.zoom / uiScale, y = (d[1] - ren.vy0) * ren.zoom / uiScale - d[3] * .5f;
            String t = d[2] >= 10 ? "" + Math.round(d[2]) : String.format(java.util.Locale.US, "%.1f", d[2]);
            txtS(g, t, x, y, 10, d[2] >= 20 ? RED : GOLD, 0); }
        Robot me = w.robots[this.me];
        float bw = 168 * u; bar(g, 4, 4, bw, me, this.me);
        if (w.run != null && !online) { BaseRun.Foe b = w.run.boss; if (b != null && b.alive) bossBar(g, W - 4 - bw, 4, bw, b); } // base solo: la vida del jefe
        else if (w.robots.length == 2) bar(g, W - 4 - bw, 4, bw, w.robots[1 - this.me], 1 - this.me);
        else { float y = 4; for (Robot o : w.robots) if (o != me) { mini(g, W - 4 - bw, y, bw, o); y += 15; } } // varios rivales: barras chicas
        if (w.run != null && online && !w.finished) {
            if (w.run.held[this.me] && !w.run.fight) txtS(g, "ESPERANDO A TU RIVAL EN LA SALA DEL JEFE...", W / 2, H * .3f, fit("ESPERANDO A TU RIVAL EN LA SALA DEL JEFE...", 12 * u, W - 10), GOLD, 0);
            else if (w.run.held[1 - this.me]) txtS(g, "TU RIVAL YA TE ESPERA EN LA SALA DEL JEFE", W / 2, H * .3f, fit("TU RIVAL YA TE ESPERA EN LA SALA DEL JEFE", 10 * u, W - 10), CREAM, 0);
        }
        if (me.piloting()) { // manejando el dron: cómo se usa y cuánta batería le queda
            Shot d = me.droneShot; float k = d.w.fuse > 0 ? d.life / (float) d.w.fuse : 1;
            String hint = d.w.seeker ? "LENGUA DE FUEGO: CRUCETA GIRA   B LA APAGA" : d.w.aqua ? "CUERPO DE AGUA: CRUCETA GIRA   B LO SUELTA" : d.w.breeze ? "BRISA HELADA: CRUCETA GIRA   B LA DESHACE" : d.w.vine ? "LIANA: CRUCETA LA GUÍA   B LA DEJA AHÍ" : d.w.cursor ? "PILAR: CRUCETA MUEVE LA X   A LEVANTA   B CANCELA" : "DRON: CRUCETA GIRA   A MISILES   B EXPLOTA"; // cada arma manejable dice lo suyo
            txtS(g, hint, W / 2, 52, fit(hint, 8, W - 10), GOLD, 0);
            g.rect(W / 2 - 40, 56, 80, 4, 0xFF0B0F2A); g.rect(W / 2 - 40, 56, 80 * k, 4, k < .2f ? RED : MINT);
        }
        if (online && ls != null) { // calidad de la conexión, para saber si la lentitud es de la red
            float p = ls.ping(); int c = p < 0 ? MUTE : p < 60 ? MINT : p < 120 ? GOLD : RED;
            txt(g, p < 0 ? "RED ..." : "RED " + Math.round(p) + " MS", 6, 42, 8, c, -1);
        }
        int n = SLOTS; float cw = Math.min(112 * u, (W - 2 * bw - 16) / n), x = W / 2 - cw * n / 2;
        for (int i = 0; i < n; i++) {
            float y = 4, h = 27, cx = x + i * cw; Wpn wp = me.loadout[i];
            boolean pick = me.pendWpn >= 0; final int slot = i;
            box(g, cx + 1, y, cw - 2, h, 0xE61B1F4A, pick && frames / 8 % 2 == 0 ? GOLD : BLUE, DEEP);
            if (pick) btn(cx, y, cw, h + 4, () -> { forceIn = Input.A | (slot == 0 ? Input.DOWN : slot == 1 ? (w.robots[this.me].facing > 0 ? Input.RIGHT : Input.LEFT) : slot == 2 ? Input.UP : 0); forceT = 2; });
            combo(g, i, cx + 4, y + 6, 8, GOLD);
            int fit = Math.max(3, (int) ((cw - 6) / 6)); String nm = wp.label;
            if (nm.length() > fit && nm.indexOf(' ') > 0) nm = nm.charAt(0) + "." + nm.substring(nm.indexOf(' ') + 1); // PLASMA CANNON → P.CANNON
            if (nm.length() > fit) nm = nm.substring(0, fit);
            txt(g, nm, cx + 4, y + 17, 8, CREAM, -1);
            float frac = me.reload[i] > 0 ? 1 - me.reload[i] / (float) wp.reload : me.ammo[i] / (float) wp.clip;
            int c = me.reload[i] > 0 ? 0xFF6B7398 : frac > .5f ? MINT : frac > .2f ? GOLD : RED;
            if (wp.charge > 0 && me.reload[i] == 0) { frac = me.charge[i] / (float) wp.charge; c = frac >= 1 && frames / 4 % 2 == 0 ? CREAM : SKY; }
            int bx = Math.round(cx + 4), by = Math.round(y + h - 7), bwd = Math.round(cw - 10);
            g.rect(bx, by, bwd, 3, DEEP); g.rect(bx, by, Math.round(bwd * Math.max(0, Math.min(1, frac))), 3, c);
        }
        if (me.pendWpn >= 0) { // caja de arma: menú chico bajo las armas
            String t = "ARMA NUEVA: " + Wpn.ALL[me.pendWpn].label, h2 = "TOCA UN LUGAR O SU COMBINACIÓN + A";
            float tw = Math.max(PixelFont.width(t, 8), PixelFont.width(h2, 8)) + 12, tx = W / 2 - tw / 2, ty = 34;
            box(g, tx, ty, tw, 26, 0xF0101330, GOLD, DEEP); txt(g, t, W / 2, ty + 10, 8, GOLD, 0); txt(g, h2, W / 2, ty + 20, 8, CREAM, 0);
            float k = me.wpnT / (float) Robot.PEND_TIME; g.rect(tx + 4, ty + 23, (tw - 8) * k, 1, k < .25f ? RED : MINT);
        }
    }
    /** Barra chica de un rival: color, vida en segmentos y vidas que le quedan. */
    void mini(Gfx g, float x, float y, float wd, Robot r) {
        int col = RobotArt.COLOR[r.id]; box(g, x, y, wd, 13, 0xE61B1F4A, r.team == w.robots[me].team ? MINT : BLUE, DEEP);
        g.rect(Math.round(x + 3), Math.round(y + 3), 7, 7, col);
        int seg = 10, sx = Math.round(x + 13), sw = Math.max(2, Math.round((wd - 46) / seg)), full = (int) Math.ceil(Math.max(0, r.hp) / r.maxHp * 10);
        for (int i = 0; i < seg; i++) g.rect(sx + i * sw, Math.round(y + 4), sw - 1, 5, r.lives < 0 ? DEEP : i < full ? col : DEEP);
        txt(g, r.lives < 0 ? "FUERA" : "x" + r.lives, Math.round(x + wd - 4), Math.round(y + 10), 8, r.lives < 0 ? MUTE : CREAM, 1);
    }
    void bar(Gfx g, float x, float y, float w, Robot r, int id) {
        float h = 27; box(g, x, y, w, h, 0xE61B1F4A, BLUE, DEEP);
        int seg = 10, sx = Math.round(x + 4), sy = Math.round(y + 4), sw = Math.max(2, Math.round((w - 8) / seg)), full = (int) Math.ceil(Math.max(0, r.hp) / r.maxHp * 10), col = RobotArt.COLOR[id];
        for (int i = 0; i < seg; i++) {
            g.rect(sx + i * sw, sy, sw - 1, 6, i < full ? col : DEEP);
            if (i < full) g.rect(sx + i * sw, sy, sw - 1, 1, RobotArt.mixLight(col));
        }
        // fila de abajo, sin encimarse: corazón y vidas a la izquierda, bajas a la derecha y la vida en números (letra chica) al medio
        int hx = sx, hy = Math.round(y + h - 10), right = Math.round(x + w - 4);
        g.rect(hx, hy, 2, 1, PINK); g.rect(hx + 3, hy, 2, 1, PINK); g.rect(hx, hy + 1, 5, 2, PINK); g.rect(hx + 1, hy + 3, 3, 1, PINK); g.rect(hx + 2, hy + 4, 1, 1, PINK);
        String lv = "" + Math.max(0, r.lives); txt(g, lv, hx + 7, hy + 6, 8, CREAM, -1); int lx = hx + 7 + Math.round(PixelFont.width(lv, 8));
        String kn = "" + r.kills; float kw = PixelFont.width(kn, 8); txt(g, kn, right, hy + 6, 8, GOLD, 1);
        int kl = right - Math.round(kw) - 2 - PixelFont.tinyW("BAJAS"); PixelFont.tiny(g, "BAJAS", kl, hy + 1, GOLD, -1);
        String hp = (int) Math.ceil(Math.max(0, r.hp)) + "/" + (int) r.maxHp; int hw = PixelFont.tinyW(hp), mid = (lx + kl) / 2;
        if (hw < kl - lx - 4) PixelFont.tiny(g, hp, mid, hy + 1, MUTE, 0); // solo si cabe
    }
}
