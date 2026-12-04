package com.req32.crosshairhealthbar.client;

import net.minecraft.world.entity.Entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 非生物实体的血量兜底解析（矿车、以及很多模组里的机械体）。
 *
 * 原版矿车这类实体不实现 {@link net.minecraft.world.entity.LivingEntity}，但内部仍有
 * 血量/损伤字段用于计算被破坏的时机。这里用反射去找 0 参的 getHealth/getMaxHealth/getDamage
 * 或同名字段，找到就用；找不到就当不认识，交给上层放弃显示。
 *
 * 结果按 Class 缓存，每帧不会重复扫描方法表。
 */
final class ReflectiveHealthResolver implements HealthApi.Resolver {

    /** 原版矿车的“损伤累计上限”，超过就被打散 */
    private static final float CART_MAX_DAMAGE = 40.0F;

    private static final Map<Class<?>, Probe> CACHE = new ConcurrentHashMap<>();

    private record Probe(Method health, Method maxHealth, Method damage,
                         Field healthField, Field maxField, Field damageField) {
        static final Probe EMPTY = new Probe(null, null, null, null, null, null);

        boolean isEmpty() {
            return health == null && maxHealth == null && damage == null
                    && healthField == null && maxField == null && damageField == null;
        }
    }

    @Override
    public HealthInfo resolve(Entity entity) {
        Probe probe = CACHE.computeIfAbsent(entity.getClass(), ReflectiveHealthResolver::probe);
        if (probe == Probe.EMPTY) {
            return null;
        }

        Float max = read(probe.maxHealth(), probe.maxField(), entity);
        Float health = read(probe.health(), probe.healthField(), entity);

        if (health != null && max != null && max > 0.0F) {
            return new HealthInfo(clamp(health, max), max, 0.0F, entity.getDisplayName(), false);
        }

        // 只有“损伤累计”时，按原版矿车的 40 点上限反推
        Float damage = read(probe.damage(), probe.damageField(), entity);
        if (damage != null) {
            float hp = Math.max(0.0F, CART_MAX_DAMAGE - damage);
            return new HealthInfo(hp, CART_MAX_DAMAGE, 0.0F, entity.getDisplayName(), false);
        }
        return null;
    }

    private static float clamp(float value, float max) {
        return Math.max(0.0F, Math.min(value, max));
    }

    private static Probe probe(Class<?> type) {
        Method health = null;
        Method maxHealth = null;
        Method damage = null;
        Field healthField = null;
        Field maxField = null;
        Field damageField = null;

        for (Class<?> c = type; c != null && c != Entity.class; c = c.getSuperclass()) {
            for (Method m : safeMethods(c)) {
                if (m.getParameterCount() != 0) {
                    continue;
                }
                String name = m.getName();
                if (health == null && (name.equals("getHealth") || name.equals("health"))) {
                    health = accessible(m);
                } else if (maxHealth == null && (name.equals("getMaxHealth") || name.equals("maxHealth"))) {
                    maxHealth = accessible(m);
                } else if (damage == null && (name.equals("getDamage") || name.equals("getDamageValue"))) {
                    damage = accessible(m);
                }
            }
            for (Field f : safeFields(c)) {
                String name = f.getName();
                if (healthField == null && name.equals("health")) {
                    healthField = accessible(f);
                } else if (maxField == null && (name.equals("maxHealth") || name.equals("MAX_HEALTH"))) {
                    maxField = accessible(f);
                } else if (damageField == null && (name.equals("damage") || name.equals("damageValue"))) {
                    damageField = accessible(f);
                }
            }
        }

        Probe result = new Probe(health, maxHealth, damage, healthField, maxField, damageField);
        return result.isEmpty() ? Probe.EMPTY : result;
    }

    private static Method[] safeMethods(Class<?> c) {
        try {
            return c.getDeclaredMethods();
        } catch (Throwable t) {
            return new Method[0];
        }
    }

    private static Field[] safeFields(Class<?> c) {
        try {
            return c.getDeclaredFields();
        } catch (Throwable t) {
            return new Field[0];
        }
    }

    private static Method accessible(Method m) {
        try {
            m.setAccessible(true);
            return m;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field accessible(Field f) {
        try {
            f.setAccessible(true);
            return f;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Float read(Method method, Field field, Object target) {
        Float viaMethod = call(method, target);
        if (viaMethod != null) {
            return viaMethod;
        }
        if (field == null) {
            return null;
        }
        try {
            Object value = field.get(target);
            return value instanceof Number n ? n.floatValue() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Float call(Method method, Object target) {
        if (method == null) {
            return null;
        }
        try {
            Object value = method.invoke(target);
            return value instanceof Number n ? n.floatValue() : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
