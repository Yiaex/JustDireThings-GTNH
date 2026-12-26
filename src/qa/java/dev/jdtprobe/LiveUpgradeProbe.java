// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import java.util.ArrayList;
import java.util.List;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.BowSlots;
import dev.jdtgtnh.gear.GearEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;

import static dev.jdtgtnh.gear.Ability.*;
import static dev.jdtprobe.WorldProbe.*;

/** Optional field run. Let the normal world event bus tick projectiles and clouds after the triggering action. */
final class LiveUpgradeProbe {
    private final WorldServer w;
    private final EntityPlayerMP p;
    private final int x,y,z;
    private final List<Entity> subjects=new ArrayList<>();
    private EntityPig visitor;
    private EntityArrow homing,phase,control;
    private int age;

    LiveUpgradeProbe(WorldServer w,EntityPlayerMP p,int x,int y,int z) {
        this.w=w;this.p=p;this.x=x;this.y=y;this.z=z;
    }

    private static int charge(ItemStack s) {
        return ((Chargeable)s.getItem()).getEnergyStored(s);
    }

    private static ItemStack charged(String id,Ability... abilities) {
        ItemStack item=new ItemStack(Content.find(id));
        for (Ability a:abilities) Abilities.install(item,a);
        ((Chargeable)item.getItem()).receiveEnergy(item,500000,false);
        return item;
    }

    private ItemStack bow(Ability... abilities) {
        ItemStack item=charged("bow_eclipsealloy",abilities);
        p.inventory.setInventorySlotContents(p.inventory.currentItem,item);
        return item;
    }

    private <T extends Entity> T add(T e,double dx,double dy,double dz) {
        e.setPosition(x+dx,y+dy,z+dz);
        if (!w.spawnEntityInWorld(e)) throw new AssertionError("Could not spawn test entity "+e.getClass());
        subjects.add(e);
        return e;
    }

    private EntityArrow arrow(double dx,double dy,double dz,double vx,double vz) {
        EntityArrow a=new EntityArrow(w);
        a.shootingEntity=p;
        a.motionX=vx;a.motionY=0;a.motionZ=vz;
        return add(a,dx,dy,dz);
    }

    private void timeCrystal() {
        ItemStack crystal=new ItemStack(Content.find("time_crystal"));
        ItemStack before=p.inventory.armorInventory[2];
        ItemStack chest=charged("eclipsealloy_chestplate",TIMEPROTECTION);
        PotionEffect speed=p.getActivePotionEffect(Potion.moveSpeed),slow=p.getActivePotionEffect(Potion.moveSlowdown);
        try {
            p.removePotionEffect(Potion.moveSpeed.id);
            p.removePotionEffect(Potion.moveSlowdown.id);
            p.inventory.armorInventory[2]=chest;
            // Bound the number of calls instead of changing the world's random generator.
            for(int i=0;i<12000 && charge(chest)==500000;i++)
                crystal.getItem().onUpdate(crystal,w,p,0,false);
            test(charge(chest)==495000 && !affected(),"Time Protection suppresses a real crystal roll for 5000 RF");
            Abilities.toggle(chest,TIMEPROTECTION,false);
            for(int i=0;i<12000 && !affected();i++)
                crystal.getItem().onUpdate(crystal,w,p,0,false);
            test(affected() && charge(chest)==495000,"Disabled Time Protection allows the crystal effect without paying");
        } finally {
            p.inventory.armorInventory[2]=before;
            p.removePotionEffect(Potion.moveSpeed.id);
            p.removePotionEffect(Potion.moveSlowdown.id);
            if(speed!=null)p.addPotionEffect(speed);
            if(slow!=null)p.addPotionEffect(slow);
        }
    }

    private boolean affected() {
        return p.isPotionActive(Potion.moveSpeed) || p.isPotionActive(Potion.moveSlowdown);
    }

    private void start() {
        timeCrystal();
        EntityZombie mob=add(new EntityZombie(w),-3.5,0,-5.5);
        bow(HOMING);
        homing=arrow(-5.5,1,-5.5,0,.7);
        for(int k=5;k<=6;k++)w.setBlock(x+3,y+1,z+k,Blocks.stone);
        bow(PHASE);
        phase=arrow(2.5,1.5,5.5,1,0);
        bow();
        control=arrow(2.5,1.5,6.5,1,0);

        ItemStack epic=bow(EPICARROW);
        test(GearEffects.invoke(p,epic,EPICARROW),"Arm a single Epic Arrow for subsequent hits");
        EntityPig struck=add(new EntityPig(w),-3.5,0,-2.5);
        EntityArrow first=arrow(-3.5,.4,-2.5,0,-.1);
        struck.attackEntityFrom(DamageSource.causeArrowDamage(first,p),1);
        first.setDead();
        int redirected=0;
        for(Object o:w.getEntitiesWithinAABB(EntityArrow.class,struck.boundingBox.expand(2,2,2))) {
            EntityArrow a=(EntityArrow)o;
            NBTTagCompound n=a.getEntityData().getCompoundTag("JdtArrow");
            if(a!=first && !a.isDead && a.shootingEntity==p && n.getInteger("chain")==9
                    && n.getBoolean("hit"+struck.getUniqueID()) && a.motionZ<0 && a.canBePickedUp==0) {
                redirected++;
                a.setDead();
            }
        }
        test(redirected==1 && charge(epic)==400000 && mob.isEntityAlive(),
            "Epic Arrow redirects once after damage, excludes first target and charges only once");

        ItemStack lingering=bow(LINGERING);
        ItemStack can=full("potion_canister");
        Abilities.tag(can).setTag("JdtPotion",new ItemStack(Items.potionitem,1,8194).writeToNBT(new NBTTagCompound()));
        Abilities.tag(can).setInteger("JdtPotionMB",250);
        BowSlots slots=new BowSlots(lingering);
        slots.setInventorySlotContents(0,can);slots.save(lingering);
        EntityPig impact=add(new EntityPig(w),-4.5,0,4.5);
        EntityArrow cloud=arrow(-4.5,.4,4.5,0,.1);
        impact.attackEntityFrom(DamageSource.causeArrowDamage(cloud,p),1);
        cloud.setDead();
        impact.setDead();
        visitor=add(new EntityPig(w),-4.5,0,4.5);
        test(!visitor.isPotionActive(Potion.moveSpeed) && charge(lingering)==499000
                && new BowSlots(lingering).getStackInSlot(0).getTagCompound().getInteger("JdtPotionMB")==200,
            "Lingering alone spends 50 mB and 1000 RF without immediate splash");
    }

    boolean tick() {
        if(age++==0) {
            start();
            return false;
        }
        if(age==2) {
            test(homing.motionX>.25 && homing.posX>x-5.4,
                "Homing turns toward an off-axis hostile on the next world tick");
            test(phase.posX>x+4.5 && control.posX<x+3.5 && w.getBlock(x+3,y+1,z+5)==Blocks.stone,
                "Phase crosses a solid block while the control stops, block remains intact");
            for (Entity e:subjects) if(e!=visitor)e.setDead();
        }
        if(age==16) test(!visitor.isPotionActive(Potion.moveSpeed),"No lingering pulse during the first 15 ticks");
        visitor.setPosition(x-4.5,y,z+4.5);
        if(age<23)return false;
        test(visitor.isEntityAlive() && visitor.isPotionActive(Potion.moveSpeed),
            "Lingering cloud affects a different mob after 20 live ticks");
        return true;
    }

    void restore() {
        for(Entity e:subjects)e.setDead();
        for(Object o:w.getEntitiesWithinAABB(EntityArrow.class,AxisAlignedBB.getBoundingBox(x-8,y-2,z-8,x+9,y+5,z+9)))
            if(((EntityArrow)o).shootingEntity==p)((EntityArrow)o).setDead();
    }
}
