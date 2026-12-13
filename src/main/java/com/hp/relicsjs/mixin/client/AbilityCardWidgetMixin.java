package com.hp.relicsjs.mixin.client;

import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import it.hurts.sskirillss.relics.client.screen.description.widgets.relic.AbilityCardWidget;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 扩展遗物详情页小技能卡片的图标解析，支持跨命名空间图标与安全兜底。
 */
@Mixin(AbilityCardWidget.class)
public abstract class AbilityCardWidgetMixin {

    @ModifyArg(
            method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V"),
            index = 0
    )
    private ResourceLocation relicsjs$resolveSmallCardTexture(ResourceLocation original) {
        return RelicCustomRegistry.resolveAbilityCardTexture(original);
    }
}
