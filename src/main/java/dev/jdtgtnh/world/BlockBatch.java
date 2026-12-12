package dev.jdtgtnh.world;

import java.util.ArrayList;
import java.util.List;
import dev.jdtgtnh.goo.ClusterBlock;
import dev.jdtgtnh.time.Crystals;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

/** Only ordinary blocks. Never move an inventory, a network node or an external multi-block part. */
public final class BlockBatch {
    public static final class Cell {
        final World world;
        public final int x,y,z,meta;
        public final Block block;
        public Cell(World w,int x,int y,int z) {
            world=w; this.x=x; this.y=y; this.z=z;
            block=w.getBlock(x,y,z);
            meta=w.getBlockMetadata(x,y,z);
        }
        public boolean same() {
            return WorldAccess.loaded(world,x,y,z) && world.getBlock(x,y,z)==block && world.getBlockMetadata(x,y,z)==meta;
        }
        public boolean movable() {
            if (block.hasTileEntity(meta) || world.getTileEntity(x,y,z)!=null || block.getBlockHardness(world,x,y,z)<0) return false;
            return allowed(block,meta);
        }
        public boolean mayChange() {
            if (!same() || !movable()) return false;
            FakePlayer p=WorldAccess.actor(world,x,y,z);
            return WorldAccess.mayBreak(world,x,y,z,block,meta,p);
        }
    }
    public static boolean allowed(Block b,int meta) {
        if (b==null || meta<0 || meta>15 || b.hasTileEntity(meta)) return false;
        if (b==Blocks.air || b instanceof Crystals.Bud || b instanceof Crystals.Budding || b instanceof ClusterBlock) return true;
        String key=Block.blockRegistry.getNameForObject(b);
        if (key==null) return false;
        if ("etfuturum:budding_amethyst".equals(key) || "etfuturum:amethyst_block".equals(key)) return true;
        if (!b.isNormalCube() || b.getMaterial().isLiquid() || b==Blocks.bedrock || b==Blocks.piston || b==Blocks.sticky_piston) return false;
        return key.startsWith("minecraft:") || key.startsWith("justdirethings:")
            || key.startsWith("gregtech:gt.blockmetal") || key.startsWith("gregtech:gt.blockgem");
    }
    private static final class Edit {
        Cell before;
        Block next;
        int meta;
        BlockSnapshot snapshot;
        boolean valid() {
            return before.world.getBlock(before.x,before.y,before.z)==next &&
                before.world.getBlockMetadata(before.x,before.y,before.z)==meta;
        }
    }
    private final List<Edit> edits=new ArrayList<>();
    public void add(Cell at,Block block,int meta) {
        if (at.block==block && at.meta==meta) return;
        Edit change=new Edit();
        change.before=at;
        change.next=block;
        change.meta=meta;
        edits.add(change);
    }
    public int size() { return edits.size(); }
    public boolean commit() {
        if (edits.isEmpty()) return false;
        for (Edit e:edits) if (!allowed(e.next,e.meta) || !e.before.mayChange()) return false;
        boolean accepted=false;
        try {
            for (Edit e:edits) {
                Cell c=e.before;
                if (!c.same()) return false;
                e.snapshot=BlockSnapshot.getBlockSnapshot(c.world,c.x,c.y,c.z,2);
                if (!c.world.setBlock(c.x,c.y,c.z,e.next,e.meta,2) || !e.valid()) return false;
                if (e.next!=Blocks.air && ForgeEventFactory.onPlayerBlockPlace(WorldAccess.actor(c.world,c.x,c.y,c.z),
                        e.snapshot,ForgeDirection.UNKNOWN).isCanceled()) return false;
            }
            for (Edit e:edits) if (!e.valid()) return false;
            accepted=true;
        } finally {
            if (!accepted) {
                for (int i=edits.size()-1;i>=0;i--) {
                    Edit e=edits.get(i);
                    if (e.snapshot!=null && e.valid()) e.snapshot.restore(true,false);
                }
            }
        }
        for (Edit e:edits) {
            Cell c=e.before;
            c.world.notifyBlockChange(c.x,c.y,c.z,c.block);
        }
        return true;
    }
}
