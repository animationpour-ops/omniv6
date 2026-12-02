package com.omnimine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omnimine.Omnimine;
import com.omnimine.net.InventoryBrokenPacket;
import com.omnimine.net.ModNetwork;
import com.omnimine.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * L'inventaire eclate : le panneau se casse en morceaux (le vrai dessin de l'inventaire, decoupe), les objets des cases
 * sont projetes, l'ecran s'assombrit, puis le client dit au serveur de tuer le joueur (fin de la video). Rien n'est
 * vraiment detruit : ce n'est qu'un decor d'ecran.
 */
public class InventoryShatterScreen extends Screen {
    private static final ResourceLocation INVENTORY =
            new ResourceLocation("minecraft", "textures/gui/container/inventory.png");
    private static final int COLS = 11;
    private static final int ROWS = 10;
    /** Tick auquel on demande la mort au serveur (l'ecran est alors presque noir). */
    private static final int KILL_AT = 40;
    /** Si rien ne s'est passe (serveur qui refuse), on rend la main. */
    private static final int GIVE_UP = 140;

    private static class Piece {
        float x;
        float y;
        float vx;
        float vy;
        float rot;
        float vrot;
    }

    private static final class Shard extends Piece {
        int sx;
        int sy;
        int w;
        int h;
    }

    private static final class Flying extends Piece {
        ItemStack stack;
    }

    private final Random rand = new Random();
    private final boolean textured;
    private final Shard[] shards = new Shard[COLS * ROWS];
    private final List<Flying> items = new ArrayList<>();
    private int age;
    private boolean sent;
    /** Vrai si le dessin des morceaux a plante : on les saute, le reste (fond noir, objets, texte, mort) continue. */
    private boolean fxBroken;

    /** hitX / hitY : le point de frappe (les morceaux sont projetes a partir de la). */
    public InventoryShatterScreen(AbstractContainerScreen<?> src, float hitX, float hitY) {
        super(Component.empty());
        int left = src.getGuiLeft();
        int top = src.getGuiTop();
        int panelW = src.getXSize();
        int panelH = src.getYSize();
        this.textured = src instanceof InventoryScreen && panelW == 176 && panelH == 166;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Shard s = new Shard();
                int x0 = c * panelW / COLS;
                int x1 = (c + 1) * panelW / COLS;
                int y0 = r * panelH / ROWS;
                int y1 = (r + 1) * panelH / ROWS;
                s.sx = x0;
                s.sy = y0;
                s.w = x1 - x0;
                s.h = y1 - y0;
                s.x = left + x0 + s.w / 2.0F;
                s.y = top + y0 + s.h / 2.0F;
                kick(s, hitX, hitY, 6.5F);
                shards[r * COLS + c] = s;
            }
        }
        for (Slot slot : src.getMenu().slots) {
            if (slot.hasItem()) {
                Flying f = new Flying();
                f.stack = slot.getItem().copy();
                f.x = left + slot.x + 8.0F;
                f.y = top + slot.y + 8.0F;
                kick(f, hitX, hitY, 8.0F);
                items.add(f);
            }
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GLASS_BREAK, 0.8F, 1.0F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GLASS_BREAK, 0.55F, 1.0F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.BOOM.get(), 0.7F, 1.0F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDER_DRAGON_GROWL, 0.9F, 1.0F));
    }

    /** Projette une piece loin du point de frappe, avec un peu de hasard et un petit saut vers le haut. */
    private void kick(Piece p, float hitX, float hitY, float power) {
        float dx = p.x - hitX;
        float dy = p.y - hitY;
        float d = Math.max(8.0F, (float) Math.sqrt(dx * dx + dy * dy));
        float k = power * (0.6F + rand.nextFloat() * 0.9F);
        p.vx = dx / d * k + (rand.nextFloat() - 0.5F) * 2.0F;
        p.vy = dy / d * k - 1.5F + (rand.nextFloat() - 0.5F) * 2.0F;
        p.vrot = (rand.nextFloat() - 0.5F) * 0.5F;
    }

    private static void move(Piece p) {
        p.vy += 0.55F;
        p.x += p.vx;
        p.y += p.vy;
        p.vx *= 0.99F;
        p.rot += p.vrot;
    }

    @Override
    public void tick() {
        age++;
        for (Shard s : shards) {
            move(s);
        }
        for (Flying f : items) {
            move(f);
        }
        if (age == KILL_AT && !sent) {
            sent = true;
            ModNetwork.CHANNEL.sendToServer(new InventoryBrokenPacket());
        }
        if (age >= GIVE_UP) {
            this.onClose();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float t = age + partial;
        // le fond s'assombrit
        int dark = (int) (Math.min(1.0F, t / 24.0F) * 240.0F);
        g.fill(0, 0, this.width, this.height, dark << 24);

        // les morceaux du panneau
        float fade = t < 16.0F ? 1.0F : Math.max(0.0F, 1.0F - (t - 16.0F) / 18.0F);
        if (fade > 0.01F && !fxBroken) {
            try {
                GuiFx.prepare();
                GuiFx fx = new GuiFx(g.pose().last().pose());
                if (textured) {
                    fx.texture(INVENTORY, fade);
                    for (Shard s : shards) {
                        fx.texQuad(s.x + s.vx * partial, s.y + s.vy * partial, s.w / 2.0F, s.h / 2.0F,
                                s.rot + s.vrot * partial, s.sx / 256.0F, s.sy / 256.0F, (s.sx + s.w) / 256.0F,
                                (s.sy + s.h) / 256.0F);
                    }
                } else {
                    int alpha = ((int) (fade * 255.0F)) << 24;
                    for (Shard s : shards) {
                        float px = s.x + s.vx * partial;
                        float py = s.y + s.vy * partial;
                        float rr = s.rot + s.vrot * partial;
                        fx.quad(px, py, s.w / 2.0F, s.h / 2.0F, rr, alpha | 0x373737);
                        fx.quad(px, py, s.w / 2.0F - 1.0F, s.h / 2.0F - 1.0F, rr, alpha | 0xC6C6C6);
                    }
                }
                fx.flush();
                GuiFx.restore();
            } catch (Throwable e) {
                fxBroken = true;
                GuiFx.abort();
                Omnimine.LOGGER.error("Omnimine : dessin des morceaux de l'inventaire impossible, on continue sans", e);
            }
        }

        // les objets des cases, projetes
        PoseStack pose = g.pose();
        for (Flying f : items) {
            pose.pushPose();
            pose.translate(f.x + f.vx * partial, f.y + f.vy * partial, 200.0F);
            pose.mulPose(Axis.ZP.rotation(f.rot + f.vrot * partial));
            g.renderItem(f.stack, -8, -8);
            pose.popPose();
        }

        // flash blanc a l'impact
        if (t < 7.0F) {
            int a = (int) ((1.0F - t / 7.0F) * 255.0F);
            g.fill(0, 0, this.width, this.height, (a << 24) | 0xFFFFFF);
        }

        // le message, qui apparait
        if (t > 12.0F) {
            float f = Math.min(1.0F, (t - 12.0F) / 14.0F);
            int a = Math.max(5, (int) (f * 255.0F));
            pose.pushPose();
            pose.translate(this.width / 2.0F, this.height / 2.0F - 10.0F, 300.0F);
            pose.scale(2.0F, 2.0F, 1.0F);
            g.drawCenteredString(this.font, Component.translatable("message.omnimine.inventory_broken"), 0, 0,
                    (a << 24) | 0xFF5555);
            pose.popPose();
        }
    }
}
