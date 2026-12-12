---
navigation:
  title: "机器基础概念"
  icon: "justdirethings:blockbreakert1"
  position: 0
  parent: machines.md
---

# 机器基础概念

## 先试一台点击器

<GameScene wrap="square" align="right" width="143" height="87" zoom={3} interactive={true} perspective="isometric-north-east" allowLayerSlider={false} gridButtonEnabled={false}>
  <Block id="justdirethings:clickert1" x="0" z="0" />
  <Block id="justdirethings:gooblock_tier1" x="1" z="0" />
  <Block id="minecraft:iron_block" x="2" z="0" />
</GameScene>

1. 把初级点击器贴在枯竭的凝胶旁，用扳手把工作面转向凝胶。
2. 右击打开面板，选择**右击方块**，放入一份匹配的饲料。
3. 红石选忽略，间隔设为 20 刻。凝胶开始流动就表示补料成功。

<ItemImage id="justdirethings:ferricore_wrench" scale="1" /> [核源铁扳手](item_ferricore_wrench.md)  ·  <ItemImage id="justdirethings:clickert1" scale="1" /> [初级点击器](mach_clickert1.md)  ·  <ItemImage id="justdirethings:gooblock_tier1" scale="1" /> [凝胶基础概念](goo_basics.md)

## 选哪一种机器

| 任务 | 单格作业 | 范围作业 | 高级版每次耗电 |
| --- | --- | --- | --- |
| 补饲料 | <ItemImage id="justdirethings:clickert1" scale="1" /> [初级点击器](mach_clickert1.md) | <ItemImage id="justdirethings:clickert2" scale="1" /> [高级点击器](mach_clickert2.md) | 250 RF |
| 放原料 | <ItemImage id="justdirethings:blockplacert1" scale="1" /> [初级方块放置器](mach_blockplacert1.md) | <ItemImage id="justdirethings:blockplacert2" scale="1" /> [高级方块放置器](mach_blockplacert2.md) | 500 RF |
| 挖矿簇 | <ItemImage id="justdirethings:blockbreakert1" scale="1" /> [初级方块破坏器](mach_blockbreakert1.md) | <ItemImage id="justdirethings:blockbreakert2" scale="1" /> [高级方块破坏器](mach_blockbreakert2.md) | 500 RF |

表里这三种初级机器都不用电。破坏器还需要能挖动目标的工具，输出端要给掉落物留出空间。

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [初级机器](mach_simple_controls.md)  ·  <ItemImage id="justdirethings:blockbreakert2" scale="1" /> [高级机器](mach_advanced_controls.md)  ·  <ItemImage id="justdirethings:energytransmitter" scale="1" /> [能量传输器](mach_energytransmitter.md)

---

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [机器](machines.md)  ·  [返回首页](index.md)
