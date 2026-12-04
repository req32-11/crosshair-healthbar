package com.req32.crosshairhealthbar.client;

import com.req32.crosshairhealthbar.CrosshairHealthbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.lwjgl.glfw.GLFW;

/**
 * 准星血条主逻辑。
 *
 * 目标取 Minecraft#crosshairPickEntity（原版射线检测结果）——瞄方块时它是 null，
 * 所以“方块不出血条”是天然成立的，不需要额外过滤。
 *
 * 设置界面由 {@link ChbKeybinds#OPEN_SETTINGS} 打开，改键在 选项 → 控制 → 按键绑定。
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
        ChbConfig cfg = ChbConfig.get();
        // F1 隐藏 HUD、打开任意界面时都不画，别跟原版 UI 抢屏幕
        if (!cfg.enabled || mc.screen != null || mc.options.hideGui) {
            return;
        }

        Entity target = mc.crosshairPickEntity;
        HealthInfo info = HealthApi.resolve(target);
        if (info == null) {
            return;
        }
        // 玩家有自己独立的开关：指向别的玩家时，不受“生物”总开关以外的规则影响
        boolean isPlayer = target instanceof Player;
        if (isPlayer) {
            if (!cfg.showPlayerBar) {
                return;
            }
        } else if (info.living() ? !cfg.showLiving : !cfg.showNonLiving) {
            return;
        }
        if (mc.player.distanceTo(target) > cfg.maxDistance) {
            return;
        }

        GuiGraphicsExtractor g = event.getGuiGraphics();
        HudRenderer.render(g, mc, target, info);
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.options.hideGui) {
            return;
        }
        // matches() 用的是当前绑定键，玩家改键后自动跟随
        if (!ChbKeybinds.OPEN_SETTINGS.matches(event.getKeyEvent())) {
            return;
        }
        mc.setScreen(new ChbConfigScreen());
    }
}
