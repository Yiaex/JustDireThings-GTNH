// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import java.lang.reflect.Constructor;
import java.util.ArrayList;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.ICraftingHandler;
import dev.jdtgtnh.JustDireThings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** GuideNH 1.3.61 looks for NEI's former single-argument constructor. */
@Pseudo
@Mixin(targets = "com.hfstudio.guidenh.integration.nei.NeiGuideNavigation", remap = false)
public abstract class GuideRecipeMixin {
    @Inject(method = "newGuiCraftingRecipe(Ljava/util/ArrayList;)Lcodechicken/nei/recipe/GuiRecipe;",
        at = @At("RETURN"), cancellable = true, require = 0)
    private static void justdirethings$openRecipe(ArrayList<ICraftingHandler> handlers,
            CallbackInfoReturnable<GuiRecipe<?>> result) {
        if (result.getReturnValue() != null || handlers == null || handlers.isEmpty()) return;
        try {
            // Match only the new signature. Older NEI builds lack RecipeOutputMatcher entirely.
            Class<?> matcher = Class.forName("codechicken.nei.recipe.RecipeOutputMatcher", false,
                GuiCraftingRecipe.class.getClassLoader());
            Constructor<GuiCraftingRecipe> ctor = GuiCraftingRecipe.class.getDeclaredConstructor(ArrayList.class, matcher);
            ctor.setAccessible(true);
            // NEI accepts null for ordinary handler ordering. Preserve GuideNH's scoped results and back stack.
            result.setReturnValue(ctor.newInstance(handlers, null));
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // Leave other NEI versions to GuideNH.
        } catch (ReflectiveOperationException | SecurityException e) {
            JustDireThings.log.warn("[JDT] Could not open GuideNH recipe in NEI", e);
        }
    }
}
