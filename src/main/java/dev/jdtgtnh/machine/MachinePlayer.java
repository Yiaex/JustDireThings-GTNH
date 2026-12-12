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
        if (m.actor == null || m.actor.worldObj != m.getWorld()) m.actor = new FakePlayer((WorldServer)m.getWorld(),PROFILE);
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
    }
    static void end(MachineTile m, FakePlayer p) {
        p.clearItemInUse();
        for (int i=0;i<40;i++) {
            ItemStack result = p.inventory.getStackInSlot(i);
            if (result == null) continue;
            p.inventory.setInventorySlotContents(i,null);
            if (result.stackSize < 1) continue;
            if (i == 0 && !m.isInvalid() && m.getStackInSlot(0) == null) m.setInventorySlotContents(0,result);
            else InventoryTile.drop(m.getWorld(),m.xCoord+0.5,m.yCoord+0.5,m.zCoord+0.5,result);
        }
        p.setSneaking(false);
    }
}
