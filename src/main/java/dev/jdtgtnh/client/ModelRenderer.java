package dev.jdtgtnh.client;

import java.util.IdentityHashMap;
import java.util.Map;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.item.Portals;
import dev.jdtgtnh.machine.MachineBlock;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.time.Crystals;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

/** ISBRH for JDT JSON geometry and the six possible attachment faces of crystal buds. */
public final class ModelRenderer implements ISimpleBlockRenderingHandler, IItemRenderer {
    private final int id=RenderingRegistry.getNextAvailableRenderId();
    private final Map<Block,JdtModel> blocks=new IdentityHashMap<>();
    private final Map<Item,JdtModel[]> items=new IdentityHashMap<>();
    public static void register() {
        ModelRenderer renderer=new ModelRenderer();
        JustDireThings.proxy.modelId=renderer.id;
        RenderingRegistry.registerBlockHandler(renderer);
        MinecraftForge.EVENT_BUS.register(renderer);
        for (Block b:Content.blocks.values()) if (b.getRenderType()==renderer.id && !(b instanceof Crystals.Bud))
            MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(b),renderer);
        for (String item:new String[]{"portalgun","portalgun_v2","creaturecatcher"})
            MinecraftForgeClient.registerItemRenderer(Content.find(item),renderer);
    }
    @SubscribeEvent public void stitch(TextureStitchEvent.Pre event) {
        TextureMap atlas=event.map;
        try {
            if (atlas.getTextureType()==0) {
                blocks.clear();
                for (Map.Entry<String,Block> e:Content.blocks.entrySet()) {
                    Block b=e.getValue();
                    if (b.getRenderType()!=id || b instanceof Crystals.Bud)continue;
                    boolean ore=b instanceof dev.jdtgtnh.goo.ClusterBlock;
                    try {
                        blocks.put(b,new JdtModel("block/"+(ore?"raw_ore_template":e.getKey()),atlas,ore?e.getKey():null));
                    } catch(Exception ex) {
                        JustDireThings.log.error("[JDT] Cannot load block model "+e.getKey(),ex);
                    }
                }
                JustDireThings.log.info("[JDT] Loaded {} block models from JDT",blocks.size());
            } else if (atlas.getTextureType()==1) {
                items.clear();
                items.put(Content.find("portalgun"),new JdtModel[]{new JdtModel("item/portalgun",atlas,null)});
                items.put(Content.find("creaturecatcher"),new JdtModel[]{new JdtModel("item/creaturecatcher_base",atlas,null)});
                JdtModel[] guns=new JdtModel[4];
                int i=0;
                for (String suffix:new String[]{"0","33","66","100"})
                    guns[i++]=new JdtModel("item/portalgun_v2_"+suffix,atlas,null);
                items.put(Content.find("portalgun_v2"),guns);
                JustDireThings.log.info("[JDT] Loaded six JDT item models");
            }
        } catch (Exception ex) {JustDireThings.log.error("[JDT] Cannot load upstream model",ex);}
    }
    @Override public int getRenderId(){return id;}
    @Override public boolean shouldRender3DInInventory(int modelId){return true;}
    @Override public boolean renderWorldBlock(IBlockAccess w,int x,int y,int z,Block b,int modelId,RenderBlocks renderer) {
        Tessellator t=Tessellator.instance;
        t.setBrightness(b.getMixedBrightnessForBlock(w,x,y,z));
        if (b instanceof Crystals.Bud) {
            t.setColorOpaque_F(1,1,1);
            int face=w.getBlockMetadata(x,y,z);
            crystal(t,b.getIcon(1,0),x,y,z,face);
            return true;
        }
        JdtModel model=blocks.get(b);
        if (model==null || renderer.hasOverrideBlockTexture())return renderer.renderStandardBlock(b,x,y,z);
        if (b instanceof MachineBlock && ((MachineBlock)b).kind==MachineKind.COLLECTOR) {
            // Chunks saved with the old opaque block can still have a dark interior.
            int light=b.getMixedBrightnessForBlock(w,x,y,z);
            if (light==0) {
                for (net.minecraftforge.common.util.ForgeDirection d:net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS)
                    light=Math.max(light,b.getMixedBrightnessForBlock(w,x+d.offsetX,y+d.offsetY,z+d.offsetZ));
                t.setBrightness(light);
            }
            model.attached(t,x,y,z,w.getBlockMetadata(x,y,z)&7);
        } else model.world(t,x,y,z);
        return true;
    }
    private static void crystal(Tessellator t,IIcon icon,double x,double y,double z,int face) {
        for (int side=0;side<4;side++)for (int i=0;i<4;i++) {
            boolean right=i==1 || i==2,top=i>1;
            double a=(right^(side>1))?0.45:-0.45,b=(side&1)==1?-a:a,h=top?0.5:-0.5;
            double dx=face>=4?(face==5?h:-h):a;
            double dy=face<=1?(face==1?h:-h):face>=4?a:b;
            double dz=face==2?-h:face==3?h:b;
            t.addVertexWithUV(x+0.5+dx,y+0.5+dy,z+0.5+dz,right?icon.getMaxU():icon.getMinU(),top?icon.getMinV():icon.getMaxV());
        }
    }
    @Override public void renderInventoryBlock(Block b,int meta,int modelId,RenderBlocks renderer) {
        JdtModel model=blocks.get(b);
        if (model!=null)model.inventory();
        else if (b instanceof Crystals.Bud) {
            Tessellator t=Tessellator.instance;
            t.startDrawingQuads();
            t.setNormal(0,1,0);
            crystal(t,b.getIcon(1,0),-0.5,-0.5,-0.5,1);
            t.draw();
        }
    }
    private JdtModel model(ItemStack s) {
        JdtModel[] arr=items.get(s.getItem());
        if(arr==null)return blocks.get(Block.getBlockFromItem(s.getItem()));
        if(arr.length==1)return arr[0];
        Portals.Gun gun=(Portals.Gun)s.getItem();
        int units=gun.amount(s);
        return arr[units<=0?0:Math.min(3,1+(units*3-1)/gun.getCapacity(s))];
    }
    @Override public boolean handleRenderType(ItemStack stack,ItemRenderType type) {
        return type!=ItemRenderType.FIRST_PERSON_MAP && model(stack)!=null;
    }
    @Override public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack stack,ItemRendererHelper helper) {
        return helper==ItemRendererHelper.ENTITY_ROTATION || helper==ItemRendererHelper.ENTITY_BOBBING
            || helper==ItemRendererHelper.EQUIPPED_BLOCK;
    }
    @Override public void renderItem(ItemRenderType type,ItemStack stack,Object... data) {
        JdtModel model=model(stack);
        if (model==null) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1,1,1,1);
            Minecraft.getMinecraft().getTextureManager().bindTexture(items.containsKey(stack.getItem())?
                TextureMap.locationItemsTexture:TextureMap.locationBlocksTexture);
            if (type==ItemRenderType.INVENTORY) {
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glTranslatef(8,8,0);
                GL11.glScalef(16,-16,16);
                model.transform("gui");
            } else if (type==ItemRenderType.ENTITY) model.transform("ground");
            else {
                GL11.glTranslatef(0.5F,0.5F,0.5F);
                model.transform(type==ItemRenderType.EQUIPPED_FIRST_PERSON?"firstperson_righthand":"thirdperson_righthand");
            }
            model.inventory();
        } finally {GL11.glPopMatrix();GL11.glPopAttrib();}
    }
}
