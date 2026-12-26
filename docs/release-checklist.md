# Just Dire Things · GTNH 0.1.0 发布清单

**当前版本**　[0.1.0 发布验收](release-verification.md) 记录正式 JAR 的实测、保留差异与未覆盖场景。以下原始差异描述以 alpha.5 为基准，用于追溯各项工作的原因。

本表以 [JDT 1.6.11 主分支的 596d780](https://github.com/Direwolf20-MC/JustDireThings/tree/596d7800b2f05662cbb7b8d199555ea1d79c03e5) 和 [GTNH alpha.5 的 8adb384](https://github.com/Yiaex/JustDireThings-GTNH/tree/8adb38409e09bf570d3e452e22ac0604275ec727) 为准。主测 GTNH 2.9.3，回归 2.9.2。下方保留 alpha.5 审查时的描述和验收条件，当前状态见勾选、[P0 实测记录](p0-verification.md)、[P1 实测记录](p1-verification.md) 和 [P2 实测记录](p2-verification.md)。

[逐项核对表](porting-audit-alpha5.md) · [已有实机记录](verification.md) · [装备使用说明](abilities.md) · [GT 耗电设计](time-wand.md)

## 已核对的范围

| 对象 | 此次核对结果 | 结论边界 |
|---|---|---|
| 方块和物品 | 原版 199 个去重 ID 在两份测试世界中都存在。移植版另有 5 个 ID | 不能据此判定所有交互都已实现 |
| 能力 | 43 种升级能力、6 种自带能力。49 项的设置类型、基础耐久、基础能量和触发类别一致 | 仍须核对目标选择、手感、附加选项和实际触发 |
| 配方 | 392 份生成配方按导入规则与 JAR 中数据逐条一致，含 151 组能力安装。另 1 份手册配方改为 GuideNH | 运行时会转换工艺和材料。375 条合成记录和 393 份源文件口径不同 |
| 游戏测试 | 复核了 alpha.5 两份既有日志，2.9.3 和 2.9.2 分别通过 781 项，均无失败 | 两次均为隔离单人世界。并非 781 种独立功能，也没有覆盖所有专服、领地和长期运行场景 |

**勾选规则**　每项列出原始验收条件，达成条件或明确接受并记录差异后勾选。源码链接固定在本次审查所用的提交。

## P0　正式发布前优先解决

0.1.0 开发构建在 GTNH 2.9.3 和 2.9.2 各通过 839 项综合检查。第 05 项先完成分阶段实测，随后在 0.1.0 正式包的新存档中通过 203 项 JDT 生存链检查。完整 GTNH 科技线不计入这项验收。详见 [验证记录](p0-verification.md) 和 [测试日志](p0-test-results.txt)。

- [x] **01　悖论机器的方块白名单｜两轮测试通过**<br>
  原版的 [默认白名单](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/generated/resources/data/justdirethings/tags/block/paradox_allow.json) 只有矿石标签 #c:ores。移植版拍摄快照时复用方块交换规则，允许一部分原版、JDT、GT 金属和宝石储存块；恢复时只要原位置变成空气，还可以用同一快照付费恢复。反过来，带方块实体的 GT 矿石又会被拒绝。**这是源码发现的资源循环风险，尚未在生存世界复现。**<br>
  **验收**　把“可以搬运”和“可以再生”拆成两套规则。拍摄、恢复以及读取旧快照时都检查。普通储存块、机器、箱子和压缩资源不得恢复。用允许的矿石、GT 矿物变种和禁用样本各跑两轮，核对元数据、产出、耗电与耗液。GT 矿石若开放，仅保留矿种和受控状态，不复制整个方块实体。<br>
  [原版 ParadoxMachineBE L455](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/ParadoxMachineBE.java#L455) · [移植 Paradox L33](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Paradox.java#L33) · [移植 Paradox L120](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Paradox.java#L120) · [移植 BlockBatch L39](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/world/BlockBatch.java#L39)

- [x] **02　真实独立服务器与多人权限｜23 项通过**<br>
  现有记录只到专服预初始化。玩家访问器依赖在线玩家，破坏、替换和收割还会使用模拟玩家。单人世界不能证明领地插件、权限和旁观者数据同步正确。<br>
  **验收**　2.9.3 专服至少两名玩家，分别测试所有者、访客、受保护区、区块卸载和所有者下线。覆盖访问器、物品栏存储器、点击器、替换器、悖论、掉落物传送、时间手杖和永久停用 AI。拒绝后不改变目标、不扣费、不复制物品。无客户端专用类加载错误，重登后权限一致。<br>
  [移植 MachineTile L83](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTile.java#L83) · [移植 WorldAccess L26](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/world/WorldAccess.java#L26) · [移植 ToolEffects L250](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ToolEffects.java#L250) · [移植 GregTechMixins](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/GregTechMixins.java)

- [x] **03　升级和回档不丢物｜两个生成样本各两次重启通过**<br>
  alpha.3 的高阶耕地有库存，当前版本首次加载时会把旧物资掉到地面。机器范围也由旧半径换算成边长。以前做过迁移测试，仍需覆盖正式候选包的中断场景。<br>
  **验收**　用生成的 alpha.3、alpha.4 样本分别升级，含非空耕地、满箱、装备、收藏、配对机器和旧悖论快照。首次加载前后各保存一次，再重启两次。确保物资只释放一次，半径 3 变为边长 7，权限和绑定不丢。明确提醒先取出存货及用旧档回退。<br>
  [移植 SoilBlock L56](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/goo/SoilBlock.java#L56) · [移植 Settings](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Settings.java) · [移植 EquipmentRecipe](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/recipe/EquipmentRecipe.java)

- [x] **04　GT 加速供电与并发负载｜单安、重载与 1 / 16 / 64 目标通过**<br>
  GT 走支付正常工作耗电后推进进度的路径，通用机器按额外更新处理，单个目标的时间预算不能限制整片工厂的累计开销。现有小规模验证不等同于多人压力测试。<br>
  **验收**　单安线路按 1×、2×、8×、256× 比较峰值 EU/t、产物和配方时间。测空闲先施放、缺电、堵输出、暂停、同目标多人施放、换方块、跨区块重载。分别运行 1、16、64 个目标并记录 MSPT 和实际倍率。不能提前结算产物、重复推进、出现额外的线路峰值或伪造 EU。<br>
  [移植 GtTime L50](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/GtTime.java#L50) · [移植 TimeWand L166](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/TimeWand.java#L166) · [移植 TimeGrant](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/core/TimeGrant.java) · [原版 TimeWandEntity](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/TimeWandEntity.java)

- [x] **05　JDT 生存链与自动化资源守恒｜从外部材料到首把时间手杖，四阶账目和两次重启通过**<br>
  配方全部解析成功不保证阶段材料在正常生存中可得，也不保证灌装、余物、断电和满输出时数量正确。<br>
  **0.1.0 验收范围**　隔离新档使用生存模式。测试提供 GTNH 外部材料、工具、工作面、区块加载和维度通行。沿 LV → MV → HV → EV 制作四阶凝胶、饲料、材料和第一把时间手杖，禁止直接提供 JDT 成品。完整 GTNH 科技线从徒手开局到 EV 的人工流程不计入这一项。记录天然母岩、替代材料、末地进度和首颗时间水晶的来源。覆盖 15 条凝胶转化、6 条投入流体配方、装桶、燃料罐余物、满箱与断电。至少一条农场和加工链跨保存及重启运行，登记投入产出差额。<br>
  [移植 Crafting L62](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/recipe/Crafting.java#L62) · [移植 Transformations](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/recipe/Transformations.java) · [移植 Crystals L58](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/Crystals.java#L58) · [移植 TankIO](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/TankIO.java) · [移植 Canisters L96](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Canisters.java#L96)

## P1　原版玩法缺口

以下每项的正文保留 alpha.5 时的原始差异，标题标注 0.1.0 的进展。实现方式、测试样本与 1.7.10 保留差异见 [P1 验证记录](p1-verification.md)。

### 自动化与物流

- [x] **06　物品栏存储器｜按槽记录、手动匹配和管道保留量**<br>
  原版可记录槽位、物品、NBT、数量及自动化保留量。当前主要支持整套或快捷栏交换，向管道返回空槽列表，插入和抽取都被禁止。<br>
  **验收**　分别保存两组装备并切换。检查手动和自动化规则独立生效，保留数以下不能抽走，错误盔甲、同名不同 NBT 物品不能串槽。先验证权限，再开放管道。<br>
  [原版 InventoryHolderBE L26](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/InventoryHolderBE.java#L26) · [移植 MachineTile L224](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTile.java#L224) · [移植 MachineTile L258](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTile.java#L258)

- [x] **07　玩家访问器｜六面映射、跨维限制和重生恢复**<br>
  原版六面分别映射快捷栏、主背包、盔甲等。当前 36 格共用一个模式，支持关闭和仅放入，缺少按面分配及可配的维度限制。<br>
  **验收**　独立配置上下左右前后，支持关闭、主包、快捷栏、盔甲和只放入。验证换维度、重登、死亡、自动化与盔甲槽合法性。1.7.10 无通用副手，可明确标为不适用。<br>
  [原版 PlayerAccessorBE L38](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/PlayerAccessorBE.java#L38) · [原版 PlayerHandler](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/containers/handlers/PlayerHandler.java) · [移植 MachineTile L187](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTile.java#L187) · [移植 MachineTile L265](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTile.java#L265)

- [x] **08　传感器｜数量比较、信号强度、年龄与液体状态**<br>
  原版有数量大于、小于、等于、强信号选择、方块属性和更多实体类别。当前只有七种目标，按达到阈值输出，计数最多 15。<br>
  **验收**　以数量 0、1、15、16 分别测试三种比较；区分幼体和成年、指定方块元数据和液体状态。弱输出、强输出、断电归零、过滤反选均有明确行为。<br>
  [原版 SensorT1BE L39](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/SensorT1BE.java#L39) · [原版 SensorT1BE L226](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/SensorT1BE.java#L226) · [移植 MachineActions L229](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L229) · [移植 Settings](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Settings.java)

- [x] **09　点击器｜分离动作与目标，支持长按、箭槽与中断**<br>
  原版分别设置点击类型、对象、潜行、模拟玩家显示和最长按住时间。当前把动作与目标合并成六个模式，左键路径集中在攻击敌对生物，空中右键是一次调用。<br>
  **验收**　实测拉弓、吃食物、空手右击、潜行使用和普通攻击。中途中断、红石撤销及区块卸载后释放使用状态，残留物归还一次，遵守交互禁用规则。<br>
  [原版 ClickerT1BE L37](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/ClickerT1BE.java#L37) · [移植 MachineActions L90](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L90) · [移植 MachineContainer L175](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineContainer.java#L175)

- [x] **10　投物器与拾取器｜可调拾取延迟与独立粒子开关**<br>
  原版投物器可配置拾取延迟，移植版固定为 10 刻。拾取器已有过滤和是否尊重延迟的逻辑，原版粒子开关没有独立入口。<br>
  **验收**　投放延迟设为 0 和 20，交叉测试拾取器两种模式、物品白名单、满箱、半满箱、压缩箱和作物架。核对物品总数，关闭粒子不影响收集。<br>
  [原版 DropperT1BE L41](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/DropperT1BE.java#L41) · [原版 ItemCollectorBE L76](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/ItemCollectorBE.java#L76) · [移植 MachineActions L184](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L184) · [移植 MachineActions L255](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L255)

- [x] **11　替换器｜物品、年龄、阵营筛选和配对提示**<br>
  原版有敌对、友好、幼体、成年、玩家、物品等目标类型和配对区域联动。当前仅有方块、生物、二者三种模式，两端尺寸需一致；只交换同维的普通生物。<br>
  **验收**　先补物品、成年和幼体筛选及配对尺寸提示。验证双端偏移、偶数边长、区域重叠、断电和一端卸载。玩家、跨维实体及容器默认保持保护，不能因追求一致而绕过权限。<br>
  [原版 BlockSwapperT1BE L52](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/BlockSwapperT1BE.java#L52) · [原版 BlockSwapperT2BE](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/BlockSwapperT2BE.java) · [移植 Swappers L19](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Swappers.java#L19) · [移植 Swappers L46](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Swappers.java#L46)

- [x] **12　机器设置复制器｜区域、偏移、过滤、红石、行为可单选**<br>
  原版可以分别勾选区域、偏移、过滤和红石。当前从同类机器复制一整套设置，玩家访问器被排除。<br>
  **验收**　只粘贴过滤时，目标原有范围、工作间隔和红石状态不变。所有者、配对信息、库存、储能及运行中快照不得随模板复制。<br>
  [原版 MachineSettingsCopierScreen L25](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/screens/MachineSettingsCopierScreen.java#L25) · [移植 MachineTool L26](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineTool.java#L26) · [移植 Settings](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Settings.java)

- [x] **13　能量传输器｜槽内放电和同物主网络均衡**<br>
  原版有传输器间的能量均衡和从槽内装备抽电等逻辑。当前有距离损耗和玩家、机器供电，但对槽内物品调用充电，未见等价的网络均衡流程。<br>
  **验收**　两台传输器、一个充满的电池和一个负载实测。明确槽位方向、损耗与总吞吐，环形网络不得凭空增电或同刻往返消耗。<br>
  [原版 EnergyTransmitterBE L122](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/EnergyTransmitterBE.java#L122) · [原版 EnergyTransmitterBE L225](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/EnergyTransmitterBE.java#L225) · [移植 MachinePower L93](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachinePower.java#L93)

- [x] **14　经验存储器｜收球、调级、范围权限与粒子独立设置**<br>
  原版可独立设置目标等级、仅所有者、经验球收集与粒子。当前会先收集经验球，保持等级模式只处理所有者。<br>
  **验收**　分开控制收球与调级，默认保护他人经验。验证两人同场、跨级存取、死亡重登、满罐和边界值，经验点与流体往返守恒。<br>
  [原版 ExperienceHolderBE L62](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/ExperienceHolderBE.java#L62) · [移植 Experience L53](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Experience.java#L53) · [移植 MachineGui L105](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/MachineGui.java#L105)

### 装备、武器与手杖

- [x] **15　装备绑定与附加设置｜独立快捷键、鼠标键及逐能力设置**<br>
  原版可以按键盘或鼠标键查找能力列表，还能单独控制粒子、渲染提示和追踪目标。当前每件装备使用一个 JdtBound，主要通过 K、M、N 操作。安装成功不等于所有使用方式都已实现。<br>
  **验收**　同一件装备独立绑定两个主动能力，支持解绑和冲突提示。保留旧绑定，重登后验证开关、消耗、冷却和误触。逐项核对粒子、目标、渲染选项在原版实际使用的位置。<br>
  [原版 EventKeyInput L65](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/events/EventKeyInput.java#L65) · [原版 Ability](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java) · [移植 Abilities L97](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/Abilities.java#L97) · [移植 GearKeys](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/GearKeys.java) · [移植 EquipmentGui](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/EquipmentGui.java)

- [x] **16　掉落物传送｜绑定库存输入面，按送达扣费**<br>
  原版绑定带物品接口的容器及被点击的面。当前送达时要求目标为 TileEntityChest，限制了模组仓储。应与物品拾取器的容器支持分开检查。<br>
  **验收**　分别绑定原版箱、压缩箱、限制输入面的库存。禁止面、满箱、目标卸载或权限变化时，未送达的掉落应留在世界或安全返回，只为有效操作扣费。<br>
  [原版 ToggleableTool L493](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/ToggleableTool.java#L493) · [移植 ToolEffects L250](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ToolEffects.java#L250)

- [x] **17　追踪箭、勇度哨箭和滞留药水｜目标策略、分段转向、去重和存档恢复**<br>
  原版箭有目标策略、减速转弯与重新加速阶段，药水云是能保存状态的实体。当前在原版箭上附加数据，追踪限定 IMob，药水云由内存列表维护。<br>
  **验收**　核对中立生物仇恨、宠物保护、同一目标重复命中、穿墙和药水叠加。测试区块重载与重启后的滞留时间、药量和扣电，明确未实现的弹道差异。<br>
  [原版 BaseBow L108](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/tools/basetools/BaseBow.java#L108) · [原版 JustDireArrow](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/JustDireArrow.java) · [原版 JustDireAreaEffectCloud](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/JustDireAreaEffectCloud.java) · [移植 ArrowEffects L112](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ArrowEffects.java#L112) · [移植 ArrowEffects L176](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ArrowEffects.java#L176)

- [x] **18　传送枪｜旋转速度与视角，增加收藏轮盘**<br>
  目前可以收藏 12 个位置、返回上一位置和保持开启。原版会按门朝向转换速度和视角，支持径向选择；移植版用两页按钮，共用传送函数会清零速度，普通实体不能跨维。<br>
  **验收**　墙面、地面、天花板互通时验证朝向、速度、碰撞和回传冷却。快捷选择不误删收藏。未加载目标、落点堵塞和目标失效时提示原因，不吞人、不复制实体。<br>
  [原版 PortalEntity](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/PortalEntity.java) · [原版 EventKeyInput L49](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/events/EventKeyInput.java#L49) · [移植 Portals L45](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Portals.java#L45) · [移植 Travel](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/world/Travel.java) · [移植 EquipmentGui L54](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/EquipmentGui.java#L54)

- [x] **19　化形与捕捉｜拆分名单、保护特殊实体和单次释放**<br>
  移植版的化形池固定为 5 种友好、7 种敌对生物。原版使用生物分类和标签；捕捉器又有独立排除条件，不能把这两份名单混用。<br>
  **验收**　增加按实体 ID 配置的安全名单，区分随机和定向化形。检验宠物、首领、骑乘、带库存或自定义数据的实体。替换失败保留原生物和流体，捕捉后重登不会多出第二只。<br>
  [原版 AbilityMethods L494](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/AbilityMethods.java#L494) · [原版 CreatureCatcherEntity](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/CreatureCatcherEntity.java) · [移植 Creatures L34](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Creatures.java#L34) · [移植 Creatures L166](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Creatures.java#L166)

- [x] **20　跨机器过滤和玩家指引｜损伤值、实体样本和中英文 GuideNH**<br>
  原版有实体样本匹配、实体数据归一化和方块/物品过滤设置。当前共享过滤器主要比较物品、子类型和 NBT；生物大多由机器模式粗分。<br>
  **验收**　以两种同类生物、同物品不同损伤值和同种子不同数据验证。明确哪些机器支持哪种样本，空白名单和反选规则一致。无法表达的选项隐藏或给出具体原因。<br>
  [原版 FilterableBE](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/basebe/FilterableBE.java) · [原版 FilterData](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/util/interfacehelpers/FilterData.java) · [移植 Settings L39](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Settings.java#L39) · [移植 MachineActions L229](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L229)

## P2　视觉、交互和配置

以下各项保留 alpha.5 的审查说明。当前验收采用 GTNH 安全方案，详见 [P2 测试与保留差异](p2-verification.md) 和[服务端设置](server-settings.md)。

- [x] **21　悖论实体与反馈｜安全过载场、主动消散和倒计时**<br>
  原版会生成独立悖论实体，执行扩大、吸收、收缩和消散。当前以过载停机、冷却和声音替代，生物快照也只记有限种类及相对位置。建议保留安全默认值，先做剩余冷却、范围预览和状态提示。如恢复事件，先验证领地、掉落、跨区块和 GT 多方块安全。<br>
  [原版 ParadoxEntity](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/entities/ParadoxEntity.java) · [原版 ParadoxMachineBE](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/ParadoxMachineBE.java) · [移植 Paradox L23](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Paradox.java#L23) · [移植 Paradox L80](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/Paradox.java#L80)

- [x] **22　配置覆盖面｜服务端平衡、维度规则与客户端同步**<br>
  原版提供时间手杖倍率及模拟玩家策略、发电机与传输器参数、化形成本、悖论资源消耗、玩家访问器维度限制和时间水晶各阶段维度列表。移植版保留了部分开关，许多数值仍写在实现里。先补会影响平衡与权限的选项；验证默认值、极端值、旧配置升级与客户端提示同步。<br>
  [原版 Config](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/Config.java) · [移植 PortConfig](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/PortConfig.java) · [移植 TimeWand L63](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/TimeWand.java#L63) · [移植 Crystals L58](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/Crystals.java#L58) · [移植 MachineKind](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineKind.java)

- [x] **23　NEI 交互｜升级和复合工具专页、虚拟过滤槽、手册跳转**<br>
  原版有升级安装和复合工具专页、过滤槽拖拽。现有 NEI 注册凝胶、液体、采矿、投喂四类专页，升级和复合工具走工作台配方。验证所有升级的 R/U 导航、继承提示和从 NEI 拖入虚拟过滤槽，不能消耗真实物品。保留 alpha.5 的手册跳转回归。<br>
  [原版 AbilityRecipeCategory](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/jei/AbilityRecipeCategory.java) · [原版 PaxelRecipeCategory](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/jei/PaxelRecipeCategory.java) · [原版 GhostFilterBasic](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/jei/ghostfilters/GhostFilterBasic.java) · [移植 NEIJustDireThingsConfig L29](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/NEIJustDireThingsConfig.java#L29) · [移植 EquipmentRecipe L48](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/recipe/EquipmentRecipe.java#L48)

- [x] **24　世界内视觉反馈｜玩家模型、选槽与粒子开关**<br>
  原版有物品栏存储器的玩家与选中槽展示、能量传输和经验设备的可选粒子。核对移植版世界模型、手持模型及开关是否对应，补关键状态显示。沿用原有授权资源，验证无光影、常用资源包和低粒子设置，不把纯视觉差异列为逻辑失败。<br>
  [原版 InventoryHolderBE L31](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/InventoryHolderBE.java#L31) · [原版 InventoryHolderBER](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/blockentityrenders/InventoryHolderBER.java) · [原版 EnergyTransmitterRenderer](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/client/blockentityrenders/EnergyTransmitterRenderer.java) · [移植 ClientProxy](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/ClientProxy.java) · [移植 ModelRenderer](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/ModelRenderer.java)

- [x] **25　装备效果还原｜滑翔碰撞、安全穿越、扫描与卸装**<br>
  目前鞘翅依靠减慢下落和施加速度，穿墙依赖短距离安全落点。扫描和透视使用本地高亮。应对照原版碰撞、渲染和运动效果，实测不同帧率、贴墙、落地、穿薄墙和卸装，不残留飞行、穿墙或高亮状态。<br>
  [原版 CollisionMixin](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/mixin/CollisionMixin.java) · [原版 AbilityMethods L64](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/AbilityMethods.java#L64) · [移植 ArmorEffects L56](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ArmorEffects.java#L56) · [移植 ArmorEffects L115](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ArmorEffects.java#L115) · [移植 Highlights L85](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/client/Highlights.java#L85)

## 已确认要保留的 GTNH 设计

| 设计 | 处理原则 |
|---|---|
| LV、MV、HV、EV 凝胶材料和饲料 | 保留四阶进度与投喂。上游复活材料和现代维度材料的差异单独记录 |
| 耕地无库存，收割直接掉落 | 不恢复原版自带库存。保留快速收割、CropsNH 作物架适配和拾取器联动。补测不同成熟阶段、收获后再生及满箱 |
| GT 防跳电 | 保留可提前施放和正常扣电后推进进度。禁止通过无条件重复调用 GT 整机更新来追求倍率 |
| 旧引擎替代 | RF、NEI、GuideNH、矿辞、旧版合成工艺按实际功能验收。无需移植 NeoForge 接口本身 |
| 存档与权限保护 | 不默认开放容器复制、跨维搬运任意实体、首领永久停用或无条件吞噬地形。未确认的限制应在说明和界面中公开 |

## 已有实现，正式版回归时仍要覆盖

这些功能已有明确的实现入口。本轮没有足够证据将它们判为缺失，也不据此宣称完全等价。

| 功能 | 需要保持的行为 | 代码 |
|---|---|---|
| 凝胶和矿簇 | 四种饲料、六面并行转化、失活、卸载与重载后计时 | [原版 GooBlockBE_Base](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/basebe/GooBlockBE_Base.java) · [移植 GooProcess](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/core/GooProcess.java) |
| 农田与作物架 | 成熟及时收获、留种或保留作物架、直接掉落，旧库存只释放一次 | [移植 SoilBlock L120](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/goo/SoilBlock.java#L120) · [移植 CropsNH](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/integration/CropsNH.java) |
| 方块破坏与放置 | 硬度、挖掘等级、工具耗损、模拟玩家、权限拒绝和多目标轮换 | [原版 BlockBreakerT1BE](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blockentities/BlockBreakerT1BE.java) · [移植 MachineActions L154](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachineActions.java#L154) · [移植 Harvest](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/world/Harvest.java) |
| 液体和发电设备 | 收集与放置、燃料输入、容器余物、RF 接收端堵塞 | [移植 Fluids](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/fluid/Fluids.java) · [移植 MachinePower L33](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/MachinePower.java#L33) · [移植 TankIO](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/machine/TankIO.java) |
| 随身容器和发电机 | 燃料罐、药水罐、流体罐的装取和随身供电；满量、换槽、关闭界面后数据稳定 | [移植 Canisters](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Canisters.java) · [移植 Vessel](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Vessel.java) · [移植 PortableContainer](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/PortableContainer.java) |
| 头盔与防护 | 脑雾缩短索敌、一忘皆空短时脱战、意识摧毁持久停用 AI。验证特殊 AI、卸装、断电、首领和宠物豁免 | [原版 AbilityMethods](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/AbilityMethods.java) · [移植 GearEffects L132](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/GearEffects.java#L132) · [移植 ArmorEffects](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/ArmorEffects.java) |
| 移动和召回 | 推进、瞬移、临时门径复原、死亡召回的目标维度与安全落点 | [移植 MotionWand](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/MotionWand.java) · [移植 Recall](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/item/Recall.java) · [移植 Travel](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/world/Travel.java) |
| 时间水晶与时间手杖 | 母岩阶段、重置、时效、GT 目标准入、通用更新与禁用名单 | [原版 TimeCrystalBuddingBlock](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/blocks/resources/TimeCrystalBuddingBlock.java) · [移植 Crystals L58](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/Crystals.java#L58) · [移植 WandTargets](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/time/WandTargets.java) |


## 发布核对

1. **先过 01–05**。对已确认的风险保留修复前后记录。专服未完成时，不能仅凭单人检查宣称多人兼容。
2. **逐项处理 06–20**。优先补物品栏存储器、玩家访问器、传感器、点击器和装备绑定。未做的功能应标明具体限制，避免笼统宣称与原版完全一致。
3. **用最终 JAR 重新验收**。构建与单元测试、凝胶规则、两版独立新世界、旧档升级、单独服务器、权限与压力测试分开记录。每种主动能力至少测成功、无效目标、资源不足和冷却；不可只检查升级能安装。
4. **发布正式版**。统一代码版本、模组元数据、README、GuideNH 和能力表。更新迁移提示和限制说明，附 JAR、源码 ZIP 与 SHA-256，确认标签指向相同源码，关闭 GitHub 的 Pre-release 标记，公开下载复核。

## alpha.5 初次审查的方法与限制

本轮直接读取原版源码和 alpha.5 实现，解析原版注册声明、配方 JSON、能力枚举，并只读核对两个隔离世界的注册名、已发布 JAR 的哈希及原有测试记录。详细表中每个 ID 和能力都可点回上游代码。对行为的判断来自代码路径对照，没有启动个人存档，没有重新执行一轮游戏、专服或生存测试。清单聚焦可识别的玩法差异和正式版风险，不承诺覆盖每个第三方模组或全部交互组合。
