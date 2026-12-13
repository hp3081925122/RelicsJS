package com.hp.relicsjs.mixin.client;

import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.api.relics.data.SynergyData;
import it.hurts.sskirillss.relics.client.screen.description.misc.DescriptionTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 扩展 Relics 技能与协同卡片图标解析：
 * 支持显式指定任意命名空间贴图（含复用原版图标），并优先查找物品自身命名空间下的 textures/abilities 与 textures/synergies。
 */
@Mixin(value = DescriptionTextures.class, remap = false)
public abstract class DescriptionTexturesMixin {

    @Inject(method = "getAbilityCardTexture(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private static void relicsjs$resolveAbilityIcon(ItemStack stack, String ability, CallbackInfoReturnable<ResourceLocation> cir) {
        Item item = stack.getItem();
        if (!(item instanceof IRelicItem relic)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);

        // 1. 优先命中显式指定的自定义图标路径
        ResourceLocation override = RelicCustomRegistry.getAbilityIconOverride(itemId, ability);
        if (override != null && mc.getResourceManager().getResource(override).isPresent()) {
            cir.setReturnValue(override);
            return;
        }

        // 2. 若属于非 relics 命名空间物品，优先查找物品命名空间下的技能图标目录
        if (!"relics".equals(itemId.getNamespace())) {
            AbilityData abilityData = relic.getRelicData(mc.player, stack).getAbilitiesData().getAbilityData(ability);
            if (abilityData != null && abilityData.getTemplate() != null) {
                String iconName = abilityData.getTemplate().getIcon().apply(mc.player, stack, ability);
                ResourceLocation namespaced = ResourceLocation.fromNamespaceAndPath(
                        itemId.getNamespace(),
                        "textures/abilities/" + itemId.getPath() + "/" + iconName + ".png"
                );
                if (mc.getResourceManager().getResource(namespaced).isPresent()) {
                    cir.setReturnValue(namespaced);
                }
            }
        }
    }

    @Inject(method = "getSynergyCardTexture(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private static void relicsjs$resolveSynergyIcon(ItemStack stack, String ability, CallbackInfoReturnable<ResourceLocation> cir) {
        Item item = stack.getItem();
        if (!(item instanceof IRelicItem relic)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);

        ResourceLocation override = RelicCustomRegistry.getSynergyIconOverride(itemId, ability);
        if (override != null && mc.getResourceManager().getResource(override).isPresent()) {
            cir.setReturnValue(override);
            return;
        }

        if (!"relics".equals(itemId.getNamespace())) {
            SynergyData synergyData = relic.getRelicData(mc.player, stack).getAbilitiesData().getSynergyData(ability);
            if (synergyData != null && synergyData.getTemplate() != null) {
                String iconName = synergyData.getTemplate().getIcon().apply(mc.player, stack, ability);
                ResourceLocation namespaced = ResourceLocation.fromNamespaceAndPath(
                        itemId.getNamespace(),
                        "textures/synergies/" + itemId.getPath() + "/" + iconName + ".png"
                );
                if (mc.getResourceManager().getResource(namespaced).isPresent()) {
                    cir.setReturnValue(namespaced);
                }
            }
        }
    }
}
