---
navigation:
  title: "初级点击器"
  icon: "justdirethings:clickert1"
  position: 7
  parent: machines.md
item_id: "justdirethings:clickert1"
---

# 初级点击器

## 只在枯竭时补料

<GameScene wrap="square" align="right" width="147" height="91" zoom={3} interactive={true} perspective="isometric-north-east" allowLayerSlider={false} gridButtonEnabled={false}>
  <Block id="justdirethings:clickert1" x="0" z="0" />
  <Block id="justdirethings:gooblock_tier1" x="1" z="0" />
  <Block id="minecraft:iron_block" x="2" z="0" />
</GameScene>

1. 开采两簇矿，取四份粗核源铁熔炼成锭。初级点击器无需供电。
2. 让点击器紧贴凝胶，用核源铁扳手把工作面转向凝胶。
3. 选择**右击方块**，放入对应饲料。红石模式设为忽略，间隔调到 **20 刻**。

<ItemImage id="justdirethings:ferricore_wrench" scale="1" /> [核源铁扳手](item_ferricore_wrench.md)  ·  <ItemImage id="justdirethings:gooblock_tier1" scale="1" /> [选择饲料](goo_basics.md)  ·  <NeiRecipeLink id="justdirethings:clickert1">查看配方</NeiRecipeLink>

分别选动作和目标。空手右击可扳动拉杆。用弓时选择右键和空气，主槽放弓，第二格放箭。左上显示按住的刻数，左键加、右键减，按住 Shift 每次改 10。拉弓可设 20，吃苹果至少设 32。中断时不释放箭。F+ 显示操作方向。

先用枯竭的凝胶试机。每秒检查一次，第一次消耗一份饲料，直到再次枯竭才会补料。

<RecipeFor id="justdirethings:clickert1" fallbackText="请通过 NEI 查看当前配方。" />

## 接下来做什么

<ItemImage id="justdirethings:blockplacert1" scale="1" /> [初级方块放置器](mach_blockplacert1.md) → <ItemImage id="justdirethings:blockbreakert1" scale="1" /> [初级方块破坏器](mach_blockbreakert1.md) → <ItemImage id="justdirethings:itemcollector" scale="1" /> [物品拾取器](mach_itemcollector.md)

---

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [机器](machines.md)  ·  [返回首页](index.md)
