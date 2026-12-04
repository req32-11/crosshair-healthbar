package com.req32.crosshairhealthbar.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 血量解析入口。也是一条对外的扩展接口：
 *
 * <pre>{@code
 * HealthApi.register(entity -> {
 *     if (entity instanceof MyRobot robot) {
 *         return new HealthInfo(robot.getEnergy(), robot.getMaxEnergy(), 0.0F, entity.getDisplayName(), false);
 *     }
 *     return null;
 * });
 * }</pre>
 *
 * 返回 null 表示“这个实体我不认识”，会继续交给后面的解析器。
 */
public final class HealthApi {

    /** 一个解析器：认识就返回血量信息，不认识返回 null */
    @FunctionalInterface
    public interface Resolver {
        HealthInfo resolve(Entity entity);
    }

    private static final List<Resolver> CUSTOM = new CopyOnWriteArrayList<>();
    private static final Resolver LIVING = HealthApi::resolveLiving;
    private static final Resolver VEHICLE = new ReflectiveHealthResolver();

    private HealthApi() {
    }

    /** 注册自定义解析器，优先级高于内置的矿车/反射解析 */
    public static void register(Resolver resolver) {
        if (resolver != null) {
            CUSTOM.add(resolver);
        }
    }

    public static HealthInfo resolve(Entity entity) {
        if (entity == null || entity.isRemoved()) {
            return null;
        }
        if (entity instanceof LivingEntity) {
            return LIVING.resolve(entity);
        }
        for (Resolver resolver : CUSTOM) {
            HealthInfo info = resolver.resolve(entity);
            if (info != null) {
                return info;
            }
        }
        return VEHICLE.resolve(entity);
    }

    private static HealthInfo resolveLiving(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return null;
        }
        if (!living.isAlive() || living.isInvisible()) {
            return null;
        }
        float max = living.getMaxHealth();
        if (max <= 0.0F) {
            return null;
        }
        float health = Math.max(0.0F, Math.min(living.getHealth(), max));
        return new HealthInfo(health, max, Math.max(0.0F, living.getAbsorptionAmount()),
                living.getDisplayName(), true);
    }
}
