package dev.jdtgtnh.client;

import java.util.Collections;
import java.util.Locale;
import dev.jdtgtnh.machine.MachineContainer;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.machine.Settings;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.inventory.Slot;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import org.lwjgl.opengl.GL11;
import static dev.jdtgtnh.machine.MachineKind.*;

/** Layout from BaseMachineScreen. Coordinates below are relative to the original 176 px inventory. */
public final class MachineGui extends GuiContainer {
    private static final String[] RS={"redstoneignore","redstonehigh","redstonelow","redstonepulse"};
    private static final String[] CLICK={"filter-block","filter-air","entity-all","entity-all","passivemob","click-left"};
    private static final String[] DETECT={"filter-block","filter-air","filter-item","player","entity-all","passivemob","pullfluids","passivemob","entity-all"};
    private final MachineContainer menu;
    private final MachineTile tile;
    private final MachineKind kind;
    private final int[] status;
    private final int margin, powerX, fluidX;
    public MachineGui(MachineContainer m) {
        super(m);
        menu=m; tile=m.tile; kind=tile.kind; status=m.status;
        margin=m.margin;
        xSize=176+2*margin;
        ySize=m.top+168;
        powerX=5;
        fluidX=kind.capacity>0?24:5;
    }
    private String tr(String key,Object... values) {return StatCollector.translateToLocalFormatted("jdt.machine."+key,values);}
    @SuppressWarnings("unchecked")
    private JdtButton button(int id,int x,int y,int w,int h,String text) {
        JdtButton b=new JdtButton(id,guiLeft+margin+x,guiTop+20+y,w,h,text);
        buttonList.add(b);
        return b;
    }
    private JdtButton icon(int id,int x,int y,String file,String tip,boolean on) {
        return button(id,x,y,16,16,"").icon(file,tip,on);
    }
    private void widgets() {
        buttonList.removeIf(o -> o instanceof JdtButton);
        Settings s=tile.settings;
        String mode=kind.modes()>1?tr("mode."+kind.group()+"."+s.mode):"";
        if (kind==HOLDER) {
            button(47,8,2,50,15,tr("remember")).tooltip=tr("rememberTip");
            button(38,62,2,50,15,tr("manual")+ (status[11]>0?"+":"-")).tooltip=tr("manualTip");
            button(39,116,2,50,15,tr("pipes")+(status[12]>0?"+":"-")).tooltip=tr("pipeTip");
            icon(5,9,21,"inv-normal",mode,s.mode==0);
            button(66,117,21,24,16,s.displayPlayer?"#"+(s.displaySlot+1):"–").tooltip=tr("mannequin");
            icon(23,144,21,"swapitems",tr("swap"),true);
            return;
        }
        if (kind==ACCESSOR) {
            button(5,8,1,78,15,mode).tooltip=tr("resetFaces");
            button(46,90,1,78,15,tr(status[11]>0?"local":"global"));
            for (int i=0;i<6;i++) {
                String side=StatCollector.translateToLocal("jdt.waila.side."+i);
                String name=side+" "+tr("mode.20."+status[15+i]);
                button(40+i,8+i%2*82,19+i/2*16,78,15,fontRendererObj.trimStringToWidth(name,74)).tooltip=name;
            }
            return;
        }
        boolean advanced=kind.area();
        if (kind.filter()) button(60,154,-17,20,14,s.damage?"D+":"D-").tooltip=tr("damage");
        if (kind.sensor()) {
            button(48,2,-17,21,14,new String[]{">=",">","<","="}[s.compare]).tooltip=tr("compare");
            button(49,25,-17,19,14,s.strong?"S+":"S-").tooltip=tr("strong");
            if (s.mode==6) button(59,126,-17,26,14,"F"+s.liquid).tooltip=tr("liquid"+s.liquid);
        }
        if (kind==COLLECTOR || kind==XP) button(50,2,-17,21,14,s.particles?"P+":"P-").tooltip=tr("particles");
        if (kind==DROPPER || kind==DROPPER_2) button(51,2,-17,37,14,s.delay+"t").reverse(52).tooltip=tr("delay");
        if (kind==CLICKER || kind==CLICKER_2) button(55,2,-17,37,14,s.hold+"t").reverse(56).tooltip=tr("hold");
        if (kind.swapper() && s.mode!=0) button(61,2,-17,34,14,"E"+s.target).tooltip=tr("target"+s.target);
        if (kind==XP) {
            button(62,25,-17,20,14,s.orbs?"O+":"O-").tooltip=tr("orbs");
            button(31,139,-17,34,14,status[9]>0?"1":"*").tooltip=tr(status[9]>0?"owner":"everyone");
        }
        if (kind==TRANSMITTER) {
            button(50,40,-17,21,14,s.particles?"P+":"P-").tooltip=tr("particles");
            button(63,2,-17,36,14,s.discharge?"-RF":"+RF").tooltip=tr(s.discharge?"discharge":"charge");
            button(64,141,-17,32,14,s.balance?"B+":"B-").tooltip=tr("balance");
        }
        if (advanced) {
            for (int a=0;a<3;a++) {
                int x=25+a*50;
                String tip=tr("dimensions",s.span(0),s.span(1),s.span(2));
                button(10+2*a,x,12,11,12,"-").tooltip=tip;
                button(11+2*a,x+29,12,11,12,"+").tooltip=tip;
                button(16+2*a,x,27,11,12,"-");
                button(17+2*a,x+29,27,11,12,"+");
            }
            icon(22,152,62,"area",tr("show"),s.showArea);
        }
        if (kind.filter()) {
            icon(8,advanced?8:9,62,s.blacklist?"allowlistfalse":"allowlisttrue",tr(s.blacklist?"deny":"allow"),true);
            icon(9,advanced?26:27,62,"matchnbttrue",tr(s.matchNBT?"exact":"ignore"),s.matchNBT);
        }
        int row=advanced?62:38;
        icon(0,advanced?134:104,row,RS[s.redstone],tr("rs."+s.redstone),true);
        if (!kind.generator() && kind!=TRANSMITTER) {
            JdtButton tick=button(2,144,advanced?44:40,26,12,""+s.interval).reverse(1);
            tick.tooltip=tr("tick",s.interval);
        }
        if (kind.generator()) return;
        if (kind==CLICKER || kind==CLICKER_2 || kind==PLACER || kind==PLACER_2 || kind==BREAKER || kind==BREAKER_2) {
            if (kind==CLICKER || kind==CLICKER_2)
                button(65,130,-17,22,14,s.showActor?"F+":"F-").tooltip=tr("showActor");
            icon(34,advanced?26:20,advanced?44:38,"click-sneak",tr("sneak"),s.sneaking);
        }
        if (kind==CLICKER || kind==CLICKER_2) {
            icon(36,advanced?44:38,advanced?44:38,s.left?"click-left":"click-right",tr(s.left?"left":"right"),true);
            icon(37,advanced?44:56,row,CLICK[s.mode],tr("clickTarget"+s.mode),true);
        } else if (kind.sensor()) {
            icon(5,advanced?44:56,row,DETECT[s.mode],mode,true);
        } else if (kind.swapper()) {
            icon(5,advanced?44:56,row,new String[]{"filter-block","entity-all","target-both"}[s.mode],mode,true);
            icon(30,advanced?98:34,row,"remove",tr(status[8]==2?"mismatch":status[8]==3?"unloaded":status[8]!=0?"unlink":"first_hint"),status[8]!=0);
        } else if (kind==DROPPER || kind==DROPPER_2) {
            icon(5,advanced?44:56,row,"senditems",mode,s.mode!=0);
        } else if (kind==COLLECTOR) {
            net.minecraftforge.common.util.ForgeDirection out=tile.front().getOpposite();
            icon(35,98,62,"direction-"+out.name().toLowerCase(Locale.ROOT),
                tr("output_side",StatCollector.translateToLocal("jdt.waila.side."+out.ordinal())),true);
            icon(5,116,62,"item",mode,s.mode!=0);
        } else if (kind==TRANSMITTER) {
            icon(31,116,62,"player",tr(status[9]>0?"owner":"everyone"),status[9]>0);
        } else if (kind==XP) {
            icon(5,116,62,"player",mode,s.mode==1);
            button(24,6,44,31,14,"+100");button(25,39,44,31,14,"-100");
            button(26,72,44,33,14,tr("deposit"));button(27,107,44,33,14,tr("withdraw"));
        } else if (kind==PARADOX) {
            icon(5,27,62,"target-both",mode,true);
            icon(28,116,62,"add",tr("snapshot"),true);
            icon(29,98,62,"active",tr("restore"),status[5]>0 && status[13]==0 && status[7]==0);
        }
        if (kind.sensor() || kind==DROPPER || kind==DROPPER_2 || kind==XP) {
            JdtButton amount=button(7,kind==XP?53:advanced?61:55,kind==XP?63:advanced?45:59,24,13,""+s.amount).reverse(6);
            amount.tooltip=tr("amount",s.amount);
        }
        if (kind!=XP && kind!=TRANSMITTER && kind!=COLLECTOR && kind!=PARADOX) {
            String dir=tile.front().name().toLowerCase(Locale.ROOT);
            icon(35,advanced?116:122,row,"direction-"+dir,tr("direction",dir),true);
        }
    }
    @Override public void initGui() {super.initGui();widgets();}
    @Override public void updateScreen() {
        super.updateScreen();
        if (tile.isInvalid()) return;
        // The server can replace local state through the tile description packet.
        widgets();
    }
    @Override protected void mouseClicked(int x,int y,int button) {
        if (kind==HOLDER && button==0 && isCtrlKeyDown() && isShiftKeyDown()) {
            int i=holderSlot(x,y);
            if (i>=0 && i<9) {send(120+i);return;}
        }
        if (button==2 && kind==HOLDER) {
            int i=holderSlot(x,y);
            if (i>=0) {send(80+i);return;}
        }
        if (button==1) {
            for (Object o:buttonList) {
                if (!(o instanceof JdtButton)) continue;
                JdtButton b=(JdtButton)o;
                if (b.right>=0 && b.enabled && b.over(x,y)) {
                    b.playPressSound(mc.getSoundHandler());
                    send(b.right);
                    return;
                }
            }
        }
        super.mouseClicked(x,y,button);
    }
    @Override protected void actionPerformed(GuiButton b){if (b instanceof JdtButton) send(b.id);}
    private void send(int id) {
        if (isShiftKeyDown()) {
            if (id==1||id==2)id+=2;
            if (id==6||id==7)id+=26;
            if (id==51 || id==52 || id==55 || id==56) id+=2;
        }
        mc.playerController.sendEnchantPacket(menu.windowId,id);
    }
    boolean dropFilter(int x,int y,net.minecraft.item.ItemStack stack,int button) {
        if (stack==null || button<0 || button>1) return false;
        for (int i=menu.inputs;i<menu.firstPlayer;i++) {
            Slot slot=menu.getSlot(i);
            int dx=x-guiLeft-slot.xDisplayPosition,dy=y-guiTop-slot.yDisplayPosition;
            if (dx<0 || dy<0 || dx>=16 || dy>=16) continue;
            dev.jdtgtnh.machine.FilterDrop.send(menu.windowId,i,button==1?null:stack);
            return true;
        }
        return false;
    }
    private int holderSlot(int x,int y) {
        for (int i=0;i<40;i++) {
            net.minecraft.inventory.Slot s=menu.getSlot(i);
            int dx=x-guiLeft-s.xDisplayPosition,dy=y-guiTop-s.yDisplayPosition;
            if (dx>=0 && dx<16 && dy>=0 && dy<16) return i;
        }
        return -1;
    }
    private void drawTank(int x,int y) {
        JdtTextures.bind("fluidbar");
        drawModalRectWithCustomSizedTexture(x,y,0,0,18,72,36,72);
        Fluid f=FluidRegistry.getFluid(status[2]);
        if (f!=null && status[1]>0) {
            IIcon icon=f.getStillIcon();
            int height=(int)Math.min(70,70L*status[1]/kind.tank);
            if (height>0 && icon!=null) {
                mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
                int c=f.getColor();
                GL11.glColor4f(((c>>16)&255)/255F,((c>>8)&255)/255F,(c&255)/255F,1);
                for (int i=0;i<height;i+=16) {
                    int h=Math.min(height-i,16);
                    drawTexturedModelRectFromIcon(x+1,y+71-i-h,icon,16,h);
                }
            }
        }
        JdtTextures.bind("fluidbar");
        drawModalRectWithCustomSizedTexture(x,y,18,0,18,72,36,72);
    }
    @Override protected void drawGuiContainerBackgroundLayer(float partial,int mx,int my) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        int x=guiLeft,y=guiTop;
        JdtTextures.panel(x+20,y,xSize-40,20);
        JdtTextures.panel(x,y+20,xSize,menu.top+56);
        JdtTextures.panel(x+margin,y+menu.top+75,176,93);
        if (kind.capacity>0) JdtTextures.bar("powerbar",x+powerX,y+25,status[0],kind.capacity);
        if (kind.tank>0) drawTank(x+fluidX,y+25);
        if (kind==PARADOX) JdtTextures.bar("paradoxbar",x+xSize-24,y+25,status[6],400);
        for (Object o:menu.inventorySlots) {
            Slot slot=(Slot)o;
            boolean hint=slot.slotNumber==0 && !slot.getHasStack();
            int offset=hint && kind.group()==0?18:hint && kind.group()==2?36:hint && kind.group()==4?54:0;
            if (kind==HOLDER && tile.settings.displayPlayer && slot.slotNumber==tile.settings.displaySlot)
                drawRect(x+slot.xDisplayPosition-2,y+slot.yDisplayPosition-2,x+slot.xDisplayPosition+18,y+slot.yDisplayPosition+18,0xff37bb97);
            JdtTextures.slot(x+slot.xDisplayPosition,y+slot.yDisplayPosition,offset);
        }
        if (kind==GENERATOR) {
            JdtTextures.bind("justslot");
            drawTexturedModalRect(x+margin+79,y+menu.top+30,status[3]>0?18:0,18,18,18);
        }
        GL11.glColor4f(1,1,1,1);
    }
    private void center(String text,int x,int y) {
        fontRendererObj.drawString(text,margin+x-fontRendererObj.getStringWidth(text)/2,y,0x404040);
    }
    @Override protected void drawGuiContainerForegroundLayer(int mx,int my) {
        Settings s=tile.settings;
        center(fontRendererObj.trimStringToWidth(StatCollector.translateToLocal(tile.getInventoryName()),kind==HOLDER || kind==ACCESSOR?128:78),88,6);
        if (kind.area()) {
            center(tr("radius"),13,34);center(tr("offset"),13,49);
            for (int a=0;a<3;a++) {
                int x=45+50*a;
                center("XYZ".substring(a,a+1),x,24);
                center(""+s.span(a),x,34);
                center(""+s.offset[a],x,49);
            }
        }
        if (kind==ACCESSOR) {
            center(tr(status[10]!=0?"online":"offline"),88,92);

        }
        if (kind==TRANSMITTER) center(tr(s.discharge?"discharge":"charge"),52,85);
        if (kind==XP) center(status[1]/20+" XP",88,104);
        if (kind==PARADOX) center(status[13]>0?tr("cooling",status[13]):status[7]>0?tr("restoring",status[7]):tr("saved",status[5],status[6]/4),88,104);
        if (kind==GENERATOR) {center(tr("fuel"),53,63);center(tr("charge"),53,100);}
        if (!kind.area() && kind.swapper()) center(tr(status[8]>0?"linked":"first_hint"),88,33);
        if (!kind.area() && kind.sensor())center(tr("signal",status[4]),88,33);
    }
    @Override public void drawScreen(int mx,int my,float partial) {
        super.drawScreen(mx,my,partial);
        String tip=null;
        if (kind==HOLDER) {
            int i=holderSlot(mx,my);
            if (i>=0 && !menu.getSlot(i).getHasStack()) tip=tr("floor",status[15+i]);
        }
        for (Object o:buttonList) {
            if (!(o instanceof JdtButton)) continue;
            JdtButton b=(JdtButton)o;
            if (b.over(mx,my)) {tip=b.tooltip;break;}
        }
        int x=mx-guiLeft,y=my-guiTop;
        if (y>=25 && y<97) {
            if (kind.capacity>0 && x>=powerX && x<powerX+18) tip=status[0]+" / "+kind.capacity+" RF";
            if (kind.tank>0 && x>=fluidX && x<fluidX+18) {
                Fluid f=FluidRegistry.getFluid(status[2]);
                tip=(f==null || status[1]==0 ? tr("empty"):f.getLocalizedName())+"   "+status[1]+" / "+kind.tank+" mB";
            }
        }
        if (tip!=null && !tip.isEmpty()) drawHoveringText(Collections.singletonList(tip),mx,my);
    }
}
