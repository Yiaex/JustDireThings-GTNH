package dev.jdtgtnh.client;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.goo.GooBlock;
import dev.jdtgtnh.goo.GooTile;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

/** Depth-only mask followed by the live goo at GL_EQUAL, as in JDT GooBlockRender_Base. */
public final class GooRenderer extends TileEntitySpecialRenderer {
    @Override public void renderTileEntityAt(TileEntity t,double x,double y,double z,float partial) {
        GooTile g=(GooTile)t;
        if (g.isInvalid() || !g.process().busy() || !(g.getBlockType() instanceof GooBlock)) return;
        IIcon skin=g.getBlockType().getIcon(g.getWorld(),g.xCoord,g.yCoord,g.zCoord,1);
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER,0.003F);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            for (int side=0;side<6;side++) {
                if (g.process().job(side)==null) continue;
                ForgeDirection d=ForgeDirection.VALID_DIRECTIONS[side];
                GL11.glPushMatrix();
                GL11.glTranslated(x+0.5+d.offsetX,y+0.5+d.offsetY,z+0.5+d.offsetZ);
                if (side==0)GL11.glRotatef(180,1,0,0);
                if (side==2 || side==3)GL11.glRotatef(d.offsetZ*90,1,0,0);
                if (side==4 || side==5)GL11.glRotatef(-d.offsetX*90,0,0,1);
                float progress=g.progress(side)*12;
                int stage=Math.min(11,(int)progress);
                float scale=1+g.tier()*0.001F;
                if(stage>0)pass(stage-1,1,scale+0.0004F,skin);
                pass(stage,progress-stage,scale,skin);
                GL11.glPopMatrix();
            }
        } finally { GL11.glPopAttrib(); }
    }
    private static void pass(int stage,float alpha,float scale,IIcon skin) {
        if (alpha<0.004F) return;
        GL11.glPushMatrix();
        GL11.glScalef(scale,scale,scale);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glColorMask(false,false,false,false);
        cube(stage,null);
        GL11.glColorMask(true,true,true,true);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glColor4f(1,1,1,alpha);
        cube(stage,skin);
        GL11.glColor4f(1,1,1,1);
        GL11.glPopMatrix();
    }
    private static void cube(int stage,IIcon skin) {
        Tessellator t=Tessellator.instance;
        t.startDrawingQuads();
        for (int face=1;face<6;face++) {
            IIcon i=skin==null?Content.pattern.getIcon(face,stage):skin;
            ForgeDirection d=ForgeDirection.VALID_DIRECTIONS[face];
            // The local Y axis always points away from the goo.
            double cx=d.offsetX*0.5,cy=d.offsetY*0.5,cz=d.offsetZ*0.5;
            double rx=face==1?0.5:cz,rz=-cx;
            double uy=face==1?0:0.5,uz=face==1?-0.5:0;
            t.addVertexWithUV(cx-rx,cy-uy,cz-rz-uz,i.getMinU(),i.getMaxV());
            t.addVertexWithUV(cx+rx,cy-uy,cz+rz-uz,i.getMaxU(),i.getMaxV());
            t.addVertexWithUV(cx+rx,cy+uy,cz+rz+uz,i.getMaxU(),i.getMinV());
            t.addVertexWithUV(cx-rx,cy+uy,cz-rz+uz,i.getMinU(),i.getMinV());
        }
        t.draw();
    }
}
