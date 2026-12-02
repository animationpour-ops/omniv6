package com.omnimine.util;

/**
 * Hasard deterministe partage par le serveur et le client : le meme (graine, indice) donne la meme valeur des deux
 * cotes. Un effet visuel dessine des projectiles qui retombent a des points tires ici, et le serveur fait exploser
 * ces memes points : l'explosion a lieu la ou le dessin s'ecrase.
 */
public final class Scatter {

    public static int hash(int seed, int i) {
        int h = seed * 0x9E3779B1 + i * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return h;
    }

    /** Valeur dans [0, 1). */
    public static float f(int seed, int i) {
        return (hash(seed, i) >>> 8) / (float) (1 << 24);
    }

    /** Decalage {dx, dz} dans un disque de rayon `radius`, reparti uniformement. */
    public static double[] disc(int seed, int i, double radius) {
        double ang = f(seed, 5000 + i * 2) * Math.PI * 2.0D;
        double r = Math.sqrt(f(seed, 5001 + i * 2)) * radius;
        return new double[] {Math.cos(ang) * r, Math.sin(ang) * r};
    }

    private Scatter() {}
}
