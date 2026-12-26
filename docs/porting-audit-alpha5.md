# alpha.5 原版内容核对表

[返回正式版清单](release-checklist.md) · [原版注册表](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java) · [移植版注册入口](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/Content.java)

按注册名去重。同名物品和方块合并，含技术方块与流体。名称和分组沿用立项清单，ID 重新从原版注册代码提取。两版测试世界的 FML ItemData 都包含全部 199 个 ID。注册只证明对象存在，不能证明生存可得或交互等价。

## 49 项能力与 151 组安装配方

下表逐行核对了设置类型、基础耐久、基础 FE 和触发类别。四项均与移植版 [Ability.java](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/gear/Ability.java) 一致。实际消耗还受装备、动作次数和配置影响。适用装备来自配方的 base 与 addition，未逐组合实测效果。自带能力不计安装配方。

| 原版能力 | 设置 / 触发 | 耐久 / FE | 组合数 | 配方对应的装备 |
|---|---|---:|---:|---|
| [生物扫描](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L19) | TOGGLE / USE | 10 / 500 | 3 | 烈焰金剑、苍穹晶剑、核源铁剑 |
| [矿石采掘](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L21) | TOGGLE / PASSIVE | 1 / 50 | 6 | 烈焰金镐、苍穹晶镐尖斧、苍穹晶镐、蚀空合金镐尖斧、蚀空合金镐、核源铁镐 |
| [矿石扫描](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L22) | TOGGLE / USE | 10 / 500 | 4 | 烈焰金镐、苍穹晶镐尖斧、苍穹晶镐、核源铁镐 |
| [割草](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L24) | TOGGLE / USE | 1 / 50 | 6 | 烈焰金锹、苍穹晶镐尖斧、苍穹晶锹、蚀空合金镐尖斧、蚀空合金锹、核源铁锹 |
| [垂直清扫](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L26) | TOGGLE / PASSIVE | 1 / 50 | 6 | 烈焰金锹、苍穹晶镐尖斧、苍穹晶锹、蚀空合金镐尖斧、蚀空合金锹、核源铁锹 |
| [伐木](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L27) | TOGGLE / PASSIVE | 1 / 50 | 6 | 烈焰金斧、苍穹晶斧、苍穹晶镐尖斧、蚀空合金斧、蚀空合金镐尖斧、核源铁斧 |
| [除叶](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L28) | TOGGLE / USE_ON | 1 / 50 | 6 | 烈焰金斧、苍穹晶斧、苍穹晶镐尖斧、蚀空合金斧、蚀空合金镐尖斧、核源铁斧 |
| [疾跑速度](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L30) | SLIDER / PASSIVE_TICK | 1 / 5 | 4 | 烈焰金护腿、苍穹晶护腿、蚀空合金护腿、核源铁护腿 |
| [行走速度](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L32) | SLIDER / PASSIVE_TICK | 1 / 5 | 4 | 烈焰金护腿、苍穹晶护腿、蚀空合金护腿、核源铁护腿 |
| [步伐辅助](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L34) | TOGGLE / PASSIVE | 1 / 5 | 4 | 烈焰金靴子、苍穹晶靴子、蚀空合金靴子、核源铁靴子 |
| [跳跃提升](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L35) | SLIDER / PASSIVE | 1 / 5 | 4 | 烈焰金靴子、苍穹晶靴子、蚀空合金靴子、核源铁靴子 |
| [脑雾](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L37) | TOGGLE / PASSIVE | 1 / 50 | 4 | 烈焰金头盔、苍穹晶头盔、蚀空合金头盔、核源铁头盔 |
| [无懈可击](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L38) | SLIDER / USE_COOLDOWN | 25 / 5000 | 4 | 烈焰金胸甲、苍穹晶胸甲、蚀空合金胸甲、核源铁胸甲 |
| [药箭](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L41) | TOGGLE / PASSIVE | 1 / 50 | 4 | 烈焰金弓、苍穹晶弓、蚀空合金弓、核源铁弓 |
| [烧炼](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L44) | TOGGLE / PASSIVE | 1 / 50 | 11 | 烈焰金斧、烈焰金镐、烈焰金锹、苍穹晶斧、苍穹晶镐尖斧、苍穹晶镐、苍穹晶锹、蚀空合金斧、蚀空合金镐尖斧、蚀空合金镐、蚀空合金锹 |
| [烟熏](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L45) | TOGGLE / PASSIVE | 1 / 50 | 3 | 烈焰金剑、苍穹晶剑、蚀空合金剑 |
| [重锤](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L46) | CYCLE / PASSIVE | 1 / 50 | 11 | 烈焰金锄、烈焰金镐、烈焰金锹、苍穹晶锄、苍穹晶镐尖斧、苍穹晶镐、苍穹晶锹、蚀空合金锄、蚀空合金镐尖斧、蚀空合金镐、蚀空合金锹 |
| [熔岩修补](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L47) | TOGGLE / PASSIVE | 0 / 0 | 0 | 自带 |
| [烧灼清创](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L48) | TOGGLE / USE_COOLDOWN | 30 / 1500 | 3 | 烈焰金剑、苍穹晶剑、蚀空合金剑 |
| [空气推进](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L51) | SLIDER / USE | 1 / 250 | 0 | 自带 |
| [游泳速度](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L53) | SLIDER / PASSIVE_TICK | 1 / 5 | 3 | 烈焰金护腿、苍穹晶护腿、蚀空合金护腿 |
| [震地](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L55) | SLIDER / USE_COOLDOWN | 25 / 5000 | 3 | 烈焰金靴子、苍穹晶靴子、蚀空合金靴子 |
| [灭火](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L58) | SLIDER / PASSIVE_TICK_COOLDOWN | 25 / 5000 | 3 | 烈焰金胸甲、苍穹晶胸甲、蚀空合金胸甲 |
| [一忘皆空](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L61) | SLIDER / USE_COOLDOWN | 25 / 5000 | 3 | 烈焰金头盔、苍穹晶头盔、蚀空合金头盔 |
| [喷溅](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L64) | TOGGLE / PASSIVE | 20 / 250 | 3 | 烈焰金弓、苍穹晶弓、蚀空合金弓 |
| [随机多态化形](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L65) | TOGGLE / USE | 10 / 1000 | 0 | 自带 |
| [掉落物传送](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L70) | TOGGLE / PASSIVE | 2 / 100 | 12 | 苍穹晶斧、苍穹晶锄、苍穹晶镐尖斧、苍穹晶镐、苍穹晶锹、苍穹晶剑、蚀空合金斧、蚀空合金锄、蚀空合金镐尖斧、蚀空合金镐、蚀空合金锹、蚀空合金剑 |
| [虚空瞬移](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L73) | SLIDER / USE | 1 / 50 | 0 | 自带 |
| [抵消摔落](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L75) | SLIDER / PASSIVE | 1 / 50 | 2 | 苍穹晶靴子、蚀空合金靴子 |
| [夜视](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L76) | SLIDER / PASSIVE | 1 / 25 | 2 | 苍穹晶头盔、蚀空合金头盔 |
| [鞘翅](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L77) | SLIDER / PASSIVE | 1 / 1000 | 2 | 苍穹晶胸甲、蚀空合金胸甲 |
| [诱饵](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L78) | SLIDER / USE_COOLDOWN | 25 / 5000 | 2 | 苍穹晶护腿、蚀空合金护腿 |
| [滞留](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L81) | TOGGLE / PASSIVE | 50 / 1000 | 2 | 苍穹晶弓、蚀空合金弓 |
| [追踪箭矢](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L82) | TOGGLE / PASSIVE | 50 / 2000 | 2 | 苍穹晶弓、蚀空合金弓 |
| [水下呼吸](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L83) | TOGGLE / PASSIVE_TICK | 50 / 500 | 2 | 苍穹晶头盔、蚀空合金头盔 |
| [矿石透视](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L86) | TOGGLE / USE | 100 / 5000 | 2 | 蚀空合金镐尖斧、蚀空合金镐 |
| [生物透视](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L88) | TOGGLE / USE | 100 / 5000 | 1 | 蚀空合金剑 |
| [瞬间破坏](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L90) | TOGGLE / PASSIVE | 2 / 250 | 4 | 蚀空合金斧、蚀空合金镐尖斧、蚀空合金镐、蚀空合金锹 |
| [蚀空门径](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L91) | SLIDER / USE_ON | 1 / 250 | 0 | 自带 |
| [死亡保护](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L93) | SLIDER / PASSIVE_COOLDOWN | 25 / 450000 | 1 | 蚀空合金胸甲 |
| [减益移除](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L96) | SLIDER / USE_COOLDOWN | 25 / 50000 | 1 | 蚀空合金头盔 |
| [地震](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L99) | SLIDER / USE_COOLDOWN | 25 / 50000 | 1 | 蚀空合金靴子 |
| [意识摧毁](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L102) | SLIDER / USE_COOLDOWN | 25 / 100000 | 1 | 蚀空合金头盔 |
| [飞行](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L105) | SLIDER / PASSIVE_TICK | 1 / 100 | 1 | 蚀空合金胸甲 |
| [熔岩免疫](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L107) | SLIDER / PASSIVE | 1 / 1000 | 1 | 蚀空合金胸甲 |
| [穿墙](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L108) | SLIDER / PASSIVE | 1 / 50000 | 2 | 蚀空合金弓、蚀空合金护腿 |
| [时间保护](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L109) | SLIDER / PASSIVE | 1 / 5000 | 1 | 蚀空合金胸甲 |
| [定向多态化形](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L110) | TOGGLE / USE | 10 / 50000 | 0 | 自带 |
| [勇度哨箭](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/common/items/interfaces/Ability.java#L113) | SLIDER / USE_COOLDOWN | 25 / 100000 | 1 | 蚀空合金弓 |

## 199 个上游注册名

点击原版 ID 可查看注册位置。两列均来自同一份测试版 JAR 在不同整合包中新建的隔离世界。

| 类别 | 中文名 | 原版 ID | 2.9.3 | 2.9.2 |
|---|---|---|---|---|
| 临时方块 | 蚀空门径 | [eclipsegateblock](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L216) | 有 | 有 |
| 传送 | 传送枪 | [portalgun](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L588) | 有 | 有 |
| 传送 | 高级传送枪 | [portalgun_v2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L589) | 有 | 有 |
| 储存块 | 烈焰金块 | [blazegold_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L510) | 有 | 有 |
| 储存块 | 苍穹晶块 | [celestigem_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L512) | 有 | 有 |
| 储存块 | 蚀空合金块 | [eclipsealloy_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L514) | 有 | 有 |
| 储存块 | 核源铁块 | [ferricore_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L508) | 有 | 有 |
| 催化剂 | 多态催化剂 | [polymorphic_catalyst](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L573) | 有 | 有 |
| 催化剂 | 传送流体催化剂 | [portal_fluid_catalyst](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L574) | 有 | 有 |
| 凝胶 | 原初浆凝胶 | [gooblock_tier1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L191) | 有 | 有 |
| 凝胶 | 烈焰蕾凝胶 | [gooblock_tier2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L194) | 有 | 有 |
| 凝胶 | 虚空辉凝胶 | [gooblock_tier3](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L197) | 有 | 有 |
| 凝胶 | 暗影脉凝胶 | [gooblock_tier4](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L200) | 有 | 有 |
| 升级 | 升级：空白 | [upgrade_blank](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L650) | 有 | 有 |
| 升级 | 升级：烧灼清创 | [upgrade_cauterizewounds](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L673) | 有 | 有 |
| 升级 | 升级：死亡保护 | [upgrade_deathprotection](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L699) | 有 | 有 |
| 升级 | 升级：减益移除 | [upgrade_debuffremover](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L700) | 有 | 有 |
| 升级 | 升级：诱饵 | [upgrade_decoy](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L685) | 有 | 有 |
| 升级 | 升级：掉落物传送 | [upgrade_dropteleport](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L682) | 有 | 有 |
| 升级 | 升级：地震 | [upgrade_earthquake](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L694) | 有 | 有 |
| 升级 | 升级：鞘翅 | [upgrade_elytra](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L681) | 有 | 有 |
| 升级 | 升级：勇度哨箭 | [upgrade_epicarrow](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L701) | 有 | 有 |
| 升级 | 升级：灭火 | [upgrade_extinguish](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L676) | 有 | 有 |
| 升级 | 升级：飞行 | [upgrade_flight](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L696) | 有 | 有 |
| 升级 | 升级：生物透视 | [upgrade_glowing](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L692) | 有 | 有 |
| 升级 | 升级：震地 | [upgrade_groundstomp](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L675) | 有 | 有 |
| 升级 | 升级：重锤 | [upgrade_hammer](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L672) | 有 | 有 |
| 升级 | 升级：追踪箭矢 | [upgrade_homing](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L687) | 有 | 有 |
| 升级 | 升级：瞬间破坏 | [upgrade_instabreak](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L693) | 有 | 有 |
| 升级 | 升级：无懈可击 | [upgrade_invulnerability](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L666) | 有 | 有 |
| 升级 | 升级：跳跃提升 | [upgrade_jumpboost](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L664) | 有 | 有 |
| 升级 | 升级：熔岩免疫 | [upgrade_lavaimmunity](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L697) | 有 | 有 |
| 升级 | 升级：割草 | [upgrade_lawnmower](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L657) | 有 | 有 |
| 升级 | 升级：除叶 | [upgrade_leafbreaker](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L660) | 有 | 有 |
| 升级 | 升级：滞留 | [upgrade_lingering](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L686) | 有 | 有 |
| 升级 | 升级：脑雾 | [upgrade_mindfog](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L665) | 有 | 有 |
| 升级 | 升级：生物扫描 | [upgrade_mobscanner](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L654) | 有 | 有 |
| 升级 | 升级：抵消摔落 | [upgrade_negatefalldamage](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L683) | 有 | 有 |
| 升级 | 升级：夜视 | [upgrade_nightvision](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L684) | 有 | 有 |
| 升级 | 升级：意识摧毁 | [upgrade_noai](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L695) | 有 | 有 |
| 升级 | 升级：矿石采掘 | [upgrade_oreminer](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L655) | 有 | 有 |
| 升级 | 升级：矿石扫描 | [upgrade_orescanner](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L656) | 有 | 有 |
| 升级 | 升级：矿石透视 | [upgrade_orexray](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L691) | 有 | 有 |
| 升级 | 升级：穿墙 | [upgrade_phase](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L698) | 有 | 有 |
| 升级 | 升级：药箭 | [upgrade_potionarrow](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L667) | 有 | 有 |
| 升级 | 升级：疾跑速度 | [upgrade_runspeed](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L661) | 有 | 有 |
| 升级 | 升级：垂直清扫 | [upgrade_skysweeper](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L658) | 有 | 有 |
| 升级 | 升级：烧炼 | [upgrade_smelter](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L670) | 有 | 有 |
| 升级 | 升级：烟熏 | [upgrade_smoker](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L671) | 有 | 有 |
| 升级 | 升级：喷溅 | [upgrade_splash](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L678) | 有 | 有 |
| 升级 | 升级：步伐辅助 | [upgrade_stepheight](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L663) | 有 | 有 |
| 升级 | 升级：一忘皆空 | [upgrade_stupefy](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L677) | 有 | 有 |
| 升级 | 升级：游泳速度 | [upgrade_swimspeed](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L674) | 有 | 有 |
| 升级 | 升级：时间保护 | [upgrade_time_protection](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L702) | 有 | 有 |
| 升级 | 升级：伐木 | [upgrade_treefeller](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L659) | 有 | 有 |
| 升级 | 升级：行走速度 | [upgrade_walkspeed](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L662) | 有 | 有 |
| 升级 | 升级：水下呼吸 | [upgrade_waterbreathing](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L688) | 有 | 有 |
| 容器 | 流体罐 | [fluid_canister](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L590) | 有 | 有 |
| 容器 | 燃料罐 | [fuel_canister](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L578) | 有 | 有 |
| 容器 | 药水罐 | [potion_canister](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L591) | 有 | 有 |
| 工具 | 烈焰金斧 | [blazegold_axe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L608) | 有 | 有 |
| 工具 | 烈焰金锄 | [blazegold_hoe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L609) | 有 | 有 |
| 工具 | 烈焰金镐 | [blazegold_pickaxe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L606) | 有 | 有 |
| 工具 | 烈焰金锹 | [blazegold_shovel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L607) | 有 | 有 |
| 工具 | 烈焰金剑 | [blazegold_sword](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L605) | 有 | 有 |
| 工具 | 苍穹晶斧 | [celestigem_axe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L613) | 有 | 有 |
| 工具 | 苍穹晶锄 | [celestigem_hoe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L614) | 有 | 有 |
| 工具 | 苍穹晶镐尖斧 | [celestigem_paxel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L615) | 有 | 有 |
| 工具 | 苍穹晶镐 | [celestigem_pickaxe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L611) | 有 | 有 |
| 工具 | 苍穹晶锹 | [celestigem_shovel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L612) | 有 | 有 |
| 工具 | 苍穹晶剑 | [celestigem_sword](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L610) | 有 | 有 |
| 工具 | 蚀空合金斧 | [eclipsealloy_axe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L619) | 有 | 有 |
| 工具 | 蚀空合金锄 | [eclipsealloy_hoe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L620) | 有 | 有 |
| 工具 | 蚀空合金镐尖斧 | [eclipsealloy_paxel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L621) | 有 | 有 |
| 工具 | 蚀空合金镐 | [eclipsealloy_pickaxe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L617) | 有 | 有 |
| 工具 | 蚀空合金锹 | [eclipsealloy_shovel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L618) | 有 | 有 |
| 工具 | 蚀空合金剑 | [eclipsealloy_sword](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L616) | 有 | 有 |
| 工具 | 核源铁斧 | [ferricore_axe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L603) | 有 | 有 |
| 工具 | 核源铁锄 | [ferricore_hoe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L604) | 有 | 有 |
| 工具 | 核源铁镐 | [ferricore_pickaxe](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L601) | 有 | 有 |
| 工具 | 核源铁锹 | [ferricore_shovel](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L602) | 有 | 有 |
| 工具 | 核源铁剑 | [ferricore_sword](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L600) | 有 | 有 |
| 弓 | 烈焰金弓 | [bow_blazegold](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L593) | 有 | 有 |
| 弓 | 苍穹晶弓 | [bow_celestigem](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L594) | 有 | 有 |
| 弓 | 蚀空合金弓 | [bow_eclipsealloy](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L595) | 有 | 有 |
| 弓 | 核源铁弓 | [bow_ferricore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L592) | 有 | 有 |
| 手杖 | 烈焰推进手杖 | [blazejet_wand](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L582) | 有 | 有 |
| 手杖 | 蚀空门径手杖 | [eclipsegate_wand](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L584) | 有 | 有 |
| 手杖 | 多态化形手杖 | [polymorphic_wand](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L596) | 有 | 有 |
| 手杖 | 高级多态化形手杖 | [polymorphic_wand_v2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L597) | 有 | 有 |
| 手杖 | 虚空瞬移手杖 | [voidshift_wand](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L583) | 有 | 有 |
| 时间 | 悖论机器 | [paradoxmachine](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L424) | 有 | 有 |
| 时间 | 时间水晶 | [time_crystal](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L575) | 有 | 有 |
| 时间 | 时间水晶块 | [time_crystal_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L466) | 有 | 有 |
| 时间 | 时间水晶母岩 | [time_crystal_budding_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L469) | 有 | 有 |
| 时间 | 时间水晶簇 | [time_crystal_cluster](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L472) | 有 | 有 |
| 时间 | 大型时间晶芽 | [time_crystal_cluster_large](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L490) | 有 | 有 |
| 时间 | 中型时间晶芽 | [time_crystal_cluster_medium](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L486) | 有 | 有 |
| 时间 | 小型时间晶芽 | [time_crystal_cluster_small](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L482) | 有 | 有 |
| 时间 | 时间手杖 | [time_wand](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L585) | 有 | 有 |
| 流体 | 多态流体 | [polymorphic_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L227) | 有 | 有 |
| 流体 | 传送流体 | [portal_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L242) | 有 | 有 |
| 流体 | 烈焰燃液 | [refined_t2_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L302) | 有 | 有 |
| 流体 | 虚炎燃液 | [refined_t3_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L332) | 有 | 有 |
| 流体 | 蚀空燃液 | [refined_t4_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L362) | 有 | 有 |
| 流体 | 时间流体 | [time_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L257) | 有 | 有 |
| 流体 | 未精炼的烈焰燃液 | [unrefined_t2_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L287) | 有 | 有 |
| 流体 | 未精炼的虚炎燃液 | [unrefined_t3_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L317) | 有 | 有 |
| 流体 | 未精炼的蚀空燃液 | [unrefined_t4_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L347) | 有 | 有 |
| 流体 | 不稳定的传送流体 | [unstable_portal_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L272) | 有 | 有 |
| 流体 | 经验流体 | [xp_fluid_block](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L377) | 有 | 有 |
| 流体桶 | 多态流体桶 | [polymorphic_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L231) | 有 | 有 |
| 流体桶 | 传送流体桶 | [portal_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L246) | 有 | 有 |
| 流体桶 | 烈焰燃液桶 | [refined_t2_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L306) | 有 | 有 |
| 流体桶 | 虚炎燃液桶 | [refined_t3_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L336) | 有 | 有 |
| 流体桶 | 蚀空燃液桶 | [refined_t4_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L366) | 有 | 有 |
| 流体桶 | 时间流体桶 | [time_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L261) | 有 | 有 |
| 流体桶 | 未精炼的烈焰燃液桶 | [unrefined_t2_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L291) | 有 | 有 |
| 流体桶 | 未精炼的虚炎燃液桶 | [unrefined_t3_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L321) | 有 | 有 |
| 流体桶 | 未精炼的蚀空燃液桶 | [unrefined_t4_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L351) | 有 | 有 |
| 流体桶 | 不稳定的传送流体桶 | [unstable_portal_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L276) | 有 | 有 |
| 流体桶 | 经验流体桶 | [xp_fluid_bucket](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L381) | 有 | 有 |
| 渲染 | 凝胶进度图案 | [goopatternblock](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L204) | 有 | 有 |
| 燃料 | 木炭块 | [charcoal](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L524) | 有 | 有 |
| 燃料 | 原初煤炭 | [coal_t1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L569) | 有 | 有 |
| 燃料 | 烈焰烬质 | [coal_t2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L570) | 有 | 有 |
| 燃料 | 虚炎煤炭 | [coal_t3](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L571) | 有 | 有 |
| 燃料 | 蚀空烬质 | [coal_t4](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L572) | 有 | 有 |
| 燃料 | 原初煤炭块 | [coalblock_t1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L516) | 有 | 有 |
| 燃料 | 烈焰烬质块 | [coalblock_t2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L518) | 有 | 有 |
| 燃料 | 虚炎煤炭块 | [coalblock_t3](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L520) | 有 | 有 |
| 燃料 | 蚀空烬质块 | [coalblock_t4](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L522) | 有 | 有 |
| 物流 | 经验存储器 | [experienceholder](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L428) | 有 | 有 |
| 物流 | 物品栏存储器 | [inventory_holder](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L426) | 有 | 有 |
| 物流 | 物品拾取器 | [itemcollector](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L387) | 有 | 有 |
| 物流 | 玩家访问器 | [playeraccessor](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L414) | 有 | 有 |
| 粗材料 | 粗烈焰金 | [raw_blazegold](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L561) | 有 | 有 |
| 粗材料 | 粗蚀空合金 | [raw_eclipsealloy](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L562) | 有 | 有 |
| 粗材料 | 粗核源铁 | [raw_ferricore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L560) | 有 | 有 |
| 耕地 | 原初浆壤 | [goosoil_tier1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L208) | 有 | 有 |
| 耕地 | 烈焰蕾壤 | [goosoil_tier2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L210) | 有 | 有 |
| 耕地 | 虚空辉壤 | [goosoil_tier3](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L212) | 有 | 有 |
| 耕地 | 暗影脉壤 | [goosoil_tier4](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L214) | 有 | 有 |
| 能源 | 能量传输器 | [energytransmitter](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L438) | 有 | 有 |
| 能源 | 初级燃液发电器 | [generatorfluidt1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L435) | 有 | 有 |
| 能源 | 初级煤炭发电器 | [generatort1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L434) | 有 | 有 |
| 能源 | 便携发电器 | [pocket_generator](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L579) | 有 | 有 |
| 自动化 | 初级方块破坏器 | [blockbreakert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L390) | 有 | 有 |
| 自动化 | 高级方块破坏器 | [blockbreakert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L392) | 有 | 有 |
| 自动化 | 初级方块放置器 | [blockplacert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L394) | 有 | 有 |
| 自动化 | 高级方块放置器 | [blockplacert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L396) | 有 | 有 |
| 自动化 | 初级替换器 | [blockswappert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L410) | 有 | 有 |
| 自动化 | 高级替换器 | [blockswappert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L412) | 有 | 有 |
| 自动化 | 初级点击器 | [clickert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L398) | 有 | 有 |
| 自动化 | 高级点击器 | [clickert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L400) | 有 | 有 |
| 自动化 | 初级投物器 | [droppert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L406) | 有 | 有 |
| 自动化 | 高级投物器 | [droppert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L408) | 有 | 有 |
| 自动化 | 初级流体收集器 | [fluidcollectort1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L420) | 有 | 有 |
| 自动化 | 高级流体收集器 | [fluidcollectort2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L422) | 有 | 有 |
| 自动化 | 初级流体放置器 | [fluidplacert1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L416) | 有 | 有 |
| 自动化 | 高级流体放置器 | [fluidplacert2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L418) | 有 | 有 |
| 自动化 | 初级传感器 | [sensort1](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L402) | 有 | 有 |
| 自动化 | 高级传感器 | [sensort2](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L404) | 有 | 有 |
| 资源 | 烈焰金锭 | [blazegold_ingot](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L566) | 有 | 有 |
| 资源 | 苍穹晶 | [celestigem](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L567) | 有 | 有 |
| 资源 | 蚀空合金锭 | [eclipsealloy_ingot](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L568) | 有 | 有 |
| 资源 | 核源铁锭 | [ferricore_ingot](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L565) | 有 | 有 |
| 转化矿簇 | 粗烈焰金矿簇 | [raw_blazegold_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L452) | 有 | 有 |
| 转化矿簇 | 粗苍穹晶矿簇 | [raw_celestigem_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L454) | 有 | 有 |
| 转化矿簇 | 粗原初煤炭 | [raw_coal_t1_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L458) | 有 | 有 |
| 转化矿簇 | 粗烈焰烬质 | [raw_coal_t2_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L460) | 有 | 有 |
| 转化矿簇 | 粗虚炎煤炭 | [raw_coal_t3_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L462) | 有 | 有 |
| 转化矿簇 | 粗蚀空烬质 | [raw_coal_t4_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L464) | 有 | 有 |
| 转化矿簇 | 粗蚀空合金矿簇 | [raw_eclipsealloy_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L456) | 有 | 有 |
| 转化矿簇 | 粗核源铁矿簇 | [raw_ferricore_ore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L450) | 有 | 有 |
| 辅助物品 | 生物捕捉器 | [creaturecatcher](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L586) | 有 | 有 |
| 辅助物品 | 核源铁扳手 | [ferricore_wrench](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L580) | 有 | 有 |
| 辅助物品 | 机器设置复制器 | [machinesettingscopier](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L587) | 有 | 有 |
| 辅助物品 | 死亡召回图腾 | [totem_of_death_recall](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L581) | 有 | 有 |
| 锻造模板 | 模板：烈焰金 | [template_blazegold](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L646) | 有 | 有 |
| 锻造模板 | 模板：苍穹晶 | [template_celestigem](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L647) | 有 | 有 |
| 锻造模板 | 模板：蚀空合金 | [template_eclipsealloy](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L648) | 有 | 有 |
| 锻造模板 | 模板：核源铁 | [template_ferricore](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L645) | 有 | 有 |
| 防具 | 烈焰金靴子 | [blazegold_boots](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L632) | 有 | 有 |
| 防具 | 烈焰金胸甲 | [blazegold_chestplate](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L630) | 有 | 有 |
| 防具 | 烈焰金头盔 | [blazegold_helmet](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L629) | 有 | 有 |
| 防具 | 烈焰金护腿 | [blazegold_leggings](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L631) | 有 | 有 |
| 防具 | 苍穹晶靴子 | [celestigem_boots](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L637) | 有 | 有 |
| 防具 | 苍穹晶胸甲 | [celestigem_chestplate](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L635) | 有 | 有 |
| 防具 | 苍穹晶头盔 | [celestigem_helmet](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L634) | 有 | 有 |
| 防具 | 苍穹晶护腿 | [celestigem_leggings](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L636) | 有 | 有 |
| 防具 | 蚀空合金靴子 | [eclipsealloy_boots](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L642) | 有 | 有 |
| 防具 | 蚀空合金胸甲 | [eclipsealloy_chestplate](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L640) | 有 | 有 |
| 防具 | 蚀空合金头盔 | [eclipsealloy_helmet](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L639) | 有 | 有 |
| 防具 | 蚀空合金护腿 | [eclipsealloy_leggings](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L641) | 有 | 有 |
| 防具 | 核源铁靴子 | [ferricore_boots](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L627) | 有 | 有 |
| 防具 | 核源铁胸甲 | [ferricore_chestplate](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L625) | 有 | 有 |
| 防具 | 核源铁头盔 | [ferricore_helmet](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L624) | 有 | 有 |
| 防具 | 核源铁护腿 | [ferricore_leggings](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java#L626) | 有 | 有 |

## 五个移植版新增 ID

goo_feed 用元数据区分四阶饲料。guide_book 用于 GuideNH。membrane、amethyst_seed、titanium_billet 是旧版材料或进度适配，注册存在不代表默认配方全部启用。

## 配方对照

对照 [导入规则](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/tools/import_jdt.py#L69) 与 [打包数据](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/resources/assets/justdirethings/recipes.json)。统一 type 命名空间、补文件名、去除 group 和 category 后，392 条数据逐条相等。应用到 1.7.10 时仍会发生材料、工艺和配方类型替换。

| 原版类别 | 条数 |
|---|---:|
| ability | 151 |
| smithing_transform | 31 |
| crafting_shaped | 142 |
| crafting_shapeless | 39 |
| paxel | 2 |
| fluiddrop | 6 |
| goospread | 15 |
| blasting | 3 |
| smelting | 3 |

此外还有一份手写的 [Patchouli 书配方](https://github.com/Direwolf20-MC/JustDireThings/blob/596d7800b2f05662cbb7b8d199555ea1d79c03e5/src/main/resources/data/justdirethings/recipe/my_book_recipe_shapeless.json)，由移植版 [Crafting.java](https://github.com/Yiaex/JustDireThings-GTNH/blob/8adb38409e09bf570d3e452e22ac0604275ec727/src/main/java/dev/jdtgtnh/recipe/Crafting.java) 注册 GuideNH 书配方。原版文件总数为 393。
