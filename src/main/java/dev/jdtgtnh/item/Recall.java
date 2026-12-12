package dev.jdtgtnh.item;

import java.util.List;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.world.InventoryTile;
import dev.jdtgtnh.world.Travel;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public final class Recall extends Portable {
    private static final String KEY="JdtDeathReturn";
    public Recall(){super("recall_hint");}

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void death(LivingDeathEvent ev) {
        if (!(ev.entityLiving instanceof EntityPlayerMP) || ev.entityLiving instanceof FakePlayer || ev.entityLiving.worldObj.isRemote) return;
        EntityPlayer p=(EntityPlayer)ev.entityLiving;
        for (int i=0;i<36;i++) {
            ItemStack s=p.inventory.getStackInSlot(i);
            if (s==null || s.getItem()!=this || bound(s)!=null) continue;
            NBTTagCompound loc=Travel.location(p);
            if (!Travel.valid(loc)) return;
            p.getEntityData().setTag(KEY,loc);
            p.inventory.decrStackSize(i,1);
            return;
        }
    }
    @SubscribeEvent public void respawn(PlayerEvent.Clone ev) {
        if (!ev.wasDeath || ev.entityPlayer.worldObj.isRemote) return;
        NBTTagCompound original=ev.original.getEntityData();
        if (!original.hasKey(KEY,10)) return;
        NBTTagCompound loc=original.getCompoundTag(KEY);
        original.removeTag(KEY);
        ev.entityPlayer.getEntityData().removeTag(KEY);
        if (!Travel.valid(loc)) return;
        ItemStack stack=new ItemStack(this);
        Abilities.tag(stack).setTag(KEY,loc);
        EntityPlayer p=ev.entityPlayer;
        if (!p.inventory.addItemStackToInventory(stack)) InventoryTile.drop(p.worldObj,p.posX,p.posY,p.posZ,stack);
    }
    private static NBTTagCompound bound(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(KEY,10) ? s.getTagCompound().getCompoundTag(KEY) : null;
    }
    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
        if (bound(s)!=null) p.setItemInUse(s,getMaxItemUseDuration(s));
        else message(p,"recall_hint");
        return s;
    }
    @Override public int getMaxItemUseDuration(ItemStack s){return 72000;}
    @Override public EnumAction getItemUseAction(ItemStack s){return EnumAction.bow;}
    @Override public void onPlayerStoppedUsing(ItemStack s,World w,EntityPlayer p,int left) {
        if (w.isRemote || getMaxItemUseDuration(s)-left<20 || bound(s)==null) return;
        if (Travel.move(p,bound(s),true)) {
            if (!p.capabilities.isCreativeMode) s.stackSize--;
            p.inventory.markDirty();
        } else message(p,"destination_blocked");
    }
    @Override @SideOnly(Side.CLIENT) public boolean hasEffect(ItemStack s,int pass){return bound(s)!=null;}
    @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
    public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean more) {
        if (bound(s)!=null) lines.add("§d"+Travel.display(bound(s)));
        super.addInformation(s,p,lines,more);
    }
}
