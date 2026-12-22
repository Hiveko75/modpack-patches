package io.github.hiveko.vanillafinest.fixes.mixin.eso;

import com.mojang.blaze3d.platform.Window;
import games.enchanted.enchanteds_sodium_options.common.gui.tooltip.TooltipRenderHelper;
import io.github.hiveko.vanillafinest.fixes.eso.VanillaTooltips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link TooltipRenderHelperMixin} for Enchanted's Sodium Options' own 26.4.1 file (file name 1.4.3, it reports
 * itself as 1.4.2+26.4.1). That file no longer hands the pointer's position to {@code renderTooltip}, so it is
 * read from Minecraft here.
 */
@Mixin(TooltipRenderHelper.class)
public abstract class TooltipRenderHelper143Mixin {
    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
    private static void vanillaFinest$vanillaTooltip(TooltipRenderHelper.TooltipRenderState state, Font font,
                                                     GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        MouseHandler mouse = minecraft.mouseHandler;
        Window window = minecraft.getWindow();
        VanillaTooltips.show(state, font, graphics, (int) mouse.getScaledXPos(window), (int) mouse.getScaledYPos(window));
        ci.cancel();
    }
}
