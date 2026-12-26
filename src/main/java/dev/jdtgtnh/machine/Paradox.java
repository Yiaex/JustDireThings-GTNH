package dev.jdtgtnh.machine;

import dev.jdtgtnh.Balance;

import dev.jdtgtnh.world.Claims;
import dev.jdtgtnh.world.BlockBatch;
import dev.jdtgtnh.world.BlockBatch.Cell;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** Snapshots include only whitelisted primitives and registry names. No vanilla/mod inventory NBT. */
public final class Paradox {
    private static int energy(boolean mob) {return (mob?Balance.MOB_RF:Balance.BLOCK_RF).get();}
    private static int fluid(boolean mob) {return (mob?Balance.MOB_MB:Balance.BLOCK_MB).get();}
    public static final int COOLDOWN=1200;
    public static final int LIMIT = 400; // quarter units
    private Paradox() {}

    // Ore dictionary registrations are extensible and may represent storage or tile data.
    private static boolean renewable(Block b,int meta) {
        return meta==0 && (b==Blocks.coal_ore || b==Blocks.iron_ore || b==Blocks.gold_ore
            || b==Blocks.diamond_ore || b==Blocks.emerald_ore || b==Blocks.lapis_ore
            || b==Blocks.redstone_ore || b==Blocks.lit_redstone_ore || b==Blocks.quartz_ore)
            && !b.hasTileEntity(meta);
    }
    static NBTTagCompound sanitize(NBTTagCompound raw) {
        int[] origin=raw.getIntArray("origin");
        NBTTagList input=raw.getTagList("cells",10), clean=new NBTTagList();
        if (origin.length!=4 || input.tagCount()>1400) return null;
        for (int i=0;i<input.tagCount();i++) {
            NBTTagCompound t=input.getCompoundTagAt(i), cell=new NBTTagCompound();
            if (!t.hasKey("x",3) || !t.hasKey("y",3) || !t.hasKey("z",3) || t.hasKey("mob")==t.hasKey("block")) continue;
            cell.setInteger("x",t.getInteger("x"));
            cell.setInteger("y",t.getInteger("y"));
            cell.setInteger("z",t.getInteger("z"));
            if (t.hasKey("mob")) {
                if (!safeMob(t.getString("mob"))) continue;
                cell.setString("mob",t.getString("mob"));
                cell.setByte("yaw",t.getByte("yaw"));
                if ("Sheep".equals(t.getString("mob"))) {
                    cell.setInteger("wool",t.getInteger("wool")&15);
                    cell.setBoolean("sheared",t.getBoolean("sheared"));
                }
            } else {
                String id=t.getString("block");
                if (!t.hasKey("meta",3) || !renewable((Block)Block.blockRegistry.getObject(id),t.getInteger("meta"))) continue;
                cell.setString("block",id);
                cell.setInteger("meta",0);
            }
            clean.appendTag(cell);
        }
        if (clean.tagCount()==0) return null;
        NBTTagCompound result=new NBTTagCompound();
        result.setIntArray("origin",origin.clone());
        result.setTag("cells",clean);
        return result;
    }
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
            if (!renewable(cell.block,cell.meta) || !Claims.permits(w,x,y,z,m.owner) || !cell.mayChange()) continue;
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
            if (!Claims.permits(w,x,y,z,m.owner) || !new Cell(w,x,y,z).mayChange()) continue;
            NBTTagCompound t=pos(m,x,y,z);
            t.setString("mob",id);
            t.setByte("yaw",(byte)Math.round(e.rotationYaw*256F/360F));
            if (e instanceof EntitySheep) {
                t.setInteger("wool",((EntitySheep)e).getFleeceColor());
                t.setBoolean("sheared",((EntitySheep)e).getSheared());
            }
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
        boolean firstMob=m.snapshot.getTagList("cells",10).getCompoundTagAt(0).hasKey("mob");
        if (n==0 || n>1400 || m.rf<energy(firstMob) || m.tank.getFluidAmount()<fluid(firstMob)) return false;
        m.restoring=n;
        m.cursor=0;
        m.restorationDelay=10;
        m.sync();
        return true;
    }
    public static int seconds(MachineTile m) {
        return m.instability<LIMIT?0:(COOLDOWN-m.vent+19)/20;
    }
    static boolean absorb(MachineTile m,net.minecraft.entity.player.EntityPlayer p) {
        net.minecraft.item.ItemStack held=p.getHeldItem();
        if (m.kind!=MachineKind.PARADOX || m.instability<LIMIT || !p.isSneaking()
                || held==null || held.stackSize<1 || held.getItem()!=dev.jdtgtnh.Content.find("time_crystal")
                || !m.canConfigure(p) || !Claims.permits(m.getWorld(),m.xCoord,m.yCoord,m.zCoord,p.getUniqueID())) return false;
        if (!p.capabilities.isCreativeMode) p.inventory.decrStackSize(p.inventory.currentItem,1);
        m.vent=Math.min(COOLDOWN-1,m.vent+200);
        m.sync();
        return true;
    }
    static void tick(MachineTile m) {
        if (m.instability>=LIMIT) {
            m.restoring=0;
            if (++m.vent>=COOLDOWN) {
                if (m.field!=null) m.field.setDead();
                m.field=null; m.instability=0; m.vent=0; m.sync();
                return;
            }
            if (m.field==null || m.field.isDead) {
                if (m.vent%20==1) {
                    ParadoxField field=new ParadoxField(m);
                    if (m.getWorld().spawnEntityInWorld(field)) m.field=field;
                }
            } else if (m.vent%5==0) m.field.updateAge(m.vent);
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
            if (m.cursor<0 || m.cursor>=cells.tagCount()) {
                m.restoring=0;
                m.markDirty();
                return;
            }
            NBTTagCompound t=cells.getCompoundTagAt(m.cursor);
            boolean mob=t.hasKey("mob");
            if (m.rf<energy(mob) || m.tank.getFluidAmount()<fluid(mob)) {
                m.restoring=0;
                m.markDirty();
                return;
            }
            int x=m.xCoord+t.getInteger("x"), y=m.yCoord+t.getInteger("y"), z=m.zCoord+t.getInteger("z");
            if (!inBounds(bounds,x,y,z)) { m.restoring=0; m.markDirty(); return; }
            if (!WorldAccess.loaded(world,x,y,z)) return;
            m.cursor++;
            m.restoring--;
            m.markDirty();
            if (!Claims.permits(world,x,y,z,m.owner) || !world.isAirBlock(x,y,z)) continue;
            Cell at=new Cell(world,x,y,z);
            if (at.block != Blocks.air) continue;
            if (t.hasKey("mob")) {
                if (m.settings.mode==1 || !at.mayChange()) continue;
                String id=t.getString("mob");
                if (!safeMob(id)) continue;
                Entity e=EntityList.createEntityByName(id,world);
                if (!(e instanceof EntityLiving)) continue;
                e.setLocationAndAngles(x+0.5,y,z+0.5,t.getByte("yaw")*360F/256,0);
                if (e instanceof EntitySheep) {
                    ((EntitySheep)e).setFleeceColor(t.getInteger("wool")&15);
                    ((EntitySheep)e).setSheared(t.getBoolean("sheared"));
                }
                if (!world.getEntitiesWithinAABB(EntityLiving.class,e.boundingBox).isEmpty()
                    || !world.checkNoEntityCollision(e.boundingBox) || !world.getCollidingBoundingBoxes(e,e.boundingBox).isEmpty()
                    || !world.spawnEntityInWorld(e)) continue;
            } else {
                if (m.settings.mode==2 || !t.hasKey("block",8) || !t.hasKey("meta",3)) continue;
                Block target=(Block)Block.blockRegistry.getObject(t.getString("block"));
                int meta=t.getInteger("meta");
                if (!renewable(target,meta)
                    || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))) continue;
                BlockBatch batch=new BlockBatch();
                batch.add(at,target,meta);
                if (!batch.commit()) continue;
            }
            m.rf-=energy(mob);
            m.drain(ForgeDirection.UNKNOWN,fluid(mob),true);
            m.instability=Math.min(LIMIT,m.instability+(mob?Balance.MOB_HEAT:Balance.BLOCK_HEAT).get());
            m.onWork();
            world.playSoundEffect(x+0.5,y+0.5,z+0.5,"mob.endermen.portal",0.5F,1.5F);
            return;
        }
    }
}
