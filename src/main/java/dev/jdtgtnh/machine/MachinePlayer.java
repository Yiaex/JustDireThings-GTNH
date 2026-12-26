package dev.jdtgtnh.machine;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import dev.jdtgtnh.world.InventoryTile;

/** Never borrow a real player's credentials or cached inventory to perform a machine action. */
final class MachinePlayer {
    private static final GameProfile PROFILE = new GameProfile(
        UUID.fromString("4191a6f5-37fe-45d9-8ba3-4549be778e54"), "[JustDiresFake]");
    private MachinePlayer() {}
    static FakePlayer acquire(MachineTile m, int x, int y, int z) {
        if (m.actor == null || m.actor.worldObj != m.getWorld()) m.actor = new FakePlayer((WorldServer)m.getWorld(),PROFILE) {
            // Hunger Overhaul grants a food buff. A FakePlayer has no network handler and
            // no regular player tick to expire effects. Do not retain them across actions.
            // Nutrition also tries to send food updates through FML. Finish the actual
            // item, but don't assign this machine a human hunger/nutrient account.
            { foodStats=new net.minecraft.util.FoodStats() {
                @Override public void addStats(net.minecraft.item.ItemFood food,ItemStack meal) {}
            }; }
            @Override public void addPotionEffect(net.minecraft.potion.PotionEffect effect) {}
        };
        FakePlayer p = m.actor;
        ForgeDirection d = m.front();
        p.setPositionAndRotation(x+0.5-d.offsetX,y+0.5-d.offsetY-p.getEyeHeight(),z+0.5-d.offsetZ,
            d.offsetZ < 0 ? 180 : d.offsetX < 0 ? 90 : d.offsetX > 0 ? -90 : 0, -90*d.offsetY);
        p.inventory.currentItem = 0;
        p.capabilities.isCreativeMode = false;
        p.setSneaking(m.settings.sneaking);
        p.onGround = true;
        return p;
    }

    static void begin(MachineTile m, FakePlayer p) {
        p.inventory.setInventorySlotContents(0,m.getStackInSlot(0));
        m.setInventorySlotContents(0,null);
        if (clicker(m)) {
            p.inventory.setInventorySlotContents(1,m.getStackInSlot(1));
            m.setInventorySlotContents(1,null);
        }
    }
    private static boolean clicker(MachineTile m) {
        return m.kind==MachineKind.CLICKER || m.kind==MachineKind.CLICKER_2;
    }

    // The tile owns both stacks between ticks. Never persist a second inventory on the actor.
    static void advance(MachineTile m) {
        FakePlayer p=m.actor;
        ItemStack item=m.held;
        if (p==null || item!=m.getStackInSlot(0) || item.stackSize<=0 || !p.isUsingItem()
            || !dev.jdtgtnh.world.Claims.permits(m.getWorld(),m.targetX,m.targetY,m.targetZ,m.owner)
            || !m.getWorld().canMineBlock(p,m.targetX,m.targetY,m.targetZ)) {
            m.cancelUse();return;
        }
        p.setSneaking(m.settings.sneaking);
        begin(m,p);
        try {
            int left=item.getMaxItemUseDuration()- ++m.heldTicks;
            item.getItem().onUsingTick(item,p,Math.max(0,left));
            if (!p.isUsingItem() || p.getHeldItem()!=item) m.cancelUse();
            else if (left<=0 || m.heldTicks>=m.settings.hold) {
                m.cancelUse();
                if (left<=0) {
                    ItemStack before=item.copy();
                    ItemStack after=item.onItemUseFinish(m.getWorld(),p);
                    p.inventory.setInventorySlotContents(0,net.minecraftforge.event.ForgeEventFactory.onItemUseFinish(p,before,0,after));
                } else item.onPlayerStoppedUsing(m.getWorld(),p,left);
            }
        } finally {end(m,p);}
    }
    static void end(MachineTile m, FakePlayer p) {
        if (m.held==null) p.clearItemInUse();
        for (int i=0;i<40;i++) {
            ItemStack result = p.inventory.getStackInSlot(i);
            if (result == null) continue;
            p.inventory.setInventorySlotContents(i,null);
            if (result.stackSize < 1) continue;
            if ((i==0 || i==1 && clicker(m) && m.isItemValidForSlot(1,result)) && !m.isInvalid() && m.getStackInSlot(i)==null)
                m.setInventorySlotContents(i,result);
            else InventoryTile.drop(m.getWorld(),m.xCoord+0.5,m.yCoord+0.5,m.zCoord+0.5,result);
        }
        p.setSneaking(false);
    }
}
