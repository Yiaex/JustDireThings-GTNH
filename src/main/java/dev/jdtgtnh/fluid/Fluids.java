package dev.jdtgtnh.fluid;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;

public final class Fluids {
    public static final Map<String, Liquid> TYPES = new LinkedHashMap<>();
    private static final Map<Block, Item> BUCKETS = new LinkedHashMap<>();
    private Fluids() {}
    public static final class Reaction {
        public final String source, output;
        public final Item catalyst;
        Reaction(String from,Item item,String to) {source=from;catalyst=item;output=to;}
        public boolean endOnly() {return output.equals("unstable_portal");}
        public boolean matches(Block b,Item item) {
            return item==catalyst && (source==null ? b==Blocks.water || b==Blocks.flowing_water : b==TYPES.get(source).getBlock());
        }
        public ItemStack input() {return new ItemStack(source==null?Items.water_bucket:Content.find(source+"_fluid_bucket"));}
        public ItemStack result() {return new ItemStack(Content.find(output+"_fluid_bucket"));}
    }
    public static java.util.List<Reaction> reactions() {
        return java.util.Arrays.asList(
            new Reaction(null, Content.find("polymorphic_catalyst"),"polymorphic"),
            new Reaction("polymorphic",Content.find("time_crystal"),"time"),
            new Reaction("polymorphic",Content.fuel[1],"unrefined_t2"),
            new Reaction("polymorphic",Content.find("portal_fluid_catalyst"),"unstable_portal"),
            new Reaction("refined_t2",Content.fuel[2],"unrefined_t3"),
            new Reaction("refined_t3",Content.fuel[3],"unrefined_t4"));
    }

    public static void register() {
        add("polymorphic", 0xb882ea, 0);
        add("unstable_portal", 0x9400d3, 0);
        add("portal", 0x00dd00, 0);
        add("time", 0x00ff00, 0);
        add("xp", 0x32cd32, 0);
        add("unrefined_t2", 0x8b4500, 0);
        add("refined_t2", 0x8b0000, 450);
        add("unrefined_t3", 0x64d5ad, 0);
        add("refined_t3", 0x40c7c7, 1300);
        add("unrefined_t4", 0x36484a, 0);
        add("refined_t4", 0x1b2027, 4000);
        Content.item("polymorphic_catalyst", new Reagent());
        Content.item("portal_fluid_catalyst", new Reagent());
        MinecraftForge.EVENT_BUS.register(new Fluids());
    }

    public static final class Liquid extends Fluid {
        public final String key;
        public final int color;
        public final int rfPerMb;
        Liquid(String key, int color, int rf) {
            super("justdirethings." + key + "_fluid");
            this.key = key;
            this.color = color;
            this.rfPerMb = rf;
            setLuminosity(rf > 0 ? 5 : 2);
        }
        @Override public int getColor() { return 0xff000000 | color; }
    }

    private static void add(String key, int color, int rf) {
        Liquid fluid = new Liquid(key, color, rf);
        if (!FluidRegistry.registerFluid(fluid)) throw new IllegalStateException("Conflicting fluid " + fluid.getName());
        TYPES.put(key, fluid);
        Pool block = Content.block(key + "_fluid_block", new Pool(fluid));
        block.setCreativeTab(null);
        Item bucket = Content.item(key + "_fluid_bucket", new Bucket(block), null);
        BUCKETS.put(block, bucket);
        FluidContainerRegistry.registerFluidContainer(fluid, new ItemStack(bucket), new ItemStack(Items.bucket));
    }

    public static boolean end(World world, int x, int z) {
        if (world.provider.dimensionId != 1) return false;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome == BiomeGenBase.sky || biome.getClass().getName().startsWith("chylex.hee.")
            || biome.getClass().getName().startsWith("chylex.heeapi.");
    }

    public static int fuel(Fluid fluid) {
        return fluid instanceof Liquid ? ((Liquid) fluid).rfPerMb : 0;
    }

    public static final class Pool extends BlockFluidClassic {
        public final Liquid liquid;
        @SideOnly(Side.CLIENT) private IIcon moving;
        Pool(Liquid liquid) {
            super(liquid, Material.water);
            this.liquid = liquid;
            setLightOpacity(1);
            setHardness(100F);
        }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            blockIcon = r.registerIcon(Content.blockPath("fluid_source"));
            moving = r.registerIcon(Content.blockPath("fluid_flowing"));
            liquid.setIcons(blockIcon, moving);
        }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side, int meta) {
            return side <= 1 ? blockIcon : moving;
        }
        @Override @SideOnly(Side.CLIENT) public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
            return liquid.color;
        }
        @Override @SideOnly(Side.CLIENT) public int getRenderColor(int meta) { return liquid.color; }
        @Override @SideOnly(Side.CLIENT) public int getBlockColor() { return liquid.color; }

        @Override public void updateTick(World world, int x, int y, int z, Random rng) {
            if (liquid == TYPES.get("unstable_portal") && !end(world, x, z)) {
                if (!world.isRemote && world.getBlock(x, y, z) == this) {
                    world.setBlockToAir(x, y, z);
                    fizz(world, x, y, z);
                }
                return;
            }
            super.updateTick(world, x, y, z, rng);
        }
    }

    private static void fizz(World w, int x, int y, int z) {
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.6F, 2F);
        w.playAuxSFX(2000, x, y, z, 4);
    }

    public static final class Bucket extends ItemBucket {
        private final Pool pool;
        Bucket(Pool pool) {
            super(pool);
            this.pool = pool;
            setMaxStackSize(1);
            setContainerItem(Items.bucket);
        }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister registry) {
            // 1.7.10 has no NeoForge bucket mask. Use the original mask already in the pack.
            itemIcon = cpw.mods.fml.common.Loader.isModLoaded("Forestry")
                ? registry.registerIcon("forestry:liquids/bucket.contents") : null;
        }
        @Override @SideOnly(Side.CLIENT) public int getColorFromItemStack(ItemStack stack, int pass) {
            return pass == 0 ? 0xffffff : pool.liquid.color;
        }
        @Override @SideOnly(Side.CLIENT) public boolean requiresMultipleRenderPasses() { return true; }
        @Override @SideOnly(Side.CLIENT) public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
            if (itemIcon == null) return pass == 0 ? Items.bucket.getIconFromDamage(0) : Items.water_bucket.getIconFromDamage(0);
            return pass == 0 ? Items.bucket.getIconFromDamage(0) : itemIcon;
        }
        @Override public boolean tryPlaceContainedLiquid(World world, int x, int y, int z) {
            if (!WorldAccess.loaded(world, x, y, z) || !world.isAirBlock(x, y, z)) return false;
            if (pool.liquid == TYPES.get("unstable_portal") && !end(world, x, z)) {
                if (!world.isRemote) fizz(world, x, y, z);
                return true;
            }
            return world.isRemote || world.setBlock(x, y, z, pool, 0, 3);
        }
    }

    @SubscribeEvent
    public void fill(FillBucketEvent event) {
        if (event.target == null || event.current == null || event.current.getItem() != Items.bucket) return;
        World world = event.world;
        int x = event.target.blockX, y = event.target.blockY, z = event.target.blockZ;
        Item bucket = BUCKETS.get(world.getBlock(x, y, z));
        if (bucket == null || world.getBlockMetadata(x, y, z) != 0) return;
        if (!world.canMineBlock(event.entityPlayer, x, y, z)
            || !event.entityPlayer.canPlayerEdit(x, y, z, event.target.sideHit, event.current)) {
            event.setCanceled(true);
            return;
        }
        if (world.isRemote || world.setBlockToAir(x, y, z)) {
            event.result = new ItemStack(bucket);
            event.setResult(Event.Result.ALLOW);
        }
    }

    public static final class Reagent extends Item {
        @Override public void onUpdate(ItemStack s,World w,net.minecraft.entity.Entity e,int index,boolean held) {
            if (w.isRemote || !(e instanceof net.minecraft.entity.EntityLivingBase) || this!=Content.find("time_crystal")
                    || w.rand.nextFloat()>=0.005F) return;
            if (e instanceof net.minecraft.entity.player.EntityPlayer && dev.jdtgtnh.gear.ArmorEffects.timeProtected((net.minecraft.entity.player.EntityPlayer)e)) return;
            net.minecraft.entity.EntityLivingBase living=(net.minecraft.entity.EntityLivingBase)e;
            net.minecraft.potion.Potion fast=net.minecraft.potion.Potion.moveSpeed,slow=net.minecraft.potion.Potion.moveSlowdown;
            boolean reverse=w.rand.nextBoolean();
            if (!living.isPotionActive(reverse?fast:slow))
                living.addPotionEffect(new net.minecraft.potion.PotionEffect((reverse?slow:fast).id,100,5,true));
        }
        @Override public boolean onEntityItemUpdate(EntityItem entity) {
            if (entity.worldObj.isRemote || entity.isDead || (entity.ticksExisted & 3) != 0) return false;
            int x = MathHelper.floor_double(entity.posX), y = MathHelper.floor_double(entity.posY);
            int z = MathHelper.floor_double(entity.posZ);
            ItemStack stack = entity.getEntityItem();
            if (react(entity.worldObj, x, y, z, stack)) {
                if (stack.stackSize == 0) entity.setDead();
                else entity.setEntityItemStack(stack);
            }
            return entity.isDead;
        }
    }

    public static boolean react(World world, int x, int y, int z, ItemStack catalyst) {
        if (world.isRemote || !WorldAccess.loaded(world, x, y, z) || catalyst == null || catalyst.stackSize == 0
                || world.getBlockMetadata(x, y, z) != 0) return false;
        Block source = world.getBlock(x, y, z);
        Item item = catalyst.getItem();
        String output = null;
        for (Reaction reaction:reactions()) if (reaction.matches(source,item)) {output=reaction.output;break;}
        if (output == null) return false;
        boolean vapor = output.equals("unstable_portal") && !end(world, x, z);
        Block target = vapor ? Blocks.air : TYPES.get(output).getBlock();
        if (!WorldAccess.replace(world, x, y, z, source, 0, target, 0)) return false;
        catalyst.stackSize--;
        if (vapor) fizz(world, x, y, z);
        else world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.splash", 0.6F, 1.3F);
        return true;
    }
}
