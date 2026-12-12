// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

/** Loaded by GTNH's bundled UniMixins. The release targets GT5-U 5.09.54.277. */
@LateMixin
public final class GregTechMixins implements ILateMixinLoader {
    @Override public String getMixinConfig() { return "mixins.justdirethings.gt.json"; }

    @Override public List<String> getMixins(Set<String> loadedMods) {
        return Arrays.asList("GrantMixin", "BasicMachineMixin", "MultiblockMixin", "BrickFurnaceMixin",
            "ComputationMixin", "AssemblyMixin", "AssemblySliceMixin");
    }
}
