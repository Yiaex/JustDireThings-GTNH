package dev.jdtgtnh.goo;

import java.util.ArrayList;
import java.util.Random;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.world.InventoryTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

public final class SoilBlock extends BlockFarmland {
    private final int tier;
    @SideOnly(Side.CLIENT) private IIcon dry, wet;
    public SoilBlock(int tier) {
        this.tier = tier;
        setHardness(0.8F);
        setStepSound(soundTypeGravel);
    }
    @Override public boolean hasTileEntity(int meta) { return tier >= 3; }
    @Override public TileEntity createTileEntity(World world, int meta) { return tier >= 3 ? new Storage() : null; }
    public static final class Storage extends InventoryTile {
        public Storage() { super(9); }
        @Override public boolean canUpdate() { return false; }
        @Override public boolean isItemValidForSlot(int slot, ItemStack stack) { return false; }
    }

    @Override @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        blockIcon = r.registerIcon(Content.blockPath("goosoilside_tier" + tier));
        dry = r.registerIcon(Content.blockPath("goofarmland_tier" + tier));
        wet = r.registerIcon(Content.blockPath("goofarmland_tier" + tier + "_moist"));
    }

    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int face, int meta) {
        if (face == 0) return Blocks.dirt.getIcon(0, 0);
        return face == 1 ? (meta > 0 ? wet : dry) : blockIcon;
    }
    /** Forge's Crop fallback tests identity with Blocks.farmland, even for subclasses. */
    @Override public boolean canSustainPlant(IBlockAccess world, int x, int y, int z,
        ForgeDirection side, IPlantable plant) {
        return side == ForgeDirection.UP && plant != null &&
            (plant.getPlantType(world, x, y + 1, z) == EnumPlantType.Crop ||
                super.canSustainPlant(world, x, y, z, side, plant));
    }
    @Override public boolean isFertile(World w, int x, int y, int z) { return w.getBlockMetadata(x, y, z) == 7; }
    @Override public void onFallenUpon(World w, int x, int y, int z, Entity entity, float fall) {}
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbor) {}
    @Override public Item getItemDropped(int meta, Random r, int fortune) { return Item.getItemFromBlock(this); }
    @Override public Item getItem(World w, int x, int y, int z) { return Item.getItemFromBlock(this); }

    private boolean hydrated(World w, int x, int y, int z) {
        if (w.isRainingAt(x, y + 1, z)) return true;
        for (int xx = x - 4; xx <= x + 4; xx++) for (int zz = z - 4; zz <= z + 4; zz++) {
            if (w.blockExists(xx, y, zz) && (w.getBlock(xx, y, zz).getMaterial() == Material.water
                || w.getBlock(xx, y + 1, zz).getMaterial() == Material.water)) return true;
        }
        return false;
    }

    @Override public void updateTick(World w, int x, int y, int z, Random rng) {
        if (w.isRemote) return;
        int old = w.getBlockMetadata(x, y, z);
        int moisture = hydrated(w, x, y, z) ? 7 : Math.max(0, old - 1);
        if (old != moisture) w.setBlockMetadataWithNotify(x, y, z, moisture, 2);
        if (moisture != 7) return;
        int cy = y + 1;
        Block crop = w.getBlock(x, cy, z);
        if (!(crop instanceof BlockCrops) || crop.hasTileEntity(w.getBlockMetadata(x, cy, z))) return;
        for (int i = 0; i < tier && w.getBlockMetadata(x, cy, z) < 7; ++i) {
            crop.updateTick(w, x, cy, z, rng);
            if (w.getBlock(x, cy, z) != crop) return;
        }
        if (tier < 2 || w.getBlockMetadata(x, cy, z) != 7) return;
        if (!WorldAccess.mayBreak(w, x, cy, z, crop, 7, WorldAccess.actor(w, x, y, z))) return;
        ArrayList<ItemStack> drops = crop.getDrops(w, x, cy, z, 7, 0);
        Item seed = crop.getItemDropped(0, rng, 0);
        ItemStack retained = null;
        for (ItemStack stack : drops) if (stack != null && stack.getItem() == seed && stack.stackSize > 0) {
            retained = stack;
            break;
        }
        if (retained == null || !w.setBlockMetadataWithNotify(x, cy, z, 0, 3)) return;
        retained.stackSize--;
        TileEntity storage = w.getTileEntity(x, y, z);
        for (ItemStack drop : drops) {
            ItemStack rest = storage instanceof Storage ? InventoryTile.put((Storage) storage, drop, false) : drop;
            InventoryTile.drop(w, x + 0.5, cy + 0.25, z + 0.5, rest);
        }
    }

    @Override public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side,
        float a, float b, float c) {
        if (tier < 3 || p.getHeldItem() != null || !p.isSneaking()) return false;
        TileEntity tile = w.getTileEntity(x, y, z);
        if (!w.isRemote && tile instanceof Storage && w.canMineBlock(p, x, y, z)) p.displayGUIChest((Storage) tile);
        return true;
    }
    @Override public void breakBlock(World w, int x, int y, int z, Block old, int meta) {
        TileEntity storage = w.getTileEntity(x, y, z);
        if (storage instanceof Storage) ((Storage) storage).spill();
        super.breakBlock(w, x, y, z, old, meta);
    }
}
