package dev.jdtprobe;

import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.time.TimeWand;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import static dev.jdtprobe.WorldProbe.*;
import static dev.jdtprobe.PowerProbe.*;

/** Precharged fixture for throughput. The separate PowerProbe supplies live 1 A lines. */
final class FactoryProbe {
    private final WorldServer world;
    private final EntityPlayerMP player;
    private final int x,z,y=176;
    private final BaseMetaTileEntity[] gt=new BaseMetaTileEntity[64];
    private final TileEntityFurnace[] ovens=new TileEntityFurnace[64];
    private int step,age,n,frames;
    private boolean vanilla,record;
    private long start,total,peak,initial,initialEU;

    FactoryProbe(WorldServer w,EntityPlayerMP p) {
        world=w;player=p;
        x=(int)Math.floor(p.posX)-4;z=(int)Math.floor(p.posZ)-4;
        p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
        p.playerNetServerHandler.setPlayerLocation(x+4,y+3,z+4,0,0);
        world.setBlock(x+4,y+2,z+4,Blocks.stone);
    }
    void measure(TickEvent.Phase phase) {
        if (phase==TickEvent.Phase.START) start=System.nanoTime();
        else if (record && start!=0) {
            long elapsed=System.nanoTime()-start;
            total+=elapsed;peak=Math.max(peak,elapsed);frames++;
        }
    }
    private int col(int i) {return x+i%8;}
    private int row(int i) {return z+i/8;}
    private MTEBasicMachine machine(int i) {return (MTEBasicMachine)gt[i].getMetaTileEntity();}
    private int progress(int i) {
        if (vanilla) return 16000-ovens[i].furnaceBurnTime;
        MTEBasicMachine m=machine(i);
        ItemStack result=((IInventory)gt[i]).getStackInSlot(m.getOutputSlot());
        return (result==null?0:128*result.stackSize)+Math.max(0,m.mProgresstime);
    }
    private void setup(int i) {
        int a=col(i),b=row(i);
        if (vanilla) {
            world.setBlock(a,y,b,Blocks.lit_furnace,2,3);
            TileEntityFurnace f=ovens[i]=(TileEntityFurnace)world.getTileEntity(a,y,b);
            f.setInventorySlotContents(0,new ItemStack(Content.raw[0],64));
            f.furnaceBurnTime=16000;
        } else {
            gt[i]=(BaseMetaTileEntity)place(world,player,ItemList.Machine_LV_E_Furnace.get(1L),a,y,b);
            gt[i].setFrontFacing(net.minecraftforge.common.util.ForgeDirection.NORTH);
            long startEU=Math.min(2048L,gt[i].getEUCapacity());
            gt[i].setStoredEU(startEU);
            if (i==0) out.println("Factory buffer "+startEU+" EU capacity="+gt[i].getEUCapacity());
            ((IInventory)gt[i]).setInventorySlotContents(machine(i).getInputSlot(),new ItemStack(Content.raw[0],32));
        }
        ItemStack rod=wand();
        for (int k=0;k<3;k++) cast(player,world,rod,a,y,b);
        TimeWand.Acceleration field=fieldAt(world,a,y,b);
        if (field==null || field.rate()!=8) throw new AssertionError("missing field "+i);
    }
    private long sum(boolean energy) {
        long sum=0;
        for (int i=0;i<n;i++) sum+=energy?gt[i].getStoredEU():progress(i);
        return sum;
    }
    boolean tick() {
        if (++age==1) {
            vanilla=step>=3;
            n=new int[]{1,16,64}[step%3];
            for (int i=0;i<n;i++) setup(i);
            if (!vanilla && n==1) {
                gt[0].disableWorking();
                ((IInventory)gt[0]).setInventorySlotContents(machine(0).getOutputSlot(),new ItemStack(Items.apple,64));
            }
        }
        if (!vanilla && n==1 && age==25) {
            test(machine(0).mProgresstime==0 && gt[0].getStoredEU()==Math.min(2048L,gt[0].getEUCapacity()),"factory paused idle holds charge");
            gt[0].enableWorking();
        }
        if (!vanilla && n==1 && age==53) {
            IInventory inv=(IInventory)gt[0];
            test(machine(0).mProgresstime==0 && inv.getStackInSlot(machine(0).getInputSlot()).stackSize==32
                && inv.getStackInSlot(machine(0).getOutputSlot()).stackSize==64 && gt[0].getStoredEU()==Math.min(2048L,gt[0].getEUCapacity()),
                "factory blocked output retains input and energy");
            inv.setInventorySlotContents(machine(0).getOutputSlot(),null);
        }
        if (age==90) {
            total=peak=frames=0;
            initial=sum(false);initialEU=vanilla?0:sum(true);
            record=true;
        }
        if (age==170) {
            record=false;
            long units=sum(false)-initial, cost=vanilla?0:initialEU-sum(true);
            double achieved=units/(80.0*n);
            out.printf(java.util.Locale.ROOT,"FACTORY %s n=%d request=8x observed=%.3fx samples=%d mean=%.3fms peak=%.3fms EU=%d%n",
                vanilla?"MC":"GT",n,achieved,frames,total/(1e6*frames),peak/1e6,cost);
            test(frames==80 && achieved>1 && achieved<=8 && (vanilla || cost==4L*80*n),"factory rate and energy "+step);
            boolean conserved=true;
            for (int i=0;i<n;i++) {
                int a=col(i),b=row(i);
                TimeWand.Acceleration f=fieldAt(world,a,y,b);
                if (f!=null) f.setDead();
                if (!vanilla) {
                    IInventory inv=(IInventory)gt[i];
                    ItemStack input=inv.getStackInSlot(machine(i).getInputSlot()),output=inv.getStackInSlot(machine(i).getOutputSlot());
                    conserved &= input!=null && output!=null && output.getItem()==Content.metal[0] &&
                        input.stackSize+output.stackSize+(machine(i).mMaxProgresstime>0?1:0)==32;
                }
                world.setBlockToAir(a,y,b);
            }
            if (!vanilla) test(conserved,"factory batches conserved "+n);
            age=0;return ++step==6;
        }
        return false;
    }
}
