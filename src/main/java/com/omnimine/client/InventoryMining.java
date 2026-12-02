package com.omnimine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omnimine.OmniConfig;
import com.omnimine.Omnimine;
import com.omnimine.enchant.InventoryBreakerEnchantment;
import com.omnimine.net.InventoryBrokenPacket;
import com.omnimine.net.ModNetwork;
import com.omnimine.registry.ModSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * Minage de l'inventaire (pioche Inventory Breaker). Inventaire ouvert (E), clic gauche MAINTENU sur le panneau : la
 * pioche frappe l'ecran, le panneau tremble, des eclats volent, et les fissures de minage vanilla (destroy_stage 0 a 9)
 * se posent sur tout le panneau (uniquement les images du jeu : aucune fissure dessinee). Relacher = tout repart de
 * zero. A 100 %, InventoryShatterScreen fait eclater l'inventaire puis demande au serveur de tuer le joueur. Rien n'est
 * vraiment detruit : tout se passe a l'ecran.
 */
@Mod.EventBusSubscriber(modid = Omnimine.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class InventoryMining {
    private static final ResourceLocation[] STAGES = new ResourceLocation[10];
    private static final Random RAND = new Random();

    static {
        for (int i = 0; i < STAGES.length; i++) {
            STAGES[i] = new ResourceLocation("minecraft", "textures/block/destroy_stage_" + i + ".png");
        }
    }

    /** Un eclat du panneau projete par un coup. */
    private static final class Debris {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        int life;
        int max;
        int color;
    }

    private static boolean down;
    private static AbstractContainerScreen<?> tracked;
    private static float progress;
    private static int age;
    private static int step;
    private static float originX;
    private static float originY;
    private static int mouseX;
    private static int mouseY;
    private static float pulse;
    private static float shakeX;
    private static float shakeY;
    private static boolean shaking;
    /** Passe a vrai si un dessin a plante : on coupe les effets visuels, mais le minage et la mort continuent. */
    private static boolean fxBroken;
    private static final List<Debris> DEBRIS = new ArrayList<>();

    private static boolean canMine() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.isAlive() && InventoryBreakerEnchantment.has(p.getMainHandItem());
    }

    private static boolean inside(AbstractContainerScreen<?> screen, double x, double y) {
        return x >= screen.getGuiLeft() && x < screen.getGuiLeft() + screen.getXSize()
                && y >= screen.getGuiTop() && y < screen.getGuiTop() + screen.getYSize();
    }

    // ----------------------------------------------------------------- entrees

    /** Clic gauche sur le panneau avec la pioche : on mine (le clic n'atteint pas l'inventaire). */
    @SubscribeEvent
    public static void onPress(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !canMine()) {
            return;
        }
        if (!inside(screen, event.getMouseX(), event.getMouseY())) {
            return;
        }
        event.setCanceled(true);
        if (!down) {
            begin(screen, (float) event.getMouseX(), (float) event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getButton() == 0 && down) {
            event.setCanceled(true);
            reset();
        }
    }

    private static void begin(AbstractContainerScreen<?> screen, float x, float y) {
        down = true;
        tracked = screen;
        progress = 0.0F;
        age = 0;
        step = 0;
        pulse = 1.0F;
        originX = x;
        originY = y;
    }

    private static void reset() {
        down = false;
        tracked = null;
        progress = 0.0F;
        age = 0;
        step = 0;
    }

    // -------------------------------------------------------------------- tick

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        tickDebris();
        if (!down) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // MouseHandler.isLeftPressed() n'est mis a jour QUE sans ecran ouvert : on interroge GLFW directement
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen != tracked || !canMine()
                || GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            reset();
            return;
        }
        pulse *= 0.62F;
        if (inside(screen, mouseX, mouseY)) {
            progress += 1.0F / Math.max(1.0F, OmniConfig.INVENTORY_MINE_SECONDS.get() * 20.0F);
            age++;
            if (age % 5 == 0) {
                hit(mc);
            }
            int now = (int) (progress * 4.0F);
            if (now > step && progress < 1.0F) {
                // 25 %, 50 %, 75 % : un gros craquement
                step = now;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CRACK.get(), 0.7F + progress * 0.6F, 1.0F));
                pulse = 2.2F;
                burst(18);
            }
        }
        float amp = (0.5F + progress * 2.6F) * pulse;
        shakeX = (RAND.nextFloat() - 0.5F) * 2.0F * amp;
        shakeY = (RAND.nextFloat() - 0.5F) * 2.0F * amp;
        if (age % 2 == 0) {
            mc.gui.setOverlayMessage(Component.translatable("message.omnimine.mining",
                    Component.translatable("mine.omnimine.inventory"), Math.round(progress * 100.0F))
                    .withStyle(ChatFormatting.GOLD), false);
        }
        if (progress >= 1.0F) {
            finish(mc, screen);
        }
    }

    /** Un coup de pioche : bruit de pierre et de verre qui monte avec la progression, eclats, secousse. */
    private static void hit(Minecraft mc) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_HIT, 0.65F + progress * 0.9F, 1.0F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GLASS_HIT, 0.7F + progress * 0.8F, 0.7F));
        pulse = Math.max(pulse, 1.0F);
        burst(8);
    }

    private static void burst(int count) {
        int[] palette = {0xFFC6C6C6, 0xFF8B8B8B, 0xFF555555, 0xFFFFFFFF, 0xFF373737};
        for (int i = 0; i < count; i++) {
            Debris d = new Debris();
            d.x = mouseX;
            d.y = mouseY;
            d.vx = (RAND.nextFloat() - 0.5F) * 7.0F;
            d.vy = -RAND.nextFloat() * 5.0F - 0.5F;
            d.life = 14 + RAND.nextInt(10);
            d.max = d.life;
            d.color = palette[RAND.nextInt(palette.length)];
            d.size = 1.0F + RAND.nextFloat() * 1.6F;
            DEBRIS.add(d);
        }
    }

    private static void tickDebris() {
        for (Iterator<Debris> it = DEBRIS.iterator(); it.hasNext(); ) {
            Debris d = it.next();
            d.x += d.vx;
            d.y += d.vy;
            d.vy += 0.45F;
            d.vx *= 0.97F;
            if (--d.life <= 0) {
                it.remove();
            }
        }
    }

    /** L'inventaire est casse : il eclate a l'ecran, puis le serveur tue le joueur. */
    private static void finish(Minecraft mc, AbstractContainerScreen<?> screen) {
        InventoryShatterScreen shatter = null;
        try {
            shatter = new InventoryShatterScreen(screen, originX, originY);
        } catch (Throwable e) {
            Omnimine.LOGGER.error("Omnimine : l'ecran d'eclatement de l'inventaire n'a pas pu etre cree", e);
        }
        reset();
        if (mc.player != null) {
            mc.player.closeContainer();
        }
        if (shatter != null) {
            mc.setScreen(shatter);
        } else {
            // plan B : pas d'animation, mais la fin de la video (la mort) a quand meme lieu
            ModNetwork.CHANNEL.sendToServer(new InventoryBrokenPacket());
        }
    }

    // ------------------------------------------------------------------ rendu

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        mouseX = event.getMouseX();
        mouseY = event.getMouseY();
        shaking = false;
        if (down && progress > 0.0F && event.getScreen() == tracked) {
            event.getGuiGraphics().pose().translate(shakeX, shakeY, 0.0F);
            shaking = true;
        }
    }

    @SubscribeEvent
    public static void onRenderPost(ScreenEvent.Render.Post event) {
        GuiGraphics g = event.getGuiGraphics();
        if (!fxBroken) {
            try {
                if (down && progress > 0.0F && tracked != null && event.getScreen() == tracked) {
                    drawOverlay(g, tracked, event.getPartialTick());
                } else if (!DEBRIS.isEmpty()) {
                    GuiFx.prepare();
                    GuiFx fx = new GuiFx(g.pose().last().pose());
                    drawDebris(fx);
                    fx.flush();
                    GuiFx.restore();
                }
            } catch (Throwable e) {
                fxBroken = true;
                GuiFx.abort();
                Omnimine.LOGGER.error("Omnimine : dessin des fissures de l'inventaire impossible, effets coupes "
                        + "(le minage et la fin de video continuent)", e);
            }
        }
        if (shaking) {
            g.pose().translate(-shakeX, -shakeY, 0.0F);
            shaking = false;
        }
    }

    private static void drawOverlay(GuiGraphics g, AbstractContainerScreen<?> screen, float partial) {
        Matrix4f m = g.pose().last().pose();
        float left = screen.getGuiLeft();
        float top = screen.getGuiTop();
        float w = screen.getXSize();
        float h = screen.getYSize();
        GuiFx.prepare();
        GuiFx fx = new GuiFx(m);

        // 1. les fissures de minage vanilla (destroy_stage), etirees sur tout le panneau comme sur la face d'un bloc
        int stage = Math.min(9, (int) (progress * 10.0F));
        fx.texture(STAGES[stage], 1.0F);
        fx.texQuad(left + w / 2.0F, top + h / 2.0F, w / 2.0F, h / 2.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);

        // 2. les eclats
        drawDebris(fx);
        fx.flush();
        GuiFx.restore();

        drawPickaxe(g, partial);
    }

    private static void drawDebris(GuiFx fx) {
        fx.colors();
        for (Debris d : DEBRIS) {
            int alpha = Math.min(255, 70 + 185 * d.life / Math.max(1, d.max));
            fx.quad(d.x, d.y, d.size, d.size, d.x * 0.1F, (alpha << 24) | (d.color & 0xFFFFFF));
        }
    }

    /** La pioche en bois frappe a l'endroit du curseur : on la leve lentement puis elle s'abat. */
    private static void drawPickaxe(GuiGraphics g, float partial) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return;
        }
        ItemStack held = p.getMainHandItem();
        float phase = ((age + partial) % 5.0F) / 5.0F;
        float angle = phase < 0.7F ? -60.0F * (phase / 0.7F) : -60.0F + 68.0F * ((phase - 0.7F) / 0.3F);
        PoseStack pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(mouseX, mouseY, 400.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            pose.scale(2.6F, 2.6F, 1.0F);
            pose.translate(-5.0F, -2.0F, 0.0F);
            g.renderItem(held, -8, -8);
        } finally {
            pose.popPose();
        }
    }

    private InventoryMining() {}
}
