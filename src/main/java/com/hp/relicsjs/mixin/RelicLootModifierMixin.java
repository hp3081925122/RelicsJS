package com.hp.relicsjs.mixin;

import com.hp.relicsjs.kubejs.event.RelicEventBridge;
import it.hurts.sskirillss.relics.level.RelicLootModifier;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 Relics 完成初始世界战利品缓存构建后触发 RelicEvents.modifyLoot 并清空模板缓存。
 */
@Mixin(value = RelicLootModifier.Events.class, remap = false)
public abstract class RelicLootModifierMixin {

    @Inject(method = "onServerStarted(Lnet/neoforged/neoforge/event/server/ServerStartedEvent;)V", at = @At("TAIL"))
    private static void relicsjs$afterLootCacheBuilt(ServerStartedEvent event, CallbackInfo ci) {
        RelicEventBridge.fireModifyLootAndClearTemplateCache();
    }
}
