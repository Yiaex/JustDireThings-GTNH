package dev.jdtgtnh.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Gear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

/** Backport of AbilityCooldownOverlay. The original 9x9 icons fill from bottom to top. */
public final class Cooldowns extends Gui {
    private static final Ability[] TIMED={Ability.CAUTERIZEWOUNDS,Ability.DEATHPROTECTION,Ability.DEBUFFREMOVER,
        Ability.DECOY,Ability.EARTHQUAKE,Ability.EPICARROW,Ability.EXTINGUISH,Ability.GROUNDSTOMP,
        Ability.INVULNERABILITY,Ability.NOAI,Ability.STUPEFY};
    @SubscribeEvent public void draw(RenderGameOverlayEvent.Post event) {
        if (event.type!=RenderGameOverlayEvent.ElementType.ALL || !PortConfig.showCooldowns) return;
        Minecraft mc=Minecraft.getMinecraft();
        EntityPlayer player=mc.thePlayer;
        if (player==null || mc.gameSettings.hideGUI || mc.currentScreen!=null) return;
        int left=event.resolution.getScaledWidth()/2-PortConfig.overlayX;
        int top=event.resolution.getScaledHeight()-PortConfig.overlayY;
        int count=0;
        long now=player.worldObj.getTotalWorldTime();
        try {
            for (int i=-1;i<4;i++) {
                ItemStack s=i<0?player.getHeldItem():player.inventory.armorInventory[3-i];
                if (s==null || !s.hasTagCompound() || !Gear.isTool(s)) continue;
                for (Ability a:TIMED) {
                    if (!Abilities.installed(s,a))continue;
                    int remaining=Abilities.remaining(s,a,now);
                    int max=Abilities.cooldown(s,a);
                    if (max<=0 || remaining<=0) continue;
                    if (count==0) {
                        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_COLOR_BUFFER_BIT);
                        GL11.glEnable(GL11.GL_BLEND);
                        GL11.glDisable(GL11.GL_LIGHTING);
                        GL11.glDisable(GL11.GL_DEPTH_TEST);
                        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
                    }
                    int x=left+(count%7)*11,y=top-(count/7)*11;
                    count++;
                    long shield=s.getTagCompound().getLong("JdtInvulnerable")-now;
                    boolean active=a==Ability.INVULNERABILITY && shield>0 && shield<=200;
                    int h=active?(int)(shield*8/200)+1:9-remaining*9/max;
                    JdtTextures.bind("overlay/"+EquipmentGui.key(a));
                    float tint=active?1F:0.5F;
                    if (h>0) {
                        GL11.glColor4f(1,tint,tint,1);
                        drawModalRectWithCustomSizedTexture(x,y+18-h,0,9-h,9,h,9,9);
                    }
                    GL11.glColor4f(1,tint,tint,0.25F);
                    drawModalRectWithCustomSizedTexture(x,y+9,0,0,9,9,9,9);
                }
            }
        } finally {
            if (count>0)GL11.glPopAttrib();
        }
    }
}
