// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.core.TimeGrant;
import dev.jdtgtnh.time.GtTime;
import ggfab.mte.MTEAdvAssLine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "ggfab.mte.MTEAdvAssLine$Slice", remap = false)
public abstract class AssemblySliceMixin implements GtTime.Slice {
    @Shadow @Final private MTEAdvAssLine this$0;
    @Shadow private int progress;

    @Inject(method = "tick", at = @At("HEAD"), require = 1, allow = 1)
    private void justdirethings$visit(CallbackInfo ci) {
        GtTime.visited(this$0, this);
    }

    @Override public void justdirethings$shorten(int extra) {
        progress = TimeGrant.slice(progress, extra);
    }
}
