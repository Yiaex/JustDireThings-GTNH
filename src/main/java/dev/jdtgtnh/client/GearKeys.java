package dev.jdtgtnh.client;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import dev.jdtgtnh.gear.Controls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

public final class GearKeys {
    public static final KeyBinding SETTINGS=new KeyBinding("jdt.key.settings",Keyboard.KEY_K,"itemGroup.justdirethings");
    public static final KeyBinding USE=new KeyBinding("jdt.key.use",Keyboard.KEY_M,"itemGroup.justdirethings");
    public static final KeyBinding ARMOR=new KeyBinding("jdt.key.armor",Keyboard.KEY_N,"itemGroup.justdirethings");
    public static void register() {
        ClientRegistry.registerKeyBinding(SETTINGS);
        ClientRegistry.registerKeyBinding(USE);
        ClientRegistry.registerKeyBinding(ARMOR);
        FMLCommonHandler.instance().bus().register(new GearKeys());
    }
    @SubscribeEvent public void key(InputEvent.KeyInputEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.thePlayer==null || mc.currentScreen!=null) return;
        if (SETTINGS.isPressed()) Controls.NET.sendToServer(new Controls.Key(GuiScreen.isShiftKeyDown()?3:0));
        else if (USE.isPressed()) Controls.NET.sendToServer(new Controls.Key(1));
        else if (ARMOR.isPressed()) Controls.NET.sendToServer(new Controls.Key(2));
    }
}
