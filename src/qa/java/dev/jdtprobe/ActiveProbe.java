// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import static dev.jdtprobe.WorldProbe.*;
import static dev.jdtgtnh.gear.Ability.*;

import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.gear.GearEffects;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** Failure paths for every command in the same game as UpgradeProbe's actual effect checks. */
final class ActiveProbe {
    private static String sample(Ability a) {
        switch(a) {
            case MOBSCANNER: return "celestigem_sword";
            case ORESCANNER: return "celestigem_paxel";
            case LAWNMOWER: case LEAFBREAKER: case OREXRAY: return "eclipsealloy_paxel";
            case CAUTERIZEWOUNDS: case GLOWING: return "eclipsealloy_sword";
            case INVULNERABILITY: return "eclipsealloy_chestplate";
            case STUPEFY: case NOAI: case DEBUFFREMOVER: return "eclipsealloy_helmet";
            case GROUNDSTOMP: case EARTHQUAKE: return "eclipsealloy_boots";
            case DECOY: return "eclipsealloy_leggings";
            case POLYMORPH_RANDOM: case POLYMORPH_TARGET: return "polymorphic_wand_v2";
            case AIRBURST: case VOIDSHIFT: case ECLIPSEGATE: return "eclipsegate_wand";
            case EPICARROW: return "bow_eclipsealloy";
            default: throw new AssertionError("No active ability coverage: "+a);
        }
    }

    private static boolean unchanged(EntityPlayerMP p,ItemStack s,Ability a) {
        ItemStack old=s.copy();
        return !GearEffects.invoke(p,s,a) && ItemStack.areItemStacksEqual(old,s);
    }

    static void guards(EntityPlayerMP p) {
        int count=0;
        ItemStack held=p.getHeldItem();
        ItemStack[] armor=p.inventory.armorInventory.clone();
        long now=p.worldObj.getTotalWorldTime();
        try {
            for (Ability a:Ability.values()) {
                if (!a.command()) continue;
                count++;
                ItemStack s=full(sample(a));
                Chargeable battery=(Chargeable)s.getItem();
                if (s.getItem() instanceof Gear.Armor)
                    p.inventory.armorInventory[3-((Gear.Armor)s.getItem()).armorType]=s;
                else p.inventory.setInventorySlotContents(p.inventory.currentItem,s);
                test(Abilities.active(s,a) && !p.capabilities.isCreativeMode && unchanged(p,s.copy(),a),
                    "Active "+a+" rejects unequipped copy");
                Abilities.toggle(s,a,false);
                test(!Abilities.active(s,a) && unchanged(p,s,a),"Active "+a+" disabled");
                Abilities.toggle(s,a,false);
                int price=a.energyCost(false);
                if (price<=0) throw new AssertionError("Use default costs for active guard checks");
                int before=battery.getEnergyStored(s);
                battery.extractEnergy(s,before-price+1,false);
                test(battery.getEnergyStored(s)==price-1 && !Abilities.use(s,p,a,true)
                    && unchanged(p,s,a),"Active "+a+" one RF short, no mutation");
                battery.receiveEnergy(s,before,false);
                int cd=Abilities.cooldown(s,a);
                if (cd>0) {
                    Abilities.timer(s,a,now);
                    test(Abilities.remaining(s,a,now)==cd && unchanged(p,s,a)
                        && Abilities.remaining(s,a,now+cd-1)==1 && Abilities.remaining(s,a,now+cd)==0,
                        "Active "+a+" cooldown boundary "+cd);
                } else test(Abilities.remaining(s,a,now)==0,"Active "+a+" no general cooldown");
            }
            test(count==20,"Active all 20 command abilities");
        } finally {
            p.inventory.setInventorySlotContents(p.inventory.currentItem,held);
            System.arraycopy(armor,0,p.inventory.armorInventory,0,armor.length);
        }
    }

    static void recast(EntityPlayerMP p,ItemStack s,Ability a) {
        int cd=Abilities.cooldown(s,a);
        test(cd>0 && Abilities.remaining(s,a,p.worldObj.getTotalWorldTime())==cd &&
            unchanged(p,s,a),"Active "+a+" paid effect starts timer and blocks recast");
    }
    static void denied(EntityPlayerMP p,ItemStack s,Ability a,String reason) {
        test(Abilities.active(s,a) && Abilities.use(s,p,a,true) && unchanged(p,s,a),
            "Active "+a+" "+reason+" unpaid");
    }
}
