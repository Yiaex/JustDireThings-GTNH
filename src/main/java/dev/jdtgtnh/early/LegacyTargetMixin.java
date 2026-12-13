// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.early;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.jdtgtnh.gear.GearEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The old AI writes entityToAttack directly, bypassing Forge's LivingSetAttackTargetEvent. */
@Mixin(value = EntityCreature.class, remap = false)
public abstract class LegacyTargetMixin {
    @ModifyExpressionValue(method = {"updateEntityActionState()V", "func_70626_be()V"}, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityCreature;findPlayerToAttack()Lnet/minecraft/entity/Entity;"),
        @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityCreature;func_70782_k()Lnet/minecraft/entity/Entity;")
    }, require = 1)
    private Entity justdirethings$filterTarget(Entity candidate) {
        return GearEffects.hiddenFrom((EntityCreature)(Object)this, candidate) ? null : candidate;
    }
}
