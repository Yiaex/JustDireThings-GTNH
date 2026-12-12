package dev.jdtgtnh.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

/** Bounds apply on both NBT load and server-side control changes. */
public final class Settings {
    public static final int MAX_RADIUS = 5, MAX_OFFSET = 16, MAX_INTERVAL = 1200;
    public int interval = 20, redstone, mode, amount = 1;
    public int[] radius = new int[3], offset = new int[3];
    public ItemStack[] filter = new ItemStack[9];
    public boolean blacklist, matchNBT, showArea, sneaking;
    public boolean ownerOnly = true;

    public Settings(MachineKind type) {
        if (type.swapper() || type == MachineKind.PARADOX) redstone = 3;
        if (type == MachineKind.COLLECTOR || type == MachineKind.TRANSMITTER || type == MachineKind.XP) {
            radius[0] = radius[1] = radius[2] = 3;
        }
        if (type.generator() || type.sensor()) interval = 1;
        if (type == MachineKind.XP) amount = 30;
    }
    public static int clamp(int n, int max) { return Math.max(0, Math.min(n, max)); }
    public void sanitize(MachineKind kind) {
        interval = Math.max(1, clamp(interval, MAX_INTERVAL));
        mode = clamp(mode, kind.modes() - 1);
        redstone = clamp(redstone, 3);
        amount = Math.max(1, clamp(amount, kind == MachineKind.XP ? 999 : kind.sensor() ? 15 : 64));
        for (int a = 0; a < 3; a++) {
            radius[a] = kind.area() ? clamp(radius[a], MAX_RADIUS) : 0;
            offset[a] = kind.area() ? Math.max(-MAX_OFFSET, Math.min(offset[a], MAX_OFFSET)) : 0;
        }
    }
    public boolean hasFilter() {
        for (ItemStack s : filter) if (s != null) return true;
        return false;
    }
    public boolean accepts(ItemStack sample) {
        boolean any = false;
        for (ItemStack s : filter) {
            if (s == null) continue;
            any = true;
            if (sample != null && s.getItem() == sample.getItem()
                    && (!s.getHasSubtypes() || s.getMetadata() == sample.getMetadata())
                    && (!matchNBT || ItemStack.areItemStackTagsEqual(s, sample))) return !blacklist;
        }
        return !any || blacklist;
    }

    public int span(int axis) { return 2 * radius[axis] + 1; }
    public int volume() { return span(0) * span(1) * span(2); }
    public int position(int index, int axis) {
        if (axis > 0) index /= span(0);
        if (axis > 1) index /= span(1);
        return offset[axis] - radius[axis] + Math.floorMod(index, span(axis));
    }
    public AxisAlignedBB bounds(int x, int y, int z, ForgeDirection front) {
        int ax = x + front.offsetX + position(0, 0);
        int ay = y + front.offsetY + position(0, 1);
        int az = z + front.offsetZ + position(0, 2);
        return AxisAlignedBB.getBoundingBox(ax, ay, az, ax + span(0), ay + span(1), az + span(2));
    }

    public NBTTagCompound save(boolean includeFilter) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("interval", interval);
        tag.setInteger("redstone", redstone);
        tag.setInteger("mode", mode);
        tag.setInteger("amount", amount);
        tag.setIntArray("radius", radius.clone());
        tag.setIntArray("offset", offset.clone());
        tag.setBoolean("showArea", showArea);
        tag.setBoolean("sneaking", sneaking);
        tag.setBoolean("blacklist", blacklist);
        tag.setBoolean("matchNBT", matchNBT);
        if (includeFilter) {
            NBTTagList list = new NBTTagList();
            for (int i = 0; i < filter.length; i++) if (filter[i] != null) {
                NBTTagCompound e = new NBTTagCompound();
                e.setByte("slot", (byte)i);
                filter[i].writeToNBT(e);
                list.appendTag(e);
            }
            tag.setTag("filter", list);
        }
        return tag;
    }
    public void load(MachineKind type, NBTTagCompound tag, boolean withFilter) {
        if (!tag.hasKey("interval")) return;
        interval = tag.getInteger("interval");
        redstone = tag.getInteger("redstone");
        mode = tag.getInteger("mode");
        amount = tag.getInteger("amount");
        int[] r = tag.getIntArray("radius"), o = tag.getIntArray("offset");
        if (r.length == 3) radius = r.clone();
        if (o.length == 3) offset = o.clone();
        showArea = tag.getBoolean("showArea");
        sneaking = tag.getBoolean("sneaking");
        blacklist = tag.getBoolean("blacklist");
        matchNBT = tag.getBoolean("matchNBT");
        if (withFilter) {
            filter = new ItemStack[9];
            NBTTagList list = tag.getTagList("filter", 10);
            for (int i = 0; i < Math.min(9, list.tagCount()); i++) {
                NBTTagCompound e = list.getCompoundTagAt(i);
                int slot = e.getByte("slot");
                if (slot >= 0 && slot < filter.length) filter[slot] = ItemStack.loadItemStackFromNBT(e);
            }
        }
        sanitize(type);
    }
}
