package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationContext;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * 背包 / 手持型自定义遗物实现（'relics:item'）：
 * 继承 RelicItem，无需穿戴 Curios 槽位，在背包或手持时生效（类似时之凝块 / 末影法杖）。
 */
public class CustomPortableRelicItem extends RelicItem {
    private final RelicItemBuilder.CompiledSpec spec;

    public CustomPortableRelicItem(Item.Properties properties, RelicItemBuilder.CompiledSpec spec) {
        super(properties);
        this.spec = spec;
    }

    private RelicItemBuilder.CompiledSpec resolveSpec() {
        return this.spec != null ? this.spec : RelicItemBuilder.currentConstructingSpec();
    }

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        RelicItemBuilder.CompiledSpec active = resolveSpec();
        return active != null ? active.template() : RelicTemplate.builder().build();
    }

    @Override
    public String getConfigRoute() {
        RelicItemBuilder.CompiledSpec active = resolveSpec();
        return active != null ? active.itemId().getNamespace() : RelicsJS.MOD_ID;
    }

    @Override
    public void activateAbility(AbilityActivationContext context) {
        Consumer<RelicRuntimeContextJS> callback = spec.activationCallbacks().get(context.abilityData().getId());
        if (callback != null) {
            try {
                callback.accept(RelicRuntimeContextJS.activation(context));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onActivate callback for relic {} ability {}",
                        spec.itemId(), context.abilityData().getId(), t);
            }
        }
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (spec.inventoryTickCallback() != null && entity instanceof LivingEntity living) {
            try {
                spec.inventoryTickCallback().accept(level, living, stack, slotId, isSelected, RelicRuntimeContextJS.general(living, stack, this));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onInventoryTick callback for relic {}", spec.itemId(), t);
            }
        }
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (spec.useCallback() != null) {
            try {
                Boolean handled = spec.useCallback().apply(level, player, hand, stack, RelicRuntimeContextJS.general(player, stack, this));
                if (Boolean.TRUE.equals(handled)) {
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onUse callback for relic {}", spec.itemId(), t);
            }
        }
        return super.use(level, player, hand);
    }
}
