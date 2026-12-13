// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import static dev.jdtprobe.WorldProbe.out;
import static dev.jdtprobe.WorldProbe.test;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.time.GtTime;
import dev.jdtgtnh.time.TimeWand;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTECable;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Each lane runs in the real server tick loop. After start-up, a cable sees at most
 * one LV packet per world tick. Tests never call a participating furnace's update method.
 */
final class PowerProbe {
    private final WorldServer world;
    private final EntityPlayerMP player;
    private final int x, z, y=76;
    private final double sx, sy, sz;
    private final float yaw, pitch;
    private final ItemStack oldItem;
    private SmelterProbe smelters;
    private ItemStack precast;
    private LoadProbe load;
    private final Lane[] lanes = new Lane[5];
    private int age;
    private int complete;

    PowerProbe(WorldServer world, EntityPlayerMP player) {
        this.world=world;
        this.player=player;
        sx=player.posX; sy=player.posY; sz=player.posZ; yaw=player.rotationYaw; pitch=player.rotationPitch;
        oldItem=player.getHeldItem();
        x=(int)Math.floor(sx); z=(int)Math.floor(sz)+4;
    }

    static ItemStack tin() {
        for(ItemStack candidate:OreDictionary.getOres("cableGt01Tin")) {
            if(candidate.getItem()==ItemList.Machine_LV_E_Furnace.get(1L).getItem()){
                ItemStack tin=candidate.copy(); tin.stackSize=1; return tin;
            }
        }
        throw new AssertionError("tin cable missing");
    }

    static ItemStack wand() {
        ItemStack stack=new ItemStack(Content.find("time_wand"));
        TimeWand item=(TimeWand)stack.getItem();
        item.receiveEnergy(stack,100000,false);
        item.fill(stack,new FluidStack(Fluids.TYPES.get("time"),1000),true);
        return stack;
    }

    static boolean cast(EntityPlayerMP p, WorldServer w, ItemStack wand, int x, int y, int z) {
        p.inventory.setInventorySlotContents(p.inventory.currentItem,wand);
        return p.theItemInWorldManager.activateBlockOrUseItem(p,w,wand,x,y,z,2,0.5F,0.5F,0);
    }

    static TimeWand.Acceleration fieldAt(WorldServer w,int x,int y,int z) {
        TimeWand.Acceleration field=null;
        for(Object member:w.getEntitiesWithinAABB(TimeWand.Acceleration.class,
                AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))){
            TimeWand.Acceleration next=(TimeWand.Acceleration)member;
            if(next.isDead)continue;
            if(field!=null)throw new AssertionError("two clocks on one block");
            field=next;
        }
        return field;
    }

    static TileEntity place(WorldServer w,EntityPlayerMP p,ItemStack stack,int x,int y,int z) {
        w.setBlock(x,y-1,z,Blocks.stone,0,3);
        w.setBlockToAir(x,y,z);
        p.inventory.setInventorySlotContents(p.inventory.currentItem,stack);
        if(!stack.tryPlaceItemIntoWorld(p,w,x,y-1,z,1,0.5F,1,0.5F) || stack.stackSize!=0)
            throw new AssertionError("GT machine placement failed for "+stack);
        return w.getTileEntity(x,y,z);
    }

    boolean tick(WorldProbe probe) throws Exception {
        if(++age==1){
            world.getWorldInfo().setRaining(false);
            for(int i=-6;i<=6;i++)for(int j=-6;j<=1;j++)world.setBlock(x+i,y-2,z+j,Blocks.stone,0,3);
            player.playerNetServerHandler.setPlayerLocation(x+0.5,y-1,z-3.5,0F,2F);
            player.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            SpecialProbe.hooks(world,player,x+8,y,z-1);
            load=new LoadProbe(world,player,x-8,y,z);
            smelters=new SmelterProbe(world,player,x,y,z-16);
            int[] rates={1,2,8,256,8};
            for(int i=0;i<rates.length;i++)lanes[i]=new Lane(x+2*i-4,rates[i],i==4);
            test(!player.capabilities.isCreativeMode,"GT survival LV power fixture");
        }
        if(age==24){
            ItemStack rod=precast=wand();
            TimeWand t=(TimeWand)rod.getItem();
            test(!lanes[2].base.isActive() && lanes[2].machine.mMaxProgresstime==0,"GT furnace idle before cast");
            for (int i=0;i<3;i++) cast(player,world,rod,x,y,z);
            TimeWand.Acceleration clock=fieldAt(world,x,y,z);
            test(clock!=null && clock.rate()==8 && t.getEnergyStored(rod)==98600 && t.amount(rod)==993,
                "GT pre-cast 8x on idle furnace, paid 1400 RF and 7 mB");
            test(!TimeWand.valid(world.getBlock(x,y-1,z),world.getTileEntity(x,y-1,z)),"GT cable excluded");
            test(!TimeWand.valid(world.getBlock(x,y-1,z+1),world.getTileEntity(x,y-1,z+1)),"GT source excluded");
            test(lanes[0].machine instanceof GtTime.Receiver,"GT hooks active on basic machine");
        }
        if(age==25){
            test(lanes[2].machine.mProgresstime==0 && lanes[2].base.getStoredEU()==0 && fieldAt(world,x,y,z)!=null,
                "GT pre-cast leaves idle progress and EU unchanged");
        }
        if(age>=26){
            boolean all=smelters.step(age);
            all &= load.step(age);
            for(Lane lane:lanes) {
                lane.tick();
                all &= lane.done;
            }
            if(lanes[2].started && probe.phase==0 && !all)probe.phase=16;
            if(all && ++complete==25){
                for (Lane lane:lanes) lane.check();
                smelters.check();
                test(lanes[0].eu>0 && lanes[0].eu==lanes[1].eu && lanes[1].eu==lanes[2].eu &&
                    lanes[2].eu==lanes[3].eu,"GT identical normal and accelerated EU/t");
                test(lanes[0].paid>lanes[1].paid && lanes[1].paid>lanes[2].paid &&
                    lanes[2].paid>lanes[3].paid,"GT less total energy for faster recipe");
                return true;
            }
            if (age>520) {
                for (Lane lane:lanes) lane.debug();
                throw new AssertionError("LV cable trial timed out");
            }
        }
        return false;
    }

    void restore(WorldProbe probe) {
        probe.phase=0;
        player.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
        player.inventory.setInventorySlotContents(player.inventory.currentItem,oldItem);
        player.playerNetServerHandler.setPlayerLocation(sx,sy,sz,yaw,pitch);
        for (Lane lane:lanes) if(lane!=null) {
            TimeWand.Acceleration field=fieldAt(world,lane.x,y,z);
            if(field!=null)field.setDead();
            world.setBlockToAir(lane.x,y,z);
            world.setBlockToAir(lane.x,y-1,z);
            world.setBlockToAir(lane.x,y-1,z+1);
        }
        for(int i=-6;i<=6;i++)for(int j=-6;j<=1;j++)world.setBlockToAir(x+i,y-2,z+j);
    }

    private final class Lane {
        final int x,rate;
        final boolean outage;
        final BaseMetaTileEntity base;
        final MTEBasicMachine machine;
        final MTECable cable;
        final BaseMetaTileEntity source;
        final String label;
        boolean started,done,stuttered,failedOnce;
        int eu,duration,initial,previous,ticks,paid,stalls,packets,idle;
        long previousEU,previousTimer,totalDrain,peak;
        boolean precise=true,normalTimer=true,exactConsumption=true,received=true;

        Lane(int pos, int rate, boolean outage) {
            x=pos;
            this.rate=rate;
            this.outage=outage;
            label=rate+"x"+(outage?" outage":"");
            base=(BaseMetaTileEntity)place(world,player,ItemList.Machine_LV_E_Furnace.get(1L),x,y,z);
            base.setFrontFacing(ForgeDirection.NORTH);
            machine=(MTEBasicMachine)base.getMetaTileEntity();
            ItemStack tin=tin();
            BaseMetaPipeEntity pipe=(BaseMetaPipeEntity)place(world,player,tin,x,y-1,z);
            cable=(MTECable)pipe.getMetaTileEntity();
            // A cable with just one connection is a terminal in GT's node map.
            source=(BaseMetaTileEntity)place(world,player,ItemList.Generator_Steam_Turbine_LV.get(1L),x,y-1,z+1);
            source.setFrontFacing(ForgeDirection.NORTH);
            cable.connect(ForgeDirection.UP);
            cable.connect(ForgeDirection.SOUTH);
            if (cable.mAmperage!=1 || cable.mVoltage<32)throw new AssertionError("not 1 A LV cable: "+cable.mAmperage);
        }

        void tick() {
            if(age==26){
                cable.connect(ForgeDirection.UP);
                cable.connect(ForgeDirection.SOUTH);
                test(cable.isConnectedAtSide(ForgeDirection.UP)&&cable.isConnectedAtSide(ForgeDirection.SOUTH)
                    && base.inputEnergyFrom(ForgeDirection.DOWN) && source.outputsEnergyTo(ForgeDirection.NORTH),
                    "GT "+label+" 1A tin line with source and load");
                base.setStoredEU(Math.min(4096L,base.getEUCapacity()/2));
                ((IInventory)base).setInventorySlotContents(machine.getInputSlot(),new ItemStack(Content.raw[0]));
                return;
            }
            if(done) {idle++;return;}
            if(!started){
                if(!base.isActive() || machine.mProgresstime<=0 || machine.mMaxProgresstime<2){
                    if(age==80)debug();
                    return;
                }
                started=true;
                eu=machine.mEUt; duration=machine.mMaxProgresstime;
                previous=initial=machine.mProgresstime;
                previousTimer=base.getTimer();
                if(eu<=0 || eu>32 || eu>32-cable.mCableLossPerMeter)throw new AssertionError("LV recipe needs "+eu);
                boolean early=rate==8 && !outage;
                ItemStack rod=early?precast:wand();
                TimeWand t=(TimeWand)rod.getItem();
                if(rate==2){
                    PortConfig.enableGregTechTimeWand=false;
                    try {
                        test(!TimeWand.valid(world.getBlock(x,y,z),base),"GT server switch disables time wand");
                    } finally {PortConfig.enableGregTechTimeWand=true;}
                    ItemStack empty=new ItemStack(t);
                    cast(player,world,empty,x,y,z);
                    test(fieldAt(world,x,y,z)==null,"GT empty wand leaves no acceleration");
                }
                if (!early) for(int n=2;n<=rate;n*=2)cast(player,world,rod,x,y,z);
                TimeWand.Acceleration field=fieldAt(world,x,y,z);
                test((rate==1?field==null:field!=null && field.rate()==rate)
                    && t.getEnergyStored(rod)==100000-200*(rate-1) && t.amount(rod)==1000-(rate-1),
                    "GT "+label+" single field, RF and fluid");
                if(rate==256) {
                    cast(player,world,rod,x,y,z);
                    test(field==fieldAt(world,x,y,z)&&t.getEnergyStored(rod)==49000&&t.amount(rod)==745,
                        "GT 256x cap no extra charge");
                }
                base.setStoredEU(0);
                out.println("GT start "+label+" duration="+duration+" progress="+initial+" EUt="+eu+" loss="+cable.mCableLossPerMeter);
            } else {
                ticks++;
                int now=machine.mProgresstime;
                normalTimer &= base.getTimer()==previousTimer+1;
                previousTimer=base.getTimer();
                long drain=previousEU-base.getStoredEU();
                totalDrain+=drain;
                peak=Math.max(peak,drain);
                if (machine.mStuttering)stuttered=true;
                if (now<0 || previous<0) {
                    stalls++;
                    precise &= previous>=0 ? now==-100 : now==previous+1;
                    exactConsumption &= drain==0;
                } else {
                    if(drain>0)paid++;
                    if(!outage)precise &= (previous+rate>=duration ? machine.mMaxProgresstime==0 : now==previous+rate);
                    exactConsumption &= drain==eu;
                }
                if ((!precise || !normalTimer || !exactConsumption) && !failedOnce) {
                    failedOnce=true;
                    out.println("GT unexpected "+label+" t="+ticks+" prev="+previous+" now="+now+" drain="+drain+" stored="+base.getStoredEU());
                }
                previous=now;
                if(machine.mMaxProgresstime==0){
                    done=true;
                    return;
                }
            }
            if(!(outage && ticks<10) && base.getStoredEU()<eu) {
                long before=base.getStoredEU();
                long used=cable.injectEnergyUnits(ForgeDirection.SOUTH,32L,1L);
                if(used==1)packets++;
                received &= used==1 && base.getStoredEU()>before && base.getStoredEU()-before<=32;
                if(!received && ticks<4)debug();
            }
            previousEU=base.getStoredEU();
        }

        void debug() {
            out.println("GT debug "+label+" timer="+base.getTimer()+" eu="+base.getStoredEU()+" capacity="+base.getEUCapacity()
                +" prog="+machine.mProgresstime+"/"+machine.mMaxProgresstime+" input="+((IInventory)base).getStackInSlot(machine.getInputSlot())
                +" down="+base.inputEnergyFrom(ForgeDirection.DOWN)+" south="+cable.isConnectedAtSide(ForgeDirection.SOUTH)
                +" active="+base.isActive()+" up="+cable.isConnectedAtSide(ForgeDirection.UP)+" stutter="+machine.mStuttering);
            out.flush();
        }

        void check() {
            out.println("POWER LV "+label+" recipe="+duration+" initial="+initial+" ticks="+ticks+" paid="+paid
                +" EUt="+eu+" peak="+peak+" EU="+totalDrain+" packets="+packets+" loss="+cable.mCableLossPerMeter
                +" stalls="+stalls+" stutter="+stuttered);
            test(normalTimer && ticks>0,"GT "+label+" one machine tick per world tick");
            test(precise && (outage?stuttered && stalls>=100 && !machine.mStuttering:!stuttered && ticks==(duration-initial+rate-1)/rate),
                "GT "+label+" progress and natural outage recovery");
            test(received && packets>0 && peak==eu && exactConsumption && totalDrain==paid*(long)eu,
                "GT "+label+" one amp cable, normal EU/t");
            ItemStack result=((IInventory)base).getStackInSlot(machine.getOutputSlot());
            test(idle>=20 && result!=null && result.getItem()==Content.metal[0] && result.stackSize==1
                && ((IInventory)base).getStackInSlot(machine.getInputSlot())==null && !base.isActive(),
                "GT "+label+" exactly one output, input consumed");
        }
    }
}
