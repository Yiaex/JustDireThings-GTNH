// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.early;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Suppress only the AI and input section. Falling, fire, damage and death still tick normally. */
@Mixin(value = EntityLivingBase.class, remap = false)
public abstract class MovementMixin {
    @Inject(method = {"isMovementBlocked()Z", "func_70610_aX()Z"}, at = @At("HEAD"), cancellable = true, require = 1)
    private void justdirethings$noAI(CallbackInfoReturnable<Boolean> result) {
        EntityLivingBase self = (EntityLivingBase)(Object)this;
        if (self instanceof EntityLiving && !self.worldObj.isRemote && self.getEntityData().getBoolean("JdtNoAI"))
            result.setReturnValue(true);
    }
}
