package dev.jdtgtnh.goo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.core.GooProcess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class GooBlock extends Block {
    public final int tier;
    @SideOnly(Side.CLIENT) private IIcon live;

    public GooBlock(int tier) {
        super(Material.clay);
        this.tier = tier;
        setHardness(1.2F);
        setResistance(2F);
        setStepSound(dev.jdtgtnh.JdtSounds.FUNGUS);
    }


    @Override public boolean hasTileEntity(int meta) { return true; }
    @Override public TileEntity createTileEntity(World world, int meta) { return new GooTile(); }

    @Override @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        String tex = Content.blockPath("gooblock_tier" + tier);
        blockIcon = register.registerIcon(tex + "_dead");
        live = register.registerIcon(tex);
    }

    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess access, int x, int y, int z, int side) {
        TileEntity tile = access.getTileEntity(x, y, z);
        return tile instanceof GooTile && ((GooTile) tile).process().alive() ? live : blockIcon;
    }

    private ChatComponentTranslation feedName() {
        ItemStack food = new ItemStack(Content.feed, 1, tier - 1);
        return new ChatComponentTranslation(Content.feed.getUnlocalizedName(food) + ".name");
    }

    @Override public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
            int side, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof GooTile)) return false;
        GooTile goo = (GooTile) tile;
        ItemStack held = player.getHeldItem();
        if (held == null) {
            if (!world.isRemote) {
                GooProcess p = goo.process();
                int running = 0;
                int next = Integer.MAX_VALUE;
                for (int face = 0; face < 6; ++face) {
                    if (p.job(face) != null) {
                        running++;
                        next = Math.min(next, p.remaining(face));
                    }
                }
                int seconds = next == Integer.MAX_VALUE ? 0 : (int) Math.ceil(next / (20.0 * GooProcess.speed(tier)));
                player.addChatComponentMessage(new ChatComponentTranslation(p.alive() ? "jdt.goo.active" : "jdt.goo.dormant",
                    Content.STAGES[tier - 1], running, seconds));
            }
            return true;
        }
        if (held.getItem() != Content.feed) {
            if (player.isSneaking() || !Content.feed.isIngredient(held)) return false;
            if (!world.isRemote) player.addChatComponentMessage(
                new ChatComponentTranslation("jdt.feed.ingredient", feedName()));
            return true;
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, side, held)) {
            if (goo.feed(held, player.capabilities.isCreativeMode)) {
                if (held.stackSize <= 0) player.destroyCurrentEquippedItem();
                player.inventory.markDirty();
            } else if (held.getMetadata() != tier - 1) {
                player.addChatComponentMessage(new ChatComponentTranslation("jdt.feed.wrong", feedName()));
            }
        }
        return true;
    }
}
