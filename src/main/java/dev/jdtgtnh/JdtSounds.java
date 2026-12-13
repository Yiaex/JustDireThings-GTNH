// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh;

import net.minecraft.block.Block;
import net.minecraft.world.World;

/** Events from JDT's TimeWand, GooBlock, AbilityMethods and LivingEntityEvents. */
public final class JdtSounds {
    private JdtSounds() {}

    public static final String WAND = JustDireThings.PREFIX + "block.note_block.iron_xylophone";
    public static final String FILL = JustDireThings.PREFIX + "item.bucket.fill";
    public static final String SPREAD = JustDireThings.PREFIX + "block.sculk.spread";
    public static final String CONVERT = JustDireThings.PREFIX + "block.sculk.break";
    public static final String EXHAUST = JustDireThings.PREFIX + "entity.vex.death";
    public static final String PLACE = JustDireThings.PREFIX + "block.fungus.place";
    public static final String BREAK = JustDireThings.PREFIX + "block.fungus.break";
    public static final String STEP = JustDireThings.PREFIX + "block.fungus.step";
    public static final String ENCHANT = JustDireThings.PREFIX + "block.enchantment_table.use";
    public static final String SHRIEK = JustDireThings.PREFIX + "block.sculk_shrieker.shriek";
    public static final String FORGET = JustDireThings.PREFIX + "entity.illusioner.cast_spell";
    public static final String CAUTERIZE = JustDireThings.PREFIX + "block.lava.extinguish";
    public static final String PROTECT = JustDireThings.PREFIX + "block.conduit.activate";
    public static final String CLEANSE = JustDireThings.PREFIX + "entity.wandering_trader.drink_milk";
    public static final String STOMP = JustDireThings.PREFIX + "item.mace.smash_ground";
    public static final String QUAKE = JustDireThings.PREFIX + "item.mace.smash_ground_heavy";
    public static final String SUMMON = JustDireThings.PREFIX + "entity.evoker.prepare_summon";
    public static final String BREATHE = JustDireThings.PREFIX + "entity.player.breath";
    public static final String TOTEM = JustDireThings.PREFIX + "item.totem.use";
    public static final String SHIELD = JustDireThings.PREFIX + "item.shield.block";
    public static final String TILL = JustDireThings.PREFIX + "item.hoe.till";
    public static final String BURST = JustDireThings.PREFIX + "item.firecharge.use";
    public static final String BLINK = JustDireThings.PREFIX + "entity.player.teleport";
    public static final String GATE = JustDireThings.PREFIX + "entity.ender_eye.death";
    public static final String CLICK = JustDireThings.PREFIX + "ui.button.click";

    public static final Block.SoundType FUNGUS = new Block.SoundType("fungus", 1F, 1F) {
        @Override public String getDigResourcePath() { return BREAK; }
        @Override public String getPlaceSound() { return PLACE; }
        @Override public String getStepSound() { return STEP; }
    };

    // These are the actual successive notes in TimeWand.playTimeWandSound, C through C.
    private static final float[] PITCH = { 0.5F, 0.707107F, 0.793701F, 0.890899F, 0.943874F,
        1.059463F, 1.189207F, 1.334840F, 1.414214F };

    public static float pitch(int rate) {
        int i = Integer.numberOfTrailingZeros(rate);
        return i < PITCH.length ? PITCH[i] : PITCH[0];
    }

    public static void play(World world, int x, int y, int z, String event, float pitch) {
        if (!world.isRemote) world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, event, 1F, pitch);
    }
}
