package dev.jdtgtnh.gear;

import java.util.List;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.item.Creatures;
import dev.jdtgtnh.item.MotionWand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import static dev.jdtgtnh.gear.Ability.*;

/** Authoritative ability entry point shared by key packets and equipment windows. */
public final class GearEffects {
    public static void register() {
        EntityRegistry.registerModEntity(Decoy.class,"decoy",5,JustDireThings.instance,64,3,true);
        EntityRegistry.registerModEntity(LavaRepair.class,"blazegold_item",6,JustDireThings.instance,64,5,true);
        MinecraftForge.EVENT_BUS.register(new GearEffects());
        for (Object handler : new Object[]{new ArmorEffects(), new ToolEffects(), new ArrowEffects()}) {
            MinecraftForge.EVENT_BUS.register(handler);
            FMLCommonHandler.instance().bus().register(handler);
        }
    }
    static void message(EntityPlayer p,String key,Object... args) {
        p.addChatMessage(new ChatComponentTranslation("jdt.gear."+key,args));
    }
    static ItemStack worn(EntityPlayer p, Ability a) {
        for (ItemStack s:p.inventory.armorInventory) {
            if (s!=null && s.getItem() instanceof Gear.Armor && Abilities.active(s,a)) return s;
        }
        return null;
    }
    static boolean equipped(EntityPlayer p,ItemStack s) {
        if (s==null) return false;
        if (!(s.getItem() instanceof Gear.Armor)) return p.getHeldItem()==s;
        return p.inventory.armorInventory[3-((Gear.Armor)s.getItem()).armorType]==s;
    }
    static boolean ready(EntityPlayer p,ItemStack s,Ability a) {
        return Abilities.remaining(s,a,p.worldObj.getTotalWorldTime())==0 && Abilities.use(s,p,a,true);
    }
    static boolean spend(EntityPlayer p,ItemStack s,Ability a) {
        if (!ready(p,s,a) || !Abilities.use(s,p,a,false)) return false;
        Abilities.timer(s,a,p.worldObj.getTotalWorldTime());
        return true;
    }
    public static boolean invoke(EntityPlayer p,ItemStack s,Ability a) {
        if (p==null || p.worldObj.isRemote || !p.isEntityAlive() || p instanceof FakePlayer
                || a==null || !Abilities.installed(s,a) || !equipped(p,s)) return false;
        if (a.trigger!=Ability.Trigger.USE && a.trigger!=Ability.Trigger.USE_COOLDOWN && a.trigger!=Ability.Trigger.USE_ON) {
            Abilities.toggle(s,a,false);
            return true;
        }
        if (!Abilities.active(s,a)) return false;
        World w=p.worldObj;
        long now=w.getTotalWorldTime();
        int left=Abilities.remaining(s,a,now);
        if (left>0) {message(p,"wait",(left+19)/20);return false;}
        if (!Abilities.use(s,p,a,true)) {message(p,"low");return false;}
        switch (a) {
            case AIRBURST: return MotionWand.burst(p,s);
            case VOIDSHIFT: return MotionWand.blink(p,s);
            case ECLIPSEGATE: {
                MovingObjectPosition h=MotionWand.trace(p,5);
                return h!=null && MotionWand.open(p,s,h.blockX,h.blockY,h.blockZ,h.sideHit);
            }
            case POLYMORPH_RANDOM: case POLYMORPH_TARGET: {
                EntityLiving mob=look(p,5);
                return mob!=null && s.getItem() instanceof Creatures.Wand
                    && ((Creatures.Wand)s.getItem()).itemInteractionForEntity(s,p,mob);
            }
            case LAWNMOWER: case LEAFBREAKER: return ToolEffects.clear(p,s,a);
            case ORESCANNER: case OREXRAY: case MOBSCANNER: case GLOWING:
                return Scans.begin(p,s,a);
            case EPICARROW:
                if (Abilities.tag(s).getBoolean("JdtEpic")) return false;
                if (!Abilities.use(s,p,a,false)) return false;
                Abilities.tag(s).setBoolean("JdtEpic",true);
                break;
            case CAUTERIZEWOUNDS:
                if (p.getHealth()>=p.getMaxHealth() || !spend(p,s,a)) return false;
                p.heal(6F);
                break;
            case INVULNERABILITY:
                if (!spend(p,s,a)) return false;
                Abilities.tag(s).setLong("JdtInvulnerable",now+200);
                break;
            case GROUNDSTOMP:
                if (!spend(p,s,a)) return false;
                for (EntityLiving mob:near(p,3)) {
                    if (!eligible(mob)) continue;
                    double dx=mob.posX-p.posX,dz=mob.posZ-p.posZ;
                    double dist=Math.sqrt(dx*dx+dz*dz);
                    if (dist<0.001) continue;
                    double mult=Abilities.level(s,a)/dist;
                    mob.addVelocity(dx*mult,0.4,dz*mult);
                    mob.velocityChanged=true;
                }
                w.playSoundAtEntity(p,"random.explode",0.45F,0.85F);
                break;
            case STUPEFY: {
                EntityLiving mob=look(p,32);
                if (!eligible(mob) || !spend(p,s,a)) return false;
                Abilities.tag(s).setString("JdtForget",mob.getUniqueID().toString());
                Abilities.tag(s).setLong("JdtForgetUntil",now+100);
                clearTarget(mob);
                break;
            }
            case DECOY: {
                Decoy decoy=new Decoy(w);
                decoy.setLocationAndAngles(p.posX,p.posY,p.posZ,p.rotationYaw,p.rotationPitch);
                decoy.setCustomNameTag(p.getCommandSenderName());
                if (!w.spawnEntityInWorld(decoy)) return false;
                if (!spend(p,s,a)) {decoy.setDead();return false;}
                break;
            }
            case DEBUFFREMOVER: {
                int count=0;
                for (Potion effect:negative()) {
                    if (!p.isPotionActive(effect)) continue;
                    if (!Abilities.use(s,p,a,false)) break;
                    p.removePotionEffect(effect.id);
                    count++;
                }
                if (count==0) return false;
                Abilities.timer(s,a,now);
                break;
            }
            case EARTHQUAKE: case NOAI: {
                int count=0;
                for (EntityLiving m:near(p,5)) {
                    if (!eligible(m) || a==EARTHQUAKE && !m.onGround) continue;
                    if (a==NOAI && (!(m instanceof EntityCreature) || m instanceof EntityVillager
                            || m.hasCustomNameTag() || m.getEntityData().getBoolean("JdtNoAI"))) continue;
                    if (!Abilities.use(s,p,a,false)) break;
                    if (a==EARTHQUAKE) m.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,200,3));
                    else {
                        clearTarget(m);
                        m.getEntityData().setBoolean("JdtNoAI",true);
                        m.motionX=m.motionY=m.motionZ=0;
                    }
                    ++count;
                }
                if (count==0) return false;
                Abilities.timer(s,a,now);
                break;
            }
            default: return false;
        }
        w.playSoundAtEntity(p,"random.orb",0.5F,1.25F);
        return true;
    }

    // Potion.isBadEffect is client-only in 1.7.10.
    static Potion[] negative() {
        return new Potion[]{Potion.moveSlowdown,Potion.digSlowdown,Potion.confusion,Potion.blindness,
            Potion.hunger,Potion.weakness,Potion.poison,Potion.wither,Potion.harm};
    }
    @SuppressWarnings("unchecked")
    static List<EntityLiving> near(Entity e,double radius) {
        return e.worldObj.getEntitiesWithinAABB(EntityLiving.class,e.boundingBox.expand(radius,radius,radius));
    }
    static EntityLiving look(EntityPlayer p,double distance) {
        Vec3 start=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 dir=p.getLookVec();
        Vec3 end=start.addVector(dir.xCoord*distance,dir.yCoord*distance,dir.zCoord*distance);
        MovingObjectPosition block=MotionWand.trace(p,distance);
        if (block!=null) distance=start.distanceTo(block.hitVec);
        EntityLiving result=null;
        for (EntityLiving mob:near(p,distance+1)) {
            MovingObjectPosition hit=mob.boundingBox.expand(0.15,0.15,0.15).calculateIntercept(start,end);
            if (hit!=null && start.distanceTo(hit.hitVec)<distance && mob.isEntityAlive()) {
                result=mob;
                distance=start.distanceTo(hit.hitVec);
            }
        }
        return result;
    }
    static boolean eligible(EntityLiving m) {
        return m!=null && m.isEntityAlive() && !(m instanceof IBossDisplayData) && !(m instanceof Decoy)
            && !(m instanceof EntityTameable && ((EntityTameable)m).isTamed()) && m.riddenByEntity==null
            && m.ridingEntity==null && m.getParts()==null;
    }
    static void clearTarget(EntityLiving m) {
        if (m.getAttackTarget()!=null) m.setAttackTarget(null);
        if (m.getAITarget()!=null) m.setRevengeTarget(null);
        if (m instanceof EntityCreature) ((EntityCreature)m).setTarget(null);
        m.getNavigator().clearPathEntity();
    }
    @SubscribeEvent public void target(LivingSetAttackTargetEvent e) {
        if (!(e.target instanceof EntityPlayer) || !(e.entityLiving instanceof EntityLiving) || e.entityLiving.worldObj.isRemote) return;
        EntityLiving m=(EntityLiving)e.entityLiving;
        if (!eligible(m)) return;
        EntityPlayer p=(EntityPlayer)e.target;
        ItemStack s=worn(p,STUPEFY);
        if (s!=null && s.hasTagCompound() && s.getTagCompound().getLong("JdtForgetUntil")>p.worldObj.getTotalWorldTime()
                && m.getUniqueID().toString().equals(s.getTagCompound().getString("JdtForget"))) {clearTarget(m);return;}
        s=worn(p,MINDFOG);
        if (s==null || !Abilities.use(s,p,MINDFOG,true)) return;
        double range=m.getEntityAttribute(SharedMonsterAttributes.followRange)==null ? 16
            :m.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue();
        if (m.getDistanceToEntity(p)>range/(1+Gear.tier(s.getItem()))) clearTarget(m);
    }

    @SubscribeEvent public void pause(LivingEvent.LivingUpdateEvent e) {
        if (!(e.entityLiving instanceof EntityCreature) || e.entityLiving.worldObj.isRemote) return;
        EntityCreature m=(EntityCreature)e.entityLiving;
        if (!m.isEntityAlive() || !m.getEntityData().getBoolean("JdtNoAI")) return;
        // Keep the base entity tick and timers (fire, air, damage and potion expiry) running.
        m.motionX=m.motionZ=0;
        m.moveForward=m.moveStrafing=0;
        clearTarget(m);
        m.onEntityUpdate();
        m.moveEntity(0,-0.08,0);
        m.motionY=0;
        e.setCanceled(true);
    }

    public static final class Decoy extends EntityCreature {
        public Decoy(World w) {super(w);setSize(0.6F,1.8F);}
        @Override public boolean attackEntityFrom(DamageSource s,float amount){return false;}
        @Override protected void updateEntityActionState(){}
        @Override public void onLivingUpdate() {
            super.onLivingUpdate();
            if (worldObj.isRemote) return;
            if (ticksExisted>=200) {setDead();return;}
            if (ticksExisted%5==1) for (EntityLiving mob:near(this,16)) {
                if (mob instanceof IMob && eligible(mob)) {
                    mob.setAttackTarget(this);
                    if (mob instanceof EntityCreature)((EntityCreature)mob).setTarget(this);
                }
            }
        }
        @Override public boolean writeToNBTOptional(NBTTagCompound tag){return false;}
    }
}
