// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import static dev.jdtprobe.PowerProbe.*;
import static dev.jdtprobe.WorldProbe.test;
import static dev.jdtprobe.WorldProbe.out;
import dev.jdtgtnh.time.TimeWand;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

/** Near-rated load, ordinary GT generator output and a single GT cable. No direct EU injection into the cable or load. */
final class LoadProbe {
    private static final int JOBS=32;
    private final WorldServer world;
    private final EntityPlayerMP player;
    private final int x,y,z;
    private final BaseMetaTileEntity generator,base;
    private final MTEBasicMachine machine;
    private final MTECable cable;
    private final long reserve;
    private long previous,clock,peak,total,minBuffer=Long.MAX_VALUE;
    private int ticks,paid,packets;
    private boolean valid=true,started,done;

    LoadProbe(WorldServer w, EntityPlayerMP p,int x,int y,int z) {
        world=w;player=p;this.x=x;this.y=y;this.z=z;
        base=(BaseMetaTileEntity)place(w,p,ItemList.Machine_LV_Assembler.get(1),x,y,z);
        base.setFrontFacing(ForgeDirection.NORTH);
        machine=(MTEBasicMachine)base.getMetaTileEntity();
        BaseMetaPipeEntity wire=(BaseMetaPipeEntity)place(w,p,tin(),x,y-1,z);
        cable=(MTECable)wire.getMetaTileEntity();
        generator=(BaseMetaTileEntity)place(w,p,ItemList.Generator_Steam_Turbine_LV.get(1),x,y-1,z+1);
        generator.setFrontFacing(ForgeDirection.NORTH);
        reserve=((MetaTileEntity)generator.getMetaTileEntity()).getMinimumStoredEU();
        cable.connect(ForgeDirection.UP);
        cable.connect(ForgeDirection.SOUTH);
    }

    boolean step(int age) {
        if(done)return true;
        if(age<30)return false;
        if(age==30) {
            IInventory inv=(IInventory)base;
            int start=machine.getInputSlot();
            inv.setInventorySlotContents(start,GTOreDictUnificator.get(OrePrefixes.plate,Materials.Tin,2L*JOBS));
            inv.setInventorySlotContents(start+1,ItemList.Component_Filter.get(JOBS));
            inv.setInventorySlotContents(start+2,ItemList.Conveyor_Module_LV.get(JOBS));
            inv.setInventorySlotContents(machine.getCircuitSlot(),GTUtility.getIntegratedCircuit(2));
            base.enableWorking();
            // The initial 512 EU covers the startup requirement. Measure all subsequent EU movements.
            base.setStoredEU(512);
            test(generator.getOutputVoltage()==32 && cable.mVoltage==32 && cable.mAmperage==1 && cable.mCableLossPerMeter==1,
                "GT assembler real 32 V source, 1 A tin cable with 1 EU loss");
        } else {
            long spent=reserve+33-generator.getStoredEU();
            long received=spent==33 ? 31:0;
            long cost=previous+received-base.getStoredEU();
            if(received>0)packets++;
            boolean stepOk=spent==33 && base.getTimer()==clock+1 && !machine.mStuttering && (cost==0 || cost==30);
            if(!stepOk && valid)debug("unexpected spent="+spent+" cost="+cost);
            valid &= stepOk;
            peak=Math.max(peak,cost);
            total+=cost;
            if(cost>0)paid++;
            if(!started && machine.mMaxProgresstime>0 && base.isActive()) {
                test(machine.mEUt==30 && machine.mMaxProgresstime==100,"GT assembler filter recipe 100 ticks at 30 EU/t");
                started=true;
                ItemStack rod=wand();
                for(int i=2;i<=256;i*=2)cast(player,world,rod,x,y,z);
                TimeWand.Acceleration field=fieldAt(world,x,y,z);
                test(field!=null && field.rate()==256,"GT assembler 256x bound");
            } else if(started) {
                ticks++;
                minBuffer=Math.min(minBuffer,base.getStoredEU());
                ItemStack made=((IInventory)base).getStackInSlot(machine.getOutputSlot());
                if(made!=null && made.stackSize==JOBS && machine.mMaxProgresstime==0) {
                    done=true;
                    generator.setStoredEU(reserve);
                    out.println("POWER assembler 256x EUt=30 peak="+peak+" paid="+paid+" ticksAfterCast="+ticks+
                        " EU="+total+" packets="+packets+" minBuffer="+minBuffer+" outputs="+made.stackSize);
                    test(valid && peak==30 && total==30L*paid && minBuffer>=512,
                        "GT assembler continuous supply, normal current and buffer");
                    test(ticks==JOBS && paid==JOBS+1 && made.isItemEqual(ItemList.ItemFilter_Import.get(1)),
                        "GT assembler 32 consecutive recipes with one normal tick each after cast");
                    for(int i=0;i<3;i++)test(((IInventory)base).getStackInSlot(machine.getInputSlot()+i)==null,
                        "GT assembler exact input slot "+i);
                    return true;
                }
            }
        }
        if(age==130 || age==335)debug("waiting");
        previous=base.getStoredEU();
        clock=base.getTimer();
        // Refill only the source reserve: its normal output routine pays 33 EU for one 32 V packet.
        generator.setStoredEU(reserve+33);
        return false;
    }

    private void debug(String reason) {
        out.println("GT assembler "+reason+" start="+started+" active="+base.isActive()+" stored="+base.getStoredEU()
            +" prog="+machine.mProgresstime+"/"+machine.mMaxProgresstime+" EUt="+machine.mEUt+" packets="+packets
            +" buffer="+reserve+" circuit="+((IInventory)base).getStackInSlot(machine.getCircuitSlot())
            +" output="+((IInventory)base).getStackInSlot(machine.getOutputSlot()));
    }
}
