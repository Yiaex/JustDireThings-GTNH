package dev.jdtgtnh.machine;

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
    public UUID owner;
    public int rf, signal, cursor, burning, burnMultiplier = 1;
    public boolean lit;
    public transient FakePlayer actor;
    transient int targetX, targetY, targetZ, targetState;
    transient float progress;
    transient String breakIssue;
    public String breakIssue() { return breakIssue; }
    public int[] partner = new int[0];
    public NBTTagCompound snapshot;
    public int restoring, restorationDelay, instability, vent;
    private boolean lastPowered, pending, legacyCollector;
    private int cooldown, flash;
    private long lastSwap = Long.MIN_VALUE;
    private static final int[] EMPTY = new int[0];

    public MachineTile() { this(CLICKER); }
    public MachineTile(MachineKind type) {
        super(type.slots);
        setup(type);
    }
    private void setup(MachineKind type) {
        kind = type;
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
        return settings.showArea ? area().union(super.getRenderBoundingBox()) : super.getRenderBoundingBox();
    }
    public boolean isOwner(EntityPlayer p) { return p != null && (owner == null || owner.equals(p.getUniqueID())); }
    public boolean canConfigure(EntityPlayer p) {
        if (p == null || p instanceof FakePlayer || !isUseableByPlayer(p)) return false;
        if ((kind == ACCESSOR || kind == HOLDER || kind == PARADOX || kind.swapper() || kind == XP) && !isOwner(p)) return false;
        return worldObj.isRemote || worldObj.canMineBlock(p,xCoord,yCoord,zCoord) && p.canPlayerEdit(xCoord,yCoord,zCoord,1,p.getHeldItem());
    }

    public int[] address() { return new int[]{worldObj.provider.dimensionId, xCoord, yCoord, zCoord}; }
    public static MachineTile resolve(int[] pos) {
        if (pos == null || pos.length != 4) return null;
        World w = DimensionManager.getWorld(pos[0]);
        return w != null && WorldAccess.loaded(w,pos[1],pos[2],pos[3]) ? MachineBlock.at(w,pos[1],pos[2],pos[3]) : null;
    }
    public boolean link(MachineTile other) {
        if (other == null || other == this || other.kind != kind || !kind.swapper()) return false;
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
        markDirty();
    }
    boolean swapAllowed(MachineTile other) {
        return other != null && other != this && other.kind == kind && Arrays.equals(other.partner,address())
            && lastSwap != worldObj.getTotalWorldTime() && other.lastSwap != other.worldObj.getTotalWorldTime();
    }
    void swapped() { lastSwap = worldObj.getTotalWorldTime(); }

    @Override public void updateEntity() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || kind == HOLDER || kind == ACCESSOR) return;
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
        if (worldObj == null || worldObj.isRemote || owner == null) return null;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return null;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayer p = (EntityPlayer)o;
            if (owner.equals(p.getUniqueID()) && !p.isDead && !(p instanceof FakePlayer)) return p;
        }
        return null;
    }
    private boolean visible(int i) {
        return i >= 0 && i < 36 && (settings.mode == 1 && i < 9 || settings.mode == 2 && i >= 9 || settings.mode >= 3);
    }
    @Override public int getSizeInventory() { return kind == ACCESSOR && settings.mode != 0 && onlineOwner() != null ? 36 : slots.length; }
    @Override public ItemStack getStackInSlot(int i) {
        if (kind != ACCESSOR) return super.getStackInSlot(i);
        EntityPlayer p = visible(i) ? onlineOwner() : null;
        return p == null ? null : p.inventory.getStackInSlot(i);
    }
    @Override public ItemStack decrStackSize(int i, int n) {
        if (kind != ACCESSOR) return super.decrStackSize(i,n);
        EntityPlayer p = visible(i) && settings.mode != 4 ? onlineOwner() : null;
        if (p == null || n < 1) return null;
        ItemStack result = p.inventory.decrStackSize(i,n);
        p.inventory.markDirty();
        return result;
    }
    @Override public void setInventorySlotContents(int i, ItemStack stack) {
        if (kind != ACCESSOR) { super.setInventorySlotContents(i,stack); return; }
        EntityPlayer p = visible(i) ? onlineOwner() : null;
        if (p == null) return;
        ItemStack before = p.inventory.getStackInSlot(i);
        if (settings.mode == 4 && before != null && (!same(before,stack) || stack.stackSize < before.stackSize)) return;
        if (stack != null && (stack.stackSize < 1 || stack.stackSize > stack.getMaxStackSize())) return;
        p.inventory.setInventorySlotContents(i,stack);
        p.inventory.markDirty();
    }
    public boolean swapInventory(EntityPlayer p) {
        if (kind != HOLDER || !canConfigure(p)) return false;
        int n = settings.mode == 1 ? 9 : 40;
        for (int i = 36; i < n; i++) {
            if (slots[i] != null && (slots[i].stackSize != 1 || !slots[i].getItem().isValidArmor(slots[i],39-i,p))) return false;
        }
        for (int i = 0; i < n; i++) {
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
        p.inventory.markDirty();
        markDirty();
        return true;
    }

    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack == null) return false;
        if (kind == ACCESSOR) return visible(slot) && onlineOwner() != null;
        if (!super.isItemValidForSlot(slot, stack)) return false;
        if (kind == HOLDER && slot >= 36) return stack.stackSize == 1 && stack.getItem().isValidArmor(stack,39-slot,null);
        if (kind.generator() && slot == 1 || kind == TRANSMITTER) return stack.getItem() instanceof IEnergyContainerItem;
        if (kind == GENERATOR) return TileEntityFurnace.getItemBurnTime(stack) > 0;
        if (kind.tank > 0) return FluidContainerRegistry.isContainer(stack) || stack.getItem() instanceof IFluidContainerItem;
        return true;
    }
    @Override public int[] getSlotsForFace(int side) {
        if (kind == HOLDER) return EMPTY;
        int n = getSizeInventory();
        if (n == 0) return EMPTY;
        int[] indices = new int[n];
        for (int i=0;i<n;i++) indices[i]=i;
        return indices;
    }
    @Override public boolean canInsertItem(int index, ItemStack s, int face) { return kind != HOLDER && isItemValidForSlot(index,s); }
    @Override public boolean canExtractItem(int i, ItemStack s, int side) {
        if (kind == HOLDER || kind == ACCESSOR && (settings.mode == 4 || !visible(i))) return false;
        if (kind == GENERATOR && i == 0) return TileEntityFurnace.getItemBurnTime(s) <= 0;
        return i >= 0 && i < getSizeInventory();
    }

    @Override public boolean canConnectEnergy(ForgeDirection from) { return kind.capacity > 0; }
    @Override public int getEnergyStored(ForgeDirection from) { return rf; }
    @Override public int getMaxEnergyStored(ForgeDirection from) { return kind.capacity; }
    @Override public int receiveEnergy(ForgeDirection from, int amount, boolean simulate) {
        if (kind.generator() || amount <= 0) return 0;
        int n = Math.max(0, Math.min(kind.capacity-rf, Math.min(amount, kind == TRANSMITTER ? 1000 : 100000)));
        if (!simulate && n > 0) { rf += n; markDirty(); }
        return n;
    }
    @Override public int extractEnergy(ForgeDirection from, int max, boolean simulate) {
        if (!kind.generator() || max <= 0) return 0;
        int n = Math.min(rf, Math.min(max, kind == GENERATOR ? 1000 : 5000));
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
        n.setBoolean("lit",lit);
        n.setInteger("signal",signal);
        n.setTag("settings",settings.save(false));
    }
    @Override protected void readView(NBTTagCompound n) {
        MachineKind type = kind;
        try { type = valueOf(n.getString("type")); } catch (IllegalArgumentException ignored) {}
        if (kind != type) setup(type);
        lit = n.getBoolean("lit");
        signal = Settings.clamp(n.getInteger("signal"),15);
        settings.load(kind,n.getCompoundTag("settings"),false);
    }
    @Override public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        writeView(n);
        n.setTag("settings",settings.save(true));
        if (kind == COLLECTOR && !legacyCollector) n.setBoolean("attachedByFace", true);
        n.setBoolean("ownerOnly",settings.ownerOnly);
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
        vent = Settings.clamp(n.getInteger("vent"),1200);
        snapshot = n.hasKey("snapshot",10) ? (NBTTagCompound)n.getCompoundTag("snapshot").copy() : null;
    }
}
