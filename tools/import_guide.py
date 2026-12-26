"""Convert JDT's bilingual Patchouli navigation to the GuideNH format shipped in GTNH.

The current edition describes the port. Equipment links come from the exact installation
pairs, and recipe links open the live NEI database, including GTNH substitutions.
"""
from collections import defaultdict
import json
from pathlib import Path
import re

from guide_layout import Book, group_links

PREFIX = "justdirethings:"
SPEED = (1, 2, 5, 10)
SECONDS = (120, 60, 48, 24)
BURN = (4800, 14400, 43200, 129600)
STAGE_DATA = (
    (("steel", "sugar or rotten flesh", "iron", "Ferricore"),
     ("aluminium", "nether wart or blaze powder", "gold", "Blazegold"),
     ("stainless steel", "chorus fruit or ender pearls", "diamond", "Celestigem"),
     ("titanium", "soul sand or eyes of ender", "titanium", "Eclipse Alloy")),
    (("钢", "糖或腐肉", "铁", "核源铁"),
     ("铝", "下界疣或烈焰粉", "金", "烈焰金"),
     ("不锈钢", "紫颂果或末影珍珠", "钻石", "苍穹晶"),
     ("钛", "灵魂沙或末影之眼", "钛", "蚀空合金")),
)

ARMOR_KEYS = ('Shift + <KeyBind id="jdt.key.settings" />', '<KeyBind id="jdt.key.armor" />')
ACTIVATE = (
    'Wear the helmet and open settings with %s. Click the ability and press Use. Right-click its icon to bind it to %s.' % ARMOR_KEYS,
    '戴上头盔，按 %s 打开设置，左击图标后点「使用」。也可以右击图标绑定，再按 %s 施放。' % ARMOR_KEYS,
)
HELMET = {
    "mindfog": (
        ["## Passive", "Wear the helmet and leave Mind Fog enabled. A mob with a 40-block follow range can detect you within 20, 13.3, 10 or 8 blocks at LV, MV, HV or EV.",
         "Approach a zombie, then retreat beyond that distance. It should lose you. Nearby enemies can still attack. Powered helmets need at least 50 RF."],
        ["## 被动能力", "戴好头盔并开启脑雾。假设怪物原本能在 40 格内发现你，换上 LV、MV、HV、EV 头盔后，距离分别缩到 20、约 13、10、8 格。",
         "走近一只僵尸，再退到缩短后的距离之外，它会丢失目标。贴身时仍会挨打。电力头盔至少要有 50 RF。"]),
    "stupefy": (
        ["## Active", ACTIVATE[0], "Aim directly at one mob within 32 blocks. It forgets you for five seconds. Walls block the effect. A miss costs nothing."],
        ["## 主动能力", ACTIVATE[1], "准星瞄准 32 格内的一个生物，命中后它会在 5 秒内忘记你。隔墙无效，未命中不消耗能量。"]),
    "noai": (
        ["## Active · permanent", ACTIVATE[0], "Stand within five blocks of the mobs. Each costs 100,000 RF, nearest first. A full helmet can stop five. Cooldown is 120 seconds.",
         "Affected mobs stay disabled across saves. They can still fall and take damage. Named hostiles are affected. Bosses, villagers, named passive mobs, pets and passengers are protected."],
        ["## 主动能力 · 永久生效", ACTIVATE[1], "走到目标五格内，按距离从近到远生效。每只消耗 100,000 RF，满电最多五只，冷却 120 秒。",
         "读档后仍生效，生物能下落和受伤。命名的敌怪也会中招。首领、村民、命名的友好生物、宠物和骑乘中的生物受保护。"]),
}

# Controls, pricing, scope and unlocks specific to 1.7.10.
TEXT = {
    "soil": (
        "Till dirt, grass or farmland with an enabled JDT hoe. Water within four blocks speeds up crops and CropsNH sticks. Place sticks first, then plant. CropsNH growth conditions still apply.\n\nLV needs manual harvesting. MV, HV and EV check every 4, 2 and 1 ticks. Mature field crops reserve one seed for replanting. Sticks keep their plant and stats. Breeding sticks, weeds and sick plants are left alone. All produce drops on the ground.",
        "开启 JDT 锄头，右击泥土、草方块或耕地。四格内放水可催生普通作物和 CropsNH 作物。用作物架时先放架再播种，仍需满足作物自身的生长条件。\n\nLV 手动收获。MV、HV、EV 分别每 4、2、1 刻检查成熟度。普通作物留一粒种子补种，架上作物保留原植株和属性。杂交架、杂草和病株不动。收成直接掉在田里。"),
    "bow": (
        "Sneak and right-click to open the settings. Fit potion canisters into the slots on the right. With Potion Arrow active, a shot uses 25 mB. Splash adds 25 mB and Lingering adds 50 mB.",
        "潜行右击打开设置，将药水罐放在右侧槽位。启用药箭后每箭消耗 25 mB，喷溅追加 25 mB，滞留再追加 50 mB。"),
    "mach_clickert2": (
        "Supply RF, choose a target type and set the area. For several goo blocks, choose right-click block mode. Use the filter row to restrict the targets and keep a matching feed in the center slot.",
        "接通 RF，选择目标类型并调整范围。为多块凝胶补料时，选择右击方块，把饲料放在中间槽位，用过滤栏限制目标。"),
    "swap": (
        "Sneak and use a Ferricore wrench on each of two swappers of the same tier. Use matching X, Y and Z lengths. Trigger one side with a redstone pulse. Both areas must be loaded and editable. Simple blocks and time crystals can move across dimensions. Mob exchange is limited to the same dimension. Inventories and network machines are protected.",
        "用核源铁扳手潜行右击两台同级替换器配对。两端设置相同的 X、Y、Z 尺寸，在一侧给红石脉冲。两端必须已加载且允许修改。普通方块和时间水晶可跨维交换，生物只在同维交换。带库存的方块和网络机器受到保护。"),
    "mach_player_accessor": (
        "Only the owner can configure the six faces. Each starts locked. Choose hotbar, backpack, all 36 slots, insert only or armor. The top left button resets all faces. The top right restricts access to the same dimension. Access stops on death or logout. The offhand stays private. Check adjacent pipes before enabling.",
        "只有物主能配置。六面初始关闭，逐面选择快捷栏、背包、全部 36 格、仅放入或盔甲。左上按钮重置六面，右上按钮切换同维度限制。物主死亡或离线时暂停，副手不开放。授权前先检查相邻管道。"),
    "mach_inventoryholder": (
        "Use the swap button to exchange the hotbar or the full inventory, including the four armor slots. The Backhand slot stays with you.",
        "用交换按钮切换快捷栏，或一次交换全部 36 格与四件盔甲。Backhand 副手槽保持原样。"),
    "mach_experienceholder": (
        "20 mB stores one XP point. Transfer 100 or all points manually. O controls orbs and P controls particles independently. Enable level adjustment and set a target. Only the owner is affected by default. Ask nearby survival players before enabling public mode.",
        "20 mB 兑换 1 点经验。按钮可存取 100 点或全部。O 单独控制经验球，P 控制粒子。开启调级后用数字设置目标等级，默认只调整物主。切换到所有人会影响范围内其他生存玩家，请先取得同意。"),
    "mach_generatort1": (
        "Place furnace fuel in the upper slot. Each tick of burn time yields 15 RF. Ordinary fuel delivers 60 RF/t. Special coal delivers 120, 240, 480 or 960 RF/t by tier. Use the lower slot for rechargeable items.",
        "上方放熔炉燃料，每刻燃烧时间提供 15 RF。普通燃料每刻产出 60 RF，四阶特化煤分别为 120、240、480、960 RF/t。下方可放充电物品。"),
    "mach_generatorfluidt1": (
        "Supply refined liquid fuel by pipe or container. The generator converts 1 mB per active tick if the output fits. Charge RF items or connect an adjacent energy receiver.",
        "用管道或容器加入精炼燃液。储能空间充足时每刻消耗 1 mB。可给物品充电，也可向相邻设备供能。"),
    "paradox": (
        "Capture an area, then start restoration from the original machine. By default, each successful restoration uses 250,000 RF and 50 mB of time fluid. A target must still be empty and inside the current area. Only vanilla coal, iron, gold, diamond, emerald, lapis, redstone and quartz ores and selected unnamed mobs are eligible. GT ores, clusters, storage blocks and machines are excluded. Restart restoration if loading an older snapshot removed ineligible entries.\n\nAt 100% instability the machine pauses for 1,200 ticks to cool down.",
        "先保存范围内的快照，再由原位置的机器启动恢复。默认每次成功恢复消耗 250000 RF 和 50 mB 时间流体。目标必须仍为空位，且在当前范围内。仅恢复原版煤、铁、金、钻石、绿宝石、青金石、红石和下界石英矿石，以及部分未命名的常见生物。GT 矿石、矿簇、储存块和机器不参与恢复。升级后旧快照会过滤不支持的记录，若在恢复中发生过滤，请重新启动恢复。\n\n不稳定度达到 100% 时机器停机冷却 1200 刻。"),
    "item_portal_gun": (
        "Right-click to fire the two ends in turn. Each shot costs 1,000 RF. Sneak and right-click to close both endpoints.",
        "右击交替放置两端，每次发射消耗 1000 RF。潜行右击同时关闭两端。"),
    "item_portal_gun_v2": (
        "Use the equipment settings key to save your current position in one of 12 slots. Select it, then right-click a surface to open the gate. Each shot costs 5,000 RF plus 1 mB of portal fluid per four blocks, up to 100 mB. A dimension change costs 100 mB. Sneak and right-click for the previous position.",
        "用装备设置键打开收藏页，共 12 个位置。保存当前位置并选中，再右击方块表面开门。每次发射消耗 5000 RF，同维每四格消耗 1 mB 传送流体，上限 100 mB。跨维消耗 100 mB。潜行右击可返回上一位置。"),
    "item_ferricore_wrench": (
        "Right-click a machine to rotate it. Sneak and click two matching swappers to link them.",
        "右击机器可旋转。潜行依次点击两台同级替换器即可建立配对。"),
    "item_machine_settings_copier": (
        "Sneak and right-click to copy settings. Right-click a machine of the same type to apply them. Ownership, contents and energy are never copied. Player accessor settings cannot be pasted.",
        "潜行右击复制设置，右击同种机器粘贴。物主、库存和电量保持原样。玩家访问器禁止粘贴。"),
}

TEXT.update({
    "sensor": (
        "Select blocks, air, item entities, players, hostile mobs, friendly mobs, fluids, children or adults. Compare the count against 0–999 using at least, above, below or equal. A match gives 15, otherwise 0. S+ also powers adjacent blocks. Filter liquids by source or flowing state.",
        "按目标切换方块、空气、掉落物、玩家、敌对、友好、流体、幼体或成年。左上选择达到、大于、小于或等于，阈值为 0～999。按掉落物实体计数。满足时输出 15，否则为 0。S+ 同时输出强信号。流体可选全部、源或流动。"),
    "breaker": (
        "Supply the right tool for the target. The breaker uses a simulated player and respects harvest level and protection checks. Tools take wear or use RF. The GTNH 2.9.2 tool blacklist disables vanilla iron pickaxes. Use a Tinkers' steel pickaxe or a Ferricore pickaxe. Waila explains a stalled break.",
        "放入适合目标的工具。破坏器使用模拟玩家，检查采掘等级与权限。工具消耗耐久或 RF。GTNH 2.9.2 的工具黑名单禁用了原版铁镐。可用匠魂钢镐或核源铁镐，停工时查看 Waila 提示。"),
    "placer": (
        "Insert the blocks to place. Point the working face at the target and provide a supporting surface. Use sneak mode for interactive blocks.",
        "放入待放置的方块，对准目标位置并提供支撑面。对可交互的方块可开启模拟潜行。"),
    "dropper": (
        "Set the amount and choose whether to drop or throw the stack. Rotate the machine to change the direction.",
        "设置每次的物品数量，在投放和抛出模式中选择。旋转机器可以改变方向。"),
    "fluidplacer": (
        "Fill the internal tank and face an empty space. Each action places a 1,000 mB source block.",
        "向储罐注入流体，工作面朝向空位。每次用 1000 mB 放置一个源方块。"),
    "fluidcollector": (
        "Aim at a source block and keep at least 1,000 mB free in the tank. Flowing liquid is skipped.",
        "工作面对准流体源，为储罐留出至少 1000 mB 空间。机器会跳过流动中的液体。"),
    "mach_energytransmitter": (
        "Connect an RF source and adjust the area. The transmitter charges nearby machines and equipment. Use the player button to restrict wireless charging to the owner.",
        "接入 RF 电源后调节范围，给附近的机器和装备充电。玩家按钮可以将无线充电限制为仅物主。"),
    "mach_itemcollector": (
        "Sneak-place the collector on the chest face where you want it. Its base points at the container. Use the output button to change this direction. Start with a 7 × 7 × 7 area, Ignore redstone and instant pickup. Add wheat to the allow list to collect wheat and leave seeds. Excess items remain on the ground.",
        "潜行右击箱子顶部或侧面放置拾取器，底座贴着箱子。旧机器可用输出方向按钮指定容器。先用 7 × 7 × 7、忽略红石、立即拾取，打开线框确认覆盖田地。白名单放小麦就只收小麦，种子留在地上。箱满时剩余物品也会留在地上。"),
    "item_pocket_generator": (
        "Right-click to insert fuel. Sneak and right-click to pause or resume charging. Carry it to charge RF equipment and compatible Baubles. Internal capacity is 1,000,000 RF.",
        "右击打开燃料槽，潜行右击暂停或恢复。随身携带就能给 RF 装备和兼容的饰品充电。储能上限为 1000000 RF。"),
    "item_fuel_canister": (
        "Right-click and insert furnace fuel. The canister stores burn time, up to 10,000,000 ticks. Fuel cannot be removed in its original form. Mixing special fuels changes the weighted average burn speed.",
        "右击放入熔炉燃料，上限为 10000000 刻燃烧时间。燃料放入以后无法原样取出。混合特化煤时按各自燃烧时间计算平均倍率。"),
    "item_potion_canister": (
        "Right-click and insert potions of the same type, up to four bottles at 250 mB each. Insert an empty bottle to withdraw a dose. Equip the canister in a bow with Potion Arrow.",
        "右击后放入同一种药水，每瓶 250 mB，最多四瓶。放入空瓶可取出一剂。将罐子装进带有药箭升级的弓即可使用。"),
    "item_fluid_canister": (
        "Collect 1,000 mB from a source at a time. Store up to 8,000 mB of one liquid. Sneak and right-click in the air to cycle automatic filling. Choose Off, JDT items or all compatible containers. Each receives up to 100 mB per tick.",
        "右击液源，每次收集 1000 mB。可储存同种液体 8000 mB。潜行右击可倒出液源或与储罐交换流体。对空潜行右击切换自动装填，可关闭、仅限 JDT 或对全部兼容容器生效。每个容器每刻最多补入 100 mB。"),
    "res_portal_fluid": (
        "In the End, drop one portal fluid catalyst into a polymorphic fluid source. Stabilize the resulting unstable fluid with HV or EV goo before taking it out of the End.",
        "在末地把一个传送流体催化剂投入多态流体源。用 HV 或 EV 凝胶将不稳定传送流体稳定下来，再带离末地。"),
})
HINTS = {"blazejet_wand": "blazejet", "voidshift_wand": "voidshift", "eclipsegate_wand": "eclipsegate",
         "creature_catcher": "catch", "polymorphic_wand": "poly", "polymorphic_wand_v2": "poly2",
         "totem_of_death_recall": "recall"}
MACHINES = {"blockswapper": "swap", "blockbreaker": "breaker", "blockplacer": "placer",
            "sensor": "sensor", "dropper": "dropper", "fluidplacer": "fluidplacer",
            "fluidcollector": "fluidcollector"}
ALIAS = {"mach_paradox": "paradox", "misc_paradox": "paradox"}
for kind, text in MACHINES.items():
    for i in (1, 2):
        ALIAS[f"mach_{kind}t{i}"] = text


def read(f):
    return json.loads(f.read_text("utf-8-sig"))


def icon(entry):
    return entry["icon"].split("[")[0]


def page_link(target, name):
    return f"[{name}]({target}.md)"


def patchouli(text):
    def link(match):
        target, label = match.groups()
        target = target.replace("gooblock_tier", "goo_tier").replace("tool_eclipse_alloy_", "tool_eclipsealloy_")
        return page_link(target, label)
    text = re.sub(r"\$\(l:justdirethings:([a-z0-9_]+)\)(.*?)\$\(/l\)", link, text)
    text = text.replace("$(br2)", "\n\n").replace("$(br)", "\n\n").replace("$(li)", "\n\n- ")
    return re.sub(r"\$\([^)]*\)", "", text).replace("FE", "RF").replace("；", "。").replace(";", ".")


def emit(directory, stem, title, item, position, parent, body, index=None):
    quote = lambda s: json.dumps(s, ensure_ascii=False)
    head = ["---", "navigation:", "  title: " + quote(title), "  icon: " + quote(item),
            f"  position: {position}"]
    if parent:
        head.append("  parent: " + parent + ".md")
    if index:
        head.append("item_id: " + quote(index))
    head.extend(["---", "", "# " + title, ""])
    text = "\n".join(head) + "\n" + "\n\n".join(body) + "\n"
    assert "$(" not in text and "#time_wand." not in text and "justdirethings:None" not in text, stem
    (directory / (stem + ".md")).write_text(text, "utf-8", newline="\n")


def build_book(source, dest):
    recipes = read(dest / "recipes.json")
    allowed, upgrades = defaultdict(list), defaultdict(list)
    for row in recipes:
        if row["type"] == "ability":
            allowed[row["addition"]].append(row["base"])
            upgrades[row["base"]].append(row["addition"])
    assert sum(map(len, allowed.values())) == 151
    for locale, lang in enumerate(("en_US", "zh_CN")):
        en = not locale
        path = source / "patchouli_books/justdirethingsbook" / lang.lower()
        target = dest / "guidenh" / ("_" + lang.lower())
        target.mkdir(exist_ok=True, parents=True)
        strings = dict(t.split("=", 1) for t in (dest / f"lang/{lang}.lang").read_text("utf-8").splitlines() if "=" in t)
        entries = {f.stem: read(f) for f in sorted(path.glob("entries/*.json"))}
        categories = {f.stem: read(f) for f in sorted(path.glob("categories/*.json"))}
        assert len(entries) == 156 and len(categories) == 8
        # This upgrade is installed by the original recipes but lacks a Patchouli entry.
        entries["upgrade_waterbreathing"] = dict(name=strings["justdirethings.ability.waterbreathing"],
            category=PREFIX + "upgrades", icon=PREFIX + "upgrade_waterbreathing", sortnum=99, pages=[])
        entries["goo_soil"] = dict(name="Goo soil" if en else "凝胶土壤", category=PREFIX + "goo",
            icon=PREFIX + "goosoil_tier1", sortnum=10, pages=[])
        ALIAS["goo_soil"] = "soil"
        categories["misc"]["name"] = "Help and extras" if en else "常见问题与杂项"
        categories["misc"]["icon"] = PREFIX + "guide_book"
        entries["misc_paradox"]["icon"] = entries["mach_paradox"]["icon"]
        by_item = {icon(e): key for key, e in entries.items()
                   if not key.endswith(("_basics", "_controls")) and key != "misc_paradox"}
        book = Book(en, entries, categories, STAGE_DATA[locale], SECONDS, SPEED)
        def links(items):
            return group_links([book.jump(by_item[i]) for i in sorted(items)], 2 if en else 3)
        def quick(stem):
            return book.jump(stem)
        emit(target, "index", "Just Dire Things · GTNH", PREFIX + "gooblock_tier1", 85, None,
             book.home(), PREFIX + "guide_book")
        for key, category in categories.items():
            items = sorted((int(e.get("sortnum", 0)), k) for k, e in entries.items() if e["category"] == PREFIX + key)
            emit(target, key, category["name"], icon(category), category["sortnum"], "index",
                 book.category(key, [k for _, k in items]))
        for key, e in entries.items():
            item = icon(e)
            parent = e["category"].split(":")[-1]
            index = item if by_item.get(item) == key else None
            body = []
            alias = ALIAS.get(key, key)
            if alias in TEXT:
                body.append(TEXT[alias][locale])
            elif key.startswith("goo_tier") or key in ("goo_basics", "mach_clickert1", "item_time_wand",
                                                        "upgrade_basics", "armor_basics", "tool_basics",
                                                        "mach_basics", "mach_simple_controls", "mach_advanced_controls",
                                                        "res_time_crystal", "res_time_fluid"):
                pass  # Book.detail builds the complete walkthrough.
            elif parent in ("armor", "tools"):
                tier = next(i for i, m in enumerate(("ferricore", "blazegold", "celestigem", "eclipsealloy")) if m in item)
                if tier >= 2:
                    amount = (10000, 500000)[tier - 2]
                    body.append((f"Capacity of {amount:,} RF. Charge it before use." if en else f"储能上限为 {amount:,} RF。首次使用前请先充电。")
                                + " " + quick("mach_energytransmitter"))
                elif tier == 1:
                    body.append("Drop it into a lava source for four seconds to repair it. The source turns to obsidian." if en
                                else "扔入熔岩源，等待 4 秒即可修复。熔岩会变成黑曜石。")
                else:
                    body.append("Repair with Ferricore on an anvil." if en else "在铁砧上用核源铁修复。")
                if key.endswith("_bow"):
                    body.append(TEXT["bow"][locale])
                if key.endswith("_hoe"):
                    body.append(quick("goo_soil") + '  ·  ' + quick("mach_itemcollector"))
                    body.append(TEXT["soil"][locale])
                if upgrades[item]:
                    body.extend(["## " + ("Compatible upgrades" if en else "可用升级"), links(upgrades[item])])
                body.append(quick("upgrade_basics"))
            elif parent == "upgrades":
                ability = key[len("upgrade_"):]
                description = strings.get("justdirethings." + ability + ".detailtext")
                if ability in HELMET:
                    body.extend(HELMET[ability][locale])
                elif description:
                    body.append(description)
                else:
                    body.append(patchouli(e["pages"][0]["text"]))
                if ability in ("instabreak", "hammer", "oreminer"):
                    body.append("Tool level, block permissions and harvest rules still apply." if en
                                else "仍需满足采掘等级、方块权限和采收条件。")
                if ability == "hammer":
                    body += [("On a hoe, right-click to till the selected square. Blocked and protected cells are skipped."
                              if en else "装在锄头上可以右击开垦方形田地。上方有障碍或无权限的格子会被跳过。"), quick("goo_soil")]
                if ability in ("orescanner", "orexray", "lawnmower"):
                    body.append("Right-click the ability icon in settings to pick the default action for right-clicking air."
                        if en else "复合工具有多种主动能力时，在设置里右击图标绑定，对空右击优先使用绑定的能力。")
                body.extend(["## " + ("Compatible gear" if en else "可安装装备"), links(allowed[item]), quick("upgrade_basics")])
            elif key[5:] in HINTS and parent == "items":
                body.append(strings["jdt.item." + HINTS[key[5:]] + "_hint"])
            elif key == "res_eclipsealloy_raw":
                body.append("Convert one nine-ingot titanium storage block with EV goo. Mine the cluster for 3–4 raw pieces and smelt them." if en
                            else "用 EV 凝胶转化九锭钛储存块。开采矿簇得到 3～4 份粗蚀空合金，再用熔炉或高炉烧炼。")
            elif key.startswith("res_refined_fuel_t"):
                i = int(key[-1])
                catalyst = quick("res_coal_t" + str(i))
                liquid = quick("res_polymorphic_fluid" if i == 2 else "res_refined_fuel_t" + str(i-1))
                goo = quick("goo_tier" + str(i))
                body.append((f"Drop one {catalyst} into a source of {liquid}. Refine it next to {goo}.")
                            if en else f"把一份{catalyst}投入{liquid}源，再用{goo}精炼。")
                body.append(quick("mach_generatorfluidt1"))
            else:
                assert parent == "resources", key
                body.extend(patchouli(p["text"]) for p in e["pages"] if p.get("text"))
                if key.startswith("res_coal_t"):
                    burn = BURN[int(key[-1])-1]
                    body.append(f"Burn time of {burn:,} ticks." if en else f"燃烧时间为 {burn} 刻。")
            body = book.detail(key, item, parent, body, index)
            emit(target, key, e["name"], item, int(e.get("sortnum", 0)), parent, body, index)
        pages = list(target.glob("*.md"))
        assert len(pages) == 167
        for page in pages:
            for link in re.findall(r"\]\(([^)]+\.md)\)", page.read_text("utf-8")):
                assert (target / link).is_file(), (page, link)
        print("GuideNH", lang, len(pages), "pages")
