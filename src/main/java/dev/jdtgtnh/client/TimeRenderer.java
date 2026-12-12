package dev.jdtgtnh.client;

import java.util.Locale;
import dev.jdtgtnh.time.TimeWand;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Original TimeWandEntityRender six-face labels and tick/time bars. */
public final class TimeRenderer extends Render {
    @Override public void doRender(Entity e,double x,double y,double z,float yaw,float partial) {
        TimeWand.Acceleration field=(TimeWand.Acceleration)e;
        String mult="x"+field.rate();
        String time=String.format(Locale.ROOT,"%.2fs",field.remaining()/20F);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x,y,z);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            for(int side=0;side<6;side++){
                GL11.glPushMatrix();
                if (side<4)GL11.glRotatef(90*side,0,1,0);
                else GL11.glRotatef(side==4?90:-90,1,0,0);
                GL11.glTranslated(0,0,0.505);
                bar(-0.2F,Integer.numberOfTrailingZeros(field.rate())/8F,0,1);
                bar(0.1F,field.remaining()/(float)field.duration(),1,0);
                GL11.glTranslated(0,0,0.006);
                GL11.glScalef(0.01F,-0.01F,0.01F);
                FontRenderer font=Minecraft.getMinecraft().fontRendererObj;
                font.drawString(mult,-13,11,0xFFFFFF);
                font.drawString(time,-13,-19,0xFFFFFF);
                GL11.glPopMatrix();
            }
        } finally {GL11.glPopMatrix();GL11.glPopAttrib();}
    }
    private static void bar(float y,float fraction,float r,float g) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(r,g,0,0.5F);
        float x=-0.4F+0.8F*fraction;
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-0.4F,y);GL11.glVertex2f(x,y);GL11.glVertex2f(x,y+0.1F);GL11.glVertex2f(-0.4F,y+0.1F);
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1,1,1,1);
    }
    @Override protected ResourceLocation getEntityTexture(Entity entity){return null;}
}
