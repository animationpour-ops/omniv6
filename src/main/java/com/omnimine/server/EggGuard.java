package com.omnimine.server;

import com.omnimine.Omnimine;
import com.omnimine.item.BedrockPickaxeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Avec la pioche en bedrock en main, l'oeuf du dragon ne se teleporte pas (ni au clic gauche, ni au clic droit) : on le
 * mine (clic gauche maintenu, voir MiningManager). Cote client ET serveur, pour que rien ne bouge visuellement.
 */
@Mod.EventBusSubscriber(modid = Omnimine.MODID)
public final class EggGuard {

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (protects(event.getEntity(), event.getLevel(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (protects(event.getEntity(), event.getLevel(), event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean protects(Player player, Level level, BlockPos pos) {
        return BedrockPickaxeItem.hasOmni(player.getMainHandItem()) && level.getBlockState(pos).is(Blocks.DRAGON_EGG);
    }

    private EggGuard() {}
}
