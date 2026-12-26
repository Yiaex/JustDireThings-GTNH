package dev.jdtgtnh.machine;

import dev.jdtgtnh.Balance;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.energy.IEnergyReceiver;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import static dev.jdtgtnh.machine.MachineKind.*;

public final class MachinePower {
    private MachinePower() {}
    public static int multiplier(ItemStack stack) {
        if (stack != null && stack.getItem() instanceof dev.jdtgtnh.item.Canisters.Fuel)
            return dev.jdtgtnh.item.Canisters.speed(stack);
        if (stack != null) for (int i=0;i<4;i++) {
            if (stack.getItem() == Content.fuel[i] || stack.getItem() == Item.getItemFromBlock(Content.fuelBlocks[i])) return 2 << i;
        }
        return 1;
    }
    public static int charge(ItemStack stack, int budget) {
        if (budget <= 0 || stack == null || !(stack.getItem() instanceof IEnergyContainerItem)) return 0;
        IEnergyContainerItem item = (IEnergyContainerItem)stack.getItem();
        return Settings.clamp(item.receiveEnergy(stack,budget,false),budget);
    }
    static void generator(MachineTile m, boolean enabled) {
        if (m.kind == FUEL_GENERATOR && m.getWorld().getTotalWorldTime() % 10 == 0) TankIO.slot(m);
        int limit = m.kind == GENERATOR ? Balance.OUTPUT.get() : Balance.LIQUID_OUTPUT.get();
        if (enabled && m.rf < m.kind.capacity) {
            if (m.kind == GENERATOR && m.burning == 0) start(m);
            if (m.kind == FUEL_GENERATOR) {
                FluidStack stack = m.tank.getFluid();
                if (stack != null && stack.getFluid() instanceof Fluids.Liquid) {
                    int amount = ((Fluids.Liquid)stack.getFluid()).rfPerMb;
                    if (amount > 0 && amount <= m.kind.capacity - m.rf) {
                        m.tank.drain(1,true);
                        m.rf += amount;
                        m.onWork();
                    }
                }
            } else if (m.burning > 0) {
                int made = Math.min(Math.min(m.burning,Balance.FUEL.get()*Balance.SPEED.get()*m.burnMultiplier), m.kind.capacity-m.rf);
                m.rf += made;
                m.burning -= made;
                m.onWork();
            }
        }
        int budget = Math.min(limit,m.rf);
        if (budget <= 0) return;
        int spent = charge(m.getStackInSlot(1),budget);
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (spent >= budget) break;
            spent += deliver(m,m.xCoord+d.offsetX,m.yCoord+d.offsetY,m.zCoord+d.offsetZ,d.getOpposite(),budget-spent,0);
        }
        if (spent > 0) { m.rf -= spent; m.markDirty(); }
    }

    private static void start(MachineTile m) {
        ItemStack fuel = m.getStackInSlot(0);
        if (fuel == null) return;
        int ticks = TileEntityFurnace.getItemBurnTime(fuel);
        if (ticks <= 0 || ticks > Integer.MAX_VALUE / Balance.FUEL.get()) return;
        ItemStack unit = fuel.copy();
        unit.stackSize = 1;
        ItemStack leftover = unit.getItem().getContainerItem(unit);
        if (leftover != null && fuel.stackSize > 1) return;
        m.burning = ticks * Balance.FUEL.get();
        m.burnMultiplier = multiplier(unit);
        m.decrStackSize(0,1);
        if (leftover != null) m.setInventorySlotContents(0,leftover);
    }

    private static int deliver(MachineTile m, int x, int y, int z, ForgeDirection side, int budget, int distance) {
        World world = m.getWorld();
        if (!WorldAccess.loaded(world,x,y,z) || budget <= 0 || distance >= 100) return 0;
        TileEntity t = world.getTileEntity(x,y,z);
        if (!(t instanceof IEnergyReceiver) || t == m || t.isInvalid()
            || t instanceof MachineTile && m.kind == TRANSMITTER && ((MachineTile)t).kind == TRANSMITTER) return 0;
        IEnergyReceiver sink = (IEnergyReceiver)t;
        if (!sink.canConnectEnergy(side)) return 0;
        int max = budget * (100-distance) / 100;
        if (max == 0) return 0;
        int moved = Settings.clamp(sink.receiveEnergy(side,max,false),max);
        return (moved * 100 + 99 - distance) / (100-distance);
    }
    // One short trail per transmitter every five ticks, only on real delivery.
    private static void trail(MachineTile m,double x,double y,double z) {
        World w=m.getWorld();
        if (!m.settings.particles || !(w instanceof net.minecraft.world.WorldServer)
                || w.getTotalWorldTime()%5!=0 || m.lastTrail==w.getTotalWorldTime()) return;
        m.lastTrail=w.getTotalWorldTime();
        ((net.minecraft.world.WorldServer)w).func_147487_a("enchantmenttable",x,y,z,0,
            m.xCoord+0.5-x,m.yCoord+0.5-y,m.zCoord+0.5-z,1);
    }
    static void transmit(MachineTile m) {
        Settings s=m.settings;
        World w=m.getWorld();
        long now=w.getTotalWorldTime();
        if (m.txTick==now) return;
        m.txTick=now;
        ItemStack battery=m.getStackInSlot(0);
        if (s.discharge && battery!=null && battery.getItem() instanceof IEnergyContainerItem) {
            int limit=Math.min(Balance.TRANSFER.get(),m.kind.capacity-m.rf);
            if (limit>0) {
                int got=Settings.clamp(((IEnergyContainerItem)battery.getItem()).extractEnergy(battery,limit,false),limit);
                if (got>0) {m.rf+=got;m.markDirty();}
            }
        }
        int budget=Math.min(Balance.TRANSFER.get(),m.rf);
        if (budget<=0) return;
        int sent=s.discharge?0:charge(battery,budget);
        MachineTile peer=null;
        int distance=0;
        if (sent < budget && w.getTotalWorldTime() % 5 == 0) {
            for (Object o : w.getEntitiesWithinAABB(EntityPlayer.class,m.area())) {
                EntityPlayer p = (EntityPlayer)o;
                if (s.ownerOnly && !m.isOwner(p)) continue;
                int before=sent;
                for (int i=0;i<p.inventory.getSizeInventory() && sent<budget;i++) {
                    int used = charge(p.inventory.getStackInSlot(i),budget-sent);
                    if (used > 0) p.inventory.markDirty();
                    sent += used;
                }
                if (sent<budget) sent+=dev.jdtgtnh.integration.Accessories.charge(p,null,budget-sent);
                if (sent>before) trail(m,p.posX,p.posY+1,p.posZ);
            }
        }
        for (int k = 0; k < Math.min(s.volume(),64) && sent < budget; k++) {
            int i = m.cursor;
            m.cursor = (i+1) % s.volume();
            int dx = s.position(i,0), dy = s.position(i,1), dz = s.position(i,2);
            int dist = Math.abs(dx)+Math.abs(dy)+Math.abs(dz);
            // Query a real receiving face, even for receivers that reject UNKNOWN.
            if (dist < 1) continue;
            int x=m.xCoord+dx, y=m.yCoord+dy, z=m.zCoord+dz;
            if (!WorldAccess.loaded(w,x,y,z) || !(w.getTileEntity(x,y,z) instanceof IEnergyReceiver)) continue;
            TileEntity tile=w.getTileEntity(x,y,z);
            if (tile instanceof MachineTile && ((MachineTile)tile).kind==TRANSMITTER) {
                MachineTile other=(MachineTile)tile;
                if (s.balance && other.settings.balance && !other.isInvalid() && other.balancedAt!=now
                    && m.owner!=null && m.owner.equals(other.owner) && (peer==null || other.rf<peer.rf)
                    && dev.jdtgtnh.world.Claims.permits(w,x,y,z,m.owner)) {
                    peer=other;distance=Math.min(100,dist*Balance.LOSS.get());
                }
                continue;
            }
            for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
                int used = deliver(m,x,y,z,face,budget-sent,dist*Balance.LOSS.get());
                if (used > 0) { sent += used; trail(m,x+0.5,y+0.5,z+0.5); break; }
            }
        }
        // Serve loads first. A node participates in at most one balancing edge per tick.
        if (peer!=null && m.balancedAt!=now && sent<budget) {
            int offer=Math.min(budget-sent,(m.rf-sent-peer.rf)/2);
            int net=offer*(100-distance)/100;
            if (net>0) {
                int moved=peer.receiveEnergy(ForgeDirection.UNKNOWN,net,false);
                if (moved>0) {
                    trail(m,peer.xCoord+0.5,peer.yCoord+0.5,peer.zCoord+0.5);
                    sent+=(moved*100+99-distance)/(100-distance);
                    m.balancedAt=peer.balancedAt=now;
                }
            }
        }
        if (sent > 0) { m.rf-=sent; m.onWork(); }
    }
}
