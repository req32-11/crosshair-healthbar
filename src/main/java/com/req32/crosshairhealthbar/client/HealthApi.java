package com.req32.crosshairhealthbar.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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

    /** 护甲方法缓存：不同类只反射一次 */
    private static final Map<Class<?>, Method> ARMOR_METHOD = new ConcurrentHashMap<>();
    /** 明确查过、没有护甲方法的类，避免反复扫方法表 */
    private static final Set<Class<?>> ARMOR_MISS = ConcurrentHashMap.newKeySet();

    /**
     * 读取护甲值（盔甲点数，0~30）。只对生物有意义。
     * 用反射找 getArmorValue / getArmor / armorValue，找不到就当 0，
     * 这样原版哪天改名也不会把模组一起拖崩。
     */
    public static int armorOf(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return 0;
        }
        Method method = ARMOR_METHOD.get(entity.getClass());
        if (method == null) {
            if (ARMOR_MISS.contains(entity.getClass())) {
                return 0;
            }
            method = findArmor(entity.getClass());
            if (method == null) {
                ARMOR_MISS.add(entity.getClass());
                return 0;
            }
            ARMOR_METHOD.put(entity.getClass(), method);
        }
        try {
            Object value = method.invoke(entity);
            if (value instanceof Number number) {
                return Math.max(0, number.intValue());
            }
        } catch (Throwable ignored) {
            // 反射失败就当没有护甲
        }
        return 0;
    }

    private static Method findArmor(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            Method[] methods;
            try {
                methods = c.getDeclaredMethods();
            } catch (Throwable t) {
                continue;
            }
            for (Method m : methods) {
                if (m.getParameterCount() != 0) {
                    continue;
                }
                String name = m.getName();
                if (name.equals("getArmorValue") || name.equals("getArmor") || name.equals("armorValue")) {
                    try {
                        m.setAccessible(true);
                        return m;
                    } catch (Throwable ignored) {
                        return null;
                    }
                }
            }
        }
        return null;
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
