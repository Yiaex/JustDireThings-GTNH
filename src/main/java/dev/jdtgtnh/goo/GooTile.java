package dev.jdtgtnh.goo;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.core.GooProcess;
import dev.jdtgtnh.core.GooRule;
import dev.jdtgtnh.recipe.Transformations;
import dev.jdtgtnh.world.SyncedTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

public final class GooTile extends SyncedTile implements GooProcess.Environment {
    private final GooProcess process = new GooProcess();
    // During one face check no other face is visited until the commit has finished.
    private int tx, ty, tz;
    private Transformations.Entry current;
    private int clientAge;
    private int untilProgressSync;

    public GooProcess process() { return process; }
    public int tier() {
        Block b = getBlockType();
        return b instanceof GooBlock ? ((GooBlock) b).tier : 0;
    }

    public boolean feed(ItemStack stack, boolean creative) {
        if (worldObj == null || worldObj.isRemote || stack == null || stack.stackSize <= 0
            || stack.getItem() != Content.feed || !process.feed(tier(), stack.getMetadata() + 1)) return false;
        if (!creative) stack.stackSize--;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "mob.slime.small", 0.6F, 1.35F);
        sync();
        return true;
    }

    @Override public void updateEntity() {
        if (worldObj.isRemote) {
            if (process.busy()) clientAge++;
            return;
        }
        if (!process.alive() && !process.busy()) return;
        int tier = tier();
        if (tier == 0) return;
        boolean wasLive = process.alive();
        if (untilProgressSync == 0)
            untilProgressSync = 1 + Math.floorMod(xCoord * 31 + yCoord * 13 + zCoord * 17, 60);
        boolean refresh = --untilProgressSync == 0;
        if (refresh) untilProgressSync = 60;
        if (process.tick(tier, this) != 0) {
            if (wasLive && !process.alive()) {
                worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "mob.slime.big", 0.55F, 0.45F);
            }
            sync();
        } else if (process.busy()) {
            // A timer tick changes the save, but not the block or its comparator output.
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            if (refresh) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override public boolean loaded(int side) {
        ForgeDirection dir = ForgeDirection.VALID_DIRECTIONS[side];
        tx = xCoord + dir.offsetX;
        ty = yCoord + dir.offsetY;
        tz = zCoord + dir.offsetZ;
        return WorldAccess.loaded(worldObj, tx, ty, tz);
    }

    @Override public GooRule match(int side) {
        current = Transformations.find(worldObj.getBlock(tx, ty, tz), worldObj.getBlockMetadata(tx, ty, tz));
        return current == null ? null : current.rule;
    }

    @Override public int inputKey(int side) { return current.key; }

    @Override public boolean replace(int side, GooRule rule, int key) {
        if (current == null || current.rule != rule || key != current.key) return false;
        boolean success = current.apply(worldObj, tx, ty, tz);
        if (success) worldObj.playAuxSFX(2001, tx, ty, tz, Block.getIdFromBlock(current.from) | (current.meta << 12));
        return success;
    }

    @Override public boolean exhaust() {
        return PortConfig.allowGooDeath && worldObj.rand.nextFloat() < PortConfig.deathChance;
    }

    @Override @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB.getBoundingBox(xCoord-1,yCoord-1,zCoord-1,xCoord+2,yCoord+2,zCoord+2);
    }

    public float progress(int side) {
        GooRule job = process.job(side);
        if (job == null) return 0;
        int elapsed = job.duration - process.remaining(side) + Math.min(clientAge, 60) * GooProcess.speed(tier());
        return Math.min(1F, elapsed / (float) job.duration);
    }

    @Override protected void readView(NBTTagCompound tag) {
        process.restore(tag.getIntArray("goo"));
        clientAge = 0;
    }
    @Override protected void writeView(NBTTagCompound tag) { tag.setIntArray("goo", process.save()); }
    @Override public void readFromNBT(NBTTagCompound tag) { super.readFromNBT(tag); readView(tag); }
    @Override public void writeToNBT(NBTTagCompound tag) { super.writeToNBT(tag); writeView(tag); }
}
