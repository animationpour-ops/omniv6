package com.omnimine.net;

import com.omnimine.util.Scatter;

/**
 * Durees, vitesses et nombres partages entre un pouvoir (serveur) et son dessin (client). Le serveur declenche ses
 * explosions aux ticks et aux endroits que le dessin montre : tout est calcule ici, des deux cotes, de la meme facon.
 */
public final class FxTiming {

    // ---- boule de feu (ghast, cranes du wither)
    /** Vitesse des projectiles dessines par FIREBALL, en blocs par tick. */
    public static final double FLIGHT_SPEED = 2.4D;

    /** Nombre de ticks de vol d'un projectile qui parcourt `distance` blocs. */
    public static int flight(double distance) {
        return Math.max(5, (int) Math.ceil(distance / FLIGHT_SPEED));
    }

    // ---- tempete de flammes (blaze) : des vagues d'anneaux de piliers de feu
    public static final int STORM_WAVES = 5;
    public static final int STORM_STEP = 6;

    public static double stormRadius(int wave) {
        return 4.0D + 4.0D * wave;
    }

    public static int stormCount(int wave) {
        return 10 + 4 * wave;
    }

    /** Angle du pilier j (sur n) de la vague `wave`. */
    public static double stormAngle(int seed, int wave, int j, int n) {
        return (j + Scatter.f(seed, 40 + wave)) * Math.PI * 2.0D / n;
    }

    // ---- raid des phantoms
    public static final int DIVES = 9;
    public static final int DIVE_STEP = 4;
    public static final int DIVE_FLIGHT = 18;

    // ---- missiles du shulker
    public static final int MISSILES = 16;
    public static final int MISSILE_STEP = 2;
    public static final int MISSILE_FLIGHT = 18;

    // ---- crocs de l'evocateur
    public static final int FANG_RAYS = 8;
    public static final int FANG_STEPS = 16;
    public static final double FANG_SPEED = 1.6D;
    public static final double FANG_START = 2.0D;
    /** Deux passes : la seconde, decalee d'un demi-intervalle, comble les trous de la premiere. */
    public static final int FANG_PASSES = 2;
    public static final int FANG_PASS_DELAY = 14;

    /** Angle (radians) du rayon k de la passe `pass`, `base` etant l'angle de depart. */
    public static double fangAngle(double base, int pass, int k) {
        return base + (k + 0.5D * pass) * Math.PI * 2.0D / FANG_RAYS;
    }

    /** Tick auquel le croc numero `step` de la passe `pass` surgit. */
    public static int fangTick(int pass, int step) {
        return pass * FANG_PASS_DELAY + step;
    }

    /** Distance au centre du croc numero `step`. */
    public static double fangDistance(int step) {
        return FANG_START + step * FANG_SPEED;
    }

    // ---- charge du ravageur
    public static final double CHARGE_SPEED = 1.35D;
    public static final int CHARGE_TICKS = 22;

    // ---- raz-de-maree du noye
    public static final double WAVE_SPEED = 1.5D;
    public static final double WAVE_START = 2.0D;
    public static final double WAVE_HALF_WIDTH = 11.0D;
    public static final int WAVE_TICKS = 40;

    // ---- sonic boom du warden
    public static final int SONIC_CHARGE = 30;
    /** Blocs parcourus par le rayon a chaque tick une fois tire. */
    public static final double SONIC_SPEED = 8.0D;

    // ---- pluie d'oeufs de la poule
    public static final int EGG_WAVES = 36;
    public static final int EGG_EVERY = 2;
    /** Tick auquel l'oeuf d'or geant s'ecrase au centre. */
    public static final int EGG_FINALE = EGG_WAVES * EGG_EVERY + 8;

    // ---- arc-en-ciel du mouton : sept impacts colores le long de la visee, puis un grand final
    public static final int RAINBOW_POINTS = 7;
    public static final int RAINBOW_START = 12;
    public static final int RAINBOW_STEP = 4;
    public static final int RAINBOW_FINALE = RAINBOW_START + RAINBOW_POINTS * RAINBOW_STEP + 4;
    /** Rouge, orange, jaune, vert, cyan, bleu, violet. */
    public static final int[] RAINBOW = {0xFF3030, 0xFF8A20, 0xFFE030, 0x40E040, 0x30D0E0, 0x4060FF, 0xA040FF};

    /** Fraction du trajet (depart -> arrivee) ou tombe l'impact numero i. */
    public static double rainbowFrac(int i) {
        return 0.2D + 0.7D * i / (RAINBOW_POINTS - 1);
    }

    // ---- blizzard du golem de neige : des pics de glace qui jaillissent
    public static final int BLIZZARD_SPIKES = 24;
    public static final int BLIZZARD_SPIKE_START = 10;
    public static final int BLIZZARD_SPIKE_STEP = 2;
    /** Duree de vie d'un pic de glace une fois sorti. */
    public static final int BLIZZARD_SPIKE_LIFE = 90;
    /** Duree du vent et du froid (les pics durent plus longtemps). */
    public static final int BLIZZARD_WIND = 110;
    /** Duree totale de l'effet visuel. */
    public static final int BLIZZARD_TOTAL = BLIZZARD_SPIKE_START + BLIZZARD_SPIKES * BLIZZARD_SPIKE_STEP + BLIZZARD_SPIKE_LIFE + 12;

    /** Hauteur du pic numero i. */
    public static double spikeHeight(int seed, int i) {
        return 4.0D + 5.0D * Scatter.f(seed, 300 + i);
    }

    private FxTiming() {}
}
