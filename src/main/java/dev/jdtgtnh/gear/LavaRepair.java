package dev.jdtgtnh.gear;

import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Blazegold floats over one lava source for 80 ticks and turns it into obsidian. */
public final class LavaRepair extends EntityItem {
    private int x,y,z,progress;
    public LavaRepair(World world) {
        super(world);
        isImmuneToFire=true;
    }
    public LavaRepair(World world,Entity from,ItemStack stack) {
        super(world,from.posX,from.posY,from.posZ,stack);
        isImmuneToFire=true;
        motionX=from.motionX;motionY=from.motionY;motionZ=from.motionZ;
        if (from instanceof EntityItem) {
            EntityItem item=(EntityItem)from;
            age=item.age;lifespan=item.lifespan;
            delayBeforeCanPickup=item.delayBeforeCanPickup;
            setOwner(item.getOwner());setThrower(item.getThrower());
        }
    }
    @Override public boolean attackEntityFrom(DamageSource src,float amount) {
        return !src.isFireDamage() && super.attackEntityFrom(src,amount);
    }
    private boolean source() {
        if (!WorldAccess.loaded(worldObj,x,y,z)) return false;
        Block b=worldObj.getBlock(x,y,z);
        return (b==Blocks.lava || b==Blocks.flowing_lava) && worldObj.getBlockMetadata(x,y,z)==0;
    }
    @Override public void onUpdate() {
        super.onUpdate();
        if (isDead || worldObj.isRemote) return;
        if (progress==0) {
            x=MathHelper.floor_double(posX);
            y=MathHelper.floor_double(posY);
            z=MathHelper.floor_double(posZ);
            if (!source() && posY-y<0.25) y--;
        }
        if (!source() || !Abilities.active(getEntityItem(),Ability.LAVAREPAIR)
                || getDistanceSq(x+0.5,y+1,z+0.5)>9) {progress=0;return;}
        motionX=motionY=motionZ=0;
        setPosition(x+0.5,y+1.25+Math.sin(ticksExisted*0.25)*0.065,z+0.5);
        velocityChanged=true;
        delayBeforeCanPickup=5;
        if (++progress<80) return;
        progress=0;
        if (WorldAccess.replace(worldObj,x,y,z,worldObj.getBlock(x,y,z),0,Blocks.obsidian,0)) {
            ItemStack item=getEntityItem().copy();
            item.getItem().setDamage(item,0);
            setEntityItemStack(item);
            worldObj.playSoundEffect(posX,posY,posZ,"random.fizz",0.7F,1F);
            motionY=0.15;
        } else {
            // A protection mod denied the change. Return the original item to pickup height.
            motionY=0.35;
        }
    }
    @Override public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setIntArray("JdtLava",new int[]{x,y,z,progress});
    }
    @Override public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        int[] a=n.getIntArray("JdtLava");
        if (a.length==4) {x=a[0];y=a[1];z=a[2];progress=Math.max(0,Math.min(79,a[3]));}
    }
}
