// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MTEMultiBlockBase.class, remap = false)
public abstract class MultiblockMixin {
    @Inject(method = "incrementProgressTime", at = @At("HEAD"), require = 1, allow = 1)
    private void justdirethings$paid(CallbackInfo ci) {
        GtTime.paidMulti((MTEMultiBlockBase) (Object) this);
    }
}
