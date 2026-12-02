package com.omnimine.server;

import com.omnimine.Omnimine;
import com.omnimine.enchant.InventoryBreakerEnchantment;
import com.omnimine.registry.ModSounds;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * Fin de la video : l'inventaire vient d'etre brise (cote client), le serveur tue le joueur. Le type de degats
 * omnimine:inventory_break (data/omnimine/damage_type) passe l'armure, les effets, le totem et le mode creatif, et
 * affiche "<joueur> a brise son propre inventaire".
 */
public final class InventoryBreak {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(Omnimine.MODID, "inventory_break"));

    /** Appele par le paquet du client. Seul un joueur qui tient une pioche Inventory Breaker peut mourir ainsi. */
    public static void kill(ServerPlayer player) {
        if (!player.isAlive() || !InventoryBreakerEnchantment.has(player.getMainHandItem())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        DamageSource source = damageSource(level);
        ModSounds.play(level, player.position(), SoundEvents.GLASS_BREAK, 2.0F, 0.7F);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY(0.5D), player.getZ(), 10, 0.5D, 0.7D,
                0.5D, 0.0D);
        player.hurt(source, Float.MAX_VALUE);
        if (player.isAlive()) {
            player.kill();
        }
    }

    private static DamageSource damageSource(ServerLevel level) {
        Optional<Holder.Reference<DamageType>> type =
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(DAMAGE);
        if (type.isPresent()) {
            return new DamageSource(type.get());
        }
        return level.damageSources().genericKill();
    }

    private InventoryBreak() {}
}
