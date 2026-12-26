package dev.jdtprobe;

import java.io.File;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import java.util.ArrayList;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.gear.*;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.time.TimeWand;
import dev.jdtgtnh.world.Travel;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.FluidStack;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.*;
import serverutils.lib.math.ChunkDimPos;
import static dev.jdtgtnh.machine.MachineKind.*;

@Mod(modid="jdtdedicated",name="JDT local dedicated QA",version="1",acceptableRemoteVersions="*")
public final class DedicatedProbe {
    private static final int X=1030,Y=96,Z=1030;
    private final File finished=new File("../finished");
    private int age,stage,wait,failed;
    private MachineTile access,holder;
    private BaseMetaTileEntity furnace;
    private int progress,warmup;
    private long stored;
    private EntityPlayerMP first;
    private WorldServer w;
    @Mod.EventHandler public void start(FMLServerStartedEvent event) throws Exception {
        MinecraftServer s=MinecraftServer.getServer();
        if (!Boolean.getBoolean("jdt.loopback") || !s.isDedicatedServer() || !new File("jdt-qa-sandbox").isFile()
                || !"JDT_P0".equals(s.getFolderName()) || !"127.0.0.1".equals(s.getHostname())) return;
        w=s.worldServerForDimension(0);
        FMLCommonHandler.instance().bus().register(this);
        new File("../ready").createNewFile();
    }
    private void check(boolean ok,String what) {
        if (!ok) failed++;
        System.out.println("JDT-P0 "+(ok?"PASS ":"FAIL ")+what);
    }
    private void finish() throws Exception {
        System.out.println("JDT-P0 END failed="+failed);
        finished.createNewFile();
        stage=9;
        MinecraftServer.getServer().initiateShutdown();
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e) throws Exception {
        if (stage==9 || e.phase!=TickEvent.Phase.END) return;
        try {
            if (++age>10000) throw new AssertionError("login timeout stage "+stage);
            if (--wait>0) return;
            EntityPlayerMP a=(EntityPlayerMP)w.getPlayerEntityByName("JDTOwner");
            EntityPlayerMP b=(EntityPlayerMP)w.getPlayerEntityByName("JDTGuest");
            if (stage==1 && a==null && b!=null) {
                currentMachines("logout",null,b);
                check(access.onlineOwner()==null && access.getSizeInventory()==0 && access.decrStackSize(6,1)==null
                        && !holder.canConfigure(b),"logout closes accessor and holder");
                stage=2;
            }
            if (stage==6) {
                currentMachines("nether",first,b);
                check(first.dimension==-1 && access.getSizeInventory()==0,"P1-07 actual Nether local only");
                access.localOnly=false;
                access.markDirty();
                check(access.onlineOwner()==first && access.getStackInSlot(6)!=null && access.getStackInSlot(6).stackSize==7,
                    "P1-07 actual Nether cross-dimension");
                check(dev.jdtgtnh.world.Travel.move(first,dev.jdtgtnh.world.Travel.position(w,X+0.5,Y,Z+0.5),true),"P1-07 return");
                stage=7;wait=70;return;
            }
            if (a==null || b==null) return;
            if (stage==7) {
                currentMachines("return",a,b);
                check(access.onlineOwner()==a && a.dimension==0,"P1-07 owner back");
                first=a;
                a.hurtResistantTime=0;
                a.attackEntityFrom(net.minecraft.util.DamageSource.outOfWorld,10000F);
                check(!a.isEntityAlive() && access.getSizeInventory()==0,"P1-07 death closes pipes");
                stage=8;wait=40;return;
            }
            if (stage==8) {
                if (a==first || !a.isEntityAlive()) {
                    if (++warmup>300) throw new AssertionError("respawn timeout");
                    return;
                }
                move(a,0);
                currentMachines("respawn",a,b);
                check(access.onlineOwner()==a && access.canConfigure(a) && !access.canConfigure(b),"P1-07 respawn ownership");
                check(a.experienceTotal>=0 && dev.jdtgtnh.machine.Experience.total(a)>=0,"P1-14 respawn XP valid");
                finish();return;
            }
            if (stage==0) {
                first=a;
                w.theChunkProviderServer.loadChunk(X>>4,Z>>4);
                for (int x=X-4;x<X+8;x++) for (int z=Z-4;z<Z+8;z++) w.setBlock(x,Y-1,z,Blocks.stone);
                move(a,0);move(b,1);
                stage=3;wait=40;
            } else if (stage==3) {
                trial(a,b);
                stage=4;wait=35;
            } else if (stage==4) {
                if (!furnace.isActive() || furnace.getProgress()<1) {
                    if (++warmup>100) throw new AssertionError("GT furnace startup timeout");
                    return;
                }
                progress=furnace.getProgress();stored=furnace.getStoredEU();
                for (EntityPlayerMP p:new EntityPlayerMP[]{a,b}) {
                    ItemStack rod=charge("time_wand");
                    TimeWand wand=(TimeWand)rod.getItem();
                    wand.fill(rod,new FluidStack(Fluids.TYPES.get("time"),1000),true);
                    p.inventory.setInventorySlotContents(p.inventory.currentItem,rod);
                    wand.onItemUseFirst(rod,p,w,X+3,Y,Z+3,1,0,0,0);
                    int rate=p==a?2:4;
                    check(wand.amount(rod)==1000-rate/2 && wand.getEnergyStored(rod)==100000-100*rate,"GT caster pays "+rate+"x");
                }
                java.util.List<?> clocks=w.getEntitiesWithinAABB(TimeWand.Acceleration.class,
                    AxisAlignedBB.getBoundingBox(X+3,Y,Z+3,X+4,Y+1,Z+4));
                check(clocks.size()==1 && ((TimeWand.Acceleration)clocks.get(0)).rate()==4,"two users one GT clock");
                stage=5;
            } else if (stage==5) {
                check(furnace.getProgress()==progress+4 && stored-furnace.getStoredEU()==4,"GT one paid tick after two casts");
                stage=1;
                a.playerNetServerHandler.kickPlayerFromServer("JDT QA reconnect");
            } else if (stage==2 && a!=first) {
                move(a,0);
                currentMachines("reconnect",a,b);
                check(reconnected(a,b),"new connection restores ownership and exact contents");
                // Exercise the same transition explicitly even when the guest keeps the chunk loaded.
                reloadTile(access);
                reloadTile(holder);
                check(!access.canConfigure(a) && !holder.canConfigure(a),"stale instances deny configuration");
                currentMachines("explicit-reload",a,b);
                check(reconnected(a,b) && access.localOnly && holder.minimum(4)==13 && holder.pipes,
                    "replacement instances preserve ownership, filters and exact contents");
                check(a.experienceTotal==17,"P1-14 XP relog");
                first=a;
                WorldServer dest=MinecraftServer.getServer().worldServerForDimension(-1);
                dest.theChunkProviderServer.loadChunk(1,1);
                for(int dx=27;dx<30;dx++) for(int dz=27;dz<30;dz++) {
                    dest.setBlock(dx,93,dz,Blocks.stone,0,3);
                    for(int dy=94;dy<=97;dy++) dest.setBlockToAir(dx,dy,dz);
                }
                check(dev.jdtgtnh.world.Travel.move(a,dev.jdtgtnh.world.Travel.position(dest,28.5,94,28.5),true),"P1-07 Nether travel");
                stage=6;wait=70;
            }
        } catch (Throwable ex) {
            failed++;ex.printStackTrace();finish();
        }
    }
    private boolean reconnected(EntityPlayerMP a,EntityPlayerMP b) {
        ItemStack p=access.getStackInSlot(6),h=holder.getStackInSlot(4);
        return access.onlineOwner()==a && access.canConfigure(a) && !access.canConfigure(b)
            && holder.canConfigure(a) && !holder.canConfigure(b)
            && p!=null && p.getItem()==Items.apple && p.stackSize==7
            && h!=null && h.getItem()==Items.apple && h.stackSize==13;
    }
    // A player reconnect can span a real chunk unload. Never assert on a detached tile.
    private void currentMachines(String phase,EntityPlayerMP a,EntityPlayerMP b) {
        if (!w.blockExists(X-1,Y,Z+1) || !w.blockExists(X,Y,Z+1))
            throw new AssertionError("test site unloaded during "+phase);
        MachineTile acc=MachineBlock.at(w,X-1,Y,Z+1),box=MachineBlock.at(w,X,Y,Z+1);
        if (acc==null || box==null || acc.kind!=ACCESSOR || box.kind!=HOLDER || acc.isInvalid() || box.isInvalid())
            throw new AssertionError("invalid machines during "+phase);
        System.out.println("JDT-P0 fixtures "+phase+" replaced="+(access!=acc)+"/"+(holder!=box)
            +" liveOwner="+(a!=null && acc.onlineOwner()==a)
            +" oldConfig="+(a!=null && access.canConfigure(a))+" ownerConfig="+(a!=null && acc.canConfigure(a))
            +" guestConfig="+(b!=null && acc.canConfigure(b))+" localOnly="+acc.localOnly);
        access=acc;holder=box;
    }
    private void reloadTile(MachineTile old) {
        NBTTagCompound state=new NBTTagCompound();
        old.writeToNBT(state);
        MachineTile copy=new MachineTile();
        copy.readFromNBT((NBTTagCompound)state.copy());
        w.removeTileEntity(old.xCoord,old.yCoord,old.zCoord);
        w.setTileEntity(old.xCoord,old.yCoord,old.zCoord,copy);
        copy.markDirty();
    }
    private void move(EntityPlayerMP p,int offset) {
        p.playerNetServerHandler.setPlayerLocation(X+offset+0.5,Y,Z+0.5,0,0);
    }
    private MachineTile place(MachineKind k,int dx,int dz,EntityPlayerMP owner) {
        int x=X+dx,z=Z+dz;
        w.setBlockToAir(x,Y,z);
        w.setBlock(x,Y,z,k.block,5,3);
        MachineTile m=(MachineTile)w.getTileEntity(x,Y,z);
        m.owner=owner.getUniqueID();m.settings.redstone=3;m.rf=50000;m.markDirty();
        return m;
    }
    private ItemStack charge(String id) {
        ItemStack stack=new ItemStack(Content.find(id));
        ((Chargeable)stack.getItem()).receiveEnergy(stack,1000000,false);
        return stack;
    }
    private void trial(EntityPlayerMP a,EntityPlayerMP b) {
        check(a!=b && !a.getUniqueID().equals(b.getUniqueID()) && !a.capabilities.isCreativeMode
                && !b.capabilities.isCreativeMode,"two distinct survival connections");
        access=place(ACCESSOR,-1,1,a);holder=place(HOLDER,0,1,a);
        a.inventory.setInventorySlotContents(6,new ItemStack(Items.apple,7));
        access.settings.mode=3;holder.setInventorySlotContents(4,new ItemStack(Items.apple,13));
        check(access.canConfigure(a) && !access.canConfigure(b) && access.onlineOwner()==a
                && access.getStackInSlot(6).stackSize==7,"online owner only accessor");
        check(holder.canConfigure(a) && !holder.swapInventory(b) && holder.getStackInSlot(4).stackSize==13,"guest holder denied");
        holder.owner=null;
        check(!holder.swapInventory(b),"missing UUID fails closed");
        holder.owner=a.getUniqueID();
        for (int i=0;i<6;i++) access.faces[i]=i+1;
        int[] counts={0,9,27,36,36,4};
        for(int i=0;i<6;i++) check(access.getSlotsForFace(i).length==counts[i],"P1-07 face "+i);
        check(!access.canExtractItem(6,access.getStackInSlot(6),4) && !access.canInsertItem(36,new ItemStack(Items.iron_helmet),5),"P1-07 deposit / wrong armor");
        ItemStack prev=a.inventory.armorInventory[0];
        access.setInventorySlotContents(36,new ItemStack(Items.iron_boots));
        check(a.inventory.armorInventory[0].getItem()==Items.iron_boots && access.decrStackSize(36,1).getItem()==Items.iron_boots,"P1-07 armor roundtrip");
        a.inventory.armorInventory[0]=prev;
        int dim=a.dimension;
        access.localOnly=true;
        try {a.dimension=dim+1;check(access.getSizeInventory()==0,"P1-07 dimension guard");}
        finally {a.dimension=dim;}
        float hp=a.getHealth();
        try {a.setHealth(0);check(access.getSizeInventory()==0,"P1-07 death guard");}
        finally {a.setHealth(hp);}
        holder.remember(4);
        check(holder.getSlotsForFace(1).length==0,"P1-06 pipes default closed");
        holder.pipes=true;
        holder.setInventorySlotContents(4,new ItemStack(Items.apple,20));
        check(holder.getSlotsForFace(1).length==1 && holder.decrStackSize(4,64).stackSize==7
            && !holder.canExtractItem(4,holder.getStackInSlot(4),1) && holder.decrStackSize(4,9)==null,"P1-06 keep 13");
        ItemStack named=new ItemStack(Items.apple);
        named.setStackDisplayName("P1");
        check(!holder.canInsertItem(4,named,1) && holder.canInsertItem(4,new ItemStack(Items.apple),1),"P1-06 NBT");
        holder.manualFilter=true;
        check(!holder.swapInventory(a) && holder.getStackInSlot(4).stackSize==13 && holder.getSlotsForFace(1).length==1,"P1-06 manual independent");
        holder.manualFilter=false;
        check(holder.swapInventory(a) && a.inventory.mainInventory[4].stackSize==13 && holder.swapInventory(a)
            && holder.getStackInSlot(4).stackSize==13,"P1-06 full loadouts");
        net.minecraft.nbt.NBTTagCompound disk=new net.minecraft.nbt.NBTTagCompound();
        holder.writeToNBT(disk);
        MachineTile copy=new MachineTile();copy.readFromNBT(disk);
        check(copy.minimum(4)==13 && copy.pipes && !copy.manualFilter,"P1-06 disk template");
        MachineTile xp=place(XP,0,-1,a);
        xp.settings.mode=1;xp.settings.orbs=false;xp.settings.amount=1;
        dev.jdtgtnh.machine.Experience.set(a,1426);
        dev.jdtgtnh.machine.Experience.set(b,68);
        MachineActions.run(xp);
        check(a.experienceTotal==17 && b.experienceTotal==68 && xp.tank.getFluidAmount()==1409*20,"P1-14 owner XP only");
        xp.settings.ownerOnly=false;
        MachineActions.run(xp);
        check(a.experienceTotal==17 && b.experienceTotal==17 && xp.tank.getFluidAmount()==1460*20,"P1-14 public XP exact");
        xp.settings.mode=0;
        MachineTile remote=place(SWAPPER_2,-1,2,b), near=place(SWAPPER_2,1,2,b);
        remote.link(near);
        w.setBlock(X,Y,Z+2,Blocks.iron_block);
        w.setBlock(X+2,Y,Z+2,Blocks.gold_block);
        MachineTile click=place(CLICKER_2,-1,3,b);
        w.setBlock(X,Y,Z+3,Blocks.lever,5,3);
        MachineTile par=place(PARADOX,-1,4,b);
        par.rf=500000;par.tank.setFluid(new FluidStack(Fluids.TYPES.get("time"),100));
        w.setBlock(X,Y,Z+4,Blocks.iron_ore);
        check(Paradox.capture(par),"paradox snapshot before claim");
        w.setBlockToAir(X,Y,Z+4);
        Universe u=Universe.get();
        ForgePlayer owner=u.getPlayer(a.getUniqueID());
        if (!owner.hasTeam()) {
            ForgeTeam team=new ForgeTeam(u,u.generateTeamUID((short)0),"jdtqa",TeamType.PLAYER);
            u.addTeam(team);team.owner=owner;team.forceAddMember(owner);
        }
        ChunkDimPos pos=new ChunkDimPos(X,Y,Z,0);
        ClaimedChunks claims=ClaimedChunks.instance;
        System.out.println("JDT-P0 claim "+claims.claimChunk(owner,pos));
        claims.processQueue();
        check(claims.getChunk(pos)!=null && claims.getChunk(pos).getTeam().equalsTeam(owner.team),"ServerUtilities active claim");
        check(!click.canConfigure(b) && !MachineActions.run(click) && w.getBlockMetadata(X,Y,Z+3)==5 && click.rf==50000,"claimed clicker");
        check(!MachineActions.run(near) && near.rf==50000 && w.getBlock(X,Y,Z+2)==Blocks.iron_block
            && w.getBlock(X+2,Y,Z+2)==Blocks.gold_block,"claimed swap atomic");
        MachineActions.run(par);
        for (int i=0;i<11;i++) par.updateEntity();
        check(w.isAirBlock(X,Y,Z+4) && par.rf==500000 && par.tank.getFluidAmount()==100,"claim added after snapshot");
        par.instability=Paradox.LIMIT;
        par.updateEntity();
        check(!par.canConfigure(b) && Paradox.seconds(par)==60 && w.getBlock(X,Y,Z+2)==Blocks.iron_block
            && w.getBlock(X+2,Y,Z+2)==Blocks.gold_block,"P2-21 overload respects claim");
        w.setBlock(X+2,Y,Z+1,Blocks.furnace);
        ItemStack rod=charge("time_wand");TimeWand wand=(TimeWand)rod.getItem();
        wand.fill(rod,new FluidStack(Fluids.TYPES.get("time"),1000),true);
        b.inventory.setInventorySlotContents(0,rod);
        check(!wand.onItemUseFirst(rod,b,w,X+2,Y,Z+1,1,0,0,0) && wand.amount(rod)==1000
                && wand.getEnergyStored(rod)==100000,"claimed wand free refusal");
        a.inventory.setInventorySlotContents(0,rod.copy());
        check(wand.onItemUseFirst(a.getHeldItem(),a,w,X+2,Y,Z+1,1,0,0,0),"owner wand allowed");
        EntityPig pig=new EntityPig(w);pig.setPosition(X+2.5,Y,Z-0.5);
        check(w.spawnEntityInWorld(pig),"pig present");
        ItemStack helm=charge("eclipsealloy_helmet");
        Abilities.install(helm,Ability.NOAI);b.inventory.armorInventory[3]=helm;
        check(!GearEffects.invoke(b,helm,Ability.NOAI) && !pig.getEntityData().getBoolean("JdtNoAI")
                && ((Chargeable)helm.getItem()).getEnergyStored(helm)==500000,"no permanent AI loss or RF debit");
        w.setBlock(X+3,Y,Z,Blocks.chest);
        IInventory chest=(IInventory)w.getTileEntity(X+3,Y,Z);
        ItemStack tool=charge("eclipsealloy_pickaxe");
        Abilities.install(tool,Ability.DROPTELEPORT);
        NBTTagCompound loc=Travel.position(w,X+3,Y,Z);
        loc.setString("owner",b.getUniqueID().toString());Abilities.tag(tool).setTag("JdtDestination",loc);
        b.inventory.setInventorySlotContents(0,tool);
        ArrayList<ItemStack> drops=new ArrayList<>();drops.add(new ItemStack(Items.apple,5));
        drop(b,drops);
        check(drops.size()==1 && drops.get(0).stackSize==5 && chest.getStackInSlot(0)==null,"claimed drop destination");
        claims.unclaimChunk(owner,pos);
        claims.processQueue();
        drop(b,drops);
        check(drops.isEmpty() && chest.getStackInSlot(0).stackSize==5,"unclaimed destination exactly once");
        wand.onItemUseFirst(rod,b,w,X+2,Y,Z+1,1,0,0,0);
        java.util.List<?> fields=w.getEntitiesWithinAABB(TimeWand.Acceleration.class,
            AxisAlignedBB.getBoundingBox(X+2,Y,Z+1,X+3,Y+1,Z+2));
        check(fields.size()==1 && ((TimeWand.Acceleration)fields.get(0)).rate()==4 && wand.amount(rod)==998,
                "two users one clock 4x");
        ItemStack stack=ItemList.Machine_LV_E_Furnace.get(1L);
        a.inventory.setInventorySlotContents(a.inventory.currentItem,stack);
        if (!stack.tryPlaceItemIntoWorld(a,w,X+3,Y-1,Z+3,1,0.5F,1,0.5F)) throw new AssertionError("GT placement");
        furnace=(BaseMetaTileEntity)w.getTileEntity(X+3,Y,Z+3);
        furnace.setStoredEU(2048);
        MTEBasicMachine machine=(MTEBasicMachine)furnace.getMetaTileEntity();
        ((IInventory)furnace).setInventorySlotContents(machine.getInputSlot(),new ItemStack(Content.raw[0]));
        near.partner=new int[]{0,120000,Y,120000};
        check(!w.blockExists(120000,Y,120000) && !MachineActions.run(near) && !w.blockExists(120000,Y,120000)
            && near.rf==50000,"unloaded destination stays unloaded");
    }
    private void drop(EntityPlayerMP b,ArrayList<ItemStack> drops) {
        MinecraftForge.EVENT_BUS.post(new BlockEvent.HarvestDropsEvent(X,Y,Z-1,w,Content.ores[0],0,0,1,drops,b,false));
    }
}
