package dev.jdtgtnh;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.simpleimpl.*;
import dev.jdtgtnh.gear.Controls;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.config.Configuration;
import java.util.Arrays;
import java.util.Locale;

/** Only the server's local rules affect gameplay. Client hints use a separate login snapshot. */
public enum Balance {
    RATE("timewand",256,2,256,"Maximum multiplier, rounded down to a power of two"),
    FAKE("timewand",0,0,1,"Allow simulated players (0 off, 1 on). Claim and GT checks still apply"),
    FUEL("power",15,1,10000,"RF per furnace fuel tick"),
    SPEED("power",4,1,64,"Fuel ticks per tick before fuel bonus"),
    OUTPUT("power",1000,1,1000000,"Solid generator RF/t"),
    LIQUID_OUTPUT("power",5000,1,1000000,"Fluid generator RF/t"),
    POCKET_OUTPUT("power",5000,1,1000000,"Pocket generator RF/t"),
    POCKET_FUEL("power",15,1,10000,"Pocket RF per furnace fuel tick"),
    POCKET_SPEED("power",4,1,64,"Pocket fuel ticks per tick before bonus"),
    TRANSFER("power",1000,1,1000000,"Transmitter RF/t"),
    LOSS("power",1,0,100,"Percent lost per Manhattan block"),
    RANDOM_MB("creatures",100,1,2000,"Random polymorph mB"),
    TARGET_MB("creatures",250,1,8000,"Directed polymorph mB"),
    RANDOM_RF("creatures",1000,1,1000000,"Advanced random polymorph RF"),
    TARGET_RF("creatures",50000,1,1000000,"Directed polymorph RF"),
    BLOCK_RF("paradox",250000,1,10000000,"RF per restored block"),
    MOB_RF("paradox",250000,1,10000000,"RF per restored mob"),
    BLOCK_MB("paradox",50,1,16000,"Time fluid mB per restored block"),
    MOB_MB("paradox",50,1,16000,"Time fluid mB per restored mob"),
    BLOCK_HEAT("paradox",1,0,400,"Quarter percent instability per restored block"),
    MOB_HEAT("paradox",1,0,400,"Quarter percent instability per restored mob");

    private final String category,description;
    private final int initial,min,max;
    Balance(String group,int value,int low,int high,String hint) {
        category=group; initial=value; min=low; max=high; description=hint;
    }
    private int clamp(int n) {
        int i=Math.min(max,Math.max(min,n));
        return this==RATE?Integer.highestOneBit(i):i;
    }
    public int get() {return local==null?initial:local.numbers[ordinal()];}
    public int hint() {Rules view=remote;return view==null?get():view.numbers[ordinal()];}
    private static volatile Rules local,remote;
    public static boolean synced() {return remote!=null;}
    public static void read(Configuration cfg) {local=new Rules(cfg);}
    public static boolean accessor(int dimension) {return !local.contains(0,dimension);}
    public static boolean crystal(int stage,int dimension) {
        if (stage<0 || stage>=3) return false;
        return local.dims[stage+1].length==0 ? (stage==0?dimension!=-1 && dimension!=1:dimension==(stage==1?-1:1))
            : local.contains(stage+1,dimension);
    }
    public static String dimensions(int index) {
        Rules view=remote==null?local:remote;
        if (view==null || view.dims[index].length==0) return new String[]{"[]","≠ -1, 1","-1","1"}[index];
        return Arrays.toString(view.dims[index]);
    }
    public static final class Rules implements IMessage {
        private final int[] numbers=new int[values().length];
        private final int[][] dims=new int[4][];
        public Rules() {}
        Rules(Configuration cfg) {
            for (Balance key:values()) numbers[key.ordinal()]=key.clamp(cfg.getInt(key.name().toLowerCase(Locale.ROOT),
                key.category,key.initial,key.min,key.max,key.description));
            for (int i=0;i<4;i++) {
                int[] ids=cfg.get("dimensions",i==0?"accessorDeny":"crystalStage"+i,new int[0],
                    i==0?"Deny access at either endpoint.":"Allowed dimension IDs. Empty keeps the original stage rule.").getIntList();
                if (ids.length>256) throw new IllegalArgumentException("JDT dimension list exceeds 256 entries");
                dims[i]=ids.clone();
            }
        }
        boolean contains(int index,int id) {
            for (int v:dims[index]) if (id==v) return true;
            return false;
        }
        @Override public void toBytes(ByteBuf buf) {
            for (int n:numbers) buf.writeInt(n);
            for (int[] list:dims) {buf.writeShort(list.length); for (int n:list) buf.writeInt(n);}
        }
        @Override public void fromBytes(ByteBuf buf) {
            for (Balance key:values()) numbers[key.ordinal()]=key.clamp(buf.readInt());
            for (int i=0;i<4;i++) {
                int size=buf.readUnsignedShort();
                if (size>256) throw new IllegalArgumentException("Invalid dimension count");
                dims[i]=new int[size];
                for (int j=0;j<size;j++) dims[i][j]=buf.readInt();
            }
        }
    }
    public static final class Sync implements IMessageHandler<Rules,IMessage> {
        @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e) {
            if (e.player instanceof EntityPlayerMP && !(e.player instanceof net.minecraftforge.common.util.FakePlayer))
                Controls.NET.sendTo(local,(EntityPlayerMP)e.player);
        }
        @SubscribeEvent public void leave(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {remote=null;}
        @Override public IMessage onMessage(Rules rules,MessageContext ctx) {remote=rules;return null;}
    }
}
