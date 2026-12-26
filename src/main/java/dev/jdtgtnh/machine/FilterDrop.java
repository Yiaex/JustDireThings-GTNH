package dev.jdtgtnh.machine;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.*;
import dev.jdtgtnh.gear.Controls;
import io.netty.buffer.ByteBuf;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** NEI sends a sample, never an inventory operation. Apply only to the open window on the server tick. */
public final class FilterDrop implements IMessage, IMessageHandler<FilterDrop,IMessage> {
    private static final ConcurrentHashMap<EntityPlayerMP,FilterDrop> pending=new ConcurrentHashMap<>();
    private int window,slot;
    private ItemStack sample;
    public static void send(int window,int slot,ItemStack stack) {
        FilterDrop msg=new FilterDrop();
        msg.window=window;msg.slot=slot;
        if (stack!=null) {
            msg.sample=stack.copy();msg.sample.stackSize=1;
            if (msg.sample.hasTagCompound() && msg.sample.getTagCompound().toString().length()>8192) return;
        }
        Controls.NET.sendToServer(msg);
    }
    @Override public void toBytes(ByteBuf buf) {
        buf.writeInt(window);buf.writeInt(slot);ByteBufUtils.writeItemStack(buf,sample);
    }
    @Override public void fromBytes(ByteBuf buf) {
        window=buf.readInt();slot=buf.readInt();
        if (buf.readableBytes()>9000) {slot=-1;return;}
        sample=ByteBufUtils.readItemStack(buf);
        if (sample!=null && (sample.getItem()==null || sample.hasTagCompound() && sample.getTagCompound().toString().length()>8192)) slot=-1;
    }
    @Override public IMessage onMessage(FilterDrop msg,MessageContext ctx) {
        if (msg.slot>=0) pending.put(ctx.getServerHandler().playerEntity,msg);
        return null;
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase!=TickEvent.Phase.START || pending.isEmpty()) return;
        for (EntityPlayerMP p:pending.keySet()) {
            FilterDrop drop=pending.remove(p);
            if (drop==null || !p.isEntityAlive() || !p.worldObj.playerEntities.contains(p)
                    || !(p.openContainer instanceof MachineContainer) || p.openContainer.windowId!=drop.window) continue;
            MachineContainer menu=(MachineContainer)p.openContainer;
            if (menu.setGhost(drop.slot,drop.sample,p)) menu.detectAndSendChanges();
        }
    }
}
