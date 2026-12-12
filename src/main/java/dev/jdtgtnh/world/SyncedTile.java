package dev.jdtgtnh.world;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

public abstract class SyncedTile extends TileEntity {
    public final void sync() {
        markDirty();
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** Explicit render payload. Never send inventories, filters, owner data or saved world snapshots. */
    protected abstract void writeView(NBTTagCompound tag);
    protected abstract void readView(NBTTagCompound tag);

    @Override public Packet getDescriptionPacket() {
        NBTTagCompound data = new NBTTagCompound();
        writeView(data);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, data);
    }

    @Override @SideOnly(Side.CLIENT)
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readView(packet.getNbtCompound());
        if (worldObj != null) worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }
}
