---
navigation:
  title: "高级机器"
  icon: "justdirethings:blockbreakert2"
  position: 2
  parent: machines.md
---

# 高级机器

D+ 精确匹配损伤值和方块元数据。物品与掉落物用物品样本，方块用对应方块物品。高级点击器、传感器、替换器的生物目标可用装有生物的捕捉器作样本。打开 NBT 可区分颜色、名称、幼年等特征，忽略位置、血量和 UUID。没有对应类型的样本时放行。

## 设定作业区域

第一排用加减按钮调 X、Y、Z 的格数，每条边可调 1～11 格。偶数边多出的一格在坐标增大的方向。第二排按轴平移，最多 16 格。先打开线框确认位置。

| 尺寸 X / Y / Z | 选区 | 方块数 |
| --- | --- | --- |
| 1 / 1 / 1 | 单格 | 1 |
| 1 / 1 / 2 | 沿 Z 轴两格 | 2 |
| 2 / 1 / 2 | 水平 2 × 2 | 4 |
| 3 / 3 / 3 | 立方体 3 × 3 × 3 | 27 |

## 筛选目标

拿着物品点击过滤格即可放入样品，不消耗物品。右击清除。允许列表只处理匹配项，拒绝列表跳过匹配项。空列表放行全部。要区分物品附带的数据，打开 NBT 匹配。

<ItemImage id="justdirethings:clickert2" scale="1" /> [高级点击器](mach_clickert2.md)  ·  <ItemImage id="justdirethings:blockbreakert2" scale="1" /> [高级方块破坏器](mach_blockbreakert2.md)  ·  <ItemImage id="justdirethings:machinesettingscopier" scale="1" /> [机器设置复制器](item_machine_settings_copier.md)

把 NEI 里的物品拖到过滤槽，只复制一份样本。右击清空过滤槽，样本不能取出。

---

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [机器](machines.md)  ·  [返回首页](index.md)
