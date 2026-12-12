package dev.jdtgtnh.gear;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** A paid scan grants a ten-second local view of blocks already received by the client. */
public final class Scans {
    private Scans() {}
    public static boolean begin(EntityPlayer p,ItemStack s,Ability a) {
        long now=p.worldObj.getTotalWorldTime();
        if (now<Abilities.tag(s).getLong("JdtScanUntil") && Abilities.tag(s).getLong("JdtScanUntil")-now>190) return false;
        if (!Abilities.use(s,p,a,false)) return false;
        NBTTagCompound n=Abilities.tag(s);
        n.setString("JdtScan",a.key);
        n.setLong("JdtScanUntil",now+200);
        n.setInteger("JdtScanDimension",p.dimension);
        p.worldObj.playSoundAtEntity(p,"justdirethings:beep",0.65F,1.2F);
        return true;
    }
    public static Ability current(EntityPlayer p,ItemStack s) {
        if (s==null || !s.hasTagCompound()) return null;
        NBTTagCompound n=s.getTagCompound();
        long left=n.getLong("JdtScanUntil")-p.worldObj.getTotalWorldTime();
        if (left<=0 || left>200 || n.getInteger("JdtScanDimension")!=p.dimension) return null;
        for (Ability a:new Ability[]{Ability.MOBSCANNER,Ability.ORESCANNER,Ability.GLOWING,Ability.OREXRAY})
            if (a.key.equals(n.getString("JdtScan")) && Abilities.active(s,a)) return a;
        return null;
    }
}
