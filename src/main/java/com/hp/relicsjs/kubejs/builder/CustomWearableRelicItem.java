package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicSlotModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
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
 * Curios 穿戴型自定义遗物实现（'relics:relic'，1.20.1 Forge）：
 * 继承 RelicItem，完整支持遗物详情书页、升级/重随/重置、主动施法、宝箱掉落、动态属性与额外饰品槽以及全生命周期回调。
 */
public class CustomWearableRelicItem extends RelicItem {
    private final RelicItemBuilder.CompiledSpec spec;

    public CustomWearableRelicItem(Item.Properties properties, RelicItemBuilder.CompiledSpec spec) {
        super(properties);
        this.spec = spec;
    }

    private RelicItemBuilder.CompiledSpec resolveSpec() {
        return this.spec != null ? this.spec : RelicItemBuilder.CONSTRUCTING_SPEC.get();
    }

    @Override
    public RelicData constructDefaultRelicData() {
        RelicItemBuilder.CompiledSpec active = resolveSpec();
        return active != null ? active.relicData() : RelicData.builder().build();
    }

    @Override
    public void castActiveAbility(ItemStack stack, Player player, String ability, CastType type, CastStage stage) {
        Consumer<RelicRuntimeContextJS> callback = resolveSpec().activationCallbacks().get(ability);
        if (callback != null) {
            try {
                callback.accept(RelicRuntimeContextJS.activation(player, stack, this, ability, type, stage));
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in onActivate callback for relic {} ability {}",
                        resolveSpec().itemId(), ability, t);
            }
        }
    }

    @Override
    public RelicAttributeModifier getAttributeModifiers(ItemStack stack) {
        RelicItemBuilder.CompiledSpec active = resolveSpec();
        if (active == null || active.attributeCallback() == null) {
            return super.getAttributeModifiers(stack);
        }
        RelicAttributeModifier.RelicAttributeModifierBuilder builder = RelicAttributeModifier.builder();
        try {
            active.attributeCallback().accept(stack, RelicRuntimeContextJS.forAttributes(stack, this, builder));
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in attributeModifiers callback for relic {}", active.itemId(), t);
        }
        return builder.build();
    }

    @Override
    public RelicSlotModifier getSlotModifiers(ItemStack stack) {
        RelicItemBuilder.CompiledSpec active = resolveSpec();
        if (active == null || active.slotCallback() == null) {
            return super.getSlotModifiers(stack);
        }
        RelicSlotModifier.RelicSlotModifierBuilder builder = RelicSlotModifier.builder();
        try {
            active.slotCallback().accept(stack, RelicRuntimeContextJS.forSlots(stack, this, builder));
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in slotModifiers callback for relic {}", active.itemId(), t);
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
