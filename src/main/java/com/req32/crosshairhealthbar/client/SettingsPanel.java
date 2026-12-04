package com.req32.crosshairhealthbar.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * 游戏内设置面板（不新开 Screen，直接画在 HUD 上，所以不会打架、也不受界面 API 变动影响）。
 *
 * 右 Shift 开关面板，↑↓ 选择，←→ 或 Enter/空格 切换，R 恢复默认。
 */
public final class SettingsPanel {

    private static final double[] DISTANCES = {8.0D, 16.0D, 24.0D, 32.0D, 48.0D, 64.0D, 96.0D};
    private static final int[] WIDTHS = {80, 90, 100, 110, 120, 140, 160};
    private static final int[] HEIGHTS = {4, 5, 6, 7, 8, 10};
    private static final int[] OFFSETS = {-80, -70, -60, -55, -50, -45, -40, -35, -30, -24, -18, -10};

    private static final String[] LABELS = {
            "总开关", "血条", "名称", "数值", "吸收护盾", "非生物实体",
            "最大距离", "血条宽度", "血条高度", "竖直偏移", "平滑动画", "受伤残影", "恢复默认"
    };

    private static final int ROW_RESET = 12;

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
            case 5 -> cfg.showNonLiving = !cfg.showNonLiving;
            case 6 -> cfg.maxDistance = cycleDouble(DISTANCES, cfg.maxDistance, dir);
            case 7 -> cfg.barWidth = cycleInt(WIDTHS, cfg.barWidth, dir);
            case 8 -> cfg.barHeight = cycleInt(HEIGHTS, cfg.barHeight, dir);
            case 9 -> cfg.offsetY = cycleInt(OFFSETS, cfg.offsetY, dir);
            case 10 -> cfg.smooth = !cfg.smooth;
            case 11 -> cfg.damageGhost = !cfg.damageGhost;
            case ROW_RESET -> ChbConfig.reset();
            default -> {
            }
        }
        ChbConfig.get().save();
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc) {
        Font font = mc.font;
        int scrW = mc.getWindow().getGuiScaledWidth();
        int scrH = mc.getWindow().getGuiScaledHeight();

        int panelW = 244;
        int rowH = 14;
        int panelH = 30 + LABELS.length * rowH + 16;
        int x = (scrW - panelW) / 2;
        int y = (scrH - panelH) / 2;

        // 背板、边框、顶部强调线
        g.fill(x - 1, y - 1, x + panelW + 1, y + panelH + 1, 0xCC000000);
        g.fill(x, y, x + panelW, y + panelH, 0xF00D0F14);
        g.fill(x, y, x + panelW, y + 2, 0xFF35D06A);
        g.fill(x, y + panelH - 1, x + panelW, y + panelH, 0x33000000);

        Component title = Component.literal("准星血条 · 设置");
        g.text(font, title, (scrW - font.width(title)) / 2, y + 9, 0xFFFFFFFF, true);

        ChbConfig cfg = ChbConfig.get();
        for (int i = 0; i < LABELS.length; i++) {
            int ry = y + 26 + i * rowH;
            boolean selected = i == index;
            if (selected) {
                g.fill(x + 4, ry - 3, x + panelW - 4, ry + rowH - 4, 0x2EFFFFFF);
                g.fill(x + 4, ry - 3, x + 6, ry + rowH - 4, 0xFF35D06A);
            }
            int labelColor = selected ? 0xFFFFFFFF : 0xFFB4BCCB;
            g.text(font, Component.literal(LABELS[i]), x + 12, ry, labelColor, true);

            String value = valueOf(cfg, i);
            int valueColor = colorOf(cfg, i, selected);
            g.text(font, Component.literal(value), x + panelW - 12 - font.width(value), ry, valueColor, true);
        }

        String hint = "↑↓ 选择   ←→/Enter 切换   R 恢复默认   右Shift 关闭";
        g.text(font, Component.literal(hint), (scrW - font.width(hint)) / 2, y + panelH - 12, 0xFF7B8496, false);
    }

    private static String valueOf(ChbConfig cfg, int i) {
        return switch (i) {
            case 0 -> onOff(cfg.enabled);
            case 1 -> onOff(cfg.showBar);
            case 2 -> onOff(cfg.showName);
            case 3 -> onOff(cfg.showValue);
            case 4 -> onOff(cfg.showAbsorption);
            case 5 -> onOff(cfg.showNonLiving);
            case 6 -> (int) cfg.maxDistance + " 格";
            case 7 -> cfg.barWidth + " px";
            case 8 -> cfg.barHeight + " px";
            case 9 -> (cfg.offsetY > 0 ? "+" : "") + cfg.offsetY + " px";
            case 10 -> onOff(cfg.smooth);
            case 11 -> onOff(cfg.damageGhost);
            case ROW_RESET -> "按 Enter";
            default -> "";
        };
    }

    private static int colorOf(ChbConfig cfg, int i, boolean selected) {
        if (i == ROW_RESET) {
            return selected ? 0xFFFFB4A0 : 0x80FFB4A0;
        }
        if (i <= 5 || i == 10 || i == 11) {
            boolean on = switch (i) {
                case 0 -> cfg.enabled;
                case 1 -> cfg.showBar;
                case 2 -> cfg.showName;
                case 3 -> cfg.showValue;
                case 4 -> cfg.showAbsorption;
                case 5 -> cfg.showNonLiving;
                case 10 -> cfg.smooth;
                default -> cfg.damageGhost;
            };
            int color = on ? 0xFF63E08F : 0xFFE06A62;
            return selected ? color : (color & 0x80FFFFFF);
        }
        int color = 0xFFFFD98A;
        return selected ? color : (color & 0x80FFFFFF);
    }

    private static String onOff(boolean value) {
        return value ? "开" : "关";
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
        int next = (i + dir + values.length) % values.length;
        return values[next];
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
        int next = (best + dir + values.length) % values.length;
        return values[next];
    }
}
