package com.omnimine.registry;

import com.omnimine.Omnimine;
import com.omnimine.enchant.BedrockBreakerEnchantment;
import com.omnimine.enchant.InventoryBreakerEnchantment;
import com.omnimine.enchant.OmniMiningEnchantment;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, Omnimine.MODID);

    /** Omni Mining : present d'office sur la pioche en bedrock (mobs, ciel, eclairs, structures). */
    public static final RegistryObject<Enchantment> OMNI_MINING =
            ENCHANTMENTS.register("omni_mining", OmniMiningEnchantment::new);

    /** Bedrock Breaker : pioche en diamant / netherite capable de miner le bedrock. */
    public static final RegistryObject<Enchantment> BEDROCK_BREAKER =
            ENCHANTMENTS.register("bedrock_breaker", BedrockBreakerEnchantment::new);

    /** Inventory Breaker : sur la pioche en bois de l'oeuf special, elle permet de miner (et briser) l'inventaire. */
    public static final RegistryObject<Enchantment> INVENTORY_BREAKER =
            ENCHANTMENTS.register("inventory_breaker", InventoryBreakerEnchantment::new);

    private ModEnchantments() {}
}
