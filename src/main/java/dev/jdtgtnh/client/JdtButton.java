package dev.jdtgtnh.client;

import dev.jdtgtnh.JdtSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Native JDT toggle sprites. Plain text controls use the vanilla widgets atlas. */
public final class JdtButton extends GuiButton {
    private static final ResourceLocation CLICK = new ResourceLocation(JdtSounds.CLICK);
    public boolean highlighted;
    public String icon, tooltip;
    public int right=-1;
    private boolean lit=true;
    public JdtButton(int id,int x,int y,int width,int height,String text) { super(id,x,y,width,height,text); }
    public JdtButton icon(String image,String label,boolean on) { icon=image;tooltip=label;lit=on;return this; }
    public JdtButton reverse(int id){right=id;return this;}
    @Override public void playPressSound(SoundHandler handler) {
        if (handler.getSound(CLICK)!=null) handler.playSound(PositionedSoundRecord.createPositionedSoundRecord(CLICK,1F));
    }
    public boolean over(int x,int y){return visible && x>=xPosition && y>=yPosition && x<xPosition+width && y<yPosition+height;}
    @Override public void drawButton(Minecraft mc,int x,int y) {
        if (!visible) return;
        boolean hover=over(x,y);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (icon!=null) {
            JdtTextures.bind("buttons/"+icon);
            if (!lit || !enabled) GL11.glColor4f(0.5F,0.5F,0.5F,1);
            drawScaledCustomSizeModalRect(xPosition,yPosition,0,0,16,16,width,height,16,16);
            if (hover || highlighted) drawRect(xPosition,yPosition,xPosition+width,yPosition+height,hover?0x5fffffff:0x4000ff00);
        } else {
            mc.getTextureManager().bindTexture(buttonTextures);
            GL11.glColor4f(1,1,1,1);
            int v=46+20*getHoverState(hover);
            int half=width/2;
            int top=height/2;
            drawTexturedModalRect(xPosition,yPosition,0,v,half,top);
            drawTexturedModalRect(xPosition+half,yPosition,200-(width-half),v,width-half,top);
            drawTexturedModalRect(xPosition,yPosition+top,0,v+20-height+top,half,height-top);
            drawTexturedModalRect(xPosition+half,yPosition+top,200-(width-half),v+20-height+top,width-half,height-top);
            String text=mc.fontRendererObj.trimStringToWidth(displayString,width-2);
            drawCenteredString(mc.fontRendererObj,text,xPosition+width/2,yPosition+(height-8)/2,
                !enabled?0xa0a0a0:hover?0xffffa0:highlighted?0xaaffaa:0xe0e0e0);
        }
        GL11.glColor4f(1,1,1,1);
    }
}
