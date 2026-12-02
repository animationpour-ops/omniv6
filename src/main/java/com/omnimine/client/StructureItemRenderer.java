package com.omnimine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omnimine.Omnimine;
import com.omnimine.data.Miniatures;
import com.omnimine.data.StructureKind;
import com.omnimine.data.Thumb;
import com.omnimine.data.ThumbStates;
import com.omnimine.item.StructureItem;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dessine l'objet « Structure : X » comme une MINIATURE 3D de la structure, avec les VRAIS blocs : la vignette
 * rangee dans l'objet quand on a mine la structure (voir StructureCapture) est dessinee bloc par bloc, reduite pour
 * tenir dans le cube de l'objet. Un objet sans vignette (creatif, commande) affiche la vignette de secours de
 * {@link Miniatures}. Les transformations (inventaire, main, sol) viennent du modele JSON, comme pour un bloc.
 */
public final class StructureItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static StructureItemRenderer instance;

    /** Vignettes deja preparees, par contenu du tag (le jeu recopie souvent les piles, jamais leur contenu). */
    private final Map<CompoundTag, Prepared> cache = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CompoundTag, Prepared> eldest) {
            return size() > 32;
        }
    };
    private final Map<StructureKind, Prepared> fallbacks = new EnumMap<>(StructureKind.class);
    /** Vrai apres une erreur de lecture d'une vignette : le message n'est ecrit qu'une fois dans le journal. */
    private boolean prepareFailed;

    public static StructureItemRenderer get() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new StructureItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    private StructureItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
        super(dispatcher, models);
    }

    /** Les cases a dessiner d'une vignette : positions et etats de bloc. */
    private static final class Prepared {
        final int sx;
        final int sy;
        final int sz;
        final int count;
        final int[] pos;
        final BlockState[] states;
        /** Vrai si le dessin a deja plante une fois : on ne reessaie plus avec cette vignette. */
        boolean broken;

        Prepared(int sx, int sy, int sz, int[] pos, BlockState[] states) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
            this.pos = pos;
            this.states = states;
            this.count = states.length;
        }
    }

    private static Prepared prepare(Thumb thumb) {
        BlockState[] palette = new BlockState[thumb.palette.length];
        for (int i = 0; i < palette.length; i++) {
            BlockState s = ThumbStates.read(thumb.palette[i]);
            // seuls les blocs dessines par leur modele (pas les coffres, lits... dessines par du code) sont gardes
            palette[i] = s.isAir() || s.getRenderShape() != RenderShape.MODEL ? null : s;
        }
        int n = 0;
        for (byte cell : thumb.cells) {
            int v = cell & 0xFF;
            if (v > 0 && v <= palette.length && palette[v - 1] != null) {
                n++;
            }
        }
        int[] pos = new int[n * 3];
        BlockState[] states = new BlockState[n];
        int k = 0;
        for (int y = 0; y < thumb.sy; y++) {
            for (int z = 0; z < thumb.sz; z++) {
                for (int x = 0; x < thumb.sx; x++) {
                    int v = thumb.cells[thumb.index(x, y, z)] & 0xFF;
                    if (v > 0 && v <= palette.length && palette[v - 1] != null) {
                        pos[k * 3] = x;
                        pos[k * 3 + 1] = y;
                        pos[k * 3 + 2] = z;
                        states[k] = palette[v - 1];
                        k++;
                    }
                }
            }
        }
        return new Prepared(thumb.sx, thumb.sy, thumb.sz, pos, states);
    }

    private Prepared fallback(StructureKind kind) {
        Prepared p = fallbacks.get(kind);
        if (p == null) {
            p = prepare(Miniatures.of(kind));
            fallbacks.put(kind, p);
        }
        return p;
    }

    /** La vignette a dessiner : celle de la pile, sinon la vignette de secours de la structure. */
    private Prepared prepared(ItemStack stack, StructureKind kind) {
        CompoundTag tag = stack.getTagElement(Thumb.KEY);
        if (tag != null) {
            try {
                Prepared p = cache.get(tag);
                if (p == null) {
                    Thumb thumb = Thumb.fromTag(tag);
                    if (thumb != null) {
                        p = prepare(thumb);
                        cache.put(tag.copy(), p);
                    }
                }
                if (p != null && p.count > 0 && !p.broken) {
                    return p;
                }
            } catch (RuntimeException e) {
                // vignette illisible : on affiche la vignette de secours
                if (!prepareFailed) {
                    prepareFailed = true;
                    Omnimine.LOGGER.error("Omnimine : vignette de structure illisible, vignette de secours", e);
                }
            }
        }
        return fallback(kind);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffer,
            int light, int overlay) {
        if (!(stack.getItem() instanceof StructureItem item)) {
            return;
        }
        Prepared prep;
        try {
            prep = prepared(stack, item.kind);
        } catch (RuntimeException e) {
            // la vignette de secours elle-meme est illisible : on ne dessine rien plutot que de planter l'affichage
            if (!prepareFailed) {
                prepareFailed = true;
                Omnimine.LOGGER.error("Omnimine : miniature de secours de la structure illisible", e);
            }
            return;
        }
        if (prep.broken || prep.count == 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher blocks = mc.getBlockRenderer();
        float scale = 0.94F / Math.max(prep.sx, Math.max(prep.sy, prep.sz));

        poseStack.pushPose();
        try {
            // l'origine est le coin du cube de l'objet : on se place au centre, la vignette tient dans le cube
            poseStack.translate(0.5D, 0.5D, 0.5D);
            if (context == ItemDisplayContext.FIXED && mc.level != null) {
                // dans un cadre, la miniature tourne doucement
                poseStack.mulPose(Axis.YP.rotationDegrees((mc.level.getGameTime() + mc.getFrameTime()) * 2.0F));
            }
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-prep.sx / 2.0D, -prep.sy / 2.0D, -prep.sz / 2.0D);
            for (int i = 0; i < prep.count; i++) {
                poseStack.pushPose();
                try {
                    poseStack.translate(prep.pos[i * 3], prep.pos[i * 3 + 1], prep.pos[i * 3 + 2]);
                    blocks.renderSingleBlock(prep.states[i], poseStack, buffer, light, overlay);
                } finally {
                    poseStack.popPose();
                }
            }
        } catch (RuntimeException e) {
            prep.broken = true;
            Omnimine.LOGGER.error("Omnimine : impossible de dessiner la miniature de la structure, vignette ignoree", e);
        } finally {
            poseStack.popPose();
        }
    }
}
