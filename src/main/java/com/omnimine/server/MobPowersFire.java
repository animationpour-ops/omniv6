package com.omnimine.server;

import com.omnimine.data.MobKind;
import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import com.omnimine.net.VfxType;
import com.omnimine.registry.ModSounds;
import com.omnimine.util.TargetUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.Vec3;

/** Pouvoirs de feu et de chute (v6) : blaze, ghast, wither squelette, cochon, vache. */
final class MobPowersFire {

    // ------------------------------------------------------------------ blaze

    /**
     * Tempete de flammes : cinq vagues d'anneaux de piliers de feu s'etendent jusqu'a 20 blocs de rayon. Chaque pilier
     * creuse un cratere, brule tout ce qui est a 3 blocs et allume le sol.
     */
    static boolean fireStorm(ServerLevel level, ServerPlayer p) {
        Vec3 c = TargetUtil.groundTarget(p, 40.0D);
        VfxPacket pk = VfxPacket.of(VfxType.FIRE_STORM, c).color(MobKind.BLAZE.color)
                .duration(FxTiming.STORM_WAVES * FxTiming.STORM_STEP + 66);
        pk.send(level);
        final int seed = pk.seed;
        ModSounds.play(level, c, SoundEvents.BLAZE_SHOOT, 5.0F, 0.6F);
        ModSounds.play(level, c, ModSounds.FLAME, 5.0F, 0.7F);
        Abilities.shield(p, 170);
        for (int w = 0; w < FxTiming.STORM_WAVES; w++) {
            final int wave = w;
            ServerEffects.delay(level, Math.max(1, wave * FxTiming.STORM_STEP), () -> stormWave(level, p, c, seed, wave));
        }
        return true;
    }

    private static void stormWave(ServerLevel level, ServerPlayer p, Vec3 c, int seed, int wave) {
        double r = FxTiming.stormRadius(wave);
        int n = FxTiming.stormCount(wave);
        for (int j = 0; j < n; j++) {
            double ang = FxTiming.stormAngle(seed, wave, j, n);
            Vec3 at = PowerKit.ground(level, c.x + Math.cos(ang) * r, c.z + Math.sin(ang) * r, c.y);
            if (j % 3 == 0) {
                Abilities.boom(level, p, at.add(0.0D, 0.5D, 0.0D), 1.8F, 2.4D);
            } else if (PowerKit.destructive()) {
                Abilities.crater(level, at, 2.0D);
            }
            for (LivingEntity e : Abilities.around(level, p, at.add(0.0D, 1.0D, 0.0D), 3.6D)) {
                Abilities.hurt(level, e, p, 12.0F);
                e.setSecondsOnFire(10);
                Abilities.knock(e, at, 0.7D, 0.5D);
            }
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 1.0D, at.z, 10, 0.8D, 1.6D, 0.8D, 0.04D);
        }
        PowerKit.scatterFire(level, c, r + 2.0D, 10 + 4 * wave);
        ModSounds.play(level, c, ModSounds.FLAME, 5.0F, 0.8F + wave * 0.08F);
    }

    // ------------------------------------------------------------------ ghast

    /**
     * Boule de l'enfer : une boule de feu geante file vers ta visee (70 blocs) et explose avec une puissance de 14 (la
     * TNT fait 4) : cratere de 11 blocs, 45 degats, tout ce qui est touche brule, le sol s'enflamme.
     */
    static boolean ghastBall(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 from = p.getEyePosition().add(look.scale(1.2D)).add(0.0D, -0.35D, 0.0D);
        Vec3 hit = TargetUtil.targetPoint(p, 70.0D);
        if (from.distanceTo(hit) < 6.0D) {
            hit = from.add(look.scale(6.0D));
        }
        final Vec3 impact = hit.add(0.0D, 0.3D, 0.0D);
        int flight = FxTiming.flight(from.distanceTo(impact));
        VfxPacket.of(VfxType.FIREBALL, from).to(impact).color(MobKind.GHAST.color).param(2.0F).duration(flight + 70)
                .send(level);
        ModSounds.play(level, from, SoundEvents.GHAST_WARN, 4.0F, 0.7F);
        ModSounds.play(level, from, SoundEvents.GHAST_SHOOT, 5.0F, 0.6F);
        Abilities.shield(p, flight + 60);
        ServerEffects.delay(level, flight, () -> {
            PowerKit.inferno(level, p, impact, 14.0F, 11.0D, 12.0D, 45.0F, 2.8D, 60);
            ModSounds.play(level, impact, ModSounds.BOOM, 10.0F, 0.7F);
        });
        return true;
    }

    // ------------------------------------------------------- wither squelette

    /**
     * Cranes du Wither : neuf cranes noirs partent de toi et s'abattent autour de ta visee. Chacun explose (puissance
     * 5,5, cratere de 4,5), fait 22 degats et inflige Wither III.
     */
    static boolean witherSkulls(ServerLevel level, ServerPlayer p) {
        final int skulls = 9;
        Vec3 aim = TargetUtil.groundTarget(p, 55.0D);
        Vec3 look = p.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0.0D, look.x);
        final Vec3 sideDir = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        final Vec3 base = p.getEyePosition().add(look.scale(1.0D)).add(0.0D, -0.2D, 0.0D);
        ModSounds.play(level, base, SoundEvents.WITHER_SHOOT, 5.0F, 0.7F);
        Abilities.shield(p, 110);
        ServerEffects.repeat(level, 2, skulls, i -> {
            double ang = level.random.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(level.random.nextDouble()) * 7.0D;
            Vec3 at = PowerKit.ground(level, aim.x + Math.cos(ang) * rad, aim.z + Math.sin(ang) * rad, aim.y)
                    .add(0.0D, 0.3D, 0.0D);
            Vec3 from = base.add(sideDir.scale((i - (skulls - 1) / 2.0D) * 0.45D)).add(0.0D, 0.15D * (i % 3), 0.0D);
            int flight = FxTiming.flight(from.distanceTo(at));
            VfxPacket.of(VfxType.FIREBALL, from).to(at).color(MobKind.WITHER_SKELETON.color).param(1.0F)
                    .duration(flight + 50).send(level);
            ServerEffects.delay(level, flight, () -> {
                Abilities.boom(level, p, at, 5.5F, 4.5D);
                ModSounds.play(level, at, ModSounds.BOOM, 6.0F, 1.0F);
                for (LivingEntity e : Abilities.around(level, p, at, 6.5D)) {
                    Abilities.hurt(level, e, p, 22.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 2));
                    Abilities.knock(e, at, 1.2D, 0.6D);
                }
            });
        });
        return true;
    }

    // ----------------------------------------------------------------- cochon

    /**
     * Cochons kamikazes : douze cochons enflammes surgissent autour de toi et foncent sur les ennemis les plus
     * proches (ou tout droit devant toi s'il n'y en a pas). Chacun explose au contact (puissance 3,4, cratere de
     * 4 blocs, 20 degats). Ils sont temporaires : aucun cochon ne reste apres l'attaque.
     */
    static boolean kamikazePigs(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        if (look.lengthSqr() < 1.0E-4D) {
            return false;
        }
        ModSounds.play(level, p.position(), SoundEvents.PIG_AMBIENT, 5.0F, 0.5F);
        Abilities.shield(p, 150);
        ServerEffects.add(level, new PigRun(p, look.normalize()));
        return true;
    }

    private static final class PigRun implements ServerEffects.Timed {
        private static final int COUNT = 12;
        private static final int MAX_AGE = 70;
        private final ServerPlayer p;
        private final Vec3 look;
        private final List<Pig> pigs = new ArrayList<>();
        private final List<Integer> births = new ArrayList<>();
        private int t;
        private int spawned;

        PigRun(ServerPlayer p, Vec3 look) {
            this.p = p;
            this.look = look;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive()) {
                return true;
            }
            t++;
            while (spawned < COUNT && spawned < t * 2) {
                spawn(level, spawned);
                spawned++;
            }
            for (int i = pigs.size() - 1; i >= 0; i--) {
                Pig pig = pigs.get(i);
                int age = t - births.get(i);
                if (!pig.isAlive()) {
                    pigs.remove(i);
                    births.remove(i);
                    continue;
                }
                Vec3 mid = pig.position().add(0.0D, 0.4D, 0.0D);
                LivingEntity foe = PowerKit.nearestFoe(level, p, mid, 40.0D);
                Vec3 dir = look;
                boolean close = false;
                if (foe != null) {
                    Vec3 to = foe.position().add(0.0D, foe.getBbHeight() * 0.5D, 0.0D).subtract(mid);
                    close = to.length() < 2.4D;
                    if (to.lengthSqr() > 1.0E-4D) {
                        dir = to.normalize();
                    }
                }
                pig.setDeltaMovement(dir.scale(0.85D));
                float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                pig.setYRot(yaw);
                pig.setYHeadRot(yaw);
                if (close || age > MAX_AGE || (age > 4 && (pig.horizontalCollision || pig.verticalCollision))) {
                    explode(level, pig);
                    pigs.remove(i);
                    births.remove(i);
                }
            }
            return spawned >= COUNT && pigs.isEmpty();
        }

        private void spawn(ServerLevel level, int index) {
            Pig pig = EntityType.PIG.create(level);
            if (pig == null) {
                return;
            }
            double ang = index * Math.PI * 2.0D / COUNT;
            pig.moveTo(p.getX() + Math.cos(ang) * 2.4D, p.getY() + 1.3D, p.getZ() + Math.sin(ang) * 2.4D, 0.0F, 0.0F);
            pig.setNoGravity(true);
            pig.setInvulnerable(true);
            pig.setSecondsOnFire(30);
            level.addFreshEntity(pig);
            pigs.add(pig);
            births.add(t);
            ModSounds.play(level, pig.position(), SoundEvents.PIG_AMBIENT, 2.5F, 1.5F);
        }

        private void explode(ServerLevel level, Pig pig) {
            Vec3 at = pig.position().add(0.0D, 0.4D, 0.0D);
            PowerKit.blast(level, p, at, 3.4F, 4.0D, 5.0D, 20.0F, 1.6D);
            VfxPacket.of(VfxType.BURST, at).color(MobKind.PIG.color).param(4.0F).duration(22).send(level);
            ModSounds.play(level, at, SoundEvents.PIG_DEATH, 3.0F, 0.8F);
            ModSounds.play(level, at, ModSounds.BOOM, 4.0F, 1.1F);
            pig.discard();
        }

        @Override
        public void end(ServerLevel level) {
            for (Pig pig : pigs) {
                pig.discard();
            }
            pigs.clear();
        }
    }

    // ------------------------------------------------------------------ vache

    /**
     * Pluie de vaches : douze vaches enflammees tombent du ciel sur 11 blocs de rayon. Chacune s'ecrase dans une
     * explosion (puissance 4,8, cratere de 5,5 blocs, 24 degats) qui allume le sol. Aucune vache ne reste apres.
     */
    static boolean cowMeteors(ServerLevel level, ServerPlayer p) {
        Vec3 c = TargetUtil.groundTarget(p, 40.0D);
        ModSounds.play(level, c, SoundEvents.COW_AMBIENT, 6.0F, 0.5F);
        Abilities.shield(p, 170);
        ServerEffects.add(level, new CowRun(p, c));
        return true;
    }

    private static final class CowRun implements ServerEffects.Timed {
        private static final int COUNT = 12;
        private static final int MAX_AGE = 150;
        private static final double RADIUS = 11.0D;
        private final ServerPlayer p;
        private final Vec3 c;
        private final List<Cow> cows = new ArrayList<>();
        private final List<Integer> births = new ArrayList<>();
        private int t;
        private int spawned;

        CowRun(ServerPlayer p, Vec3 c) {
            this.p = p;
            this.c = c;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive()) {
                return true;
            }
            t++;
            while (spawned < COUNT && spawned <= t / 3) {
                spawn(level);
                spawned++;
            }
            for (int i = cows.size() - 1; i >= 0; i--) {
                Cow cow = cows.get(i);
                int age = t - births.get(i);
                if (!cow.isAlive()) {
                    cows.remove(i);
                    births.remove(i);
                    continue;
                }
                level.sendParticles(ParticleTypes.FLAME, cow.getX(), cow.getY() + 1.0D, cow.getZ(), 4, 0.3D, 0.5D, 0.3D, 0.02D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, cow.getX(), cow.getY() + 1.5D, cow.getZ(), 2, 0.3D, 0.4D, 0.3D, 0.01D);
                if (age > 6 && (cow.onGround() || cow.isInWaterOrBubble()) || age > MAX_AGE) {
                    crash(level, cow);
                    cows.remove(i);
                    births.remove(i);
                }
            }
            return spawned >= COUNT && cows.isEmpty();
        }

        private void spawn(ServerLevel level) {
            Cow cow = EntityType.COW.create(level);
            if (cow == null) {
                return;
            }
            double ang = level.random.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(level.random.nextDouble()) * RADIUS;
            double y = Math.min(c.y + 34.0D, level.getMaxBuildHeight() - 3.0D);
            cow.moveTo(c.x + Math.cos(ang) * rad, y, c.z + Math.sin(ang) * rad, level.random.nextFloat() * 360.0F, 0.0F);
            cow.setInvulnerable(true);
            cow.setSecondsOnFire(30);
            cow.setDeltaMovement(0.0D, -1.2D, 0.0D);
            level.addFreshEntity(cow);
            cows.add(cow);
            births.add(t);
            ModSounds.play(level, cow.position(), SoundEvents.COW_AMBIENT, 4.0F, 0.5F + level.random.nextFloat() * 0.4F);
        }

        private void crash(ServerLevel level, Cow cow) {
            Vec3 at = cow.position().add(0.0D, 0.5D, 0.0D);
            PowerKit.blast(level, p, at, 4.8F, 5.5D, 7.0D, 24.0F, 2.2D);
            PowerKit.scatterFire(level, at, 5.0D, 12);
            VfxPacket.of(VfxType.BURST, at).color(MobKind.COW.color).param(7.0F).duration(26).send(level);
            ModSounds.play(level, at, SoundEvents.COW_DEATH, 4.0F, 0.6F);
            ModSounds.play(level, at, ModSounds.BOOM, 6.0F, 0.9F);
            cow.discard();
        }

        @Override
        public void end(ServerLevel level) {
            for (Cow cow : cows) {
                cow.discard();
            }
            cows.clear();
        }
    }

    private MobPowersFire() {}
}
