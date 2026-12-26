package dev.jdtgtnh.machine;

import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** The machine owns the timer. No area queries, block edits, or independent entity save. */
public final class ParadoxField extends Entity {
    private MachineTile source;
    public ParadoxField(World world) {
        super(world);
        noClip=true;
        setSize(0.1F,0.1F);
        ignoreFrustumCheck=true;
        renderDistanceWeight=8;
    }
    ParadoxField(MachineTile tile) {
        this(tile.getWorld());
        source=tile;
        setPosition(tile.xCoord+0.5,tile.yCoord+0.5,tile.zCoord+0.5);
        updateAge(tile.vent);
    }
    @Override @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void setPositionAndRotation2(double x,double y,double z,float yaw,float pitch,int steps) {
        setPosition(x,y,z);
    }
    @Override protected void entityInit() {dataWatcher.addObject(16,0);}
    void updateAge(int age) {dataWatcher.updateObject(16,age);}
    public int age() {return dataWatcher.getWatchableObjectInt(16);}
    public static double radius(int age) {
        return 0.65+2.35*Math.max(0,Math.min(1,Math.min(age/200.0,(Paradox.COOLDOWN-age)/400.0)));
    }
    @Override public void onUpdate() {
        if (worldObj.isRemote) return;
        if (source==null || source.isInvalid() || source.field!=this || source.instability<Paradox.LIMIT
                || !WorldAccess.loaded(worldObj,source.xCoord,source.yCoord,source.zCoord)
                || worldObj.getTileEntity(source.xCoord,source.yCoord,source.zCoord)!=source) setDead();
    }
    @Override public boolean writeToNBTOptional(NBTTagCompound tag) {return false;}
    @Override protected void readEntityFromNBT(NBTTagCompound tag) {setDead();}
    @Override protected void writeEntityToNBT(NBTTagCompound tag) {}
}
