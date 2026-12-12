// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.client;

import dev.jdtgtnh.time.TimeWand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** TimeWandEntityRender's two translucent quads and labels on each block face. */
public final class TimeRenderer extends Render {
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        TimeWand.Acceleration field = (TimeWand.Acceleration)e;
        int remaining = field.remaining();
        if (field.isDead || remaining <= 0) return;
        int rate = field.rate();
        String mult = "x" + rate;
        int fraction = (remaining % 20) * 5;
        String time = remaining / 20 + "." + (fraction < 10 ? "0" : "") + fraction + "s";
        FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
        float oldX = OpenGlHelper.lastBrightnessX, oldY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            // An entity centered in an opaque block inherits zero light there. In 1.7.10
            // disabling GL_LIGHTING does not disable the separate lightmap texture.
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            for (int side = 0; side < 6; side++) {
                GL11.glPushMatrix();
                try {
                    if (side < 4) GL11.glRotatef(90 * side, 0, 1, 0);
                    else GL11.glRotatef(side == 4 ? 90 : -90, 1, 0, 0);
                    GL11.glTranslated(0, 0, 0.503);
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    Tessellator t = Tessellator.instance;
                    t.startDrawingQuads();
                    t.setBrightness(0x00f000f0);
                    bar(t, -0.2F, Integer.numberOfTrailingZeros(rate) / 8F, 0x00ff00);
                    bar(t, 0.1F, remaining / (float)field.duration(), 0xff0000);
                    t.draw();
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    GL11.glColor4f(1F, 1F, 1F, 1F);
                    GL11.glTranslated(0, 0, 0.007);
                    GL11.glScalef(0.01F, -0.01F, 0.01F);
                    font.drawString(mult, -font.getStringWidth(mult) / 2, 11, 0xffffffff);
                    font.drawString(time, -font.getStringWidth(time) / 2, -19, 0xffffffff);
                } finally { GL11.glPopMatrix(); }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldX, oldY);
        }
    }

    private static void bar(Tessellator t, float y, float fraction, int color) {
        if (fraction <= 0) return;
        float right = -0.4F + 0.8F * Math.min(1F, fraction);
        t.setColorRGBA_I(color, 128);
        t.addVertex(-0.4F, y, 0);
        t.addVertex(right, y, 0);
        t.addVertex(right, y + 0.1F, 0);
        t.addVertex(-0.4F, y + 0.1F, 0);
    }

    @Override protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
