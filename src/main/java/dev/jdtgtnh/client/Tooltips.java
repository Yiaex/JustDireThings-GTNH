package dev.jdtgtnh.client;

import dev.jdtgtnh.Balance;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.core.GooProcess;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.goo.GooBlock;
import dev.jdtgtnh.machine.MachineBlock;
import dev.jdtgtnh.machine.MachineKind;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/** Client-side, read-only hints. Avoid touching NBT when NEI builds the item list. */
public final class Tooltips {
    private final Map<Item,Ability> upgrades=new IdentityHashMap<>();
    public Tooltips() {
        for(Ability a:Ability.values()) if(!a.innate()) upgrades.put(Content.find("upgrade_"+a.key),a);
    }
    private static String tr(String key,Object... args) {
        return StatCollector.translateToLocalFormatted("jdt.tip."+key,args);
    }
    private static String key(KeyBinding binding) {
        return GameSettings.getKeyDisplayString(binding.getKeyCode());
    }
    private static String name(Item item) {return new ItemStack(item).getDisplayName();}

    @SubscribeEvent public void tooltip(ItemTooltipEvent e) {
        ItemStack s=e.itemStack;
        if (s==null || s.getItem()==null) return;
        Item item=s.getItem();
        List<String> lines=e.toolTip;
        if (item==Content.find("time_wand")) lines.add("§b"+tr("server_rate",Balance.RATE.hint(),tr(Balance.FAKE.hint()==0?"deny_fake":"allow_fake")));
        if (item==Content.find("polymorphic_wand") || item==Content.find("polymorphic_wand_v2")) {
            boolean advanced=item==Content.find("polymorphic_wand_v2");
            lines.add("§b"+tr("random_cost",Balance.RANDOM_MB.hint(),advanced?Balance.RANDOM_RF.hint()+" RF":tr("wear10")));
            if (advanced) lines.add("§b"+tr("target_cost",Balance.TARGET_MB.hint(),Balance.TARGET_RF.hint()));
        }
        if (item==Content.find("pocket_generator")) lines.add("§b"+Balance.POCKET_OUTPUT.hint()+" RF/t");
        if(item instanceof ItemBlock) {
            Block block=Block.getBlockFromItem(item);
            if (block==Content.blocks.get("time_crystal_budding_block"))
                lines.add("§b"+tr("stages",Balance.dimensions(1),Balance.dimensions(2),Balance.dimensions(3)));
            if(block instanceof GooBlock) {
                int tier=((GooBlock)block).tier;
                String food=new ItemStack(Content.feed,1,tier-1).getDisplayName();
                lines.add("§b"+Content.STAGES[tier-1]+"  ×"+GooProcess.speed(tier));
                lines.add("§7"+tr("feed",food));
            } else if(block instanceof MachineBlock) {
                MachineKind kind=((MachineBlock)block).kind;
                if (kind==MachineKind.PARADOX) {
                    lines.add("§b"+tr("per_block",Balance.BLOCK_RF.hint(),Balance.BLOCK_MB.hint(),Balance.BLOCK_HEAT.hint()/4.0));
                    lines.add("§b"+tr("per_mob",Balance.MOB_RF.hint(),Balance.MOB_MB.hint(),Balance.MOB_HEAT.hint()/4.0));
                }
                if (kind==MachineKind.ACCESSOR && !Balance.dimensions(0).equals("[]")) lines.add("§b"+tr("denied",Balance.dimensions(0)));
                if (kind==MachineKind.TRANSMITTER) lines.add("§b"+tr("wireless",Balance.TRANSFER.hint(),Balance.LOSS.hint()));
                if (kind.generator()) lines.add("§b"+(kind==MachineKind.GENERATOR?Balance.OUTPUT:Balance.LIQUID_OUTPUT).hint()+" RF/t");
                if(kind.cost>0) lines.add("§b"+tr("operation",kind.cost));
                if(kind.capacity>0) lines.add("§7"+tr("capacity",kind.capacity));
                if(kind.tank>0) lines.add("§7"+tr("tank",kind.tank));
                if(s.hasTagCompound() && s.getTagCompound().hasKey("JdtSettings")) lines.add("§a"+tr("profile"));
            }
            return;
        }
        Ability upgrade=upgrades.get(item);
        if (upgrade!=null) {
            String detail="justdirethings."+EquipmentGui.key(upgrade)+".detailtext";
            if (StatCollector.canTranslate(detail)) lines.add("§7"+StatCollector.translateToLocal(detail));
            if (upgrade==Ability.MINDFOG) lines.add("§e"+tr("fog"));
            if (upgrade==Ability.NOAI) lines.add("§e"+StatCollector.translateToLocal("jdt.gear.noai_hint"));
            if (upgrade.command()) lines.add("§b"+tr("activate",key(GearKeys.SETTINGS)));
            if (!GuiScreen.isShiftKeyDown()) {lines.add("§8"+tr("shift_gear"));return;}
            for (Item other:Content.items.values()) if(Abilities.compatible(other,upgrade)) lines.add("§b"+name(other));
            return;
        }
        if(!Abilities.configurable(s)) return;
        if(Gear.isTool(s) && Abilities.capacity(s)>0)
            lines.add("§b"+((Chargeable)item).getEnergyStored(s)+" / "+Abilities.capacity(s)+" RF");
        if(!Gear.enabled(s))lines.add("§c"+StatCollector.translateToLocal("jdt.gear.disabled"));
        lines.add("§7"+tr("settings",key(GearKeys.SETTINGS)));
        Ability bound=Abilities.bound(s);
        if(bound!=null) {
            String hotkey=key(item instanceof Gear.Armor ? GearKeys.ARMOR : GearKeys.USE);
            lines.add("§a"+tr("bound",hotkey,EquipmentGui.name(bound)));
        }
        if(!GuiScreen.isShiftKeyDown()) {
            if(Gear.isTool(s))lines.add("§8"+tr("shift_ability"));
            return;
        }
        List<String> available=new ArrayList<>();
        for(Ability a:Ability.values()) {
            if(!Abilities.compatible(item,a))continue;
            if(!Abilities.installed(s,a)){available.add(EquipmentGui.name(a));continue;}
            int level=Abilities.level(s,a);
            String line=(level>0?"§a":"§8")+EquipmentGui.name(a);
            if(level>0 && Abilities.maxLevel(s,a)>1)line+=" "+level+" / "+Abilities.maxLevel(s,a);
            if(e.entityPlayer!=null) {
                int left=Abilities.remaining(s,a,e.entityPlayer.worldObj.getTotalWorldTime());
                if(left>0)line+="  §e"+((left+19)/20)+"s";
            }
            lines.add(line);
        }
        if(!available.isEmpty()){
            lines.add("§7"+tr("available"));
            for(int i=0;i<available.size();i+=2)
                lines.add("§8"+String.join(" · ",available.subList(i,Math.min(available.size(),i+2))));
        }
    }
}
