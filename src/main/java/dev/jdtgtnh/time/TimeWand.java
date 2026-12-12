package dev.jdtgtnh.time;

import java.util.UUID;
import cpw.mods.fml.common.registry.EntityRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.goo.SoilBlock;
import dev.jdtgtnh.item.Vessel;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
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
        if (GtTime.isGT(t)) return GtTime.target(t) != null;
        if (t instanceof GooTile || t!=null && t.getClass()==TileEntityFurnace.class) return true;
        if (t instanceof MachineTile) {
            MachineKind k=((MachineTile)t).kind;
            return !k.swapper() && k!=MachineKind.PARADOX && k!=MachineKind.HOLDER && k!=MachineKind.ACCESSOR
                && k!=MachineKind.TRANSMITTER && k!=MachineKind.XP && !k.sensor();
        }
        if (t!=null && !(t instanceof SoilBlock.Storage)) return false;
        return b instanceof Crystals.Budding || b instanceof SoilBlock || b instanceof BlockCrops
            || b==Blocks.cactus || b==Blocks.reeds || b==Blocks.nether_wart || b==Blocks.sapling || b==Blocks.cocoa
            || b==Blocks.pumpkin_stem || b==Blocks.melon_stem;
    }

    @Override public boolean onItemUseFirst(ItemStack stack,EntityPlayer p,World w,int x,int y,int z,int side,float a,float b,float c) {
        if (p.isSneaking()) return super.onItemUseFirst(stack,p,w,x,y,z,side,a,b,c);
        if (w.isRemote || p instanceof FakePlayer || !WorldAccess.loaded(w,x,y,z)) return false;
        Block block=w.getBlock(x,y,z);
        if (block.getMaterial().isLiquid() || !w.canMineBlock(p,x,y,z) || !p.canPlayerEdit(x,y,z,side,stack)) return false;
        TileEntity tile=w.getTileEntity(x,y,z);
        if (!valid(block,tile)) { message(p,"time_unsafe"); return false; }
        if (GtTime.isGT(tile) && !GtTime.mayCast(tile,p)) { message(p,"time_gt_idle"); return true; }
        Acceleration field=null;
        for (Object o:w.getEntitiesWithinAABB(Acceleration.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))) {
            Acceleration existing=(Acceleration)o;
            if (existing.isDead) continue;
            if (existing.target!=block || !existing.matches(tile)) { existing.setDead(); continue; }
            if (field==null) field=existing;
            else existing.setDead();
        }
        int rate=field==null?2:field.rate()*2;
        if (rate>256) { message(p,"time_max"); return true; }
        if (!p.capabilities.isCreativeMode && (getEnergyStored(stack)<rate*100 || amount(stack)<rate/2)) {
            message(p,"time_need",rate*100,rate/2);
            return true;
        }
        if (field==null) {
            field=new Acceleration(w);
            field.target=block;
            field.bound=tile;
            if (GtTime.isGT(tile)) {
                field.gtId=GtTime.id(tile);
                field.caster=p.getUniqueID();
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
        w.playSoundEffect(x+0.5,y+0.5,z+0.5,"note.pling",0.6F,0.6F+Integer.numberOfTrailingZeros(rate)*0.15F);
        return true;
    }

    public static final class Acceleration extends Entity {
        private Block target;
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
                if ((ticksExisted%4)==0) worldObj.spawnParticle("enchantmenttable",posX,posY+0.45,posZ,rand.nextDouble()-0.5,0.15,rand.nextDouble()-0.5);
                return;
            }
            int x=MathHelper.floor_double(posX),y=MathHelper.floor_double(posY),z=MathHelper.floor_double(posZ);
            if (!WorldAccess.loaded(worldObj,x,y,z)) return;
            TileEntity t=worldObj.getTileEntity(x,y,z);
            if (left<=0 || target==null || worldObj.getBlock(x,y,z)!=target || !valid(target,t) || !matches(t)) {
                setDead();
                return;
            }
            bound=t;
            if (GtTime.isGT(t)) {
                // Never route a GT block through the extra tile tick path, even if the device is idle.
                GtTime.offer(t,rate());
            } else {
                // The world supplies one tick. Limit expensive bursts in batches of four.
                int n=rate()-1;
                long start=System.nanoTime();
                for (int i=0;i<n;i++) {
                    if (i!=0 && i%4==0 && System.nanoTime()-start>=1_000_000L) break;
                    if (worldObj.getBlock(x,y,z)!=target || worldObj.getTileEntity(x,y,z)!=t || t!=null && t.isInvalid()) {
                        setDead();
                        return;
                    }
                    if (t!=null && t.canUpdate()) t.updateEntity();
                    else if (rand.nextInt(1365)==0) target.updateTick(worldObj,x,y,z,rand);
                }
            }
            if (--left<=0) setDead();
            else if (left%20==0) dataWatcher.updateObject(18,left);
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
            dataWatcher.updateObject(17,Integer.highestOneBit(Math.min(256,Math.max(2,n.getInteger("rate")))));
            dataWatcher.updateObject(18,left);
            dataWatcher.updateObject(19,total);
        }
        @Override protected void writeEntityToNBT(NBTTagCompound n) {
            if (gtId>=0 && caster!=null) {
                n.setInteger("gtId",gtId);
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
