// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.integration;

import java.util.List;

import com.gtnewhorizon.cropsnh.api.BlockWithMeta;
import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.CropsNHSoilTypes;
import com.gtnewhorizon.cropsnh.api.ICropStickTile;

import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.goo.SoilBlock;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Loaded only with CropsNH. Its soil registry, growth requirements and harvest own the crop. */
public final class CropsNH {
    private CropsNH() {}

    public static void register() {
        for (SoilBlock soil : Gear.SOIL)
            CropsNHSoilTypes.farmland.registerBlock(new BlockWithMeta(soil));
        SoilBlock.cropSticks = CropsNHItemList.cropSticks.getBlock();
        JustDireThings.log.info("[JDT] Registered all four goo soils with CropsNH");
    }

    public static void process(World world, int x, int y, int z, int tier, boolean grow) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof ICropStickTile) || tile.isInvalid()) return;
        ICropStickTile stick = (ICropStickTile)tile;
        if (!stick.hasCrop() || stick.isCrossCrop() || stick.hasWeed() || stick.isSick()) return;
        // Only grant growth on a moist soil random tick. Do not tick empty breeding sticks
        // or call the whole tile's update method (which includes its own timers).
        for (int i = 0; grow && i < tier && !stick.isMature(); i++) {
            if (!stick.canGrow()) return;
            stick.onGrowthTick();
            if (tile.isInvalid() || !stick.hasCrop() || stick.hasWeed() || stick.isSick()) return;
        }
        if (tier < 2 || !stick.isMature() || !stick.canHarvest()) return;
        if (!WorldAccess.mayBreak(world, x, y, z, SoilBlock.cropSticks, world.getBlockMetadata(x, y, z),
            WorldAccess.actor(world, x, y - 1, z)) || tile.isInvalid() || world.getTileEntity(x, y, z) != tile) return;
        // harvest resets growth itself, keeps the seed's stats, and may legitimately yield no drops.
        List<ItemStack> drops = stick.harvest(1.0);
        tile.markDirty();
        if (drops != null) for (ItemStack drop : drops)
            SoilBlock.dropHarvest(world, x, y, z, drop);
    }
}
