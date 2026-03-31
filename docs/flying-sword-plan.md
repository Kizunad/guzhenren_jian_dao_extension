# Flying Sword Plan

> 适用仓库：`/workspace/guzhenren_jian_dao_extension`
>
> 参考来源：`/workspace/Guzhenren-ext/main` 中的飞剑实现、NeoForge 1.21.1 官方 Data Components / Attachments / SavedData 文档，以及公开实现案例。

这份文档不是“把兄弟仓库逐类抄过来”的搬运说明，也不是只描述理想形态的概念图。

它的目标有三个：

1. **提炼 `Guzhenren-ext` 飞剑系统真正值得继承的逻辑。**
2. **把这些逻辑收束成当前仓库可落地的轻量化架构。**
3. **以 `GameTest / runGameTestServer` 可全自动验证为最高基准，规划后续实现顺序。**

这意味着：

> **本仓库的飞剑系统首先是一个可由服务端驱动、可由 GameTest 验证的状态系统，其次才是一个靠客户端交互展示出来的玩法系统。**

---

## 0. 阅读地图

这份 plan 现在按下面的顺序组织，避免内容堆在一起：

1. **总体目标**：这份文档想解决什么问题。
2. **从 `Guzhenren-ext` 提炼出的核心经验**：哪些东西值得继承。
3. **当前仓库的设计总纲**：为什么要以 GameTest-first 作为主基准。
4. **轻量化 Core-Shell 架构**：身份、壳切换、数据归属、服务端动作面。
5. **状态归属与断言边界**：每类数据到底放在哪一层。
6. **测试策略**：GameTest / JUnit / DataGen 各自负责什么。
7. **分阶段计划**：先做什么，后做什么。
8. **系统边界与红线**：哪些东西明确不要提前做。
9. **技术边界**：GUI、动画、网络、依赖库怎么处理。
10. **目录结构**：建议的包拆分方式。
11. **当前版本的结论**：这份 plan 最终收束到什么。

---

## 1. 文档定位

当前计划采用两条同时成立的原则：

- **架构上轻量化**：不把 Minecraft 模组写成企业 Java 后端。
- **验证上严格化**：不把核心正确性建立在“真人进客户端试一试”上。

因此，这份文档里最重要的不是“先把画面做出来”，而是以下问题：

- 一把剑在 Item / Entity / Anchor 三种壳之间如何稳定转移。
- 哪些状态应该跟着哪一种壳保存。
- 哪些入口必须是服务端可直接调用的，而不是绑死在按键和包上。
- 每一个阶段应该先打通哪条 **test seam**，才能让 `runGameTestServer` 真正成为主验证路径。

---

## 2. 从 `Guzhenren-ext` 提炼出的核心经验

### 2.1 一句话总结

`Guzhenren-ext` 最值得学习的，不是某个具体伤害公式，而是它已经证明：

> **飞剑系统不能由一个实体类包打天下；它必须是“编排层 + 规则层 + 多种状态载体”的组合。**

### 2.2 真正值得保留的结论

#### 1. 稳定身份必须独立于实体 UUID

- 飞剑实体会被召回、销毁、恢复。
- 因此实体 UUID 不能代表“这把剑是谁”。
- 必须有一个跨生命周期稳定的 `stableSwordId`。

#### 2. Packet 不是业务核心，Controller / Action Surface 才是

在 `Guzhenren-ext` 中，客户端输入最终也是落到服务端编排层上。真正的价值不在按键本身，而在：

- 选中哪把剑
- 切哪种模式
- 召回 / 恢复 / 绑定 / 解绑时实际发生了什么

这说明当前仓库不应把网络包当作系统中心，而应把**服务端可直接调用的动作面**当作中心。

#### 3. AI / Motion / Combat 分层是正确的

`SwordAIDriver`、`SwordMotionDriver`、`SwordCombatOps` 的拆分非常有价值：

- AI 决定“要做什么”
- Motion 决定“怎么飞过去”
- Combat 决定“怎么命中和结算”

这既有助于扩展，也有助于测试。

#### 4. 在线态、玩家态、存储态不能混成一团

兄弟仓库虽然比较重，但有一个结论是对的：

- 在线飞剑实体状态，不等于玩家长期关系状态
- 玩家长期关系状态，不等于召回后的存储态
- 同步给客户端看的状态，也不等于服务端保存的真状态

当前仓库必须保留这种**状态归属清晰**的思路，只是实现上要更轻。

#### 5. 测试定义了架构真正承诺的行为边界

兄弟仓库很多设计是否成立，最终都不是靠注释定义，而是靠测试定义：

- 召回 / 恢复后身份是否保留
- withdrawn 记录是否被拒绝恢复
- 训练是否只修改 Item 态数据
- 绑定 / 解绑 / 冷却 / 反噬是否按预期执行

对当前仓库来说，这个经验要进一步强化：

> **以后每一条核心机制，都应先想清楚它如何通过 JUnit 或 GameTest 被验证。**

### 2.3 不直接继承的部分

`Guzhenren-ext` 里有价值的是设计信号，不是全部具体形态都要照搬。

当前仓库不应直接继承以下倾向：

- 过多 attachment 让状态分散得过细
- 为当前阶段不存在的问题预埋重型事务骨架
- 让客户端输入路径天然变成核心流程入口
- 在基础壳切换还没稳之前，就引入大量成长 / 本命 / 阵法深层系统

---

## 3. 当前仓库的设计总纲

### 3.1 最高基准：GameTest First + Server Action Surface

从现在开始，飞剑系统的最高基准不是“先尽快做出一个可手玩 demo”，而是：

> **所有关键行为都必须优先设计为可由服务端直接驱动，并能在 `./gradlew runGameTestServer` 中自动验证。**

因此，系统中心应当是统一的服务端动作面，而不是按键或网络包本身。正确依赖关系应该是：

```text
GameTest / Packet / Block Interaction / Future UI
                    ↓
         Server-side Sword Actions / Controller
                    ↓
      Item Shell / Entity Shell / Anchor Shell
```

这条基准带来几个直接后果：

1. **服务端动作面优先于网络包。**
2. **状态切换优先于交互手感。**
3. **测试缝优先于功能堆叠。**
4. **客户端输入、HUD、粒子、动画都是外层适配，不是正确性来源。**

### 3.2 以 test seam 而不是“可玩感”来拆工作

当前仓库的实现阶段应优先围绕这些 seam：

- `Item -> Entity`
- `Entity -> Item`
- `Entity -> Anchor`
- orbit / hover / recall 的 tick 行为
- death / respawn
- inventory full
- chunk unload / reload
- `/give` / creative clone 防刷
- targeting / combat / parry
- anchor / formation 行为

换句话说：

> **先把每条关键状态路径做成可被测试服务器驱动和断言的路径，再让玩家通过输入去触发这些路径。**
### 3.3 当前阶段的成功标准

当前计划真正追求的是：

- 每个关键壳切换都有服务端入口
- 每个关键壳切换都有自动化测试
- 每个阶段结束时都能通过 GameTest 回归
- 手动进入客户端只用于观察体验，不作为“功能是否正确”的主要依据

---

## 4. 轻量化 Core-Shell 架构

### 4.1 `stableSwordId` 是唯一稳定身份

- 每把剑首次创建时生成一个 `UUID`
- 后续召回、恢复、转移都保留这个值
- 不额外包装 `SwordCoreId` 类型

`stableSwordId` 不是“抽象概念上的 id”，而是未来所有 GameTest 断言里最稳定的锚点之一。

### 4.2 Single Active Shell

同一时刻，同一把剑只能以一种可写形态存在：

- Item
- Entity
- Anchor

这条规则主要依靠**代码流程**保证，而不是额外 Guard 体系保证。

### 4.3 Move Semantics

壳切换是转移，不是复制：

- Item -> Entity：成功生成实体后再消耗物品
- Entity -> Item：成功创建并回收物品后再移除实体
- Entity -> Anchor：成功写入阵眼后再移除实体

失败时采取最简单、最可预测的行为：

- 新壳创建失败，则旧壳保留
- 给出提示或保持原状态
- 不引入 rollback journal / pending transition / startup recovery workflow

### 4.4 数据跟着活跃壳走

飞剑主数据不额外抽成全局 Repository / SavedData 主数据库。

数据归属如下：

- **Item 态**：`DataComponents`
- **Entity 态**：`addAdditionalSaveData / readAdditionalSaveData`
- **Anchor 态**：`saveAdditional / loadAdditional`

这比做一个世界级总库更符合 Minecraft 的原生数据流。

### 4.5 玩家侧只维护轻量注册表

玩家仍然需要知道：

- 我有哪些剑
- 它们当前位于哪一种壳

这层应放在玩家 Attachment 中，只做轻量索引，例如：

```java
record SwordRegistryEntry(
    UUID stableSwordId,
    ShellType currentShell,
    @Nullable UUID entityId
) {}
```

注意：

- 它是**便利索引**，不是真相源
- 当前阶段不做自动重建；如果索引失配，优先让 action 返回失败结果
- 后续如果确有需要，只考虑通过背包、已加载实体、阵眼交互对象提供**手动重建入口**

### 4.6 服务端动作面

当前仓库应显式建立一个服务端动作层。它不需要复杂框架，但需要稳定边界。

建议形态类似：

```java
public final class SwordActions {

    public static boolean releaseFromStack(ServerPlayer player, int slot) { ... }

    public static boolean recallByStableId(ServerPlayer player, UUID stableSwordId) { ... }

    public static boolean transferEntityToAnchor(ServerPlayer player, UUID stableSwordId, BlockPos anchorPos) { ... }

    public static boolean extractFromAnchor(ServerPlayer player, BlockPos anchorPos) { ... }

    public static boolean setMode(ServerPlayer player, UUID stableSwordId, SwordMode mode) { ... }
}
```

约束：

- `SwordActions` 不应返回 `void`
- 返回值应是 `boolean` 或一个轻量的 result enum，用于表达成功 / 失败 / 失败原因
- `SwordActions` 内部不直接承担玩家消息发送职责
- 成功/失败反馈交给调用者：packet handler 可以发消息，GameTest 直接断言返回值和世界状态

这些方法的调用者可以是：

- GameTest
- Packet handler
- 方块交互逻辑
- 将来的命令 / UI

**核心逻辑不能只存在于 packet handler 里。**

### 4.7 GameTest 中的玩家获取

在 GameTest 中，如果动作面需要 `ServerPlayer`，应优先使用 NeoForge 的 `FakePlayerFactory.get()` 获取测试玩家。

原因：

- 它和 `ServerPlayer` 类型兼容
- 生命周期比已废弃的 mock player helper 更稳定
- 更符合当前 NeoForge 的长期方向

这意味着：

- `SwordActions` 的方法签名仍可保持 `ServerPlayer`
- GameTest 通过 `FakePlayer` 进入同一条服务端动作路径
- 不要让 `SwordActions` 依赖“必须能向真实客户端发消息”这类前提

### 4.8 运行时分层

保留以下运行时分层：

- `SwordActions / Controller`：什么时候做、由谁触发
- `SwordAIDriver`：当前模式与目标选择
- `SwordMotionDriver`：速度、方向、到达判定
- `SwordCombatOps`：伤害、命中、反击等结算

这样做的好处是，每层都更容易在 JUnit 或 GameTest 中被隔离验证。

### 4.9 运动行为的确定性要求

只要某个行为要由 GameTest 断言，它就必须是确定性的。

对 orbit / hover / recall，当前 plan 要求：

- 运动参数应由服务端常量或 `SwordData` 字段决定
- 不依赖客户端帧率
- 不依赖随机扰动作为核心行为
- tick 数与位置变化之间应保持可推导关系

这不要求现在就把所有数值永久冻结进架构文档，但要求在实际实现前，先把用于测试的运动参数定义清楚。

### 4.10 架构图

```mermaid
flowchart LR
    subgraph CALLERS["Callers"]
        GT["GameTest"]
        PKT["Packet Handler"]
        BLK["Block / Item Interaction"]
        UI["Future UI / Keybind"]
    end

    subgraph SERVER["Server Action Surface"]
        ACT["SwordActions / Controller"]
        REG["SwordRegistryAttachment"]
    end

    subgraph ITEM["Item Shell"]
        STACK["Sword ItemStack"]
        COMP["DataComponent<SwordData>"]
    end

    subgraph ENTITY["Entity Shell"]
        ENT["FlyingSwordEntity"]
        RT["Runtime State\norbit / hover / recall"]
        ENBT["SwordData in NBT"]
        ESYNC["SynchedEntityData\nvisual only"]
    end

    subgraph ANCHOR["Anchor Shell"]
        BE["SwordAnchorBlockEntity"]
        ANBT["SwordData in NBT"]
        ALOC["Anchor Local State"]
    end

    GT --> ACT
    PKT --> ACT
    BLK --> ACT
    UI --> ACT

    ACT --> STACK
    ACT --> ENT
    ACT --> BE
    ACT --> REG

    STACK --> COMP
    ENT --> RT
    ENT --> ENBT
    RT --> ESYNC
    BE --> ANBT
    BE --> ALOC
```

---

## 5. 状态归属与断言边界

| 状态类别 | 主要载体 | 用途 | 备注 |
|---|---|---|---|
| 飞剑主数据 | `SwordData` | 跨壳保留的核心数据 | 跟随活跃壳保存 |
| 物品壳状态 | `DataComponent<SwordData>` | Item 态真状态 | 适合背包 / 掉落 / 训练前置 |
| 实体壳持久化状态 | Entity NBT | Entity 态真状态 | 由区块保存机制处理 |
| 实体壳运行态 | Entity 字段 / runtime state | orbit / hover / recall / target cache | 不要求全部长期持久化 |
| 客户端展示态 | `SynchedEntityData` | 渲染所需同步 | 不是主真相源 |
| 阵眼壳状态 | BlockEntity NBT + local fields | Anchor 态真状态 | 连接 / 区域效果是本地状态 |
| 玩家索引态 | `SwordRegistryAttachment` | 快速查询、UI 展示、辅助定位 | 可重建，不是主数据库 |
| 纯规则态 | 普通 Java 类 | 模式切换、数值、窗口判断 | 优先做成可单测 |

当前仓库的设计里，要特别避免两种混乱：

1. 把“客户端展示需要的数据”误当成服务端真状态。
2. 把“玩家索引附件”误做成真正的持久化主库。

---

## 6. 测试策略

### 6.1 总原则

飞剑系统必须满足以下验证顺序：

1. **纯逻辑优先 JUnit**
2. **世界交互优先 GameTest**
3. **资源改动优先 DataGen 验证**
4. **手动进客户端观察只做补充，不做主判断**

### 6.2 JUnit 负责什么

适合 JUnit 的内容：

- `SwordData` Codec / 序列化逻辑
- ItemStack copy / split / merge 的底层语义
- Attachment copy / transfer 的底层语义
- Entity / BlockEntity NBT round-trip
- mode 切换规则
- 目标选择 fallback
- 速度 / 轨迹计算中的纯数学部分
- 招架窗口、冷却窗口、数值规则
- 纯状态机与工具类

### 6.3 GameTest 负责什么

适合 GameTest 的内容：

- 释放飞剑
- 飞剑环绕 / 悬停 / 召回
- 回到背包或掉落
- inventory full 回收策略
- death / respawn 相关的世界内行为
- chunk lifecycle 相关的世界内行为目标
- `/give` / creative clone 防刷的服务端结果
- 实体与阵眼之间的转移
- 攻击、弹反、区域效果等世界内交互

说明：

- 某些生命周期边界在 GameTest 中难以完整、稳定地复现；这类情况可以用 JUnit 补底层语义验证
- 但这不意味着它们从整体测试计划中被移除，只是把“世界内流程验证”和“底层数据语义验证”拆开处理

### 6.4 GameTest 设计规则

为了让测试服务器真正成为主验证路径，应遵守以下规则：

#### 1. 测试直接走服务端动作面

GameTest 应优先直接调用 `SwordActions / Controller`，而不是模拟客户端按键流程。

如果测试需要玩家对象，应优先通过 `FakePlayerFactory.get()` 建立测试玩家，再进入统一服务端动作路径。

#### 2. 每个关键机制都要有可追踪场景

- 一个 `.nbt` 结构
- 一个对应的 Java 测试脚本
- 场景名与测试方法名可映射

#### 3. 使用可预测的 tick 窗口

需要等待的行为要明确写清：

- 多少 tick 后应该抵达 orbit
- 多少 tick 后 recall 应完成
- 多少 tick 内 parry 判定有效

#### 4. 不把客户端语义塞进测试前提

测试不应依赖：

- 人工按键
- 手动打开 GUI
- 肉眼观察粒子或动画
- 客户端专属状态

### 6.5 不要写“测试戏”

以下内容不应进入当前计划：

- revision conflict handling
- crash recovery simulation
- duplicate active shell detection 这种“假设代码写错会怎样”的表演式测试
- 为不存在的并发场景做回滚测试

### 6.6 变更后的最低验证清单

只要改到玩法、资源或核心逻辑，最低验证仍然是：

```bash
./gradlew test
./gradlew runData
./gradlew runGameTestServer
```

---

## 7. 分阶段计划（按 test seam 排序）

### Phase 1：服务端基础闭环

#### 目标

建立飞剑最基础的服务端动作面和可测试壳切换闭环。

#### 产出

- `SwordData` + Codec + `DataComponentType`
- `SwordItem`
- `FlyingSwordEntity`
- `SwordRegistryAttachment`
- 一组基础 `SwordActions`
- 基础模式：`ORBIT / HOVER / RECALL`
- 让 packet / item interaction 只做这些 action 的薄包装

#### Phase 1 动作契约

在进入实现前，至少要把第一批 `SwordActions` 的可测契约写清楚。最小集合包括：

##### `releaseFromStack(player, slot)`

- 前置：`slot` 中是包含 `SwordData` 的 `SwordItem`
- 成功后置：
  - 物品被正确消耗或移除
  - 场景中出现对应的 `FlyingSwordEntity`
  - `stableSwordId` 从 Item 正确转移到 Entity
  - `SwordRegistryAttachment` 更新为 Entity 壳
- 失败后置：
  - 返回失败结果
  - Item 不消耗
  - 不生成第二个壳

##### `recallByStableId(player, stableSwordId)`

- 前置：场景中存在匹配该 `stableSwordId` 的飞剑实体
- 成功后置：
  - 若背包可容纳，则 Entity 消失并转回 Item
  - `stableSwordId` 保持不变
  - `SwordRegistryAttachment` 更新为 Item 壳
- 特殊成功路径：
  - 若背包已满，则实体转为玩家附近的掉落物，而不是无声丢失
- 失败后置：
  - 找不到目标时返回失败结果
  - 不凭空生成新壳

##### `setMode(player, stableSwordId, mode)`

- 前置：场景中存在匹配实体
- 成功后置：实体模式切换为目标模式
- 失败后置：找不到目标时返回失败结果

这些契约不是测试样例，而是后续所有 GameTest 断言的上游依据。没有契约的 action，不应直接进入实现。

#### 必须覆盖的测试

- JUnit：`SwordData` Codec、基础模式规则
- GameTest：`Item -> Entity -> orbit/hover -> recall -> Item`

#### 完成标准

> GameTest 可以在没有人工介入的情况下，完成一把飞剑的释放、运行、召回和结果断言。

---

### Phase 2：生命周期与防刷加固

#### 目标

把最真实、最常见的 Minecraft 生命周期问题补齐。

#### 产出

- stack split / merge 约束
- inventory full 回收策略
- death / respawn 处理
- chunk unload / reload 后的可恢复行为
- `/give` / creative clone 防刷
- `copyOnDeath` 配置与重建逻辑
- JUnit 补充：Attachment 数据迁移、NBT round-trip、copy 语义

#### 必须覆盖的测试

- GameTest：背包满
- GameTest：死亡 / 重生相关世界内行为
- GameTest：区块生命周期相关世界内行为目标
- GameTest：clone / duplication 防护
- JUnit：Attachment copy / transfer、Entity/BlockEntity NBT round-trip、ItemStack copy / split 语义

#### 完成标准

> 关键生命周期边界都已能由测试服务器稳定复现和回归，而不是靠手工补查。

---

### Phase 3：基础战斗 seam

#### 目标

在基础壳切换稳定之后，引入最小战斗闭环。

#### 产出

- `SwordAIMode` 扩展
- `SwordTargeting`
- `SwordCombatOps`
- 基础追击 / 命中
- 完美招架窗口与服务端判定

#### 必须覆盖的测试

- JUnit：窗口 / 选择逻辑
- GameTest：攻击生物、招架成功 / 失败路径

#### 完成标准

> 战斗相关正确性可以被服务端测试直接覆盖，而不依赖客户端预测或肉眼观察。

---

### Phase 4：Anchor 与基础阵法 seam

#### 目标

引入第三种活跃壳，并建立局部阵法系统。

#### 产出

- `SwordAnchorBlock`
- `SwordAnchorBlockEntity`
- `Entity -> Anchor`、`Anchor -> Entity / Item`
- 节点连接
- 基础区域效果

#### 必须覆盖的测试

- GameTest：插剑成阵眼
- GameTest：阵眼间连接
- GameTest：区域效果触发与解除

#### 完成标准

> 阵眼相关行为已形成完整的壳切换与区域效果测试链，而不是只有概念图。

---

### Phase 5：进阶系统（本命 / 训练 / 过载 / 共鸣）

这一阶段建议进一步拆成两个子阶段，避免把长期关系系统和成长系统一次性打包。

#### Phase 5a：本命与长期绑定关系

##### 目标

建立玩家与飞剑之间的长期身份关系，但不把训练与共鸣收益一并塞进同一轮实现。

##### 产出

- 本命绑定 / 解绑
- 召回 / 恢复后的身份连续性
- 本命状态与 `stableSwordId` 的一致性

##### 测试

- JUnit：状态机 / 绑定规则
- GameTest：绑定、解绑、召回后身份保持

#### Phase 5b：训练、共鸣与过载

##### 目标

在本命关系稳定后，再引入成长推进与资源波动系统。

##### 产出

- Item 态训练推进
- 共鸣收益
- 过载与恢复

##### 测试

- JUnit：奖励映射 / 数值规则 / 过载状态机
- GameTest：训练与 Item 态协同、共鸣/过载结果在世界内的表现

#### 完成标准

> 本命系统与成长系统分别拥有独立 seam、独立测试，不再作为一个大杂烩阶段推进。

---

### Phase 6：高级战斗与修炼扩展

这一阶段也应进一步拆开，而不是把多个高复杂系统丢进同一个桶里。

#### Phase 6a：空间切裂

- 独立战斗机制
- 优先作为单独 seam 规划与验证

#### Phase 6b：蛊虫能力

- 独立能力系统
- 与基础飞剑壳切换分离验证

#### Phase 6c：道痕与复合杀招

- 依赖前面战斗 / 修炼扩展站稳后再进入
- 属于后期复合系统，不应提前混入基础阶段

---

## 8. 系统边界与红线

### 8.1 客户端与渲染是外层，不是主线

- 客户端输入、HUD、粒子、动画都应建立在已正确的服务端逻辑之上
- 如果一个功能只能通过客户端交互验证，它就还没准备好
- 不要让 GUI / 动画库阻塞飞剑核心逻辑

### 8.2 不做世界级主数据库

以下方向继续明确禁止：

- `SwordCoreRepository`
- `SwordWorldIndexSavedData`
- `SwordOwnershipRecord`
- 任何把飞剑主数据集中成“世界主库”的方案

### 8.3 不做后端式流程套壳

以下方向继续明确禁止：

- `Service + Validator + Guard + Result` 套路
- revision / optimistic locking / stale revision rejection
- idempotent retry / rollback journal / startup recovery workflow

壳切换应该是清晰的普通方法，而不是为不存在的问题设计的框架。

### 8.4 高级系统延后，不抢基础 seam

在基础壳切换、生命周期和服务端动作面没有站稳之前，不应提前展开：

- 大规模阵法联动
- 持久化空间裂痕
- 复杂成长树
- 永久区域法则改写
- 需要大量客户端表现配合才能判断正确性的机制

### 8.5 注册表重建不是当前阶段承诺

`SwordRegistryAttachment` 作为轻量索引，长期上允许重建；但这不应在当前阶段被写成含糊的“自动兜底承诺”。

当前边界是：

- Phase 1-2 不做自动重建
- 注册表不一致时，action 应返回失败结果，而不是默默修复
- 手动重建入口或自动重建策略，只有在真实 bug 模式出现后再设计

---

## 9. 技术边界

### 9.1 Owo-UI

项目已引入 `owo-lib-neoforge`，但在确认 NeoForge 1.21.1 上实际稳定之前，不应让 GUI 方案反向主导飞剑架构。

如果运行链路有问题，应回退到原版 `Screen`。

### 9.2 GeckoLib / AzureLib

在飞剑服务端逻辑还未稳定前，不引入这类模型 / 动画库来驱动设计。

### 9.3 Framework (MrCrayfish)

在需要复杂持握动画之前，不应提前引入。

### 9.4 网络层约束

- 网络包应尽量薄
- 网络层只传达意图，不承载核心业务
- packet handler 内部应尽快落到统一的服务端动作面

---

## 10. 推荐目录结构

```text
dev.guzhenren.jian_dao_extension.sword
dev.guzhenren.jian_dao_extension.sword.item
dev.guzhenren.jian_dao_extension.sword.entity
dev.guzhenren.jian_dao_extension.sword.anchor

dev.guzhenren.jian_dao_extension.combat
dev.guzhenren.jian_dao_extension.formation
dev.guzhenren.jian_dao_extension.cultivation

dev.guzhenren.jian_dao_extension.network
dev.guzhenren.jian_dao_extension.client
dev.guzhenren.jian_dao_extension.gametest.sword
```

原则：

- `sword`：剑本身、壳切换、核心动作面
- `combat`：伤害、招架、空间类攻击
- `formation`：阵眼、连接、区域效果
- `cultivation`：本命、训练、蛊虫、道痕等扩展
- `network`：payload 与 handler
- `client`：输入、UI、渲染适配

## 10.1 推荐测试模板策略

飞剑系统不应为每个测试用例各自维护一个专用 `.nbt` 场景。

当前推荐策略是：

- 保留少量共享的通用测试模板
- 用 Java GameTest 脚本动态布置具体条件
- 只有当空间布局本身就是被测对象时，才增加专用场景模板

例如：

- 通用飞剑测试平台：用于 release / orbit / recall / inventory full
- 通用战斗测试平台：用于 mob、追击、弹反等测试

这样可以减少模板维护成本，并让测试逻辑继续留在 Java 侧。

---

## 11. 当前版本的结论

当前计划最终追求的是：

> **把飞剑系统做成一个以服务端动作面为中心、以活跃壳为真状态载体、以 GameTest 自动回归为主验证路径的长期可扩展系统。**
