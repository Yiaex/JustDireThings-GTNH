// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;
import cpw.mods.fml.relauncher.FMLLaunchHandler;

/** Loaded by GTNH's bundled UniMixins after mod discovery. */
@LateMixin
public final class GregTechMixins implements ILateMixinLoader {
    @Override public String getMixinConfig() { return "mixins.justdirethings.gt.json"; }

    @Override public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>(Arrays.asList("GrantMixin", "BasicMachineMixin", "MultiblockMixin",
            "BrickFurnaceMixin", "ComputationMixin", "AssemblyMixin", "AssemblySliceMixin"));
        if (FMLLaunchHandler.side().isClient() && loadedMods.contains("guidenh") && loadedMods.contains("NotEnoughItems")) {
            mixins.add("GuideRecipeMixin");
        }
        return mixins;
    }
}
