package dev.jdtgtnh.integration;

import java.util.List;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.core.GooProcess;
import dev.jdtgtnh.core.GooRule;
import dev.jdtgtnh.goo.GooBlock;
import dev.jdtgtnh.goo.GooTile;
import dev.jdtgtnh.machine.MachineBlock;
import dev.jdtgtnh.machine.MachineKind;
import dev.jdtgtnh.machine.MachineTile;
import dev.jdtgtnh.recipe.Transformations;
import dev.jdtgtnh.time.Crystals;
import mcp.mobius.waila.api.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

/** Registered through Waila's IMC callback. Only public status values are sent. */
public final class WailaProvider implements IWailaDataProvider {
    public static void register(IWailaRegistrar registrar) {
        WailaProvider provider=new WailaProvider();
        registrar.registerBodyProvider(provider,GooBlock.class);
        registrar.registerBodyProvider(provider,MachineBlock.class);
        registrar.registerBodyProvider(provider,Crystals.Bud.class);
        registrar.registerBodyProvider(provider,Crystals.Budding.class);
        registrar.registerNBTProvider(provider,MachineBlock.class);
        JustDireThings.log.info("[JDT] Waila provider registered");
    }
    private static String tr(String key,Object... args) {
        return StatCollector.translateToLocalFormatted("jdt.waila."+key,args);
    }
    @Override public List<String> getWailaBody(ItemStack stack,List<String> text,IWailaDataAccessor access,IWailaConfigHandler config) {
        TileEntity tile=access.getTileEntity();
        if (tile instanceof GooTile) {
            GooTile g=(GooTile)tile;
            int tier=g.tier();
            if (tier<1 || tier>4) return text;
            GooProcess p=g.process();
            int speed=GooProcess.speed(tier);
            text.add("§b"+Content.STAGES[tier-1]+"  ×"+speed+"  "+(p.alive()?"§a"+tr("active"):"§e"+tr("dormant")));
            if (!p.alive()) text.add(tr("feed",new ItemStack(Content.feed,1,tier-1).getDisplayName()));
            for (int face=0;face<6;face++) {
                GooRule rule=p.job(face);
                if (rule==null) continue;
                String result=rule.name();
                for (Transformations.Entry recipe:Transformations.ALL) if(recipe.rule==rule) {
                    result=Transformations.display(recipe.to,0).getDisplayName();
                    break;
                }
                float ratio=g.progress(face);
                int seconds=(int)Math.ceil((1-ratio)*rule.duration/(20.0*speed));
                text.add("§7"+tr("side."+face)+"  §f"+result+"  §b"+(int)(ratio*100)+"% §7("+seconds+"s)");
            }
        } else if (tile instanceof MachineTile) {
            MachineTile m=(MachineTile)tile;
            NBTTagCompound n=access.getNBTData();
            if (n!=null && n.hasKey("JdtRF")) {
                if (n.hasKey("JdtBreakIssue")) text.add("§e"+tr("breaker."+n.getString("JdtBreakIssue")));
                if (m.kind.capacity>0) text.add("§c"+n.getInteger("JdtRF")+" / "+m.kind.capacity+" RF");
                if (m.kind.tank>0) {
                    Fluid f=FluidRegistry.getFluid(n.getString("JdtFluid"));
                    text.add("§b"+(f==null?tr("empty"):f.getLocalizedName())+"  "+n.getInteger("JdtAmount")+" / "+m.kind.tank+" mB");
                }
                if (m.kind==MachineKind.PARADOX)text.add(tr("instability",n.getInteger("JdtInstability")/4));
                if (n.getInteger("JdtCooling")>0) text.add(tr("cooling",n.getInteger("JdtCooling")));
            }
            if (m.kind.sensor()) text.add(tr("signal",m.signal));
            if (m.kind.area()) text.add(tr("area",m.settings.span(0),m.settings.span(1),m.settings.span(2)));
            if (m.kind==MachineKind.COLLECTOR) {
                String side=tr("side."+m.front().getOpposite().ordinal());
                text.add(n!=null && n.getBoolean("JdtNoContainer")
                    ? "§e"+tr("collector.missing",side) : tr("collector.output",side));
            }
            if (m.kind!=MachineKind.HOLDER && m.kind!=MachineKind.ACCESSOR)
                text.add("§7"+StatCollector.translateToLocal("jdt.machine.rs."+m.settings.redstone)+"  "+m.settings.interval+" t");
        } else if (access.getBlock() instanceof Crystals.Bud) {
            text.add(tr("growth",1+((Crystals.Bud)access.getBlock()).age,4));
        } else if (access.getBlock() instanceof Crystals.Budding) {
            text.add(tr("growth",1+(access.getMetadata()&3),4));
        }
        return text;
    }
    @Override public NBTTagCompound getNBTData(EntityPlayerMP p,TileEntity tile,NBTTagCompound data,World w,int x,int y,int z) {
        if (tile instanceof MachineTile) {
            MachineTile m=(MachineTile)tile;
            data.setInteger("JdtRF",m.rf);
            if (m.kind==MachineKind.COLLECTOR) data.setBoolean("JdtNoContainer",m.collectorTarget()==null);
            if (m.breakIssue()!=null) data.setString("JdtBreakIssue",m.breakIssue());
            data.setInteger("JdtAmount",m.tank.getFluidAmount());
            if (m.tank.getFluid()!=null)data.setString("JdtFluid",m.tank.getFluid().getFluid().getName());
            data.setInteger("JdtInstability",m.instability);
            data.setInteger("JdtCooling",dev.jdtgtnh.machine.Paradox.seconds(m));
        }
        return data;
    }
    @Override public ItemStack getWailaStack(IWailaDataAccessor a,IWailaConfigHandler c){return null;}
    @Override public List<String> getWailaHead(ItemStack s,List<String> l,IWailaDataAccessor a,IWailaConfigHandler c){return l;}
    @Override public List<String> getWailaTail(ItemStack s,List<String> l,IWailaDataAccessor a,IWailaConfigHandler c){return l;}
}
