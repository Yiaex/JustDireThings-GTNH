// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import static dev.jdtgtnh.gear.Ability.*;
import static dev.jdtprobe.WorldProbe.*;

final class GearProbe {
    private final WorldServer w;
    private final EntityPlayerMP p;
    private EntityZombie zombie;
    private EntitySlime slime;
    private EntityPig named;
    private ItemStack helmet;
    private int remaining;
    private long started;
    private double x,z,slimeX,slimeZ;
    // Keep test subjects in range while the client opens the GUI. A jumping slime
    // can otherwise leave the platform or mount the player before the click.
    private void pens(boolean closed) {
        for(int offset:new int[]{-3,3})for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)for(int k=0;k<=2;k++) {
            if(i==0 && j==0 && k<2) continue;
            w.setBlock((int)Math.floor(p.posX)+offset+i,(int)p.posY+k,(int)Math.floor(p.posZ)+j,
                closed ? Blocks.glass : Blocks.air,0,3);
        }
    }

    GearProbe(WorldServer w,EntityPlayerMP p) {this.w=w;this.p=p;}
    private static int energy(ItemStack s) {return ((Chargeable)s.getItem()).getEnergyStored(s);}
    // Special Mobs can replace a just-spawned entity at the end of a later server tick.
    // Follow its original UUID and check that the replacement actually retained Forge data.
    private <T extends EntityLiving> T current(T old,Class<T> type) {
        if (old==null || !old.isDead) return old;
        for(Object o:w.getEntitiesWithinAABB(type,old.boundingBox.expand(3,3,3))) {
            T subject=type.cast(o);
            if (!subject.isDead && old.getUniqueID().equals(subject.getUniqueID())) return subject;
        }
        return old;
    }
    private void refresh(){
        zombie=current(zombie,EntityZombie.class);
        slime=current(slime,EntitySlime.class);
    }
    // Exercise the actual EntityCreature acquisition branch without depending on daylight or a random AI roll.
    private static final class LegacySpider extends EntitySpider {
        Entity candidate;
        LegacySpider(World world){super(world);}
        @Override protected Entity findPlayerToAttack(){return candidate;}
        void seek(){super.updateEntityActionState();}
    }
    private static final class DirectSlime extends EntitySlime {
        Entity seen;
        DirectSlime(World world){super(world);}
        @Override public void faceEntity(Entity target,float yaw,float pitch) {seen=target;}
        void seek(){super.updateEntityActionState();}
    }
    void passives() {
        ItemStack helm=full("eclipsealloy_helmet");
        test(!p.capabilities.isCreativeMode && Abilities.active(helm,MINDFOG),"survival helmet with Mind Fog installed");
        p.inventory.armorInventory[3]=helm;
        EntityZombie m=new EntityZombie(w);
        m.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40);
        m.setPosition(p.posX,p.posY,p.posZ+12);
        m.setAttackTarget(p);m.setRevengeTarget(p);
        test(m.getAttackTarget()==null && m.getAITarget()==null,"Mind Fog blocks distant zombie target and revenge");
        m.setPosition(p.posX,p.posY,p.posZ+3);m.setAttackTarget(p);
        test(m.getAttackTarget()==p,"Mind Fog allows close detection");
        m.setPosition(p.posX,p.posY,p.posZ+12);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent(m));
        test(m.getAttackTarget()==null,"Mind Fog clears existing pursuit after leaving range");
        LegacySpider spider=new LegacySpider(w);
        spider.candidate=p;
        spider.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        spider.setPosition(p.posX+7,p.posY,p.posZ);
        spider.seek();
        test(spider.getEntityToAttack()==null,"Mind Fog blocks legacy spider AI before pathfinding");
        DirectSlime direct=new DirectSlime(w);
        direct.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        direct.setPosition(p.posX-9,p.posY,p.posZ);
        direct.seek();
        test(direct.seen==null,"Mind Fog hides wearer from direct slime search");
        Abilities.toggle(helm,MINDFOG,false);
        direct.seek();
        test(direct.seen==p,"disabling Mind Fog restores direct slime search");
        spider.seek();m.setAttackTarget(p);
        test(spider.getEntityToAttack()==p && m.getAttackTarget()==p,"disabling Mind Fog restores both AI paths");
        Abilities.toggle(helm,MINDFOG,false);
        ((Chargeable)helm.getItem()).extractEnergy(helm,500000,false);
        m.setAttackTarget(p);
        test(m.getAttackTarget()==p,"empty helmet cannot suppress targeting");
        p.inventory.armorInventory[3]=null;

        // Match the default ranges of the JDT tiers, including an out-of-charge check on EV.
        for(int i=0;i<4;i++) {
            ItemStack s=full(Content.METALS[i]+"_helmet");
            if(!Abilities.installed(s,MINDFOG)) continue;
            p.inventory.armorInventory[3]=s;
            double reach=m.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue()/(i+2);
            m.setPosition(p.posX+reach-.25,p.posY,p.posZ);m.setAttackTarget(p);
            boolean close=m.getAttackTarget()==p;
            m.setPosition(p.posX+reach+.25,p.posY,p.posZ);m.setAttackTarget(p);
            test(close && m.getAttackTarget()==null,"Mind Fog T"+(i+1)+" follow range divisor "+(i+2));
        }
        p.inventory.armorInventory[3]=null;
    }
    ItemStack prepare(){
        helmet=full("eclipsealloy_helmet");
        p.inventory.armorInventory[3]=helmet;
        pens(true);
        zombie=new EntityZombie(w);
        zombie.setCustomNameTag("Named hostile");
        zombie.setCurrentItemOrArmor(4,new ItemStack(Blocks.pumpkin));
        zombie.setPosition(p.posX-3,p.posY,p.posZ);
        slime=new EntitySlime(w);
        NBTTagCompound slimeTag=new NBTTagCompound();
        slime.writeToNBT(slimeTag);
        slimeTag.setInteger("Size",0);
        slime.readFromNBT(slimeTag);
        slime.setPosition(p.posX+3,p.posY,p.posZ);
        named=new EntityPig(w);
        named.setCustomNameTag("Protected");
        named.setPosition(p.posX,p.posY,p.posZ+2);
        test(w.spawnEntityInWorld(zombie) && w.spawnEntityInWorld(slime) && w.spawnEntityInWorld(named),
            "real zombie, slime and named creature present");
        return helmet;
    }
    void applied() {
        refresh();
        test(slime.isEntityAlive(),"NOAI slime alive before opening enclosure");
        pens(false);
        test(zombie.getEntityData().getBoolean("JdtNoAI") && slime.getEntityData().getBoolean("JdtNoAI")
            && !named.getEntityData().getBoolean("JdtNoAI"),"NOAI from helmet GUI freezes named hostile and slime, protects named pig"
            +" (distance "+zombie.getDistanceToEntity(p)+"/"+slime.getDistanceToEntity(p)+")");
        test(energy(helmet)==300000 && Abilities.remaining(helmet,NOAI,w.getTotalWorldTime())>2270,
            "NOAI pays per creature, remaining "+energy(helmet)+" RF with cooldown");
        test(!GearEffects.invoke(p,helmet,NOAI) && energy(helmet)==300000,"NOAI recast on cooldown cannot spend charge");
        zombie.setAttackTarget(p);zombie.setRevengeTarget(p);
        slime.setAttackTarget(p);
        test(zombie.getAttackTarget()==null && zombie.getAITarget()==null && slime.getAttackTarget()==null,
            "NOAI rejects retaliation and new targets");
        started=w.getTotalWorldTime();
        zombie.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,200,0));
        remaining=zombie.getActivePotionEffect(Potion.moveSlowdown).getDuration();
        x=zombie.posX;z=zombie.posZ;slimeX=slime.posX;slimeZ=slime.posZ;
        float hp=p.getHealth();
        test(!p.attackEntityFrom(DamageSource.causeMobDamage(slime),1F) && hp==p.getHealth() && slime.isEntityAlive(),
            "frozen slime contact cannot deal damage");
    }
    void verify() {
        refresh();
        test(zombie.getEntityData().getBoolean("JdtNoAI") && slime.getEntityData().getBoolean("JdtNoAI"),
            "NOAI retained on "+zombie.getClass().getSimpleName()+" and "+slime.getClass().getSimpleName());
        test(zombie.isEntityAlive() && slime.isEntityAlive(),"NOAI both subjects alive, HP "
            +zombie.getHealth()+"/"+slime.getHealth()+" dead "+zombie.isDead+"/"+slime.isDead);
        test(zombie.getNavigator().noPath() && zombie.getAttackTarget()==null,
            "NOAI no path or target, path="+!zombie.getNavigator().noPath()+" target="+(zombie.getAttackTarget()!=null));
        long elapsed=w.getTotalWorldTime()-started;
        test(elapsed>=20 && Math.hypot(x-zombie.posX,z-zombie.posZ)<0.02
            && Math.hypot(slimeX-slime.posX,slimeZ-slime.posZ)<0.02,
            "NOAI no horizontal motion over 26 live ticks ("+elapsed+"t xz "
            +Math.hypot(x-zombie.posX,z-zombie.posZ)+"/"+Math.hypot(slimeX-slime.posX,slimeZ-slime.posZ)+")");
        PotionEffect slow=zombie.getActivePotionEffect(Potion.moveSlowdown);
        test(slow!=null && slow.getDuration()<=remaining-20,"NOAI keeps normal potion timers: "
            +remaining+" to "+(slow==null?"none":slow.getDuration()));
        NBTTagCompound save=new NBTTagCompound();
        // Special Mobs can replace our subject. Loading e.g. a Hungry Zombie's attributes
        // into a vanilla zombie is not how the chunk loader restores the entity.
        if (!zombie.writeToNBTOptional(save)) throw new AssertionError("cannot serialize NOAI subject");
        EntityZombie reloaded=(EntityZombie)net.minecraft.entity.EntityList.createEntityFromNBT(save,w);
        // Forge reuses the supplied ForgeData compound. A control must own a deep copy.
        EntityZombie control=(EntityZombie)net.minecraft.entity.EntityList.createEntityFromNBT((NBTTagCompound)save.copy(),w);
        control.getEntityData().removeTag("JdtNoAI");
        reloaded.setAttackTarget(p);
        test(reloaded.getClass()==zombie.getClass() && reloaded.getEntityData().getBoolean("JdtNoAI")
            && reloaded.getAttackTarget()==null,"NOAI persists through entity NBT reload "+save.getString("id"));
        float normal=damage(control), frozen=damage(reloaded);
        test(normal>0 && frozen>0,"NOAI mob still takes damage, control="+normal+" frozen="+frozen);
        EntityZombie vanilla=new EntityZombie(w);
        vanilla.getEntityData().setBoolean("JdtNoAI",true);
        test(damage(vanilla)>0,"NOAI unarmored vanilla zombie takes generic damage");
    }
    private float damage(EntityZombie target) {
        float hp=target.getHealth(), shield=target.getAbsorptionAmount();
        boolean hit=target.attackEntityFrom(DamageSource.generic,3F);
        float lost=hp-target.getHealth()+shield-target.getAbsorptionAmount();
        out.println("HIT "+target.getClass().getSimpleName()+" frozen="+target.getEntityData().getBoolean("JdtNoAI")
            +" accepted="+hit+" hp="+hp+"->"+target.getHealth()+" shield="+shield+"->"+target.getAbsorptionAmount()
            +" armor="+target.getTotalArmorValue()+" effects="+target.getActivePotionEffects());
        return hit?lost:0F;
    }
    void rearm(){
        restore();
        pens(true);
        helmet=full("eclipsealloy_helmet");
        Abilities.toggle(helmet,NOAI,false);
        Abilities.bind(helmet,NOAI);
        p.inventory.armorInventory[3]=helmet;
        p.inventoryContainer.detectAndSendChanges();
        zombie=new EntityZombie(w);
        zombie.setCurrentItemOrArmor(4,new ItemStack(Blocks.pumpkin));
        zombie.setPosition(p.posX-3,p.posY,p.posZ);
        w.spawnEntityInWorld(zombie);
    }
    boolean usedKey() {refresh();return zombie.getEntityData().getBoolean("JdtNoAI");}
    void afterKey() {
        test(usedKey() && energy(helmet)==400000 && Abilities.remaining(helmet,NOAI,w.getTotalWorldTime())>2250,
            "client armor key packet activates re-enabled NOAI in survival");
        pens(false);
        restore();
    }
    void restore(){
        refresh();
        for(EntityLiving mob:new EntityLiving[]{zombie,slime,named})if(mob!=null)mob.setDead();
    }
}
