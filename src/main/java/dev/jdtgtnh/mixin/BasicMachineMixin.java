// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MTEBasicMachine.class, remap = false)
public abstract class BasicMachineMixin {
    // First setActive is in the successful drain branch, just before ++mProgresstime.
    // GT also visits it for negative recovery ticks. TimeGrant never accelerates those.
    @Inject(method = "onPostTick", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
        target = "Lgregtech/api/interfaces/tileentity/IGregTechTileEntity;setActive(Z)V"), require = 1, allow = 1)
    private void justdirethings$paid(CallbackInfo ci) {
        GtTime.paidBasic((MTEBasicMachine) (Object) this);
    }
}
