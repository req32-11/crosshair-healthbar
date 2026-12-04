package com.req32.crosshairhealthbar.client;

import com.req32.crosshairhealthbar.CrosshairHealthbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.lwjgl.glfw.GLFW;

/**
 * 准星血条主逻辑：
 * 目标是 Minecraft#crosshairPickEntity（原版射线检测结果）——
 * 瞄方块时它是 null，所以方块天然不会显示血条。
 */
@EventBusSubscriber(modid = CrosshairHealthbar.MODID, value = Dist.CLIENT)
public final class CrosshairHud {

    private CrosshairHud() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        GuiGraphicsExtractor g = event.getGuiGraphics();

        // 设置面板独立于总开关：把血条关了也能回来改
        if (SettingsPanel.isOpen()) {
            SettingsPanel.render(g, mc);
        }

        ChbConfig cfg = ChbConfig.get();
        if (!cfg.enabled || mc.screen != null) {
            return;
        }

        Entity target = mc.crosshairPickEntity;
        HealthInfo info = HealthApi.resolve(target);
        if (info == null) {
            return;
        }
        if (info.living() ? !cfg.showLiving : !cfg.showNonLiving) {
            return;
        }
        if (mc.player.distanceTo(target) > cfg.maxDistance) {
            return;
        }
        HudRenderer.render(g, mc, target, info);
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        int key = event.getKey();

        // 右 Shift：开关设置面板（开着输入框时不抢键）
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (SettingsPanel.isOpen() || mc.screen == null) {
                SettingsPanel.toggle();
                HudRenderer.invalidate();
            }
            return;
        }

        if (SettingsPanel.isOpen() && mc.screen == null) {
            SettingsPanel.handleKey(key);
        }
    }
}
