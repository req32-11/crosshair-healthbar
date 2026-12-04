package com.req32.crosshairhealthbar.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 客户端配置。存成 config/crosshair_healthbar.json，纯 JSON，不依赖 NeoForge 的配置体系
 * （26.x 里 ModConfigSpec 那一套变化频繁，自己读写更稳）。
 *
 * 缺失的字段会回落到默认值，所以升级版本后老配置文件依然能用。
 */
public final class ChbConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ChbConfig instance;

    /** 总开关 */
    public boolean enabled = true;
    /** 画血条本体 */
    public boolean showBar = true;
    /** 画名字 */
    public boolean showName = true;
    /** 画 当前/上限 数值 */
    public boolean showValue = true;
    /** 有吸收护盾时画金色细条 */
    public boolean showAbsorption = true;
    /** 显示生物（LivingEntity） */
    public boolean showLiving = true;
    /** 显示非生物实体（矿车等）—— 默认关，玩家需要时自己开 */
    public boolean showNonLiving = false;
    /** 准星指向玩家时，是否显示该玩家的血条 —— 默认关 */
    public boolean showPlayerBar = false;
    /** 准星指向玩家时，是否显示该玩家的护甲值 —— 默认关 */
    public boolean showPlayerArmor = false;

    /** 超过这个距离（格）不显示 */
    public double maxDistance = 32.0D;
    /** 血条宽度（像素） */
    public int barWidth = 110;
    /** 血条高度（像素） */
    public int barHeight = 7;
    /** 相对屏幕中心线的竖直偏移，负数向上 */
    public int offsetY = -44;
    /** 血量变化平滑过渡 */
    public boolean smooth = true;
    /** 掉血残影 */
    public boolean damageGhost = true;
    /** 调试：在血条下方打印目标类名与解析出的血量，用来排查矿车这类实体能不能识别 */
    public boolean debug = false;

    private ChbConfig() {
    }

    public static ChbConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    /** 恢复默认值（会立即写回文件） */
    public static void reset() {
        instance = new ChbConfig();
        instance.save();
    }

    private static Path filePath() {
        Minecraft mc = Minecraft.getInstance();
        Path base = mc.gameDirectory != null ? mc.gameDirectory.toPath() : Path.of(".");
        return base.resolve("config").resolve("crosshair_healthbar.json");
    }

    private static ChbConfig load() {
        ChbConfig cfg = new ChbConfig();
        Path path = filePath();
        if (!Files.isRegularFile(path)) {
            // 首次启动：把默认配置落地成一份文件，方便玩家直接看/手改
            cfg.save();
            return cfg;
        }
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            JsonElement root = JsonParser.parseString(text);
            if (!root.isJsonObject()) {
                return cfg;
            }
            JsonObject obj = root.getAsJsonObject();
            cfg.enabled = getBool(obj, "enabled", cfg.enabled);
            cfg.showBar = getBool(obj, "showBar", cfg.showBar);
            cfg.showName = getBool(obj, "showName", cfg.showName);
            cfg.showValue = getBool(obj, "showValue", cfg.showValue);
            cfg.showAbsorption = getBool(obj, "showAbsorption", cfg.showAbsorption);
            cfg.showLiving = getBool(obj, "showLiving", cfg.showLiving);
            cfg.showNonLiving = getBool(obj, "showNonLiving", cfg.showNonLiving);
            cfg.showPlayerBar = getBool(obj, "showPlayerBar", cfg.showPlayerBar);
            cfg.showPlayerArmor = getBool(obj, "showPlayerArmor", cfg.showPlayerArmor);
            cfg.smooth = getBool(obj, "smooth", cfg.smooth);
            cfg.damageGhost = getBool(obj, "damageGhost", cfg.damageGhost);
            cfg.debug = getBool(obj, "debug", cfg.debug);
            cfg.maxDistance = getDouble(obj, "maxDistance", cfg.maxDistance);
            cfg.barWidth = (int) getDouble(obj, "barWidth", cfg.barWidth);
            cfg.barHeight = (int) getDouble(obj, "barHeight", cfg.barHeight);
            cfg.offsetY = (int) getDouble(obj, "offsetY", cfg.offsetY);
        } catch (Exception ignored) {
            // 文件坏了就用默认值，不要因为一个 JSON 崩游戏
        }
        return cfg;
    }

    public void save() {
        Path path = filePath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static boolean getBool(JsonObject obj, String key, boolean def) {
        JsonElement e = obj.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : def;
        } catch (Exception ex) {
            return def;
        }
    }

    private static double getDouble(JsonObject obj, String key, double def) {
        JsonElement e = obj.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsDouble() : def;
        } catch (Exception ex) {
            return def;
        }
    }
}
