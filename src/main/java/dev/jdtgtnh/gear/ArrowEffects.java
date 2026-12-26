package dev.jdtgtnh.gear;

import java.util.*;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import static dev.jdtgtnh.gear.Ability.*;

/** Keep the pack's native projectile so other mods' bow, damage and pickup hooks still run. */
public final class ArrowEffects {
    private final Set<EntityArrow> tracked=Collections.newSetFromMap(new WeakHashMap<EntityArrow,Boolean>());
    private static final String KEY="JdtArrow";

    @SubscribeEvent(priority=EventPriority.LOWEST) public void launch(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !(e.entity instanceof EntityArrow))return;
        EntityArrow arrow=(EntityArrow)e.entity;
        if (arrow.getEntityData().hasKey(KEY)) {tracked.add(arrow);return;}
        if (arrow.ticksExisted>0 || !(arrow.shootingEntity instanceof EntityPlayer)) return;
        EntityPlayer p=(EntityPlayer)arrow.shootingEntity;
        ItemStack bow=p.getHeldItem();
        if (!Gear.enabled(bow) || !(bow.getItem() instanceof Gear.Bow)) return;
        NBTTagCompound n=new NBTTagCompound();
        if (Abilities.active(bow,EPICARROW) && Abilities.tag(bow).getBoolean("JdtEpic")) {
            Abilities.tag(bow).removeTag("JdtEpic");
            Abilities.timer(bow,EPICARROW,e.world.getTotalWorldTime());
            n.setInteger("chain",10);
            arrow.setDamage(20);
        }
        if (Abilities.use(bow,p,PHASE,false)) n.setBoolean("phase",true);
        if (Abilities.use(bow,p,HOMING,false)) n.setBoolean("home",true);
        if (n.getBoolean("home") || n.getInteger("chain")>0) {
            n.setInteger("targets",Abilities.targets(bow));
            n.setString("shooter",p.getUniqueID().toString());
        }
        boolean direct=Abilities.use(bow,p,POTIONARROW,true),splash=Abilities.use(bow,p,SPLASH,true),
            linger=Abilities.use(bow,p,LINGERING,true);
        int mb=(direct?25:0)+(splash?25:0)+(linger?50:0);
        if (mb>0 && Abilities.pay(bow,p,(direct?1:0)+(splash?20:0)+(linger?50:0),
                (direct?50:0)+(splash?250:0)+(linger?1000:0),true)) {
            ItemStack potion=BowSlots.mix(bow,mb,!p.capabilities.isCreativeMode);
            if (potion!=null) {
                if (direct) Abilities.use(bow,p,POTIONARROW,false);
                if (splash) Abilities.use(bow,p,SPLASH,false);
                if (linger) Abilities.use(bow,p,LINGERING,false);
                n.setTag("potion",potion.writeToNBT(new NBTTagCompound()));
                n.setBoolean("direct",direct);
                n.setBoolean("splash",splash);
                n.setBoolean("linger",linger);
                p.inventory.markDirty();
            }
        }
        if (n.hasNoTags()) return;
        arrow.getEntityData().setTag(KEY,n);
        tracked.add(arrow);
    }
    @SubscribeEvent public void unload(WorldEvent.Unload e) {
        if (e.world.isRemote) return;
        tracked.removeIf(a -> a.worldObj==e.world);
    }
    @SubscribeEvent public void tick(TickEvent.WorldTickEvent e) {
        if (e.world.isRemote || e.phase!=TickEvent.Phase.START) return;
        Iterator<EntityArrow> it=tracked.iterator();
        while (it.hasNext()) {
            EntityArrow arrow=it.next();
            if (arrow.isDead || arrow.ticksExisted>600) {it.remove();continue;}
            if (arrow.worldObj!=e.world || !arrow.addedToChunk) continue;
            NBTTagCompound n=arrow.getEntityData().getCompoundTag(KEY);
            if (arrow.shootingEntity==null && n.hasKey("shooter"))
                for (Object o:e.world.playerEntities) if (((EntityPlayer)o).getUniqueID().toString().equals(n.getString("shooter")))
                    arrow.shootingEntity=(EntityPlayer)o;
            if (arrow.arrowShake>0) {
                impact(arrow,n,null);
                it.remove();
                arrow.getEntityData().removeTag(KEY);
                continue;
            }
            if (n.getBoolean("home") || n.getInteger("chain")>0) {
                EntityLiving mob=find(arrow,n);
                if (mob!=null) {
                    Vec3 vec=Vec3.createVectorHelper(mob.posX-arrow.posX,mob.posY+mob.height/2-arrow.posY,mob.posZ-arrow.posZ).normalize();
                    double speed=Math.max(0.65,Math.sqrt(arrow.motionX*arrow.motionX+arrow.motionY*arrow.motionY+arrow.motionZ*arrow.motionZ));
                    if (!n.hasKey("cruise")) n.setDouble("cruise",speed);
                    double dot=(arrow.motionX*vec.xCoord+arrow.motionY*vec.yCoord+arrow.motionZ*vec.zCoord)/speed;
                    double t=dot<0.4?0.65:mob.getDistanceToEntity(arrow)<4?0.95:0.32;
                    double next=dot<0.65?Math.max(0.55,speed*0.76):Math.min(speed+0.22,n.getDouble("cruise"));
                    arrow.motionX=(1-t)*arrow.motionX+t*speed*vec.xCoord;
                    arrow.motionY=(1-t)*arrow.motionY+t*speed*vec.yCoord;
                    arrow.motionZ=(1-t)*arrow.motionZ+t*speed*vec.zCoord;
                    Vec3 direction=Vec3.createVectorHelper(arrow.motionX,arrow.motionY,arrow.motionZ).normalize();
                    arrow.motionX=direction.xCoord*next;arrow.motionY=direction.yCoord*next;arrow.motionZ=direction.zCoord*next;
                    arrow.velocityChanged=true;
                }
            }
            if (n.getBoolean("phase")) phase(arrow);
        }
        Clouds data=Clouds.of(e.world);
        if (data.list.isEmpty()) return;
        data.markDirty();
        Iterator<Cloud> linger=data.list.iterator();
        while(linger.hasNext()) {
            Cloud c=linger.next();
            if (!c.tick(e.world)) linger.remove();
        }
    }
    private static boolean pet(EntityLivingBase mob) {
        return mob instanceof net.minecraft.entity.passive.EntityTameable && ((net.minecraft.entity.passive.EntityTameable)mob).isTamed()
            || mob instanceof net.minecraft.entity.passive.EntityHorse && ((net.minecraft.entity.passive.EntityHorse)mob).isTame();
    }
    public static boolean eligible(EntityLiving mob,EntityArrow arrow,NBTTagCompound n) {
        if (!mob.isEntityAlive() || pet(mob) || mob==arrow.shootingEntity || n.hasKey("hit"+mob.getUniqueID())) return false;
        boolean angry=arrow.shootingEntity!=null && (mob.getAttackTarget()==arrow.shootingEntity || mob.getAITarget()==arrow.shootingEntity);
        int mode=n.getInteger("targets");
        if (mode==1) return angry;
        if (mode==2) return true;
        if (mob instanceof net.minecraft.entity.monster.EntityPigZombie || mob instanceof net.minecraft.entity.monster.EntityEnderman)
            return angry;
        return mob instanceof IMob || angry;
    }
    private static EntityLiving find(EntityArrow arrow,NBTTagCompound n) {
        EntityLiving target=null;
        double best=20;
        for (EntityLiving mob:GearEffects.near(arrow,20)) {
            if (!eligible(mob,arrow,n) || !n.getBoolean("phase") && !mob.canEntityBeSeen(arrow)) continue;
            double d=mob.getDistanceToEntity(arrow);
            if (d<best) {best=d;target=mob;}
        }
        return target;
    }
    private static void phase(EntityArrow a) {
        World w=a.worldObj;
        Vec3 from=Vec3.createVectorHelper(a.posX,a.posY,a.posZ);
        Vec3 to=from.addVector(a.motionX,a.motionY,a.motionZ);
        MovingObjectPosition h=w.rayTraceBlocks(from,to);
        if (h==null) return;
        Vec3 v=Vec3.createVectorHelper(a.motionX,a.motionY,a.motionZ).normalize();
        for(int i=1;i<=16;i++) {
            double x=h.hitVec.xCoord+i*v.xCoord*0.25,y=h.hitVec.yCoord+i*v.yCoord*0.25,z=h.hitVec.zCoord+i*v.zCoord*0.25;
            int bx=MathHelper.floor_double(x),by=MathHelper.floor_double(y),bz=MathHelper.floor_double(z);
            if (!WorldAccess.loaded(w,bx,by,bz) || w.getBlock(bx,by,bz).getBlockHardness(w,bx,by,bz)<0 || w.getTileEntity(bx,by,bz)!=null) return;
            if (Travel.fits(w,a,x,y,z)) {a.setPosition(x,y,z);return;}
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void hit(LivingHurtEvent e) {
        if (e.entityLiving.worldObj.isRemote || !(e.source.getSourceOfDamage() instanceof EntityArrow))return;
        EntityArrow a=(EntityArrow)e.source.getSourceOfDamage();
        if (!tracked.remove(a))return;
        NBTTagCompound n=a.getEntityData().getCompoundTag(KEY);
        a.getEntityData().removeTag(KEY);
        if ((n.getBoolean("home") || n.getInteger("chain")>0)
                && (pet(e.entityLiving) || n.hasKey("hit"+e.entityLiving.getUniqueID()))) {
            e.setCanceled(true);a.setDead();return;
        }
        impact(a,n,e.entityLiving);
        n.removeTag("potion");
        int left=n.getInteger("chain");
        if (left<=1 || !(a.shootingEntity instanceof EntityLivingBase)) return;
        n.setBoolean("hit"+e.entityLiving.getUniqueID(),true);
        n.setInteger("chain",left-1);
        EntityLiving mob=find(a,n);
        if (mob==null) return;
        Vec3 dir=Vec3.createVectorHelper(mob.posX-e.entityLiving.posX,mob.posY+mob.height/2-e.entityLiving.posY-e.entityLiving.height/2,
            mob.posZ-e.entityLiving.posZ).normalize();
        double dist=e.entityLiving.width*0.5+0.55;
        EntityArrow next=new EntityArrow(a.worldObj,e.entityLiving.posX+dir.xCoord*dist,
            e.entityLiving.posY+e.entityLiving.height*0.5+dir.yCoord*dist,e.entityLiving.posZ+dir.zCoord*dist);
        next.shootingEntity=a.shootingEntity;
        next.setThrowableHeading(dir.xCoord,dir.yCoord,dir.zCoord,1.5F,0);
        next.setDamage(20);
        next.canBePickedUp=0;
        next.getEntityData().setTag(KEY,n);
        a.worldObj.spawnEntityInWorld(next);
    }
    private void impact(EntityArrow arrow,NBTTagCompound n,EntityLivingBase target) {
        if (!n.hasKey("potion")) return;
        ItemStack potion=ItemStack.loadItemStackFromNBT(n.getCompoundTag("potion"));
        if (potion==null || potion.getItem()!=Items.potionitem)return;
        EntityLivingBase owner=arrow.shootingEntity instanceof EntityLivingBase?(EntityLivingBase)arrow.shootingEntity:null;
        if (n.getBoolean("direct") && target!=null) apply(potion,target,owner,1);
        if (n.getBoolean("splash")) {
            arrow.worldObj.playAuxSFX(2002,(int)arrow.posX,(int)arrow.posY,(int)arrow.posZ,potion.getMetadata());
            for (EntityLiving mob:GearEffects.near(arrow,4)) {
                if (mob==target && n.getBoolean("direct"))continue;
                double t=1-mob.getDistanceToEntity(arrow)/4;
                if (t>0)apply(potion,mob,owner,t);
            }
        }
        if (n.getBoolean("linger")) Clouds.of(arrow.worldObj).add(arrow,potion,owner);
    }
    private static void apply(ItemStack potion,EntityLivingBase mob,EntityLivingBase owner,double factor) {
        if (pet(mob) || !mob.isEntityAlive() || Items.potionitem.getEffects(potion)==null) return;
        for (Object o:Items.potionitem.getEffects(potion)) {
            PotionEffect effect=(PotionEffect)o;
            Potion type=Potion.potionTypes[effect.getPotionID()];
            if (type==null) continue;
            if (type.isInstant())type.affectEntity(owner,mob,effect.getAmplifier(),factor);
            else mob.addPotionEffect(new PotionEffect(type.id,Math.max(1,(int)(effect.getDuration()*factor)),effect.getAmplifier()));
        }
    }
    /** Per-dimension storage. No strong reference to a dimension or disconnected player. */
    public static final class Clouds extends net.minecraft.world.WorldSavedData {
        private final List<Cloud> list=new ArrayList<>();
        public Clouds(String id) {super(id);}
        public static Clouds of(World w) {
            String id="jdt_clouds";
            Clouds data=(Clouds)w.perWorldStorage.loadData(Clouds.class,id);
            if (data==null) {data=new Clouds(id);w.perWorldStorage.setData(id,data);}
            return data;
        }
        public void add(EntityArrow arrow,ItemStack potion,EntityLivingBase owner) {
            if (list.size()>=128) return;
            Cloud c=new Cloud();
            c.owner=owner==null?"":owner.getUniqueID().toString();
            c.x=arrow.posX;c.y=arrow.posY;c.z=arrow.posZ;c.potion=potion.copy();
            list.add(c);markDirty();
        }
        @Override public void writeToNBT(NBTTagCompound n) {
            net.minecraft.nbt.NBTTagList entries=new net.minecraft.nbt.NBTTagList();
            for (Cloud c:list) {
                NBTTagCompound tag=new NBTTagCompound();
                tag.setDouble("x",c.x);tag.setDouble("y",c.y);tag.setDouble("z",c.z);
                tag.setString("owner",c.owner);tag.setInteger("life",c.life);
                tag.setTag("item",c.potion.writeToNBT(new NBTTagCompound()));
                entries.appendTag(tag);
            }
            n.setTag("clouds",entries);
        }
        @Override public void readFromNBT(NBTTagCompound n) {
            list.clear();
            net.minecraft.nbt.NBTTagList entries=n.getTagList("clouds",10);
            for (int i=0;i<Math.min(128,entries.tagCount());i++) {
                NBTTagCompound tag=entries.getCompoundTagAt(i);
                Cloud c=new Cloud();
                c.x=tag.getDouble("x");c.y=tag.getDouble("y");c.z=tag.getDouble("z");
                c.owner=tag.getString("owner");c.life=tag.getInteger("life");
                c.potion=ItemStack.loadItemStackFromNBT(tag.getCompoundTag("item"));
                if (c.life>0 && c.life<=200 && c.potion!=null && c.potion.getItem()==Items.potionitem) list.add(c);
            }
        }
    }
    private static final class Cloud {
        String owner;
        ItemStack potion;
        double x,y,z;
        int life=200;
        boolean tick(World world) {
            if (!WorldAccess.loaded(world,MathHelper.floor_double(x),MathHelper.floor_double(y),MathHelper.floor_double(z))) return true;
            if (--life<=0) return false;
            double r=3.0*life/200;
            if (world instanceof WorldServer && life%4==0)
                ((WorldServer)world).func_147487_a("spell",x,y,z,5,r/2,0.15,r/2,0.01);
            if (life%20==0) {
                EntityPlayer shooter=null;
                for (Object o:world.playerEntities) if (((EntityPlayer)o).getUniqueID().toString().equals(owner)) shooter=(EntityPlayer)o;
                for (Object o:world.getEntitiesWithinAABB(EntityLiving.class,
                        net.minecraft.util.AxisAlignedBB.getBoundingBox(x-r,y-1,z-r,x+r,y+1,z+r)))
                    apply(potion,(EntityLiving)o,shooter,0.25);
            }
            return true;
        }
    }
}
