package com.hp.relicsjs.kubejs.builder;

import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationContext;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationPredicateContext;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationStage;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationType;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.api.relics.data.AbilityMetricData;
import it.hurts.sskirillss.relics.api.relics.data.AbilityStatData;
import it.hurts.sskirillss.relics.api.relics.data.LevelingData;
import it.hurts.sskirillss.relics.api.relics.data.RelicData;
import it.hurts.sskirillss.relics.api.relics.data.SynergyData;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicSlotModifier;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 传递给自定义遗物回调（onActivate / onCurioTick / attributeModifiers / slotModifiers / predicate 等）的统一运行时上下文。
 * 让脚本用极简写法读取技能数值、冷却、模式、阶位、经验、统计指标，并写入动态属性或饰品槽。
 */
public class RelicRuntimeContextJS {
    @Nullable
    private final LivingEntity entity;
    private final ItemStack stack;
    private final RelicData relicData;
    @Nullable
    private final String abilityId;
    @Nullable
    private final AbilityData abilityData;
    @Nullable
    private final AbilityActivationType activationType;
    @Nullable
    private final AbilityActivationStage activationStage;
    @Nullable
    private final RelicAttributeModifier.RelicAttributeModifierBuilder attributeBuilder;
    @Nullable
    private final RelicSlotModifier.RelicSlotModifierBuilder slotBuilder;

    public RelicRuntimeContextJS(
            @Nullable LivingEntity entity,
            ItemStack stack,
            RelicData relicData,
            @Nullable String abilityId,
            @Nullable AbilityData abilityData,
            @Nullable AbilityActivationType activationType,
            @Nullable AbilityActivationStage activationStage,
            @Nullable RelicAttributeModifier.RelicAttributeModifierBuilder attributeBuilder,
            @Nullable RelicSlotModifier.RelicSlotModifierBuilder slotBuilder
    ) {
        this.entity = entity;
        this.stack = stack;
        this.relicData = relicData;
        this.abilityId = abilityId;
        this.abilityData = abilityData;
        this.activationType = activationType;
        this.activationStage = activationStage;
        this.attributeBuilder = attributeBuilder;
        this.slotBuilder = slotBuilder;
    }

    public static RelicRuntimeContextJS general(@Nullable LivingEntity entity, ItemStack stack, IRelicItem relic) {
        return new RelicRuntimeContextJS(entity, stack, relic.getRelicData(entity, stack), null, null, null, null, null, null);
    }

    public static RelicRuntimeContextJS activation(AbilityActivationContext ctx) {
        AbilityData ab = ctx.abilityData();
        return new RelicRuntimeContextJS(
                ctx.player(),
                ctx.stack(),
                ab.getAbilitiesData().getRelicData(),
                ab.getId(),
                ab,
                ctx.type(),
                ctx.stage(),
                null,
                null
        );
    }

    public static RelicRuntimeContextJS predicate(AbilityActivationPredicateContext ctx) {
        AbilityData ab = ctx.abilityData();
        return new RelicRuntimeContextJS(
                ctx.player(),
                ctx.stack(),
                ab.getAbilitiesData().getRelicData(),
                ab.getId(),
                ab,
                ab.getActivationType(),
                null,
                null,
                null
        );
    }

    public static RelicRuntimeContextJS forAttributes(@Nullable LivingEntity entity, ItemStack stack, IRelicItem relic, RelicAttributeModifier.RelicAttributeModifierBuilder builder) {
        return new RelicRuntimeContextJS(entity, stack, relic.getRelicData(entity, stack), null, null, null, null, builder, null);
    }

    public static RelicRuntimeContextJS forSlots(@Nullable LivingEntity entity, ItemStack stack, IRelicItem relic, RelicSlotModifier.RelicSlotModifierBuilder builder) {
        return new RelicRuntimeContextJS(entity, stack, relic.getRelicData(entity, stack), null, null, null, null, null, builder);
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

    public RelicData getRelicData() {
        return relicData;
    }

    @Nullable
    public String getAbilityId() {
        return abilityId;
    }

    @Nullable
    public AbilityData getAbilityData() {
        return abilityData;
    }

    @Nullable
    public AbilityData getAbility(String id) {
        return relicData.getAbilitiesData().getAbilityData(id);
    }

    /**
     * 当前激活阶段小写名：'start' / 'tick' / 'end'，非激活回调返回空串。
     */
    public String getStage() {
        return activationStage == null ? "" : activationStage.name().toLowerCase(Locale.ROOT);
    }

    /**
     * 当前激活类型小写名：如 'instantaneous' / 'toggleable' / 'chargeable'。
     */
    public String getActivationType() {
        return activationType == null ? "none" : activationType.name().toLowerCase(Locale.ROOT);
    }

    // ===== 遗物等级、经验、阶位与品质 =====

    public int getRelicLevel() {
        return relicData.getLevelingData().getLevel();
    }

    public int getMaxLevel() {
        return relicData.calculateMaxLevel();
    }

    public int getRank() {
        return relicData.getLevelingData().getRank();
    }

    public int getQuality() {
        return relicData.calculateQuality();
    }

    public boolean isFlawless() {
        return relicData.isFlawless();
    }

    public double getExperience() {
        return relicData.getLevelingData().getExperience();
    }

    public boolean addExperience(double amount) {
        return relicData.getLevelingData().addExperience(amount);
    }

    /**
     * 为当前触发技能增加指定来源的经验值。
     */
    public boolean addExperience(String experienceSource, double amount) {
        if (abilityId == null) {
            return addExperience(amount);
        }
        return addExperience(abilityId, experienceSource, amount);
    }

    public boolean addExperience(String targetAbility, String experienceSource, double amount) {
        LevelingData leveling = relicData.getLevelingData();
        return leveling.addExperience(targetAbility, experienceSource, amount);
    }

    // ===== 技能状态、模式、冷却、蓄力与数值 =====

    public boolean isAbilityUnlocked(String id) {
        AbilityData data = getAbility(id);
        return data != null && data.isUnlocked();
    }

    public boolean isAbilityAvailable(String id) {
        AbilityData data = getAbility(id);
        return data != null && data.isAvailable();
    }

    public boolean canUse(String id) {
        AbilityData data = getAbility(id);
        return data != null && data.canPlayerUse(entity);
    }

    public double stat(String statId) {
        return abilityData == null ? 0D : readStat(abilityData, statId, false);
    }

    public double stackedStat(String statId) {
        return abilityData == null ? 0D : readStat(abilityData, statId, true);
    }

    public double stat(String targetAbility, String statId) {
        AbilityData data = getAbility(targetAbility);
        return data == null ? 0D : readStat(data, statId, false);
    }

    public double stackedStat(String targetAbility, String statId) {
        AbilityData data = getAbility(targetAbility);
        return data == null ? 0D : readStat(data, statId, true);
    }

    private static double readStat(AbilityData data, String statId, boolean stacked) {
        AbilityStatData statData = data.getStatData(statId);
        if (statData.getTemplate() == null) {
            return 0D;
        }
        return stacked ? statData.getStackedValue() : statData.getValue();
    }

    public int getCooldown() {
        return abilityData == null ? 0 : abilityData.getActivationCooldown();
    }

    public int getCooldown(String targetAbility) {
        AbilityData data = getAbility(targetAbility);
        return data == null ? 0 : data.getActivationCooldown();
    }

    public void setCooldown(int ticks) {
        if (abilityData != null) {
            abilityData.setActivationCooldown(ticks);
        }
    }

    public void setCooldown(String targetAbility, int ticks) {
        AbilityData data = getAbility(targetAbility);
        if (data != null) {
            data.setActivationCooldown(ticks);
        }
    }

    public void addCooldown(int ticks) {
        if (abilityData != null) {
            abilityData.addActivationCooldown(ticks);
        }
    }

    public boolean isOnCooldown() {
        return abilityData != null && abilityData.isActivationOnCooldown();
    }

    public boolean isOnCooldown(String targetAbility) {
        AbilityData data = getAbility(targetAbility);
        return data != null && data.isActivationOnCooldown();
    }

    public int getCharge() {
        return abilityData == null ? 0 : abilityData.getActivationCharge();
    }

    public void setCharge(int charge) {
        if (abilityData != null) {
            abilityData.setActivationCharge(charge);
        }
    }

    public boolean isTicking() {
        return abilityData != null && abilityData.isActivationTicking();
    }

    public boolean isTicking(String targetAbility) {
        AbilityData data = getAbility(targetAbility);
        return data != null && data.isActivationTicking();
    }

    public String getMode() {
        return abilityData == null ? "" : abilityData.getMode();
    }

    public String mode(String targetAbility) {
        AbilityData data = getAbility(targetAbility);
        return data == null ? "" : data.getMode();
    }

    public void setMode(String mode) {
        if (abilityData != null) {
            abilityData.setMode(mode);
        }
    }

    public void setMode(String targetAbility, String mode) {
        AbilityData data = getAbility(targetAbility);
        if (data != null) {
            data.setMode(mode);
        }
    }

    public boolean cycleMode() {
        Player p = getPlayer();
        return abilityData != null && p != null && abilityData.cycleMode(p);
    }

    public boolean hasRankModifier(String modifierId) {
        return abilityData != null && abilityData.getRankModifierData(modifierId).isEnabled();
    }

    public boolean hasRankModifier(String targetAbility, String modifierId) {
        AbilityData data = getAbility(targetAbility);
        return data != null && data.getRankModifierData(modifierId).isEnabled();
    }

    // ===== 统计指标 =====

    public void addMetric(String metricId, double delta) {
        if (abilityData != null) {
            AbilityMetricData metric = abilityData.getStatisticData().getMetricData(metricId);
            metric.addValue(delta);
        }
    }

    public void addMetric(String targetAbility, String metricId, double delta) {
        AbilityData data = getAbility(targetAbility);
        if (data != null) {
            data.getStatisticData().getMetricData(metricId).addValue(delta);
        }
    }

    public void setMetric(String metricId, double value) {
        if (abilityData != null) {
            abilityData.getStatisticData().getMetricData(metricId).setValue(value);
        }
    }

    public double getMetric(String metricId) {
        return abilityData == null ? 0D : abilityData.getStatisticData().getMetricData(metricId).getValue();
    }

    // ===== 协同羁绊查询 =====

    public boolean isSynergyUnlocked(String synergyId) {
        SynergyData data = relicData.getAbilitiesData().getSynergyData(synergyId);
        return data != null && data.isUnlocked();
    }

    public double synergyStat(String synergyId, String statId) {
        SynergyData data = relicData.getAbilitiesData().getSynergyData(synergyId);
        return data == null ? 0D : data.getStatData(statId).getValue();
    }

    // ===== 动态属性修饰与额外 Curios 槽位写入 =====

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
        return addAttribute(attributeId, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    public RelicRuntimeContextJS addSlot(String slotId, int count) {
        if (slotBuilder != null && slotId != null && !slotId.isBlank() && count != 0) {
            slotBuilder.modifier(slotId.trim(), count);
        }
        return this;
    }
}
