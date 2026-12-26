package dev.jdtgtnh;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraftforge.common.config.Configuration;

public final class PortConfig {
    private PortConfig() {}
    public static Set<String> friendlyForms, hostileForms, directedForms, capturable;
    private static Set<String> ids(Configuration cfg,String key,String defaults,String comment) {
        Set<String> ids=new java.util.LinkedHashSet<>();
        for (String id:cfg.getStringList(key,"creatures",defaults.split(","),comment))
            if (!id.trim().isEmpty()) ids.add(id.trim());
        return Collections.unmodifiableSet(ids);
    }
    public static float deathChance;
    public static boolean showCooldowns;
    public static int overlayX, overlayY;
    public static boolean enableGregTechTimeWand;
    public static Set<String> timeDenyBlocks = Collections.emptySet();
    public static boolean allowGooDeath;
    public static boolean useDragonBreath;
    public static boolean useEndStone;
    public static boolean useAmethystSubstitute;
    public static boolean dedicatedTitaniumBlock;

    public static void read(File file) {
        Configuration cfg = new Configuration(file);
        cfg.load();
        Balance.read(cfg);
        String friendly="Pig,Sheep,Cow,Chicken,MushroomCow", hostile="Skeleton,Zombie,Spider,Creeper,Enderman,Blaze,Witch";
        friendlyForms=ids(cfg,"friendlyForms",friendly,"Random friendly pool. Exact EntityList IDs.");
        hostileForms=ids(cfg,"hostileForms",hostile,"Random hostile pool. Exact EntityList IDs.");
        directedForms=ids(cfg,"directedForms",friendly+","+hostile,"Forms that may be sampled for directed polymorph.");
        capturable=ids(cfg,"capture","*","Exact EntityList IDs or * for all otherwise safe mobs. Does not block release of old captures.");
        showCooldowns = cfg.getBoolean("showCooldowns","client",true,"Show the JDT ability cooldown icons.");
        overlayX = cfg.getInt("overlayX","client",91,-500,500,"Pixels left of the screen center.");
        overlayY = cfg.getInt("overlayY","client",70,0,500,"Pixels from the bottom of the screen.");
        enableGregTechTimeWand = cfg.getBoolean("enableGregTech", "timewand", true,
            "Only accelerate progress after a valid GregTech working tick. Never repeat a GT tile tick.");
        Set<String> denied = new HashSet<>();
        for (String id : cfg.getStringList("denyBlocks", "timewand", new String[0],
            "Extra block registry names that reject acceleration, one modid:block per line (all metadata).")) {
            if (!id.trim().isEmpty()) denied.add(id.trim().toLowerCase(Locale.ROOT));
        }
        timeDenyBlocks = Collections.unmodifiableSet(denied);
        allowGooDeath = cfg.getBoolean("canExhaust", "goo", true, "A newly placed goo always needs its first feeding.");
        deathChance = cfg.getFloat("exhaustionChance", "goo", 0.1F, 0F, 1F,
            "Chance per successfully converted block. Jobs already underway still finish.");
        useDragonBreath = cfg.getBoolean("useDragonBreath", "progression", true,
            "Require Et Futurum dragon breath at HV if registered. Otherwise use one ghast tear per bottle.");
        useEndStone = cfg.getBoolean("useEndStone", "progression", true,
            "Use end stone for T3. Disable only if end stone cannot be obtained at HV.");
        useAmethystSubstitute = cfg.getBoolean("useAmethystSubstitute", "progression", false,
            "Use a dedicated amethyst seed if natural budding amethyst is unavailable in this world.");
        dedicatedTitaniumBlock = cfg.getBoolean("useTitaniumBillet", "progression", false,
            "Require the dedicated 9-ingot titanium billet instead of a GT titanium storage block.");
        if (cfg.hasChanged()) cfg.save();
    }
}
