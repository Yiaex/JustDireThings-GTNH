package dev.jdtgtnh.machine;

import cpw.mods.fml.common.eventhandler.Event;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.world.Harvest;
import dev.jdtgtnh.world.InventoryTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.*;
import static dev.jdtgtnh.machine.MachineKind.*;

public final class MachineActions {
    private MachineActions() {}
    public static boolean run(MachineTile m) {
        if (m.getWorld() == null || m.getWorld().isRemote || m.rf < m.kind.cost) return false;
        m.breakIssue = null;
        if (m.kind == XP) return Experience.collect(m);
        if (m.kind == COLLECTOR) return collect(m);
        if (m.kind == PARADOX) return Paradox.run(m);
        if (m.kind.sensor()) return sense(m);
        if (m.kind.swapper()) return Swappers.run(m);
        Settings s = m.settings;
        ForgeDirection d = m.front();
        int count = Math.min(64,s.volume());
        World w = m.getWorld();
        for (int i=0;i<count;i++) {
            int k = Math.floorMod(m.cursor,s.volume());
            int x = m.xCoord + d.offsetX + s.position(k,0);
            int y = m.yCoord + d.offsetY + s.position(k,1);
            int z = m.zCoord + d.offsetZ + s.position(k,2);
            m.cursor = (k+1)%s.volume();
            if (x == m.xCoord && y == m.yCoord && z == m.zCoord || !WorldAccess.loaded(w,x,y,z)) continue;
            Block b = w.getBlock(x,y,z);
            int meta = w.getBlockMetadata(x,y,z);
            if (b != Blocks.air && m.kind.filter() && !matches(s,b,meta)) continue;
            switch (m.kind) {
                case CLICKER: case CLICKER_2:
                    if (click(m,x,y,z,b)) return true;
                    if (m.getStackInSlot(0) == null && s.mode != 0 && s.mode != 2) return false;
                    break;
                case BREAKER: case BREAKER_2:
                    if (b == Blocks.air || b.hasTileEntity(meta) || b.getMaterial().isLiquid()) continue;
                    if (breakBlock(m,x,y,z,b,meta)) return true;
                    if (m.progress > 0) { m.cursor = k; return false; }
                    break;
                case PLACER: case PLACER_2:
                    if (b == Blocks.air && place(m,x,y,z)) return true;
                    break;
                case DROPPER: case DROPPER_2:
                    if (b == Blocks.air && drop(m,x,y,z)) return true;
                    break;
                case FLUID_COLLECT: case FLUID_COLLECT_2:
                    if (meta == 0 && takeSource(m,x,y,z,b)) return true;
                    break;
                case FLUID_PLACE: case FLUID_PLACE_2:
                    if (b == Blocks.air && putSource(m,x,y,z)) return true;
                    break;
                default: return false;
            }
        }
        return false;
    }

    static boolean matches(Settings s, Block block, int meta) {
        if (!s.hasFilter()) return true;
        Item item = Item.getItemFromBlock(block);
        return s.accepts(item == null ? null : new ItemStack(item,1,meta));
    }
    private static boolean click(MachineTile m,int x,int y,int z,Block b) {
        World w = m.getWorld();
        int mode = m.settings.mode;
        if (mode == 0 && b == Blocks.air || mode == 1 && b != Blocks.air) return false;
        FakePlayer p = MachinePlayer.acquire(m,x,y,z);
        if (!w.canMineBlock(p,x,y,z)) return false;
        int face = m.front().getOpposite().ordinal();
        ItemStack stack = m.getStackInSlot(0);
        if (mode == 0 && w.getTileEntity(x,y,z) instanceof GooTile) {
            if (stack == null || stack.getItem() != Content.feed) return false;
            PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(p,PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,x,y,z,face,w);
            if (event.isCanceled() || event.useBlock == Event.Result.DENY || event.useItem == Event.Result.DENY) return false;
            TileEntity t = w.getTileEntity(x,y,z);
            if (!(t instanceof GooTile) || !((GooTile)t).feed(stack,false)) return false;
            if (stack.stackSize == 0) m.setInventorySlotContents(0,null);
            return true;
        }
        if (mode == 0 && b instanceof MachineBlock) return false;
        MachinePlayer.begin(m,p);
        try {
            if (mode >= 2) {
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1);
                for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class,box)) {
                    EntityLivingBase target = (EntityLivingBase)o;
                    if (target instanceof EntityPlayer || !target.isEntityAlive()) continue;
                    if ((mode == 3 || mode == 5) && !(target instanceof IMob) || mode == 4 && target instanceof IMob) continue;
                    if (mode == 5) {
                        float before = target.getHealth();
                        p.attackTargetEntityWithCurrentItem(target);
                        return before > target.getHealth();
                    }
                    if (p.interactWith(target)) return true;
                }
                return false;
            }
            if (mode == 1) {
                if (stack == null || ForgeEventFactory.onPlayerInteract(p,PlayerInteractEvent.Action.RIGHT_CLICK_AIR,x,y,z,-1,w).isCanceled()) return false;
                ItemStack before = stack.copy();
                ItemStack after = stack.useItemRightClick(w,p);
                p.inventory.setInventorySlotContents(0,after);
                return !ItemStack.areItemStacksEqual(before,after) || p.isUsingItem();
            }
            PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(p,PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,x,y,z,face,w);
            if (event.isCanceled()) return false;
            if (stack != null && event.useItem != Event.Result.DENY
                && stack.getItem().onItemUseFirst(stack,p,w,x,y,z,face,0.5F,0.5F,0.5F)) return true;
            if ((!p.isSneaking() || stack==null || stack.getItem().doesSneakBypassUse(w,x,y,z,p)) && event.useBlock != Event.Result.DENY && b.onBlockActivated(w,x,y,z,p,face,0.5F,0.5F,0.5F)) return true;
            return stack != null && event.useItem != Event.Result.DENY
                && stack.tryPlaceItemIntoWorld(p,w,x,y,z,face,0.5F,0.5F,0.5F);
        } finally { MachinePlayer.end(m,p); }
    }
    private static boolean place(MachineTile m,int x,int y,int z) {
        ItemStack stack = m.getStackInSlot(0);
        if (stack == null || !(stack.getItem() instanceof ItemBlock) || !m.settings.accepts(stack)) return false;
        FakePlayer p = MachinePlayer.acquire(m,x,y,z);
        World world = m.getWorld();
        ForgeDirection d = m.front();
        int px = x-d.offsetX, py = y-d.offsetY, pz = z-d.offsetZ;
        if (!world.canMineBlock(p,x,y,z) || !WorldAccess.loaded(world,px,py,pz)) return false;
        // ItemBlock places at the clicked location if replaceable, otherwise at the offset face.
        if (world.getBlock(px,py,pz).isReplaceable(world,px,py,pz)) { px=x; py=y; pz=z; }
        MachinePlayer.begin(m,p);
        try {
            return stack.tryPlaceItemIntoWorld(p,world,px,py,pz,d.ordinal(),0.5F,0.5F,0.5F);
        } finally { MachinePlayer.end(m,p); }
    }
    private static boolean breakBlock(MachineTile m,int x,int y,int z,Block b,int meta) {
        World w = m.getWorld();
        FakePlayer p = MachinePlayer.acquire(m,x,y,z);
        int state = (Block.getIdFromBlock(b)<<4)|meta;
        if (m.targetX != x || m.targetY != y || m.targetZ != z || m.targetState != state) m.progress=0;
        m.targetX=x; m.targetY=y; m.targetZ=z; m.targetState=state;
        MachinePlayer.begin(m,p);
        try {
            ItemStack tool=p.getHeldItem();
            if (tool!=null && tool.getItem() instanceof Gear.Tool && !Gear.usable(tool)) {
                m.breakIssue="energy"; m.progress=0; return false;
            }
            if (!b.canHarvestBlock(p,meta) || b.getBlockHardness(w,x,y,z)<0) {
                m.breakIssue="tool"; m.progress=0; return false;
            }
            // Pack restrictions can cancel BreakSpeed even if the harvest level matches.
            float speed=b.getPlayerRelativeBlockHardness(p,w,x,y,z);
            if (!(speed>0) || !Float.isFinite(speed) && b.getBlockHardness(w,x,y,z)>0) {
                m.breakIssue="speed"; m.progress=0; return false;
            }
            m.breakIssue=null;
            m.progress+=speed*m.settings.interval;
            if (m.progress<1) return false;
            m.progress=0;
            boolean worked=Harvest.breakOne(p,w,x,y,z,true);
            if (!worked) m.breakIssue="denied";
            return worked;
        } finally { MachinePlayer.end(m,p); }
    }

    private static boolean drop(MachineTile m,int x,int y,int z) {
        World w = m.getWorld();
        for (int i=0;i<m.getSizeInventory();i++) {
            ItemStack stack=m.getStackInSlot(i);
            if (stack == null || !m.settings.accepts(stack)) continue;
            ItemStack copy=stack.copy();
            copy.stackSize=Math.min(stack.stackSize,m.settings.amount);
            int units=copy.stackSize;
            EntityItem e=new EntityItem(w,x+0.5,y+0.5,z+0.5,copy);
            ForgeDirection d=m.front();
            double v=m.settings.mode == 1 ? 0.4 : 0.0;
            e.motionX=v*d.offsetX; e.motionY=v*d.offsetY; e.motionZ=v*d.offsetZ;
            e.delayBeforeCanPickup=10;
            if (!w.spawnEntityInWorld(e)) return false;
            m.decrStackSize(i,units);
            return true;
        }
        return false;
    }
    private static boolean takeSource(MachineTile m,int x,int y,int z,Block b) {
        if (b == Blocks.air) return false;
        Fluid f = b == Blocks.water || b == Blocks.flowing_water ? FluidRegistry.WATER :
            b == Blocks.lava || b == Blocks.flowing_lava ? FluidRegistry.LAVA : FluidRegistry.lookupFluidForBlock(b);
        if (f == null) return false;
        if (b instanceof IFluidBlock) {
            FluidStack sample = ((IFluidBlock)b).drain(m.getWorld(),x,y,z,false);
            if (sample == null || sample.amount != 1000 || sample.getFluid() != f || sample.tag != null) return false;
        }
        FluidStack stack = new FluidStack(f,1000);
        if (m.fill(ForgeDirection.UNKNOWN,stack,false)!=1000 || !WorldAccess.replace(m.getWorld(),x,y,z,b,0,Blocks.air,0)) return false;
        m.fill(ForgeDirection.UNKNOWN,stack,true);
        return true;
    }
    private static boolean putSource(MachineTile m,int x,int y,int z) {
        FluidStack stack=m.drain(ForgeDirection.UNKNOWN,1000,false);
        if (stack==null || stack.amount!=1000 || stack.tag!=null) return false;
        Fluid f = stack.getFluid();
        if (m.getWorld().provider.isHellWorld && f==FluidRegistry.WATER) return false;
        Block b = f==FluidRegistry.WATER ? Blocks.water : f==FluidRegistry.LAVA ? Blocks.lava : f.getBlock();
        if (b==null || b==Blocks.air || b.hasTileEntity(0) || !matches(m.settings,b,0)) return false;
        if (!WorldAccess.replace(m.getWorld(),x,y,z,Blocks.air,0,b,0)) return false;
        m.drain(ForgeDirection.UNKNOWN,stack,true);
        return true;
    }

    private static boolean sense(MachineTile m) {
        int mode=m.settings.mode, n=0;
        World world=m.getWorld();
        if (mode>=2 && mode<=5) {
            Class<?> what=mode==2 ? EntityItem.class : mode==3 ? EntityPlayer.class : EntityLivingBase.class;
            for (Object o : world.getEntitiesWithinAABB(what,m.area())) {
                if (o instanceof EntityItem && !m.settings.accepts(((EntityItem)o).getEntityItem())) continue;
                if (mode==4 && !(o instanceof IMob) || mode==5 && (o instanceof IMob || o instanceof EntityPlayer)) continue;
                if (++n>=15) break;
            }
        } else {
            AxisAlignedBB box=m.area();
            outer: for(int x=(int)box.minX;x<box.maxX;x++) for(int y=(int)box.minY;y<box.maxY;y++)
                for(int z=(int)box.minZ;z<box.maxZ;z++) {
                    if (x==m.xCoord&&y==m.yCoord&&z==m.zCoord || !WorldAccess.loaded(world,x,y,z)) continue;
                    Block b=world.getBlock(x,y,z);
                    if (mode==1 ? b==Blocks.air : b!=Blocks.air && matches(m.settings,b,world.getBlockMetadata(x,y,z))) {
                        if (mode!=6 || b.getMaterial().isLiquid()) n++;
                    }
                    if (n>=15) break outer;
                }
        }
        m.output(n >= m.settings.amount ? Math.min(15, n*15/m.settings.amount) : 0);
        return true;
    }

    private static boolean collect(MachineTile m) {
        World w=m.getWorld();
        ForgeDirection d=m.front();
        int x=m.xCoord-d.offsetX, y=m.yCoord-d.offsetY, z=m.zCoord-d.offsetZ;
        if (!WorldAccess.loaded(w,x,y,z)) return false;
        TileEntity t=w.getTileEntity(x,y,z);
        if (!(t instanceof IInventory) || t.isInvalid()) return false;
        IInventory inv=(IInventory)t;
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class,m.area())) {
            EntityItem item=(EntityItem)o;
            if (item.isDead || item.getOwner()!=null && !item.getOwner().isEmpty()
                || m.settings.mode==1 && item.delayBeforeCanPickup>0) continue;
            ItemStack from=item.getEntityItem();
            if (from==null || !m.settings.accepts(from)) continue;
            ItemStack rest=insert(inv,from,d.ordinal());
            if (rest==null) item.setDead();
            else if (rest.stackSize==from.stackSize) continue;
            else item.setEntityItemStack(rest);
            return true;
        }
        return false;
    }
    private static ItemStack insert(IInventory inv,ItemStack from,int face) {
        if (!(inv instanceof ISidedInventory)) return InventoryTile.put(inv,from,true);
        ISidedInventory sided=(ISidedInventory)inv;
        ItemStack rest=from.copy();
        for (int i:sided.getSlotsForFace(face)) {
            if (i<0 || i>=inv.getSizeInventory() || !sided.canInsertItem(i,rest,face) || !inv.isItemValidForSlot(i,rest)) continue;
            ItemStack s=inv.getStackInSlot(i);
            if (s!=null && !InventoryTile.same(s,rest)) continue;
            int n=Math.min(Math.min(inv.getInventoryStackLimit(),rest.getMaxStackSize())-(s==null?0:s.stackSize),rest.stackSize);
            if (n<=0) continue;
            ItemStack after=rest.splitStack(n);
            if (s!=null) after.stackSize+=s.stackSize;
            inv.setInventorySlotContents(i,after);
            inv.markDirty();
            if (rest.stackSize==0) return null;
        }
        return rest;
    }
}
