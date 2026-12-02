package com.omnimine.client;

import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import net.minecraft.world.phys.Vec3;

/**
 * Pouvoirs du feu et des explosions (v6) : boule de feu (ghast et cranes du wither), tempete de flammes (blaze) et
 * souffle d'impact generique (vaches, loups...).
 */
public final class FxFire {

    /** Colonne de flammes : trois couches (rouge, orange, jaune) qui vacillent. `flick` est entre 0 et 1. */
    static void flameColumn(VfxDraw d, Vec3 base, double height, float width, float alpha, float flick) {
        if (alpha <= 0.003F || height <= 0.05D) {
            return;
        }
        d.pillar(base, height, width * (0.9F + 0.2F * flick), 0xFF3A10, 0.85F * alpha, 0.0F);
        d.pillar(base, height * 0.82D, width * 0.62F, 0xFF9A20, 0.95F * alpha, 0.0F);
        d.pillar(base, height * 0.55D, width * 0.3F, 0xFFE878, alpha, 0.0F);
    }

    // =====================================================================================================
    // Ghast / crane du wither : projectile de feu puis explosion
    // =====================================================================================================

    public static final class Fireball extends Fx {
        public Fireball(VfxPacket p) {
            super(p);
        }

        private float flightTicks() {
            return FxTiming.flight(target.subtract(origin).length());
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 axis = target.subtract(origin);
            double len = axis.length();
            if (len < 0.5D) {
                return;
            }
            Vec3 dir = axis.scale(1.0D / len);
            Vec3[] bs = FxUtil.basis(dir);
            float size = Math.max(0.3F, param);
            float flight = flightTicks();
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.6F);

            if (t < flight) {
                double dist = len * (t / flight);
                Vec3 pos = origin.add(dir.scale(dist));
                float a = Rnd.ramp(t, 0.0F, 2.0F);
                float pulse = 0.85F + 0.15F * (float) Math.sin(t * 1.3F);

                // fumee sombre derriere
                d.type(VfxRenderTypes.GLOW_DARK);
                for (int k = 1; k <= 14; k++) {
                    double back = k * 0.9D * size;
                    if (back > dist + 1.0D) {
                        break;
                    }
                    Vec3 sp = pos.subtract(dir.scale(back))
                            .add(bs[0].scale(Rnd.s(seed, k) * 0.35D * size))
                            .add(bs[1].scale(Rnd.s(seed, 20 + k) * 0.35D * size));
                    d.glow(sp, (1.6F + 0.2F * k) * size, 0x1C1410, 0.35F * (1.0F - k / 15.0F) * a);
                }

                d.type(VfxRenderTypes.LINE_ADD);
                d.ribbon(pos.subtract(dir.scale(Math.min(dist, 9.0D * size))), pos, 0.0F, 1.7F * size, color, 0.0F, 0.9F * a);
                d.ribbon(pos.subtract(dir.scale(Math.min(dist, 5.5D * size))), pos, 0.0F, 0.9F * size, pale, 0.0F, a);
                // langues de feu qui tournent autour du projectile
                for (int k = 0; k < 4; k++) {
                    double ph = t * 0.6D + k * Math.PI / 2.0D;
                    double rr = 0.9D * size;
                    Vec3 a0 = pos.add(bs[0].scale(Math.cos(ph) * rr)).add(bs[1].scale(Math.sin(ph) * rr));
                    Vec3 a1 = pos.subtract(dir.scale(3.0D * size)).add(bs[0].scale(Math.cos(ph - 1.1D) * rr * 1.4D))
                            .add(bs[1].scale(Math.sin(ph - 1.1D) * rr * 1.4D));
                    d.ribbon(a0, a1, 0.4F * size, 0.0F, color, 0.9F * a, 0.0F);
                }

                d.type(VfxRenderTypes.GLOW_ADD);
                d.glow(pos, 3.4F * size * pulse, color, 0.9F * a);
                d.glow(pos, 1.7F * size, pale, a);
                d.glow(pos, 0.8F * size, 0xFFFFFF, a);

                d.type(VfxRenderTypes.STAR_ADD);
                for (int i = 0; i < 12; i++) {
                    float ph = fract(t * 0.12F + Rnd.f(seed, i));
                    Vec3 sp = pos.subtract(dir.scale((0.5D + 5.0D * ph) * size))
                            .add(sphere(seed, i).scale(0.5D * size * (1.0F + 2.0F * ph)));
                    d.glow(sp, 0.5F * size * (1.0F - ph), t * 0.3F + i, i % 2 == 0 ? 0xFFFFFF : color, (1.0F - ph) * a);
                }
                return;
            }

            // ---- explosion
            float boom = t - flight;
            float k = Math.max(1.0F, size);
            double kd = k;
            Vec3 g = target;
            Vec3 c = g.add(0.0D, 0.8D * kd, 0.0D);
            float fadeAll = 1.0F - Rnd.ramp(boom, 18.0F, Math.max(20.0F, duration - flight));

            d.type(VfxRenderTypes.GLOW_DARK);
            for (int i = 0; i < 14; i++) {
                float tsm = boom - Rnd.f(seed, 800 + i) * 4.0F;
                if (tsm < 0.0F || tsm > 40.0F) {
                    continue;
                }
                double ang = Rnd.f(seed, 820 + i) * Math.PI * 2.0D;
                double rr = (1.0D + 5.0D * Rnd.f(seed, 840 + i)) * kd * easeOut(tsm / 16.0F);
                Vec3 sp = c.add(Math.cos(ang) * rr, 0.3D + tsm * 0.18D * (0.5D + Rnd.f(seed, 860 + i)) * kd, Math.sin(ang) * rr);
                d.glow(sp, (3.5F + 5.0F * (tsm / 40.0F)) * k, 0x201810, 0.5F * (1.0F - tsm / 40.0F) * fadeAll);
            }

            d.type(VfxRenderTypes.LINE_ADD);
            // sphere de choc : trois anneaux orthogonaux
            double r = (1.0D + 9.0D * kd) * easeOut(boom / 12.0F);
            double w = kd * (1.0F - boom / 22.0F) + 0.2D;
            float sa = (1.0F - Rnd.ramp(boom, 3.0F, 22.0F)) * 0.9F;
            d.ring(c, AXIS_X, AXIS_Z, r, w, color, sa, 72);
            d.ring(c, AXIS_X, AXIS_Y, r, w, color, sa * 0.8F, 72);
            d.ring(c, AXIS_Y, AXIS_Z, r, w, color, sa * 0.8F, 72);
            d.ring(c, d.left, d.up, r * 0.92D, w * 0.5D, 0xFFFFFF, sa, 72);
            // onde au sol
            for (int j = 0; j < 2; j++) {
                float tk = boom - j * 3.0F;
                if (tk < 0.0F) {
                    continue;
                }
                d.ring(g.add(0, 0.15D, 0), AXIS_X, AXIS_Z, 1.0D + 12.0D * kd * easeOut(tk / 14.0F),
                        2.0D * kd * (1.0F - tk / 24.0F) + 0.3D, j == 0 ? pale : color,
                        (1.0F - Rnd.ramp(tk, 4.0F, 24.0F)) * 0.9F, 96);
            }
            // colonne de feu
            float cw = 5.0F * k * (1.0F - Rnd.ramp(boom, 0.0F, 28.0F)) + 0.5F;
            d.pillar(g, 26.0D * kd * easeOut(boom / 10.0F), cw, color, 0.7F * (1.0F - Rnd.ramp(boom, 8.0F, 30.0F)), 0.15F);
            d.pillar(g, 21.0D * kd * easeOut(boom / 10.0F), cw * 0.4F, 0xFFFFFF, 0.9F * (1.0F - Rnd.ramp(boom, 6.0F, 24.0F)), 0.1F);
            // rayons
            for (int i = 0; i < 16; i++) {
                Vec3 dv = sphere(seed, 700 + i);
                double l = (4.0D + 8.0D * Rnd.f(seed, 720 + i)) * kd * easeOut(boom / 6.0F);
                d.ribbon(c, c.add(dv.scale(l)), 0.45F * k, 0.0F, i % 2 == 0 ? 0xFFFFFF : color,
                        0.9F * (1.0F - Rnd.ramp(boom, 0.0F, 10.0F)), 0.0F);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            float f = 1.0F - Rnd.ramp(boom, 0.0F, 18.0F);
            d.glow(c, 18.0F * k * f + 2.0F, color, 0.9F * (1.0F - Rnd.ramp(boom, 2.0F, 26.0F)));
            d.glow(c, 9.0F * k * (1.0F - Rnd.ramp(boom, 0.0F, 10.0F)), 0xFFFFFF, 1.0F - Rnd.ramp(boom, 0.0F, 10.0F));

            d.type(VfxRenderTypes.STAR_ADD);
            float ts = boom / 22.0F;
            for (int i = 0; i < 70; i++) {
                float life = 0.4F + 0.6F * Rnd.f(seed, 600 + i);
                if (ts > life) {
                    continue;
                }
                Vec3 dv = sphere(seed, i);
                dv = new Vec3(dv.x, Math.abs(dv.y) + 0.2D, dv.z).normalize();
                double speed = (6.0D + Rnd.f(seed, i + 500) * 16.0D) * kd;
                Vec3 sp = c.add(dv.scale(speed * ts)).add(0.0D, -8.0D * ts * ts, 0.0D);
                d.glow(sp, 0.8F * k * (1.0F - ts / life), t * 0.25F + i, i % 3 == 0 ? 0xFFFFFF : color, 1.0F - ts / life);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float boom = t - flightTicks();
            if (boom < 0.0F) {
                return 0.0F;
            }
            return 1.2F * Math.min(2.0F, Math.max(1.0F, param)) * (1.0F - Rnd.ramp(boom, 0.0F, 26.0F))
                    * falloff(cam, target, 80.0F);
        }

        @Override
        public float flash(Vec3 cam, float t) {
            float boom = t - flightTicks();
            return boom < 0.0F ? 0.0F : 0.8F * (1.0F - Rnd.ramp(boom, 0.0F, 8.0F)) * falloff(cam, target, 55.0F);
        }

        @Override
        public int flashColor() {
            return FxUtil.mix(color, 0xFFFFFF, 0.7F);
        }
    }

    // =====================================================================================================
    // Blaze : tempete de flammes
    // =====================================================================================================

    public static final class FireStorm extends Fx {
        /** Duree de vie d'un pilier, en ticks. */
        private static final float LIFE = 44.0F;

        public FireStorm(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 g = origin;
            float fadeAll = 1.0F - Rnd.ramp(t, duration - 16.0F, duration);

            // fumee noire qui monte au-dessus des piliers
            d.type(VfxRenderTypes.GLOW_DARK);
            for (int k = 0; k < FxTiming.STORM_WAVES; k++) {
                float tk = t - k * FxTiming.STORM_STEP;
                if (tk < 0.0F || tk > LIFE + 20.0F) {
                    continue;
                }
                double r = FxTiming.stormRadius(k);
                int n = FxTiming.stormCount(k);
                float smoke = 0.30F * (1.0F - Rnd.ramp(tk, 10.0F, LIFE + 20.0F)) * fadeAll;
                for (int j = 0; j < n; j++) {
                    double ang = FxTiming.stormAngle(seed, k, j, n);
                    Vec3 base = g.add(Math.cos(ang) * r, 0.0D, Math.sin(ang) * r);
                    d.glow(base.add(0.0D, 4.0D + tk * 0.22D, 0.0D), 4.5F + tk * 0.06F, 0x1E1008, smoke);
                }
            }

            d.type(VfxRenderTypes.LINE_ADD);
            for (int k = 0; k < FxTiming.STORM_WAVES; k++) {
                float tk = t - k * FxTiming.STORM_STEP;
                if (tk < 0.0F || tk > LIFE) {
                    continue;
                }
                double r = FxTiming.stormRadius(k);
                int n = FxTiming.stormCount(k);
                // onde de chaleur au sol
                float wave = easeOut(Rnd.ramp(tk, 0.0F, 8.0F));
                float cool = 1.0F - Rnd.ramp(tk, 6.0F, 26.0F);
                d.ring(g.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, r * wave, 1.4D * cool + 0.2D, 0xFF8A20,
                        0.8F * cool * fadeAll, 96);
                float rise = easeOut(Rnd.ramp(tk, 0.0F, 7.0F));
                float fall = 1.0F - Rnd.ramp(tk, LIFE - 18.0F, LIFE);
                for (int j = 0; j < n; j++) {
                    double ang = FxTiming.stormAngle(seed, k, j, n);
                    Vec3 base = g.add(Math.cos(ang) * r, 0.0D, Math.sin(ang) * r);
                    float flick = 0.5F + 0.5F * (float) Math.sin(t * 0.7F + j * 1.9F + k);
                    double h = (6.0D + 5.0D * Rnd.f(seed, 100 + j + k * 50)) * rise;
                    flameColumn(d, base, h, 3.2F, fall * fadeAll, flick);
                }
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            for (int k = 0; k < FxTiming.STORM_WAVES; k++) {
                float tk = t - k * FxTiming.STORM_STEP;
                if (tk < 0.0F || tk > LIFE) {
                    continue;
                }
                double r = FxTiming.stormRadius(k);
                int n = FxTiming.stormCount(k);
                float rise = easeOut(Rnd.ramp(tk, 0.0F, 7.0F));
                float fall = 1.0F - Rnd.ramp(tk, LIFE - 18.0F, LIFE);
                for (int j = 0; j < n; j++) {
                    double ang = FxTiming.stormAngle(seed, k, j, n);
                    Vec3 base = g.add(Math.cos(ang) * r, 0.0D, Math.sin(ang) * r);
                    d.glow(base.add(0.0D, 0.6D, 0.0D), 5.0F * rise * fall, 0xFF6A18, 0.55F * fall * fadeAll);
                    d.glow(base.add(0.0D, 1.2D, 0.0D), 2.2F * rise * fall, 0xFFE070, 0.7F * fall * fadeAll);
                }
            }
            float f0 = 1.0F - Rnd.ramp(t, 0.0F, 12.0F);
            d.glow(g.add(0.0D, 1.0D, 0.0D), 16.0F * f0 + 1.0F, 0xFF7A20, 0.8F * f0);
            d.glow(g.add(0.0D, 1.0D, 0.0D), 7.0F * f0, 0xFFFFFF, f0);

            // braises
            d.type(VfxRenderTypes.STAR_ADD);
            for (int k = 0; k < FxTiming.STORM_WAVES; k++) {
                float tk = t - k * FxTiming.STORM_STEP;
                if (tk < 0.0F || tk > LIFE + 10.0F) {
                    continue;
                }
                double r = FxTiming.stormRadius(k);
                int n = FxTiming.stormCount(k);
                for (int j = 0; j < n; j += 2) {
                    double ang = FxTiming.stormAngle(seed, k, j, n);
                    for (int e = 0; e < 2; e++) {
                        float ph = fract(tk * 0.03F + Rnd.f(seed, 300 + j * 2 + e + k * 100));
                        Vec3 sp = g.add(Math.cos(ang) * r + Rnd.s(seed, 400 + j + e) * 1.4D, 1.0D + ph * 12.0D,
                                Math.sin(ang) * r + Rnd.s(seed, 500 + j + e) * 1.4D);
                        d.glow(sp, 0.55F * (1.0F - ph), t * 0.2F + j, e == 0 ? 0xFFC060 : 0xFFFFFF,
                                (1.0F - ph) * 0.9F * fadeAll);
                    }
                }
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            return 0.6F * Rnd.ramp(t, 0.0F, 10.0F) * (1.0F - Rnd.ramp(t, duration - 30.0F, duration)) * falloff(cam, origin, 60.0F);
        }

        @Override
        public float flash(Vec3 cam, float t) {
            return 0.4F * (1.0F - Rnd.ramp(t, 0.0F, 6.0F)) * falloff(cam, origin, 30.0F);
        }

        @Override
        public int flashColor() {
            return 0xFFC890;
        }
    }

    // =====================================================================================================
    // Souffle d'impact generique
    // =====================================================================================================

    public static final class Burst extends Fx {
        public Burst(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            float r = Math.max(1.0F, param);
            double rd = r;
            Vec3 g = origin;
            Vec3 c = g.add(0.0D, 0.5D + 0.12D * rd, 0.0D);
            float life = Math.max(8.0F, duration);
            float f = 1.0F - Rnd.ramp(t, 0.0F, life * 0.5F);
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.6F);

            d.type(VfxRenderTypes.GLOW_DARK);
            for (int i = 0; i < 8; i++) {
                float ts = t - Rnd.f(seed, 800 + i) * 3.0F;
                if (ts < 0.0F || ts > life) {
                    continue;
                }
                double ang = Rnd.f(seed, 820 + i) * Math.PI * 2.0D;
                double rr = (0.4D + 0.9D * Rnd.f(seed, 840 + i)) * rd * easeOut(ts / 10.0F);
                d.glow(g.add(Math.cos(ang) * rr, 0.3D + ts * 0.1D, Math.sin(ang) * rr), (1.0F + 1.6F * ts / life) * r,
                        0x5A5048, 0.4F * (1.0F - ts / life));
            }

            d.type(VfxRenderTypes.LINE_ADD);
            double w = 0.7D * rd * (1.0F - t / life) + 0.15D;
            float ra = (1.0F - Rnd.ramp(t, 2.0F, life)) * 0.9F;
            double grow = easeOut(t / (life * 0.5F));
            d.ring(g.add(0.0D, 0.12D, 0.0D), AXIS_X, AXIS_Z, rd * 0.3D + rd * 1.1D * grow, w, color, ra, 64);
            d.ring(c, d.left, d.up, rd * 0.3D + rd * 0.8D * grow, w * 0.6D, pale, ra, 56);
            for (int i = 0; i < 10; i++) {
                Vec3 dv = sphere(seed, 700 + i);
                double l = (0.8D + 1.0D * Rnd.f(seed, 720 + i)) * rd * easeOut(t / 7.0F);
                d.ribbon(c, c.add(dv.scale(l)), 0.35F, 0.0F, i % 2 == 0 ? 0xFFFFFF : color,
                        0.9F * (1.0F - Rnd.ramp(t, 0.0F, 10.0F)), 0.0F);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            d.glow(c, (2.0F + 3.0F * r) * f, color, 0.9F * f);
            d.glow(c, (1.0F + 1.4F * r) * f, 0xFFFFFF, f);

            d.type(VfxRenderTypes.STAR_ADD);
            float ts = t / life;
            for (int i = 0; i < 24; i++) {
                float l = 0.4F + 0.6F * Rnd.f(seed, 600 + i);
                if (ts > l) {
                    continue;
                }
                Vec3 dv = sphere(seed, i);
                dv = new Vec3(dv.x, Math.abs(dv.y) + 0.2D, dv.z).normalize();
                double speed = (1.5D + Rnd.f(seed, i + 500) * 3.0D) * rd;
                Vec3 sp = c.add(dv.scale(speed * ts)).add(0.0D, -2.0D * rd * ts * ts, 0.0D);
                d.glow(sp, 0.7F * (1.0F - ts / l), t * 0.25F + i, i % 3 == 0 ? 0xFFFFFF : color, 1.0F - ts / l);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            return 0.45F * Math.min(1.5F, Math.max(1.0F, param) / 4.0F) * (1.0F - Rnd.ramp(t, 0.0F, 14.0F))
                    * falloff(cam, origin, 40.0F);
        }
    }

    private FxFire() {}
}
