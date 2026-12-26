package dev.jdtgtnh.machine;

import dev.jdtgtnh.Balance;

import dev.jdtgtnh.world.Claims;
import java.util.Arrays;
import java.util.UUID;
import cofh.api.energy.IEnergyContainerItem;
import cofh.api.energy.IEnergyHandler;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.world.InventoryTile;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

import static dev.jdtgtnh.machine.MachineKind.*;

/** Server authoritative machine state. Inventory holder uses the 40 vanilla 1.7.10 slots. */
public final class MachineTile extends InventoryTile implements ISidedInventory, IEnergyHandler, IFluidHandler {
    public MachineKind kind;
    public Settings settings;
    public FluidTank tank;
    long lastTrail=Long.MIN_VALUE;
    public UUID owner;
    // Render only a single untagged copy of each visible item. No templates or inventory NBT.
    public final ItemStack[] appearance=new ItemStack[5];
    public int skinEntity=-1;
    private boolean updateAppearance() {
        EntityPlayer player=owner==null?null:worldObj.getPlayerEntityByUUID(owner);
        int id=player==null?-1:player.getEntityId();
        boolean changed=id!=skinEntity;
        skinEntity=id;
        for (int i=0;i<5;i++) {
            ItemStack item=getStackInSlot(i==0?settings.displaySlot:35+i), old=appearance[i];
            if (item==null?old==null:old!=null && old.isItemEqual(item)) continue;
            appearance[i]=item==null?null:new ItemStack(item.getItem(),1,item.getMetadata());
            changed=true;
        }
        return changed;
    }
    private ItemStack[] samples;
    public boolean pipes, manualFilter, localOnly;
    // Zero means inherit the legacy common mode, 1..6 encode locked through armour.
    public final int[] faces=new int[6];
    public int mapping(int face) {
        if (face<0 || face>=6) return 0;
        return faces[face]==0 ? settings.mode : faces[face]-1;
    }
    public void remember(int i) {
        samples[i]=slots[i]==null?null:slots[i].copy();
        markDirty();
    }
    public int minimum(int i) {return samples[i]==null?0:samples[i].stackSize;}
    boolean manual(int i,ItemStack stack) {
        return !manualFilter || same(samples[i],stack);
    }
    ItemStack takeManual(int i,int count) {return super.decrStackSize(i,count);}
    private boolean automation() {
        return owner!=null && worldObj!=null && !worldObj.isRemote && !isInvalid()
            && Claims.permits(worldObj,xCoord,yCoord,zCoord,owner);
    }
    public int rf, signal, cursor, burning, burnMultiplier = 1;
    public boolean lit;
    public transient FakePlayer actor;
    transient int heldTicks;
    transient ItemStack held;
    void cancelUse() {
        held=null;
        if (actor!=null) actor.clearItemInUse();
    }
    @Override public void onChunkUnload() {cancelUse();super.onChunkUnload();}
    @Override public void invalidate() {cancelUse();super.invalidate();}
    transient int targetX, targetY, targetZ, targetState;
    transient float progress;
    transient String breakIssue;
    public String breakIssue() { return breakIssue; }
    public int[] partner = new int[0];
    public NBTTagCompound snapshot;
    ParadoxField field;
    public int restoring, restorationDelay, instability, vent;
    private boolean lastPowered, pending, legacyCollector;
    private int cooldown, flash;
    long txTick=Long.MIN_VALUE, balancedAt=Long.MIN_VALUE;
    private long lastSwap = Long.MIN_VALUE;
    private static final int[] EMPTY = new int[0];

    public MachineTile() { this(CLICKER); }
    public MachineTile(MachineKind type) {
        super(type.slots);
        setup(type);
    }
    private void setup(MachineKind type) {
        kind = type;
        samples=type==HOLDER?new ItemStack[40]:null;
        settings = new Settings(type);
        slots = new ItemStack[type.slots];
        tank = new FluidTank(type.tank);
    }
    public ForgeDirection front() {
        int face = getBlockMetadata() & 7;
        return face < 6 ? ForgeDirection.getOrientation(face) : ForgeDirection.UP;
    }
    public ForgeDirection origin() {
        return kind == TRANSMITTER || kind == XP || kind == COLLECTOR ? ForgeDirection.UNKNOWN : front();
    }
    public AxisAlignedBB area() { return settings.bounds(xCoord, yCoord, zCoord, origin()); }
    /** The base of the collector is the output. Never load a neighboring chunk to query it. */
    public IInventory collectorTarget() {
        if (kind!=COLLECTOR || worldObj==null) return null;
        ForgeDirection d=front().getOpposite();
        int x=xCoord+d.offsetX,y=yCoord+d.offsetY,z=zCoord+d.offsetZ;
        if (!WorldAccess.loaded(worldObj,x,y,z)) return null;
        TileEntity target=worldObj.getTileEntity(x,y,z);
        return target instanceof IInventory && !target.isInvalid() ? (IInventory)target : null;
    }
    @Override @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        if (kind==HOLDER && settings.displayPlayer) return super.getRenderBoundingBox().expand(0.5,2,0.5);
        return settings.showArea ? area().union(super.getRenderBoundingBox()) : super.getRenderBoundingBox();
    }
    public boolean isOwner(EntityPlayer p) { return p != null && (worldObj != null && worldObj.isRemote || p.getUniqueID().equals(owner)); }
    public boolean canConfigure(EntityPlayer p) {
        if (p == null || p instanceof FakePlayer || !isUseableByPlayer(p)) return false;
        if ((kind == ACCESSOR || kind == HOLDER || kind == PARADOX || kind.swapper() || kind == XP) && !isOwner(p)) return false;
        return worldObj.isRemote || Claims.permits(worldObj,xCoord,yCoord,zCoord,p.getUniqueID()) && worldObj.canMineBlock(p,xCoord,yCoord,zCoord) && p.canPlayerEdit(xCoord,yCoord,zCoord,1,p.getHeldItem());
    }

    public int[] address() { return new int[]{worldObj.provider.dimensionId, xCoord, yCoord, zCoord}; }
    public static MachineTile resolve(int[] pos) {
        if (pos == null || pos.length != 4) return null;
        World w = DimensionManager.getWorld(pos[0]);
        return w != null && WorldAccess.loaded(w,pos[1],pos[2],pos[3]) ? MachineBlock.at(w,pos[1],pos[2],pos[3]) : null;
    }
    public boolean link(MachineTile other) {
        if (other == null || other == this || other.kind != kind || !java.util.Objects.equals(owner,other.owner) || !kind.swapper()) return false;
        unlink();
        other.unlink();
        partner = other.address();
        other.partner = address();
        sync();
        other.sync();
        return true;
    }
    public void unlink() {
        if (worldObj == null || worldObj.isRemote || partner.length != 4) return;
        MachineTile t = resolve(partner);
        partner = EMPTY;
        if (t != null && Arrays.equals(t.partner,address())) {
            t.partner = EMPTY;
            t.sync();
        }
        sync();
    }
    boolean swapAllowed(MachineTile other) {
        return other != null && other != this && other.kind == kind && java.util.Objects.equals(owner,other.owner) && Arrays.equals(other.partner,address())
            && lastSwap != worldObj.getTotalWorldTime() && other.lastSwap != other.worldObj.getTotalWorldTime();
    }
    void swapped() { lastSwap = worldObj.getTotalWorldTime(); }

    @Override public void updateEntity() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || kind == ACCESSOR) return;
        if (kind==HOLDER) {
            if (settings.displayPlayer && (worldObj.getTotalWorldTime()+xCoord+zCoord)%10==0 && updateAppearance())
                worldObj.markBlockForUpdate(xCoord,yCoord,zCoord);
            return;
        }
        if (legacyCollector) {
            // Old placements used player yaw. Keep working attachments, repair the common
            // case of a misplaced device on a chest once, never redirect a new placement.
            ForgeDirection d=front();
            int x=xCoord-d.offsetX, y=yCoord-d.offsetY, z=zCoord-d.offsetZ;
            if (WorldAccess.loaded(worldObj,x,y,z)) {
                legacyCollector=false;
                if (d!=ForgeDirection.UP && collectorTarget()==null
                    && worldObj.getTileEntity(xCoord,yCoord-1,zCoord) instanceof IInventory)
                    kind.block.rotateBlock(worldObj,xCoord,yCoord,zCoord,ForgeDirection.UP);
                markDirty();
            }
        }
        if (kind == PARADOX) Paradox.tick(this);
        boolean powered = worldObj.isBlockIndirectlyGettingPowered(xCoord,yCoord,zCoord);
        if (powered && !lastPowered) pending = true;
        lastPowered = powered;
        boolean enabled = settings.redstone == 0 || settings.redstone == 1 && powered
            || settings.redstone == 2 && !powered || settings.redstone == 3 && pending;
        if (settings.redstone != 3) pending = false;
        if (held!=null) {
            if (enabled || settings.redstone==3) {MachinePlayer.advance(this);return;}
            cancelUse();
        }
        if (flash > 0 && --flash == 0 && lit) { lit = false; sync(); }
        if (kind.generator()) {
            MachinePower.generator(this, enabled);
            if (enabled) pending = false;
            return;
        }
        if (kind.tank > 0 && !kind.generator() && worldObj.getTotalWorldTime() % 10 == 0) TankIO.slot(this);
        if (kind == TRANSMITTER && enabled) MachinePower.transmit(this);
        if (!enabled || rf < kind.cost) {
            breakIssue = null;
            if (kind.sensor()) output(0);
            return;
        }
        if (--cooldown > 0) return;
        cooldown = settings.interval;
        pending = false;
        if (kind == TRANSMITTER) return;
        boolean worked = MachineActions.run(this);
        if (worked) {
            rf = Math.max(0, rf - kind.cost);
            onWork();
        }
    }
    public void onWork() {
        flash = Math.max(5, Math.min(40, settings.interval + 1));
        if (!lit) { lit = true; sync(); }
        else markDirty();
    }
    public void reconfigure() {
        cancelUse();
        breakIssue = null;
        progress = 0;
        settings.sanitize(kind);
        cooldown = 0;
        pending = false;
        cursor = 0;
        sync();
    }
    void output(int value) {
        value = Settings.clamp(value, 15);
        if (signal == value) return;
        signal = value;
        sync();
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
    }

    // A newly placed accessor is closed. Owner chooses hotbar, pack, all, or insert-only.
    public EntityPlayer onlineOwner() {
        if (worldObj == null || worldObj.isRemote || owner == null || !Balance.accessor(worldObj.provider.dimensionId)) return null;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return null;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayer p = (EntityPlayer)o;
            if (owner.equals(p.getUniqueID()) && Balance.accessor(p.dimension) && !p.isDead && p.isEntityAlive() && (!localOnly || p.dimension==worldObj.provider.dimensionId) && !(p instanceof FakePlayer)) return p;
        }
        return null;
    }
    private static boolean maps(int mode,int i) {
        if (i<0 || i>=40) return false;
        if (i>=36) return mode==5;
        return mode==1 && i<9 || mode==2 && i>=9 || mode==3 || mode==4;
    }
    private boolean visible(int i,boolean take) {
        for (int face=0;face<6;face++) {
            int mode=mapping(face);
            if ((!take || mode!=4) && maps(mode,i)) return true;
        }
        return false;
    }
    @Override public int getSizeInventory() {
        if (kind!=ACCESSOR) return slots.length;
        if (!automation() || onlineOwner()==null) return 0;
        return visible(36,false)?40:visible(0,false)||visible(9,false)?36:0;
    }
    private static ItemStack playerSlot(EntityPlayer p,int i) {
        return i<36?p.inventory.mainInventory[i]:p.inventory.armorInventory[i-36];
    }
    @Override public ItemStack getStackInSlot(int i) {
        if (kind!=ACCESSOR) return super.getStackInSlot(i);
        EntityPlayer p=visible(i,false) && automation()?onlineOwner():null;
        return p==null?null:playerSlot(p,i);
    }
    @Override public ItemStack decrStackSize(int i,int n) {
        if (kind==HOLDER) {
            ItemStack here=getStackInSlot(i);
            if (!canExtractItem(i,here,0)) return null;
            return super.decrStackSize(i,Math.min(n,here.stackSize-minimum(i)));
        }
        if (kind!=ACCESSOR) return super.decrStackSize(i,n);
        EntityPlayer p=visible(i,true) && automation()?onlineOwner():null;
        if (p==null || n<1) return null;
        ItemStack here=playerSlot(p,i);
        if (here==null) return null;
        ItemStack result=here.splitStack(Math.min(n,here.stackSize));
        if (here.stackSize==0) setInventorySlotContents(i,null);
        p.inventory.markDirty();
        return result;
    }
    @Override public void setInventorySlotContents(int i,ItemStack stack) {
        if (kind!=ACCESSOR) {super.setInventorySlotContents(i,stack);return;}
        EntityPlayer p=visible(i,false) && automation()?onlineOwner():null;
        if (p==null) return;
        ItemStack before=playerSlot(p,i);
        if (!visible(i,true) && before!=null && (!same(before,stack) || stack.stackSize<before.stackSize)) return;
        if (stack!=null && (!isItemValidForSlot(i,stack) || stack.stackSize<1 || stack.stackSize>stack.getMaxStackSize())) return;
        if (i<36) p.inventory.mainInventory[i]=stack; else p.inventory.armorInventory[i-36]=stack;
        p.inventory.markDirty();
    }
    public boolean swapInventory(EntityPlayer p) {
        if (kind != HOLDER || !canConfigure(p)) return false;
        int n = settings.mode == 1 ? 9 : 40;
        boolean changed=false;
        for (int i = 36; i < n; i++) {
            if (slots[i] != null && (slots[i].stackSize != 1 || !slots[i].getItem().isValidArmor(slots[i],39-i,p))) return false;
        }
        for (int i = 0; i < n; i++) {
            if (manualFilter && (!manual(i,playerSlot(p,i)) || playerSlot(p,i).stackSize!=minimum(i))) continue;
            changed=true;
            if (i>=36) {
                // GTNH has an extra offhand slot. Never treat it as boots or overwrite it.
                ItemStack prev=p.inventory.armorInventory[i-36];
                p.inventory.armorInventory[i-36]=slots[i];
                slots[i]=prev;
            } else {
                ItemStack prev=p.inventory.getStackInSlot(i);
                p.inventory.setInventorySlotContents(i,slots[i]);
                slots[i]=prev;
            }
        }
        if (changed) {p.inventory.markDirty();markDirty();}
        return changed;
    }

    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack == null) return false;
        if (kind == ACCESSOR) return visible(slot,false) && automation() && onlineOwner()!=null
            && (slot<36 || stack.stackSize==1 && stack.getItem().isValidArmor(stack,39-slot,onlineOwner()));
        if (!super.isItemValidForSlot(slot, stack)) return false;
        if (kind == HOLDER && slot >= 36) return stack.stackSize == 1 && stack.getItem().isValidArmor(stack,39-slot,null);
        if ((kind==CLICKER || kind==CLICKER_2) && slot==1) return stack.getItem()==net.minecraft.init.Items.arrow;
        if (kind.generator() && slot == 1 || kind == TRANSMITTER) return stack.getItem() instanceof IEnergyContainerItem;
        if (kind == GENERATOR) return TileEntityFurnace.getItemBurnTime(stack) > 0;
        if (kind.tank > 0) return FluidContainerRegistry.isContainer(stack) || stack.getItem() instanceof IFluidContainerItem;
        return true;
    }
    @Override public int[] getSlotsForFace(int side) {
        if (kind==HOLDER || kind==ACCESSOR) {
            if (side<0 || side>=6 || !automation() || (kind==HOLDER?!pipes:onlineOwner()==null)) return EMPTY;
            int[] indices=new int[40];
            int count=0;
            for (int i=0;i<40;i++) if (kind==HOLDER?samples[i]!=null:maps(mapping(side),i)) indices[count++]=i;
            return Arrays.copyOf(indices,count);
        }
        int n = getSizeInventory();
        if (n == 0) return EMPTY;
        int[] indices = new int[n];
        for (int i=0;i<n;i++) indices[i]=i;
        return indices;
    }
    @Override public boolean canInsertItem(int index, ItemStack s, int face) {
        if (!isItemValidForSlot(index,s)) return false;
        if (kind==HOLDER) return face>=0 && face<6 && pipes && automation() && same(samples[index],s);
        return kind!=ACCESSOR || maps(mapping(face),index);
     }
    @Override public boolean canExtractItem(int i, ItemStack s, int side) {
        if (kind==HOLDER) return i>=0 && i<40 && side>=0 && side<6 && pipes && automation()
                && same(samples[i],slots[i]) && same(slots[i],s) && slots[i].stackSize>minimum(i);
        if (kind==ACCESSOR) return mapping(side)!=4 && maps(mapping(side),i) && automation() && onlineOwner()!=null;
        if (kind == GENERATOR && i == 0) return TileEntityFurnace.getItemBurnTime(s) <= 0;
        return i >= 0 && i < getSizeInventory();
    }

    @Override public boolean canConnectEnergy(ForgeDirection from) { return kind.capacity > 0; }
    @Override public int getEnergyStored(ForgeDirection from) { return rf; }
    @Override public int getMaxEnergyStored(ForgeDirection from) { return kind.capacity; }
    @Override public int receiveEnergy(ForgeDirection from, int amount, boolean simulate) {
        if (kind.generator() || amount <= 0) return 0;
        int n = Math.max(0, Math.min(kind.capacity-rf, Math.min(amount, kind == TRANSMITTER ? Balance.TRANSFER.get() : 100000)));
        if (!simulate && n > 0) { rf += n; markDirty(); }
        return n;
    }
    @Override public int extractEnergy(ForgeDirection from, int max, boolean simulate) {
        if (!kind.generator() || max <= 0) return 0;
        int n = Math.min(rf, Math.min(max, kind == GENERATOR ? Balance.OUTPUT.get() : Balance.LIQUID_OUTPUT.get()));
        if (!simulate && n > 0) { rf -= n; markDirty(); }
        return n;
    }
    @Override public boolean canFill(ForgeDirection from, Fluid fluid) {
        if (fluid == null || kind.tank <= 0 || tank.getFluid() != null && tank.getFluid().getFluid() != fluid) return false;
        if (kind == FUEL_GENERATOR) return fluid instanceof Fluids.Liquid && ((Fluids.Liquid)fluid).rfPerMb > 0;
        if (kind == XP) return fluid == Fluids.TYPES.get("xp");
        if (kind == PARADOX) return fluid == Fluids.TYPES.get("time");
        return true;
    }
    @Override public boolean canDrain(ForgeDirection from, Fluid f) {
        return tank.getFluid() != null && (f == null || tank.getFluid().getFluid() == f);
    }
    @Override public int fill(ForgeDirection from, FluidStack stack, boolean commit) {
        if (stack == null || stack.amount <= 0 || !canFill(from,stack.getFluid())) return 0;
        int n = tank.fill(stack,commit);
        if (commit && n > 0) markDirty();
        return n;
    }
    @Override public FluidStack drain(ForgeDirection from, int n, boolean commit) {
        if (n <= 0) return null;
        FluidStack drained = tank.drain(n,commit);
        if (commit && drained != null) markDirty();
        return drained;
    }
    @Override public FluidStack drain(ForgeDirection from, FluidStack stack, boolean commit) {
        return stack == null || !stack.isFluidEqual(tank.getFluid()) ? null : drain(from,stack.amount,commit);
    }
    @Override public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return kind.tank <= 0 ? new FluidTankInfo[0] : new FluidTankInfo[]{ tank.getInfo() };
    }

    @Override protected void writeView(NBTTagCompound n) {
        n.setString("type",kind.name());
        if (kind==HOLDER && settings.displayPlayer && worldObj!=null && !worldObj.isRemote) {
            updateAppearance();
            NBTTagCompound visible=new NBTTagCompound();
            visible.setInteger("skin",skinEntity);
            for (int i=0;i<5;i++) if (appearance[i]!=null)
                visible.setTag("slot"+i,appearance[i].writeToNBT(new NBTTagCompound()));
            n.setTag("appearance",visible);
        }
        if (kind.swapper() && settings.showArea && partner.length==4 && worldObj!=null
                && partner[0]==worldObj.provider.dimensionId) n.setIntArray("areaPeer",partner.clone());
        n.setBoolean("lit",lit);
        n.setInteger("signal",signal);
        n.setTag("settings",settings.save(false));
    }
    @Override protected void readView(NBTTagCompound n) {
        MachineKind type = kind;
        try { type = valueOf(n.getString("type")); } catch (IllegalArgumentException ignored) {}
        if (kind != type) setup(type);
        if (kind==HOLDER) {
            NBTTagCompound visible=n.getCompoundTag("appearance");
            skinEntity=visible.hasKey("skin")?visible.getInteger("skin"):-1;
            for (int i=0;i<5;i++) appearance[i]=ItemStack.loadItemStackFromNBT(visible.getCompoundTag("slot"+i));
        }
        partner=n.getIntArray("areaPeer").clone();
        lit = n.getBoolean("lit");
        signal = Settings.clamp(n.getInteger("signal"),15);
        settings.load(kind,n.getCompoundTag("settings"),false);
    }
    @Override public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        writeView(n);
        n.removeTag("appearance");
        n.setTag("settings",settings.save(true));
        if (kind == COLLECTOR && !legacyCollector) n.setBoolean("attachedByFace", true);
        n.setBoolean("ownerOnly",settings.ownerOnly);
        if (kind==HOLDER) {
            n.setBoolean("pipes",pipes);
            n.setBoolean("manualFilter",manualFilter);
            for (int i=0;i<40;i++) if (samples[i]!=null) n.setTag("sample"+i,samples[i].writeToNBT(new NBTTagCompound()));
        }
        if (kind==ACCESSOR) {n.setIntArray("faces",faces.clone());n.setBoolean("localOnly",localOnly);}
        n.setInteger("rf",rf);
        n.setInteger("burn",burning);
        n.setInteger("multiplier",burnMultiplier);
        n.setInteger("cursor",cursor);
        n.setInteger("cooldown",cooldown);
        n.setBoolean("powered",lastPowered);
        n.setBoolean("pending",pending);
        n.setTag("tank",tank.writeToNBT(new NBTTagCompound()));
        if (owner != null) n.setString("owner",owner.toString());
        if (partner.length == 4) n.setIntArray("partner",partner.clone());
        if (snapshot != null) n.setTag("snapshot",snapshot.copy());
        n.setInteger("restoring",restoring);
        n.setInteger("delay",restorationDelay);
        n.setInteger("instability",instability);
        n.setInteger("vent",vent);
    }
    @Override public void readFromNBT(NBTTagCompound n) {
        readView(n);
        super.readFromNBT(n);
        settings.load(kind,n.getCompoundTag("settings"),true);
        if (kind==HOLDER) {
            pipes=n.getBoolean("pipes");
            manualFilter=n.getBoolean("manualFilter");
            for (int i=0;i<40;i++) samples[i]=ItemStack.loadItemStackFromNBT(n.getCompoundTag("sample"+i));
        }
        if (kind==ACCESSOR) {
            int[] data=n.getIntArray("faces");
            for (int i=0;i<6;i++) faces[i]=data.length==6?Settings.clamp(data[i],6):0;
            localOnly=n.getBoolean("localOnly");
        }
        legacyCollector = kind == COLLECTOR && !n.getBoolean("attachedByFace");
        settings.ownerOnly = !n.hasKey("ownerOnly") || n.getBoolean("ownerOnly");
        rf = Settings.clamp(n.getInteger("rf"),kind.capacity);
        burning = Math.max(0,n.getInteger("burn"));
        burnMultiplier = Math.max(1, Settings.clamp(n.getInteger("multiplier"),16));
        cursor = Math.max(0,n.getInteger("cursor"));
        cooldown = Settings.clamp(n.getInteger("cooldown"), Settings.MAX_INTERVAL);
        lastPowered = n.getBoolean("powered");
        pending = n.getBoolean("pending");
        flash = lit ? 5 : 0;
        tank = new FluidTank(kind.tank);
        FluidStack f = FluidStack.loadFluidStackFromNBT(n.getCompoundTag("tank"));
        if (f != null && canFill(ForgeDirection.UNKNOWN,f.getFluid())) tank.fill(f,true);
        try { owner = UUID.fromString(n.getString("owner")); } catch (IllegalArgumentException ex) { owner = null; }
        partner = n.getIntArray("partner").clone();
        restoring = Settings.clamp(n.getInteger("restoring"),1400);
        restorationDelay = Settings.clamp(n.getInteger("delay"),10);
        instability = Settings.clamp(n.getInteger("instability"),Paradox.LIMIT);
        vent = Settings.clamp(n.getInteger("vent"),Paradox.COOLDOWN);
        NBTTagCompound raw = n.getCompoundTag("snapshot");
        snapshot = kind==PARADOX ? Paradox.sanitize(raw) : null;
        // A filtered list changes cursor indices. Never resume against a different cell.
        if (kind==PARADOX && (snapshot==null || Paradox.count(this)!=raw.getTagList("cells",10).tagCount()
                || cursor>Paradox.count(this)-restoring)) {
            restoring=cursor=restorationDelay=0;
        }
    }
}
