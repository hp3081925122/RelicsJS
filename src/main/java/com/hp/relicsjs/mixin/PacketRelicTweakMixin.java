package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.client.screen.description.misc.DescriptionUtils;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilityData;
import it.hurts.sskirillss.relics.network.packets.leveling.PacketRelicTweak;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * 拦截 PacketRelicTweak 的 enqueueWork 主线程任务：
 * 派发 RelicEvents.abilityUpgrade / reroll / reset，支持取消与自定义经验/点数消耗。
 */
@Mixin(value = PacketRelicTweak.class, remap = false)
public abstract class PacketRelicTweakMixin {
    @Shadow
    @Final
    private int container;
    @Shadow
    @Final
    private int slot;
    @Shadow
    @Final
    private String ability;
    @Shadow
    @Final
    private PacketRelicTweak.Operation operation;

    @Redirect(
            method = "handle(Ljava/util/function/Supplier;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkEvent$Context;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;")
    )
    private CompletableFuture<Void> relicsjs$wrapTweakWork(NetworkEvent.Context netCtx, Runnable original, Supplier<NetworkEvent.Context> ctxSupplier) {
        return netCtx.enqueueWork(() -> {
            if (!relicsjs$handleCustomTweak(netCtx)) {
                original.run();
            }
        });
    }

    /**
     * 若事件被取消或消耗被改写并已由本方法执行，返回 true 以跳过原版逻辑；否则返回 false 放行原版逻辑。
     */
    private boolean relicsjs$handleCustomTweak(NetworkEvent.Context netCtx) {
        if (operation == null) {
            return false;
        }
        boolean listenUpgrade = operation == PacketRelicTweak.Operation.UPGRADE && RelicEvents.ABILITY_UPGRADE.hasListeners();
        boolean listenReroll = operation == PacketRelicTweak.Operation.REROLL && RelicEvents.REROLL.hasListeners();
        boolean listenReset = operation == PacketRelicTweak.Operation.RESET && RelicEvents.RESET.hasListeners();
        if (!listenUpgrade && !listenReroll && !listenReset) {
            return false;
        }

        ServerPlayer player = netCtx.getSender();
        if (player == null || player.containerMenu.containerId != container) {
            return false;
        }
        ItemStack stack = DescriptionUtils.gatherRelicStack(player, slot);
        if (!(stack.getItem() instanceof IRelicItem relic)) {
            return false;
        }
        AbilityData abilityData = relic.getAbilityData(ability);
        if (abilityData == null) {
            return false;
        }

        try {
            if (listenUpgrade) {
                if (!relic.mayUpgrade(stack, ability)) {
                    return false;
                }
                int baseXp = relic.getUpgradeRequiredExperience(stack, ability);
                int basePts = abilityData.getRequiredPoints();
                RelicLifecycleEventJS.AbilityUpgradeEventJS jsEvent = new RelicLifecycleEventJS.AbilityUpgradeEventJS(
                        player, stack, relic, ability, baseXp, basePts
                );
                EventResult res = RelicEvents.ABILITY_UPGRADE.post(ScriptType.SERVER, jsEvent);
                if (res.interruptFalse()) {
                    return true;
                }
                if (jsEvent.isModified()) {
                    int xpCost = jsEvent.getXpCost();
                    int ptsCost = jsEvent.getPointsCost();
                    if (EntityUtils.getPlayerTotalExperience(player) >= xpCost && relic.getPoints(stack) >= ptsCost) {
                        if (xpCost > 0) {
                            player.giveExperiencePoints(-xpCost);
                        }
                        relic.setAbilityPoints(stack, ability, relic.getAbilityPoints(stack, ability) + 1);
                        if (ptsCost > 0) {
                            relic.addPoints(stack, -ptsCost);
                        }
                    }
                    return true;
                }
            } else if (listenReroll) {
                if (!relic.mayReroll(stack, ability)) {
                    return false;
                }
                int baseXp = relic.getRerollRequiredExperience(ability);
                RelicLifecycleEventJS.RerollEventJS jsEvent = new RelicLifecycleEventJS.RerollEventJS(
                        player, stack, relic, ability, baseXp
                );
                EventResult res = RelicEvents.REROLL.post(ScriptType.SERVER, jsEvent);
                if (res.interruptFalse()) {
                    return true;
                }
                if (jsEvent.isXpCostModified()) {
                    int xpCost = jsEvent.getXpCost();
                    if (EntityUtils.getPlayerTotalExperience(player) >= xpCost) {
                        if (xpCost > 0) {
                            player.giveExperiencePoints(-xpCost);
                        }
                        relic.randomizeStats(stack, ability);
                    }
                    return true;
                }
            } else if (listenReset) {
                if (!relic.mayReset(stack, ability)) {
                    return false;
                }
                int baseXp = relic.getResetRequiredExperience(stack, ability);
                RelicLifecycleEventJS.ResetEventJS jsEvent = new RelicLifecycleEventJS.ResetEventJS(
                        player, stack, relic, ability, baseXp
                );
                EventResult res = RelicEvents.RESET.post(ScriptType.SERVER, jsEvent);
                if (res.interruptFalse()) {
                    return true;
                }
                if (jsEvent.isXpCostModified()) {
                    int xpCost = jsEvent.getXpCost();
                    if (EntityUtils.getPlayerTotalExperience(player) >= xpCost) {
                        if (xpCost > 0) {
                            player.giveExperiencePoints(-xpCost);
                        }
                        int refund = relic.getAbilityPoints(stack, ability) * abilityData.getRequiredPoints();
                        relic.addPoints(stack, refund);
                        relic.setAbilityPoints(stack, ability, 0);
                    }
                    return true;
                }
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in PacketRelicTweak event dispatch", t);
        }
        return false;
    }
}
