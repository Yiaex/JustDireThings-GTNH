package dev.jdtgtnh.machine;

import dev.jdtgtnh.world.Claims;
import java.util.Arrays;
import java.util.List;
import dev.jdtgtnh.world.BlockBatch;
import dev.jdtgtnh.world.BlockBatch.Cell;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

final class Swappers {
    private Swappers() {}
    static boolean run(MachineTile left) {
        MachineTile right=MachineTile.resolve(left.partner);
        if (!left.swapAllowed(right) || !Arrays.equals(left.settings.size,right.settings.size)) return false;
        AxisAlignedBB a=left.area(), b=right.area();
        World wa=left.getWorld(), wb=right.getWorld();
        if (wa==wb && a.intersectsWith(b)) return false;
        int energy=left.settings.volume()*left.kind.cost;
        if (left.rf<energy) return false;
        boolean doBlocks=left.settings.mode!=1;
        boolean doEntities=left.settings.mode!=0 && wa==wb;
        BlockBatch batch=new BlockBatch();
        for (int dx=0;dx<left.settings.span(0);dx++)
            for (int dy=0;dy<left.settings.span(1);dy++)
                for (int dz=0;dz<left.settings.span(2);dz++) {
                    int ax=(int)a.minX+dx, ay=(int)a.minY+dy, az=(int)a.minZ+dz;
                    int bx=(int)b.minX+dx, by=(int)b.minY+dy, bz=(int)b.minZ+dz;
                    if (!Claims.permits(wa,ax,ay,az,left.owner) || !Claims.permits(wb,bx,by,bz,right.owner)) return false;
                    Cell from=new Cell(wa,ax,ay,az), to=new Cell(wb,bx,by,bz);
                    if (!from.movable() || !to.movable()) return false;
                    if (doEntities && (!from.mayChange() || !to.mayChange())) return false;
                    if (!doBlocks || from.block==Blocks.air && to.block==Blocks.air) continue;
                    if (from.block!=Blocks.air && !MachineActions.matches(left.settings,from.block,from.meta)
                            || to.block!=Blocks.air && !MachineActions.matches(right.settings,to.block,to.meta)) continue;
                    batch.add(from,to.block,to.meta);
                    batch.add(to,from.block,from.meta);
                }
        if (batch.size()>0 && !batch.commit()) return false;
        boolean changed=batch.size()>0;
        if (doEntities) {
            List<?> aa=wa.getEntitiesWithinAABB(Entity.class,a);
            List<?> bb=wa.getEntitiesWithinAABB(Entity.class,b);
            changed |= move(left.settings,wa,aa,bb,a,b);
            changed |= move(right.settings,wa,bb,aa,b,a);
        }
        if (!changed) return false;
        left.rf-=energy-left.kind.cost;
        left.swapped();
        right.swapped();
        right.onWork();
        return true;
    }
    private static boolean move(Settings s,World world,List<?> list,List<?> other,AxisAlignedBB src,AxisAlignedBB dest) {
        boolean any=false;
        for (Object o:list) {
            Entity e=(Entity)o;
            if (e.isDead || e.ridingEntity!=null || e.riddenByEntity!=null || other.contains(o) || e instanceof EntityPlayer) continue;
            if (e instanceof EntityItem) {
                EntityItem item=(EntityItem)e;
                if (s.target!=5 || item.getOwner()!=null && !item.getOwner().isEmpty() || !s.accepts(item.getEntityItem())) continue;
            } else {
                if (!(e instanceof EntityLiving) || s.target==5 || !s.acceptsMob((EntityLiving)e)) continue;
                if (s.target==1 && !(e instanceof IMob) || s.target==2 && e instanceof IMob ||
                    s.target==3 && !((EntityLiving)e).isChild() || s.target==4 && ((EntityLiving)e).isChild()) continue;
            }
            double dx=dest.minX-src.minX,dy=dest.minY-src.minY,dz=dest.minZ-src.minZ;
            if (!world.getCollidingBoundingBoxes(e,e.boundingBox.getOffsetBoundingBox(dx,dy,dz)).isEmpty()) continue;
            e.setPosition(e.posX+dx,e.posY+dy,e.posZ+dz);
            any=true;
        }
        return any;
    }
}
