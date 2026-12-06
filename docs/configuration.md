# 配置说明

配置文件：`config/futuretinker-common.toml`（Forge COMMON 配置）。
模块开关需要重启；数值配置在配置加载后读取，改完建议重新装备一次工具/重进世界让属性重算。

## 模块开关

```toml
[modules.wolfarmor]
enabled = true

[modules.spear]
enabled = true

[modules.mace]
enabled = true
```

关掉的模块**不注册任何内容**（不是数值为 0）；开关在注册表填充前读取，热重载不会补注册。

## 狼铠基值

```toml
[wolfarmor]
armor_multiplier = 2.0       # 总护甲倍率；默认与 wolf_armor_chestplate.json 的 multiply_stats 对齐
toughness_multiplier = 1.0   # 总韧性倍率
armor_bonus = 0.0            # 平加护甲
toughness_bonus = 0.0        # 平加韧性
damage_absorption = 1.0      # 受击时由狼铠耐久吸收的比例（1.0 = 原版 1:1，0 = 不吸收）
```

材料本身仍然决定基础护甲/韧性/耐久；这几个值是叠在材料统计之上的公共修正。

## 长矛基值

```toml
[spear]
base_attack_damage = 1.0             # 对应 spear.json 的 base_stats
base_attack_speed = 1.0
reach_bonus = 1.5                    # 原版近战 3.0，长矛默认 +1.5 = 4.5
charge_damage_scale = 1.0            # 冲锋伤害的额外全局倍率（叠在材料倍率上）
handle_fatigue_bonus_ticks = 10.0    # 手柄耐久修正换算出的窗口 tick 常数
```

`base_attack_damage`/`base_attack_speed` 默认值与工具定义 JSON 对齐；改配置即可，
不需要改 datapack。若同时改了 JSON 的 base_stats，配置的差额会相对内置默认值再叠一层。

## 长矛动画（全部可调）

所有矛的动画方向/数值、以及戳刺判定，都在 `[spear.animation]` 里，游戏内可以用
**Configured** 直接调（客户端动画改完重连即可，判定相关重进世界）。
每条注释开头的【】写明了**人称**和**阶段**，键名是扁平的一层，没有子段。

```toml
[spear.animation]
# ---- 手臂（两人称共用）----
arm_idle_x_rot = -70.0            # 【手臂·两人称共用·待机】主手 X 轴角度；-90=水平前举，-70=略抬起
arm_attack_x_rot_delta = -12.0    # 【手臂·两人称共用·左键/挖掘】在上面基础上叠加（负=更往前压）

# ---- 第一人称 · 右键蓄力（系数乘以原版 raise/lower/sway 进度）----
fp_use_side = 0.15                # 【第一人称·右键蓄力·抬起阶段】左右平移系数
fp_use_lower_side = -0.05         # 【第一人称·右键蓄力·力竭下压】左右平移系数
fp_use_sway_side = -0.1           # 【第一人称·右键蓄力·疲劳摇晃】左右平移系数
fp_use_sway_fast_side = 0.005     # 【第一人称·右键蓄力·疲劳摇晃（快摇）】左右平移系数
fp_use_up = -0.075                # 【第一人称·右键蓄力·抬起阶段】上下平移系数
fp_use_middle_up = 0.075          # 【第一人称·右键蓄力·抬起中段】上下平移系数
fp_use_sway_fast_up = 0.01        # 【第一人称·右键蓄力·疲劳摇晃（快摇）】上下平移系数
fp_use_start_forward = 0.05       # 【第一人称·右键蓄力·抬起起点】前后平移系数
fp_use_lower_forward = -0.05      # 【第一人称·右键蓄力·力竭下压】前后平移系数
fp_use_sway_slow_forward = 0.005  # 【第一人称·右键蓄力·疲劳摇晃（慢摇）】前后平移系数
fp_use_extra_side = 0.08          # 【第一人称·右键蓄力·抬起阶段】额外往手侧收（左右）
fp_use_extra_forward = -0.06      # 【第一人称·右键蓄力·抬起阶段】额外往前（前后）
fp_use_x_raise = -65.0            # 【第一人称·右键蓄力·抬起阶段】绕 X 压平的角度
fp_use_x_lower = -35.0            # 【第一人称·右键蓄力·力竭下压】绕 X 的角度
fp_use_x_back = 100.0             # 【第一人称·右键蓄力·回抬阶段】绕 X 的角度
fp_use_x_sway = -0.5              # 【第一人称·右键蓄力·疲劳摇晃】叠加到 X 轴的角度系数
fp_use_yaw = 90.0                 # 【第一人称·右键蓄力·收矛阶段】绕 -Y 把矛头收到准星附近
fp_use_yaw_sway = 2.0             # 【第一人称·右键蓄力·疲劳摇晃】叠加到 Y 轴的角度系数
fp_use_pivot_y = 0.1              # 【第一人称·右键蓄力】绕 X 轴旋转的支点高度
fp_use_pivot_x = 0.15             # 【第一人称·右键蓄力】绕 Y 轴旋转的支点左右偏移（按手取反）

# ---- 第一人称 · 左键戳刺 ----
fp_attack_side = 0.1              # 【第一人称·左键戳刺·起手】左右平移
fp_attack_up = -0.075             # 【第一人称·左键戳刺·起手】上下平移
fp_attack_forward = 0.65          # 【第一人称·左键戳刺·起手】前后平移
fp_attack_push = -0.25            # 【第一人称·左键戳刺·收尾】沿视线再送出去（负=往前）
fp_attack_x_rot = 0.0             # 【第一人称·左键戳刺】恒定绕 X 旋转（度；90 = 从沿 Y 变沿 Z）
fp_attack_y_rot = 0.0             # 【第一人称·左键戳刺】恒定绕 Y 旋转（度，XZ 平面偏航）
fp_attack_z_rot = 0.0             # 【第一人称·左键戳刺】恒定绕 Z 旋转（度，XY 平面滚转）

# ---- 第三人称 · 右键蓄力 ----
tp_use_forward = 0.38             # 【第三人称·右键蓄力·压低阶段】整根矛往前的位移
tp_use_x_raise = 70.0             # 【第三人称·右键蓄力·压低阶段】绕 X 放平的角度
tp_use_x_swing = -40.0            # 【第三人称·右键蓄力·挥动阶段】绕 X 的角度
tp_use_yaw = 90.0                 # 【第三人称·右键蓄力·压低阶段】绕 Y 摆动（按手取反）
tp_use_yaw_extra = 3.0            # 【第三人称·右键蓄力·挥动收尾】Y 轴额外系数
tp_use_pivot_x = -0.03125         # 【第三人称·右键蓄力】旋转支点的 X 偏移
tp_use_pivot_z = 0.125            # 【第三人称·右键蓄力】旋转支点的 Z 偏移
tp_use_offset_x = 0.0             # 【第三人称·右键蓄力】恒定左右位移（格，按手取反）
tp_use_offset_y = 0.0             # 【第三人称·右键蓄力】恒定上下位移（格）
tp_use_offset_z = 0.0             # 【第三人称·右键蓄力】恒定前后位移（格，正=身前）
tp_use_rot_x = 0.0                # 【第三人称·右键蓄力】恒定绕 X 旋转（度，俯仰）
tp_use_rot_y = 0.0                # 【第三人称·右键蓄力】恒定绕 Y 旋转（度，XZ 平面内转，按手取反）
tp_use_rot_z = 0.0                # 【第三人称·右键蓄力】恒定绕 Z 旋转（度，滚转，按手取反）

# ---- 第三人称 · 左键戳刺/挖掘 ----
tp_attack_x_rot = 0.0             # 【第三人称·左键戳刺/挖掘】绕 X 前压角度（0=只平移；调大就会变回「从脑后挥到脑前」）
tp_attack_tx = -0.423             # 【第三人称·左键戳刺/挖掘】前送方向的手部 X 分量
tp_attack_ty = -0.31              # 【第三人称·左键戳刺/挖掘】前送方向的手部 Y 分量
tp_attack_tz = 0.852              # 【第三人称·左键戳刺/挖掘】前送方向的手部 Z 分量（三分量同时取反=往后缩）

# ---- 左键戳刺判定 ----
jab_min_range = 2.0               # 【判定·左键戳刺】能打到的最短距离
jab_reach = 4.5                   # 【判定·左键戳刺·生存】射程上限（原版长矛 4.5）
jab_creative_reach = 6.5          # 【判定·左键戳刺·创造】射程上限
jab_hitbox_margin = 0.125         # 【判定·左键戳刺】命中判定给目标碰撞箱放大的量
```

**调参提示**

- 想让矛更「放平」：调 `arm_idle_x_rot`（-90 是水平前举）；模型的基准朝向在资源包
  `assets/futuretinker/models/item/spear_in_hand*.json` 的 `display` 里，不在 TOML；
- 第三人称戳刺想变回挥砍：把 `tp_attack_x_rot` 调大（70 就接近原来的从脑后挥到脑前）；
- 方向反了（往后缩）：把 `tp_attack_tx/ty/tz` 三个分量同时取反；
- 射程：`jab_reach` 与 `jab_creative_reach` 是硬上限，`[spear] reach_bonus` 只影响准星选取。

## 狼牙棒基值

```toml
[mace]
base_attack_damage = 3.0             # 对应 mace.json 的 base_stats
base_attack_speed = 0.9
bleed_duration = 200                 # 钩扯流血持续时间（tick，20~72000）
bleed_move_speed = 0.05              # 目标水平速度达到多少格/秒才触发出血
hard_damage_multiplier = 1.5         # HARD 形态额外魔法伤害 = 硬度 × 此值
handle_weight_penalty = 0.08         # 重手柄最大移速惩罚（0.08 = -8%）
```

## 棒头材料覆盖（整合包作者）

```toml
[mace.material_stats]
# 格式："material_id=hardness,toughness"
# 可以给本模组没有内置的材料补值；同一 id 重复出现时最后一个生效。
overrides = [
  "tconstruct:nahuatl=4.0,2.5",
  "modid:my_material=6.5,1.5"
]
```

优先级（从高到低）：

1. `[mace.material_stats].overrides`（本表）
2. 材料自己的 `futuretinker:hardness` / `futuretinker:toughness` 数据
3. 内置经典材料表（铁/玛玉灵/钴/黏钢等）
4. 按头材料的耐久/攻击/挖掘等级推导（所有可做棒头的材料都有值，不再全部 1.0）

覆盖值同时影响部件 tooltip、狼牙棒本体 tooltip、形态（HARD/TOUGH/LIGHT/NEUTRAL）
以及横扫/攻速/穿甲；无效条目会跳过并在日志里告警，数值夹在 0.01~100。
`material_id` 写基础材料 id 即可（带 `#variant` 的完整 id 也支持，先匹配完整 id）。

## 三叉戟基值

```toml
[trident]
base_attack_damage = 6.0             # 对应 trident.json 的 base_stats；铁头最终 9 点（玩家基础 1 + 8）
base_attack_speed = 1.1              # 对应 trident.json 的 base_stats
```

## 三叉戟头部覆盖表（整合包作者）

```toml
[trident.material_stats]
# 格式："material_id=attack_speed,launch"
# launch 是投掷初速度（格/tick，原版 2.5）；匠魂内部会换算成 velocity = launch / 2
# overrides = ["tconstruct:cobalt=1.15,2.65"]
```

## 三叉戟头部自带特性

```toml
[trident.head_traits]
# 格式："material_id=modifier_id[@level]"，等级用 @ 分隔（: 是命名空间分隔符）
entries = ["tconstruct:enderslime=tconstruct:returning",
           "tconstruct:amethyst_bronze=tconstruct:channeling",
           "tconstruct:skyslime=futuretinker:riptide"]
```## 长矛动画参数（配置仅作展示）

[spear.animation] 的 50 个键只是**参数展示**：动画代码读的是硬编码的
SpearAnimationSettings.java（数值即下面这份配置的值）。改配置不会影响动画，要改就改 Java 文件。


