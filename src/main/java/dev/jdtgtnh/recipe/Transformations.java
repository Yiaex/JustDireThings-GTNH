package dev.jdtgtnh.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import cpw.mods.fml.common.registry.GameRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.core.GooRule;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

public final class Transformations {
    private static final Map<Block, Entry[]> BY_BLOCK = new IdentityHashMap<>();
    private static final List<Entry> LIST = new ArrayList<>();
    public static final List<Entry> ALL = Collections.unmodifiableList(LIST);

    public static final class Entry {
        public final GooRule rule;
        public final Block from, to;
        public final int meta, key;

        private Entry(GooRule rule, Block from, int meta, Block to) {
            this.rule = rule;
            this.from = from;
            this.to = to;
            this.meta = meta;
            this.key = 31 * Block.blockRegistry.getNameForObject(from).hashCode() + meta;
        }

        public boolean apply(World world, int x, int y, int z) {
            return WorldAccess.replace(world, x, y, z, from, meta, to, 0);
        }
    }

    private Transformations() {}
    public static ItemStack display(Block b,int meta) {
        for (dev.jdtgtnh.fluid.Fluids.Liquid fluid:dev.jdtgtnh.fluid.Fluids.TYPES.values())
            if (fluid.getBlock()==b) return new ItemStack(Content.find(fluid.key+"_fluid_bucket"));
        return new ItemStack(b,1,meta);
    }

    public static int size() { return LIST.size(); }

    public static Entry find(Block block, int meta) {
        Entry[] byMeta = BY_BLOCK.get(block);
        return byMeta == null || meta < 0 || meta >= 16 ? null : byMeta[meta];
    }

    private static void add(GooRule rule, Block from, int meta, Block to) {
        if (from == null || to == null || from == Blocks.air || to == Blocks.air || meta < 0 || meta > 15
                || from.hasTileEntity(meta)) throw new IllegalStateException("Unsafe transformation " + rule);
        Entry[] byMeta = BY_BLOCK.computeIfAbsent(from, k -> new Entry[16]);
        if (byMeta[meta] != null) {
            if (byMeta[meta].rule != rule) throw new IllegalStateException("Duplicate transformation " + rule);
            return;
        }
        Entry entry = new Entry(rule, from, meta, to);
        byMeta[meta] = entry;
        LIST.add(entry);
    }

    private static boolean storage(GooRule rule, String ore, Block result) {
        boolean found = false;
        for (ItemStack stack : OreDictionary.getOres(ore)) {
            Block block = Block.getBlockFromItem(stack.getItem());
            int meta = stack.getMetadata();
            if (block == null || block == Blocks.air || meta < 0 || meta >= 16 || block.hasTileEntity(meta)) continue;
            String id = Block.blockRegistry.getNameForObject(block);
            if (id == null || !id.startsWith("gregtech:gt.blockmetal") && !id.startsWith("gregtech:gt.blockgem")) continue;
            add(rule, block, meta, result);
            found = true;
            JustDireThings.log.info("[JDT] {} uses {} metadata {}", rule, id, meta);
        }
        return found;
    }

    public static void load() {
        BY_BLOCK.clear();
        LIST.clear();
        add(GooRule.IRON, Blocks.iron_block, 0, Content.ores[0]);
        add(GooRule.GOLD, Blocks.gold_block, 0, Content.ores[1]);
        add(GooRule.DIAMOND, Blocks.diamond_block, 0, Content.ores[2]);
        if (PortConfig.dedicatedTitaniumBlock || !storage(GooRule.TITANIUM, "blockTitanium", Content.ores[3])) {
            Content.titaniumBillet.setCreativeTab(JustDireThings.TAB);
            Crafting.billet();
            add(GooRule.TITANIUM, Content.titaniumBillet, 0, Content.ores[3]);
        }
        add(GooRule.COAL, Blocks.coal_block, 0, Content.fuelOres[0]);
        add(GooRule.CHARCOAL, Content.charcoal, 0, Content.fuelOres[0]);
        storage(GooRule.CHARCOAL, "blockCharcoal", Content.fuelOres[0]);
        add(GooRule.FUEL_TWO, Content.fuelBlocks[0], 0, Content.fuelOres[1]);
        add(GooRule.FUEL_THREE, Content.fuelBlocks[1], 0, Content.fuelOres[2]);
        add(GooRule.FUEL_FOUR, Content.fuelBlocks[2], 0, Content.fuelOres[3]);
        Block amethyst = GameRegistry.findBlock("etfuturum", "budding_amethyst");
        if (PortConfig.useAmethystSubstitute || amethyst == null || amethyst.hasTileEntity(0)) {
            Content.amethystSeed.setCreativeTab(JustDireThings.TAB);
            Crafting.seed();
            amethyst = Content.amethystSeed;
        }
        add(GooRule.AMETHYST, amethyst, 0, Content.blocks.get("time_crystal_budding_block"));
        add(GooRule.RESEED, Content.blocks.get("time_crystal_block"), 0, Content.blocks.get("time_crystal_budding_block"));
        addFluid(GooRule.STABILIZE, "unstable_portal", "portal");
        addFluid(GooRule.REFINE_TWO, "unrefined_t2", "refined_t2");
        addFluid(GooRule.REFINE_THREE, "unrefined_t3", "refined_t3");
        addFluid(GooRule.REFINE_FOUR, "unrefined_t4", "refined_t4");
    }

    private static void addFluid(GooRule rule, String from, String to) {
        add(rule, Content.blocks.get(from + "_fluid_block"), 0, Content.blocks.get(to + "_fluid_block"));
    }
}
