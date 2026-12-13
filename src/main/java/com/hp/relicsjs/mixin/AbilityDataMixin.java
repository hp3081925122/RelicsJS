package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationStage;
import it.hurts.sskirillss.relics.api.relics.data.AbilitiesData;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截任意遗物主动技能激活（AbilityData#activate）与品质重随（AbilityData#reroll），派发 RelicEvents 对应事件。
 */
@Mixin(value = AbilityData.class, remap = false)
public abstract class AbilityDataMixin {

    @Shadow
    public abstract AbilityTemplate getTemplate();

    @Shadow
    public abstract AbilitiesData getAbilitiesData();

    @Shadow
    public abstract boolean canPlayerActivate(Player player);

    @Shadow
    public abstract boolean mayReroll();

    @Shadow
    public abstract int getRerollPlayerExperienceCost();

    @Shadow
    public abstract void randomizeStats();

    @Inject(method = "activate(Lnet/minecraft/world/entity/player/Player;Lit/hurts/sskirillss/relics/api/relics/abilities/activation/AbilityActivationStage;)Z", at = @At("HEAD"), cancellable = true)
    private void relicsjs$onActivate(Player player, AbilityActivationStage stage, CallbackInfoReturnable<Boolean> cir) {
        if (!RelicEvents.ABILITY_ACTIVATE.hasListeners()) {
            return;
        }
        AbilityTemplate template = getTemplate();
        if (template == null || !template.getActivation().isActive()) {
            return;
        }
        ItemStack stack = getAbilitiesData().getRelicData().getStack();
        if (!(stack.getItem() instanceof IRelicItem) || !canPlayerActivate(player)) {
            return;
        }
        try {
            AbilityData self = (AbilityData) (Object) this;
            RelicLifecycleEventJS.AbilityActivateEventJS jsEvent = new RelicLifecycleEventJS.AbilityActivateEventJS(
                    player, stack, self, template.getActivation().getType(), stage
            );
            EventResult result = RelicEvents.ABILITY_ACTIVATE.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                cir.setReturnValue(false);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.abilityActivate", t);
        }
    }

    @Inject(method = "reroll()Z", at = @At("HEAD"), cancellable = true)
    private void relicsjs$onReroll(CallbackInfoReturnable<Boolean> cir) {
        if (!RelicEvents.REROLL.hasListeners()) {
            return;
        }
        LivingEntity entity = getAbilitiesData().getRelicData().getEntity();
        if (!(entity instanceof Player player) || !mayReroll()) {
            return;
        }
        int baseCost = getRerollPlayerExperienceCost();
        try {
            AbilityData self = (AbilityData) (Object) this;
            ItemStack stack = getAbilitiesData().getRelicData().getStack();
            RelicLifecycleEventJS.RerollEventJS jsEvent = new RelicLifecycleEventJS.RerollEventJS(player, stack, self, baseCost);
            EventResult result = RelicEvents.REROLL.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                cir.setReturnValue(false);
                return;
            }
            if (jsEvent.isXpCostModified()) {
                int customCost = jsEvent.getXpCost();
                if (EntityUtils.getPlayerTotalExperience(player) < customCost) {
                    cir.setReturnValue(false);
                    return;
                }
                if (customCost > 0) {
                    player.giveExperiencePoints(-customCost);
                }
                randomizeStats();
                cir.setReturnValue(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.reroll", t);
        }
    }
}
