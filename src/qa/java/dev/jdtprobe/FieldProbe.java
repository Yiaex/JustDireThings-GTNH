// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.CropsNHSoilTypes;
import com.gtnewhorizon.cropsnh.api.ICropStickTile;
import com.gtnewhorizon.cropsnh.api.ISeedData;
import cpw.mods.fml.relauncher.ReflectionHelper;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.client.JdtButton;
import dev.jdtgtnh.gear.*;
import dev.jdtgtnh.goo.SoilBlock;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.world.InventoryTile;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.ForgeDirection;
import static dev.jdtprobe.WorldProbe.*;
import static dev.jdtgtnh.machine.MachineKind.*;

/** Recreate the reported farm and exercise real inventory, GUI, AI and tick paths. */
final class FieldProbe {
    private final WorldServer w;
    private final EntityPlayerMP p;
    private final int x,z,y=114;
    private final double sx,sy,sz;
    private final float yaw,pitch;
    private final ItemStack old;
    private final ItemStack[] armor;
    private final int oldSlot;
    private int age,initialSounds,afterPlus;
    private MachineTile collector;
    private ItemStack helmet;
    private GearProbe gear;
    private UpgradeProbe upgrades;
    private LiveUpgradeProbe live;

    FieldProbe(WorldServer world,EntityPlayerMP player) {
        w=world;p=player;
        sx=p.posX;sy=p.posY;sz=p.posZ;yaw=p.rotationYaw;pitch=p.rotationPitch;
        x=(int)Math.floor(sx)-2;z=(int)Math.floor(sz)+3;
        oldSlot=p.inventory.currentItem;
        old=p.getHeldItem();
        armor=p.inventory.armorInventory.clone();
    }
    private static Block compressedChest() {
        for (Object entry:Block.blockRegistry) {
            Block b=(Block)entry;
            if (b.getClass().getName().equals("wanion.avaritiaddons.block.chest.compressed.BlockCompressedChest")) return b;
        }
        throw new AssertionError("Missing Avaritiaddons compressed chest");
    }
    private ICropStickTile plant(int px,int pz,int index) {
        SoilBlock soil=Gear.SOIL[index];
        w.setBlock(px,y,pz,soil,7,3);
        test(CropsNHSoilTypes.farmland.isRegistered(soil,0) && CropsNHSoilTypes.farmland.isRegistered(soil,7),
            "CropsNH T"+(index+1)+" registers dry and wet farmland");
        ItemStack sticks=CropsNHItemList.cropSticks.get(1L);
        boolean placed=sticks.tryPlaceItemIntoWorld(p,w,px,y,pz,1,0.5F,1F,0.5F);
        TileEntity t=w.getTileEntity(px,y+1,pz);
        test(placed && t instanceof ICropStickTile,"CropsNH T"+(index+1)+" real crop stick placement");
        ICropStickTile stick=(ICropStickTile)t;
        stick.tryPlantSeed(new ItemStack(Items.wheat_seeds));
        test(stick.hasCrop() && !stick.isCrossCrop() && !stick.hasWeed(),"CropsNH T"+(index+1)+" wheat planted");
        return stick;
    }

    private void plants() {
        for (int i=0;i<4;i++) {
            int a=x+i,b=z+1;
            ICropStickTile stick=plant(a,b,i);
            ISeedData seed=stick.getSeed();
            int max=seed.getCrop().getGrowthDuration();
            int before=stick.getGrowthProgress();
            stick.addWater(100,100,101,false);
            stick.addFertilizer(100,100,101,false);
            Gear.SOIL[i].updateTick(w,a,y,b,w.rand);
            test(stick.getGrowthProgress()>before,"CropsNH T"+(i+1)+" hydrated bonus growth "+before+" to "+stick.getGrowthProgress());
            stick.setGrowthProgress(max);
            test(stick.canHarvest(),"CropsNH T"+(i+1)+" mature harvestable wheat");
            TileEntity soil=w.getTileEntity(a,y,b);
            test(!(soil instanceof IInventory),"CropsNH T"+(i+1)+" soil exposes no inventory");
            if(i==0){
                Gear.SOIL[0].updateTick(w,a,y,b,w.rand);
                test(stick.isMature(),"CropsNH LV waits for manual harvest");
                continue;
            }
            int delay=1<<(3-i);
            int drops=countWorld(w,a,y+1,b,Items.wheat);
            for (int tick=0;tick<delay;tick++) soil.updateEntity();
            test(!stick.isMature() && stick.getSeed()==seed && w.getTileEntity(a,y+1,b)==stick,
                "CropsNH T"+(i+1)+" harvest in "+delay+"t or less with original seed and stick");
            // Natural crop drops may roll zero. Verify a series without changing the seed or drop rate.
            for(int j=0;j<12 && countWorld(w,a,y+1,b,Items.wheat)==drops;j++){
                stick.setGrowthProgress(max);
                for(int tick=0;tick<delay;tick++)soil.updateEntity();
            }
            test(countWorld(w,a,y+1,b,Items.wheat)>drops && harvestCentered(w,a,y+1,b),
                "CropsNH T"+(i+1)+" world harvest output centered above the soil");
            stick.setGrowthProgress(max*2/3);
        }
        int px=x+4,pz=z+1;
        w.setBlock(px,y,pz,Gear.SOIL[3],7,3);
        p.setSneaking(true);
        try {
            CropsNHItemList.cropSticks.get(2L).tryPlaceItemIntoWorld(p,w,px,y,pz,1,0.5F,1,0.5F);
        } finally {p.setSneaking(false);}
        ICropStickTile cross=(ICropStickTile)w.getTileEntity(px,y+1,pz);
        Gear.SOIL[3].updateTick(w,px,y,pz,w.rand);
        w.getTileEntity(px,y,pz).updateEntity();
        test(cross!=null && cross.isCrossCrop() && !cross.hasCrop(),"CropsNH breeding sticks untouched");
    }

    private void boxes() {
        Settings s=new Settings(COLLECTOR);
        NBTTagCompound legacy=s.save(true);
        legacy.removeTag("size");
        legacy.setIntArray("radius",new int[]{0,3,5});
        s.load(COLLECTOR,legacy,true);
        test(Arrays.equals(s.size,new int[]{1,7,11}),"legacy profile keeps 1x7x11 bounds");
        boolean ok=true;
        for (int i=1;i<=11;i++)for(int j=1;j<=11;j++)for(int k=1;k<=11;k++){
            s.size=new int[]{i,j,k};s.offset=new int[]{-2,4,1};
            AxisAlignedBB b=s.bounds(0,0,0,ForgeDirection.UP);
            boolean[] seen=new boolean[s.volume()];
            for(int n=0;n<s.volume();n++){
                int a=s.position(n,0),v=1+s.position(n,1),c=s.position(n,2);
                if(a<b.minX || v<b.minY || c<b.minZ || a>=b.maxX || v>=b.maxY || c>=b.maxZ){ok=false;break;}
                int index=(int)(a-b.minX+i*(v-b.minY+j*(c-b.minZ)));
                if(seen[index]) ok=false;
                seen[index]=true;
            }
            ok &= seen.length==i*j*k;
        }
        test(ok,"1331 machine sizes cover each cell once with signed offsets");
        MachineTile from=machine(w,SWAPPER_2,x-2,y,z,1),to=machine(w,SWAPPER_2,x-5,y,z,1);
        from.owner=to.owner=p.getUniqueID();
        from.link(to);
        from.settings.size=new int[]{2,1,2};
        to.settings.size=new int[]{2,1,2};
        from.rf=200;
        for(int a=-2;a<=0;a++) for(int b=0;b<2;b++) w.setBlock(x+a,y+1,z+b,Blocks.wool,a+3+b*3,3);
        boolean moved=MachineActions.run(from);
        for(int a=-2;a<0;a++)for(int b=0;b<2;b++)moved &= w.isAirBlock(x+a,y+1,z+b) &&
            w.getBlock(x+a-3,y+1,z+b)==Blocks.wool && w.getBlockMetadata(x+a-3,y+1,z+b)==a+3+b*3;
        test(moved && w.getBlock(x,y+1,z)==Blocks.wool,"2x1x2 swap exactly four cells, leave border intact");
        from.unlink();
        for(int a=-5;a<=0;a++)for(int b=0;b<2;b++)w.setBlockToAir(x+a,y+1,z+b);
        w.setBlockToAir(x-2,y,z);w.setBlockToAir(x-5,y,z);
    }

    private void placeCollector(int side) {
        ForgeDirection d=ForgeDirection.getOrientation(side);
        ItemStack device=new ItemStack(COLLECTOR.block);
        p.inventory.setInventorySlotContents(oldSlot,device);
        p.setSneaking(true);
        boolean placed;
        try {
            placed=device.tryPlaceItemIntoWorld(p,w,x,y,z,side,0.5F,1,0.5F);
        } finally {p.setSneaking(false);}
        collector=MachineBlock.at(w,x+d.offsetX,y+d.offsetY,z+d.offsetZ);
        test(placed && collector!=null && collector.front()==d,
            "sneak-place on compressed chest "+d+" face, attached to clicked container");
    }
    private void collector() {
        w.setBlock(x,y,z,compressedChest(),0,3);
        IInventory inv=(IInventory)w.getTileEntity(x,y,z);
        placeCollector(4);
        InventoryTile.drop(w,x-1.5,y+0.5,z+0.5,new ItemStack(Items.wheat,2));
        test(MachineActions.run(collector) && wheat(inv)==2,"side-mounted collector inserts into compressed chest");
        w.setBlockToAir(x-1,y,z);
        placeCollector(1);
        p.inventory.setInventorySlotContents(oldSlot,null);
        test(COLLECTOR.block.getLightOpacity()==0 && !COLLECTOR.block.isOpaqueCube(),"collector model transmits skylight");
        MachineContainer menu=new MachineContainer(p,collector);
        p.inventory.setItemStack(new ItemStack(Items.wheat));
        menu.slotClick(menu.inputs,0,0,p);
        p.inventory.setItemStack(null);
        test(collector.settings.accepts(new ItemStack(Items.wheat)) && !collector.settings.accepts(new ItemStack(Items.wheat_seeds)),
            "wheat ghost slot whitelists wheat only");
        InventoryTile.drop(w,x+1.5,y+1.2,z+0.5,new ItemStack(Items.wheat,9));
        InventoryTile.drop(w,x+2.5,y+1.2,z+0.5,new ItemStack(Items.wheat,4));
        InventoryTile.drop(w,x+1.5,y+1.2,z+0.5,new ItemStack(Items.wheat_seeds,3));
        collector.updateEntity();
        test(wheat(inv)==15 && countWorld(w,x+1,y+1,z,Items.wheat_seeds)==3,
            "collector inserts both wheat stacks from 7x7x7, retains excluded seeds");
        NBTTagCompound tag=new NBTTagCompound();
        collector.writeToNBT(tag);tag.removeTag("attachedByFace");
        w.setBlockMetadataWithNotify(x,y+1,z,3,3);
        collector.readFromNBT(tag);
        collector.updateEntity();
        test(collector.front()==ForgeDirection.UP && collector.settings.hasFilter(),
            "legacy collector fixes yaw above chest without losing whitelist");
        collector.settings.interval=5;
        collector.reconfigure();
    }

    private volatile int pressed;
    private volatile boolean seenField,keyPressed;
    private int keyTime;
    private int startTick;
    private static final class MovingClient extends net.minecraft.client.entity.EntityOtherPlayerMP {
        MovingClient(Minecraft mc) {super(mc.theWorld,mc.thePlayer.getGameProfile());}
        void wet(boolean flag){inWater=flag;}
    }
    private static void movement(Minecraft mc) {
        MovingClient player=new MovingClient(mc);
        dev.jdtgtnh.gear.ArmorEffects effects=new dev.jdtgtnh.gear.ArmorEffects();
        cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent event=new cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent(
            cpw.mods.fml.common.gameevent.TickEvent.Phase.END,player);
        ItemStack legs=full("eclipsealloy_leggings");
        player.inventory.armorInventory[1]=legs;
        player.moveForward=1;player.onGround=true;
        for (Ability a:new Ability[]{Ability.WALKSPEED,Ability.RUNSPEED,Ability.SWIMSPEED}){
            player.wet(a==Ability.SWIMSPEED);
            player.setSprinting(a==Ability.RUNSPEED);
            player.motionX=player.motionZ=0;
            effects.tick(event);
            double speed=Math.hypot(player.motionX,player.motionZ);
            Abilities.toggle(legs,a,false);
            player.motionX=player.motionZ=0;
            effects.tick(event);
            test(speed>0.09 && player.motionX==0 && player.motionZ==0,"client movement "+a+" changes velocity, disabled stops boost");
            Abilities.toggle(legs,a,false);
        }
        player.wet(false);player.onGround=false;player.motionY=-0.8;
        player.fallDistance=14;player.inventory.armorInventory[2]=full("eclipsealloy_chestplate");
        effects.tick(event);
        test(player.motionY>=-0.13 && player.fallDistance==0,"client Elytra slows descent and clears fall distance");
    }
    private void click(Minecraft mc,int id,int button) throws Exception {
        GuiScreen gui=mc.currentScreen;
        List<GuiButton> controls=ReflectionHelper.getPrivateValue(GuiScreen.class,gui,"buttonList","field_146292_n");
        for(GuiButton b:controls) if(b instanceof JdtButton && b.id==id) {
            Method mouse=ReflectionHelper.findMethod(GuiScreen.class,gui,new String[]{"mouseClicked","func_73864_a"},int.class,int.class,int.class);
            mouse.invoke(gui,b.xPosition+4,b.yPosition+4,button);
            return;
        }
        throw new AssertionError("Missing GUI button "+id);
    }
    boolean fieldReady(Minecraft mc) {
        return mc.theWorld != null && mc.theWorld.getBlock(x,y+1,z)==COLLECTOR.block &&
            mc.theWorld.getBlock(x+1,y,z)==Gear.SOIL[0] && mc.theWorld.getBlockLightValue(x,y+1,z)>0;
    }
    void client(WorldProbe probe,Minecraft mc,int phase,int tick) throws Exception {
        if(phase==40 && tick>=36) seenField=true;
        if(phase==43 && !keyPressed && mc.currentScreen==null && tick>=4) {
            movement(mc);
            dev.jdtgtnh.client.GearKeys keys=new dev.jdtgtnh.client.GearKeys();
            ReflectionHelper.setPrivateValue(net.minecraft.client.settings.KeyBinding.class,
                dev.jdtgtnh.client.GearKeys.ARMOR,1,"pressTime","field_151474_i");
            keys.key(null);
            keyPressed=true;
        }
        if(phase==41) {
            if (tick==1) {initialSounds=probe.buttonSounds;click(mc,2,0);}
            if (tick==7) {afterPlus=probe.buttonSounds;click(mc,2,1);}
            if (tick==14) {
                if(Boolean.getBoolean("jdt.testSounds"))test(afterPlus==initialSounds+1 && probe.buttonSounds==afterPlus+1,
                    "both interval clicks produced GUI sound sources "+initialSounds+"/"+afterPlus+"/"+probe.buttonSounds);
                click(mc,15,0);
            }
            if (tick==21) click(mc,11,0);
            if (tick==36) pressed=1;
        }
        if(phase==42) {
            EquipmentContainer menu=(EquipmentContainer)mc.thePlayer.openContainer;
            int n=Abilities.choices(menu.current()).indexOf(Ability.NOAI);
            if (n<0) throw new AssertionError("No NOAI icon in helmet settings");
            if (tick==2)click(mc,n,0);
            if (tick==9)click(mc,n,1);
            if (tick==22)click(mc,48+n,0);
            if (tick==36)pressed=2;
        }
    }

    boolean tick(WorldProbe probe) throws Exception {
        if (++age==1) {
            p.closeScreen();
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            w.getWorldInfo().setRaining(false);
            w.setWorldTime(1000);
            for (int i=-6;i<=7;i++)for(int k=-7;k<=7;k++)w.setBlock(x+i,y-1,z+k,Blocks.quartz_block,0,2);
            w.setBlock(x+2,y,z-4,Blocks.quartz_block);
            w.setBlock(x+2,y+1,z-4,Blocks.quartz_block);
            p.playerNetServerHandler.setPlayerLocation(x+2.5,y+2,z-3.4,0F,29F);
            boxes();
            collector();
            for(int i=1;i<=4;i++){
                w.setBlock(x+i,y,z,Gear.SOIL[i-1],7,3);
                w.setBlock(x+i,y+1,z,Blocks.wheat,i==1?7:4+i%3,3);
            }
            w.setBlock(x+1,y,z+2,Blocks.quartz_block,0,3);
            w.setBlock(x+3,y,z+2,Blocks.quartz_block,0,3);
            w.setBlock(x+2,y,z+3,Blocks.quartz_block,0,3);
            w.setBlock(x+2,y,z+2,Blocks.water,0,3);
            plants();
            // A mature vanilla plant should be harvested and delivered without manual ticking.
            w.setBlock(x+2,y+1,z,Blocks.wheat,7,3);
            p.inventoryContainer.detectAndSendChanges();
        }
        if (age==12) {
            test(w.getBlockMetadata(x+2,y+1,z)<7 && wheat((IInventory)w.getTileEntity(x,y,z))>=16,
                "mature wheat to Avaritiaddons chest in 12 game ticks or less");
            test(w.getBlock(x,y+1,z)==COLLECTOR.block && w.getBlockLightValue(x,y+1,z)>0,"world collector has nonzero lighting");
        }
        // Wait for the renderer to mesh the elevated platform after the initial teleport.
        if (age==55) probe.phase=40;
        if (age==74 && !seenField && ++extraWait<220) {age--;return false;}
        if (age==75) {
            test(seenField,"client rendered field for 36 frames");
            probe.phase=0;
            w.setBlockToAir(x+2,y+1,z-4);
            w.setBlockToAir(x+2,y,z-4);
            p.playerNetServerHandler.setPlayerLocation(x+1.5,y,z-3.5,0F,0F);
            collector.settings.size=new int[]{1,1,1};
            collector.settings.offset=new int[]{1,0,0};
            collector.reconfigure();
        }
        if (age==83) {
            p.openGui(JustDireThings.instance,0,w,x,y+1,z);
            probe.phase=41;
        }
        if (age>83 && startTick==0 && (pressed>=1 || age>235)) {
            test(pressed==1 && collector.settings.interval==5,"right click reverses left interval adjustment");
            test(Arrays.equals(collector.settings.size,new int[]{2,1,2}) && collector.settings.volume()==4,
                "GUI changes 1x1x1 through 1x1x2 to 2x1x2");
            probe.phase=0;
            p.closeScreen();
            startTick=age;
            gear=new GearProbe(w,p);
            gear.passives();
            helmet=gear.prepare();
            p.inventoryContainer.detectAndSendChanges();
        }
        if (startTick>0 && age==startTick+8) {
            p.openGui(JustDireThings.instance,1,w,39,0,0);
            probe.phase=42;
        }
        if (startTick>0 && startTick<1000 && (pressed>=2 || age>startTick+155)) {
            test(pressed==2 && Abilities.bound(helmet)==Ability.NOAI && Abilities.active(helmet,Ability.NOAI),
                "helmet icon selects and binds NOAI without disabling it");
            p.closeScreen();probe.phase=0;
            gear.applied();
            startTick=1000+age;
        }
        if (startTick>1000 && age==startTick-1000+26) {
            gear.verify();
            gear.rearm();
            keyTime=age;
            probe.phase=43;
        }
        if (upgrades==null && keyTime>0 && (gear.usedKey() || age>=keyTime+100)) {
            probe.phase=0;
            gear.afterKey();
            upgrades=new UpgradeProbe(w,p);
            upgrades.run();
        }
        if (upgrades!=null && live==null && upgrades.mineNext()) {
            if (!Boolean.getBoolean("jdt.extraEquipment") || !Boolean.getBoolean("jdt.fieldOnly")) return true;
            live=new LiveUpgradeProbe(w,p,x,y,z);
        }
        if (live!=null && live.tick()) return true;
        if(age>560) throw new AssertionError("farm and equipment GUI timeout");
        return false;
    }
    private int extraWait;
    void restore(WorldProbe probe) {
        probe.phase=0;
        p.closeScreen();
        p.setSneaking(false);
        if(gear!=null)gear.restore();
        if(live!=null)live.restore();
        p.inventory.currentItem=oldSlot;
        p.inventory.setInventorySlotContents(oldSlot,old);
        p.inventory.setItemStack(null);
        System.arraycopy(armor,0,p.inventory.armorInventory,0,4);
        p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
        p.playerNetServerHandler.setPlayerLocation(sx,sy,sz,yaw,pitch);
        p.inventoryContainer.detectAndSendChanges();
        for (int i=-6;i<=7;i++)for(int k=-7;k<=7;k++)for(int h=3;h>=-1;h--)w.setBlockToAir(x+i,y+h,z+k);
        for(Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x-9,y-6,z-9,x+10,y+6,z+10)))
            ((EntityItem)o).setDead();
    }
}
