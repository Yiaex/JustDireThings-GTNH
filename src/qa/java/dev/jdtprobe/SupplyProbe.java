package dev.jdtprobe;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.core.GooProcess;
import dev.jdtgtnh.core.GooRule;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.item.Canisters;
import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.recipe.Transformations;
import dev.jdtgtnh.time.Crystals;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.FluidContainerRegistry;
import static dev.jdtprobe.WorldProbe.*;

final class SupplyProbe {
    private static int age;
    private static int sx,sz;
    static boolean substitute(WorldServer w,EntityPlayerMP p) {
        int y=85;
        if (++age==1) {
            if (!dev.jdtgtnh.PortConfig.useAmethystSubstitute) throw new AssertionError("Enable useAmethystSubstitute in a separate test instance");
            p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
            sx=(int)Math.floor(p.posX);sz=(int)Math.floor(p.posZ);
            for (int i=-1;i<4;i++) for (int j=-1;j<=1;j++) w.setBlock(sx+i,y-1,sz+j,Blocks.stone);
            p.playerNetServerHandler.setPlayerLocation(sx+2.5,y,sz+0.5F,0,0);
            ItemStack amethyst=use(net.minecraftforge.oredict.OreDictionary.getOres("blockAmethyst"));
            ItemStack titanium=gregtech.api.enums.Materials.Titanium.getIngots(1);
            InventoryCrafting craft=grid();
            craft.setInventorySlotContents(0,amethyst.copy());
            ItemStack noTitanium=net.minecraft.item.crafting.CraftingManager.getInstance().findMatchingRecipe(craft,w);
            test(noTitanium==null || noTitanium.getItem()!=net.minecraft.item.Item.getItemFromBlock(Content.amethystSeed),
                "Substitute requires titanium");
            craft.setInventorySlotContents(1,titanium);
            ItemStack made=consumeGrid(w,p,craft);
            test(matches(made,new ItemStack(Content.amethystSeed)) && craft.getStackInSlot(0)==null && craft.getStackInSlot(1)==null,
                "Substitute craft consumes one "+amethyst+" and one GT titanium ingot");
            test(Transformations.find(Block.getBlockFromItem(amethyst.getItem()),amethyst.getMetadata())==null,
                "Ordinary amethyst block cannot convert directly");
            ItemStack goo=new ItemStack(Content.goo[3]),food=new ItemStack(Content.feed,2,3);
            p.inventory.setInventorySlotContents(p.inventory.currentItem,made);
            test(made.tryPlaceItemIntoWorld(p,w,sx,y-1,sz,1,.5F,1,.5F) && made.stackSize==0,"Substitute actually placed");
            p.inventory.setInventorySlotContents(p.inventory.currentItem,goo);
            test(goo.tryPlaceItemIntoWorld(p,w,sx+1,y-1,sz,1,.5F,1,.5F) && goo.stackSize==0,"Substitute adjacent EV goo");
            p.inventory.setInventorySlotContents(p.inventory.currentItem,food);
            test(p.theItemInWorldManager.activateBlockOrUseItem(p,w,food,sx+1,y,sz,1,.5F,1,.5F)
                && food.stackSize==1,"Substitute paid one ration");
        }
        if (age==481) test(w.getBlock(sx,y,sz)==Content.amethystSeed,"Substitute original still present at 480");
        if (age<482) return false;
        test(w.getBlock(sx,y,sz)==Content.blocks.get("time_crystal_budding_block"),"Substitute complete at 481");
        return true;
    }
    static void convert(WorldServer w,int x,int y,int z,GooRule rule) {
        for (Transformations.Entry e:Transformations.ALL) {
            if (e.rule!=rule) continue;
            w.setBlockToAir(x-1,y,z);
            w.setBlock(x-1,y,z,Content.goo[rule.tier-1],0,3);
            w.setBlock(x,y,z,e.from,e.meta,2);
            ItemStack ration=new ItemStack(Content.feed,2,rule.tier-1);
            GooTile goo=(GooTile)w.getTileEntity(x-1,y,z);
            boolean ate=goo.feed(ration,false);
            int duration=rule.duration/GooProcess.speed(rule.tier);
            for (int i=0;i<duration;i++) goo.updateEntity();
            boolean early=w.getBlock(x,y,z)!=e.from || w.getBlockMetadata(x,y,z)!=e.meta;
            goo.updateEntity();
            test(ate && ration.stackSize==1 && !early && w.getBlock(x,y,z)==e.to && w.getBlockMetadata(x,y,z)==0,
                "P0 conversion "+rule+" "+Block.blockRegistry.getNameForObject(e.from)+" meta="+e.meta+" ticks="+duration);
            w.setBlockToAir(x-1,y,z);
            return;
        }
        test(false,"missing conversion "+rule);
    }
    static void finish(WorldServer w,WorldServer end,EntityPlayerMP p,int ex,int ey,int ez,int x,int y,int z) {
        WorldSettings.GameType old=p.theItemInWorldManager.getGameType();
        p.theItemInWorldManager.setGameType(WorldSettings.getGameTypeById(0));
        try {
            Block seed=end.getBlock(ex,ey,ez);
            end.setBlockToAir(ex,ey+1,ez);
            Random growth=new Random(2) {
                @Override public int nextInt(int n) { return n==6?1:0; }
                @Override public float nextFloat() { return 0.9F; }
            };
            for (int i=0;i<4;i++) seed.updateTick(end,ex,ey,ez,growth);
            test(end.getBlock(ex,ey+1,ez)==Crystals.BUDS[3],"P0 mature shard on staged End seed");
            ItemStack crystal=end.getBlock(ex,ey+1,ez).getDrops(end,ex,ey+1,ez,1,0).get(0);
            end.setBlockToAir(ex,ey+1,ez);
            int before=crystal.stackSize;
            InventoryCrafting grid=grid();
            grid.setInventorySlotContents(2,crystal);
            for (int i:new int[]{1,5}) grid.setInventorySlotContents(i,new ItemStack(Content.metal[1]));
            for (int i:new int[]{4,6}) grid.setInventorySlotContents(i,new ItemStack(Content.metal[0]));
            ItemStack wand=consumeGrid(w,p,grid);
            test(matches(wand,new ItemStack(Content.find("time_wand"))) && grid.getStackInSlot(1)==null
                && grid.getStackInSlot(4)==null && grid.getStackInSlot(5)==null && grid.getStackInSlot(6)==null
                && (grid.getStackInSlot(2)==null?0:grid.getStackInSlot(2).stackSize)==before-1,"P0 wand consumes 2+2 ingots and one harvested shard");
            for (GooRule r:GooRule.values()) if (r!=GooRule.AMETHYST) convert(w,x,y,z,r);
            for (Fluids.Reaction r:Fluids.reactions()) {
                WorldServer target=r.endOnly()?end:w;
                int a=r.endOnly()?ex:x,b=r.endOnly()?ey+3:y,c=r.endOnly()?ez:z;
                target.setBlock(a,b,c,r.source==null?Blocks.water:Fluids.TYPES.get(r.source).getBlock(),0,2);
                ItemStack in=new ItemStack(r.catalyst,2);
                test(Fluids.react(target,a,b,c,in) && in.stackSize==1 && target.getBlock(a,b,c)==Fluids.TYPES.get(r.output).getBlock(),
                    "P0 source to "+r.output+" one reagent");
                if (r.endOnly()) continue;
                MovingObjectPosition hit=new MovingObjectPosition(a,b,c,1,Vec3.createVectorHelper(a,b,c));
                FillBucketEvent fill=new FillBucketEvent(p,new ItemStack(Items.bucket),w,hit);
                MinecraftForge.EVENT_BUS.post(fill);
                test(!fill.isCanceled() && matches(fill.result,r.result()) && w.isAirBlock(a,b,c)
                    && FluidContainerRegistry.getFluidForFilledItem(fill.result).amount==1000,"P0 1000 mB bucket "+r.output);
            }
            ItemStack fuel=new ItemStack(Content.find("fuel_canister"));
            InventoryBasic input=new InventoryBasic("test",false,1);
            ItemStack lava=new ItemStack(Items.lava_bucket);
            int ticks=TileEntityFurnace.getItemBurnTime(lava), beforeBuckets=totalInPlayer(p,Items.bucket);
            input.setInventorySlotContents(0,lava);
            test(Canisters.insert(p,fuel,input,0)==1 && input.getStackInSlot(0)==null && Canisters.value(fuel)==ticks
                && totalInPlayer(p,Items.bucket)==beforeBuckets+1,"P0 fuel remainder one empty bucket, ticks="+ticks);
            w.setBlockToAir(x,y,z);w.setBlock(x,y,z,Blocks.chest);
            IInventory chest=(IInventory)w.getTileEntity(x,y,z);
            for(int i=0;i<27;i++) chest.setInventorySlotContents(i,new ItemStack(Items.apple,64));
            MachineTile collector=machine(w,MachineKind.COLLECTOR,x,y+1,z,1);
            EntityItem apples=new EntityItem(w,x+1.5,y+1.1,z+0.5,new ItemStack(Items.apple,5));
            w.spawnEntityInWorld(apples);collector.updateEntity();
            test(!apples.isDead && apples.getEntityItem().stackSize==5,"P0 full chest preserves five drops");
            chest.setInventorySlotContents(0,new ItemStack(Items.apple,61));collector.updateEntity();
            test(!apples.isDead && apples.getEntityItem().stackSize==2 && chest.getStackInSlot(0).stackSize==64,"P0 3 inserted + 2 left");
            MachineTile breaker=machine(w,MachineKind.BREAKER_2,x,y+3,z,5);
            w.setBlock(x+1,y+3,z,Blocks.dirt);
            for (int i=0;i<80;i++) breaker.updateEntity();
            test(breaker.rf==0 && w.getBlock(x+1,y+3,z)==Blocks.dirt,"P0 unpowered breaker leaves target");
        } finally { p.theItemInWorldManager.setGameType(old); }
    }
}
