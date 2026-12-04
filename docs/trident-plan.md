# 匠魂版三叉戟 · 计划（M7）

目标：给匠魂加一把**三叉戟**，近战、投掷、忠诚、引雷、穿刺、激流六个行为对齐原版
1.20.1 的三叉戟，但材料、部件、强化走匠魂体系。判据仍是 `tools/verify_gametest.py`
（GameTestServer，退出码 = 失败的必需测试数）。

已定：**4 部件**（三叉戟头 5 锭 + 坚韧套环 + 坚韧手柄 ×2 → 走匠魂砧）；
**忠诚 / 引雷 / 激流都做成匠魂强化**（前两个复用匠魂自带，激流新写，1 级贵、后续便宜）；
**不兼容按原版附魔冲突**（激流 ⟂ 忠诚 / 引雷）；**头部统计决定基础伤害、攻速、发射初速度**。

## 1. 原版对照与落点

| 行为 | 原版 1.20.1（源码核实） | 匠魂版落点 |
| --- | --- | --- |
| 近战 | 9 点伤害、1.1 攻速、250 耐久；命中扣 2 点耐久（`TridentItem.hurtEnemy`） | 头/柄材料决定；`base_stats` 调到「铁头 ≈ 9 点」，命中扣 2 |
| 投掷 | 按住右键 ≥ 10 tick 松手；速度 2.5 格/tick（+0.5×忠诚）；扣 1 点耐久 | `tconstruct:throwing` trait + `ThrownTool`（`extends ThrownTrident`），速度走 `tconstruct:velocity` |
| 忠诚 | Loyalty I–IV，命中/落地后回手 | 复用 `tconstruct:returning`（配方：末影珍珠 + 时钟 + 末影珍珠；1 级吃能力槽，2+ 吃升级槽） |
| 引雷 | 雷暴天投掷命中处召唤闪电 | 复用 `tconstruct:channeling`（配方：避雷针 ×4 + 苦力怕头；只有投掷能引雷） |
| 激流 | I–III：水中/雨中蓄力→发射自己，`3*(1+等级)/4`，20 tick 冷却 | 新强化 `futuretinker:riptide`：优先级压过 throwing，`onStoppedUsing` 发射 |
| 耐久 | 250；近战 2 / 投掷 1 | 材料决定（手柄 ×2 放大）；近战 2 / 投掷 1 |

数值来源：`TridentItem.java`（10 tick、2.5 速度、riptide 公式）、
`ThrownTrident.java`（`float f = 8.0F` + 附魔加成、雷暴判定）。

## 2. 部件与头部统计（4 部件 → 匠魂砧）

| 槽位 | 部件 | 材料单位 | 说明 |
| --- | --- | --- | --- |
| 1 | `futuretinker:trident_head`（自制） | **5** | 部件台 `cost: 5`；三种铸模 `item_cost: 5` |
| 2 | `tconstruct:tough_binding`（坚韧套环） | 匠魂自带 | 材料差异 |
| 3 | `tconstruct:tough_handle`（坚韧手柄） | 匠魂自带 | 耐久倍率 |
| 4 | `tconstruct:tough_handle`（坚韧手柄） | 匠魂自带 | `scale` 各 0.5（cleaver 同款写法） |

**头部统计（这是三叉戟的手感来源）**：头部部件同时带两套统计——

- `tconstruct:head`（标准）：耐久、基础攻击、挖掘等级 → 走匠魂原本的伤害/耐久计算，
  和矛头、狼牙棒头一致，别的模组材料也能直接用；
- `futuretinker:trident_head`（新）：`attack_speed`（攻速）+ `launch`（发射初速度）——
  由我们自己的 `ToolStatsHook` 模块映射到工具统计 `tconstruct:attack_speed` 与
  `tconstruct:velocity`。

落点：铁头 ≈ 9 伤害、1.1 攻速、2.5 格/tick 初速度；材料没声明我们的统计时用内置表
（狼牙棒那套「经典材料内置表 + 数据覆盖」的做法），配置里可调缩放。

## 3. 能直接复用的匠魂机制（已核过 jar）

- `tconstruct:throwing`（`ThrowingModule`）；工具定义用 `tconstruct:traits` 挂上（javelin 同款）；
- `slimeknights.tconstruct.tools.entity.ThrownTool extends ThrownTrident`；
- `tconstruct:returning`（volatile flag `tconstruct:loyalty`）+ 自带配方；
- `tconstruct:channeling` + 自带配方；工具统计里有 `velocity / projectile_damage / water_inertia`；
- `MaterialTraitsModule implements ToolTraitHook`、`MaterialStatsModule implements ToolStatsHook`
  —— 这两个公开钩子就是「材料特性」和「头部统计 → 工具统计」的入口；
- `tconstruct:multilevel_modifier` 配方：`levels` 每项只有 `slots` + `level` 范围，
  **inputs 是共用的**（所以「1 级贵、后面便宜」要拆成两条配方）；
- 部件 / 铸模 / 站台 / 百科页 / mcmod 资料的做法，矛头与狼牙棒头已跑通。

## 4. 要新写的东西

1. **部件** `futuretinker:trident_head`：`ToolPartItem` 带 `tconstruct:head` + `futuretinker:trident_head`
   两套统计；部件台（cost 5）+ 金/沙/红沙三种铸模；16×16 实心部件图标 + 空心 pattern。
2. **工具定义** `trident`：4 部件、`traits: [tconstruct:throwing]`、
   `base_stats`（攻速 1.1）、`multiply_stats`（耐久）、`modifier_slots: abilities 2 / upgrades 3`、
   `tconstruct:material_traits`；站台 4 格布局 + 装配配方 + 标签
   （`modifiable/melee/weapon`、`modifiable/durability`、`modifiable/special`）。
3. **头部统计模块**（新 `ToolStatsHook`）：`futuretinker:trident_head` → 攻速 / 发射初速度。
4. **强化**
   - `futuretinker:impaling`（新）：近战 + 投掷两侧对水生目标加伤（原版无冲突）；
   - `futuretinker:riptide`（新，1–3 级）：`GeneralInteractionModifierHook`（优先级高于 throwing）
     + `UsingToolModifierHook.onStoppedUsing` 发射，只在水中/雷暴雨中接管；
     配方两条：**1 级贵**（潮涌核心 + 海晶碎片，1 能力槽）、**2–3 级便宜**
     （河豚 + 海晶碎片，每级 1 升级槽）。
5. **不兼容关系**（对齐原版附魔冲突）：
   - 激流 ⟂ 忠诚、激流 ⟂ 引雷；**忠诚 + 引雷可共存**；穿刺没有冲突。
   - 匠魂的强化 JSON 没有 `incompatible` 字段（已核实只有
     `condition / level_display / modules / priority / redirects / show_in_tooltips / translation_key`），
     所以这一层要我们自己做：优先用 `modifier_predicate` + 我们的校验模块，
     拦不住就 mixin `ToolStack.addModifier`，**双向**拦截（有激流就拒绝加忠诚/引雷，反之亦然）。
6. **材料自带特性**：自定义 `ToolModule`（实现 `ToolTraitHook`）读
   `data/futuretinker/trident/head_traits.json`，默认表（只 I 级）：
   末影黏晶 → 忠诚 I，紫水晶青铜 → 引雷 I，天空黏晶 → 激流 I。
7. **客户端**：32×32 三层灰度贴图（头 / 杆 / 套环）按材料上色，`item/handheld`；
   投掷/激流的姿势需要时复用已有的 `ItemInHandRendererMixin`。
8. **开关与配置**：`modules.trident.enabled`；`trident.*`（伤害/攻速/初速度缩放、穿刺倍率、
   激流系数、耐久消耗）。
9. **判定与文档**：GameTest + README/PLAN/docs/configuration.md + 百科资料。

## 5. 文件清单（拟）

```
trident/
  TridentContent.java      物品与部件注册、三种铸模
  TridentItem.java         近战属性、投掷/激流入口
  TridentHeadStats.java    头部统计（attack_speed + launch）
  TridentHeadModule.java   ToolStatsHook：头部统计 → 攻速/初速度（+ 材料特性 ToolTraitHook）
  TridentImpaling.java     穿刺强化
  TridentRiptide.java      激流强化
  TridentCompat.java       不兼容校验（激流 ⟂ 忠诚/引雷）
  TridentModule.java       模块生命周期 + 配置
  TridentClient.java       图标染色
data/futuretinker/tinkering/tool_definitions/trident.json
data/futuretinker/tinkering/station_layouts/trident.json
data/futuretinker/trident/head_traits.json
data/futuretinker/recipes/tools/building/trident.json
data/futuretinker/recipes/tools/parts/{builder,casting}/*trident_head*
data/futuretinker/recipes/tools/modifiers/ability/riptide_level_1.json
data/futuretinker/recipes/tools/modifiers/ability/riptide_levels_2_3.json
data/futuretinker/tinkering/modifiers/{impaling,riptide}.json
data/tconstruct/tags/items/modifiable/{special,melee/weapon,durability}.json
assets/futuretinker/{models,textures,lang}
assets/tconstruct/book/encyclopedia/{en_us,zh_cn}/tools/staff/futuretinker_trident.json
gametest/TridentTests.java 等
```

## 6. 里程碑与验收

| 里程碑 | 内容 | 验收（可失败） |
| --- | --- | --- |
| M7.1 数据与部件 | 4 部件定义、站台、装配配方、头 cost 5、三种铸模、语言、标签 | 部件顺序 = 头/套环/柄/柄；`requiresAnvil` 为真；头配方 `cost 5`、铸模 `item_cost 5` |
| M7.2 头部统计与投掷 | 头部两套统计、攻速/初速度映射、throwing trait | 铁头：9±1 伤害 / 1.1 攻速 / 初速度 2.5±0.2；投掷生成 `ThrownTool` 且 NBT 一致；近战扣 2、投掷扣 1 |
| M7.3 强化与不兼容 | `returning`/`channeling` 可用；`impaling`/`riptide` 新写；两条激流配方；不兼容校验 | 水生 +伤害/非水生不加；只有雷暴引雷；只有水中激流；激流 ⟂ 忠诚/引雷双向拒绝，忠诚+引雷可共存 |
| M7.4 材料特性 | `head_traits` 表 | 末影黏晶头 → 忠诚 I；紫水晶青铜头 → 引雷 I；铁头无特性 |
| M7.5 客户端与书页 | 32×32 分层贴图、模型、tooltip、百科页 | 资源存在性 + 书页标签断言（同矛的做法） |
| M7.6 判定与文档 | GameTest 全套 + `--fault`、README/PLAN/docs | `verify_gametest.py` 退出 0；`--fault` 仍被抓 |

## 7. 实现状态（本轮）

**已完成并通过 GameTest（68 条必需测试全过，`--fault` 仍被抓）**

- M7.1 数据与部件：4 部件顺序、匠魂砧（`requiresAnvil()`）、三叉戟头 cost 5（部件台与浇筑）、
  三种铸模、语言、标签、百科页；
- M7.2 头部统计与投掷：`futuretinker:trident_head_module` 把材料攻速/初速度写进工具统计
  （铁 1.10 / velocity 1.25、玛玉灵 1.00 / 1.40），近战伤害与原版三叉戟对齐（8.0 vs 8.0 属性加成），
  攻速对齐，`tconstruct:throwing` trait 在位；
- M7.3 强化：`futuretinker:riptide` 注册 + 两条配方；
  不兼容改用 `ValidateModifierHook`（装配后 `tryValidate` 报错，不吞材料）、
  「只有激流」「激流+忠诚」「激流+引雷」「忠诚+引雷共存」都有断言；
- M7.4 材料特性：`enderslime` 头自带忠诚 I、`TridentTraits` 表与配置；
- M7.2 补：投掷端到端（`use → releaseUsing` 真的生成 `ThrownTool`、手中三叉戟离手）、
  `water_inertia 0.99`（对齐原版 ThrownTrident）、原版「抖包袱」成就补发；
  M7.3 补：激流的发射（3 级 ≥2.5 格/tick）、20 tick 冷却、扣 1 点耐久（FakePlayer 跑通）。

**没验证到的（别当成已知）**

- 激流「**在水中/雨中接管右键**」这一条只验证了旱地不接管（水中流程需要流体更新，
  mock/FakePlayer 的 isInWater 不可靠），发射公式本身已验证；
- 投掷的**回手**（忠诚把三叉戟送回手里）没有端到端测试，只验证了「生成实体 + 离手」；
- 近战第 2 点耐久（`TridentCombat#onHurt`）没有端到端测试，只有代码路径；
- 客户端观感（模型/第一人称姿势）：3D 模型试过一版（原版盒子 + 原版 display）实机错位，已回退到平面三层贴图；
  真要做 3D 需要走自定义渲染器（`IClientItemExtensions#getCustomRenderer`）；与贴图质量：贴图已改成复用原版三叉戟图标（斜的）+ 正面部件图标 + 空白铸模挖型腔，但还没在实机里看过手持效果。

## 8. 风险

1. **右键之争**：投掷与激流都抢右键；靠「优先级 + 只在水中/雨中接管」区分，退路是潜行右键激流。
2. **投掷语义**：`ThrownTool` 是匠魂自己的投掷实现，可能不等于原版「投出去手里就没了」；实测后决定是否补。
3. **穿刺加成位置**：投掷伤害由 `ThrownTool` 自己算，要强化在投掷侧也生效得接对钩子。
4. **不兼容校验**：匠魂没有原生字段，`modifier_predicate` 拦不到别人家的配方，最终大概率要
   mixin `ToolStack.addModifier`；这是 M7.3 的主要不确定项。
5. **初速度映射**：`tconstruct:velocity` 的默认基线要先量（1.0 是不是 2.5 格/tick）。
6. **数值手感**：铁头要落在 9 伤害得调 `base_stats`；攻速/初速度的缩放系数会进配置。
7. **美术**：没有可蹭的匠魂三叉戟贴图，自绘 + 平铺分层染色（矛已验证不会紫黑）。
