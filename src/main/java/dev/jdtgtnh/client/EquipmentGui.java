package dev.jdtgtnh.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.EquipmentContainer;
import dev.jdtgtnh.gear.Gear;
import dev.jdtgtnh.item.Portable;
import dev.jdtgtnh.item.Portals;
import dev.jdtgtnh.world.Travel;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/** settings.png and the two rows of 16x16 ability buttons match JDT's ToolSettingScreen. */
public final class EquipmentGui extends GuiContainer {
    private final EquipmentContainer menu;
    private int page,selected;
    private boolean wheel;
    public EquipmentGui(EquipmentContainer c) {
        super(c);
        this.menu=c;
        xSize=c.portals?224:176;
        ySize=c.portals?197:166;
    }
    private static String tr(String key,Object... args) {
        return StatCollector.translateToLocalFormatted("jdt.gear."+key,args);
    }
    public static String key(Ability a) { return a.name().toLowerCase(Locale.ROOT); }
    public static String name(Ability a) {
        String id="justdirethings.ability."+key(a);
        return StatCollector.canTranslate(id)?StatCollector.translateToLocal(id):key(a);
    }
    @SuppressWarnings("unchecked")
    private JdtButton add(int id,int x,int y,int width,int height,String label) {
        JdtButton b=new JdtButton(id,guiLeft+x,guiTop+y,width,height,label);
        buttonList.add(b);
        return b;
    }
    private void controls() {
        buttonList.removeIf(o -> o instanceof JdtButton);
        ItemStack s=menu.current();
        if (s==null) return;
        if (menu.portals) {
            add(80,146,6,70,16,tr("close"));
            if (!((Portals.Gun)s.getItem()).advanced) return;
            add(122,117,6,25,16,wheel?"≡":"◎").tooltip=tr("wheel");
            if (wheel) {
                for (int i=0;i<12;i++) {
                    double angle=i*Math.PI/6;
                    JdtButton choice=add(i,99+(int)Math.round(84*Math.sin(angle)),101-(int)Math.round(69*Math.cos(angle)),26,17,""+(i+1));
                    choice.enabled=Travel.valid(Portals.favorite(s,i));
                    choice.tooltip=Travel.display(Portals.favorite(s,i));
                    choice.highlighted=i==Portals.selected(s);
                }
                return;
            }
            for (int row=0;row<6;row++) {
                int i=page*6+row;
                String where=Travel.display(Portals.favorite(s,i));
                int y=28+row*23;
                add(i,7,y,143,20,(i+1)+"  "+where).highlighted=Portals.selected(s)==i;
                add(i+20,152,y,39,20,tr("save"));
                add(i+40,193,y+2,16,16,"").icon("remove",tr("delete"),true);
            }
            add(81,7,173,123,17,tr(Portable.flag(s,"JdtStay")?"stay":"short"));
            add(120,139,173,77,17,tr("page",page+1,2));
            return;
        }
        add(99,153,5,16,16,"").icon(Gear.enabled(s)?"active":"inactive",tr(Gear.enabled(s)?"enabled":"disabled"),true);
        add(100,116,66,16,16,"").icon("inv-normal",tr("held"),true);
        List<Ability> abilities=Abilities.choices(s);
        if (abilities.isEmpty()) return;
        selected=Math.min(selected,abilities.size()-1);
        for (int i=0;i<abilities.size();i++) {
            Ability a=abilities.get(i);
            String sprite=a==Ability.HAMMER?"hammer"+(1+2*Math.max(1,Abilities.level(s,a))):key(a);
            JdtButton b=add(i,5+(i/2)*18,25+(i%2)*18,16,16,"");
            b.icon(sprite,name(a),Abilities.active(s,a)).reverse(32+i);
            b.highlighted=Abilities.bound(s)==a;
        }
        Ability a=abilities.get(selected);
        if (Abilities.maxLevel(s,a)>1) {
            add(64+selected,101,26,14,14,"-");
            add(16+selected,139,26,14,14,"+");
        }
        boolean wide=menu.tanks!=null && menu.tanks.getSizeInventory()>2;
        boolean bound=Abilities.bound(s)==a;
        JdtButton binding=add(32+selected,wide?63:100,44,32,14,tr(bound?"unbind":"bind"));
        binding.highlighted=bound;
        binding.tooltip=tr(bound?"bound_key":"binding",activationKey(s));
        JdtButton action=add(48+selected,wide?97:134,44,35,14,tr(a.command()?"use":"flip"));
        if (a.command()) action.tooltip=usage(s,a);
        int code=Abilities.shortcut(s,a);
        String label=listening?"...":warning>0?"!":code==0?"Key":net.minecraft.client.settings.GameSettings.getKeyDisplayString(code);
        add(121,94,5,36,15,fontRendererObj.trimStringToWidth(label,32)).tooltip=tr(warning>0?"conflict":"capture");
        if (Abilities.hasOption(a)) {
            boolean home=a==Ability.HOMING;
            add(80+selected,133,5,18,16,home?"T"+Abilities.targets(s):Abilities.visual(s,a)?"+":"-").tooltip=
                tr(home?"targets"+Abilities.targets(s):a==Ability.DROPTELEPORT || a==Ability.VOIDSHIFT?"render":"particles");
        }
    }
    private boolean listening;
    private int warning;
    private void capture(int code) {
        listening=false;
        if (GearKeys.reserved(code)) {warning=50;return;}
        warning=0;
        dev.jdtgtnh.gear.Controls.NET.sendToServer(dev.jdtgtnh.gear.Controls.binding(menu.windowId,selected,code));
    }
    @Override protected void keyTyped(char ch,int code) {
        if (!listening) {super.keyTyped(ch,code);return;}
        if (code==1) listening=false;
        else if (code>0 && code<256) capture(code==14 || code==211?0:code);
    }
    private static String activationKey(ItemStack stack) {
        return net.minecraft.client.settings.GameSettings.getKeyDisplayString(
            (stack.getItem() instanceof Gear.Armor?GearKeys.ARMOR:GearKeys.USE).getKeyCode());
    }
    private String usage(ItemStack s,Ability a) {
        if (s.getItem() instanceof Gear.Armor && menu.index<36) return tr("equip_first");
        if (!Abilities.active(s,a)) return tr("switch_on");
        int left=Abilities.remaining(s,a,menu.wearer.worldObj.getTotalWorldTime());
        if (left>0) return tr("wait",(left+19)/20);
        if (!Abilities.use(s,menu.wearer,a,true)) return tr("low");
        return tr("activate",name(a));
    }
    @Override public void initGui() {super.initGui();controls();}
    @Override public void updateScreen() {super.updateScreen();if (warning>0) warning--;controls();}
    @Override protected void mouseClicked(int x,int y,int button) {
        if (listening) {
            if (button>=2 && button<=31) capture(button-100); else listening=false;
            return;
        }
        if (!menu.portals) {
            for (Object o:buttonList) {
                if (!(o instanceof JdtButton)) continue;
                JdtButton b=(JdtButton)o;
                if (!b.over(x,y) || b.id>=16 || button>1) continue;
                selected=b.id;
                if (button==1) {b.playPressSound(mc.getSoundHandler());send(b.right);controls();return;}
                List<Ability> available=Abilities.choices(menu.current());
                if (selected>=available.size()) return;
                Ability a=available.get(selected);
                // Selecting an active ability used to disable it immediately before Use.
                if (a.command() && !isShiftKeyDown() || !a.command() && isShiftKeyDown()) {
                    if (a.command() && Gear.enabled(menu.current()) && !Abilities.active(menu.current(),a)) send(b.id);
                    b.playPressSound(mc.getSoundHandler());
                    controls();
                    return;
                }
                break;
            }
            if (x>=guiLeft+44 && x<guiLeft+116 && y>=guiTop+66 && y<guiTop+82) {
                send(101+(x-guiLeft-44)/18);
                return;
            }
        }
        super.mouseClicked(x,y,button);
    }
    private void send(int id) {mc.playerController.sendEnchantPacket(menu.windowId,id);}
    @Override protected void actionPerformed(GuiButton b) {
        if (!(b instanceof JdtButton)) return;
        if (b.id==122) {wheel=!wheel;controls();return;}
        if (wheel && b.id<12) {send(b.id);mc.thePlayer.closeScreen();return;}
        if (b.id==121) {listening=true;return;}
        if (b.id==120) {page=1-page;controls();return;}
        send(b.id);
    }
    @Override protected void drawGuiContainerBackgroundLayer(float partial,int mx,int my) {
        GL11.glColor4f(1,1,1,1);
        if (menu.portals) JdtTextures.panel(guiLeft,guiTop,xSize,ySize);
        else {
            JdtTextures.bind("settings");
            drawTexturedModalRect(guiLeft,guiTop,0,0,xSize,ySize);
            if (menu.tanks!=null)for (int i=0;i<menu.tanks.getSizeInventory();i++)
                JdtTextures.slot(guiLeft+134+(i%2)*18,guiTop+66-(i/2)*18,0);
        }
    }
    @Override protected void drawGuiContainerForegroundLayer(int mx,int my) {
        ItemStack s=menu.current();
        if (s==null) return;
        if (!menu.portals) {
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(fontRendererObj,mc.getTextureManager(),s,5,5);
            RenderHelper.disableStandardItemLighting();
        }
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(s.getDisplayName(),menu.portals?88:66),25,10,0x404040);
        if (menu.portals) {
            if (wheel) {
                String text=tr("wheel");
                fontRendererObj.drawString(text,112-fontRendererObj.getStringWidth(text)/2,106,0x404040);
            }
            if (!((Portals.Gun)s.getItem()).advanced) fontRendererObj.drawSplitString(tr("portals"),10,40,202,0x404040);
            return;
        }
        List<Ability> abilities=Abilities.choices(s);
        if (abilities.isEmpty()) fontRendererObj.drawSplitString(tr("empty"),8,30,menu.tanks==null?158:120,0x404040);
        else if (selected<abilities.size()) {
            Ability a=abilities.get(selected);
            int left=Abilities.remaining(s,a,menu.wearer.worldObj.getTotalWorldTime());
            int level=Abilities.level(s,a);
            String text=Abilities.maxLevel(s,a)>1 ? ""+(a==Ability.HAMMER && level>0?2*level+1:level)
                :left>0?((left+19)/20)+"s":fontRendererObj.trimStringToWidth(name(a),69);
            fontRendererObj.drawString(text,127-fontRendererObj.getStringWidth(text)/2,29,0x404040);
        }
    }
    @Override public void drawScreen(int mx,int my,float partial) {
        super.drawScreen(mx,my,partial);
        ItemStack s=menu.current();
        if (s==null) return;
        for (Object obj:buttonList) {
            if (!(obj instanceof JdtButton)) continue;
            JdtButton b=(JdtButton)obj;
            if (!b.over(mx,my)||b.tooltip==null)continue;
            List<String> lines=new ArrayList<>();
            lines.add("§b"+b.tooltip);
            if (!menu.portals && b.id<16 && b.id<Abilities.choices(s).size()) {
                Ability a=Abilities.choices(s).get(b.id);
                String desc="justdirethings."+key(a)+".detailtext";
                if (StatCollector.canTranslate(desc))lines.add(StatCollector.translateToLocal(desc));
                if (a==Ability.MINDFOG) lines.add("§e"+tr("fog_range",Gear.tier(s.getItem())+1));
                if (a==Ability.NOAI) lines.add("§e"+tr("noai_hint"));
                String cost=Abilities.capacity(s)>0?a.energyCost(true)+" RF":tr("wear",a.durability);
                if (a==Ability.NOAI || a==Ability.DEBUFFREMOVER || a==Ability.EARTHQUAKE) cost=tr("each",cost);
                if (a==Ability.MINDFOG) cost=tr("reserve",cost);
                lines.add((Abilities.active(s,a)?"§a"+tr("enabled"):"§c"+tr("disabled"))+"  §7"+cost);
                if (a.command()) lines.add("§b"+usage(s,a));
                lines.add("§7"+tr(a.command()?"active_footer":"footer"));
                if (Abilities.bound(s)==a) lines.add("§a"+tr("bound_key",activationKey(s)));
            }
            drawHoveringText(lines,mx,my);
            break;
        }
    }
}
