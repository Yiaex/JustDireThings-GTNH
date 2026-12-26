package dev.jdtgtnh;

import org.apache.logging.log4j.Logger;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.recipe.Crafting;
import dev.jdtgtnh.recipe.Transformations;

@Mod(modid = JustDireThings.ID, name = "Just Dire Things GTNH", version = JustDireThings.VERSION,
    acceptedMinecraftVersions = "[1.7.10]", useMetadata = true,
    dependencies = "required-after:Forge@[10.13.4.1614,);required-after:gregtech;required-after:CoFHCore;after:etfuturum;after:NotEnoughItems;after:cropsnh")
public final class JustDireThings {
    public static final String ID = "justdirethings";
    public static final String VERSION = "0.1.0";
    public static final String PREFIX = ID + ":";
    public static Logger log;
    @Mod.Instance(ID) public static JustDireThings instance;

    public static final CreativeTabs TAB = new CreativeTabs(ID) {
        @Override public Item getTabIconItem() {
            return Item.getItemFromBlock(Content.goo[0]);
        }
    };

    @SidedProxy(clientSide = "dev.jdtgtnh.client.ClientProxy", serverSide = "dev.jdtgtnh.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        log = event.getModLog();
        PortConfig.read(event.getSuggestedConfigurationFile());
        Content.register();
        dev.jdtgtnh.gear.GearEffects.register();
        GameRegistry.registerTileEntity(GooTile.class, PREFIX + "goo");
        dev.jdtgtnh.time.TimeWand.registerEntity();
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(dev.jdtgtnh.machine.ParadoxField.class,
            "paradox_field",7,instance,64,10,false);
        GameRegistry.registerFuelHandler(Content::burnTime);
        proxy.preInit();
        log.info("[JDT] Pre-init complete on {}. {} blocks, {} standalone items.",
            event.getSide(), Content.blocks.size(), Content.items.size());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (cpw.mods.fml.common.Loader.isModLoaded("cropsnh")) dev.jdtgtnh.integration.CropsNH.register();
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, proxy);
        dev.jdtgtnh.gear.Controls.register();
        cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila","register","dev.jdtgtnh.integration.WailaProvider.register");
        proxy.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (cpw.mods.fml.common.Loader.isModLoaded("IguanaTweaksTConstruct")) {
            dev.jdtgtnh.integration.IguanaTools.registerHoes();
        }
        Crafting.load();
        Transformations.load();
        log.info("[JDT] {} blocks, {} standalone items. Goo rules: {}. Tiers: LV / MV / HV / EV.",
            Content.blocks.size(), Content.items.size(), Transformations.size());
        proxy.postInit();
    }
}
