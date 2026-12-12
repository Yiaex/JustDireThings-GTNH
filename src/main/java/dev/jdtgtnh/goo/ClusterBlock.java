package dev.jdtgtnh.goo;

import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class ClusterBlock extends Block {
    private final Item drop;
    public ClusterBlock(Item drop) {
        super(Material.rock);
        this.drop = drop;
        setHardness(3F);
        setResistance(5F);
        setHarvestLevel("pickaxe", 1);
    }

    @Override public int getRenderType(){return dev.jdtgtnh.JustDireThings.proxy.modelId;}
    @Override public boolean isOpaqueCube(){return false;}
    @Override public boolean renderAsNormalBlock(){return false;}
    @Override public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int meta) {
        return true;
    }
    @Override public Item getItemDropped(int meta, Random rng, int fortune) { return drop; }
    @Override public int quantityDropped(Random rng) { return 3 + rng.nextInt(2); }
    @Override public int quantityDroppedWithBonus(int fortune, Random rng) { return quantityDropped(rng); }
    @Override public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>(1);
        drops.add(new ItemStack(drop, quantityDropped(world.rand), 0));
        return drops;
    }
}
