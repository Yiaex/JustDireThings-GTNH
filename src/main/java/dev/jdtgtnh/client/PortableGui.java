package dev.jdtgtnh.client;

import java.util.Collections;
import dev.jdtgtnh.item.Canisters;
import dev.jdtgtnh.item.Portable;
import dev.jdtgtnh.item.PortableContainer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import org.lwjgl.opengl.GL11;

public final class PortableGui extends GuiContainer {
    private final PortableContainer menu;
    public PortableGui(PortableContainer menu) {super(menu);this.menu=menu;}
    private void center(String s,int y) {
        boolean bar=y>12 && (menu.pocket||menu.potion);
        String t=fontRendererObj.trimStringToWidth(s,bar?140:158);
        fontRendererObj.drawString(t,(bar?98:88)-fontRendererObj.getStringWidth(t)/2,y,0x404040);
    }
    private String tank(ItemStack s) {
        ItemStack bottle=Canisters.Potions.potion(s);
        return (bottle==null?Portable.tr("empty"):bottle.getDisplayName())+"  "+Canisters.Potions.units(s)+" / 1000 mB";
    }
    private String energy(ItemStack s) {
        Canisters.Pocket gen=(Canisters.Pocket)s.getItem();
        return gen.getEnergyStored(s)+" / "+gen.capacity()+" RF";
    }
    @Override protected void drawGuiContainerBackgroundLayer(float partial,int mx,int my) {
        ItemStack s=menu.current();
        if (s==null)return;
        int x=guiLeft,y=guiTop;
        JdtTextures.bind(menu.pocket?"pocketgenerator":"fuelcanister");
        drawTexturedModalRect(x,y,0,0,176,166);
        if (menu.pocket) {
            int stored=((Canisters.Pocket)s.getItem()).getEnergyStored(s);
            int fuel=Math.min(13,Canisters.value(s));
            if (fuel>0 && stored<1000000 && !Portable.flag(s,"Off"))
                drawTexturedModalRect(x+80,y+30-fuel,176,13-fuel,14,fuel+1);
            int h=stored*70/1000000;
            if (h>0) drawTexturedModalRect(x+8,y+78-h,176,84-h,16,h);
        }
        if (menu.potion) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            JdtTextures.bind("fluidbar");
            drawModalRectWithCustomSizedTexture(x+5,y+5,0,0,18,72,36,72);
            ItemStack potion=Canisters.Potions.potion(s);
            if (potion!=null) {
                mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
                IIcon icon=Blocks.water.getIcon(1,0);
                int tint=Items.potionitem.getColorFromItemStack(potion,0);
                GL11.glColor4f(((tint>>16)&255)/255F,((tint>>8)&255)/255F,(tint&255)/255F,1);
                int height=70*Canisters.Potions.units(s)/1000;
                for(int i=0;i<height;i+=16) {
                    int h=Math.min(16,height-i);
                    drawTexturedModelRectFromIcon(x+6,y+76-i-h,icon,16,h);
                }
            }
            JdtTextures.bind("fluidbar");
            drawModalRectWithCustomSizedTexture(x+5,y+5,18,0,18,72,36,72);
        }
    }
    @Override protected void drawGuiContainerForegroundLayer(int mx,int my) {
        ItemStack s=menu.current();
        if(s==null)return;
        center(s.getDisplayName(),6);
        if(menu.potion) {
            ItemStack bottle=Canisters.Potions.potion(s);
            center(bottle==null?Portable.tr("empty"):bottle.getDisplayName(),56);
            center(Canisters.Potions.units(s)+" / 1000 mB",67);
        } else if(menu.pocket) {
            center(Portable.tr("fuel_amount",Canisters.value(s)),56);
            center(Portable.tr("burn_rate",Canisters.speed(s)),67);
        } else center(Portable.tr("stored",Canisters.value(s),Canisters.speed(s)),17);
    }
    @Override public void drawScreen(int mx,int my,float partial) {
        super.drawScreen(mx,my,partial);
        ItemStack s=menu.current();
        if (s!=null && (menu.pocket||menu.potion) && mx>=guiLeft+5 && mx<guiLeft+25 && my>=guiTop+5 && my<guiTop+78)
            drawHoveringText(Collections.singletonList(menu.pocket?energy(s):tank(s)),mx,my);
    }
}
