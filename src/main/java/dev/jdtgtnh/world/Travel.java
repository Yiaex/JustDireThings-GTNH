package dev.jdtgtnh.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;

/** Destinations are written by the server only. A dimension change never constructs a vanilla portal. */
public final class Travel {
    private Travel() {}
    public static NBTTagCompound location(Entity e) { return position(e.worldObj,e.posX,e.posY,e.posZ); }
    public static NBTTagCompound position(World w,double x,double y,double z) {
        NBTTagCompound t=new NBTTagCompound();
        t.setInteger("dim",w.provider.dimensionId);
        t.setDouble("x",x); t.setDouble("y",y); t.setDouble("z",z);
        return t;
    }
    public static boolean valid(NBTTagCompound t) {
        if (t==null || !t.hasKey("dim",3) || !t.hasKey("x",6) || !t.hasKey("y",6) || !t.hasKey("z",6)) return false;
        return Math.abs(t.getDouble("x"))<29999800 && Math.abs(t.getDouble("z"))<29999800
            && t.getDouble("y")>=0 && t.getDouble("y")<=256;
    }
    public static String display(NBTTagCompound t) {
        return !valid(t)?"—":"DIM "+t.getInteger("dim")+"   "+MathHelper.floor_double(t.getDouble("x"))+
            ", "+MathHelper.floor_double(t.getDouble("y"))+", "+MathHelper.floor_double(t.getDouble("z"));
    }
    public static WorldServer loaded(NBTTagCompound n) {
        if (!valid(n)) return null;
        WorldServer w=DimensionManager.getWorld(n.getInteger("dim"));
        return w!=null && WorldAccess.loaded(w,MathHelper.floor_double(n.getDouble("x")),MathHelper.floor_double(n.getDouble("y")),
            MathHelper.floor_double(n.getDouble("z")))?w:null;
    }
    public static boolean fits(World w,Entity e,double x,double y,double z) {
        if (y<0 || y+e.height>w.getHeight() || !WorldAccess.loaded(w,MathHelper.floor_double(x),MathHelper.floor_double(y),MathHelper.floor_double(z))) return false;
        double r=e.width/2;
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(x-r,y+0.001,z-r,x+r,y+e.height,z+r);
        return w.getCollidingBoundingBoxes(e,box).isEmpty() && !w.isAnyLiquid(box);
    }

    public static boolean move(Entity e,NBTTagCompound pos,boolean visitSaved) {
        if (e==null || e.worldObj.isRemote || e.isDead || e instanceof FakePlayer || e.ridingEntity!=null || e.riddenByEntity!=null || !valid(pos)) return false;
        int dimension=pos.getInteger("dim");
        if (dimension!=e.dimension && !(e instanceof EntityPlayerMP)) return false;
        if (!DimensionManager.isDimensionRegistered(dimension)) return false;
        double x=pos.getDouble("x"), y=pos.getDouble("y"), z=pos.getDouble("z");
        WorldServer world=DimensionManager.getWorld(dimension);
        if (visitSaved && e instanceof EntityPlayerMP) {
            if (world==null) world=MinecraftServer.getServer().worldServerForDimension(dimension);
            if (world!=null && world.provider.dimensionId==dimension)
                // In a dimension without players provideChunk can hand back an empty placeholder.
                world.theChunkProviderServer.loadChunk(MathHelper.floor_double(x)>>4,MathHelper.floor_double(z)>>4);
        }
        if (world==null || world.provider.dimensionId!=dimension) return false;
        double yy=y;
        while (yy<y+4 && !fits(world,e,x,yy,z)) ++yy;
        if (yy>=y+4) return false;
        if (e instanceof EntityPlayerMP) {
            EntityPlayerMP p=(EntityPlayerMP)e;
            if (p.dimension!=dimension) {
                int previous=p.dimension;
                final double height=yy;
                final WorldServer target=world;
                MinecraftServer.getServer().getConfigurationManager().transferPlayerToDimension(p,dimension,new Teleporter(target) {
                    @Override public void placeInPortal(Entity traveler,double ox,double oy,double oz,float yaw) {
                        traveler.setLocationAndAngles(x,height,z,traveler.rotationYaw,traveler.rotationPitch);
                    }
                });
                if (p.worldObj!=world || p.dimension!=dimension) return false;
                // Vanilla's special return-from-End path omits the spawn for a custom destination.
                if (previous==1 && !world.playerEntities.contains(p)) {
                    p.setLocationAndAngles(x,yy,z,p.rotationYaw,p.rotationPitch);
                    world.spawnEntityInWorld(p);
                    world.updateEntityWithOptionalForce(p,false);
                }
            }
            p.setPositionAndUpdate(x,yy,z);
        } else {
            if (e instanceof EntityPlayer || e.worldObj!=world) return false;
            e.setPosition(x,yy,z);
        }
        e.fallDistance=0;
        e.motionX=0; e.motionY=0; e.motionZ=0;
        e.velocityChanged=true;
        world.playSoundEffect(x,yy,z,"mob.endermen.portal",0.8F,1.1F);
        return true;
    }
}
