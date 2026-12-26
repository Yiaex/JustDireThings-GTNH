package dev.jdtprobe;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.gear.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import static dev.jdtgtnh.machine.MachineKind.*;
import static dev.jdtprobe.WorldProbe.*;

final class P2Visual {
    static int x,y=141,z,tick;
    static volatile int stage;
    static MachineTile holder,tx,xp,load;
    static boolean server(WorldProbe probe,WorldServer w,EntityPlayerMP p) throws Exception {
        if (!dev.jdtgtnh.Balance.synced() && p.ticksExisted<360) return false;
        if (++tick==1) {
            P2Probe.run(w,p);
            x=(int)p.posX;z=(int)p.posZ;
            for(int i=-6;i<=6;i++) for(int j=-6;j<=6;j++) w.setBlock(x+i,y-1,z+j,Blocks.stone);
            p.playerNetServerHandler.setPlayerLocation(x+0.5,y,z+5.5,180,7);
            w.setBlock(x+2,y+1,z-1,Blocks.stone);
            w.setBlock(x+2,y,z-1,Blocks.stone);
            holder=machine(w,HOLDER,x,y,z,3);holder.owner=p.getUniqueID();
            holder.settings.displayPlayer=true;holder.settings.displaySlot=2;
            ItemStack sword=new ItemStack(Items.diamond_sword);
            sword.setStackDisplayName("JDTSECRET");
            holder.setInventorySlotContents(2,sword);
            holder.setInventorySlotContents(39,new ItemStack(Items.diamond_helmet));
            holder.setInventorySlotContents(0,new ItemStack(Items.apple,32));
            holder.sync();
            tx=machine(w,TRANSMITTER,x-2,y,z,5);tx.settings.size=new int[]{3,1,1};tx.rf=800000;tx.sync();
            load=machine(w,PLACER_2,x-3,y,z,5);
            xp=machine(w,XP,x+2,y,z,1);xp.settings.size=new int[]{1,1,1};xp.settings.interval=1;xp.sync();
            MachineTile field=machine(w,PARADOX,x+4,y,z-3,3);
            field.instability=400;field.owner=p.getUniqueID();field.sync();
            stage=1;
        }
        if (tick%10==0 && tick<110) w.spawnEntityInWorld(new net.minecraft.entity.item.EntityXPOrb(w,x+2.5,y+0.3,z+0.5,3));
        if (tick==80) {
            test(!w.getEntitiesWithinAABB(ParadoxField.class,p.boundingBox.expand(12,12,12)).isEmpty(),"P2-21 active field server");
            test(stage>=2 && holder.getStackInSlot(0).stackSize==32,"P2-24 visible equipment only");
            test(load.rf>0 && xp.tank.getFluidAmount()>0,"P2-24 XP and energy work with particles");
            p.openGui(JustDireThings.instance,0,w,x,y,z);
            probe.phase=54;
        }
        if (tick==125) {
            MachineContainer menu=(MachineContainer)p.openContainer;
            test(menu.enchantItem(p,120) && holder.settings.displaySlot==0 && !menu.enchantItem(p,129),"P2-24 selected hotbar slot range");
            probe.phase=0;p.closeScreen();
            tx.settings.particles=xp.settings.particles=false;tx.sync();xp.sync();stage=3;
        }
        if (tick==170) {
            test(stage==4,"P2-24 slot and particle toggle synced");
            holder.settings.displayPlayer=false;holder.sync();stage=5;
        }
        if (tick==180) {
            ItemStack legs=full("eclipsealloy_leggings");p.inventory.armorInventory[1]=legs;
            w.setBlock(x+3,y,z+2,Blocks.stone);w.setBlock(x+3,y+1,z+2,Blocks.stone);
            p.playerNetServerHandler.setPlayerLocation(x+3.42,y,z+1.68,0,0);
        }
        if (tick==195) {
            p.onGround=true;
            p.setSneaking(true);
            int old=p.ticksExisted;p.ticksExisted-=old%10;
            new ArmorEffects().tick(new cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent(cpw.mods.fml.common.gameevent.TickEvent.Phase.END,p));
            p.ticksExisted=old;p.setSneaking(false);
        }
        if (tick<205) return false;
        test(Math.abs(p.posX-x-3.42)<0.02 && Math.abs(p.posZ-z-3.5)<0.02 && !p.noClip,"P2-25 thin wall retains lateral position");
        test(stage==6,"P2-24 hidden model clears appearance");
        return true;
    }
    static void motion(Minecraft mc) {
        net.minecraft.client.entity.EntityOtherPlayerMP player=new net.minecraft.client.entity.EntityOtherPlayerMP(
            mc.theWorld,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),""));
        player.setPosition(x+0.5,y+4,z+2.5);
        player.inventory.armorInventory[2]=full("eclipsealloy_chestplate");
        player.noClip=false;player.onGround=false;player.moveForward=1;player.motionY=-0.8;
        player.rotationPitch=player.prevRotationPitch=0;
        player.rotationYaw=player.prevRotationYaw=0;
        ArmorEffects armor=new ArmorEffects();
        cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent e=new cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent(
            cpw.mods.fml.common.gameevent.TickEvent.Phase.END,player);
        armor.tick(e);
        double level=player.motionY;
        out.println("P2 glide "+level+" z "+player.motionZ+" noclip "+player.noClip);
        test(level> -0.2 && player.motionZ>0 && !player.noClip && !player.capabilities.allowFlying,"P2-25 level glide without flight");
        player.motionY=-0.8;player.rotationPitch=player.prevRotationPitch=60;
        armor.tick(e);
        test(player.motionY<level && player.motionY> -0.62,"P2-25 dive follows pitch");
        player.rotationPitch=player.prevRotationPitch=0;
        player.setPosition(x+2.5,y+0.1,z-1.31);
        player.motionY=-0.6;player.motionZ=0.6;
        armor.tick(e);
        out.println("P2 collision "+player.motionZ);
        test(player.motionZ<0.05 && !player.noClip,"P2-25 stop at wall");
        player.onGround=true;player.motionY=-0.8;armor.tick(e);
        test(player.motionY== -0.8,"P2-25 no glide after landing");
        player.onGround=false;player.inventory.armorInventory[2]=null;armor.tick(e);
        test(player.motionY== -0.8 && !player.capabilities.isFlying && !player.noClip,"P2-25 unequip clears movement");
        net.minecraft.entity.player.EntityPlayer real=mc.thePlayer;
        ItemStack prior=real.getHeldItem();
        int selected=real.inventory.currentItem;
        try {
            for (Ability ability:new Ability[]{Ability.OREXRAY,Ability.ORESCANNER,Ability.GLOWING,Ability.MOBSCANNER}) {
                boolean ores=ability==Ability.OREXRAY || ability==Ability.ORESCANNER;
                ItemStack tool=full((ability==Ability.OREXRAY || ability==Ability.GLOWING?"eclipsealloy":"celestigem")+(ores?"_paxel":"_sword"));
                real.inventory.setInventorySlotContents(selected,tool);
                NBTTagCompound tag=Abilities.tag(tool);
                tag.setString("JdtScan",ability.key);tag.setLong("JdtScanUntil",mc.theWorld.getTotalWorldTime()+100);tag.setInteger("JdtScanDimension",real.dimension);
                dev.jdtgtnh.client.Highlights view=new dev.jdtgtnh.client.Highlights();
                cpw.mods.fml.common.gameevent.TickEvent.ClientTickEvent evt=new cpw.mods.fml.common.gameevent.TickEvent.ClientTickEvent(
                    cpw.mods.fml.common.gameevent.TickEvent.Phase.END);
                view.tick(evt);
                Ability shown=cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(dev.jdtgtnh.client.Highlights.class,view,"mode");
                real.inventory.setInventorySlotContents(selected,null);view.tick(evt);
                java.util.List<?> boxes=cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(dev.jdtgtnh.client.Highlights.class,view,"marked");
                test(shown==ability && boxes.isEmpty() && Scans.current(real,null)==null,"P2-25 clear "+ability);
            }
        } finally {real.inventory.setInventorySlotContents(selected,prior);}
    }
    static void client(WorldProbe probe,Minecraft mc) {
        if (stage==0 || mc.thePlayer.posY<135 || mc.currentScreen!=null) return;
        MachineTile m=MachineBlock.at(mc.theWorld,x,y,z);
        if (m==null) return;
        if (stage==1 && m.appearance[0]!=null && m.appearance[4]!=null) {
            test(m.appearance[0].getItem()==Items.diamond_sword && !m.appearance[0].hasTagCompound()
                && m.appearance[4].getItem()==Items.diamond_helmet && m.getStackInSlot(0)==null,"P2-24 untagged sword and helmet");
            out.println("P2 render fps cap="+mc.gameSettings.limitFramerate+" particles="+mc.gameSettings.particleSetting+" packs="+mc.gameSettings.resourcePacks);
            probe.phase=53;stage=2;
            try {motion(mc);}catch(Throwable t) {t.printStackTrace(out);failed++;}
        }
        if (stage==3 && m.appearance[0]!=null && m.appearance[0].getItem()==Items.apple) {
            MachineTile t=MachineBlock.at(mc.theWorld,x-2,y,z),e=MachineBlock.at(mc.theWorld,x+2,y,z);
            if (t!=null && e!=null && !t.settings.particles && !e.settings.particles && m.appearance[0].stackSize==1) {
                test(!mc.theWorld.getEntitiesWithinAABB(ParadoxField.class,mc.thePlayer.boundingBox.expand(12,12,12)).isEmpty(),"P2-21 active field client");
                probe.phase=55;stage=4;
            }
        }
        if (stage==5 && !m.settings.displayPlayer && m.appearance[0]==null) {
            probe.phase=56;stage=6;
        }
    }
}
