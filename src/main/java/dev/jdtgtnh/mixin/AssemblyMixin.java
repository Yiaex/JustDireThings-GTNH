// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import ggfab.mte.MTEAdvAssLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = MTEAdvAssLine.class, remap = false)
public abstract class AssemblyMixin implements GtTime.Assembly {
    @Shadow private boolean stuck;

    @Override public boolean justdirethings$stuck() { return stuck; }
}
