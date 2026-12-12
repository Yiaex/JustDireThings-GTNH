package dev.jdtgtnh.goo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

/** Render-only block. Metadata matches the 12 generated JDT goopatternblock models. */
public final class PatternBlock extends Block {
    @SideOnly(Side.CLIENT) private IIcon[] sides;
    @SideOnly(Side.CLIENT) private IIcon empty,full,cap;
    public PatternBlock(){super(Material.glass);setHardness(0);}
    @Override public boolean isOpaqueCube(){return false;}
    @Override public int quantityDropped(java.util.Random r){return 0;}
    @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
        String folder=Content.blockPath("goopatterns/");
        empty=r.registerIcon(folder+"goorender_blank");
        full=r.registerIcon(folder+"goorender_full");
        cap=r.registerIcon(folder+"goopatterblock_top");
        sides=new IIcon[9];
        for (int i=0;i<9;i++)sides[i]=r.registerIcon(folder+"goorender_side"+i);
        blockIcon=full;
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side,int meta) {
        if (side==0) return full;
        if (side==1) return meta<9?empty:meta==9?cap:full;
        return meta>=0 && meta<9?sides[meta]:full;
    }
}
