package dev.jdtgtnh.machine;

import dev.jdtgtnh.world.BlockBatch;
import dev.jdtgtnh.world.BlockBatch.Cell;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** Snapshots store relative positions and registry names only. No vanilla/mod inventory NBT. */
public final class Paradox {
    public static final int ENERGY = 250000, FLUID = 50;
    public static final int LIMIT = 400; // quarter units
    private Paradox() {}

    private static boolean safeMob(String id) {
        return "Pig".equals(id) || "Cow".equals(id) || "Chicken".equals(id) || "Sheep".equals(id)
            || "Zombie".equals(id) || "Skeleton".equals(id) || "Spider".equals(id) || "Creeper".equals(id)
            || "Enderman".equals(id) || "Blaze".equals(id) || "Slime".equals(id) || "MushroomCow".equals(id);
    }
    private static NBTTagCompound pos(MachineTile m,int x,int y,int z) {
        NBTTagCompound t=new NBTTagCompound();
        t.setInteger("x",x-m.xCoord); t.setInteger("y",y-m.yCoord); t.setInteger("z",z-m.zCoord);
        return t;
    }
    public static boolean capture(MachineTile m) {
        if (m.kind != MachineKind.PARADOX || m.getWorld().isRemote || m.restoring > 0) return false;
        World w=m.getWorld();
        NBTTagList list=new NBTTagList();
        AxisAlignedBB box=m.area();
        for (int x=(int)box.minX;x<box.maxX;x++) for (int y=(int)box.minY;y<box.maxY;y++) for (int z=(int)box.minZ;z<box.maxZ;z++) {
            if (!WorldAccess.loaded(w,x,y,z)) return false;
            if (m.settings.mode==2 || w.isAirBlock(x,y,z)) continue;
            Cell cell=new Cell(w,x,y,z);
            if (!cell.movable() || !cell.mayChange()) continue;
            NBTTagCompound t=pos(m,x,y,z);
            t.setString("block",Block.blockRegistry.getNameForObject(cell.block));
            t.setInteger("meta",cell.meta);
            list.appendTag(t);
        }
        if (m.settings.mode!=1) for (Object o:w.getEntitiesWithinAABB(EntityLiving.class,box)) {
            EntityLiving e=(EntityLiving)o;
            String id=EntityList.getEntityString(e);
            if (!safeMob(id) || e.isDead || e.isChild() || e.hasCustomNameTag() || e.ridingEntity!=null || e.riddenByEntity!=null || list.tagCount()>=1400) continue;
            int x=(int)Math.floor(e.posX), y=(int)Math.floor(e.posY), z=(int)Math.floor(e.posZ);
            if (!WorldAccess.loaded(w,x,y,z) || !new Cell(w,x,y,z).mayChange()) continue;
            NBTTagCompound t=pos(m,x,y,z);
            t.setString("mob",id);
            list.appendTag(t);
        }
        if (list.tagCount()==0) return false;
        m.snapshot=new NBTTagCompound();
        m.snapshot.setTag("cells",list);
        m.snapshot.setIntArray("origin",m.address());
        m.cursor=0;
        m.sync();
        return true;
    }
    public static int count(MachineTile m) { return m.snapshot==null ? 0 : m.snapshot.getTagList("cells",10).tagCount(); }
    private static boolean inBounds(AxisAlignedBB a,int x,int y,int z) {
        return x>=a.minX && y>=a.minY && z>=a.minZ && x<a.maxX && y<a.maxY && z<a.maxZ;
    }
    static boolean run(MachineTile m) {
        if (m.snapshot==null || !java.util.Arrays.equals(m.address(),m.snapshot.getIntArray("origin")) || m.restoring>0 || m.instability>=LIMIT) return false;
        int n=count(m);
        if (n==0 || n>1400 || m.rf<ENERGY || m.tank.getFluidAmount()<FLUID) return false;
        m.restoring=n;
        m.cursor=0;
        m.restorationDelay=10;
        m.sync();
        return true;
    }
    static void tick(MachineTile m) {
        if (m.instability>=LIMIT) {
            m.restoring=0;
            if (++m.vent>=1200) { m.instability=0; m.vent=0; m.sync(); }
            if (m.vent%80==1) m.getWorld().playSoundEffect(m.xCoord+0.5,m.yCoord+0.5,m.zCoord+0.5,"justdirethings:paradox_ambient",0.25F,1F);
            m.markDirty();
            return;
        }
        if (m.restoring<=0 || --m.restorationDelay>0) return;
        World world=m.getWorld();
        m.restorationDelay=10;
        if (m.snapshot==null || !java.util.Arrays.equals(m.address(),m.snapshot.getIntArray("origin"))) { m.restoring=0; return; }
        NBTTagList cells=m.snapshot.getTagList("cells",10);
        AxisAlignedBB bounds=m.area();
        while (m.restoring>0) {
            if (m.cursor<0 || m.cursor>=cells.tagCount() || m.rf<ENERGY || m.tank.getFluidAmount()<FLUID) {
                m.restoring=0;
                m.markDirty();
                return;
            }
            NBTTagCompound t=cells.getCompoundTagAt(m.cursor);
            int x=m.xCoord+t.getInteger("x"), y=m.yCoord+t.getInteger("y"), z=m.zCoord+t.getInteger("z");
            if (!inBounds(bounds,x,y,z)) { m.restoring=0; m.markDirty(); return; }
            if (!WorldAccess.loaded(world,x,y,z)) return;
            m.cursor++;
            m.restoring--;
            m.markDirty();
            if (!world.isAirBlock(x,y,z)) continue;
            Cell at=new Cell(world,x,y,z);
            if (at.block != Blocks.air) continue;
            if (t.hasKey("mob")) {
                if (m.settings.mode==1 || !at.mayChange()) continue;
                String id=t.getString("mob");
                if (!safeMob(id)) continue;
                Entity e=EntityList.createEntityByName(id,world);
                if (!(e instanceof EntityLiving)) continue;
                e.setPosition(x+0.5,y,z+0.5);
                if (!world.getEntitiesWithinAABB(EntityLiving.class,e.boundingBox).isEmpty()
                    || !world.checkNoEntityCollision(e.boundingBox) || !world.getCollidingBoundingBoxes(e,e.boundingBox).isEmpty()
                    || !world.spawnEntityInWorld(e)) continue;
            } else {
                if (m.settings.mode==2 || !t.hasKey("block")) continue;
                Block target=(Block)Block.blockRegistry.getObject(t.getString("block"));
                int meta=t.getInteger("meta");
                if (target==null || target==Blocks.air || !BlockBatch.allowed(target,meta)
                    || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))) continue;
                BlockBatch batch=new BlockBatch();
                batch.add(at,target,meta);
                if (!batch.commit()) continue;
            }
            m.rf-=ENERGY;
            m.drain(ForgeDirection.UNKNOWN,FLUID,true);
            m.instability++;
            m.onWork();
            world.playSoundEffect(x+0.5,y+0.5,z+0.5,"mob.endermen.portal",0.5F,1.5F);
            return;
        }
    }
}
