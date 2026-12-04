package com.req32.crosshairhealthbar.client;

import com.req32.crosshairhealthbar.CrosshairHealthbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * 准星血条：只对“活着的生物实体”显示，方块与其它非生物实体一律不画。
 *
 * 判定依据是 Minecraft#crosshairPickEntity —— 它由原版射线检测每帧更新：
 * 瞄准方块时是 null，瞄准生物时才是那个实体。所以“方块不显示”是天然成立的，
 * 我们只需要再排除掉非 LivingEntity（掉落物、船、矿车、箭、画等）。
 */
@EventBusSubscriber(modid = CrosshairHealthbar.MODID, value = Dist.CLIENT)
public final class CrosshairHud {

    private static final int BAR_W = 80;
    private static final int BAR_H = 6;

    private CrosshairHud() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        Entity target = mc.crosshairPickEntity;
        if (!(target instanceof LivingEntity living)) {
            return; // 方块 / 非生物实体：不显示
        }
        if (!living.isAlive() || living.isInvisible()) {
            return;
        }

        float max = living.getMaxHealth();
        if (max <= 0.0F) {
            return;
        }
        float ratio = Math.max(0.0F, Math.min(1.0F, living.getHealth() / max));

        GuiGraphicsExtractor g = event.getGuiGraphics();
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int x = (screenW - BAR_W) / 2;
        int y = screenH / 2 - 34;

        int filled = Math.round(BAR_W * ratio);

        // 外框 + 背景槽
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + BAR_H + 1, 0xFF000000);
        g.fill(x, y, x + BAR_W, y + BAR_H, 0xFF3B0A0A);
        // 血量：随比例由绿转黄再转红
        if (filled > 0) {
            g.fill(x, y, x + filled, y + BAR_H, colorFor(ratio));
        }
    }

    private static int colorFor(float ratio) {
        int r;
        int gr;
        if (ratio > 0.5F) {
            float t = (1.0F - ratio) * 2.0F; // 1 -> 0 从绿到黄
            r = Math.round(0x40 + (0xE0 - 0x40) * t);
            gr = 0xE0;
        } else {
            float t = ratio * 2.0F; // 0 -> 1 从红到黄
            r = 0xE0;
            gr = Math.round(0x40 + (0xE0 - 0x40) * t);
        }
        return 0xFF000000 | (r << 16) | (gr << 8) | 0x30;
    }
}
