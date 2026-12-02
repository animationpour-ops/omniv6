package com.omnimine.server;

import com.omnimine.data.MobKind;
import com.omnimine.net.FxTiming;
import com.omnimine.net.VfxPacket;
import com.omnimine.net.VfxType;
import com.omnimine.registry.ModSounds;
import com.omnimine.util.Scatter;
import com.omnimine.util.TargetUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pouvoirs des betes et de la nature (v6) : slime, ravageur, noye, poule, loup, abeille, golem de neige. */
final class MobPowersWild {

    // ------------------------------------------------------------------ slime

    /**
     * Rebonds geants : tu es catapulte trois fois de suite (de plus en plus haut et loin) et chaque atterrissage est
     * une explosion de gelatine : puissance 3,5 puis 5 puis 6,5, cratere, 20 a 36 degats, recul et lenteur.
     */
    static boolean slimeBounce(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        Vec3 dir = flat.lengthSqr() < 1.0E-3D ? Vec3.ZERO : flat.normalize();
        Abilities.shield(p, 200);
        ModSounds.play(level, p.position(), SoundEvents.SLIME_JUMP, 5.0F, 0.6F);
        ServerEffects.add(level, new BounceRun(p, dir));
        return true;
    }

    private static final class BounceRun implements ServerEffects.Timed {
        private final ServerPlayer p;
        private final Vec3 dir;
        private int age;
        private int bounce;
        private int airborne;

        BounceRun(ServerPlayer p, Vec3 dir) {
            this.p = p;
            this.dir = dir;
            launch();
        }

        private void launch() {
            double up = 1.25D + 0.3D * bounce;
            double fwd = 0.8D + 0.25D * bounce;
            p.setDeltaMovement(dir.x * fwd, up, dir.z * fwd);
            p.hurtMarked = true;
            p.fallDistance = 0.0F;
            airborne = 0;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive() || ++age > 160) {
                return true;
            }
            airborne++;
            if (airborne > 6 && p.onGround()) {
                land(level);
                bounce++;
                if (bounce >= 3) {
                    return true;
                }
                launch();
                ModSounds.play(level, p.position(), SoundEvents.SLIME_JUMP, 5.0F, 0.6F + 0.2F * bounce);
            }
            return false;
        }

        private void land(ServerLevel level) {
            double radius = 8.0D + 2.5D * bounce;
            Vec3 at = p.position();
            VfxPacket.of(VfxType.SLIME_WAVE, at).param((float) radius).color(MobKind.SLIME.color).duration(40).send(level);
            ModSounds.play(level, at, SoundEvents.SLIME_SQUISH, 6.0F, 0.5F);
            ModSounds.play(level, at, ModSounds.BOOM, 6.0F, 1.0F - 0.1F * bounce);
            Abilities.boom(level, p, at.add(0.0D, 0.3D, 0.0D), 3.5F + 1.5F * bounce, 4.0D + 1.5D * bounce);
            for (LivingEntity e : Abilities.around(level, p, at, radius)) {
                Abilities.hurt(level, e, p, 20.0F + 8.0F * bounce);
                Abilities.knock(e, at, 1.8D + 0.4D * bounce, 1.0D);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            }
        }
    }

    // --------------------------------------------------------------- ravageur

    /**
     * Charge du ravageur : tu fonces en ligne droite a 27 blocs par seconde pendant un peu plus d'une seconde. Tout
     * ce qui est devant (murs, arbres, maisons) est arrache sur 5 blocs de large et 4 de haut, les ennemis sont
     * projetes sur le cote avec 22 degats, et la charge finit par une explosion de puissance 7.
     */
    static boolean ravagerCharge(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return false;
        }
        Vec3 dir = flat.normalize();
        Vec3 start = p.position();
        Vec3 end = start.add(dir.scale(FxTiming.CHARGE_SPEED * FxTiming.CHARGE_TICKS));
        VfxPacket.of(VfxType.CHARGE, start).to(end).color(MobKind.RAVAGER.color).duration(FxTiming.CHARGE_TICKS + 36)
                .send(level);
        ModSounds.play(level, start, SoundEvents.RAVAGER_ROAR, 5.0F, 0.8F);
        Abilities.shield(p, FxTiming.CHARGE_TICKS + 50);
        ServerEffects.add(level, new ChargeRun(p, dir));
        return true;
    }

    private static final class ChargeRun implements ServerEffects.Timed {
        private final ServerPlayer p;
        private final Vec3 dir;
        private int t;

        ChargeRun(ServerPlayer p, Vec3 dir) {
            this.p = p;
            this.dir = dir;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive()) {
                return true;
            }
            t++;
            Vec3 pos = p.position();
            p.setDeltaMovement(dir.x * FxTiming.CHARGE_SPEED, 0.0D, dir.z * FxTiming.CHARGE_SPEED);
            p.hurtMarked = true;
            p.fallDistance = 0.0F;
            if (PowerKit.destructive()) {
                // un tunnel de 5 de large et 4 de haut, du niveau des pieds vers le haut (le sol reste)
                PowerKit.eraseCylinder(level, pos.add(dir.scale(3.0D)), 2.7D, 4);
            }
            Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
            for (LivingEntity e : Abilities.around(level, p, pos.add(dir.scale(2.0D)).add(0.0D, 1.0D, 0.0D), 3.8D)) {
                Abilities.hurt(level, e, p, 22.0F);
                double sg = e.position().subtract(pos).dot(side) >= 0.0D ? 1.0D : -1.0D;
                e.setDeltaMovement(dir.x * 1.2D + side.x * sg * 1.4D, 0.9D, dir.z * 1.2D + side.z * sg * 1.4D);
                e.hurtMarked = true;
            }
            if (t % 3 == 0) {
                Abilities.boom(level, p, pos.add(dir.scale(3.0D)).add(0.0D, 0.5D, 0.0D), 1.6F, 0.0D);
                ModSounds.play(level, pos, SoundEvents.RAVAGER_STEP, 3.0F, 0.8F);
            }
            if (t >= FxTiming.CHARGE_TICKS) {
                p.setDeltaMovement(dir.scale(0.3D));
                p.hurtMarked = true;
                PowerKit.blast(level, p, pos.add(dir.scale(2.0D)).add(0.0D, 0.5D, 0.0D), 7.0F, 7.0D, 12.0D, 40.0F, 2.4D);
                ModSounds.play(level, pos, ModSounds.BOOM, 10.0F, 0.7F);
                return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------------- noye

    /**
     * Raz-de-maree : un mur d'eau de 7 blocs de haut et 22 de large file devant toi sur 62 blocs. Il pousse tout
     * devant lui (24 degats), arrache tout ce qui est mou ou en bois (terre meuble, feuilles, plantes, planches,
     * troncs) et laisse un lit de riviere derriere lui.
     */
    static boolean tsunami(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return false;
        }
        Vec3 dir = flat.normalize();
        Vec3 start = p.position();
        double len = FxTiming.WAVE_START + FxTiming.WAVE_SPEED * FxTiming.WAVE_TICKS;
        Vec3 end = start.add(dir.scale(len));
        VfxPacket.of(VfxType.TSUNAMI, start).to(end).param((float) FxTiming.WAVE_HALF_WIDTH).color(MobKind.DROWNED.color)
                .duration(FxTiming.WAVE_TICKS + 24).send(level);
        ModSounds.play(level, start, SoundEvents.DROWNED_AMBIENT, 5.0F, 0.5F);
        ModSounds.play(level, start, SoundEvents.GENERIC_SPLASH, 6.0F, 0.5F);
        Abilities.shield(p, 60);
        ServerEffects.add(level, new WaveRun(p, start, dir));
        return true;
    }

    private static final class WaveRun implements ServerEffects.Timed {
        private final ServerPlayer p;
        private final Vec3 start;
        private final Vec3 dir;
        private final Vec3 side;
        private final int baseY;
        private final Set<UUID> hit = new HashSet<>();
        private int t;

        WaveRun(ServerPlayer p, Vec3 start, Vec3 dir) {
            this.p = p;
            this.start = start;
            this.dir = dir;
            this.side = new Vec3(-dir.z, 0.0D, dir.x);
            this.baseY = BlockPos.containing(start).getY();
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (t >= FxTiming.WAVE_TICKS) {
                return true;
            }
            double front = FxTiming.WAVE_START + FxTiming.WAVE_SPEED * t;
            t++;
            double half = FxTiming.WAVE_HALF_WIDTH;
            Vec3 center = start.add(dir.scale(front));
            AABB box = new AABB(center, center).inflate(half + 4.0D, 10.0D, half + 4.0D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> Abilities.validTarget(p, x))) {
                Vec3 rel = e.position().subtract(start);
                double fwd = rel.dot(dir) - front;
                double lat = rel.dot(side);
                if (Math.abs(fwd) > 3.5D || Math.abs(lat) > half) {
                    continue;
                }
                if (hit.add(e.getUUID())) {
                    Abilities.hurt(level, e, p, 24.0F);
                }
                e.setDeltaMovement(dir.x * 2.2D, 0.55D, dir.z * 2.2D);
                e.hurtMarked = true;
            }
            if (PowerKit.destructive()) {
                sweep(level, front, half);
            }
            for (int j = -4; j <= 4; j++) {
                Vec3 q = center.add(side.scale(j * half / 4.0D)).add(0.0D, 2.0D, 0.0D);
                level.sendParticles(ParticleTypes.SPLASH, q.x, q.y, q.z, 20, 0.8D, 1.5D, 0.8D, 0.3D);
            }
            if (t % 8 == 1) {
                ModSounds.play(level, center, SoundEvents.GENERIC_SPLASH, 5.0F, 0.6F);
            }
            return false;
        }

        /** Arrache ce que le mur traverse : tout ce qui est mou (durete 1 ou moins), les planches et les troncs. */
        private void sweep(ServerLevel level, double front, double half) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (double l = -half; l <= half; l += 1.0D) {
                for (double f = Math.max(front - 3.0D, FxTiming.WAVE_START); f <= front + 1.0D; f += 1.0D) {
                    int x = Mth.floor(start.x + dir.x * f + side.x * l);
                    int z = Mth.floor(start.z + dir.z * f + side.z * l);
                    for (int dy = 0; dy <= 6; dy++) {
                        m.set(x, baseY + dy, z);
                        BlockState s = level.getBlockState(m);
                        if (s.isAir() || !s.getFluidState().isEmpty() || !Abilities.erasable(level, m, s)) {
                            continue;
                        }
                        if (s.getDestroySpeed(level, m) <= 1.0F || s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS)) {
                            Abilities.erase(level, m.immutable());
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ poule

    /**
     * Pluie d'oeufs : pendant 3 secondes, 108 oeufs s'ecrasent sur 12 blocs de rayon (petite explosion et cratere
     * chacun), puis un oeuf d'or GEANT tombe au centre : puissance 12, cratere de 10 blocs, 60 degats.
     */
    static boolean eggRain(ServerLevel level, ServerPlayer p) {
        final double radius = 12.0D;
        Vec3 c = TargetUtil.groundTarget(p, 42.0D);
        VfxPacket pk = VfxPacket.of(VfxType.EGG_RAIN, c).param((float) radius).color(MobKind.CHICKEN.color)
                .duration(FxTiming.EGG_FINALE + 70);
        pk.send(level);
        final int seed = pk.seed;
        ModSounds.play(level, c, SoundEvents.CHICKEN_EGG, 6.0F, 0.6F);
        ModSounds.play(level, c, SoundEvents.CHICKEN_AMBIENT, 6.0F, 0.5F);
        Abilities.shield(p, FxTiming.EGG_FINALE + 40);
        ServerEffects.repeat(level, FxTiming.EGG_EVERY, FxTiming.EGG_WAVES, wave -> {
            for (int k = 0; k < 3; k++) {
                double[] o = Scatter.disc(seed, wave * 3 + k, radius);
                Vec3 at = PowerKit.ground(level, c.x + o[0], c.z + o[1], c.y);
                Abilities.boom(level, p, at.add(0.0D, 0.3D, 0.0D), 1.1F, 1.8D);
                for (LivingEntity e : Abilities.around(level, p, at, 3.0D)) {
                    Abilities.hurt(level, e, p, 7.0F);
                }
            }
            if (wave % 3 == 0) {
                ModSounds.play(level, c, SoundEvents.CHICKEN_EGG, 4.0F, 0.8F + level.random.nextFloat() * 0.6F);
            }
        });
        ServerEffects.delay(level, FxTiming.EGG_FINALE, () -> {
            PowerKit.blast(level, p, c.add(0.0D, 0.5D, 0.0D), 12.0F, 10.0D, 14.0D, 60.0F, 3.0D);
            ModSounds.play(level, c, ModSounds.BOOM, 10.0F, 0.6F);
            ModSounds.play(level, c, SoundEvents.CHICKEN_HURT, 8.0F, 0.5F);
        });
        return true;
    }

    // ------------------------------------------------------------------- loup

    /**
     * Meute : un hurlement (onde de choc, 10 degats, recul) et dix loups apprivoises, enrages et invulnerables
     * surgissent. Ils sont tres rapides, mordent a 18 degats et se jettent sur les ennemis les plus proches pendant
     * 14 secondes, puis disparaissent.
     */
    static boolean wolfPack(ServerLevel level, ServerPlayer p) {
        Vec3 c = p.position();
        VfxPacket.of(VfxType.BURST, c).color(MobKind.WOLF.color).param(9.0F).duration(30).send(level);
        ModSounds.play(level, c, SoundEvents.WOLF_HOWL, 8.0F, 0.8F);
        Abilities.shield(p, 60);
        for (LivingEntity e : Abilities.around(level, p, c.add(0.0D, 1.0D, 0.0D), 9.0D)) {
            Abilities.hurt(level, e, p, 10.0F);
            Abilities.knock(e, c, 1.6D, 0.7D);
        }
        ServerEffects.add(level, new PackRun(p));
        return true;
    }

    private static final class PackRun implements ServerEffects.Timed {
        private static final int COUNT = 10;
        private static final int LIFE = 280;
        private final ServerPlayer p;
        private final List<Wolf> wolves = new ArrayList<>();
        private int t;

        PackRun(ServerPlayer p) {
            this.p = p;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive()) {
                return true;
            }
            if (t == 0) {
                spawn(level);
            }
            t++;
            if (t % 10 == 0) {
                for (Wolf wolf : wolves) {
                    if (!wolf.isAlive()) {
                        continue;
                    }
                    LivingEntity target = wolf.getTarget();
                    if (target == null || !target.isAlive()) {
                        LivingEntity foe = PowerKit.nearestFoe(level, p, wolf.position(), 30.0D);
                        if (foe != null) {
                            wolf.setTarget(foe);
                        }
                    }
                }
            }
            return t >= LIFE;
        }

        private void spawn(ServerLevel level) {
            for (int i = 0; i < COUNT; i++) {
                Wolf wolf = EntityType.WOLF.create(level);
                if (wolf == null) {
                    continue;
                }
                double ang = i * Math.PI * 2.0D / COUNT;
                wolf.moveTo(p.getX() + Math.cos(ang) * 2.5D, p.getY(), p.getZ() + Math.sin(ang) * 2.5D,
                        (float) Math.toDegrees(ang), 0.0F);
                wolf.tame(p);
                wolf.setInvulnerable(true);
                AttributeInstance damage = wolf.getAttribute(Attributes.ATTACK_DAMAGE);
                if (damage != null) {
                    damage.setBaseValue(18.0D);
                }
                AttributeInstance speed = wolf.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.setBaseValue(0.5D);
                }
                wolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, LIFE + 20, 0, false, false));
                level.addFreshEntity(wolf);
                wolves.add(wolf);
            }
        }

        @Override
        public void end(ServerLevel level) {
            for (Wolf wolf : wolves) {
                if (wolf.isAlive()) {
                    level.sendParticles(ParticleTypes.POOF, wolf.getX(), wolf.getY() + 0.5D, wolf.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.05D);
                }
                wolf.discard();
            }
            wolves.clear();
        }
    }

    // --------------------------------------------------------------- abeille

    /**
     * Nuee d'abeilles : une nuee colle aux cinq cibles les plus proches de ta visee (ou se pose sur le point vise s'il
     * n'y en a pas) pendant 5 secondes : 9 degats tous les quarts de seconde plus du poison, et quand une cible
     * tombe la nuee passe a la suivante. Chaque nuee finit par exploser.
     */
    static boolean beeSwarm(ServerLevel level, ServerPlayer p) {
        Vec3 aim = TargetUtil.targetPoint(p, 40.0D);
        List<LivingEntity> foes = PowerKit.nearest(level, p, aim, 30.0D, 5);
        ModSounds.play(level, aim, SoundEvents.BEE_LOOP_AGGRESSIVE, 5.0F, 0.8F);
        ModSounds.play(level, p.position(), SoundEvents.BEE_STING, 3.0F, 0.7F);
        Abilities.shield(p, 130);
        ServerEffects.add(level, new SwarmRun(p, aim, foes));
        return true;
    }

    private static final class SwarmRun implements ServerEffects.Timed {
        private static final int TOTAL = 100;
        private final ServerPlayer p;
        private final Vec3 aim;
        private final List<LivingEntity> targets;
        private int t;

        SwarmRun(ServerPlayer p, Vec3 aim, List<LivingEntity> foes) {
            this.p = p;
            this.aim = aim;
            this.targets = new ArrayList<>(foes);
        }

        private void swarmOn(ServerLevel level, LivingEntity e, int ticks) {
            VfxPacket.of(VfxType.BEE_SWARM, e.position()).follow(e).param(2.6F).color(MobKind.BEE.color)
                    .duration(Math.max(10, ticks)).send(level);
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (!p.isAlive()) {
                return true;
            }
            if (t == 0) {
                if (targets.isEmpty()) {
                    VfxPacket.of(VfxType.BEE_SWARM, aim).param(7.0F).color(MobKind.BEE.color).duration(TOTAL + 5).send(level);
                } else {
                    for (LivingEntity e : targets) {
                        swarmOn(level, e, TOTAL + 5);
                    }
                }
            }
            t++;
            if (t % 5 == 0) {
                pulse(level);
            }
            return t >= TOTAL;
        }

        private void pulse(ServerLevel level) {
            if (targets.isEmpty()) {
                for (LivingEntity e : Abilities.around(level, p, aim, 7.5D)) {
                    sting(level, e);
                }
                return;
            }
            for (int i = targets.size() - 1; i >= 0; i--) {
                LivingEntity e = targets.get(i);
                if (!e.isAlive()) {
                    VfxPacket.cancel(VfxType.BEE_SWARM, 0, e.position()).follow(e).send(level);
                    targets.remove(i);
                    LivingEntity next = nextFoe(level, e.position());
                    if (next != null) {
                        targets.add(next);
                        swarmOn(level, next, TOTAL - t + 5);
                    }
                    continue;
                }
                sting(level, e);
            }
        }

        private LivingEntity nextFoe(ServerLevel level, Vec3 from) {
            for (LivingEntity c : PowerKit.nearest(level, p, from, 25.0D, 6)) {
                if (!targets.contains(c)) {
                    return c;
                }
            }
            return null;
        }

        private void sting(ServerLevel level, LivingEntity e) {
            Abilities.hurt(level, e, p, 9.0F);
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
            if (t % 20 == 0) {
                ModSounds.play(level, e.position(), SoundEvents.BEE_STING, 2.5F, 1.0F);
            }
        }

        @Override
        public void end(ServerLevel level) {
            if (t < TOTAL) {
                return;
            }
            if (targets.isEmpty()) {
                PowerKit.blast(level, p, aim.add(0.0D, 0.5D, 0.0D), 3.0F, 4.0D, 8.0D, 20.0F, 1.5D);
                return;
            }
            for (LivingEntity e : targets) {
                if (e.isAlive()) {
                    PowerKit.blast(level, p, e.position().add(0.0D, 0.5D, 0.0D), 2.6F, 3.0D, 4.0D, 20.0F, 1.2D);
                }
            }
        }
    }

    // ------------------------------------------------------------ golem de neige

    /**
     * Blizzard : une tempete de 18 blocs de rayon autour de toi pendant 5 secondes. Les ennemis gelent (lenteur IV,
     * 5 degats toutes les demi-secondes), l'eau devient glace, la lave obsidienne, le feu s'eteint et le sol se couvre
     * de neige. 24 pics de glace de 4 a 9 blocs jaillissent (20 degats et catapulte), puis se brisent.
     */
    static boolean blizzard(ServerLevel level, ServerPlayer p) {
        final double radius = 18.0D;
        final Vec3 c = p.position();
        VfxPacket pk = VfxPacket.of(VfxType.BLIZZARD, c).param((float) radius).color(MobKind.SNOW_GOLEM.color)
                .duration(FxTiming.BLIZZARD_TOTAL);
        pk.send(level);
        final int seed = pk.seed;
        ModSounds.play(level, c, ModSounds.WHIRL, 6.0F, 0.6F);
        ModSounds.play(level, c, SoundEvents.SNOW_BREAK, 5.0F, 0.6F);
        final int pulses = FxTiming.BLIZZARD_WIND / 10;
        ServerEffects.repeat(level, 10, pulses, i -> freezePulse(level, p, c, radius, i, pulses));
        for (int i = 0; i < FxTiming.BLIZZARD_SPIKES; i++) {
            final int k = i;
            ServerEffects.delay(level, FxTiming.BLIZZARD_SPIKE_START + k * FxTiming.BLIZZARD_SPIKE_STEP,
                    () -> spike(level, p, c, seed, k, radius));
        }
        return true;
    }

    private static void freezePulse(ServerLevel level, ServerPlayer p, Vec3 c, double radius, int pulse, int total) {
        for (LivingEntity e : Abilities.around(level, p, c, radius)) {
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), 260));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
            Abilities.hurt(level, e, p, 5.0F);
        }
        if (PowerKit.destructive()) {
            freezeGround(level, c, radius * pulse / total, radius * (pulse + 1) / total);
        }
    }

    /** Gele le sol de l'anneau entre r0 et r1 : eau en glace, lave en obsidienne, feu eteint, neige par terre. */
    private static void freezeGround(ServerLevel level, Vec3 c, double r0, double r1) {
        int r = (int) Math.ceil(r1);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 > r1 * r1 || d2 < r0 * r0) {
                    continue;
                }
                double x = c.x + dx;
                double z = c.z + dz;
                BlockPos top = BlockPos.containing(x, Abilities.surface(level, x, z, c.y), z);
                BlockPos below = top.below();
                BlockState bs = level.getBlockState(below);
                BlockState at = level.getBlockState(top);
                if (bs.is(Blocks.WATER) && bs.getFluidState().isSource()) {
                    level.setBlock(below, Blocks.ICE.defaultBlockState(), 3);
                } else if (bs.is(Blocks.LAVA)) {
                    level.setBlock(below, bs.getFluidState().isSource() ? Blocks.OBSIDIAN.defaultBlockState()
                            : Blocks.COBBLESTONE.defaultBlockState(), 3);
                } else if (at.is(Blocks.FIRE)) {
                    Abilities.erase(level, top);
                } else if (at.isAir() && bs.getFluidState().isEmpty() && Blocks.SNOW.defaultBlockState().canSurvive(level, top)) {
                    level.setBlock(top, Blocks.SNOW.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Un pic de glace jaillit du sol (a l'endroit et a la hauteur que le dessin montre), puis se brise. */
    private static void spike(ServerLevel level, ServerPlayer p, Vec3 c, int seed, int k, double radius) {
        double[] o = Scatter.disc(seed, k, radius);
        Vec3 g = PowerKit.ground(level, c.x + o[0], c.z + o[1], c.y);
        int height = (int) Math.round(FxTiming.spikeHeight(seed, k));
        BlockPos base = BlockPos.containing(g.x, g.y, g.z);
        for (LivingEntity e : Abilities.around(level, p, g.add(0.0D, 1.5D, 0.0D), 3.4D)) {
            Abilities.hurt(level, e, p, 20.0F);
            e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 1.1D, 0.0D));
            e.hurtMarked = true;
            e.setTicksFrozen(300);
        }
        ModSounds.play(level, g, SoundEvents.GLASS_BREAK, 3.0F, 0.6F);
        final List<BlockPos> made = new ArrayList<>();
        for (int dy = 0; dy < height; dy++) {
            BlockPos q = base.above(dy);
            placeIce(level, q, dy >= height - 2 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE, made);
            if (dy < height / 3) {
                placeIce(level, q.offset(1, 0, 0), Blocks.ICE, made);
                placeIce(level, q.offset(-1, 0, 0), Blocks.ICE, made);
                placeIce(level, q.offset(0, 0, 1), Blocks.ICE, made);
                placeIce(level, q.offset(0, 0, -1), Blocks.ICE, made);
            }
        }
        ServerEffects.delay(level, FxTiming.BLIZZARD_SPIKE_LIFE, () -> {
            for (BlockPos q : made) {
                BlockState cur = level.getBlockState(q);
                if (cur.is(Blocks.PACKED_ICE) || cur.is(Blocks.BLUE_ICE) || cur.is(Blocks.ICE)) {
                    level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
                }
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE, g.x, g.y + height * 0.5D, g.z, 30, 1.0D, height * 0.4D, 1.0D, 0.05D);
            ModSounds.play(level, g, SoundEvents.GLASS_BREAK, 2.0F, 0.8F);
        });
    }

    /** Pose un bloc de glace la ou c'est libre (air ou neige) et qu'aucun etre vivant n'y est coince. */
    private static void placeIce(ServerLevel level, BlockPos q, Block block, List<BlockPos> made) {
        BlockState cur = level.getBlockState(q);
        if (!(cur.isAir() || cur.is(Blocks.SNOW))) {
            return;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty()) {
            return;
        }
        level.setBlock(q, block.defaultBlockState(), 3);
        made.add(q);
    }

    private MobPowersWild() {}
}
