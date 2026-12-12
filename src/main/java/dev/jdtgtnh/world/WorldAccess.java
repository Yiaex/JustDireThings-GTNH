package dev.jdtgtnh.world;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

/** Claims can veto both removal and placement. Only used on simple, inventory-free blocks. */
public final class WorldAccess {
    private static final GameProfile PROFILE = new GameProfile(
        UUID.fromString("39cf8ba8-cb34-4d02-964e-2e0693ded77d"), "[JDT]");
    private WorldAccess() {}

    public static boolean loaded(World world, int x, int y, int z) {
        return y >= 0 && y < world.getHeight() && world.blockExists(x, y, z);
    }

    public static FakePlayer actor(World world, int x, int y, int z) {
        FakePlayer actor = FakePlayerFactory.get((WorldServer) world, PROFILE);
        actor.worldObj = world;
        actor.dimension = world.provider.dimensionId;
        actor.setPosition(x + 0.5, y + 0.5, z + 0.5);
        return actor;
    }

    public static boolean mayBreak(World world, int x, int y, int z, Block block, int meta, FakePlayer actor) {
        return world.canMineBlock(actor, x, y, z)
            && !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x, y, z, world, block, meta, actor))
            && world.getBlock(x, y, z) == block && world.getBlockMetadata(x, y, z) == meta;
    }

    public static boolean replace(World world, int x, int y, int z, Block from, int meta, Block to, int targetMeta) {
        if (!(world instanceof WorldServer) || !loaded(world, x, y, z) || from == to
            || from.hasTileEntity(meta) || world.getTileEntity(x, y, z) != null
            || world.getBlock(x, y, z) != from || world.getBlockMetadata(x, y, z) != meta) return false;
        FakePlayer actor = actor(world, x, y, z);
        if (!mayBreak(world, x, y, z, from, meta, actor)) return false;
        BlockSnapshot old = BlockSnapshot.getBlockSnapshot(world, x, y, z, 2);
        if (!world.setBlock(x, y, z, to, targetMeta, 2)) return false;
        if (ForgeEventFactory.onPlayerBlockPlace(actor, old, ForgeDirection.UNKNOWN).isCanceled()) {
            old.restore(true, false);
            return false;
        }
        world.notifyBlockChange(x, y, z, from);
        return true;
    }
}
