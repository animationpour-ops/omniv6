package com.omnimine.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** L'oeuf special : l'oeuf du dragon mine avec la pioche en bedrock. Pose, il eclot. Aucune description. */
public class SpecialEggItem extends BlockItem {
    public SpecialEggItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
