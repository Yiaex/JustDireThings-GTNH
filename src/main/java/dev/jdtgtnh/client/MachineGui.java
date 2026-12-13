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
    private static final String[] DETECT={"filter-block","filter-air","filter-item","player","entity-all","passivemob","pullfluids"};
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
            icon(5,9,21,"inv-normal",mode,s.mode==0);
            icon(23,144,21,"swapitems",tr("swap"),true);
            return;
        }
        if (kind==ACCESSOR) {
            button(5,24,41,128,18,mode);
            return;
        }
        boolean advanced=kind.area();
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
            icon(34,advanced?26:20,advanced?44:38,"click-sneak",tr("sneak"),s.sneaking);
        }
        if (kind==CLICKER || kind==CLICKER_2) {
            icon(36,advanced?44:38,advanced?44:38,s.mode==5?"click-left":"click-right",tr("action"),true);
            icon(37,advanced?44:56,row,CLICK[s.mode],mode,true);
        } else if (kind.sensor()) {
            icon(5,advanced?44:56,row,DETECT[s.mode],mode,true);
        } else if (kind.swapper()) {
            icon(5,advanced?44:56,row,new String[]{"filter-block","entity-all","target-both"}[s.mode],mode,true);
            icon(30,advanced?98:34,row,"remove",tr(status[8]!=0?"unlink":"first_hint"),status[8]!=0);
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
            icon(29,98,62,"active",tr("restore"),status[5]>0);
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
        }
        mc.playerController.sendEnchantPacket(menu.windowId,id);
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
        center(fontRendererObj.trimStringToWidth(StatCollector.translateToLocal(tile.getInventoryName()),xSize-48),88,6);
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
            center(tr(status[10]!=0?"online":"offline"),88,34);
            center(fontRendererObj.trimStringToWidth(tr("access"),159),88,93);
        }
        if (kind==TRANSMITTER) center(tr("charge"),52,85);
        if (kind==XP) center(status[1]/20+" XP",88,104);
        if (kind==PARADOX) center(tr("saved",status[5],status[6]/4),88,104);
        if (kind==GENERATOR) {center(tr("fuel"),53,63);center(tr("charge"),53,100);}
        if (!kind.area() && kind.swapper()) center(tr(status[8]>0?"linked":"first_hint"),88,33);
        if (!kind.area() && kind.sensor())center(tr("signal",status[4]),88,33);
    }
    @Override public void drawScreen(int mx,int my,float partial) {
        super.drawScreen(mx,my,partial);
        String tip=null;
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
