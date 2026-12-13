// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.time;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.core.TimeGrant;
import ggfab.mte.MTEAdvAssLine;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import tectech.thing.metaTileEntity.multi.MTEResearchStation;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

/**
 * Like NH-Utilities' time vial, accelerate GT work rather than repeating the host tick.
 * A field offers a one-tick grant. Only the successful normal GT path can spend it.
 */
public final class GtTime {
    private GtTime() {}

    public interface Receiver {
        Pending justdirethings$getGrant();
        void justdirethings$setGrant(Pending grant);
    }
    public interface Computation {
        long justdirethings$available();
        long justdirethings$required();
    }
    public interface Assembly {
        boolean justdirethings$stuck();
    }
    public interface Slice {
        void justdirethings$shorten(int extra);
    }
    public static final class Pending {
        private final TimeGrant grant = new TimeGrant();
        private List<Slice> slices;
    }

    public static boolean isGT(TileEntity tile) { return tile instanceof IGregTechTileEntity; }

    public static IMetaTileEntity target(TileEntity tile) {
        if (!PortConfig.enableGregTechTimeWand || !(tile instanceof BaseMetaTileEntity) || tile.isInvalid()) return null;
        IMetaTileEntity m = ((BaseMetaTileEntity) tile).getMetaTileEntity();
        if (!(m instanceof Receiver) || m.getBaseMetaTileEntity() != tile) return null;
        if (m instanceof MTEBasicMachine || m instanceof MTEBrickedBlastFurnace) return m;
        if (m instanceof MTEAdvAssLine) return m instanceof Assembly ? m : null;
        if (m instanceof TTMultiblockBase) {
            return m instanceof MTEResearchStation && m instanceof Computation ? m : null;
        }
        return m instanceof MTEMultiBlockBase ? m : null;
    }

    public static int id(TileEntity tile) {
        return tile instanceof BaseMetaTileEntity ? ((BaseMetaTileEntity) tile).getMetaTileID() : -1;
    }

    public static boolean permits(TileEntity tile, UUID player) {
        if (!(tile instanceof BaseMetaTileEntity) || player == null) return false;
        BaseMetaTileEntity base = (BaseMetaTileEntity) tile;
        return !base.privateAccess() || player.equals(base.getOwnerUuid());
    }

    public static boolean mayCast(TileEntity tile, EntityPlayer player) {
        IMetaTileEntity m = target(tile);
        // The clock may already be running when a recipe starts. Only offer() tests for work.
        return m != null && permits(tile, player.getUniqueID()) && m.isAccessAllowed(player);
    }

    private static boolean working(IMetaTileEntity m) {
        IGregTechTileEntity tile = m.getBaseMetaTileEntity();
        if (tile == null || !tile.isActive() || !tile.isAllowedToWork()) return false;
        if (m instanceof MTEBasicMachine) {
            MTEBasicMachine b = (MTEBasicMachine) m;
            return !b.mStuttering && b.mEUt > 0 && b.mProgresstime >= 0 && b.mMaxProgresstime > 1;
        }
        if (m instanceof MTEBrickedBlastFurnace) {
            MTEBrickedBlastFurnace b = (MTEBrickedBlastFurnace) m;
            return b.mMachine && b.mMaxProgresstime > 1 && b.mProgresstime >= 0;
        }
        if (!(m instanceof MTEMultiBlockBase)) return false;
        MTEMultiBlockBase b = (MTEMultiBlockBase) m;
        if (!b.mMachine || b.mMaxProgresstime <= 1 || b.mProgresstime < 0) return false;
        if (m instanceof MTEResearchStation) return ((MTEResearchStation) m).computationRemaining > 0;
        if (m instanceof MTEAdvAssLine) return !((Assembly) m).justdirethings$stuck();
        // GT consumers have negative EU/t. Never speed generator fuel consumption or battery infrastructure.
        return b.getEUtForDamageCalc() < 0;
    }

    /** Called in the entity phase, before the tile phase of this world tick. */
    public static void offer(TileEntity tile, int rate) {
        IMetaTileEntity machine = target(tile);
        if (machine == null || !working(machine)) return;
        Receiver receiver = (Receiver) machine;
        Pending pending = receiver.justdirethings$getGrant();
        if (pending == null) {
            pending = new Pending();
            receiver.justdirethings$setGrant(pending);
        }
        if (pending.slices != null) pending.slices.clear();
        pending.grant.offer(tile.getWorld().getTotalWorldTime(), machine.getBaseMetaTileEntity().getTimer(), rate);
    }

    private static int collect(IMetaTileEntity machine, Pending p) {
        IGregTechTileEntity t = machine.getBaseMetaTileEntity();
        if (!(t instanceof TileEntity) || ((TileEntity) t).getWorld() == null) return 0;
        int extra = p.grant.take(((TileEntity) t).getWorld().getTotalWorldTime(), t.getTimer());
        return extra > 0 && PortConfig.enableGregTechTimeWand && t.getMetaTileEntity() == machine
            && t.isAllowedToWork() ? extra : 0;
    }

    public static void paidBasic(MTEBasicMachine m) {
        Pending p = ((Receiver)m).justdirethings$getGrant();
        if (p == null || !p.grant.pending()) return;
        int extra = collect(m, p);
        if (extra > 0 && !m.mStuttering && m.mEUt > 0)
            m.mProgresstime = TimeGrant.beforeIncrement(m.mProgresstime, m.mMaxProgresstime, extra);
    }

    public static void furnace(MTEBrickedBlastFurnace m) {
        Pending p = ((Receiver)m).justdirethings$getGrant();
        if (p == null || !p.grant.pending()) return;
        int extra = collect(m, p);
        if (extra > 0 && m.mMachine)
            m.mProgresstime = TimeGrant.beforeIncrement(m.mProgresstime, m.mMaxProgresstime, extra);
    }

    /** Track the slices actually visited by GT. Don't invoke tick/start or touch its input and output buses. */
    public static void visited(MTEAdvAssLine m, Slice slice) {
        Pending p = ((Receiver)m).justdirethings$getGrant();
        if (p == null || !p.grant.pending()) return;
        if (p.slices == null) p.slices = new ArrayList<>();
        p.slices.add(slice);
    }

    /** Called only after onRunningTick returned true and GT did not stop the machine. */
    public static void paidMulti(MTEMultiBlockBase m) {
        Pending p = ((Receiver)m).justdirethings$getGrant();
        if (p == null || !p.grant.pending()) return;
        int extra = collect(m, p);
        if (extra <= 0 || !m.mMachine || m.mMaxProgresstime <= 1) return;
        if (m instanceof MTEAdvAssLine) {
            if (p.slices != null && !((Assembly)m).justdirethings$stuck() && m.getEUtForDamageCalc() < 0)
                for (Slice slice : p.slices) slice.justdirethings$shorten(extra);
        } else if (m instanceof MTEResearchStation) {
            MTEResearchStation station = (MTEResearchStation) m;
            Computation data = (Computation) m;
            station.computationRemaining = TimeGrant.research(station.computationRemaining,
                data.justdirethings$available(), data.justdirethings$required(), extra);
        } else if (!(m instanceof TTMultiblockBase) && m.getEUtForDamageCalc() < 0) {
            m.mProgresstime = TimeGrant.beforeIncrement(m.mProgresstime, m.mMaxProgresstime, extra);
        }
    }
}
