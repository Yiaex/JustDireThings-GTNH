package dev.jdtgtnh.item;

import java.util.List;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.fluid.Fluids;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class Vessel extends Portable implements IFluidContainerItem {
    private static final String NBT="JdtFluid";
    public final int size;
    private final String accepts;
    public Vessel(String hint,int capacity,String fluid) {
        super(hint);
        size=capacity;
        accepts=fluid;
    }
    @Override public int getCapacity(ItemStack s) { return size; }
    @Override public FluidStack getFluid(ItemStack s) {
        if (s==null || !s.hasTagCompound()) return null;
        FluidStack f=FluidStack.loadFluidStackFromNBT(s.getTagCompound().getCompoundTag(NBT));
        if (f==null || !allowed(f) || f.amount<=0) return null;
        f.amount=Math.min(f.amount,size);
        return f;
    }
    private boolean allowed(FluidStack f) {
        return f!=null && f.getFluid()!=null && size>0 && (accepts==null || f.getFluid()==Fluids.TYPES.get(accepts));
    }
    public int amount(ItemStack s) { FluidStack f=getFluid(s); return f==null?0:f.amount; }
    @Override public int fill(ItemStack s,FluidStack input,boolean commit) {
        if (s==null || s.stackSize!=1 || !allowed(input) || input.amount<1) return 0;
        FluidStack before=getFluid(s);
        if (before!=null && !before.isFluidEqual(input)) return 0;
        int old=before==null?0:before.amount;
        int n=Math.min(size-old,input.amount);
        if (commit && n>0) {
            FluidStack after=input.copy();
            after.amount=old+n;
            Abilities.tag(s).setTag(NBT,after.writeToNBT(new NBTTagCompound()));
        }
        return n;
    }
    @Override public FluidStack drain(ItemStack s,int max,boolean commit) {
        FluidStack before=getFluid(s);
        if (before==null || max<=0 || s.stackSize!=1) return null;
        FluidStack result=before.copy();
        result.amount=Math.min(max,before.amount);
        if (commit) {
            before.amount-=result.amount;
            if (before.amount<=0) s.getTagCompound().removeTag(NBT);
            else s.getTagCompound().setTag(NBT,before.writeToNBT(new NBTTagCompound()));
        }
        return result;
    }
    protected boolean take(ItemStack s,EntityPlayer p,World w,int x,int y,int z) {
        if (w.isRemote || !WorldAccess.loaded(w,x,y,z) || !w.canMineBlock(p,x,y,z) || !p.canPlayerEdit(x,y,z,1,s)) return false;
        Block b=w.getBlock(x,y,z);
        if (w.getBlockMetadata(x,y,z)!=0 || b.hasTileEntity(0)) return false;
        Fluid fluid=b==Blocks.water || b==Blocks.flowing_water?FluidRegistry.WATER:
            b==Blocks.lava || b==Blocks.flowing_lava?FluidRegistry.LAVA:FluidRegistry.lookupFluidForBlock(b);
        if (fluid==null || !b.getMaterial().isLiquid() && !(b instanceof IFluidBlock)) return false;
        FluidStack f=new FluidStack(fluid,1000);
        if (b instanceof IFluidBlock) {
            FluidStack test=((IFluidBlock)b).drain(w,x,y,z,false);
            if (test==null || test.amount!=1000 || !test.isFluidEqual(f)) return false;
        }
        if (fill(s,f,false)!=1000 || !WorldAccess.replace(w,x,y,z,b,0,Blocks.air,0)) return false;
        fill(s,f,true);
        return true;
    }

    @Override public boolean onItemUseFirst(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int side,float a,float b,float c) {
        TileEntity t=w.getTileEntity(x,y,z);
        if (!(t instanceof IFluidHandler) || t instanceof MachineTile || !p.isSneaking() || size<1) return false;
        if (w.isRemote) return false;
        if (!w.canMineBlock(p,x,y,z) || !p.canPlayerEdit(x,y,z,side,s)) return false;
        ForgeDirection dir=ForgeDirection.getOrientation(side);
        IFluidHandler handler=(IFluidHandler)t;
        FluidStack before=getFluid(s);
        if (accepts==null && before!=null) {
            int out=handler.fill(dir,before.copy(),true);
            if (out>0) { drain(s,out,true); return true; }
        }
        int room=size-amount(s);
        if (room<=0) return false;
        FluidStack sample=handler.drain(dir,room,false);
        if (sample==null || sample.amount<=0 || fill(s,sample,false)!=sample.amount) return false;
        FluidStack got=handler.drain(dir,sample,true);
        if (got==null) return false;
        int n=fill(s,got,true);
        if (n<got.amount) { got.amount-=n; handler.fill(dir,got,true); }
        return n>0;
    }

    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
        if (w.isRemote) return s;
        MovingObjectPosition hit=getMovingObjectPositionFromPlayer(w,p,true);
        if (hit!=null && hit.typeOfHit==MovingObjectPosition.MovingObjectType.BLOCK)
            take(s,p,w,hit.blockX,hit.blockY,hit.blockZ);
        return s;
    }
    @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
    public void addInformation(ItemStack s,EntityPlayer p,List list,boolean advanced) {
        if (size>0) {
            FluidStack f=getFluid(s);
            Fluid required=accepts==null?null:Fluids.TYPES.get(accepts);
            String name=f!=null?f.getLocalizedName():required==null?tr("empty"):required.getLocalizedName();
            list.add("§a"+name+"   "+amount(s)+" / "+size+" mB");
        }
        super.addInformation(s,p,list,advanced);
    }

    public static final class Can extends Vessel {
        private static final String[] MODE={"none","jdtonly","all"};
        @SideOnly(Side.CLIENT) private IIcon[] masks;
        public Can(){super("fluid_hint",8000,null);}
        public static int mode(ItemStack s){return Math.floorMod(number(s,"JdtFillMode"),MODE.length);}
        private static String label(ItemStack s){return StatCollector.translateToLocal("justdirethings.fillmode."+MODE[mode(s)]);}
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer player,List lines,boolean advanced) {
            super.addInformation(s,player,lines,advanced);
            lines.add("§b"+StatCollector.translateToLocal("justdirethings.fillmode")+label(s));
        }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            super.registerIcons(r);
            masks=new IIcon[9];
            for(int i=0;i<9;i++) masks[i]=r.registerIcon(Content.path("fluidcanister/fluid_canister_fluid_layer_"+i));
        }
        @Override @SideOnly(Side.CLIENT) public boolean requiresMultipleRenderPasses(){return true;}
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack s,int pass) {
            return pass==0?itemIcon:masks[(amount(s)+999)/1000];
        }
        @Override @SideOnly(Side.CLIENT) public int getColorFromItemStack(ItemStack s,int pass) {
            if(pass==0)return 0xffffff;
            FluidStack f=getFluid(s);
            if(f==null)return 0xffffff;
            if(f.getFluid()==FluidRegistry.LAVA)return 0xff4500;
            if(f.getFluid()==FluidRegistry.WATER)return 0x3f76e4;
            return f.getFluid().getColor(f)&0xffffff;
        }
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            if(w.isRemote)return s;
            MovingObjectPosition hit=getMovingObjectPositionFromPlayer(w,p,true);
            if(hit==null || hit.typeOfHit!=MovingObjectPosition.MovingObjectType.BLOCK) {
                if(p.isSneaking()) {
                    Abilities.tag(s).setInteger("JdtFillMode",(mode(s)+1)%MODE.length);
                    p.inventory.markDirty();
                    p.addChatComponentMessage(new net.minecraft.util.ChatComponentTranslation("justdirethings.fillmode.changed",
                        new net.minecraft.util.ChatComponentTranslation("justdirethings.fillmode."+MODE[mode(s)])));
                }
                return s;
            }
            if(p.isSneaking() || !take(s,p,w,hit.blockX,hit.blockY,hit.blockZ))
                place(s,p,w,hit.blockX,hit.blockY,hit.blockZ,hit.sideHit);
            return s;
        }
        /** Test the receiver on a copy. Commit only the exact amount found in its resulting tank. */
        @Override public void onUpdate(ItemStack s,World w,Entity entity,int index,boolean held) {
            if(w.isRemote || s.stackSize!=1 || !(entity instanceof EntityPlayer) || mode(s)==0
                    || entity instanceof net.minecraftforge.common.util.FakePlayer) return;
            EntityPlayer player=(EntityPlayer)entity;
            FluidStack supply=getFluid(s);
            if(supply==null) return;
            int remaining=supply.amount;
            for(int i=0;i<player.inventory.getSizeInventory() && remaining>0;i++) {
                ItemStack target=player.inventory.getStackInSlot(i);
                if(target==null || target==s || target.stackSize!=1 || target.getItem() instanceof Can
                        || !(target.getItem() instanceof IFluidContainerItem)
                        || mode(s)==1 && !(target.getItem() instanceof Vessel)) continue;
                IFluidContainerItem receiver=(IFluidContainerItem)target.getItem();
                ItemStack copy=target.copy();
                FluidStack before=receiver.getFluid(copy);
                if(before!=null && before.amount>0 && !supply.isFluidEqual(before)) continue;
                int old=before==null?0:Math.max(0,before.amount);
                FluidStack sample=supply.copy();
                int limit=sample.amount=Math.min(100,remaining);
                int accepted=receiver.fill(copy,sample,true);
                if(accepted<1 || accepted>limit || copy.stackSize!=1 || copy.getItem()!=target.getItem()) continue;
                FluidStack after=receiver.getFluid(copy);
                if(after==null || !supply.isFluidEqual(after) || after.amount-old!=accepted)continue;
                if(drain(s,accepted,true)==null)break;
                player.inventory.setInventorySlotContents(i,copy);
                remaining-=accepted;
                player.inventory.markDirty();
            }
        }
        @Override public boolean showDurabilityBar(ItemStack s){return amount(s)>0;}
        @Override public double getDurabilityForDisplay(ItemStack s){return 1-amount(s)/(double)size;}
        @Override public boolean onItemUse(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int face,float a,float b,float c) {
            return p.isSneaking() && place(s,p,w,x,y,z,face);
        }
        private boolean place(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int face) {
            if (face<0 || face>5) return false;
            ForgeDirection d=ForgeDirection.getOrientation(face);
            x+=d.offsetX;y+=d.offsetY;z+=d.offsetZ;
            if (!WorldAccess.loaded(w,x,y,z) || !w.isAirBlock(x,y,z) || !p.canPlayerEdit(x,y,z,face,s)) return false;
            FluidStack f=getFluid(s);
            if (f==null || f.amount<1000 || f.tag!=null || f.getFluid()==FluidRegistry.WATER && w.provider.isHellWorld) return false;
            Block block=f.getFluid()==FluidRegistry.WATER ? Blocks.water : f.getFluid()==FluidRegistry.LAVA ? Blocks.lava : f.getFluid().getBlock();
            if (block==null || block==Blocks.air || block.hasTileEntity(0)) return false;
            if (w.isRemote) return true;
            if (!w.canMineBlock(p,x,y,z) || !WorldAccess.replace(w,x,y,z,Blocks.air,0,block,0)) return false;
            drain(s,1000,true);
            return true;
        }
    }
}
