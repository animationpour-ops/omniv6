package com.omnimine.server;

import com.omnimine.data.MobKind;
import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import com.omnimine.net.VfxType;
import com.omnimine.registry.ModSounds;
import com.omnimine.util.Scatter;
import com.omnimine.util.TargetUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pouvoirs magiques (v6) : sorciere, phantom, warden, shulker, evocateur, mouton. */
final class MobPowersMagic {

    // ---------------------------------------------------------------- sorciere

    /**
     * Pluie de potions : pendant 3 secondes, des potions s'ecrasent partout sur 10 blocs de rayon (60 petites
     * explosions, chacune avec un poison, une lenteur, une faiblesse, un wither, une levitation ou la cecite), puis un
     * final de puissance 5 qui maudit tout le monde.
     */
    static boolean potionRain(ServerLevel level, ServerPlayer p) {
        final double radius = 10.0D;
        Vec3 c = TargetUtil.groundTarget(p, 40.0D);
        VfxPacket.of(VfxType.POTION_RAIN, c).param((float) radius).color(MobKind.WITCH.color).duration(110).send(level);
        ModSounds.play(level, c, SoundEvents.WITCH_CELEBRATE, 5.0F, 0.6F);
        ModSounds.play(level, c, SoundEvents.SPLASH_POTION_BREAK, 4.0F, 0.7F);
        Abilities.shield(p, 110);
        ServerEffects.repeat(level, 3, 20, i -> potionPulse(level, p, c, radius, i));
        ServerEffects.delay(level, 66, () -> {
            PowerKit.blast(level, p, c.add(0.0D, 0.5D, 0.0D), 5.0F, 6.0D, radius + 2.0D, 25.0F, 1.8D);
            ModSounds.play(level, c, ModSounds.BOOM, 6.0F, 1.0F);
            level.sendParticles(ParticleTypes.WITCH, c.x, c.y + 1.5D, c.z, 120, radius * 0.5D, 1.5D, radius * 0.5D, 0.15D);
            for (LivingEntity e : Abilities.around(level, p, c, radius + 2.0D)) {
                for (int which = 0; which < 6; which++) {
                    curse(e, which);
                }
            }
        });
        return true;
    }

    private static void potionPulse(ServerLevel level, ServerPlayer p, Vec3 c, double radius, int pulse) {
        for (int k = 0; k < 3; k++) {
            double ang = level.random.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(level.random.nextDouble()) * radius;
            Vec3 at = PowerKit.ground(level, c.x + Math.cos(ang) * rad, c.z + Math.sin(ang) * rad, c.y);
            Abilities.boom(level, p, at.add(0.0D, 0.4D, 0.0D), 1.6F, 2.4D);
            level.sendParticles(ParticleTypes.WITCH, at.x, at.y + 1.0D, at.z, 24, 1.2D, 0.8D, 1.2D, 0.1D);
            ModSounds.play(level, at, SoundEvents.SPLASH_POTION_BREAK, 2.5F, 0.8F + level.random.nextFloat() * 0.5F);
            for (LivingEntity e : Abilities.around(level, p, at, 4.0D)) {
                Abilities.hurt(level, e, p, 8.0F);
                curse(e, (pulse + k) % 6);
            }
        }
    }

    private static void curse(LivingEntity e, int which) {
        switch (which) {
            case 0 -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
            case 1 -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
            case 2 -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2));
            case 3 -> e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
            case 4 -> e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 1));
            default -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
        }
    }

    // ----------------------------------------------------------------- phantom

    /**
     * Raid des phantoms : neuf phantoms plongent l'un apres l'autre sur une zone de 10 blocs de rayon. Chaque plongeon
     * explose a l'impact (puissance 3,2, cratere de 3,6 blocs, 14 degats, recul).
     */
    static boolean phantomRaid(ServerLevel level, ServerPlayer p) {
        final double radius = 10.0D;
        Vec3 c = TargetUtil.groundTarget(p, 45.0D);
        VfxPacket pk = VfxPacket.of(VfxType.PHANTOM_DIVE, c).param((float) radius).color(MobKind.PHANTOM.color)
                .duration(FxTiming.DIVES * FxTiming.DIVE_STEP + FxTiming.DIVE_FLIGHT + 30);
        pk.send(level);
        final int seed = pk.seed;
        ModSounds.play(level, c, SoundEvents.PHANTOM_AMBIENT, 5.0F, 0.6F);
        Abilities.shield(p, 110);
        for (int i = 0; i < FxTiming.DIVES; i++) {
            final int k = i;
            ServerEffects.delay(level, Math.max(1, k * FxTiming.DIVE_STEP + FxTiming.DIVE_FLIGHT), () -> {
                double[] o = Scatter.disc(seed, k, radius);
                Vec3 at = PowerKit.ground(level, c.x + o[0], c.z + o[1], c.y);
                PowerKit.blast(level, p, at.add(0.0D, 0.4D, 0.0D), 3.2F, 3.6D, 5.0D, 14.0F, 1.4D);
                ModSounds.play(level, at, SoundEvents.PHANTOM_SWOOP, 3.0F, 0.8F + k * 0.05F);
                ModSounds.play(level, at, SoundEvents.PHANTOM_BITE, 3.0F, 0.7F);
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ warden

    /**
     * Rayon sonique : une charge d'1,5 seconde (tu ne peux pas bouger), puis un rayon de 64 blocs qui perce tout. Un
     * tunnel de plus de 7 blocs de large est creuse, les ennemis prennent 60 degats et sont aveugles, le bout du
     * rayon explose.
     */
    static boolean wardenBeam(ServerLevel level, ServerPlayer p) {
        final double length = 64.0D;
        final Vec3 eye = p.getEyePosition();
        final Vec3 dir = p.getLookAngle().normalize();
        Vec3 end = eye.add(dir.scale(length));
        VfxPacket.of(VfxType.SONIC_BEAM, eye).to(end).color(MobKind.WARDEN.color).param(2.4F)
                .duration(FxTiming.SONIC_CHARGE + 44).send(level);
        ModSounds.play(level, eye, SoundEvents.WARDEN_SONIC_CHARGE, 6.0F, 1.0F);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FxTiming.SONIC_CHARGE + 6, 9, true, false));
        Abilities.shield(p, FxTiming.SONIC_CHARGE + 60);
        ServerEffects.delay(level, FxTiming.SONIC_CHARGE, () -> {
            ModSounds.play(level, eye, SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 1.0F);
            ModSounds.play(level, eye, ModSounds.LASER, 5.0F, 0.6F);
            int pulses = (int) Math.ceil(length / FxTiming.SONIC_SPEED);
            ServerEffects.repeat(level, 1, pulses, k -> {
                double s0 = k * FxTiming.SONIC_SPEED;
                double s1 = Math.min(length, (k + 1) * FxTiming.SONIC_SPEED);
                Vec3 a = eye.add(dir.scale(s0));
                Vec3 b = eye.add(dir.scale(s1));
                AABB box = new AABB(a, b).inflate(4.0D);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> Abilities.validTarget(p, x))) {
                    if (e.getBoundingBox().inflate(2.4D).clip(a, b).isPresent()) {
                        Abilities.hurt(level, e, p, 60.0F);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    }
                }
                if (PowerKit.destructive()) {
                    // pas de tunnel a moins de 4 blocs du joueur (il ne tombe pas dans son propre tunnel)
                    for (double t = Math.max(s0, 4.0D); t <= s1; t += 1.5D) {
                        Abilities.eraseSphere(level, eye.add(dir.scale(t)), 3.6D);
                    }
                }
                for (double t = s0; t < s1; t += 4.0D) {
                    Vec3 q = eye.add(dir.scale(t));
                    level.sendParticles(ParticleTypes.SONIC_BOOM, q.x, q.y, q.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                if (k == pulses - 1) {
                    Abilities.boom(level, p, b, 6.0F, 7.0D);
                    ModSounds.play(level, b, ModSounds.BOOM, 8.0F, 0.8F);
                }
            });
        });
        return true;
    }

    // ----------------------------------------------------------------- shulker

    /**
     * Missiles du shulker : seize missiles partent de toi et retombent autour de ta visee (9 blocs d'etalement).
     * Chacun explose (puissance 3,4, cratere de 4 blocs, 16 degats) et fait lever les ennemis dans les airs.
     */
    static boolean shulkerMissiles(ServerLevel level, ServerPlayer p) {
        final double spread = 9.0D;
        Vec3 c = TargetUtil.groundTarget(p, 55.0D);
        Vec3 from = p.getEyePosition().add(0.0D, 0.6D, 0.0D);
        VfxPacket pk = VfxPacket.of(VfxType.MISSILES, from).to(c).param((float) spread).color(MobKind.SHULKER.color)
                .duration(FxTiming.MISSILES * FxTiming.MISSILE_STEP + FxTiming.MISSILE_FLIGHT + 24);
        pk.send(level);
        final int seed = pk.seed;
        ModSounds.play(level, from, SoundEvents.SHULKER_SHOOT, 5.0F, 0.7F);
        Abilities.shield(p, 100);
        for (int i = 0; i < FxTiming.MISSILES; i++) {
            final int k = i;
            ServerEffects.delay(level, Math.max(1, k * FxTiming.MISSILE_STEP + FxTiming.MISSILE_FLIGHT), () -> {
                double[] o = Scatter.disc(seed, k, spread);
                Vec3 at = PowerKit.ground(level, c.x + o[0], c.z + o[1], c.y);
                Abilities.boom(level, p, at.add(0.0D, 0.4D, 0.0D), 3.4F, 4.0D);
                ModSounds.play(level, at, SoundEvents.SHULKER_BULLET_HIT, 3.0F, 0.8F);
                for (LivingEntity e : Abilities.around(level, p, at, 5.0D)) {
                    Abilities.hurt(level, e, p, 16.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 120, 1));
                }
            });
        }
        return true;
    }

    // --------------------------------------------------------------- evocateur

    /**
     * Crocs de l'evocateur : un cercle magique, puis deux passes de huit lignes de crocs qui jaillissent en etoile
     * jusqu'a 26 blocs. Chaque croc fait 18 degats, catapulte les ennemis et creuse une tranchee de 3 blocs de large.
     */
    static boolean evokerFangs(ServerLevel level, ServerPlayer p) {
        final Vec3 g = p.position();
        Vec3 look = p.getLookAngle();
        final double base = Math.atan2(look.z, look.x);
        VfxPacket.of(VfxType.FANGS_RING, g).param((float) base).color(MobKind.EVOKER.color)
                .duration(FxTiming.FANG_PASS_DELAY * FxTiming.FANG_PASSES + FxTiming.FANG_STEPS + 40).send(level);
        ModSounds.play(level, g, SoundEvents.EVOKER_PREPARE_ATTACK, 5.0F, 0.7F);
        Abilities.shield(p, 100);
        for (int pass = 0; pass < FxTiming.FANG_PASSES; pass++) {
            for (int s = 0; s < FxTiming.FANG_STEPS; s++) {
                final int ps = pass;
                final int st = s;
                ServerEffects.delay(level, Math.max(1, FxTiming.fangTick(ps, st)), () -> fangRow(level, p, g, base, ps, st));
            }
        }
        return true;
    }

    private static void fangRow(ServerLevel level, ServerPlayer p, Vec3 g, double base, int pass, int step) {
        double dist = FxTiming.fangDistance(step);
        for (int k = 0; k < FxTiming.FANG_RAYS; k++) {
            double ang = FxTiming.fangAngle(base, pass, k);
            double x = g.x + Math.cos(ang) * dist;
            double z = g.z + Math.sin(ang) * dist;
            Vec3 at = PowerKit.ground(level, x, z, g.y);
            level.addFreshEntity(new EvokerFangs(level, x, at.y, z, (float) ang, 0, p));
            for (LivingEntity e : Abilities.around(level, p, at.add(0.0D, 1.0D, 0.0D), 2.2D)) {
                Abilities.hurt(level, e, p, 18.0F);
                e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.9D, 0.0D));
                e.hurtMarked = true;
            }
            if (PowerKit.destructive()) {
                Abilities.eraseSphere(level, at.add(0.0D, -0.3D, 0.0D), 1.4D);
            }
        }
        if (step % 4 == 0) {
            double ang = FxTiming.fangAngle(base, pass, 0);
            ModSounds.play(level, new Vec3(g.x + Math.cos(ang) * dist, g.y, g.z + Math.sin(ang) * dist),
                    SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.8F);
        }
    }

    // ------------------------------------------------------------------ mouton

    /**
     * Arc-en-ciel : un arc-en-ciel geant se forme vers ta visee (28 a 56 blocs). Sept impacts colores le long de
     * l'arche, un par couleur : rouge brule, orange catapulte, jaune fait tomber une vraie foudre, vert empoisonne,
     * cyan fige, bleu affaiblit, violet etourdit. Puis un final de puissance 10 au bout.
     */
    static boolean rainbow(ServerLevel level, ServerPlayer p) {
        final Vec3 start = p.position();
        Vec3 look = p.getLookAngle();
        Vec3 aim = TargetUtil.groundTarget(p, 60.0D);
        Vec3 flat = new Vec3(aim.x - start.x, 0.0D, aim.z - start.z);
        Vec3 dir = flat.lengthSqr() > 1.0E-3D ? flat : new Vec3(look.x, 0.0D, look.z);
        if (dir.lengthSqr() < 1.0E-4D) {
            return false;
        }
        dir = dir.normalize();
        double dist = Math.max(28.0D, Math.min(56.0D, flat.length()));
        final Vec3 end = PowerKit.ground(level, start.x + dir.x * dist, start.z + dir.z * dist, aim.y);
        VfxPacket.of(VfxType.RAINBOW, start).to(end).duration(FxTiming.RAINBOW_FINALE + 40).send(level);
        ModSounds.play(level, start, SoundEvents.SHEEP_AMBIENT, 5.0F, 0.6F);
        ModSounds.play(level, start, ModSounds.PULSE, 4.0F, 1.2F);
        Abilities.shield(p, FxTiming.RAINBOW_FINALE + 40);
        for (int i = 0; i < FxTiming.RAINBOW_POINTS; i++) {
            final int k = i;
            ServerEffects.delay(level, FxTiming.RAINBOW_START + k * FxTiming.RAINBOW_STEP, () -> {
                double f = FxTiming.rainbowFrac(k);
                Vec3 at = PowerKit.ground(level, start.x + (end.x - start.x) * f, start.z + (end.z - start.z) * f,
                        start.y + (end.y - start.y) * f);
                rainbowImpact(level, p, at, k);
            });
        }
        ServerEffects.delay(level, FxTiming.RAINBOW_FINALE, () -> {
            PowerKit.blast(level, p, end.add(0.0D, 0.5D, 0.0D), 10.0F, 9.0D, 13.0D, 45.0F, 3.2D);
            ModSounds.play(level, end, ModSounds.BOOM, 10.0F, 0.8F);
            level.sendParticles(ParticleTypes.END_ROD, end.x, end.y + 2.0D, end.z, 150, 5.0D, 4.0D, 5.0D, 0.3D);
        });
        return true;
    }

    private static void rainbowImpact(ServerLevel level, ServerPlayer p, Vec3 at, int k) {
        Abilities.boom(level, p, at.add(0.0D, 0.5D, 0.0D), 4.2F, 4.8D);
        ModSounds.play(level, at, ModSounds.BOOM, 5.0F, 0.9F + k * 0.07F);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.5D, at.z, 40, 1.5D, 2.0D, 1.5D, 0.2D);
        for (LivingEntity e : Abilities.around(level, p, at.add(0.0D, 1.0D, 0.0D), 7.0D)) {
            Abilities.hurt(level, e, p, 16.0F);
            Abilities.knock(e, at, 1.2D, 0.7D);
            switch (k) {
                case 0 -> e.setSecondsOnFire(12);
                case 1 -> {
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 1.6D, 0.0D));
                    e.hurtMarked = true;
                }
                case 2 -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                case 3 -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
                case 4 -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
                case 5 -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2));
                default -> e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            }
        }
        if (k == 0) {
            PowerKit.scatterFire(level, at, 6.0D, 14);
        }
        if (k == 2) {
            // jaune : une vraie foudre (c'est la meme que la foudre naturelle, elle ne sera pas capturee)
            FrozenBolts.strikeReal(level, at, p);
        }
    }

    private MobPowersMagic() {}
}
