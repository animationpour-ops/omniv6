package com.omnimine.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.omnimine.item.BedrockPickaxeItem;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/**
 * Modificateur de butin global : ajoute A COUP SUR un livre Bedrock Breaker dans le coffre d'une forge de village.
 * Les tables concernees sont choisies dans data/omnimine/loot_modifiers/*.json (condition forge:loot_table_id).
 */
public class AddBreakerBookModifier extends LootModifier {
    public static final Supplier<Codec<AddBreakerBookModifier>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, AddBreakerBookModifier::new)));

    public AddBreakerBookModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        loot.add(BedrockPickaxeItem.breakerBook());
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
