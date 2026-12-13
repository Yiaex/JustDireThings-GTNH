package dev.jdtgtnh.gear;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.goo.SoilBlock;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public final class Gear {
    private static final int[] LEVELS = {2, 3, 3, 4};
    private static final int[] USES = {500, 1440, 1561, 2561};
    private static final int[] ENCHANT = {15, 22, 18, 25};
    private static final float[] SPEED = {7, 12, 10, 16};
    private static final float[] DAMAGE = {2.5F, 3, 4, 5};
    private static final int[] DRAW = {20, 17, 14, 10};
    private static final int[] ARMOR_DURABILITY = {15, 15, 33, 37};
    private static final int[] ARMOR_ENCHANT = {9, 25, 10, 15};
    private static final String[] ARMOR = {"helmet", "chestplate", "leggings", "boots"};
    private static final Map<Item, Integer> TIERS = new IdentityHashMap<>();
    private static final int[] CAPACITY = {0, 0, 10000, 500000};
    public static final SoilBlock[] SOIL = new SoilBlock[4];

    private Gear() {}
    public static int tier(Item item) { return TIERS.getOrDefault(item, 0); }
    public static int cap(Item item) { return tier(item) == 0 ? 0 : CAPACITY[tier(item) - 1]; }
    public static boolean isTool(ItemStack s) { return s != null && TIERS.containsKey(s.getItem()); }
    public static boolean enabled(ItemStack s) {
        return s != null && (!s.hasTagCompound() || !s.getTagCompound().getBoolean("JdtToolOff"));
    }

    private static boolean repair(Item tool, ItemStack material) {
        return tier(tool) > 0 && material != null && material.getItem() == Content.metal[tier(tool) - 1];
    }
    public static boolean usable(ItemStack stack) {
        return Abilities.capacity(stack) == 0 || ((Chargeable) stack.getItem()).getEnergyStored(stack) >= 50;
    }
    private static int wear(ItemStack stack, int damage) {
        if (Abilities.capacity(stack) <= 0 || damage >= net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) return damage;
        if (damage > stack.getMetadata()) {
            int diff = damage - stack.getMetadata();
            ((Chargeable) stack.getItem()).extractEnergy(stack, Math.min(diff, 10000) * 50, false);
        }
        return 0;
    }
    private static <T extends Item> void register(int i, String id, T item) {
        TIERS.put(item, i + 1);
        Content.item(id, item, id.startsWith("bow_") ? "bows/" + id : id);
        if (i == 1) Abilities.support(item, Ability.LAVAREPAIR);
    }

    public static void register() {
        Content.item("upgrade_blank", new Item(), "abilityupgrades/blank");
        for (Ability ability : Ability.values()) {
            if (!ability.innate()) Content.item("upgrade_" + ability.key, new Item(), "abilityupgrades/" + ability.key);
        }
        for (int i = 0; i < 4; i++) {
            String name = Content.METALS[i];
            String enumName = "JDT_" + name.toUpperCase(Locale.ROOT);
            Item.ToolMaterial mat = EnumHelper.addToolMaterial(enumName, LEVELS[i], USES[i], SPEED[i], DAMAGE[i], ENCHANT[i]);
            ItemArmor.ArmorMaterial armor = EnumHelper.addArmorMaterial(enumName, ARMOR_DURABILITY[i],
                i < 2 ? new int[]{2, 6, 5, 2} : new int[]{3, 8, 6, 3}, ARMOR_ENCHANT[i]);
            Content.item("template_" + name, new Item());
            SOIL[i] = Content.block("goosoil_tier" + (i + 1), new SoilBlock(i + 1));
            register(i, name + "_sword", new Sword(mat));
            register(i, name + "_pickaxe", new Tool(mat, "pickaxe", 2F));
            register(i, name + "_shovel", new Tool(mat, "shovel", 1.5F));
            register(i, name + "_axe", new Tool(mat, "axe", 3F));
            register(i, name + "_hoe", new Hoe(mat));
            if (i >= 2) register(i, name + "_paxel", new Tool(mat, "paxel", 3F));
            register(i, "bow_" + name, new Bow(i));
            for (int slot = 0; slot < 4; slot++) register(i, name + "_" + ARMOR[slot], new Armor(armor, slot));
        }
        GameRegistry.registerTileEntity(SoilBlock.Plot.class, JustDireThings.PREFIX + "soil");
    }

    public static final class Tool extends ItemTool implements Chargeable {
        public final String kind;
        Tool(ToolMaterial mat, String kind, float damage) {
            super(damage, mat, Collections.emptySet());
            this.kind = kind;
            for (String type : new String[]{"pickaxe", "axe", "shovel"}) {
                if (kind.equals(type) || kind.equals("paxel")) setHarvestLevel(type, mat.getHarvestLevel());
            }
        }

        private boolean effective(Block b, int meta) {
            String type = b.getHarvestTool(meta);
            if (type != null) return type.equals(kind) || kind.equals("paxel")
                && ("pickaxe".equals(type) || "axe".equals(type) || "shovel".equals(type));
            Material m = b.getMaterial();
            if (m == Material.rock || m == Material.iron || m == Material.anvil) return !kind.equals("axe") && !kind.equals("shovel");
            if (m == Material.wood || m == Material.plants || m == Material.vine) return kind.equals("axe") || kind.equals("paxel");
            if (m == Material.ground || m == Material.grass || m == Material.clay || m == Material.sand
                || m == Material.snow || m == Material.craftedSnow) return kind.equals("shovel") || kind.equals("paxel");
            return false;
        }

        @Override public boolean canHarvestBlock(Block b, ItemStack stack) {
            return usable(stack) && effective(b, 0) && b.getHarvestLevel(0) <= toolMaterial.getHarvestLevel();
        }
        @Override public float getDigSpeed(ItemStack stack, Block block, int meta) {
            return usable(stack) && effective(block, meta) ? efficiencyOnProperMaterial : 1F;
        }
        @Override public boolean onBlockStartBreak(ItemStack stack, int x, int y, int z, EntityPlayer p) {
            return !p.capabilities.isCreativeMode && !usable(stack);
        }
        @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
        @Override public int capacity() { return cap(this); }
        @Override public void setDamage(ItemStack s, int damage) { super.setDamage(s, wear(s, damage)); }
        @Override public double getDurabilityForDisplay(ItemStack s) { return capacity() > 0 ? fractionEmpty(s) : super.getDurabilityForDisplay(s); }
        @Override public boolean showDurabilityBar(ItemStack s) { return capacity() > 0 || super.showDurabilityBar(s); }
        @Override public boolean getIsRepairable(ItemStack s, ItemStack ingredient) { return repair(this, ingredient); }
    }

    public static final class Sword extends ItemSword implements Chargeable {
        Sword(ToolMaterial mat) { super(mat); }
        @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
        @Override public int capacity() { return cap(this); }
        @Override public void setDamage(ItemStack s, int damage) { super.setDamage(s, wear(s, damage)); }
        @Override public double getDurabilityForDisplay(ItemStack s) { return capacity() > 0 ? fractionEmpty(s) : super.getDurabilityForDisplay(s); }
        @Override public boolean showDurabilityBar(ItemStack s) { return capacity() > 0 || super.showDurabilityBar(s); }
        @Override public boolean onLeftClickEntity(ItemStack s, EntityPlayer player, Entity target) {
            return !player.capabilities.isCreativeMode && !usable(s);
        }
        @Override public boolean getIsRepairable(ItemStack s, ItemStack ingredient) { return repair(this, ingredient); }
    }

    public static final class Hoe extends ItemHoe implements Chargeable {
        Hoe(ToolMaterial mat) { super(mat); }
        @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
        @Override public int capacity() { return cap(this); }
        @Override public void setDamage(ItemStack s, int damage) { super.setDamage(s, wear(s, damage)); }
        @Override public double getDurabilityForDisplay(ItemStack s) { return capacity() > 0 ? fractionEmpty(s) : super.getDurabilityForDisplay(s); }
        @Override public boolean showDurabilityBar(ItemStack s) { return capacity() > 0 || super.showDurabilityBar(s); }
        @Override public boolean getIsRepairable(ItemStack s, ItemStack ingredient) { return repair(this, ingredient); }

        @Override public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int face,
            float hitX, float hitY, float hitZ) {
            if (!p.capabilities.isCreativeMode && !usable(s)) return false;
            if (!enabled(s)) return super.onItemUse(s, p, w, x, y, z, face, hitX, hitY, hitZ);
            if (face==0 || !canTill(s,p,w,x,y,z,face)) return false;
            if (w.isRemote) return true;
            int radius=Abilities.level(s,Ability.HAMMER);
            if (!till(s,p,w,x,y,z,face,false)) return false;
            // Check the clicked block first. A protected neighbor must not spend charge.
            for (int i=-radius;i<=radius;i++) for (int j=-radius;j<=radius;j++) {
                if (i==0 && j==0) continue;
                if (s.stackSize<=0 || !p.capabilities.isCreativeMode && !usable(s)) break;
                if (canTill(s,p,w,x+i,y,z+j,face)) till(s,p,w,x+i,y,z+j,face,true);
            }
            w.playSoundEffect(x+0.5,y+0.5,z+0.5,JdtSounds.TILL,1F,1F);
            return true;
        }

        private boolean canTill(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int face) {
            if (!WorldAccess.loaded(w,x,y+1,z) || !w.isAirBlock(x,y+1,z)) return false;
            Block b=w.getBlock(x,y,z);
            return (b==Blocks.grass || b==Blocks.dirt || b==Blocks.farmland)
                && p.canPlayerEdit(x,y,z,face,s) && w.canMineBlock(p,x,y,z);
        }

        private boolean till(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int face,boolean neighbor) {
            // UseHoeEvent is for ordinary farmland (super.onItemUse). This mode places
            // special soil. Forge checks the center click and batches placement for
            // rollback. Mirror the click for neighbors, without firing a harvest
            // event: Et Futurum charges extra hoe wear on every BreakEvent.
            Block original=w.getBlock(x,y,z);
            int meta=w.getBlockMetadata(x,y,z);
            if (neighbor) {
                PlayerInteractEvent click=ForgeEventFactory.onPlayerInteract(
                    p,PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,x,y,z,face,w);
                if (click.isCanceled() || click.useItem==Event.Result.DENY || click.useBlock==Event.Result.DENY
                        || p.getHeldItem()!=s || !p.capabilities.isCreativeMode && !usable(s)) return false;
            }
            if (w.getBlock(x,y,z)!=original || w.getBlockMetadata(x,y,z)!=meta || !w.isAirBlock(x,y+1,z)
                    || w.getTileEntity(x,y,z)!=null
                    || !w.setBlock(x,y,z,SOIL[tier(this)-1],0,3)) return false;
            s.damageItem(1,p);
            return true;
        }
    }

    public static final class Armor extends ItemArmor implements Chargeable, ISpecialArmor {
        Armor(ArmorMaterial mat, int slot) { super(mat, 0, slot); }
        @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
        @Override public int capacity() { return cap(this); }
        @Override public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
            return JustDireThings.PREFIX + "textures/equipment/" + (slot == 2 ? "humanoid_leggings/" : "humanoid/")
                + Content.METALS[tier(this) - 1] + ".png";
        }
        @Override public int getArmorDisplay(EntityPlayer p, ItemStack s, int slot) {
            return usable(s) ? damageReduceAmount : 0;
        }
        @Override public ArmorProperties getProperties(EntityLivingBase e, ItemStack s, DamageSource source, double amount, int slot) {
            int limit = capacity() > 0 ? getEnergyStored(s) / 50 : getMaxDamage(s) + 1 - s.getMetadata();
            return new ArmorProperties(0, source.isUnblockable() ? 0 : damageReduceAmount / 25.0, Math.max(0, limit));
        }
        @Override public void damageArmor(EntityLivingBase e, ItemStack stack, DamageSource src, int damage, int slot) {
            if (capacity() > 0) extractEnergy(stack, Math.min(damage, 10000) * 50, false);
            else stack.damageItem(damage, e);
        }
        @Override public double getDurabilityForDisplay(ItemStack s) { return capacity() > 0 ? fractionEmpty(s) : super.getDurabilityForDisplay(s); }
        @Override public boolean showDurabilityBar(ItemStack s) { return capacity() > 0 || super.showDurabilityBar(s); }
        @Override public boolean getIsRepairable(ItemStack s, ItemStack ingredient) { return repair(this, ingredient); }
    }

    public static final class Bow extends ItemBow implements Chargeable {
        private final int index;
        @SideOnly(Side.CLIENT) private IIcon[] drawing;
        Bow(int index) {
            this.index = index;
            setMaxDurability(USES[index]);
        }
        @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
        @Override public int capacity() { return cap(this); }
        @Override public int getItemEnchantability() { return ENCHANT[index]; }
        @Override public void setDamage(ItemStack s, int damage) { super.setDamage(s, wear(s, damage)); }
        @Override public double getDurabilityForDisplay(ItemStack s) { return capacity() > 0 ? fractionEmpty(s) : super.getDurabilityForDisplay(s); }
        @Override public boolean showDurabilityBar(ItemStack s) { return capacity() > 0 || super.showDurabilityBar(s); }
        @Override public boolean getIsRepairable(ItemStack s, ItemStack ingredient) { return repair(this, ingredient); }
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            if (p.isSneaking()) {
                if (!w.isRemote && p.getHeldItem()==s && !(p instanceof net.minecraftforge.common.util.FakePlayer))
                    p.openGui(JustDireThings.instance,1,w,p.inventory.currentItem,0,0);
                return s;
            }
            if (!p.capabilities.isCreativeMode && !usable(s))return s;
            return super.onItemRightClick(s,w,p);
        }
        @Override public void onPlayerStoppedUsing(ItemStack stack, World w, EntityPlayer p, int remaining) {
            if (!p.capabilities.isCreativeMode && !usable(stack)) return;
            int max = getMaxItemUseDuration(stack);
            super.onPlayerStoppedUsing(stack, w, p, max - (max - remaining) * 20 / DRAW[index]);
        }
        @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
            drawing = new IIcon[3];
            String path = Content.path("bows/bow_" + Content.METALS[index]);
            itemIcon = r.registerIcon(path);
            for (int i = 0; i < 3; ++i) drawing[i] = r.registerIcon(path + "_pulling_" + i);
        }
        @Override @SideOnly(Side.CLIENT) public IIcon getItemIconForUseDuration(int stage) {
            return stage >= 0 && stage < 3 ? drawing[stage] : itemIcon;
        }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack stack, int pass, EntityPlayer p, ItemStack using, int remain) {
            if (using != stack) return itemIcon;
            int stage = (getMaxItemUseDuration(stack) - remain) * 3 / DRAW[index];
            return drawing[Math.max(0, Math.min(stage, 2))];
        }
    }
}
