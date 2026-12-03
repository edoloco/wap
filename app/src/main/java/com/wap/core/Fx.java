package com.wap.core;
/** Eventos visuales y de sonido. La simulación los emite, pero nunca depende de ellos. */
public final class Fx {
    public static final int EXPLODE = 0, CHIPS = 1, SMOKE = 2, FLASH = 3, HIT = 4, ARMOR = 5, DEATH = 6, BEAM = 7, JUMP = 8, PICK = 9, HOOK = 10, SPAWN = 11, SLIDE = 12, EMPTY = 13, CHARGE = 14, WALL = 15, PROP = 16, STOMP = 17, GRAB = 18, SLAM = 19, LASSO = 20, TRAP = 21, SPLASH = 22, WOOD = 23, BOLT = 24, ICE = 25,
        FOE = 26, FOE_DIE = 27, DOOR = 28, FIGHT = 29, FALL = 30, WAVE = 31, CRUMBLE = 32, BURN = 33, JET = 34, FIRE = 35, WHIRL = 36, ZAP = 37, POWDER = 38, SOAK = 39, STEAM = 40, POISON = 41, QUAKE = 42, ROCKS = 43, ARC = 44, GUST = 45, SHOCK = 46, MUD = 47, TELE = 48, SPRING = 49, SNOW = 50, HOLE = 51, LAVA = 52, FREEZE = 53, TESLA = 54, SAND = 55; // bases: disparo de un enemigo, enemigo destruido, puertas del jefe, empieza la pelea, caída
    public int type, who; public float x, y, a, b, c, d;
}
