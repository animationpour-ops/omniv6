package com.omnimine.data;

import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

/** Ecriture et lecture d'un etat de bloc sous forme de texte : "minecraft:oak_stairs[facing=east,half=bottom]". */
public final class ThumbStates {
    /** Proprietes sans effet sur l'apparence du bloc : on les retire pour garder une palette courte. */
    private static final Set<String> SKIP = Set.of("waterlogged", "powered", "persistent", "distance", "triggered");

    public static String write(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        StringBuilder sb = new StringBuilder(id == null ? "minecraft:air" : id.toString());
        boolean first = true;
        for (Property<?> property : state.getProperties()) {
            if (SKIP.contains(property.getName())) {
                continue;
            }
            sb.append(first ? '[' : ',');
            first = false;
            sb.append(property.getName()).append('=').append(valueName(state, property));
        }
        if (!first) {
            sb.append(']');
        }
        return sb.toString();
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /** Relit un etat ; un bloc inconnu donne de l'air, une propriete inconnue garde sa valeur par defaut. */
    public static BlockState read(String text) {
        String name = text;
        String props = null;
        int open = text.indexOf('[');
        if (open >= 0) {
            name = text.substring(0, open);
            int close = text.lastIndexOf(']');
            props = text.substring(open + 1, close > open ? close : text.length());
        }
        ResourceLocation id = ResourceLocation.tryParse(name);
        Block block = id == null ? Blocks.AIR : ForgeRegistries.BLOCKS.getValue(id);
        if (block == null) {
            block = Blocks.AIR;
        }
        BlockState state = block.defaultBlockState();
        if (props != null && !props.isEmpty()) {
            for (String pair : props.split(",")) {
                int eq = pair.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                Property<?> property = block.getStateDefinition().getProperty(pair.substring(0, eq));
                if (property != null) {
                    state = withValue(state, property, pair.substring(eq + 1));
                }
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, String value) {
        Optional<T> parsed = property.getValue(value);
        return parsed.isPresent() ? state.setValue(property, parsed.get()) : state;
    }

    private ThumbStates() {}
}
