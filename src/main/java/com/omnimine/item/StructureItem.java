package com.omnimine.item;

import com.omnimine.data.StructureKind;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Une structure minee. Seule elle ne sert a rien : il faut la craft (au centre, entouree de 8 blocs correspondants).
 * Elle s'affiche comme une miniature 3D de la VRAIE structure minee (voir StructureItemRenderer).
 */
public class StructureItem extends Item {
    public final StructureKind kind;

    public StructureItem(StructureKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    /** Le rendu 3D n'est cree que cote client, au premier affichage de l'objet. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.omnimine.client.StructureItemRenderer.get();
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.omnimine.structure_useless").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.omnimine.structure_craft",
                Component.translatable(kind.surround.get().getDescriptionId())).withStyle(ChatFormatting.DARK_AQUA));
    }
}
