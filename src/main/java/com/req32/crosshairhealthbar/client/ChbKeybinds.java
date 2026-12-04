package com.req32.crosshairhealthbar.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.req32.crosshairhealthbar.CrosshairHealthbar;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/**
 * 按键绑定。注册进原版“选项 → 控制 → 按键绑定”，玩家可以自己改键。
 * 默认是右 Shift。
 */
@EventBusSubscriber(modid = CrosshairHealthbar.MODID, value = Dist.CLIENT)
public final class ChbKeybinds {

    /** 自建按键分类，避免和原版分类挤在一起 */
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(CrosshairHealthbar.MODID, "main"));

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.crosshair_healthbar.settings",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            CATEGORY);

    private ChbKeybinds() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_SETTINGS);
    }
}
