package dev.jdtgtnh.item;

import java.util.List;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;

public class Portable extends Item {
    protected final String hint;
    public Portable(String hint) {
        this.hint=hint;
        setMaxStackSize(1);
    }
    public static String tr(String id,Object... args) { return StatCollector.translateToLocalFormatted("jdt.item."+id,args); }
    public static void message(EntityPlayer p,String id,Object... args) {
        if (!p.worldObj.isRemote) p.addChatComponentMessage(new ChatComponentTranslation("jdt.item."+id,args));
    }
    public static int number(ItemStack s,String k) {
        return s!=null && s.hasTagCompound()?s.getTagCompound().getInteger(k):0;
    }
    public static boolean flag(ItemStack s,String k) {
        return s!=null && s.hasTagCompound() && s.getTagCompound().getBoolean(k);
    }
    @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
    public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced) {
        if (Abilities.capacity(s)>0) lines.add("§b"+((Chargeable)this).getEnergyStored(s)+" / "+Abilities.capacity(s)+" RF");
        if (hint!=null) lines.add("§7"+tr(hint));
    }
    @Override public boolean showDurabilityBar(ItemStack stack) {
        return Abilities.capacity(stack)>0 || super.showDurabilityBar(stack);
    }
    @Override public double getDurabilityForDisplay(ItemStack stack) {
        return Abilities.capacity(stack)>0 ? ((Chargeable)this).fractionEmpty(stack) : super.getDurabilityForDisplay(stack);
    }
}
