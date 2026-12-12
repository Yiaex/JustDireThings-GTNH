package dev.jdtgtnh.machine;

import java.util.Arrays;
import dev.jdtgtnh.world.InventoryTile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import static dev.jdtgtnh.machine.MachineKind.*;

/** Controls use vanilla window IDs. Every action is checked again on the server. */
public final class MachineContainer extends Container {
    public final MachineTile tile;
    public final int inputs, ghosts, firstPlayer, margin, top;
    private final InventoryBasic filters = new InventoryBasic("JDT",true,9);
    private final int[] sent = new int[11];
    public final int[] status = new int[11];

    public MachineContainer(EntityPlayer p, MachineTile m) {
        tile=m;
        inputs=m.kind.slots;
        ghosts=m.kind==SENSOR ? 1 : m.kind.filter()?9:0;
        margin=m.kind.capacity>0 && m.kind.tank>0 ? 42 : m.kind==COLLECTOR ? 10 : m.kind.area()?30:0;
        top=m.kind==HOLDER?70:m.kind==DROPPER_2?66:46;
        firstPlayer=inputs+ghosts;
        Arrays.fill(sent,Integer.MIN_VALUE);
        for (int i=0;i<inputs;i++) {
            int x=margin+80;
            int y=top+(m.kind.area()?35:13);
            if (m.kind==HOLDER) {
                x=i>=36?44+(39-i)*18:8+18*(i%9);
                y=top+(i>=36?-28:i<9?50:-8+18*((i-9)/9));
            } else if (inputs==9) {
                x=margin+8+18*i; y=top+35;
            } else if (m.kind.generator() && i==1) y=top+50;
            else if (m.kind==PARADOX) {x=margin+80;y=top+35;}
            addSlotToContainer(new Slot(m,i,x,y) {
                @Override public boolean isItemValid(ItemStack stack) { return inventory.isItemValidForSlot(getSlotIndex(),stack); }
                @Override public int getSlotStackLimit() {
                    return tile.kind==HOLDER && getSlotIndex()>=36 ? 1 : super.getSlotStackLimit();
                }
            });
        }
        for (int i=0;i<ghosts;i++) {
            filters.setInventorySlotContents(i,m.settings.filter[i]);
            addSlotToContainer(new Slot(filters,i,margin+(ghosts==1?80:8+18*i),top+(ghosts==1?13:54)) {
                @Override public boolean isItemValid(ItemStack s) { return false; }
                @Override public boolean canTakeStack(EntityPlayer player) { return false; }
                @Override public int getSlotStackLimit() { return 1; }
            });
        }
        for (int i=0;i<27;i++) addSlotToContainer(new Slot(p.inventory,i+9,margin+8+i%9*18,top+84+i/9*18));
        for (int i=0;i<9;i++) addSlotToContainer(new Slot(p.inventory,i,margin+8+i*18,top+142));
    }
    @Override public boolean canInteractWith(EntityPlayer p) { return tile.canConfigure(p); }
    @Override public boolean canDragIntoSlot(Slot s) { return s.inventory!=filters; }
    @Override public boolean func_94530_a(ItemStack stack,Slot s) { return s.inventory!=filters; }
    @Override public ItemStack slotClick(int id,int button,int mode,EntityPlayer player) {
        if (!canInteractWith(player)) return null;
        if (id>=inputs && id<firstPlayer) {
            if (mode!=0 && mode!=1) return null;
            ItemStack cursor=player.inventory.getItemStack();
            ItemStack sample=button==1 || cursor==null || mode==1 ? null : cursor.copy();
            if (sample!=null) sample.stackSize=1;
            filters.setInventorySlotContents(id-inputs,sample);
            tile.settings.filter[id-inputs]=sample;
            tile.markDirty();
            return null;
        }
        if (id>=inventorySlots.size()) return null;
        return super.slotClick(id,button,mode,player);
    }
    @Override public ItemStack transferStackInSlot(EntityPlayer p,int index) {
        if (!canInteractWith(p) || index<0 || index>=inventorySlots.size() || index>=inputs && index<firstPlayer) return null;
        Slot slot=getSlot(index);
        if (!slot.getHasStack() || !slot.canTakeStack(p)) return null;
        ItemStack s=slot.getStack(), before=s.copy();
        if (index<inputs) {
            if (!mergeItemStack(s,firstPlayer,inventorySlots.size(),true)) return null;
        } else {
            for (int k=0;k<2 && s.stackSize>0;k++) for (int i=0;i<inputs && s.stackSize>0;i++) {
                Slot dest=getSlot(i);
                ItemStack existing=dest.getStack();
                if (!dest.isItemValid(s) || (existing==null)!=(k==1) || existing!=null && !InventoryTile.same(existing,s)) continue;
                int space=Math.min(dest.getSlotStackLimit(),s.getMaxStackSize())-(existing==null?0:existing.stackSize);
                if (space<1) continue;
                ItemStack part=s.splitStack(Math.min(space,s.stackSize));
                if (existing!=null) part.stackSize+=existing.stackSize;
                dest.putStack(part);
            }
        }
        if (before.stackSize==s.stackSize) return null;
        if (s.stackSize<1) slot.putStack(null); else slot.onSlotChanged();
        slot.onPickupFromSlot(p,s);
        return before;
    }

    @Override public void detectAndSendChanges() {
        if (tile.getWorld().isRemote) return;
        for (int i=0;i<ghosts;i++) filters.setInventorySlotContents(i,tile.settings.filter[i]);
        super.detectAndSendChanges();
        status[0]=tile.rf;
        status[1]=tile.tank.getFluidAmount();
        status[2]=tile.tank.getFluid()==null?0:tile.tank.getFluid().getFluidID();
        status[3]=tile.burning;
        status[4]=tile.signal;
        status[5]=Paradox.count(tile);
        status[6]=tile.instability;
        status[7]=tile.restoring;
        status[8]=tile.partner.length==4?1:0;
        status[9]=tile.settings.ownerOnly?1:0;
        status[10]=tile.kind==ACCESSOR && tile.onlineOwner()!=null?1:0;
        if (crafters.isEmpty()) return;
        for (int i=0;i<status.length;i++) {
            if (status[i]==sent[i]) continue;
            for (Object obj:crafters) {
                ICrafting listener=(ICrafting)obj;
                listener.sendProgressBarUpdate(this,i*2,status[i]&65535);
                listener.sendProgressBarUpdate(this,i*2+1,status[i]>>>16);
            }
            sent[i]=status[i];
        }
    }
    @Override public void updateProgressBar(int id,int value) {
        if (id<0 || id>=status.length*2) return;
        int i=id/2;
        if ((id&1)==0) status[i]=(status[i]&0xffff0000)|(value&65535);
        else status[i]=(status[i]&65535)|(value<<16);
    }
    @Override public boolean enchantItem(EntityPlayer p,int id) {
        if (p.worldObj.isRemote || p.openContainer!=this || !canInteractWith(p)) return false;
        MachineKind k=tile.kind;
        Settings s=tile.settings;
        if (id>=10 && id<=21 && k.area()) {
            int i=(id-10)/2;
            int delta=(id&1)==0?-1:1;
            if (i<3) s.radius[i]+=delta;
            else s.offset[i-3]+=delta;
        } else switch (id) {
            case 0: s.redstone=(s.redstone+1)%4; break;
            case 1: s.interval--; break;
            case 2: s.interval++; break;
            case 3: s.interval-=20; break;
            case 4: s.interval+=20; break;
            case 5: s.mode=(s.mode+1)%k.modes(); break;
            case 6: s.amount--; break;
            case 7: s.amount++; break;
            case 8: if (!k.filter()) return false; s.blacklist=!s.blacklist; break;
            case 9: if (!k.filter()) return false; s.matchNBT=!s.matchNBT; break;
            case 22: s.showArea=!s.showArea; break;
            case 23: if (k!=HOLDER) return false; return tile.swapInventory(p);
            case 24: case 25: case 26: case 27:
                if (k!=XP) return false;
                return Experience.transfer(tile,p,id==24?100:id==25?-100:id==26?Integer.MAX_VALUE:-Integer.MAX_VALUE);
            case 28:
                if (k!=PARADOX) return false;
                p.addChatComponentMessage(new ChatComponentTranslation(Paradox.capture(tile)?"jdt.machine.snapshot_ok":"jdt.machine.snapshot_fail",Paradox.count(tile)));
                return true;
            case 29:
                if (k!=PARADOX) return false;
                return Paradox.run(tile);
            case 30:
                if (!k.swapper()) return false;
                tile.unlink(); return true;
            case 31:
                if (k!=TRANSMITTER || !tile.isOwner(p)) return false;
                s.ownerOnly=!s.ownerOnly; break;
            case 34: s.sneaking=!s.sneaking; break;
            case 35:
                tile.kind.block.rotateBlock(tile.getWorld(),tile.xCoord,tile.yCoord,tile.zCoord,
                    net.minecraftforge.common.util.ForgeDirection.getOrientation((tile.front().ordinal()+1)%6));break;
            case 36: s.mode=s.mode==5?0:5; break;
            case 37: s.mode=(s.mode+1)%5;break;
            case 32: s.amount-=10;break;
            case 33: s.amount+=10;break;
            default: return false;
        }
        if (k==PARADOX && tile.restoring>0) tile.restoring=0;
        tile.reconfigure();
        return true;
    }
}
