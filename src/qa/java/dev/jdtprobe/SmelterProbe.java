// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import static dev.jdtprobe.WorldProbe.test;
import static dev.jdtprobe.WorldProbe.out;
import static dev.jdtprobe.PowerProbe.*;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.time.GtTime;
import dev.jdtgtnh.time.TimeWand;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.util.GTRecipe;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import gregtech.common.tileentities.machines.multi.MTEMultiFurnace;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

/** Real GT multiblocks fully assembled in the dedicated integration world. */
final class SmelterProbe {
    private final WorldServer w;
    private final EntityPlayerMP p;
    private final int x,y,z;
    private final Electric[] multi = new Electric[3];
    private final BaseMetaTileEntity primitive;
    private final MTEBrickedBlastFurnace brick;
    private boolean brickDone,brickReady;
    private int brickDuration,brickTicks,brickInitial;
    private ItemStack product;

    SmelterProbe(WorldServer world,EntityPlayerMP player,int sx,int sy,int sz) {
        w=world;p=player;x=sx;y=sy;z=sz;
        for(int i=0;i<3;i++)multi[i]=new Electric(x+(i-1)*7,i==0?1:i==1?8:256);
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=2;dy++)for(int dz=0;dz<=2;dz++) {
            if(dx==0 && dy>=0 && dz==1)continue;
            w.setBlock(x+dx,y+dy,z+6+dz,GregTechAPI.sBlockCasings4,15,3);
        }
        w.setBlockToAir(x,y,z+6);
        primitive=machine(ItemList.Machine_Bricked_BlastFurnace,x,y,z+6,ForgeDirection.NORTH);
        w.setBlock(x,y-1,z+6,GregTechAPI.sBlockCasings4,15,3);
        brick=(MTEBrickedBlastFurnace)primitive.getMetaTileEntity();
        test(brick instanceof GtTime.Receiver,"GT brick furnace hook");
    }

    private BaseMetaTileEntity machine(ItemList entry,int i,int j,int k,ForgeDirection dir) {
        BaseMetaTileEntity t=(BaseMetaTileEntity)place(w,p,entry.get(1L),i,j,k);
        t.setFrontFacing(dir);
        return t;
    }

    private void primeBrick() {
        GTRecipe best=null;
        for (GTRecipe r:brick.getRecipeMap().getAllRecipes()) {
            if(r.mInputs.length>3 || r.mInputs.length<1 || r.mOutputs.length<1 || r.mOutputs[0]==null
                || r.mDuration<64 || r.mDuration>18000 || !r.mEnabled) continue;
            boolean ok=true;
            for(ItemStack s:r.mInputs)if(s==null || s.stackSize<1 || s.stackSize>64 || s.getMetadata()>32766)ok=false;
            if(ok && (best==null || r.mDuration<best.mDuration))best=r;
        }
        if(best==null)throw new AssertionError("No primitive blast furnace recipe");
        for(int i=0;i<best.mInputs.length;i++)((IInventory)primitive).setInventorySlotContents(i,best.mInputs[i].copy());
        product=best.mOutputs[0].copy();
    }

    boolean step(int age) {
        if(age==26) {
            test(brick.mMachine,"GT primitive blast furnace formed");
            dev.jdtgtnh.machine.MachineTile field=WorldProbe.machine(w,dev.jdtgtnh.machine.MachineKind.PARADOX,x+2,y,z+6,5);
            field.owner=p.getUniqueID();field.instability=400;field.vent=300;field.updateEntity();
            primeBrick();
        }
        if(!brickReady && primitive.isActive() && brick.mMaxProgresstime>0){
            brickReady=true;brickDuration=brick.mMaxProgresstime;
            brickInitial=brick.mProgresstime;
            accelerate(x,y,z+6,256);
        } else if(brickReady && !brickDone){
            brickTicks++;
            if(!primitive.isActive()){
                ItemStack result=((IInventory)primitive).getStackInSlot(3);
                brickDone=true;
                test(brick.mMachine && primitive==w.getTileEntity(x,y,z+6)
                    && w.getBlock(x+1,y,z+6)==GregTechAPI.sBlockCasings4,"P2-21 active overload beside working GT multiblock");
                test(brickTicks==(brickDuration-brickInitial+255)/256 && result!=null
                    && result.isItemEqual(product) && result.stackSize==product.stackSize,
                    "GT primitive 256x actual recipe "+brickDuration+" ticks in "+brickTicks+" with exact output");
            }
        }
        boolean all=brickDone;
        for(Electric m:multi){
            m.step(age);
            all &= m.done;
        }
        if(age==365) {
            out.println("GT brick formed="+brick.mMachine+" ready="+brickReady+" done="+brickDone+" progress="+brick.mProgresstime);
            for(Electric m:multi)m.debug();
        }
        return all;
    }

    private void accelerate(int i,int j,int k,int rate) {
        ItemStack rod=wand();
        for(int n=2;n<=rate;n*=2)cast(p,w,rod,i,j,k);
        TimeWand.Acceleration field=fieldAt(w,i,j,k);
        test(rate==1?field==null:field!=null && field.rate()==rate,"GT controller "+rate+"x bound");
    }

    void check() {
        for(Electric m:multi)m.check();
        test(multi[0].peak>0 && multi[0].peak==multi[1].peak && multi[1].peak==multi[2].peak,
            "GT multi furnace equal EU/t at 1x, 8x and 256x");
    }

    private final class Electric {
        final int cx,rate;
        final BaseMetaTileEntity controller,energy,input,output,source;
        final MTEMultiFurnace m;
        final MTECable cable;
        boolean started,done,good=true;
        long timer,previous,drain,peak,eut;
        int ticks,packets,duration,initial,prevProgress;

        Electric(int cx,int rate) {
            this.cx=cx;this.rate=rate;
            for(int dx=-1;dx<=1;dx++)for(int dz=0;dz<=2;dz++){
                int px=cx+dx,pz=z+dz;
                w.setBlock(px,y-1,pz,Blocks.stone,0,3);
                w.setBlock(px,y,pz,GregTechAPI.sBlockCasings1,11,3);
                if(dx==0 && dz==1)continue;
                ItemStack coil=ItemList.Casing_Coil_Cupronickel.get(1L);
                w.setBlock(px,y+1,pz,Block.getBlockFromItem(coil.getItem()),coil.getMetadata(),3);
                w.setBlock(px,y+2,pz,GregTechAPI.sBlockCasings1,11,3);
            }
            controller=machine(ItemList.Machine_Multi_Furnace,cx,y,z,ForgeDirection.NORTH);
            m=(MTEMultiFurnace)controller.getMetaTileEntity();
            input=machine(ItemList.Hatch_Input_Bus_LV,cx-1,y,z,ForgeDirection.NORTH);
            output=machine(ItemList.Hatch_Output_Bus_LV,cx+1,y,z,ForgeDirection.NORTH);
            energy=machine(ItemList.Hatch_Energy_LV,cx-1,y,z+1,ForgeDirection.WEST);
            machine(ItemList.Hatch_Maintenance,cx,y,z+2,ForgeDirection.SOUTH);
            machine(ItemList.Hatch_Muffler_LV,cx,y+2,z+1,ForgeDirection.UP);
            w.setBlockToAir(cx,y+1,z+1);
            BaseMetaPipeEntity line=(BaseMetaPipeEntity)place(w,p,tin(),cx-2,y,z+1);
            cable=(MTECable)line.getMetaTileEntity();
            source=machine(ItemList.Generator_Steam_Turbine_LV,cx-3,y,z+1,ForgeDirection.EAST);
            cable.connect(ForgeDirection.WEST);cable.connect(ForgeDirection.EAST);
            m.fixAllIssues();
        }

        void step(int age) {
            if(done || age<26)return;
            if(age==26) {
                cable.connect(ForgeDirection.WEST);cable.connect(ForgeDirection.EAST);
                test(m instanceof GtTime.Receiver && !TimeWand.valid(w.getBlock(cx-1,y,z+1),energy)
                    && !TimeWand.valid(w.getBlock(cx-1,y,z),input),"GT multi hooks and hatch exclusions "+rate+"x");
                if (rate==8) {
                    controller.disableWorking();
                    test(!controller.isActive() && !controller.isAllowedToWork() && m.mMaxProgresstime==0,
                        "GT idle multi controller disabled before cast");
                    accelerate(cx,y,z,rate);
                }
            }
            if(age==110) {
                m.fixAllIssues();
                test(m.checkStructure(true,controller) && m.mMachine && m.getRepairStatus()==m.getIdealStatus(),
                    "GT multi furnace "+rate+"x full structure and maintenance");
                if (rate==8) {
                    TimeWand.Acceleration effect=fieldAt(w,cx,y,z);
                    test(effect!=null && effect.rate()==8 && effect.remaining()<600 && m.mMaxProgresstime==0
                        && energy.getStoredEU()==0,"GT idle multi timer counts down without progress or power");
                }
                energy.setStoredEU(0);
                ((IInventory)input).setInventorySlotContents(0,new ItemStack(Content.raw[0],4));
                controller.enableWorking();
            }
            if(age<110)return;
            if(!started){
                if(m.mMachine && controller.isActive() && m.mMaxProgresstime>0 && m.mProgresstime>=0){
                    started=true;
                    prevProgress=initial=m.mProgresstime;
                    duration=m.mMaxProgresstime;
                    timer=controller.getTimer();
                    eut=-m.getEUtForDamageCalc();
                    if (rate!=8) accelerate(cx,y,z,rate);
                    out.println("GT multi "+rate+"x duration="+duration+" initial="+initial+" EUt="+eut);
                    if(eut<1 || eut>31)throw new AssertionError("Expected LV multi power, got "+eut);
                }
            }else{
                ticks++;
                long cost=previous-energy.getStoredEU();
                peak=Math.max(cost,peak);drain+=cost;
                good &= controller.getTimer()==timer+1 && cost==eut && m.mMachine;
                timer=controller.getTimer();
                if(m.mMaxProgresstime==0) {
                    done=true;
                    return;
                } else good &= m.mProgresstime==prevProgress+rate;
                prevProgress=m.mProgresstime;
            }
            if(energy.getStoredEU()<(started?eut:31)){
                long amps=cable.injectEnergyUnits(ForgeDirection.WEST,32,1);
                good &= amps==1 && cable.mAmperage==1;
                if(amps==1)packets++;
            }
            previous=energy.getStoredEU();
        }

        void debug(){
            out.println("GT multi debug "+rate+"x built="+m.mMachine+" active="+controller.isActive()+" allowed="+controller.isAllowedToWork()
                +" repair="+m.getRepairStatus()+" time="+m.mProgresstime+"/"+m.mMaxProgresstime+" energy="+energy.getStoredEU()
                +" input="+((IInventory)input).getStackInSlot(0)+" packets="+packets+" done="+done+" good="+good);
        }

        void check() {
            int count=0;
            IInventory inventory=(IInventory)output;
            for(int i=0;i<inventory.getSizeInventory();i++){
                ItemStack stack=inventory.getStackInSlot(i);
                if(stack!=null && stack.getItem()==Content.metal[0])count+=stack.stackSize;
            }
            out.println("POWER multi "+rate+"x recipe="+duration+" initial="+initial+" ticks="+ticks+" EUt="+eut+" peak="+peak+
                " EU="+drain+" packets="+packets+" outputs="+count);
            test(packets>0 && good && drain==ticks*eut && peak==eut,"GT multi "+rate+"x energy hatch and 1A cable");
            test(ticks==(duration-initial+rate-1)/rate && count==4 && ((IInventory)input).getStackInSlot(0)==null,
                "GT multi "+rate+"x completion and item counts");
        }
    }
}
