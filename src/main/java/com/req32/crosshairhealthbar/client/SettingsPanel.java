package com.req32.crosshairhealthbar.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * 游戏内设置面板。不新开 Screen，直接叠在 HUD 上画，
 * 所以不受界面 API 变动影响，也不会和原版界面抢焦点。
 *
 * 右 Shift 开关，↑↓ 选择，←→ / Enter / 空格 切换，R 恢复默认。
 */
public final class SettingsPanel {

    private static final double[] DISTANCES = {8.0D, 16.0D, 24.0D, 32.0D, 48.0D, 64.0D, 96.0D};
    private static final int[] WIDTHS = {80, 90, 100, 110, 120, 140, 160};
    private static final int[] HEIGHTS = {4, 5, 6, 7, 8, 10};
    private static final int[] OFFSETS = {-80, -70, -60, -55, -50, -45, -40, -35, -30, -24, -18, -10};

    private static final String[] LABELS = {
            "总开关",            // 0
            "血条",              // 1
            "名称",              // 2
            "数值",              // 3
            "吸收护盾",          // 4
            "生物",              // 5  LivingEntity
            "非生物实体",        // 6  矿车等
            "全部实体（生物+实体）", // 7  两个一起开/关
            "最大距离",          // 8
            "血条宽度",          // 9
            "血条高度",          // 10
            "竖直偏移",          // 11
            "平滑动画",          // 12
            "受伤残影",          // 13
            "恢复默认"           // 14
    };

    private static final int ROW_LIVING = 5;
    private static final int ROW_NON_LIVING = 6;
    private static final int ROW_ALL = 7;
    private static final int ROW_RESET = 14;

    private static final int ROW_H = 13;
    private static final int PANEL_W = 252;

    private static boolean open;
    private static int index;

    private SettingsPanel() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static void toggle() {
        open = !open;
        if (open) {
            index = 0;
        }
    }

    public static void handleKey(int key) {
        ChbConfig cfg = ChbConfig.get();
        switch (key) {
            case GLFW.GLFW_KEY_UP -> index = (index + LABELS.length - 1) % LABELS.length;
            case GLFW.GLFW_KEY_DOWN -> index = (index + 1) % LABELS.length;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_RIGHT ->
                    apply(cfg, true);
            case GLFW.GLFW_KEY_LEFT -> apply(cfg, false);
            case GLFW.GLFW_KEY_R -> {
                ChbConfig.reset();
                HudRenderer.invalidate();
            }
            default -> {
            }
        }
    }

    private static void apply(ChbConfig cfg, boolean forward) {
        int dir = forward ? 1 : -1;
        switch (index) {
            case 0 -> cfg.enabled = !cfg.enabled;
            case 1 -> cfg.showBar = !cfg.showBar;
            case 2 -> cfg.showName = !cfg.showName;
            case 3 -> cfg.showValue = !cfg.showValue;
            case 4 -> cfg.showAbsorption = !cfg.showAbsorption;
            case ROW_LIVING -> cfg.showLiving = !cfg.showLiving;
            case ROW_NON_LIVING -> cfg.showNonLiving = !cfg.showNonLiving;
            case ROW_ALL -> {
                // 一键：没全开就全开，已经全开就全关
                boolean all = cfg.showLiving && cfg.showNonLiving;
                cfg.showLiving = !all;
                cfg.showNonLiving = !all;
            }
            case 8 -> cfg.maxDistance = cycleDouble(DISTANCES, cfg.maxDistance, dir);
            case 9 -> cfg.barWidth = cycleInt(WIDTHS, cfg.barWidth, dir);
            case 10 -> cfg.barHeight = cycleInt(HEIGHTS, cfg.barHeight, dir);
            case 11 -> cfg.offsetY = cycleInt(OFFSETS, cfg.offsetY, dir);
            case 12 -> cfg.smooth = !cfg.smooth;
            case 13 -> cfg.damageGhost = !cfg.damageGhost;
            case ROW_RESET -> ChbConfig.reset();
            default -> {
            }
        }
        HudRenderer.invalidate();
        ChbConfig.get().save();
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc) {
        Font font = mc.font;
        int scrW = mc.getWindow().getGuiScaledWidth();
        int scrH = mc.getWindow().getGuiScaledHeight();

        int panelH = 30 + LABELS.length * ROW_H + 16;
        int x = (scrW - PANEL_W) / 2;
        int y = (scrH - panelH) / 2;

        // 背板、边框、顶部强调线
        g.fill(x - 1, y - 1, x + PANEL_W + 1, y + panelH + 1, 0xCC000000);
        g.fill(x, y, x + PANEL_W, y + panelH, 0xF00D0F14);
        g.fill(x, y, x + PANEL_W, y + 2, 0xFF35D06A);
        g.fill(x, y + panelH - 1, x + PANEL_W, y + panelH, 0x33000000);

        Component title = Component.literal("准星血条 · 设置");
        g.text(font, title, (scrW - font.width(title)) / 2, y + 9, 0xFFFFFFFF, true);

        ChbConfig cfg = ChbConfig.get();
        for (int i = 0; i < LABELS.length; i++) {
            int ry = y + 26 + i * ROW_H;
            boolean selected = i == index;
            if (selected) {
                g.fill(x + 4, ry - 3, x + PANEL_W - 4, ry + ROW_H - 3, 0x2EFFFFFF);
                g.fill(x + 4, ry - 3, x + 6, ry + ROW_H - 3, 0xFF35D06A);
            }
            int color = selected ? 0xFFFFFFFF : 0xFFB4BCCB;
            g.text(font, Component.literal(LABELS[i]), x + 12, ry, color, true);

            String value = valueOf(cfg, i);
            g.text(font, Component.literal(value), x + PANEL_W - 12 - font.width(value), ry,
                    colorOf(cfg, i, selected), true);
        }

        String hint = "↑↓ 选择   ←→/Enter 切换   R 恢复默认   右Shift 关闭";
        g.text(font, Component.literal(hint), (scrW - font.width(hint)) / 2, y + panelH - 12, 0xFF7B8496, false);
    }

    private static boolean isBoolRow(int i) {
        return i <= ROW_ALL || i == 12 || i == 13;
    }

    private static boolean boolValue(ChbConfig cfg, int i) {
        return switch (i) {
            case 0 -> cfg.enabled;
            case 1 -> cfg.showBar;
            case 2 -> cfg.showName;
            case 3 -> cfg.showValue;
            case 4 -> cfg.showAbsorption;
            case ROW_LIVING -> cfg.showLiving;
            case ROW_NON_LIVING -> cfg.showNonLiving;
            case ROW_ALL -> cfg.showLiving && cfg.showNonLiving;
            case 12 -> cfg.smooth;
            default -> cfg.damageGhost;
        };
    }

    private static String valueOf(ChbConfig cfg, int i) {
        if (isBoolRow(i)) {
            return boolValue(cfg, i) ? "开" : "关";
        }
        return switch (i) {
            case 8 -> (int) cfg.maxDistance + " 格";
            case 9 -> cfg.barWidth + " px";
            case 10 -> cfg.barHeight + " px";
            case 11 -> (cfg.offsetY > 0 ? "+" : "") + cfg.offsetY + " px";
            case ROW_RESET -> "按 Enter";
            default -> "";
        };
    }

    private static int colorOf(ChbConfig cfg, int i, boolean selected) {
        int color;
        if (i == ROW_RESET) {
            color = 0xFFFFB4A0;
        } else if (isBoolRow(i)) {
            color = boolValue(cfg, i) ? 0xFF63E08F : 0xFFE06A62;
        } else {
            color = 0xFFFFD98A;
        }
        return selected ? color : (color & 0x80FFFFFF);
    }

    private static int nearestIndex(int[] values, int current) {
        int best = 0;
        long bestGap = Long.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            long gap = Math.abs((long) values[i] - current);
            if (gap < bestGap) {
                bestGap = gap;
                best = i;
            }
        }
        return best;
    }

    private static int cycleInt(int[] values, int current, int dir) {
        int i = nearestIndex(values, current);
        return values[(i + dir + values.length) % values.length];
    }

    private static double cycleDouble(double[] values, double current, int dir) {
        int best = 0;
        double bestGap = Double.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            double gap = Math.abs(values[i] - current);
            if (gap < bestGap) {
                bestGap = gap;
                best = i;
            }
        }
        return values[(best + dir + values.length) % values.length];
    }
}
