package dev.jdtgtnh.world;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

public abstract class InventoryTile extends SyncedTile implements IInventory {
    protected ItemStack[] slots;
    protected InventoryTile(int size) { slots = new ItemStack[size]; }
    public static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    public static ItemStack put(IInventory target, ItemStack source, boolean checkSlots) {
        if (source == null || source.stackSize <= 0) return null;
        ItemStack rest = source.copy();
        for (int phase = 0; phase < 2; phase++) {
            for (int i = 0; i < target.getSizeInventory(); i++) {
                ItemStack here = target.getStackInSlot(i);
                if ((here == null) != (phase == 1) || here != null && !same(here, rest)) continue;
                if (checkSlots && !target.isItemValidForSlot(i, rest)) continue;
                int space = Math.min(target.getInventoryStackLimit(), rest.getMaxStackSize());
                if (here != null) space -= here.stackSize;
                if (space <= 0) continue;
                int n = Math.min(space, rest.stackSize);
                if (here == null) target.setInventorySlotContents(i, rest.splitStack(n));
                else {
                    here.stackSize += n;
                    rest.stackSize -= n;
                    target.markDirty();
                }
                if (rest.stackSize <= 0) return null;
            }
        }
        return rest;
    }

    public static void drop(World world, double x, double y, double z, ItemStack stack) {
        if (world.isRemote || stack == null || stack.stackSize <= 0) return;
        EntityItem entity = new EntityItem(world, x, y, z, stack);
        entity.delayBeforeCanPickup = 10;
        world.spawnEntityInWorld(entity);
    }

    public void spill() {
        if (worldObj == null || worldObj.isRemote) return;
        for (int i = 0; i < slots.length; ++i) {
            ItemStack stack = slots[i];
            slots[i] = null;
            drop(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, stack);
        }
        markDirty();
    }

    @Override public int getSizeInventory() { return slots.length; }
    @Override public ItemStack getStackInSlot(int i) { return i < 0 || i >= slots.length ? null : slots[i]; }
    @Override public ItemStack decrStackSize(int slot, int count) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || count <= 0) return null;
        ItemStack result = stack.stackSize <= count ? stack : stack.splitStack(count);
        if (stack == result || stack.stackSize <= 0) slots[slot] = null;
        markDirty();
        return result;
    }
    @Override public ItemStack getStackInSlotOnClosing(int slot) {
        return decrStackSize(slot, Integer.MAX_VALUE);
    }
    @Override public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slots.length) return;
        if (stack != null && stack.stackSize <= 0) stack = null;
        if (stack != null) stack.stackSize = Math.min(stack.stackSize, Math.min(stack.getMaxStackSize(), getInventoryStackLimit()));
        slots[slot] = stack;
        markDirty();
    }
    @Override public String getInventoryName() { return getBlockType().getUnlocalizedName() + ".name"; }
    @Override public boolean isCustomInventoryName() { return false; }
    @Override public int getInventoryStackLimit() { return 64; }
    @Override public boolean isUseableByPlayer(EntityPlayer who) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && who.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) { return slot >= 0 && slot < slots.length; }
    @Override public void openChest() {}
    @Override public void closeChest() {}
    @Override protected void readView(NBTTagCompound tag) {}
    @Override protected void writeView(NBTTagCompound tag) {}

    @Override public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < slots.length; ++i) {
            if (slots[i] == null || slots[i].stackSize <= 0) continue;
            NBTTagCompound item = new NBTTagCompound();
            item.setInteger("slot", i);
            slots[i].writeToNBT(item);
            list.appendTag(item);
        }
        tag.setTag("contents", list);
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NBTTagList list = tag.getTagList("contents", 10);
        slots = new ItemStack[slots.length];
        for (int i = 0; i < list.tagCount(); ++i) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getInteger("slot");
            if (slot >= 0 && slot < slots.length) slots[slot] = ItemStack.loadItemStackFromNBT(entry);
        }
    }
}
