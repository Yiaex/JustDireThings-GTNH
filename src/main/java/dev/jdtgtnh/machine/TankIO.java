package dev.jdtgtnh.machine;

import dev.jdtgtnh.world.InventoryTile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

/** Edit a one-item copy first. Commit the tank only when the container has an exact result. */
public final class TankIO {
    private static final ForgeDirection SIDE = ForgeDirection.UNKNOWN;
    private TankIO() {}

    private static boolean output(MachineTile m) {
        return m.kind == MachineKind.FLUID_COLLECT || m.kind == MachineKind.FLUID_COLLECT_2 || m.kind == MachineKind.XP;
    }
    public static void slot(MachineTile m) {
        ItemStack held = m.getStackInSlot(0);
        if (held == null || held.stackSize != 1) return;
        ItemStack result = move(m,held,output(m));
        if (result != null) m.setInventorySlotContents(0,result);
    }

    public static boolean transfer(MachineTile m, EntityPlayer p, ItemStack held) {
        boolean out = p.isSneaking() || FluidContainerRegistry.isEmptyContainer(held);
        if (held.getItem() instanceof IFluidContainerItem) {
            out |= ((IFluidContainerItem)held.getItem()).getFluid(held) == null;
        }
        ItemStack result = move(m,held,out);
        if (result == null) return false;
        if (--held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem,result);
        else if (!p.inventory.addItemStackToInventory(result)) InventoryTile.drop(p.worldObj,p.posX,p.posY,p.posZ,result);
        p.inventory.markDirty();
        return true;
    }

    private static ItemStack move(MachineTile m, ItemStack item, boolean out) {
        ItemStack copy = item.copy();
        copy.stackSize = 1;
        if (copy.getItem() instanceof IFluidContainerItem) {
            IFluidContainerItem vessel = (IFluidContainerItem)copy.getItem();
            if (out) {
                FluidStack available = m.drain(SIDE,vessel.getCapacity(copy),false);
                if (available == null) return null;
                int accepted = vessel.fill(copy,available.copy(),true);
                if (accepted <= 0 || accepted > available.amount) return null;
                m.drain(SIDE,accepted,true);
            } else {
                FluidStack content = vessel.getFluid(copy);
                if (content == null) return null;
                int n = m.fill(SIDE,content,false);
                if (n <= 0) return null;
                FluidStack got = vessel.drain(copy,n,true);
                if (got == null || got.amount != n || !got.isFluidEqual(content)) return null;
                m.fill(SIDE,got,true);
            }
            return copy;
        }
        if (out) {
            if (m.tank.getFluid() == null || !FluidContainerRegistry.isEmptyContainer(copy)) return null;
            ItemStack result = FluidContainerRegistry.fillFluidContainer(m.tank.getFluid().copy(),copy);
            if (result == null) return null;
            FluidStack liquid = FluidContainerRegistry.getFluidForFilledItem(result);
            if (liquid == null || !liquid.isFluidEqual(m.tank.getFluid()) || m.tank.getFluidAmount() < liquid.amount) return null;
            m.drain(SIDE,liquid,true);
            return result;
        }
        FluidStack full = FluidContainerRegistry.getFluidForFilledItem(copy);
        if (full == null || m.fill(SIDE,full,false) != full.amount) return null;
        ItemStack empty = FluidContainerRegistry.drainFluidContainer(copy);
        if (empty == null) return null;
        m.fill(SIDE,full,true);
        return empty;
    }
}
