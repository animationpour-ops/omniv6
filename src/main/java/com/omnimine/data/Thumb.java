package com.omnimine.data;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * Vignette d'une structure : une petite grille de blocs. Elle est rangee dans le NBT de l'objet « Structure : X »
 * (cle {@link #KEY}) et le client la dessine avec les VRAIS blocs (voir StructureItemRenderer).
 *
 * <p>Chaque case vaut 0 (vide) ou l'indice + 1 d'un etat de bloc de la palette (ex.
 * "minecraft:oak_stairs[facing=east,half=bottom]"). Position de la case (x, y, z) : (y * sz + z) * sx + x ; x vers
 * l'est, y vers le haut, z vers le sud (axes du monde).
 */
public final class Thumb {
    /** Nom du tag, dans le NBT de l'objet, qui contient la vignette. */
    public static final String KEY = "OmniThumb";
    /** Taille maximale acceptee a la lecture (protege contre un NBT corrompu). */
    public static final int MAX_DIM = 64;

    public final int sx;
    public final int sy;
    public final int sz;
    public final String[] palette;
    public final byte[] cells;

    public Thumb(int sx, int sy, int sz, String[] palette, byte[] cells) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.palette = palette;
        this.cells = cells;
    }

    public int index(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", sx);
        tag.putInt("Y", sy);
        tag.putInt("Z", sz);
        ListTag list = new ListTag();
        for (String entry : palette) {
            list.add(StringTag.valueOf(entry));
        }
        tag.put("P", list);
        tag.putByteArray("C", cells);
        return tag;
    }

    /** Relit une vignette ; null si le tag est absent ou incoherent. */
    @Nullable
    public static Thumb fromTag(@Nullable CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        int sx = tag.getInt("X");
        int sy = tag.getInt("Y");
        int sz = tag.getInt("Z");
        if (sx < 1 || sy < 1 || sz < 1 || sx > MAX_DIM || sy > MAX_DIM || sz > MAX_DIM) {
            return null;
        }
        byte[] cells = tag.getByteArray("C");
        if (cells.length != sx * sy * sz) {
            return null;
        }
        ListTag list = tag.getList("P", Tag.TAG_STRING);
        String[] palette = new String[list.size()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = list.getString(i);
        }
        return new Thumb(sx, sy, sz, palette, cells);
    }
}
