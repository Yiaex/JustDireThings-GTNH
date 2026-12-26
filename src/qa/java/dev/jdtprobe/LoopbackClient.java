package dev.jdtprobe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import cpw.mods.fml.client.FMLClientHandler;
import net.minecraft.client.multiplayer.GuiConnecting;
import java.io.File;

@Mod(modid="jdtloopback",name="JDT localhost QA",version="1",acceptableRemoteVersions="*")
public final class LoopbackClient {
    private int wait=60;
    private boolean synced;
    @Mod.EventHandler public void ready(FMLLoadCompleteEvent e) {
        if (Boolean.getBoolean("jdt.loopback") && new File("jdt-qa-sandbox").isFile())
            FMLCommonHandler.instance().bus().register(this);
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.theWorld==null) synced=false;
        else if (!synced && dev.jdtgtnh.Balance.synced()) {
            synced=true;
            net.minecraft.item.ItemStack wand=new net.minecraft.item.ItemStack(dev.jdtgtnh.Content.find("polymorphic_wand_v2"));
            ((dev.jdtgtnh.energy.Chargeable)wand.getItem()).receiveEnergy(wand,1000,false);
            boolean ready=dev.jdtgtnh.gear.Abilities.use(wand,mc.thePlayer,dev.jdtgtnh.gear.Ability.POLYMORPH_TARGET,true);
            System.out.println("JDT P2-22 local="+dev.jdtgtnh.Balance.RATE.get()+" server="+dev.jdtgtnh.Balance.RATE.hint()
                +" localRF="+dev.jdtgtnh.Balance.TARGET_RF.get()+" serverRF="+dev.jdtgtnh.Balance.TARGET_RF.hint()
                +" ready1000="+ready);
        }
        if (mc.currentScreen instanceof net.minecraft.client.gui.GuiGameOver && mc.thePlayer!=null && mc.thePlayer.getHealth()<=0
                && mc.thePlayer.deathTime>=20) {
            mc.thePlayer.respawnPlayer();mc.displayGuiScreen(null);return;
        }
        if (mc.theWorld!=null || mc.currentScreen instanceof GuiConnecting) { wait=100; return; }
        if (--wait>0) return;
        if (new File("../finished").isFile()) { mc.shutdown(); return; }
        if (new File("../ready").isFile()) {
            FMLClientHandler.instance().connectToServerAtStartup("127.0.0.1",25847);
            wait=1000;
        }
    }
}
