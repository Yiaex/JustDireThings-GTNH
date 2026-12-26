package dev.jdtprobe;

import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.machine.*;
import gregtech.api.enums.Materials;
import gregtech.api.enums.StoneType;
import gregtech.common.ores.OreManager;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import static dev.jdtprobe.WorldProbe.test;

final class ReleaseProbe {
    static void paradox(World w,MachineTile par,int x,int y,int z) {
        par.settings.mode=1;
        par.settings.redstone=1;
        for (int round=0;round<2;round++) {
            par.rf=500000;
            par.tank.setFluid(new FluidStack(Fluids.TYPES.get("time"),200));
            w.setBlock(x,y,z,Blocks.iron_ore,0,3);
            test(Paradox.capture(par),"P0 ore capture "+round);
            w.setBlockToAir(x,y,z);
            MachineActions.run(par);
            for (int i=0;i<10;i++) par.updateEntity();
            test(w.getBlock(x,y,z)==Blocks.iron_ore && w.getBlockMetadata(x,y,z)==0
                && par.rf==250000 && par.tank.getFluidAmount()==150,"P0 one ore paid exactly once "+round);
            for (Block block:new Block[]{Blocks.iron_block,Blocks.diamond_block,Blocks.chest,Blocks.furnace,
                    Blocks.cobblestone,Blocks.coal_block,MachineKind.HOLDER.block}) {
                w.setBlock(x,y,z,block,0,3);
                test(!Paradox.capture(par),"P0 rejected "+Block.blockRegistry.getNameForObject(block));
            }
            for (Materials material:new Materials[]{Materials.Iron,Materials.Copper}) {
                w.setBlock(x,y,z,Blocks.stone,0,3);
                boolean placed=OreManager.setOreForWorldGen(w,x,y,z,StoneType.Stone,material,false);
                int meta=w.getBlockMetadata(x,y,z);
                test(placed && !Paradox.capture(par) && w.getBlockMetadata(x,y,z)==meta,"P0 excluded GT "+material+" "+meta);
            }
            w.setBlockToAir(x,y,z);
            NBTTagCompound entry=par.snapshot.getTagList("cells",10).getCompoundTagAt(0);
            if (round==0) entry.setString("block","minecraft:diamond_block");
            else entry.setInteger("meta",1);
            MachineActions.run(par);
            for (int i=0;i<10;i++) par.updateEntity();
            test(w.isAirBlock(x,y,z) && par.rf==250000 && par.tank.getFluidAmount()==150,"P0 restore rejected without charge "+round);
            NBTTagCompound old=new NBTTagCompound();
            par.writeToNBT(old);
            old.setInteger("restoring",1);
            par.readFromNBT(old);
            test(Paradox.count(par)==0 && par.restoring==0,"P0 legacy filtered "+round);
        }
    }
}
