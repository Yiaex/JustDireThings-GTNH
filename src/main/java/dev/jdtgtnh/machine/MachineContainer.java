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
    private final int[] sent = new int[55];
    public final int[] status = new int[55];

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
            } else if (m.kind==CLICKER && i==1) y+=20;
            else if (m.kind==CLICKER_2 && i==1) x+=19;
            else if (inputs==9) {
                x=margin+8+18*i; y=top+35;
            } else if (m.kind.generator() && i==1) y=top+50;
            else if (m.kind==PARADOX) {x=margin+80;y=top+35;}
            addSlotToContainer(new Slot(m,i,x,y) {
                @Override public boolean isItemValid(ItemStack stack) { return inventory.isItemValidForSlot(getSlotIndex(),stack)
                        && (tile.kind!=HOLDER || tile.manual(getSlotIndex(),stack)); }
                @Override public ItemStack decrStackSize(int n) {
                    return tile.kind==HOLDER?tile.takeManual(getSlotIndex(),n):super.decrStackSize(n);
                }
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
    public boolean setGhost(int id, ItemStack stack,EntityPlayer player) {
        if (id<inputs || id>=firstPlayer || !canInteractWith(player)) return false;
        ItemStack sample=stack==null?null:stack.copy();
        if (sample!=null) sample.stackSize=1;
        filters.setInventorySlotContents(id-inputs,sample);
        tile.settings.filter[id-inputs]=sample;
        tile.markDirty();
        return true;
    }
    @Override public ItemStack slotClick(int id,int button,int mode,EntityPlayer player) {
        if (!canInteractWith(player)) return null;
        if (id>=inputs && id<firstPlayer) {
            if (mode!=0 && mode!=1) return null;
            ItemStack cursor=player.inventory.getItemStack();
            setGhost(id,button==1 || mode==1?null:cursor,player);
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
        status[13]=Paradox.seconds(tile);
        status[8]=tile.partner.length==4?1:0;
        if (status[8]!=0 && tile.kind.swapper()) {
            MachineTile partner=MachineTile.resolve(tile.partner);
            if (partner==null) status[8]=3;
            else if (!Arrays.equals(tile.settings.size,partner.settings.size)) status[8]=2;
        }
        status[9]=tile.settings.ownerOnly?1:0;
        status[10]=tile.kind==ACCESSOR && tile.onlineOwner()!=null?1:0;
        if (tile.kind==HOLDER) {
            status[11]=tile.manualFilter?1:0;status[12]=tile.pipes?1:0;
            for (int i=0;i<40;i++) status[15+i]=tile.minimum(i);
        }
        if (tile.kind==ACCESSOR) {
            status[11]=tile.localOnly?1:0;
            for (int i=0;i<6;i++) status[15+i]=tile.mapping(i);
        }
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
        if (k==HOLDER && id>=120 && id<=128) {
            tile.settings.displaySlot=id-120;tile.sync();return true;
        }
        if (k==HOLDER && id>=80 && id<120) {tile.remember(id-80);return true;}
        if (k==ACCESSOR && id>=40 && id<46) {
            int face=id-40;
            tile.faces[face]=1+(tile.mapping(face)+1)%6;
        } else if (id>=10 && id<=21 && k.area()) {
            int i=(id-10)/2;
            int delta=(id&1)==0?-1:1;
            if (i<3) s.size[i]+=delta;
            else s.offset[i-3]+=delta;
        } else switch (id) {
            case 0: s.redstone=(s.redstone+1)%4; break;
            case 1: s.interval--; break;
            case 2: s.interval++; break;
            case 3: s.interval-=20; break;
            case 4: s.interval+=20; break;
            case 38: if (k!=HOLDER) return false;tile.manualFilter=!tile.manualFilter;break;
            case 39: if (k!=HOLDER) return false;tile.pipes=!tile.pipes;break;
            case 46: if (k!=ACCESSOR) return false;tile.localOnly=!tile.localOnly;break;
            case 47: if (k!=HOLDER) return false;for(int i=0;i<40;i++) tile.remember(i);break;
            case 5: if (k==ACCESSOR) Arrays.fill(tile.faces,0); s.mode=(s.mode+1)%k.modes(); break;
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
                if (k!=TRANSMITTER && k!=XP || !tile.isOwner(p)) return false;
                s.ownerOnly=!s.ownerOnly; break;
            case 34: s.sneaking=!s.sneaking; break;
            case 35:
                tile.kind.block.rotateBlock(tile.getWorld(),tile.xCoord,tile.yCoord,tile.zCoord,
                    net.minecraftforge.common.util.ForgeDirection.getOrientation((tile.front().ordinal()+1)%6));break;
            case 36: s.left=!s.left;break;
            case 48: s.compare=(s.compare+1)%4;break;
            case 49: s.strong=!s.strong;tile.getWorld().notifyBlocksOfNeighborChange(tile.xCoord,tile.yCoord,tile.zCoord,tile.getBlockType());break;
            case 50: s.particles=!s.particles;break;
            case 51: s.delay++;break;
            case 52: s.delay--;break;
            case 53: s.delay+=10;break;
            case 54: s.delay-=10;break;
            case 55: s.hold++;break;
            case 56: s.hold--;break;
            case 57: s.hold+=10;break;
            case 58: s.hold-=10;break;
            case 59: s.liquid=(s.liquid+1)%3;break;
            case 60: s.damage=!s.damage;break;
            case 61: s.target=(s.target+1)%6;break;
            case 62: s.orbs=!s.orbs;break;
            case 63: s.discharge=!s.discharge;break;
            case 66: if (k!=HOLDER) return false;s.displayPlayer=!s.displayPlayer;break;
            case 65: s.showActor=!s.showActor;break;
            case 64: s.balance=!s.balance;break;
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
