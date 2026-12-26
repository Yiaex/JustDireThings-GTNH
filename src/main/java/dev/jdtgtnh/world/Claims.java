package dev.jdtgtnh.world;

import java.util.UUID;
import cpw.mods.fml.common.Loader;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import serverutils.ServerUtilitiesConfig;
import serverutils.data.ClaimedChunk;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.Universe;
import serverutils.lib.math.ChunkDimPos;

/** Check the actual destination, including remote operations without a player interaction event. */
public final class Claims {
    private static final boolean PRESENT=Loader.isModLoaded("serverutilities");
    private Claims() {}

    public static boolean permits(World w,int x,int y,int z,UUID owner) {
        if (!WorldAccess.loaded(w,x,y,z)) return false;
        return w.isRemote || !PRESENT || SU.permits(w,x,y,z,owner);
    }

    public static boolean mayDisable(EntityPlayer p,EntityLiving mob) {
        int x=MathHelper.floor_double(mob.posX), y=MathHelper.floor_double(mob.posY), z=MathHelper.floor_double(mob.posZ);
        return permits(mob.worldObj,x,y,z,p.getUniqueID()) && mob.worldObj.canMineBlock(p,x,y,z)
            && (!PRESENT || SU.attack(p,mob));
    }

    private static final class SU {
        static boolean permits(World w,int x,int y,int z,UUID owner) {
            if (!ClaimedChunks.isActive() || !(ServerUtilitiesConfig.teams.grief_protection
                    || ServerUtilitiesConfig.teams.interaction_protection)) return true;
            ClaimedChunk claim=ClaimedChunks.instance.getChunk(new ChunkDimPos(x,y,z,w.provider.dimensionId));
            if (claim==null) return true;
            ForgePlayer player=owner==null ? null : Universe.get().getPlayer(owner);
            return player!=null && player.hasTeam() && claim.getTeam().equalsTeam(player.team);
        }
        static boolean attack(EntityPlayer player,EntityLiving mob) {
            return ClaimedChunks.canAttackEntity(player,mob);
        }
    }
}
