package dev.jdtgtnh.recipe;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.fml.common.registry.GameRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.PortConfig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/** Translates generated upstream data. All substitutions are explicit, including metadata. */
public final class Crafting {
    public static final Map<String, IRecipe> REGISTERED = new LinkedHashMap<>();
    public static final List<String> UNRESOLVED = new ArrayList<>();
    private Crafting() {}

    public static void add(String id, IRecipe recipe) {
        if (REGISTERED.put(id, recipe) != null) throw new IllegalStateException("Duplicate recipe " + id);
        GameRegistry.addRecipe(recipe);
    }

    public static void load() {
        RecipeSorter.register("justdirethings:equipment", EquipmentRecipe.class, RecipeSorter.Category.SHAPED, "after:forge:shapedore");
        RecipeSorter.register("justdirethings:clean", CleanToolsRecipe.class, RecipeSorter.Category.SHAPED, "after:forge:shapedore");
        RecipeSorter.register("justdirethings:reset", ResetRecipe.class, RecipeSorter.Category.SHAPELESS, "after:forge:shapelessore");
        for (int i = 0; i < 4; ++i) {
            require(Content.PLATES[i]);
            require(Content.CIRCUITS[i]);
        }
        require("ingotTitanium");
        stage(0, Items.rotten_flesh, Blocks.dirt, Items.clay_ball, Items.sugar);
        stage(1, Items.nether_wart, Content.goo[0], Items.blaze_powder, Items.redstone);
        stage(2, Ingredients.dragonBreath(), Content.goo[1], Items.ender_pearl,
            PortConfig.useEndStone ? Blocks.end_stone : Blocks.obsidian);
        stage(3, Items.ender_eye, Content.goo[2], Blocks.soul_sand, "ingotTitanium");
        feed(0, "sugar", Items.sugar);
        feed(0, "flesh", Items.rotten_flesh);
        feed(1, "wart", Items.nether_wart);
        feed(1, "blaze", Items.blaze_powder);
        feed(2, "chorus", Ingredients.optional("etfuturum:chorus_fruit"));
        feed(2, "pearl", Items.ender_pearl);
        feed(3, "soulsand", Blocks.soul_sand);
        feed(3, "eye", Items.ender_eye);
        add("my_book_recipe_shapeless", new ShapelessOreRecipe(new ItemStack(Content.find("guide_book")),
            Content.goo[0], Items.book));
        add("membrane", new ShapelessOreRecipe(new ItemStack(Content.find("membrane")), Items.leather, Items.feather));

        JsonArray rows;
        try (InputStreamReader reader = new InputStreamReader(Crafting.class.getResourceAsStream(
            "/assets/justdirethings/recipes.json"), StandardCharsets.UTF_8)) {
            rows = new JsonParser().parse(reader).getAsJsonArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to read JDT recipe resource", ex);
        }
        for (JsonElement row : rows) {
            JsonObject json = row.getAsJsonObject();
            String name = json.get("name").getAsString();
            if (name.startsWith("gooblock_tier")) continue;
            try {
                convert(name, json);
            } catch (MissingInput ex) {
                String message = name + " needs " + ex.getMessage();
                JustDireThings.log.warn("[JDT] Skipped recipe: {}", message);
                UNRESOLVED.add(message);
            }
        }
        JustDireThings.log.info("[JDT] {} crafting recipes, {} unresolved inputs", REGISTERED.size(), UNRESOLVED.size());
    }

    private static void require(String ore) {
        if (!Ingredients.valid(ore)) throw new IllegalStateException("[JDT] Missing GTNH stage material " + ore);
    }

    private static void stage(int i, Object side, Object center, Object corner, Object bottom) {
        add("gooblock_tier" + (i + 1), new ShapedOreRecipe(new ItemStack(Content.goo[i]),
            "PCP", "SGS", "FBF", 'P', Content.PLATES[i], 'C', Content.CIRCUITS[i],
            'S', side, 'G', center, 'F', corner, 'B', bottom));
    }

    private static void feed(int i, String suffix, Object food) {
        if (food == null) {
            JustDireThings.log.warn("[JDT] Missing alternative food {} at {}", suffix, Content.STAGES[i]);
            return;
        }
        Content.feed.registerFood(food);
        add("feed_" + suffix, new ShapelessOreRecipe(new ItemStack(Content.feed, 4, i),
            Content.PLATES[i], food, food, food, food));
    }

    static void billet() {
        add("billet", new ShapedOreRecipe(new ItemStack(Content.titaniumBillet),
            "TTT", "TTT", "TTT", 'T', "ingotTitanium"));
    }

    static void seed() {
        require("blockAmethyst");
        add("seed", new ShapelessOreRecipe(new ItemStack(Content.amethystSeed), "blockAmethyst", "ingotTitanium"));
    }

    private static final class MissingInput extends RuntimeException {
        MissingInput(String ref) { super(ref); }
    }

    private static Object ingredient(JsonElement json) {
        String ref = json.getAsString();
        Object input = Ingredients.resolve(ref);
        if (!Ingredients.valid(input)) throw new MissingInput(ref);
        return input;
    }

    private static void convert(String name, JsonObject row) {
        String type = row.get("type").getAsString();
        if (type.equals("goospread") || type.equals("fluiddrop")) return;
        if (type.equals("ability") || type.equals("paxel") || type.equals("smithing_transform")) {
            EquipmentRecipe.load(name, row);
            return;
        }
        JsonObject result = row.getAsJsonObject("result");
        String id = result.get("id").getAsString();
        Item item = id.equals("minecraft:charcoal") ? Items.coal : Ingredients.named(id);
        if (item == null) throw new MissingInput(id);
        int count = result.has("count") ? result.get("count").getAsInt() : 1;
        ItemStack output = new ItemStack(item, count, id.equals("minecraft:charcoal") ? 1 : 0);
        if (type.equals("blasting")) {
            if (!cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) throw new MissingInput("Et Futurum blast furnace");
            dev.jdtgtnh.integration.Blasting.add((ItemStack) ingredient(row.get("ingredient")), output,
                row.get("experience").getAsFloat());
            return;
        }
        if (type.equals("smelting")) {
            GameRegistry.addSmelting((ItemStack) ingredient(row.get("ingredient")), output,
                row.get("experience").getAsFloat());
            return;
        }
        List<Object> args = new ArrayList<>();
        if (type.equals("crafting_shaped")) {
            for (JsonElement line : row.getAsJsonArray("pattern")) args.add(line.getAsString());
            for (Map.Entry<String, JsonElement> key : row.getAsJsonObject("key").entrySet()) {
                args.add(key.getKey().charAt(0));
                args.add(ingredient(key.getValue()));
            }
            if (name.equals("upgrade_instabreak")) add(name, new CleanToolsRecipe(output, args.toArray()));
            else add(name, new ShapedOreRecipe(output, args.toArray()));
        } else if (type.equals("crafting_shapeless")) {
            if (name.endsWith("_nbtclear")) {
                add(name, new ResetRecipe(output));
                return;
            }
            for (JsonElement input : row.getAsJsonArray("ingredients")) args.add(ingredient(input));
            add(name, new ShapelessOreRecipe(output, args.toArray()));
        } else {
            throw new IllegalStateException("Unexpected recipe " + name);
        }
    }

    private static final class CleanToolsRecipe extends ShapedOreRecipe {
        CleanToolsRecipe(ItemStack out, Object[] args) { super(out, args); }
        @Override public boolean matches(InventoryCrafting grid, World world) {
            if (!super.matches(grid, world)) return false;
            Item pick = Content.find("eclipsealloy_pickaxe");
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (s != null && s.getItem() == pick && (s.getMetadata() != 0 || s.hasTagCompound())) return false;
            }
            return true;
        }
    }

    /** Only clear machine settings. A stack carrying items, energy or fluids must be emptied first. */
    private static final class ResetRecipe extends ShapelessOreRecipe {
        ResetRecipe(ItemStack out) { super(out, out.copy()); }
        @Override public boolean matches(InventoryCrafting grid, World world) {
            if (!super.matches(grid, world)) return false;
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (s == null || !s.hasTagCompound()) continue;
                return s.getTagCompound().hasKey("JdtSettings") && s.getTagCompound().getKeySet().size() == 1;
            }
            return false;
        }
    }
}
