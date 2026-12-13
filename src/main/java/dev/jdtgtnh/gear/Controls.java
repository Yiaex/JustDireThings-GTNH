package dev.jdtgtnh.gear;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.*;
import cpw.mods.fml.relauncher.Side;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.item.Portals;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** Network carries only a key number. Read held gear and execute on the main server tick. */
public final class Controls implements IMessageHandler<Controls.Key,IMessage> {
    public static final SimpleNetworkWrapper NET=NetworkRegistry.INSTANCE.newSimpleChannel("jdtgtnh");
    private static final Map<EntityPlayerMP,Integer> QUEUE=new ConcurrentHashMap<>();
    public static void register() {
        NET.registerMessage(Controls.class,Key.class,0,Side.SERVER);
        FMLCommonHandler.instance().bus().register(new Controls());
    }
    public static final class Key implements IMessage {
        int number;
        public Key() {}
        public Key(int n){number=n;}
        @Override public void toBytes(ByteBuf buf){buf.writeByte(number);}
        @Override public void fromBytes(ByteBuf buf){number=buf.readUnsignedByte();}
    }
    @Override public IMessage onMessage(Key msg,MessageContext context) {
        if (msg.number>=0 && msg.number<4) QUEUE.putIfAbsent(context.getServerHandler().playerEntity,msg.number);
        return null;
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase!=TickEvent.Phase.START || QUEUE.isEmpty()) return;
        for (EntityPlayerMP p:QUEUE.keySet()) {
            Integer action=QUEUE.remove(p);
            if (action==null || p.isDead || !p.isEntityAlive() || p.openContainer!=p.inventoryContainer
                || !p.worldObj.playerEntities.contains(p)) continue;
            int slot=p.inventory.currentItem;
            if (action==0) {
                if (!Abilities.configurable(p.getHeldItem())) {
                    slot=39;
                    while (slot>=36 && !Abilities.configurable(EquipmentContainer.equipment(p,slot))) slot--;
                }
                if (slot==35) continue;
                p.openGui(JustDireThings.instance,1,p.worldObj,slot,0,0);
            } else if (action==1) {
                ItemStack s=p.getHeldItem();
                if (!Abilities.configurable(s)) continue;
                Ability a=Abilities.bound(s);
                if (a!=null) GearEffects.invoke(p,s,a);
                else if (s.getItem() instanceof Portals.Gun) {
                    if (!((Portals.Gun)s.getItem()).advanced) ((Portals.Gun)s.getItem()).shoot(s,p,0);
                    else p.openGui(JustDireThings.instance,1,p.worldObj,slot,0,0);
                } else Abilities.tag(s).setBoolean("JdtToolOff",Gear.enabled(s));
            } else if (action==2) {
                boolean bound=false;
                for (int i=36;i<40;i++) {
                    ItemStack s=EquipmentContainer.equipment(p,i);
                    Ability a=Abilities.bound(s);
                    if (a!=null) {
                        bound=true;
                        GearEffects.invoke(p,s,a);
                    }
                }
                if (!bound) {
                    GearEffects.message(p,"unbound");
                    for (int i=39;i>=36;i--) if (Abilities.configurable(EquipmentContainer.equipment(p,i))) {
                        p.openGui(JustDireThings.instance,1,p.worldObj,i,0,0);
                        break;
                    }
                }
            } else {
                for (int i=39;i>=36;i--) if (Abilities.configurable(EquipmentContainer.equipment(p,i))) {
                    p.openGui(JustDireThings.instance,1,p.worldObj,i,0,0);
                    break;
                }
            }
            p.inventory.markDirty();
        }
    }
}
