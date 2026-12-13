// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.early;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.jdtgtnh.gear.GearEffects;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** These two old AIs query the world directly, without an attack target task. */
@Mixin(value = {EntitySlime.class, EntityGhast.class}, remap = false)
public abstract class DirectTargetMixin {
    @ModifyExpressionValue(method = {"updateEntityActionState()V", "func_70626_be()V"}, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getClosestVulnerablePlayerToEntity(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/EntityPlayer;"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/World;func_72856_b(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/EntityPlayer;")
    }, require = 1)
    private EntityPlayer justdirethings$filterPlayer(EntityPlayer player) {
        return GearEffects.hiddenFrom((EntityLiving)(Object)this, player) ? null : player;
    }
}
