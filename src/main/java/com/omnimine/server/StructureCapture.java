package com.omnimine.server;

import com.omnimine.data.StructureKind;
import com.omnimine.data.Thumb;
import com.omnimine.data.ThumbGrid;
import com.omnimine.data.ThumbStates;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Capture d'une structure minee : on lit les VRAIS blocs de la structure (les memes que StructureDissolve va retirer)
 * et on en fait une vignette, rangee dans l'objet « Structure : X ». Le client la dessine avec les vrais blocs
 * (StructureItemRenderer). Une grande structure est reduite : une case de la vignette regroupe c x c x c blocs et
 * garde le bloc dominant ; seules les cases visibles de l'exterieur sont gardees.
 * A appeler AVANT StructureDissolve.start (apres, la structure n'existe plus).
 */
public final class StructureCapture {
    /** Cases par axe visees au depart (la taille de case grandit si la vignette est trop lourde). */
    private static final int MAX_DIM = 30;
    /** Nombre maximal de cases visibles : chacune est un bloc dessine a chaque image. */
    private static final int MAX_VISIBLE = 1700;
    /** Taille maximale de la palette (les cases sont des octets : 0 = vide). */
    private static final int MAX_PALETTE = 254;

    /** La vignette de la structure, ou null si on n'a rien pu lire (le client affichera alors la vignette de secours). */
    @Nullable
    public static Thumb capture(ServerLevel level, StructureKind kind, StructureStart start) {
        Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox b = piece.getBoundingBox();
            for (int x = b.minX(); x <= b.maxX(); x++) {
                for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    m.set(x, b.minY(), z);
                    if (!level.isLoaded(m)) {
                        continue;
                    }
                    for (int y = b.minY(); y <= b.maxY(); y++) {
                        m.set(x, y, z);
                        BlockState s = level.getBlockState(m);
                        if (!StructureDissolve.isStructureBlock(kind, s) || s.getRenderShape() != RenderShape.MODEL) {
                            continue;
                        }
                        blocks.put(BlockPos.asLong(x, y, z), s);
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        minZ = Math.min(minZ, z);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                        maxZ = Math.max(maxZ, z);
                    }
                }
            }
        }
        int n = blocks.size();
        if (n < 4) {
            return null;
        }

        int[] xs = new int[n];
        int[] ys = new int[n];
        int[] zs = new int[n];
        int[] ids = new int[n];
        Map<BlockState, Integer> stateIds = new HashMap<>();
        List<BlockState> states = new ArrayList<>();
        IntArrayList weightList = new IntArrayList();
        int k = 0;
        for (Long2ObjectMap.Entry<BlockState> e : blocks.long2ObjectEntrySet()) {
            long key = e.getLongKey();
            xs[k] = BlockPos.getX(key) - minX;
            ys[k] = BlockPos.getY(key) - minY;
            zs[k] = BlockPos.getZ(key) - minZ;
            BlockState s = e.getValue();
            Integer id = stateIds.get(s);
            if (id == null) {
                id = states.size();
                stateIds.put(s, id);
                states.add(s);
                weightList.add(weightOf(s));
            }
            ids[k] = id;
            k++;
        }
        ThumbGrid grid = ThumbGrid.build(n, xs, ys, zs, ids, weightList.toIntArray(), maxX - minX + 1, maxY - minY + 1,
                maxZ - minZ + 1, MAX_DIM, MAX_VISIBLE);
        return toThumb(grid, states);
    }

    /** Les blocs pleins pesent plus lourd que les autres pour choisir le bloc dominant d'une case. */
    private static int weightOf(BlockState s) {
        try {
            return Block.isShapeFullBlock(s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) ? 3 : 1;
        } catch (RuntimeException e) {
            return 1;
        }
    }

    private static Thumb toThumb(ThumbGrid grid, List<BlockState> states) {
        // palette : un texte par etat, les plus utilises d'abord
        String[] text = new String[states.size()];
        Map<String, Integer> use = new HashMap<>();
        for (int i = 0; i < grid.dominant.length; i++) {
            if (!grid.visible[i]) {
                continue;
            }
            int id = grid.dominant[i];
            if (text[id] == null) {
                text[id] = ThumbStates.write(states.get(id));
            }
            use.merge(text[id], 1, Integer::sum);
        }
        List<String> order = new ArrayList<>(use.keySet());
        order.sort((a, b) -> {
            int diff = use.get(b) - use.get(a);
            return diff != 0 ? diff : a.compareTo(b);
        });
        String[] palette = new String[Math.min(order.size(), MAX_PALETTE)];
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> byBlock = new HashMap<>();
        for (int i = 0; i < palette.length; i++) {
            palette[i] = order.get(i);
            index.put(palette[i], i + 1);
            byBlock.putIfAbsent(blockName(palette[i]), i + 1);
        }
        // un etat rare qui ne rentre pas dans la palette est remplace par un etat du meme bloc, sinon omis
        byte[] cells = new byte[grid.dominant.length];
        for (int i = 0; i < cells.length; i++) {
            if (!grid.visible[i]) {
                continue;
            }
            String t = text[grid.dominant[i]];
            Integer idx = index.get(t);
            if (idx == null) {
                idx = byBlock.get(blockName(t));
            }
            cells[i] = (byte) (idx == null ? 0 : idx);
        }
        return new Thumb(grid.gx, grid.gy, grid.gz, palette, cells);
    }

    private static String blockName(String state) {
        int open = state.indexOf('[');
        return open < 0 ? state : state.substring(0, open);
    }

    private StructureCapture() {}
}
