package com.omnimine.registry;

import com.mojang.serialization.Codec;
import com.omnimine.Omnimine;
import com.omnimine.loot.AddBreakerBookModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Modificateurs de butin globaux du mod (le livre Bedrock Breaker dans les forges de village). */
public final class ModLoot {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Omnimine.MODID);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> ADD_BREAKER_BOOK =
            MODIFIERS.register("add_breaker_book", AddBreakerBookModifier.CODEC);

    private ModLoot() {}
}
