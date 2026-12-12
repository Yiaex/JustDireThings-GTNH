// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.mixin;

import dev.jdtgtnh.time.GtTime;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = {MTEBasicMachine.class, MTEMultiBlockBase.class, MTEBrickedBlastFurnace.class}, remap = false)
public abstract class GrantMixin implements GtTime.Receiver {
    @Unique private transient GtTime.Pending justdirethings$grant;

    @Override public GtTime.Pending justdirethings$getGrant() { return justdirethings$grant; }

    @Override public void justdirethings$setGrant(GtTime.Pending grant) { justdirethings$grant = grant; }
}
