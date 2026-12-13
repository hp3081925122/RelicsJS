package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.client.screen.description.misc.DescriptionUtils;
import it.hurts.sskirillss.relics.handlers.RankHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截遗物拆解（RankHandler#dismantleRelic），派发 RelicEvents.dismantle 支持取消或改写返还阶位点。
 */
@Mixin(value = RankHandler.class, remap = false)
public abstract class RankHandlerMixin {

    @Inject(method = "dismantleRelic(Lnet/minecraft/server/level/ServerPlayer;IILnet/minecraft/world/item/Item;II)Z", at = @At("HEAD"), cancellable = true)
    private static void relicsjs$onDismantle(
            ServerPlayer player,
            int container,
            int index,
            Item item,
            int count,
            int rank,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!RelicEvents.DISMANTLE.hasListeners()) {
            return;
        }
        Slot slot = DescriptionUtils.getRemovableRelicSlot(player, container, index);
        if (slot == null) {
            return;
        }
        ItemStack stack = slot.getItem();
        if (!stack.is(item) || stack.getCount() != count || !(item instanceof IRelicItem relic)
                || relic.getRelicData(player, stack).getLevelingData().getRank() != rank) {
            return;
        }
        long defaultReward = relic.getRelicData(player, stack).getLevelingData().getDismantleRankPointReward();
        try {
            RelicLifecycleEventJS.DismantleEventJS jsEvent = new RelicLifecycleEventJS.DismantleEventJS(player, stack, rank, defaultReward);
            EventResult result = RelicEvents.DISMANTLE.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                cir.setReturnValue(false);
                return;
            }
            if (jsEvent.isRewardModified()) {
                ItemStack removed = slot.safeTake(1, 1, player);
                if (removed.isEmpty()) {
                    cir.setReturnValue(false);
                    return;
                }
                long reward = jsEvent.getRewardPoints();
                if (reward > 0L) {
                    RankHandler.addRankPoints(player, removed.getItem(), reward);
                }
                cir.setReturnValue(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.dismantle", t);
        }
    }
}
