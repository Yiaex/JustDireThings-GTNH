// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.integration;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.gear.Gear;
import iguanaman.iguanatweakstconstruct.tweaks.IguanaTweaks;
import net.minecraft.item.Item;

/** GTNH disables every ItemHoe by default, including its tooltip and normal tilling mode. */
public final class IguanaTools {
    private IguanaTools() {}

    public static void registerHoes() {
        for (Item tool : Content.items.values()) {
            if (tool instanceof Gear.Hoe) IguanaTweaks.toolWhitelist.add(tool);
        }
    }
}
