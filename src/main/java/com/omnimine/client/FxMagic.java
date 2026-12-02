package com.omnimine.client;

import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import com.omnimine.util.Scatter;
import net.minecraft.world.phys.Vec3;

/**
 * Pouvoirs magiques (v6) : rayon sonique du Warden, missiles du Shulker, crocs de l'Evocateur, arc-en-ciel du
 * Mouton. Chaque effet est dessine en fonction de son age et des constantes de FxTiming : le serveur declenche ses
 * explosions aux ticks et aux points que le dessin montre.
 */
public final class FxMagic {

    // =====================================================================================================
    // Warden : rayon sonique (charge, puis tir)
    // =====================================================================================================

    public static final class SonicBeam extends Fx {
        public SonicBeam(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 axis = target.subtract(origin);
            double len = axis.length();
            if (len < 1.0D) {
                return;
            }
            Vec3 dir = axis.scale(1.0D / len);
            Vec3[] bs = FxUtil.basis(dir);
            double rad = Math.max(1.0D, param);
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.6F);
            float charge = FxTiming.SONIC_CHARGE;

            if (t < charge) {
                // la charge : des anneaux d'air convergent vers la poitrine, une orbe grossit
                float f = t / charge;
                d.type(VfxRenderTypes.LINE_ADD);
                for (int k = 0; k < 5; k++) {
                    float ph = fract(t * 0.06F + k * 0.2F);
                    double rr = 0.5D + (1.0D - ph) * (rad * 2.6D + 3.0D);
                    Vec3 c = origin.add(dir.scale(1.0D + 3.2D * (1.0D - ph)));
                    d.ring(c, bs[0], bs[1], rr, 0.25D + 0.15D * rad * ph, color, f * ph * 0.9F, 40);
                }
                for (int i = 0; i < 14; i++) {
                    double ang = Rnd.f(seed, i) * Math.PI * 2.0D;
                    float ph = fract(t * 0.05F + Rnd.f(seed, 30 + i));
                    double rr = (1.0D - ph) * (rad * 2.4D + 3.0D);
                    Vec3 off = bs[0].scale(Math.cos(ang) * rr).add(bs[1].scale(Math.sin(ang) * rr));
                    Vec3 a = origin.add(dir.scale(4.0D * (1.0D - ph) + 0.6D)).add(off);
                    Vec3 b = origin.add(dir.scale(4.0D * (1.0D - ph) + 2.0D)).add(off.scale(1.3D));
                    d.ribbon(a, b, 0.25F, 0.0F, i % 2 == 0 ? pale : color, f * 0.8F, 0.0F);
                }
                d.type(VfxRenderTypes.GLOW_ADD);
                d.glow(origin, 1.2F + 5.0F * f * f, color, 0.8F * f);
                d.glow(origin, 0.5F + 2.2F * f, 0xFFFFFF, f);
                return;
            }

            float bt = t - charge;
            double reach = Math.min(len, FxTiming.SONIC_SPEED * (bt + 1.0F));
            float a = 1.0F - Rnd.ramp(bt, 10.0F, Math.max(12.0F, duration - charge));
            Vec3 end = origin.add(dir.scale(reach));
            float w = (float) rad * 2.2F * (1.0F - 0.55F * Rnd.ramp(bt, 3.0F, 20.0F));

            d.type(VfxRenderTypes.GLOW_DARK);
            // poussiere soulevee le long du faisceau
            for (int i = 0; i < 16; i++) {
                double s = reach * (0.05D + 0.95D * Rnd.f(seed, 200 + i));
                Vec3 sp = origin.add(dir.scale(s)).add(bs[0].scale(Rnd.s(seed, 220 + i) * rad * 1.6D))
                        .add(bs[1].scale(Rnd.s(seed, 240 + i) * rad * 1.6D));
                d.glow(sp, (2.0F + 2.0F * Rnd.f(seed, 260 + i)) * (float) rad, 0x182024, 0.35F * a);
            }

            d.type(VfxRenderTypes.LINE_ADD);
            d.ribbon(origin, end, w, w, color, 0.75F * a, 0.75F * a);
            d.ribbon(origin, end, w * 0.55F, w * 0.55F, pale, 0.9F * a, 0.9F * a);
            d.ribbon(origin, end, w * 0.22F, w * 0.22F, 0xFFFFFF, a, a);
            // ondes de choc : des anneaux filent le long du rayon
            int rings = (int) (len / 6.0D) + 1;
            for (int k = 0; k < rings; k++) {
                double s = (k * 6.0D + bt * 5.0D) % (rings * 6.0D);
                if (s > reach || s < 1.0D) {
                    continue;
                }
                double rr = rad * 1.1D + rad * 0.9D * (s / len);
                d.ring(origin.add(dir.scale(s)), bs[0], bs[1], rr, 0.5D + 0.3D * rad, k % 2 == 0 ? color : pale,
                        0.8F * a, 40);
            }

            // impact au bout du rayon
            float hit = bt - (float) (len / FxTiming.SONIC_SPEED);
            if (hit >= 0.0F) {
                double r = 1.0D + (4.0D + 3.0D * rad) * easeOut(hit / 12.0F);
                float ha = (1.0F - Rnd.ramp(hit, 2.0F, 22.0F)) * 0.9F;
                d.ring(target, AXIS_X, AXIS_Z, r, 0.8D, color, ha, 56);
                d.ring(target, AXIS_X, AXIS_Y, r, 0.8D, color, ha * 0.8F, 56);
                d.ring(target, AXIS_Y, AXIS_Z, r, 0.8D, color, ha * 0.8F, 56);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            float mf = 1.0F - Rnd.ramp(bt, 0.0F, 14.0F);
            d.glow(origin, (float) rad * 5.0F * mf + 1.0F, color, 0.8F * mf);
            d.glow(origin, (float) rad * 2.0F * mf + 0.5F, 0xFFFFFF, mf);
            d.glow(end, (float) rad * 3.0F + 1.0F, pale, 0.9F * a);
            d.glow(end, (float) rad * 1.4F, 0xFFFFFF, a);
            if (hit >= 0.0F) {
                float hf = 1.0F - Rnd.ramp(hit, 0.0F, 16.0F);
                d.glow(target, (float) rad * 9.0F * hf + 1.0F, color, 0.9F * hf);
                d.glow(target, (float) rad * 4.0F * hf, 0xFFFFFF, hf);
            }

            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 24; i++) {
                float ph = fract(bt * 0.07F + Rnd.f(seed, 300 + i));
                double s = reach * Rnd.f(seed, 330 + i);
                Vec3 sp = origin.add(dir.scale(s)).add(bs[0].scale(Rnd.s(seed, 360 + i) * rad * (1.0D + ph)))
                        .add(bs[1].scale(Rnd.s(seed, 390 + i) * rad * (1.0D + ph)));
                d.glow(sp, 0.7F * (1.0F - ph), t * 0.3F + i, i % 3 == 0 ? 0xFFFFFF : color, (1.0F - ph) * a);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float charge = FxTiming.SONIC_CHARGE;
            if (t < charge) {
                return 0.12F * Rnd.ramp(t, 0.0F, charge) * falloff(cam, origin, 60.0F);
            }
            return 0.9F * (1.0F - Rnd.ramp(t - charge, 0.0F, 30.0F)) * falloff(cam, origin, 90.0F);
        }

        @Override
        public float flash(Vec3 cam, float t) {
            float bt = t - FxTiming.SONIC_CHARGE;
            return bt < 0.0F ? 0.0F : 0.5F * (1.0F - Rnd.ramp(bt, 0.0F, 8.0F)) * falloff(cam, origin, 40.0F);
        }

        @Override
        public int flashColor() {
            return 0xB8FFF4;
        }
    }

    // =====================================================================================================
    // Shulker : seize missiles qui retombent sur la zone
    // =====================================================================================================

    public static final class Missiles extends Fx {
        public Missiles(VfxPacket p) {
            super(p);
        }

        /** Point d'impact du missile i (le meme que celui du serveur). */
        private Vec3 impact(int i) {
            double[] o = Scatter.disc(seed, i, Math.max(1.0D, param));
            return target.add(o[0], 0.0D, o[1]);
        }

        /** Position du missile i a la fraction s (0..1) de son vol : une courbe qui monte puis plonge. */
        private Vec3 path(int i, double s) {
            Vec3 a = origin;
            Vec3 b = impact(i);
            double dist = a.distanceTo(b);
            Vec3 ctrl = a.add(b).scale(0.5D).add(Rnd.s(seed, 100 + i) * 7.0D, 9.0D + dist * 0.3D + Rnd.f(seed, 130 + i) * 6.0D,
                    Rnd.s(seed, 160 + i) * 7.0D);
            double u = 1.0D - s;
            return a.scale(u * u).add(ctrl.scale(2.0D * u * s)).add(b.scale(s * s));
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            int flight = FxTiming.MISSILE_FLIGHT;
            for (int pass = 0; pass < 3; pass++) {
                switch (pass) {
                    case 0 -> d.type(VfxRenderTypes.LINE_ADD);
                    case 1 -> d.type(VfxRenderTypes.GLOW_ADD);
                    default -> d.type(VfxRenderTypes.STAR_ADD);
                }
                for (int i = 0; i < FxTiming.MISSILES; i++) {
                    float ti = t - i * FxTiming.MISSILE_STEP;
                    if (ti < 0.0F) {
                        continue;
                    }
                    if (ti < flight) {
                        double s = ti / flight;
                        Vec3 head = path(i, s);
                        if (pass == 0) {
                            Vec3 prev = head;
                            for (int k = 1; k <= 9; k++) {
                                Vec3 q = path(i, Math.max(0.0D, s - k * 0.035D));
                                float fa = 1.0F - k / 10.0F;
                                d.ribbon(q, prev, 0.9F * fa, 0.9F * (1.0F - (k - 1) / 10.0F), color, 0.7F * fa, 0.7F * (1.0F - (k - 1) / 10.0F));
                                prev = q;
                            }
                        } else if (pass == 1) {
                            d.glow(head, 2.6F, color, 0.9F);
                            d.glow(head, 1.2F, 0xFFFFFF, 1.0F);
                        } else {
                            for (int k = 0; k < 3; k++) {
                                float ph = fract(t * 0.2F + k * 0.33F + i * 0.17F);
                                Vec3 sp = path(i, Math.max(0.0D, s - ph * 0.08D)).add(sphere(seed, i * 3 + k).scale(0.5D));
                                d.glow(sp, 0.5F * (1.0F - ph), t * 0.3F + i, 0xFFFFFF, 1.0F - ph);
                            }
                        }
                        continue;
                    }
                    float hit = ti - flight;
                    if (hit > 18.0F) {
                        continue;
                    }
                    Vec3 g = impact(i);
                    float f = 1.0F - Rnd.ramp(hit, 0.0F, 16.0F);
                    if (pass == 0) {
                        d.ring(g.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 0.8D + 6.0D * easeOut(hit / 10.0F), 0.9D * f + 0.1D,
                                color, 0.9F * f, 40);
                        d.pillar(g, 14.0D * easeOut(hit / 6.0F), 2.2F * f + 0.3F, color, 0.8F * f, 0.0F);
                    } else if (pass == 1) {
                        d.glow(g.add(0.0D, 1.0D, 0.0D), 9.0F * f + 1.0F, color, 0.8F * f);
                        d.glow(g.add(0.0D, 1.0D, 0.0D), 4.0F * f, 0xFFFFFF, f);
                    } else {
                        for (int k = 0; k < 8; k++) {
                            Vec3 dv = sphere(seed, i * 8 + k);
                            dv = new Vec3(dv.x, Math.abs(dv.y) + 0.3D, dv.z).normalize();
                            double sp = (3.0D + 6.0D * Rnd.f(seed, 500 + i * 8 + k)) * (hit / 18.0D);
                            d.glow(g.add(0.0D, 1.0D, 0.0D).add(dv.scale(sp)).add(0.0D, -3.0D * (hit / 18.0D) * (hit / 18.0D), 0.0D),
                                    0.6F * f, t * 0.2F + k, k % 2 == 0 ? 0xFFFFFF : color, f);
                        }
                    }
                }
            }
            // lueur au depart
            float lf = 1.0F - Rnd.ramp(t, 0.0F, FxTiming.MISSILES * FxTiming.MISSILE_STEP);
            d.type(VfxRenderTypes.GLOW_ADD);
            d.glow(origin, 3.0F * lf + 0.5F, color, 0.7F * lf);
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float s = 0.0F;
            for (int i = 0; i < FxTiming.MISSILES; i++) {
                float hit = t - i * FxTiming.MISSILE_STEP - FxTiming.MISSILE_FLIGHT;
                if (hit >= 0.0F && hit < 8.0F) {
                    s += 0.1F * (1.0F - hit / 8.0F) * falloff(cam, impact(i), 50.0F);
                }
            }
            return Math.min(0.7F, s);
        }
    }

    // =====================================================================================================
    // Evocateur : cercle magique puis crocs qui jaillissent en etoile (deux passes)
    // =====================================================================================================

    public static final class FangsRing extends Fx {
        public FangsRing(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 g = origin;
            double base = param;
            float life = 1.0F - Rnd.ramp(t, duration - 16.0F, duration);
            float cast = Rnd.ramp(t, 0.0F, 8.0F);
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.6F);
            int steps = FxTiming.FANG_STEPS;

            // tranchees creusees par les crocs
            d.type(VfxRenderTypes.LINE_DARK);
            for (int pass = 0; pass < FxTiming.FANG_PASSES; pass++) {
                for (int k = 0; k < FxTiming.FANG_RAYS; k++) {
                    double ang = FxTiming.fangAngle(base, pass, k);
                    double fx = Math.cos(ang);
                    double fz = Math.sin(ang);
                    int reached = Math.min(steps - 1, (int) (t - FxTiming.fangTick(pass, 0)));
                    if (reached < 0) {
                        continue;
                    }
                    Vec3 a = g.add(fx * FxTiming.FANG_START, 0.1D, fz * FxTiming.FANG_START);
                    Vec3 b = g.add(fx * FxTiming.fangDistance(reached), 0.1D, fz * FxTiming.fangDistance(reached));
                    d.ribbon(a, b, 2.6F, 2.6F, 0x14140A, 0.5F * life, 0.5F * life);
                }
            }

            d.type(VfxRenderTypes.LINE_ADD);
            // cercle magique : deux anneaux, un octogramme, des arcs qui tournent
            d.ring(g.add(0.0D, 0.12D, 0.0D), AXIS_X, AXIS_Z, 3.4D * cast, 0.35D, color, 0.9F * cast * life, 64);
            d.ring(g.add(0.0D, 0.12D, 0.0D), AXIS_X, AXIS_Z, 5.2D * cast, 0.25D, pale, 0.9F * cast * life, 64);
            for (int k = 0; k < 8; k++) {
                double a0 = base + k * Math.PI * 2.0D / 8.0D;
                double a1 = base + (k + 3) * Math.PI * 2.0D / 8.0D;
                Vec3 p0 = g.add(Math.cos(a0) * 5.2D * cast, 0.14D, Math.sin(a0) * 5.2D * cast);
                Vec3 p1 = g.add(Math.cos(a1) * 5.2D * cast, 0.14D, Math.sin(a1) * 5.2D * cast);
                d.ribbon(p0, p1, 0.22F, 0.22F, color, 0.8F * cast * life, 0.8F * cast * life);
            }
            for (int k = 0; k < 6; k++) {
                double a0 = t * 0.08D + k * Math.PI / 3.0D;
                d.arc(g.add(0.0D, 0.13D, 0.0D), AXIS_X, AXIS_Z, 4.3D * cast, 0.3D, a0, a0 + 0.55D, 0xFFFFFF, 0.8F * cast * life, 10);
            }

            // les crocs : deux dents inclinees en V, qui montent puis se referment
            for (int pass = 0; pass < FxTiming.FANG_PASSES; pass++) {
                for (int k = 0; k < FxTiming.FANG_RAYS; k++) {
                    double ang = FxTiming.fangAngle(base, pass, k);
                    double fx = Math.cos(ang);
                    double fz = Math.sin(ang);
                    Vec3 side = new Vec3(-fz, 0.0D, fx);
                    for (int s = 0; s < steps; s++) {
                        float ts = t - FxTiming.fangTick(pass, s);
                        if (ts < 0.0F || ts > 18.0F) {
                            continue;
                        }
                        float rise = easeOut(ts / 4.0F);
                        float shut = 1.0F - Rnd.ramp(ts, 12.0F, 18.0F);
                        double h = 2.6D * rise * (0.4D + 0.6D * shut);
                        float al = shut * life;
                        Vec3 b = g.add(fx * FxTiming.fangDistance(s), 0.05D, fz * FxTiming.fangDistance(s));
                        double open = 0.75D * (1.0D - 0.65D * Rnd.ramp(ts, 4.0F, 12.0F));
                        d.ribbon(b.add(side.scale(open)), b.add(side.scale(0.12D)).add(0.0D, h, 0.0D), 0.5F, 0.0F, 0xF2F0C8, al, al);
                        d.ribbon(b.subtract(side.scale(open)), b.subtract(side.scale(0.12D)).add(0.0D, h, 0.0D), 0.5F, 0.0F, 0xF2F0C8, al, al);
                    }
                }
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            float f0 = 1.0F - Rnd.ramp(t, 0.0F, 24.0F);
            d.glow(g.add(0.0D, 0.8D, 0.0D), 9.0F * f0 + 1.0F, color, 0.5F * f0 * life);
            for (int pass = 0; pass < FxTiming.FANG_PASSES; pass++) {
                for (int k = 0; k < FxTiming.FANG_RAYS; k++) {
                    double ang = FxTiming.fangAngle(base, pass, k);
                    for (int s = 0; s < steps; s++) {
                        float ts = t - FxTiming.fangTick(pass, s);
                        if (ts < 0.0F || ts > 8.0F) {
                            continue;
                        }
                        float f = 1.0F - ts / 8.0F;
                        d.glow(g.add(Math.cos(ang) * FxTiming.fangDistance(s), 0.3D, Math.sin(ang) * FxTiming.fangDistance(s)),
                                2.6F * f, color, 0.7F * f * life);
                    }
                }
            }

            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 30; i++) {
                float ph = fract(t * 0.04F + Rnd.f(seed, i));
                double ang = Rnd.f(seed, 40 + i) * Math.PI * 2.0D;
                double rr = 2.0D + 20.0D * Rnd.f(seed, 80 + i);
                d.glow(g.add(Math.cos(ang) * rr, 0.3D + ph * 3.0D, Math.sin(ang) * rr), 0.5F * (1.0F - ph), t * 0.2F + i,
                        i % 2 == 0 ? 0xFFFFFF : color, (1.0F - ph) * 0.8F * life * cast);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            return 0.25F * Rnd.ramp(t, 0.0F, 6.0F) * (1.0F - Rnd.ramp(t, 24.0F, duration)) * falloff(cam, origin, 50.0F);
        }
    }

    // =====================================================================================================
    // Mouton : arc-en-ciel, sept impacts colores, grand final
    // =====================================================================================================

    public static final class Rainbow extends Fx {
        public Rainbow(VfxPacket p) {
            super(p);
        }

        private Vec3 point(int i) {
            return FxUtil.lerp(origin, target, FxTiming.rainbowFrac(i));
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            double dist = Math.max(10.0D, Math.sqrt((target.x - origin.x) * (target.x - origin.x)
                    + (target.z - origin.z) * (target.z - origin.z)));
            double height = 0.32D * dist + 6.0D;
            float grow = easeOut(Rnd.ramp(t, 0.0F, 14.0F));
            float fade = 1.0F - Rnd.ramp(t, duration - 22.0F, duration);
            int bands = FxTiming.RAINBOW.length;

            d.type(VfxRenderTypes.LINE_ADD);
            // l'arche : sept bandes imbriquees
            int segs = 32;
            for (int k = 0; k < bands; k++) {
                double h = height + 1.3D * k;
                Vec3 prev = null;
                for (int j = 0; j <= segs; j++) {
                    double u = (double) j / segs;
                    if (u > grow) {
                        break;
                    }
                    Vec3 q = FxUtil.lerp(origin, target, u).add(0.0D, h * Math.sin(Math.PI * u), 0.0D);
                    if (prev != null) {
                        d.ribbon(prev, q, 1.5F, 1.5F, FxTiming.RAINBOW[k], 0.85F * fade, 0.85F * fade);
                    }
                    prev = q;
                }
            }

            // les sept impacts
            for (int i = 0; i < FxTiming.RAINBOW_POINTS; i++) {
                int ti = FxTiming.RAINBOW_START + i * FxTiming.RAINBOW_STEP;
                int col = FxTiming.RAINBOW[i];
                Vec3 q = point(i);
                float drop = t - (ti - 5);
                if (drop >= 0.0F && drop < 5.0F) {
                    // le rayon tombe de l'arche
                    Vec3 top = q.add(0.0D, 45.0D, 0.0D);
                    Vec3 low = q.add(0.0D, 45.0D * (1.0F - drop / 5.0F), 0.0D);
                    d.ribbon(top, low, 2.6F, 2.6F, col, 0.9F, 0.9F);
                    d.ribbon(top, low, 1.0F, 1.0F, 0xFFFFFF, 1.0F, 1.0F);
                }
                float hit = t - ti;
                if (hit >= 0.0F && hit < 22.0F) {
                    float f = 1.0F - Rnd.ramp(hit, 0.0F, 20.0F);
                    d.ring(q.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 8.0D * easeOut(hit / 12.0F), 1.1D * f + 0.1D, col,
                            0.9F * f, 56);
                    d.pillar(q, 34.0D * easeOut(hit / 6.0F), 3.2F * f + 0.4F, col, 0.8F * f, 0.05F);
                    d.pillar(q, 28.0D * easeOut(hit / 6.0F), 1.1F * f, 0xFFFFFF, 0.9F * f, 0.0F);
                }
            }

            // le grand final au bout de l'arche : un anneau par couleur
            float fin = t - FxTiming.RAINBOW_FINALE;
            if (fin >= 0.0F) {
                for (int k = 0; k < bands; k++) {
                    float tk = fin - k * 1.5F;
                    if (tk < 0.0F) {
                        continue;
                    }
                    float f = 1.0F - Rnd.ramp(tk, 0.0F, 26.0F);
                    d.ring(target.add(0.0D, 0.2D, 0.0D), AXIS_X, AXIS_Z, 2.0D + (14.0D + 2.0D * k) * easeOut(tk / 16.0F),
                            1.6D * f + 0.2D, FxTiming.RAINBOW[k], 0.9F * f, 96);
                }
                float pf = 1.0F - Rnd.ramp(fin, 0.0F, 30.0F);
                d.pillar(target, 40.0D * easeOut(fin / 8.0F), 7.0F * pf + 0.6F, 0xFFFFFF, 0.8F * pf, 0.1F);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            for (int i = 0; i < FxTiming.RAINBOW_POINTS; i++) {
                float hit = t - (FxTiming.RAINBOW_START + i * FxTiming.RAINBOW_STEP);
                if (hit >= 0.0F && hit < 14.0F) {
                    float f = 1.0F - hit / 14.0F;
                    d.glow(point(i).add(0.0D, 1.0D, 0.0D), 12.0F * f + 1.0F, FxTiming.RAINBOW[i], 0.85F * f);
                    d.glow(point(i).add(0.0D, 1.0D, 0.0D), 5.0F * f, 0xFFFFFF, f);
                }
            }
            if (fin >= 0.0F) {
                float f = 1.0F - Rnd.ramp(fin, 0.0F, 22.0F);
                d.glow(target.add(0.0D, 2.0D, 0.0D), 30.0F * f + 2.0F, 0xFFFFFF, 0.9F * f);
                for (int k = 0; k < bands; k++) {
                    d.glow(target.add(0.0D, 2.0D, 0.0D), (26.0F - 2.5F * k) * f, FxTiming.RAINBOW[k], 0.35F * f);
                }
            }

            // etincelles de toutes les couleurs
            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 60; i++) {
                float ph = fract(t * 0.03F + Rnd.f(seed, i));
                double u = Rnd.f(seed, 100 + i) * grow;
                Vec3 q = FxUtil.lerp(origin, target, u).add(0.0D, (height + 1.3D * (i % bands)) * Math.sin(Math.PI * u), 0.0D);
                d.glow(q.add(0.0D, -ph * 4.0D, 0.0D), 0.7F * (1.0F - ph), t * 0.2F + i, FxTiming.RAINBOW[i % bands],
                        (1.0F - ph) * fade);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float s = 0.0F;
            for (int i = 0; i < FxTiming.RAINBOW_POINTS; i++) {
                float hit = t - (FxTiming.RAINBOW_START + i * FxTiming.RAINBOW_STEP);
                if (hit >= 0.0F && hit < 8.0F) {
                    s += 0.12F * (1.0F - hit / 8.0F) * falloff(cam, point(i), 60.0F);
                }
            }
            float fin = t - FxTiming.RAINBOW_FINALE;
            if (fin >= 0.0F) {
                s += 1.0F * (1.0F - Rnd.ramp(fin, 0.0F, 26.0F)) * falloff(cam, target, 80.0F);
            }
            return Math.min(1.2F, s);
        }

        @Override
        public float flash(Vec3 cam, float t) {
            float fin = t - FxTiming.RAINBOW_FINALE;
            return fin < 0.0F ? 0.0F : 0.6F * (1.0F - Rnd.ramp(fin, 0.0F, 8.0F)) * falloff(cam, target, 60.0F);
        }
    }

    private FxMagic() {}
}
