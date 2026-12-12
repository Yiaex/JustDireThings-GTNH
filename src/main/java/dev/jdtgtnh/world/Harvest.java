package dev.jdtgtnh.world;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

public final class Harvest {
    private Harvest() {}
    /** Equivalent to a survival harvest without sending packets to a fake connection. */
    public static boolean breakOne(EntityPlayer player, World world, int x, int y, int z, boolean simpleOnly) {
        if (!WorldAccess.loaded(world,x,y,z) || world.isRemote) return false;
        Block block = world.getBlock(x,y,z);
        int meta = world.getBlockMetadata(x,y,z);
        if (block.isAir(world,x,y,z) || block.getBlockHardness(world,x,y,z) < 0 || block.getMaterial().isLiquid()
                || simpleOnly && (block.hasTileEntity(meta) || world.getTileEntity(x,y,z) != null)
                || !world.canMineBlock(player,x,y,z) || !player.canPlayerEdit(x,y,z,1,player.getHeldItem())) return false;
        boolean creative = player.capabilities.isCreativeMode;
        if (!creative && !block.canHarvestBlock(player,meta)) return false;
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(x,y,z,world,block,meta,player);
        if (MinecraftForge.EVENT_BUS.post(event) || world.getBlock(x,y,z) != block || world.getBlockMetadata(x,y,z) != meta) return false;
        ItemStack tool = player.getHeldItem();
        block.onBlockHarvested(world,x,y,z,meta,player);
        if (!block.removedByPlayer(world,player,x,y,z,!creative)) return false;
        block.onBlockDestroyedByPlayer(world,x,y,z,meta);
        if (!creative) {
            block.harvestBlock(world,player,x,y,z,meta);
            if (tool != null) {
                tool.onBlockDestroyed(world,block,x,y,z,player);
                if (tool.stackSize <= 0 && player.getHeldItem() == tool) player.destroyCurrentEquippedItem();
            }
            if (event.getExpToDrop() > 0) block.dropXpOnBlockBreak(world,x,y,z,event.getExpToDrop());
        }
        world.playAuxSFX(2001,x,y,z,Block.getIdFromBlock(block) | meta << 12);
        return true;
    }
}
