package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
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

import java.util.function.Consumer;

/**
 * 背包 / 手持型自定义遗物实现（'relics:item'，1.20.1 Forge）：
 * 直接实现 IRelicItem，无需穿戴 Curios 槽位，可在背包或手持中激活技能与响应右键。
 */
public class CustomPortableRelicItem extends Item implements IRelicItem {
    private final RelicItemBuilder.CompiledSpec spec;

    public CustomPortableRelicItem(Item.Properties properties, RelicItemBuilder.CompiledSpec spec) {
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
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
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
