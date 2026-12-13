// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.time;

import java.util.Locale;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.machine.MachineTile;
import ic2.core.block.machine.tileentity.TileEntityBlastFurnace;
import ic2.core.block.machine.tileentity.TileEntityInduction;
import ic2.core.block.machine.tileentity.TileEntityIronFurnace;
import ic2.core.block.machine.tileentity.TileEntityStandardMachine;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.IFluidBlock;

/** Equivalent of JDT's ticker / random-tick check, with a separate GT processing path. */
public final class WandTargets {
    private WandTargets() {}

    public enum Mode { NONE, GT, TILE, RANDOM }

    // Forge 1.7 can report canUpdate() even for the empty TileEntity implementation.
    // Resolve the declaring class once, in either an MCP or a reobfuscated installation.
    private static final ClassValue<Boolean> TICKS = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(Class<?> type) {
            try {
                for (String method : new String[] {"updateEntity", "func_145845_h"}) {
                    try {
                        if (type.getMethod(method).getDeclaringClass() != TileEntity.class) return true;
                    } catch (NoSuchMethodException absent) { /* Other mapping. */ }
                }
                return false;
            } catch (LinkageError | SecurityException cannotInspectOptionalAPI) {
                // Some legacy modded tiles expose signatures from absent optional mods.
                return true;
            }
        }
    };

    // IC2 experimental registers its own tick list in onLoaded(). Its final canUpdate()
    // always returns false even for an active machine. Only process machines are eligible.
    static boolean ticks(TileEntity t) {
        return t.canUpdate() && TICKS.get(t.getClass()) || t instanceof TileEntityIronFurnace
            || t instanceof TileEntityStandardMachine || t instanceof TileEntityInduction
            || t instanceof TileEntityBlastFurnace;
    }

    public static Mode mode(Block block, TileEntity tile) {
        if (block == null || block == Blocks.air || block.getMaterial().isLiquid() || block instanceof IFluidBlock
            || tile != null && tile.isInvalid()) return Mode.NONE;
        if (!PortConfig.timeDenyBlocks.isEmpty()) {
            String id = Block.blockRegistry.getNameForObject(block);
            if (id != null && PortConfig.timeDenyBlocks.contains(id.toLowerCase(Locale.ROOT))) return Mode.NONE;
        }
        // A rejected GT tile must never fall through to the generic ticker.
        if (GtTime.isGT(tile)) return GtTime.target(tile) == null ? Mode.NONE : Mode.GT;
        if (block instanceof dev.jdtgtnh.goo.SoilBlock) return Mode.RANDOM;
        if (tile != null) {
            if (tile instanceof MachineTile) {
                MachineKind k = ((MachineTile)tile).kind;
                if (k == null || k.swapper() || k == MachineKind.PARADOX || k == MachineKind.HOLDER
                    || k == MachineKind.ACCESSOR) return Mode.NONE;
            }
            String type = tile.getClass().getName();
            if (type.startsWith("gregtech.") || type.startsWith("gtPlusPlus.") || type.startsWith("tectech.")
                || type.startsWith("appeng.") || type.startsWith("ae2stuff.") || type.startsWith("codechicken.chunkloader.")
                || tile instanceof appeng.api.networking.IGridHost
                || block == Blocks.command_block || block == Blocks.piston_extension) return Mode.NONE;

            if (ticks(tile)) {
                // Client-only lid / page animations have no processing to advance.
                Class<?> c = tile.getClass();
                if (c == net.minecraft.tileentity.TileEntityChest.class || c == net.minecraft.tileentity.TileEntityEnderChest.class
                    || c == net.minecraft.tileentity.TileEntityEnchantmentTable.class) return Mode.NONE;
                return Mode.TILE;
            }
        }
        return block.getTickRandomly() ? Mode.RANDOM : Mode.NONE;
    }

    /** Some furnace mods exchange the lit/unlit block instance but retain the very same tile.
     *  A different tile, even the same model, must never inherit the effect.
     */
    static boolean sameBlock(Block target, Block now, TileEntity bound, TileEntity current) {
        return target == now || target != null && now != null && bound != null && bound == current
            && target.getClass() == now.getClass() && !GtTime.isGT(bound);
    }
}
