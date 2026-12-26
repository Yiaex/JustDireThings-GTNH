package dev.jdtgtnh.gear;

import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;

import dev.jdtgtnh.energy.Chargeable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public final class Abilities {
    private static final Map<Item, EnumSet<Ability>> SUPPORTED = new IdentityHashMap<>();
    private static final Map<Item, EnumSet<Ability>> INNATE = new IdentityHashMap<>();

    private Abilities() {}
    public static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }

    public static void support(Item item, Ability ability) {
        SUPPORTED.computeIfAbsent(item, k -> EnumSet.noneOf(Ability.class)).add(ability);
        if (ability.innate()) INNATE.computeIfAbsent(item, k -> EnumSet.noneOf(Ability.class)).add(ability);
    }

    public static boolean compatible(Item item, Ability a) {
        EnumSet<Ability> set = SUPPORTED.get(item);
        return set != null && set.contains(a);
    }

    public static boolean installed(ItemStack stack, Ability a) {
        if (stack == null || !compatible(stack.getItem(), a)) return false;
        EnumSet<Ability> innate = INNATE.get(stack.getItem());
        return (innate != null && innate.contains(a)) || stack.hasTagCompound()
            && stack.getTagCompound().getBoolean("JdtUpgrade." + a.key);
    }

    public static boolean active(ItemStack stack, Ability a) {
        return Gear.enabled(stack) && installed(stack, a) && (!stack.hasTagCompound() || !stack.getTagCompound().getBoolean("JdtOff." + a.key));
    }

    public static int maxLevel(ItemStack stack,Ability a) {
        if (stack!=null && stack.getItem() instanceof dev.jdtgtnh.item.MotionWand)
            return ((dev.jdtgtnh.item.MotionWand)stack.getItem()).max(a);
        int t=stack==null?0:Gear.tier(stack.getItem());
        switch (a) {
            case HAMMER: return Math.max(1, t-1);
            case RUNSPEED: case WALKSPEED: case SWIMSPEED: case GROUNDSTOMP: case JUMPBOOST:
                return t==4?5:Math.max(1,t);
            default: return 1;
        }
    }

    public static int level(ItemStack stack, Ability a) {
        if (!active(stack, a)) return 0;
        int max = maxLevel(stack,a);
        int level = stack.hasTagCompound() ? stack.getTagCompound().getInteger("JdtLevel." + a.key) : 0;
        return level==0 ? max : Math.max(1, Math.min(max, level));
    }

    public static int cooldown(ItemStack stack,Ability a) {
        int tier = Gear.tier(stack.getItem());
        switch (a) {
            case INVULNERABILITY: return tier<3?1200:tier==3?600:400;
            case PHASE: return 10;
            case GROUNDSTOMP: return 200;
            case EXTINGUISH: return tier<3?200:tier==3?100:40;
            case STUPEFY: return (5-tier)*200;
            case CAUTERIZEWOUNDS: return 1200;
            case DECOY: return tier==4?1200:2400;
            case EARTHQUAKE: return 800;
            case DEATHPROTECTION: return 6000;
            case DEBUFFREMOVER: return 400;
            case NOAI: case EPICARROW: return 2400;
            default: return 0;
        }
    }
    public static int remaining(ItemStack stack,Ability a,long now) {
        if (stack==null || !stack.hasTagCompound()) return 0;
        long left=stack.getTagCompound().getLong("JdtReady."+a.key)-now;
        return left<=0 || left>cooldown(stack,a) ? 0:(int)left;
    }
    public static void timer(ItemStack stack,Ability a,long now) {
        if (cooldown(stack,a)>0) tag(stack).setLong("JdtReady."+a.key,now+cooldown(stack,a));
    }

    public static boolean configurable(ItemStack s) {
        return s!=null && (Gear.isTool(s) || SUPPORTED.containsKey(s.getItem()) || s.getItem() instanceof dev.jdtgtnh.item.Portals.Gun);
    }

    public static java.util.List<Ability> choices(ItemStack s) {
        java.util.List<Ability> list=new java.util.ArrayList<>();
        if (s!=null && SUPPORTED.containsKey(s.getItem())) for (Ability a:SUPPORTED.get(s.getItem())) if (installed(s,a)) list.add(a);
        return list;
    }
    public static int shortcut(ItemStack s,Ability a) {
        return s!=null && s.hasTagCompound()?s.getTagCompound().getInteger("JdtKey."+a.key):0;
    }
    public static boolean assign(ItemStack s,Ability ability,int code) {
        if (!installed(s,ability) || code< -98 || code>255) return false;
        if (code!=0) for (Ability other:choices(s))
            if (other!=ability && shortcut(s,other)==code) return false;
        if (code==0) tag(s).removeTag("JdtKey."+ability.key);
        else {
            tag(s).setInteger("JdtKey."+ability.key,code);
            if (ability.command()) tag(s).removeTag("JdtOff."+ability.key);
        }
        return true;
    }
    public static boolean visual(ItemStack s,Ability ability) {
        return s!=null && (!s.hasTagCompound() || !s.getTagCompound().getBoolean("JdtHide."+ability.key));
    }
    public static int targets(ItemStack s) {
        return s.hasTagCompound()?Math.floorMod(s.getTagCompound().getInteger("JdtTargets"),3):0;
    }
    public static boolean hasOption(Ability a) {
        switch(a) {
            case HOMING: case DROPTELEPORT: case VOIDSHIFT: case STUPEFY: case NOAI: case EARTHQUAKE:
            case POLYMORPH_RANDOM: case POLYMORPH_TARGET: case CAUTERIZEWOUNDS: case GROUNDSTOMP:
            case EXTINGUISH: case SMELTER: case SMOKER: return true;
            default: return false;
        }
    }
    public static Ability bound(ItemStack s) {
        if (s==null || !s.hasTagCompound()) return null;
        String key=s.getTagCompound().getString("JdtBound");
        for (Ability a:Ability.values()) if (a.key.equals(key) && installed(s,a)) return a;
        return null;
    }
    public static void bind(ItemStack s,Ability a) {
        if (!installed(s,a)) return;
        boolean bind=a!=bound(s);
        tag(s).setString("JdtBound",bind?a.key:"");
        if (bind && a.command()) tag(s).removeTag("JdtOff."+a.key);
    }

    public static void install(ItemStack stack, Ability ability) {
        if (!compatible(stack.getItem(), ability) || ability.innate()) return;
        tag(stack).setBoolean("JdtUpgrade." + ability.key, true);
    }

    public static void toggle(ItemStack stack, Ability ability, boolean cycle) {
        if (!installed(stack, ability)) return;
        if (cycle && maxLevel(stack,ability) > 1) {
            int level = level(stack, ability) % maxLevel(stack,ability) + 1;
            tag(stack).setInteger("JdtLevel." + ability.key, level);
            tag(stack).removeTag("JdtOff." + ability.key);
        } else {
            String key="JdtOff." + ability.key;
            tag(stack).setBoolean(key,!tag(stack).getBoolean(key));
        }
    }

    public static int capacity(ItemStack stack) {
        return stack != null && stack.getItem() instanceof Chargeable ? ((Chargeable) stack.getItem()).capacity() : 0;
    }

    public static boolean pay(ItemStack stack, EntityPlayer player, int wear, int rf, boolean simulate) {
        if (stack == null || wear < 0 || rf < 0) return false;
        if (player != null && player.capabilities.isCreativeMode) return true;
        if (capacity(stack) > 0) {
            Chargeable power = (Chargeable) stack.getItem();
            if (power.getEnergyStored(stack) < rf) return false;
            return power.extractEnergy(stack, rf, simulate) == rf;
        }
        if (wear == 0) return true;
        if (player == null || stack.getMaxDurability() - stack.getMetadata() <= wear) return false;
        if (!simulate) stack.damageItem(wear, player);
        return true;
    }

    public static boolean use(ItemStack stack, EntityPlayer player, Ability ability, boolean simulate) {
        return active(stack, ability) && pay(stack, player, ability.durability,
            ability.energyCost(player!=null && player.worldObj!=null && player.worldObj.isRemote), simulate);
    }
}
