---
navigation:
  title: "Simple Clicker"
  icon: "justdirethings:clickert1"
  position: 7
  parent: machines.md
item_id: "justdirethings:clickert1"
---

# Simple Clicker

## Feed only when needed

<GameScene wrap="square" align="right" width="147" height="91" zoom={3} interactive={true} perspective="isometric-north-east" allowLayerSlider={false} gridButtonEnabled={false}>
  <Block id="justdirethings:clickert1" x="0" z="0" />
  <Block id="justdirethings:gooblock_tier1" x="1" z="0" />
  <Block id="minecraft:iron_block" x="2" z="0" />
</GameScene>

1. Smelt four Ferricore ingots. Two iron clusters give enough raw ore.
2. Place the clicker against the goo. Aim its working face at the goo with the wrench.
3. Select **Right-click block**, insert the matching feed, ignore redstone and set an interval of **20 ticks**.

<ItemImage id="justdirethings:ferricore_wrench" scale="1" /> [Ferricore Wrench](item_ferricore_wrench.md)  ·  <ItemImage id="justdirethings:gooblock_tier1" scale="1" /> [Choose feed](goo_basics.md)  ·  <NeiRecipeLink id="justdirethings:clickert1">Open NEI</NeiRecipeLink>

Test on a dormant goo first. Exactly one feed should disappear. A second click on active goo should cost nothing.

<RecipeFor id="justdirethings:clickert1" fallbackText="Check this item in NEI." />

## Expand the line

<ItemImage id="justdirethings:blockplacert1" scale="1" /> [Simple Block Placer](mach_blockplacert1.md) → <ItemImage id="justdirethings:blockbreakert1" scale="1" /> [Simple Block Breaker](mach_blockbreakert1.md) → <ItemImage id="justdirethings:itemcollector" scale="1" /> [Item Collector](mach_itemcollector.md)

---

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [Machines](machines.md)  ·  [Home](index.md)
