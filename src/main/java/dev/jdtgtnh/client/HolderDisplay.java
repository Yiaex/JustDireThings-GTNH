package dev.jdtgtnh.client;

import com.mojang.authlib.GameProfile;
import dev.jdtgtnh.machine.MachineTile;
import java.util.UUID;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Use the same profile for both the model and its texture, including Simple Skin Backport. */
final class HolderDisplay {
    static final class Mannequin extends EntityOtherPlayerMP {
        Mannequin(MachineTile tile,GameProfile profile) {super(tile.getWorld(),profile);}
    }
    private static final GameProfile DEFAULT=new GameProfile(new UUID(0,7),"");
    private static java.lang.ref.WeakReference<EntityOtherPlayerMP> last=new java.lang.ref.WeakReference<>(null);
    static void draw(MachineTile tile,double x,double y,double z,float partial) {
        if (x*x+y*y+z*z>1024) return;
        Entity owner=tile.getWorld().getEntityByID(tile.skinEntity);
        GameProfile profile=owner instanceof AbstractClientPlayer?((AbstractClientPlayer)owner).getGameProfile():DEFAULT;
        EntityOtherPlayerMP model=last.get();
        if (model==null || model.worldObj!=tile.getWorld() || !profile.equals(model.getGameProfile())) {
            model=new Mannequin(tile,profile);
            last=new java.lang.ref.WeakReference<>(model);
        }
        model.setPosition(tile.xCoord+0.5,tile.yCoord+1,tile.zCoord+0.5);
        for (int i=0;i<5;i++) model.setCurrentItemOrArmor(i,tile.appearance[i]);
        // Simple Skin Backport configures the registered renderer for 64x64 skins at startup.
        net.minecraft.client.renderer.entity.Render renderer=RenderManager.instance.getEntityRenderObject(model);
        if (renderer==null) return;
        float oldX=OpenGlHelper.lastBrightnessX,oldY=OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,240F,240F);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER,0.1F);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1,1,1,1);
            GL11.glTranslated(x+0.5,y+1,z+0.5);
            GL11.glScaled(0.75,0.75,0.75);
            renderer.doRender(model,0,0,0,0,partial);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,oldX,oldY);
        }
    }
}
