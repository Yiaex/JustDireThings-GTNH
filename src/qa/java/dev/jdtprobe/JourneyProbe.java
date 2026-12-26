package dev.jdtprobe;

import static dev.jdtprobe.WorldProbe.*;

import cpw.mods.fml.common.registry.GameRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.recipe.Crafting;
import dev.jdtgtnh.recipe.Transformations;
import dev.jdtgtnh.time.Crystals;
import dev.jdtgtnh.world.Travel;
import gregtech.api.enums.Materials;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.*;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/**
 * Isolated JDT-only survival route. GTNH inputs and access to dimensions are fixtures.
 * No JDT products are issued, no direct writes of crops/ores/seeds, no tick injection.
 * A staging ledger stands in for a chest, including for the workbench and furnace slots.
 */
final class JourneyProbe {
    static final int LANES=4, Y=188;
    static final String TYPE="RWG2_CONTINENTS";
    static final int[][] FACES={{1,0},{0,1},{-1,0},{0,-1}};
    static final String[] FEEDS={"sugar","wart","pearl","soulsand"};
    static WorldSettings settings() {
        WorldType type=WorldType.parseWorldType(TYPE);
        if (type==null) throw new IllegalStateException(TYPE);
        return new WorldSettings(5821L,WorldSettings.getGameTypeById(0),true,false,type);
    }

    private final EntityPlayerMP p;
    private final WorldProbe probe;
    private final WorldServer surface;
    private final List<ItemStack> chest=new ArrayList<>();
    private final List<ForgeChunkManager.Ticket> tickets=new ArrayList<>();
    private final List<ChunkCoordinates> natural=new ArrayList<>();
    private final Block source=GameRegistry.findBlock("etfuturum","budding_amethyst");
    private final Block seed=Content.blocks.get("time_crystal_budding_block");
    private final int[] placed=new int[4], harvest=new int[4], smelt=new int[4], meals=new int[4];
    private final int[] stage=new int[LANES], faces=new int[LANES*6];
    private final MachineTile[][] stations=new MachineTile[3][LANES];
    private final ItemStack steel=steelPick();
    private final int x,z;
    private int t, batch, count, since, lane, resets, ticks, cx, cz;
    private String phase="find";
    private WorldServer world;
    private ItemStack tool;
    private final ItemStack[] wrenches=new ItemStack[LANES];

    JourneyProbe(WorldProbe probe,WorldServer w,EntityPlayerMP p) {
        this.probe=probe; this.p=p; this.surface=world=w;
        ChunkCoordinates spawn=w.getSpawnPoint();
        x=(spawn.posX&~15)+8;
        z=(spawn.posZ&~15)+8;
        check(w.getWorldInfo().getTerrainType().getWorldTypeName().equals(TYPE) && survival()
            && !PortConfig.useAmethystSubstitute && source!=null && Transformations.find(source,0).to==seed,
            "new survival "+TYPE+" seed="+w.getSeed()+" spawn="+x+","+z+" natural mother recipe");
        for (ItemStack i:p.inventory.mainInventory) if (i!=null && local(i)) throw new AssertionError("Unexpected JDT starter kit");
        p.inventory.currentItem=0;
        if (p.getHeldItem()!=null) {
            int slot=p.inventory.getFirstEmptyStack();
            if (slot<0) throw new AssertionError("starting inventory full");
            p.inventory.setInventorySlotContents(slot,p.inventory.decrStackSize(0,p.getHeldItem().stackSize));
        }
        Arrays.fill(stage,-1);
        log("BEGIN external GTNH inputs, work platforms, chunk tickets and dimension travel supplied");
    }
    private boolean survival() {
        return p.isEntityAlive() && !p.capabilities.isCreativeMode && !p.capabilities.allowFlying
            && p.theItemInWorldManager.getGameType()==WorldSettings.getGameTypeById(0);
    }
    private void log(String s) {out.println("JOURNEY "+s+" tick="+ticks);out.flush();}
    private void check(boolean b,String s) {
        test(b,"Journey "+s);
        if (!b) throw new AssertionError(phase+" @"+ticks+" "+s);
    }
    private void go(String s) {phase=s;since=ticks;log("STEP "+s);}
    private static String id(ItemStack i) {return Item.itemRegistry.getNameForObject(i.getItem());}
    private static boolean local(ItemStack i) {return id(i).startsWith("justdirethings:");}
    private ItemStack supply(ItemStack i) {
        if (i==null || local(i)) throw new AssertionError("fixture cannot issue JDT items "+i);
        log("SUPPLY "+id(i)+":"+i.getMetadata()+" x"+i.stackSize);
        return i;
    }
    private void store(ItemStack i) {
        if (i==null || i.stackSize<=0 || !local(i)) throw new AssertionError("invalid product "+i);
        chest.add(i);
    }
    private int stock(Item item,int meta) {
        int n=0;
        for (ItemStack i:chest) if (i.getItem()==item && i.getMetadata()==meta) n+=i.stackSize;
        return n;
    }
    private ItemStack take(Item item,int meta) {
        for (int j=0;j<chest.size();j++) {
            ItemStack i=chest.get(j);
            if (i.getItem()!=item || i.getMetadata()!=meta) continue;
            if (i.stackSize==1) return chest.remove(j);
            return i.splitStack(1);
        }
        throw new AssertionError("no earned "+Item.itemRegistry.getNameForObject(item)+":"+meta);
    }
    private void craft(String recipe) {
        Object r=Crafting.REGISTERED.get(recipe);
        boolean shaped=r instanceof ShapedOreRecipe;
        Object[] ingredients=shaped ? ((ShapedOreRecipe)r).getInput() : ((ShapelessOreRecipe)r).getInput().toArray();
        InventoryCrafting table=grid();
        StringBuilder materials=new StringBuilder();
        for (int i=0;i<ingredients.length;i++) {
            if (ingredients[i]==null) continue;
            ItemStack input=use(ingredients[i]);
            if (recipe.startsWith("gooblock_tier")) {
                if (i==0 || i==2) input=PLATE[t].getPlates(1);
                if (i==1) input=LOGIC[t].get(1);
            } else if (recipe.startsWith("feed_") && i==0) input=PLATE[t].getPlates(1);
            if (local(input)) input=take(input.getItem(),input.getMetadata());
            else input=supply(input);
            if (input.stackSize!=1) throw new AssertionError("input size "+input);
            materials.append(id(input)).append(':').append(input.getMetadata()).append(' ');
            table.setInventorySlotContents(i,input);
        }
        ItemStack product=consumeGrid(world,p,table);
        check(matches(product,Crafting.REGISTERED.get(recipe).getRecipeOutput()),"craft "+recipe+" in survival "+product);
        log("CRAFT "+recipe+" x"+product.stackSize+" <- "+materials);
        for (int i=0;i<9;i++) {
            ItemStack left=table.getStackInSlot(i);
            if (left!=null && left.getItem()!=Items.glass_bottle) throw new AssertionError("unspent "+left);
        }
        store(product);
    }
    private void equip(ItemStack i) {p.inventory.setInventorySlotContents(0,i);}
    private void place(ItemStack stack,int a,int b,int c) {
        if (!world.isAirBlock(a,b,c)) throw new AssertionError("occupied "+a+" "+b+" "+c);
        equip(stack);
        Block expected=Block.getBlockFromItem(stack.getItem());
        boolean placed=stack.tryPlaceItemIntoWorld(p,world,a,b-1,c,1,.5F,1F,.5F);
        equip(null);
        if (!placed || stack.stackSize!=0 || world.getBlock(a,b,c)!=expected) throw new AssertionError("place "+stack+" at "+a+","+b+","+c);
    }
    private int dig(int a,int b,int c,Item item,int lo,int hi,ItemStack pick) {
        equip(pick);
        boolean success=mine(p,world,a,b,c);
        equip(null);
        int units=0;
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(a-.4,b-.4,c-.4,a+1.4,b+1.4,c+1.4);
        for (Object entity:world.getEntitiesWithinAABB(EntityItem.class,box)) {
            EntityItem d=(EntityItem)entity;
            if (d.isDead || d.getEntityItem().getItem()!=item) continue;
            ItemStack drops=d.getEntityItem();
            units+=drops.stackSize;
            if (local(drops)) store(drops.copy());
            else if (item==Item.getItemFromBlock(Blocks.redstone_block)) log("RETURN external pulse block x"+drops.stackSize);
            else throw new AssertionError("unexpected non-JDT harvest "+drops);
            d.setDead();
        }
        check(success && units>=lo && units<=hi,"harvest "+Item.itemRegistry.getNameForObject(item)+" x"+units+" at "+a+","+b+","+c);
        return units;
    }
    private void feed(int a,int b,int c) {
        GooTile tile=(GooTile)world.getTileEntity(a,b,c);
        if (tile.process().alive()) return;
        if (stock(Content.feed,t)==0) craft("feed_"+FEEDS[t]);
        ItemStack meal=take(Content.feed,t);
        equip(meal);
        boolean used=p.theItemInWorldManager.activateBlockOrUseItem(p,world,meal,a,b,c,1,.5F,1F,.5F);
        equip(null);
        check(used && meal.stackSize==0 && tile.process().alive(),"feed "+Content.STAGES[t]+" x1");
        meals[t]++;
    }

    private void hold(WorldServer w,int a,int c) {
        ForgeChunkManager.Ticket ticket=ForgeChunkManager.requestTicket(probe,w,ForgeChunkManager.Type.NORMAL);
        if (ticket==null) throw new AssertionError("QA chunk ticket unavailable");
        tickets.add(ticket);
        ForgeChunkManager.forceChunk(ticket,new ChunkCoordIntPair(a>>4,c>>4));
        w.theChunkProviderServer.loadChunk(a>>4,c>>4);
    }
    void close() {
        for (ForgeChunkManager.Ticket ticket:tickets) ForgeChunkManager.releaseTicket(ticket);
        tickets.clear();
    }
    private void platform(WorldServer w,int a,int b,int c) {
        hold(w,a,c);
        for (int dx=-6;dx<=6;dx++) for (int dz=-6;dz<=6;dz++) {
            w.setBlock(a+dx,b-1,c+dz,Blocks.stone,0,3);
            for (int dy=0;dy<6;dy++) w.setBlockToAir(a+dx,b+dy,c+dz);
        }
    }
    private void arrive(WorldServer target,int a,int b,int c) {
        probe.targetDim=target.provider.dimensionId;
        probe.confirmedDim=Integer.MIN_VALUE;
        check(Travel.move(p,Travel.position(target,a+.5,b,c+.5),true) && p.worldObj==target,
            "player moved to supplied worksite DIM "+target.provider.dimensionId);
        world=target;
    }
    private boolean ready() {
        if (ticks-since<35) return false;
        if (probe.confirmedDim==p.dimension) return true;
        if (ticks-since>1400) throw new AssertionError("waiting for dimension "+p.dimension);
        return false;
    }
    // Discover naturally generated blocks before clearing any work space. Never create a mother.
    private boolean candidate(int a,int b,int c) {
        if (world.getBlock(a,b,c)!=source || world.getBlockMetadata(a,b,c)!=0) return false;
        for (ChunkCoordinates at:natural) {
            if (Math.abs(at.posX-a)<4 && Math.abs(at.posY-b)<5 && Math.abs(at.posZ-c)<4) return false;
        }
        // The goo one block below this mother must not silently convert another mother.
        for (ForgeDirection d:ForgeDirection.VALID_DIRECTIONS)
            if (d!=ForgeDirection.UP && world.getBlock(a+d.offsetX,b-1+d.offsetY,c+d.offsetZ)==source) return false;
        return world.getBlock(a,b-1,c)!=source && world.getBlock(a+1,b,c)!=source;
    }
    private boolean search() {
        if (ticks==1) {cx=-8;cz=-8;}
        for (int j=0;j<4;j++) {
            if (cx>8) throw new AssertionError("not enough generated geodes "+natural.size());
            int ax=(x>>4)+cx, az=(z>>4)+cz;
            Chunk chunk=world.theChunkProviderServer.loadChunk(ax,az);
            if (++cz>8) {cz=-8;cx++;}
            if (!chunk.isTerrainPopulated) continue;
            for (int a=1;a<=14;a++) for (int c=1;c<=14;c++) for (int b=8;b<=56;b++) {
                if (chunk.getBlock(a,b,c)!=source) continue;
                int mx=(ax<<4)+a,mz=(az<<4)+c;
                if (!candidate(mx,b,mz)) continue;
                natural.add(new ChunkCoordinates(mx,b,mz));
                log("NATURAL etfuturum:budding_amethyst meta=0 location="+mx+","+b+","+mz+
                    " populated="+chunk.isTerrainPopulated+" count="+natural.size());
                if (natural.size()==LANES) return true;
            }
        }
        return false;
    }
    private void startTier() {
        craft("gooblock_tier"+(t+1));
        craft("feed_"+FEEDS[t]);
        place(take(Item.getItemFromBlock(Content.goo[t]),0),x,Y,z);
        batch=0;
        beginBatch();
    }
    private void beginBatch() {
        count=t==0?Math.min(4,7-placed[0]):t==1?Math.min(4,17-placed[1]):1;
        for (int i=0;i<count;i++) {
            ItemStack input=t==3?Materials.Titanium.getBlocks(1):
                new ItemStack(t==0?Blocks.iron_block:t==1?Blocks.gold_block:Blocks.diamond_block);
            place(supply(input),x+FACES[i][0],Y,z+FACES[i][1]);
        }
        placed[t]+=count;
        batch++;
        feed(x,Y,z);
        go("convert");
    }
    private boolean converted() {
        if (ticks-since>3000) throw new AssertionError("stalled "+Content.STAGES[t]);
        for (int i=0;i<count;i++) {
            if (world.getBlock(x+FACES[i][0],Y,z+FACES[i][1])!=Content.ores[t]) return false;
        }
        int elapsed=ticks-since;
        int want=new int[]{2400,1200,960,480}[t];
        check(elapsed>=want && elapsed<=want+3,Content.STAGES[t]+" batch="+batch+" actual ticks="+elapsed+" blocks="+count);
        for (int i=0;i<count;i++) {
            int n=dig(x+FACES[i][0],Y,z+FACES[i][1],Content.raw[t],3,4,t==0?steel:tool);
            harvest[t]+=n;
            if (t==2) continue;
            int a=x-2+i;
            place(supply(new ItemStack(Blocks.furnace)),a,Y,z-4);
            TileEntityFurnace f=(TileEntityFurnace)world.getTileEntity(a,Y,z-4);
            ItemStack pile=take(Content.raw[t],0);
            for (int u=1;u<n;u++) pile.stackSize+=take(Content.raw[t],0).stackSize;
            f.setInventorySlotContents(0,pile);
            f.setInventorySlotContents(1,supply(new ItemStack(Items.coal,2)));
            f.markDirty();
        }
        return true;
    }
    private boolean smelted() {
        if (t==2) return true;
        if (ticks-since>1600) throw new AssertionError("stalled furnace");
        for (int i=0;i<count;i++) {
            TileEntityFurnace f=(TileEntityFurnace)world.getTileEntity(x-2+i,Y,z-4);
            if (f.getStackInSlot(0)!=null) return false;
        }
        for (int i=0;i<count;i++) {
            TileEntityFurnace f=(TileEntityFurnace)world.getTileEntity(x-2+i,Y,z-4);
            ItemStack product=f.decrStackSize(2,64);
            check(product!=null && product.getItem()==Content.metal[t],"furnace "+Content.STAGES[t]+" output "+product);
            smelt[t]+=product.stackSize;
            store(product);
            f.decrStackSize(1,64);
            world.setBlockToAir(x-2+i,Y,z-4);
        }
        check(smelt[t]==harvest[t] && stock(Content.raw[t],0)==0,"1:1 "+smelt[t]+" ingots "+Content.STAGES[t]);
        return true;
    }
    private void finishTier() {
        dig(x,Y,z,Item.getItemFromBlock(Content.goo[t]),1,1,null);
        if (t==0) {
            craft("ferricore_pickaxe");tool=take(Content.find("ferricore_pickaxe"),0);
            for(int j=0;j<LANES;j++) {
                craft("ferricore_wrench");wrenches[j]=take(Content.find("ferricore_wrench"),0);
            }
        }
        if (t==1) for (int i=0;i<LANES*3;i++) craft("blockswappert1");
        log("TIER "+Content.STAGES[t]+" blocks="+placed[t]+" drops="+harvest[t]+" ingots="+smelt[t]+
            " stock="+stock(Content.metal[t],0)+" meals="+meals[t]+" reserve="+stock(Content.feed,t));
        if (t<3) {t++;startTier();}
        else startMother();
    }
    private void startMother() {
        ChunkCoordinates n=natural.get(lane);
        int a=n.posX,b=n.posY,c=n.posZ;
        hold(world,a,c);
        check(world.getBlock(a,b,c)==source && world.getBlockMetadata(a,b,c)==0,"geode intact "+lane);
        // Only clear working space below the natural mother and a protected standing spot.
        world.setBlock(a,b-2,c,Blocks.stone,0,3);
        world.setBlockToAir(a,b-1,c);
        world.setBlock(a+1,b-2,c,Blocks.stone,0,3);
        world.setBlockToAir(a+1,b-1,c);
        if (world.getBlock(a+1,b,c)==source) throw new AssertionError("occupied standing spot");
        world.setBlockToAir(a+1,b,c);
        arrive(world,a+1,b-1,c);
        go("at-geode");
    }

    private void useWrench(MachineTile tile,int line,boolean link) {
        ItemStack wrench=wrenches[line];
        equip(wrench);
        p.setSneaking(link);
        try {
            boolean used=wrench.tryPlaceItemIntoWorld(p,world,tile.xCoord,tile.yCoord,tile.zCoord,1,.5F,1,.5F);
            if (!used) throw new AssertionError("wrench rejected "+line);
        } finally {p.setSneaking(false);equip(null);}
    }
    private void station(int dim,int line,int a,int b,int c) {
        place(take(Item.getItemFromBlock(MachineKind.SWAPPER.block),0),a,b,c);
        MachineTile tile=(MachineTile)world.getTileEntity(a,b,c);
        stations[dim][line]=tile;
        for (int j=0;j<6 && tile.front()!=ForgeDirection.UP;j++) useWrench(tile,line,false);
        check(tile.isOwner(p) && tile.front()==ForgeDirection.UP && tile.settings.redstone==3,"upward pulse swapper "+dim+"/"+line);
        useWrench(tile,line,true);
        if (dim==0) {
            check(wrenches[line].hasTagCompound() && wrenches[line].getTagCompound().hasKey("node"),"first endpoint "+line);
        } else {
            MachineTile last=stations[dim-1][line];
            check(Arrays.equals(last.partner,tile.address()) && Arrays.equals(tile.partner,last.address()),"paired across dimensions "+dim+"/"+line);
        }
    }
    private void moveTo(int dim) {
        WorldServer w=MinecraftServer.getServer().worldServerForDimension(dim);
        check(w!=null && w.provider.dimensionId==dim,"real dimension "+dim);
        cx=dim<0?40:408;
        cz=cx;
        platform(w,cx,92,cz);
        arrive(w,cx,92,cz);
        go(dim<0?"nether":"end");
    }
    private void deliver(int route) {
        for (int i=0;i<LANES;i++) {
            int a=cx+(i%2==0?-2:2), c=cz+(i/2==0?-2:2);
            station(route,i,a,92,c);
            place(supply(new ItemStack(Blocks.redstone_block)),a+1,92,c);
        }
        go(route==1?"check-nether":"check-end");
    }
    private boolean delivered(int route) {
        if (ticks-since<3) return false;
        for (int i=0;i<LANES;i++) {
            MachineTile prev=stations[route-1][i], next=stations[route][i];
            int a=next.xCoord,b=next.yCoord+1,c=next.zCoord;
            int m=world.getBlockMetadata(a,b,c);
            check(prev.getWorld().isAirBlock(prev.xCoord,prev.yCoord+1,prev.zCoord) &&
                world.getBlock(a,b,c)==seed && (m==route || m==route+1),
                "same mother after pulse "+route+"/"+i+" stage="+m);
            dig(a+1,92,c,Item.getItemFromBlock(Blocks.redstone_block),1,1,tool);
        }
        return true;
    }
    private void mature(int a,int b,int c,int line) {
        int oldIron=stock(Content.metal[0],0),oldGold=stock(Content.metal[1],0);
        check(stock(Content.find("time_crystal"),0)==0 && stock(Content.find("time_wand"),0)==0,
            "no crystal or wand in ledger before first harvest");
        dig(a,b,c,Content.find("time_crystal"),1,1,tool);
        craft("time_wand");
        check(stock(Content.find("time_crystal"),0)==0 && stock(Content.find("time_wand"),0)==1
            && stock(Content.metal[0],0)==oldIron-2 && stock(Content.metal[1],0)==oldGold-2,
            "first time wand consumes one natural shard plus two of each ingot");
        for (int j=0;j<4;j++) {
            int spent=j==0?3+4*LANES+2:j==1?4*3*LANES+2:0;
            int left=stock(Content.metal[j],0);
            check(harvest[j]==left+spent && meals[j]>0 && (meals[j]+stock(Content.feed,j))%4==0,
                "ledger "+Content.STAGES[j]+" harvested="+harvest[j]+" consumed="+spent+" left="+left+
                " rations used="+meals[j]+" remaining="+stock(Content.feed,j));
        }
        check(stock(Item.getItemFromBlock(MachineKind.SWAPPER.block),0)==0 && survival() && p.dimension==1,
            "all "+(LANES*3)+" earned swappers deployed, survival mode unchanged");
        equip(take(Content.find("time_wand"),0));
        log("END first wand lane="+line+" resets="+resets+" travel and natural random ticks, no artificial growth");
    }
    private boolean grow() {
        int live=0;
        for (int i=0;i<LANES;i++) {
            MachineTile mt=stations[2][i];
            int a=mt.xCoord,b=mt.yCoord+1,c=mt.zCoord;
            if (world.getBlock(a,b,c)!=seed) throw new AssertionError("missing seed "+i);
            int m=world.getBlockMetadata(a,b,c);
            if (m!=stage[i]) {
                if (m==0) {resets++;log("RESET lane="+i+" previous="+stage[i]);}
                else log("TIME lane="+i+" End stage="+m);
                stage[i]=m;
            }
            if (m>0) live++;
            for (ForgeDirection d:ForgeDirection.VALID_DIRECTIONS) {
                int u=a+d.offsetX,v=b+d.offsetY,h=c+d.offsetZ;
                Block bud=world.getBlock(u,v,h);
                if (!(bud instanceof Crystals.Bud)) continue;
                int age=((Crystals.Bud)bud).age+1;
                int ix=i*6+d.ordinal();
                if (age==faces[ix]) continue;
                check(age==faces[ix]+1 && world.getBlockMetadata(u,v,h)==d.ordinal(),
                    "natural bud "+i+" "+d+" stage "+age);
                faces[ix]=age;
                log("BUD lane="+i+" face="+d+" age="+age);
                if (age==4) {mature(u,v,h,i);return true;}
            }
        }
        if (live==0) throw new AssertionError("All mothers reset before first harvest. Repeat with a fresh sample.");
        return false;
    }

    boolean tick() {
        ticks++;
        if (!survival() || p.worldObj!=world) throw new AssertionError("survival player unavailable "+phase);
        if (ticks%1200==0) log("WAIT "+phase+" duration="+(ticks-since)+" buds="+Arrays.toString(faces));
        if (ticks>400000) throw new AssertionError("journey timeout");
        switch (phase) {
            case "find":
                if (ticks==1) {platform(world,x,Y,z);arrive(world,x,Y,z+3);}
                if (search()) go("workbench");
                break;
            case "workbench": if (ready()) startTier();break;
            case "convert": if (converted()) go("smelt");break;
            case "smelt":
                if (smelted()) {
                    if (t==0 && placed[t]<7 || t==1 && placed[t]<17) beginBatch();
                    else finishTier();
                }
                break;
            case "at-geode":
                if (!ready()) break;
                ChunkCoordinates geo=natural.get(lane);
                place(take(Item.getItemFromBlock(Content.goo[3]),0),geo.posX,geo.posY-1,geo.posZ);
                feed(geo.posX,geo.posY-1,geo.posZ);
                go("mother");
                break;
            case "mother":
                if (ticks-since<481) break;
                ChunkCoordinates n=natural.get(lane);
                check(world.getBlock(n.posX,n.posY,n.posZ)==seed,"EV converted natural mother "+lane+" after "+(ticks-since)+" ticks");
                dig(n.posX,n.posY-1,n.posZ,Item.getItemFromBlock(Content.goo[3]),1,1,null);
                station(0,lane,n.posX,n.posY-1,n.posZ);
                if (++lane<LANES) startMother();
                else go("overworld-stage");
                break;
            case "overworld-stage":
                for (ChunkCoordinates at:natural) if (world.getBlockMetadata(at.posX,at.posY,at.posZ)!=1) return false;
                check(true,"overworld stage 1 on all natural mothers");
                moveTo(-1);
                break;
            case "nether": if (ready()) deliver(1);break;
            case "check-nether": if (delivered(1)) go("nether-stage");break;
            case "nether-stage":
                for (MachineTile mt:stations[1]) if (world.getBlockMetadata(mt.xCoord,mt.yCoord+1,mt.zCoord)!=2) return false;
                check(true,"nether stage 2 on all natural mothers");
                for (int i=0;i<LANES;i++) useWrench(stations[1][i],i,true);
                moveTo(1);
                break;
            case "end": if (ready()) deliver(2);break;
            case "check-end": if (delivered(2)) go("grow");break;
            case "grow": return grow();
            default: throw new AssertionError(phase);
        }
        return false;
    }
}
