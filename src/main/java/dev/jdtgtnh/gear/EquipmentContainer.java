package dev.jdtgtnh.gear;

import java.util.List;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.item.Portals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public final class EquipmentContainer extends Container {
    public final int index;
    public final EntityPlayer wearer;
    private final Item initial;
    private final ItemStack original;
    public final boolean portals;
    public final BowSlots tanks;

    /** Logical slots 36–39 always mean armor. Backhand inserts an extra slot before it. */
    public static ItemStack equipment(EntityPlayer p,int logical) {
        if (logical>=36 && logical<=39) return p.inventory.armorInventory[logical-36];
        return logical>=0 && logical<9 ? p.inventory.getStackInSlot(logical) : null;
    }

    public static EquipmentContainer create(EntityPlayer p,int slot) {
        if (slot<0 || slot>39 || slot>=9 && slot<36 || slot<9 && slot!=p.inventory.currentItem
                || !Abilities.configurable(equipment(p,slot))) return null;
        return new EquipmentContainer(p,slot);
    }
    private EquipmentContainer(EntityPlayer p,int slot) {
        index=slot;
        wearer=p;
        original=current();
        initial=original.getItem();
        portals=initial instanceof Portals.Gun;
        tanks=initial instanceof Gear.Bow ? new BowSlots(original):null;
        if (portals) mirror(slot,6,6);
        else {
            for (int i=0;i<27;i++) mirror(i+9,8+i%9*18,84+i/9*18);
            for (int i=0;i<9;i++) mirror(i,8+i*18,142);
            for (int i=0;i<4;i++) mirror(39-i,44+i*18,66);
            if (tanks!=null)for(int i=0;i<tanks.getSizeInventory();i++) {
                addSlotToContainer(new Slot(tanks,i,134+(i%2)*18,66-(i/2)*18) {
                    @Override public int getSlotStackLimit(){return 1;}
                    @Override public boolean isItemValid(ItemStack s){return tanks.isItemValidForSlot(getSlotIndex(),s);}
                    @Override public void onSlotChanged() {
                        super.onSlotChanged();
                        if (!wearer.worldObj.isRemote && canInteractWith(wearer)) {
                            tanks.save(original);
                            wearer.inventory.markDirty();
                        }
                    }
                });
            }
        }
    }
    private void mirror(int slot,int x,int y) {
        int actual=slot>=36 ? wearer.inventory.mainInventory.length+(slot-36) : slot;
        if (tanks!=null && slot<36 && slot!=index) {
            addSlotToContainer(new Slot(wearer.inventory,actual,x,y));
            return;
        }
        addSlotToContainer(new Slot(wearer.inventory,actual,x,y) {
            @Override public boolean canTakeStack(EntityPlayer p){return false;}
            @Override public boolean isItemValid(ItemStack s){return false;}
        });
    }
    public ItemStack current(){return equipment(wearer,index);}
    @Override public boolean canInteractWith(EntityPlayer p) {
        return p==wearer && !p.isDead && (index>=36 || p.inventory.currentItem==index)
            && current()!=null && current().getItem()==initial && (p.worldObj.isRemote || original==current());
    }
    @Override public boolean canDragIntoSlot(Slot slot) {return false;}
    @Override public ItemStack transferStackInSlot(EntityPlayer p,int i) {
        if (tanks==null || !canInteractWith(p) || i<0 || i>=inventorySlots.size())return null;
        Slot slot=getSlot(i);
        if (!slot.canTakeStack(p) || !slot.getHasStack())return null;
        ItemStack source=slot.getStack(),before=source.copy();
        if (i>=40) {
            // Potion canisters are unstackable. Skip the held bow slot on transfer.
            for (int j=0;j<36;j++) {
                Slot dest=getSlot(j);
                if (dest.getHasStack() || !dest.isItemValid(source)) continue;
                dest.putStack(source.copy());
                source.stackSize=0;
                break;
            }
        } else {
            if (!tanks.isItemValidForSlot(0,source))return null;
            for(int j=40;j<inventorySlots.size();j++) if (!getSlot(j).getHasStack()) {
                getSlot(j).putStack(source.copy());
                source.stackSize=0;
                break;
            }
        }
        if (source.stackSize==before.stackSize)return null;
        if (source.stackSize==0)slot.putStack(null);else slot.onSlotChanged();
        slot.onPickupFromSlot(p,source);
        return before;
    }
    @Override public ItemStack slotClick(int i,int j,int mode,EntityPlayer p) {
        if (tanks==null || !canInteractWith(p) || i<0 || i>=inventorySlots.size() || i==27+index
            || i>=36 && i<40 || mode!=0 && mode!=1 || j<0 || j>1)return null;
        ItemStack result=super.slotClick(i,j,mode,p);
        if (!p.worldObj.isRemote && canInteractWith(p))tanks.save(original);
        return result;
    }
    @Override public boolean enchantItem(EntityPlayer p,int action) {
        if (p.worldObj.isRemote || p.openContainer!=this || !canInteractWith(p) || action<0 || action>120) return false;
        if (action>=100 && action<=104) {
            int next=action==100?p.inventory.currentItem:39-(action-101);
            if (!Abilities.configurable(equipment(p,next)) || next==index) return false;
            p.openGui(JustDireThings.instance,1,p.worldObj,next,0,0);
            return true;
        }
        ItemStack s=current();
        if (portals) {
            Portals.Gun gun=(Portals.Gun)s.getItem();
            if (action==80) Portals.Links.of().close(Portals.id(s));
            else if (!gun.advanced) return false;
            else if (action==81) {
                NBTTagCompound n=Abilities.tag(s);
                n.setBoolean("JdtStay",!n.getBoolean("JdtStay"));
            } else if (action<12) Abilities.tag(s).setInteger("JdtSelected",action);
            else if (action>=20 && action<32) Portals.save(p,s,action-20,false);
            else if (action>=40 && action<52) Portals.save(p,s,action-40,true);
            else return false;
        } else if (action==99) {
            Abilities.tag(s).setBoolean("JdtToolOff",Gear.enabled(s));
        } else {
            List<Ability> available=Abilities.choices(s);
            int target=action%16;
            if (target>=available.size() || action>=96) return false;
            Ability a=available.get(target);
            switch (action/16) {
                case 5:
                    if (!Abilities.hasOption(a)) return false;
                    if (a==Ability.HOMING) Abilities.tag(s).setInteger("JdtTargets",(Abilities.targets(s)+1)%3);
                    else Abilities.tag(s).setBoolean("JdtHide."+a.key,Abilities.visual(s,a));
                    break;
                case 0: Abilities.toggle(s,a,false);break;
                case 1: Abilities.toggle(s,a,true);break;
                case 2: Abilities.bind(s,a);break;
                case 3: GearEffects.invoke(p,s,a);break;
                case 4:
                    int prev=Abilities.level(s,a)-1;
                    Abilities.tag(s).setInteger("JdtLevel."+a.key,prev<=0?Abilities.maxLevel(s,a):prev);
                    Abilities.tag(s).removeTag("JdtOff."+a.key);
                    break;
                default:return false;
            }
        }
        p.inventory.markDirty();
        detectAndSendChanges();
        return true;
    }
}
