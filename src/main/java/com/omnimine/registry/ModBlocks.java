package com.omnimine.registry;

import com.omnimine.Omnimine;
import com.omnimine.block.SpecialEggBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Omnimine.MODID);

    /** L'oeuf du dragon mine : meme dessin, mais il ne se teleporte pas et il eclot. */
    public static final RegistryObject<Block> SPECIAL_EGG = BLOCKS.register("special_egg",
            () -> new SpecialEggBlock(BlockBehaviour.Properties.copy(Blocks.DRAGON_EGG)));

    private ModBlocks() {}
}
