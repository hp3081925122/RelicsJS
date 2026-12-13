package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import it.hurts.sskirillss.relics.network.packets.abilities.SpellCastPacket;
import it.hurts.sskirillss.relics.system.casts.abilities.AbilityReference;
import net.minecraft.nbt.CompoundTag;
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
 * 拦截 SpellCastPacket 的 enqueueWork 主线程施法任务，派发 RelicEvents.abilityActivate 支持取消。
 */
@Mixin(value = SpellCastPacket.class, remap = false)
public abstract class SpellCastPacketMixin {
    @Shadow
    @Final
    private CastType type;
    @Shadow
    @Final
    private CastStage stage;
    @Shadow
    @Final
    private CompoundTag ability;

    @Redirect(
            method = "handle(Ljava/util/function/Supplier;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/network/NetworkEvent$Context;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;")
    )
    private CompletableFuture<Void> relicsjs$wrapCastWork(NetworkEvent.Context netCtx, Runnable original, Supplier<NetworkEvent.Context> ctxSupplier) {
        return netCtx.enqueueWork(() -> {
            if (!relicsjs$isCastCancelled(netCtx)) {
                original.run();
            }
        });
    }

    private boolean relicsjs$isCastCancelled(NetworkEvent.Context netCtx) {
        if (!RelicEvents.ABILITY_ACTIVATE.hasListeners()) {
            return false;
        }
        ServerPlayer player = netCtx.getSender();
        if (player == null) {
            return false;
        }
        try {
            AbilityReference ref = new AbilityReference().deserializeNBT(ability);
            ItemStack stack = ref.getSlot().gatherStack(player);
            if (!(stack.getItem() instanceof IRelicItem relic)) {
                return false;
            }
            if (!relic.canPlayerUseActiveAbility(player, stack, ref.getId())) {
                return false;
            }
            RelicLifecycleEventJS.AbilityActivateEventJS jsEvent = new RelicLifecycleEventJS.AbilityActivateEventJS(
                    player, stack, relic, ref.getId(), type, stage
            );
            EventResult res = RelicEvents.ABILITY_ACTIVATE.post(ScriptType.SERVER, jsEvent);
            return res.interruptFalse();
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.abilityActivate", t);
            return false;
        }
    }
}
