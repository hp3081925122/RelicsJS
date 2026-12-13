package com.hp.relicsjs.mixin.client;

import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import it.hurts.sskirillss.relics.client.screen.description.AbilityDescriptionScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 扩展技能详情页大卡片的图标解析，支持跨命名空间图标与安全兜底。
 */
@Mixin(AbilityDescriptionScreen.class)
public abstract class AbilityDescriptionScreenMixin {

    @ModifyArg(
            method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"),
            index = 0
    )
    private ResourceLocation relicsjs$resolveScreenCardTexture(ResourceLocation original) {
        return RelicCustomRegistry.resolveAbilityCardTexture(original);
    }
}
