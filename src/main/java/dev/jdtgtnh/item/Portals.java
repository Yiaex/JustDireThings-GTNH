package dev.jdtgtnh.item;

import java.util.List;
import java.util.UUID;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

public final class Portals {
    private static final String ID="JdtPortalID", FAVORITES="JdtFavorites", PREVIOUS="JdtPrevious";
    private Portals() {}
    public static void register() {
        Content.item("portalgun",new Gun(false),"portalgun/base");
        Content.item("portalgun_v2",new Gun(true),"portalgun/base");
        EntityRegistry.registerModEntity(Hole.class,"jdt_portal",3,JustDireThings.instance,80,10,false);
        EntityRegistry.registerModEntity(Shot.class,"jdt_portal_projectile",4,JustDireThings.instance,80,1,true);
    }
    public static String id(ItemStack s) {
        NBTTagCompound tag=Abilities.tag(s);
        if (!tag.hasKey(ID,8) || tag.getString(ID).length()!=36) tag.setString(ID,UUID.randomUUID().toString());
        return tag.getString(ID);
    }
    public static int selected(ItemStack s) {return Math.floorMod(Portable.number(s,"JdtSelected"),12);}
    public static NBTTagCompound favorite(ItemStack s,int slot) {
        if (!s.hasTagCompound()) return new NBTTagCompound();
        return s.getTagCompound().getCompoundTag(FAVORITES).getCompoundTag(Integer.toString(slot));
    }
    public static void save(EntityPlayer p,ItemStack s,int slot,boolean remove) {
        if (p.worldObj.isRemote || slot<0 || slot>=12 || !(s.getItem() instanceof Gun) || !((Gun)s.getItem()).advanced) return;
        NBTTagCompound n=Abilities.tag(s);
        NBTTagCompound list=n.getCompoundTag(FAVORITES);
        if (remove) list.removeTag(Integer.toString(slot));
        else list.setTag(Integer.toString(slot),Travel.location(p));
        n.setTag(FAVORITES,list);
        n.setInteger("JdtSelected",slot);
        p.inventory.markDirty();
    }
    public static int cost(EntityPlayer p,NBTTagCompound position) {
        if (p.dimension!=position.getInteger("dim")) return 100;
        double distance=Math.sqrt(p.getDistanceSq(position.getDouble("x"),position.getDouble("y"),position.getDouble("z")));
        return Math.min(100,(int)Math.ceil(distance/4));
    }
    public static class Gun extends Vessel implements Chargeable {
        public final boolean advanced;
        public Gun(boolean advanced) {
            super(advanced?"port2_hint":"port_hint",advanced?8000:0,"portal");
            this.advanced=advanced;
            setFull3D();
        }
        @Override public int capacity() {return advanced?1000000:100000;}
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            if (w.isRemote || p instanceof FakePlayer) return s;
            if (advanced) {
                MovingObjectPosition hit=getMovingObjectPositionFromPlayer(w,p,true);
                if (hit!=null && hit.typeOfHit==MovingObjectPosition.MovingObjectType.BLOCK && take(s,p,w,hit.blockX,hit.blockY,hit.blockZ)) return s;
            }
            if (!advanced && p.isSneaking()) {
                Links.of().close(id(s)); Abilities.tag(s).removeTag("Next"); message(p,"closed"); return s;
            }
            shoot(s,p,flag(s,"Next")?1:0);
            return s;
        }
        public boolean shoot(ItemStack s,EntityPlayer p,int side) {
            World w=p.worldObj;
            if (w.isRemote || p instanceof FakePlayer || side<0 || side>1) return false;
            NBTTagCompound n=Abilities.tag(s);
            long now=w.getTotalWorldTime();
            if (n.hasKey("JdtLastPortal") && Math.abs(now-n.getLong("JdtLastPortal"))<3) return false;
            int rf=advanced?5000:1000;
            NBTTagCompound destination=null;
            int fluid=0;
            if (advanced) {
                destination=p.isSneaking()?n.getCompoundTag(PREVIOUS):favorite(s,selected(s));
                if (!Travel.valid(destination)) {
                    p.openGui(JustDireThings.instance,1,w,p.inventory.currentItem,0,0);
                    return false;
                }
                fluid=cost(p,destination);
            }
            if (!p.capabilities.isCreativeMode && (getEnergyStored(s)<rf || amount(s)<fluid)) {
                message(p,"portal_need",rf,fluid); return false;
            }
            if (!w.spawnEntityInWorld(new Shot(w,p,id(s),side,destination,flag(s,"JdtStay")))) return false;
            if (!p.capabilities.isCreativeMode) { extractEnergy(s,rf,false); if (fluid>0) drain(s,fluid,true); }
            n.setLong("JdtLastPortal",now);
            n.setBoolean("Next",side==0);
            w.playSoundAtEntity(p,"random.bow",0.5F,0.5F);
            return true;
        }
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List list,boolean more) {
            if (advanced) list.add("§d"+(selected(s)+1)+" · "+Travel.display(favorite(s,selected(s))));
            else list.add(flag(s,"Next")?"§6B":"§bA");
            super.addInformation(s,p,list,more);
        }
    }
    public static final class Links extends WorldSavedData {
        private static final String NAME="justdirethings_portals";
        private NBTTagCompound locations=new NBTTagCompound();
        public Links(String name) {super(name);}
        public static Links of() {
            World w=DimensionManager.getWorld(0);
            Links links=(Links)w.loadItemData(Links.class,NAME);
            if (links==null) {links=new Links(NAME); w.setItemData(NAME,links);}
            return links;
        }
        public void close(String key) {
            locations.removeTag(key+"0");locations.removeTag(key+"1");markDirty();
        }
        void install(Hole h) {
            NBTTagCompound t=Travel.location(h);
            t.setString("token",h.token);
            locations.setTag(h.gun+h.side(),t);
            markDirty();
        }
        boolean current(Hole h){return locations.getCompoundTag(h.gun+h.side()).getString("token").equals(h.token);}
        NBTTagCompound other(Hole h){return locations.getCompoundTag(h.gun+(1-h.side()));}
        @Override public void writeToNBT(NBTTagCompound n){n.setTag("links",locations.copy());}
        @Override public void readFromNBT(NBTTagCompound n){locations=n.getCompoundTag("links");}
    }
    public static final class Shot extends EntityThrowable {
        private String gun="";
        private int side;
        private boolean stay;
        private NBTTagCompound destination;
        public Shot(World w){super(w);}
        Shot(World w,EntityPlayer p,String id,int side,NBTTagCompound destination,boolean stay) {
            super(w,p);
            gun=id;this.side=side;this.stay=stay;
            this.destination=destination==null?null:(NBTTagCompound)destination.copy();
            Vec3 look=p.getLookVec();
            setThrowableHeading(look.xCoord,look.yCoord,look.zCoord,1.5F,0);
        }
        @Override protected float getGravityVelocity(){return 0;}
        @Override public void onUpdate() {
            super.onUpdate();
            if (ticksExisted>100) setDead();
            if (worldObj.isRemote) worldObj.spawnParticle("portal",posX,posY,posZ,0,0,0);
        }
        @Override protected void onImpact(MovingObjectPosition hit) {
            if (worldObj.isRemote || isDead) return;
            setDead();
            if (!(getThrower() instanceof EntityPlayer) || hit.entityHit!=null || gun.length()!=36) return;
            EntityPlayer p=(EntityPlayer)getThrower();
            int x=hit.blockX,y=hit.blockY,z=hit.blockZ;
            ForgeDirection d=ForgeDirection.getOrientation(hit.sideHit);
            if (d==ForgeDirection.UNKNOWN || !worldObj.canMineBlock(p,x,y,z) || !p.canPlayerEdit(x,y,z,hit.sideHit,p.getHeldItem())) return;
            x+=d.offsetX; y+=d.offsetY; z+=d.offsetZ;
            if (d==ForgeDirection.DOWN) --y;
            if (!WorldAccess.loaded(worldObj,x,y,z) || !worldObj.isAirBlock(x,y,z)) return;
            if (!worldObj.isAirBlock(x,y+1,z)) {
                if (d.offsetY!=0 || !worldObj.isAirBlock(x,y-1,z)) return;
                --y;
            }
            open(worldObj,x+0.5,y,z+0.5,gun,side,d,destination,stay);
        }
        @Override public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            n.setString("gun",gun); n.setInteger("side",side); n.setBoolean("stay",stay);
            if (destination!=null) n.setTag("dest",destination.copy());
        }
        @Override public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            gun=n.getString("gun"); side=n.getInteger("side")&1; stay=n.getBoolean("stay");
            destination=n.hasKey("dest",10)?n.getCompoundTag("dest"):null;
        }
    }
    public static Hole open(World world,double x,double y,double z,String id,int side,ForgeDirection face,NBTTagCompound dest,boolean stay) {
        if (world.isRemote || id==null || id.length()!=36 || !WorldAccess.loaded(world,MathHelper.floor_double(x),MathHelper.floor_double(y),MathHelper.floor_double(z))) return null;
        Hole h=new Hole(world);
        h.gun=id; h.destination=dest==null?null:(NBTTagCompound)dest.copy();
        h.life=dest!=null && !stay ? 100:-1;
        h.dataWatcherSetup(side,face,dest!=null);
        h.setPosition(x,y,z);
        if (!world.spawnEntityInWorld(h)) return null;
        Links links=Links.of();
        if (dest!=null) links.close(id);
        links.install(h);
        return h;
    }

    public static final class Hole extends Entity {
        private String gun="",token=UUID.randomUUID().toString();
        private NBTTagCompound destination;
        private int life=-1;
        public Hole(World w) {super(w);noClip=true;setSize(0.9F,1.97F);}
        @Override protected void entityInit(){dataWatcher.addObject(17,0);}
        private void dataWatcherSetup(int side,ForgeDirection d,boolean advanced) {
            dataWatcher.updateObject(17,(side&1)|(d.ordinal()<<1)|(advanced?16:0));
        }
        public int side(){return dataWatcher.getWatchableObjectInt(17)&1;}
        public int face(){return (dataWatcher.getWatchableObjectInt(17)>>>1)&7;}
        public boolean advanced(){return (dataWatcher.getWatchableObjectInt(17)&16)!=0;}
        @Override public void onUpdate() {
            if (worldObj.isRemote) return;
            Links links=Links.of();
            if (gun.isEmpty() || !links.current(this)) {setDead();return;}
            if (life>0 && --life==0) {links.close(gun);setDead();return;}
            NBTTagCompound goal=destination==null ? links.other(this):destination;
            if (!Travel.valid(goal)) return;
            if (destination==null && Travel.loaded(goal)==null) return;
            AxisAlignedBB box=boundingBox.expand(0.05,0,0.05);
            for (Object obj:worldObj.getEntitiesWithinAABBExcludingEntity(this,box)) {
                Entity e=(Entity)obj;
                if (!(e instanceof EntityLivingBase) && !(e instanceof EntityItem) || e.isDead || e instanceof FakePlayer) continue;
                long now=worldObj.getTotalWorldTime();
                NBTTagCompound data=e.getEntityData();
                if (data.hasKey("JdtTransit") && Math.abs(now-data.getLong("JdtTransit"))<30) continue;
                NBTTagCompound before=Travel.location(e);
                if (!Travel.move(e,goal,destination!=null)) continue;
                data.setLong("JdtTransit",e.worldObj.getTotalWorldTime());
                if (e instanceof EntityPlayer && destination!=null) {
                    EntityPlayer p=(EntityPlayer)e;
                    for (int i=0;i<36;i++) {
                        ItemStack s=p.inventory.getStackInSlot(i);
                        if (s!=null && s.getItem() instanceof Gun && s.hasTagCompound() && gun.equals(s.getTagCompound().getString(ID))) {
                            Abilities.tag(s).setTag(PREVIOUS,before);
                            p.inventory.markDirty();
                            break;
                        }
                    }
                }
            }
        }
        @Override protected void writeEntityToNBT(NBTTagCompound n){
            n.setString("gun",gun); n.setString("token",token); n.setInteger("life",life);
            n.setInteger("flags",dataWatcher.getWatchableObjectInt(17));
            if (destination!=null)n.setTag("dest",destination.copy());
        }
        @Override protected void readEntityFromNBT(NBTTagCompound n) {
            gun=n.getString("gun"); token=n.getString("token"); life=n.getInteger("life");
            dataWatcher.updateObject(17,n.getInteger("flags")&31);
            destination=n.hasKey("dest",10)?n.getCompoundTag("dest"):null;
        }
    }
}
