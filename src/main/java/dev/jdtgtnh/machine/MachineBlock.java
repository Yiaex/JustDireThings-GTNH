package dev.jdtgtnh.machine;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class MachineBlock extends Block {
    public final MachineKind kind;
    @SideOnly(Side.CLIENT) private IIcon top, bottom, active;

    MachineBlock(MachineKind kind) {
        super(Material.iron);
        this.kind = kind;
        // Block calls isOpaqueCube() before the subclass has a kind. Undo the cached
        // full-cube lighting for the multipart models, which sample light inside this cell.
        if (model()) {
            fullBlock = false;
            setLightOpacity(0);
        }
        setHardness(3F);
        setResistance(8F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
    }

    private boolean model() {
        return kind!=null && (kind.generator() || kind==MachineKind.XP || kind==MachineKind.TRANSMITTER || kind==MachineKind.COLLECTOR);
    }
    @Override public int getRenderType(){return model()?dev.jdtgtnh.JustDireThings.proxy.modelId:0;}
    @Override public boolean isOpaqueCube(){return !model();}
    @Override public boolean renderAsNormalBlock(){return !model();}
    @Override public boolean hasTileEntity(int meta) { return true; }
    @Override public TileEntity createTileEntity(World world, int meta) { return new MachineTile(kind); }

    @Override @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        String name = Content.blockPath(kind.id);
        if (kind.directional()) {
            blockIcon = reg.registerIcon(name + "_side");
            top = reg.registerIcon(name + "_top");
            bottom = reg.registerIcon(name + "_bottom");
            active = kind.group() == 0 ? reg.registerIcon(name + "_top_active") : top;
        } else {
            blockIcon = bottom = top = reg.registerIcon(name);
            active = kind == MachineKind.XP || kind == MachineKind.TRANSMITTER ? reg.registerIcon(name + "_animation") : top;
        }
    }
    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        int face = world.getBlockMetadata(x, y, z) & 7;
        if (side == face) {
            MachineTile tile = at(world, x, y, z);
            return tile != null && tile.lit ? active : top;
        }
        return side == (face ^ 1) ? bottom : blockIcon;
    }

    public static MachineTile at(IBlockAccess world, int x, int y, int z) {
        TileEntity t = world.getTileEntity(x, y, z);
        return t instanceof MachineTile ? (MachineTile)t : null;
    }
    @Override public int onBlockPlaced(World w, int x, int y, int z, int side, float a, float b, float c, int meta) {
        if (kind == MachineKind.COLLECTOR) return side >= 0 && side < 6 ? side : 1;
        return super.onBlockPlaced(w, x, y, z, side, a, b, c, meta);
    }
    @Override public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        // A sneak-click is required on most chests. It must not invert this attachment.
        if (kind != MachineKind.COLLECTOR) {
            int face = BlockPistonBase.determineOrientation(w, x, y, z, placer);
            if (placer.isSneaking()) face ^= 1;
            w.setBlockMetadataWithNotify(x, y, z, face, 3);
        }
        MachineTile t = at(w, x, y, z);
        if (t == null || w.isRemote) return;
        if (placer instanceof EntityPlayer) t.owner = placer.getUniqueID();
        if (kind==MachineKind.HOLDER) t.settings.displayPlayer=true;
        if (stack.hasTagCompound()) t.settings.load(kind, stack.getTagCompound().getCompoundTag("JdtSettings"), true);
        t.sync();
    }

    @Override public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
            int side, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof MachineTool) return false;
        if (world.isRemote) return true;
        MachineTile tile = at(world, x, y, z);
        if (tile == null || !tile.canConfigure(player)) return true;
        if (Paradox.absorb(tile,player)) return true;
        if (kind.tank > 0 && held != null && TankIO.transfer(tile, player, held)) return true;
        if (kind == MachineKind.HOLDER && player.isSneaking()) {
            tile.swapInventory(player);
            return true;
        }
        player.openGui(JustDireThings.instance, 0, world, x, y, z);
        return true;
    }

    @Override public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        return axis != ForgeDirection.UNKNOWN && world.setBlockMetadataWithNotify(x, y, z, axis.ordinal(), 3);
    }
    @Override public boolean canProvidePower() { return kind.sensor(); }
    @Override public int isProvidingStrongPower(IBlockAccess world,int x,int y,int z,int side) {
        MachineTile tile=at(world,x,y,z);
        return kind.sensor() && tile!=null && tile.settings.strong?tile.signal:0;
    }
    @Override public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
        MachineTile tile = at(world, x, y, z);
        return tile == null || !kind.sensor() ? 0 : tile.signal;
    }
    @Override public boolean hasComparatorInputOverride() { return true; }
    @Override public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        MachineTile t = at(w, x, y, z);
        if (t == null) return 0;
        if (kind.sensor()) return t.signal;
        if (kind.tank > 0) return (int)(15L * t.tank.getFluidAmount() / kind.tank);
        if (kind.capacity > 0) return 15 * t.rf / kind.capacity;
        return t.getSizeInventory() == 0 ? 0 : net.minecraft.inventory.Container.calcRedstoneFromInventory(t);
    }
    @Override public void breakBlock(World w, int x, int y, int z, Block old, int meta) {
        MachineTile tile = at(w, x, y, z);
        if (tile != null) {
            tile.spill();
            tile.unlink();
        }
        super.breakBlock(w, x, y, z, old, meta);
        if (kind.sensor()) w.notifyBlocksOfNeighborChange(x, y, z, this);
    }
}
