package dev.jdtprobe;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.item.crafting.*;
import net.minecraft.client.Minecraft;
import codechicken.nei.guihook.GuiContainerManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.world.*;
import net.minecraftforge.oredict.*;
import net.minecraftforge.common.util.*;
import dev.jdtgtnh.*;
import gregtech.api.enums.Materials;
import gregtech.api.enums.ItemList;
import tconstruct.library.TConstructRegistry;
import tconstruct.library.tools.ToolMaterial;
import tconstruct.library.crafting.ToolBuilder;
import tconstruct.tools.TinkerTools;
import dev.jdtgtnh.goo.*;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.recipe.*;
import dev.jdtgtnh.core.*;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.item.*;
import dev.jdtgtnh.time.*;
import dev.jdtgtnh.energy.*;
import dev.jdtgtnh.gear.*;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.AxisAlignedBB;
import dev.jdtgtnh.fluid.Fluids;
import net.minecraftforge.fluids.*;
import static dev.jdtgtnh.machine.MachineKind.*;
import java.io.*;
import java.util.*;

@Mod(modid="jdtprobe",name="JDT isolated integration test",version="1",dependencies="required-after:justdirethings;after:*")
public class WorldProbe {
    static PrintStream out;
    int n, after;
    volatile boolean done;
    boolean started;
    static int passed, failed;
    int shotTicks;
    MachineTile gui;
    EntityPlayerMP user;
    int serverAfter;
    private PowerProbe power;
    private FactoryProbe factory;
    private JourneyProbe journey;
    private boolean journeyWorld;
    private long watchdog;
    @SubscribeEvent public void timing(TickEvent.ServerTickEvent e) {
        if (factory!=null) factory.measure(e.phase);
        if (e.phase!=TickEvent.Phase.END || !journeyWorld || !started || done) return;
        try {
            if (!journey.tick()) return;
        } catch (Throwable t) {t.printStackTrace(out);failed++;}
        journey.close();
        out.println("FINISHED passed="+passed+" failed="+failed);out.flush();
        done=true;
    }
    private volatile FieldProbe field;
    private boolean fieldDone;
    volatile int buttonSounds;
    private WandProbe general;
    private boolean generalDone;
    private SpecialProbe reloadedField;
    private boolean powerDone;
    volatile int phase;
    int lastPhase;
    volatile int ack;
    volatile boolean neiDone;
    int win,winTicks,bottlesBefore,potionsBefore;
    ItemStack portable,potionTank;
    static int totalInPlayer(EntityPlayer p,Item target) {
        int units=0;
        for(int i=0;i<36;i++){
            ItemStack slot=p.inventory.getStackInSlot(i);
            if(slot!=null && slot.getItem()==target)units+=slot.stackSize;
        }
        return units;
    }
    boolean portableWindows(){
        if(win==4)return true;
        if (++winTicks==1) {
            phase=0;
            user.inventory.currentItem=0;
            portable=full(new String[]{"fuel_canister","potion_canister","pocket_generator","bow_eclipsealloy"}[win]);
            user.inventory.setInventorySlotContents(0,portable);
            ItemStack source=win==1?new ItemStack(Items.potionitem,1,8197):win==3?potionTank:new ItemStack(Content.fuel[1],3);
            user.inventory.setInventorySlotContents(9,source);
            bottlesBefore=totalInPlayer(user,Items.glass_bottle);potionsBefore=totalInPlayer(user,Items.potionitem);
            user.inventoryContainer.detectAndSendChanges();
        }
        if (winTicks==12) {
            if(win<3)portable.getItem().onItemRightClick(portable,user.worldObj,user);
            else user.openGui(JustDireThings.instance,1,user.worldObj,0,0,0);
            test(win<3 ? user.openContainer instanceof PortableContainer:user.openContainer instanceof EquipmentContainer,"open portable "+win);
            phase=8+win;
        }
        if(winTicks>=56 && (ack==8+win||winTicks>=140)) {
            ItemStack remaining=user.inventory.getStackInSlot(9);
            boolean returnedBottle=win==1 && remaining!=null && remaining.getItem()==Items.glass_bottle;
            test(user.getHeldItem()==portable && (remaining==null || returnedBottle),"quick move, held slot locked "+win);
            if(win<3){
                PortableContainer menu=(PortableContainer)user.openContainer;
                test(!menu.getSlot(28).canTakeStack(user) && menu.transferStackInSlot(user,28)==null
                     && user.getHeldItem()==portable,"cannot quick-move open canister "+win);
            }
            if(win==0)test(Canisters.value(portable)==43200,"window fuel canister");
            if(win==1){
                test(Canisters.Potions.units(portable)==250,"window potion canister");
                test(totalInPlayer(user,Items.glass_bottle)==bottlesBefore+1 && totalInPlayer(user,Items.potionitem)==potionsBefore-1,
                    "one healing potion consumed and exactly one glass bottle returned");
                potionTank=portable;
            }
            if(win==2)test(Canisters.value(portable)>0,"window pocket generator");
            if(win==3){
                BowSlots loaded=new BowSlots(portable);
                test(loaded.getSizeInventory()==4 && loaded.getStackInSlot(0)!=null && Canisters.Potions.units(loaded.getStackInSlot(0))==250,"EV bow canister in NBT");
                test(BowSlots.mix(portable,100,true)!=null && Canisters.Potions.units(new BowSlots(portable).getStackInSlot(0))==150,"EV bow 25 + 25 + 50 mB");
            }
            phase=0;
            user.closeScreen();
            win++;winTicks=0;
        }
        return win==4;
    }
    private boolean audit;
    private int guiCount;
    @SubscribeEvent public void initGui(net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent.Post e) {
        if (!audit || !(e.gui instanceof dev.jdtgtnh.client.MachineGui))return;
        MachineContainer menu=(MachineContainer)((dev.jdtgtnh.client.MachineGui)e.gui).inventorySlots;
        int width=176+menu.margin*2, height=menu.top+168;
        int gx=(e.gui.width-width)/2,gy=(e.gui.height-height)/2;
        Map<String,java.awt.Rectangle> boxes=new LinkedHashMap<>();
        for (Object o:e.buttonList) if(o instanceof dev.jdtgtnh.client.JdtButton) {
            dev.jdtgtnh.client.JdtButton b=(dev.jdtgtnh.client.JdtButton)o;
            boxes.put("button"+b.id,new java.awt.Rectangle(b.xPosition-gx,b.yPosition-gy,b.width,b.height));
        }
        for(Object o:menu.inventorySlots) {
            Slot sl=(Slot)o;
            boxes.put("slot"+sl.slotNumber,new java.awt.Rectangle(sl.xDisplayPosition-1,sl.yDisplayPosition-1,18,18));
        }
        MachineKind k=menu.tile.kind;
        if(k.capacity>0) boxes.put("RF",new java.awt.Rectangle(5,25,18,72));
        if(k.tank>0) boxes.put("tank",new java.awt.Rectangle(k.capacity>0?24:5,25,18,72));
        if(k==PARADOX)boxes.put("instability",new java.awt.Rectangle(width-24,25,18,72));
        String overlap="";
        java.awt.Rectangle space=new java.awt.Rectangle(0,0,width,height);
        for(String a:boxes.keySet()) {
            if(!space.contains(boxes.get(a)))overlap+=a+" outside ";
            for(String b:boxes.keySet()) if(a.compareTo(b)<0 && boxes.get(a).intersects(boxes.get(b))) overlap+=a+" vs "+b+" ";
        }
        test(overlap.isEmpty(),"layout "+k+" "+boxes.size()+" "+overlap);
        guiCount++;
    }
    private static void catalog() {
        Set<String> all=new HashSet<>(),missing=new TreeSet<>(),noName=new TreeSet<>(),noArt=new TreeSet<>();
        for(String id:RegistryFromJdt.BLOCKS){
            all.add(id);
            Block b=Content.blocks.get(id);
            if(b==null || b!=cpw.mods.fml.common.registry.GameRegistry.findBlock(JustDireThings.ID,id))missing.add("block/"+id);
        }
        int custom=0;
        for(String id:RegistryFromJdt.ITEMS){
            all.add(id);
            Item item=Content.find(id);
            if(item==null || item!=cpw.mods.fml.common.registry.GameRegistry.findItem(JustDireThings.ID,id)){
                missing.add("item/"+id);continue;
            }
            ItemStack stack=new ItemStack(item);
            String name=stack.getDisplayName();
            if(name==null || name.isEmpty() || name.endsWith(".name"))noName.add(id);
            if(net.minecraftforge.client.MinecraftForgeClient.getItemRenderer(stack,
                net.minecraftforge.client.IItemRenderer.ItemRenderType.INVENTORY)!=null){custom++;continue;}
            net.minecraft.util.IIcon icon=item.getIcon(stack,0);
            if(icon==null || icon.getIconName()==null || icon.getIconName().contains("missingno"))noArt.add(id);
        }
        test(RegistryFromJdt.BLOCKS.length==68 && RegistryFromJdt.ITEMS.length==186 && all.size()==199 && missing.isEmpty(),
            "original JDT registry 68 blocks / 186 items / 199 unique names; missing "+missing);
        test(noName.isEmpty(),"client item names; untranslated "+noName);
        test(noArt.isEmpty(),"inventory icon lookup; custom renderers "+custom+", missing "+noArt);
    }
    private void layouts(Minecraft mc) {
        EntityPlayer p=mc.thePlayer;
        Container saved=p.openContainer;
        try {
            audit=true;
            catalog();
            for(MachineKind k:MachineKind.values()){
                MachineTile tile=new MachineTile(k);
                tile.setWorldObj(p.worldObj);
                tile.xCoord=(int)p.posX;tile.yCoord=4;tile.zCoord=(int)p.posZ;
                new dev.jdtgtnh.client.MachineGui(new MachineContainer(p,tile)).setWorldAndResolution(mc,449,255);
            }
            test(guiCount==24,"all machine layouts");
            ItemStack can=new ItemStack(Content.find("fluid_canister"));
            Vessel.Can v=(Vessel.Can)can.getItem();
            for(int i=0;i<=8;i++){
                test(v.getIcon(can,1).getIconName().endsWith("_"+i) && (i==0 || v.getColorFromItemStack(can,1)==0xff4500),"fluid mask "+i);
                v.fill(can,new FluidStack(FluidRegistry.LAVA,1000),true);
            }
            ItemStack potionCan=new ItemStack(Content.find("potion_canister"));
            Abilities.tag(potionCan).setTag("JdtPotion",new ItemStack(Items.potionitem,1,8197).writeToNBT(new NBTTagCompound()));
            for(int i=0;i<=4;i++){
                Abilities.tag(potionCan).setInteger("JdtPotionMB",i*250);
                test(potionCan.getItem().getIcon(potionCan,1).getIconName().endsWith("_"+i),"potion mask "+i);
            }
            ItemStack gen=new ItemStack(Content.find("pocket_generator"));
            Abilities.tag(gen).setInteger("JdtFuel",4800);
            test(gen.getItem().getIcon(gen,0).getIconName().endsWith("_active"),"original generator animation");
            for(net.minecraft.client.settings.KeyBinding kb:new net.minecraft.client.settings.KeyBinding[]{
                dev.jdtgtnh.client.GearKeys.SETTINGS,dev.jdtgtnh.client.GearKeys.USE,dev.jdtgtnh.client.GearKeys.ARMOR}){
                int hits=0;
                for(net.minecraft.client.settings.KeyBinding other:mc.gameSettings.keyBindings)
                    if (other.getKeyCode()==kb.getKeyCode()){
                        hits++;
                        out.println("BIND "+kb.getKeyCode()+" "+other.getKeyDescription());
                    }
                test(hits==1,"no binding conflict "+kb.getKeyDescription());
            }
            ItemStack sample=new ItemStack(Content.find("eclipsealloy_pickaxe"));
            String tooltip=sample.getTooltip(p,false).toString();
            test(!sample.hasTagCompound()&&tooltip.contains("500000 RF")&&tooltip.contains("K"),"equipment tooltip "+tooltip);
            for(int i=0;i<4;i++){
                ItemStack stack=new ItemStack(Content.goo[i]);
                test(stack.getTooltip(p,false).toString().contains(Content.STAGES[i]),"goo stage tooltip "+i);
            }
        } finally {
            p.openContainer=saved;
            audit=false;
        }
    }
    volatile boolean guideReady,guideDone;
    int guideTicks;
    static final String GUIDE_ROOT="com.hfstudio.guidenh.guide.";
    static final String[] TOUR={"goo_basics","item_time_wand","mach_clickert1","res_time_crystal","tools","upgrade_basics",
        "mach_basics","mach_simple_controls","mach_advanced_controls","misc","res_time_fluid",
        "goo_soil","mach_itemcollector","upgrade_mindfog","upgrade_noai","upgrade_stupefy"};
    private final Map<String,Set<Integer>> soundSources=new HashMap<>();
    @SubscribeEvent public void hear(net.minecraftforge.client.event.sound.PlaySoundSourceEvent event) {
        if (event.sound==null || !JustDireThings.ID.equals(event.sound.getSoundLocation().getResourceDomain())) return;
        if (JdtSounds.CLICK.equals(event.sound.getSoundLocation().toString())) buttonSounds++;
        soundSources.computeIfAbsent(event.sound.getSoundLocation().toString(), ignored->new TreeSet<>())
            .add(Math.round(63F*event.sound.getPitch()));
    }
    void checkMedia(Minecraft mc) throws Exception {
        Set<Integer> feedFrames=new HashSet<>();
        for (int i=0;i<4;i++){
            ItemStack stack=new ItemStack(Content.feed,1,i);
            String title=stack.getDisplayName();
            net.minecraft.util.IIcon sprite=stack.getItem().getIcon(stack,0);
            test(!title.contains(Content.STAGES[i]) && !title.endsWith(".name") && sprite instanceof dev.jdtgtnh.client.FeedSprite
                && ((net.minecraft.client.renderer.texture.TextureAtlasSprite)sprite).getFrameCount()>=4,
                "Feed "+(i+1)+" name and animated sprite "+title+" "+sprite.getIconName());
            if(sprite instanceof dev.jdtgtnh.client.FeedSprite){
                dev.jdtgtnh.client.FeedSprite feed=(dev.jdtgtnh.client.FeedSprite)sprite;
                int[] item=feed.getFrameTextureData(0)[0];
                int opaque=0;
                for(int color:item)if((color>>>24)!=0)opaque++;
                boolean moves=false;
                for(int k=1;k<feed.getFrameCount();k++) moves|=!Arrays.equals(item,feed.getFrameTextureData(k)[0]);
                test(opaque>0 && opaque<item.length && moves && feedFrames.add(Arrays.hashCode(item)),
                    "Feed "+(i+1)+" distinct animated silhouette "+opaque+"/"+item.length);
            }
            test(Content.goo[i].stepSound.getPlaceSound().equals(JdtSounds.PLACE),"Fungus placement "+(i+1));
        }
        if (!Boolean.getBoolean("jdt.testSounds")) return;
        int[] variants={1,6,6,12,5,14,2,3,3,5,2,1,1,5,4,1,1,1,1,5,4,1,2,2,1};
        int pool=0;
        for (String name:new String[]{JdtSounds.WAND,JdtSounds.PLACE,JdtSounds.BREAK,JdtSounds.STEP,
                JdtSounds.SPREAD,JdtSounds.CONVERT,JdtSounds.EXHAUST,JdtSounds.FILL,
                JdtSounds.ENCHANT,JdtSounds.SHRIEK,JdtSounds.FORGET,
                JdtSounds.CAUTERIZE,JdtSounds.PROTECT,JdtSounds.CLEANSE,JdtSounds.STOMP,JdtSounds.QUAKE,
                JdtSounds.SUMMON,JdtSounds.BREATHE,JdtSounds.TOTEM,JdtSounds.SHIELD,JdtSounds.TILL,
                JdtSounds.BURST,JdtSounds.BLINK,JdtSounds.GATE,JdtSounds.CLICK}) {
            net.minecraft.client.audio.SoundEventAccessorComposite event=mc.getSoundHandler().getSound(new net.minecraft.util.ResourceLocation(name));
            boolean readable=false;
            if (event!=null && event.func_148721_a()>0) {
                net.minecraft.util.ResourceLocation file=event.func_148720_g().getSoundPoolEntryLocation();
                try(DataInputStream in=new DataInputStream(mc.getResourceManager().getResource(file).getInputStream())){
                    readable=in.readInt()==0x4f676753;
                }
            }
            test(readable && event.func_148721_a()==variants[pool],"Modern sound pool "+name+" "+(event==null?0:event.func_148721_a()));
            pool++;
        }
        Set<Integer> pitches=new TreeSet<>();
        for (int speed=2;speed<=256;speed*=2)pitches.add((int)(63F*JdtSounds.pitch(speed)));
        Set<Integer> notes=soundSources.get(JdtSounds.WAND);
        test(pitches.size()==8 && notes!=null && notes.containsAll(pitches),"Wand client audio pitches "+notes+" expected "+pitches);
        test(soundSources.containsKey(JdtSounds.FILL),"Time fluid pickup playback");
        for(String event:new String[]{JdtSounds.PLACE,JdtSounds.SPREAD,JdtSounds.CONVERT,JdtSounds.EXHAUST})
            test(soundSources.containsKey(event),"Goo client playback "+event);
        for(String event:new String[]{JdtSounds.CLICK,JdtSounds.ENCHANT,JdtSounds.SHRIEK,JdtSounds.FORGET,
                JdtSounds.TILL,JdtSounds.BURST,JdtSounds.BLINK})
            test(soundSources.containsKey(event),"Equipment or GUI client playback "+event);
        out.println("Sound sources "+soundSources);
        java.lang.reflect.Constructor<?> pack=Class.forName("dev.jdtgtnh.client.ModernSoundPack").getDeclaredConstructor(File.class);
        pack.setAccessible(true);
        net.minecraft.client.resources.IResourcePack empty=(net.minecraft.client.resources.IResourcePack)pack.newInstance(new File("jdt-qa-sandbox"));
        test(!empty.resourceExists(new net.minecraft.util.ResourceLocation("justdirethings:sounds/note/iron_xylophone.ogg")),
            "No substituted sample when the modern sound library is missing");
    }
    static net.minecraft.util.ResourceLocation loc(String page){return new net.minecraft.util.ResourceLocation(JustDireThings.ID,page);}
    void handbook(Minecraft mc) throws Exception {
        if(++guideTicks<8) return;
        Class<?> type=Class.forName(GUIDE_ROOT+"internal.GuideScreen");
        if(guideTicks==8){
            checkMedia(mc);
            com.hfstudio.guidenh.guide.Guide g=com.hfstudio.guidenh.guide.internal.GuideRegistry.getById(loc("guidenh"));
            if(g==null) {
                out.println("Registered guides "+com.hfstudio.guidenh.guide.internal.GuideRegistry.mergedGuides.keySet());
                throw new IllegalStateException("No guide");
            }
            Set<String> ourPages=new HashSet<>();
            int count=0;
            for(com.hfstudio.guidenh.guide.compiler.ParsedGuidePage pg:g.getPages()) {
                net.minecraft.util.ResourceLocation id=pg.getId();
                if (!JustDireThings.ID.equals(id.getResourceDomain()) || id.getResourcePath().startsWith("__mediawiki/"))continue;
                ourPages.add(id.getResourcePath());
                if(g.getPage(id)!=null && !g.isPageFailed(id))count++;
                else out.println("guide error "+id);
            }
            test(ourPages.size()==167,"GuideNH local pages "+ourPages.size());
            test(count==167,"GuideNH compiled "+count);
            if (count!=167)out.println("Guide pages "+ourPages);
            ItemStack guidebook=new ItemStack(Content.find("guide_book"));
            guidebook.getItem().onItemRightClick(guidebook,mc.theWorld,mc.thePlayer);
            phase=12;
        }
        if(guideTicks>=60 && guideTicks<60+TOUR.length*40 && (guideTicks-60)%40==0) {
            int i=(guideTicks-60)/40;
            if(i==0){
                test(type.isInstance(mc.currentScreen),"GuideNH screen opens");
                test(loc("index.md").equals(type.getMethod("getCurrentPageId").invoke(mc.currentScreen)),"Guide first page");
            } else test(loc(TOUR[i-1]+".md").equals(type.getMethod("getCurrentPageId").invoke(mc.currentScreen)),"Guide opens "+TOUR[i-1]);
            Class<?> anchor=Class.forName(GUIDE_ROOT+"PageAnchor");
            Object next=anchor.getMethod("page",net.minecraft.util.ResourceLocation.class).invoke(null,loc(TOUR[i]+".md"));
            type.getMethod("navigateTo",anchor).invoke(mc.currentScreen,next);
            phase=i<6?17+i:18+i; // 23 is the in-world furnace view.
        }
        int t=guideTicks-TOUR.length*40;
        if(t==60) {
            Object page=type.getMethod("getCurrentPageId").invoke(mc.currentScreen);
            test(loc(TOUR[TOUR.length-1]+".md").equals(page),"Guide opens "+page);
            Class<?> anchor=Class.forName(GUIDE_ROOT+"PageAnchor");
            Object next=anchor.getMethod("page",net.minecraft.util.ResourceLocation.class).invoke(null,loc("goo_tier4.md"));
            type.getMethod("navigateTo",anchor).invoke(mc.currentScreen,next);
            phase=13;
        }
        if(t==116){
            Object page=type.getMethod("getCurrentPageId").invoke(mc.currentScreen);
            test(loc("goo_tier4.md").equals(page),"guide navigate "+page);
            Class<?> parser=Class.forName(GUIDE_ROOT+"nei.NeiLinkParser");
            Object target=parser.getMethod("parseAttributes",String.class,String.class,String.class,String.class)
                .invoke(null,null,"justdirethings:gooblock_tier4",null,"justdirethings");
            Object ok=Class.forName(GUIDE_ROOT+"internal.host.scripts.NeiLinkScript").getMethod("open",
                Class.forName(GUIDE_ROOT+"ui.GuideUiHost"),Class.forName(GUIDE_ROOT+"nei.NeiLinkTarget")).invoke(null,mc.currentScreen,target);
            out.println("NEI link "+target+" "+ok);
            test(Boolean.TRUE.equals(ok),"GuideNH accepted NEI recipe link");
            phase=14;
        }
        if(t==160){
            test(mc.currentScreen instanceof codechicken.nei.recipe.GuiCraftingRecipe,"guide to NEI "+mc.currentScreen);
            if (mc.currentScreen instanceof codechicken.nei.recipe.GuiCraftingRecipe) {
                codechicken.nei.recipe.GuiCraftingRecipe gui=(codechicken.nei.recipe.GuiCraftingRecipe)mc.currentScreen;
                test(!gui.getCurrentRecipeHandlers().isEmpty(),"GuideNH NEI recipe handlers present");
            }
            phase=0;mc.displayGuiScreen(null);guideDone=true;
        }
    }
    int neiTick;
    ItemStack tool;
    static ItemStack full(String id) {
        ItemStack result=new ItemStack(Content.find(id));
        for(Ability a:Ability.values()) Abilities.install(result,a);
        if (result.getItem() instanceof Chargeable) ((Chargeable)result.getItem()).receiveEnergy(result,1000000,false);
        return result;
    }
    static void abilities(WorldServer w,EntityPlayerMP p) {
        boolean old=p.capabilities.isCreativeMode;
        p.capabilities.isCreativeMode=false;
        ItemStack before=p.getHeldItem();
        ItemStack[] prev=p.inventory.armorInventory.clone();
        try {
            ItemStack chest=full("eclipsealloy_chestplate");
            p.inventory.armorInventory[2]=chest;
            Chargeable charger=(Chargeable)chest.getItem();
            test(!GearEffects.invoke(p,full("eclipsealloy_chestplate"),Ability.INVULNERABILITY),"reject ability on unequipped copy");
            test(GearEffects.invoke(p,chest,Ability.INVULNERABILITY)&&charger.getEnergyStored(chest)==495000,"active shield cost 5000");
            test(!GearEffects.invoke(p,chest,Ability.INVULNERABILITY)&&charger.getEnergyStored(chest)==495000,"cooldown prevents paying twice");
            test(Abilities.remaining(chest,Ability.INVULNERABILITY,w.getTotalWorldTime())==400,"EV shield cooldown");
            net.minecraftforge.event.entity.living.LivingAttackEvent ev=new net.minecraftforge.event.entity.living.LivingAttackEvent(p,net.minecraft.util.DamageSource.generic,1);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(ev);test(ev.isCanceled(),"shield blocks damage");
            net.minecraftforge.event.entity.living.LivingDeathEvent death=new net.minecraftforge.event.entity.living.LivingDeathEvent(p,net.minecraft.util.DamageSource.generic);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(death);
            test(death.isCanceled() && p.getHealth()==10 && charger.getEnergyStored(chest)==45000 && Abilities.remaining(chest,Ability.DEATHPROTECTION,w.getTotalWorldTime())==6000,"death protection 450000 RF");
            p.setHealth(p.getMaxHealth());
            ItemStack helm=full("eclipsealloy_helmet");
            p.inventory.armorInventory[3]=helm;
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.poison.id,110,0));
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.moveSpeed.id,20,0));
            test(GearEffects.invoke(p,helm,Ability.DEBUFFREMOVER)&&!p.isPotionActive(net.minecraft.potion.Potion.poison)&&p.isPotionActive(net.minecraft.potion.Potion.moveSpeed),"selective debuff removal");
            ActiveProbe.recast(p,helm,Ability.DEBUFFREMOVER);
            ItemStack pax=full("eclipsealloy_paxel");
            p.inventory.setInventorySlotContents(p.inventory.currentItem,pax);
            test(Abilities.choices(pax).size()==10 && Abilities.level(pax,Ability.HAMMER)==3,"EV paxel 10 supported abilities 7x7");
            test(GearEffects.invoke(p,pax,Ability.OREXRAY) && Scans.current(p,pax)==Ability.OREXRAY,"paid ore scan marker");
            Abilities.toggle(pax,Ability.HAMMER,true);
            test(Abilities.level(pax,Ability.HAMMER)==1,"7 to 3 hammer wrap");
            ((Chargeable)pax.getItem()).extractEnergy(pax,1000000,false);
            test(!GearEffects.invoke(p,pax,Ability.OREXRAY),"discharged tool cannot scan");
        }finally{
            p.inventory.setInventorySlotContents(p.inventory.currentItem,before);
            System.arraycopy(prev,0,p.inventory.armorInventory,0,4);
            p.capabilities.isCreativeMode=old;
        }
    }
    int mx,my,mz;
    LavaRepair repaired;
    volatile boolean protect,oreSetup;
    @SubscribeEvent public void deny(net.minecraftforge.event.world.BlockEvent.BreakEvent ev) {
        if(guarded(ev) && !placementOnly){blockedBreaks++;ev.setCanceled(true);}
        if(protect && ev.x==mx-1 && ev.y==my && ev.z==mz)ev.setCanceled(true);
    }
    void extras(WorldServer w,EntityPlayerMP p) {
        int x=(int)Math.floor(p.posX), y=Math.max(4,(int)Math.floor(p.posY)),z=(int)Math.floor(p.posZ);
        MachineTile holder=machine(w,HOLDER,x-2,y,z,1);
        holder.owner=p.getUniqueID();
        holder.settings.mode=0;
        int n=p.inventory.mainInventory.length;
        out.println("mainInventory="+n+" size="+p.inventory.getSizeInventory());
        boolean more=n>36;
        ItemStack old=more?p.inventory.mainInventory[36]:null;
        ItemStack off=new ItemStack(Items.apple);
        if(more)p.inventory.mainInventory[36]=off;
        ItemStack[] original=p.inventory.armorInventory.clone();
        String[] items={"boots","leggings","chestplate","helmet"};
        for(int i=0;i<4;i++) p.inventory.armorInventory[i]=full("eclipsealloy_"+items[i]);
        boolean swap=holder.swapInventory(p);
        boolean all=true;
        for(int i=0;i<4;i++) all&=p.inventory.armorInventory[i]==null && holder.getStackInSlot(i+36)!=null && holder.getStackInSlot(i+36).getItem()==Content.find("eclipsealloy_"+items[i]);
        test(all && swap && (!more || p.inventory.mainInventory[36]==off),"Backhand offhand remains and four armor pieces stored");
        swap=holder.swapInventory(p);all=true;
        for(int i=0;i<4;i++)all&=p.inventory.armorInventory[i]!=null && holder.getStackInSlot(i+36)==null && p.inventory.armorInventory[i].getItem()==Content.find("eclipsealloy_"+items[i]);
        test(all && swap && (!more || p.inventory.mainInventory[36]==off),"Backhand four pieces restored");
        if(more)p.inventory.mainInventory[36]=old;
        System.arraycopy(original,0,p.inventory.armorInventory,0,4);
        int lx=x+2,lz=z-3;
        w.setBlock(lx,y,lz,Blocks.lava,0,3);
        ItemStack worn=new ItemStack(Content.find("blazegold_pickaxe"),1,88);
        repaired=new LavaRepair(w,new EntityItem(w,lx+0.5,y+0.5,lz+0.5,worn),worn);
        w.spawnEntityInWorld(repaired);
        for(int i=1;i<=79;i++)repaired.onUpdate();
        test(repaired.getEntityItem().getMetadata()==88 && w.getBlock(lx,y,lz)!=Blocks.obsidian,"no early lava repair at tick 79");
        repaired.onUpdate();
        test(!repaired.isDead && repaired.getEntityItem().getMetadata()==0 && w.getBlock(lx,y,lz)==Blocks.obsidian,"lava to obsidian, 80 tick repair");
        p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
        p.inventory.currentItem=0;
        ItemStack pick=new ItemStack(Content.find("eclipsealloy_pickaxe"));
        ((Chargeable)pick.getItem()).receiveEnergy(pick,10000,false);
        Abilities.install(pick,Ability.OREMINER);
        p.inventory.setInventorySlotContents(0,pick);
        mx=x;my=y;mz=z-3;
        for(int i=-1;i<=2;i++){
            w.setBlock(mx+i,my,mz,Blocks.stone,0,3);
            boolean set=gregtech.common.ores.OreManager.setOreForWorldGen(w,mx+i,my,mz,gregtech.api.enums.StoneType.Stone,
                i==2?gregtech.api.enums.Materials.Copper:gregtech.api.enums.Materials.Iron,false);
            Block ore=w.getBlock(mx+i,my,mz);
            out.println("GT ore "+i+" set="+set+" "+ore.getClass().getName()+" meta="+w.getBlockMetadata(mx+i,my,mz));
        }
        Block gt=w.getBlock(mx,my,mz);
        int md=w.getBlockMetadata(mx,my,mz);
        test(gt instanceof gregtech.common.blocks.GTBlockOre && ((gregtech.common.blocks.GTBlockOre)gt).getMaterial(md)==gregtech.api.enums.Materials.Iron
            && ((gregtech.common.blocks.GTBlockOre)gt).getMaterial(w.getBlockMetadata(mx+2,my,mz))==gregtech.api.enums.Materials.Copper,"GTNH extended ore metadata");
        test(ToolEffects.isOre(gt,md)&&gt.canHarvestBlock(p,md),"GT ore classified and harvestable "+gt.getHarvestTool(md)+" "+gt.getHarvestLevel(md));
        protect=true;oreSetup=true;
        test(mine(p,w,mx,my,mz),"manual GT ore harvest");
        p.inventoryContainer.detectAndSendChanges();
    }
    void scene() {
        WorldServer w=(WorldServer)user.worldObj;
        int x=mx,y=4,z=mz+8;
        user.playerNetServerHandler.setPlayerLocation(x+0.5,4,z-5.5,0,7);
        for(int xx=x-6;xx<=x+6;xx++)for(int zz=z-5;zz<=z+3;zz++){
            for(int yy=y;yy<=y+2;yy++)if(!w.isAirBlock(xx,yy,zz))w.setBlockToAir(xx,yy,zz);
            if(w.getBlock(xx,3,zz)!=Blocks.grass)w.setBlock(xx,3,zz,Blocks.grass,0,2);
        }
        for(Object drop:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x-8,y-1,z-7,x+8,y+5,z+6)))((EntityItem)drop).setDead();
        String link=UUID.randomUUID().toString();
        Portals.open(w,x-3.3,y,z+0.5,link,0,ForgeDirection.NORTH,null,false);
        Portals.open(w,x+4.3,y,z+0.5,link,1,ForgeDirection.NORTH,null,false);
        for(int i=0;i<4;i++){
            int bx=x-2+i;
            w.setBlock(bx,y,z,Content.goo[i],0,3);
            w.setBlock(bx,y+1,z,Blocks.iron_block,0,3);
            GooTile g=(GooTile)w.getTileEntity(bx,y,z);
            g.feed(new ItemStack(Content.feed,1,i),false);g.updateEntity();
            int[] state=g.process().save();
            state[6]=2050-i*315;
            g.process().restore(state);
            g.sync();
        }
        MachineTile m=machine(w,CLICKER_2,x+2,y,z,3);
        m.owner=user.getUniqueID();m.rf=55600;
        m.settings.showArea=true;
        m.sync();
        ItemStack wand=full("time_wand");
        wand.getItem().onItemUseFirst(wand,user,w,x+2,y,z,2,0.5F,0.5F,0.5F);
        for (int i=0;i<4;i++) w.setBlock(x-2+i,y,z-1,Content.ores[i],0,3);
        for (int i=0;i<4;i++) w.setBlock(x-2+i,y,z-2,Content.fuelOres[i],0,3);
        w.setBlock(x+2,y,z-1,COLLECTOR.block,1,3);
        w.setBlock(x+2,y,z-2,TRANSMITTER.block,1,3);
        w.setBlock(x-3,y,z-1,XP.block,1,3);
        w.setBlock(x-3,y,z-2,GENERATOR.block,1,3);
        user.playerNetServerHandler.setPlayerLocation(x+0.5,5.7,z-6.2,0,16);
        user.capabilities.isFlying=true;user.sendPlayerAbilities();
        user.inventory.currentItem=4;
        user.inventoryContainer.detectAndSendChanges();
    }
    String resume;
    static File marker(String save) {
        return new File("saves/"+save+"/jdt-qa-fixture.txt");
    }
    static boolean ownFixture(String save) {
        if(save==null || !save.matches("JDT_[a-zA-Z0-9_]+") || !new File("saves/"+save+"/level.dat").isFile())return false;
        try (Scanner s=new Scanner(marker(save),"UTF-8")) {
            return ("JustDireThings QA 1 "+save).equals(s.nextLine()) && s.hasNextInt();
        } catch(Exception ignored) {return false;}
    }
    void saveState() throws IOException {
        WorldServer w=(WorldServer)user.worldObj;
        if (w.provider.dimensionId!=0) throw new IOException("Not in the original dimension");
        int x=((int)Math.floor(user.posX) & ~15)+3,z=((int)Math.floor(user.posZ) & ~15)+3,y=224;
        for(int i=0;i<4;i++){
            int px=x+i*3;
            w.setBlock(px,y,z,Content.goo[i],0,2);
            GooTile t=(GooTile)w.getTileEntity(px,y,z);
            w.setBlock(px+1,y,z,Blocks.iron_block,0,2);
            t.feed(new ItemStack(Content.feed,1,i),false);
            for(int k=0;k<105;k++)t.updateEntity();
            test(t.process().remaining(5)==2400-105*GooProcess.speed(i+1),"saved T"+(i+1)+" partial iron conversion");
        }
        MachineTile c=machine(w,CLICKER_2,x,y,z+3,1);
        c.owner=user.getUniqueID();c.rf=42071;c.settings.redstone=3;c.settings.interval=87;
        c.settings.size=new int[]{2,3,4};c.settings.offset[0]=-2;
        c.settings.filter[1]=new ItemStack(Content.feed,1,2);
        c.setInventorySlotContents(0,new ItemStack(Content.feed,19,2));c.markDirty();
        MachineTile h=machine(w,HOLDER,x+2,y,z+3,1);
        h.owner=user.getUniqueID();h.setInventorySlotContents(22,new ItemStack(Items.apple,13));
        P1Probe.save(w,user,h);
        h.markDirty();
        w.setBlock(x+4,y,z+3,Gear.SOIL[3],7,2);
        test(w.getTileEntity(x+4,y,z+3) instanceof SoilBlock.Plot &&
            !(w.getTileEntity(x+4,y,z+3) instanceof IInventory),"saved inventory-free soil");
        MachineTile swap=machine(w,SWAPPER,x+6,y,z+3,1);
        MachineTile swap2=machine(w,SWAPPER,x+8,y,z+3,1);
        swap.owner=swap2.owner=user.getUniqueID();
        test(swap.link(swap2),"saved paired swappers");
        MachineTile liquid=machine(w,FLUID_PLACE_2,x+10,y,z+3,1);
        liquid.settings.redstone=3;
        liquid.tank.fill(new FluidStack(FluidRegistry.WATER,3289),true);liquid.markDirty();
        SpecialProbe.save(w,user,x,y,z+6);
        try(PrintWriter file=new PrintWriter(marker(name),"UTF-8")){
            file.println("JustDireThings QA 1 "+name);
            file.println(x+" "+y+" "+z);
        }
    }
    void reloaded(WorldServer w,EntityPlayerMP p) throws IOException {
        int x,y,z;
        try(Scanner f=new Scanner(marker(resume),"UTF-8")){
            if(!("JustDireThings QA 1 "+resume).equals(f.nextLine()))throw new IOException("Wrong QA fixture");
            x=f.nextInt();y=f.nextInt();z=f.nextInt();
        }
        w.theChunkProviderServer.loadChunk(x>>4,z>>4);
        for(int i=0;i<4;i++){
            int px=x+3*i,speed=GooProcess.speed(i+1);
            GooTile t=(GooTile)w.getTileEntity(px,y,z);
            int ticks=t.process().remaining(5);
            test(t.tier()==i+1 && t.process().alive() && ticks>0 && ticks<=2400-105*speed,"T"+(i+1)+" restored partial job "+ticks);
            if (ticks>0&&ticks<=2400){
                for(int k=0;k<ticks/speed;k++)t.updateEntity();
                test(w.getBlock(px+1,y,z)==Blocks.iron_block,"T"+(i+1)+" restored timing");
                t.updateEntity();
                test(w.getBlock(px+1,y,z)==Content.ores[0],"T"+(i+1)+" restored job completed");
            }
        }
        MachineTile c=(MachineTile)w.getTileEntity(x,y,z+3);
        test(c.kind==CLICKER_2 && c.rf==42071 && p.getUniqueID().equals(c.owner),"reloaded clicker kind, RF and owner");
        test(matches(c.getStackInSlot(0),new ItemStack(Content.feed,19,2)) && matches(c.settings.filter[1],new ItemStack(Content.feed,1,2)),"reloaded clicker supply and ghost filter");
        boolean legacy=Boolean.getBoolean("jdt.oldSoil");
        test(c.settings.redstone==3 && c.settings.interval==87 && java.util.Arrays.equals(c.settings.size,
            legacy?new int[]{1,3,1}:new int[]{2,3,4}) && c.settings.offset[0]==-2,
            legacy?"converted legacy radii to 1x3x1, preserved offset and interval":"reloaded 2x3x4 bounds, offset and interval");
        MachineTile h=(MachineTile)w.getTileEntity(x+2,y,z+3);
        test(h.kind==HOLDER && matches(h.getStackInSlot(22),new ItemStack(Items.apple,13)),"reloaded holder");
        if (Boolean.getBoolean("jdt.p1reload")) {
            P1Probe.reload(w,p,h);
            if (Boolean.getBoolean("jdt.p1")) P1Probe.run(w,p);
        }
        TileEntity soil=w.getTileEntity(x+4,y,z+3);
        test(soil instanceof SoilBlock.Plot && !(soil instanceof IInventory),"reloaded inventory-free T4 plot");
        soil.updateEntity();
        soil.updateEntity();
        int migrated=0, centered=0;
        for (Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x+1,y-2,z,x+8,y+4,z+7))) {
            EntityItem e=(EntityItem)o;
            if (e.isDead || e.getEntityItem().getItem()!=Items.wheat) continue;
            migrated+=e.getEntityItem().stackSize;
            if (Math.abs(e.posX-(x+4.5))<0.01 && Math.abs(e.posZ-(z+3.5))<0.01 &&
                e.motionX==0 && e.motionZ==0) centered+=e.getEntityItem().stackSize;
        }
        test(migrated==(legacy?27:0),"old soil drops released exactly once: "+migrated+" wheat");
        test(centered==migrated,"all migrated drops stay on the original elevated plot");
        MachineTile a=(MachineTile)w.getTileEntity(x+6,y,z+3),b=(MachineTile)w.getTileEntity(x+8,y,z+3);
        test(MachineTile.resolve(a.partner)==b && MachineTile.resolve(b.partner)==a,"reloaded paired swappers");
        MachineTile liquid=(MachineTile)w.getTileEntity(x+10,y,z+3);
        test(liquid.tank.getFluidAmount()==3289 && liquid.tank.getFluid().getFluid()==FluidRegistry.WATER,"reloaded fluid tank");
        test(matches(p.inventory.getStackInSlot(6),new ItemStack(Items.brick,37)),"reloaded player inventory");
        reloadedField=new SpecialProbe();
        reloadedField.restored(w,x,y,z+6);
    }
    static void benchmark(WorldServer w,int x,int z) {
        int y=209;
        GooTile[] tiles=new GooTile[64];
        for(int i=0;i<64;i++){
            int xx=x+(i%8)*3-11,zz=z+(i/8)*3-11;
            w.theChunkProviderServer.loadChunk(xx>>4,zz>>4);
            w.setBlock(xx,y,zz,Content.goo[0],0,2);
            tiles[i]=(GooTile)w.getTileEntity(xx,y,zz);
            tiles[i].process().feed(1,1);
        }
        for(boolean full:new boolean[]{false,true}){
            if(full)for(GooTile g:tiles)for(ForgeDirection d:ForgeDirection.VALID_DIRECTIONS){
                w.setBlock(g.xCoord+d.offsetX,y+d.offsetY,g.zCoord+d.offsetZ,Blocks.iron_block,0,2);
            }
            for(int count:new int[]{1,16,64}){
                long[] ns=new long[384];long total=0;
                for(int step=-72;step<ns.length;step++){
                    long start=System.nanoTime();
                    for(int i=0;i<count;i++)tiles[i].updateEntity();
                    long elapsed=System.nanoTime()-start;
                    if(step>=0){ns[step]=elapsed;total+=elapsed;}
                }
                Arrays.sort(ns);
                out.printf(Locale.ROOT,"BENCH %s %d avg_us=%.3f p95_us=%.3f max_us=%.3f%n",full?"six":"idle",count,total/1000d/ns.length,ns[(int)(ns.length*.95)]/1000d,ns[ns.length-1]/1000d);
            }
        }
        int running=0;for(GooTile t:tiles)for(int side=0;side<6;side++)if(t.process().remaining(side)>0)running++;
        test(running==384,"benchmark all 384 faces running");
        for(GooTile g:tiles){
            for(ForgeDirection d:ForgeDirection.VALID_DIRECTIONS)w.setBlockToAir(g.xCoord+d.offsetX,y+d.offsetY,g.zCoord+d.offsetZ);
            w.setBlockToAir(g.xCoord,y,g.zCoord);
        }
    }
    int trip;
    volatile int clientDim=Integer.MIN_VALUE;
    volatile int targetDim=Integer.MIN_VALUE, confirmedDim=Integer.MIN_VALUE;
    int acknowledgeWait;
    int xpStart;
    NBTTagCompound home;
    boolean journey() {
        if (++trip==1) {
            user.closeScreen();
            home=Travel.location(user);
            user.inventory.setInventorySlotContents(6,new ItemStack(Items.brick,37));
            xpStart=user.experienceTotal;
            user.inventoryContainer.detectAndSendChanges();
        }
        int[] dims={-1,1,0};
        int i=(trip-1)/70;
        if (i>=dims.length)return true;
        int d=dims[i];
        if ((trip-1)%70==0) {
            WorldServer dest=net.minecraft.server.MinecraftServer.getServer().worldServerForDimension(d);
            if(dest==null || dest.provider.dimensionId!=d){test(false,"cannot open dimension "+d);return true;}
            NBTTagCompound target=home;
            if(d!=0) {
                dest.theChunkProviderServer.loadChunk(1,1);
                for(int dx=27;dx<30;dx++)for(int dz=27;dz<30;dz++){
                    dest.setBlock(dx,93,dz,Blocks.stone,0,3);
                    for(int dy=94;dy<=97;dy++) dest.setBlockToAir(dx,dy,dz);
                }
                target=Travel.position(dest,28.5,94,28.5);
            }
            targetDim=d;
            confirmedDim=Integer.MIN_VALUE;
            acknowledgeWait=0;
            test(Travel.move(user,target,true) && user.dimension==d && user.worldObj==dest && Math.abs(user.posX-target.getDouble("x"))<.01,"server player travel to "+d);
        }else if(trip%70==0){
            if((clientDim!=d || confirmedDim!=d) && ++acknowledgeWait<300){
                trip--;return false;
            }
            out.println("Client DIM "+d+" acknowledged after "+(70+acknowledgeWait)+" server ticks");
            int players=0,entities=0;
            for(WorldServer sw:net.minecraftforge.common.DimensionManager.getWorlds()){
                players+=Collections.frequency(sw.playerEntities,user);
                entities+=Collections.frequency(sw.loadedEntityList,user);
            }
            ItemStack st=user.inventory.getStackInSlot(6);
            test(confirmedDim==d && clientDim==d && user.dimension==d,"dimension acknowledged client "+clientDim+" server "+user.dimension+" expected "+d);
            test(entities==1 && players==1,"after DIM "+d+" player registries "+players+" entities "+entities);
            test(st!=null && st.getItem()==Items.brick && st.stackSize==37 && user.experienceTotal==xpStart,"after DIM "+d+" items and XP conserved");
        }
        return false;
    }
    @SubscribeEvent public void finish(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !started || done || gui==null)return;
        try {
            if(++serverAfter==5) {
                World w=user.worldObj;
                test(oreSetup && w.isAirBlock(mx+1,my,mz),"linked GT same ore mined");
                test(oreSetup && w.getBlock(mx+2,my,mz) instanceof gregtech.common.blocks.GTBlockOre,"adjacent GT different material retained");
                test(oreSetup && w.getBlock(mx-1,my,mz) instanceof gregtech.common.blocks.GTBlockOre,"protected GT neighbor retained");
                protect=false;
                user.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
                openMachine((WorldServer)w,user);
            }
            if(serverAfter==35) {
                user.openGui(JustDireThings.instance,0,gui.getWorld(),gui.xCoord,gui.yCoord,gui.zCoord);
                test(user.openContainer instanceof MachineContainer,"open machine window");
                phase=1;
            }
            if (serverAfter==90 && ack<1 && n<2200) {serverAfter--;return;}
            if (serverAfter==90) {
                test(gui.settings.redstone==1,"client redstone click to server");
                ItemStack ghost=gui.settings.filter[2];
                test(ghost!=null && ghost.stackSize==1 && ghost.getItem()==Items.wheat && user.inventory.getItemStack()==null
                    && gui.getStackInSlot(0).stackSize==16,"P2-23 server received NEI ghost without consuming input");
                phase=0;
                user.closeScreen();
                user.inventory.currentItem=0;
                tool=full("eclipsealloy_paxel");
                user.inventory.setInventorySlotContents(0,tool);
                String[] pieces={"boots","leggings","chestplate","helmet"};
                for(int i=0;i<4;i++) user.inventory.armorInventory[i]=full("eclipsealloy_"+pieces[i]);
                user.inventoryContainer.detectAndSendChanges();
            }
            if(serverAfter==102){
                user.openGui(JustDireThings.instance,1,user.worldObj,0,0,0);
                test(user.openContainer instanceof EquipmentContainer,"open settings");
                phase=2;
            }
            if (serverAfter==160 && ack<2 && n<1200) {serverAfter--;return;}
            if(serverAfter==160) {
                test(Abilities.bound(tool)==Ability.OREMINER,"bind first ability from client");
                EquipmentContainer eq=(EquipmentContainer)user.openContainer;
                test(eq.getSlot(36).getStack()==user.inventory.armorInventory[3] && eq.getSlot(39).getStack()==user.inventory.armorInventory[0],"mirrored armor slots after Backhand");
                user.closeScreen();
                phase=0;
                scene();
            }
            if(serverAfter==180)phase=3;
            if(serverAfter==209 && (lastPhase!=3 || shotTicks<25) && n<1200){serverAfter--;return;}
            if(serverAfter==209) {
                ItemStack shield=user.inventory.armorInventory[2];
                Abilities.timer(shield,Ability.INVULNERABILITY,user.worldObj.getTotalWorldTime());
                Abilities.tag(shield).setLong("JdtInvulnerable",user.worldObj.getTotalWorldTime()+200);
                Abilities.timer(shield,Ability.DEATHPROTECTION,user.worldObj.getTotalWorldTime());
                user.inventoryContainer.detectAndSendChanges();
                user.playerNetServerHandler.setPlayerLocation(mx-0.5,4.4,mz+11.5,180,25);
                phase=15;
            }
            if(serverAfter==260) {phase=4;}
            if(serverAfter>=240 && (neiDone || serverAfter>700) && portableWindows()) {
                if(!guideReady) {
                    guideReady=true;
                    return;
                }
                if(!guideDone || !journey())return;
                saveState();
                out.println("FINISHED passed="+passed+" failed="+failed);
                out.flush();done=true;
            }
        }catch(Throwable ex){ex.printStackTrace(out);failed++;done=true;}
    }
    @SubscribeEvent public void hover(net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Pre event) {
        // Hover over the first ration in the real NEI handler without moving the OS pointer.
        if(phase==7 && lastPhase==7 && shotTicks>=16 && event.gui instanceof codechicken.nei.recipe.GuiRecipe) {
            int mouseX=event.gui.width/2-34,mouseY=105;
            codechicken.nei.recipe.GuiRecipe<?> page=(codechicken.nei.recipe.GuiRecipe<?>)event.gui;
            page.drawScreen(mouseX,mouseY,event.renderPartialTicks);
            // GTNH NEI queries the OS pointer even when the screen receives a test cursor.
            // Pass the actual recipe stack through the same NEI tooltip pipeline.
            ItemStack item=page.getHandler().getIngredientStacks(0).get(1).item;
            List<String> tip=GuiContainerManager.itemDisplayNameMultiline(item,page,true);
            GuiContainerManager.drawPagedTooltip(GuiContainerManager.getFontRenderer(item),mouseX,mouseY,tip);
            if(shotTicks==17) test(item.getItem()==Content.feed && tip.size()>=3 &&
                tip.get(0).contains(item.getDisplayName()) && !tip.get(0).contains("LV"),"NEI feed tooltip "+item.getDisplayName());
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public void render(TickEvent.RenderTickEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if (done || phase==0 || event.phase!=TickEvent.Phase.END || mc.thePlayer==null) return;
        if(lastPhase!=phase){lastPhase=phase;shotTicks=0;mc.gameSettings.hideGUI=phase==3 || phase==23 || phase==40;mc.ingameGUI.getChatGUI().clearChatMessages();}
        if (phase==40 && (mc.currentScreen!=null || mc.thePlayer.posY<110 || field==null || !field.fieldReady(mc))) return;
        if (phase==41 && !(mc.currentScreen instanceof dev.jdtgtnh.client.MachineGui)) return;
        if (phase==42 && !(mc.currentScreen instanceof dev.jdtgtnh.client.EquipmentGui)) return;
        if (phase>=40 && phase<=43 && field!=null) {
            try {field.client(this,mc,phase,shotTicks);}
            catch(Throwable t) {t.printStackTrace(out);failed++;phase=0;}
        }
        if (phase==23 && (mc.currentScreen!=null || mc.thePlayer.rotationPitch<89F || mc.theWorld.loadedEntityList.stream().noneMatch(e->e instanceof TimeWand.Acceleration)))return;
        if (phase==1 && !(mc.currentScreen instanceof dev.jdtgtnh.client.MachineGui))return;
        if (phase==2 && !(mc.currentScreen instanceof dev.jdtgtnh.client.EquipmentGui))return;
        if (phase>=8 && phase<=10 && !(mc.currentScreen instanceof dev.jdtgtnh.client.PortableGui))return;
        if (phase==11 && !(mc.currentScreen instanceof dev.jdtgtnh.client.EquipmentGui))return;
        if (phase>=8 && phase<=11 && shotTicks==3) {
            mc.playerController.windowClick(mc.thePlayer.openContainer.windowId,phase==11?0:1,0,1,mc.thePlayer);
        }
        if (phase==16 && shotTicks<10) mc.ingameGUI.getChatGUI().clearChatMessages();
        if (phase==16 && shotTicks==22) {
            int visible=0;
            boolean centered=true;
            for(Object entity:mc.theWorld.loadedEntityList) if(entity instanceof TimeWand.Acceleration){
                TimeWand.Acceleration clock=(TimeWand.Acceleration)entity;
                if(clock.isDead)continue;
                visible++;
                centered &= Math.abs(clock.posY-Math.floor(clock.posY)-0.5)<0.001;
                TimeWand.Acceleration correction=new TimeWand.Acceleration(mc.theWorld);
                correction.setPositionAndRotation2(clock.posX,clock.posY,clock.posZ,0,0,3);
                centered &= Math.abs(correction.posY-clock.posY)<0.001;
            }
            test(visible>=4 && centered,"GT client clock labels stay centered on "+visible+" machines");
        }
        if (shotTicks>=14)ack=phase;
        if (++shotTicks==(phase>=8?12:8) || shotTicks==24 && phase<4 || shotTicks==35 && (phase==7 || phase==12 || phase==13 || phase>=17)){
            try {
                out.println("GUI "+mc.currentScreen+(gui==null?"":" RS="+gui.settings.redstone));
                out.println(net.minecraft.util.ScreenShotHelper.saveScreenshot(new File("."),name+"-"+phase+"-"+shotTicks+".png",mc.displayWidth,mc.displayHeight,mc.getFramebuffer()));
                out.flush();
                if(mc.currentScreen instanceof dev.jdtgtnh.client.MachineGui && shotTicks==8) {
                    mc.playerController.sendEnchantPacket(mc.thePlayer.openContainer.windowId,0);
                    if (phase==1) P2Probe.drag((dev.jdtgtnh.client.MachineGui)mc.currentScreen);
                }
                if(mc.currentScreen instanceof dev.jdtgtnh.client.EquipmentGui && shotTicks==8)mc.playerController.sendEnchantPacket(mc.thePlayer.openContainer.windowId,32);
            }catch(Throwable e){e.printStackTrace(out);}
        }
    }
    static String name;
    @Mod.EventHandler public void loaded(FMLLoadCompleteEvent event) throws Exception {
        name=System.getProperty("jdt.qa");
        if (name==null || !name.matches("JDT_[a-zA-Z0-9_]+") || !new File("jdt-qa-sandbox").exists()) return;
        resume=System.getProperty("jdt.resume");
        journeyWorld=Boolean.getBoolean("jdt.journey");
        if (journeyWorld) {
            if (resume!=null) return;
            net.minecraftforge.common.ForgeChunkManager.setForcedChunkLoadingCallback(this,(tickets,world)->{});
        }
        if(resume!=null && !ownFixture(resume))return;
        if(new File("saves",name).exists() || new File(name+".txt").exists())return;
        out=new PrintStream(name+".txt","UTF-8");
        out.println("Registry "+Content.items.size()+" + "+Content.blocks.size()+" recipes "+Crafting.REGISTERED.size()+" unresolved "+Crafting.UNRESOLVED);
        out.flush();
        FMLCommonHandler.instance().bus().register(this);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
    }
    @SubscribeEvent public void client(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.thePlayer!=null && mc.theWorld!=null) {
            if (Boolean.getBoolean("jdt.visual") && !done) P2Visual.client(this,mc);
            clientDim=mc.thePlayer.dimension;
            if(targetDim==clientDim && mc.theWorld.provider.dimensionId==targetDim
                    && mc.theWorld.blockExists((int)Math.floor(mc.thePlayer.posX),4,(int)Math.floor(mc.thePlayer.posZ)))
                confirmedDim=clientDim;
        }
        if(++n==50){
            try {
                out.println("Starting integrated server");out.flush();
                if(resume!=null && ownFixture(resume))mc.launchIntegratedServer(resume,resume,null);
                else if (journeyWorld) {
                    mc.gameSettings.difficulty=EnumDifficulty.PEACEFUL;
                    watchdog=System.currentTimeMillis()+6L*3600*1000;
                    mc.launchIntegratedServer(name,name,JourneyProbe.settings());
                } else mc.launchIntegratedServer(name,name,new WorldSettings(5821L,WorldSettings.getGameTypeById(1),false,false,WorldType.FLAT).setWorldName("2;7,2x3,2;1;"));
            }catch(Throwable ex){ex.printStackTrace(out);done=true;}
        }
        if ((phase>=4 && phase<=7 || phase==51 || phase==52) && !neiDone && mc.thePlayer!=null && !done) {
            try {
                int k=neiTick++/42;
                if(k>=6) {
                    mc.displayGuiScreen(null);layouts(mc);phase=0;neiDone=true;
                } else if(neiTick%42==1){
                    phase=k<4?4+k:47+k;
                    String kind=new String[]{"goo","liquid","mining","feeding","upgrades","paxels"}[k];
                    mc.gameSettings.hideGUI=false;
                    mc.displayGuiScreen(new net.minecraft.client.gui.inventory.GuiInventory(mc.thePlayer));
                    boolean opened=codechicken.nei.recipe.GuiCraftingRecipe.openRecipeGui("justdirethings."+kind);
                    if (mc.currentScreen instanceof codechicken.nei.recipe.GuiRecipe) {
                        codechicken.nei.recipe.GuiRecipe g=(codechicken.nei.recipe.GuiRecipe)mc.currentScreen;
                        out.println("NEI "+kind+" "+g.getHandlerName()+" count "+g.getHandler().numRecipes());
                        int expected=k==0?Transformations.ALL.stream().mapToInt(t->5-t.rule.tier).sum():new int[]{0,6,8,4,151,2}[k];
                        test(opened && g.getHandler().numRecipes()==expected,"NEI "+kind+" "+expected+" recipes");
                    } else test(false,"NEI screen did not open for "+kind);
                    if(k==4) P2Probe.navigation();
                    if(k==0) {
                        dev.jdtgtnh.client.NEIJustDireThingsConfig.Goo h=new dev.jdtgtnh.client.NEIJustDireThingsConfig.Goo();
                        h.loadUsageRecipes(new ItemStack(Blocks.iron_block));
                        test(h.numRecipes()==4,"NEI iron usage four tiers");
                        h=new dev.jdtgtnh.client.NEIJustDireThingsConfig.Goo();
                        h.loadCraftingRecipes(new ItemStack(Content.ores[3]));
                        test(h.numRecipes()==1 && h.getIngredientStacks(0).get(0).item.getMetadata()==9,"NEI EV output exact titanium meta");
                    }
                }
            } catch (Throwable t) {t.printStackTrace(out);failed++;neiDone=true;mc.displayGuiScreen(null);}
        }
        if(guideReady && !guideDone && !done && mc.thePlayer!=null) {
            try{handbook(mc);}catch(Throwable t){t.printStackTrace(out);failed++;phase=0;mc.displayGuiScreen(null);guideDone=true;}
        }
        if(!journeyWorld && n%200==0){out.println("Client tick "+n+" screen "+mc.currentScreen);out.flush();}
        if((done && ++after==20) || (journeyWorld ? watchdog!=0 && System.currentTimeMillis()>watchdog : n==5200)) {
            out.println("Exit");out.close();
            if(mc.theWorld!=null) {
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld(null);
                mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
            }
            mc.shutdown();
        }
    }
    @SubscribeEvent public void server(TickEvent.WorldTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || started || !(event.world instanceof WorldServer) || event.world.provider.dimensionId!=0 || event.world.playerEntities.isEmpty())return;
        WorldServer w=(WorldServer)event.world;
        EntityPlayerMP p=(EntityPlayerMP)w.playerEntities.get(0);
        if(p.ticksExisted<20)return;
        if (journeyWorld) {
            try {journey=new JourneyProbe(this,w,p);started=true;}
            catch (Throwable t) {t.printStackTrace(out);failed++;done=started=true;}
            return;
        }
        if (Boolean.getBoolean("jdt.altSeed") && resume==null) {
            try { if (!SupplyProbe.substitute(w,p)) return; } catch (Throwable t) {t.printStackTrace(out);failed++;}
            started=done=true;
            out.println("FINISHED passed="+passed+" failed="+failed);out.flush();return;
        }
        if (Boolean.getBoolean("jdt.visual") && resume==null) {
            try {if (!P2Visual.server(this,w,p)) return;}catch(Throwable t) {t.printStackTrace(out);failed++;}
            started=done=true;
            out.println("FINISHED passed="+passed+" failed="+failed);out.flush();return;
        }
        if (Boolean.getBoolean("jdt.p2") && resume==null) {
            if (!dev.jdtgtnh.Balance.synced() && p.ticksExisted<400) return;
            try {P2Probe.run(w,p);}catch(Throwable t) {t.printStackTrace(out);failed++;}
            started=done=true;
            out.println("FINISHED passed="+passed+" failed="+failed);out.flush();return;
        }
        if (Boolean.getBoolean("jdt.p1") && resume==null) {
            try {P1Probe.run(w,p);}catch(Throwable t) {t.printStackTrace(out);failed++;}
            started=done=true;
            out.println("FINISHED passed="+passed+" failed="+failed);out.flush();return;
        }
        if (Boolean.getBoolean("jdt.factory") && resume==null) {
            try {
                if (factory==null) factory=new FactoryProbe(w,p);
                if (!factory.tick()) return;
            } catch(Throwable t) {t.printStackTrace(out);failed++;}
            started=done=true;
            out.println("FINISHED passed="+passed+" failed="+failed);out.flush();return;
        }
        if(resume==null && !fieldDone && !Boolean.getBoolean("jdt.powerOnly") && !Boolean.getBoolean("jdt.wandOnly")) {
            try {
                if(field==null)field=new FieldProbe(w,p);
                if(!field.tick(this))return;
            } catch(Throwable ex){ex.printStackTrace(out);failed++;}
            try {if(field!=null)field.restore(this);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
            fieldDone=true;
            out.println("Field complete passed="+passed+" failed="+failed);
            out.flush();
            if(Boolean.getBoolean("jdt.fieldOnly")) {
                started=true;
                out.println("FINISHED passed="+passed+" failed="+failed);
                out.flush();done=true;
            }
            return;
        }
        if(resume==null && !generalDone && !Boolean.getBoolean("jdt.powerOnly")) {
            try {
                if(general==null)general=new WandProbe(w,p);
                if(!general.tick(this))return;
            } catch(Throwable ex){ex.printStackTrace(out);failed++;}
            try {if(general!=null)general.restore(this);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
            generalDone=true;
            out.println("Wand complete passed="+passed+" failed="+failed);
            out.flush();
            if(Boolean.getBoolean("jdt.wandOnly")){
                started=true;
                out.println("FINISHED passed="+passed+" failed="+failed);
                out.flush();done=true;
            }
            return;
        }
        if(resume==null && !powerDone) {
            try {
                if(power==null)power=new PowerProbe(w,p);
                if(!power.tick(this))return;
            } catch(Throwable ex) {ex.printStackTrace(out);failed++;}
            try {if(power!=null)power.restore(this);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
            out.println("GT power complete passed="+passed+" failed="+failed);
            out.flush();
            powerDone=true;
            if(Boolean.getBoolean("jdt.powerOnly")){
                started=true;
                out.println("FINISHED passed="+passed+" failed="+failed);
                out.flush();done=true;return;
            }
            return;
        }
        started=true;
        if(resume!=null){
            try {
                if (Integer.getInteger("jdt.migration",0)>0) {
                    MigrationProbe.run(w,p,resume);
                } else if(reloadedField==null) {
                    reloaded(w,p);started=false;return;
                }
                if (reloadedField!=null) reloadedField.nextTick(w,p);
            }catch(Throwable t){t.printStackTrace(out);failed++;}
            out.println("FINISHED passed="+passed+" failed="+failed);
            out.flush();done=true;return;
        }
        try{run(w,p);}catch(Throwable t){t.printStackTrace(out);failed++;}
        out.println("MAIN passed="+passed+" failed="+failed);out.flush();if(gui==null)done=true;
    }
    static synchronized void test(boolean result,String message) {
        if(result){passed++;out.print("PASS ");}else{failed++;out.print("FAIL ");}
        out.println(message);out.flush();
    }
    static ItemStack use(Object in){
        if (in instanceof List)in=((List)in).get(0);
        if(in==null)return null;
        ItemStack stack=((ItemStack)in).copy();
        if(stack.getMetadata()==OreDictionary.WILDCARD_VALUE)stack.setMetadata(0);
        return stack;
    }
    static InventoryCrafting grid() {
        return new InventoryCrafting(new Container(){
            @Override public boolean canInteractWith(EntityPlayer p){return true;}
        },3,3);
    }
    static boolean matches(ItemStack a, ItemStack b){
        return a!=null && b!=null && a.isItemEqual(b) && a.stackSize==b.stackSize;
    }
    static MachineTile machine(World w, MachineKind k, int x,int y,int z,int d) {
        w.setBlockToAir(x,y,z);
        w.setBlock(x,y,z,k.block,d,3);
        return (MachineTile)w.getTileEntity(x,y,z);
    }
    boolean guard,placementOnly;
    int blockedBreaks;
    int guardX,guardY,guardZ;
    boolean guarded(net.minecraftforge.event.world.BlockEvent ev) {
        return guard && ev.x==guardX && ev.y==guardY && ev.z==guardZ;
    }
    @SubscribeEvent public void refuse(net.minecraftforge.event.world.BlockEvent.PlaceEvent ev) {
        if(guarded(ev))ev.setCanceled(true);
    }
    static int countWorld(World w,int x,int y,int z,Item item){
        int count=0;
        for(Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))){
            EntityItem e=(EntityItem)o;
            if(!e.isDead && e.getEntityItem().getItem()==item)count+=e.getEntityItem().stackSize;
        }
        return count;
    }
    static boolean harvestCentered(World w,int x,int y,int z) {
        boolean found=false;
        for(Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1))){
            EntityItem e=(EntityItem)o;
            if(e.isDead || e.getEntityItem().getItem()!=Items.wheat)continue;
            if(e.motionX!=0 || e.motionZ!=0 || Math.abs(e.posX-x-0.5)>0.01 || Math.abs(e.posZ-z-0.5)>0.01)return false;
            found=true;
        }
        return found;
    }
    void actions(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
        guardX=x+1;guardY=y;guardZ=z;
        w.theChunkProviderServer.loadChunk((x+5)>>4,z>>4);
        w.theChunkProviderServer.loadChunk((x-6)>>4,z>>4);
        for(int version=0;version<2;version++){
            boolean adv=version==1;
            String level=adv?"advanced":"simple";
            w.setBlockToAir(x+1,y,z);
            MachineTile placer=machine(w,adv?PLACER_2:PLACER,x,y,z,5);
            placer.owner=p.getUniqueID();
            placer.rf=placer.kind.cost;
            placer.settings.interval=1;
            placer.setInventorySlotContents(0,new ItemStack(Content.ores[0],2));
            guard=true;
            placer.updateEntity();
            test(w.isAirBlock(x+1,y,z) && placer.rf==placer.kind.cost && placer.getStackInSlot(0).stackSize==2,level+" protected placement refunded");
            guard=false;
            if(adv){
                placer.settings.filter[0]=new ItemStack(Blocks.sand);
                placer.updateEntity();
                test(w.isAirBlock(x+1,y,z) && placer.rf==500,level+" placement whitelist");
                placer.settings.blacklist=true;
            }
            placer.updateEntity();
            test(w.getBlock(x+1,y,z)==Content.ores[0] && placer.getStackInSlot(0).stackSize==1 && placer.rf==0,level+" placer consumes one");
            placer.setInventorySlotContents(0,null);
            MachineTile breaker=machine(w,adv?BREAKER_2:BREAKER,x,y,z,5);
            breaker.owner=p.getUniqueID();
            breaker.rf=breaker.kind.cost;
            breaker.settings.interval=1200;
            breaker.setInventorySlotContents(0,new ItemStack(Items.iron_pickaxe));
            test(!MachineActions.run(breaker) && w.getBlock(x+1,y,z)==Content.ores[0] && "speed".equals(breaker.breakIssue()),
                level+" disabled vanilla pick does not bypass pack restrictions");
            dev.jdtgtnh.integration.WailaProvider hud=new dev.jdtgtnh.integration.WailaProvider();
            NBTTagCompound speedMsg=hud.getNBTData(p,breaker,new NBTTagCompound(),w,x,y,z);
            test("speed".equals(speedMsg.getString("JdtBreakIssue")) && net.minecraft.util.StatCollector.canTranslate("jdt.waila.breaker.speed"),level+" Waila speed warning");
            breaker.setInventorySlotContents(0,new ItemStack(Content.find("eclipsealloy_pickaxe")));
            test(!MachineActions.run(breaker) && w.getBlock(x+1,y,z)==Content.ores[0] && "energy".equals(breaker.breakIssue()),
                level+" discharged EV tool refused");
            NBTTagCompound chargeMsg=hud.getNBTData(p,breaker,new NBTTagCompound(),w,x,y,z);
            test("energy".equals(chargeMsg.getString("JdtBreakIssue")) && net.minecraft.util.StatCollector.canTranslate("jdt.waila.breaker.energy"),level+" Waila charge warning");
            breaker.setInventorySlotContents(0,adv?new ItemStack(Content.find("ferricore_pickaxe")):steelPick());
            ItemStack initialTool=breaker.getStackInSlot(0).copy();
            guard=true;
            int oldDenials=blockedBreaks;
            test(!MachineActions.run(breaker) && w.getBlock(x+1,y,z)==Content.ores[0] && ItemStack.areItemStacksEqual(initialTool,breaker.getStackInSlot(0))
                && blockedBreaks==oldDenials+1,level+" cancelled break leaves pick and block intact");
            guard=false;
            int before=countWorld(w,x+1,y,z,Content.raw[0]);
            breaker.updateEntity();
            int harvested=countWorld(w,x+1,y,z,Content.raw[0])-before;
            if(!w.isAirBlock(x+1,y,z)||harvested==0) {
                FakePlayer fpick=breaker.actor;
                out.println("BREAKER "+level+" target="+w.getBlock(x+1,y,z)+" rf="+breaker.rf+" denials="+(blockedBreaks-oldDenials)+" tool="+breaker.getStackInSlot(0)+" actor="+(fpick!=null));
                if(fpick!=null){
                    fpick.inventory.setInventorySlotContents(0,breaker.getStackInSlot(0));
                    Block ore=Content.ores[0];
                    out.println("BREAKER actor item="+fpick.getHeldItem()+" hardness="+ore.getPlayerRelativeBlockHardness(fpick,w,x+1,y,z)+" harvestable="+ore.canHarvestBlock(fpick,0)
                        +" mine="+w.canMineBlock(fpick,x+1,y,z)+" edit="+fpick.canPlayerEdit(x+1,y,z,1,fpick.getHeldItem()));
                    fpick.inventory.setInventorySlotContents(0,null);
                }
            }
            test(w.isAirBlock(x+1,y,z) && breaker.rf==0 && breaker.breakIssue()==null && harvested>=3 && harvested<=4,level+" machine harvest "+harvested);
            w.setBlock(x+1,y,z,Blocks.chest,0,3);
            breaker.rf=breaker.kind.cost;
            test(!MachineActions.run(breaker) && w.getBlock(x+1,y,z)==Blocks.chest,level+" breaker skips tile inventory");
            breaker.setInventorySlotContents(0,null);
            MachineTile sensor=machine(w,adv?SENSOR_2:SENSOR,x,y,z,5);
            sensor.rf=sensor.kind.cost*2;
            sensor.updateEntity();
            test(sensor.signal==15 && sensor.rf==sensor.kind.cost,level+" block sensor signal 15");
            w.setBlockToAir(x+1,y,z);
            sensor.updateEntity();
            test(sensor.signal==0 && sensor.rf==0,level+" block sensor cleared");
            MachineTile fp=machine(w,adv?FLUID_PLACE_2:FLUID_PLACE,x,y,z,5);
            fp.rf=fp.kind.cost;fp.settings.interval=1;
            fp.fill(ForgeDirection.UNKNOWN,new FluidStack(FluidRegistry.WATER,999),true);
            fp.updateEntity();
            test(fp.rf==fp.kind.cost && fp.tank.getFluidAmount()==999 && w.isAirBlock(x+1,y,z),level+" reject partial bucket");
            fp.fill(ForgeDirection.UNKNOWN,new FluidStack(FluidRegistry.WATER,1),true);
            guard=true;fp.updateEntity();
            test(fp.rf==fp.kind.cost && fp.tank.getFluidAmount()==1000 && w.isAirBlock(x+1,y,z),level+" protected fluid placement refunded");
            guard=false;fp.updateEntity();
            test(fp.rf==0 && fp.tank.getFluidAmount()==0 && w.getBlock(x+1,y,z)==Blocks.water,level+" one source placed");
            MachineTile fc=machine(w,adv?FLUID_COLLECT_2:FLUID_COLLECT,x,y,z,5);
            fc.rf=fc.kind.cost;fc.settings.interval=1;
            Block waterSource=w.getBlock(x+1,y,z);oldDenials=blockedBreaks;
            guard=true;fc.updateEntity();
            test(fc.rf==fc.kind.cost && fc.tank.getFluidAmount()==0 && w.getBlock(x+1,y,z)==waterSource && w.getBlockMetadata(x+1,y,z)==0
                && blockedBreaks==oldDenials+1,level+" protected fluid collection refunded");
            guard=false;fc.updateEntity();
            test(fc.rf==0 && fc.tank.getFluidAmount()==1000 && w.isAirBlock(x+1,y,z),level+" one source collected");
            w.setBlock(x+1,y,z,Blocks.flowing_water,3,2);fc.rf=fc.kind.cost;fc.updateEntity();
            test(fc.rf==fc.kind.cost && fc.tank.getFluidAmount()==1000,level+" flowing water makes no source");
            w.setBlockToAir(x+1,y,z);
            MachineTile d=machine(w,adv?DROPPER_2:DROPPER,x,y,z,5);
            d.rf=d.kind.cost;d.settings.interval=1;d.settings.amount=3;d.settings.redstone=3;
            int slot=adv?8:0;
            d.setInventorySlotContents(slot,new ItemStack(Items.apple,7));
            int apples=countWorld(w,x+1,y,z,Items.apple);
            d.updateEntity();
            test(d.getStackInSlot(slot).stackSize==7,level+" pulse mode idle");
            w.setBlock(x,y-1,z,Blocks.redstone_block,0,3);
            d.updateEntity();d.updateEntity();
            w.setBlockToAir(x,y-1,z);
            test(d.rf==0 && d.getStackInSlot(slot).stackSize==4 && countWorld(w,x+1,y,z,Items.apple)-apples==3,level+" one rising edge drops exactly three");
            d.setInventorySlotContents(slot,null);
        }
        MachineTile collector=machine(w,COLLECTOR,x,y,z,5);
        w.setBlock(x-1,y,z,Blocks.chest,0,3);
        IInventory chest=(IInventory)w.getTileEntity(x-1,y,z);
        collector.settings.filter[0]=new ItemStack(Items.apple);
        collector.settings.mode=1;
        test(!MachineActions.run(collector),"collector waits for pickup delay");
        collector.settings.mode=0;
        for(int i=0;i<chest.getSizeInventory();i++)chest.setInventorySlotContents(i,new ItemStack(Items.apple,i==0?63:64));
        int before=countWorld(w,x+1,y,z,Items.apple);
        test(MachineActions.run(collector) && chest.getStackInSlot(0).stackSize==64 && countWorld(w,x+1,y,z,Items.apple)==before-1,"collector partial transfer conserves items");
        test(!MachineActions.run(collector) && countWorld(w,x+1,y,z,Items.apple)==before-1,"full inventory leaves item entity intact");
        for(int i=0;i<chest.getSizeInventory();i++)chest.setInventorySlotContents(i,null);
        w.setBlockToAir(x-1,y,z);
        MachineTile tx=machine(w,TRANSMITTER,x,y,z,1);
        MachineTile rx=machine(w,PLACER_2,x+2,y,z,1);
        tx.settings.size=new int[]{5,1,1};tx.rf=1000;
        tx.updateEntity();
        test(tx.rf==0 && rx.rf==980,"wireless 1000 RF over two blocks nets 980");
        MachineTile gen=machine(w,GENERATOR,x-1,y,z,5);
        gen.rf=1000;gen.updateEntity();
        test(gen.rf==0 && tx.rf==1000,"adjacent generator output 1000 RF");
        MachineTile l=machine(w,SWAPPER_2,x,y,z,1),r=machine(w,SWAPPER_2,x+4,y,z,1);
        l.settings.size[2]=r.settings.size[2]=3;
        l.rf=149;l.settings.redstone=0;l.settings.interval=1;
        l.owner=r.owner=p.getUniqueID();
        for(int k=-1;k<=1;k++)w.setBlock(x,y+1,z+k,Blocks.wool,k+1,3);
        test(l.link(r),"advanced swapper links");
        l.updateEntity();
        test(l.rf==149 && w.isAirBlock(x+4,y+1,z),"advanced swapper needs RF for whole volume");
        guardX=x+4;guardY=y+1;guardZ=z;guard=true;
        placementOnly=true;
        l.rf=150;l.updateEntity();guard=false;placementOnly=false;
        boolean original=true;
        for(int k=-1;k<=1;k++)original&=w.getBlock(x,y+1,z+k)==Blocks.wool && w.getBlockMetadata(x,y+1,z+k)==k+1 && w.isAirBlock(x+4,y+1,z+k);
        test(l.rf==150 && original,"advanced swapper rolls back all cells if center denied");
        l.updateEntity();
        boolean finalState=true;
        for(int k=-1;k<=1;k++)finalState&=w.getBlock(x+4,y+1,z+k)==Blocks.wool && w.getBlockMetadata(x+4,y+1,z+k)==k+1 && w.isAirBlock(x,y+1,z+k);
        test(l.rf==0 && finalState,"three-cell swap spends exactly 150 RF and retains metadata");
        l.unlink();
        MachineTile access=machine(w,ACCESSOR,x,y,z,1);
        access.owner=p.getUniqueID();
        ItemStack previous=p.inventory.getStackInSlot(7);
        p.inventory.setInventorySlotContents(7,null);
        try{
            test(access.getSizeInventory()==0 && access.getSlotsForFace(0).length==0,"accessor default closed");
            access.settings.mode=4;
            access.setInventorySlotContents(7,new ItemStack(Items.apple,5));
            test(matches(p.inventory.getStackInSlot(7),new ItemStack(Items.apple,5)) && !access.canExtractItem(7,p.inventory.getStackInSlot(7),1)
                && access.decrStackSize(7,1)==null,"accessor insert only");
            access.settings.mode=3;
            test(matches(access.decrStackSize(7,1),new ItemStack(Items.apple,1)) && p.inventory.getStackInSlot(7).stackSize==4,"accessor online owner");
            access.owner=UUID.randomUUID();
            test(access.getSizeInventory()==0 && access.getStackInSlot(7)==null && access.decrStackSize(7,1)==null,"offline accessor closed");
            int hx=(int)Math.floor(p.posX)+1,hy=(int)Math.floor(p.posY),hz=(int)Math.floor(p.posZ)-2;
            MachineTile holder=machine(w,HOLDER,hx,hy,hz,1);
            holder.owner=UUID.randomUUID();holder.settings.mode=1;
            holder.setInventorySlotContents(7,new ItemStack(Items.stick,3));
            test(!holder.swapInventory(p),"holder refuses nonowner");
            holder.owner=p.getUniqueID();
            test(holder.swapInventory(p) && matches(p.inventory.getStackInSlot(7),new ItemStack(Items.stick,3))
                && matches(holder.getStackInSlot(7),new ItemStack(Items.apple,4)),"holder hotbar swap");
            test(holder.swapInventory(p) && matches(p.inventory.getStackInSlot(7),new ItemStack(Items.apple,4)),"holder hotbar restoration");
            holder.setInventorySlotContents(7,null);w.setBlockToAir(hx,hy,hz);
        }finally{p.inventory.setInventorySlotContents(7,previous);}
    }
    static void machines(WorldServer w, EntityPlayerMP p, int x,int y,int z) {
        out.println("MACHINE TESTS");
        for(MachineKind k:MachineKind.values()) {
            MachineTile m=machine(w,k,x,y,z,1);
            NBTTagCompound tag=new NBTTagCompound();
            m.writeToNBT(tag);
            MachineTile copy=new MachineTile();
            copy.readFromNBT(tag);
            test(copy.kind==k&&copy.getSizeInventory()==m.getSizeInventory()&&copy.tank.getCapacity()==k.tank,"reload "+k);
        }
        for(int tier=0;tier<4;tier++){
            MachineTile c=machine(w,CLICKER,x,y,z,5);
            w.setBlockToAir(x+1,y,z);w.setBlock(x+1,y,z,Content.goo[tier],0,3);
            GooTile g=(GooTile)w.getTileEntity(x+1,y,z);
            c.settings.interval=1;
            c.setInventorySlotContents(0,new ItemStack(Content.feed,4,(tier+1)%4));
            c.updateEntity();
            test(!g.process().alive()&&c.getStackInSlot(0).stackSize==4,"reject bad feed "+tier);
            c.setInventorySlotContents(0,new ItemStack(Content.feed,11,tier));
            boolean ok=true;
            for(int i=0;i<10;i++){
                c.updateEntity();c.updateEntity();
                if(!g.process().alive()||c.getStackInSlot(0)==null||c.getStackInSlot(0).stackSize!=10-i){ok=false;break;}
                w.setBlock(x+2,y,z,Blocks.iron_block,0,2);
                for(int t=0;t<=2400/GooProcess.speed(tier+1);t++)g.updateEntity();
                if(g.process().alive()||w.getBlock(x+2,y,z)!=Content.ores[0]){ok=false;break;}
            }
            test(ok,"10 auto feeds "+tier);
            w.setBlockToAir(x+2,y,z);
        }
        MachineTile high=machine(w,CLICKER_2,x,y,z,5);
        high.settings.interval=1;
        high.setInventorySlotContents(0,new ItemStack(Content.feed,2,3));
        high.updateEntity();
        test(high.getStackInSlot(0).stackSize==2&&high.receiveEnergy(ForgeDirection.UP,1000,true)==1000&&high.rf==0,"RF simulate and no power");
        high.receiveEnergy(ForgeDirection.UP,1000,false);
        high.updateEntity();high.updateEntity();
        test(high.rf==750&&high.getStackInSlot(0).stackSize==1,"250 RF per successful use");
        w.setBlockToAir(x+1,y,z);
        MachineTile generator=machine(w,GENERATOR,x,y,z,5);
        generator.setInventorySlotContents(0,new ItemStack(Content.fuel[3],2));
        generator.updateEntity();
        test(generator.rf==960&&generator.burning+generator.rf==129600*15&&generator.getStackInSlot(0).stackSize==1,"T4 energy "+generator.rf+" left "+generator.burning);
        NBTTagCompound n=new NBTTagCompound();generator.writeToNBT(n);generator.readFromNBT(n);
        test(generator.burning+generator.rf==129600*15&&generator.extractEnergy(ForgeDirection.UP,960,true)==960&&generator.rf==960,"32-bit fuel reload");
        MachineTile liquid=machine(w,FUEL_GENERATOR,x,y,z,1);
        FluidStack f=new FluidStack(Fluids.TYPES.get("refined_t4"),4001);
        test(liquid.fill(ForgeDirection.NORTH,f,true)==4000&&liquid.fill(ForgeDirection.NORTH,f,true)==0&&liquid.drain(ForgeDirection.UP,1000,false).amount==1000&&liquid.tank.getFluidAmount()==4000,"tank full and simulation");
        liquid.updateEntity();
        test(liquid.rf==4000&&liquid.tank.getFluidAmount()==3999,"1 mB -> 4000 RF");
        MachineTile xp=machine(w,XP,x,y,z,1);
        int original=Experience.total(p);
        Experience.set(p,1426);
        boolean put=Experience.transfer(xp,p,1250);
        boolean take=Experience.transfer(xp,p,-1250);
        test(put&&take&&Experience.total(p)==1426&&xp.tank.getFluidAmount()==0,"XP round trip "+Experience.total(p));
        Experience.set(p,original);
        MachineTile left=machine(w,SWAPPER,x,y,z,5);
        MachineTile right=machine(w,SWAPPER,x+5,y,z,4);
        Block bud=Content.blocks.get("time_crystal_budding_block");
        w.setBlock(x+1,y,z,bud,2,2);w.setBlockToAir(x+4,y,z);
        test(left.link(right),"pair swappers");
        n=new NBTTagCompound();left.writeToNBT(n);left.readFromNBT(n);
        boolean swapped=MachineActions.run(left);
        test(swapped&&w.isAirBlock(x+1,y,z)&&w.getBlock(x+4,y,z)==bud&&w.getBlockMetadata(x+4,y,z)==2,"swap budding stage 2");
        w.setBlockToAir(x+4,y,z);w.setBlockToAir(x+5,y,z);
        MachineTile par=machine(w,PARADOX,x,y,z,5);
        w.setBlock(x+1,y,z,Blocks.iron_ore,0,2);
        test(Paradox.capture(par)&&Paradox.count(par)==1,"safe snapshot");
        w.setBlockToAir(x+1,y,z);
        par.rf=500000;par.fill(ForgeDirection.UP,new FluidStack(Fluids.TYPES.get("time"),200),true);
        MachineActions.run(par);
        for(int i=0;i<5;i++)par.updateEntity();
        n=new NBTTagCompound();par.writeToNBT(n);par.readFromNBT(n);
        for(int i=0;i<20;i++)par.updateEntity();
        test(w.getBlock(x+1,y,z)==Blocks.iron_ore&&par.rf==250000&&par.tank.getFluidAmount()==150,"paradox reload cost once");
        w.setBlock(x+1,y,z,Blocks.chest,0,3);
        test(!Paradox.capture(par),"no inventory snapshot");
        ReleaseProbe.paradox(w,par,x+1,y,z);
        w.setBlockToAir(x+1,y,z);
        w.setBlockToAir(x,y,z);
    }
    static void crafting(WorldServer w) {
        int good=0, bad=0;
        for(Map.Entry<String,IRecipe> e:Crafting.REGISTERED.entrySet()) {
            IRecipe r=e.getValue();
            if(r instanceof EquipmentRecipe)continue;
            try{
                boolean shaped=r instanceof ShapedOreRecipe;
                int width=3;
                if(shaped) {
                    java.lang.reflect.Field f=ShapedOreRecipe.class.getDeclaredField("width");
                    f.setAccessible(true);width=f.getInt(r);
                }
                Object[] in=shaped?((ShapedOreRecipe)r).getInput():((ShapelessOreRecipe)r).getInput().toArray();
                InventoryCrafting g=grid();
                for(int i=0;i<in.length;i++) {
                    ItemStack item=use(in[i]);
                    if(item!=null && e.getKey().endsWith("_nbtclear"))Abilities.tag(item).setTag("JdtSettings",new NBTTagCompound());
                    g.setInventorySlotContents((i/width)*3+i%width,item);
                }
                ItemStack result=CraftingManager.getInstance().findMatchingRecipe(g,w);
                if(matches(result,r.getRecipeOutput()))good++;
                else {bad++;out.println("REGULAR "+e.getKey()+" got "+result+" expected "+r.getRecipeOutput()+" self "+r.matches(g,w));}
            }catch(Throwable ex){bad++;out.println("REGULAR "+e.getKey()+" exception "+ex);}
        }
        test(Crafting.UNRESOLVED.isEmpty(),"zero unresolved inputs");
        test(bad==0,"all regular crafts "+good+" bad "+bad);
    }
    static void items(WorldServer w,EntityPlayerMP p,int x,int y,int z) {
        out.println("ITEM TESTS");
        boolean old=p.capabilities.isCreativeMode;
        p.capabilities.isCreativeMode=false;
        try {
            ItemStack f=new ItemStack(Content.find("fuel_canister"));
            int next=(p.inventory.currentItem+1)%9;
            ItemStack previous=p.inventory.getStackInSlot(next);
            p.inventory.setInventorySlotContents(next,new ItemStack(Content.fuel[1],3));
            Canisters.insert(p,f,p.inventory,next);
            ItemStack remainder=f.getItem().getContainerItem(f);
            test(Canisters.value(f)==43200&&Content.burnTime(f)==200&&Canisters.value(remainder)==43000&&Canisters.speed(f)==4,"fuel can storage and remainder");
            ItemStack gen=new ItemStack(Content.find("pocket_generator"));
            p.inventory.setInventorySlotContents(next,new ItemStack(Content.fuel[0],2));
            Canisters.insert(p,gen,p.inventory,next);
            ItemStack pick=new ItemStack(Content.find("celestigem_pickaxe"));
            p.inventory.setInventorySlotContents(next,pick);
            gen.getItem().onUpdate(gen,w,p,3,true);
            test(((Chargeable)pick.getItem()).getEnergyStored(pick)==120&&Canisters.value(gen)==9592,"pocket generation and item charging");
            ItemStack po=new ItemStack(Content.find("potion_canister"));
            p.inventory.setInventorySlotContents(next,new ItemStack(Items.potionitem,1,8197));
            Canisters.insert(p,po,p.inventory,next);
            test(Canisters.Potions.units(po)==250&&Canisters.Potions.draw(po,25,true)!=null&&Canisters.Potions.units(po)==225,"potion can 250 - 25");
            p.inventory.setInventorySlotContents(next,previous);
            ItemStack can=new ItemStack(Content.find("fluid_canister"));
            IFluidContainerItem vessel=(IFluidContainerItem)can.getItem();
            FluidStack water=new FluidStack(FluidRegistry.WATER,9000);
            test(vessel.fill(can,water,false)==8000&&vessel.getFluid(can)==null&&vessel.fill(can,water,true)==8000&&vessel.fill(can,water,true)==0,"vessel simulate and full");
            test(vessel.drain(can,1000,false).amount==1000&&vessel.drain(can,9000,true).amount==8000&&vessel.getFluid(can)==null,"vessel exact drain");
            String[] source={"water","polymorphic","refined_t2","refined_t3","polymorphic","polymorphic"};
            String[] input={"polymorphic_catalyst","coal_t2","coal_t3","coal_t4","time_crystal","portal_fluid_catalyst"};
            String[] target={"polymorphic","unrefined_t2","unrefined_t3","unrefined_t4","time","air"};
            for(int i=0;i<6;i++){
                Block b=i==0?Blocks.water:Fluids.TYPES.get(source[i]).getBlock();
                w.setBlock(x,y,z,b,0,2);
                ItemStack cat=new ItemStack(Content.find(input[i]),2);
                Block expected=i==5?Blocks.air:Fluids.TYPES.get(target[i]).getBlock();
                test(Fluids.react(w,x,y,z,cat)&&cat.stackSize==1&&w.getBlock(x,y,z)==expected,"fluid "+input[i]);
            }
            w.setBlock(x,y,z,Blocks.flowing_water,3,2);
            ItemStack cat=new ItemStack(Content.find(input[0]),2);
            test(!Fluids.react(w,x,y,z,cat)&&cat.stackSize==2,"reject flowing");
            w.setBlock(x,y,z,Content.goo[0],0,2);
            GooTile g=(GooTile)w.getTileEntity(x,y,z);
            g.feed(new ItemStack(Content.feed),false);
            w.setBlock(x+1,y,z,Blocks.iron_block,0,2);
            ItemStack wand=new ItemStack(Content.find("time_wand"));
            TimeWand t=(TimeWand)wand.getItem();
            t.receiveEnergy(wand,100000,false);
            t.fill(wand,new FluidStack(Fluids.TYPES.get("time"),1000),true);
            t.onItemUseFirst(wand,p,w,x,y,z,1,0,0,0);
            t.onItemUseFirst(wand,p,w,x,y,z,1,0,0,0);
            List fields=w.getEntitiesWithinAABB(TimeWand.Acceleration.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1));
            test(t.getEnergyStored(wand)==99400&&t.amount(wand)==997&&fields.size()==1&&((TimeWand.Acceleration)fields.get(0)).rate()==4,"time 2x -> 4x cost and one field");
            if(!fields.isEmpty()) {
                TimeWand.Acceleration field=(TimeWand.Acceleration)fields.get(0);
                field.onUpdate();
                test(g.process().remaining(5)==2397,"4x field adds three goo ticks");
                g.updateEntity();
                test(g.process().remaining(5)==2396,"4x includes one natural goo tick");
                for(int i=0;i<39;i++)field.onUpdate();
                test(field.duration()==600 && field.remaining()==560,"40 elapsed wand ticks");
                t.onItemUseFirst(wand,p,w,x,y,z,1,0,0,0);
                test(field.duration()==600 && field.remaining()==580 && field.rate()==8,"wand returns half missing time");
                t.onItemUseFirst(wand,p,w,x,y,z,1,0,0,0);
                test(field.duration()==600 && field.remaining()==590 && field.rate()==16,"wand duration cap stays at 600");
                field.setDead();
            }
            w.setBlockToAir(x+1,y,z);
            w.setBlock(x,y,z,Blocks.stone,0,2);
            ItemStack gate=new ItemStack(Content.find("eclipsegate_wand"));
            ((Chargeable)gate.getItem()).receiveEnergy(gate,1000,false);
            boolean open=MotionWand.open(p,gate,x,y,z,4);
            test(open&&w.getBlock(x,y,z)==Content.blocks.get("eclipsegateblock"),"gate opens");
            if(open){
                net.minecraft.tileentity.TileEntity gt=w.getTileEntity(x,y,z);
                for(int i=0;i<100;i++)gt.updateEntity();
                test(w.getBlock(x,y,z)==Blocks.stone,"gate restores after 100 ticks");
            }
            w.setBlockToAir(x,y,z);
            ItemStack ball=new ItemStack(Content.find("creaturecatcher"));
            EntityPig pig=new EntityPig(w);
            pig.setPosition(x+0.5,y,z+0.5);
            boolean caught=Creatures.capture(ball,pig,p);
            test(caught&&pig.isDead&&Creatures.release(ball,w,p,x+0.5,y,z+0.5)&&!Creatures.release(ball,w,p,x+0.5,y,z+0.5),"only one mob release");
            String id=UUID.randomUUID().toString();
            Portals.Hole a=Portals.open(w,x+0.5,y+5,z+0.5,id,0,ForgeDirection.NORTH,null,false);
            Portals.Hole b=Portals.open(w,x+4.5,y+5,z+0.5,id,1,ForgeDirection.SOUTH,null,false);
            EntityItem coin=new EntityItem(w,x+0.5,y+5,z+0.5,new ItemStack(Items.apple));
            w.spawnEntityInWorld(coin);
            a.onUpdate();b.onUpdate();
            test(coin.posX==x+4.5&&!coin.isDead,"portal transit and cooldown x="+coin.posX);
            Portals.Links.of().close(id);a.onUpdate();b.onUpdate();
            test(a.isDead&&b.isDead,"close linked pair");
        } finally {p.capabilities.isCreativeMode=old;}
    }
    static void verifyRecipes(WorldServer w) {
        int total=0,bad=0;
        for(Map.Entry<String,IRecipe> row:Crafting.REGISTERED.entrySet()) {
            String id=row.getKey();
            IRecipe r=row.getValue();
            Object[] in=r instanceof ShapedOreRecipe?((ShapedOreRecipe)r).getInput():((ShapelessOreRecipe)r).getInput().toArray();
            InventoryCrafting selected=null;
            for(int width=3;width>=1;width--){
                if((in.length+width-1)/width>3)continue;
                InventoryCrafting g=grid();
                for(int k=0;k<in.length;k++){
                    ItemStack u=use(in[k]);
                    if(u!=null && id.endsWith("_nbtclear"))Abilities.tag(u).setTag("JdtSettings",new NBTTagCompound());
                    g.setInventorySlotContents(k/width*3+k%width,u);
                }
                if (r.matches(g,w)){ selected=g;break; }
            }
            ItemStack actual=selected==null?null:CraftingManager.getInstance().findMatchingRecipe(selected,w);
            ItemStack expected=selected==null?null:r.getCraftingResult(selected);
            if(!matches(actual,r.getRecipeOutput()) || !ItemStack.areItemStacksEqual(expected,actual)){
                out.println("RECIPE "+id+" actual="+actual+" expected="+expected+" own="+(selected!=null));
                bad++;
            }
            if(id.endsWith("_nbtclear") && selected!=null) {
                Abilities.tag(selected.getStackInSlot(0)).setInteger("JdtRF",123);
                if(r.matches(selected,w)) {bad++;out.println("RESET accepted stored RF "+id);}
            }
            total++;
        }
        test(total>=375 && bad==0,"all "+total+" grids resolved through GTNH CraftingManager, bad "+bad);
    }
    static void equipment(WorldServer w) {
        int a=0,other=0,bad=0;
        EnumSet<Ability> covered=EnumSet.noneOf(Ability.class);
        Set<Item> items=new HashSet<>();
        int configured=0;
        for(Map.Entry<String,IRecipe> e:Crafting.REGISTERED.entrySet()){
            if(!(e.getValue() instanceof EquipmentRecipe))continue;
            EquipmentRecipe r=(EquipmentRecipe)e.getValue();
            Object[] in=r.getInput();
            InventoryCrafting g=grid();
            for(int i=0;i<in.length;i++)g.setInventorySlotContents(i,use(in[i]));
            boolean mod=in.length==2;
            if(mod)a++;else other++;
            ItemStack base=g.getStackInSlot(mod?0:1);
            if(mod)dev.jdtgtnh.gear.Abilities.tag(base).setInteger("JdtQA",123);
            boolean ok=r.matches(g,w);
            ItemStack result=CraftingManager.getInstance().findMatchingRecipe(g,w);
            ok &= matches(result,r.getRecipeOutput());
            if(mod && ok) {
                g.setInventorySlotContents(0,result);
                ok=!r.matches(g,w)&&result.getTagCompound().getInteger("JdtQA")==123;
                ItemStack duplicate=CraftingManager.getInstance().findMatchingRecipe(g,w);
                ok&=duplicate==null;
                String id=Item.itemRegistry.getNameForObject(g.getStackInSlot(1).getItem());
                Ability action=Ability.forUpgrade(id.substring(id.indexOf(':')+1));
                if (action!=null && Abilities.active(result,action) && Abilities.choices(result).contains(action)) {
                    ItemStack sample=result.copy();
                    Abilities.toggle(sample,action,false);
                    ok &= !Abilities.active(sample,action);
                    if (!action.command()) Abilities.toggle(sample,action,false);
                    Abilities.bind(sample,action);
                    ItemStack saved=ItemStack.loadItemStackFromNBT(sample.writeToNBT(new NBTTagCompound()));
                    ok &= Abilities.bound(saved)==action && Abilities.active(saved,action);
                    Abilities.bind(saved,action);
                    ok &= Abilities.bound(saved)==null;
                    Abilities.tag(saved).setBoolean("JdtToolOff",true);
                    ok &= !Abilities.active(saved,action);
                    if (ok) {configured++;items.add(result.getItem());covered.add(action);}
                } else ok=false;
            }
            if(!ok){out.println("EQUIPMENT error "+e.getKey()+" result="+result);bad++;}
        }
        test(a==151&&other==33&&bad==0,"equipment "+a+" ability + "+other+" smithing & paxel, bad "+bad);
        test(configured==151 && items.size()==41 && covered.size()==43,
            "installed, toggled, bound and NBT-reloaded "+configured+" combinations of "+covered.size()+" upgrades on "+items.size()+" items");
    }
    void openMachine(WorldServer w,EntityPlayerMP p){
        int x=(int)Math.floor(p.posX)+2,y=Math.max(4,(int)p.posY),z=(int)Math.floor(p.posZ);
        MachineTile m=machine(w,CLICKER_2,x,y,z,1);
        m.owner=p.getUniqueID();
        m.settings.interval=20;
        m.setInventorySlotContents(0,new ItemStack(Content.feed,16,1));
        m.rf=75670;
        m.settings.filter[0]=new ItemStack(Content.goo[1]);
        m.sync();
        p.inventory.setInventorySlotContents(0,new ItemStack(Content.metal[1]));
        p.inventory.setInventorySlotContents(1,new ItemStack(Content.fuel[1]));
        p.inventory.setInventorySlotContents(2,new ItemStack(Content.goo[1]));
        p.inventory.setInventorySlotContents(3,new ItemStack(Content.find("blazegold_pickaxe")));
        for(int i=0;i<4;i++)p.inventory.setInventorySlotContents(9+i,new ItemStack(Content.feed,4,i));
        for (int i=0;i<4;i++) {
            p.inventory.setInventorySlotContents(18+i,new ItemStack(Content.ores[i]));
            p.inventory.setInventorySlotContents(22+i,new ItemStack(Content.fuelOres[i]));
        }
        int slot=27;
        for(String id:new String[]{"generatort1","generatorfluidt1","energytransmitter","experienceholder","itemcollector","creaturecatcher","portalgun","portalgun_v2","time_crystal_cluster"}) {
            if(Content.find(id)!=null)p.inventory.setInventorySlotContents(slot++,new ItemStack(Content.find(id)));
        }
        for(int i=0;i<4;i++) {
            ItemStack gun=full("portalgun_v2");
            ((Portals.Gun)gun.getItem()).fill(gun,new FluidStack(Fluids.TYPES.get("portal"),i*2600),true);
            p.inventory.setInventorySlotContents(5+i,gun);
        }
        gui=m;user=p;
    }
    static final class Ring extends Item implements baubles.api.IBauble,Chargeable {
        public int capacity(){return 600;}
        public baubles.api.BaubleType getBaubleType(ItemStack s){return baubles.api.BaubleType.RING;}
        public void onWornTick(ItemStack s,net.minecraft.entity.EntityLivingBase e){}
        public void onEquipped(ItemStack s,net.minecraft.entity.EntityLivingBase e){}
        public void onUnequipped(ItemStack s,net.minecraft.entity.EntityLivingBase e){}
        public boolean canEquip(ItemStack s,net.minecraft.entity.EntityLivingBase e){return true;}
        public boolean canUnequip(ItemStack s,net.minecraft.entity.EntityLivingBase e){return true;}
    }
    static Ring ring;
    @Mod.EventHandler public void pre(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
        if (!new File("jdt-qa-sandbox").isFile() || System.getProperty("jdt.qa")==null)return;
        ring=new Ring();ring.setUnlocalizedName("jdttest.ring").setTextureName("minecraft:gold_ingot");
        cpw.mods.fml.common.registry.GameRegistry.registerItem(ring,"test_ring");
    }
    static void accessories(EntityPlayerMP p){
        IInventory inv=baubles.api.BaublesApi.getBaubles(p);
        test(inv!=null && inv.getSizeInventory()>0,"Baubles runtime inventory");
        if(inv==null || ring==null)return;
        ItemStack testRing=new ItemStack(ring);
        for(int i=0;i<inv.getSizeInventory();i++)if(inv.getStackInSlot(i)==null && inv.isItemValidForSlot(i,testRing)){
            inv.setInventorySlotContents(i,testRing);
            try {
                int used=dev.jdtgtnh.integration.Accessories.charge(p,null,277);
                test(used==277 && ring.getEnergyStored(inv.getStackInSlot(i))==277,"Baubles transfer used "+used);
                used=dev.jdtgtnh.integration.Accessories.charge(p,null,900);
                test(used==323 && ring.getEnergyStored(inv.getStackInSlot(i))==600,"Baubles transfer cap "+used);
            }finally{inv.setInventorySlotContents(i,null);}
            return;
        }
        test(false,"Baubles test ring slot");
    }
    static void flying(EntityPlayerMP p) {
        boolean allow=p.capabilities.allowFlying,air=p.capabilities.isFlying,creative=p.capabilities.isCreativeMode;
        float step=p.stepHeight;
        ItemStack[] armor=p.inventory.armorInventory.clone();
        TickEvent.PlayerTickEvent e=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
        ArmorEffects effects=new ArmorEffects();
        try{
            p.capabilities.isCreativeMode=false;
            p.capabilities.isFlying=false;p.capabilities.allowFlying=false;
            ItemStack chest=full("eclipsealloy_chestplate");
            Chargeable battery=(Chargeable)chest.getItem();
            p.inventory.armorInventory[2]=chest;
            p.inventory.armorInventory[0]=full("ferricore_boots");
            effects.tick(e);
            test(p.capabilities.allowFlying && battery.getEnergyStored(chest)==500000 && p.stepHeight>=1,"flight grant and step height");
            p.capabilities.isFlying=true;
            effects.tick(e);
            test(battery.getEnergyStored(chest)==499900,"flight 100 RF per tick");
            p.inventory.armorInventory[2]=null;p.inventory.armorInventory[0]=null;effects.tick(e);
            test(!p.capabilities.allowFlying && !p.capabilities.isFlying && p.stepHeight==step,"flight and step restoration");
            p.capabilities.isFlying=true;p.capabilities.allowFlying=true;
            p.inventory.armorInventory[2]=chest;effects.tick(e);p.inventory.armorInventory[2]=null;effects.tick(e);
            test(p.capabilities.allowFlying && p.capabilities.isFlying && battery.getEnergyStored(chest)==499900,"independent flight grant retained");
        } finally {
            p.capabilities.isCreativeMode=creative;p.capabilities.allowFlying=allow;p.capabilities.isFlying=air;
            p.stepHeight=step;System.arraycopy(armor,0,p.inventory.armorInventory,0,4);
        }
    }
    static ItemStack crafted(WorldServer w,String recipe){
        IRecipe r=Crafting.REGISTERED.get(recipe);
        InventoryCrafting g=grid();
        Object[] in=r instanceof ShapedOreRecipe?((ShapedOreRecipe)r).getInput():((ShapelessOreRecipe)r).getInput().toArray();
        for(int i=0;i<in.length;i++)g.setInventorySlotContents(i,use(in[i]));
        return CraftingManager.getInstance().findMatchingRecipe(g,w);
    }
    static ItemStack steelPick() {
        for(Map.Entry<Integer,ToolMaterial> e:TConstructRegistry.toolMaterials.entrySet()){
            if(!"Steel".equalsIgnoreCase(e.getValue().materialName))continue;
            int metal=e.getKey();
            ItemStack head=new ItemStack(TinkerTools.pickaxeHead,1,metal);
            ItemStack handle=new ItemStack(TinkerTools.toolRod,1,metal);
            ItemStack bind=new ItemStack(TinkerTools.binding,1,metal);
            ItemStack result=ToolBuilder.instance.buildTool(head,handle,bind,"");
            if(result==null)result=ToolBuilder.instance.buildTool(head,bind,handle,"");
            if(result==null || result.getItem()!=TinkerTools.pickaxe)throw new IllegalStateException("Steel tool parts do not yield a pickaxe");
            return result;
        }
        throw new IllegalStateException("Steel not found in Tinkers Construct");
    }
    static boolean mine(EntityPlayerMP p,WorldServer w,int x,int y,int z) {
        Block b=w.getBlock(x,y,z);
        float speed=b.getPlayerRelativeBlockHardness(p,w,x,y,z);
        out.println("DIG "+b.getUnlocalizedName()+" using "+p.getHeldItem()+" speed="+speed);
        if(!(speed>0) || !b.canHarvestBlock(p,w.getBlockMetadata(x,y,z)))return false;
        p.theItemInWorldManager.onBlockClicked(x,y,z,1);
        if(w.isAirBlock(x,y,z))return true;
        int ticks=Math.min(1200,(int)Math.ceil(1d/speed)+1);
        for(int i=0;i<ticks;i++)p.theItemInWorldManager.updateBlockRemoving();
        p.theItemInWorldManager.blockRemoving(x,y,z);
        for(int i=0;i<5 && !w.isAirBlock(x,y,z);i++)p.theItemInWorldManager.updateBlockRemoving();
        if(!w.isAirBlock(x,y,z))p.theItemInWorldManager.cancelDestroyingBlock(x,y,z);
        return w.isAirBlock(x,y,z);
    }
    static final Materials[] PLATE={Materials.Steel,Materials.Aluminium,Materials.StainlessSteel,Materials.Titanium};
    static final ItemList[] LOGIC={ItemList.Circuit_BasicElectronic,ItemList.Circuit_Integrated_Good,ItemList.Circuit_Integrated_Advanced,ItemList.Circuit_Nanocomputer};
    static ItemStack consumeGrid(WorldServer w,EntityPlayerMP p,InventoryCrafting grid){
        ItemStack out=CraftingManager.getInstance().findMatchingRecipe(grid,w);
        if (out==null)return null;
        InventoryCraftResult result=new InventoryCraftResult();
        result.setInventorySlotContents(0,out);
        SlotCrafting craft=new SlotCrafting(p,grid,result,0,0,0);
        ItemStack taken=craft.decrStackSize(1);
        craft.onPickupFromSlot(p,taken);
        return taken;
    }
    static void chain(WorldServer w,EntityPlayerMP p) {
        int x=(int)Math.floor(p.posX)-2,y=(int)Math.floor(p.posY),z=(int)Math.floor(p.posZ)+2;
        int slot=p.inventory.currentItem;
        ItemStack before=p.getHeldItem();
        boolean allow=PortConfig.allowGooDeath;
        float chance=PortConfig.deathChance;
        try{
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            PortConfig.allowGooDeath=true;PortConfig.deathChance=1;
            test(!p.capabilities.isCreativeMode,"chain survival mode");
            ItemStack previous=new ItemStack(Blocks.dirt);
            for(int t=0;t<4;t++){
                String stage=Content.STAGES[t];
                String name="gooblock_tier"+(t+1);
                ShapedOreRecipe recipe=(ShapedOreRecipe)Crafting.REGISTERED.get(name);
                InventoryCrafting g=grid();
                Object[] in=recipe.getInput();
                for(int j=0;j<9;j++)g.setInventorySlotContents(j,use(in[j]));
                // Use an actual GT circuit instead of the generic ore-dictionary display stack.
                ItemStack circuit=LOGIC[t].get(1);
                g.setInventorySlotContents(1,circuit);
                g.setInventorySlotContents(4,previous);
                g.setInventorySlotContents(0,PLATE[t].getPlates(1));
                g.setInventorySlotContents(2,PLATE[(t+1)%4].getPlates(1));
                test(!recipe.matches(g,w),stage+" wrong plate rejected");
                g.setInventorySlotContents(2,PLATE[t].getPlates(1));
                if(t>=2){
                    g.setInventorySlotContents(1,ItemList.Circuit_Nanoprocessor.get(1));
                    test(recipe.matches(g,w)==(t==2),stage+" accepts nano processor only for HV");
                    g.setInventorySlotContents(1,ItemList.Circuit_Quantumprocessor.get(1));
                    test(recipe.matches(g,w)==(t==3),stage+" accepts quantum processor only for EV");
                    g.setInventorySlotContents(1,circuit);
                }
                test(recipe.matches(g,w),stage+" actual "+LOGIC[t]+" and "+PLATE[t]+" plates");
                if (!recipe.matches(g,w)) {
                    out.println(stage+" circuit candidates "+OreDictionary.getOres(Content.CIRCUITS[t]));
                    return;
                }
                ItemStack product=consumeGrid(w,p,g);
                test(matches(product,new ItemStack(Content.goo[t])) && g.getStackInSlot(4)==null && g.getStackInSlot(0)==null &&
                    g.getStackInSlot(1)==null && g.getStackInSlot(2)==null,stage+" SlotCrafting consumes previous goo, two plates and one circuit");
                previous=product;
                if (previous==null)return;
                w.setBlock(x,y-1,z,Blocks.dirt,0,3);w.setBlockToAir(x,y,z);
                p.inventory.setInventorySlotContents(slot,product);
                test(product.tryPlaceItemIntoWorld(p,w,x,y-1,z,1,.5F,1,.5F) && product.stackSize==0,stage+" chain item placement");
                GooTile t1=(GooTile)w.getTileEntity(x,y,z);
                if(t1==null)return;
                String foodKey=new String[]{"sugar","wart","pearl","soulsand"}[t];
                ShapelessOreRecipe foodRecipe=(ShapelessOreRecipe)Crafting.REGISTERED.get("feed_"+foodKey);
                g=grid();
                for(int j=1;j<5;j++)g.setInventorySlotContents(j,use(foodRecipe.getInput().get(j)));
                g.setInventorySlotContents(0,PLATE[(t+1)%4].getPlates(1));
                test(!foodRecipe.matches(g,w),stage+" feed rejects wrong plate");
                g.setInventorySlotContents(0,PLATE[t].getPlates(1));
                ItemStack rawFood=g.getStackInSlot(1).copy();
                ItemStack food=consumeGrid(w,p,g);
                test(matches(food,new ItemStack(Content.feed,4,t)) && g.getStackInSlot(0)==null && g.getStackInSlot(4)==null,stage+" one plate + four food makes four rations");
                for(ItemStack reject:new ItemStack[]{new ItemStack(Content.feed,1,(t+1)%4),rawFood,PLATE[t].getPlates(1)}) {
                    p.inventory.setInventorySlotContents(slot,reject);
                    boolean handled=p.theItemInWorldManager.activateBlockOrUseItem(p,w,reject,x,y,z,1,.5F,1,.5F);
                    test(handled && reject.stackSize==1 && !t1.process().alive(),stage+" no wrong activation "+reject);
                }
                p.inventory.setInventorySlotContents(slot,food);
                for(int j=0;j<2;j++)p.theItemInWorldManager.activateBlockOrUseItem(p,w,food,x,y,z,1,.5F,1,.5F);
                test(food.stackSize==3 && t1.process().alive(),stage+" two right clicks cost one ration");
                ItemStack input=new ItemStack[]{new ItemStack(Blocks.iron_block),new ItemStack(Blocks.gold_block),
                        new ItemStack(Blocks.diamond_block),Materials.Titanium.getBlocks(1)}[t];
                p.inventory.setInventorySlotContents(slot,input);
                w.setBlockToAir(x+1,y,z);w.setBlock(x+1,y-1,z,Blocks.dirt,0,3);
                test(input.tryPlaceItemIntoWorld(p,w,x+1,y-1,z,1,.5F,1,.5F),stage+" input placement");
                int duration=new int[]{2400,1200,960,480}[t];
                for(int j=0;j<=duration;j++)t1.updateEntity();
                test(!t1.process().alive() && w.getBlock(x+1,y,z)==Content.ores[t],stage+" resource conversion in "+duration+" ticks plus finish check");
                p.inventory.setInventorySlotContents(slot,t==0?steelPick():new ItemStack(Content.find("ferricore_pickaxe")));
                boolean mined=mine(p,w,x+1,y,z);
                int drops=0;
                AxisAlignedBB near=AxisAlignedBB.getBoundingBox(x-1,y-1,z-1,x+3,y+2,z+2);
                for(Object o:w.getEntitiesWithinAABB(EntityItem.class,near)) {
                    EntityItem item=(EntityItem)o;
                    if(!item.isDead && item.getEntityItem().getItem()==Content.raw[t]){
                        drops+=item.getEntityItem().stackSize;item.setDead();
                    }
                }
                test(mined && drops>=3 && drops<=4,stage+" actual cluster harvest "+drops);
                if(t!=2 && drops>0){
                    w.setBlock(x+1,y,z,Blocks.furnace,2,3);
                    net.minecraft.tileentity.TileEntityFurnace f=(net.minecraft.tileentity.TileEntityFurnace)w.getTileEntity(x+1,y,z);
                    f.setInventorySlotContents(0,new ItemStack(Content.raw[t],drops));f.setInventorySlotContents(1,new ItemStack(Items.coal));
                    for(int tick=0;tick<200*drops+10;tick++){
                        f=(net.minecraft.tileentity.TileEntityFurnace)w.getTileEntity(x+1,y,z);f.updateEntity();
                    }
                    test(matches(f.getStackInSlot(2),new ItemStack(Content.metal[t],drops)),stage+" furnace whole batch "+drops);
                    f.setInventorySlotContents(2,null);w.setBlockToAir(x+1,y,z);
                }
                p.inventory.setInventorySlotContents(slot,null);
                boolean removed=mine(p,w,x,y,z);
                int found=0;
                for(Object o:w.getEntitiesWithinAABB(EntityItem.class,near)) {
                    EntityItem item=(EntityItem)o;
                    if(!item.isDead && item.getEntityItem().getItem()==Item.getItemFromBlock(Content.goo[t])){
                        previous=item.getEntityItem().copy();found+=previous.stackSize;item.setDead();
                    }
                }
                test(removed && found==1 && previous.stackSize==1,stage+" reclaim exhausted goo for next tier");
                if(found!=1)return;
            }
        }finally{
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
            p.inventory.setInventorySlotContents(slot,before);
            PortConfig.allowGooDeath=allow;PortConfig.deathChance=chance;
        }
    }
    static void lvLoop(WorldServer w,EntityPlayerMP p){
        int x=(int)Math.floor(p.posX)+2,y=(int)Math.floor(p.posY),z=(int)Math.floor(p.posZ)+2;
        int slot=p.inventory.currentItem;
        ItemStack before=p.getHeldItem();
        boolean allow=PortConfig.allowGooDeath;
        float chance=PortConfig.deathChance;
        try{
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            test(!p.capabilities.isCreativeMode,"LV flow survival capability");
            PortConfig.allowGooDeath=true;PortConfig.deathChance=1;
            ItemStack goo=crafted(w,"gooblock_tier1");
            w.setBlock(x,y-1,z,Blocks.dirt,0,3);w.setBlockToAir(x,y,z);
            p.inventory.setInventorySlotContents(slot,goo);
            test(goo.tryPlaceItemIntoWorld(p,w,x,y-1,z,1,0.5F,1,0.5F) && goo.stackSize==0 && w.getBlock(x,y,z)==Content.goo[0],"LV real item placement");
            GooTile tile=(GooTile)w.getTileEntity(x,y,z);
            if(tile==null)return;
            ItemStack snacks=crafted(w,"feed_sugar");
            p.inventory.setInventorySlotContents(slot,snacks);
            test(p.theItemInWorldManager.activateBlockOrUseItem(p,w,snacks,x,y,z,1,0.5F,1,0.5F)
                && snacks.stackSize==3 && tile.process().alive(),"LV real right click leaves three feeds");
            ItemStack iron=new ItemStack(Blocks.iron_block,2);
            p.inventory.setInventorySlotContents(slot,iron);
            for(int i=0;i<2;i++){
                int bx=x+i*2-1;
                w.setBlock(bx,y-1,z,Blocks.dirt,0,3);w.setBlockToAir(bx,y,z);
                test(iron.tryPlaceItemIntoWorld(p,w,bx,y-1,z,1,0.5F,1,0.5F),"LV place iron "+i);
            }
            for(int i=0;i<=2400;i++)tile.updateEntity();
            test(!tile.process().alive() && w.getBlock(x-1,y,z)==Content.ores[0] && w.getBlock(x+1,y,z)==Content.ores[0],"LV two clusters after one feed");
            ItemStack pick=steelPick();
            p.inventory.setInventorySlotContents(slot,pick);
            out.println("LV pick level "+pick.getItem().getHarvestLevel(pick,"pickaxe")+" can harvest="+Content.ores[0].canHarvestBlock(p,0));
            boolean mined=mine(p,w,x-1,y,z) && mine(p,w,x+1,y,z);
            int drops=0;
            for(Object o:w.getEntitiesWithinAABB(EntityItem.class,AxisAlignedBB.getBoundingBox(x-2,y-1,z-1,x+3,y+2,z+2))){
                EntityItem e=(EntityItem)o;
                if(!e.isDead && e.getEntityItem().getItem()==Content.raw[0]){drops+=e.getEntityItem().stackSize;e.setDead();}
            }
            test(mined && drops>=6 && drops<=8,"LV actual cluster harvest "+drops);
            if(drops<4)return;
            int fx=x,fz=z+1;
            w.setBlock(fx,y,fz,Blocks.furnace,2,3);
            net.minecraft.tileentity.TileEntityFurnace furnace=(net.minecraft.tileentity.TileEntityFurnace)w.getTileEntity(fx,y,fz);
            furnace.setInventorySlotContents(0,new ItemStack(Content.raw[0],drops));
            furnace.setInventorySlotContents(1,new ItemStack(Items.coal));
            for(int i=0;i<812;i++){
                furnace=(net.minecraft.tileentity.TileEntityFurnace)w.getTileEntity(fx,y,fz);
                furnace.updateEntity();
            }
            test(matches(furnace.getStackInSlot(2),new ItemStack(Content.metal[0],4)),"LV furnace four ferricore");
            InventoryCrafting g=grid();
            Object[] input=((ShapedOreRecipe)Crafting.REGISTERED.get("clickert1")).getInput();
            for(int i=0;i<input.length;i++){
                ItemStack v=use(input[i]);
                if(v.getItem()==Content.metal[0]) v=furnace.decrStackSize(2,1);
                g.setInventorySlotContents(i,v);
            }
            ItemStack click=CraftingManager.getInstance().findMatchingRecipe(g,w);
            test(matches(click,new ItemStack(CLICKER.block)) && furnace.getStackInSlot(2)==null,"LV craft simple clicker from furnace");
            if(click==null)return;
            p.inventory.setInventorySlotContents(slot,click);
            test(click.tryPlaceItemIntoWorld(p,w,x-1,y-1,z,1,0.5F,1,0.5F),"LV place clicker");
            MachineTile machine=MachineBlock.at(w,x-1,y,z);
            if(machine==null)return;
            CLICKER.block.rotateBlock(w,x-1,y,z,ForgeDirection.EAST);
            machine.setInventorySlotContents(0,snacks);
            machine.updateEntity();
            test(machine.front()==ForgeDirection.EAST && tile.process().alive() && snacks.stackSize==2,"LV automatic refeed");
            w.setBlockToAir(fx,y,fz);w.setBlockToAir(x-1,y,z);w.setBlockToAir(x,y,z);
        }finally{
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(1));
            PortConfig.deathChance=chance;PortConfig.allowGooDeath=allow;
            p.inventory.setInventorySlotContents(slot,before);
        }
    }
    static void autoFill(WorldServer w,EntityPlayerMP p) {
        ItemStack[] old=p.inventory.mainInventory.clone();
        try{
            Arrays.fill(p.inventory.mainInventory,null);
            ItemStack can=new ItemStack(Content.find("fluid_canister")),wand=new ItemStack(Content.find("time_wand"));
            ItemStack other=new ItemStack(Content.find("fluid_canister")),gun=new ItemStack(Content.find("portalgun_v2"));
            Vessel.Can supply=(Vessel.Can)can.getItem(); Vessel target=(Vessel)wand.getItem();
            supply.fill(can,new FluidStack(Fluids.TYPES.get("time"),167),true);
            p.inventory.setInventorySlotContents(0,can);p.inventory.setInventorySlotContents(1,wand);
            p.inventory.setInventorySlotContents(2,other);p.inventory.setInventorySlotContents(3,gun);
            supply.onUpdate(can,w,p,0,true);
            test(supply.amount(can)==167 && target.amount(wand)==0,"fluid refill off");
            Abilities.tag(can).setInteger("JdtFillMode",1);
            supply.onUpdate(can,w,p,0,true);
            test(supply.amount(can)==67 && target.amount(p.inventory.mainInventory[1])==100,"fluid refill 100");
            Abilities.tag(can).setInteger("JdtFillMode",2);
            supply.onUpdate(can,w,p,0,true);
            test(supply.amount(can)==0 && target.amount(p.inventory.mainInventory[1])==167 &&
                supply.amount(p.inventory.mainInventory[2])==0 && ((Vessel)gun.getItem()).amount(p.inventory.mainInventory[3])==0,
                "fluid refill 67 remainder and no cross-canister");
        }finally{System.arraycopy(old,0,p.inventory.mainInventory,0,old.length);}
    }
    static void dimensions(WorldServer w,EntityPlayerMP p,int x,int y,int z){
        WorldServer hell=net.minecraft.server.MinecraftServer.getServer().worldServerForDimension(-1);
        WorldServer end=net.minecraft.server.MinecraftServer.getServer().worldServerForDimension(1);
        if (hell==null || end==null || hell.provider.dimensionId!=-1 || end.provider.dimensionId!=1) {
            test(false,"test dimensions absent");return;
        }
        int hx=24,hz=24;
        out.println("Nether before load exists "+hell.blockExists(hx,y,hz)+" "+hell.theChunkProviderServer+" generator "+hell.getChunkProvider().getClass());
        net.minecraft.world.chunk.Chunk nc=hell.theChunkProviderServer.loadChunk(hx>>4,hz>>4);
        net.minecraft.world.chunk.Chunk ec=end.theChunkProviderServer.loadChunk(hx>>4,hz>>4);
        test(Fluids.end(end,hx,hz)&&!Fluids.end(hell,hx,hz)&&!Fluids.end(w,x,z),"real End biome "+end.getBiomeGenForCoords(hx,hz).getClass().getName());
        out.println("Nether after explicit load "+nc+" "+nc.getClass()+" loaded "+nc.isChunkLoaded+" end "+ec+" exists "+hell.blockExists(hx,y,hz));
        out.println("Nether block "+hell.getBlock(hx,y,hz)+" changed "+hell.setBlock(hx,y,hz,Blocks.stone,0,3)+" => "+hell.getBlock(hx,y,hz));
        hell.setBlockToAir(hx,y+1,hz);
        end.setBlockToAir(hx,y+1,hz);
        Block seed=Content.blocks.get("time_crystal_budding_block");
        MachineTile a=machine(w,SWAPPER,x,y,z,1);
        MachineTile b=machine(hell,SWAPPER,hx,y,hz,1);
        MachineTile c=machine(end,SWAPPER,hx,y,hz,1);
        out.println("Swap test at y "+y+" A "+a+" B "+b+" C "+c+" heights "+hell.getHeight()+" "+end.getHeight());
        if(a==null || b==null || c==null) {
            out.println("Swap blocks "+w.getBlock(x,y,z)+" "+hell.getBlock(hx,y,hz)+" "+end.getBlock(hx,y,hz));
            test(false,"cross-dimension test placement");return;
        }
        a.owner=b.owner=c.owner=p.getUniqueID();
        SupplyProbe.convert(w,x,y+1,z,GooRule.AMETHYST);
        seed.updateTick(w,x,y+1,z,w.rand);
        hell.setBlock(hx,y+1,hz,Blocks.stone,0,3);
        end.setBlock(hx,y+1,hz,Blocks.cobblestone,0,3);
        test(a.link(b) && MachineActions.run(a) && w.getBlock(x,y+1,z)==Blocks.stone &&
            hell.getBlock(hx,y+1,hz)==seed && hell.getBlockMetadata(hx,y+1,hz)==1,"real overworld to nether crystal swap");
        if(hell.getBlock(hx,y+1,hz)==seed)seed.updateTick(hell,hx,y+1,hz,hell.rand);
        test(hell.getBlockMetadata(hx,y+1,hz)==2,"Nether crystal stage 2");
        MachineTile b2=machine(hell,SWAPPER,hx-1,y+1,hz,5);
        b2.owner=p.getUniqueID();
        test(b2.link(c)&& MachineActions.run(c) && hell.getBlock(hx,y+1,hz)==Blocks.cobblestone &&
            end.getBlock(hx,y+1,hz)==seed && end.getBlockMetadata(hx,y+1,hz)==2,"real nether to end crystal swap");
        if(end.getBlock(hx,y+1,hz)==seed)seed.updateTick(end,hx,y+1,hz,end.rand);
        test(end.getBlockMetadata(hx,y+1,hz)==3,"End crystal stage 3");
        SupplyProbe.finish(w,end,p,hx,y+1,hz,x,y+16,z);
        MachineTile missing=machine(w,SWAPPER,x+2,y,z,1);
        missing.partner=new int[]{1,300000,y,300000};
        test(!MachineActions.run(missing) && !end.blockExists(300000,y,300000),"unloaded partner does not force chunks");
        a.unlink();b2.unlink();
    }
    static int wheat(IInventory inv) {
        int n=0;
        for(int i=0;i<inv.getSizeInventory();i++)if(inv.getStackInSlot(i)!=null && inv.getStackInSlot(i).getItem()==Items.wheat)n+=inv.getStackInSlot(i).stackSize;
        return n;
    }
    static void farming(WorldServer w,EntityPlayerMP p,int x,int y,int z) {
        w.setBlock(x,y,z+1,Blocks.water,0,2);
        for(int i=0;i<4;i++) {
            SoilBlock soil=Gear.SOIL[i];
            w.setBlock(x,y,z,soil,0,3);
            ItemStack seeds=new ItemStack(Items.wheat_seeds,2);
            test(Items.wheat_seeds.onItemUse(seeds,p,w,x,y,z,1,0.5F,1,0.5F) && seeds.stackSize==1 &&
                w.getBlock(x,y+1,z)==Blocks.wheat && Blocks.wheat.canBlockStay(w,x,y+1,z),"manual wheat planting "+i);
            w.setBlockMetadataWithNotify(x,y+1,z,7,3);
            test(soil.canSustainPlant(w,x,y,z,ForgeDirection.UP,(net.minecraftforge.common.IPlantable)Blocks.wheat),"supports wheat "+i);
            int before=countWorld(w,x,y+1,z,Items.wheat);
            TileEntity plot=w.getTileEntity(x,y,z);
            test(!(plot instanceof IInventory),"soil has no inventory "+i);
            if(i==0)soil.updateTick(w,x,y,z,w.rand);
            else for(int k=0;k<16 && w.getBlockMetadata(x,y+1,z)==7;k++)plot.updateEntity();
            test(w.getBlock(x,y+1,z)==Blocks.wheat && w.getBlockMetadata(x,y+1,z)==(i==0?7:0),"soil maturity check without waiting for random tick "+i);
            if(plot!=null) for (int k=0;k<8;k++) plot.updateEntity();
            test(countWorld(w,x,y+1,z,Items.wheat)-before==(i==0?0:1) && (i==0 || harvestCentered(w,x,y+1,z)),
                "soil direct drop without duplicate or sideways kick "+i);
            soil.updateTick(w,x,y,z,w.rand);
            test(w.getBlockMetadata(x,y,z)==7,"soil hydrated "+i);
            w.setBlockToAir(x,y+1,z);w.setBlockToAir(x,y,z);
        }
        w.setBlockToAir(x,y,z+1);
        Block bud=Content.blocks.get("time_crystal_budding_block");
        w.setBlock(x,y,z,bud,0,3);
        bud.updateTick(w,x,y,z,w.rand);bud.updateTick(w,x,y,z,w.rand);
        test(w.getBlockMetadata(x,y,z)==1,"overworld only first step");
        w.setBlockMetadataWithNotify(x,y,z,3,3);
        Random alwaysUp=new Random(17) {
            public int nextInt(int bound){return bound==6?1:0;}
            public float nextFloat(){return 0.8F;}
        };
        for (int a=0;a<4;a++){
            bud.updateTick(w,x,y,z,alwaysUp);
            test(w.getBlock(x,y+1,z)==Crystals.BUDS[a] && w.getBlockMetadata(x,y+1,z)==1,"crystal growth "+a);
        }
        test(Crystals.BUDS[3].getDrops(w,x,y+1,z,1,0).get(0).getItem()==Content.find("time_crystal"),"mature crystal");
        w.setBlockToAir(x,y+1,z);
        bud.updateTick(w,x,y,z,alwaysUp);
        test(w.getBlock(x,y+1,z)==Crystals.BUDS[0],"crystal regrowth");
        w.setBlockToAir(x,y,z);
    }
    void run(WorldServer w,EntityPlayerMP p){
        int x=(int)p.posX+4, y=145,z=(int)p.posZ;
        out.println("World at "+x+" "+z+" player "+p.getClass().getName());
        CraftingManager cm=CraftingManager.getInstance();
        for(Map.Entry<String,IRecipe> entry:Crafting.REGISTERED.entrySet()) {
            String id=entry.getKey();IRecipe r=entry.getValue();
            if(!(id.startsWith("gooblock_tier")||id.startsWith("feed_")||id.equals("clickert1")))continue;
            InventoryCrafting inv=grid();
            Object[] inputs=r instanceof ShapedOreRecipe?((ShapedOreRecipe)r).getInput():((ShapelessOreRecipe)r).getInput().toArray();
            for(int j=0;j<inputs.length;j++)inv.setInventorySlotContents(j,use(inputs[j]));
            ItemStack actual=cm.findMatchingRecipe(inv,w);
            test(matches(actual,r.getRecipeOutput()),"manager "+id+" "+actual);
            if(id.startsWith("gooblock")){
                int i=id.charAt(id.length()-1)-'1';
                for (int tier=0;tier<4;tier++)if(tier!=i){
                    inv.setInventorySlotContents(1,use(OreDictionary.getOres(Content.CIRCUITS[tier])));
                    test(!matches(cm.findMatchingRecipe(inv,w),r.getRecipeOutput()),id+" rejects circuit "+tier);
                }
                inv.setInventorySlotContents(1,use(inputs[1]));inv.setInventorySlotContents(0,null);
                test(!matches(cm.findMatchingRecipe(inv,w),r.getRecipeOutput()),id+" missing plate");
            }
        }
        try{verifyRecipes(w);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
        int dragon=0;for(Object o:cm.getRecipeList()){
            IRecipe r=(IRecipe)o;ItemStack s=r.getRecipeOutput();
            if(s!=null&&"etfuturum:dragon_breath".equals(Item.itemRegistry.getNameForObject(s.getItem())))dragon++;
        }
        out.println("Dragon breath recipes "+dragon);
        try{accessories(p);flying(p);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
        try{lvLoop(w,p);autoFill(w,p);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
        try{actions(w,p,x,192,z);}catch(Throwable ex){ex.printStackTrace(out);failed++;}finally{guard=false;}
        try{P2Probe.run(w,p);}catch(Throwable t) {t.printStackTrace(out);failed++;}
        try{P1Probe.run(w,p);}catch(Throwable t) {t.printStackTrace(out);failed++;}
        try{chain(w,p);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
        try{dimensions(w,p,x,90,z);}catch(Throwable ex){ex.printStackTrace(out);failed++;}
        farming(w,p,x,y+30,z);
        try{benchmark(w,x,z);}catch(Throwable t){t.printStackTrace(out);failed++;}
        for(int i=0;i<4;i++){
            if (i!=2) {
                ItemStack result=ganymedes01.etfuturum.recipes.BlastFurnaceRecipes.smelting().getSmeltingResult(new ItemStack(Content.raw[i]));
                test(matches(result,new ItemStack(Content.metal[i])),"blast "+i);
            }
            net.minecraft.tileentity.TileEntityFurnace furnace=new net.minecraft.tileentity.TileEntityFurnace();
            furnace.furnaceBurnTime=net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(Content.fuel[i]));
            test(furnace.furnaceBurnTime==Content.BURN[i],"vanilla furnace burn time "+i+" "+furnace.furnaceBurnTime);
            NBTTagCompound fsave=new NBTTagCompound();
            furnace.writeToNBT(fsave);
            furnace.readFromNBT(fsave);
            test(furnace.furnaceBurnTime==Content.BURN[i],"vanilla furnace NBT "+i+" restored "+furnace.furnaceBurnTime);
        }
        float prevChance=PortConfig.deathChance;boolean allow=PortConfig.allowGooDeath;
        PortConfig.deathChance=1;PortConfig.allowGooDeath=true;
        for(Transformations.Entry tr:Transformations.ALL){
            int t=tr.rule.tier;
            w.setBlockToAir(x,y,z);w.setBlock(x,y,z,Content.goo[t-1],0,2);
            GooTile goo=(GooTile)w.getTileEntity(x,y,z);
            w.setBlock(x+1,y,z,tr.from,tr.meta,2);
            ItemStack food=new ItemStack(Content.feed,2,t-1);
            ItemStack bad=new ItemStack(Content.feed,1,t%4);
            test(!goo.feed(bad,false)&&bad.stackSize==1&&!goo.feed(new ItemStack(Items.sugar),false)&&goo.feed(food,false)&&!goo.feed(food,false)&&food.stackSize==1,"feed "+tr.rule);
            int duration=tr.rule.duration/GooProcess.speed(t);
            for(int a=0;a<duration;a++){
                goo.updateEntity();
                if(a==duration/2){
                    NBTTagCompound saved=new NBTTagCompound();goo.writeToNBT(saved);goo.readFromNBT(saved);
                }
            }
            test(w.getBlock(x+1,y,z)==tr.from,"timing "+tr.rule);
            goo.updateEntity();
            test(w.getBlock(x+1,y,z)==tr.to&&!goo.process().alive(),"convert "+tr.rule+" -> "+w.getBlock(x+1,y,z).getUnlocalizedName());
            w.setBlockToAir(x+1,y,z);
        }
        for(int i=0;i<4;i++){
            ItemStack s=Content.ores[i].getDrops(w,x,y,z,0,9).get(0);
            test(s.getItem()==Content.raw[i]&&s.stackSize>=3&&s.stackSize<=4,"drop "+i);
            if(i!=2)test(matches(FurnaceRecipes.instance().getSmeltingResult(s),new ItemStack(Content.metal[i])),"smelt "+i);
        }
        w.setBlockToAir(x,y,z);w.setBlock(x,y,z,Content.goo[0],0,2);
        GooTile tile=(GooTile)w.getTileEntity(x,y,z);
        for(ForgeDirection d:ForgeDirection.VALID_DIRECTIONS) w.setBlock(x+d.offsetX,y+d.offsetY,z+d.offsetZ,Blocks.iron_block,0,2);
        tile.feed(new ItemStack(Content.feed),false);
        for(int step=0;step<=2400;step++) tile.updateEntity();
        int count=0;
        for(ForgeDirection d:ForgeDirection.VALID_DIRECTIONS) if(w.getBlock(x+d.offsetX,y+d.offsetY,z+d.offsetZ)==Content.ores[0])count++;
        crafting(w);
        equipment(w);
        machines(w,p,x,y+6,z);
        items(w,p,x,y+14,z);
        PortConfig.deathChance=prevChance;PortConfig.allowGooDeath=allow;
        abilities(w,p);
        openMachine(w,p);
        extras(w,p);
        test(count==6&&!tile.process().alive(),"six faces at 100% exhaustion "+count);
    }
}
