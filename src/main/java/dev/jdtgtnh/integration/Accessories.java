package dev.jdtgtnh.integration;

import cpw.mods.fml.common.Loader;
import dev.jdtgtnh.machine.MachinePower;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

/** The original PocketGenerator visits Curios after inventory slots. GTNH exposes Baubles instead. */
public final class Accessories {
    private Accessories() {}
    public static int charge(EntityPlayer player, ItemStack source, int budget) {
        if (budget<=0 || player instanceof FakePlayer || player.worldObj.isRemote ||
            !(Loader.isModLoaded("Baubles") || Loader.isModLoaded("Baubles|Expanded"))) return 0;
        return BaublesSupport.charge(player,source,budget);
    }

    private static final class BaublesSupport {
        static int charge(EntityPlayer player, ItemStack source, int budget) {
            IInventory worn=baubles.api.BaublesApi.getBaubles(player);
            if (worn==null || worn==player.inventory) return 0;
            int used=0;
            for (int i=0;i<worn.getSizeInventory() && used<budget;i++) {
                ItemStack stack=worn.getStackInSlot(i);
                if (stack==null || stack==source) continue;
                used+=MachinePower.charge(stack,budget-used);
            }
            if (used>0) worn.markDirty();
            return used;
        }
    }
}
