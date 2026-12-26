package dev.jdtgtnh.client;

import dev.jdtgtnh.CommonProxy;

import dev.jdtgtnh.machine.MachineBlock;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.machine.MachineContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class ClientProxy extends CommonProxy {
    @Override public void openGuide(EntityPlayer reader) {
        if (cpw.mods.fml.common.Loader.isModLoaded("guidenh")) {
            GuideIntegration.open(reader);
            return;
        }
        net.minecraft.item.ItemStack book=new net.minecraft.item.ItemStack(net.minecraft.init.Items.written_book);
        net.minecraft.nbt.NBTTagCompound data=new net.minecraft.nbt.NBTTagCompound();
        net.minecraft.nbt.NBTTagList pages=new net.minecraft.nbt.NBTTagList();
        data.setString("author","Just Dire Things");
        data.setString("title","JDT GTNH");
        for (int i=1;i<=5;i++) pages.appendTag(new net.minecraft.nbt.NBTTagString(
            net.minecraft.util.StatCollector.translateToLocal("jdt.guide."+i)));
        data.setTag("pages",pages);
        book.setTagCompound(data);
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
            new net.minecraft.client.gui.GuiScreenBook(reader,book,false));
    }
    @Override public void preInit() {
        ModernSoundPack.install();
        ModelRenderer.register();
    }
    @Override public void init() {
        GearKeys.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Tooltips());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Cooldowns());
        if (cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems"))
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new NEIJustDireThingsConfig());
        Highlights highlights=new Highlights();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(highlights);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(highlights);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(MachineTile.class,highlights);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(dev.jdtgtnh.goo.GooTile.class,new GooRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(dev.jdtgtnh.gear.GearEffects.Decoy.class,
            new net.minecraft.client.renderer.entity.RenderBiped(new net.minecraft.client.model.ModelBiped(),0.5F) {
                @Override protected net.minecraft.util.ResourceLocation getEntityTexture(net.minecraft.entity.EntityLiving entity) {
                    net.minecraft.entity.player.EntityPlayer owner=entity.worldObj.getPlayerEntityByName(entity.getCustomNameTag());
                    if (owner instanceof net.minecraft.client.entity.AbstractClientPlayer)
                        return ((net.minecraft.client.entity.AbstractClientPlayer)owner).getLocationSkin();
                    return new net.minecraft.util.ResourceLocation("textures/entity/steve.png");
                }
            });
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(dev.jdtgtnh.item.Portals.Hole.class,new PortalRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(dev.jdtgtnh.machine.ParadoxField.class,new Highlights.FieldRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(dev.jdtgtnh.item.Portals.Shot.class,new PortalRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(dev.jdtgtnh.item.Creatures.Ball.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(dev.jdtgtnh.Content.find("creaturecatcher"),0));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            dev.jdtgtnh.time.TimeWand.Acceleration.class,new TimeRenderer());
    }
    @Override public Object getClientGuiElement(int id,EntityPlayer p,World w,int x,int y,int z) {
        if (id==2) {
            dev.jdtgtnh.item.PortableContainer c=dev.jdtgtnh.item.PortableContainer.create(p,x);
            return c==null?null:new PortableGui(c);
        }
        if (id==1) {
            dev.jdtgtnh.gear.EquipmentContainer c=dev.jdtgtnh.gear.EquipmentContainer.create(p,x);
            return c==null?null:new EquipmentGui(c);
        }
        if (id!=0) return null;
        MachineTile m=MachineBlock.at(w,x,y,z);
        return m==null ? null : new MachineGui(new MachineContainer(p,m));
    }
}
