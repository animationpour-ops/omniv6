package com.omnimine.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Petits dessins 2D pour les ecrans (cracks de l'inventaire, eclats) : quads colores, quads textures tournes et lignes
 * epaisses, tous envoyes en UN SEUL appel de dessin (beaucoup plus rapide que des centaines de fill()).
 * Utilisation : prepare(), new GuiFx(matrice), colors() / texture(...), quad / line / texQuad, flush(), restore().
 */
final class GuiFx {
    private static final int NONE = 0;
    private static final int COLOR = 1;
    private static final int TEXTURE = 2;

    /** Vrai tant qu'un lot est ouvert dans le Tesselator partage (pour pouvoir le refermer apres une erreur). */
    private static boolean open;

    private final Matrix4f matrix;
    private final BufferBuilder buffer = Tesselator.getInstance().getBuilder();
    private int mode = NONE;

    GuiFx(Matrix4f matrix) {
        this.matrix = matrix;
    }

    /** Etat de dessin pour passer par-dessus tout l'ecran : ni profondeur ni culling, melange normal. */
    static void prepare() {
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    static void restore() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    /**
     * Apres une erreur de dessin : referme le lot reste ouvert dans le Tesselator partage (sinon tout le reste du jeu
     * planterait avec "Already building") et remet l'etat de dessin normal.
     */
    static void abort() {
        if (open) {
            open = false;
            try {
                Tesselator.getInstance().getBuilder().end().release();
            } catch (Throwable ignored) {
                // rien de plus a faire : on a fait ce qu'on pouvait
            }
        }
        restore();
    }

    /** Les prochains dessins sont des quads colores. */
    void colors() {
        if (mode != COLOR) {
            flush();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            open = true;
            mode = COLOR;
        }
    }

    /** Les prochains dessins sont des quads textures (alpha = transparence de l'ensemble). */
    void texture(ResourceLocation texture, float alpha) {
        flush();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        open = true;
        mode = TEXTURE;
    }

    /** Envoie ce qui a ete accumule. */
    void flush() {
        if (mode != NONE) {
            mode = NONE;
            open = false;
            BufferUploader.drawWithShader(buffer.end());
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Quad colore (ARGB), centre en (cx, cy), demi-tailles hw / hh, tourne de rot radians. */
    void quad(float cx, float cy, float hw, float hh, float rot, int argb) {
        colors();
        float c = (float) Math.cos(rot);
        float s = (float) Math.sin(rot);
        int a = (argb >>> 24) & 255;
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        colored(cx + (-hw) * c - (-hh) * s, cy + (-hw) * s + (-hh) * c, r, g, b, a);
        colored(cx + hw * c - (-hh) * s, cy + hw * s + (-hh) * c, r, g, b, a);
        colored(cx + hw * c - hh * s, cy + hw * s + hh * c, r, g, b, a);
        colored(cx + (-hw) * c - hh * s, cy + (-hw) * s + hh * c, r, g, b, a);
    }

    /** Trait epais (ARGB) de (x0, y0) a (x1, y1), demi-largeur half. */
    void line(float x0, float y0, float x1, float y1, float half, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01F) {
            return;
        }
        colors();
        float nx = -dy / len * half;
        float ny = dx / len * half;
        int a = (argb >>> 24) & 255;
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        colored(x0 + nx, y0 + ny, r, g, b, a);
        colored(x1 + nx, y1 + ny, r, g, b, a);
        colored(x1 - nx, y1 - ny, r, g, b, a);
        colored(x0 - nx, y0 - ny, r, g, b, a);
    }

    /** Quad texture (a appeler apres texture(...)), uv de (u0, v0) a (u1, v1). */
    void texQuad(float cx, float cy, float hw, float hh, float rot, float u0, float v0, float u1, float v1) {
        float c = (float) Math.cos(rot);
        float s = (float) Math.sin(rot);
        textured(cx + (-hw) * c - (-hh) * s, cy + (-hw) * s + (-hh) * c, u0, v0);
        textured(cx + hw * c - (-hh) * s, cy + hw * s + (-hh) * c, u1, v0);
        textured(cx + hw * c - hh * s, cy + hw * s + hh * c, u1, v1);
        textured(cx + (-hw) * c - hh * s, cy + (-hw) * s + hh * c, u0, v1);
    }

    private void colored(float x, float y, int r, int g, int b, int a) {
        buffer.vertex(matrix, x, y, 0.0F).color(r, g, b, a).endVertex();
    }

    private void textured(float x, float y, float u, float v) {
        buffer.vertex(matrix, x, y, 0.0F).uv(u, v).endVertex();
    }
}
