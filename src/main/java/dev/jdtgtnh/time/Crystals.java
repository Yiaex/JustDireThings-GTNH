package dev.jdtgtnh.time;

import java.util.Random;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class Crystals {
    public static final Block[] BUDS = new Block[4];
    private Crystals() {}

    public static void register() {
        Content.item("time_crystal", new Fluids.Reagent(), "time_crystal_shard");
        Content.block("time_crystal_block", new Block(Material.glass) {})
            .setHardness(2F).setStepSound(Block.soundTypeGlass).setLightLevel(0.45F);
        Content.block("time_crystal_budding_block", new Budding());
        String[] suffixes = {"_small", "_medium", "_large", ""};
        for (int i = 0; i < 4; i++) BUDS[i] = Content.block("time_crystal_cluster" + suffixes[i], new Bud(i));
    }

    public static final class Budding extends Block {
        @SideOnly(Side.CLIENT) private IIcon[] icons;
        public Budding() {
            super(Material.rock);
            setHardness(2F);
            setTickRandomly(true);
            setStepSound(soundTypeGlass);
            setLightLevel(0.5F);
        }

        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister registry) {
            icons = new IIcon[4];
            String path = Content.blockPath("time_crystal_budding_block");
            for (int i = 0; i < 3; i++) icons[i] = registry.registerIcon(path + "_state_" + i);
            blockIcon = icons[3] = registry.registerIcon(path);
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side, int meta) { return icons[meta & 3]; }
        @Override public int quantityDropped(Random random) { return 0; }
        @Override public boolean canSilkHarvest(World w, EntityPlayer p, int x, int y, int z, int meta) { return false; }

        @Override public void updateTick(World world, int x, int y, int z, Random rng) {
            if (world.isRemote || world.getBlock(x, y, z) != this) return;
            int stage = world.getBlockMetadata(x, y, z);
            int dimension = world.provider.dimensionId;
            if (stage == 0 && dimension != -1 && dimension != 1 || stage == 1 && dimension == -1
                || stage == 2 && dimension == 1) {
                world.setBlockMetadataWithNotify(x, y, z, stage + 1, 3);
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.orb", 0.6F, 0.6F + 0.3F * stage);
                return;
            }
            if (stage != 3 || rng.nextInt(5) != 0) return;
            int face = rng.nextInt(6);
            ForgeDirection dir = ForgeDirection.VALID_DIRECTIONS[face];
            int bx = x + dir.offsetX, by = y + dir.offsetY, bz = z + dir.offsetZ;
            if (!WorldAccess.loaded(world, bx, by, bz)) return;
            Block b = world.getBlock(bx, by, bz);
            int meta = world.getBlockMetadata(bx, by, bz);
            int next;
            if (b == Blocks.air) next = 0;
            else if (b instanceof Bud && meta == face && ((Bud) b).age < 3) next = ((Bud) b).age + 1;
            else return;
            if (WorldAccess.replace(world, bx, by, bz, b, meta, BUDS[next], face) && rng.nextFloat() < 0.05F) {
                world.setBlockMetadataWithNotify(x, y, z, 0, 3);
            }
        }
    }

    public static final class Bud extends Block {
        public final int age;
        Bud(int age) {
            super(Material.glass);
            this.age = age;
            setHardness(1.5F);
            setLightLevel(0.25F + 0.12F * age);
            setStepSound(soundTypeGlass);
            setBlockBounds(0.15F, 0F, 0.15F, 0.85F, 0.4F + 0.18F * age, 0.85F);
        }
        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return dev.jdtgtnh.JustDireThings.proxy.modelId; }
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
        @Override public boolean canSilkHarvest(World w, EntityPlayer p, int x, int y, int z, int meta) { return true; }
        @Override public int quantityDropped(Random random) { return age == 3 ? 1 : 0; }
        @Override public Item getItemDropped(int meta, Random random, int fortune) {
            return age == 3 ? Content.find("time_crystal") : null;
        }
        @Override public int onBlockPlaced(World w, int x, int y, int z, int side, float a, float b, float c, int m) {
            return side;
        }
        @Override public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbor) {
            if (w.isRemote) return;
            int side = w.getBlockMetadata(x, y, z);
            ForgeDirection dir = ForgeDirection.getOrientation(side);
            int bx = x - dir.offsetX, by = y - dir.offsetY, bz = z - dir.offsetZ;
            if (!WorldAccess.loaded(w, bx, by, bz)) return;
            if (!w.isSideSolid(bx, by, bz, dir)) {
                dropBlockAsItem(w, x, y, z, side, 0);
                w.setBlockToAir(x, y, z);
            }
        }
    }
}
