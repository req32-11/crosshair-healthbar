package com.req32.crosshairhealthbar.client;

import com.req32.crosshairhealthbar.CrosshairHealthbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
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

    private static final int BAR_W = 100;
    private static final int BAR_H = 6;
    /** 超过这个距离（方块）就不显示，免得隔着半个世界也能看见血条 */
    private static final double MAX_DISTANCE = 32.0;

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
        if (mc.player.distanceTo(living) > MAX_DISTANCE) {
            return;
        }

        float max = living.getMaxHealth();
        if (max <= 0.0F) {
            return;
        }
        float ratio = clamp(living.getHealth() / max);
        float absorption = Math.max(0.0F, living.getAbsorptionAmount());

        GuiGraphicsExtractor g = event.getGuiGraphics();
        Font font = mc.font;
        int centerX = mc.getWindow().getGuiScaledWidth() / 2;
        int screenH = mc.getWindow().getGuiScaledHeight();

        int x = centerX - BAR_W / 2;
        int y = screenH / 2 - 42;

        // 名字
        Component name = living.getDisplayName();
        g.text(font, name, centerX - font.width(name) / 2, y - 12, 0xFFFFFFFF, true);

        // 外框：有吸收护盾时往上多留一条
        int top = absorption > 0.0F ? y - 6 : y - 1;
        g.fill(x - 1, top, x + BAR_W + 1, y + BAR_H + 1, 0xE0000000);

        // 血条底槽
        g.fill(x, y, x + BAR_W, y + BAR_H, 0xFF3B0A0A);

        // 血量
        int filled = Math.round(BAR_W * ratio);
        if (filled > 0) {
            g.fill(x, y, x + filled, y + BAR_H, colorFor(ratio));
        }

        // 吸收护盾：金色，独立一条，位于血条上方
        if (absorption > 0.0F) {
            int absW = Math.round(BAR_W * Math.min(1.0F, absorption / max));
            if (absW > 0) {
                g.fill(x, y - 5, x + absW, y - 2, 0xFFFFD24A);
            }
        }

        // 数值
        String hpText = Math.round(Math.ceil(living.getHealth())) + " / " + Math.round(max);
        g.text(font, Component.literal(hpText), centerX - font.width(hpText) / 2, y + BAR_H + 3,
                0xFFE8E8E8, true);
    }

    private static float clamp(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static int colorFor(float ratio) {
        int r;
        int gr;
        if (ratio > 0.5F) {
            float t = (1.0F - ratio) * 2.0F; // 1 -> 0 由绿转黄
            r = Math.round(0x40 + (0xE0 - 0x40) * t);
            gr = 0xE0;
        } else {
            float t = ratio * 2.0F; // 0 -> 1 由红转黄
            r = 0xE0;
            gr = Math.round(0x40 + (0xE0 - 0x40) * t);
        }
        return 0xFF000000 | (r << 16) | (gr << 8) | 0x30;
    }
}
