package com.hp.relicsjs.mixin.client;

import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import it.hurts.sskirillss.relics.system.casts.handlers.HUDRenderHandler;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 扩展主动技能 HUD 栏的图标解析，支持跨命名空间图标与安全兜底。
 */
@Mixin(value = HUDRenderHandler.class, remap = false)
public abstract class HUDRenderHandlerMixin {

    @ModifyArg(
            method = "drawAbility(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/player/LocalPlayer;IFFF)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V"),
            index = 1
    )
    private static ResourceLocation relicsjs$resolveHudCardTexture(ResourceLocation original) {
        return RelicCustomRegistry.resolveAbilityCardTexture(original);
    }
}
