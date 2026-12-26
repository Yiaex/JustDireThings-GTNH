package dev.jdtprobe;

import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.client.NEIJustDireThingsConfig;
import dev.jdtgtnh.recipe.*;
import net.minecraft.inventory.Slot;
import dev.jdtgtnh.Balance;
import net.minecraftforge.common.config.Configuration;
import dev.jdtgtnh.gear.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.item.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import static dev.jdtgtnh.machine.MachineKind.*;
import static dev.jdtprobe.WorldProbe.*;

final class P2Probe {
    static void drag(dev.jdtgtnh.client.MachineGui gui) {
        MachineContainer menu=(MachineContainer)gui.inventorySlots;
        int x=(gui.width-176-2*menu.margin)/2+6,y=(gui.height-menu.top-168)/2+6;
        Slot target=menu.getSlot(menu.inputs+2),real=menu.getSlot(0);
        ItemStack wheat=new ItemStack(Items.wheat,47);
        NEIJustDireThingsConfig.DropHandler handler=new NEIJustDireThingsConfig.DropHandler();
        test(!handler.handleDragNDrop(gui,x+real.xDisplayPosition,y+real.yDisplayPosition,wheat,0)
            && handler.handleDragNDrop(gui,x+target.xDisplayPosition,y+target.yDisplayPosition,wheat,0)
            && wheat.stackSize==47,"P2-23 NEI drag accepts only ghosts and preserves sample");
    }
    static void navigation() {
        int checked=0;
        for (net.minecraft.item.crafting.IRecipe r:Crafting.REGISTERED.values()) {
            if (!(r instanceof EquipmentRecipe)) continue;
            EquipmentRecipe er=(EquipmentRecipe)r;
            if (!er.installation() && !er.composite()) continue;
            NEIJustDireThingsConfig.Category page=er.composite()?new NEIJustDireThingsConfig.Paxels():new NEIJustDireThingsConfig.Upgrades();
            page.loadCraftingRecipes(er.getRecipeOutput().copy());
            boolean ok=false;
            for (int i=0;i<page.numRecipes();i++) if (ItemStack.areItemStacksEqual(page.getResultStack(i).item,er.getRecipeOutput())) ok=true;
            if (!ok) continue;
            for (Object ingredient:er.getInput()) {
                page=er.composite()?new NEIJustDireThingsConfig.Paxels():new NEIJustDireThingsConfig.Upgrades();
                page.loadUsageRecipes((ItemStack)ingredient);
                ok=false;
                for (int i=0;i<page.numRecipes();i++) if (ItemStack.areItemStacksEqual(page.getResultStack(i).item,er.getRecipeOutput())) ok=true;
                if (!ok) break;
            }
            if (ok) checked++;
        }
        test(checked==153,"P2-23 R and every input U for "+checked+" recipes");
    }
    static void config(WorldServer w,EntityPlayerMP p) {
        out.println("P2 rules sync="+Balance.synced()+" rate="+Balance.RATE.hint()+" fake="+Balance.FAKE.get()+" at "+p.ticksExisted);
        test(Balance.synced() && Balance.RATE.hint()==256 && Balance.FAKE.get()==0
            && Balance.RANDOM_MB.get()==100 && Balance.TARGET_RF.get()==50000
            && Balance.crystal(0,23) && !Balance.crystal(0,-1) && Balance.crystal(1,-1)
            && Balance.crystal(2,1) && !Balance.crystal(3,1),"P2-22 login snapshot and defaults");
        java.io.File sample=new java.io.File(WorldProbe.name+"_"+w.getTotalWorldTime()+"_config_test.cfg");
        Configuration cfg=new Configuration(sample);
        cfg.get("timewand","enableGregTech",false).set(false);
        cfg.get("timewand","rate",37).set(37);
        cfg.get("timewand","fake",1).set(1);
        cfg.get("power","fuel",7).set(7);
        cfg.get("power","transfer",-99).set(-99);
        cfg.get("power","loss",Integer.MAX_VALUE).set(Integer.MAX_VALUE);
        cfg.get("creatures","target_rf",71).set(71);
        cfg.get("dimensions","accessorDeny",new int[]{0});
        cfg.get("dimensions","crystalStage1",new int[]{-1,12});
        cfg.get("dimensions","crystalStage2",new int[]{1});
        cfg.get("dimensions","crystalStage3",new int[]{0});
        int x=(int)p.posX,y=201,z=(int)p.posZ;
        try {
            Balance.read(cfg);cfg.save();
            cfg=new Configuration(sample);cfg.load();Balance.read(cfg);
            out.println("P2 config rate="+Balance.RATE.get()+" hint="+Balance.RATE.hint()+" loss="+Balance.LOSS.get()+" tx="+Balance.TRANSFER.get()+" rf="+Ability.POLYMORPH_TARGET.energyCost(false));
            test(!cfg.get("timewand","enableGregTech",true).getBoolean(true) && Balance.RATE.get()==32
                && Balance.RATE.hint()==256 && Balance.FAKE.get()==1 && Balance.LOSS.get()==100
                && Balance.TRANSFER.get()==1 && Ability.POLYMORPH_TARGET.energyCost(false)==71,"P2-22 migrated config clamps, independent hint");
            test(Balance.crystal(0,-1) && !Balance.crystal(0,0) && Balance.crystal(1,1)
                && Balance.crystal(2,0) && !Balance.crystal(2,1),"P2-22 three custom crystal stages");
            MachineTile t=machine(w,ACCESSOR,x,y,z,5);t.owner=p.getUniqueID();
            test(t.onlineOwner()==null && !Balance.accessor(0) && Balance.accessor(1),"P2-22 accessor denied");
            t=machine(w,GENERATOR,x,y,z,5);t.setInventorySlotContents(0,new ItemStack(Items.coal));t.updateEntity();
            test(t.rf==28 && t.burning+28==net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(Items.coal))*7,
                "P2-22 custom generator budget");
            t=machine(w,TRANSMITTER,x,y,z,5);
            test(t.receiveEnergy(net.minecraftforge.common.util.ForgeDirection.DOWN,500,false)==1 && t.rf==1,"P2-22 transfer cap");
        } finally {
            w.setBlockToAir(x,y,z);
            Balance.read(new Configuration(new java.io.File("config/justdirethings.cfg")));
        }
    }
    static void run(WorldServer w,EntityPlayerMP p) {
        config(w,p);
        int x=((int)p.posX & ~15)+15,y=208,z=(int)p.posZ;
        double px=p.posX,py=p.posY,pz=p.posZ;
        ItemStack prior=p.getHeldItem();
        boolean creative=p.capabilities.isCreativeMode;
        MachineTile m=machine(w,PARADOX,x,y,z,5);
        m.owner=p.getUniqueID();
        m.settings.size=new int[]{3,3,3};
        EntitySheep sheep=new EntitySheep(w);
        sheep.setLocationAndAngles(x+1.5,y,z+0.5,90,0);
        sheep.setFleeceColor(11);sheep.setSheared(true);w.spawnEntityInWorld(sheep);
        test(Paradox.capture(m),"P2-21 capture safe mob");
        sheep.setDead();sheep.setPosition(x-4,y,z);
        NBTTagCompound safe=new NBTTagCompound();m.writeToNBT(safe);m.readFromNBT(safe);
        m.rf=250000;
        m.fill(net.minecraftforge.common.util.ForgeDirection.UP,new net.minecraftforge.fluids.FluidStack(dev.jdtgtnh.fluid.Fluids.TYPES.get("time"),50),true);
        MachineActions.run(m);
        for(int i=0;i<12;i++) m.updateEntity();
        boolean restored=false;
        for (Object o:w.getEntitiesWithinAABB(EntitySheep.class,m.area())) {
            EntitySheep clone=(EntitySheep)o;
            if (clone==sheep || clone.isDead) continue;
            restored=clone.getSheared() && clone.getFleeceColor()==11 && Math.abs(clone.rotationYaw-90)<0.1;
            clone.setDead();
        }
        test(restored && m.rf==0 && m.tank.getFluidAmount()==0,"P2-21 safe appearance and mob cost");
        m=machine(w,PARADOX,x,y,z,5);
        m.owner=p.getUniqueID(); m.instability=Paradox.LIMIT;
        EntityItem drop=new EntityItem(w,x+1.5,y,z,new ItemStack(Content.find("time_crystal"),3));
        w.spawnEntityInWorld(drop);
        w.setBlock(x+1,y,z,Blocks.iron_block);
        try {
            p.setPosition(x,y+2,z);
            p.capabilities.isCreativeMode=false;
            p.inventory.setInventorySlotContents(p.inventory.currentItem,new ItemStack(Content.find("time_crystal"),2));
            p.setSneaking(true);
            m.updateEntity();
            AxisAlignedBB box=AxisAlignedBB.getBoundingBox(x-2,y-2,z-2,x+3,y+3,z+3);
            java.util.List<?> fields=w.getEntitiesWithinAABB(ParadoxField.class,box);
            test(fields.size()==1 && Paradox.seconds(m)==60 && ParadoxField.radius(200)>ParadoxField.radius(1),"P2-21 expand once at chunk edge");
            NBTTagCompound n=new NBTTagCompound();m.writeToNBT(n);m.readFromNBT(n);
            PARADOX.block.onBlockActivated(w,x,y,z,p,1,0,0,0);
            test(Paradox.seconds(m)==50 && p.getHeldItem().stackSize==1,"P2-21 explicit crystal removes ten seconds after reload");
            m.vent=1198;m.updateEntity();
            test(ParadoxField.radius(m.vent)<1 && Paradox.seconds(m)==1,"P2-21 collapse");
            m.updateEntity();
            test(m.instability==0 && m.vent==0 && fields.size()==1 && ((ParadoxField)fields.get(0)).isDead
                && !drop.isDead && drop.getEntityItem().stackSize==3 && w.getBlock(x+1,y,z)==Blocks.iron_block,"P2-21 no collateral");
        } finally {
            p.setPosition(px,py,pz);p.setSneaking(false);p.capabilities.isCreativeMode=creative;
            p.inventory.setInventorySlotContents(p.inventory.currentItem,prior);
            drop.setDead();w.setBlockToAir(x+1,y,z);w.setBlockToAir(x,y,z);
        }
    }
}
