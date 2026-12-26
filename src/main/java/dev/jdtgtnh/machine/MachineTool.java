package dev.jdtgtnh.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class MachineTool extends Item {
    private final boolean copier;
    public MachineTool(boolean copier) {
        this.copier = copier;
        setMaxStackSize(1);
        setFull3D();
    }
    private static int mask(NBTTagCompound n) {return n.hasKey("sections")?n.getInteger("sections")&31:31;}
    @Override public ItemStack onItemRightClick(ItemStack stack,World w,EntityPlayer p) {
        if (!copier || w.isRemote) return stack;
        NBTTagCompound n=dev.jdtgtnh.gear.Abilities.tag(stack);
        int group=Settings.clamp(n.getInteger("section"),4);
        int bits=mask(n);
        if (p.isSneaking()) group=(group+1)%5;
        else bits^=1<<group;
        n.setInteger("section",group);
        n.setInteger("sections",bits);
        p.addChatComponentMessage(new ChatComponentTranslation("jdt.machine.section"+group,(bits&(1<<group))!=0?"ON":"OFF"));
        return stack;
    }
    public static void paste(MachineTile tile,NBTTagCompound data) {
        int bits=mask(data);
        Settings src=new Settings(tile.kind),dst=tile.settings;
        src.load(tile.kind,data.getCompoundTag("profile"),true);
        Settings old=new Settings(tile.kind);
        old.load(tile.kind,dst.save(true),true);
        if ((bits&16)!=0) dst.load(tile.kind,src.save(false),false);
        Settings area=(bits&1)!=0?src:old, filters=(bits&4)!=0?src:old;
        dst.size=area.size;dst.showArea=area.showArea;
        dst.offset=(bits&2)!=0?src.offset:old.offset;
        dst.filter=filters.filter;dst.blacklist=filters.blacklist;dst.matchNBT=filters.matchNBT;dst.damage=filters.damage;
        dst.redstone=(bits&8)!=0?src.redstone:old.redstone;
        tile.reconfigure();
    }
    @Override public boolean doesSneakBypassUse(World w, int x, int y, int z, EntityPlayer p) { return true; }

    @Override public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z,
            int face, float dx, float dy, float dz) {
        MachineTile tile = MachineBlock.at(w,x,y,z);
        if (tile == null) return false;
        if (w.isRemote) return true;
        if (!tile.canConfigure(p)) return false;
        NBTTagCompound data = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
        String message;
        if (copier) {
            if (p.isSneaking() || !data.hasKey("profile")) {
                data.setTag("profile", tile.settings.save(true));
                data.setString("type", tile.kind.id);
                message = "copied";
            } else if (tile.kind.id.equals(data.getString("type")) && tile.kind != MachineKind.ACCESSOR) {
                paste(tile,data);
                message = "pasted";
            } else message = "incompatible";
        } else if (p.isSneaking() && tile.kind.swapper()) {
            if (!data.hasKey("node")) {
                data.setIntArray("node", tile.address());
                message = "first";
            } else {
                MachineTile other = MachineTile.resolve(data.getIntArray("node"));
                data.removeTag("node");
                message = other != null && other.isOwner(p) && tile.isOwner(p) && tile.link(other)
                    ? java.util.Arrays.equals(tile.settings.size,other.settings.size)?"linked":"mismatch" : "unlinked";
            }
        } else {
            int direction = p.isSneaking() ? face ^ 1 : (tile.front().ordinal() + 1) % 6;
            tile.kind.block.rotateBlock(w,x,y,z,ForgeDirection.getOrientation(direction));
            return true;
        }
        s.setTagCompound(data.hasNoTags() ? null : data);
        p.addChatComponentMessage(new ChatComponentTranslation("jdt.machine." + message));
        return true;
    }
}
