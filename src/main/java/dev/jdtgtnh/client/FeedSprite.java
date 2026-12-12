// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import dev.jdtgtnh.Content;
import dev.jdtgtnh.JustDireThings;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

/** Use JDT's pile of catalyst, lit by the live goo animation, in every item rendering context. */
public final class FeedSprite extends TextureAtlasSprite {
    // Dark rim, middle tone and highlight of the four JDT materials.
    private static final int[][] TONES = {
        {0x112029, 0x43877d, 0xe1fff2}, {0x35111c, 0xe65b24, 0xffec92},
        {0x09224a, 0x00adcf, 0xf3ffff}, {0x1d1033, 0x9554bb, 0xffd8ff}
    };
    private final int tier;
    private FeedSprite(String name, int tier) { super(name); this.tier = tier; }

    public static IIcon register(IIconRegister register, int tier) {
        if (!(register instanceof TextureMap)) return register.registerIcon(Content.path("portal_fluid_catalyst"));
        String name = Content.path("goo_feed_" + (tier + 1));
        TextureMap atlas = (TextureMap)register;
        FeedSprite icon = new FeedSprite(name, tier);
        return atlas.setTextureEntry(name, icon) ? icon : register.registerIcon(name);
    }

    @Override public boolean hasCustomLoader(IResourceManager manager, ResourceLocation id) { return true; }

    private static IResource resource(IResourceManager manager, String path) throws IOException {
        return manager.getResource(new ResourceLocation(JustDireThings.ID, "textures/items/" + path + ".png"));
    }

    private static BufferedImage image(IResource resource) throws IOException {
        try (InputStream stream = resource.getInputStream()) {
            BufferedImage image = ImageIO.read(stream);
            if (image == null) throw new IOException("Invalid sprite");
            return image;
        }
    }

    private static int light(int rgb) {
        return (((rgb >> 16) & 255) * 3 + ((rgb >> 8) & 255) * 5 + (rgb & 255) * 2) / 10;
    }

    private static int mix(int a, int b, int weight) {
        int r = a * (255 - weight) + b * weight;
        return r / 255;
    }

    private int tint(int color, int luminance) {
        int[] shades = TONES[tier];
        int i = luminance < 128 ? 0 : 1;
        int weight = (luminance - 128 * i) * 2;
        int result = color & 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8)
            result |= mix(shades[i] >> shift & 255, shades[i + 1] >> shift & 255, weight) << shift;
        return result;
    }

    @Override public boolean load(IResourceManager manager, ResourceLocation id) {
        BufferedImage shape = null;
        try {
            shape = image(resource(manager, "portal_fluid_catalyst"));
            IResource pulse = resource(manager, "gooblock_tier" + (tier + 1));
            BufferedImage goo = image(pulse);
            AnimationMetadataSection animation = (AnimationMetadataSection) pulse.getMetadata("animation");
            int size = shape.getWidth(), source = goo.getWidth();
            int count = animation == null ? 1 : Math.max(1, goo.getHeight() / source);
            BufferedImage sheet = new BufferedImage(size, size * count, BufferedImage.TYPE_INT_ARGB);
            for (int frame = 0; frame < count; frame++) for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                int color = shape.getRGB(x, y);
                if ((color >>> 24) == 0) continue;
                int luminosity = light(color);
                // Keep the hand-drawn contour stable when the animated material moves.
                if (luminosity > 44 && luminosity < 220) {
                    int glow = light(goo.getRGB(x * source / size, frame * source + y * source / size));
                    luminosity = Math.max(32, Math.min(246, luminosity + 18 + (glow - 96) / 3));
                }
                sheet.setRGB(x, y + frame * size, tint(color, luminosity));
            }
            loadSprite(new BufferedImage[] {sheet}, animation, false);
        } catch (IOException | RuntimeException ex) {
            JustDireThings.log.warn("[JDT] Could not stitch feed {}", id, ex);
            if (shape == null || shape.getWidth() != shape.getHeight()) return true;
            loadSprite(new BufferedImage[] {shape}, null, false);
        }
        return false;
    }
}
