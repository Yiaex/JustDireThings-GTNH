package dev.jdtgtnh.gear;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import static dev.jdtgtnh.gear.Ability.*;
import static dev.jdtgtnh.gear.GearEffects.*;

public final class ArmorEffects {
    private static final String STEP="JdtPreviousStep", FLIGHT_GRANTED="JdtGrantedFlight", NV="JdtOwnNightVision";
    private static boolean available(EntityPlayer p,Ability a) {
        return Abilities.use(worn(p,a),p,a,true);
    }

    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p=event.player;
        if (event.phase!=TickEvent.Phase.END || p instanceof FakePlayer || !p.isEntityAlive()) return;
        World w=p.worldObj;
        NBTTagCompound data=p.getEntityData();
        boolean any=false;
        for (ItemStack s:p.inventory.armorInventory) if (s!=null && s.getItem() instanceof Gear.Armor) {any=true;break;}
        if (!any && !data.hasKey(STEP) && !data.hasKey(FLIGHT_GRANTED) && !data.hasKey(NV)) return;
        if (!p.isSneaking() && available(p,STEPHEIGHT)) {
            if (!data.hasKey(STEP)) data.setFloat(STEP,p.stepHeight);
            p.stepHeight=Math.max(1.01F,p.stepHeight);
        } else if (data.hasKey(STEP)) {
            if (p.stepHeight==1.01F) p.stepHeight=data.getFloat(STEP);
            data.removeTag(STEP);
        }
        if (w.isRemote) {
            if (p.ridingEntity==null && p.moveForward>0 && !p.isSneaking()) {
                Ability mode=p.isInWater()?SWIMSPEED:p.isSprinting()?RUNSPEED:WALKSPEED;
                ItemStack s=worn(p,mode);
                if (Abilities.use(s,p,mode,true)) {
                    float speed=Abilities.level(s,mode)/(mode==SWIMSPEED?50F:p.onGround?25F:100F);
                    p.moveFlying(0,1,speed);
                }
                glide(p);
                if (p.onGround && p.isCollidedHorizontally && p.ticksExisted%5==0 && available(p,PHASE))
                    Controls.NET.sendToServer(new Controls.Key(4));
            }
            return;
        }
        flight(p,data);
        if (p.isBurning() && spend(p,worn(p,EXTINGUISH),EXTINGUISH)) {
            p.extinguish();
            GearEffects.spark(p,worn(p,EXTINGUISH),EXTINGUISH);
            w.playSoundAtEntity(p,JdtSounds.CAUTERIZE,0.5F,1F);
        }
        if (p.isInWater() && p.getAir()<150 && spend(p,worn(p,WATERBREATHING),WATERBREATHING)) {
            p.setAir(300);
            w.playSoundAtEntity(p,JdtSounds.BREATHE,0.5F,1F);
        }
        if (p.ticksExisted%10==0 || !any) {
            PotionEffect effect=p.getActivePotionEffect(Potion.nightVision);
            if (available(p,NIGHTVISION)) {
                if (effect==null || effect.getDuration()<=215 && effect.getAmplifier()==0) {
                    p.addPotionEffect(new PotionEffect(Potion.nightVision.id,235,0,true));
                    data.setBoolean(NV,true);
                }
            } else if (data.hasKey(NV)) {
                if (effect!=null && effect.getDuration()<=235 && effect.getAmplifier()==0 && effect.getIsAmbient())
                    p.removePotionEffect(Potion.nightVision.id);
                data.removeTag(NV);
            }
            if (p.isSneaking() && p.onGround && !p.isRiding() && p instanceof EntityPlayerMP && available(p,PHASE)) phase(p);
        }
    }
    private static void flight(EntityPlayer p,NBTTagCompound data) {
        if (p.capabilities.isCreativeMode) {
            data.removeTag(FLIGHT_GRANTED);
            return;
        }
        // Another flight provider owns this grant. It alone decides when to revoke it.
        if (p.capabilities.allowFlying && !data.getBoolean(FLIGHT_GRANTED)) return;
        ItemStack s=worn(p,FLIGHT);
        if (Abilities.use(s,p,FLIGHT,!p.capabilities.isFlying)) {
            if (!p.capabilities.allowFlying) {
                p.capabilities.allowFlying=true;
                data.setBoolean(FLIGHT_GRANTED,true);
                p.sendPlayerAbilities();
            }
        } else if (data.getBoolean(FLIGHT_GRANTED)) {
            data.removeTag(FLIGHT_GRANTED);
            p.capabilities.allowFlying=false;
            p.capabilities.isFlying=false;
            p.fallDistance=0;
            p.sendPlayerAbilities();
        }
    }
    /** Called after vanilla gravity once per player tick, never from a frame callback. */
    static void glide(EntityPlayer p) {
        if (p.onGround || p.isInWater() || p.isOnLadder() || p.isRiding() || p.capabilities.isFlying
                || p.motionY>=-0.08 || !available(p,ELYTRA)) return;
        Vec3 look=p.getLookVec();
        double horizontal=Math.hypot(look.xCoord,look.zCoord);
        if (horizontal<0.001) return;
        double dive=Math.max(0,-look.yCoord);
        double speed=Math.hypot(p.motionX,p.motionZ);
        // A dive trades altitude for speed. Pulling up trades speed back for lift.
        double lift=Math.min(0.09,speed*0.14*Math.max(0,look.yCoord));
        double forward=Math.min(1.15,speed*0.99+horizontal*(0.042+0.095*dive)-lift*0.65);
        double vx=p.motionX*0.72+look.xCoord/horizontal*forward*0.28;
        double vz=p.motionZ*0.72+look.zCoord/horizontal*forward*0.28;
        double length=Math.hypot(vx,vz);
        if (length>1.15) {vx*=1.15/length;vz*=1.15/length;}
        // Keep tangential movement along a wall. Vanilla resolves any remaining corner collision.
        for (Object raw:p.worldObj.getCollidingBoundingBoxes(p,p.boundingBox.addCoord(vx,0,vz))) {
            net.minecraft.util.AxisAlignedBB box=(net.minecraft.util.AxisAlignedBB)raw;
            vx=box.calculateXOffset(p.boundingBox,vx);
            vz=box.calculateZOffset(p.boundingBox,vz);
        }
        p.motionX=vx;p.motionZ=vz;
        p.motionY=Math.min(-0.03,Math.max(p.motionY,-0.105-0.47*dive)+lift);
        p.fallDistance=0;
    }

    /** Preserve the lateral coordinate. Never disable collisions or cross an unverified cell. */
    static void phase(EntityPlayer p) {
        ItemStack legs=worn(p,PHASE);
        if (!p.onGround || p.isRiding() || p.isInWater() || p.noClip || p.capabilities.isFlying
                || !ready(p,legs,PHASE)) return;
        World w=p.worldObj;
        int y=MathHelper.floor_double(p.posY+0.001);
        int x=MathHelper.floor_double(p.posX),z=MathHelper.floor_double(p.posZ);
        Vec3 dir=p.getLookVec();
        int dx=Math.abs(dir.xCoord)>Math.abs(dir.zCoord)?(int)Math.signum(dir.xCoord):0;
        int dz=dx==0?(int)Math.signum(dir.zCoord):0;
        if (Math.abs(dir.yCoord)>0.75 || dx==0 && dz==0 || y<1 || y+1>=w.getHeight()
                || !WorldAccess.loaded(w,x+dx,y,z+dz)
                || w.getCollidingBoundingBoxes(p,p.boundingBox.getOffsetBoundingBox(dx*0.15,0,dz*0.15)).isEmpty()) return;
        double lateral=dx==0?p.posX-x:p.posZ-z;
        if (lateral<p.width/2 || lateral>1-p.width/2) return;
        for (int steps=1;steps<=4;steps++) {
            x+=dx; z+=dz;
            if (!WorldAccess.loaded(w,x,y,z) || !w.canMineBlock(p,x,y,z)
                    || !dev.jdtgtnh.world.Claims.permits(w,x,y,z,p.getUniqueID())) return;
            double tx=dx==0?p.posX:x+0.5,tz=dz==0?p.posZ:z+0.5;
            if (Travel.fits(w,p,tx,y,tz)) {
                if (steps>1 && World.doesBlockHaveSolidTopSurface(w,x,y-1,z)
                        && w.checkNoEntityCollision(p.boundingBox.getOffsetBoundingBox(tx-p.posX,y-p.posY,tz-p.posZ))
                        && Travel.move(p,Travel.position(w,tx,y,tz),false)) spend(p,legs,PHASE);
                return;
            }
            for (int h=0;h<2;h++) {
                Block b=w.getBlock(x,y+h,z);
                if (b.getBlockHardness(w,x,y+h,z)<0 || b.getMaterial().isLiquid() || w.getTileEntity(x,y+h,z)!=null) return;
            }
        }
    }

    @SubscribeEvent public void jump(LivingEvent.LivingJumpEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer p=(EntityPlayer)event.entityLiving;
        if (!p.isInWater() && !p.capabilities.isFlying && available(p,JUMPBOOST)) {
            p.motionY+=Abilities.level(worn(p,JUMPBOOST),JUMPBOOST)/7.5;
        }
    }
    @SubscribeEvent public void fall(LivingFallEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer) || e.distance<=0) return;
        EntityPlayer p=(EntityPlayer)e.entityLiving;
        ItemStack boots=worn(p,NEGATEFALLDAMAGE);
        int d=Math.max(1,Math.min(4096,(int)e.distance));
        if (Abilities.active(p.getHeldItem(),AIRBURST)
            || e.distance>3 && boots!=null && Abilities.pay(boots,p,d,d*50,p.worldObj.isRemote)
            || e.distance>3 && !p.isSneaking() && available(p,ELYTRA) && p.motionY>=-0.62
                && Abilities.use(worn(p,ELYTRA),p,ELYTRA,p.worldObj.isRemote)) {
            e.distance=0;
            e.setCanceled(true);
        } else if (available(p,JUMPBOOST)) e.distance=Math.max(0,e.distance-Abilities.level(worn(p,JUMPBOOST),JUMPBOOST));
    }
    @SubscribeEvent public void hit(LivingAttackEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer) || e.entityLiving.worldObj.isRemote || e.source==DamageSource.outOfWorld) return;
        EntityPlayer p=(EntityPlayer)e.entityLiving;
        ItemStack chest=worn(p,INVULNERABILITY);
        if (chest!=null && chest.hasTagCompound() && chest.getTagCompound().getLong("JdtInvulnerable")>p.worldObj.getTotalWorldTime()) {
            e.setCanceled(true);
            p.worldObj.playSoundAtEntity(p,JdtSounds.SHIELD,1F,1F);
        } else if (e.source.isFireDamage() && spend(p,worn(p,LAVAIMMUNITY),LAVAIMMUNITY)) {
            p.extinguish();
            e.setCanceled(true);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGH) public void save(LivingDeathEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer) || e.entityLiving.worldObj.isRemote || e.source==DamageSource.outOfWorld) return;
        EntityPlayer p=(EntityPlayer)e.entityLiving;
        if (spend(p,worn(p,DEATHPROTECTION),DEATHPROTECTION)) {
            p.setHealth(Math.min(10,p.getMaxHealth()));
            p.worldObj.playSoundAtEntity(p,JdtSounds.TOTEM,1F,1F);
            e.setCanceled(true);
        }
    }
    public static boolean timeProtected(EntityPlayer p) {return spend(p,worn(p,TIMEPROTECTION),TIMEPROTECTION);}
}
