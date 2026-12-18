package com.wap.core;
/** Definición de un arma: cargador, tiempo de recarga y comportamiento del proyectil, al estilo de la tabla de armas de Liero. */
public final class Wpn {
    public static final int BULLET = 0, ROCKET = 1, GRENADE = 2, MINE = 3, FLAME = 4, SPIKE = 5, DIRT = 6, ORB = 7, NUKE = 8, SPARK = 9, CRATE = 10, LEMON = 11, PLASMA = 12, GREEN = 13, BLASER = 14, LIGHT = 15, RAY = 16, GAS = 17, WIND = 18, GLOVE = 19, PROTON = 20, TRAP = 21, DRONE = 22, MISSILE = 23, FIREBALL = 24, PILLAR = 25, BUBBLE = 26, ICE = 27, TORNADO = 28, WAVE = 29, JET = 30, SHARD = 31, BOOMER = 32, HURRI = 33, BREEZE = 34, NEEDLE = 35, ZAP = 36, CUBE = 37, IWALL = 38, POISON = 39, ROCK = 40, FOG = 41, VACUUM = 42, FEATHER = 43, GEYSER = 44, CLOUD = 45, MUD = 46, BOULDER = 47, MAGNET = 48, LAVA = 49, LAVAF = 50, SNOW = 51, TESLA = 52, HOLE = 53, TELE = 54, SAND = 55, SPRING = 56, SEEKER = 57, AQUA = 58, XPILAR = 59, ICEB = 60, VINE = 61, FIREWORK = 62, FWSPARK = 63, WHIRLPOOL = 64, AIRRING = 65, PORTAL = 66;
    /** name: identificador (no cambia; con él se guardan las armas elegidas). label: nombre que se muestra. */
    public String name, desc = "", label;
    /** Arma original de la que viene (para las creadas en armas.txt; decide, por ejemplo, el sonido). */
    public String base;
    /** Quitada del juego con armas.txt: no aparece para elegir ni al azar. */
    public boolean off;
    /** Dron teledirigido: mientras vuela, los controles del dueño lo manejan (ver Shot.droneMove). */
    public boolean drone;
    /** Aspecto (armas.txt): color nuevo (0 = el de siempre), tamaño, si se ve su luz y un dibujo propio que reemplaza al cuerpo. */
    /** trail: deja estela aunque vaya rápido. */
    public boolean trail;
    /** Elemento del arma (por ahora solo interno y en el color de su tarjeta): normal, fuego, agua, tierra o viento. Ver la rosa elemental del proyecto. */
    public static final int E_NORMAL = 0, E_FIRE = 1, E_WATER = 2, E_EARTH = 3, E_WIND = 4, E_ICE = 5, E_ELEC = 6, E_PLASMA = 7; public static final String[] ELEMENTS = {"NORMAL", "FUEGO", "AGUA", "TIERRA", "VIENTO", "HIELO", "ELECTRICO", "PLASMA"};
    /** Agua, hielo y viento apagan el fuego (estado quemado y madera ardiendo). */
    public boolean douses() { return element == E_WATER || element == E_ICE || element == E_WIND; }
    public int element = E_NORMAL;
    /** FLAME TOWER: al tocar el suelo levanta llamas a lo largo del piso (tower = la llama que se crea). */
    public Wpn tower; public boolean pillar;
    /** BOOBLE SEAL: burbuja lenta que sube y atrapa a quien toca. */
    public boolean bubble;
    /** FREEZEE FLOW (brisa helada), ELECTRIC THUNDER (relámpago) y TORNADO GUN (tornado que corre por el piso). */
    public boolean ice, bolt, tornado, rain;
    /** THUNDERBOLT (rayos que caen del cielo alrededor), TSUNAMI (ola que crece y rompe) y GROUND BENDER (pilares de tierra). */
    public boolean strike, wave, bender;
    public int tint; public float size = 1; public boolean light = true; public Art[] art;
    /** Dibujo animado: cuadros que se turnan (art es el primero), ticks por cuadro y si se mece al flotar. */
    public Art[][] frames; public int artRate = 6; public boolean artBob;
    public static final int MAX_FRAMES = 8;
    /** Una forma de un dibujo propio, en unidades del juego, mirando hacia la derecha (hacia donde vuela). */
    public static final class Art { public float[][] polys; public int fill, stroke; public float sw; public boolean eo; }
    /** Nombres de los aspectos para armas.txt, en el orden de las constantes BULLET..MISSILE. */
    public static final String[] LOOKS = {"BALA", "COHETE", "GRANADA", "MINA", "FUEGO", "PUAS", "TIERRA", "ORBE", "NUKE", "CHISPA", "CAPSULAS", "LIMON", "PLASMA",
        "VERDE", "LASER", "LUZ", "RAYO", "GAS", "VIENTO", "GUANTE", "PROTON", "TRAMPA", "DRON", "MISIL", "BOLAFUEGO", "LLAMA", "BURBUJA", "HIELO", "TORNADO", "OLA", "CHORRO", "CRISTAL", "BUMERAN", "HURACAN", "BRISA", "AGUJA", "RAYITO", "CUBO", "MURO", "VENENO", "ROCA", "NIEBLA", "REMOLINO", "PLUMA", "GEISER", "NUBE", "BARRO", "PEÑASCO", "IMAN", "BALDE", "LAVA", "NIEVE", "BOBINA", "AGUJERO", "TELEPORTE", "ARENA", "RESORTE", "LENGUA", "CUERPOAGUA", "PILAR", "BRISAHIELO", "LIANA", "COHETE", "CHISPACOLOR", "REMOLINO", "ANILLOAIRE", "PORTAL"};
    public static final int MAX_ART_POINTS = 600;
    public int charge, clip = 1, delay = 20, reload = 100, parts = 1, fuse = 0, look = BULLET;
    public float spread, speed = 10, grav, bounce, drag = 1, accel, dmg, knock = 1, recoil, lob, jitter;
    public int radius, dig;          // radio de explosión (0 = sin explosión) y radio de excavación
    public boolean punch, infinite, lasso, trap, beam, pierce, sticky, burn, impact = true, smoke, fan, jet, shard, boomer, hurricane, spike, needle, zap, safe, cube, hopUp, iwall, poison, quake, rock, arc, fog, dash, vacuum, feather, geyser, cloud, mud, boulder, magnet, lava, lavaFlow, whip, snow, tesla, chain, hole, tele, sand, spring; public int stun;
    /** SEEKER FLAMER (lengua de fuego) y ACUA BENDER (cuerpo de agua): se manejan como el dron. ROCK PILAR: una X que solo ve quien la maneja; con A levanta un pilar. */
    public boolean seeker, aqua, cursor, breeze;
    /** FLAME FLY: vuelas girando con dos lenguas de fuego. MOTHER EARTH: liana que manejas como el dron y que queda como madera. */
    public boolean fly, vine, volt;
    /** WHIRLPOOL, AIR CANNON, STATIC FIELD y PORTAL GUN. */
    public boolean whirl, airRing, staticF, portal;
    /** RIFLE: mira láser roja (se dibuja mientras es el arma en uso o al apuntar con X). */
    public boolean sight;
    public Wpn splinter; public int nSplinter, dropEvery, hops, addDirt, trigger, maxBounce, stagger, boomStyle; public float angle;
    Wpn(String n, String d) { name = n; desc = d; label = n; base = n; }
    /** Copia completa (mismo comportamiento) con otro nombre: así se crean armas nuevas. */
    Wpn copy(String n) {
        Wpn c = new Wpn(n, desc);
        try { for (java.lang.reflect.Field f : Wpn.class.getDeclaredFields()) if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); f.set(c, f.get(this)); } }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        c.name = n; c.label = n; c.base = base; c.off = false; return c;
    }
    Wpn mag(int c, int dl, int rl) { clip = c; delay = dl; reload = rl; return this; }
    Wpn shot(int p, float sp, float v) { parts = p; spread = sp; speed = v; return this; }
    Wpn phys(float g, float b, float dr) { grav = g; bounce = b; drag = dr; return this; }
    Wpn hit(float d, int dg, float k) { dmg = d; dig = dg; knock = k; return this; }
    Wpn boom(int r, float d, int dg, float k) { radius = r; dmg = d; dig = dg; knock = k; return this; }
    Wpn fuse(int f) { fuse = f; return this; }
    Wpn look(int l) { look = l; return this; }
    Wpn rec(float r) { recoil = r; return this; }
    Wpn lob(float deg) { lob = deg; return this; }
    Wpn split(Wpn w, int n) { splinter = w; nSplinter = n; return this; }

    private static Wpn sub(String n) { return new Wpn(n, ""); }
    /** Todas las armas: las de siempre y, al final, las creadas en armas.txt. */
    public static Wpn[] ALL;
    static int BASE_COUNT;
    static {
        Wpn frag = sub("frag").shot(1, 180, 5).phys(.14f, .4f, 1).boom(14, 7, 12, 1.4f).fuse(50).look(GRENADE);
        Wpn shrap = sub("shrap").shot(1, 180, 8).phys(.08f, 0, .98f).hit(6, 5, 1).fuse(34);
        Wpn fire = sub("fire").shot(1, 180, 6).phys(.14f, 0, .96f).hit(1.1f, 0, .1f).fuse(190).look(FLAME); fire.burn = true; fire.impact = false; fire.sticky = true; fire.element = E_FIRE;
        Wpn drop = sub("drop").shot(1, 8, 1).phys(.2f, 0, 1).boom(16, 8, 14, 1.4f).look(GRENADE);
        Wpn chiq = sub("chiq").shot(1, 180, 4.5f).phys(.14f, .35f, 1).boom(24, 16, 20, 2.2f).fuse(55).look(GRENADE).split(frag, 4);
        Wpn chiqBig = sub("chiqb").shot(1, 180, 4.5f).phys(.14f, .35f, 1).boom(24, 16, 20, 2.2f).fuse(55).look(GRENADE).split(frag, 8);
        Wpn hop = sub("");
        Wpn flame = sub("llama").shot(1, 0, 0).phys(0, 0, 1).hit(5, 0, .6f).fuse(60).look(PILLAR); flame.pillar = true; flame.impact = false; flame.element = E_FIRE;
        Wpn fwSpark = sub("chispa de color").shot(1, 0, 3.4f).phys(.1f, 0, .975f).hit(4, 0, .3f).fuse(75).look(FWSPARK); fwSpark.element = E_FIRE; fwSpark.impact = true; // FIREWORKS: confeti ardiente
        Wpn missile = sub("misil").shot(1, 0, 8.5f).boom(8, 7, 6, 1).look(MISSILE); missile.impact = true;
        Wpn needle = sub("aguja").shot(1, 0, 0).phys(.3f, 0, 1).hit(40, 0, 1).look(NEEDLE); needle.needle = true; needle.element = E_ICE; // ICE SPIKES: estalactita que cae
        Wpn spark = sub("chispa").shot(1, 0, 6.5f).phys(.06f, .4f, .97f).hit(10, 0, .3f).fuse(30).look(SPARK); spark.safe = true; spark.stun = Robot.BOLT_STUN; spark.element = E_ELEC; // ELECTRIC SPARK: chispas que aturden
        Wpn rock = sub("roca").shot(1, 0, 0).phys(.35f, 0, 1).hit(14, 0, 1).look(ROCK); rock.rock = true; rock.safe = true; rock.element = E_EARTH; // EARTHQUAKE: roca que cae y se rompe
        Wpn mini = sub("minimisil").shot(1, 0, 1.5f).phys(.2f, 0, 1).boom(9, 6, 6, 1).look(MISSILE); mini.impact = true; mini.size = .6f; mini.smoke = true; // MISILE RAIN: los que sueltan al estallar arriba
        Wpn lavaF = sub("lava").shot(1, 0, 0).hit(3, 0, 0).look(LAVAF); lavaF.lavaFlow = true; lavaF.impact = false; lavaF.element = E_FIRE; // LAVA BUCKET: la lava que corre
        Wpn hole = sub("hoyo").hit(4, 0, 0).look(HOLE); hole.hole = true; hole.impact = false; hole.element = E_PLASMA; // BLACK HOLE BOMB: el agujero que queda
        ALL = new Wpn[] {
            new Wpn("PLASMA GUN", "Ráfaga de disparos de energía").mag(30, 9, 90).shot(1, 0, 9.5f).hit(5, 4, .5f).look(LEMON),
            new Wpn("CANNON PUNCH", "Guante que sale volando y lanza al rival").mag(1, 20, 80).shot(1, 0, 7.5f).hit(12, 0, 0).fuse(48).look(GLOVE),
            new Wpn("PLASMA CANNON", "Comando para cargar, comando para lanzar").mag(1, 12, 30).shot(1, 0, 8).boom(34, 72, 30, 4).look(PLASMA).rec(2),
            new Wpn("DEATH RAY", "Rayo celeste de cinco cargas que atraviesa").mag(1, 30, 200).shot(5, 0, 4.5f).boom(18, 14, 16, 1.6f).fuse(300).look(RAY).rec(1.5f),
            new Wpn("SHOTGUN", "Abanico de perdigones").mag(5, 34, 120).shot(9, 8, 11).phys(.02f, 0, 1).hit(5, 5, .8f).rec(1.6f),
            new Wpn("SUPER SHOTGUN", "Doble cañón, mucho retroceso").mag(2, 26, 150).shot(26, 13, 12).phys(.02f, 0, 1).hit(3.5f, 5, 1).rec(3.2f),
            new Wpn("CHAINGUN", "Ráfaga larga").mag(50, 3, 220).shot(1, 3, 12).phys(.01f, 0, 1).hit(3, 4, .35f).rec(.12f),
            new Wpn("UZI", "Ráfaga corta y rápida").mag(30, 2, 150).shot(1, 6, 11).phys(.02f, 0, 1).hit(2.4f, 3, .25f).rec(.1f),
            new Wpn("RIFLE", "Bala muy letal con mira láser roja para apuntar desde lejos").mag(1, 10, 150).shot(1, 0, 34).hit(70, 6, 3.5f).rec(1.4f).look(BULLET),
            new Wpn("WINCHESTER", "Seis tiros de precisión").mag(6, 28, 150).shot(1, 1, 26).hit(20, 5, 2).rec(.8f),
            new Wpn("BAZOOKA", "Cohete que acelera").mag(3, 42, 130).shot(1, 1, 4).boom(36, 30, 32, 3.4f).look(ROCKET).rec(1.5f),
            new Wpn("DOOMSDAY", "Cinco cohetes de una vez").mag(1, 40, 240).shot(5, 13, 4.5f).boom(28, 18, 25, 2.4f).look(ROCKET).rec(3),
            new Wpn("PROTON RAY", "Mantén el disparo: el rayo atrapa al rival y se agota lento").mag(240, 1, 240).shot(1, 0, 0).hit(0, 0, 0).look(PROTON),
            new Wpn("GRENADE", "Rebota y estalla").mag(3, 40, 160).shot(1, 2, 6.8f).phys(.17f, .5f, 1).boom(38, 34, 34, 3.4f).fuse(110).look(GRENADE).lob(22),
            new Wpn("CLUSTER BOMB", "Se parte en diez").mag(2, 40, 210).shot(1, 2, 6.5f).phys(.17f, .35f, 1).boom(22, 12, 20, 2).fuse(70).look(GRENADE).lob(25).split(frag, 10),
            new Wpn("MINI BOMB", "Se parte y se vuelve a partir").mag(1, 40, 280).shot(1, 2, 6).phys(.17f, .35f, 1).boom(26, 14, 22, 2).fuse(75).look(GRENADE).lob(25).split(chiq, 5),
            new Wpn("BIG BOMB", "Como Mini Bomb, con el doble de pedazos").mag(1, 40, 360).shot(1, 2, 6).phys(.17f, .35f, 1).boom(30, 18, 26, 2.4f).fuse(75).look(GRENADE).lob(25).split(chiqBig, 10),
            new Wpn("MINE", "Espera pegada al suelo").mag(3, 26, 200).shot(1, 2, 4.5f).phys(.2f, 0, 1).boom(38, 44, 32, 3.6f).look(MINE).lob(20),
            new Wpn("TRAP", "Parece un bonus de cura").mag(2, 26, 200).shot(1, 2, 4.5f).phys(.2f, 0, 1).boom(32, 36, 26, 3).look(CRATE).lob(20),
            new Wpn("FLAK CANNON", "Revienta en el aire").mag(3, 34, 150).shot(1, 2, 9).boom(14, 8, 12, 1).fuse(34).look(GRENADE).split(shrap, 28),
            new Wpn("BOUNCY FIREBALL", "Bola de fuego que rebota 3 veces y explota como el NAPALM").mag(1, 40, 200).shot(1, 0, 5).phys(.25f, .9f, 1).boom(24, 12, 20, 2).look(FIREBALL).split(fire, 32),
            new Wpn("NAPALM", "Deja el suelo ardiendo").mag(1, 40, 230).shot(1, 2, 6.5f).phys(.14f, 0, 1).boom(24, 12, 20, 2).look(GRENADE).lob(18).split(fire, 32),
            new Wpn("FLAMER", "Lanzallamas de largo alcance").mag(70, 1, 200).shot(2, 9, 8.5f).phys(-.02f, 0, .97f).hit(1.2f, 3, .06f).fuse(44).look(FLAME),
            new Wpn("ROBOT TRAP", "Cárgala; lista, A con arriba, adelante o abajo elige dónde cae").mag(1, 30, 420).shot(1, 2, 5.5f).phys(.2f, 0, 1).fuse(0).look(TRAP).lob(22),
            new Wpn("LASER", "Rayo continuo").mag(40, 1, 220).hit(2, 2, .05f).look(ORB),
            new Wpn("BOUNCY LASER", "Barra de láser que rebota hacia donde apuntes; hasta 3 antes de recargar").mag(3, 14, 160).shot(1, 0, 8.5f).phys(0, 1, 1).boom(14, 18, 12, 1.6f).fuse(600).look(BLASER),
            new Wpn("ZIMM", "Rebota en todo y no pierde fuerza").mag(1, 20, 120).shot(1, 0, 9).phys(0, 1, 1).hit(30, 0, 2.4f).fuse(320).look(ORB),
            new Wpn("SPIKEBALLS", "Púas que rebotan").mag(3, 40, 180).shot(6, 18, 6).phys(.16f, .65f, 1).hit(7, 0, .8f).fuse(230).look(SPIKE).lob(14),
            new Wpn("HELLRAIDER", "Chispas enloquecidas").mag(50, 2, 240).shot(1, 25, 7).phys(.05f, .8f, 1).hit(2.4f, 2, .3f).fuse(90).look(SPARK),
            new Wpn("CRACKLER", "Nube de chispas en zigzag").mag(8, 16, 180).shot(1, 3, 7).phys(0, .6f, 1).boom(10, 12, 9, 1).fuse(120).look(GAS),
            new Wpn("GRASSHOPPER", "Salta explotando").mag(3, 40, 180).shot(1, 2, 6.5f).phys(.17f, .9f, 1).boom(24, 16, 20, 2.4f).fuse(0).look(GREEN).lob(30),
            new Wpn("MINI NUKE", "Cráter enorme").mag(1, 40, 300).shot(1, 1, 5).phys(.05f, 0, 1).boom(68, 64, 66, 6).look(NUKE).rec(2),
            new Wpn("BIG NUKE", "Lenta y devastadora").mag(1, 40, 480).shot(1, 1, 2.6f).boom(125, 100, 120, 9).look(NUKE).rec(2),
            new Wpn("FAN", "Desvía balas y empuja; nunca se acaba").mag(1, 1, 0).shot(1, 12, 8).phys(0, 0, .96f).hit(0, 0, .35f).fuse(36).look(WIND),
            new Wpn("DRONE", "Teledirigido: la cruceta lo maneja, A dispara misiles, B lo explota").mag(1, 30, 420).shot(1, 0, 3.2f).boom(34, 45, 26, 3.5f).fuse(600).look(DRONE),
            new Wpn("BOOBLE SEAL", "Burbuja lenta que sube y atrapa; adentro se pierde vida; se sale disparando 7 veces").mag(1, 30, 200).shot(1, 0, 2.4f).phys(0, 0, 1).hit(1.5f, 0, 0).fuse(720).look(BUBBLE),
            new Wpn("FREEZEE FLOW", "Brisa helada de largo alcance: congela al instante en un cubo de hielo; escarcha el suelo").mag(90, 1, 150).shot(1, 9, 10).phys(.05f, 0, .975f).hit(0, 0, .1f).fuse(62).look(ICE),
            new Wpn("ELECTRIC THUNDER", "Relámpago de largo alcance: aturde un momento y quita vida").mag(1, 30, 110).shot(1, 0, 0).hit(18, 0, 1).look(BULLET),
            new Wpn("TORNADO GUN", "Mini tornado que corre por el piso y lanza por los aires a quien toca").mag(2, 40, 160).shot(1, 0, 3.2f).phys(0, 0, 1).hit(10, 0, 0).fuse(300).look(TORNADO),
            new Wpn("MISILE RAIN", "Suelta 10 misiles hacia arriba que caen en arco como lluvia").mag(1, 40, 280).shot(10, 0, 10).phys(.22f, 0, 1).boom(18, 14, 16, 1.8f).look(MISSILE),
            new Wpn("THUNDERBOLT", "Caen dos rayos al lado tuyo, y luego dos más lejos").mag(1, 40, 200).shot(1, 0, 0).hit(16, 0, 1.5f).look(BULLET),
            new Wpn("TSUNAMI", "Ola que corre por el suelo, crece y rompe golpeando con agua").mag(1, 40, 180).shot(1, 0, 3.4f).phys(0, 0, 1).hit(24, 0, 3).fuse(80).look(WAVE),
            new Wpn("GROUND BENDER", "Levanta tres pilares de tierra que lanzan a quien tocan").mag(1, 40, 220).shot(1, 0, 0).hit(16, 0, 2).look(BULLET),
            new Wpn("ACUA BLAST", "Chorro de agua a presión: empuja lejos al rival; se gasta y se recarga").mag(60, 1, 200).shot(2, 4, 11).phys(.05f, 0, .985f).hit(.3f, 0, .7f).fuse(34).look(JET),
            new Wpn("PLASMA BOOMERANG", "Bumerán de plasma: sale girando hacia donde apuntas, se curva como un bumerán y vuelve a ti").mag(1, 30, 150).shot(1, 0, 7).phys(0, 0, 1).hit(16, 0, 1.5f).look(BOOMER),
            new Wpn("HURRICANE", "Un tornado grande se levanta delante tuyo y eleva a los rivales cercanos").mag(1, 40, 480).shot(1, 0, 0).hit(50, 0, 0).look(HURRI),
            new Wpn("ICE SPIKES", "Brisa helada que flota al cielo; en el techo forma agujas de hielo que caen y estallan en polvo que congela").mag(1, 30, 200).shot(7, 22, 2.6f).phys(-.035f, 0, .985f).hit(0, 0, 0).fuse(140).look(BREEZE),
            new Wpn("ELECTRIC SPARK", "Rayito lento y corto; de lleno quita 60 y suelta chispas que aturden").mag(1, 30, 130).shot(1, 0, 2.6f).phys(0, 0, 1).hit(60, 0, 1).fuse(75).look(ZAP),
            new Wpn("ICE THROW", "Crea un cubo de hielo; al empujarlo sale disparado al lado contrario").mag(1, 30, 150).shot(1, 0, 0).hit(70, 0, 3).look(CUBE),
            new Wpn("ICE WALL", "Un pilar de hielo sale del suelo con vapor; al empujarlo se desliza cada vez más rápido").mag(1, 30, 170).shot(1, 0, 0).hit(70, 0, 3).look(IWALL),
            new Wpn("POISON WATER", "Burbuja de agua envenenada que flota; adentro todo es muy lento y quita 5 por segundo").mag(1, 40, 240).shot(1, 0, 1.6f).hit(1, 0, 0).look(POISON),
            new Wpn("EARTHQUAKE", "Tiembla: caen rocas a tu alrededor y los rivales en el suelo salen volando").mag(1, 40, 300).shot(1, 0, 0).hit(10, 0, 0).look(BULLET),
            new Wpn("ELECTRIC ARC", "Rayo azul: si hay alguien cerca y a la vista lo alcanza en arco (30 y aturde); si no, sale como ELECTRIC THUNDER").mag(1, 40, 480).shot(1, 0, 0).hit(30, 0, 1.5f).look(BULLET),
            new Wpn("TOXIC FOG", "Vapor morado que va derecho y deja niebla: tapa la vista 7 s y quita 5 por segundo").mag(1, 40, 240).shot(1, 0, 6).phys(0, 0, 1).hit(0, 0, 0).fuse(70).look(FOG),
            new Wpn("GUST DASH", "Ráfaga que te impulsa hacia donde apuntas y empuja a quien atraviesas").mag(1, 20, 90).shot(1, 0, 0).hit(8, 0, 0).look(BULLET),
            new Wpn("VACUUM", "Remolino que se queda en un punto y chupa balas, niebla y fuego").mag(1, 30, 200).shot(1, 0, 4).phys(0, 0, .9f).hit(0, 0, 0).look(VACUUM),
            new Wpn("FEATHER BLADES", "Plumas cortantes que planean ondulando como hojas al viento").mag(3, 12, 120).shot(3, 14, 5).phys(.01f, 0, .995f).hit(6, 0, .3f).fuse(80).look(FEATHER),
            new Wpn("GEYSER", "Marca un punto del suelo: a los 2 s sale un chorro que lanza hacia arriba y moja").mag(2, 30, 180).shot(1, 0, 5).phys(.3f, 0, 1).hit(15, 0, 0).look(GEYSER),
            new Wpn("RAIN CLOUD", "Nube verde que sigue al rival: su lluvia ácida lo moja y le quita vida").mag(1, 40, 260).shot(1, 0, 0).hit(2, 0, 0).look(CLOUD),
            new Wpn("MUD BALL", "Bola de barro que deja un charco: quien lo pisa queda pegado y solo da saltitos").mag(2, 25, 150).shot(1, 0, 6).phys(.3f, 0, 1).hit(8, 0, .5f).look(MUD),
            new Wpn("BOULDER", "Roca grande que rueda por el suelo y rompe lo que encuentra").mag(1, 40, 220).shot(1, 0, 4).hit(35, 0, 3).look(BOULDER),
            new Wpn("MAGNET", "Imán que va hacia el rival más cercano y en el camino se traga sus balas, misiles y bombas").mag(1, 40, 220).shot(1, 0, 4.2f).phys(0, 0, 1).hit(20, 0, 1).look(MAGNET),
            new Wpn("LAVA BUCKET", "Balde de lava: corre por el suelo bajando la pendiente, quema y al enfriarse queda roca negra").mag(1, 40, 260).shot(1, 2, 6).phys(.22f, 0, 1).hit(6, 0, .5f).look(LAVA).lob(20),
            new Wpn("FIRE WHIP", "Látigo de fuego mientras mantienes; arriba y abajo lo apuntan; tira hacia ti a quien toca").mag(120, 1, 180).shot(1, 0, 0).hit(2, 0, 0).look(BULLET),
            new Wpn("SNOWBALL", "Bola de nieve que rueda y crece: pega más mientras más lejos llega y deja al rival atascado").mag(2, 30, 160).shot(1, 0, 4).hit(10, 0, 1.5f).look(SNOW),
            new Wpn("TESLA COIL", "Torre que se planta en el suelo y le da rayos a los rivales cercanos por 6 s").mag(1, 40, 320).shot(1, 2, 5).phys(.3f, 0, 1).hit(8, 0, 1).look(TESLA).lob(15),
            new Wpn("CHAIN LIGHTNING", "Rayo que salta de un blanco a otro cercano, cada salto más débil").mag(1, 30, 200).shot(1, 0, 0).hit(24, 0, 1).look(BULLET),
            new Wpn("BLACK HOLE BOMB", "Bomba que al estallar deja un agujero negro por 2 s que chupa a los rivales").mag(1, 40, 320).shot(1, 2, 6).phys(.17f, .3f, 1).boom(26, 18, 14, 1.5f).fuse(90).look(HOLE).lob(20),
            new Wpn("TELEPORT ORB", "Orbe que te teletransporta donde choca, o donde esté si vuelves a disparar").mag(1, 20, 130).shot(1, 0, 7).phys(0, 0, 1).hit(10, 0, 1).look(TELE),
            new Wpn("SAND STORM", "Nube de arena que avanza lenta: tapa la vista y raspa de a poco; el viento la mueve").mag(1, 40, 300).shot(1, 0, 1.3f).hit(2, 0, 0).look(SAND),
            new Wpn("SPRING MINE", "Resorte en el suelo: lanza por los aires a quien lo pisa; a ti te sirve de trampolín").mag(2, 25, 160).shot(1, 2, 4.5f).phys(.25f, 0, 1).hit(6, 0, 0).look(SPRING).lob(20),
            new Wpn("ICE SHOTTER", "Cristales de hielo; con tres seguidos el rival se congela").mag(3, 12, 110).shot(1, 0, 9.5f).phys(0, 0, 1).hit(9, 0, .8f).fuse(70).look(SHARD),
            new Wpn("FLAME TOWER", "Bola de fuego que cae y levanta llamas por todo el suelo").mag(2, 40, 170).shot(1, 2, 6).phys(.2f, 0, 1).hit(8, 0, 1).look(FIREBALL).lob(14),
            new Wpn("SEEKER FLAMER", "Lengua de fuego rápida que manejas como el dron: al chocar revienta como el NAPALM; B la apaga").mag(1, 30, 240).shot(1, 0, 6.5f).boom(24, 12, 20, 2).fuse(180).look(SEEKER).split(fire, 32),
            new Wpn("ACUA BENDER", "Cuerpo de agua rápido que manejas como el dron: al chocar revienta en gotas, golpea, empuja y moja").mag(1, 30, 220).shot(1, 0, 6).hit(16, 0, 3.4f).fuse(200).look(AQUA),
            new Wpn("ICE BRICE", "Brisa helada que manejas como el dron: congela a quien toca y el agua; contra una pared levanta un muro de hielo").mag(1, 30, 240).shot(1, 0, 5.5f).hit(0, 0, 0).fuse(210).look(ICEB),
            new Wpn("FLAME FLY", "Te quedas girando en el aire con dos lenguas de fuego que te hacen volar un rato; al acabarse suelta una onda de fuego").mag(1, 30, 320).shot(1, 0, 0).hit(3, 0, 0).look(FLAME),
            new Wpn("MOTHER EARTH", "Del suelo sale una liana con hojas que manejas: lanza a quien toca y al final queda como madera en el escenario").mag(1, 30, 260).shot(1, 0, 6).hit(16, 0, 0).fuse(120).look(VINE),
            new Wpn("VOLT RUSH", "Vibras cargando electricidad y sales disparado hacia donde apuntes, atravesando y electrocutando a los rivales").mag(1, 30, 150).shot(1, 0, 0).hit(14, 0, 0).look(BULLET),
            new Wpn("FIREWORKS", "Cohete que sube girando y estalla en una lluvia de chispas de colores que queman").mag(1, 30, 170).shot(1, 0, 6.5f).phys(-.05f, 0, 1).boom(10, 8, 6, 1).fuse(40).look(FIREWORK).split(fwSpark, 26),
            new Wpn("WHIRLPOOL", "Remolino de agua que se queda donde cae: atrae y hace girar a los rivales y a los disparos, y los moja").mag(1, 30, 260).shot(1, 0, 6).hit(3, 0, 0).fuse(300).look(WHIRLPOOL),
            new Wpn("AIR CANNON", "Cargas y sueltas un anillo de aire que empuja muy fuerte todo lo que encuentra en línea").mag(1, 30, 140).shot(1, 0, 9).hit(6, 0, 8).fuse(48).look(AIRRING),
            new Wpn("STATIC FIELD", "Esfera eléctrica a tu alrededor por 4 s: electrocuta al que entra y desvía las balas (más grande si estás mojado)").mag(1, 30, 420).shot(1, 0, 0).hit(8, 0, 0).look(BULLET),
            new Wpn("PORTAL GUN", "Primer disparo: portal morado; segundo: naranjo. Personajes y disparos pasan de uno al otro por 8 s").mag(2, 20, 360).shot(1, 0, 9).hit(0, 0, 0).fuse(60).look(PORTAL),
            new Wpn("ROCK PILAR", "Aparece una X que solo tú ves; muévela y con A levanta ahí un pilar de tierra que lanza a quien toca").mag(1, 30, 200).shot(1, 0, 6).hit(18, 0, 2.2f).fuse(360).look(XPILAR),
        };
        for (Wpn w : ALL) {
            switch (w.name) {
                case "FLAME TOWER": case "SEEKER FLAMER": case "FLAME FLY": case "FIREWORKS": case "LAVA BUCKET": case "FIRE WHIP": case "BOUNCY FIREBALL": case "NAPALM": case "FLAMER": case "MINI NUKE": case "BIG NUKE": w.element = E_FIRE; break;
                case "BOOBLE SEAL": case "ACUA BENDER": case "WHIRLPOOL": case "TSUNAMI": case "ACUA BLAST": case "POISON WATER": case "GEYSER": case "RAIN CLOUD": w.element = E_WATER; break;
                case "FREEZEE FLOW": case "ICE BRICE": case "SNOWBALL": case "ICE SHOTTER": case "ICE SPIKES": case "ICE THROW": case "ICE WALL": w.element = E_ICE; break;
                case "GROUND BENDER": case "ROCK PILAR": case "MOTHER EARTH": case "SPIKEBALLS": case "GRASSHOPPER": case "EARTHQUAKE": case "SAND STORM": case "MUD BALL": case "BOULDER": w.element = E_EARTH; break;
                case "AIR CANNON": case "FAN": case "TORNADO GUN": case "HURRICANE": case "GUST DASH": case "VACUUM": case "FEATHER BLADES": w.element = E_WIND; break;
                case "ELECTRIC THUNDER": case "VOLT RUSH": case "STATIC FIELD": case "CRACKLER": case "ELECTRIC SPARK": case "THUNDERBOLT": case "ELECTRIC ARC": case "MAGNET": case "TESLA COIL": case "CHAIN LIGHTNING": w.element = E_ELEC; break;
                case "PORTAL GUN": case "PLASMA GUN": case "PLASMA CANNON": case "LASER": case "BOUNCY LASER": case "DEATH RAY": case "ZIMM": case "PROTON RAY": case "ROBOT TRAP": case "HELLRAIDER": case "PLASMA BOOMERANG": case "TOXIC FOG": case "BLACK HOLE BOMB": case "TELEPORT ORB": w.element = E_PLASMA; break;
                default: w.element = E_NORMAL;
            }
            if (w.name.equals("BAZOOKA") || w.name.equals("DOOMSDAY")) { w.accel = .24f; w.smoke = true; }
            if (w.name.equals("MINE") || w.name.equals("TRAP")) { w.sticky = true; w.trigger = 28; }
            if (w.name.equals("FREEZEE FLOW")) w.ice = true;
            if (w.name.equals("ELECTRIC THUNDER")) w.bolt = true;
            if (w.name.equals("MISILE RAIN")) { w.rain = true; w.stagger = 4; w.smoke = true; w.impact = true; w.splinter = mini; w.nSplinter = 3; }
            if (w.name.equals("THUNDERBOLT")) w.strike = true;
            if (w.name.equals("TSUNAMI")) { w.wave = true; w.impact = false; }
            if (w.name.equals("GROUND BENDER")) w.bender = true;
            if (w.name.equals("TORNADO GUN")) { w.tornado = true; w.impact = false; }
            if (w.name.equals("BOOBLE SEAL")) { w.bubble = true; w.impact = false; }
            if (w.name.equals("FLAME TOWER")) { w.tower = flame; w.trail = true; w.impact = true; }
            if (w.name.equals("PLASMA CANNON")) { w.charge = 75; w.tint = 0xFF5FD0FF; w.size = 1.4f; w.trail = true; } // celeste, más grande y con estela
            if (w.name.equals("CANNON PUNCH")) { w.punch = true; w.impact = true; }
            if (w.name.equals("DEATH RAY")) { w.stagger = 7; w.boomStyle = 1; w.impact = true; }
            if (w.name.equals("BOUNCY LASER")) { w.maxBounce = 10; w.impact = true; w.boomStyle = 2; }
            if (w.name.equals("FAN")) w.infinite = true;
            if (w.name.equals("LASER")) w.beam = true;
            if (w.name.equals("PROTON RAY")) w.lasso = true;
            if (w.name.equals("ROBOT TRAP")) { w.trap = true; w.charge = 150; }
            if (w.name.equals("GRASSHOPPER")) w.hops = 5;
            if (w.name.equals("CRACKLER")) w.jitter = .55f;
            if (w.name.equals("HELLRAIDER")) { w.jitter = .05f; w.spread = 7; w.tint = 0xFFB25BFF; } // chispas moradas, enfocadas hacia donde apuntas
            if (w.name.equals("ACUA BLAST")) { w.jet = true; w.impact = true; }
            if (w.name.equals("ICE SHOTTER")) { w.shard = true; w.impact = true; }
            if (w.name.equals("BOUNCY FIREBALL")) { w.maxBounce = 4; w.hopUp = true; w.size = 1.7f; }
            if (w.name.equals("ELECTRIC ARC")) w.arc = true;
            if (w.name.equals("TOXIC FOG")) w.fog = true;
            if (w.name.equals("GUST DASH")) w.dash = true;
            if (w.name.equals("VACUUM")) { w.vacuum = true; w.impact = false; }
            if (w.name.equals("FEATHER BLADES")) w.feather = true;
            if (w.name.equals("GEYSER")) { w.geyser = true; w.impact = false; }
            if (w.name.equals("RAIN CLOUD")) { w.cloud = true; w.impact = false; }
            if (w.name.equals("MUD BALL")) w.mud = true;
            if (w.name.equals("BOULDER")) { w.boulder = true; w.impact = false; }
            if (w.name.equals("MAGNET")) { w.magnet = true; w.impact = false; }
            if (w.name.equals("LAVA BUCKET")) { w.lava = true; w.splinter = lavaF; }
            if (w.name.equals("FIRE WHIP")) w.whip = true;
            if (w.name.equals("SNOWBALL")) { w.snow = true; w.impact = false; }
            if (w.name.equals("TESLA COIL")) { w.tesla = true; w.impact = false; }
            if (w.name.equals("CHAIN LIGHTNING")) w.chain = true;
            if (w.name.equals("BLACK HOLE BOMB")) { w.splinter = hole; w.nSplinter = 1; }
            if (w.name.equals("TELEPORT ORB")) { w.tele = true; w.impact = false; }
            if (w.name.equals("SAND STORM")) { w.sand = true; w.impact = false; }
            if (w.name.equals("SPRING MINE")) { w.spring = true; w.impact = false; }
            if (w.name.equals("EARTHQUAKE")) { w.quake = true; w.impact = false; w.splinter = rock; }
            if (w.name.equals("ICE WALL")) { w.iwall = true; w.impact = false; }
            if (w.name.equals("POISON WATER")) { w.poison = true; w.impact = false; }
            if (w.name.equals("ICE THROW")) { w.cube = true; w.impact = false; }
            if (w.name.equals("HURRICANE")) { w.hurricane = true; w.impact = false; }
            if (w.name.equals("ICE SPIKES")) { w.spike = true; w.splinter = needle; }
            if (w.name.equals("ELECTRIC SPARK")) { w.zap = true; w.splinter = spark; w.nSplinter = 22; w.stun = Robot.BOLT_STUN; }
            if (w.name.equals("PLASMA BOOMERANG")) { w.boomer = true; w.impact = false; w.pierce = true; }
            if (w.name.equals("FAN")) w.fan = true;
            if (w.name.equals("ZIMM") || w.name.equals("SPIKEBALLS") || w.name.equals("HELLRAIDER")) w.impact = true;
            if (w.name.equals("DRONE")) { w.drone = true; w.splinter = missile; w.nSplinter = 0; }
            if (w.name.equals("RIFLE")) w.sight = true;
            if (w.name.equals("SEEKER FLAMER")) { w.drone = true; w.seeker = true; }
            if (w.name.equals("ACUA BENDER")) { w.drone = true; w.aqua = true; }
            if (w.name.equals("ICE BRICE")) { w.drone = true; w.breeze = true; }
            if (w.name.equals("FLAME FLY")) w.fly = true;
            if (w.name.equals("VOLT RUSH")) w.volt = true;
            if (w.name.equals("WHIRLPOOL")) { w.whirl = true; w.light = false; }
            if (w.name.equals("AIR CANNON")) { w.airRing = true; w.charge = 40; w.light = false; }
            if (w.name.equals("STATIC FIELD")) w.staticF = true;
            if (w.name.equals("PORTAL GUN")) w.portal = true;
            if (w.name.equals("MOTHER EARTH")) { w.drone = true; w.vine = true; w.light = false; }
            if (w.name.equals("ROCK PILAR")) { w.drone = true; w.cursor = true; w.light = false; }
        }
    }
    /** Nombres antiguos guardados en el teléfono. */
    static String rename(String n) {
        switch (n) { case "DROP": return "CANNON PUNCH"; case "CHIQUITA BOMB": return "MINI BOMB"; case "BOOBY TRAP": return "TRAP"; case "GAUSS GUN": return "BOUNCY LASER"; case "LARPA": return "PROTON RAY"; case "BLOWTORCH": return "ROBOT TRAP"; default: return n; }
    }
    // ---------- armas.txt: cambiar valores, nombres y quitar armas (Taller de armas) ----------
    /** Valores que se pueden cambiar: clave en armas.txt y límites. */
    public static final String[] KEYS = {"cargador", "cadencia", "recarga", "carga", "proyectiles", "dispersion", "velocidad", "gravedad", "rebote", "roce", "aceleracion",
        "dano", "excavar", "empuje", "explosion", "mecha", "retroceso", "arco", "pedazos", "zigzag", "rebotes", "angulo", "saltos", "sensor", "tamano", "luz"};
    static final float[][] LIMITS = {{1, 999}, {1, 600}, {0, 3000}, {0, 3000}, {1, 60}, {0, 180}, {0, 60}, {-1, 2}, {0, 1.2f}, {.5f, 1.05f}, {0, 2},
        {0, 500}, {0, 200}, {0, 30}, {0, 250}, {0, 3000}, {0, 20}, {-90, 90}, {0, 60}, {0, 2}, {0, 100}, {-90, 90}, {0, 50}, {0, 200}, {.3f, 4}, {0, 1}};
    public float get(String k) {
        switch (k) {
            case "cargador": return clip; case "cadencia": return delay; case "recarga": return reload; case "carga": return charge; case "proyectiles": return parts;
            case "dispersion": return spread; case "velocidad": return speed; case "gravedad": return grav; case "rebote": return bounce; case "roce": return drag; case "aceleracion": return accel;
            case "dano": return dmg; case "excavar": return dig; case "empuje": return knock; case "explosion": return radius; case "mecha": return fuse; case "retroceso": return recoil;
            case "arco": return lob; case "pedazos": return nSplinter; case "zigzag": return jitter; case "rebotes": return maxBounce; case "angulo": return angle; case "saltos": return hops; case "sensor": return trigger;
            case "tamano": return size; case "luz": return light ? 1 : 0;
            default: throw new IllegalArgumentException("valor desconocido: " + k);
        }
    }
    void set(String k, float v) {
        int i = java.util.Arrays.asList(KEYS).indexOf(k); if (i < 0) throw new IllegalArgumentException("valor desconocido: " + k);
        if (Float.isNaN(v)) throw new IllegalArgumentException("número inválido en " + k);
        v = Math.max(LIMITS[i][0], Math.min(LIMITS[i][1], v)); int n = Math.round(v);
        switch (k) {
            case "cargador": clip = n; break; case "cadencia": delay = n; break; case "recarga": reload = n; break; case "carga": charge = n; break; case "proyectiles": parts = n; break;
            case "dispersion": spread = v; break; case "velocidad": speed = v; break; case "gravedad": grav = v; break; case "rebote": bounce = v; break; case "roce": drag = v; break; case "aceleracion": accel = v; break;
            case "dano": dmg = v; break; case "excavar": dig = n; break; case "empuje": knock = v; break; case "explosion": radius = n; break; case "mecha": fuse = n; break; case "retroceso": recoil = v; break;
            case "arco": lob = v; break; case "pedazos": nSplinter = splinter == null ? 0 : n; break; case "zigzag": jitter = v; break; case "rebotes": maxBounce = n; break; case "angulo": angle = v; break;
            case "saltos": hops = n; break; case "sensor": trigger = n; break;
            case "tamano": size = v; break; case "luz": light = v >= .5f; break;
            default:
        }
    }
    private static float[][] DEFAULTS; private static String[][] DEF_TEXT; private static int[] DEF_LOOK, DEF_TINT;
    private static void snapshot() {
        DEFAULTS = new float[ALL.length][KEYS.length]; DEF_TEXT = new String[ALL.length][];
        BASE_COUNT = ALL.length; DEF_LOOK = new int[ALL.length]; DEF_TINT = new int[ALL.length]; for (int i = 0; i < ALL.length; i++) { DEF_LOOK[i] = ALL[i].look; DEF_TINT[i] = ALL[i].tint; }
        for (int i = 0; i < ALL.length; i++) { for (int k = 0; k < KEYS.length; k++) DEFAULTS[i][k] = ALL[i].get(KEYS[k]); DEF_TEXT[i] = new String[]{ALL[i].label, ALL[i].desc}; }
    }
    /** Huella de las armas: 0 si son las de siempre. Se compara en línea para que ambos teléfonos jueguen con las mismas. */
    public static int signature;
    public static String error;
    /** Vuelve a las armas de siempre. */
    public static void reset() {
        if (ALL.length != BASE_COUNT) ALL = java.util.Arrays.copyOf(ALL, BASE_COUNT); // quita las armas creadas
        for (int i = 0; i < ALL.length; i++) { for (int k = 0; k < KEYS.length; k++) ALL[i].set(KEYS[k], DEFAULTS[i][k]); ALL[i].label = DEF_TEXT[i][0]; ALL[i].desc = DEF_TEXT[i][1]; ALL[i].off = false; ALL[i].look = DEF_LOOK[i]; ALL[i].tint = DEF_TINT[i]; ALL[i].art = null; ALL[i].frames = null; ALL[i].artRate = 6; ALL[i].artBob = false; }
        signature = 0; error = null;
    }
    /**
     * Lee armas.txt. Una instrucción por línea; en los nombres, los espacios van como _ (BIG_NUKE):
     *   arma NOMBRE clave=valor clave=valor ...
     *   nombre NOMBRE texto que se muestra
     *   descripcion NOMBRE texto de ayuda
     *   quitar NOMBRE
     *   nueva NOMBRE_NUEVO NOMBRE_BASE   (crea un arma copiando otra; después se cambia con las líneas de arriba)
     *   arma NOMBRE aspecto=COHETE color=RRGGBB tamano=1.5 luz=0   (cómo se ve el disparo; aspectos en LOOKS)
     *   dibujo NOMBRE [ritmo=N meneo=0/1]  /  forma relleno=AARRGGBB contorno=AARRGGBB grosor=N parimpar=0  /  p x y ...  /  [cuadro  /  forma ... p ...]  /  fin
 *   (dibujo propio del disparo; "cuadro" empieza el siguiente cuadro de la animación; ritmo = ticks por cuadro)
     * Si hay un error, se deja todo como siempre y se avisa en error.
     */
    public static void load(String text) {
        reset(); if (text == null || text.trim().isEmpty()) return;
        int line = 0; StringBuilder sig = new StringBuilder(); String[] lines = text.split("\n");
        try {
            // primero se crean las armas nuevas, para que las demás líneas las puedan cambiar
            java.util.ArrayList<Wpn> extra = new java.util.ArrayList<>(java.util.Arrays.asList(ALL));
            for (String raw : lines) {
                line++; String l = raw.trim(); if (!l.startsWith("nueva")) continue;
                String[] t = l.split("\\s+"); if (t.length != 3) throw new IllegalArgumentException("se esperaba: nueva NOMBRE BASE");
                String n = t[1].replace('_', ' ').toUpperCase(), b = t[2].replace('_', ' ');
                if (!n.matches("[A-Z0-9ÁÉÍÓÚÑ ]{1,18}")) throw new IllegalArgumentException("nombre inválido: " + t[1]);
                Wpn from = null; for (Wpn w : extra) { if (w.name.equals(n)) throw new IllegalArgumentException("ya existe el arma " + n); if (w.name.equals(b)) from = w; }
                if (from == null) throw new IllegalArgumentException("no existe el arma base " + t[2]);
                if (extra.size() >= BASE_COUNT + 40) throw new IllegalArgumentException("demasiadas armas nuevas");
                extra.add(from.copy(n)); sig.append(l).append('\n');
            }
            ALL = extra.toArray(new Wpn[0]); line = 0;
            while (line < lines.length) { // por índice: "dibujo" consume sus propias líneas hasta "fin"
                String raw = lines[line++]; String l = raw.trim(); if (l.isEmpty() || l.startsWith("#") || l.startsWith("nueva")) continue;
                String[] t = l.split("\\s+", 3); if (t.length < 2) throw new IllegalArgumentException("falta el nombre del arma");
                int i = find(t[1].replace('_', ' ')); if (i < 0) throw new IllegalArgumentException("no existe el arma " + t[1]);
                Wpn w = ALL[i]; sig.append(l).append('\n');
                switch (t[0]) {
                    case "arma": if (t.length > 2) for (String kv : t[2].trim().split("\\s+")) { String[] p = kv.split("=", 2); if (p.length != 2) throw new IllegalArgumentException("se esperaba clave=valor: " + kv);
                        if (p[0].equals("aspecto")) { int lk = java.util.Arrays.asList(LOOKS).indexOf(p[1].toUpperCase()); if (lk < 0) throw new IllegalArgumentException("aspecto desconocido: " + p[1]); w.look = lk; }
                        else if (p[0].equals("color")) { if (!p[1].matches("[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("color inválido: " + p[1]); w.tint = 0xFF000000 | Integer.parseInt(p[1], 16); }
                        else w.set(p[0], Float.parseFloat(p[1])); } break;
                    case "dibujo": {
                        java.util.ArrayList<Art> shapes = new java.util.ArrayList<>(); Art cur = null; java.util.ArrayList<float[]> ps = new java.util.ArrayList<>(); int pts = 0;
                        java.util.ArrayList<Art[]> frs = new java.util.ArrayList<>(); int rate = 6; boolean bob = false;
                        for (String opt : (t.length > 2 ? t[2].trim() : "").split("\\s+")) { String[] kv = opt.split("=", 2); if (kv.length < 2) continue;
                            if (kv[0].equals("ritmo")) rate = Math.max(1, Math.min(60, Integer.parseInt(kv[1].trim()))); else if (kv[0].equals("meneo")) bob = kv[1].trim().equals("1"); }
                        while (true) {
                            line++; if (line > lines.length) throw new IllegalArgumentException("falta 'fin' en el dibujo de " + t[1]);
                            String d = lines[line - 1].trim(); if (d.isEmpty() || d.startsWith("#")) continue;
                            if (d.equals("fin")) break;
                            if (d.equals("cuadro")) { // cierra el cuadro actual y empieza otro
                                if (cur != null) cur.polys = ps.toArray(new float[0][]); ps = new java.util.ArrayList<>(); cur = null;
                                if (pts > MAX_ART_POINTS) throw new IllegalArgumentException("un cuadro del dibujo de " + t[1] + " tiene demasiados puntos (" + pts + ", máximo " + MAX_ART_POINTS + ")");
                                shapes.removeIf(a -> a.polys == null || a.polys.length == 0); if (!shapes.isEmpty()) frs.add(shapes.toArray(new Art[0]));
                                shapes = new java.util.ArrayList<>(); pts = 0; if (frs.size() >= MAX_FRAMES) throw new IllegalArgumentException("el dibujo de " + t[1] + " tiene más de " + MAX_FRAMES + " cuadros"); continue; }
                            String[] q = d.split("\\s+");
                            if (q[0].equals("forma")) {
                                if (cur != null) cur.polys = ps.toArray(new float[0][]); ps = new java.util.ArrayList<>(); cur = new Art(); cur.sw = .5f; shapes.add(cur);
                                for (int k = 1; k < q.length; k++) { String[] kv = q[k].split("=", 2); if (kv.length < 2) continue;
                                    switch (kv[0]) { case "relleno": cur.fill = (int) Long.parseLong(kv[1], 16); break; case "contorno": cur.stroke = (int) Long.parseLong(kv[1], 16); break;
                                        case "grosor": cur.sw = Float.parseFloat(kv[1]); break; case "parimpar": cur.eo = kv[1].equals("1"); break; default: } }
                            } else if (q[0].equals("p")) {
                                if (cur == null) throw new IllegalArgumentException("contorno sin forma en el dibujo de " + t[1]);
                                float[] p = new float[q.length - 1]; for (int k = 1; k < q.length; k++) { p[k - 1] = Float.parseFloat(q[k]); if (Math.abs(p[k - 1]) > 200) throw new IllegalArgumentException("dibujo demasiado grande"); }
                                if (p.length >= 6 && p.length % 2 == 0) { ps.add(p); pts += p.length / 2; }
                            } else throw new IllegalArgumentException("se esperaba forma, p o fin en el dibujo de " + t[1]);
                        }
                        if (cur != null) cur.polys = ps.toArray(new float[0][]);
                        if (pts > MAX_ART_POINTS) throw new IllegalArgumentException("el dibujo de " + t[1] + " tiene demasiados puntos (" + pts + ", máximo " + MAX_ART_POINTS + ")");
                        shapes.removeIf(a -> a.polys == null || a.polys.length == 0); if (!shapes.isEmpty()) frs.add(shapes.toArray(new Art[0]));
                        w.frames = frs.isEmpty() ? null : frs.toArray(new Art[0][]); w.art = w.frames == null ? null : w.frames[0]; w.artRate = rate; w.artBob = bob; break; }
                    case "nombre": if (t.length > 2) w.label = t[2].trim().toUpperCase(); break;
                    case "descripcion": w.desc = t.length > 2 ? t[2].trim() : ""; break;
                    case "quitar": w.off = true; break;
                    default: throw new IllegalArgumentException("instrucción desconocida: " + t[0]);
                }
            }
            if (enabled().length == 0) throw new IllegalArgumentException("no puedes quitar todas las armas");
        } catch (RuntimeException e) { reset(); error = "línea " + line + ": " + e.getMessage(); return; }
        signature = sig.length() == 0 ? 0 : sig.toString().hashCode() | 1;
    }
    private static int find(String n) { for (int i = 0; i < ALL.length; i++) if (ALL[i].name.equals(n)) return i; return -1; }
    /** Índices de las armas que se pueden elegir. */
    public static int[] enabled() { int n = 0; for (Wpn w : ALL) if (!w.off) n++; int[] r = new int[n]; n = 0; for (int i = 0; i < ALL.length; i++) if (!ALL[i].off) r[n++] = i; return r; }
    /** Si el arma i fue quitada, la primera que se puede elegir. */
    public static int usable(int i) { if (i >= 0 && i < ALL.length && !ALL[i].off) return i; int[] e = enabled(); return e.length > 0 ? e[0] : 0; }
    public static int index(String n) { n = rename(n); for (int i = 0; i < ALL.length; i++) if (ALL[i].name.equals(n)) return i; return 0; }
    static { snapshot(); } // al final: KEYS y LIMITS ya existen
}
