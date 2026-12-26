package dev.jdtgtnh.goo;

import java.util.ArrayList;
import java.util.Random;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.integration.CropsNH;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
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
    @Override public boolean hasTileEntity(int meta) { return tier >= 2; }
    @Override public TileEntity createTileEntity(World world, int meta) { return tier >= 2 ? new Plot() : null; }

    /** No inventory. A short poll watches maturity independently of random growth ticks. */
    public static final class Plot extends TileEntity {
        private int wait;
        private NBTTagList legacy;

        @Override public void updateEntity() {
            if (worldObj==null || worldObj.isRemote || isInvalid() || --wait>0) return;
            Block block=getBlockType();
            if (!(block instanceof SoilBlock)) return;
            if (legacy!=null) releaseOldDrops();
            SoilBlock soil=(SoilBlock)block;
            wait=1 << (4-soil.tier);
            soil.process(worldObj,xCoord,yCoord,zCoord,false);
        }
        // Reuse the existing tile id. Empty old HV/EV storage once, after loading the world.
        // If the chunk saves before the first tick, preserve the pending drops in that save.
        @Override public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            legacy=tag.hasKey("contents",9) ? (NBTTagList)tag.getTagList("contents",10).copy() : null;
        }
        @Override public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            if (legacy!=null) tag.setTag("contents",legacy.copy());
            else tag.removeTag("contents");
        }
        void releaseOldDrops() {
            if (legacy==null || worldObj==null || worldObj.isRemote) return;
            NBTTagList old=legacy;
            legacy=null;
            for (int i=0;i<old.tagCount();i++) {
                NBTTagCompound entry=old.getCompoundTagAt(i);
                ItemStack stack=ItemStack.loadItemStackFromNBT(entry);
                if (stack!=null && stack.stackSize>0 && !spawnHarvest(worldObj,xCoord,yCoord+1,zCoord,stack)) {
                    // A cancelled EntityJoinWorldEvent must not silently consume a legacy slot.
                    if (legacy==null) legacy=new NBTTagList();
                    legacy.appendTag(entry);
                }
            }
            markDirty();
        }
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
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbor) {
        if (!w.isRemote && tier==2) w.getTileEntity(x,y,z); // Also initializes pre-alpha.4 MV plots.
    }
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
        if (tier==2) w.getTileEntity(x,y,z);
        if (moisture==7) process(w,x,y,z,true);
    }

    private void process(World w,int x,int y,int z,boolean grow) {
        int cy=y+1;
        Block crop=w.getBlock(x,cy,z);
        if (crop==Blocks.air) return;
        if (crop==cropSticks) {
            CropsNH.process(w,x,cy,z,tier,grow);
            return;
        }
        if (!(crop instanceof BlockCrops) || crop.hasTileEntity(w.getBlockMetadata(x, cy, z))) return;
        for (int i = 0; grow && i < tier && w.getBlockMetadata(x, cy, z) < 7; ++i) {
            crop.updateTick(w, x, cy, z, w.rand);
            if (w.getBlock(x, cy, z) != crop) return;
        }
        if (tier < 2 || w.getBlockMetadata(x, cy, z) != 7) return;
        if (!WorldAccess.mayBreak(w, x, cy, z, crop, 7, WorldAccess.actor(w, x, y, z))) return;
        ArrayList<ItemStack> drops = crop.getDrops(w, x, cy, z, 7, 0);
        Item seed = crop.getItemDropped(0, w.rand, 0);
        ItemStack retained = null;
        for (ItemStack stack : drops) if (stack != null && stack.getItem() == seed && stack.stackSize > 0) {
            retained = stack;
            break;
        }
        if (retained == null || !w.setBlockMetadataWithNotify(x, cy, z, 0, 3)) return;
        retained.stackSize--;
        for (ItemStack drop : drops) dropHarvest(w, x, cy, z, drop);
    }

    // EntityItem normally kicks stacks sideways, off the edge of an elevated farm.
    // Use crop coordinates for both fresh harvests and the one-time legacy spill.
    public static void dropHarvest(World world, int x, int y, int z, ItemStack stack) {
        if (world.isRemote || stack == null || stack.stackSize <= 0) return;
        spawnHarvest(world,x,y,z,stack);
    }
    private static boolean spawnHarvest(World world,int x,int y,int z,ItemStack stack) {
        EntityItem entity = new EntityItem(world, x + 0.5, y + 0.25, z + 0.5, stack);
        entity.motionX = entity.motionY = entity.motionZ = 0;
        entity.delayBeforeCanPickup = 10;
        return world.spawnEntityInWorld(entity);
    }

    public static Block cropSticks;

    @Override public void breakBlock(World w, int x, int y, int z, Block old, int meta) {
        if (tier>=2) {
            TileEntity plot=w.getTileEntity(x,y,z);
            if (plot instanceof Plot) ((Plot)plot).releaseOldDrops();
        }
        super.breakBlock(w, x, y, z, old, meta);
    }
}
