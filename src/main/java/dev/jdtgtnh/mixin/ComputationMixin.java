// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

@Mixin(value = TTMultiblockBase.class, remap = false)
public abstract class ComputationMixin implements GtTime.Computation {
    @Shadow protected long eAvailableData;
    @Shadow protected long eRequiredData;

    @Override public long justdirethings$available() { return eAvailableData; }

    @Override public long justdirethings$required() { return eRequiredData; }
}
