package com.omnimine.client;

import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import net.minecraft.world.phys.Vec3;

/** Pluies d'objets (v6) : potions de la sorciere, oeufs de la poule (puis oeuf d'or geant). */
public final class FxRain {

    /**
     * Une pluie : des objets tombent du ciel sur un disque, chacun s'ecrase puis un autre tombe a sa place. Les
     * sous-classes donnent la couleur et la taille des objets.
     */
    private abstract static class Rain extends Fx {
        Rain(VfxPacket p) {
            super(p);
        }

        /** Couleur de l'objet pour un tirage donne. */
        protected abstract int tint(int sd);

        /** Taille d'un objet, en blocs. */
        protected abstract float itemSize();

        /** Dessin en plus de la pluie (oeuf d'or geant...), appele une fois par image. */
        protected void extra(VfxDraw d, float t, float a) {}

        private Vec3 land(Vec3 g, double radius, int i, int cyc) {
            int sd = seed + cyc * 977 + i * 13;
            double ang = Rnd.f(sd, 1) * Math.PI * 2.0D;
            double rr = Math.sqrt(Rnd.f(sd, 2)) * radius;
            return g.add(Math.cos(ang) * rr, 0.0D, Math.sin(ang) * rr);
        }

        @Override
        public final void render(VfxDraw d, float t, float partial) {
            Vec3 g = origin;
            double radius = Math.max(2.0F, param);
            int count = (int) Math.min(130.0D, 70.0D * Math.max(1.0D, radius * radius / 100.0D));
            double bz = Math.max(1.0D, radius / 11.0D);
            float bf = (float) bz;
            float a = Rnd.ramp(t, 0.0F, 6.0F) * (1.0F - Rnd.ramp(t, duration - 14.0F, duration));
            float size = itemSize() * bf;

            // les objets eux-memes : disques pleins
            d.type(VfxRenderTypes.DISC_DARK);
            for (int i = 0; i < count; i++) {
                float period = 12.0F + 12.0F * Rnd.f(seed, i);
                float tt = t + Rnd.f(seed, i + 200) * period;
                int cyc = (int) (tt / period);
                float ph = (tt - cyc * period) / period;
                Vec3 land = land(g, radius, i, cyc);
                Vec3 pos = land.add(0.0D, 28.0D * bz * (1.0D - ph), 0.0D);
                int sd = seed + cyc * 977 + i * 13;
                int tint = tint(sd);
                float spin = t * 0.25F + i;
                d.glow(pos, size, spin, tint, 0.95F * a);
                d.glow(pos.add(0.0D, size * 0.28D, 0.0D), size * 0.62F, spin, FxUtil.mix(tint, 0xFFFFFF, 0.45F), 0.95F * a);
            }

            d.type(VfxRenderTypes.LINE_ADD);
            d.ring(g.add(0.0D, 0.1D, 0.0D), AXIS_X, AXIS_Z, radius, 0.3D, color, 0.6F * a, 72);
            for (int k = 0; k < 10; k++) {
                double a0 = t * 0.06D + k * (Math.PI / 5.0D);
                d.arc(g.add(0.0D, 0.12D, 0.0D), AXIS_X, AXIS_Z, radius * 0.72D, 0.3D, a0, a0 + 0.45D, 0xFFFFFF, 0.5F * a, 8);
            }
            for (int i = 0; i < count; i++) {
                float period = 12.0F + 12.0F * Rnd.f(seed, i);
                float tt = t + Rnd.f(seed, i + 200) * period;
                int cyc = (int) (tt / period);
                float ph = (tt - cyc * period) / period;
                Vec3 land = land(g, radius, i, cyc);
                Vec3 pos = land.add(0.0D, 28.0D * bz * (1.0D - ph), 0.0D);
                int sd = seed + cyc * 977 + i * 13;
                int tint = tint(sd);
                // traine vers le haut
                d.ribbon(pos, pos.add(0.0D, 4.5D * bz, 0.0D), 0.18F * bf, 0.0F, tint, 0.5F * a, 0.0F);
                // onde de l'impact precedent
                float puffAge = ph * period;
                if (cyc > 0 && puffAge < 7.0F) {
                    Vec3 old = land(g, radius, i, cyc - 1);
                    float f = puffAge / 7.0F;
                    d.ring(old.add(0.0D, 0.1D, 0.0D), AXIS_X, AXIS_Z, (0.3D + 1.8D * f) * bz, 0.25D * (1.0F - f) + 0.05D,
                            tint(seed + (cyc - 1) * 977 + i * 13), 0.8F * (1.0F - f) * a, 16);
                }
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            for (int i = 0; i < count; i++) {
                float period = 12.0F + 12.0F * Rnd.f(seed, i);
                float tt = t + Rnd.f(seed, i + 200) * period;
                int cyc = (int) (tt / period);
                float ph = (tt - cyc * period) / period;
                if (cyc > 0 && ph * period < 4.0F) {
                    Vec3 old = land(g, radius, i, cyc - 1);
                    float f = ph * period / 4.0F;
                    d.glow(old.add(0.0D, 0.4D, 0.0D), 2.6F * bf * (1.0F - f), tint(seed + (cyc - 1) * 977 + i * 13), 0.75F * a);
                }
            }
            d.glow(g.add(0.0D, 1.0D, 0.0D), (float) radius * 2.2F, color, 0.06F * a);

            // eclaboussures
            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 40; i++) {
                float ph = fract(t * 0.05F + Rnd.f(seed, 400 + i));
                double ang = Rnd.f(seed, 420 + i) * Math.PI * 2.0D;
                double rr = Math.sqrt(Rnd.f(seed, 440 + i)) * radius;
                Vec3 p = g.add(Math.cos(ang) * rr, 0.2D + ph * 2.5D, Math.sin(ang) * rr);
                d.glow(p, 0.45F * (1.0F - ph), t * 0.2F + i, tint(seed + i * 31), (1.0F - ph) * 0.7F * a);
            }
            extra(d, t, a);
        }

        @Override
        public float shake(Vec3 cam, float t) {
            return 0.08F * Rnd.ramp(t, 0.0F, 6.0F) * (1.0F - Rnd.ramp(t, duration - 12.0F, duration)) * falloff(cam, origin, 28.0F);
        }
    }

    // =====================================================================================================
    // Sorciere : pluie de potions
    // =====================================================================================================

    public static final class Potions extends Rain {
        /** Poison, lenteur, faiblesse, dega, wither, levitation, regeneration, vitesse. */
        private static final int[] PALETTE = {0x58E058, 0x7FA0C8, 0xA0A0B0, 0xE04848, 0x8A6AA8, 0xEAF4FF, 0xFF7AD0, 0x4FD0FF};

        public Potions(VfxPacket p) {
            super(p);
        }

        @Override
        protected int tint(int sd) {
            return PALETTE[(Rnd.hash(sd, 7) >>> 4) % PALETTE.length];
        }

        @Override
        protected float itemSize() {
            return 0.9F;
        }
    }

    // =====================================================================================================
    // Poule : pluie d'oeufs, puis oeuf d'or geant
    // =====================================================================================================

    public static final class Eggs extends Rain {
        private static final int[] PALETTE = {0xFFF4D6, 0xF4E4C0, 0xE8C99A, 0xFFFFFF};

        public Eggs(VfxPacket p) {
            super(p);
        }

        @Override
        protected int tint(int sd) {
            return PALETTE[(Rnd.hash(sd, 7) >>> 4) % PALETTE.length];
        }

        @Override
        protected float itemSize() {
            return 1.1F;
        }

        @Override
        protected void extra(VfxDraw d, float t, float a) {
            Vec3 g = origin;
            float fall = t - (FxTiming.EGG_FINALE - 16);
            if (fall < 0.0F) {
                return;
            }
            float landT = fall - 16.0F;
            int gold = 0xFFD54A;
            if (landT < 0.0F) {
                // l'oeuf d'or tombe du ciel
                Vec3 pos = g.add(0.0D, 46.0D * (1.0D - easeIn(fall / 16.0F)) + 1.5D, 0.0D);
                d.type(VfxRenderTypes.DISC_DARK);
                d.glow(pos, 7.0F, t * 0.1F, gold, 1.0F);
                d.glow(pos.add(0.0D, 1.6D, 0.0D), 4.4F, t * 0.1F, 0xFFF0A0, 1.0F);
                d.type(VfxRenderTypes.LINE_ADD);
                d.ribbon(pos, pos.add(0.0D, 14.0D, 0.0D), 3.0F, 0.0F, gold, 0.7F, 0.0F);
                d.type(VfxRenderTypes.GLOW_ADD);
                d.glow(pos, 14.0F, gold, 0.5F);
                return;
            }
            // impact : onde doree, colonne, flash
            float f = 1.0F - Rnd.ramp(landT, 0.0F, 16.0F);
            d.type(VfxRenderTypes.LINE_ADD);
            for (int k = 0; k < 3; k++) {
                float tk = landT - k * 3.0F;
                if (tk < 0.0F) {
                    continue;
                }
                d.ring(g.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 15.0D * easeOut(tk / 14.0F),
                        2.0D * (1.0F - tk / 26.0F) + 0.3D, k == 0 ? 0xFFFFFF : gold, (1.0F - Rnd.ramp(tk, 4.0F, 26.0F)) * 0.9F, 96);
            }
            d.pillar(g, 26.0D * easeOut(landT / 10.0F), 6.0F * (1.0F - Rnd.ramp(landT, 0.0F, 26.0F)) + 0.5F, gold,
                    0.8F * (1.0F - Rnd.ramp(landT, 6.0F, 28.0F)), 0.1F);
            d.type(VfxRenderTypes.GLOW_ADD);
            d.glow(g.add(0.0D, 1.5D, 0.0D), 22.0F * f + 2.0F, gold, 0.9F * f);
            d.glow(g.add(0.0D, 1.5D, 0.0D), 10.0F * f, 0xFFFFFF, f);
            d.type(VfxRenderTypes.STAR_ADD);
            float ts = landT / 22.0F;
            for (int i = 0; i < 60; i++) {
                float life = 0.4F + 0.6F * Rnd.f(seed, 900 + i);
                if (ts > life) {
                    continue;
                }
                Vec3 dv = sphere(seed, 950 + i);
                dv = new Vec3(dv.x, Math.abs(dv.y) + 0.2D, dv.z).normalize();
                double speed = 6.0D + Rnd.f(seed, i + 1000) * 14.0D;
                Vec3 sp = g.add(0.0D, 1.5D, 0.0D).add(dv.scale(speed * ts)).add(0.0D, -8.0D * ts * ts, 0.0D);
                d.glow(sp, 0.8F * (1.0F - ts / life), t * 0.25F + i, i % 3 == 0 ? 0xFFFFFF : gold, 1.0F - ts / life);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float landT = t - FxTiming.EGG_FINALE;
            float base = super.shake(cam, t);
            if (landT < 0.0F) {
                return base;
            }
            return base + 1.1F * (1.0F - Rnd.ramp(landT, 0.0F, 26.0F)) * falloff(cam, origin, 70.0F);
        }

        @Override
        public float flash(Vec3 cam, float t) {
            float landT = t - FxTiming.EGG_FINALE;
            return landT < 0.0F ? 0.0F : 0.7F * (1.0F - Rnd.ramp(landT, 0.0F, 8.0F)) * falloff(cam, origin, 50.0F);
        }

        @Override
        public int flashColor() {
            return 0xFFF0B0;
        }
    }

    private FxRain() {}
}
