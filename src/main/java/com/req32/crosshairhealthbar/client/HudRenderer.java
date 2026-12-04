package com.req32.crosshairhealthbar.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.lang.ref.WeakReference;

/**
 * 血条绘制。只用到 GuiGraphicsExtractor#fill / #text 两个原语，
 * 靠分层矩形和分段渐变堆出“面板感”，不依赖任何渲染管线 API。
 */
public final class HudRenderer {

    /** 只弱引用上一帧的目标：怪物死后不会被这条静态字段拖着不放（避免实体对象永不回收） */
    private static WeakReference<Entity> lastTarget = new WeakReference<>(null);
    private static float shownRatio = 1.0F;
    private static float ghostRatio = 1.0F;
    private static long lastNanos = System.nanoTime();

    private HudRenderer() {
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc, Entity target, HealthInfo info) {
        ChbConfig cfg = ChbConfig.get();
        Font font = mc.font;

        int scrW = mc.getWindow().getGuiScaledWidth();
        int scrH = mc.getWindow().getGuiScaledHeight();
        int cx = scrW / 2;

        float ratio = info.ratio();
        long now = System.nanoTime();
        float dt = Math.min(0.25F, (now - lastNanos) / 1_000_000_000.0F);
        lastNanos = now;

        if (lastTarget.get() != target) {
            lastTarget = new WeakReference<>(target);
            shownRatio = ratio;
            ghostRatio = ratio;
        }
        if (cfg.smooth) {
            shownRatio += (ratio - shownRatio) * (1.0F - (float) Math.exp(-14.0F * dt));
            ghostRatio += (ratio - ghostRatio) * (1.0F - (float) Math.exp(-4.0F * dt));
        } else {
            shownRatio = ratio;
            ghostRatio = ratio;
        }
        ghostRatio = Math.max(ghostRatio, shownRatio);

        int bw = Math.max(40, cfg.barWidth);
        int bh = Math.max(3, cfg.barHeight);
        int x = cx - bw / 2;
        int y = scrH / 2 + cfg.offsetY;

        boolean hasAbsorption = cfg.showAbsorption && info.absorption() > 0.0F;

        if (cfg.showBar) {
            drawBar(g, x, y, bw, bh, shownRatio, ghostRatio, cfg.damageGhost);
        }
        if (hasAbsorption) {
            drawAbsorption(g, x, y - (cfg.showBar ? 7 : 0), bw, safeRatio(info.absorption(), info.maxHealth()));
        }
        boolean isPlayer = target instanceof Player;
        boolean showArmor = isPlayer && cfg.showPlayerArmor;

        if (cfg.showName) {
            Component name = info.name();
            int ny = y - (hasAbsorption ? 20 : 13);
            g.text(font, name, cx - font.width(name) / 2, ny, 0xFFFFFFFF, true);
            if (showArmor) {
                drawArmor(g, font, cx, ny - 11, HealthApi.armorOf(target));
            }
        } else if (showArmor) {
            drawArmor(g, font, cx, y - (hasAbsorption ? 20 : 13), HealthApi.armorOf(target));
        }
        if (cfg.debug) {
            String dbg = target.getClass().getSimpleName() + "  " + info.health() + "/" + info.maxHealth()
                    + (info.living() ? "  living" : "  non-living");
            int dy = cfg.showBar ? y + bh + 16 : y + 16;
            g.text(font, Component.literal(dbg), cx - font.width(dbg) / 2, dy, 0xFF7FE3A8, false);
        }
        if (cfg.showValue) {
            String text = Math.round(Math.ceil(info.health())) + " / " + Math.round(info.maxHealth());
            int vy = cfg.showBar ? y + bh + 5 : y + 3;
            g.text(font, Component.literal(text), cx - font.width(text) / 2, vy, 0xFFE6EAF2, true);
        }
    }

    /** 忘掉上一帧的目标，避免切目标时血条从错误的比例滑过来 */
    public static void invalidate() {
        lastTarget = new WeakReference<>(null);
        lastNanos = System.nanoTime();
    }

    private static void drawBar(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                float ratio, float ghost, boolean showGhost) {
        // 1. 外发光/阴影
        g.fill(x - 3, y - 1, x + w + 3, y + h + 3, 0x33000000);
        // 2. 深色外框
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xF00A0C11);
        // 3. 顶部 1px 高光，做出金属边
        g.fill(x - 1, y - 2, x + w + 1, y - 1, 0x3CFFFFFF);
        // 4. 底槽（上深下浅，模拟凹陷）
        g.fill(x, y, x + w, y + h, 0xFF101218);
        g.fill(x, y + 1, x + w, y + h, 0xFF171A22);

        // 5. 掉血残影：白色半透明，缓慢跟上真实血量
        int ghostW = Math.round(w * clamp(ghost));
        if (showGhost && ghostW > 0 && ghost > ratio + 0.001F) {
            g.fill(x, y, x + ghostW, y + h, 0x59FFFFFF);
        }

        // 6. 血量填充：横向分段渐变 + 上下亮暗边
        int filled = Math.round(w * clamp(ratio));
        if (filled > 0) {
            int slices = Math.min(28, Math.max(6, filled / 2));
            for (int i = 0; i < slices; i++) {
                int x0 = x + (filled * i) / slices;
                int x1 = x + (filled * (i + 1)) / slices;
                if (x1 <= x0) {
                    continue;
                }
                float t = slices <= 1 ? 0.0F : (float) i / (slices - 1);
                g.fill(x0, y, x1, y + h, colorFor(ratio, t));
            }
            g.fill(x, y, x + filled, y + 1, 0x4DFFFFFF);
            g.fill(x, y + h - 1, x + filled, y + h, 0x33000000);
        }

        // 7. 五等分刻度，读血更直观
        for (int i = 1; i < 5; i++) {
            int tx = x + (w * i) / 5;
            g.fill(tx, y + 1, tx + 1, y + h - 1, 0x33000000);
        }
    }

    private static void drawAbsorption(GuiGraphicsExtractor g, int x, int y, int w, float ratio) {
        g.fill(x - 2, y - 1, x + w + 2, y + 5, 0x99000000);
        g.fill(x - 1, y, x + w + 1, y + 4, 0xFF0A0C11);
        g.fill(x, y, x + w, y + 3, 0xFF2A2410);
        int filled = Math.round(w * clamp(ratio));
        if (filled > 0) {
            int slices = Math.min(16, Math.max(4, filled / 2));
            for (int i = 0; i < slices; i++) {
                int x0 = x + (filled * i) / slices;
                int x1 = x + (filled * (i + 1)) / slices;
                if (x1 <= x0) {
                    continue;
                }
                float t = slices <= 1 ? 0.0F : (float) i / (slices - 1);
                g.fill(x0, y, x1, y + 3, lerpColor(0xFFFFE28A, 0xFFC08714, t));
            }
            g.fill(x, y, x + filled, y + 1, 0x66FFFFFF);
        }
    }

    /** 玩家专属：在名字上方画一行“护甲 N”，没有护甲时按用户要求直接不画 */
    private static void drawArmor(GuiGraphicsExtractor g, Font font, int cx, int y, int armor) {
        if (armor <= 0) {
            return;
        }
        String text = "护甲 " + armor;
        g.text(font, Component.literal(text), cx - font.width(text) / 2, y, 0xFF9FC7FF, true);
    }

    /** 上限为 0 或数据异常时给 0，避免 NaN 传到画刷里 */
    private static float safeRatio(float value, float max) {
        if (max <= 0.0F || !Float.isFinite(value) || !Float.isFinite(max)) {
            return 0.0F;
        }
        return clamp(value / max);
    }

    private static float clamp(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    /**
     * 血量比例 -> 颜色：满血青绿，半血琥珀，残血正红；
     * 左端再叠一点高光，横向形成渐变。低于 25% 时轻微脉动提示。
     */
    private static int colorFor(float ratio, float t) {
        float r;
        float gr;
        float b;
        if (ratio >= 0.5F) {
            float k = (1.0F - ratio) * 2.0F;
            r = lerp(0x3F, 0xFF, k);
            gr = lerp(0xD9, 0xB0, k);
            b = lerp(0x6B, 0x1F, k);
        } else {
            float k = ratio * 2.0F;
            r = lerp(0xFF, 0xFF, k);
            gr = lerp(0x4E, 0xB0, k);
            b = lerp(0x38, 0x1F, k);
        }
        float gloss = 0.22F * (1.0F - t);
        r = r + (255.0F - r) * gloss;
        gr = gr + (255.0F - gr) * gloss;
        b = b + (255.0F - b) * gloss;

        int alpha = 0xFF;
        if (ratio < 0.25F) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 150.0));
            alpha = (int) (0xCC + 0x33 * pulse);
        }
        return (alpha << 24) | ((int) r << 16) | ((int) gr << 8) | (int) b;
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * Math.max(0.0F, Math.min(1.0F, k));
    }

    private static int lerpColor(int from, int to, float k) {
        float t = Math.max(0.0F, Math.min(1.0F, k));
        int a = (int) lerp((from >>> 24) & 0xFF, (to >>> 24) & 0xFF, t);
        int r = (int) lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, t);
        int g = (int) lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, t);
        int b = (int) lerp(from & 0xFF, to & 0xFF, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
