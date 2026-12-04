package com.req32.crosshairhealthbar.client;

import net.minecraft.network.chat.Component;

/**
 * 一条“血量信息”，来自生物，也可能来自矿车之类的非生物实体。
 *
 * @param health      当前血量
 * @param maxHealth   血量上限
 * @param absorption  吸收伤害量（金色护盾），非生物实体恒为 0
 * @param name        显示用名字
 * @param living      是否真的是一个“生物”（决定是否受 showNonLiving 开关约束）
 */
public record HealthInfo(float health, float maxHealth, float absorption, Component name, boolean living) {

    public float ratio() {
        return maxHealth <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, health / maxHealth));
    }
}
