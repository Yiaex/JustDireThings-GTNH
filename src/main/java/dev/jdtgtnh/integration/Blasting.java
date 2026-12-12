package dev.jdtgtnh.integration;

import ganymedes01.etfuturum.recipes.BlastFurnaceRecipes;
import net.minecraft.item.ItemStack;

/** Explicit 100-tick blasting recipes. Raw JDT metals aren't GregTech ore tags. */
public final class Blasting {
    private Blasting() {}

    public static void add(ItemStack input, ItemStack output, float xp) {
        BlastFurnaceRecipes.smelting().addRecipe(input, output, xp);
    }
}
