# 构建与重现实机检查

本工程固定使用 Minecraft 1.7.10、Forge 10.13.4.1614、RetroFuturaGradle 2.0.5、MCP stable_12 和附带的 Gradle Wrapper。编译工具链为 JDK 17，输出 Java 8 字节码。Gradle 守护进程按 `gradle/gradle-daemon-jvm.properties` 使用 JDK 25。实际整合包可以继续用 Prism 配置的 Java 26。

## 构建可加载的模组

准备正常安装的 GTNH 2.9.3 客户端，另安装 JDK 17 与 25。Windows PowerShell 示例在工程目录中运行。

```powershell
$env:GTNH_INSTANCE = 'C:\Games\PrismLauncher\instances\GT_New_Horizons_2.9.3_Java_17-26'
.\gradlew.bat build
```

也可以传入 `-PgtnhInstance=路径`，支持实例目录或其 `.minecraft`。如果 Gradle 没找到 JDK 17，可用 `"-Porg.gradle.java.installations.paths=C:/Program Files/Java/jdk-17"` 指定实际路径。非 Windows 平台使用 `./gradlew`。

- 模组产物为 `build/libs/justdirethings-gtnh-0.1.0.jar`。打包时执行 `reobfJar`，不要把 `-dev.jar` 或 `-sources.jar` 装到整合包。
- 编译时只读取实例中的 CoFHCore、NEI、CodeChickenCore、Waila、BaublesExpanded、GregTech、GTNHLib、Et Futurum、GuideNH、UniMixins、IC2、AE2、StructureLib、ModularUI、ModularUI2、OpenComputers、CropsNH 和 IguanaTweaksTConstruct。完整整合包用于运行，构建不会向实例写入文件。
- 初次构建需要连接 Gradle、GTNH、Forge 及 Minecraft 的依赖仓库。已准备本地 Maven 镜像时可设置 `JDT_MAVEN_MIRROR`，或传入 `-PjdtMirror=镜像目录`。镜像应包含 RFG 和修补后的 Log4j 2.0-beta9-fixed 等所需依赖。镜像与游戏依赖不会打入源码包。本次验证中 GTNH 仓库的 HTTPS 握手间歇失败，使用本地镜像完成构建。
- `build` 默认执行 JUnit 与 `gooRegression`。若只想检查核心算法，可运行 `.\gradlew.bat check`。详细结果位于 `build/reports/tests/test`。

## 上游资源和配方

普通构建直接使用工程内的资源，不要求安装 Python 或克隆上游。维护资源、核验文件和打包源码需 Python 3.10 以上及 Git，脚本仅使用标准库。

```powershell
git clone https://github.com/Direwolf20-MC/JustDireThings.git ..\JDT-upstream
git -C ..\JDT-upstream checkout --detach 596d7800b2f05662cbb7b8d199555ea1d79c03e5
python tools/release.py --check --upstream ..\JDT-upstream
```

- `tools/jdt_media.py` 通过 Git 对象读取图像、动画描述、模型、音效、着色器和许可，保留原文件字节。原版的 `textures/block` 和 `textures/item` 按 1.7.10 图集改为复数目录。四档活跃凝胶的贴图和动画描述也作为物品图集素材保留。`FeedSprite` 在客户端用 JDT 催化剂轮廓和这些动画生成四种饲料图标。
- `tools/jdt-media.sha256` 记录每个打包目标的 SHA-256。发布脚本从中英文首页各自遍历所有手册链接，并检查四种饲料名称。校验时可选 `--upstream` 从固定提交重算所有原始文件，可选 `--tested 路径` 对照实机加载的 JAR。
- 如需重新导入，先确认上游工作树没有本地修改，再运行 `python tools/import_jdt.py ..\JDT-upstream`。此操作会刷新资源、配方、手册和语言文件。移植版自有语言条目放在 `# GTNH` 之后。导入后重新构建。
- 不传 `--check` 的 `python tools/release.py` 会在 `dist` 生成运行包、完整源码 ZIP 和 SHA-256 校验文件。源码 ZIP 包含 Gradle Wrapper、两个测试源集、资源、文档与维护脚本，不含依赖缓存、玩家存档、启动参数或令牌。
- 仅重新生成手册可在工程根目录运行 `python -c "import sys,pathlib;sys.path.insert(0,'tools');from import_guide import build_book;build_book(pathlib.Path('../JDT-upstream/src/main/resources/assets/justdirethings'),pathlib.Path('src/main/resources/assets/justdirethings'))"`。入口为 `tools/import_guide.py`，交互场景、表格和图标在 `tools/guide_layout.py`。
- 手杖、凝胶和装备使用 [JDT 声音事件](../src/main/java/dev/jdtgtnh/JdtSounds.java) 和[只读资源包](../src/main/java/dev/jdtgtnh/client/ModernSoundPack.java)。只读取本机启动器共用资源库中匹配的音频，不在打包阶段引入 Minecraft 资源。没有现代资源时可以正常构建。

## 版本约束

GT 时间手杖通过整合包自带的 UniMixins 挂接 GregTech 5.09.54.279（2.9.3）和 5.09.54.277（2.9.2）。注入点使用原样保留的 GT 方法名，不需要额外的映射表。更换 GregTech 时，先核对 [加速逻辑](time-wand.md) 中的扣电与结算位置，检查七个 Mixin 是否加载，再执行限流测试。`timewand.enableGregTech` 只控制玩法开关，无法让不兼容的 GT 版本自动匹配。

护甲能力另有三组早期 Mixin，分别处理旧式生物追踪、史莱姆和恶魂的直接选敌、停止自主行动。通过 Forge 核心插件注册，目标阶段为 `@env(DEFAULT)`，同时写明 MCP 和 SRG 方法名。CropsNH 通过土壤注册表和作物架公开接口接入，不修改其类。

## 隔离整包测试

测试源集位于 [WorldProbe.java](../src/qa/java/dev/jdtprobe/WorldProbe.java)。它会主动创建测试世界、操作测试玩家、改动方块、抓取游戏截图和退出。**仅在单独的空白测试实例使用，普通玩家不需要安装它。**

1. 复制一份 GTNH 2.9.3 安装，使用单独的游戏目录。不要复制个人存档。先在副本的游戏目录确认正常启动，再退出游戏。测试使用简体中文、窗口 1280×700 和界面缩放 2，关掉失焦暂停。用 GuideNH 的设置关闭首次欢迎页，保证测试能直接进入手册。复测旧版 NEI 时用同一份模组和测试 JAR 在独立的 2.9.2 副本重跑。
2. 在工程目录运行 `.\gradlew.bat build -PincludeQa qaProbeJar`。将 `build/libs` 中的正式 JAR 和 `build/qa` 中以 `-qa.jar` 结尾的测试模组一并放到副本的 `mods`。测试模组额外读取实例里的 TConstruct，使用真实匠魂工具验证挖掘速度，同时对比 IC2 和 Et Futurum 设备。耕地与拾取器的测试会使用 CropsNH 的真实作物架、Avaritiaddons 的压缩箱和玩家右击操作。测试模组单独重映射，普通构建不生成此包。
3. 在副本的游戏目录新建空文件 `jdt-qa-sandbox`。只给该副本增加 Java 参数 `-Djdt.qa=JDT_trial01`。首次运行要求此名称尚未被存档和记录文件占用。测试程序使用固定种子的超平坦世界，在集成服务器和客户端分别进行检查。
4. 完成后检查游戏目录的 `JDT_trial01.txt`，末尾应包含 `FINISHED`、`failed=0` 和 `Exit`，截图位于 `screenshots`。若中途崩溃或超时，不应计作通过。更换新的运行名重试。
5. 跨进程验证用新参数 `-Djdt.qa=JDT_trial02 -Djdt.resume=JDT_trial01` 再启动。仅打开先前测试创建并留下匹配标记的世界，读取四档进度和样本库存，完成转换后退出。每个样本只应重读一次。
6. 独立服务端另用专用目录、匹配的服务端模组和相同正式 JAR 验证，不安装这个客户端测试模组。服务端 EULA 由运行者自行处理。

音效测试另加 `-Djdt.testSounds=true`。需要可用的 OpenAL 输出、非零音量和同一启动器内已安装的 1.21.x 资源。测试通过 Forge 的音源创建事件确认音调和音效。单测普通目标可用 `-Djdt.wandOnly=true`，见 [WandProbe](../src/qa/java/dev/jdtprobe/WandProbe.java)。

只复测农田、机器界面和装备可加 `-Djdt.fieldOnly=true`。需要完整的 CropsNH 和 Avaritiaddons。同时指定 `-Djdt.extraEquipment=true` 可加测[时间水晶和持续效果](../src/qa/java/dev/jdtprobe/LiveUpgradeProbe.java)。这组测试会提前退出，不能用作读档样本。详见 [FieldProbe](../src/qa/java/dev/jdtprobe/FieldProbe.java)、[GearProbe](../src/qa/java/dev/jdtprobe/GearProbe.java) 和 [UpgradeProbe](../src/qa/java/dev/jdtprobe/UpgradeProbe.java)。

仅验证供电时，在全新测试名之外同时传入 `-Djdt.powerOnly=true`。此模式跑完限流场景后退出，不做其他窗口和存档检查。常规复测不用这一项。详细的 GT 场景见 [PowerProbe](../src/qa/java/dev/jdtprobe/PowerProbe.java)、[SmelterProbe](../src/qa/java/dev/jdtprobe/SmelterProbe.java)、[LoadProbe](../src/qa/java/dev/jdtprobe/LoadProbe.java) 和 [SpecialProbe](../src/qa/java/dev/jdtprobe/SpecialProbe.java)。

跨版本验证时，在测试副本中另用 0.1.0-alpha.3 的正式包和对应测试包创建一个全新样本，正常退出后更换为这次的两个 JAR。额外传入 `-Djdt.oldSoil=true`，按步骤 5 指向旧版生成的样本，确认四档转化、机器库存、GT 加速状态和耕地里的 27 个小麦恰好释放一次。不要使用个人存档。

要附上测试记录，在工程目录执行 `python tools/collect_qa.py 游戏副本目录 JDT_trial01 JDT_trial02 --tested 副本中实际加载的正式JAR路径`。脚本只收录同一 JAR 下的完整通过记录。如另有英文测试，在命令后加 `--english JDT_en01` 可附上其界面检查摘录。用新版本重读旧样本的测试可以通过 `--upgrade JDT_migrate01` 追加到同一报告。用 `--extra-equipment JDT_equipment01` 可追加带持续效果的农场与装备检查。若首个世界截图时地形还没显示，可用 `--farm-from english` 或 `--farm-from equipment` 选取相同版本、通过校验的对应场景，来源会写入报告。脚本会更新 `docs/qa-results.txt` 和实机截图，不复制其他游戏日志、存档和账号信息。

测试涉及的物品和 GTNH 材料由程序提供，转化、熔炼和计时检查会主动调用真实服务端刻更新。测试同时覆盖成功与拒绝路径。请结合 [验证记录](verification.md) 理解每个数字所代表的范围。

### 0.1.0 的隔离测试入口

```powershell
.\gradlew.bat build -PincludeQa qaProbeJar qaDedicatedProbeJar qaLoopbackClientJar
```

所有测试都在独立游戏目录执行。只复制相应的测试 JAR 到隔离环境，目录内放置 `jdt-qa-sandbox` 标记。禁止在个人存档或公开服务器运行。普通构建不包含 dev.jdtprobe 类。

| 用途 | 使用方式 |
|---|---|
| 综合回归 | 按上文启动 qaProbeJar。ReleaseProbe 验证恢复规则，SupplyProbe 在实机里运行转化和资源检查 |
| 生存链 | 在默认配置下新建测试世界，增加 `-Djdt.journey=true`。仅用于 2.9.3，按 [JourneyProbe](../src/qa/java/dev/jdtprobe/JourneyProbe.java) 使用 RWG2_CONTINENTS、种子 5821，在和平生存模式验证四阶物料、天然晶洞、三维阶段、自然生长和首把手杖。程序代为寻找天然母岩、准备安全工作面、提供外部原料与跨维通行、加载相关区块。测试过程中不要手动移动测试角色。实际生长时间受随机刻和母岩重置影响，六小时看门狗触发不计为通过 |
| 替代母岩 | 在测试副本开启 `progression.useAmethystSubstitute`，使用新样本名和 `-Djdt.altSeed=true`，结束后还原该配置。此组单独提供凝胶和饲料 |
| 主动能力 | 综合回归自动调用 [ActiveProbe](../src/qa/java/dev/jdtprobe/ActiveProbe.java)。保持默认耗电参数，检查 20 项主动能力的装备身份、关闭状态、差 1 RF 和冷却边界。实际命中与资源核算另见 UpgradeProbe 和 GearProbe |
| P2 配置与悖论 | 新建测试世界，增加 -Djdt.p2=true。使用默认配置，等待客户端登录同步，再运行 P2Probe。仅限有 jdt-qa-sandbox 标记的隔离目录 |
| P2 模型与运动 | 新建测试世界，增加 -Djdt.visual=true。P2Visual 在 141 层搭建场景，检查截图 53～56 的盔甲、主手和隐藏状态。分别用默认资源和低粒子设置运行 |
| P2 NEI | 完整回归检查六类页面、所有升级和复合工具的 R/U、实际窗口拖入过滤槽、GuideNH 跳转和高炉工作期间的悖论场 |
| P1 专项 | 新建测试世界，增加 -Djdt.p1=true，检查 P1Probe 的机器、过滤、箭和传送门断言。完整回归中也会调用该探针 |
| P1 重启 | 完整回归正常退出后，在同一隔离目录增加 -Djdt.resume=JDT_前次样本名 和 -Djdt.p1reload=true，给 jdt.qa 指定新日志名。可同时传入 -Djdt.p1=true 复跑专项。只使用本次生成的可丢弃样本，重启时会消耗捕捉球内容 |
| 旧档连续升级 | 在独立 2.9.3 副本中，先让对应旧版的完整回归生成带 `jdt-qa-fixture.txt` 标记的存档。复制一份样本，换成 0.1.0 正式包和本次测试包，指定 `-Djdt.resume=JDT_原样本名`、`-Djdt.migration=3` 和 `-Djdt.pass=0`。对同一份副本再依次执行 `pass=1` 和 `pass=2`，每次退出后再重启，更换 `jdt.qa` 日志名。样本名和日志名只使用 ASCII 字母、数字及下划线。alpha.4 和 alpha.5 分别改用 `migration=4` 和 `migration=5`，各自使用自己的原始样本。详见 [MigrationProbe](../src/qa/java/dev/jdtprobe/MigrationProbe.java) |
| 装备实箭 | 新建测试世界，使用 -Djdt.fieldOnly=true -Djdt.extraEquipment=true，检查实际飞行、转向、穿墙、命中和药水云 |
| 负载 | 另建新测试世界，增加 `-Djdt.factory=true`，读取 FACTORY 行。统计 ServerTickEvent 开始至结束的耗时，不含刻间休眠 |
| 独立服 | 在已获 EULA 授权的测试服仅放 qaDedicatedProbeJar，世界名 JDT_P0，平坦世界，绑定 127.0.0.1 端口 25847。两个独立客户端仅放 qaLoopbackClientJar。三者均安装同一份 JDT，增加 `-Djdt.loopback=true`。在隔离服开启 ServerUtilities 的 chunk_claiming，保留白名单并仅加入 JDTOwner 和 JDTGuest。测试使用离线本机账号，禁止对外开放。三份目录同级，父目录需没有上轮 ready、finished 标记。测试服生成 ready 后客户端自动连接。检查 JDT-P0 日志、重登结果和 finished 标记。测试服会主动停机 |

每轮专服测试使用新测试世界，避免复用之前的领地和玩家物品。启动有问题时先检查白名单、握手和领地是否生效。
