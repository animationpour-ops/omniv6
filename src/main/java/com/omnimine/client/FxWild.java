package com.omnimine.client;

import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import com.omnimine.util.Scatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Pouvoirs de la nature et des betes (v6) : vague de gelatine du slime, raid des phantoms, charge du ravageur,
 * raz-de-maree du noye, essaim d'abeilles, blizzard du golem de neige.
 */
public final class FxWild {

    /** Choisit le type de rendu d'une des passes : 0 = ombres, 1 = fumees, 2 = lignes, 3 = halos, 4 = etincelles. */
    private static void pass(VfxDraw d, int pass) {
        switch (pass) {
            case 0 -> d.type(VfxRenderTypes.LINE_DARK);
            case 1 -> d.type(VfxRenderTypes.GLOW_DARK);
            case 2 -> d.type(VfxRenderTypes.LINE_ADD);
            case 3 -> d.type(VfxRenderTypes.GLOW_ADD);
            default -> d.type(VfxRenderTypes.STAR_ADD);
        }
    }

    // =====================================================================================================
    // Slime : vague de gelatine a chaque atterrissage
    // =====================================================================================================

    public static final class SlimeWave extends Fx {
        public SlimeWave(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 g = origin;
            double r = Math.max(2.0F, param);
            float life = Math.max(12.0F, duration);
            float f = 1.0F - Rnd.ramp(t, 0.0F, life);
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.55F);

            d.type(VfxRenderTypes.GLOW_DARK);
            for (int i = 0; i < 10; i++) {
                float ts = t - Rnd.f(seed, 800 + i) * 3.0F;
                if (ts < 0.0F || ts > life) {
                    continue;
                }
                double ang = Rnd.f(seed, 820 + i) * Math.PI * 2.0D;
                double rr = (0.3D + 0.7D * Rnd.f(seed, 840 + i)) * r * easeOut(ts / 10.0F);
                double hh = 0.4D + 1.5D * Math.sin(Math.PI * Math.min(1.0F, ts / 14.0F));
                d.glow(g.add(Math.cos(ang) * rr, hh, Math.sin(ang) * rr), (2.0F + 2.0F * Rnd.f(seed, 860 + i)) * 1.3F,
                        0x1E4A14, 0.35F * (1.0F - ts / life));
            }

            d.type(VfxRenderTypes.LINE_ADD);
            // flaque de gelatine qui s'etale
            float puddle = easeOut(Rnd.ramp(t, 0.0F, 10.0F));
            d.ring(g.add(0.0D, 0.1D, 0.0D), AXIS_X, AXIS_Z, r * 0.5D * puddle, r * puddle, color, 0.22F * f, 72);
            for (int k = 0; k < 3; k++) {
                float tk = t - k * 3.0F;
                if (tk < 0.0F) {
                    continue;
                }
                double rr = r * easeOut(tk / 12.0F);
                float al = 1.0F - Rnd.ramp(tk, 4.0F, 26.0F);
                d.ring(g.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, rr, 2.0D * al + 0.3D, k == 0 ? pale : color, 0.9F * al, 80);
                d.ring(g.add(0.0D, 0.3D, 0.0D), AXIS_X, AXIS_Y, rr * 0.8D, 0.6D * al + 0.1D, color, 0.5F * al, 48);
                d.ring(g.add(0.0D, 0.3D, 0.0D), AXIS_Z, AXIS_Y, rr * 0.8D, 0.6D * al + 0.1D, color, 0.5F * al, 48);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            // des boules de gelee rebondissent
            for (int i = 0; i < 14; i++) {
                float tb = t - Rnd.f(seed, 940 + i) * 4.0F;
                if (tb < 0.0F || tb > 20.0F) {
                    continue;
                }
                double ang = Rnd.f(seed, 900 + i) * Math.PI * 2.0D;
                double rr = r * easeOut(tb / 12.0F) * (0.3D + 0.7D * Rnd.f(seed, 920 + i));
                double hh = 4.5D * Math.sin(Math.PI * tb / 20.0D);
                Vec3 p = g.add(Math.cos(ang) * rr, 0.4D + hh, Math.sin(ang) * rr);
                float fb = 1.0F - tb / 20.0F;
                d.glow(p, 2.2F, color, 0.7F * fb);
                d.glow(p, 1.0F, 0xFFFFFF, 0.8F * fb);
            }
            float fc = 1.0F - Rnd.ramp(t, 0.0F, 14.0F);
            d.glow(g.add(0.0D, 1.0D, 0.0D), (float) r * 1.6F * fc + 1.0F, color, 0.7F * fc);
            d.glow(g.add(0.0D, 1.0D, 0.0D), (float) r * 0.6F * fc, 0xFFFFFF, fc);

            d.type(VfxRenderTypes.STAR_ADD);
            float ts = t / life;
            for (int i = 0; i < 30; i++) {
                float l = 0.4F + 0.6F * Rnd.f(seed, 600 + i);
                if (ts > l) {
                    continue;
                }
                Vec3 dv = sphere(seed, i);
                dv = new Vec3(dv.x, Math.abs(dv.y) + 0.3D, dv.z).normalize();
                double speed = (2.0D + Rnd.f(seed, i + 500) * 4.0D) * (r / 4.0D);
                Vec3 sp = g.add(0.0D, 0.6D, 0.0D).add(dv.scale(speed * ts)).add(0.0D, -2.5D * ts * ts * (r / 4.0D), 0.0D);
                d.glow(sp, 0.6F * (1.0F - ts / l), t * 0.25F + i, i % 3 == 0 ? 0xFFFFFF : pale, 1.0F - ts / l);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            return 0.55F * (1.0F - Rnd.ramp(t, 0.0F, 14.0F)) * falloff(cam, origin, 45.0F);
        }
    }

    // =====================================================================================================
    // Phantom : neuf phantoms plongent sur la zone
    // =====================================================================================================

    public static final class PhantomDive extends Fx {
        public PhantomDive(VfxPacket p) {
            super(p);
        }

        /** Point d'impact du phantom i (le meme que celui du serveur). */
        private Vec3 impact(int i) {
            double[] o = Scatter.disc(seed, i, Math.max(2.0D, param));
            return origin.add(o[0], 0.0D, o[1]);
        }

        private Vec3 start(int i) {
            double ang = Rnd.f(seed, 60 + i) * Math.PI * 2.0D;
            return impact(i).add(Math.cos(ang) * 34.0D, 38.0D, Math.sin(ang) * 34.0D);
        }

        private Vec3 head(int i, double s) {
            Vec3 st = start(i);
            Vec3 g = impact(i);
            Vec3 p = FxUtil.lerp(st, g, Math.pow(s, 1.35D));
            Vec3 along = g.subtract(st);
            Vec3 side = new Vec3(-along.z, 0.0D, along.x).normalize();
            return p.add(side.scale(Math.sin(s * Math.PI * 2.0D + i) * 2.0D * (1.0D - s)));
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            int flight = FxTiming.DIVE_FLIGHT;
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.5F);
            for (int pass = 0; pass < 5; pass++) {
                pass(d, pass);
                for (int i = 0; i < FxTiming.DIVES; i++) {
                    float ti = t - i * FxTiming.DIVE_STEP;
                    if (ti < 0.0F) {
                        continue;
                    }
                    if (ti < flight) {
                        double s = ti / flight;
                        Vec3 pos = head(i, s);
                        Vec3 dir = impact(i).subtract(start(i)).normalize();
                        Vec3 wing = dir.cross(AXIS_Y).normalize();
                        float flap = (float) Math.sin(t * 0.9F + i * 1.7F);
                        float al = Rnd.ramp(ti, 0.0F, 3.0F);
                        switch (pass) {
                            case 0 -> {
                                // silhouette : corps, queue, deux ailes
                                d.ribbon(pos.subtract(dir.scale(1.6D)), pos.add(dir.scale(1.4D)), 1.1F, 0.5F, 0x1C2850, 0.95F * al, 0.95F * al);
                                d.ribbon(pos.subtract(dir.scale(1.6D)), pos.subtract(dir.scale(4.4D)), 0.5F, 0.0F, 0x1C2850, 0.9F * al, 0.0F);
                                for (int sg = -1; sg <= 1; sg += 2) {
                                    Vec3 tip = pos.add(wing.scale(sg * 3.8D)).add(0.0D, flap * 1.3D, 0.0D).subtract(dir.scale(0.7D));
                                    d.ribbon(pos, tip, 1.7F, 0.2F, 0x24336A, 0.9F * al, 0.7F * al);
                                    Vec3 tip2 = pos.add(wing.scale(sg * 2.4D)).add(0.0D, flap * 0.9D, 0.0D).subtract(dir.scale(1.8D));
                                    d.ribbon(pos.subtract(dir.scale(0.4D)), tip2, 1.2F, 0.1F, 0x1C2850, 0.8F * al, 0.6F * al);
                                }
                            }
                            case 2 -> {
                                Vec3 tail = pos.subtract(dir.scale(Math.min(ti * 2.4D, 11.0D)));
                                d.ribbon(tail, pos, 0.0F, 1.2F, color, 0.0F, 0.6F * al);
                            }
                            case 3 -> {
                                d.glow(pos, 2.6F, color, 0.3F * al);
                                for (int sg = -1; sg <= 1; sg += 2) {
                                    d.glow(pos.add(dir.scale(1.5D)).add(wing.scale(sg * 0.28D)).add(0.0D, 0.2D, 0.0D), 0.5F, 0x6AF0A0, al);
                                }
                            }
                            default -> {
                            }
                        }
                        continue;
                    }
                    float hit = ti - flight;
                    if (hit > 24.0F) {
                        continue;
                    }
                    Vec3 g = impact(i);
                    float f = 1.0F - Rnd.ramp(hit, 0.0F, 22.0F);
                    switch (pass) {
                        case 1 -> d.glow(g.add(0.0D, 1.0D + hit * 0.12D, 0.0D), 4.0F + 0.2F * hit, 0x12182C, 0.5F * f);
                        case 2 -> {
                            d.ring(g.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 7.0D * easeOut(hit / 10.0F), 1.0D * f + 0.1D, color,
                                    0.9F * f, 48);
                            d.pillar(g, 16.0D * easeOut(hit / 6.0F), 2.4F * f + 0.3F, color, 0.7F * f, 0.0F);
                        }
                        case 3 -> {
                            d.glow(g.add(0.0D, 1.0D, 0.0D), 9.0F * f + 1.0F, color, 0.8F * f);
                            d.glow(g.add(0.0D, 1.0D, 0.0D), 4.0F * f, pale, f);
                        }
                        case 4 -> {
                            for (int k = 0; k < 8; k++) {
                                Vec3 dv = sphere(seed, i * 8 + k);
                                dv = new Vec3(dv.x, Math.abs(dv.y) + 0.3D, dv.z).normalize();
                                double sp = (3.0D + 6.0D * Rnd.f(seed, 500 + i * 8 + k)) * (hit / 24.0D);
                                d.glow(g.add(0.0D, 1.0D, 0.0D).add(dv.scale(sp)).add(0.0D, -4.0D * (hit / 24.0D) * (hit / 24.0D), 0.0D),
                                        0.6F * f, t * 0.2F + k, k % 2 == 0 ? 0x6AF0A0 : color, f);
                            }
                        }
                        default -> {
                        }
                    }
                }
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float s = 0.0F;
            for (int i = 0; i < FxTiming.DIVES; i++) {
                float hit = t - i * FxTiming.DIVE_STEP - FxTiming.DIVE_FLIGHT;
                if (hit >= 0.0F && hit < 8.0F) {
                    s += 0.1F * (1.0F - hit / 8.0F) * falloff(cam, impact(i), 50.0F);
                }
            }
            return Math.min(0.7F, s);
        }
    }

    // =====================================================================================================
    // Ravageur : charge en ligne droite
    // =====================================================================================================

    public static final class Charge extends Fx {
        public Charge(VfxPacket p) {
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
            Vec3 side = new Vec3(-dir.z, 0.0D, dir.x).normalize();
            double run = Math.min(len, FxTiming.CHARGE_SPEED * t);
            Vec3 pos = origin.add(dir.scale(run));
            float going = Rnd.ramp(t, 0.0F, 2.0F) * (1.0F - Rnd.ramp(t, FxTiming.CHARGE_TICKS, FxTiming.CHARGE_TICKS + 6.0F));
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.6F);
            float fin = t - FxTiming.CHARGE_TICKS;
            Vec3 end = origin.add(dir.scale(Math.min(len, FxTiming.CHARGE_SPEED * FxTiming.CHARGE_TICKS)));

            d.type(VfxRenderTypes.GLOW_DARK);
            // poussiere soulevee derriere
            for (int j = 0; j * 1.5D <= run && j < 40; j++) {
                double sj = j * 1.5D;
                float age = t - (float) (sj / FxTiming.CHARGE_SPEED);
                if (age < 0.0F || age > 34.0F) {
                    continue;
                }
                Vec3 p = origin.add(dir.scale(sj)).add(side.scale(Rnd.s(seed, j) * 1.6D * (1.0D + age * 0.05D)))
                        .add(0.0D, 0.4D + age * 0.05D, 0.0D);
                d.glow(p, 1.8F + age * 0.22F, 0x6A5A48, 0.4F * (1.0F - age / 34.0F));
            }
            if (fin >= 0.0F) {
                for (int i = 0; i < 10; i++) {
                    double ang = Rnd.f(seed, 800 + i) * Math.PI * 2.0D;
                    double rr = (1.0D + 7.0D * Rnd.f(seed, 820 + i)) * easeOut(fin / 16.0F);
                    d.glow(end.add(Math.cos(ang) * rr, 0.5D + fin * 0.1D, Math.sin(ang) * rr), 4.0F + fin * 0.2F, 0x6A5A48,
                            0.45F * (1.0F - Rnd.ramp(fin, 0.0F, 26.0F)));
                }
            }

            d.type(VfxRenderTypes.LINE_ADD);
            // traits de vitesse
            for (int i = 0; i < 12; i++) {
                double lat = Rnd.s(seed, i) * 3.2D;
                double hh = 0.3D + Rnd.f(seed, 20 + i) * 2.4D;
                double back = 4.0D + 8.0D * Rnd.f(seed, 40 + i);
                Vec3 off = side.scale(lat).add(0.0D, hh, 0.0D);
                d.ribbon(pos.subtract(dir.scale(back)).add(off), pos.add(dir.scale(0.5D)).add(off), 0.0F, 0.22F, color, 0.0F, 0.7F * going);
            }
            // cone de choc
            for (int sg = -1; sg <= 1; sg += 2) {
                d.ribbon(pos.add(dir.scale(2.4D)).add(0.0D, 0.6D, 0.0D), pos.subtract(dir.scale(2.4D)).add(side.scale(sg * 4.8D)).add(0.0D, 0.6D, 0.0D),
                        0.9F, 0.0F, pale, 0.7F * going, 0.0F);
            }
            // pas au sol : un anneau tous les 3 ticks
            for (int k = 0; k * 3 <= FxTiming.CHARGE_TICKS; k++) {
                float age = t - k * 3.0F;
                if (age < 0.0F || age > 12.0F) {
                    continue;
                }
                Vec3 c = origin.add(dir.scale(Math.min(len, FxTiming.CHARGE_SPEED * k * 3.0D)));
                d.ring(c.add(0.0D, 0.12D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 4.0D * easeOut(age / 10.0F), 0.5D * (1.0F - age / 12.0F) + 0.1D, color,
                        0.8F * (1.0F - age / 12.0F), 28);
            }
            if (fin >= 0.0F) {
                for (int k = 0; k < 3; k++) {
                    float tk = fin - k * 3.0F;
                    if (tk < 0.0F) {
                        continue;
                    }
                    d.ring(end.add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 13.0D * easeOut(tk / 14.0F), 1.8D * (1.0F - tk / 26.0F) + 0.3D,
                            k == 0 ? pale : color, (1.0F - Rnd.ramp(tk, 4.0F, 26.0F)) * 0.9F, 96);
                }
                d.pillar(end, 20.0D * easeOut(fin / 8.0F), 5.0F * (1.0F - Rnd.ramp(fin, 0.0F, 26.0F)) + 0.4F, color,
                        0.7F * (1.0F - Rnd.ramp(fin, 6.0F, 26.0F)), 0.1F);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            d.glow(pos.add(dir.scale(1.2D)).add(0.0D, 1.7D, 0.0D), 3.0F, color, 0.8F * going);
            d.glow(pos.add(dir.scale(1.2D)).add(0.0D, 1.7D, 0.0D), 1.3F, 0xFFFFFF, going);
            d.glow(pos.add(dir.scale(2.5D)).add(0.0D, 1.0D, 0.0D), 4.5F, pale, 0.35F * going);
            if (fin >= 0.0F) {
                float ff = 1.0F - Rnd.ramp(fin, 0.0F, 18.0F);
                d.glow(end.add(0.0D, 1.5D, 0.0D), 20.0F * ff + 2.0F, color, 0.9F * ff);
                d.glow(end.add(0.0D, 1.5D, 0.0D), 9.0F * ff, 0xFFFFFF, ff);
            }

            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 24; i++) {
                float ph = fract(t * 0.08F + Rnd.f(seed, 100 + i));
                Vec3 p = pos.subtract(dir.scale(ph * 6.0D)).add(side.scale(Rnd.s(seed, 130 + i) * 2.0D))
                        .add(0.0D, 0.2D + Rnd.f(seed, 160 + i) * 2.0D, 0.0D);
                d.glow(p, 0.5F * (1.0F - ph), t * 0.3F + i, i % 2 == 0 ? 0xFFFFFF : color, (1.0F - ph) * going);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            double len = target.subtract(origin).length();
            Vec3 dir = len < 1.0D ? new Vec3(1.0D, 0.0D, 0.0D) : target.subtract(origin).scale(1.0D / len);
            Vec3 pos = origin.add(dir.scale(Math.min(len, FxTiming.CHARGE_SPEED * t)));
            float run = 0.3F * Rnd.ramp(t, 0.0F, 3.0F) * (1.0F - Rnd.ramp(t, FxTiming.CHARGE_TICKS, FxTiming.CHARGE_TICKS + 4.0F));
            float fin = t - FxTiming.CHARGE_TICKS;
            float slam = fin < 0.0F ? 0.0F : 0.9F * (1.0F - Rnd.ramp(fin, 0.0F, 24.0F));
            return (run + slam) * falloff(cam, pos, 60.0F);
        }
    }

    // =====================================================================================================
    // Noye : raz-de-maree
    // =====================================================================================================

    public static final class Tsunami extends Fx {
        public Tsunami(VfxPacket p) {
            super(p);
        }

        private double front(float t, double len) {
            return Math.min(len, FxTiming.WAVE_START + FxTiming.WAVE_SPEED * t);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 axis = new Vec3(target.x - origin.x, 0.0D, target.z - origin.z);
            double len = axis.length();
            if (len < 2.0D) {
                return;
            }
            Vec3 dir = axis.scale(1.0D / len);
            Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
            double half = Math.max(3.0F, param);
            double fr = front(t, len);
            float al = Rnd.ramp(t, 0.0F, 4.0F) * (1.0F - Rnd.ramp(t, FxTiming.WAVE_TICKS - 2.0F, duration));
            int cols = (int) Math.ceil(half / 1.2D);

            // eau qui inonde derriere le mur
            d.type(VfxRenderTypes.LINE_DARK);
            for (int i = -4; i <= 4; i++) {
                Vec3 off = side.scale(i * half / 4.0D);
                Vec3 a0 = origin.add(dir.scale(FxTiming.WAVE_START)).add(off).add(0.0D, 0.25D, 0.0D);
                Vec3 a1 = origin.add(dir.scale(Math.max(FxTiming.WAVE_START + 0.5D, fr - 2.0D))).add(off).add(0.0D, 0.25D, 0.0D);
                d.ribbon(a0, a1, 2.8F, 2.8F, 0x2A66C8, 0.3F * al, 0.5F * al);
            }
            // le mur : une colonne d'eau sombre par pas de 1,2 bloc
            for (int j = -cols; j <= cols; j++) {
                double lat = j * half / cols;
                double q = lat / half;
                double hh = 7.5D * (1.0D - 0.4D * q * q) + Math.sin(t * 0.4D + j * 1.3D) * 0.6D;
                Vec3 base = origin.add(dir.scale(fr - q * q * half * 0.25D + Math.sin(t * 0.5D + j) * 0.3D)).add(side.scale(lat));
                d.pillar(base, hh, 2.8F, 0x1B4FB8, 0.8F * al, 0.5F * al);
            }

            d.type(VfxRenderTypes.LINE_ADD);
            for (int j = -cols; j <= cols; j++) {
                double lat = j * half / cols;
                double q = lat / half;
                double hh = 7.5D * (1.0D - 0.4D * q * q) + Math.sin(t * 0.4D + j * 1.3D) * 0.6D;
                Vec3 base = origin.add(dir.scale(fr - q * q * half * 0.25D + Math.sin(t * 0.5D + j) * 0.3D)).add(side.scale(lat));
                d.pillar(base, hh * 0.93D, 2.0F, 0x3C88E8, 0.5F * al, 0.35F * al);
                d.pillar(base.add(dir.scale(0.4D)), hh * 0.8D, 0.8F, 0xBFE4FF, 0.45F * al, 0.85F * al);
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            for (int j = -cols; j <= cols; j += 2) {
                double lat = j * half / cols;
                double q = lat / half;
                double hh = 7.5D * (1.0D - 0.4D * q * q) + Math.sin(t * 0.4D + j * 1.3D) * 0.6D;
                Vec3 base = origin.add(dir.scale(fr - q * q * half * 0.25D)).add(side.scale(lat));
                d.glow(base.add(0.0D, hh, 0.0D), 3.0F, 0xFFFFFF, 0.5F * al);
                d.glow(base.add(0.0D, 1.0D, 0.0D), 4.0F, 0x6AB8FF, 0.3F * al);
            }

            d.type(VfxRenderTypes.STAR_ADD);
            for (int i = 0; i < 60; i++) {
                float ph = fract(t * 0.1F + Rnd.f(seed, i));
                double lat = Rnd.s(seed, 100 + i) * half;
                double q = lat / half;
                Vec3 base = origin.add(dir.scale(fr - q * q * half * 0.25D + 1.5D * ph)).add(side.scale(lat));
                double hh = 7.5D * (1.0D - 0.4D * q * q);
                d.glow(base.add(0.0D, hh * (0.6D + 0.4D * ph) + 2.0D * ph, 0.0D), 0.7F * (1.0F - ph), t * 0.2F + i, 0xFFFFFF,
                        (1.0F - ph) * al);
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            double len = Math.sqrt((target.x - origin.x) * (target.x - origin.x) + (target.z - origin.z) * (target.z - origin.z));
            Vec3 dir = len < 1.0D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(target.x - origin.x, 0.0D, target.z - origin.z).scale(1.0D / len);
            Vec3 at = origin.add(dir.scale(front(t, len)));
            return 0.4F * Rnd.ramp(t, 0.0F, 4.0F) * (1.0F - Rnd.ramp(t, FxTiming.WAVE_TICKS - 2.0F, duration)) * falloff(cam, at, 50.0F);
        }
    }

    // =====================================================================================================
    // Abeille : nuee autour d'une cible (ou d'un point)
    // =====================================================================================================

    public static final class BeeSwarm extends Fx {
        public BeeSwarm(VfxPacket p) {
            super(p);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Entity e = followed();
            double hgt = e != null ? e.getBbHeight() * 0.5D : 1.2D;
            Vec3 c = pos(partial).add(0.0D, hgt, 0.0D);
            double rad = Math.max(1.0F, param);
            float al = Rnd.ramp(t, 0.0F, 6.0F) * (1.0F - Rnd.ramp(t, duration - 10.0F, duration));
            int bees = 44;

            // nuage sombre
            d.type(VfxRenderTypes.GLOW_DARK);
            for (int i = 0; i < 6; i++) {
                double ph = t * 0.15D + i * 1.05D;
                Vec3 p = c.add(Math.cos(ph) * rad * 0.35D, Math.sin(ph * 1.3D) * rad * 0.3D, Math.sin(ph) * rad * 0.35D);
                d.glow(p, (float) rad * 1.4F, 0x2A2008, 0.3F * al);
            }
            // les corps
            d.type(VfxRenderTypes.DISC_DARK);
            for (int i = 0; i < bees; i++) {
                d.glow(beePos(c, rad, t, i), 0.36F, 0x1A1408, 0.95F * al);
            }
            // les trainees et le jaune des abeilles
            d.type(VfxRenderTypes.LINE_ADD);
            for (int i = 0; i < bees; i++) {
                d.ribbon(beePos(c, rad, t - 1.6F, i), beePos(c, rad, t, i), 0.0F, 0.14F, color, 0.0F, 0.5F * al);
            }
            d.type(VfxRenderTypes.GLOW_ADD);
            for (int i = 0; i < bees; i++) {
                Vec3 b = beePos(c, rad, t, i);
                d.glow(b, 0.6F, color, 0.85F * al);
                float flick = 0.5F + 0.5F * (float) Math.sin(t * 3.0F + i);
                d.glow(b.add(0.0D, 0.18D, 0.0D), 0.5F * flick, 0xFFFFFF, 0.5F * al);
            }
            d.glow(c, (float) rad * 1.2F, color, 0.12F * al);
        }

        private Vec3 beePos(Vec3 c, double rad, float t, int i) {
            double ph = t * (0.12D + 0.1D * Rnd.f(seed, i)) + Rnd.f(seed, 100 + i) * Math.PI * 2.0D;
            double rr = rad * (0.35D + 0.65D * Rnd.f(seed, 200 + i));
            return c.add(Math.cos(ph) * rr, Math.sin(ph * 1.7D + i) * rad * 0.5D, Math.sin(ph * 1.3D + i) * rr);
        }
    }

    // =====================================================================================================
    // Golem de neige : blizzard, pics de glace
    // =====================================================================================================

    public static final class Blizzard extends Fx {
        public Blizzard(VfxPacket p) {
            super(p);
        }

        private Vec3 spike(int i) {
            double[] o = Scatter.disc(seed, i, Math.max(3.0D, param));
            return origin.add(o[0], 0.0D, o[1]);
        }

        @Override
        public void render(VfxDraw d, float t, float partial) {
            Vec3 g = origin;
            double rad = Math.max(4.0F, param);
            float wind = Rnd.ramp(t, 0.0F, 8.0F) * (1.0F - Rnd.ramp(t, FxTiming.BLIZZARD_WIND - 20.0F, FxTiming.BLIZZARD_WIND));
            int pale = FxUtil.mix(color, 0xFFFFFF, 0.7F);

            d.type(VfxRenderTypes.LINE_ADD);
            // rafales : des traits de neige qui tournent autour de la zone
            for (int i = 0; i < 70; i++) {
                double ang0 = Rnd.f(seed, i) * Math.PI * 2.0D + t * 0.18D * (0.6D + Rnd.f(seed, 40 + i));
                double rr = rad * (0.15D + 0.85D * Math.sqrt(Rnd.f(seed, 80 + i)));
                double hh = fract(t * 0.03F * (0.5F + Rnd.f(seed, 120 + i)) + Rnd.f(seed, 160 + i)) * 18.0D;
                Vec3 p0 = g.add(Math.cos(ang0) * rr, hh, Math.sin(ang0) * rr);
                Vec3 p1 = g.add(Math.cos(ang0 + 0.16D) * rr, hh - 0.8D, Math.sin(ang0 + 0.16D) * rr);
                d.ribbon(p0, p1, 0.0F, 0.2F, i % 3 == 0 ? 0xFFFFFF : pale, 0.0F, 0.6F * wind);
            }
            // eruption des pics de glace : onde au sol et eclats
            for (int i = 0; i < FxTiming.BLIZZARD_SPIKES; i++) {
                float ti = t - (FxTiming.BLIZZARD_SPIKE_START + i * FxTiming.BLIZZARD_SPIKE_STEP);
                if (ti >= 0.0F && ti < 14.0F) {
                    float f = 1.0F - ti / 14.0F;
                    d.ring(spike(i).add(0.0D, 0.15D, 0.0D), AXIS_X, AXIS_Z, 1.0D + 3.5D * easeOut(ti / 8.0F), 0.6D * f + 0.1D, pale, 0.9F * f, 32);
                }
                float te = t - (FxTiming.BLIZZARD_SPIKE_START + i * FxTiming.BLIZZARD_SPIKE_STEP + FxTiming.BLIZZARD_SPIKE_LIFE);
                if (te >= 0.0F && te < 12.0F) {
                    // le pic se brise
                    float f = 1.0F - te / 12.0F;
                    d.ring(spike(i).add(0.0D, 0.6D, 0.0D), AXIS_X, AXIS_Z, 0.8D + 3.0D * easeOut(te / 8.0F), 0.4D * f + 0.1D, 0xFFFFFF, 0.8F * f, 32);
                }
            }

            d.type(VfxRenderTypes.GLOW_ADD);
            // brume froide au ras du sol
            for (int i = 0; i < 18; i++) {
                double ang = Rnd.f(seed, 200 + i) * Math.PI * 2.0D + t * 0.02D;
                double rr = rad * Math.sqrt(Rnd.f(seed, 220 + i));
                d.glow(g.add(Math.cos(ang) * rr, 0.6D + Rnd.f(seed, 240 + i) * 2.0D, Math.sin(ang) * rr), 7.0F + 4.0F * Rnd.f(seed, 260 + i), pale,
                        0.09F * wind);
            }
            for (int i = 0; i < FxTiming.BLIZZARD_SPIKES; i++) {
                float ti = t - (FxTiming.BLIZZARD_SPIKE_START + i * FxTiming.BLIZZARD_SPIKE_STEP);
                if (ti >= 0.0F && ti < 10.0F) {
                    float f = 1.0F - ti / 10.0F;
                    double hh = FxTiming.spikeHeight(seed, i);
                    d.glow(spike(i).add(0.0D, hh * 0.5D, 0.0D), 5.0F * f + 1.0F, color, 0.7F * f);
                    d.glow(spike(i).add(0.0D, 1.0D, 0.0D), 3.0F * f, 0xFFFFFF, 0.9F * f);
                }
            }

            d.type(VfxRenderTypes.STAR_ADD);
            // flocons
            for (int i = 0; i < 120; i++) {
                float ph = fract(t * 0.025F * (0.6F + Rnd.f(seed, 300 + i)) + Rnd.f(seed, 340 + i));
                double ang = Rnd.f(seed, 380 + i) * Math.PI * 2.0D + t * 0.05D;
                double rr = rad * Math.sqrt(Rnd.f(seed, 420 + i));
                Vec3 p = g.add(Math.cos(ang) * rr + Math.sin(t * 0.1D + i) * 1.2D, 20.0D * (1.0F - ph), Math.sin(ang) * rr);
                d.glow(p, 0.3F + 0.25F * Rnd.f(seed, 460 + i), t * 0.1F + i, 0xFFFFFF, 0.85F * wind);
            }
            // eclats de glace projetes quand les pics sortent
            for (int i = 0; i < FxTiming.BLIZZARD_SPIKES; i++) {
                float ti = t - (FxTiming.BLIZZARD_SPIKE_START + i * FxTiming.BLIZZARD_SPIKE_STEP);
                if (ti < 0.0F || ti > 16.0F) {
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    Vec3 dv = sphere(seed, i * 4 + k);
                    dv = new Vec3(dv.x, Math.abs(dv.y) + 0.4D, dv.z).normalize();
                    double sp = (2.0D + 3.0D * Rnd.f(seed, 600 + i * 4 + k)) * (ti / 16.0D);
                    float f = 1.0F - ti / 16.0F;
                    d.glow(spike(i).add(0.0D, 1.0D, 0.0D).add(dv.scale(sp)).add(0.0D, -2.0D * (ti / 16.0D) * (ti / 16.0D), 0.0D), 0.5F * f,
                            t * 0.2F + k, 0xFFFFFF, f);
                }
            }
        }

        @Override
        public float shake(Vec3 cam, float t) {
            float s = 0.0F;
            for (int i = 0; i < FxTiming.BLIZZARD_SPIKES; i++) {
                float ti = t - (FxTiming.BLIZZARD_SPIKE_START + i * FxTiming.BLIZZARD_SPIKE_STEP);
                if (ti >= 0.0F && ti < 5.0F) {
                    s += 0.05F * (1.0F - ti / 5.0F) * falloff(cam, spike(i), 40.0F);
                }
            }
            return Math.min(0.5F, s);
        }

        @Override
        public void overlay(GuiGraphics g, int w, int h, float t, Vec3 cam) {
            double dx = cam.x - origin.x;
            double dz = cam.z - origin.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            double rad = Math.max(4.0F, param);
            if (dist > rad) {
                return;
            }
            float wind = Rnd.ramp(t, 0.0F, 10.0F) * (1.0F - Rnd.ramp(t, FxTiming.BLIZZARD_WIND - 20.0F, FxTiming.BLIZZARD_WIND));
            float al = 0.3F * (1.0F - (float) (dist / rad)) * wind;
            if (al < 0.01F) {
                return;
            }
            g.fill(0, 0, w, h, ((int) (al * 255.0F) << 24) | 0xDCEEFF);
        }
    }

    private FxWild() {}
}
