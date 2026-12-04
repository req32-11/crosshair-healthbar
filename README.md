# Crosshair Healthbar

准星血条 —— 瞄准生物时在准星下方显示血条。方块永远不显示血条。

- **只对实体生效**：判定用原版 `Minecraft#crosshairPickEntity`，瞄方块时它是 `null`，所以“方块不显示”是天然成立的。
- **生物全显示**：末影龙、BOSS、敌对生物、村民、动物、盔甲架（`LivingEntity`）都在内。
- **非生物实体可选**：矿车这类没有 `LivingEntity` 但内部有血量/损伤的实体，通过反射解析，开关是 `showNonLiving`。
- **可扩展**：`HealthApi.register(...)` 允许第三方为任意实体提供血量来源。

## 游戏内设置

按 **右 Shift**（默认）打开设置界面，也可以在 **选项 → 控制 → 按键绑定 → 准星血条** 里改成任意键。

界面是九宫格式的按钮网格，点一下就切换：

| 格子 | 说明 |
| --- | --- |
| 总开关 | 整个模组的开关 |
| 血条 / 名称 / 数值 / 吸收护盾 | 血条各部件单独开关 |
| 生物 | 是否给 `LivingEntity` 显示 |
| 玩家血条 | 准星指向其他玩家时是否显示血条（独立开关） |
| 玩家护甲 | 准星指向其他玩家时是否在名字上方显示「护甲 N」（独立开关，无护甲不显示） |
| 非生物实体 | 是否给矿车这类实体显示 |
| 全部实体（生物+实体） | 一键全开 / 全关 |
| 平滑动画 / 受伤残影 | 视觉细节 |
| 最大距离 / 血条宽度 / 血条高度 / 竖直偏移 | 点一下循环到下一档 |
| 调试信息 | 在血条下方打印目标类名、血量与是否生物，用来排查矿车这类实体 |

底部三个按钮：**重置**、**保存**、**完成**。点任意格子都会即时落盘，`保存` 会再强制写一次，首次启动会自动生成一份默认配置；`重置` 会用内置默认值（生物 开 / 非生物实体 关 / 玩家血条 关 / 玩家护甲 关）覆盖整个配置文件；关界面时也会兜底保存一次。

## 配置文件

首次改设置后会生成 `config/crosshair_healthbar.json`：

```json
{
  "enabled": true,
  "showBar": true,
  "showName": true,
  "showValue": true,
  "showAbsorption": true,
  "showLiving": true,
  "showNonLiving": true,
  "maxDistance": 32.0,
  "barWidth": 110,
  "barHeight": 7,
  "offsetY": -44,
  "smooth": true,
  "damageGhost": true,
  "debug": false
}
```

缺失字段自动回落到默认值，升级版本不用删配置。`debug` 打开后血条下方会显示目标类名和解析出的血量，用来确认某个实体（比如矿车）有没有被正确识别。

## 给其他模组用的接口

```java
import com.req32.crosshairhealthbar.client.HealthApi;
import com.req32.crosshairhealthbar.client.HealthInfo;

HealthApi.register(entity -> {
    if (entity instanceof MyRobot robot) {
        return new HealthInfo(
                robot.getEnergy(),
                robot.getMaxEnergy(),
                0.0F,
                entity.getDisplayName(),
                false); // false = 非生物，会受 showNonLiving 开关约束
    }
    return null; // 不认识就交给下一个解析器
});
```

解析顺序：`LivingEntity` 内置 → 自定义解析器（按注册顺序）→ 反射兜底（`getHealth` / `getMaxHealth` / `getDamage` 或同名字段）。

## 构建

NeoForge `26.1.2` / Java 25 工具链，Gradle 8.14.3。

```bash
./gradlew build
```

产物在 `build/libs/`。仓库自带 GitHub Actions 工作流（`workflow_dispatch` + push），也可以在 Actions 页手动跑。

## License

MIT
