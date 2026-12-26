package dev.jdtgtnh.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

/** Bounds apply on both NBT load and server-side control changes. */
public final class Settings {
    public static final int MAX_SIZE = 11, MAX_OFFSET = 16, MAX_INTERVAL = 1200;
    public int interval = 20, redstone, mode, amount = 1;
    public int[] size = {1, 1, 1}, offset = new int[3];
    public ItemStack[] filter = new ItemStack[9];
    public boolean blacklist, matchNBT, showArea, sneaking;
    public boolean displayPlayer;
    public int displaySlot;
    public boolean ownerOnly = true;
    public int compare, delay=10, hold=20, target, liquid;
    public boolean strong, damage, left, showActor, particles=true, orbs=true, discharge, balance;
    public boolean passes(int n) {
        return compare==1?n>amount:compare==2?n<amount:compare==3?n==amount:n>=amount;
    }
    public boolean acceptsMob(net.minecraft.entity.EntityLivingBase mob) {
        if (!mob.isEntityAlive()) return false;
        String id=net.minecraft.entity.EntityList.getEntityString(mob);
        boolean any=false;
        for (ItemStack sample:filter) {
            if (sample==null || !(sample.getItem() instanceof dev.jdtgtnh.item.Creatures.Catcher)
                    || !sample.hasTagCompound() || !sample.getTagCompound().hasKey("JdtCreature",10)) continue;
            any=true;
            NBTTagCompound data=sample.getTagCompound().getCompoundTag("JdtCreature");
            if (!data.getString("id").equals(id)) continue;
            if (matchNBT) {
                NBTTagCompound actual=new NBTTagCompound();
                mob.writeToNBT(actual);
                if (!variant(data).equals(variant(actual))) continue;
            }
            return !blacklist;
        }
        return !any || blacklist;
    }
    private static NBTTagCompound variant(NBTTagCompound data) {
        NBTTagCompound out=new NBTTagCompound();
        for (String key:new String[]{"Color","Variant","Type","CatType","SkeletonType","HorseType","Profession","RabbitType","IsBaby","IsVillager","Size","CustomName"})
            if (data.hasKey(key)) out.setTag(key,data.getTag(key).copy());
        out.setBoolean("child",data.getInteger("Age")<0);
        return out;
    }

    public Settings(MachineKind type) {
        if (type.swapper() || type == MachineKind.PARADOX) redstone = 3;
        if (type == MachineKind.COLLECTOR || type == MachineKind.TRANSMITTER || type == MachineKind.XP) {
            size[0] = size[1] = size[2] = 7;
        }
        if (type.generator() || type.sensor() || type == MachineKind.COLLECTOR) interval = 1;
        if (type == MachineKind.XP) amount = 30;
    }
    public static int clamp(int n, int max) { return Math.max(0, Math.min(n, max)); }
    public void sanitize(MachineKind kind) {
        interval = Math.max(1, clamp(interval, MAX_INTERVAL));
        mode = clamp(mode, kind.modes() - 1);
        redstone = clamp(redstone, 3);
        amount = Math.max(kind.sensor()?0:1, clamp(amount, kind == MachineKind.XP || kind.sensor() ? 999 : 64));
        compare=clamp(compare,3); delay=clamp(delay,200); hold=Math.max(1,clamp(hold,1200));
        target=clamp(target,5); liquid=clamp(liquid,2);
        for (int a = 0; a < 3; a++) {
            size[a] = kind.area() ? Math.max(1, clamp(size[a], MAX_SIZE)) : 1;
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
                    && (!damage && !s.getHasSubtypes() || s.getMetadata() == sample.getMetadata())
                    && (!matchNBT || ItemStack.areItemStackTagsEqual(s, sample))) return !blacklist;
        }
        return !any || blacklist;
    }

    public int span(int axis) { return size[axis]; }
    public int volume() { return span(0) * span(1) * span(2); }
    public int position(int index, int axis) {
        if (axis > 0) index /= span(0);
        if (axis > 1) index /= span(1);
        // For an even size the extra block is on the positive side (2 covers 0 and +1).
        return offset[axis] - (span(axis) - 1) / 2 + Math.floorMod(index, span(axis));
    }
    public AxisAlignedBB bounds(int x, int y, int z, ForgeDirection front) {
        int ax = x + front.offsetX + position(0, 0);
        int ay = y + front.offsetY + position(0, 1);
        int az = z + front.offsetZ + position(0, 2);
        return AxisAlignedBB.getBoundingBox(ax, ay, az, ax + span(0), ay + span(1), az + span(2));
    }

    public NBTTagCompound save(boolean includeFilter) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("compare",compare);
        tag.setInteger("delay",delay);
        tag.setInteger("hold",hold);
        tag.setInteger("target",target);
        tag.setInteger("liquid",liquid);
        tag.setBoolean("strong",strong);
        tag.setBoolean("displayPlayer",displayPlayer);
        tag.setInteger("displaySlot",displaySlot);
        tag.setBoolean("showActor",showActor);
        tag.setBoolean("damage",damage);
        tag.setBoolean("left",left);
        tag.setBoolean("particles",particles);
        tag.setBoolean("orbs",orbs);
        tag.setBoolean("discharge",discharge);
        tag.setBoolean("balance",balance);
        tag.setInteger("interval", interval);
        tag.setInteger("redstone", redstone);
        tag.setInteger("mode", mode);
        tag.setInteger("amount", amount);
        tag.setIntArray("size", size.clone());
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
        compare=tag.getInteger("compare");
        delay=tag.hasKey("delay")?tag.getInteger("delay"):10;
        hold=tag.hasKey("hold")?tag.getInteger("hold"):20;
        target=tag.getInteger("target");
        liquid=tag.getInteger("liquid");
        strong=tag.getBoolean("strong");
        displayPlayer=tag.getBoolean("displayPlayer");
        displaySlot=clamp(tag.getInteger("displaySlot"),8);
        showActor=tag.getBoolean("showActor");
        damage=tag.getBoolean("damage");
        left=tag.getBoolean("left");
        particles=!tag.hasKey("particles") || tag.getBoolean("particles");
        orbs=!tag.hasKey("orbs") || tag.getBoolean("orbs");
        discharge=tag.getBoolean("discharge");
        balance=tag.getBoolean("balance");
        interval = tag.getInteger("interval");
        redstone = tag.getInteger("redstone");
        mode = tag.getInteger("mode");
        amount = tag.getInteger("amount");
        if ((type==MachineKind.CLICKER || type==MachineKind.CLICKER_2) && mode==5 && !tag.hasKey("left")) {mode=3;left=true;}
        int[] lengths = tag.getIntArray("size"), o = tag.getIntArray("offset");
        if (lengths.length == 3) size = lengths.clone();
        else {
            // Before alpha.4 the same settings tag on tiles, wrenches and copies held radii.
            int[] r = tag.getIntArray("radius");
            if (r.length == 3) for (int a = 0; a < 3; a++) size[a] = 2 * clamp(r[a], MAX_SIZE / 2) + 1;
        }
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
