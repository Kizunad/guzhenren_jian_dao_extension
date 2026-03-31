# AGENTS.md

## 项目基线
- Minecraft: **1.21.1**
- NeoForge: **21.1.222**
- Java: **21**
- Gradle: 使用官方 **ModDevGradle** 脚手架
- UI 库: **owo-lib-neoforge 0.12.15.1-beta.6+1.21**

## 目录约定
- `src/main/java/`：正式模组代码
- `src/main/templates/META-INF/neoforge.mods.toml`：模组元数据模板
- `src/main/resources/data/<modid>/structure/*.nbt`：GameTest 场景结构文件
- `src/test/java/`：JUnit 5 纯 Java 测试
- `src/generated/resources/`：**DataGen 输出目录**，由 `runData` 生成，不手写

## 工程约束
- 注册内容统一走 `DeferredRegister`
- 客户端专属逻辑放到 `client/` 包或 `Dist.CLIENT` 限定类中
- 不要在通用代码里直接引用客户端类
- `src/generated/resources/` 是运行时资源输入的一部分，但它的内容应始终由 DataGen 重新生成

## 飞剑 / 剑道系统的总体架构约束

这些约束来自本仓库对 `Guzhenren-ext` 飞剑代码的提炼，以及两轮架构审查后的收束结论。它们是长期性的总体规范，不记录阶段性口号。

### 1. 以服务端可验证闭环为最高优先级
- 飞剑核心逻辑必须优先设计成**可由服务端直接驱动，并可通过 `./gradlew runGameTestServer` 自动验证**的形式
- 不要把正确性建立在人工进入客户端、手动按键、手动观察动画的路径上
- 网络包、热键、HUD、粒子、动画是外层适配，不是核心逻辑中心
- 如果一个功能无法脱离客户端交互被验证，它就还没有准备好
- GameTest 需要玩家对象时，优先使用 NeoForge `FakePlayerFactory.get()`，不要依赖已废弃的 mock player helper

### 2. 数据跟着活跃壳走
- 飞剑数据不额外抽成全局 Repository / SavedData 主数据库
- Item 态：数据放在 `DataComponents`
- Entity 态：数据放在 `addAdditionalSaveData` / `readAdditionalSaveData`
- Anchor 态：数据放在 `saveAdditional` / `loadAdditional`
- 玩家如果需要查看“我有哪些剑”，使用**玩家 Attachment 的轻量注册表**，不要建立世界级索引系统
- 玩家轻量注册表只是便利索引，不是真相源；当前阶段失配时不做自动重建，应先让动作显式失败；后续如有需要，只考虑手动重建入口

### 3. `stableSwordId` 是唯一稳定身份
- 每把剑首次创建时生成一个 `UUID` 作为 `stableSwordId`
- 后续召回、恢复、转移都保留该值
- 不要为它额外包装 `SwordCoreId` 之类的类型，普通 `UUID` 字段就够了

### 4. Single Active Shell + Move Semantics
- 同一时刻，同一把剑只能以一种可写形态存在：Item / Entity / Anchor 三选一
- 壳切换是“转移”不是“复制”
- Item -> Entity：**成功生成实体后** 再消耗物品
- Entity -> Item：**成功创建并回收物品后** 再 `discard()` 实体
- Entity -> Anchor：**成功写入阵眼后** 再移除实体
- 这条规则主要靠**代码流程保证**，不要优先引入 Guard / Validator / Result / Transaction Service 套壳

### 5. 优先普通方法与清晰动作面，不要为小流程发明框架
- 三五行能写完的壳切换，不要拆成 `Service + Validator + Guard + Result`
- 单线程 tick 环境下，不要引入 revision conflict、optimistic locking、idempotent retry 之类后端式术语和机制
- 核心动作应有清晰的服务端入口，便于 GameTest、packet handler、方块交互等共同调用
- 核心动作应返回可断言的结果（如 `boolean` 或轻量 result enum），不要把玩家消息发送混进动作语义里
- 只有在真实 bug 模式反复出现后，才允许补抽象层

### 6. 只处理真实会发生的 Minecraft 风险
- **必须处理**：
  - 背包满
  - 死亡 / 重生
  - 区块卸载 / 加载
  - `/give` / creative clone 防刷
  - ItemStack split / merge
- **不要为了幻想问题预埋复杂机制**：
  - revision conflict
  - crash recovery simulation
  - 数据库级事务回滚
  - “如果服务器正好在这两行代码之间崩溃”的完整恢复框架

### 7. 分系统拆包，不把所有东西塞进 `sword`
- `sword`：剑本身、壳切换、实体/物品/阵眼基础设施
- `combat`：弹反、空间切裂、基础伤害结算
- `formation`：阵法、节点连接、区域效果
- `cultivation`：蛊虫、肉身即剑、道痕、流派等修炼扩展
- `network`：网络包定义与处理

### 8. 测试策略：只测真实边界
- JUnit 用于：纯数据结构、Codec、纯逻辑、状态机、数值规则
- JUnit 也可补充验证：ItemStack copy/split 语义、Attachment 数据迁移、Entity/BlockEntity NBT round-trip 等底层行为
- GameTest 用于：放出飞剑、召回、背包满、阵眼交互、战斗行为，以及死亡/重生、区块生命周期等世界内机制的主流程验证
- 不要写“测试戏”：比如 revision conflict、崩溃恢复、理论上的重复执行检测
- 每个关键机制都应有可追踪的 `.nbt` 场景与对应 Java 验证脚本
- 生命周期边界可以采用 **GameTest 主流程 + JUnit 底层语义补充** 的组合，而不是把世界内行为完全降级成纯单元测试
- 客户端输入、HUD、粒子、动画是后叠加层；服务端可验证逻辑必须先成立

### 9. 客户端与渲染的保守策略
- 在确认现有技术栈稳定前，不要让 GUI / 动画库阻塞飞剑核心逻辑
- 在确认 `owo` 实际可用前，不要让 GUI 方案反向主导架构
- 不要让客户端预测或客户端专属状态成为核心正确性前提
- 飞剑的可视表现可以逐步增强，但不应倒逼服务端逻辑设计

## 推荐测试配方（本项目默认标准）

### 1. 基础设施：JUnit 5
用于测试**手写纯 Java 数据结构、状态机、算法、数值规则**。

适用范围：
- 滑动窗口、缓存、调度器、配方推导、权重分配、判定逻辑
- 不依赖 `Level`、实体、方块状态同步的逻辑

执行命令：
```bash
./gradlew test
```

### 2. 游戏内交互：Mojang GameTest Framework
用于测试**方块、物品、红石行为、菜单交互、世界内机制**。

要求：
- 每个关键机制都应有一个 `.nbt` 测试场景
- 每个场景都应有对应的 Java 验证脚本
- 优先覆盖：壳切换、区块生命周期、容器行为、世界交互、战斗行为

放置位置：
- 场景：`src/main/resources/data/<modid>/structure/*.nbt`
- 脚本：`src/main/java/.../gametest/*.java`

执行命令：
```bash
./gradlew runGameTestServer
```

### 3. 资源校验：DataGen First
本项目对**配方、掉落表、blockstate、item model、lang** 采用 **DataGen 优先** 策略。

规则：
- 这些 JSON 默认都应由 DataGen 生成到 `src/generated/resources/`
- **不要手写** 配方 JSON 与掉落表 JSON
- 修改注册内容后，先跑 DataGen，再检查生成结果

执行命令：
```bash
./gradlew runData
```

## 变更后的最小验证清单
只要改到玩法、资源或核心逻辑，至少执行：

```bash
./gradlew test
./gradlew runData
./gradlew runGameTestServer
```

## 对贡献者的直接要求
- 新增玩法逻辑时，先判断它属于 **JUnit** 还是 **GameTest** 覆盖面，通常两者都要考虑
- 新增服务端动作或关键壳切换时，应优先考虑它的 GameTest 入口和断言点
- 新增资源时，优先新增/修改 DataGen provider，而不是直接落 JSON
- 新增 `.nbt` 测试结构时，结构名和测试方法名应保持可追踪映射
- 如果某个 JSON 不能由 DataGen 生成，必须在评审说明里写清楚原因
