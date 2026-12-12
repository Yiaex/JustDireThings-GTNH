package dev.jdtgtnh.energy;

import cofh.api.energy.IEnergyContainerItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** FE costs in upstream data use 1:1 RF in this port. No conversion back to EU. */
public interface Chargeable extends IEnergyContainerItem {
    int capacity();

    @Override default int getMaxEnergyStored(ItemStack stack) { return capacity(); }

    @Override default int getEnergyStored(ItemStack stack) {
        return stack != null && stack.hasTagCompound()
            ? Math.min(capacity(), Math.max(0, stack.getTagCompound().getInteger("JdtRF"))) : 0;
    }

    @Override default int receiveEnergy(ItemStack stack, int budget, boolean simulate) {
        if (stack == null || budget <= 0) return 0;
        int have = getEnergyStored(stack);
        int moved = Math.min(budget, capacity() - have);
        if (moved > 0 && !simulate) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            stack.getTagCompound().setInteger("JdtRF", have + moved);
        }
        return moved;
    }

    @Override default int extractEnergy(ItemStack stack, int budget, boolean simulate) {
        int have = getEnergyStored(stack);
        int moved = Math.max(0, Math.min(have, budget));
        if (!simulate && moved > 0) stack.getTagCompound().setInteger("JdtRF", have - moved);
        return moved;
    }

    default double fractionEmpty(ItemStack stack) {
        return capacity() <= 0 ? 1.0 : 1.0 - getEnergyStored(stack) / (double) capacity();
    }
}
