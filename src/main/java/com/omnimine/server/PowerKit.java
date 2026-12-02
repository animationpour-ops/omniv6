package com.omnimine.server;

import com.omnimine.OmniConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Briques communes aux pouvoirs de la v6 : explosions avec degats, zones, feu, adversaires. */
final class PowerKit {

    static boolean destructive() {
        return OmniConfig.TERRAIN_DESTRUCTION.get();
    }

    /** Point du sol a la verticale de (x, z), pres de nearY. */
    static Vec3 ground(ServerLevel level, double x, double z, double nearY) {
        return new Vec3(x, Abilities.surface(level, x, z, nearY), z);
    }

    /** Une vraie explosion, un cratere, puis des degats et un recul pour tous les etres vivants de la zone. */
    static void blast(ServerLevel level, ServerPlayer p, Vec3 at, float power, double crater, double hurtRadius,
                      float damage, double knock) {
        Abilities.boom(level, p, at, power, crater);
        for (LivingEntity e : Abilities.around(level, p, at, hurtRadius)) {
            Abilities.hurt(level, e, p, damage);
            if (knock > 0.0D) {
                Abilities.knock(e, at, knock, knock * 0.5D);
            }
        }
    }

    /** Degats et feu sur tous les etres vivants d'une zone. */
    static void scorch(ServerLevel level, ServerPlayer p, Vec3 at, double radius, float damage, int fireSeconds) {
        for (LivingEntity e : Abilities.around(level, p, at, radius)) {
            Abilities.hurt(level, e, p, damage);
            e.setSecondsOnFire(fireSeconds);
        }
    }

    /** Un enfer : explosion, cratere, degats, feu sur les victimes et sur le sol. */
    static void inferno(ServerLevel level, ServerPlayer p, Vec3 at, float power, double crater, double radius,
                        float damage, double knock, int fireTries) {
        Abilities.boom(level, p, at, power, crater);
        for (LivingEntity e : Abilities.around(level, p, at, radius)) {
            Abilities.hurt(level, e, p, damage);
            e.setSecondsOnFire(15);
            Abilities.knock(e, at, knock, knock * 0.5D);
        }
        scatterFire(level, at, crater + 3.0D, fireTries);
    }

    /** Pose du feu sur le sol d'une zone (seulement la ou il peut tenir). */
    static void scatterFire(ServerLevel level, Vec3 c, double radius, int tries) {
        if (!destructive()) {
            return;
        }
        for (int i = 0; i < tries; i++) {
            double ang = level.random.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(level.random.nextDouble()) * radius;
            double x = c.x + Math.cos(ang) * rad;
            double z = c.z + Math.sin(ang) * rad;
            BlockPos pos = BlockPos.containing(x, Abilities.surface(level, x, z, c.y), z);
            if (level.getBlockState(pos).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, pos)) {
                level.setBlock(pos, Blocks.FIRE.defaultBlockState(), 3);
            }
        }
    }

    /** Efface un cylindre de blocs : de la hauteur de base.y jusqu'a `height` blocs au-dessus (le sol en dessous reste). */
    static int eraseCylinder(ServerLevel level, Vec3 base, double radius, int height) {
        int r = (int) Math.ceil(radius);
        BlockPos c = BlockPos.containing(base);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int count = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int dy = 0; dy < height; dy++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState s = level.getBlockState(m);
                    if (Abilities.erasable(level, m, s)) {
                        Abilities.erase(level, m.immutable());
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /** Un adversaire : un monstre ou un autre joueur. */
    static boolean hostile(Entity e) {
        return e instanceof Enemy || e instanceof Player;
    }

    /** L'adversaire valide le plus proche d'un point, ou null s'il n'y en a pas dans la portee. */
    static LivingEntity nearestFoe(ServerLevel level, ServerPlayer p, Vec3 from, double range) {
        LivingEntity best = null;
        double bestDist = range * range;
        for (LivingEntity e : Abilities.around(level, p, from, range)) {
            if (!hostile(e)) {
                continue;
            }
            double d = e.position().distanceToSqr(from);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    /** Les `max` etres vivants valides les plus proches d'un point, du plus proche au plus loin. */
    static List<LivingEntity> nearest(ServerLevel level, ServerPlayer p, Vec3 from, double range, int max) {
        List<LivingEntity> all = new ArrayList<>(Abilities.around(level, p, from, range));
        all.sort((a, b) -> Double.compare(a.position().distanceToSqr(from), b.position().distanceToSqr(from)));
        return all.size() > max ? new ArrayList<>(all.subList(0, max)) : all;
    }

    private PowerKit() {}
}
