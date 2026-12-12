package dev.jdtgtnh.recipe;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.PortConfig;
import gregtech.api.enums.ItemList;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Resolves the 26.1 item vocabulary once, after the pack has registered its materials. */
public final class Ingredients {
    private static final Set<String> BACKPORT = new HashSet<>(Arrays.asList(
        "honey_bottle", "amethyst_shard", "end_crystal", "end_rod", "shulker_shell", "totem_of_undying",
        "elytra", "smoker", "blast_furnace", "observer", "chorus_fruit"));

    private Ingredients() {}

    public static Item named(String ref) {
        if (ref.startsWith(JustDireThings.PREFIX)) return Content.find(ref.substring(JustDireThings.PREFIX.length()));
        return (Item) Item.itemRegistry.getObject(ref);
    }

    public static ItemStack optional(String ref) {
        Item item = named(ref);
        return item == null ? null : new ItemStack(item, 1, 0);
    }

    private static ItemStack or(String name, ItemStack alternative) {
        ItemStack item = optional(name);
        return item == null ? alternative : item;
    }

    public static Object dragonBreath() {
        if (PortConfig.useDragonBreath) {
            ItemStack breath = optional("etfuturum:dragon_breath");
            if (breath != null) return breath;
        }
        return new ItemStack(Items.ghast_tear);
    }

    public static Object resolve(String ref) {
        switch (ref) {
            case "#c:dusts/redstone": return "dustRedstone";
            case "#minecraft:leaves": return "treeLeaves";
            case "#minecraft:wool": return new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE);
            case "minecraft:charcoal": return new ItemStack(Items.coal, 1, 1);
            case "minecraft:lapis_lazuli": return new ItemStack(Items.dye, 1, 4);
            case "minecraft:pufferfish": return new ItemStack(Items.fish, 1, 3);
            case "minecraft:short_grass": return new ItemStack(Blocks.tallgrass, 1, 1);
            case "minecraft:wither_skeleton_skull": return new ItemStack(Items.skull, 1, 1);
            case "minecraft:dragon_breath": return dragonBreath();
            case "minecraft:chorus_fruit": return or("etfuturum:chorus_fruit", new ItemStack(Items.ender_pearl));
            case "minecraft:calibrated_sculk_sensor": return ItemList.Sensor_EV.get(1);
            case "minecraft:sculk_shrieker": return new ItemStack(Items.ender_eye);
            case "minecraft:armor_stand": return optional("etfuturum:wooden_armorstand");
            case "minecraft:target": return new ItemStack(Blocks.redstone_block);
            case "minecraft:slime_block": return optional("etfuturum:slime");
            case "minecraft:shield": return or("battlegear2:shield.iron", new ItemStack(Items.iron_chestplate));
            case "minecraft:phantom_membrane": return new ItemStack(Content.find("membrane"));
            case "minecraft:netherite_pickaxe": return optional("justdirethings:eclipsealloy_pickaxe");
            case "minecraft:netherite_scrap": return new ItemStack(Content.metal[3]);
            case "minecraft:prismarine_shard": return or("etfuturum:prismarine_shard", new ItemStack(Items.dye, 1, 4));
            case "minecraft:kelp": return or("etfuturum:kelp", new ItemStack(Items.reeds));
            default:
                if (ref.startsWith("minecraft:") && BACKPORT.contains(ref.substring(10))) {
                    return optional("etfuturum:" + ref.substring(10));
                }
                return optional(ref);
        }
    }

    static boolean valid(Object input) {
        if (input instanceof String) return !OreDictionary.getOres((String) input).isEmpty();
        return input != null && (!(input instanceof ItemStack) || ((ItemStack) input).getItem() != null);
    }
}
