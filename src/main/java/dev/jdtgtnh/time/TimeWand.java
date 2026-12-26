package dev.jdtgtnh.time;

import dev.jdtgtnh.Balance;

import dev.jdtgtnh.world.Claims;
import dev.jdtgtnh.core.TickBudget;
import java.util.UUID;
import cpw.mods.fml.common.registry.EntityRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.item.Vessel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

public final class TimeWand extends Vessel implements Chargeable {
    public static void register() {
        Content.item("time_wand",new TimeWand());
    }
    public static void registerEntity() {
        EntityRegistry.registerModEntity(Acceleration.class,"jdt_time_field",1,JustDireThings.instance,48,20,false);
    }
    public TimeWand(){super("time_hint",8000,"time");setFull3D();}
    @Override public int capacity(){return 100000;}

    public static boolean valid(Block b,TileEntity t) {
        return WandTargets.mode(b,t) != WandTargets.Mode.NONE;
    }

    @Override protected boolean take(ItemStack s, EntityPlayer p, World w, int x, int y, int z) {
        if (!super.take(s,p,w,x,y,z)) return false;
        JdtSounds.play(w,x,y,z,JdtSounds.FILL,1F);
        return true;
    }

    @Override public boolean onItemUseFirst(ItemStack stack,EntityPlayer p,World w,int x,int y,int z,int side,float a,float b,float c) {
        if (p.isSneaking()) {
            boolean filled = super.onItemUseFirst(stack,p,w,x,y,z,side,a,b,c);
            if (filled) JdtSounds.play(w,x,y,z,JdtSounds.FILL,1F);
            return filled;
        }
        if (w.isRemote || p instanceof FakePlayer && Balance.FAKE.get()==0 || !WorldAccess.loaded(w,x,y,z)) return false;
        Block block=w.getBlock(x,y,z);
        if (!Claims.permits(w,x,y,z,p.getUniqueID()) || block.getMaterial().isLiquid() || !w.canMineBlock(p,x,y,z) || !p.canPlayerEdit(x,y,z,side,stack)) return false;
        TileEntity tile=w.getTileEntity(x,y,z);
        if (!valid(block,tile)) { message(p,"time_unsafe"); return false; }
        if (GtTime.isGT(tile) && !GtTime.mayCast(tile,p)) { message(p,"time_gt_access"); return true; }
        Acceleration field=null;
        for (Object o:w.getEntitiesWithinAABB(Acceleration.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))) {
            Acceleration existing=(Acceleration)o;
            if (existing.isDead) continue;
            if (!WandTargets.sameBlock(existing.target,block,existing.bound,tile) || !existing.matches(tile)) { existing.setDead(); continue; }
            if (field==null) field=existing;
            else existing.setDead();
        }
        int rate=field==null?2:field.rate()*2;
        if (rate>Balance.RATE.get()) { message(p,"time_max",Balance.RATE.get()); return true; }
        if (!p.capabilities.isCreativeMode && (getEnergyStored(stack)<rate*100 || amount(stack)<rate/2)) {
            JdtSounds.play(w,x,y,z,JdtSounds.WAND,0.5F);
            message(p,"time_need",rate*100,rate/2);
            return true;
        }
        if (field==null) {
            field=new Acceleration(w);
            field.target=block;
            field.bound=tile;
            field.caster=p.getUniqueID();
            if (GtTime.isGT(tile)) {
                field.gtId=GtTime.id(tile);
                field.machine=GtTime.target(tile);
            }
            field.setPosition(x+0.5,y+0.5,z+0.5);
            if (!w.spawnEntityInWorld(field)) return false;
        } else {
            // Upstream restores half the missing duration. It does not increase the duration cap.
            field.left+=(field.total-field.left)/2;
        }
        field.data().updateObject(17,rate);
        field.data().updateObject(18,field.left);
        field.data().updateObject(19,field.total);
        if (!p.capabilities.isCreativeMode) {
            extractEnergy(stack,rate*100,false);
            drain(stack,rate/2,true);
        }
        JdtSounds.play(w,x,y,z,JdtSounds.WAND,JdtSounds.pitch(rate));
        return true;
    }

    public static final class Acceleration extends Entity {
        private static final TickBudget BUDGET=new TickBudget();
        private Block target;
        private boolean updating;
        private int total=600,left=600;
        private TileEntity bound;
        private Object machine;
        private int gtId=-1;
        private UUID caster;
        private boolean matches(TileEntity tile) {
            if (tile!=null && tile.isInvalid() || bound!=null && bound!=tile) return false;
            if (gtId < 0) return !GtTime.isGT(tile);
            if (gtId!=GtTime.id(tile) || !GtTime.permits(tile,caster)) return false;
            Object current=GtTime.target(tile);
            if (current==null || machine!=null && machine!=current) return false;
            machine=current;
            return true;
        }
        public Acceleration(World w){super(w);noClip=true;setSize(0.2F,0.2F);}
        @Override @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
        public void setPositionAndRotation2(double x,double y,double z,float yaw,float pitch,int steps) {
            // Vanilla pushes interpolated entities out of solid blocks. This marker belongs inside its block.
            setPositionAndRotation(x,y,z,0,0);
        }
        @Override protected void entityInit() {
            dataWatcher.addObject(17,2);
            dataWatcher.addObject(18,600);
            dataWatcher.addObject(19,600);
        }
        private net.minecraft.entity.DataWatcher data(){return dataWatcher;}
        public int rate() {return dataWatcher.getWatchableObjectInt(17);}
        public int duration(){return Math.max(1,dataWatcher.getWatchableObjectInt(19));}
        public int remaining(){return dataWatcher.getWatchableObjectInt(18);}
        public int seconds() {return (dataWatcher.getWatchableObjectInt(18)+19)/20;}
        @Override public void onUpdate() {
            if (worldObj.isRemote) {
                if (remaining()>0) dataWatcher.updateObject(18,remaining()-1);
                return;
            }
            int x=MathHelper.floor_double(posX),y=MathHelper.floor_double(posY),z=MathHelper.floor_double(posZ);
            if (!WorldAccess.loaded(worldObj,x,y,z)) return;
            if (updating) return;
            try {
                updating=true;
                TileEntity t=worldObj.getTileEntity(x,y,z);
                Block now=worldObj.getBlock(x,y,z);
                if (left<=0 || !Claims.permits(worldObj,x,y,z,caster) || target==null || !WandTargets.sameBlock(target,now,bound,t) || !matches(t)) {
                    setDead();
                    return;
                }
                bound=t;
                target=now;
                WandTargets.Mode mode=WandTargets.mode(now,t);
                if (mode==WandTargets.Mode.NONE) { setDead(); return; }
                if (mode==WandTargets.Mode.GT) {
                    GtTime.offer(t,rate());
                } else if (!tickExtra(mode,t,x,y,z)) {
                    setDead();
                    return;
                }
            } catch (RuntimeException | LinkageError incompatibleTile) {
                // A problematic third-party ticker cannot keep throwing on every world tick.
                setDead();
                JustDireThings.log.warn("[JDT] Stopped time acceleration for {} at {}, {}, {}",
                    Block.blockRegistry.getNameForObject(target),x,y,z,incompatibleTile);
                return;
            } finally {
                updating=false;
            }
            if (--left<=0) setDead();
            else if (left%20==0) dataWatcher.updateObject(18,left);
        }
        private boolean tickExtra(WandTargets.Mode mode,TileEntity tile,int x,int y,int z) {
            long limit=BUDGET.allowance(net.minecraft.server.MinecraftServer.getServer().getTickCounter());
            if (limit==0) return true;
            long start=System.nanoTime();
            try {
                return advance(mode,tile,x,y,z,start,limit);
            } finally {
                BUDGET.spend(System.nanoTime()-start);
            }
        }
        private boolean advance(WandTargets.Mode mode,TileEntity tile,int x,int y,int z,long start,long limit) {
            // The world provides the first tick. Each extra random tick has a 1/1365 chance.
            int extra=rate()-1;
            for (int i=0; i<extra; ++i) {
                if (mode==WandTargets.Mode.RANDOM) {
                    if (rand.nextInt(1365)!=0) continue;
                    target.updateTick(worldObj,x,y,z,worldObj.rand);
                } else {
                    if (!WandTargets.ticks(tile)) return false;
                    tile.updateEntity();
                }
                if (isDead || !WorldAccess.loaded(worldObj,x,y,z) || tile!=null && tile.isInvalid()
                    || worldObj.getTileEntity(x,y,z)!=tile) return false;
                Block now=worldObj.getBlock(x,y,z);
                if (now!=target) {
                    if (!WandTargets.sameBlock(target,now,bound,tile) || WandTargets.mode(now,tile)!=mode) return false;
                    target=now;
                }
                if (System.nanoTime()-start>=limit) break;
            }
            return true;
        }
        @Override protected void readEntityFromNBT(NBTTagCompound n) {
            bound=null;
            machine=null;
            gtId=n.hasKey("gtId") ? n.getInteger("gtId") : -1;
            caster=n.hasKey("casterHi") && n.hasKey("casterLo")
                ? new UUID(n.getLong("casterHi"),n.getLong("casterLo")) : null;
            total=Math.max(0,Math.min(20000,n.getInteger("total")));
            left=Math.max(0,Math.min(total,n.getInteger("left")));
            target=(Block)Block.blockRegistry.getObject(n.getString("block"));
            dataWatcher.updateObject(17,Integer.highestOneBit(Math.min(Balance.RATE.get(),Math.max(2,n.getInteger("rate")))));
            dataWatcher.updateObject(18,left);
            dataWatcher.updateObject(19,total);
        }
        @Override protected void writeEntityToNBT(NBTTagCompound n) {
            if (caster!=null) {
                if (gtId>=0) n.setInteger("gtId",gtId);
                n.setLong("casterHi",caster.getMostSignificantBits());
                n.setLong("casterLo",caster.getLeastSignificantBits());
            }
            n.setInteger("left",left);
            n.setInteger("total",total);
            n.setInteger("rate",rate());
            if (target!=null) n.setString("block",Block.blockRegistry.getNameForObject(target));
        }
    }
}
