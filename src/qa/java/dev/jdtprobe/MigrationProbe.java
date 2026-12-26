package dev.jdtprobe;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.gear.*;
import dev.jdtgtnh.item.Portals;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.world.Travel;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import java.util.Scanner;
import static dev.jdtprobe.WorldProbe.*;

public final class MigrationProbe {
    @SubscribeEvent public void cancel(EntityJoinWorldEvent e) {
        if (e.entity instanceof EntityItem && ((EntityItem)e.entity).getEntityItem().getItem()==Items.carrot) e.setCanceled(true);
    }
    static int count(WorldServer w,int x,int y,int z,net.minecraft.item.Item item) {
        int sum=0;
        for (Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x-0.5,y-1,z-0.5,x+1.5,y+3,z+1.5))) {
            EntityItem entity=(EntityItem)o;
            if (!entity.isDead && entity.getEntityItem().getItem()==item) sum+=entity.getEntityItem().stackSize;
        }
        return sum;
    }
    static void run(WorldServer w,EntityPlayerMP p,String name) throws Exception {
        int v=Integer.getInteger("jdt.migration"), pass=Integer.getInteger("jdt.pass",0);
        int x,y,z;
        try (Scanner scan=new Scanner(marker(name),"UTF-8")) {
            scan.nextLine();x=scan.nextInt();y=scan.nextInt();z=scan.nextInt();
        }
        w.theChunkProviderServer.loadChunk(x>>4,z>>4);
        out.println("MIGRATION "+v+" restart "+pass);
        MachineTile h=(MachineTile)w.getTileEntity(x+2,y,z+3), c=(MachineTile)w.getTileEntity(x,y,z+3);
        MachineTile a=(MachineTile)w.getTileEntity(x+6,y,z+3), b=(MachineTile)w.getTileEntity(x+8,y,z+3);
        test(p.getUniqueID().equals(c.owner) && c.rf==42071 && c.settings.interval==87 && c.getStackInSlot(0).stackSize==19,"legacy owner RF and inventory");
        test(h.getStackInSlot(22).stackSize==13 && MachineTile.resolve(a.partner)==b && MachineTile.resolve(b.partner)==a,"holder contents and paired machines");
        test(c.settings.size[1]==3 && c.settings.size[0]==(v==3?1:2),"legacy bounds");
        test(count(w,x+4,y,z+3,Items.wheat)==(v==3?27:0),"original legacy wheat count "+count(w,x+4,y,z+3,Items.wheat));
        z+=10;
        if (pass==0) {
            w.setBlock(x,y,z,Gear.SOIL[3],7,3);
            TileEntity soil=w.getTileEntity(x,y,z);
            NBTTagCompound old=new NBTTagCompound();soil.writeToNBT(old);
            NBTTagList list=new NBTTagList();
            for (int i=0;i<2;i++) {
                NBTTagCompound tag=new NBTTagCompound();tag.setInteger("slot",i);
                new ItemStack(i==0?Items.carrot:Items.potato,11+i).writeToNBT(tag);list.appendTag(tag);
            }
            old.setTag("contents",list);soil.readFromNBT(old);
            NBTTagCompound before=new NBTTagCompound();soil.writeToNBT(before);
            test(before.getTagList("contents",10).tagCount()==2,"save before first tick preserves both pending slots");
            soil.readFromNBT(before);
            MigrationProbe listener=new MigrationProbe();MinecraftForge.EVENT_BUS.register(listener);
            try {soil.updateEntity();} finally {MinecraftForge.EVENT_BUS.unregister(listener);}
            NBTTagCompound interrupted=new NBTTagCompound();soil.writeToNBT(interrupted);
            test(interrupted.getTagList("contents",10).tagCount()==1 && count(w,x,y,z,Items.potato)==12,"only cancelled slot pending");
            soil.readFromNBT(interrupted);soil.updateEntity();soil.updateEntity();
            w.setBlock(x+2,y,z,Blocks.chest);
            IInventory chest=(IInventory)w.getTileEntity(x+2,y,z);
            for (int i=0;i<27;i++) chest.setInventorySlotContents(i,new ItemStack(Items.apple,64));
            ItemStack helm=full("eclipsealloy_helmet");Abilities.bind(helm,Ability.NOAI);h.setInventorySlotContents(1,helm);
            ItemStack gun=new ItemStack(Content.find("portalgun_v2"));
            Portals.save(p,gun,7,false);h.setInventorySlotContents(2,gun);h.markDirty();
            MachineTile par=machine(w,MachineKind.PARADOX,x+4,y,z,5);par.owner=p.getUniqueID();
            w.setBlock(x+5,y,z,Blocks.iron_ore);Paradox.capture(par);
            NBTTagCompound state=new NBTTagCompound();par.writeToNBT(state);
            NBTTagCompound settings=state.getCompoundTag("settings");
            settings.removeTag("size");settings.setIntArray("radius",new int[]{3,3,3});
            NBTTagList cells=state.getCompoundTag("snapshot").getTagList("cells",10);
            NBTTagCompound bad=(NBTTagCompound)cells.getCompoundTagAt(0).copy();
            bad.setString("block","minecraft:diamond_block");cells.appendTag(bad);state.setInteger("restoring",2);
            par.readFromNBT(state);par.markDirty();
            w.setBlock(x+7,y,z,Gear.SOIL[3],7,3);w.setBlock(x+7,y+1,z,Blocks.wheat,7,3);
            w.setBlock(x+9,y,z,Blocks.furnace,2,3);
            TileEntityFurnace oven=(TileEntityFurnace)w.getTileEntity(x+9,y,z);
            oven.setInventorySlotContents(0,new ItemStack(Content.raw[0],3));
            oven.setInventorySlotContents(1,new ItemStack(Items.coal,1));oven.updateEntity();oven.markDirty();
        }
        MachineTile par=(MachineTile)w.getTileEntity(x+4,y,z);
        test(par.settings.size[0]==7 && par.settings.volume()==343 && par.restoring==0 && Paradox.count(par)==1
            && p.getUniqueID().equals(par.owner),"radius 3 -> 7, mixed snapshot filtered and stopped");
        test(Abilities.bound(h.getStackInSlot(1))==Ability.NOAI && Travel.valid(Portals.favorite(h.getStackInSlot(2),7)),"helmet binding and portal favorite");
        IInventory chest=(IInventory)w.getTileEntity(x+2,y,z);int total=0;
        for (int i=0;i<27;i++) if (chest.getStackInSlot(i).getItem()==Items.apple) total+=chest.getStackInSlot(i).stackSize;
        test(total==1728 && count(w,x,y,z,Items.carrot)==11 && count(w,x,y,z,Items.potato)==12,"full chest and one-time spill");
        if (pass>0) {
            test(count(w,x+7,y,z,Items.wheat)==1,"farm harvest once across restart");
            if (pass==1) for (int i=0;i<610;i++) w.getTileEntity(x+9,y,z).updateEntity();
            IInventory oven=(IInventory)w.getTileEntity(x+9,y,z);
            test(oven.getStackInSlot(0)==null && oven.getStackInSlot(1)==null
                && matches(oven.getStackInSlot(2),new ItemStack(Content.metal[0],3)),"3 raw + 1 coal -> 3 ingots");
        }
    }
}
