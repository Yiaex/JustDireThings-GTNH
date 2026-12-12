package dev.jdtgtnh.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** JDT assets are unchanged. Backport the nine-slice specification in sprites/background.png.mcmeta. */
public final class JdtTextures extends Gui {
    private static final Map<String,ResourceLocation> CACHE=new HashMap<>();
    private JdtTextures(){}
    public static void bind(String name) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(CACHE.computeIfAbsent(name,
            id->new ResourceLocation("justdirethings","textures/gui/"+id+".png")));
        GL11.glColor4f(1,1,1,1);
    }
    public static void panel(int x,int y,int width,int height) {
        bind("sprites/background");
        int[] u={0,8,228,236},v={0,8,26,34};
        int[] a={x,x+8,x+width-8,x+width},b={y,y+8,y+height-8,y+height};
        for(int j=0;j<3;j++)for(int i=0;i<3;i++)
            drawScaledCustomSizeModalRect(a[i],b[j],u[i],v[j],u[i+1]-u[i],v[j+1]-v[j],
                a[i+1]-a[i],b[j+1]-b[j],236,34);
    }
    public static void slot(int x,int y,int offset) {
        bind("justslot");
        drawModalRectWithCustomSizedTexture(x-1,y-1,offset,0,18,18,256,256);
    }
    public static void bar(String texture,int x,int y,int amount,int maximum) {
        bind(texture);
        drawModalRectWithCustomSizedTexture(x,y,0,0,18,72,36,72);
        int fill=maximum==0?0:(int)Math.min(70,70L*amount/maximum);
        if (fill>0) drawModalRectWithCustomSizedTexture(x+1,y+71-fill,19,71-fill,16,fill,36,72);
    }
}
