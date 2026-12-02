package com.omnimine.client;

/** Hasard deterministe : le meme (seed, index) donne toujours la meme valeur, donc aucune particule a stocker. */
public final class Rnd {

    /** Meme fonction que le serveur (Scatter) : un effet et le pouvoir qui l'accompagne tirent les memes points. */
    public static int hash(int seed, int i) {
        return com.omnimine.util.Scatter.hash(seed, i);
    }

    /** Valeur dans [0, 1). */
    public static float f(int seed, int i) {
        return (hash(seed, i) >>> 8) / (float) (1 << 24);
    }

    /** Valeur dans [-1, 1). */
    public static float s(int seed, int i) {
        return f(seed, i) * 2.0F - 1.0F;
    }

    public static float range(int seed, int i, float min, float max) {
        return min + f(seed, i) * (max - min);
    }

    public static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
    }

    public static float smooth(float v) {
        v = clamp01(v);
        return v * v * (3.0F - 2.0F * v);
    }

    /** Rampe : 0 avant a, 1 apres b. */
    public static float ramp(float t, float a, float b) {
        return clamp01((t - a) / (b - a));
    }

    private Rnd() {}
}
