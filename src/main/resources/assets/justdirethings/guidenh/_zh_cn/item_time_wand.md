---
navigation:
  title: "时间手杖"
  icon: "justdirethings:time_wand"
  position: 7
  parent: items.md
item_id: "justdirethings:time_wand"
---

# 时间手杖

<ItemImage id="justdirethings:time_wand" scale="2" />  <ItemImage id="justdirethings:time_fluid_bucket" scale="1" /> [时间流体](res_time_fluid.md)  ·  <ItemImage id="justdirethings:energytransmitter" scale="1" /> [能量传输器](mach_energytransmitter.md)  ·  <NeiRecipeLink id="justdirethings:time_wand">手杖配方</NeiRecipeLink>

## 充能与施放

1. 给手杖充 RF。对准时间流体源右击吸取，或潜行右击装有时间流体的储罐。
2. 对作物、熔炉、GT 加工机或多方块主机右击，每点一次倍率翻倍。可以先加速，再放入原料。
3. 绿条表示倍率，红条表示剩余时间。初始 30 秒，每次升档补回已用时间的一半。

## 每次升档的消耗

| 倍率 | 电量 (RF) | 时间流体 | 倍率 | 电量 (RF) | 时间流体 |
| --- | --- | --- | --- | --- | --- |
| 2× | 200 | 1 mB | 32× | 3,200 | 16 mB |
| 4× | 400 | 2 mB | 64× | 6,400 | 32 mB |
| 8× | 800 | 4 mB | 128× | 12,800 | 64 mB |
| 16× | 1,600 | 8 mB | 256× | 25,600 | 128 mB |

升至 256 倍共需  **51,000 RF** + **255 mB**

<SoundLink sound="justdirethings:block.note_block.iron_xylophone" volume="1" pitch="0.707107">试听 2 倍</SoundLink>  ·  <SoundLink sound="justdirethings:block.note_block.iron_xylophone" volume="1" pitch="1.414214">试听 256 倍</SoundLink>

第一次右击就开始计时，等待原料也会消耗剩余时间。机器开工并成功扣电后，额外进度才生效。

## 导线会过载吗

一台用 30 EU/t 的 GT 组装机，保持配方和并行数不变，开 8 倍仍用 30 EU/t。GT 扣电成功后才多走最多 7 刻，最后一步由机器结算。每份配方总耗电会降低。原本就供电不足时，机器仍会停工，手杖继续倒计时。

普通模组机器会多次运行，可能更快消耗燃料或能量。作物按随机刻生长，实际时间会浮动。导线、仓室和 AE 网络不接受加速。高负载时实际倍率受每刻耗时限制。

表中列出默认倍率。手杖提示会显示服务器允许的最高倍率和模拟玩家策略。

---

<ItemImage id="justdirethings:voidshift_wand" scale="1" /> [物品](items.md)  ·  [返回首页](index.md)
