// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import java.util.Collections;
import java.util.Set;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.time.TimeWand;
import dev.jdtgtnh.time.WandTargets;
import ganymedes01.etfuturum.ModBlocks;
import ic2.api.item.IC2Items;
import ic2.core.block.machine.tileentity.TileEntityIronFurnace;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.oredict.OreDictionary;

import static dev.jdtprobe.PowerProbe.*;
import static dev.jdtprobe.WorldProbe.test;

/** Real ticking machines in a temporary platform, separate from all power tests. */
final class WandProbe {
    private final WorldServer world;
    private final EntityPlayerMP player;
    private final int x, z, y=89;
    private final double sx,sy,sz;
    private final float yaw,pitch;
    private final ItemStack old;
    private TileEntityFurnace vanilla;
    private TileEntityIronFurnace iron;
    private IInventory smoker, chest;
    private TileEntityBrewingStand brew,control;
    private int age, waiting;
    private boolean lit;
    private TimeWand.Acceleration top;

    WandProbe(WorldServer world, EntityPlayerMP player) {
        this.world=world;
        this.player=player;
        sx=player.posX; sy=player.posY; sz=player.posZ;
        yaw=player.rotationYaw; pitch=player.rotationPitch;
        x=(int)Math.floor(sx); z=(int)Math.floor(sz);
        old=player.getHeldItem();
    }

    private TimeWand.Acceleration apply(int dx,int dz,int rate) {
        ItemStack rod=wand();
        for(int r=2;r<=rate;r*=2) if(!cast(player,world,rod,x+dx,y,z+dz))break;
        TimeWand.Acceleration result=fieldAt(world,x+dx,y,z+dz);
        test(result!=null && result.rate()==rate,"Wand "+world.getBlock(x+dx,y,z+dz).getUnlocalizedName()+" "+rate+"x");
        return result;
    }
    private TileEntity put(int dx,int dz,Block block) {
        world.setBlock(x+dx,y,z+dz,block,0,3);
        return world.getTileEntity(x+dx,y,z+dz);
    }
    private TileEntityBrewingStand brew(int dx) {
        TileEntityBrewingStand t=(TileEntityBrewingStand)put(dx,-3,ModBlocks.BREWING_STAND.get());
        t.setInventorySlotContents(0,new ItemStack(Items.potionitem,1,0));
        t.setInventorySlotContents(3,new ItemStack(Items.nether_wart));
        t.setInventorySlotContents(4,new ItemStack(Items.blaze_powder));
        t.markDirty();
        return t;
    }
    private static void load(IInventory machine,ItemStack input) {
        machine.setInventorySlotContents(0,input);
        machine.setInventorySlotContents(1,new ItemStack(Items.coal));
        machine.markDirty();
    }

    boolean tick(WorldProbe probe) {
        ++age;
        if(age==1){
            for (int dx=-4;dx<=4;dx++) for (int dz=-4;dz<=4;dz++) world.setBlock(x+dx,y-1,z+dz,Blocks.stone,0,2);
            vanilla=(TileEntityFurnace)put(0,0,Blocks.furnace);
            player.playerNetServerHandler.setPlayerLocation(x+0.5,y+1,z+0.5,180,90);
            player.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            int n=0;
            for(String plate:Content.PLATES) {
                ItemStack in=OreDictionary.getOres(plate).get(0);
                String entry=net.minecraft.item.Item.itemRegistry.getNameForObject(in.getItem())+":"+in.getMetadata();
                test(entry.equals("gregtech:gt.metaitem.01:"+new int[]{17305,17019,17306,17028}[n++]),"Guide "+plate+" "+entry);
            }
            test(!TimeWand.valid(Blocks.stone,null) && !TimeWand.valid(Blocks.water,null),"No inert or liquid acceleration");
            test(!TimeWand.valid(Blocks.chest,put(-4,0,Blocks.chest)),"No lid-only chest tick");
            test(WandTargets.mode(Blocks.vine,null)==WandTargets.Mode.RANDOM &&
                 WandTargets.mode(Blocks.brown_mushroom,null)==WandTargets.Mode.RANDOM,"Broad random tick selection");
            test(WandTargets.mode(Content.goo[0],new dev.jdtgtnh.goo.GooTile())==WandTargets.Mode.TILE,"Normal Forge ticker selected");
            test(WandTargets.mode(Blocks.mob_spawner,new net.minecraft.tileentity.TileEntityMobSpawner())==WandTargets.Mode.TILE,
                "Spawner ticker selected");
            test(WandTargets.mode(Blocks.standing_sign,new net.minecraft.tileentity.TileEntitySign())==WandTargets.Mode.NONE,
                "Sign without processing rejected");
            test(WandTargets.mode(Blocks.command_block,new net.minecraft.tileentity.TileEntityCommandBlock())==WandTargets.Mode.NONE,
                "Command block rejected");
            Set<String> save=PortConfig.timeDenyBlocks;
            try {
                PortConfig.timeDenyBlocks=Collections.singleton("minecraft:furnace");
                ItemStack rod=wand();
                TimeWand tool=(TimeWand)rod.getItem();
                test(!tool.onItemUseFirst(rod,player,world,x,y,z,1,0,0,0) && tool.amount(rod)==1000 &&
                    tool.getEnergyStored(rod)==100000 && fieldAt(world,x,y,z)==null,"Denied block costs nothing");
            } finally {PortConfig.timeDenyBlocks=save;}
        }
        if(age==8){
            top=apply(0,0,256);
            probe.phase=23;
        }
        if(age==46) {
            if(probe.ack!=23 && ++waiting<200){age--;return false;}
            test(probe.ack==23,"Furnace close-up rendered");
            probe.phase=0;
            load(vanilla,new ItemStack(Content.raw[0]));
            brew=brew(-1); control=brew(1);
            apply(-1,-3,8);
            chest=(IInventory)put(3,2,Blocks.chest);
            world.setBlock(x+3,y+1,z+2,Blocks.hopper,0,3);
            IInventory hopper=(IInventory)world.getTileEntity(x+3,y+1,z+2);
            hopper.setInventorySlotContents(0,new ItemStack(Items.sugar,32));
            ItemStack rod=wand();
            for (int j=0;j<3;j++) cast(player,world,rod,x+3,y+1,z+2);
            test(fieldAt(world,x+3,y+1,z+2)!=null,"Hopper accepts a wand");
            iron=(TileEntityIronFurnace)place(world,player,IC2Items.getItem("ironFurnace").copy(),x-3,y,z);
            iron.inputSlot.put(new ItemStack(Content.raw[0]));
            iron.fuelSlot.put(new ItemStack(Items.coal));
            iron.markDirty();
            if(ModBlocks.SMOKER.isEnabled()) {
                smoker=(IInventory)put(-2,1,ModBlocks.SMOKER.get());
                load(smoker,new ItemStack(Items.beef));
                apply(-2,1,8);
            }
            world.setBlock(x+2,y-2,z,Blocks.stone,0,3);
            world.setBlock(x+2,y-1,z,Blocks.sand,0,3);
            put(2,0,Blocks.cactus);
            apply(2,0,256);
        }
        if(age==49) {
            apply(-3,0,8);
            test(top!=null && top==fieldAt(world,x,y,z) && world.getTileEntity(x,y,z)==vanilla &&
                world.getBlock(x,y,z)==Blocks.lit_furnace,"Furnace lighting keeps its original field");
        }
        if(age>46 && world.getBlock(x,y,z)==Blocks.lit_furnace)lit=true;
        if(age==75) {
            test(brew.getBrewTime()>0 && brew.getBrewTime()<control.getBrewTime()-60,
                 "Brewing stand accelerated vs control, remaining "+brew.getBrewTime()+" / "+control.getBrewTime());
            int n=chest.getStackInSlot(0)==null?0:chest.getStackInSlot(0).stackSize;
            test(n>8,"Hopper delivered "+n+" items in 29 ticks");
            test(iron.outputSlot.get()!=null && iron.outputSlot.get().getItem()==Content.metal[0],
                "IC2 iron furnace output, progress "+iron.progress);
            if(smoker!=null) test(smoker.getStackInSlot(2)!=null && smoker.getStackInSlot(2).getItem()==Items.cooked_beef &&
                fieldAt(world,x-2,y,z+1)!=null,"Et Futurum smoker survives lighting and cooks beef");
        }
        if(age==160) {
            test(lit && world.getBlock(x,y,z)==Blocks.furnace && top!=null && top==fieldAt(world,x,y,z)
                && vanilla.getStackInSlot(2)!=null && vanilla.getStackInSlot(2).getItem()==Content.metal[0],
                "Furnace lit, smelted, cooled and retained 256x");
            test(brew.getStackInSlot(3)==null && brew.getStackInSlot(0).getMetadata()!=0 &&
                control.getStackInSlot(3)!=null,"Brewing stand completes ahead of control");
            int meta=world.getBlockMetadata(x+2,y,z);
            test(world.getBlock(x+2,y,z)==Blocks.cactus && (meta!=0 || world.getBlock(x+2,y+1,z)==Blocks.cactus),
                 "Cactus random growth, age "+meta+" height "+(world.getBlock(x+2,y+1,z)==Blocks.cactus?2:1));
            world.setBlockToAir(x,y,z);
            put(0,0,Blocks.furnace);
        }
        if(age==163) {
            test(fieldAt(world,x,y,z)==null,"New furnace at old position has no bonus");
            world.setBlock(x,y,z,dev.jdtgtnh.fluid.Fluids.TYPES.get("time").getBlock(),0,3);
            player.playerNetServerHandler.setPlayerLocation(x+0.5,y+1,z+0.5,180,90);
            ItemStack empty=new ItemStack(Content.find("time_wand"));
            player.inventory.setInventorySlotContents(player.inventory.currentItem,empty);
            empty.getItem().onItemRightClick(empty,world,player);
            test(world.isAirBlock(x,y,z) && ((TimeWand)empty.getItem()).amount(empty)==1000,
                "Wand draws 1000 mB from a time source");
            return true;
        }
        return false;
    }

    void restore(WorldProbe probe) {
        probe.phase=0;
        player.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
        player.inventory.setInventorySlotContents(player.inventory.currentItem,old);
        player.playerNetServerHandler.setPlayerLocation(sx,sy,sz,yaw,pitch);
        world.setBlockToAir(x+2,y-2,z);
        for(int dx=-4;dx<=4;dx++) for(int dz=-4;dz<=4;dz++) for(int dy=3;dy>=-1;dy--){
            TimeWand.Acceleration field=fieldAt(world,x+dx,y+dy,z+dz);
            if(field!=null)field.setDead();
            world.setBlockToAir(x+dx,y+dy,z+dz);
        }
    }
}
