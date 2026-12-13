package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.api.relics.data.LevelingData;
import it.hurts.sskirillss.relics.api.relics.data.RelicData;
import it.hurts.sskirillss.relics.handlers.RankHandler;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截遗物阶位晋升（LevelingData#rankup），派发 RelicEvents.rankup 支持取消与自定义经验/阶位点消耗。
 */
@Mixin(value = LevelingData.class, remap = false)
public abstract class LevelingDataMixin {

    @Shadow
    public abstract RelicData getRelicData();

    @Shadow
    public abstract boolean mayRankup();

    @Shadow
    public abstract int getRankupPlayerExperienceCost();

    @Shadow
    public abstract int getRankupRankPointCost();

    @Shadow
    public abstract void addRank(int amount);

    @Inject(method = "rankup()Z", at = @At("HEAD"), cancellable = true)
    private void relicsjs$onRankup(CallbackInfoReturnable<Boolean> cir) {
        if (!RelicEvents.RANKUP.hasListeners()) {
            return;
        }
        RelicData relicData = getRelicData();
        if (!(relicData.getEntity() instanceof ServerPlayer player) || !mayRankup()) {
            return;
        }
        ItemStack stack = relicData.getStack();
        try {
            LevelingData self = (LevelingData) (Object) this;
            RelicLifecycleEventJS.RankupEventJS jsEvent = new RelicLifecycleEventJS.RankupEventJS(
                    player, stack, self, getRankupPlayerExperienceCost(), getRankupRankPointCost()
            );
            EventResult result = RelicEvents.RANKUP.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                cir.setReturnValue(false);
                return;
            }
            if (jsEvent.isModified()) {
                int xpCost = jsEvent.getXpCost();
                int pointCost = jsEvent.getRankPointCost();
                if (EntityUtils.getPlayerTotalExperience(player) < xpCost
                        || RankHandler.getRankPoints(player, stack.getItem()) < pointCost) {
                    cir.setReturnValue(false);
                    return;
                }
                if (xpCost > 0) {
                    player.giveExperiencePoints(-xpCost);
                }
                if (pointCost > 0) {
                    RankHandler.addRankPoints(player, stack.getItem(), -pointCost);
                }
                addRank(jsEvent.getRankDelta());
                cir.setReturnValue(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.rankup", t);
        }
    }
}
