package dev.jdtgtnh.gear;

import java.util.List;
import dev.jdtgtnh.item.Canisters;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;

/** The bow carries one, two, three or four potion canisters, including when upgraded. */
public final class BowSlots extends InventoryBasic {
    private static final String KEY="JdtBowSlot";
    public BowSlots(ItemStack bow) {
        super("JDT",true,Gear.tier(bow.getItem()));
        if (bow.hasTagCompound())for (int i=0;i<getSizeInventory();i++) {
            ItemStack stack=ItemStack.loadItemStackFromNBT(bow.getTagCompound().getCompoundTag(KEY+i));
            if (isItemValidForSlot(i,stack))setInventorySlotContents(i,stack);
        }
    }
    @Override public int getInventoryStackLimit(){return 1;}
    @Override public boolean isItemValidForSlot(int i,ItemStack stack) {
        return stack!=null && stack.stackSize==1 && stack.getItem() instanceof Canisters.Potions;
    }
    public void save(ItemStack bow) {
        if (bow==null || !(bow.getItem() instanceof Gear.Bow)) return;
        NBTTagCompound tag=Abilities.tag(bow);
        for (int i=0;i<getSizeInventory();i++) {
            ItemStack s=getStackInSlot(i);
            if (isItemValidForSlot(i,s))tag.setTag(KEY+i,s.writeToNBT(new NBTTagCompound()));
            else tag.removeTag(KEY+i);
        }
    }
    public static ItemStack mix(ItemStack bow,int mb,boolean consume) {
        if (!(bow.getItem() instanceof Gear.Bow) || mb<=0 || !bow.hasTagCompound())return null;
        BowSlots slots=new BowSlots(bow);
        NBTTagList effects=new NBTTagList();
        for (int i=0;i<slots.getSizeInventory();i++) {
            ItemStack tank=slots.getStackInSlot(i);
            if(tank==null)continue;
            ItemStack drink=Canisters.Potions.draw(tank,mb,false);
            if(drink==null) continue;
            List<?> list=Items.potionitem.getEffects(drink);
            if (list==null || list.isEmpty())continue;
            for (Object effect:list)effects.appendTag(((PotionEffect)effect).writeCustomPotionEffectToNBT(new NBTTagCompound()));
            if (consume)Canisters.Potions.draw(tank,mb,true);
        }
        if(effects.tagCount()==0)return null;
        ItemStack combined=new ItemStack(Items.potionitem);
        Abilities.tag(combined).setTag("CustomPotionEffects",effects);
        if (consume)slots.save(bow);
        return combined;
    }
}
