"""Convert JDT's bilingual Patchouli navigation to the GuideNH format shipped in GTNH.

The current edition describes the port. Equipment links come from the exact installation
pairs, and recipe links open the live NEI database, including GTNH substitutions.
"""
from collections import defaultdict
import json
from pathlib import Path
import re

PREFIX = "justdirethings:"
STAGES = ("LV", "MV", "HV", "EV")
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

# Controls, pricing, scope and unlocks specific to 1.7.10.
TEXT = {
    "index": (
        "Craft LV goo with two steel plates and a basic circuit. Mix another plate with four sugar to make four feeds. Place the goo, feed it once and put an iron block beside it. After 120 seconds, mine the cluster with a Tinkers' steel pickaxe and smelt the raw Ferricore.\n\n[All four stages](goo_basics.md) · [Automatic feeding](mach_clickert1.md) · [Equipment](upgrade_basics.md) · [Time crystals](res_time_crystal.md)\n\nPress R on an item in NEI for recipes or U for uses. This edition uses RF for energy. GT machines can supply RF through the pack's own power system.",
        "用两块钢板和一个 LV 电路做出原初浆凝胶。再拿一块钢板和四份糖合成四份饲料。放下凝胶，右击投喂一次，旁边放铁块。等 120 秒后用匠魂钢镐采收矿簇，熔炼粗核源铁。\n\n[四阶材料](goo_basics.md) · [自动投喂](mach_clickert1.md) · [装备设置](upgrade_basics.md) · [时间水晶](res_time_crystal.md)\n\n在 NEI 里悬停物品，按 R 看配方，按 U 看用途。设备与装备使用 RF，可接入整合包原有的 GT 供电线路。"),
    "goo_basics": (
        "Each face works independently. A higher tier also runs lower-tier recipes. Each finished conversion has a 10% chance to exhaust the goo by default. Jobs already running finish normally. Right-click dormant goo with matching feed. Active goo never spends another feed.",
        "六个面可以各自转化，高阶凝胶兼容低阶配方。每完成一次转化，默认有 10% 概率枯竭。已经开始的转化会继续完成。用同级饲料右击枯竭凝胶即可恢复。活跃时重复投喂不会扣料。"),
    "equipment": (
        "Place gear on the left and the upgrade on the right in one crafting row. For a tier upgrade put the template, gear and addition in that order. Existing upgrades stay installed.\n\nUse the equipment settings key (K by default). Hold Shift to select armor. Click an ability to toggle it. Right-click to bind. The default activation keys are M for the held item and N for armor. Change conflicts in Controls.",
        "在合成栏同一行左放装备，右放升级组件。升阶时从左到右放模板、装备和材料，保留已装的升级。\n\n按装备设置键（默认 K），按住 Shift 再按可选盔甲。左击能力开关，右击绑定。默认用 M 激活手持能力，用 N 激活盔甲能力。若与其他模组冲突，可在控制设置里改键。"),
    "soil": (
        "Use an enabled hoe on dirt, grass or farmland with air above it. Keep water within four blocks. Each tier gives ordinary crops extra growth ticks. MV and above harvest and replant mature vanilla crops if a seed is available. HV and EV store drops in nine slots. Sneak and right-click with an empty hand to collect them.",
        "开启锄头功能，对上方为空气的泥土、草方块或耕地右击。四格内放水保持湿润。各阶土壤都会额外促生普通作物。MV 起，成熟且有种子时自动收获并补种。HV 和 EV 还会把收成存入九格库存，空手潜行右击取出。"),
    "bow": (
        "Sneak and right-click to open the settings. Fit potion canisters into the slots on the right. With Potion Arrow active, a shot uses 25 mB. Splash adds 25 mB and Lingering adds 50 mB.",
        "潜行右击打开设置，将药水罐放在右侧槽位。启用药箭后每箭消耗 25 mB，喷溅追加 25 mB，滞留再追加 50 mB。"),
    "mach_basics": (
        "Right-click a machine to configure it. Rotate its working face with a Ferricore wrench. Point a simple clicker at dormant goo, insert its tier of feed and leave it on right-click block mode. No power is required for this setup.",
        "右击机器打开设置，用核源铁扳手调整工作面。把初级点击器对准枯竭凝胶，放入对应阶段的饲料，选择右击方块。这个组合无需供电。"),
    "mach_simple_controls": (
        "The redstone button cycles ignore, high, low and pulse. Left-click the tick value to increase the interval and right-click to reduce it. Shift changes the interval by 20 ticks. The arrow selects a working face.",
        "红石按钮循环切换忽略、高电平、低电平、脉冲。左击间隔数字可增加间隔，右击可减少，按住 Shift 每次调整 20 刻。方向按钮切换工作面。"),
    "mach_advanced_controls": (
        "Set the radius on X, Y and Z, then move the center with offsets. Use the area button to preview the range. Click a filter slot with an item to set a sample without spending it. Right-click to clear. The list button switches between allow and deny.",
        "分别设置 X、Y、Z 半径，再用偏移量移动中心。点击范围按钮预览区域。拿起物品点击过滤格即可设置样品，不会消耗物品。右击清除。列表按钮切换允许和拒绝模式。"),
    "mach_clickert1": (
        "Face the goo and choose right-click block mode. Insert matching feed. The clicker uses one feed only when it succeeds in reviving dormant goo. An interval of 20 ticks checks once a second.",
        "正面对准凝胶，选择右击方块，放入同级饲料。只有成功激活时才会消耗一份。把间隔设为 20 刻，每秒就会检查一次。"),
    "mach_clickert2": (
        "Supply RF, choose a target type and set the area. For several goo blocks, choose right-click block mode. Use the filter row to restrict the targets and keep a matching feed in the center slot.",
        "接通 RF，选择目标类型并调整范围。为多块凝胶补料时，选择右击方块，把饲料放在中间槽位，用过滤栏限制目标。"),
    "swap": (
        "Sneak and use a Ferricore wrench on each of two swappers of the same tier. Set equal radii. Trigger one side with a redstone pulse. Both areas must be loaded and editable. Simple blocks and time crystals can move across dimensions. Mob exchange is limited to the same dimension. Inventories and network machines are protected.",
        "用核源铁扳手潜行右击两台同级替换器配对。两端设置相同半径，在一侧给红石脉冲。两端必须已加载且允许修改。普通方块和时间水晶可跨维交换，生物只在同维交换。带库存的方块和网络机器受到保护。"),
    "mach_player_accessor": (
        "Only the owner can configure access. Automation starts locked. Choose hotbar, backpack, all 36 main slots or insert only. Access stops while the owner is offline.",
        "仅物主能配置，默认关闭物流访问。可开放快捷栏、背包、全部 36 格，或只允许放入。物主离线时停止访问。"),
    "mach_inventoryholder": (
        "Use the swap button to exchange the hotbar or the full inventory, including the four armor slots. The Backhand slot stays with you.",
        "用交换按钮切换快捷栏，或一次交换全部 36 格与四件盔甲。Backhand 副手槽保持原样。"),
    "mach_experienceholder": (
        "Store XP in liquid form at 20 mB per point. Buttons move 100 XP at a time or transfer all available points. Choose orb collection or keep level mode.",
        "每点经验按 20 mB 存为液体。按钮可以一次转移 100 点或全部经验。可在收集经验球与保持等级之间切换。"),
    "mach_generatort1": (
        "Place furnace fuel in the upper slot. Each tick of burn time yields 15 RF. Ordinary fuel delivers 60 RF/t. Special coal delivers 120, 240, 480 or 960 RF/t by tier. Use the lower slot for rechargeable items.",
        "上方放熔炉燃料，每刻燃烧时间提供 15 RF。普通燃料每刻产出 60 RF，四阶特化煤分别为 120、240、480、960 RF/t。下方可放充电物品。"),
    "mach_generatorfluidt1": (
        "Supply refined liquid fuel by pipe or container. The generator converts 1 mB per active tick if the output fits. Charge RF items or connect an adjacent energy receiver.",
        "用管道或容器加入精炼燃液。储能空间充足时每刻消耗 1 mB。可给物品充电，也可向相邻设备供能。"),
    "paradox": (
        "Capture an area, then start restoration from the original machine. Each successful restoration uses 250,000 RF and 50 mB of time fluid. A target must still be empty and inside the current area. Only selected simple blocks and common mobs are eligible. Inventory contents, machine NBT and named creatures are excluded.\n\nAt 100% instability the machine pauses for 1,200 ticks to cool down.",
        "先保存范围内的快照，再由原位置的机器启动恢复。每次成功恢复消耗 250000 RF 和 50 mB 时间流体。目标必须仍为空位，且在当前范围内。只支持选定的普通方块和常见生物，排除库存、机器数据及命名生物。\n\n不稳定度达到 100% 时机器停机冷却 1200 刻。"),
    "item_time_wand": (
        "Charge the wand with RF and time fluid. Right-click to double speed from 2× to 256×. The initial duration is 30 seconds. The first step costs 200 RF and 1 mB. The next costs another 400 RF and 2 mB. Also works on goo, vanilla furnaces, crops and selected JDT machines.\n\nFor GT, aim at an active processing machine or controller. At 8× one normal paid tick grants up to seven extra ticks of work. GT handles output, power checks and recovery. A real power shortage still stops work. A single recipe uses less total EU. Acceleration expires even if the machine stops. Cables, hatches and external storage networks are excluded.",
        "充入 RF 和时间流体，右击逐次翻倍，从 2 倍到 256 倍。初始持续 30 秒。第一步消耗 200 RF 和 1 mB，下一步追加 400 RF 和 2 mB。也可用于凝胶、普通熔炉、作物和部分 JDT 机器。\n\n对准运行中的 GT 加工机器或控制器。8 倍时，成功运行一刻后最多增加 7 刻进度，仍由 GT 扣电、结算和处理故障。每份配方总耗电会下降。实际供电不足仍会停机，停机期间手杖倒计时继续。导线、仓室和外部存储网络不参与加速。"),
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
    "res_time_crystal": (
        "Use EV goo on budding amethyst. Let the new block absorb energy first in the Overworld, then in the Nether and finally in the End. Move it with [swappers](mach_blockswappert1.md). Mining destroys it, even with Silk Touch.\n\nWait for four stages of bud growth before harvesting the crystal. Each growth has a 5% chance to restart the dimension cycle. A time crystal block can also become a new budding block with EV goo.",
        "用 EV 凝胶转化紫水晶母岩。让时间水晶母岩依次在主世界、下界和末地吸收能量。等母岩变色后用[替换器](mach_blockswappert1.md)搬运，精准采集也无法完整挖下母岩。\n\n晶芽分四个生长阶段，完全成熟后才掉落水晶。每次成功生长有 5% 概率需要重新走一遍维度循环。时间水晶块还可以用 EV 凝胶转为新母岩。"),
}

TEXT.update({
    "sensor": (
        "Select block, air, dropped item, player, hostile mob, friendly mob or liquid. Set a threshold from 1 to 15. When the count reaches the threshold the sensor emits a full redstone signal.",
        "选择方块、空气、掉落物、玩家、敌对生物、友好生物或流体。阈值可设为 1 到 15。数量达到阈值后输出满强度红石信号。"),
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
        "Put an inventory behind the collector. Adjust its area and filter, then choose instant pickup or wait for the pickup delay. Items that do not fit stay in the world.",
        "在拾取器背面接入容器。设置范围和过滤，再选择立即收集或等拾取冷却结束。装不下的部分会留在原地。"),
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
ALIAS = {"mach_paradox": "paradox", "misc_paradox": "paradox", "upgrade_basics": "equipment",
         "armor_basics": "equipment", "tool_basics": "equipment"}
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
        by_item = {icon(e): key for key, e in entries.items() if not key.endswith(("_basics", "_controls"))}
        def links(items):
            return " · ".join(page_link(by_item[i], entries[by_item[i]]["name"]) for i in sorted(items))
        def nei(item, label=None):
            return f'<NeiRecipeLink id="{item}">{label or ("Recipes in NEI" if en else "在 NEI 中查看配方")}</NeiRecipeLink>'
        def quick(stem):
            return page_link(stem, entries[stem]["name"])
        emit(target, "index", "Just Dire Things · GTNH", PREFIX + "gooblock_tier1", 85, None,
             [TEXT["index"][locale], " · ".join(page_link(k, categories[k]["name"])
              for k in sorted(categories, key=lambda k: categories[k]["sortnum"]))], PREFIX + "guide_book")
        for key, category in categories.items():
            items = sorted((int(e.get("sortnum", 0)), k) for k, e in entries.items() if e["category"] == PREFIX + key)
            emit(target, key, category["name"], icon(category), category["sortnum"], "index",
                 ["\n".join("- " + quick(k) for _, k in items)])
        for key, e in entries.items():
            item = icon(e)
            parent = e["category"].split(":")[-1]
            index = item if by_item.get(item) == key else None
            body = []
            alias = ALIAS.get(key, key)
            if alias in TEXT:
                body.append(TEXT[alias][locale])
            elif key.startswith("goo_tier"):
                i = int(key[-1]) - 1
                metal, food, block, output = STAGE_DATA[locale][i]
                stage = STAGES[i]
                body.append((f"{stage} · ×{SPEED[i]}\n\nUse two {metal} plates and a {stage} circuit. "
                             f"With one more {metal} plate and four identical ingredients ({food}), make four feeds. "
                             f"Convert a block of {block} in {SECONDS[i]} seconds to obtain a {output} cluster.")
                            if en else (f"{stage} · {SPEED[i]} 倍速\n\n用两块{metal}板和一个 {stage} 电路制作凝胶。"
                             f"再用一块{metal}板配四份相同原料（{food}），可做四份饲料。"
                             f"把{block}块放在激活的凝胶旁，等 {SECONDS[i]} 秒得到{output}矿簇。"))
                body.append(nei(PREFIX + "goo_feed:" + str(i), "Feed recipes" if en else "查看本级饲料"))
            elif parent in ("armor", "tools"):
                tier = next(i for i, m in enumerate(("ferricore", "blazegold", "celestigem", "eclipsealloy")) if m in item)
                if tier >= 2:
                    amount = (10000, 500000)[tier - 2]
                    body.append((f"Capacity of {amount:,} RF. Charge it before use." if en else f"储能上限为 {amount} RF。首次使用前请先充电。")
                                + " " + quick("mach_energytransmitter"))
                elif tier == 1:
                    body.append("Drop it into a lava source for four seconds to repair it. The source turns to obsidian." if en
                                else "扔入熔岩源，等待 4 秒即可修复。熔岩会变成黑曜石。")
                else:
                    body.append("Repair with Ferricore on an anvil." if en else "在铁砧上用核源铁修复。")
                if key.endswith("_bow"):
                    body.append(TEXT["bow"][locale])
                if key.endswith("_hoe"):
                    body.append(TEXT["soil"][locale])
                if upgrades[item]:
                    body.extend(["## " + ("Compatible upgrades" if en else "可用升级"), links(upgrades[item])])
                body.append(quick("upgrade_basics"))
            elif parent == "upgrades":
                ability = key[len("upgrade_"):]
                description = strings.get("justdirethings." + ability + ".detailtext")
                if description:
                    body.append(description)
                else:
                    body.append(patchouli(e["pages"][0]["text"]))
                if ability in ("instabreak", "hammer", "oreminer"):
                    body.append("Tool level, block permissions and harvest rules still apply." if en
                                else "仍需满足采掘等级、方块权限和采收条件。")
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
            if key == "goo_basics":
                body.extend(f"- {stage} · " + quick(f"goo_tier{i+1}") + " · " + STAGE_DATA[locale][i][0]
                            for i, stage in enumerate(STAGES))
            if parent == "machines" and not key.endswith(("_basics", "_controls")):
                body.append(quick("mach_advanced_controls" if key.endswith("t2") else "mach_simple_controls"))
            if index and key not in ("misc_paradox", "goo_soil"):
                body.append(nei(index))
            emit(target, key, e["name"], item, int(e.get("sortnum", 0)), parent, body, index)
        pages = list(target.glob("*.md"))
        assert len(pages) == 167
        for page in pages:
            for link in re.findall(r"\]\(([^)]+\.md)\)", page.read_text("utf-8")):
                assert (target / link).is_file(), (page, link)
        print("GuideNH", lang, len(pages), "pages")
