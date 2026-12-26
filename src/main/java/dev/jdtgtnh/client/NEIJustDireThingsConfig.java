package dev.jdtgtnh.client;

import java.util.ArrayList;
import java.util.List;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import codechicken.nei.recipe.HandlerInfo;
import codechicken.nei.recipe.TemplateRecipeHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.core.GooProcess;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.recipe.Transformations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import dev.jdtgtnh.recipe.EquipmentRecipe;
import dev.jdtgtnh.recipe.Crafting;
import net.minecraftforge.oredict.OreDictionary;
import org.lwjgl.opengl.GL11;

/** NEI equivalent of JDT's GooSpread, FluidDrop and OreToResource JEI categories. */
public final class NEIJustDireThingsConfig implements IConfigureNEI {
    @Override public String getName(){return "Just Dire Things GTNH";}
    @Override public String getVersion(){return JustDireThings.VERSION;}
    @Override public void loadConfig() {
        for (Category h:new Category[]{new Goo(),new Liquid(),new Mining(),new Feeding(),new Upgrades(),new Paxels()}) {
            API.registerRecipeHandler(h);
            API.registerUsageHandler(h);
        }
        for (Fluids.Liquid f:Fluids.TYPES.values())API.hideItem(new ItemStack(f.getBlock(),1,OreDictionary.WILDCARD_VALUE));
        for (String id:new String[]{"goopatternblock","eclipsegateblock"})API.hideItem(new ItemStack(Content.find(id),1,OreDictionary.WILDCARD_VALUE));
        API.registerNEIGuiHandler(new DropHandler());
        JustDireThings.log.info("[JDT] NEI loaded with six recipe categories");
    }
    public static final class DropHandler implements codechicken.nei.api.INEIGuiHandler {
        @Override public boolean handleDragNDrop(net.minecraft.client.gui.inventory.GuiContainer gui,int x,int y,
                                                 ItemStack stack,int button) {
            return gui instanceof MachineGui && ((MachineGui)gui).dropFilter(x,y,stack,button);
        }
    }
    @SubscribeEvent public void info(NEIRegisterHandlerInfosEvent e) {
        for(Category h:new Category[]{new Goo(),new Liquid(),new Mining(),new Feeding(),new Upgrades(),new Paxels()})
            e.registerHandlerInfo(new HandlerInfo.Builder(h.getClass(),getName(),JustDireThings.ID)
                .setDisplayStack(h.icon()).setWidth(166).setHeight(60).setMaxRecipesPerPage(5)
                .setShowOverlayButton(false).build());
    }
    private static String text(String key,Object... values) {
        return StatCollector.translateToLocalFormatted("jdt.nei."+key,values);
    }
    private static final ResourceLocation FURNACE=new ResourceLocation("textures/gui/container/furnace.png");
    public abstract static class Category extends TemplateRecipeHandler {
        protected abstract String key();
        protected abstract ItemStack icon();
        protected abstract void populate();
        @Override public String getOverlayIdentifier(){return "justdirethings."+key();}
        @Override public String getRecipeName(){return text(key());}
        @Override public String getGuiTexture(){return "textures/gui/container/furnace.png";}
        @Override public void loadCraftingRecipes(String id,Object... items) {
            if (getOverlayIdentifier().equals(id))populate();
            else super.loadCraftingRecipes(id,items);
        }
        @Override public void loadCraftingRecipes(ItemStack stack) {
            populate();
            arecipes.removeIf(r->!matches(((Row)r).out.item,stack));
        }
        @Override public void loadUsageRecipes(ItemStack stack) {
            populate();
            arecipes.removeIf(r->!((Row)r).uses(stack));
        }
        protected boolean matches(ItemStack a,ItemStack b) {
            return a!=null && b!=null && NEIServerUtils.areStacksSameTypeCrafting(a,b);
        }
        protected final class Row extends CachedRecipe {
            final ArrayList<PositionedStack> inputs=new ArrayList<>();
            final PositionedStack out;
            final String top,bottom;
            Row(String title,String note,ItemStack result,ItemStack... in) {
                top=title;bottom=note;
                int x=in.length==1?39:in.length==2?21:12;
                for(ItemStack ingredient:in) {inputs.add(new PositionedStack(ingredient,x,21));x+=20;}
                out=new PositionedStack(result,111,21);
            }
            @Override public List<PositionedStack> getIngredients(){return inputs;}
            @Override public PositionedStack getResult(){return out;}
            boolean uses(ItemStack s) {
                for (PositionedStack entry:inputs) if (matches(entry.item,s))return true;
                return false;
            }
        }
        protected final void add(String title,String note,ItemStack result,ItemStack... in) {
            arecipes.add(new Row(title,note,result,in));
        }
        @Override public void drawBackground(int recipe) {
            Row row=(Row)arecipes.get(recipe);
            GL11.glColor4f(1,1,1,1);
            for (PositionedStack p:row.inputs) JdtTextures.slot(p.relx,p.rely,0);
            JdtTextures.slot(111,21,0);
            Minecraft.getMinecraft().getTextureManager().bindTexture(FURNACE);
            Gui.drawModalRectWithCustomSizedTexture(75,21,79,34,24,17,256,256);
            Gui.drawModalRectWithCustomSizedTexture(75,21,176,14,(cycleticks/2)%25,16,256,256);
        }
        @Override public void drawForeground(int recipe) {
            Row row=(Row)arecipes.get(recipe);
            center(row.top,5);
            center(row.bottom,44);
        }
        private void center(String s,int y) {
            FontRenderer f=Minecraft.getMinecraft().fontRendererObj;
            // GTNH NEI reserves the bottom-right corner for recipe bookmarks.
            int width=y>40?138:162;
            if(f.getStringWidth(s)>width) {
                GL11.glPushMatrix();
                GL11.glTranslatef(83,y,0);
                float scale=(float)width/f.getStringWidth(s);
                GL11.glScalef(scale,scale,1);
                f.drawString(s,-f.getStringWidth(s)/2,0,0x404040);
                GL11.glPopMatrix();
            } else f.drawString(s,83-f.getStringWidth(s)/2,y,0x404040);
        }
    }
    public abstract static class Equipment extends Category {
        protected abstract boolean composite();
        @Override protected boolean matches(ItemStack a,ItemStack b) {
            // Worn or configured gear is still a valid input. All equipment IDs are unique.
            return a!=null && b!=null && a.getItem()==b.getItem();
        }
        @Override protected void populate() {
            for (net.minecraft.item.crafting.IRecipe raw:Crafting.REGISTERED.values()) {
                if (!(raw instanceof EquipmentRecipe)) continue;
                EquipmentRecipe recipe=(EquipmentRecipe)raw;
                if (composite()?!recipe.composite():!recipe.installation()) continue;
                Object[] inputs=recipe.getInput();
                ItemStack[] row=new ItemStack[inputs.length];
                for (int i=0;i<inputs.length;i++) {
                    row[i]=((ItemStack)inputs[i]).copy();
                    if (row[i].getMetadata()==OreDictionary.WILDCARD_VALUE) row[i].setMetadata(0);
                }
                add(text("ordered"),text(composite()?"merge":"inherit"),recipe.getRecipeOutput().copy(),row);
            }
        }
    }
    public static final class Upgrades extends Equipment {
        @Override protected String key(){return "upgrades";}
        @Override protected ItemStack icon(){return new ItemStack(Content.find("upgrade_"+dev.jdtgtnh.gear.Ability.NOAI.key));}
        @Override protected boolean composite(){return false;}
    }
    public static final class Paxels extends Equipment {
        @Override protected String key(){return "paxels";}
        @Override protected ItemStack icon(){return new ItemStack(Content.find("celestigem_paxel"));}
        @Override protected boolean composite(){return true;}
    }
    public static final class Goo extends Category {
        @Override protected String key(){return "goo";}
        @Override protected ItemStack icon(){return new ItemStack(Content.goo[0]);}
        @Override protected void populate() {
            for(Transformations.Entry row:Transformations.ALL) for(int tier=row.rule.tier;tier<=4;tier++) {
                int speed=GooProcess.speed(tier);
                add(text("timing",Content.STAGES[tier-1],speed,row.rule.duration/(speed*20)),text("adjacent"),
                    Transformations.display(row.to,0),Transformations.display(row.from,row.meta),new ItemStack(Content.goo[tier-1]));
            }
        }
    }
    public static final class Liquid extends Category {
        @Override protected String key(){return "liquid";}
        @Override protected ItemStack icon(){return new ItemStack(Content.find("polymorphic_catalyst"));}
        @Override protected void populate() {
            for(Fluids.Reaction r:Fluids.reactions())
                add(text("drop"),text(r.endOnly()?"end":"source"),r.result(),r.input(),new ItemStack(r.catalyst));
        }
    }
    public static final class Mining extends Category {
        @Override protected String key(){return "mining";}
        @Override protected ItemStack icon(){return new ItemStack(Content.ores[0]);}
        @Override protected void populate() {
            for(int i=0;i<4;i++) {
                add(text("yield"),text("fortune"),new ItemStack(Content.raw[i],3),new ItemStack(Content.ores[i]));
                add(text("yield"),text("fortune"),new ItemStack(Content.fuel[i],3),new ItemStack(Content.fuelOres[i]));
            }
        }
    }
    public static final class Feeding extends Category {
        @Override protected String key(){return "feeding";}
        @Override protected ItemStack icon(){return new ItemStack(Content.feed);}
        @Override protected void populate() {
            for(int i=0;i<4;i++)add(text("revive",Content.STAGES[i]),text("chance",PortConfig.allowGooDeath?Math.round(PortConfig.deathChance*100):0),
                new ItemStack(Content.goo[i]),new ItemStack(Content.goo[i]),new ItemStack(Content.feed,1,i));
        }
    }
}
