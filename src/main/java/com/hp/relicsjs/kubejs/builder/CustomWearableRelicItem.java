package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationContext;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicSlotModifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.SlotContext;

import java.util.function.Consumer;

/**
 * Curios 穿戴型自定义遗物实现（'relics:relic'）：
 * 原生继承 WearableRelicItem（自动拥有遗物书页、研究星图、升级/重随/升阶/拆解、世界战利品注入与 Curios 穿戴），
 * 并将技能激活、动态属性、额外槽位、穿戴 tick、装备/卸下与背包 tick 全部回调给 KubeJS 脚本。
 */
public class CustomWearableRelicItem extends WearableRelicItem {
    private final RelicItemBuilder.CompiledSpec spec;

    public CustomWearableRelicItem(Item.Properties properties, RelicItemBuilder.CompiledSpec spec) {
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
    public RelicAttributeModifier getRelicAttributeModifiers(LivingEntity entity, ItemStack stack) {
        if (spec.attributeCallback() == null) {
            return super.getRelicAttributeModifiers(entity, stack);
        }
        RelicAttributeModifier.RelicAttributeModifierBuilder builder = RelicAttributeModifier.builder();
        try {
            spec.attributeCallback().accept(entity, stack, RelicRuntimeContextJS.forAttributes(entity, stack, this, builder));
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in attributeModifiers callback for relic {}", spec.itemId(), t);
        }
        return builder.build();
    }

    @Override
    public RelicSlotModifier getSlotModifiers(LivingEntity entity, ItemStack stack) {
        if (spec.slotCallback() == null) {
            return super.getSlotModifiers(entity, stack);
        }
        RelicSlotModifier.RelicSlotModifierBuilder builder = RelicSlotModifier.builder();
        try {
            spec.slotCallback().accept(entity, stack, RelicRuntimeContextJS.forSlots(entity, stack, this, builder));
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in slotModifiers callback for relic {}", spec.itemId(), t);
        }
        return builder.build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        super.curioTick(slotContext, stack);
        if (spec.curioTickCallback() != null) {
            try {
                spec.curioTickCallback().accept(slotContext, stack, RelicRuntimeContextJS.general(slotContext.entity(), stack, this));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onCurioTick callback for relic {}", spec.itemId(), t);
            }
        }
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        super.onEquip(slotContext, prevStack, stack);
        if (spec.equipCallback() != null) {
            try {
                spec.equipCallback().accept(slotContext, prevStack, stack, RelicRuntimeContextJS.general(slotContext.entity(), stack, this));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onEquip callback for relic {}", spec.itemId(), t);
            }
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);
        if (spec.unequipCallback() != null) {
            try {
                spec.unequipCallback().accept(slotContext, newStack, stack, RelicRuntimeContextJS.general(slotContext.entity(), stack, this));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onUnequip callback for relic {}", spec.itemId(), t);
            }
        }
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        if (spec.canEquipPredicate() != null) {
            try {
                return spec.canEquipPredicate().test(slotContext, stack, RelicRuntimeContextJS.general(slotContext.entity(), stack, this));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in canEquip callback for relic {}", spec.itemId(), t);
            }
        }
        return super.canEquip(slotContext, stack);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return spec.equipFromUse();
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
