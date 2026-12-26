package dev.jdtgtnh.item;

import dev.jdtgtnh.Balance;

import java.util.List;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.machine.MachinePower;
import dev.jdtgtnh.world.InventoryTile;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

public final class Canisters {
    public static final int FUEL_CAP = 10000000;
    private Canisters() {}
    public static void register() {
        Content.item("fuel_canister",new Fuel());
        Content.item("pocket_generator",new Pocket());
        Content.item("potion_canister",new Potions());
        Content.item("fluid_canister",new Vessel.Can(),"fluidcanister/fluid_canister");
    }
    private static void open(EntityPlayer p,ItemStack s) {
        if (!p.worldObj.isRemote && p.getHeldItem()==s && !(p instanceof FakePlayer))
            p.openGui(dev.jdtgtnh.JustDireThings.instance,2,p.worldObj,p.inventory.currentItem,0,0);
    }
    private static void use(EntityPlayer p,IInventory source,int slot,int n,ItemStack rest) {
        source.decrStackSize(slot,n);
        if (rest!=null && !p.inventory.addItemStackToInventory(rest)) InventoryTile.drop(p.worldObj,p.posX,p.posY,p.posZ,rest);
        p.inventory.markDirty();
    }
    public static int value(ItemStack s) { return Math.min(FUEL_CAP,Math.max(0,Portable.number(s,"JdtFuel"))); }
    public static int speed(ItemStack s) {
        if (!s.hasTagCompound()) return 1;
        return Math.max(1,Math.min(16,(int)Math.round(s.getTagCompound().getDouble("JdtBurnSpeed"))));
    }
    public static boolean accepts(ItemStack s,ItemStack source) {
        if (s==null || source==null || source==s || source.stackSize<=0) return false;
        if (s.getItem() instanceof Potions) {
            if (source.getItem()==Items.glass_bottle)return Potions.units(s)>=250;
            return source.getItem()==Items.potionitem && Potions.units(s)<=750
                && Items.potionitem.getEffects(source)!=null && !Items.potionitem.getEffects(source).isEmpty()
                && (Potions.units(s)==0 || InventoryTile.same(source,Potions.potion(s)));
        }
        if (!(s.getItem() instanceof Fuel || s.getItem() instanceof Pocket)
            || source.getItem() instanceof Fuel && s.getItem() instanceof Fuel) return false;
        int ticks=TileEntityFurnace.getItemBurnTime(source);
        return ticks>0 && FUEL_CAP-value(s)>=ticks;
    }
    public static int insert(EntityPlayer player,ItemStack s,IInventory inventory,int slot) {
        if (player==null || player.worldObj.isRemote || inventory==null || slot<0 || slot>=inventory.getSizeInventory())return 0;
        ItemStack source=inventory.getStackInSlot(slot);
        if (!accepts(s,source))return 0;
        if (s.getItem() instanceof Potions) {
            if (source.getItem()==Items.glass_bottle) {
                ItemStack result=Potions.draw(s,250,true);
                if (result==null) return 0;
                use(player,inventory,slot,1,result);
            } else {
                ItemStack sample=source.copy();
                sample.stackSize=1;
                NBTTagCompound tag=Abilities.tag(s);
                tag.setTag("JdtPotion",sample.writeToNBT(new NBTTagCompound()));
                tag.setInteger("JdtPotionMB",Potions.units(s)+250);
                use(player,inventory,slot,1,new ItemStack(Items.glass_bottle));
            }
            return 1;
        }
        int ticks=TileEntityFurnace.getItemBurnTime(source);
        if (ticks<=0) return 0;
        int old=value(s);
        int count=Math.min(source.stackSize,(FUEL_CAP-old)/ticks);
        if (count<=0) return 0;
        ItemStack one=source.copy();
        one.stackSize=1;
        ItemStack rest=source.getItem().getContainerItem(one);
        if (rest!=null) count=1;
        int added=ticks*count;
        NBTTagCompound tag=Abilities.tag(s);
        double rate=old==0?1:tag.getDouble("JdtBurnSpeed");
        rate=(old*rate+added*(double)MachinePower.multiplier(one))/(old+added);
        tag.setDouble("JdtBurnSpeed",rate);
        tag.setInteger("JdtFuel",old+added);
        use(player,inventory,slot,count,rest);
        return count;
    }
    public static final class Fuel extends Portable {
        @SideOnly(Side.CLIENT) private IIcon[] icons;
        public Fuel() { super("fuel_hint"); }
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            open(p,s);
            return s;
        }
        @Override public boolean hasContainerItem(ItemStack stack) { return true; }
        @Override public ItemStack getContainerItem(ItemStack stack) {
            ItemStack result=stack.copy();
            result.stackSize=1;
            Abilities.tag(result).setInteger("JdtFuel",Math.max(0,value(stack)-200));
            return result;
        }
        @Override public boolean showDurabilityBar(ItemStack s) { return value(s)>0; }
        @Override public double getDurabilityForDisplay(ItemStack s) { return 1-value(s)/(double)FUEL_CAP; }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            String[] names={"","_quarter","_half","_3quarter","_full"};
            icons=new IIcon[5];
            for (int i=0;i<5;i++) icons[i]=r.registerIcon(Content.path("fuel_canister"+names[i]));
            itemIcon=icons[0];
        }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack stack,int pass) {
            return icons[(value(stack)*4+FUEL_CAP-1)/FUEL_CAP];
        }
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced) {
            lines.add("§6"+tr("stored",value(s),speed(s)));
            super.addInformation(s,p,lines,advanced);
        }
    }
    public static final class Pocket extends Portable implements Chargeable {
        @SideOnly(Side.CLIENT) private IIcon burning;
        public Pocket(){super("pocket_hint");}
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            super.registerIcons(r);
            burning=r.registerIcon(Content.path("pocket_generator_active"));
        }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack s,int pass) {
            return !flag(s,"Off") && value(s)>0 && getEnergyStored(s)<capacity()?burning:itemIcon;
        }
        @Override public int capacity(){return 1000000;}
        @Override public int receiveEnergy(ItemStack stack,int amount,boolean simulate){return 0;}
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            if (w.isRemote || p instanceof FakePlayer) return s;
            if (p.isSneaking()) {
                boolean off=!flag(s,"Off");
                Abilities.tag(s).setBoolean("Off",off);
                message(p,off?"disabled":"enabled");
            } else open(p,s);
            return s;
        }
        @Override public void onUpdate(ItemStack s,World w,Entity e,int index,boolean held) {
            if (w.isRemote || !(e instanceof EntityPlayer) || e instanceof FakePlayer || flag(s,"Off")) return;
            EntityPlayer p=(EntityPlayer)e;
            int energy=getEnergyStored(s), fuel=value(s);
            int ticks=Math.min(fuel,Math.min(Balance.POCKET_SPEED.get()*speed(s),(capacity()-energy)/Balance.POCKET_FUEL.get()));
            int after=energy+ticks*Balance.POCKET_FUEL.get();
            int budget=Math.min(after,Balance.POCKET_OUTPUT.get());
            for (int i=0;i<p.inventory.getSizeInventory() && budget>0;i++) {
                ItemStack target=p.inventory.getStackInSlot(i);
                if (target==s) continue;
                int n=MachinePower.charge(target,budget);
                after-=n;
                budget-=n;
            }
            if (budget>0) after-=dev.jdtgtnh.integration.Accessories.charge(p,s,budget);
            if (after!=energy || ticks>0) {
                NBTTagCompound tag=Abilities.tag(s);
                tag.setInteger("JdtFuel",fuel-ticks);
                tag.setInteger("JdtRF",after);
                p.inventory.markDirty();
            }
        }
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced) {
            lines.add("§6"+tr("stored",value(s),speed(s)));
            lines.add(flag(s,"Off")?"§c"+tr("disabled"):"§a"+tr("enabled"));
            super.addInformation(s,p,lines,advanced);
        }
    }
    public static final class Potions extends Portable {
        @SideOnly(Side.CLIENT) private IIcon[] masks;
        public Potions(){ super("potion_hint"); }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            super.registerIcons(r);
            masks=new IIcon[5];
            for (int i=0;i<masks.length;i++) masks[i]=r.registerIcon(Content.path("potion_canister_layer_"+i));
        }
        @Override @SideOnly(Side.CLIENT) public boolean requiresMultipleRenderPasses(){return true;}
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack s,int pass) {
            return pass==0?itemIcon:masks[(units(s)+249)/250];
        }
        @Override @SideOnly(Side.CLIENT) public int getColorFromItemStack(ItemStack s,int pass) {
            ItemStack dose=pass==0?null:potion(s);
            return dose==null || dose.getItem()!=Items.potionitem ? 0xffffff :
                Items.potionitem.getColorFromItemStack(dose,0);
        }
        public static int units(ItemStack s) { return Math.min(1000,Math.max(0,number(s,"JdtPotionMB"))); }
        public static ItemStack potion(ItemStack s) {
            return units(s)==0?null:ItemStack.loadItemStackFromNBT(s.getTagCompound().getCompoundTag("JdtPotion"));
        }
        public static ItemStack draw(ItemStack s,int n,boolean commit) {
            if (n<=0 || n>units(s)) return null;
            ItemStack result=potion(s);
            if (result==null || result.getItem()!=Items.potionitem) return null;
            if (commit) {
                NBTTagCompound tag=Abilities.tag(s);
                tag.setInteger("JdtPotionMB",units(s)-n);
                if (units(s)==0) tag.removeTag("JdtPotion");
            }
            return result;
        }
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            open(p,s);
            return s;
        }
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced) {
            ItemStack potion=potion(s);
            lines.add("§d"+(potion==null?tr("empty"):potion.getDisplayName())+"   "+units(s)+" / 1000 mB");
            super.addInformation(s,p,lines,advanced);
        }
    }
}
