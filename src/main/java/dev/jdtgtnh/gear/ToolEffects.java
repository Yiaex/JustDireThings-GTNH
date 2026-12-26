package dev.jdtgtnh.gear;

import dev.jdtgtnh.world.Claims;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.jdtgtnh.goo.ClusterBlock;
import dev.jdtgtnh.world.Harvest;
import dev.jdtgtnh.world.InventoryTile;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import gregtech.common.blocks.GTBlockOre;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.OreDictionary;
import static dev.jdtgtnh.gear.Ability.*;

public final class ToolEffects {
    private static final String DEST="JdtDestination";
    private static final Ability[] AIR_ACTIONS={LAWNMOWER,ORESCANNER,MOBSCANNER,OREXRAY,GLOWING};
    private static final Map<Long,Boolean> ORES=new ConcurrentHashMap<>();
    private final Map<EntityPlayerMP,Dig> pending=new IdentityHashMap<>();
    private boolean harvesting;

    public static boolean isOre(Block b,int meta) {
        if (b instanceof BlockOre || b instanceof BlockRedstoneOre || b instanceof GTBlockOre || b instanceof ClusterBlock) return true;
        if (b==Blocks.air || b==Blocks.stone || b==Blocks.netherrack || b==Blocks.dirt || b==Blocks.end_stone
                || b.getMaterial().isLiquid()) return false;
        long key=((long)Block.getIdFromBlock(b)<<32)|(meta&0xffffffffL);
        Boolean cached=ORES.get(key);
        if (cached!=null) return cached;
        boolean ore=false;
        if (Item.getItemFromBlock(b)!=null) {
            for (int id:OreDictionary.getOreIDs(new ItemStack(b,1,meta))) {
                String name=OreDictionary.getOreName(id);
                if (name.startsWith("ore") && name.length()>3 && Character.isUpperCase(name.charAt(3))) {ore=true;break;}
            }
        }
        ORES.put(key,ore);
        return ore;
    }
    // GTNH 2.9.2 stores the material, stone, size and natural flag in extended metadata.
    // Do not truncate to the vanilla nibble or use the legacy migration tile.
    private static int vein(World w,Block b,int x,int y,int z) {
        return w.getBlockMetadata(x,y,z);
    }
    private static int instantCost(ItemStack s,float hardness) {
        int eff=EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId,s);
        int cost=(int)Math.max(250,Math.min(5000000,250L*(int)hardness));
        return cost-cost*Math.min(eff,9)/10;
    }
    @SubscribeEvent(priority=EventPriority.LOW) public void speed(PlayerEvent.BreakSpeed e) {
        ItemStack s=e.entityPlayer.getHeldItem();
        if (e.y<0 || e.newSpeed<=0 || !Abilities.active(s,INSTABREAK)) return;
        float hardness=e.block.getBlockHardness(e.entityPlayer.worldObj,e.x,e.y,e.z);
        if (hardness>0 && Abilities.pay(s,e.entityPlayer,2,instantCost(s,hardness)+50,true))
            e.newSpeed=Math.max(e.newSpeed,hardness*110);
    }

    /** The initial block still goes through the pack's normal harvest path. */
    @SubscribeEvent(priority=EventPriority.LOWEST) public void before(BlockEvent.BreakEvent e) {
        if (harvesting || e.world.isRemote || !(e.getPlayer() instanceof EntityPlayerMP) || e.getPlayer() instanceof FakePlayer
                || e.getPlayer().capabilities.isCreativeMode) return;
        EntityPlayerMP p=(EntityPlayerMP)e.getPlayer();
        ItemStack s=p.getHeldItem();
        if (!Gear.enabled(s) || !(s.getItem() instanceof Gear.Tool) || !e.block.canHarvestBlock(p,e.blockMetadata)) return;
        boolean instant=Abilities.active(s,INSTABREAK);
        if (!instant && !Abilities.active(s,HAMMER) && !Abilities.active(s,OREMINER)
            && !Abilities.active(s,TREEFELLER) && !Abilities.active(s,SKYSWEEPER)) return;
        pending.put(p,new Dig(p,s,e));
    }
    @SubscribeEvent public void flush(TickEvent.ServerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || pending.isEmpty()) return;
        List<Dig> jobs=new ArrayList<>(pending.values());
        pending.clear();
        harvesting=true;
        try {
            for (Dig job:jobs) job.mine();
        } finally {harvesting=false;}
    }
    private static final class Dig {
        final World w;
        final ItemStack s;
        final EntityPlayerMP p;
        final ChunkCoordinates start;
        final int limit,meta,variant,axis;
        final Block original;
        final boolean tree;
        final float hardness;
        Dig(EntityPlayerMP p,ItemStack s,BlockEvent.BreakEvent e) {
            this.p=p;this.s=s;
            w=p.worldObj;original=e.block;
            start=new ChunkCoordinates(e.x,e.y,e.z);
            meta=e.blockMetadata;
            variant=vein(w,original,e.x,e.y,e.z);
            hardness=original.getBlockHardness(w,e.x,e.y,e.z);
            tree=original.isWood(w,e.x,e.y,e.z);
            limit=64*Gear.tier(s.getItem());
            Vec3 v=p.getLookVec();
            axis=Math.abs(v.yCoord)>0.7?1:Math.abs(v.xCoord)>Math.abs(v.zCoord)?0:2;
        }
        void mine() {
            int x=start.posX,y=start.posY,z=start.posZ;
            if (!p.isEntityAlive() || p.getHeldItem()!=s || w!=p.worldObj || !WorldAccess.loaded(w,x,y,z)
                || !w.isAirBlock(x,y,z) || p.getDistanceSq(x+0.5,y+0.5,z+0.5)>100) return;
            boolean instant=Abilities.active(s,INSTABREAK) && Abilities.pay(s,p,2,instantCost(s,hardness),false);
            Set<ChunkCoordinates> group=new LinkedHashSet<>();
            group.add(start);
            if (variant>=0 && (tree && Abilities.active(s,TREEFELLER) || isOre(original,meta) && Abilities.active(s,OREMINER)))
                connected(w,original,variant,limit,group);
            int r=Abilities.level(s,HAMMER);
            if (r>0) for (int i=-r;i<=r;i++) for(int j=-r;j<=r;j++) {
                group.add(new ChunkCoordinates(x+(axis==0?0:i),y+(axis==1?0:axis==0?i:j),z+(axis==2?0:j)));
            }
            if (Abilities.active(s,SKYSWEEPER)) {
                for (ChunkCoordinates c:new ArrayList<>(group)) {
                    for (int yy=c.posY+1;group.size()<limit && WorldAccess.loaded(w,c.posX,yy,c.posZ);yy++) {
                        if (!(w.getBlock(c.posX,yy,c.posZ) instanceof BlockFalling)) break;
                        group.add(new ChunkCoordinates(c.posX,yy,c.posZ));
                    }
                }
            }
            group.remove(start);
            int count=1;
            for (ChunkCoordinates pos:group) {
                if (p.getHeldItem()!=s || count>=limit || !Abilities.pay(s,p,1,50,true)) break;
                int bx=pos.posX,by=pos.posY,bz=pos.posZ;
                if (!WorldAccess.loaded(w,bx,by,bz) || !w.canMineBlock(p,bx,by,bz) || !p.canPlayerEdit(bx,by,bz,1,s)) continue;
                Block b=w.getBlock(bx,by,bz);
                int m=w.getBlockMetadata(bx,by,bz);
                float h=b.getBlockHardness(w,bx,by,bz);
                if (h<0 || b.getMaterial().isLiquid() || b.isAir(w,bx,by,bz)
                    || !(b instanceof GTBlockOre) && (b.hasTileEntity(m) || w.getTileEntity(bx,by,bz)!=null)
                    || !b.canHarvestBlock(p,m) || !(b instanceof BlockFalling) && s.getItem().getDigSpeed(s,b,m)<=1) continue;
                int cost=instant?instantCost(s,h):0;
                if (instant && !Abilities.pay(s,p,2,cost+50,true)) break;
                if (p.theItemInWorldManager.tryHarvestBlock(bx,by,bz)) {
                    count++;
                    if (instant) Abilities.pay(s,p,2,cost,false);
                }
            }
        }
    }
    private static void connected(World w,Block b,int variant,int max,Set<ChunkCoordinates> group) {
        Deque<ChunkCoordinates> open=new ArrayDeque<>(group);
        while (!open.isEmpty() && group.size()<max) {
            ChunkCoordinates c=open.poll();
            for (int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) for (int k=-1;k<=1;k++) {
                int x=c.posX+i,y=c.posY+j,z=c.posZ+k;
                if (!WorldAccess.loaded(w,x,y,z) || w.getBlock(x,y,z)!=b || vein(w,b,x,y,z)!=variant) continue;
                ChunkCoordinates q=new ChunkCoordinates(x,y,z);
                if (group.add(q)) open.add(q);
                if (group.size()>=max) return;
            }
        }
    }
    public static boolean clear(EntityPlayer p,ItemStack s,Ability a) {
        World w=p.worldObj;
        if (w.isRemote || p.getHeldItem()!=s || !Abilities.active(s,a)) return false;
        Set<ChunkCoordinates> group=new LinkedHashSet<>();
        if (a==LEAFBREAKER) {
            MovingObjectPosition h=dev.jdtgtnh.item.MotionWand.trace(p,5);
            if (h==null) return false;
            int x=h.blockX,y=h.blockY,z=h.blockZ;
            Block b=w.getBlock(x,y,z);
            if (!b.isLeaves(w,x,y,z))return false;
            group.add(new ChunkCoordinates(x,y,z));
            connected(w,b,w.getBlockMetadata(x,y,z),Gear.tier(s.getItem())*64,group);
        } else if (a==LAWNMOWER) {
            int x=MathHelper.floor_double(p.posX),y=MathHelper.floor_double(p.posY),z=MathHelper.floor_double(p.posZ);
            for(int i=x-5;i<=x+5;i++) for(int j=y-2;j<=y+2;j++) for(int k=z-5;k<=z+5;k++) {
                if (!WorldAccess.loaded(w,i,j,k) || group.size()>=64)continue;
                Block b=w.getBlock(i,j,k);
                if (b==Blocks.tallgrass || b==Blocks.deadbush || b==Blocks.double_plant && (w.getBlockMetadata(i,j,k)&7)==2)
                    group.add(new ChunkCoordinates(i,j,k));
            }
        }
        boolean changed=false;
        for (ChunkCoordinates q:group) {
            if (p.getHeldItem()!=s || !Abilities.use(s,p,a,true)) break;
            if (Harvest.breakOne(p,w,q.posX,q.posY,q.posZ,true)) {
                changed=true;
                if (w.rand.nextInt(10)==0) Abilities.use(s,p,a,false);
            }
        }
        return changed;
    }

    @SubscribeEvent(priority=EventPriority.LOW) public void use(PlayerInteractEvent e) {
        EntityPlayer p=e.entityPlayer;
        ItemStack s=p.getHeldItem();
        if (!Gear.isTool(s) || p instanceof FakePlayer || !Gear.enabled(s) || p.capabilities.isCreativeMode && e.action==PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) return;
        if (e.action==PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && p.isSneaking() && Abilities.active(s,DROPTELEPORT)) {
            TileEntity target=e.world.getTileEntity(e.x,e.y,e.z);
            if (!(target instanceof IInventory) || target.isInvalid() || e.face<0 || e.face>=6
                    || !((IInventory)target).isUseableByPlayer(p)
                    || target instanceof ISidedInventory && ((ISidedInventory)target).getSlotsForFace(e.face).length==0
                    || !e.world.canMineBlock(p,e.x,e.y,e.z) || !Claims.permits(e.world,e.x,e.y,e.z,p.getUniqueID())) return;
            e.setCanceled(true);
            if (e.world.isRemote) return;
            NBTTagCompound loc=Travel.position(e.world,e.x,e.y,e.z);
            loc.setInteger("side",e.face);
            loc.setString("block",String.valueOf(net.minecraft.block.Block.blockRegistry.getNameForObject(target.getBlockType())));
            loc.setString("owner",p.getUniqueID().toString());
            NBTTagCompound n=Abilities.tag(s);
            if (loc.equals(n.getCompoundTag(DEST))) {
                n.removeTag(DEST);
                GearEffects.message(p,"unlinked");
            } else {
                n.setTag(DEST,loc);
                GearEffects.message(p,"destination",Travel.display(loc));
            }
        } else if (e.action==PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && Abilities.active(s,LEAFBREAKER)
                && e.world.getBlock(e.x,e.y,e.z).isLeaves(e.world,e.x,e.y,e.z)) {
            e.setCanceled(true);
            if (!e.world.isRemote) clear(p,s,LEAFBREAKER);
        } else if (e.action==PlayerInteractEvent.Action.RIGHT_CLICK_AIR && !p.isSneaking()
                && !e.world.isRemote && !(s.getItem() instanceof Gear.Bow)) {
            // A fully upgraded paxel has several actions. A binding takes precedence
            // even if an earlier ability in the list (e.g. the lawn mower) is enabled.
            Ability bound=Abilities.bound(s),first=null;
            for (Ability a:AIR_ACTIONS) {
                if (!Abilities.active(s,a)) continue;
                if (bound==a) {GearEffects.invoke(p,s,a);return;}
                if (first==null) first=a;
            }
            if (first!=null) GearEffects.invoke(p,s,first);
        }
    }
    static IInventory destination(EntityPlayer p,ItemStack s) {
        if (!Abilities.active(s,DROPTELEPORT) || !s.hasTagCompound())return null;
        NBTTagCompound loc=s.getTagCompound().getCompoundTag(DEST);
        if (!p.getUniqueID().toString().equals(loc.getString("owner"))) return null;
        World w=Travel.loaded(loc);
        if (w==null) return null;
        int x=(int)loc.getDouble("x"),y=(int)loc.getDouble("y"),z=(int)loc.getDouble("z");
        TileEntity tile=w.getTileEntity(x,y,z);
        if (loc.hasKey("block") && (tile==null || !loc.getString("block").equals(net.minecraft.block.Block.blockRegistry.getNameForObject(tile.getBlockType())))) return null;
        if (tile instanceof dev.jdtgtnh.machine.MachineTile && !((dev.jdtgtnh.machine.MachineTile)tile).isOwner(p)) return null;
        return tile instanceof IInventory && !tile.isInvalid() && Claims.permits(w,x,y,z,p.getUniqueID()) && w.canMineBlock(p,x,y,z)?(IInventory)tile:null;
    }
    static ItemStack process(EntityPlayer p,ItemStack tool,ItemStack in,Ability heat,IInventory dest) {
        if (in==null || in.stackSize<=0) return null;
        ItemStack out=in;
        if (Abilities.use(tool,p,heat,true)) {
            ItemStack next=FurnaceRecipes.instance().getSmeltingResult(in);
            if (next!=null && next.stackSize>0 && (long)next.stackSize*in.stackSize<=next.getMaxStackSize()
                    && Abilities.use(tool,p,heat,false)) {
                GearEffects.spark(p,tool,heat);
                out=next.copy();
                out.stackSize*=in.stackSize;
            }
        }
        if (dest!=null && Abilities.use(tool,p,DROPTELEPORT,true)) {
            NBTTagCompound loc=tool.getTagCompound().getCompoundTag(DEST);
            int side=loc.hasKey("side")?loc.getInteger("side"):1;
            if (side<0 || side>=6) return out;
            ItemStack rest=dev.jdtgtnh.machine.MachineActions.insert(dest,out,side);
            if (rest==null || rest.stackSize<out.stackSize) Abilities.use(tool,p,DROPTELEPORT,false);
            return rest;
        }
        return out;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void drops(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p=e.harvester;
        if (e.world.isRemote || p==null || p instanceof FakePlayer || !Gear.isTool(p.getHeldItem()))return;
        ItemStack s=p.getHeldItem();
        IInventory dest=destination(p,s);
        if (dest==null && !Abilities.active(s,SMELTER))return;
        ListIterator<ItemStack> it=e.drops.listIterator();
        while (it.hasNext()) {
            ItemStack in=it.next();
            if (e.dropChance<1 && e.world.rand.nextFloat()>=e.dropChance) {it.remove();continue;}
            ItemStack rest=process(p,s,in,SMELTER,dest);
            if (rest==null) it.remove();else it.set(rest);
        }
        e.dropChance=1;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void kills(LivingDropsEvent e) {
        if (!(e.source.getEntity() instanceof EntityPlayer) || e.entityLiving.worldObj.isRemote) return;
        EntityPlayer p=(EntityPlayer)e.source.getEntity();
        ItemStack s=p.getHeldItem();
        if (!Gear.isTool(s) || e.entityLiving instanceof EntityPlayer || p instanceof FakePlayer)return;
        IInventory dest=destination(p,s);
        if (dest==null && !Abilities.active(s,SMOKER)) return;
        Iterator<EntityItem> it=e.drops.iterator();
        while (it.hasNext()) {
            EntityItem drop=it.next();
            ItemStack rest=process(p,s,drop.getEntityItem(),SMOKER,dest);
            if (rest==null) it.remove(); else drop.setEntityItemStack(rest);
        }
    }
}
