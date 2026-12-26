package dev.jdtgtnh.gear;

import dev.jdtgtnh.world.Claims;
import java.util.List;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.JdtSounds;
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
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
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
                || a==null || !Abilities.installed(s,a)) return false;
        if (!equipped(p,s)) {message(p,"equip_first");return false;}
        if (!a.command()) {
            Abilities.toggle(s,a,false);
            return true;
        }
        if (!Abilities.active(s,a)) {message(p,"switch_on");return false;}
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
                    && ((Creatures.Wand)s.getItem()).change(s,p,mob,a);
            }
            case LAWNMOWER: case LEAFBREAKER: return ToolEffects.clear(p,s,a);
            case ORESCANNER: case OREXRAY: case MOBSCANNER: case GLOWING:
                return Scans.begin(p,s,a);
            case EPICARROW:
                if (Abilities.tag(s).getBoolean("JdtEpic")) return false;
                if (!Abilities.use(s,p,a,false)) return false;
                Abilities.tag(s).setBoolean("JdtEpic",true);
                w.playSoundAtEntity(p,JdtSounds.SUMMON,1F,0.5F);
                break;
            case CAUTERIZEWOUNDS:
                if (p.getHealth()>=p.getMaxHealth() || !spend(p,s,a)) return false;
                p.heal(6F);
                spark(p,s,a);
                w.playSoundAtEntity(p,JdtSounds.CAUTERIZE,1F,1F);
                break;
            case INVULNERABILITY:
                if (!spend(p,s,a)) return false;
                Abilities.tag(s).setLong("JdtInvulnerable",now+200);
                w.playSoundAtEntity(p,JdtSounds.PROTECT,1F,1F);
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
                w.playSoundAtEntity(p,JdtSounds.STOMP,0.5F,1F);
                if (Abilities.visual(s,a) && w instanceof WorldServer) ((WorldServer)w).func_147487_a("cloud",p.posX,p.posY,p.posZ,20,0.5,0.2,0.5,0);
                break;
            case STUPEFY: {
                EntityLiving mob=look(p,32);
                if (!eligible(mob) || frozen(mob)) {message(p,"aim");return false;}
                if (!spend(p,s,a)) return false;
                Abilities.tag(s).setString("JdtForget",mob.getUniqueID().toString());
                Abilities.tag(s).setLong("JdtForgetUntil",now+100);
                clearTarget(mob);
                if (Abilities.visual(s,a)) particles(mob,"cloud");
                w.playSoundAtEntity(p,JdtSounds.FORGET,0.5F,0.75F);
                message(p,"forgot",mob.getCommandSenderName());
                return true;
            }
            case DECOY: {
                Decoy decoy=new Decoy(w);
                decoy.setLocationAndAngles(p.posX,p.posY,p.posZ,p.rotationYaw,p.rotationPitch);
                decoy.setCustomNameTag(p.getCommandSenderName());
                if (!w.spawnEntityInWorld(decoy)) return false;
                if (!spend(p,s,a)) {decoy.setDead();return false;}
                w.playSoundAtEntity(p,JdtSounds.SUMMON,1F,1F);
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
                if (count==0) {message(p,"no_debuff");return false;}
                Abilities.timer(s,a,now);
                w.playSoundAtEntity(p,JdtSounds.CLEANSE,1F,1F);
                break;
            }
            case EARTHQUAKE: case NOAI: {
                int count=0;
                List<EntityLiving> targets=near(p,5);
                targets.sort(java.util.Comparator.comparingDouble(p::getDistanceSqToEntity));
                for (EntityLiving m:targets) {
                    if (!eligible(m) || frozen(m) || a==EARTHQUAKE && !m.onGround) continue;
                    // Special Mobs / Infernal Mobs name hostile variants automatically.
                    // A name alone must not make those mobs immune to the helmet.
                    if (a==NOAI && (!Claims.mayDisable(p,m) || m instanceof EntityVillager || m.hasCustomNameTag() && !(m instanceof IMob))) continue;
                    if (!Abilities.use(s,p,a,false)) break;
                    if (a==EARTHQUAKE) m.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,200,3));
                    else {
                        clearTarget(m);
                        m.getEntityData().setBoolean("JdtNoAI",true);
                        m.motionX=m.motionY=m.motionZ=0;
                        m.moveForward=m.moveStrafing=0;
                        m.velocityChanged=true;
                    }
                    if (Abilities.visual(s,a)) {
                        particles(m,"fireworksSpark");
                        particles(m,"enchantmenttable");
                    }
                    ++count;
                }
                if (count==0) {message(p,"no_targets");return false;}
                Abilities.timer(s,a,now);
                if (a==NOAI) {
                    w.playSoundAtEntity(p,JdtSounds.ENCHANT,1F,0.5F);
                    w.playSoundAtEntity(p,JdtSounds.SHRIEK,1F,0.25F);
                    message(p,"noai_result",count);
                    return true;
                }
                w.playSoundAtEntity(p,JdtSounds.QUAKE,1F,0.5F);
                break;
            }
            default: return false;
        }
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
        if (m instanceof EntityCreature) {
            ((EntityCreature)m).setTarget(null);
            ((EntityCreature)m).setPathToEntity(null);
        }
        m.getNavigator().clearPathEntity();
    }
    public static void spark(net.minecraft.entity.Entity e,ItemStack s,Ability a) {
        if (Abilities.visual(s,a) && e.worldObj instanceof WorldServer) ((WorldServer)e.worldObj).func_147487_a(
            "spell",e.posX,e.posY+0.6,e.posZ,6,0.25,0.4,0.25,0.02);
    }
    private static void particles(EntityLiving m,String type) {
        if (m.worldObj instanceof WorldServer) ((WorldServer)m.worldObj).func_147487_a(
            type,m.posX,m.posY+m.getEyeHeight(),m.posZ,20,0.25,0.2,0.25,0);
    }
    private static boolean frozen(EntityLiving m) {
        return m.getEntityData().getBoolean("JdtNoAI");
    }
    /** Shared by target tasks, the old chase AI and a helmet equipped mid-fight. */
    public static boolean hiddenFrom(EntityLiving m,Entity target) {
        if (!(target instanceof EntityPlayer) || m.worldObj.isRemote || !eligible(m)) return false;
        EntityPlayer p=(EntityPlayer)target;
        ItemStack s=worn(p,STUPEFY);
        if (s!=null && s.hasTagCompound() && s.getTagCompound().getLong("JdtForgetUntil")>p.worldObj.getTotalWorldTime()
                && m.getUniqueID().toString().equals(s.getTagCompound().getString("JdtForget"))) return true;
        s=worn(p,MINDFOG);
        if (s==null || !Abilities.use(s,p,MINDFOG,true)) return false;
        double range=m.getEntityAttribute(SharedMonsterAttributes.followRange)==null ? 16
            :m.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue();
        double reduced=range/(1+Gear.tier(s.getItem()));
        return m.getDistanceSqToEntity(p)>reduced*reduced;
    }

    @SubscribeEvent public void target(LivingSetAttackTargetEvent e) {
        if (e.target==null || !(e.entityLiving instanceof EntityLiving) || e.entityLiving.worldObj.isRemote) return;
        EntityLiving m=(EntityLiving)e.entityLiving;
        if (frozen(m) || hiddenFrom(m,e.target)) clearTarget(m);
    }

    @SubscribeEvent public void tickTargets(LivingEvent.LivingUpdateEvent e) {
        if (!(e.entityLiving instanceof EntityLiving) || e.entityLiving.worldObj.isRemote) return;
        EntityLiving m=(EntityLiving)e.entityLiving;
        if (frozen(m)) {
            m.motionX=m.motionZ=0;
            if (m.motionY>0) m.motionY=0;
            m.moveForward=m.moveStrafing=0;
            clearTarget(m);
            return;
        }
        if (hiddenFrom(m,m.getAttackTarget()) || hiddenFrom(m,m.getAITarget())
            || m instanceof EntityCreature && hiddenFrom(m,((EntityCreature)m).getEntityToAttack())) clearTarget(m);
    }

    // Slimes can deal collision damage without acquiring an attack target or running an AI task.
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void contact(LivingAttackEvent e) {
        Entity attacker=e.source.getSourceOfDamage();
        if (attacker instanceof EntityLiving && !attacker.worldObj.isRemote && frozen((EntityLiving)attacker))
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
