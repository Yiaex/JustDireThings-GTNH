package dev.jdtgtnh.machine;

import dev.jdtgtnh.fluid.Fluids;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

public final class Experience {
    public static final int MB_PER_POINT = 20;
    private Experience() {}
    public static int total(EntityPlayer p) {
        int level = p.experienceLevel;
        if (level < 0 || level > 20000) return -1;
        long n;
        if (level <= 15) n = level * 17L;
        else if (level <= 30) n = 255L + (level-15L) * (34+3*(level-16))/2;
        else n = 825L + (level-30L) * (124+7*(level-31))/2;
        n += Math.round(p.experience * p.xpBarCap());
        return (int)n;
    }
    public static void set(EntityPlayer p, int value) {
        p.experience = 0;
        p.experienceTotal = 0;
        p.experienceLevel = 0;
        // Avoid the vanilla float accumulator losing points when adding many levels.
        int left = Math.max(0,value);
        while (left >= p.xpBarCap()) { left -= p.xpBarCap(); p.experienceLevel++; }
        p.experience = (float)left / p.xpBarCap();
        p.experienceTotal = value;
        if (p instanceof EntityPlayerMP) ((EntityPlayerMP)p).setPlayerHealthUpdated();
    }
    public static boolean transfer(MachineTile t, EntityPlayer p, int request) {
        if (t.kind != MachineKind.XP || request == 0 || p.worldObj.isRemote || p.worldObj!=t.getWorld() || !p.isEntityAlive() || p instanceof net.minecraftforge.common.util.FakePlayer) return false;
        int held = total(p);
        if (held < 0) return false;
        if (request > 0) {
            int n = Math.min(Math.min(request,held),(t.kind.tank-t.tank.getFluidAmount())/MB_PER_POINT);
            if (n <= 0) return false;
            t.fill(ForgeDirection.UNKNOWN,new FluidStack(Fluids.TYPES.get("xp"),n*MB_PER_POINT),true);
            set(p,held-n);
        } else {
            int n = (int)Math.min(-(long)request,t.tank.getFluidAmount()/MB_PER_POINT);
            if (n <= 0 || held > 825L+19971L*(124+7*19970)/2-1-n) return false;
            t.drain(ForgeDirection.UNKNOWN,n*MB_PER_POINT,true);
            set(p,held+n);
        }
        return true;
    }
    static boolean collect(MachineTile m) {
        boolean changed = false;
        if (m.settings.orbs) for (Object obj : m.getWorld().getEntitiesWithinAABB(EntityXPOrb.class,m.area())) {
            EntityXPOrb orb = (EntityXPOrb)obj;
            int amount = orb.getXpValue();
            if (orb.isDead || amount < 1 || amount > (m.kind.tank-m.tank.getFluidAmount())/MB_PER_POINT) continue;
            FluidStack fluid = new FluidStack(Fluids.TYPES.get("xp"),amount*MB_PER_POINT);
            if (m.fill(ForgeDirection.UNKNOWN,fluid,false) != fluid.amount) continue;
            m.fill(ForgeDirection.UNKNOWN,fluid,true);
            orb.setDead();
            changed = true;
        }
        if (m.settings.mode == 1) {
            for (Object obj : m.getWorld().getEntitiesWithinAABB(EntityPlayer.class,m.area())) {
                EntityPlayer player = (EntityPlayer)obj;
                if (m.settings.ownerOnly && !m.isOwner(player) || player.capabilities.isCreativeMode || !player.isEntityAlive()) continue;
                int n = total(player);
                int level = m.settings.amount;
                int target = 0;
                for (int i=0;i<level;i++) target += i < 15 ? 17 : i < 30 ? 17+3*(i-15) : 62+7*(i-30);
                if (n >= 0) changed |= transfer(m,player,n-target);
            }
        }
        if (changed && m.settings.particles) ((net.minecraft.world.WorldServer)m.getWorld()).func_147487_a(
            "happyVillager",m.xCoord+0.5,m.yCoord+1.1,m.zCoord+0.5,4,0.25,0.1,0.25,0);
        return changed;
    }
}
