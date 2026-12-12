package dev.jdtgtnh.goo;

import java.util.ArrayList;
import java.util.List;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

public final class FeedItem extends Item {
    @SideOnly(Side.CLIENT) private IIcon[] icons;
    private final List<ItemStack> ingredients = new ArrayList<>();
    public FeedItem() { setHasSubtypes(true); }

    public void registerFood(Object input) {
        if (input instanceof Block) ingredients.add(new ItemStack((Block)input));
        else if (input instanceof Item) ingredients.add(new ItemStack((Item)input));
        else ingredients.add(((ItemStack)input).copy());
    }

    // Otherwise vanilla will throw the pearl, eat the fruit or place a block of soul sand.
    public boolean isIngredient(ItemStack stack) {
        for (ItemStack food : ingredients) if (food.isItemEqual(stack)) return true;
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(stack)) {
            String name = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            for (String plate : Content.PLATES) if (plate.equals(name)) return true;
        }
        return false;
    }

    @Override public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + (stack.getMetadata() + 1);
    }

    @Override @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister registry) {
        icons = new IIcon[4];
        for (int i = 0; i < 4; i++) icons[i] = dev.jdtgtnh.client.FeedSprite.register(registry, i);
    }

    @Override @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) { return icons[meta >= 0 && meta < 4 ? meta : 0]; }

    @Override @SideOnly(Side.CLIENT) @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item item, CreativeTabs tab, List result) {
        for (int i = 0; i < 4; i++) result.add(new ItemStack(item, 1, i));
    }

    @Override @SideOnly(Side.CLIENT) @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        int n = stack.getMetadata();
        if (n >= 0 && n < 4) {
            String goo = new ItemStack(Content.goo[n]).getDisplayName();
            lines.add(StatCollector.translateToLocalFormatted("jdt.feed.help", goo));
            lines.add("§7" + StatCollector.translateToLocal("jdt.feed.recipe." + (n + 1)));
        }
    }
}
