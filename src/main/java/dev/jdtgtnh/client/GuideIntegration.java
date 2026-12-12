package dev.jdtgtnh.client;

import com.hfstudio.guidenh.guide.GuidesCommon;
import com.hfstudio.guidenh.guide.PageAnchor;
import dev.jdtgtnh.JustDireThings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** GuideNH discovers the localized pages directly inside this mod's resource pack. */
final class GuideIntegration {
    private GuideIntegration() {}
    static void open(EntityPlayer reader) {
        GuidesCommon.openGuide(reader, new ResourceLocation(JustDireThings.ID, "guidenh"),
            new PageAnchor(new ResourceLocation(JustDireThings.ID, "index.md"), null));
    }
}
