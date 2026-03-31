# 剑道模组架构点评（三次修正版）

> 审阅对象：修正后的 `flying-sword-plan.md` + `AGENTS.md`
>
> 审阅基准：用户明确表示有足够耐心迭代，不追求 MVP 可玩，**最高优先级是 GameTest 全覆盖、无需手动介入**。
>
> 本次审阅对自身前两版的错误一并修正。

---

## 零、自我修正

### 前两版 review 中的错误

| 前版主张 | 修正 |
|----------|------|
| "两次提交内看到飞剑飞起来" | **错**。用户不追求快速可玩 demo。应以 test seam 可验证为节奏，不以"能手玩"为里程碑 |
| "Phase 0-3 太慢，压成一个 Phase" | **错**。按 test seam 拆 Phase 是对的。每个 Phase 都应有独立可回归的 GameTest 子集 |
| "先做能玩的东西" | **不适用**。用户的基准是"先做能测的东西"。可玩是副产品，不是驱动力 |
| "弹反可以较早实现，因为效果显著" | **部分错**。弹反的优先级应由它的 test seam 是否就绪决定，不是由"视觉反馈强"决定 |

修正后的 plan（当前版本）已经吸收了第一版 review 中正确的部分（删除 Repository/Validator/Guard、数据跟着壳走、Move Semantics 用代码流程保证），并且自主补上了 GameTest-first 的维度。**当前 plan 的整体方向是对的。**

下面只审剩余的硬伤和模糊地带。

---

## 一、GameTest-first 的最大硬伤：ServerPlayer

### 1.1 问题

plan 的核心动作面 `SwordActions` 的每个方法签名都是 `(ServerPlayer player, ...)`。但在 GameTest 里获取 `ServerPlayer` 的路径是：

```java
// 方式 1：原版 API — 已标记 @Deprecated(forRemoval = true)
ServerPlayer player = helper.makeMockServerPlayerInLevel();

// 方式 2：NeoForge FakePlayer
FakePlayer player = FakePlayerFactory.get(helper.getLevel(), someProfile);
```

**方式 1 的问题**：`@Deprecated(forRemoval = true)` 意味着未来某个 Minecraft 版本会删除这个方法。如果你现在依赖它写 50 个测试，升级版本时全部要改。

**方式 2 的问题**：`FakePlayer` 继承 `ServerPlayer`，但它的 `connection` 字段是 null-safe 的桩实现。大部分操作能跑，但涉及发包的操作（如 `player.sendSystemMessage()`、`player.openMenu()`）不会真的发。这对纯服务端逻辑没影响，但如果 `SwordActions` 内部在成功/失败时发消息给玩家，测试时需要注意。

### 1.2 建议

**用 `FakePlayerFactory.get()` 而不是 `makeMockServerPlayerInLevel()`**。理由：
- 不依赖即将移除的 API
- `FakePlayer` 是 NeoForge 正式维护的类，生命周期更长
- `FakePlayer` 有背包、Attachments、position 等所有 ServerPlayer 的能力

**SwordActions 内部不要依赖"能发包给玩家"**。成功/失败的反馈应该用返回值（boolean 或 enum），不要在 action 方法里直接 `player.sendSystemMessage()`。发消息是调用者的事——packet handler 发消息，GameTest 断言返回值。

### 1.3 具体做法

在 `gametest` 包里加一个工具方法：

```java
public final class TestPlayers {
    private static final GameProfile TEST_PROFILE = 
        new GameProfile(UUID.randomUUID(), "test-sword-player");
    
    public static FakePlayer create(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), TEST_PROFILE);
        // 传送到测试区域内
        player.moveTo(helper.absolutePos(new BlockPos(1, 2, 1)), 0, 0);
        return player;
    }
}
```

**硬边界**：
- **禁止**在 GameTest 中使用 `makeMockServerPlayerInLevel()`
- **SwordActions 的方法签名保持 `ServerPlayer`**（`FakePlayer` 是其子类，直接兼容）
- **SwordActions 的返回值必须是可断言的**，不能是 `void`

---

## 二、GameTest 的实际覆盖能力审查

plan 列了大量"必须覆盖的测试"。逐条审查哪些 GameTest 能做、哪些做不了：

### 2.1 能做，且做法清晰

| 测试目标 | GameTest 做法 |
|----------|--------------|
| Item → Entity 释放 | 给 FakePlayer 背包放剑，调用 `SwordActions.releaseFromStack()`，断言背包空 + 场景中存在 FlyingSwordEntity |
| Entity → Item 召回 | spawn FlyingSwordEntity，调 `SwordActions.recallByStableId()`，等 N tick 后断言 Entity 消失 + 背包有剑 |
| orbit 行为 | 释放后等 N tick，断言 Entity 距离 player 在 [minRadius, maxRadius] 范围内 |
| 攻击生物 | spawn 一只 mob，释放飞剑设为 HUNT，等 N tick，断言 mob 血量下降或死亡 |
| 插剑成阵眼 | 放置 AnchorBlock，调 `SwordActions.transferEntityToAnchor()`，断言 Entity 消失 + BlockEntity 包含 SwordData |
| 弹反判定 | spawn 一只 mob，在 FakePlayer 身上设 `lastParryTick`，让 mob 攻击，断言 player 未受伤 + mob 受伤 |
| inventory full | 填满 FakePlayer 背包，执行 recall，断言 Entity 转为掉落的 ItemEntity |
| `/give` 防刷 | 直接给 FakePlayer 背包放两个相同 stableSwordId 的剑，断言系统拒绝或清除第二个 |
| stack split | 尝试 `ItemStack.split()` 操作飞剑物品，断言分出的 stack 不包含 SwordData（或飞剑物品 maxStackSize = 1，这个更简单）|

### 2.2 能做，但需要特殊处理

| 测试目标 | 难点 | 解法 |
|----------|------|------|
| death / respawn | FakePlayer 不能真的"死亡重生"——`FakePlayer.die()` 不会触发完整的重生流程 | 不要测"死亡重生流程"，测"copyOnDeath 的数据行为"：手动调用 `player.getData(ATTACHMENT).copyTo(newPlayer)` 然后断言数据正确。这是 JUnit 更适合的 |
| recall 过程中的飞行轨迹 | 需要精确 tick 数 | 在 `SwordMotionDriver` 中用**常量速度**，不要用加速度模型。这样"距离 / 速度 = tick 数"是可预测的 |

### 2.3 做不了或不值得做

| 测试目标 | 为什么做不了 | 替代方案 |
|----------|-------------|---------|
| chunk unload / reload | GameTest 的测试区域由 `StructureBlockEntity` 管理，无法手动触发区块卸载。强行操作 `ChunkMap` 在 GameTest 上下文中极不稳定 | **改用 JUnit 测序列化**：把 Entity 的 `saveWithoutId(CompoundTag)` → `readAdditionalSaveData(CompoundTag)` 做 round-trip 断言。区块卸载本质上就是序列化 + 反序列化，测这个等价 |
| 真正的 creative clone（中键拾取） | 需要客户端行为触发 `ServerboundPickItemPacket` | **改用直接方法测试**：调用 `stack.copy()` 然后断言 copy 的行为符合预期（maxStackSize=1 或 copy 时清除 stableSwordId）|
| 时序极端的弹反窗口验证 | GameTest tick 是确定性的，但 tick 精度就是 50ms，0.2 秒 = 4 tick 的窗口在 GameTest 中反而太好测了——没有网络延迟问题 | 这其实是 GameTest 的优势：确定性 tick 让弹反窗口可以精确到 1 tick 断言 |

### 2.4 结论：调整 plan 的测试归属

**硬边界**：
- **chunk unload/reload** 从 GameTest 移到 **JUnit**（测 NBT round-trip）
- **death/respawn** 从 GameTest 移到 **JUnit**（测 Attachment copyOnDeath 数据迁移）
- **creative clone** 从 GameTest 移到 **JUnit**（测 `ItemStack.copy()` 行为）
- **GameTest 专注于**：壳切换的完整服务端流程、tick 行为断言、实体生命周期、战斗结算

---

## 三、plan 中仍然模糊的"可测契约"

plan 说"每个阶段结束时都能通过 GameTest 回归"，但没有定义每个 action 的**可测契约（testable contract）**。缺了这个，GPT 写测试时又会"稳稳兜住"——写一堆似是而非的断言。

### 3.1 Phase 1 每个 action 的精确契约

```
releaseFromStack(player, slot):
  前置：player.inventory[slot] 是 SwordItem 且包含 SwordData
  后置：
    - player.inventory[slot] 为空
    - 场景中存在一个 FlyingSwordEntity
    - 该 Entity 的 stableSwordId == 原 ItemStack 中的 stableSwordId
    - player 的 SwordRegistryAttachment 中新增一条 entry(stableSwordId, ENTITY, entityId)
  失败：
    - 如果 slot 不是 SwordItem → 返回 false，无副作用
    - 如果 addFreshEntity 失败 → 返回 false，ItemStack 不消耗

recallByStableId(player, stableSwordId):
  前置：场景中存在 stableSwordId 匹配的 FlyingSwordEntity
  后置（N tick 后）：
    - Entity 被 discard
    - player 背包中新增 SwordItem，其 SwordData.stableSwordId 匹配
    - SwordRegistryAttachment 中该 entry 更新为 (stableSwordId, ITEM, null)
  失败：
    - 找不到 Entity → 返回 false
    - 背包满 → Entity 转为 ItemEntity 掉落在 player 位置

setMode(player, stableSwordId, mode):
  前置：场景中存在匹配的 FlyingSwordEntity
  后置：Entity 的当前模式变为 mode
  失败：找不到 → 返回 false
```

**硬边界**：plan 的每个 Phase 必须像上面这样定义契约。没有契约的 action 不允许写 GameTest。不然测试会变成"调了一下方法，看看没报错"的表演。

### 3.2 orbit 的确定性行为定义

plan 多次提到 orbit，但从未定义它的数学行为。GameTest 要断言 orbit 位置，就必须知道 orbit 的参数。

**建议固定的 orbit 参数**：
```
半径: 3.0 blocks
高度偏移: +1.5 blocks（相对 player 眼睛高度）
角速度: π/20 rad/tick（即 40 tick = 2秒 转一圈）
飞向目标点的速度: 0.5 blocks/tick
```

有了这些，GameTest 的断言就是确定性的：
```java
helper.runAfterDelay(20, () -> {
    Vec3 swordPos = sword.position();
    Vec3 playerPos = player.position();
    double horizontalDist = swordPos.horizontalDistanceTo(playerPos);
    helper.assertTrue(horizontalDist > 2.0 && horizontalDist < 4.0, 
        "Sword should be orbiting at ~3 blocks radius");
    helper.succeed();
});
```

**硬边界**：orbit、hover、recall 的运动参数必须是**常量或来自 SwordData 的字段**，不能是随机的或依赖客户端帧率的。

---

## 四、plan 中 GPT 残余的"稳稳兜住"

当前 plan 已经砍掉了大量过度保底。但还有几处：

### 4.1 文档结构的重复

plan 在以下位置重复表达了同一件事（"服务端动作面是中心"）：
- 3.1 节
- 3.2 节
- 3.3 节
- 4.6 节
- 6.4.1 节
- 11 节结论

GPT 在文档里的"稳稳兜住"表现为**把同一个观点换六种措辞重复说**，唯恐读者看不懂。

**建议**：3.1-3.3 压缩为一段话。4.6 保留（因为有代码示例）。6.4.1 保留（因为是测试策略的具体要求）。11 节删除或缩为一句。

### 4.2 "允许重建"的模糊承诺

plan 4.5 节说 `SwordRegistryAttachment` 失配时"允许通过背包、已加载实体、阵眼交互对象重建"。

**问题**：谁来触发重建？什么时候触发？自动还是手动？

这是 GPT 典型的"留个后门显得周全"——听起来很安心，但实际上如果不定义触发条件，这段话等于没说。

**硬边界**：
- Phase 1 不做重建。注册表不一致时 action 返回 false，让玩家手动处理（丢掉旧物品、拿到新物品）
- Phase 2 可以加一个 `/sword sync` 命令手动触发重建
- 自动重建只在有真实 bug 报告后才考虑

### 4.3 Phase 5 的范围过大

Phase 5 一次性包含"本命绑定/解绑 + 共鸣/过载 + Item 态训练 + 召回/恢复协同"。这四个子系统中，任何一个都值得独立成一个 Phase。

**建议**：Phase 5 拆成 5a（本命绑定/解绑）和 5b（训练 + 共鸣 + 过载）。每个有独立的测试 seam。

### 4.4 Phase 6 过于笼统

"包括但不限于：空间切裂、蛊虫能力、道痕、复合杀招"——四个复杂度完全不同的系统丢在一个 Phase 里，等于没规划。

**建议**：
- Phase 6a：空间切裂（独立战斗机制，不依赖其他系统）
- Phase 6b：蛊虫能力（独立能力系统）
- Phase 6c：道痕 + 复合杀招（依赖 6a + 6b，最后做）

---

## 五、.nbt 测试场景的设计建议

plan 反复提到"每个关键机制都应有可追踪的 .nbt 场景"，但没说场景应该长什么样。

### 5.1 飞剑测试不需要复杂场景

大部分飞剑测试只需要一个空旷的平台：
- 足够飞剑 orbit（至少 9x9）
- 有高度空间（至少 5 格高）
- 平坦地面（用于断言掉落物位置）

**建议**：创建两个通用测试模板就够了：

```
sword_test_9x7x9   — 9x7x9 的空旷平台，用于大部分飞剑测试
sword_combat_9x5x9  — 9x5x9 带一个围栏区域，用于战斗测试（防止 mob 走出范围）
```

**硬边界**：不要为每个测试用例创建独立的 .nbt 文件。共享场景 + 在 Java 里用 `helper.setBlock()` / `helper.spawnWithNoFreeWill()` 布置具体条件。

### 5.2 现有的 empty_3x4x3 不够用

当前项目已有 `empty_3x4x3`，但 3x3 平面对飞剑 orbit（半径 3 blocks）来说太小了。飞剑会飞到场景外导致断言失败。

---

## 六、AGENTS.md 的问题

AGENTS.md 整体质量很高，约束清晰。只有两处需要修正：

### 6.1 缺少 FakePlayer 约束

AGENTS.md 的测试策略中没有提到在 GameTest 中如何获取玩家。应补充：

```
- GameTest 中使用 NeoForge `FakePlayerFactory.get()` 获取 ServerPlayer 实例
- 禁止使用已废弃的 `GameTestHelper.makeMockServerPlayerInLevel()`
- SwordActions 的返回值必须是可断言的类型，不能是 void
```

### 6.2 "chunk unload / reload" 的测试归属错误

AGENTS.md 8.1 节把 "区块卸载/加载" 列为 GameTest 覆盖范围。这在 GameTest 中很难可靠实现。

**应改为**：chunk unload/reload 的正确性通过 JUnit 测 NBT round-trip 保证。

---

## 七、修正后的完整边界清单

### 保留（plan 做对了的）

- [x] stableSwordId 作为 UUID 字段
- [x] 数据跟着活跃壳走，无 Repository
- [x] Single Active Shell 靠代码流程保证
- [x] Move Semantics（先建新壳后删旧壳）
- [x] SwordActions 作为统一服务端动作面
- [x] AI / Motion / Combat 三层拆分
- [x] 按 test seam 拆 Phase
- [x] GameTest 直接调用 SwordActions，不模拟按键
- [x] 不做 Service + Validator + Guard + Result
- [x] 不做 revision / optimistic locking

### 新增约束

- [ ] **GameTest 用 `FakePlayerFactory.get()`**，不用 `makeMockServerPlayerInLevel()`
- [ ] **SwordActions 返回 boolean 或 result enum**，不返回 void，不在内部发消息
- [ ] **chunk unload/reload 移到 JUnit**（测 NBT round-trip）
- [ ] **death/respawn 移到 JUnit**（测 Attachment 数据迁移）
- [ ] **每个 action 必须定义可测契约**（前置 / 后置 / 失败），否则不允许写 GameTest
- [ ] **orbit/hover/recall 的运动参数必须是常量**，不能随机，不能依赖客户端帧率
- [ ] **测试场景共享**：创建 2-3 个通用 .nbt 模板，不要每个测试一个场景
- [ ] **SwordRegistryAttachment 的重建逻辑延后**：Phase 1-2 不做自动重建
- [ ] **Phase 5 拆分**：本命系统 / 训练系统独立成 Phase
- [ ] **Phase 6 拆分**：空间切裂 / 蛊虫 / 道痕各自独立

### 删除（前版 review 中错误的建议）

- ~~"两次提交内看到飞剑飞起来"~~ → 不适用
- ~~"Phase 0-3 压缩为一个 Phase"~~ → 按 test seam 拆是对的
- ~~"先做能玩的东西"~~ → 先做能测的东西
- ~~"弹反可以较早实现因为效果显著"~~ → 弹反在 Phase 3，等壳切换稳定后

---

## 八、给 GPT 的最终修正指令

1. **在 plan 的 Phase 1 中明确使用 `FakePlayerFactory.get()` 而非 `makeMockServerPlayerInLevel()`**
2. **为 Phase 1 的每个 SwordAction 写出精确的可测契约**（前置/后置/失败条件），格式参考本文第三节
3. **把 chunk unload/reload 和 death/respawn 从 GameTest 覆盖列表移到 JUnit 覆盖列表**
4. **在 plan 中定义 orbit/hover/recall 的确定性运动参数**（半径、角速度、线速度），用常量
5. **定义 2 个通用测试场景模板的尺寸**，不要"每个测试一个 .nbt"
6. **SwordActions 的返回值必须是 boolean 或 enum**，发消息交给调用者
7. **Phase 5 拆成 5a / 5b，Phase 6 拆成 6a / 6b / 6c**，每个有独立的测试 seam 定义
8. **删除 plan 中重复表达同一观点的段落**（3.1-3.3 可压缩为一段）
9. **SwordRegistryAttachment 的"允许重建"描述改为**："Phase 1-2 不做自动重建，不一致时 action 返回 false"
10. **在 AGENTS.md 中补充 FakePlayer 约束和 chunk unload 测试归属修正**

---

## 九、一句话总结

**plan 的方向和结构已经是对的。剩余的硬伤是"怎么在 GameTest 里拿到 ServerPlayer"和"每个 action 的可测契约缺失"。把这两个补上，Phase 1 就可以动手了。**
