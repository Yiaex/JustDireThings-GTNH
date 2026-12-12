package dev.jdtgtnh.client;

import java.util.ArrayList;
import java.util.List;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Scans;
import dev.jdtgtnh.gear.ToolEffects;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

/** AreaAffectingBER bounds and ThingFinder's 10-second, client-only discovery window. */
public final class Highlights extends TileEntitySpecialRenderer {
    private final List<AxisAlignedBB> marked=new ArrayList<>();
    private int last;
    private Ability mode;
    private World level;
    private static void begin() {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_LINE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glLineWidth(1.5F);
    }
    private static void end() {GL11.glPopMatrix();GL11.glPopAttrib();}
    private static void face(double x,double y,double z,double u,double v,double w,double r,double s,double t) {
        GL11.glVertex3d(x,y,z);GL11.glVertex3d(x+u,y+v,z+w);
        GL11.glVertex3d(x+u+r,y+v+s,z+w+t);GL11.glVertex3d(x+r,y+s,z+t);
    }
    private static void area(AxisAlignedBB box,boolean second) {
        double x=box.minX,y=box.minY,z=box.minZ,dx=box.maxX-x,dy=box.maxY-y,dz=box.maxZ-z;
        GL11.glColor4f(second?1:0,1,second?1:0,1);
        RenderGlobal.drawOutlinedBoundingBox(box,-1);
        GL11.glColor4f(second?0:1,0,second?1:0,0.125F);
        GL11.glBegin(GL11.GL_QUADS);
        face(x,y,z,dx,0,0,0,dy,0);face(x,y,z+dz,dx,0,0,0,dy,0);
        face(x,y,z,dx,0,0,0,0,dz);face(x,y+dy,z,dx,0,0,0,0,dz);
        face(x,y,z,0,dy,0,0,0,dz);face(x+dx,y,z,0,dy,0,0,0,dz);
        GL11.glEnd();
    }
    @Override public void renderTileEntityAt(TileEntity tile,double x,double y,double z,float partial) {
        MachineTile m=(MachineTile)tile;
        if (m.isInvalid() || !m.kind.area() || !m.settings.showArea) return;
        begin();
        try {
            GL11.glTranslated(x-m.xCoord,y-m.yCoord,z-m.zCoord);
            area(m.area().expand(0.002,0.002,0.002),false);
            if (m.kind.swapper() && m.partner.length==4 && m.partner[0]==m.getWorld().provider.dimensionId) {
                area(m.area().getOffsetBoundingBox(m.partner[1]-m.xCoord,m.partner[2]-m.yCoord,m.partner[3]-m.zCoord),true);
            }
        } finally {end();}
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase!=TickEvent.Phase.END)return;
        EntityPlayer p=Minecraft.getMinecraft().thePlayer;
        Ability next=p==null?null:Scans.current(p,p.getHeldItem());
        if (next==null) {
            if (mode!=null)marked.clear();
            mode=null;level=null;
            return;
        }
        if (mode==next && level==p.worldObj && p.ticksExisted>=last && p.ticksExisted-last<10) return;
        level=p.worldObj;
        last=p.ticksExisted;
        mode=next;
        marked.clear();
        if (mode==Ability.MOBSCANNER || mode==Ability.GLOWING) {
            int r=mode==Ability.GLOWING?20:10;
            for(Object o:level.getEntitiesWithinAABB(EntityLiving.class,p.boundingBox.expand(r,r,r))) {
                EntityLiving mob=(EntityLiving)o;
                if (mob.isEntityAlive())marked.add(mob.boundingBox.copy());
            }
        } else {
            int x=MathHelper.floor_double(p.posX),y=MathHelper.floor_double(p.posY),z=MathHelper.floor_double(p.posZ);
            for (int i=x-10;i<=x+10;i++) for (int j=y-10;j<=y+10;j++) for (int k=z-10;k<=z+10;k++) {
                if (!WorldAccess.loaded(level,i,j,k))continue;
                Block b=level.getBlock(i,j,k);
                if (ToolEffects.isOre(b,level.getBlockMetadata(i,j,k)))
                    marked.add(AxisAlignedBB.getBoundingBox(i,j,k,i+1,j+1,k+1));
            }
        }
        if (mode==Ability.ORESCANNER || mode==Ability.MOBSCANNER)
            for (int i=0;i<marked.size() && i<128;i++) {
                AxisAlignedBB b=marked.get(i);
                level.spawnParticle(mode==Ability.ORESCANNER?"happyVillager":"enchantmenttable",
                    (b.minX+b.maxX)/2,b.maxY,(b.minZ+b.maxZ)/2,0,0.05,0);
            }
    }
    @SubscribeEvent public void draw(RenderWorldLastEvent e) {
        if (marked.isEmpty() || level!=Minecraft.getMinecraft().theWorld) return;
        boolean faint=mode==Ability.ORESCANNER || mode==Ability.MOBSCANNER;
        begin();
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glTranslated(-RenderManager.renderPosX,-RenderManager.renderPosY,-RenderManager.renderPosZ);
            GL11.glColor4f(mode==Ability.MOBSCANNER || mode==Ability.GLOWING?1:0.1F,1,0.6F,faint?0.5F:0.9F);
            for (int i=0;i<marked.size() && i<384;i++) {
                AxisAlignedBB b=marked.get(i);
                if (faint) {
                    double x=(b.minX+b.maxX)/2,y=(b.minY+b.maxY)/2,z=(b.minZ+b.maxZ)/2;
                    b=AxisAlignedBB.getBoundingBox(x-0.07,y-0.07,z-0.07,x+0.07,y+0.07,z+0.07);
                }
                RenderGlobal.drawOutlinedBoundingBox(b,-1);
            }
        } finally {end();}
    }
}
