package dev.jdtgtnh.item;

import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.world.InventoryTile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** FuelCanisterContainer, PocketGeneratorContainer and PotionCanisterContainer have the same input layout. */
public final class PortableContainer extends Container {
    private final EntityPlayer user;
    private final ItemStack original;
    private final int held;
    private final InventoryBasic input=new InventoryBasic("JDT",true,1);
    public final boolean pocket, potion;
    public static PortableContainer create(EntityPlayer p,int index) {
        ItemStack s=p.getHeldItem();
        if (s==null || p.inventory.currentItem!=index || index<0 || index>8 || s.stackSize!=1) return null;
        return s.getItem() instanceof Canisters.Fuel || s.getItem() instanceof Canisters.Pocket
            || s.getItem() instanceof Canisters.Potions ? new PortableContainer(p,index) : null;
    }
    private PortableContainer(EntityPlayer p,int index) {
        user=p;held=index;original=p.getHeldItem();
        pocket=original.getItem() instanceof Canisters.Pocket;
        potion=original.getItem() instanceof Canisters.Potions;
        addSlotToContainer(new Slot(input,0,80,35) {
            @Override public boolean isItemValid(ItemStack s){return Canisters.accepts(current(),s);}
        });
        for (int i=0;i<27;i++)addSlotToContainer(new Slot(p.inventory,9+i,8+i%9*18,84+i/9*18));
        for (int i=0;i<9;i++) {
            if (i!=held) addSlotToContainer(new Slot(p.inventory,i,8+i*18,142));
            else addSlotToContainer(new Slot(p.inventory,i,8+i*18,142) {
                @Override public boolean isItemValid(ItemStack s){return false;}
                @Override public boolean canTakeStack(EntityPlayer p){return false;}
            });
        }
    }
    public ItemStack current(){return user.inventory.getStackInSlot(held);}
    @Override public boolean canInteractWith(EntityPlayer p) {
        return p==user && p.isEntityAlive() && p.inventory.currentItem==held && current()!=null
            && current().getItem()==original.getItem() && (p.worldObj.isRemote || original==current());
    }
    @Override public void detectAndSendChanges() {
        if (!user.worldObj.isRemote && canInteractWith(user) && input.getStackInSlot(0)!=null)
            Canisters.insert(user,original,input,0);
        super.detectAndSendChanges();
    }
    @Override public ItemStack slotClick(int slot,int button,int mode,EntityPlayer p) {
        if (!canInteractWith(p) || slot==28+held || mode==2 && button==held ||
            slot>=inventorySlots.size() || slot<0 && slot!=-999)return null;
        return super.slotClick(slot,button,mode,p);
    }
    @Override public ItemStack transferStackInSlot(EntityPlayer p,int slot) {
        if (!canInteractWith(p) || slot<0 || slot>=inventorySlots.size() || slot==held+28)return null;
        Slot from=getSlot(slot);
        if (!from.getHasStack())return null;
        ItemStack s=from.getStack(),before=s.copy();
        if (slot==0) {
            if (!mergeItemStack(s,1,37,true))return null;
        } else if (!getSlot(0).isItemValid(s) || !mergeItemStack(s,0,1,false))return null;
        if (s.stackSize==0)from.putStack(null);else from.onSlotChanged();
        from.onPickupFromSlot(p,s);
        return before;
    }
    @Override public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (p.worldObj.isRemote)return;
        ItemStack left=input.getStackInSlotOnClosing(0);
        if (left!=null && (!p.isEntityAlive() || !p.inventory.addItemStackToInventory(left)))
            InventoryTile.drop(p.worldObj,p.posX,p.posY,p.posZ,left);
        p.inventory.markDirty();
    }
}
