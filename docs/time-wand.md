# 时间手杖与 GregTech 供电

适用于 0.1.0 正式版。原有数据来自 GTNH 2.9.2 和 GregTech 5.09.54.277。[发布验收](release-verification.md) 单列本次 2.9.3 数据。

## 什么可以加速

- **普通方块实体**　参考 JDT 的 [MiscTools](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/util/MiscTools.java)，检查服务端是否有更新逻辑。普通熔炉、Et Futurum 烟熏炉和酿造台、漏斗、JDT 凝胶等每刻最多补上倍率减一的更新。IC2 Experimental 把自己的加工机单独登记到更新列表，专门支持铁炉、标准加工机、感应炉和高炉。非 GT 设备消耗的燃料或电量可能随之上升。
- **随机刻方块**　作物、仙人掌等每次额外机会按 1/1365 概率执行一次随机更新。256 倍并不代表每刻强制生长 256 次。方块自己的光照、水分和空间条件仍然有效。
- **GT 机器**　只加速符合条件的工作进度。不会对 GT 线缆、仓室、发电机或未支持的 GT 主机补发整机更新。禁用 GT 适配后，GT 仍不会走普通机器的路径。
- **限制**　不处理 AE2 网络、命令方块、仅有开盖动画的箱子、悖论机、替换器、玩家访问器和物品栏存储器。所有维度的非 GT 加速场每个服务器刻共用 4 毫秒额外更新预算。每个目标最多分配 1 毫秒，按上一刻目标数量和当前剩余额度分配。耗时过长时减少当刻补发次数，已开始的一次更新会执行完。依靠世界时间或独立网络调度的方块可能只响应部分倍率。不同模组需要实机验证。

需要单独排除某个方块时，在 `config/justdirethings.cfg` 的 `timewand` 区段编辑 `S:denyBlocks`，按每行一个方块注册名填写，重启后生效。例如普通熔炉的点燃与熄灭状态是两个注册名，需同时写入。

```text
S:denyBlocks <
    minecraft:furnace
    minecraft:lit_furnace
>
```

## 怎么用

给时间手杖充 RF，右击时间流体源或潜行右击储罐补液。对有使用权限的 GT 加工单方块或受支持的多方块主机右击。空闲、关闭或等待供电时都能施放和升档，照常扣除手杖的 RF 和时间流体。计时立即开始，只有机器正常加工时才获得额外进度。1 刻配方已在单刻内完成，无法再缩短。未授权或不支持的目标不会扣费。

[手杖消耗表和试听入口](images/time-wand.png) · [普通熔炉俯视图](images/wand-top.png)

初始时长 600 刻，20 TPS 下为 30 秒。同一台机器只有一个加速效果。每次升级补回缺失时长的一半，向下取整。例如已用 40 刻，升级后还剩 580 刻，立刻再升级剩 590 刻。达到上限、RF 或时间流体不足时保持原档位。等待配方和停机期间仍会倒计时。

| 目标倍率 | 本次 RF | 本次时间流体 | 每次正常运行最多增加的进度 |
|---:|---:|---:|---:|
| 2× | 200 | 1 mB | 1 刻 |
| 4× | 400 | 2 mB | 3 刻 |
| 8× | 800 | 4 mB | 7 刻 |
| 16× | 1,600 | 8 mB | 15 刻 |
| 32× | 3,200 | 16 mB | 31 刻 |
| 64× | 6,400 | 32 mB | 63 刻 |
| 128× | 12,800 | 64 mB | 127 刻 |
| 256× | 25,600 | 128 mB | 255 刻 |

从零逐级加到 256 倍一共消耗 **51,000 RF 和 255 mB**。可以在 `config/justdirethings.cfg` 的 `timewand` 段将 `B:enableGregTech` 改成 `false`，重启后关闭 GT 加速。已有普通 JDT 方块仍可正常使用手杖。

## 为什么不需要按倍率加粗导线

如果把机器整套更新重复执行，耗电也会跟着重复。假设配方需要 30 EU/t，把整机每刻运行 8 次就可能需要 240 EU/t。一根只能传输 1 A 的 LV 锡线每刻只有一个 32 EU 的电包，扣掉这段线的损耗后，实际抵达设备的是 31 EU。

移植版把倍率用在**已经通过工作条件检查的那一次加工**。在这个例子中，GT 如常处理本刻的 30 EU、输入和输出，手杖最多再补 7 刻进度。加速期间，同一配方、相同并行数和相同工作状态的机器，每刻所需 EU 不会因为手杖而乘以 8。单次加工的总耗电会随时间缩短而下降。

- 普通单方块在 GT 扣电成功的分支增加进度。缺电造成的负进度和恢复等待不会被跳过。
- 标准耗电多方块在 `onRunningTick` 成功、污染等检查通过后推进。末步由 GT 自己执行，最多推进到本次配方的结束点。多余加速不会带到下一份。
- 土高炉按正常结构检查结果推进。研究站按有效算力包扣减剩余计算量，算力低于门槛时没有额外计算。高级装配线只缩短当刻已工作的工位时间，保留最后一步给 GT 处理交接、堵塞和出料。
- 手杖不重复调用 GT 的 `updateEntity()`，也不写入储电量、电压、电流、配方 EU/t、并行数或仓室库存。每份加速仅适用于该世界刻和该机器的下一次更新。过期后不补发。拆换机器会终止原效果，正常读档会恢复计时。

**供电仍须满足机器自身的需求。** 同一条线上的其他机器同时开工、线损过大、切换到更高功率的配方，以及流水线同时运行更多工位，都可能让总负载上升。手杖不替代稳压、布线和供能。其他加速模组若独立重复更新 GT 机器，也可能增加耗电。

## 1 A 锡线实测

在 GTNH 集成服务器上用真实游戏刻驱动机器。测试程序为发电机或线路提供受限电源，并设置开机所需的初始缓冲。表中的 EU 均为机器或能源仓实际扣除量，不含线损、发电机自身消耗和时间手杖的 RF。完整记录见 [qa-results.txt](qa-results.txt)，可搜索 `POWER`。

| 设备和负载 | 倍率 | 观测时长 | 峰值 | 观测期间扣电 | 产物 |
|---|---:|---:|---:|---:|---:|
| LV 电炉 | 1× | 127 刻 | 4 EU/t | 508 EU | 1 锭 |
| LV 电炉 | 2× | 64 刻 | 4 EU/t | 256 EU | 1 锭 |
| LV 电炉 | 8× | 16 刻 | 4 EU/t | 64 EU | 1 锭 |
| LV 电炉 | 256× | 1 刻 | 4 EU/t | 4 EU | 1 锭 |
| 多方块炉 | 1× | 128 刻 | 16 EU/t | 2,048 EU | 4 锭 |
| 多方块炉 | 8× | 16 刻 | 16 EU/t | 256 EU | 4 锭 |
| 多方块炉 | 256× | 1 刻 | 16 EU/t | 16 EU | 4 锭 |

![LV 电炉的实机测试](images/voltage.png)

1. **LV 电炉** 的 8 倍组在没有配方和供电时连点三次，消耗手杖 1,400 RF 和 7 mB 时间流体。下一刻仍为零进度、零储电。随后投料，所有对照组均在配方进度到达 1/128 时开始测量。此时清空启动缓冲，接下来每个世界刻最多送入一包 32 EU。所有正常供电组都没有出现缺电停顿。另一路在施加 8 倍后断电 10 刻，机器进入 GT 负进度恢复流程，恢复供电后完成一份，无重复产出。
2. **多方块炉**使用三座通过结构和维护检查的完整机组，配有白铜线圈、LV 能源仓、输入输出总线、维护仓和消声仓。每座各有一根 1 A 锡线。8 倍组先关闭控制器并施放，84 刻后检查到计时在减少，机器仍无进度且能源仓为空。装入原料再启用，不追加施放。测量从进度 0/128 开始。电炉和多方块炉均在锡线电源端按需注入电包，使用实际 GT 输电网络。
3. **LV 组装机**的 30 EU/t 配方由 2 张锡板、1 份过滤器组件、1 个 LV 输送模块和配置 2 的电路生产输入物品过滤器。连续投入 32 组。测试程序只补充 LV 发电机的储能，由 GT 自行发电包、过线、扣电、结算。每刻 32 EU，经过一根锡线损失 1 EU。首次正常加工一刻后施加 256 倍，再用 32 刻完成 32 份成品。包括首次加工，共付费 33 刻，合计 990 EU。三格消耗材料全部用完。
4. **覆盖范围**还包括土高炉的实际配方、重启后的电炉进度、同位置替换、拒绝错目标和重复扣费。研究站和高级装配线使用真实控制器类与专门设置的内部状态验证了进度逻辑，尚未验证整套研究站算力网络或完整高级装配线的长期生产。测试没有承诺所有第三方控制器均支持加速。

## 维护者参考

- [目标判定](../src/main/java/dev/jdtgtnh/time/WandTargets.java) · [手杖和加速实体](../src/main/java/dev/jdtgtnh/time/TimeWand.java) · [GT 目标和运行条件](../src/main/java/dev/jdtgtnh/time/GtTime.java) · [单刻进度计算](../src/main/java/dev/jdtgtnh/core/TimeGrant.java)
- [单方块挂接点](../src/main/java/dev/jdtgtnh/mixin/BasicMachineMixin.java) · [多方块挂接点](../src/main/java/dev/jdtgtnh/mixin/MultiblockMixin.java) · [复测步骤](build.md)
- [JDT 原版时间手杖](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/TimeWand.java) · [NH-Utilities 时间之瓶的 GT 实现](https://github.com/Keriils/NH-Utilities/blob/70bacff70a195d0ee43f92de9cfa46e7c5428e96/src/main/java/com/xir/NHUtilities/mixins/late/GregTech/BaseMetaTileEntityAcceleration_Mixin.java)
- [目标版本 GT 单方块](https://github.com/GTNewHorizons/GT5-Unofficial/blob/40600863d6bf33b584f176ebc4a83904b11ef6b9/src/main/java/gregtech/api/metatileentity/implementations/MTEBasicMachine.java#L596-L639) · [目标版本 GT 多方块](https://github.com/GTNewHorizons/GT5-Unofficial/blob/40600863d6bf33b584f176ebc4a83904b11ef6b9/src/main/java/gregtech/api/metatileentity/implementations/MTEMultiBlockBase.java#L836-L906)
