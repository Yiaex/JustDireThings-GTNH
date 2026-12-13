// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.asm;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

/** Vanilla entity classes are loaded before the late GT mixins. */
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions({"dev.jdtgtnh.asm"})
@IFMLLoadingPlugin.Name("Just Dire Things equipment")
public final class EquipmentHooks implements IFMLLoadingPlugin, IEarlyMixinLoader {
    @Override public String[] getASMTransformerClass() { return new String[0]; }
    @Override public String getModContainerClass() { return null; }
    @Override public String getSetupClass() { return null; }
    @Override public String getAccessTransformerClass() { return null; }
    @Override public void injectData(Map<String,Object> data) {}
    @Override public String getMixinConfig() { return "mixins.justdirethings.equipment.json"; }
    @Override public List<String> getMixins(Set<String> loadedCoreMods) {
        return Arrays.asList("LegacyTargetMixin", "DirectTargetMixin", "MovementMixin");
    }
}
