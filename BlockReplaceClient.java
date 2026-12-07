package com.blockreplace.client;

import com.blockreplace.HudState;
import com.blockreplace.NukeCutscene;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class BlockReplaceClient implements ClientModInitializer {
    private static boolean inCutscene = false;
    private static Perspective previous = Perspective.FIRST_PERSON;

    @Override
    public void onInitializeClient() {
        KeyBinding openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.blockreplace.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.blockreplace"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) mc.setScreen(new MenuScreen());
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            if (!mc.options.hudHidden) drawBox(ctx, mc);
            drawCutscene(ctx, mc);
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            int t = NukeCutscene.tick;
            if (t >= 0 && mc.player != null) {
                if (!inCutscene) {
                    inCutscene = true;
                    previous = mc.options.getPerspective();
                    mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                }
                if (t >= NukeCutscene.WARN_END && t < NukeCutscene.IMPACT) {
                    mc.player.setPitch(MathHelper.lerp(0.08f, mc.player.getPitch(), -55f));   // look up at the missile
                }
                if (t >= NukeCutscene.IMPACT - 10 && t < NukeCutscene.IMPACT + 50) {          // screen shake
                    float amp = 3f * (1f - Math.max(0, t - NukeCutscene.IMPACT) / 50f);
                    mc.player.setYaw(mc.player.getYaw() + ((t & 1) == 0 ? amp : -amp));
                }
            } else if (inCutscene) {
                inCutscene = false;
                mc.options.setPerspective(previous);
            }
        });
    }

    /** Small box, top middle: block icon + @username + block name + countdown bar. */
    private static void drawBox(DrawContext ctx, MinecraftClient mc) {
        String user = HudState.user;
        Block block = HudState.block;
        if (user == null || block == null) return;

        TextRenderer tr = mc.textRenderer;
        Text l1 = Text.literal("@" + user);
        Text l2 = block.getName();
        int w = Math.max(tr.getWidth(l1), tr.getWidth(l2)) + 38;
        int h = 32;
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;

        ctx.fill(x, y, x + w, y + h, 0xB0000000);
        ctx.drawBorder(x, y, w, h, 0xFFFFFFFF);

        ItemStack icon = block == Blocks.WATER ? new ItemStack(Items.WATER_BUCKET)
                : block == Blocks.LAVA ? new ItemStack(Items.LAVA_BUCKET) : new ItemStack(block.asItem());
        if (!icon.isEmpty()) ctx.drawItem(icon, x + 7, y + 8);

        ctx.drawTextWithShadow(tr, l1, x + 30, y + 6, 0xFFFFDD55);
        ctx.drawTextWithShadow(tr, l2, x + 30, y + 17, 0xFFFFFFFF);
        int barW = (int) ((w - 2) * MathHelper.clamp(HudState.progress, 0f, 1f));
        ctx.fill(x + 1, y + h - 3, x + 1 + barW, y + h - 1, 0xFF55FF55);
    }

    private static void drawCutscene(DrawContext ctx, MinecraftClient mc) {
        int t = NukeCutscene.tick;
        if (t < 0) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        TextRenderer tr = mc.textRenderer;

        // cinematic letterbox bars slide in
        int barH = (int) (sh * 0.13f * Math.min(1f, t / 20f));
        ctx.fill(0, 0, sw, barH, 0xFF000000);
        ctx.fill(0, sh - barH, sw, sh, 0xFF000000);

        if (t < NukeCutscene.WARN_END) {
            if ((t / 5) % 2 == 0) bigText(ctx, tr, "\u26a0 NUCLEAR WARNING \u26a0", sw / 2, sh / 2 - 20, 3f, 0xFFFF3333);
            bigText(ctx, tr, "From " + NukeCutscene.sender, sw / 2, sh / 2 + 15, 1f, 0xFFFFFFFF);
        } else if (t < NukeCutscene.IMPACT) {
            int sec = 6 - (t - NukeCutscene.WARN_END) / 20;
            bigText(ctx, tr, "IMPACT IN", sw / 2, sh / 2 - 38, 1.5f, 0xFFFFAA00);
            bigText(ctx, tr, String.valueOf(Math.max(1, sec)), sw / 2, sh / 2 - 20, 6f, 0xFFFF3333);
        }

        // white flash
        if (t >= NukeCutscene.IMPACT) {
            float a = t < NukeCutscene.IMPACT + 12 ? 1f : 1f - (t - NukeCutscene.IMPACT - 12) / 60f;
            a = MathHelper.clamp(a, 0f, 1f);
            if (a > 0f) ctx.fill(0, 0, sw, sh, ((int) (a * 255) << 24) | 0xFFFFFF);
        }
    }

    private static void bigText(DrawContext ctx, TextRenderer tr, String s, int cx, int y, float scale, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, y, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawCenteredTextWithShadow(tr, s, 0, 0, color);
        ctx.getMatrices().pop();
    }
}
