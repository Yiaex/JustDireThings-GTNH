// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import cpw.mods.fml.relauncher.ReflectionHelper;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.JustDireThings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourceIndex;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * A read-only view of the sounds JDT asks the modern Minecraft client to play.
 * The launcher owns the objects. Only the named sounds are exposed, inside this mod's
 * namespace. No downloads, extra files on disk or changes to minecraft's sound registry.
 */
final class ModernSoundPack implements IResourcePack {
    private static final class Cue {
        final String id, category;
        final String[] names;

        Cue(String event, String channel, String path, int count) {
            id = event;
            category = channel;
            names = new String[count];
            for (int i = 0; i < count; ++i) names[i] = count == 1 ? path : path + (i + 1);
        }
        Cue(String event, String channel, String... paths) {
            id = event;
            category = channel;
            names = paths;
        }
    }

    private static final Cue[] CUES = {
        new Cue(JdtSounds.WAND, "player", "note/iron_xylophone", 1),
        new Cue(JdtSounds.FILL, "player", "item/bucket/fill", 3),
        new Cue(JdtSounds.PLACE, "block", "block/fungus/break", 6),
        new Cue(JdtSounds.BREAK, "block", "block/fungus/break", 6),
        new Cue(JdtSounds.STEP, "block", "item/plant/netherwart", 6),
        new Cue(JdtSounds.SPREAD, "block", "block/sculk/spread", 5),
        new Cue(JdtSounds.CONVERT, "block", "block/sculk/break", 14),
        new Cue(JdtSounds.EXHAUST, "block", "mob/vex/death", 2),
        new Cue(JdtSounds.ENCHANT, "player", "block/enchantment_table/enchant", 3),
        new Cue(JdtSounds.SHRIEK, "player", "block/sculk_shrieker/shriek", 5),
        new Cue(JdtSounds.FORGET, "player", "mob/evocation_illager/cast", 2),
        new Cue(JdtSounds.CAUTERIZE, "player", "random/fizz", 1),
        new Cue(JdtSounds.PROTECT, "player", "block/conduit/activate", 1),
        new Cue(JdtSounds.CLEANSE, "player", "mob/wandering_trader/drink_milk", 5),
        new Cue(JdtSounds.STOMP, "player", "item/mace/smash_ground", 4),
        new Cue(JdtSounds.QUAKE, "player", "item/mace/smash_ground_heavy", 1),
        new Cue(JdtSounds.SUMMON, "player", "mob/evocation_illager/prepare_summon", 1),
        new Cue(JdtSounds.BREATHE, "player", "random/breath", 1),
        new Cue(JdtSounds.TOTEM, "player", "item/totem/use_totem", 1),
        new Cue(JdtSounds.SHIELD, "player", "item/shield/block", 5),
        new Cue(JdtSounds.TILL, "block", "item/hoe/till", 4),
        new Cue(JdtSounds.BURST, "player", "mob/ghast/fireball4", 1),
        new Cue(JdtSounds.BLINK, "player", "mob/endermen/portal", "mob/endermen/portal2"),
        new Cue(JdtSounds.GATE, "player", "entity/endereye/dead", 2),
        new Cue(JdtSounds.CLICK, "master", "random/click_stereo", 1)
    };

    private final Map<String, File> samples = new HashMap<>();
    private final JsonObject events = new JsonObject();
    private final byte[] manifest;

    static void install() {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            File dir = ReflectionHelper.getPrivateValue(Minecraft.class, mc, "fileAssets", "field_110446_Y");
            List<IResourcePack> packs = ReflectionHelper.getPrivateValue(Minecraft.class, mc,
                "defaultResourcePacks", "field_110449_ao");
            ModernSoundPack pack = new ModernSoundPack(dir);
            if (!pack.samples.isEmpty()) {
                packs.add(pack);
                // Forge may already have completed its first resource discovery pass.
                if (mc.getResourceManager() instanceof SimpleReloadableResourceManager)
                    ((SimpleReloadableResourceManager) mc.getResourceManager()).reloadResourcePack(pack);
            }
            JustDireThings.log.info("[JDT] Linked {} sound events to {} local Minecraft audio resources",
                pack.events.entrySet().size(), pack.samples.size());
            if (pack.events.entrySet().size() < CUES.length)
                JustDireThings.log.warn("[JDT] Incomplete modern sound library. Launch Minecraft 1.21.x once with this launcher to supply the missing audio.");
        } catch (RuntimeException ex) {
            JustDireThings.log.warn("[JDT] Could not register the local sound library", ex);
        }
    }

    ModernSoundPack(File assets) {
        File[] indexes = new File(assets, "indexes").listFiles((dir, name) ->
            name.matches("(?:[0-9]{1,4}|1\\.[0-9]{1,2}(?:\\.[0-9]{1,2})?)\\.json"));
        Set<String> missing = new HashSet<>();
        for (Cue cue : CUES)
            for (String name : cue.names) missing.add("sounds/" + name + ".ogg");
        File objects = new File(assets, "objects");
        if (indexes != null) {
            Arrays.sort(indexes, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            for (File idx : indexes) {
                try {
                    String name = idx.getName();
                    Map<?, ?> map = new ResourceIndex(assets, name.substring(0, name.length() - 5)).func_152782_a();
                    // Look up only exact paths. Do not accidentally match e.g. bucket/fill_lava.
                    for (java.util.Iterator<String> it = missing.iterator(); it.hasNext(); ) {
                        String path = it.next();
                        File sample = (File)map.get("minecraft:" + path);
                        if (sample == null) continue;
                        String hash = sample.getName();
                        if (!hash.matches("[0-9a-f]{40}") ||
                            !sample.equals(new File(objects, hash.substring(0, 2) + "/" + hash)) ||
                            !sample.isFile() || sample.length() == 0) continue;
                        samples.put(path, sample);
                        it.remove();
                    }
                    if (missing.isEmpty()) break;
                } catch (RuntimeException badIndex) {
                    JustDireThings.log.warn("[JDT] Skipping an unreadable sound index");
                }
            }
        }
        for (Cue cue : CUES) add(cue);
        manifest = events.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject variant(String name, float pitch, float volume) {
        JsonObject entry = new JsonObject();
        entry.addProperty("name", JustDireThings.PREFIX + name);
        entry.addProperty("pitch", pitch);
        entry.addProperty("volume", volume);
        return entry;
    }

    private void add(Cue cue) {
        JsonArray sounds = new JsonArray();
        for (String name : cue.names) {
            if (!samples.containsKey("sounds/" + name + ".ogg")) continue;
            // The 1.21 sound definitions vary footstep pitch and tune sculk spread
            // in addition to the volume and pitch requested by the block.
            if (cue.id.equals(JdtSounds.STEP)) {
                sounds.add(variant(name, 0.90F, 0.9F));
                sounds.add(variant(name, 1.12F, 0.9F));
            } else if (cue.id.equals(JdtSounds.GATE)) {
                sounds.add(variant(name, 1F, 1.3F));
            } else {
                sounds.add(variant(name, cue.id.equals(JdtSounds.SPREAD) ? 0.9F : 1F,
                    cue.id.equals(JdtSounds.SHRIEK) ? 0.85F : cue.id.equals(JdtSounds.PROTECT) ? 0.90F : 1F));
            }
        }
        if (sounds.size() == 0) return;
        JsonObject sound = new JsonObject();
        sound.addProperty("category", cue.category);
        sound.add("sounds", sounds);
        events.add(cue.id.substring(JustDireThings.PREFIX.length()), sound);
    }

    @Override public boolean resourceExists(ResourceLocation id) {
        return JustDireThings.ID.equals(id.getResourceDomain()) &&
            ("sounds.json".equals(id.getResourcePath()) || samples.containsKey(id.getResourcePath()));
    }
    @Override public InputStream getInputStream(ResourceLocation id) throws IOException {
        if (!resourceExists(id)) throw new FileNotFoundException(id.toString());
        if ("sounds.json".equals(id.getResourcePath())) return new ByteArrayInputStream(manifest);
        return new FileInputStream(samples.get(id.getResourcePath()));
    }
    @Override public Set<String> getResourceDomains() { return Collections.singleton(JustDireThings.ID); }
    @Override public IMetadataSection getPackMetadata(IMetadataSerializer serializer, String name) { return null; }
    @Override public BufferedImage getPackImage() { return null; }
    @Override public String getPackName() { return "JDT local Minecraft sounds"; }
}
