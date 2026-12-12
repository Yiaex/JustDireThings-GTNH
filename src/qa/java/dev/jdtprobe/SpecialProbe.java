// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import static dev.jdtprobe.PowerProbe.*;
import static dev.jdtprobe.WorldProbe.test;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.time.GtTime;
import dev.jdtgtnh.time.TimeWand;
import ggfab.mte.MTEAdvAssLine;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import tectech.thing.metaTileEntity.multi.MTEResearchStation;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

/** Controlled hook checks on real GT types, distinct from full multiblock operation. */
final class SpecialProbe {
    private static Field field(Class<?> type, String name) throws Exception {
        Field f=type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static BaseMetaTileEntity setup(WorldServer w, EntityPlayerMP p, int x, int y, int z, int id) {
        BaseMetaTileEntity base=(BaseMetaTileEntity)place(w,p,new ItemStack(GregTechAPI.sBlockMachines,1,id),x,y,z);
        MTEMultiBlockBase m=(MTEMultiBlockBase)base.getMetaTileEntity();
        m.mMachine=true;
        m.mProgresstime=1;
        m.mMaxProgresstime=200;
        base.enableWorking();
        base.setActive(true);
        return base;
    }

    static void hooks(WorldServer w, EntityPlayerMP p, int x, int y, int z) throws Exception {
        Method progress=MTEMultiBlockBase.class.getDeclaredMethod("incrementProgressTime");
        progress.setAccessible(true);
        BaseMetaTileEntity research=setup(w,p,x,y,z,MetaTileEntityIDs.Researchstation.ID);
        BaseMetaTileEntity line=setup(w,p,x+1,y,z,MetaTileEntityIDs.AdvancedAssline.ID);
        try {
            MTEResearchStation rs=(MTEResearchStation)research.getMetaTileEntity();
            test(GtTime.target(research)==rs && rs instanceof GtTime.Computation,"GT research hook bound");
            Field available=field(TTMultiblockBase.class,"eAvailableData");
            Field required=field(TTMultiblockBase.class,"eRequiredData");
            required.setLong(rs,12);
            available.setLong(rs,16);
            rs.computationRemaining=1000;
            GtTime.offer(research,8);research.mTickTimer++;
            progress.invoke(rs);
            test(rs.computationRemaining==888 && rs.mProgresstime==2,"GT research 7 extra packets, normal time counter");
            progress.invoke(rs);
            test(rs.computationRemaining==888,"GT research no repeat bonus");
            available.setLong(rs,3);
            GtTime.offer(research,8);research.mTickTimer++;
            progress.invoke(rs);
            test(rs.computationRemaining==888,"GT research no speedup below packet threshold");
            available.setLong(rs,Long.MAX_VALUE);
            GtTime.offer(research,256);research.mTickTimer++;
            progress.invoke(rs);
            test(rs.computationRemaining==0,"GT research clamp without overflow");
            MTEAdvAssLine machine=(MTEAdvAssLine)line.getMetaTileEntity();
            machine.lEUt=-480;
            Object[] slices=(Object[])field(MTEAdvAssLine.class,"slices").get(machine);
            test(GtTime.target(line)==machine && machine instanceof GtTime.Assembly && slices[0] instanceof GtTime.Slice,
                "GT advanced assembly line and slice hooks bound");
            Class<?> type=slices[0].getClass();
            Field left=field(type,"progress");
            Method visit=type.getDeclaredMethod("tick");
            visit.setAccessible(true);
            left.setInt(slices[0],31);
            left.setInt(slices[1],2);
            GtTime.offer(line,8);line.mTickTimer++;
            visit.invoke(slices[1]);visit.invoke(slices[0]);
            test(left.getInt(slices[0])==30 && left.getInt(slices[1])==1,"GT pipeline waits for confirmed work");
            progress.invoke(machine);
            test(left.getInt(slices[0])==23 && left.getInt(slices[1])==1 && left.getInt(slices[2])==-1
                && machine.mProgresstime==2 && machine.lEUt==-480,"GT paid slices advance, boundaries and configured draw preserved");
            GtTime.offer(line,8);line.mTickTimer++;
            visit.invoke(slices[0]);
            field(MTEAdvAssLine.class,"stuck").setBoolean(machine,true);
            progress.invoke(machine);
            test(left.getInt(slices[0])==22,"GT stalled assembly line gets no extra steps");
        } finally {
            w.setBlockToAir(x,y,z);
            w.setBlockToAir(x+1,y,z);
        }
    }

    static void save(WorldServer world,EntityPlayerMP player,int x,int y,int z) {
        int slot=player.inventory.currentItem;
        ItemStack old=player.getHeldItem();
        try {
            // A slow existing job remains active well beyond startup. No machine progress is assigned here.
            BaseMetaTileEntity base=(BaseMetaTileEntity)place(world,player,ItemList.Machine_LV_E_Furnace.get(1L),x,y,z);
            MTEBasicMachine m=(MTEBasicMachine)base.getMetaTileEntity();
            base.setStoredEU(2048);
            ((IInventory)base).setInventorySlotContents(m.getInputSlot(),new ItemStack(Content.raw[0],12));
            for(int i=0;i<60 && !base.isActive();i++)((TileEntity)base).updateEntity();
            cast(player,world,wand(),x,y,z);
            TimeWand.Acceleration field=fieldAt(world,x,y,z);
            test(base.isActive() && field!=null && field.rate()==2,"GT saved field on active electric furnace");
        } finally {
            player.inventory.setInventorySlotContents(slot,old);
        }
    }

    private int x,y,z,previous;
    private long previousEU;
    private TimeWand.Acceleration saved;

    void restored(WorldServer w,int x,int y,int z) {
        this.x=x;this.y=y;this.z=z;
        saved=fieldAt(w,x,y,z);
        BaseMetaTileEntity base=(BaseMetaTileEntity)w.getTileEntity(x,y,z);
        test(saved!=null && saved.rate()==2 && saved.remaining()>0 && saved.remaining()<=600
            && base!=null && GtTime.target(base) instanceof MTEBasicMachine,"GT reloaded exactly one 2x field and furnace");
        previous=base.getProgress();
        previousEU=base.getStoredEU();
    }

    void nextTick(WorldServer w,EntityPlayerMP player) {
        BaseMetaTileEntity base=(BaseMetaTileEntity)w.getTileEntity(x,y,z);
        int now=base.getProgress();
        test(saved!=null && !saved.isDead && (now==previous+2 || now==0 && previous>=126)
            && previousEU-base.getStoredEU()==4,"GT after reload 2 progress per one 4 EU payment, "+previous+" to "+now);
        int slot=player.inventory.currentItem;
        ItemStack old=player.getHeldItem();
        try {
            BaseMetaTileEntity next=(BaseMetaTileEntity)place(w,player,ItemList.Machine_LV_E_Furnace.get(1L),x,y,z);
            if(saved!=null)saved.onUpdate();
            test(next!=base && saved!=null && saved.isDead && fieldAt(w,x,y,z)==null,
                "GT identical replacement cannot inherit an active bonus");
        } finally {
            player.inventory.setInventorySlotContents(slot,old);
        }
    }
}
