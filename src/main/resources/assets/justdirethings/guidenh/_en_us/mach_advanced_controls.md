---
navigation:
  title: "Advanced Machines"
  icon: "justdirethings:blockbreakert2"
  position: 2
  parent: machines.md
---

# Advanced Machines

D+ compares damage and block metadata. Use items for drops and block items for blocks. Advanced clickers, sensors and swappers accept filled creature catchers as mob samples. NBT matching includes color, name and age group, ignoring position, health and UUID. No applicable samples means no restriction.

## Set a work area

Set the length of each side in blocks, from 1 to 11. Even lengths extend one extra block toward positive coordinates. The second row shifts the area up to 16 blocks per axis. Check the outline before starting.

| Size X / Y / Z | Shape | Blocks |
| --- | --- | --- |
| 1 / 1 / 1 | One block | 1 |
| 1 / 1 / 2 | Two along Z | 2 |
| 2 / 1 / 2 | 2 × 2 floor | 4 |
| 3 / 3 / 3 | 3 × 3 × 3 cube | 27 |

## Filters

Click a filter slot with an item to set a sample. Right-click to clear. The allow list accepts matches, the deny list skips them. An empty filter accepts everything. Enable NBT matching to distinguish item data.

<ItemImage id="justdirethings:clickert2" scale="1" /> [Advanced Clicker](mach_clickert2.md)  ·  <ItemImage id="justdirethings:blockbreakert2" scale="1" /> [Advanced Block Breaker](mach_blockbreakert2.md)  ·  <ItemImage id="justdirethings:machinesettingscopier" scale="1" /> [Machine Settings Copier](item_machine_settings_copier.md)

Drag from NEI onto a filter slot to copy a one-item sample. Right-click the slot to clear it. A filter is never an output slot.

---

<ItemImage id="justdirethings:blockbreakert1" scale="1" /> [Machines](machines.md)  ·  [Home](index.md)
