// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MTEBrickedBlastFurnace.class, remap = false)
public abstract class BrickFurnaceMixin {
    @Inject(method = "onPostTick", at = @At(value = "FIELD", ordinal = 0, opcode = 180,
        target = "Lgregtech/common/tileentities/machines/multi/MTEBrickedBlastFurnace;mProgresstime:I"),
        require = 1, allow = 1)
    private void justdirethings$working(CallbackInfo ci) {
        GtTime.furnace((MTEBrickedBlastFurnace) (Object) this);
    }
}
