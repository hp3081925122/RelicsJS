package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.api.relic_containers.RelicContainer;
import it.hurts.sskirillss.relics.api.relics.AbilityMetricTemplate;
import it.hurts.sskirillss.relics.api.relics.AbilityStatisticTemplate;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.RelicMetricTemplate;
import it.hurts.sskirillss.relics.api.relics.RelicStatisticTemplate;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.VisibilityState;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationPredicateType;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationType;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatStackingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.api.relics.synergies.SynergyTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.AbilityConditionTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.RelicConditionTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.stats.SynergyStatTemplate;
import it.hurts.sskirillss.relics.api.scaling_models.ScalingModel;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.LevelingTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootEntry;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * RelicsTemplate 全功能流式 DSL：
 * 同一套构建器既用于自定义遗物（relics:relic / relics:item）的模板组装，
 * 也用于 RelicEvents.modifyTemplate 对原版或第三方遗物的增量修改。
 */
public final class RelicTemplateSpec {
    private RelicTemplateSpec() {
    }

    /**
     * 遗物模板顶层构建器。
     */
    public static class TemplateBuilderJS {
        private final ResourceLocation itemId;
        private final RelicTemplate.RelicTemplateBuilder delegate;
        private final Map<String, AbilityTemplate> abilities;
        private final Map<String, SynergyTemplate> synergies;
        private LevelingTemplate leveling;
        private LootTemplate loot;
        private RelicStatisticTemplate statistic;
        private final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks;
        private final Map<String, String> generatedLang;
        private final Map<String, ResourceLocation> abilityIconOverrides;
        private final Map<String, ResourceLocation> synergyIconOverrides;

        public TemplateBuilderJS(
                ResourceLocation itemId,
                @Nullable RelicTemplate base,
                @Nullable Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks,
                @Nullable Map<String, String> generatedLang,
                @Nullable Map<String, ResourceLocation> abilityIconOverrides,
                @Nullable Map<String, ResourceLocation> synergyIconOverrides
        ) {
            this.itemId = itemId;
            RelicTemplate source = base != null ? base : RelicTemplate.builder().build();
            this.delegate = source.toBuilder();
            this.abilities = new LinkedHashMap<>(source.getAbilities().getAbilities());
            this.synergies = new LinkedHashMap<>(source.getAbilities().getSynergies());
            this.leveling = source.getLeveling();
            this.loot = source.getLoot();
            this.statistic = source.getStatistic();
            this.activationCallbacks = activationCallbacks;
            this.generatedLang = generatedLang;
            this.abilityIconOverrides = abilityIconOverrides;
            this.synergyIconOverrides = synergyIconOverrides;
        }

        public TemplateBuilderJS activeContainers(List<?> containers) {
            List<RelicContainer> parsed = RelicsTypeParsers.parseContainers(containers);
            this.delegate.activeContainers(parsed.toArray(RelicContainer[]::new));
            return this;
        }

        public TemplateBuilderJS leveling(Consumer<LevelingBuilderJS> consumer) {
            LevelingBuilderJS builder = new LevelingBuilderJS(this.leveling);
            consumer.accept(builder);
            this.leveling = builder.build();
            return this;
        }

        public TemplateBuilderJS modifyLeveling(Consumer<LevelingBuilderJS> consumer) {
            return leveling(consumer);
        }

        public TemplateBuilderJS loot(Consumer<LootBuilderJS> consumer) {
            LootBuilderJS builder = new LootBuilderJS(this.loot);
            consumer.accept(builder);
            this.loot = builder.build();
            return this;
        }

        public TemplateBuilderJS modifyLoot(Consumer<LootBuilderJS> consumer) {
            return loot(consumer);
        }

        public TemplateBuilderJS ability(String id, Consumer<AbilityBuilderJS> consumer) {
            AbilityTemplate existing = this.abilities.get(id);
            AbilityBuilderJS builder = new AbilityBuilderJS(
                    this.itemId,
                    id,
                    existing,
                    this.activationCallbacks,
                    this.generatedLang,
                    this.abilityIconOverrides
            );
            consumer.accept(builder);
            this.abilities.put(id, builder.build());
            return this;
        }

        public TemplateBuilderJS modifyAbility(String id, Consumer<AbilityBuilderJS> consumer) {
            if (!this.abilities.containsKey(id)) {
                return this;
            }
            return ability(id, consumer);
        }

        public TemplateBuilderJS removeAbility(String id) {
            this.abilities.remove(id);
            return this;
        }

        public TemplateBuilderJS synergy(String id, Consumer<SynergyBuilderJS> consumer) {
            SynergyTemplate existing = this.synergies.get(id);
            SynergyBuilderJS builder = new SynergyBuilderJS(
                    this.itemId,
                    id,
                    existing,
                    this.generatedLang,
                    this.synergyIconOverrides
            );
            consumer.accept(builder);
            this.synergies.put(id, builder.build());
            return this;
        }

        public TemplateBuilderJS modifySynergy(String id, Consumer<SynergyBuilderJS> consumer) {
            if (!this.synergies.containsKey(id)) {
                return this;
            }
            return synergy(id, consumer);
        }

        public TemplateBuilderJS removeSynergy(String id) {
            this.synergies.remove(id);
            return this;
        }

        public TemplateBuilderJS metric(String id, String displayText, String formatMode) {
            RelicMetricTemplate.MetricTemplateBuilder mb = RelicMetricTemplate.builder(id)
                    .formatValue(buildMetricFormatter(formatMode));
            if (displayText != null && !displayText.isBlank()) {
                if (generatedLang != null) {
                    String key = "relics.description." + itemId.getPath() + ".statistic." + id;
                    generatedLang.put(key, displayText);
                    mb.component((entity, stack) -> Component.translatable(key));
                } else {
                    mb.component((entity, stack) -> Component.literal(displayText));
                }
            }
            this.statistic = this.statistic.toBuilder().metric(mb.build()).build();
            return this;
        }

        public RelicTemplate build() {
            AbilitiesTemplate abilitiesTemplate = AbilitiesTemplate.builder()
                    .abilities(new LinkedHashMap<>(this.abilities))
                    .synergies(new LinkedHashMap<>(this.synergies))
                    .build();
            return this.delegate
                    .abilities(abilitiesTemplate)
                    .leveling(this.leveling)
                    .loot(this.loot)
                    .statistic(this.statistic)
                    .build();
        }
    }

    /**
     * 升级与阶位成长模板构建器。
     */
    public static class LevelingBuilderJS {
        private final LevelingTemplate.LevelingTemplateBuilder delegate;

        public LevelingBuilderJS(@Nullable LevelingTemplate base) {
            this.delegate = base != null ? base.toBuilder() : LevelingTemplate.builder();
        }

        public LevelingBuilderJS scalingModel(Object model) {
            this.delegate.scalingModel(RelicsTypeParsers.parseScalingModel(model));
            return this;
        }

        public LevelingBuilderJS initialCost(double cost) {
            this.delegate.initialCost(Math.max(1D, cost));
            return this;
        }

        public LevelingBuilderJS step(double step) {
            this.delegate.step(Math.max(0D, step));
            return this;
        }

        public LevelingBuilderJS maxRank(int maxRank) {
            this.delegate.maxRank(Math.max(0, maxRank));
            return this;
        }

        public LevelingBuilderJS rankupCost(double cost) {
            this.delegate.rankupCost(Math.max(0D, cost));
            return this;
        }

        public LevelingTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 世界宝箱战利品模板构建器。
     */
    public static class LootBuilderJS {
        private final List<LootEntry> entries;

        public LootBuilderJS(@Nullable LootTemplate base) {
            this.entries = new ArrayList<>();
            if (base != null && base.getEntries() != null) {
                this.entries.addAll(base.getEntries());
            }
        }

        public LootBuilderJS clear() {
            this.entries.clear();
            return this;
        }

        public LootBuilderJS preset(String presetName) {
            LootEntry preset = RelicsTypeParsers.getLootPreset(presetName);
            if (preset != null) {
                this.entries.add(preset);
            }
            return this;
        }

        public LootBuilderJS preset(String presetName, int weightOverride) {
            LootEntry preset = RelicsTypeParsers.getLootPreset(presetName);
            if (preset != null) {
                preset.setWeight(Math.max(1, weightOverride));
                this.entries.add(preset);
            }
            return this;
        }

        public LootBuilderJS entry(Consumer<LootEntryBuilderJS> consumer) {
            LootEntryBuilderJS builder = new LootEntryBuilderJS();
            consumer.accept(builder);
            this.entries.add(builder.build());
            return this;
        }

        public LootTemplate build() {
            LootTemplate.LootTemplateBuilder builder = LootTemplate.builder();
            for (LootEntry entry : entries) {
                builder.entry(entry);
            }
            return builder.build();
        }
    }

    /**
     * 单条战利品匹配规则构建器。
     */
    public static class LootEntryBuilderJS {
        private final List<String> dimensions = new ArrayList<>();
        private final List<String> biomes = new ArrayList<>();
        private final List<String> tables = new ArrayList<>();
        private int weight = 100;

        public LootEntryBuilderJS dimension(String... dims) {
            for (String d : dims) {
                if (d != null && !d.isBlank()) {
                    dimensions.add(d.trim());
                }
            }
            return this;
        }

        public LootEntryBuilderJS biome(String... biomePatterns) {
            for (String b : biomePatterns) {
                if (b != null && !b.isBlank()) {
                    biomes.add(b.trim());
                }
            }
            return this;
        }

        public LootEntryBuilderJS table(String... tablePatterns) {
            for (String t : tablePatterns) {
                if (t != null && !t.isBlank()) {
                    tables.add(t.trim());
                }
            }
            return this;
        }

        public LootEntryBuilderJS weight(int weight) {
            this.weight = Math.max(1, weight);
            return this;
        }

        public LootEntry build() {
            List<String> dims = dimensions.isEmpty() ? List.of(".*") : new ArrayList<>(dimensions);
            List<String> bio = biomes.isEmpty() ? List.of(".*") : new ArrayList<>(biomes);
            List<String> tbl = tables.isEmpty() ? List.of("[\\w]+:chests\\/[\\w_\\/]*[\\w]+[\\w_\\/]*") : new ArrayList<>(tables);
            return LootEntry.builder()
                    .dimensions(dims)
                    .biomes(bio)
                    .tables(tbl)
                    .weight(weight)
                    .build();
        }
    }

    /**
     * 单个技能模板构建器。
     */
    public static class AbilityBuilderJS {
        private final ResourceLocation itemId;
        private final String abilityId;
        private final AbilityTemplate.AbilityTemplateBuilder delegate;
        private final Map<String, AbilityStatTemplate> stats;
        private final LinkedHashMap<String, ExperienceSourceTemplate> experienceSources;
        private final LinkedHashMap<String, AbilityMetricTemplate> metrics;
        private final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks;
        private final Map<String, String> generatedLang;
        private final Map<String, ResourceLocation> abilityIconOverrides;

        public AbilityBuilderJS(
                ResourceLocation itemId,
                String abilityId,
                @Nullable AbilityTemplate base,
                @Nullable Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks,
                @Nullable Map<String, String> generatedLang,
                @Nullable Map<String, ResourceLocation> abilityIconOverrides
        ) {
            this.itemId = itemId;
            this.abilityId = abilityId;
            this.delegate = base != null ? base.toBuilder() : AbilityTemplate.builder(abilityId);
            this.stats = base != null ? new LinkedHashMap<>(base.getStats()) : new LinkedHashMap<>();
            this.experienceSources = base != null
                    ? new LinkedHashMap<>(base.getExperienceSources().getSources())
                    : new LinkedHashMap<>();
            this.metrics = base != null
                    ? new LinkedHashMap<>(base.getStatistic().getMetrics())
                    : new LinkedHashMap<>();
            this.activationCallbacks = activationCallbacks;
            this.generatedLang = generatedLang;
            this.abilityIconOverrides = abilityIconOverrides;
        }

        public AbilityBuilderJS displayName(String name) {
            if (generatedLang != null && name != null) {
                generatedLang.put("relics.description." + itemId.getPath() + ".ability." + abilityId, name);
            }
            return this;
        }

        public AbilityBuilderJS description(String desc) {
            if (generatedLang != null && desc != null) {
                generatedLang.put("relics.description." + itemId.getPath() + ".ability." + abilityId + ".description", desc);
            }
            return this;
        }

        public AbilityBuilderJS modeText(String mode, String modeName, String modeDescription) {
            if (generatedLang != null && mode != null && !mode.isBlank()) {
                if (modeName != null) {
                    generatedLang.put("relics.description." + itemId.getPath() + ".ability." + abilityId + ".mode." + mode, modeName);
                }
                if (modeDescription != null) {
                    generatedLang.put("relics.description." + itemId.getPath() + ".ability." + abilityId + "." + mode + ".description", modeDescription);
                }
            }
            return this;
        }

        /**
         * 配置技能图标：支持完整贴图路径（如 'relics:textures/abilities/space_dissector/dissection.png' 或 'kubejs:textures/abilities/dash.png'）
         * 或短图标名（自动优先在物品命名空间查找，再回退 relics 命名空间与 missing.png）。
         */
        public AbilityBuilderJS icon(String iconPath) {
            if (iconPath == null || iconPath.isBlank()) {
                return this;
            }
            String trimmed = iconPath.trim();
            if (trimmed.contains(":") || trimmed.contains("/")) {
                ResourceLocation rl = normalizeTextureLocation(trimmed, itemId.getNamespace());
                if (rl != null) {
                    if (abilityIconOverrides != null) {
                        abilityIconOverrides.put(abilityId, rl);
                    }
                    RelicCustomRegistry.registerAbilityIcon(itemId, abilityId, rl);
                }
            } else {
                this.delegate.icon((player, stack, ab) -> trimmed);
            }
            return this;
        }

        public AbilityBuilderJS requiredLevel(int level) {
            this.delegate.requiredLevel(Math.max(0, level));
            return this;
        }

        public AbilityBuilderJS requiredRank(int rank) {
            this.delegate.requiredRank(Math.max(0, rank));
            return this;
        }

        public AbilityBuilderJS levelContribution(int contribution) {
            this.delegate.levelContribution(Math.max(0, contribution));
            return this;
        }

        public AbilityBuilderJS levelContributionRankModifier(double modifier) {
            this.delegate.levelContributionRankModifier(Math.max(0D, modifier));
            return this;
        }

        public AbilityBuilderJS levelWeight(int weight) {
            this.delegate.levelWeight(Math.max(1, weight));
            return this;
        }

        public AbilityBuilderJS modes(List<String> modes) {
            if (modes != null && !modes.isEmpty()) {
                this.delegate.modes(modes.toArray(String[]::new));
            }
            return this;
        }

        public AbilityBuilderJS activeContainers(List<?> containers) {
            List<RelicContainer> parsed = RelicsTypeParsers.parseContainers(containers);
            this.delegate.activeContainers(parsed.toArray(RelicContainer[]::new));
            return this;
        }

        public AbilityBuilderJS rankModifier(int rank, String modifierId) {
            return rankModifier(rank, modifierId, null);
        }

        public AbilityBuilderJS rankModifier(int rank, String modifierId, @Nullable String description) {
            this.delegate.rankModifier(Math.max(1, rank), modifierId);
            if (generatedLang != null && description != null) {
                generatedLang.put(
                        "relics.description." + itemId.getPath() + ".ability." + abilityId + ".rank_modifier." + modifierId,
                        description
                );
            }
            return this;
        }

        public AbilityBuilderJS passive() {
            this.delegate.passive();
            return this;
        }

        public AbilityBuilderJS activation(Object type) {
            AbilityActivationType parsed = RelicsTypeParsers.parseActivationType(type);
            this.delegate.activation(AbilityActivationTemplate.builder(parsed).build());
            return this;
        }

        public AbilityBuilderJS activation(Object type, Consumer<ActivationBuilderJS> consumer) {
            AbilityActivationType parsed = RelicsTypeParsers.parseActivationType(type);
            ActivationBuilderJS builder = new ActivationBuilderJS(parsed);
            consumer.accept(builder);
            this.delegate.activation(builder.build());
            return this;
        }

        public AbilityBuilderJS targeting(Object selectorType) {
            SelectorType selector = RelicsTypeParsers.parseSelectorType(selectorType);
            this.delegate.targeting(AbilityTargetingTemplate.builder().selector(selector).build());
            return this;
        }

        public AbilityBuilderJS stat(String statId, Consumer<AbilityStatBuilderJS> consumer) {
            AbilityStatTemplate existing = this.stats.get(statId);
            AbilityStatBuilderJS builder = new AbilityStatBuilderJS(statId, existing);
            consumer.accept(builder);
            this.stats.put(statId, builder.build());
            return this;
        }

        public AbilityBuilderJS modifyStat(String statId, Consumer<AbilityStatBuilderJS> consumer) {
            if (!this.stats.containsKey(statId)) {
                return this;
            }
            return stat(statId, consumer);
        }

        public AbilityBuilderJS removeStat(String statId) {
            this.stats.remove(statId);
            return this;
        }

        public AbilityBuilderJS experienceSource(String sourceId) {
            return experienceSource(sourceId, null);
        }

        public AbilityBuilderJS experienceSource(String sourceId, @Nullable String description) {
            this.experienceSources.put(sourceId, ExperienceSourceTemplate.builder(sourceId).build());
            if (generatedLang != null && description != null) {
                generatedLang.put(
                        "relics.description." + itemId.getPath() + ".ability." + abilityId + ".experience_source." + sourceId,
                        description
                );
            }
            return this;
        }

        public AbilityBuilderJS metric(String metricId, @Nullable String displayName, @Nullable String formatMode) {
            AbilityMetricTemplate metricTemplate = AbilityMetricTemplate.builder(metricId)
                    .formatValue(buildMetricFormatter(formatMode))
                    .build();
            this.metrics.put(metricId, metricTemplate);
            if (generatedLang != null && displayName != null) {
                generatedLang.put(
                        "relics.description." + itemId.getPath() + ".ability." + abilityId + ".statistic." + metricId,
                        displayName
                );
            }
            return this;
        }

        public AbilityBuilderJS research(Consumer<ResearchBuilderJS> consumer) {
            ResearchBuilderJS builder = new ResearchBuilderJS();
            consumer.accept(builder);
            this.delegate.research(builder.build());
            return this;
        }

        public AbilityBuilderJS clearResearch() {
            this.delegate.research(ResearchTemplate.builder().build());
            return this;
        }

        /**
         * 绑定当前技能触发时的运行时逻辑（仅自定义遗物生效）。
         */
        public AbilityBuilderJS onActivate(Consumer<RelicRuntimeContextJS> callback) {
            if (activationCallbacks != null && callback != null) {
                activationCallbacks.put(abilityId, callback);
            }
            return this;
        }

        public AbilityTemplate build() {
            ExperienceSourcesTemplate.ExperienceSourcesTemplateBuilder expBuilder = ExperienceSourcesTemplate.builder();
            for (ExperienceSourceTemplate source : experienceSources.values()) {
                expBuilder.source(source);
            }
            AbilityStatisticTemplate.StatisticTemplateBuilder statBuilder = AbilityStatisticTemplate.builder();
            for (AbilityMetricTemplate metric : metrics.values()) {
                statBuilder.metric(metric);
            }
            return this.delegate
                    .stats(new LinkedHashMap<>(this.stats))
                    .experienceSources(expBuilder.build())
                    .statistic(statBuilder.build())
                    .build();
        }
    }

    /**
     * 技能激活配置构建器（支持限定激活容器与自定义前置判定 Predicate）。
     */
    public static class ActivationBuilderJS {
        private final AbilityActivationTemplate.AbilityActivationTemplateBuilder delegate;

        public ActivationBuilderJS(AbilityActivationType type) {
            this.delegate = AbilityActivationTemplate.builder(type);
        }

        public ActivationBuilderJS containers(List<?> containers) {
            this.delegate.containers(RelicsTypeParsers.parseContainers(containers));
            return this;
        }

        public ActivationBuilderJS predicate(String id, Object type, Predicate<RelicRuntimeContextJS> predicate) {
            AbilityActivationPredicateType predicateType = RelicsTypeParsers.parsePredicateType(type);
            this.delegate.predicate(id, predicateType, ctx -> predicate.test(RelicRuntimeContextJS.predicate(ctx)));
            return this;
        }

        public AbilityActivationTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 技能属性模板构建器（初始区间、满级目标曲线、上下界、叠加规则与格式化）。
     */
    public static class AbilityStatBuilderJS {
        private final AbilityStatTemplate.StatTemplateBuilder delegate;

        public AbilityStatBuilderJS(String id, @Nullable AbilityStatTemplate base) {
            this.delegate = base != null ? base.toBuilder() : AbilityStatTemplate.builder(id);
        }

        public AbilityStatBuilderJS initialValue(double min, double max) {
            this.delegate.initialValue(min, max);
            return this;
        }

        public AbilityStatBuilderJS initialValue(double fixed) {
            this.delegate.initialValue(fixed, fixed);
            return this;
        }

        public AbilityStatBuilderJS targetValue(Object scalingModel, double target) {
            ScalingModel model = RelicsTypeParsers.parseScalingModel(scalingModel);
            this.delegate.targetValue(model, target);
            return this;
        }

        public AbilityStatBuilderJS targetValue(double target) {
            return targetValue("multiplicative_base", target);
        }

        public AbilityStatBuilderJS thresholdValue(double min, double max) {
            this.delegate.thresholdValue(min, max);
            return this;
        }

        public AbilityStatBuilderJS stacking(Object stackingType) {
            StatStackingType type = RelicsTypeParsers.parseStackingType(stackingType);
            this.delegate.stacking(type);
            return this;
        }

        public AbilityStatBuilderJS stacking(Object stackingType, String group) {
            StatStackingType type = RelicsTypeParsers.parseStackingType(stackingType);
            AbilityStatStackingTemplate.Builder sb = AbilityStatStackingTemplate.builder(type);
            ResourceLocation groupId = RelicsJS.parseId(group, "relics");
            if (groupId != null) {
                sb.group(groupId);
            }
            this.delegate.stacking(sb.build());
            return this;
        }

        public AbilityStatBuilderJS round(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v, safe));
            }
            return this;
        }

        public AbilityStatBuilderJS roundInt() {
            this.delegate.rounding(Math::round);
            this.delegate.formatValue(Double::intValue);
            return this;
        }

        public AbilityStatBuilderJS formatPercent(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v * 100D, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v * 100D, safe));
            }
            return this;
        }

        public AbilityStatBuilderJS formatMultiplier(double factor, int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v * factor, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v * factor, safe));
            }
            return this;
        }

        public AbilityStatBuilderJS formatValue(Function<Double, ? extends Number> formatter) {
            if (formatter != null) {
                this.delegate.formatValue(formatter);
            }
            return this;
        }

        public AbilityStatBuilderJS activeContainers(List<?> containers) {
            List<RelicContainer> parsed = RelicsTypeParsers.parseContainers(containers);
            this.delegate.activeContainers(parsed.toArray(RelicContainer[]::new));
            return this;
        }

        public AbilityStatTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 研究星图构建器（星点索引、坐标与连线）。
     */
    public static class ResearchBuilderJS {
        private final ResearchTemplate.ResearchTemplateBuilder delegate = ResearchTemplate.builder();

        public ResearchBuilderJS star(int index, int x, int y) {
            this.delegate.star(index, x, y);
            return this;
        }

        public ResearchBuilderJS link(int first, int second) {
            this.delegate.link(first, second);
            return this;
        }

        public ResearchTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 多遗物协同羁绊构建器。
     */
    public static class SynergyBuilderJS {
        private final ResourceLocation itemId;
        private final String synergyId;
        private final SynergyTemplate.SynergyTemplateBuilder delegate;
        private final Map<String, SynergyStatTemplate> stats;
        private final Map<String, String> generatedLang;
        private final Map<String, ResourceLocation> synergyIconOverrides;

        public SynergyBuilderJS(
                ResourceLocation itemId,
                String synergyId,
                @Nullable SynergyTemplate base,
                @Nullable Map<String, String> generatedLang,
                @Nullable Map<String, ResourceLocation> synergyIconOverrides
        ) {
            this.itemId = itemId;
            this.synergyId = synergyId;
            this.delegate = base != null ? base.toBuilder() : SynergyTemplate.builder(synergyId);
            this.stats = base != null ? new LinkedHashMap<>(base.getStats()) : new LinkedHashMap<>();
            this.generatedLang = generatedLang;
            this.synergyIconOverrides = synergyIconOverrides;
        }

        public SynergyBuilderJS displayName(String name) {
            if (generatedLang != null && name != null) {
                generatedLang.put("relics.description." + itemId.getPath() + ".synergy." + synergyId, name);
            }
            return this;
        }

        public SynergyBuilderJS description(String desc) {
            if (generatedLang != null && desc != null) {
                generatedLang.put("relics.description." + itemId.getPath() + ".synergy." + synergyId + ".description", desc);
            }
            return this;
        }

        public SynergyBuilderJS icon(String iconPath) {
            if (iconPath == null || iconPath.isBlank()) {
                return this;
            }
            String trimmed = iconPath.trim();
            if (trimmed.contains(":") || trimmed.contains("/")) {
                ResourceLocation rl = normalizeTextureLocation(trimmed, itemId.getNamespace());
                if (rl != null) {
                    if (synergyIconOverrides != null) {
                        synergyIconOverrides.put(synergyId, rl);
                    }
                    RelicCustomRegistry.registerSynergyIcon(itemId, synergyId, rl);
                }
            } else {
                this.delegate.icon((player, stack, syn) -> trimmed);
            }
            return this;
        }

        public SynergyBuilderJS modes(List<String> modes) {
            if (modes != null && !modes.isEmpty()) {
                this.delegate.modes(modes.toArray(String[]::new));
            }
            return this;
        }

        public SynergyBuilderJS rankModifier(int rank, String modifierId) {
            return rankModifier(rank, modifierId, null);
        }

        public SynergyBuilderJS rankModifier(int rank, String modifierId, @Nullable String description) {
            this.delegate.rankModifier(Math.max(1, rank), modifierId);
            if (generatedLang != null && description != null) {
                generatedLang.put(
                        "relics.description." + itemId.getPath() + ".synergy." + synergyId + ".rank_modifier." + modifierId,
                        description
                );
            }
            return this;
        }

        public SynergyBuilderJS targeting(Object selectorType) {
            SelectorType selector = RelicsTypeParsers.parseSelectorType(selectorType);
            this.delegate.targeting(AbilityTargetingTemplate.builder().selector(selector).build());
            return this;
        }

        public SynergyBuilderJS stat(String statId, Consumer<SynergyStatBuilderJS> consumer) {
            SynergyStatTemplate existing = this.stats.get(statId);
            SynergyStatBuilderJS builder = new SynergyStatBuilderJS(statId, existing);
            consumer.accept(builder);
            this.stats.put(statId, builder.build());
            return this;
        }

        /**
         * 快捷声明协同所需遗物及其必需技能（延迟解析注册表，避免启动期顺序问题）。
         */
        public SynergyBuilderJS requireRelic(String relicItemId, String... requiredAbilities) {
            return condition(relicItemId, cond -> {
                for (String ab : requiredAbilities) {
                    if (ab != null && !ab.isBlank()) {
                        cond.ability(ab.trim());
                    }
                }
            });
        }

        public SynergyBuilderJS condition(String relicItemId, Consumer<RelicConditionBuilderJS> consumer) {
            ResourceLocation targetId = RelicsJS.parseId(relicItemId, "relics");
            if (targetId == null) {
                return this;
            }
            Supplier<IRelicItem> supplier = () -> {
                Item item = BuiltInRegistries.ITEM.get(targetId);
                return item instanceof IRelicItem relic ? relic : null;
            };
            RelicConditionBuilderJS builder = new RelicConditionBuilderJS(supplier);
            consumer.accept(builder);
            this.delegate.condition(builder.build());
            return this;
        }

        public SynergyTemplate build() {
            return this.delegate.stats(new LinkedHashMap<>(this.stats)).build();
        }
    }

    /**
     * 协同属性构建器。
     */
    public static class SynergyStatBuilderJS {
        private final SynergyStatTemplate.StatTemplateBuilder delegate;

        public SynergyStatBuilderJS(String id, @Nullable SynergyStatTemplate base) {
            this.delegate = base != null ? base.toBuilder() : SynergyStatTemplate.builder(id);
        }

        public SynergyStatBuilderJS thresholdValue(double min, double max) {
            this.delegate.thresholdValue(min, max);
            return this;
        }

        public SynergyStatBuilderJS value(double min, double max) {
            return thresholdValue(min, max);
        }

        public SynergyStatBuilderJS stacking(Object stackingType) {
            this.delegate.stacking(RelicsTypeParsers.parseStackingType(stackingType));
            return this;
        }

        public SynergyStatBuilderJS round(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v, safe));
            }
            return this;
        }

        public SynergyStatBuilderJS formatPercent(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v * 100D, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v * 100D, safe));
            }
            return this;
        }

        public SynergyStatBuilderJS formatValue(Function<Double, ? extends Number> formatter) {
            if (formatter != null) {
                this.delegate.formatValue(formatter);
            }
            return this;
        }

        public SynergyStatTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 协同羁绊的遗物前置条件构建器。
     */
    public static class RelicConditionBuilderJS {
        private final RelicConditionTemplate.RelicConditionTemplateBuilder delegate;

        public RelicConditionBuilderJS(Supplier<IRelicItem> relicSupplier) {
            this.delegate = RelicConditionTemplate.builder(relicSupplier);
        }

        public RelicConditionBuilderJS level(int level) {
            this.delegate.level(Math.max(0, level));
            return this;
        }

        public RelicConditionBuilderJS rank(int rank) {
            this.delegate.rank(Math.max(0, rank));
            return this;
        }

        public RelicConditionBuilderJS quality(int quality) {
            this.delegate.quality(Math.max(0, quality));
            return this;
        }

        public RelicConditionBuilderJS progress(double progress) {
            this.delegate.progress(Math.max(0D, Math.min(1D, progress)));
            return this;
        }

        public RelicConditionBuilderJS containers(List<?> containers) {
            List<RelicContainer> parsed = RelicsTypeParsers.parseContainers(containers);
            this.delegate.container(parsed.toArray(RelicContainer[]::new));
            return this;
        }

        public RelicConditionBuilderJS ability(String abilityId) {
            this.delegate.condition(AbilityConditionTemplate.builder(abilityId).build());
            return this;
        }

        public RelicConditionBuilderJS ability(String abilityId, double minProgress, int minQuality) {
            this.delegate.condition(AbilityConditionTemplate.builder(abilityId)
                    .progress(Math.max(0D, Math.min(1D, minProgress)))
                    .quality(Math.max(0, minQuality))
                    .build());
            return this;
        }

        public RelicConditionTemplate build() {
            return this.delegate.build();
        }
    }

    /**
     * 根据格式类型构造统计数值格式化函数。
     */
    public static Function<Double, String> buildMetricFormatter(@Nullable String formatMode) {
        if (formatMode == null || formatMode.isBlank()) {
            return value -> String.valueOf(MathUtils.round(value, 1));
        }
        return switch (formatMode.trim().toLowerCase(Locale.ROOT)) {
            case "int", "integer" -> value -> String.valueOf((int) MathUtils.round(value, 0));
            case "time", "duration" -> value -> MathUtils.formatTime(value.intValue());
            case "percent" -> value -> MathUtils.round(value * 100D, 1) + "%";
            default -> value -> String.valueOf(MathUtils.round(value, 1));
        };
    }

    /**
     * 规范化贴图路径为带 textures/ 前缀与 .png 后缀的完整 ResourceLocation。
     */
    @Nullable
    public static ResourceLocation normalizeTextureLocation(String raw, String defaultNamespace) {
        ResourceLocation parsed = RelicsJS.parseId(raw, defaultNamespace);
        if (parsed == null) {
            return null;
        }
        String path = parsed.getPath();
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return ResourceLocation.fromNamespaceAndPath(parsed.getNamespace(), path);
    }
}
