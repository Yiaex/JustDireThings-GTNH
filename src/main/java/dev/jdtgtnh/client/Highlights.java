package dev.jdtgtnh.client;

import java.util.ArrayList;
import java.util.List;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Abilities;
import net.minecraft.item.ItemStack;
import dev.jdtgtnh.gear.Scans;
import dev.jdtgtnh.gear.ToolEffects;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.machine.ParadoxField;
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
    private final List<EntityLiving> tracked=new ArrayList<>();
    private ItemStack source;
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
    public static final class FieldRenderer extends net.minecraft.client.renderer.entity.Render {
        @Override protected net.minecraft.util.ResourceLocation getEntityTexture(net.minecraft.entity.Entity entity) {return null;}
        @Override public void doRender(net.minecraft.entity.Entity entity,double x,double y,double z,float yaw,float partial) {
            double radius=ParadoxField.radius(((ParadoxField)entity).age());
            float oldX=net.minecraft.client.renderer.OpenGlHelper.lastBrightnessX,oldY=net.minecraft.client.renderer.OpenGlHelper.lastBrightnessY;
            net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit,240F,240F);
            begin();
            try {
                GL11.glTranslated(x,y,z);
                GL11.glRotated((entity.ticksExisted+partial)*2,0,1,0);
                for (int i=0;i<3;i++) {
                    GL11.glRotated(60,1,0,1);
                    GL11.glColor4f(0.75F,0.38F,1F,0.6F);
                    GL11.glBegin(GL11.GL_LINE_LOOP);
                    for (int j=0;j<64;j++) GL11.glVertex3d(radius*Math.cos(j*Math.PI/32),0,radius*Math.sin(j*Math.PI/32));
                    GL11.glEnd();
                }
            } finally {
                end();
                net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit,oldX,oldY);
            }
        }
    }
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
        if (!m.isInvalid() && m.kind==dev.jdtgtnh.machine.MachineKind.HOLDER && m.settings.displayPlayer)
            HolderDisplay.draw(m,x,y,z,partial);
        if (m.isInvalid() || !m.kind.area() || !m.settings.showArea) return;
        begin();
        try {
            GL11.glTranslated(x-m.xCoord,y-m.yCoord,z-m.zCoord);
            area(m.area().expand(0.002,0.002,0.002),false);
            if (m.kind.swapper() && m.partner.length==4 && m.partner[0]==m.getWorld().provider.dimensionId) {
                if (WorldAccess.loaded(m.getWorld(),m.partner[1],m.partner[2],m.partner[3])) {
                    TileEntity t=m.getWorld().getTileEntity(m.partner[1],m.partner[2],m.partner[3]);
                    if (t instanceof MachineTile && ((MachineTile)t).kind==m.kind)
                        area(((MachineTile)t).area().expand(0.002,0.002,0.002),true);
                }
            }
        } finally {end();}
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase!=TickEvent.Phase.END)return;
        EntityPlayer p=Minecraft.getMinecraft().thePlayer;
        Ability next=p==null || !p.isEntityAlive()?null:Scans.current(p,p.getHeldItem());
        if (next==null) {
            marked.clear();tracked.clear();source=null;
            mode=null;level=null;
            return;
        }
        if (mode==next && source==p.getHeldItem() && level==p.worldObj && p.ticksExisted>=last && p.ticksExisted-last<10) return;
        level=p.worldObj;
        last=p.ticksExisted;
        mode=next;source=p.getHeldItem();
        marked.clear();tracked.clear();
        if (mode==Ability.MOBSCANNER || mode==Ability.GLOWING) {
            int r=mode==Ability.GLOWING?20:10;
            for(Object o:level.getEntitiesWithinAABB(EntityLiving.class,p.boundingBox.expand(r,r,r))) {
                EntityLiving mob=(EntityLiving)o;
                if (mob.isEntityAlive() && tracked.size()<384) {tracked.add(mob);marked.add(mob.boundingBox.copy());}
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
    private static void preview(EntityPlayer p,ItemStack s) {
        AxisAlignedBB box=null;
        if (Abilities.active(s,Ability.DROPTELEPORT) && Abilities.visual(s,Ability.DROPTELEPORT) && s.hasTagCompound()) {
            net.minecraft.nbt.NBTTagCompound d=s.getTagCompound().getCompoundTag("JdtDestination");
            double x=d.getDouble("x"),y=d.getDouble("y"),z=d.getDouble("z");
            if (dev.jdtgtnh.world.Travel.valid(d) && d.getInteger("dim")==p.dimension && p.getDistanceSq(x,y,z)<4096)
                box=AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1);
        } else if (Abilities.active(s,Ability.VOIDSHIFT) && Abilities.visual(s,Ability.VOIDSHIFT)) {
            net.minecraft.util.MovingObjectPosition h=dev.jdtgtnh.item.MotionWand.trace(p,Abilities.level(s,Ability.VOIDSHIFT));
            if (h!=null) box=AxisAlignedBB.getBoundingBox(h.blockX,h.blockY,h.blockZ,h.blockX+1,h.blockY+1,h.blockZ+1);
        }
        if (box==null) return;
        begin();
        try {
            GL11.glTranslated(-RenderManager.renderPosX,-RenderManager.renderPosY,-RenderManager.renderPosZ);
            GL11.glColor4f(0.3F,1,0.8F,0.8F);
            RenderGlobal.drawOutlinedBoundingBox(box.expand(0.006,0.006,0.006),-1);
        } finally {end();}
    }
    @SubscribeEvent public void name(net.minecraftforge.client.event.RenderLivingEvent.Specials.Pre e) {
        if (e.entity instanceof HolderDisplay.Mannequin) e.setCanceled(true);
    }
    @SubscribeEvent public void draw(RenderWorldLastEvent e) {
        EntityPlayer player=Minecraft.getMinecraft().thePlayer;
        if (player!=null && player.getHeldItem()!=null) preview(player,player.getHeldItem());
        if (marked.isEmpty() || level!=Minecraft.getMinecraft().theWorld || player==null || !player.isEntityAlive()
                || source!=player.getHeldItem() || Scans.current(player,source)!=mode) return;
        boolean faint=mode==Ability.ORESCANNER || mode==Ability.MOBSCANNER;
        begin();
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glTranslated(-RenderManager.renderPosX,-RenderManager.renderPosY,-RenderManager.renderPosZ);
            GL11.glColor4f(mode==Ability.MOBSCANNER || mode==Ability.GLOWING?1:0.1F,1,0.6F,faint?0.5F:0.9F);
            for (int i=0;i<marked.size() && i<384;i++) {
                AxisAlignedBB b=marked.get(i);
                if (!tracked.isEmpty()) {
                    EntityLiving mob=tracked.get(i);
                    if (!mob.isEntityAlive() || mob.worldObj!=level) continue;
                    double back=1-e.partialTicks;
                    b=mob.boundingBox.getOffsetBoundingBox((mob.lastTickPosX-mob.posX)*back,
                        (mob.lastTickPosY-mob.posY)*back,(mob.lastTickPosZ-mob.posZ)*back);
                }
                if (faint) {
                    double x=(b.minX+b.maxX)/2,y=(b.minY+b.maxY)/2,z=(b.minZ+b.maxZ)/2;
                    b=AxisAlignedBB.getBoundingBox(x-0.07,y-0.07,z-0.07,x+0.07,y+0.07,z+0.07);
                }
                RenderGlobal.drawOutlinedBoundingBox(b,-1);
            }
        } finally {end();}
    }
}
