"""Player-facing GuideNH layouts. The same item and page IDs drive both languages."""
MOD = 'justdirethings:'
STAGES = ('LV', 'MV', 'HV', 'EV')
TINT = ('#82E3C5', '#FFAF68', '#76D9FF', '#E5ABFF')
GOO = tuple('goo_tier' + str(i + 1) for i in range(4))
INPUT = ('minecraft:iron_block', 'minecraft:gold_block', 'minecraft:diamond_block', 'gregtech:gt.blockmetal7:9')
OUTPUT = ('res_ferricore', 'res_blazegold', 'res_celestigem', 'res_eclipsealloy')
RAW = ('raw_ferricore', 'raw_blazegold', 'celestigem', 'raw_eclipsealloy')
PLATES = tuple('gregtech:gt.metaitem.01:' + str(meta) for meta in (17305, 17019, 17306, 17028))
FOODS = (('minecraft:sugar', 'minecraft:rotten_flesh'), ('minecraft:nether_wart', 'minecraft:blaze_powder'),
         ('etfuturum:chorus_fruit', 'minecraft:ender_pearl'), ('minecraft:soul_sand', 'minecraft:ender_eye'))
MACHINES = {
    'mach_blockbreaker': ('A tool must actually mine the block in this pack. A vanilla iron pickaxe fails here. Keep space for drops.',
                           '先装一把能在整合包里实际挖动目标的工具，例如匠魂钢镐。检查输出端有没有空位，原版铁镐在这里会被禁用。'),
    'mach_blockplacer': ('Load blocks and keep the target empty. Point the working face one block short of the goo.',
                          '装入待放的方块。让工作面朝向凝胶旁的空位，中间留一格给原料。'),
    'mach_sensor': ('Start with one known target and a redstone lamp. Check the filter before increasing the area.',
                    '先用一个确定匹配的方块和一盏红石灯观察输出，确认过滤规则正确再扩大区域。'),
    'mach_clicker': ('An active goo consumes nothing. If a dormant one stays dark, check tier, direction and redstone mode.',
                     '凝胶活跃时饲料数量不变。若枯竭后仍没恢复，依次检查饲料、工作面和红石模式。'),
    'mach_dropper': ('Aim at a liquid source and start with a single reagent. A flowing block will not react.',
                     '做流体反应时，让物品落入液体源。先投一件试验，流动的液体不会反应。'),
    'mach_fluidplacer': ('A full bucket is 1,000 mB. Leave an empty space in front of the working face.',
                         '一桶为 1,000 mB。让工作面前留出空位，先验证能放出一整格流体。'),
    'mach_fluidcollector': ('Leave room for one full source. A tank containing another fluid cannot accept this one.',
                            '储罐里至少留一桶空间。罐里若还剩另一种流体，先排空再试。'),
    'mach_blockswapper': ('Load both ends before pulsing. Test the pair on plain blocks before moving a crystal.',
                          '先加载两端区块，再给一个红石脉冲。建议先用普通方块验证配对，再搬时间水晶母岩。')
}


def color(text, tint):
    return f'<Color color="{tint}">{text}</Color>'


def stage(i):
    return color(STAGES[i], TINT[i])


def picture(item, scale=1):
    kind = 'id' if ':' in item else 'ore'
    return f'<ItemImage {kind}="{item}" scale="{scale}" />'


def feed(i):
    return MOD + 'goo_feed:' + str(i)


def link(key, text):
    return f'[{text}]({key}.md)'


def recipe_link(item, text):
    return f'<NeiRecipeLink id="{item}">{text}</NeiRecipeLink>'


def recipe(item, en):
    missing = 'Check this item in NEI.' if en else '请通过 NEI 查看当前配方。'
    return f'<RecipeFor id="{item}" fallbackText="{missing}" />'


def table(head, rows):
    def line(cells):
        return '| ' + ' | '.join(str(cell) for cell in cells) + ' |'
    return '\n'.join([line(head), line(['---'] * len(head)), *(line(fields) for fields in rows)])


def scene(blocks, width=128, height=91, zoom=3):
    body = [f'<GameScene wrap="square" align="right" width="{width}" height="{height}" zoom={{{zoom}}} '
            'interactive={true} perspective="isometric-north-east" allowLayerSlider={false} gridButtonEnabled={false}>']
    for item, x, z in blocks:
        body.append(f'  <Block id="{item}" x="{x}" z="{z}" />')
    return '\n'.join([*body, '</GameScene>'])


def sample(event, pitch, caption):
    return f'<SoundLink sound="justdirethings:{event}" volume="1" pitch="{pitch}">{caption}</SoundLink>'


def group_links(items, size=3):
    return '\n\n'.join('  ·  '.join(items[i:i+size]) for i in range(0, len(items), size))


class Book:
    def __init__(self, en, entries, categories, data, times, speeds):
        self.en, self.entries, self.cats, self.data = en, entries, categories, data
        self.times, self.speeds = times, speeds
        self.all = {**categories, **entries}

    def icon(self, key):
        return self.all[key]['icon'].split('[')[0]

    def jump(self, key, title=None):
        return picture(self.icon(key)) + ' ' + link(key, title or self.all[key]['name'])

    def route(self, i):
        return '  →  '.join([picture(INPUT[i]), self.jump(OUTPUT[i] + '_raw'), self.jump(OUTPUT[i])])

    def stages(self):
        head = ('Tier', 'Goo', 'Block', 'Time', 'Product') if self.en else ('阶段', '凝胶', '相邻原料', '用时', '产物')
        rows = []
        for i in range(4):
            title = self.all[GOO[i]]['name'].removesuffix('凝胶').removesuffix(' Goo')
            rows.append((stage(i), self.jump(GOO[i], title), picture(INPUT[i]) + ' ' + self.data[i][2]
                         + (' block' if self.en else '块'), str(self.times[i]) + ' s', self.jump(OUTPUT[i], self.data[i][3] if self.en else None)))
        return table(head, rows)

    def home(self):
        en, j = self.en, self.jump
        hero = scene([(self.icon(GOO[0]), 0, 0), (INPUT[0], 1, 0), (INPUT[0], 0, 1)], 134, 94, 3)
        goo = recipe_link(self.icon(GOO[0]), 'Primogel recipe' if en else '原初浆凝胶配方')
        food = recipe_link(feed(0), 'Feed recipe' if en else '饲料配方')
        start = [
            '## Your first Ferricore' if en else '## 第一炉核源铁',
            hero,
            f'{picture(self.icon(GOO[0]))} {goo}  ·  {picture(feed(0))} {food}',
            ('1. Craft a goo block and four portions of feed.\n'
             '2. Feed it once and place an iron block against a face.\n'
             '3. After **120 s**, mine it with a Tinkers’ steel pickaxe and smelt the drops.')
            if en else
            ('1. 按上方配方做好凝胶和四份饲料。放下凝胶，拿饲料右击一次。\n'
             '2. 把铁块贴在凝胶旁边，等 **120 秒**。图中两块铁可以同时转化。\n'
             '3. 用匠魂钢镐挖下矿簇，熔炼粗核源铁。留出四锭做初级点击器。'),
            j('goo_basics', 'Feeding and harvesting' if en else '投喂与采收') + '  ·  ' +
            j('mach_clickert1', 'Automate feeding' if en else '自动补料') + '  ·  ' +
            j('item_time_wand', 'Speed up a machine' if en else '加速机器'),
            '## Progression' if en else '## 四阶转化',
            self.stages(),
            '## Browse the handbook' if en else '## 按用途查找',
            group_links([j(k) for k in sorted(self.cats, key=lambda k: self.cats[k]['sortnum'])], 4),
            ('Hover over an item in NEI and press **R** for recipes or **U** for uses. Click a name to open its page.'
             if en else '点击名称打开条目。把鼠标悬停在 NEI 物品上，按 **R** 查看配方，按 **U** 查看用途。')]
        return start

    def basics(self):
        en, j = self.en, self.jump
        return [
            '## One feed, six faces' if en else '## 一份饲料，六个工作面',
            ('Right-click a dormant goo with its own feed. Each face can transform one adjacent block. Corners do not count. '
             'Right-click with an empty hand to see the remaining time.' if en else
             '用对应饲料右击枯竭的凝胶，侧面开始流动就表示激活成功。上下左右前后各自计时，斜角不算。空手右击可看剩余时间。'),
            '## Feed recipes' if en else '## 投喂配方',
            ('Combine one plate with four **identical** ingredients in any order for four feed. Click Feed for NEI.' if en else
             '一块板加四份**同一种**食物，无序合成四份。两种食物任选一种，不能混搭。点击饲料名称可看 NEI 配方。'),
            table(('Goo', 'Plate ×1', 'Ingredient ×4', 'Feed') if en else ('凝胶', '板材 ×1', '任选一种 ×4', '成品'),
                  [(j(GOO[i]), picture(PLATES[i]) + ' ' + self.data[i][0],
                    ' '.join(picture(s) for s in FOODS[i]) + ' ' + self.data[i][1],
                    picture(feed(i)) + ' ' + recipe_link(feed(i), ('Feed' if en else '饲料') + ' ×4')) for i in range(4)]),
            '## When a face stops' if en else '## 凝胶停了怎么办',
            ('Check the face and block first. Higher tiers can run all lower-tier conversions. Each success has a 10% chance '
             'to put the goo to sleep by default. Existing jobs finish, but new ones wait for food. Feeding active goo is free.'
             if en else '先检查原料是否紧贴凝胶的一面，再确认凝胶等级。高阶能做低阶转化。每次成功后默认有 10% 概率枯竭，正在转化的方块会继续加工，下次投喂后才会开始新的转化。活跃时重复右击不会扣料。'),
            j('mach_clickert1') + '  ·  ' + j('goo_soil') + '  ·  ' + sample('block.fungus.place', '0.8', 'Hear placement' if en else '试听放置音效') +
            '  ·  ' + sample('block.sculk.spread', '0.5', 'Hear a revival' if en else '试听激活音效')]

    def tier(self, i):
        en, j = self.en, self.jump
        goo = self.icon(GOO[i])
        metal, food, block, result = self.data[i]
        center = (j(GOO[i-1]) if i else picture('minecraft:dirt') + (' Dirt' if en else ' 泥土'))
        return [
            f'{stage(i)}  ·  ×{self.speeds[i]}  ·  {self.times[i]} s',
            scene([(goo, 0, 0), (INPUT[i], 1, 0)], 118, 84, 3),
            self.route(i),
            (f'Place a {block} block against an active face. Harvest the cluster after {self.times[i]} seconds. '
             + ('Collect the gems directly.' if i == 2 else 'Smelt the raw drops.')) if en else
            (f'把{block}块贴在活跃的凝胶旁。等 {self.times[i]} 秒再开采矿簇。'
             + ('直接得到苍穹晶，无需熔炼。' if i == 2 else f'熔炼粗{result}，得到{result}锭。')),
            '## Crafting' if en else '## 工作台配方',
            ('Center slot ' if en else '中央放入 ') + center + '  ·  ' + recipe_link(goo, 'Open NEI' if en else '打开 NEI'),
            recipe(goo, en),
            '## Revive the goo' if en else '## 激活与补料',
            f'{picture(PLATES[i])} {metal}' + (' plate' if en else '板') + f' + 4 × ( {picture(FOODS[i][0])} ' + ('or ' if en else '或 ') +
            f'{picture(FOODS[i][1])} )  →  {picture(feed(i))} ' + recipe_link(feed(i), 'Feed ×4' if en else '饲料 ×4'),
            (f'Use one {metal} plate and four of one ingredient ({food}). Right-click the dormant goo with one feed.'
             if en else f'一块{metal}板，配四份同种原料（{food}）。合成后拿一份右击枯竭的凝胶。'),
            j('goo_basics', 'All feeds' if en else '全部饲料') + '  ·  ' + j('res_coal_t' + str(i+1)) + '  ·  ' +
            (j(GOO[i+1], 'Next tier' if en else '下一阶') if i < 3 else j('res_time_crystal'))]

    def wand(self):
        en, j = self.en, self.jump
        return [
            picture(self.icon("item_time_wand"), 2) + '  ' + j('res_time_fluid') + '  ·  ' + j('mach_energytransmitter') + '  ·  ' +
            recipe_link(self.icon('item_time_wand'), 'Craft the wand' if en else '手杖配方'),
            '## Charge and cast' if en else '## 充能与施放',
            ('1. Charge with RF. Use the wand on a time fluid source or sneak-use it on a tank.\n'
             '2. Right-click a crop, ticking block or compatible GT machine. Each click doubles the speed. You can cast before inserting a recipe.\n'
             '3. Read the green bar for speed and the red bar for time. You start with 30 seconds. '
             'Each upgrade restores half of the time already spent.') if en else
            ('1. 给手杖充 RF。对准时间流体源右击吸取，或潜行右击装有时间流体的储罐。\n'
             '2. 对作物、熔炉、GT 加工机或多方块主机右击，每点一次倍率翻倍。可以先加速，再放入原料。\n'
             '3. 绿条表示倍率，红条表示剩余时间。初始 30 秒，每次升档补回已用时间的一半。'),
            '## Cost per click' if en else '## 每次升档的消耗',
            table(('Speed', 'RF', 'Fluid', 'Speed', 'RF', 'Fluid') if en else ('倍率', '电量 (RF)', '时间流体', '倍率', '电量 (RF)', '时间流体'),
                  [(f'{2<<k}×', f'{200<<k:,}', f'{1<<k} mB', f'{32<<k}×', f'{3200<<k:,}', f'{16<<k} mB') for k in range(4)]),
            ('Total to 256×' if en else '升至 256 倍共需') + '  **51,000 RF** + **255 mB**',
            sample('block.note_block.iron_xylophone', '0.707107', 'Play 2×' if en else '试听 2 倍') + '  ·  ' +
            sample('block.note_block.iron_xylophone', '1.414214', 'Play 256×' if en else '试听 256 倍'),
            ('The timer starts on the first click. Idle time still counts. Extra progress starts automatically when GT processes a powered recipe.'
             if en else '第一次右击就开始计时，等待原料也会消耗剩余时间。机器开工并成功扣电后，额外进度才生效。'),
            '## Does it overload the cable?' if en else '## 导线会过载吗',
            ('A GT assembler drawing 30 EU/t still draws 30 EU/t at 8× on the same recipe and parallel count. '
             'The wand grants up to seven extra steps after the machine has paid for one tick. '
             'GT completes the job. A power failure still stops it and the timer keeps counting down.'
             if en else '一台用 30 EU/t 的 GT 组装机，保持配方和并行数不变，开 8 倍仍用 30 EU/t。GT 扣电成功后才多走最多 7 刻，最后一步由机器结算。每份配方总耗电会降低。原本就供电不足时，机器仍会停工，手杖继续倒计时。'),
            ('Other modded machines receive extra updates and may consume more resources. Random ticks on plants remain random. '
             'Cables, hatches and AE networks are excluded. Large bursts are limited by server time.' if en else
             '普通模组机器会多次运行，可能更快消耗燃料或能量。作物按随机刻生长，实际时间会浮动。导线、仓室和 AE 网络不接受加速。高负载时实际倍率受每刻耗时限制。')]

    def clicker(self):
        en, j = self.en, self.jump
        return [
            '## Feed only when needed' if en else '## 只在枯竭时补料',
            scene([(self.icon('mach_clickert1'), 0, 0), (self.icon(GOO[0]), 1, 0), (INPUT[0], 2, 0)], 147, 91, 3),
            ('1. Smelt four Ferricore ingots. Two iron clusters give enough raw ore.\n'
             '2. Place the clicker against the goo. Aim its working face at the goo with the wrench.\n'
             '3. Select **Right-click block**, insert the matching feed, ignore redstone and set an interval of **20 ticks**.')
            if en else
            ('1. 开采两簇矿，取四份粗核源铁熔炼成锭。初级点击器无需供电。\n'
             '2. 让点击器紧贴凝胶，用核源铁扳手把工作面转向凝胶。\n'
             '3. 选择**右击方块**，放入对应饲料。红石模式设为忽略，间隔调到 **20 刻**。'),
            j('item_ferricore_wrench') + '  ·  ' + j('goo_basics', 'Choose feed' if en else '选择饲料') + '  ·  ' +
            recipe_link(self.icon('mach_clickert1'), 'Open NEI' if en else '查看配方'),
            ('Test on a dormant goo first. Exactly one feed should disappear. A second click on active goo should cost nothing.'
             if en else '先用枯竭的凝胶试机。每秒检查一次，第一次消耗一份饲料，直到再次枯竭才会补料。'),
            recipe(self.icon('mach_clickert1'), en),
            '## Expand the line' if en else '## 接下来做什么',
            j('mach_blockplacert1') + ' → ' + j('mach_blockbreakert1') + ' → ' + j('mach_itemcollector')]

    def crystal(self):
        en, j = self.en, self.jump
        return [
            j(GOO[3]) + ' → ' + picture(MOD + 'time_crystal_budding_block') + (' Budding time crystal' if en else ' 时间水晶母岩'),
            ('Place budding amethyst next to active Shadowpulse goo. A plain amethyst block will not work. '
             'Once converted, move the same budding block with a pair of swappers. Keep both chunks loaded.' if en else
             '把紫水晶母岩放在活跃的暗影脉凝胶旁，普通紫水晶块无法代替。转化后用一对同级替换器搬走同一块时间水晶母岩，确保两端区块都已加载。'),
            j('mach_blockswappert1') + '  ·  ' + j('item_ferricore_wrench'),
            '## Follow the color changes' if en else '## 每次变色后再搬运',
            table(('Step', 'Dimension', 'Next') if en else ('顺序', '维度', '看到变化后'),
                  [(picture(MOD + 'time_crystal_budding_block:' + str(n)) + f'  {n+1}', d, next_step) for n, (d, next_step) in enumerate(
                      [('Overworld','Move to the Nether'), ('Nether','Move to the End'), ('End','Keep a face clear for buds')]
                      if en else [('主世界','搬到下界'), ('下界','搬到末地'), ('末地','留出空面，等待晶芽长出')])]),
            ('Only the fourth growth stage drops a crystal. After a successful growth there is a 5% chance the budding block resets. '
             'You can also convert a time crystal block into a new seed.' if en else
             '等晶芽长到第四阶段再挖，提前挖没有水晶。每次成功生长后有 5% 概率重置母岩，需要重新走一遍维度路线。后续也能用时间水晶块转化新母岩。'),
            j('res_time_fluid') + ' → ' + j('item_time_wand')]

    def time_fluid(self):
        en, j = self.en, self.jump
        return [
            '## One source at a time' if en else '## 从一格水开始',
            picture('minecraft:water_bucket') + ' + ' + j('res_polymorphic_catalyst') + ' → ' + j('res_polymorphic_fluid'),
            j('res_polymorphic_fluid') + ' ＋ ' + j('res_time_crystal') + ' → ' + picture(self.icon('res_time_fluid')),
            ('Drop one polymorphic catalyst into still water. After it changes, drop a time crystal into that same source. '
             'Collect it with the wand or a bucket. Flowing fluid does not react.' if en else
             '先把一个多态催化剂丢进静止的水源。等它变成多态流体，再往同一格丢一枚时间水晶。反应完成后用时间手杖或桶收取。流动液体不参与反应。'),
            j('item_time_wand') + '  ·  ' + j('mach_droppert1') + '  ·  ' + j('mach_fluidcollectort1')]

    def farm(self):
        en, j = self.en, self.jump
        hoes = ['tool_' + metal + '_hoe' for metal in ('ferricore', 'blazegold', 'celestigem', 'eclipsealloy')]
        soil = [MOD + 'goosoil_tier' + str(i + 1) for i in range(4)]
        rates = ['Manual' if en else '手动收获', '4 t', '2 t', '1 t']
        return [
            '## Prepare the field' if en else '## 先开垦，再播种',
            ('Use an enabled JDT hoe on grass, dirt or farmland. Keep water within four blocks for bonus growth. '
             'Install Hammer to till a square. Charge or repair the hoe first.' if en else
             '开启 JDT 锄头功能，右击草方块、泥土或耕地。四格内放水可加快生长。装上重锤可以一次开垦多格，先给锄头充电或修复。'),
            table(('Tier', 'Soil and hoe', 'Max. area', 'Harvest check') if en else ('阶段', '耕地与锄头', '最大开垦面积', '成熟检查间隔'),
                  [(stage(i), picture(soil[i]) + '  ' + j(hoes[i]), f'{2*i+1} × {2*i+1}', rates[i]) for i in range(4)]),
            '## What to plant' if en else '## 两种种法',
            picture('minecraft:wheat_seeds') + (' Plant wheat directly. From MV on, the soil keeps one seed for replanting and drops the rest.'
                if en else ' 直接播种小麦。从 MV 开始，耕地自动留一粒种子补种，剩下的产物落在地上。'),
            ('**CropsNH**  Place sticks first, then plant. Harvest keeps the seed and its stats. The original growth conditions apply. '
             'Breeding sticks, weeds and sick plants are left alone.' if en else
             '**CropsNH**  先放作物架，再播种。自动收获保留植株和属性，仍需满足作物自身的生长条件。杂交架、杂草和病株不会被收割。'),
            picture('minecraft:wheat') + '  →  ' + j('mach_itemcollector') + '  →  ' + picture('minecraft:chest') + '  ·  ' +
            j('upgrade_hammer') + '  ·  ' + sample('item.hoe.till', '1', 'Hear tilling' if en else '试听耕作音效')]

    def gear(self, key):
        en, j = self.en, self.jump
        armor = key == 'armor_basics'
        equip = 'armor_eclipsealloy_chestplate' if armor else 'tool_celestigem_pickaxe'
        ability = 'upgrade_flight' if armor else 'upgrade_hammer'
        bind = lambda k: f'<KeyBind id="jdt.key.{k}" />'
        settings = bind('settings')
        rows = [
            (settings, 'Configure your held tool' if en else '打开手持装备设置'),
            ('Shift + ' + settings, 'Configure equipped armor' if en else '优先打开身上穿的盔甲'),
            (bind('use'), 'Use the bound ability, or switch the tool on or off' if en else '使用手持物品绑定的能力，未绑定时切换工具开关'),
            (bind('armor'), 'Use each bound armor ability. If none are bound, open armor settings.' if en else '使用各件盔甲绑定的能力。尚未绑定时打开盔甲设置')]
        body = [
            '## Install an upgrade' if en else '## 安装升级组件',
            j(equip) + ' + ' + j(ability) + '  ·  ' + recipe_link(self.icon(ability), 'Upgrade recipe' if en else '查看组件配方'),
            ('Put the equipment on the left and the upgrade directly to its right in a crafting grid. '
             'Open a gear page to check which upgrades fit.' if en else
             '在合成栏里把装备放在左边，升级组件紧挨着放在右边。点开装备名可以查看能安装的组件。')]
        if armor:
            body.append(('Charge the chestplate, equip it and select its icon in armor settings. Enable Flight. '
                         'Keep the chestplate charged while flying.' if en else
                         '先给胸甲充电，穿上后在盔甲设置下方选中胸甲，开启飞行。飞行中持续消耗电量。'))
        elif key == 'tool_basics':
            body += [
                ('Enable Hammer on a charged pickaxe. Start with 3×3 and check the preview before mining. '
                 'The range depends on the tool tier.' if en else
                 '给镐充电并打开重锤，从 3×3 开始试挖，先看选区再下镐。镐的材质决定最大范围。'),
                table(('Material', 'Repair or charge') if en else ('工具材质', '修复或充电'),
                      [(j(OUTPUT[0]), 'Anvil and Ferricore' if en else '在铁砧上用核源铁修复'),
                       (j(OUTPUT[1]), 'Drop in lava for 4 s' if en else '丢入熔岩源，等 4 秒。熔岩会变成黑曜石'),
                       (j(OUTPUT[2]) + ' / ' + j(OUTPUT[3]), j('mach_energytransmitter'))])]
        else:
            body += [
                '## Move up a tier' if en else '## 给装备升阶',
                picture(MOD + 'template_celestigem') + ' ' +
                recipe_link(MOD + 'template_celestigem', 'Celestigem template' if en else '苍穹晶模板') +
                ' + ' + j('tool_blazegold_pickaxe') + ' + ' + j('res_celestigem') + ' → ' + j('tool_celestigem_pickaxe'),
                ('Use a single row in a crafting table. The upgraded tool keeps the installed abilities. Charge it before use.'
                 if en else '在工作台同一行依次放入模板、原装备和材料。升阶会保留已装的升级，苍穹晶和蚀空合金装备要先充电。')]
        body += [
            '## Controls' if en else '## 当前按键',
            table(('Key', 'Action') if en else ('按键', '操作'), rows),
            ('Left-click a passive ability to switch it on or off. For an active ability, left-click to select it and press Use. '
             'Shift-click to switch an active ability on or off. Right-click to bind or unbind it. Use + and − to change levels.' if en else
             '左击被动能力切换开关。主动能力先左击选中，再点「使用」施放。Shift 左击可开关主动能力。右击图标绑定或解绑，加减按钮调档。'),
            (j('upgrade_mindfog') + '  ·  ' + j('upgrade_stupefy') + '  ·  ' + j('upgrade_noai')),
            j('mach_energytransmitter') + '  ·  ' + j('tools') + '  ·  ' + j('armor') + '  ·  ' +
            j('upgrades' if key != 'upgrade_basics' else 'upgrade_orescanner')]
        return body

    def controls(self, key):
        en, j = self.en, self.jump
        if key == 'mach_basics':
            return [
                '## First setup' if en else '## 先试一台点击器',
                scene([(self.icon('mach_clickert1'), 0, 0), (self.icon(GOO[0]), 1, 0), (INPUT[0], 2, 0)], 143, 87),
                ('1. Place a basic clicker beside dormant goo. Use the wrench to face it toward the goo.\n'
                 '2. Choose **Right-click block** and insert a single matching feed.\n'
                 '3. Ignore redstone and set a 20-tick interval. Watch for the moving goo texture.')
                if en else
                ('1. 把初级点击器贴在枯竭的凝胶旁，用扳手把工作面转向凝胶。\n'
                 '2. 右击打开面板，选择**右击方块**，放入一份匹配的饲料。\n'
                 '3. 红石选忽略，间隔设为 20 刻。凝胶开始流动就表示补料成功。'),
                j('item_ferricore_wrench') + '  ·  ' + j('mach_clickert1') + '  ·  ' + j('goo_basics'),
                '## Choose a machine' if en else '## 选哪一种机器',
                table(('Task', 'Basic', 'Advanced', 'RF per success') if en else ('任务', '单格作业', '范围作业', '高级版每次耗电'),
                      [(title, j('mach_' + key + 't1'), j('mach_' + key + 't2'), cost + ' RF')
                       for key, title, cost in [('clicker', 'Feed' if en else '补饲料', '250'),
                                                ('blockplacer', 'Place' if en else '放原料', '500'),
                                                ('blockbreaker', 'Mine' if en else '挖矿簇', '500')]]),
                ('These basic machines run without RF. Use a tool that can mine the target. Leave room for the drops.'
                 if en else '表里这三种初级机器都不用电。破坏器还需要能挖动目标的工具，输出端要给掉落物留出空间。'),
                j('mach_simple_controls') + '  ·  ' + j('mach_advanced_controls') + '  ·  ' + j('mach_energytransmitter')]
        if key == 'mach_simple_controls':
            return [
                '## Redstone settings' if en else '## 选择红石模式',
                ('Click the redstone icon to cycle modes. Start on Ignore to check the working face and inventory.'
                 if en else '点击红石按钮循环切换。试机时先选忽略，确认工作面和槽位正确，再接红石。'),
                table(('Mode', 'When it works') if en else ('模式', '工作条件'),
                      [('Ignore', 'Regardless of signal'), ('High', 'While powered'), ('Low', 'While unpowered'),
                       ('Pulse', 'One operation after a rising edge')] if en else
                      [('忽略', '不受红石影响'), ('高电平', '收到红石信号时工作'), ('低电平', '没有红石信号时工作'),
                       ('脉冲', '从无信号变成有信号时触发一次')]),
                '## Interval' if en else '## 调节工作间隔',
                ('Left-click the interval to add one tick. Right-click to subtract one. Hold Shift for steps of 20. '
                 'Valid range is 1–1,200 ticks. At 20 TPS an interval of 20 means one check per second.'
                 if en else '左击间隔数字增加 1 刻，右击减少 1 刻。按住 Shift 每次调 20 刻。可设范围为 1～1,200 刻。游戏正常运行时，20 刻约为 1 秒。'),
                j('mach_clickert1') + '  ·  ' + j('item_ferricore_wrench') + '  ·  ' + j('item_machine_settings_copier')]
        return [
            '## Set a work area' if en else '## 设定作业区域',
            ('Set the length of each side in blocks, from 1 to 11. Even lengths extend one extra block toward positive coordinates. '
             'The second row shifts the area up to 16 blocks per axis. Check the outline before starting.' if en else
             '第一排用加减按钮调 X、Y、Z 的格数，每条边可调 1～11 格。偶数边多出的一格在坐标增大的方向。第二排按轴平移，最多 16 格。先打开线框确认位置。'),
            table(('Size X / Y / Z', 'Shape', 'Blocks') if en else ('尺寸 X / Y / Z', '选区', '方块数'),
                  [('1 / 1 / 1', 'One block' if en else '单格', 1),
                   ('1 / 1 / 2', 'Two along Z' if en else '沿 Z 轴两格', 2),
                   ('2 / 1 / 2', '2 × 2 floor' if en else '水平 2 × 2', 4),
                   ('3 / 3 / 3', '3 × 3 × 3 cube' if en else '立方体 3 × 3 × 3', 27)]),
            '## Filters' if en else '## 筛选目标',
            ('Click a filter slot with an item to set a sample. Right-click to clear. The allow list accepts matches, '
             'the deny list skips them. An empty filter accepts everything. Enable NBT matching to distinguish item data.'
             if en else '拿着物品点击过滤格即可放入样品，不消耗物品。右击清除。允许列表只处理匹配项，拒绝列表跳过匹配项。空列表放行全部。要区分物品附带的数据，打开 NBT 匹配。'),
            j('mach_clickert2') + '  ·  ' + j('mach_blockbreakert2') + '  ·  ' + j('item_machine_settings_copier')]

    def help(self):
        en, j = self.en, self.jump
        return [
            '## Quick checks' if en else '## 常见问题',
            table(('Symptom', 'Check', 'Read more') if en else ('现象', '先检查', '相关条目'), [
                ('Goo stopped' if en else '凝胶不转化', 'Feed and adjacent block' if en else '饲料和相邻原料', j('goo_basics')),
                ('No drops' if en else '破坏器挖不动', 'Tool and output space' if en else '工具和输出空间', j('mach_blockbreakert1')),
                ('Clicker idle' if en else '点击器没反应', 'Face and signal' if en else '朝向与红石模式', j('mach_simple_controls')),
                ('Wand refused' if en else '手杖无法加速', 'RF, fluid and machine' if en else '电量、时间流体与机器状态', j('item_time_wand')),
                ('No ability' if en else '升级没有生效', 'Binding and charge' if en else '绑定按键与装备电量', j('upgrade_basics'))]),
            '## Sound check' if en else '## 检查音效',
            sample('block.note_block.iron_xylophone', '1.059463', 'Wand' if en else '试听手杖') + '  ·  ' +
            sample('block.fungus.place', '0.8', 'Placement' if en else '试听放置凝胶') + '  ·  ' +
            sample('block.sculk.break', '1', 'Conversion' if en else '试听转化完成'),
            ('Check the player and block volume sliders. For the modern sounds used by JDT, run Minecraft 1.21.x once '
             'in the same launcher with a shared asset folder. Restart GTNH afterwards.' if en else
             '先检查玩家和方块音量。若本地还没有 JDT 所用的现代版音效，用同一个启动器启动一次 Minecraft 1.21.x，确认共用资源目录，再重启 GTNH。'),
            '## Snapshots' if en else '## 快照与恢复',
            j('mach_paradox') + '  ·  ' + j('misc_paradox') + '  ·  ' + j('res_time_fluid')]

    def category(self, key, names):
        en, j = self.en, self.jump
        section = {
            'goo': ('Begin with one block', '从第一块凝胶开始'),
            'resources': ('From clusters to materials', '从矿簇到材料'),
            'machines': ('Build a production line', '搭建生产线'),
            'armor': ('Protective equipment', '护甲与能力'),
            'tools': ('Choose a tool', '选择工具'),
            'upgrades': ('Find a compatible upgrade', '选择与装备相配的升级'),
            'items': ('Portable equipment', '随身装备'),
            'misc': ('Special mechanics', '特殊机制')
        }
        if key == 'misc':
            return self.help() + ['---', link('index', 'Home' if en else '返回首页')]
        body = ['## ' + section[key][0 if en else 1]]
        def add_group(title, subset):
            selected = [name for name in names if name in subset]
            if selected:
                body.extend(['### ' + title, group_links([j(k) for k in selected], 2)])
                names[:] = [name for name in names if name not in subset]
        if key == 'goo':
            return body + [j('goo_basics') + '  ·  ' + j('mach_clickert1') + '  ·  ' + j('goo_soil'), self.stages(),
                           ('Click the goo for its crafting grid and the product for the next step.' if en else
                            '点击凝胶名称查看工作台配方与饲料，点击产物查看采收及加工方式。')]
        if key == 'resources':
            body += [self.route(i) for i in range(4)]
            names = [n for n in names if n.removesuffix('_raw') not in OUTPUT]
            add_group('Time' if en else '时间', ['res_time_crystal', 'res_time_fluid'])
            add_group('Solid fuel' if en else '固体燃料', [n for n in names if 'coal' in n])
            add_group('Liquid reactions' if en else '流体反应', names.copy())
        if key == 'machines':
            body.append(j('mach_blockplacert1') + '  →  ' + j(GOO[0]) + '  →  ' + j('mach_blockbreakert1'))
            add_group('Controls' if en else '配置与控制', ['mach_basics', 'mach_simple_controls', 'mach_advanced_controls'])
            add_group('Automation' if en else '自动化', [n for n in names if n.endswith(('t1', 't2')) and 'generator' not in n])
            add_group('Power' if en else '供电与充能', ['mach_generatort1','mach_generatorfluidt1','mach_energytransmitter'])
            add_group('Storage and special machines' if en else '存储与特殊机器', names.copy())
        if key in ('tools','armor'):
            basic = 'armor_basics' if key == 'armor' else 'tool_basics'
            body.append(j(basic) + '  ·  ' + j('upgrade_basics'))
            names.remove(basic)
            for i, family in enumerate(OUTPUT):
                group = [n for n in names if family[4:] in n]
                body.append('### ' + color(self.data[i][3] if en else self.data[i][3].removesuffix('锭'), TINT[i]))
                body.append(group_links([j(k) for k in group], 2 if en else 3))
                names = [n for n in names if n not in group]
        if key == 'items':
            add_group('Time and travel' if en else '时间与传送', [n for n in names if 'wand' in n or 'portal_gun' in n])
            add_group('Power and fluid' if en else '能量与流体', [n for n in names if 'canister' in n or 'generator' in n])
        if key == 'upgrades':
            body += [j('upgrade_basics'), ('Open an upgrade for its effects and compatible gear. Press <KeyBind id="jdt.key.settings" /> to configure installed abilities.'
                     if en else '点开升级可查看能力说明和适配装备。安装后按 <KeyBind id="jdt.key.settings" /> 进入设置，快捷键可在控制选项更改。')]
            names = [n for n in names if n != 'upgrade_basics']
        if names:
            body.append(group_links([j(k) for k in names], 2 if en else 3))
        return body

    def detail(self, key, item, parent, body, index):
        en, j = self.en, self.jump
        focus = {'goo_basics': self.basics, 'goo_soil': self.farm, 'mach_clickert1': self.clicker,
                 'item_time_wand': self.wand, 'res_time_crystal': self.crystal, 'res_time_fluid': self.time_fluid}
        if key in focus:
            body = focus[key]()
        elif key in ('mach_basics', 'mach_simple_controls', 'mach_advanced_controls'):
            body = self.controls(key)
        elif key in ('upgrade_basics', 'armor_basics', 'tool_basics'):
            body = self.gear(key)
        elif key in GOO:
            body = self.tier(GOO.index(key))
        elif key.removesuffix('_raw') in OUTPUT:
            i = OUTPUT.index(key.removesuffix('_raw'))
            block = self.data[i][2]
            product = self.data[i][3]
            body = [j(GOO[i]) + ' ＋ ' + picture(INPUT[i]) + ' → ' + picture(self.icon(OUTPUT[i] + '_raw')) + ' → ' +
                    picture(MOD + RAW[i]) + ('  →  ' + picture(self.icon(OUTPUT[i])) if i != 2 else '')]
            body.append((f'Place a {block} block against the active goo, wait {self.times[i]} seconds and mine the cluster. '
                         + ('Collect 3–4 gems directly.' if i == 2 else 'Smelt the 3–4 raw drops in a furnace.')) if en else
                        (f'在活跃的凝胶旁放一块{block}块。等 {self.times[i]} 秒，用合适的镐挖下矿簇。'
                         + ('普通采收直接获得 3～4 颗苍穹晶。' if i == 2 else f'普通采收得到 3～4 份粗{product}，放进熔炉烧成锭。')))
            body.append(j(OUTPUT[i] if key.endswith('_raw') else OUTPUT[i] + '_raw') + '  ·  ' +
                        (j('mach_clickert1') if i == 0 else j('tools')) + '  ·  ' + recipe_link(item, 'Open NEI' if en else '查看 NEI'))
        else:
            if parent == 'machines' and not key.endswith(('_basics','_controls')):
                if key == 'mach_itemcollector':
                    body += [picture('minecraft:wheat') + '  →  ' + picture(item) + '  →  ' + picture('minecraft:chest'),
                             table(('Problem', 'Check') if en else ('现象', '检查方法'), [
                                 ('No items move' if en else '一件都没收',
                                  'Check the output face in Waila and make sure the container is not full.' if en else '看 Waila 输出面有没有容器，再看箱子是否已满'),
                                 ('Only seeds left' if en else '只剩种子',
                                  'Add seeds to the allow list, or clear the list to pick up both.' if en else '白名单加一份种子，或清空过滤栏让两种都能收'),
                                 ('Misses one row' if en else '漏收一排',
                                  'Show the outline. Change size or offset by one block.' if en else '打开范围线框，把尺寸或偏移调一格')]),
                             j('goo_soil') + '  ·  ' + j('mach_advanced_controls')]
                prefix = key[:-2] if key.endswith(('t1','t2')) else key
                if prefix in MACHINES:
                    body += ['## ' + ('Check the setup' if en else '运行检查'), MACHINES[prefix][0 if en else 1]]
                body.append(j('mach_advanced_controls' if key.endswith('t2') else 'mach_simple_controls'))
            if index and key not in ('misc_paradox','goo_soil'):
                body.insert(0, picture(item, 2) + '  ·  ' + recipe_link(index, 'Show recipes in NEI' if en else '在 NEI 中查看配方'))
                if parent in ('machines','items') and key not in ('mach_paradox',):
                    body.append(recipe(item, en))
        if key in CONTROL_NOTES:
            # Keep the control instructions with the first example when rebuilding GuideNH.
            position = {'mach_advanced_controls': 0, 'mach_clickert1': 4, 'upgrade_basics': 2}.get(key, 1)
            body.insert(position, CONTROL_NOTES[key][0 if en else 1])
        if key in PLAY_NOTES:
            body.append(PLAY_NOTES[key][0 if en else 1])
        return body + ['---', j(parent) + '  ·  ' + link('index', 'Home' if en else '返回首页')]


PLAY_NOTES = {'mach_inventoryholder': ('Use the numbered button beside the armor slots to show or hide the mannequin. Ctrl + '
                          'Shift + left-click a stored hotbar slot to change the item in its hand. The green '
                          'frame marks the selected slot.',
                          '盔甲槽右侧的数字按钮可显示或隐藏玩家模型。按住 Ctrl + Shift，左击存储器的快捷栏格子。绿框标出选中槽，模型会拿起其中的物品。'),
 'mach_energytransmitter': ('P+ shows a trail on delivery. P− hides it. Transfer limits and distance loss follow '
                            'the server tooltip.',
                            'P+ 在实际送电时显示粒子，P− 关闭。传输上限与距离损耗以物品提示中的服务器数值为准。'),
 'mach_experienceholder': ('P+ and P− toggle transfer particles. Orb collection and level control work with '
                           'either setting.',
                           '用 P+ 和 P− 切换粒子显示。关闭粒子后仍可收集经验球和调节等级。'),
 'mach_paradox': ('The timer shows seconds remaining. As the owner, sneak-use one time crystal on the machine to '
                  'remove ten seconds. The field never takes dropped items or destroys terrain. Check the tooltip '
                  'for server costs per block and per mob.',
                  '倒计时以秒显示。物主拿着时间水晶潜行右击机器，每颗缩短 10 秒。悖论场不会吸走掉落物或破坏地形。恢复方块和生物的实际消耗见机器提示。'),
 'misc_paradox': ('The violet rings contract as cooldown ends. Only time crystals deliberately fed by the owner '
                  'shorten the timer. Drops and nearby machines are safe.',
                  '冷却接近结束时，紫色圆环会收缩。只有物主主动投入时间水晶才能缩短倒计时，地上的掉落物和附近机器不会被吞掉。'),
 'mach_advanced_controls': ('Drag from NEI onto a filter slot to copy a one-item sample. Right-click the slot to '
                            'clear it. A filter is never an output slot.',
                            '把 NEI 里的物品拖到过滤槽，只复制一份样本。右击清空过滤槽，样本不能取出。'),
 'upgrade_basics': ('Press U on an upgrade to see compatible gear. Press R on gear for installation recipes. '
                    'Assemble a paxel in one row with a pickaxe, axe and shovel. Compatible enchantments and '
                    'upgrades carry over.',
                    '对升级按 U 查看适用装备，对装备按 R 查看安装配方。合成镐尖斧时，镐、斧、锹从左向右排成一行。升级和相容的附魔会保留。'),
 'upgrade_elytra': ('Hold forward while descending. Pitch down to dive or pull up to slow your descent. Sneaking, '
                    'landing and entering water end the glide.',
                    '下落时按住前进，低头俯冲，抬头减缓下降。潜行、落地或入水即可停止滑翔。'),
 'upgrade_phase': ('Face a thin wall and walk into it, or sneak against it. The exit needs a floor and headroom. '
                   'Bedrock, machines, protected cells and liquids block the move. Each successful crossing costs '
                   '50,000 RF.',
                   '面向一格厚的墙向前走，或贴墙潜行。对面要有地面和站立空间。基岩、机器、受保护区域和液体会阻止穿越。成功穿越消耗 50,000 RF。'),
 'item_time_wand': ('The table uses default rates. The server sets the multiplier cap and simulated-player policy '
                    'shown on the wand.',
                    '表中列出默认倍率。手杖提示会显示服务器允许的最高倍率和模拟玩家策略。'),
 'res_time_crystal': ('Check the budding block tooltip for the dimension IDs allowed at each stage on this '
                      'server.',
                      '母岩的物品提示会依次列出服务器允许的三个阶段维度编号。')}

CONTROL_NOTES = {
    "item_creature_catcher": [
        "Capture uses its own list. Pets, bosses, mounted mobs and inventories are protected. A failed release keeps the mob in the catcher.",
        "捕捉名单独立于化形。不能捕捉宠物、首领、坐骑组合或带库存的生物。释放失败时生物仍留在球内。"
    ],
    "item_machine_settings_copier": [
        "Sneak-right-click air to select area, offset, filters, redstone or timing and behavior. Right-click air to toggle that section. All start enabled. Leave only filters on to preserve timing and range.",
        "对空潜行右击依次选择区域、偏移、过滤、红石、间隔与行为。对空普通右击切换该项。默认全开。只留过滤一项，即可在保留目标间隔和范围的同时替换样本。"
    ],
    "item_polymorphic_wand": [
        "Random pools and directed forms are configured separately. Gear, extra entity data and potion effects protect a mob. Failed replacement leaves the fluid intact.",
        "随机与定向化形分别受配置限制。带装备、自定义附加数据或药水状态的目标受到保护，替换失败不扣流体。"
    ],
    "item_polymorphic_wand_v2": [
        "Random pools and directed forms are configured separately. Gear, extra entity data and potion effects protect a mob. Failed replacement leaves the fluid intact.",
        "随机与定向化形分别受配置限制。带装备、自定义附加数据或药水状态的目标受到保护，替换失败不扣流体。"
    ],
    "item_portal_gun": [
        "Linked portals rotate movement and view between the two faces. Keep the exit clear and loaded. Transit has a 30 tick cooldown. Non-player entities stay in the same dimension.",
        "成对的门按入口和出口朝向旋转速度和视角。出口必须已加载且空间足够。通过后 30 刻内不会再次传送，普通实体仅能同维穿过。"
    ],
    "item_portal_gun_v2": [
        "Open the wheel at the top of the favorites screen. Only saved destinations can be selected. Picking one closes the screen without editing favorites.",
        "收藏页上方的圆形按钮打开快捷选择，只能选取已保存的位置，点选后直接返回游戏。"
    ],
    "mach_advanced_controls": [
        "D+ compares damage and block metadata. Use items for drops and block items for blocks. Advanced clickers, sensors and swappers accept filled creature catchers as mob samples. NBT matching includes color, name and age group, ignoring position, health and UUID. No applicable samples means no restriction.",
        "D+ 精确匹配损伤值和方块元数据。物品与掉落物用物品样本，方块用对应方块物品。高级点击器、传感器、替换器的生物目标可用装有生物的捕捉器作样本。打开 NBT 可区分颜色、名称、幼年等特征，忽略位置、血量和 UUID。没有对应类型的样本时放行。"
    ],
    "mach_blockswappert1": [
        "In entity or mixed mode press E to choose mobs, hostile, friendly, young, adult or items. Each end selects its own targets. Items must be unowned and stay in the same dimension. Hover over the link button to check size or loading issues.",
        "生物或混合模式下点 E 切换生物、敌对、友好、幼体、成年和物品。两端按各自的设置选目标，物品需在同维度且没有物主保护。配对按钮会提示尺寸不符或另一端未加载。"
    ],
    "mach_blockswappert2": [
        "In entity or mixed mode press E to choose mobs, hostile, friendly, young, adult or items. Each end selects its own targets. Items must be unowned and stay in the same dimension. Hover over the link button to check size or loading issues.",
        "生物或混合模式下点 E 切换生物、敌对、友好、幼体、成年和物品。两端按各自的设置选目标，物品需在同维度且没有物主保护。配对按钮会提示尺寸不符或另一端未加载。"
    ],
    "mach_clickert1": [
        "Select action and target separately. Right-click a lever empty-handed. For bows select right click and air, put the bow in the main slot and arrows in the second slot. Adjust hold ticks at the top left with left/right click and Shift for steps of 10. Use 20 for bows and at least 32 for apples. Interrupting cancels the shot. F+ shows click direction.",
        "分别选动作和目标。空手右击可扳动拉杆。用弓时选择右键和空气，主槽放弓，第二格放箭。左上显示按住的刻数，左键加、右键减，按住 Shift 每次改 10。拉弓可设 20，吃苹果至少设 32。中断时不释放箭。F+ 显示操作方向。"
    ],
    "mach_clickert2": [
        "Select action and target separately. Right-click a lever empty-handed. For bows select right click and air, put the bow in the main slot and arrows in the second slot. Adjust hold ticks at the top left with left/right click and Shift for steps of 10. Use 20 for bows and at least 32 for apples. Interrupting cancels the shot. F+ shows click direction.",
        "分别选动作和目标。空手右击可扳动拉杆。用弓时选择右键和空气，主槽放弓，第二格放箭。左上显示按住的刻数，左键加、右键减，按住 Shift 每次改 10。拉弓可设 20，吃苹果至少设 32。中断时不释放箭。F+ 显示操作方向。"
    ],
    "mach_droppert1": [
        "The top left button sets pickup delay. Default 10 ticks, 0 allows immediate pickup, 20 is about one second. Left/right click to adjust. Hold Shift for steps of 10.",
        "左上角设置拾取延迟，默认 10 刻。设为 0 可立即拾取，20 刻约一秒。左键增加，右键减少，按住 Shift 以 10 刻为单位。"
    ],
    "mach_droppert2": [
        "The top left button sets pickup delay. Default 10 ticks, 0 allows immediate pickup, 20 is about one second. Left/right click to adjust. Hold Shift for steps of 10.",
        "左上角设置拾取延迟，默认 10 刻。设为 0 可立即拾取，20 刻约一秒。左键增加，右键减少，按住 Shift 以 10 刻为单位。"
    ],
    "mach_energytransmitter": [
        "+RF charges the slot. −RF draws up to 1000 RF per tick from it. Outputs share a 1000 RF/t budget. Enable B+ on two transmitters with the same owner to balance spare energy once per tick per node. Loss is 1% per block of Manhattan distance.",
        "+RF 给槽内物品充电，−RF 从物品抽电，每刻最多 1000 RF。输出总预算为每刻 1000 RF。物主相同的两台都打开 B+ 后，剩余额度用于均衡。每台每刻最多参与一次，按三轴距离之和每格损失 1%。"
    ],
    "mach_inventoryholder": [
        "Arrange a loadout and press Save. Middle-click a slot to update its sample or an empty slot to clear it. Manual matching checks items and NBT. Swaps also require the recorded count. Pipes start disabled. When enabled they see sampled slots only. Record 8 apples and stock 20 to allow extraction of 12.",
        "先摆好一套装备，点「记录」。中键单击某格可更新模板，空格中键清除。手动开关限制放入的物品和 NBT，整套交换还会检查数量。管道默认关闭，开启后只访问已记录的槽，并保留样品数量。例如记录 8 个苹果，再放到 20 个，管道最多能抽出 12 个。"
    ],
    "mach_itemcollector": [
        "P toggles particles only. Choose whether to wait for the dropper pickup delay.",
        "P 开关只控制粒子。若投物器设了延迟，可选择等延迟结束再收集。"
    ],
    "upgrade_basics": [
        "Press K, select an ability, click Key and press a key or an extra mouse button. Backspace clears, Esc cancels, ! indicates a conflict. Assign each ability independently. Legacy M and N still work. Conflicts do not fire multiple abilities. The top right controls particles, previews or tracking when supported.",
        "按 K，选中能力后点 Key，再按键盘键或鼠标中键、侧键。退格解绑，Esc 取消，感叹号表示冲突。各能力可独立设置，旧的 M、N 仍有效。同键冲突时不会同时触发。右上角可切换支持的粒子、目标提示或追踪策略。"
    ],
    "upgrade_dropteleport": [
        "Sneak-right-click the input face of an inventory to link it. Repeat on the same face to unlink. Compressed chests and sided inventories work. Unloaded, protected, full or blocked destinations leave undelivered drops in place. Only delivered stacks cost energy.",
        "潜行右击容器的输入面绑定，再次点击同一面解除。也支持压缩箱和有输入限制的库存。未加载、领地权限变化、禁止输入或已满时，未送达的物品留在原处。只对实际送达的堆叠扣费。"
    ],
    "upgrade_homing": [
        "T0 tracks hostiles and provoked neutrals. T1 tracks attackers only. T2 also targets other mobs. Players and tamed pets are excluded from targeting.",
        "T0 追踪敌对生物和正在攻击你的中立生物。T1 只追踪攻击者。T2 可追踪其他生物。不会主动锁定玩家和已驯服的宠物。"
    ]
}
