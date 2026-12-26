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
import dev.jdtgtnh.machine.FilterDrop;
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
        NET.registerMessage(dev.jdtgtnh.Balance.Sync.class,dev.jdtgtnh.Balance.Rules.class,1,Side.CLIENT);
        FMLCommonHandler.instance().bus().register(new dev.jdtgtnh.Balance.Sync());
        NET.registerMessage(FilterDrop.class,FilterDrop.class,2,Side.SERVER);
        FMLCommonHandler.instance().bus().register(new FilterDrop());
        FMLCommonHandler.instance().bus().register(new Controls());
    }
    public static final class Key implements IMessage {
        int number;
        public Key() {}
        public Key(int n){number=n;}
        @Override public void toBytes(ByteBuf buf){buf.writeInt(number);}
        @Override public void fromBytes(ByteBuf buf){number=buf.readInt();}
    }
    @Override public IMessage onMessage(Key msg,MessageContext context) {
        if (msg.number>=0 && (msg.number<5 || msg.number>=1000 && msg.number<1400 || msg.number>=10000 && msg.number<1648400)) QUEUE.putIfAbsent(context.getServerHandler().playerEntity,msg.number);
        return null;
    }
    public static Key binding(int window,int index,int code) {
        return new Key(10000+window*6400+index*400+code+100);
    }
    public static boolean shortcut(net.minecraft.entity.player.EntityPlayer p,int code,boolean execute) {
        if (code==0 || code< -98 || code>255) return false;
        Ability selected=null;
        ItemStack stack=null;
        for (int i=35;i<=39;i++) {
            ItemStack s=i==35?p.getHeldItem():EquipmentContainer.equipment(p,i);
            if (!Abilities.configurable(s) || !s.hasTagCompound() || i==35 && s.getItem() instanceof Gear.Armor) continue;
            for (Ability a:Abilities.choices(s)) if (Abilities.shortcut(s,a)==code) {
                if (selected!=null) {
                    if (execute) GearEffects.message(p,"conflict");
                    return true;
                }
                selected=a;stack=s;
            }
        }
        if (execute && selected!=null) {
            GearEffects.invoke(p,stack,selected);
            p.inventory.markDirty();
        }
        return selected!=null;
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase!=TickEvent.Phase.START || QUEUE.isEmpty()) return;
        for (EntityPlayerMP p:QUEUE.keySet()) {
            Integer action=QUEUE.remove(p);
            if (action==null || p.isDead || !p.isEntityAlive() || !p.worldObj.playerEntities.contains(p)) continue;
            if (action>=10000) {
                if (!(p.openContainer instanceof EquipmentContainer)) continue;
                EquipmentContainer menu=(EquipmentContainer)p.openContainer;
                int id=action-10000, index=(id%6400)/400;
                if (menu.windowId!=id/6400 || !menu.canInteractWith(p) || menu.portals) continue;
                java.util.List<Ability> choices=Abilities.choices(menu.current());
                if (index>=choices.size()) continue;
                if (!Abilities.assign(menu.current(),choices.get(index),id%400-100)) GearEffects.message(p,"conflict");
                else {p.inventory.markDirty();menu.detectAndSendChanges();}
                continue;
            }
            if (p.openContainer!=p.inventoryContainer) continue;
            if (action==4) {ArmorEffects.phase(p);continue;}
            if (action>=1000) {shortcut(p,action-1100,true);continue;}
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
