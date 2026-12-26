package dev.jdtgtnh.recipe;

import java.util.LinkedHashMap;
import java.util.Map;
import com.google.gson.JsonObject;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** One ordered row replaces the modern smithing slots. Matches are exact except equipment wear. */
public final class EquipmentRecipe extends ShapedOreRecipe {
    private final Item base;
    private final ItemStack result;
    private final Ability ability;
    private final boolean paxel;

    private EquipmentRecipe(ItemStack out, Item base, Ability ability, boolean paxel, Object... args) {
        super(out, args);
        setMirrored(false);
        this.base = base;
        this.result = out;
        this.ability = ability;
        this.paxel = paxel;
    }

    public boolean installation() {return ability!=null;}
    public boolean composite() {return paxel;}

    private static Item resolve(JsonObject row, String key) {
        Item item = Ingredients.named(row.get(key).getAsString());
        if (item == null) throw new IllegalStateException(row.get("name") + ": " + row.get(key));
        return item;
    }

    private static ItemStack any(Item item) { return new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE); }

    public static void load(String id, JsonObject row) {
        String type = row.get("type").getAsString();
        Item base = resolve(row, "base");
        Item add = resolve(row, "addition");
        if ("ability".equals(type)) {
            String name = row.get("addition").getAsString().substring(JustDireThings.PREFIX.length());
            Ability ability = Ability.forUpgrade(name);
            if (ability == null) throw new IllegalStateException(name);
            Abilities.support(base, ability);
            ItemStack display = new ItemStack(base);
            Abilities.install(display, ability);
            Crafting.add(id, new EquipmentRecipe(display, base, ability, false, "BA", 'B', any(base), 'A', add));
            return;
        }
        boolean paxel = type.equals("paxel");
        Item template = resolve(row, "template");
        ItemStack out = new ItemStack(resolve(row.getAsJsonObject("result"), "id"));
        Crafting.add(id, new EquipmentRecipe(out, base, null, paxel, "TBA",
            'T', paxel ? any(template) : new ItemStack(template), 'B', any(base),
            'A', paxel ? any(add) : new ItemStack(add)));
    }

    private int baseSlot(InventoryCrafting grid) {
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack s = grid.getStackInSlot(i);
            if (s != null && s.getItem() == base) return i;
        }
        return -1;
    }

    @Override public boolean matches(InventoryCrafting grid, World world) {
        if (!super.matches(grid, world)) return false;
        int i = baseSlot(grid);
        if (i < 0) return false;
        return ability == null || !Abilities.installed(grid.getStackInSlot(i), ability);
    }

    @Override public ItemStack getCraftingResult(InventoryCrafting grid) {
        int i = baseSlot(grid);
        if (i < 0) return null;
        ItemStack previous = grid.getStackInSlot(i);
        if (ability != null) {
            if (Abilities.installed(previous, ability)) return null;
            ItemStack copy = previous.copy();
            copy.stackSize = 1;
            Abilities.install(copy, ability);
            return copy;
        }
        ItemStack next = result.copy();
        if (paxel) {
            if (i == 0 || i + 1 >= grid.getSizeInventory()) return null;
            merge(next, grid.getStackInSlot(i - 1), previous, grid.getStackInSlot(i + 1));
        } else {
            if (previous.hasTagCompound()) next.setTagCompound((NBTTagCompound) previous.getTagCompound().copy());
            if (next.isItemStackDamageable()) {
                next.setMetadata(Math.min(previous.getMetadata(), next.getMaxDurability() - 1));
            }
            if (next.hasTagCompound() && Abilities.capacity(next) > 0) {
                int energy = next.getTagCompound().getInteger("JdtRF");
                next.getTagCompound().setInteger("JdtRF", Math.max(0, Math.min(energy, Abilities.capacity(next))));
            }
        }
        return next;
    }

    @SuppressWarnings("unchecked")
    private static void merge(ItemStack result, ItemStack... inputs) {
        Map<Integer, Integer> combined = new LinkedHashMap<>();
        for (ItemStack input : inputs) {
            if (input == null) continue;
            for (Ability ability : Ability.values()) {
                if (Abilities.installed(input, ability)) Abilities.install(result, ability);
            }
            Map<Integer, Integer> enchants = EnchantmentHelper.getEnchantments(input);
            for (Map.Entry<Integer, Integer> entry : enchants.entrySet()) {
                int id = entry.getKey();
                if (id < 0 || id >= Enchantment.enchantmentsList.length || combined.containsKey(id)) continue;
                Enchantment enchant = Enchantment.enchantmentsList[id];
                if (enchant == null) continue;
                boolean allowed = true;
                for (int existing : combined.keySet()) {
                    Enchantment prior = Enchantment.enchantmentsList[existing];
                    if (!enchant.canApplyTogether(prior) || !prior.canApplyTogether(enchant)) allowed = false;
                }
                if (allowed) combined.put(id, entry.getValue());
            }
            if (Abilities.capacity(input) > 0 && Abilities.capacity(result) > 0) {
                int rf = ((Chargeable) input.getItem()).getEnergyStored(input);
                ((Chargeable) result.getItem()).receiveEnergy(result, rf, false);
            }
        }
        if (!combined.isEmpty()) EnchantmentHelper.setEnchantments(combined, result);
    }
}
