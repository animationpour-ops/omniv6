package com.omnimine.enchant;

import com.omnimine.registry.ModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Inventory Breaker : porte par la pioche en bois qui sort de l'oeuf special. Inventaire ouvert (E), maintiens le clic
 * gauche : l'inventaire se fissure, se brise et te tue (fin de la video). L'inventaire n'est pas detruit pour de vrai :
 * tout se passe a l'ecran, seule la mort est reelle.
 */
public class InventoryBreakerEnchantment extends Enchantment {

    public InventoryBreakerEnchantment() {
        super(Enchantment.Rarity.VERY_RARE, EnchantmentCategory.DIGGER, new EquipmentSlot[] {EquipmentSlot.MAINHAND});
    }

    @Override
    public int getMinCost(int level) {
        return 40;
    }

    @Override
    public int getMaxCost(int level) {
        return 70;
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return stack.getItem() instanceof PickaxeItem;
    }

    @Override
    public boolean isTreasureOnly() {
        return true;
    }

    @Override
    public boolean isDiscoverable() {
        return false;
    }

    @Override
    public boolean isTradeable() {
        return false;
    }

    @Override
    public boolean isAllowedOnBooks() {
        return false;
    }

    // ---- aides ----

    /** La pioche en bois enchantee qui sort de l'oeuf. */
    public static ItemStack pickaxe() {
        ItemStack stack = new ItemStack(Items.WOODEN_PICKAXE);
        stack.enchant(ModEnchantments.INVENTORY_BREAKER.get(), 1);
        return stack;
    }

    /** Cet objet porte-t-il Inventory Breaker ? */
    public static boolean has(ItemStack stack) {
        return !stack.isEmpty()
                && EnchantmentHelper.getItemEnchantmentLevel(ModEnchantments.INVENTORY_BREAKER.get(), stack) > 0;
    }
}
