package com.req32.crosshairhealthbar.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 设置界面：九宫格式的按钮网格。
 *
 * 每个格子就是一个设置项，点一下切换（数值项则是循环到下一档）。
 * 因为用的是原版 Button + Screen，所以按钮高亮、点击音效、Tab 焦点都是原版手感，
 * 也能被其他“配置界面”类模组正常识别成一个普通 Screen。
 */
public class ChbConfigScreen extends Screen {

    /** 网格：3 列。按钮宽度按窗口自适应，小窗口/高 GUI 缩放时不会超出屏幕 */
    private static final int COLS = 3;
    private static final int BTN_W_MAX = 168;
    private static final int BTN_H = 20;
    private static final int GAP = 8;

    private static final double[] DISTANCES = {8.0D, 16.0D, 24.0D, 32.0D, 48.0D, 64.0D, 96.0D};
    private static final int[] WIDTHS = {80, 90, 100, 110, 120, 140, 160};
    private static final int[] HEIGHTS = {4, 5, 6, 7, 8, 10};
    private static final int[] OFFSETS = {-80, -70, -60, -55, -50, -45, -40, -35, -30, -24, -18, -10};

    private static final String[] CELL_NAMES = {
            "总开关", "血条", "名称", "数值", "吸收护盾",
            "生物", "非生物实体", "全部实体（生物+实体）", "玩家血条", "玩家护甲",
            "平滑动画", "受伤残影", "最大距离", "血条宽度", "血条高度", "竖直偏移", "调试信息"
    };

    private static final int CELL_ALL = 7;
    private static final int CELL_PLAYER_BAR = 8;
    private static final int CELL_PLAYER_ARMOR = 9;

    private final Button[] cells = new Button[CELL_NAMES.length];
    private Button resetButton;
    private Button saveButton;
    private Button doneButton;
    /** 上次点“保存/重置”的时间，用来在底部显示几秒反馈 */
    private long savedAt = 0L;
    /** 上一次操作的反馈文字（保存 / 重置） */
    private String statusText = "";

    public ChbConfigScreen() {
        super(Component.literal("准星血条 · 设置"));
    }

    @Override
    protected void init() {
        int usable = Math.max(COLS * 60 + (COLS - 1) * GAP, this.width - 40);
        int btnW = Math.min(BTN_W_MAX, (usable - (COLS - 1) * GAP) / COLS);
        int gridW = COLS * btnW + (COLS - 1) * GAP;
        int left = (this.width - gridW) / 2;
        int top = 50;
        int rows = (CELL_NAMES.length + COLS - 1) / COLS;
        // 行数多了，小窗口下压缩行高，保证整块网格 + 底部按钮都在屏幕内
        int btnH = Math.min(BTN_H, Math.max(12, (this.height - top - 56 - (rows - 1) * GAP) / rows));

        for (int i = 0; i < CELL_NAMES.length; i++) {
            final int index = i;
            int col = i % COLS;
            int row = i / COLS;
            int x = left + col * (btnW + GAP);
            int y = top + row * (btnH + GAP);
            cells[i] = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                clickCell(index);
                refreshLabels();
            }).bounds(x, y, btnW, btnH).build());
        }

        int bottomY = Math.min(this.height - BTN_H - 26, top + rows * (btnH + GAP) + 10);
        int thirdW = (gridW - GAP * 2) / 3;

        resetButton = this.addRenderableWidget(Button.builder(Component.literal("重置"),
                b -> {
                    // 重置 = 用内置默认值生成一份新配置，并直接覆盖硬盘上的配置文件
                    ChbConfig.reset();
                    refreshLabels();
                    statusText = "✔ 已重置为默认配置（生物开 / 实体关 / 玩家关）";
                    savedAt = System.currentTimeMillis();
                }).bounds(left, bottomY, thirdW, BTN_H).build());

        saveButton = this.addRenderableWidget(Button.builder(Component.literal("保存"),
                b -> {
                    ChbConfig.get().save();
                    statusText = "✔ 配置已保存，重开游戏也不会丢";
                    savedAt = System.currentTimeMillis();
                }).bounds(left + thirdW + GAP, bottomY, thirdW, BTN_H).build());

        doneButton = this.addRenderableWidget(Button.builder(Component.literal("完成"),
                b -> this.onClose()).bounds(left + thirdW * 2 + GAP * 2, bottomY, thirdW, BTN_H).build());

        refreshLabels();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // 先让原版画背景与所有按钮，再补标题和提示
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        g.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, 22, 0xFFFFFFFF, true);
        String hint = "点按钮切换；按“保存”写入 config/crosshair_healthbar.json；快捷键可在 选项 → 控制 → 按键绑定 中修改";
        g.text(this.font, Component.literal(hint), (this.width - this.font.width(hint)) / 2,
                this.height - 20, 0xFF9AA3B2, false);

        // 保存成功后在底部上方闪两秒绿字，明确告诉你“记忆已经写进硬盘了”
        if (!statusText.isEmpty() && System.currentTimeMillis() - savedAt < 2500L) {
            g.text(this.font, Component.literal(statusText), (this.width - this.font.width(statusText)) / 2,
                    this.height - 34, 0xFF7FE3A8, true);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        // 关界面时再兜一次：就算某个改动没触发保存，退出前也会落盘
        ChbConfig.get().save();
        HudRenderer.invalidate();
        super.onClose();
    }

    private void refreshLabels() {
        ChbConfig cfg = ChbConfig.get();
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != null) {
                cells[i].setMessage(Component.literal(cellLabel(cfg, i)));
            }
        }
    }

    private static String cellLabel(ChbConfig cfg, int i) {
        return switch (i) {
            case 0 -> "总开关：" + onOff(cfg.enabled);
            case 1 -> "血条：" + onOff(cfg.showBar);
            case 2 -> "名称：" + onOff(cfg.showName);
            case 3 -> "数值：" + onOff(cfg.showValue);
            case 4 -> "吸收护盾：" + onOff(cfg.showAbsorption);
            case 5 -> "生物：" + onOff(cfg.showLiving);
            case 6 -> "非生物实体：" + onOff(cfg.showNonLiving);
            case CELL_ALL -> "全部实体（生物+实体）：" + onOff(cfg.showLiving && cfg.showNonLiving);
            case CELL_PLAYER_BAR -> "玩家血条：" + onOff(cfg.showPlayerBar);
            case CELL_PLAYER_ARMOR -> "玩家护甲：" + onOff(cfg.showPlayerArmor);
            case 10 -> "平滑动画：" + onOff(cfg.smooth);
            case 11 -> "受伤残影：" + onOff(cfg.damageGhost);
            case 12 -> "最大距离：" + (int) cfg.maxDistance + " 格";
            case 13 -> "血条宽度：" + cfg.barWidth + " px";
            case 14 -> "血条高度：" + cfg.barHeight + " px";
            case 15 -> "竖直偏移：" + (cfg.offsetY > 0 ? "+" : "") + cfg.offsetY + " px";
            default -> "调试信息：" + onOff(cfg.debug);
        };
    }

    private static void clickCell(int i) {
        ChbConfig cfg = ChbConfig.get();
        switch (i) {
            case 0 -> cfg.enabled = !cfg.enabled;
            case 1 -> cfg.showBar = !cfg.showBar;
            case 2 -> cfg.showName = !cfg.showName;
            case 3 -> cfg.showValue = !cfg.showValue;
            case 4 -> cfg.showAbsorption = !cfg.showAbsorption;
            case 5 -> cfg.showLiving = !cfg.showLiving;
            case 6 -> cfg.showNonLiving = !cfg.showNonLiving;
            case CELL_ALL -> {
                // 一键勾选：没全开就全开，已经全开就全关
                boolean all = cfg.showLiving && cfg.showNonLiving;
                cfg.showLiving = !all;
                cfg.showNonLiving = !all;
            }
            case CELL_PLAYER_BAR -> cfg.showPlayerBar = !cfg.showPlayerBar;
            case CELL_PLAYER_ARMOR -> cfg.showPlayerArmor = !cfg.showPlayerArmor;
            case 10 -> cfg.smooth = !cfg.smooth;
            case 11 -> cfg.damageGhost = !cfg.damageGhost;
            case 12 -> cfg.maxDistance = nextDouble(DISTANCES, cfg.maxDistance);
            case 13 -> cfg.barWidth = nextInt(WIDTHS, cfg.barWidth);
            case 14 -> cfg.barHeight = nextInt(HEIGHTS, cfg.barHeight);
            case 15 -> cfg.offsetY = nextInt(OFFSETS, cfg.offsetY);
            default -> cfg.debug = !cfg.debug;
        }
        HudRenderer.invalidate();
        cfg.save();
    }

    private static String onOff(boolean value) {
        return value ? "开" : "关";
    }

    private static int nextInt(int[] values, int current) {
        int best = 0;
        long bestGap = Long.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            long gap = Math.abs((long) values[i] - current);
            if (gap < bestGap) {
                bestGap = gap;
                best = i;
            }
        }
        return values[(best + 1) % values.length];
    }

    private static double nextDouble(double[] values, double current) {
        int best = 0;
        double bestGap = Double.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            double gap = Math.abs(values[i] - current);
            if (gap < bestGap) {
                bestGap = gap;
                best = i;
            }
        }
        return values[(best + 1) % values.length];
    }
}
