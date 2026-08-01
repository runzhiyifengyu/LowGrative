# LowGravity 飞行系统实现说明

## 功能概述
当玩家满足以下条件时，自动触发飞行模式（类似鞘翅飞行）：
1. 在主世界且高度 > 8000，或者在太空维度 (rocketnautics:deep_space)
2. 不站在方块上超过 0.3 秒（6 ticks）

## 实现文件

### 1. FlightController.java
位置：`src/main/java/com/lowgravity/client/FlightController.java`

核心逻辑控制器：
- 检测玩家所在维度（主世界高于8000或太空维度）
- 追踪玩家离地时间
- 当离地超过 0.3 秒时，标记为应该飞行

### 2. LocalPlayerMixin.java
位置：`src/main/java/com/lowgravity/mixin/LocalPlayerMixin.java`

Mixin 注入点：
- 注入到 `LocalPlayer.tick()` 方法的开头
- 每 tick 调用 FlightController.tick() 检查条件
- 如果满足条件且玩家未在飞行状态，调用 `startFallFlying()` 启动飞行

### 3. lowgravity.mixins.json
位置：`src/main/resources/lowgravity.mixins.json`

Mixin 配置文件，声明了 LocalPlayerMixin 仅在客户端加载。

### 4. 配置更新
- **neoforge.mods.toml**: 添加了 mixin 配置和 Do a Barrel Roll 的可选依赖
- **build.gradle**: 在 client run 配置中添加了 mixin.config 属性
- **LowGravity.java**: 更新主类以支持客户端事件

## 工作原理

1. 每个客户端 tick，`LocalPlayerMixin` 拦截 `LocalPlayer.tick()` 方法
2. 调用 `FlightController.tick()` 来检查当前状态：
   - 获取玩家所在维度和高度
   - 检查玩家是否在地面上
   - 如果不在地面，累计离地时间
   - 当离地时间 ≥ 6 ticks 时，设置 shouldFly = true
3. 如果 `shouldActivateFlight()` 返回 true，调用 `player.startFallFlying()` 触发飞行

## 与 Do a Barrel Roll 的关系

此实现独立于 Do a Barrel Roll 模组，直接使用 Minecraft 原版的 `startFallFlying()` 方法。
如果玩家同时安装了 Do a Barrel Roll，该模组会自动接管飞行控制，提供更丰富的飞行物理效果。

## 注意事项

- 这是纯客户端逻辑，不影响服务器
- 使用 NeoForge 的 Mixin 系统
- 需要 Java 21 和 NeoForge 21.1+
- 太空维度检查使用的是 `rocketnautics:deep_space`，可以根据实际情况调整
