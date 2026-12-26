---
navigation:
  title: "Time Wand"
  icon: "justdirethings:time_wand"
  position: 7
  parent: items.md
item_id: "justdirethings:time_wand"
---

# Time Wand

<ItemImage id="justdirethings:time_wand" scale="2" />  <ItemImage id="justdirethings:time_fluid_bucket" scale="1" /> [Time Fluid](res_time_fluid.md)  ·  <ItemImage id="justdirethings:energytransmitter" scale="1" /> [Energy Transmitter](mach_energytransmitter.md)  ·  <NeiRecipeLink id="justdirethings:time_wand">Craft the wand</NeiRecipeLink>

## Charge and cast

1. Charge with RF. Use the wand on a time fluid source or sneak-use it on a tank.
2. Right-click a crop, ticking block or compatible GT machine. Each click doubles the speed. You can cast before inserting a recipe.
3. Read the green bar for speed and the red bar for time. You start with 30 seconds. Each upgrade restores half of the time already spent.

## Cost per click

| Speed | RF | Fluid | Speed | RF | Fluid |
| --- | --- | --- | --- | --- | --- |
| 2× | 200 | 1 mB | 32× | 3,200 | 16 mB |
| 4× | 400 | 2 mB | 64× | 6,400 | 32 mB |
| 8× | 800 | 4 mB | 128× | 12,800 | 64 mB |
| 16× | 1,600 | 8 mB | 256× | 25,600 | 128 mB |

Total to 256×  **51,000 RF** + **255 mB**

<SoundLink sound="justdirethings:block.note_block.iron_xylophone" volume="1" pitch="0.707107">Play 2×</SoundLink>  ·  <SoundLink sound="justdirethings:block.note_block.iron_xylophone" volume="1" pitch="1.414214">Play 256×</SoundLink>

The timer starts on the first click. Idle time still counts. Extra progress starts automatically when GT processes a powered recipe.

## Does it overload the cable?

A GT assembler drawing 30 EU/t still draws 30 EU/t at 8× on the same recipe and parallel count. The wand grants up to seven extra steps after the machine has paid for one tick. GT completes the job. A power failure still stops it and the timer keeps counting down.

Other modded machines receive extra updates and may consume more resources. Random ticks on plants remain random. Cables, hatches and AE networks are excluded. Large bursts are limited by server time.

The table uses default rates. The server sets the multiplier cap and simulated-player policy shown on the wand.

---

<ItemImage id="justdirethings:voidshift_wand" scale="1" /> [Items](items.md)  ·  [Home](index.md)
