package dev.jdtgtnh;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import dev.jdtgtnh.goo.FeedItem;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.time.Crystals;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.goo.GooBlock;
import dev.jdtgtnh.goo.ClusterBlock;

public final class Content {
    public static final String[] METALS = {"ferricore", "blazegold", "celestigem", "eclipsealloy"};
    public static final String[] STAGES = {"LV", "MV", "HV", "EV"};
    public static final String[] PLATES = {"plateSteel", "plateAluminium", "plateStainlessSteel", "plateTitanium"};
    public static final String[] CIRCUITS = {"circuitBasic", "circuitGood", "circuitAdvanced", "circuitData"};
    public static final int[] BURN = {4800, 14400, 43200, 129600};
    public static final Map<String, Block> blocks = new LinkedHashMap<>();
    public static final Map<String, Item> items = new LinkedHashMap<>();
    private static final Map<Item, Integer> FUELS = new IdentityHashMap<>();
    public static final GooBlock[] goo = new GooBlock[4];
    public static final Item[] metal = new Item[4], raw = new Item[4], fuel = new Item[4];
    public static final Block[] metalBlocks = new Block[4], fuelBlocks = new Block[4];
    public static final ClusterBlock[] ores = new ClusterBlock[4], fuelOres = new ClusterBlock[4];
    public static final FeedItem feed = new FeedItem();
    public static Block charcoal, pattern;
    public static Block titaniumBillet, amethystSeed;
    private Content() {}

    public static String path(String id) {
        return JustDireThings.PREFIX + id;
    }

    public static String blockPath(String id) {
        return JustDireThings.PREFIX + id;
    }

    public static <T extends Item> T item(String id, T item) {
        return item(id, item, id);
    }

    public static <T extends Item> T item(String id, T item, String icon) {
        if (items.containsKey(id) || blocks.containsKey(id)) throw new IllegalStateException(id);
        item.setUnlocalizedName("justdirethings." + id).setCreativeTab(JustDireThings.TAB);
        if (icon != null) item.setTextureName(path(icon));
        GameRegistry.registerItem(item, id);
        items.put(id, item);
        return item;
    }

    public static <T extends Block> T block(String id, T block) {
        if (blocks.containsKey(id) || items.containsKey(id)) throw new IllegalStateException(id);
        block.setUnlocalizedName("justdirethings." + id).setTextureName(blockPath(id)).setCreativeTab(JustDireThings.TAB);
        GameRegistry.registerBlock(block, id);
        blocks.put(id, block);
        return block;
    }

    public static Item find(String id) {
        Block block = blocks.get(id);
        return block == null ? items.get(id) : Item.getItemFromBlock(block);
    }

    public static int burnTime(ItemStack input) {
        if (input != null && input.getItem() instanceof dev.jdtgtnh.item.Canisters.Fuel)
            return dev.jdtgtnh.item.Canisters.value(input) >= 200 ? 200 : 0;
        Integer value = input == null ? null : FUELS.get(input.getItem());
        return value == null ? 0 : value;
    }

    private static Block solid(String name, boolean metal) {
        Block b = new Block(metal ? Material.iron : Material.rock) {};
        b.setHardness(metal ? 4F : 2F).setResistance(6F)
            .setStepSound(metal ? Block.soundTypeMetal : Block.soundTypeStone);
        b.setHarvestLevel("pickaxe", 1);
        return block(name, b);
    }

    static void register() {
        pattern=block("goopatternblock",new dev.jdtgtnh.goo.PatternBlock()).setCreativeTab(null);
        item("goo_feed", feed, null);
        item("guide_book", new Item() {
            @Override public ItemStack onItemRightClick(ItemStack book, net.minecraft.world.World world,
                net.minecraft.entity.player.EntityPlayer reader) {
                if (world.isRemote) JustDireThings.proxy.openGuide(reader);
                return book;
            }
        }, null).setTextureName("minecraft:book_written").setMaxStackSize(1);
        item("membrane", new Item(), null).setTextureName("minecraft:leather");
        for (int i = 0; i < 4; i++) {
            String name = METALS[i];
            int tier = i + 1;
            goo[i] = block("gooblock_tier" + tier, new GooBlock(tier));
            metal[i] = item(name + (i == 2 ? "" : "_ingot"), new Item());
            raw[i] = i == 2 ? metal[i] : item("raw_" + name, new Item());
            fuel[i] = item("coal_t" + tier, new Fluids.Reagent());
            fuelBlocks[i] = solid("coalblock_t" + tier, false);
            metalBlocks[i] = solid(name + "_block", true);
            ores[i] = block("raw_" + name + "_ore", new ClusterBlock(raw[i]));
            fuelOres[i] = block("raw_coal_t" + tier + "_ore", new ClusterBlock(fuel[i]));
            FUELS.put(fuel[i], BURN[i]);
            FUELS.put(Item.getItemFromBlock(fuelBlocks[i]), 10 * BURN[i]);
        }
        Fluids.register();
        Crystals.register();
        dev.jdtgtnh.time.TimeWand.register();
        Gear.register();
        dev.jdtgtnh.item.Portals.register();
        dev.jdtgtnh.item.MotionWand.register();
        dev.jdtgtnh.item.Creatures.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(item("totem_of_death_recall",new dev.jdtgtnh.item.Recall()));
        dev.jdtgtnh.item.Canisters.register();
        dev.jdtgtnh.machine.MachineKind.register();
        charcoal = solid("charcoal", false);
        FUELS.put(Item.getItemFromBlock(charcoal), 16000);
        titaniumBillet = solid("titanium_billet", true).setTextureName("minecraft:iron_block").setCreativeTab(null);
        amethystSeed = solid("amethyst_seed", false).setTextureName(path("time_crystal_budding_block_state_0")).setCreativeTab(null);
    }
}
