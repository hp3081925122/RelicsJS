package com.hp.relicsjs.kubejs.builder;

import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicSlotModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 传递给自定义遗物各类回调（onActivate / onCurioTick / attributeModifiers / slotModifiers / predicate 等）的统一运行时上下文（1.20.1）。
 */
public class RelicRuntimeContextJS {
    @Nullable
    private final LivingEntity entity;
    private final ItemStack stack;
    private final IRelicItem relic;
    @Nullable
    private final String abilityId;
    @Nullable
    private final CastType castType;
    @Nullable
    private final CastStage castStage;
    @Nullable
    private final RelicAttributeModifier.RelicAttributeModifierBuilder attributeBuilder;
    @Nullable
    private final RelicSlotModifier.RelicSlotModifierBuilder slotBuilder;

    public RelicRuntimeContextJS(
            @Nullable LivingEntity entity,
            ItemStack stack,
            IRelicItem relic,
            @Nullable String abilityId,
            @Nullable CastType castType,
            @Nullable CastStage castStage,
            @Nullable RelicAttributeModifier.RelicAttributeModifierBuilder attributeBuilder,
            @Nullable RelicSlotModifier.RelicSlotModifierBuilder slotBuilder
    ) {
        this.entity = entity;
        this.stack = stack;
        this.relic = relic;
        this.abilityId = abilityId;
        this.castType = castType;
        this.castStage = castStage;
        this.attributeBuilder = attributeBuilder;
        this.slotBuilder = slotBuilder;
    }

    public static RelicRuntimeContextJS general(@Nullable LivingEntity entity, ItemStack stack, IRelicItem relic) {
        return new RelicRuntimeContextJS(entity, stack, relic, null, null, null, null, null);
    }

    public static RelicRuntimeContextJS activation(Player player, ItemStack stack, IRelicItem relic, String abilityId, CastType type, CastStage stage) {
        return new RelicRuntimeContextJS(player, stack, relic, abilityId, type, stage, null, null);
    }

    public static RelicRuntimeContextJS predicate(Player player, ItemStack stack, IRelicItem relic, String abilityId) {
        return new RelicRuntimeContextJS(player, stack, relic, abilityId, relic.getAbilityCastData(abilityId).getType(), null, null, null);
    }

    public static RelicRuntimeContextJS forAttributes(ItemStack stack, IRelicItem relic, RelicAttributeModifier.RelicAttributeModifierBuilder builder) {
        return new RelicRuntimeContextJS(null, stack, relic, null, null, null, builder, null);
    }

    public static RelicRuntimeContextJS forSlots(ItemStack stack, IRelicItem relic, RelicSlotModifier.RelicSlotModifierBuilder builder) {
        return new RelicRuntimeContextJS(null, stack, relic, null, null, null, null, builder);
    }

    // ===== 基础上下文属性 =====

    @Nullable
    public LivingEntity getEntity() {
        return entity;
    }

    @Nullable
    public Player getPlayer() {
        return entity instanceof Player p ? p : null;
    }

    @Nullable
    public Level getLevel() {
        return entity != null ? entity.level() : null;
    }

    public boolean isClientSide() {
        return entity != null && entity.level().isClientSide();
    }

    public ItemStack getStack() {
        return stack;
    }

    public IRelicItem getRelic() {
        return relic;
    }

    @Nullable
    public String getAbilityId() {
        return abilityId;
    }

    public String getStage() {
        return castStage == null ? "" : castStage.name().toLowerCase(Locale.ROOT);
    }

    public String getActivationType() {
        return castType == null ? "none" : castType.name().toLowerCase(Locale.ROOT);
    }

    // ===== 遗物等级、经验、点数与品质 =====

    public int getRelicLevel() {
        return relic.getLevel(stack);
    }

    public int getMaxLevel() {
        return relic.getLevelingData().getMaxLevel();
    }

    public int getPoints() {
        return relic.getPoints(stack);
    }

    public void addPoints(int delta) {
        relic.addPoints(stack, delta);
    }

    public int getQuality() {
        return relic.getRelicQuality(stack);
    }

    public int getExperience() {
        return relic.getExperience(stack);
    }

    public boolean addExperience(int amount) {
        return entity != null
                ? relic.addExperience(entity, stack, amount)
                : relic.addExperience(stack, amount);
    }

    /**
     * 兼容 1.21.1 脚本签名的三参/二参经验写入（1.20.1 不区分经验来源，自动转发至 addExperience）。
     */
    public boolean addExperience(String ignoredSource, double amount) {
        return addExperience((int) Math.round(amount));
    }

    public boolean addExperience(String ignoredAbility, String ignoredSource, double amount) {
        return addExperience((int) Math.round(amount));
    }

    public void spreadExperience(int amount) {
        if (entity != null) {
            relic.spreadExperience(entity, stack, amount);
        }
    }

    // ===== 技能可用性、加点、数值与冷却 =====

    public boolean isAbilityUnlocked(String id) {
        return relic.canUseAbility(stack, id);
    }

    public boolean isAbilityAvailable(String id) {
        return relic.canUseAbility(stack, id);
    }

    public boolean canUse(String id) {
        return relic.canUseAbility(stack, id);
    }

    public int getAbilityPoints(String id) {
        return relic.getAbilityPoints(stack, id);
    }

    public double stat(String statId) {
        return abilityId == null ? 0D : relic.getAbilityValue(stack, abilityId, statId);
    }

    public double stat(String targetAbility, String statId) {
        return relic.getAbilityValue(stack, targetAbility, statId);
    }

    public int getCooldown() {
        return abilityId == null ? 0 : relic.getAbilityCooldown(stack, abilityId);
    }

    public int getCooldown(String targetAbility) {
        return relic.getAbilityCooldown(stack, targetAbility);
    }

    public void setCooldown(int ticks) {
        if (abilityId != null) {
            relic.setAbilityCooldown(stack, abilityId, ticks);
        }
    }

    public void setCooldown(String targetAbility, int ticks) {
        relic.setAbilityCooldown(stack, targetAbility, ticks);
    }

    public void addCooldown(int ticks) {
        if (abilityId != null) {
            relic.addAbilityCooldown(stack, abilityId, ticks);
        }
    }

    public boolean isOnCooldown() {
        return abilityId != null && relic.isAbilityOnCooldown(stack, abilityId);
    }

    public boolean isOnCooldown(String targetAbility) {
        return relic.isAbilityOnCooldown(stack, targetAbility);
    }

    public boolean isTicking() {
        return abilityId != null && relic.isAbilityTicking(stack, abilityId);
    }

    public boolean isTicking(String targetAbility) {
        return relic.isAbilityTicking(stack, targetAbility);
    }

    public void setTicking(boolean ticking) {
        if (abilityId != null) {
            relic.setAbilityTicking(stack, abilityId, ticking);
        }
    }

    // ===== 动态属性修饰与额外 Curios 槽位 =====

    public RelicRuntimeContextJS addAttribute(Object attributeId, double amount, Object operation) {
        if (attributeBuilder == null) {
            return this;
        }
        Holder<Attribute> holder = RelicsTypeParsers.parseAttribute(attributeId);
        if (holder != null) {
            AttributeModifier.Operation op = RelicsTypeParsers.parseAttributeOperation(operation);
            attributeBuilder.attribute(new RelicAttributeModifier.Modifier(holder, (float) amount, op));
        }
        return this;
    }

    public RelicRuntimeContextJS addAttribute(Object attributeId, double amount) {
        return addAttribute(attributeId, amount, AttributeModifier.Operation.ADDITION);
    }

    public RelicRuntimeContextJS addSlot(String slotId, int count) {
        if (slotBuilder != null && slotId != null && !slotId.isBlank() && count != 0) {
            slotBuilder.entry(Pair.of(slotId.trim(), count));
        }
        return this;
    }
}
