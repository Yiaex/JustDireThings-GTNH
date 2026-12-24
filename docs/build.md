# 构建与重现实机检查

本工程固定使用 Minecraft 1.7.10、Forge 10.13.4.1614、RetroFuturaGradle 2.0.5、MCP stable_12 和附带的 Gradle Wrapper。编译工具链为 JDK 17，输出 Java 8 字节码。Gradle 守护进程按 `gradle/gradle-daemon-jvm.properties` 使用 JDK 25。实际整合包可以继续用 Prism 配置的 Java 26。

## 构建可加载的模组

准备正常安装的 GTNH 2.9.3 客户端，另安装 JDK 17 与 25。Windows PowerShell 示例在工程目录中运行。

```powershell
$env:GTNH_INSTANCE = 'C:\Games\PrismLauncher\instances\GT_New_Horizons_2.9.3_Java_17-26'
.\gradlew.bat build
```

也可以传入 `-PgtnhInstance=路径`，支持实例目录或其 `.minecraft`。如果 Gradle 没找到 JDK 17，可用 `"-Porg.gradle.java.installations.paths=C:/Program Files/Java/jdk-17"` 指定实际路径。非 Windows 平台使用 `./gradlew`。

- 模组产物为 `build/libs/justdirethings-gtnh-0.1.0-alpha.5.jar`。打包时执行 `reobfJar`，不要把 `-dev.jar` 或 `-sources.jar` 装到整合包。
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

GT 时间手杖通过整合包自带的 UniMixins 挂接 GregTech 5.09.54.277。注入点使用原样保留的 GT 方法名，不需要额外的映射表。更换 GregTech 时，先核对 [加速逻辑](time-wand.md) 中的扣电与结算位置，检查七个 Mixin 是否加载，再执行限流测试。`timewand.enableGregTech` 只控制玩法开关，无法让不兼容的 GT 版本自动匹配。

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
