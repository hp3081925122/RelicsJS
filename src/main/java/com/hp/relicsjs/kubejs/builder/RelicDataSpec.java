package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.CastData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.RelicContainer;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilitiesData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilityData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.LevelingData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.StatData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.misc.UpgradeOperation;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootData;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootCollection;
import it.hurts.sskirillss.relics.items.relics.base.data.style.StyleData;
import it.hurts.sskirillss.relics.items.relics.base.data.style.TooltipData;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 1.20.1 Relics 0.8.0.13 遗物数据流式 DSL：
 * 同时复用于自定义遗物创建（relics:relic / relics:item）与 RelicEvents.modifyTemplate / modifyData 对任意已有遗物的无侵入魔改。
 */
public final class RelicDataSpec {
    private RelicDataSpec() {
    }

    /**
     * 深拷贝 RelicData，保证 /reload 重放 modifyTemplate 时基于干净原始快照。
     */
    public static RelicData copyRelicData(RelicData src) {
        Map<String, AbilityData> copiedAbilities = new LinkedHashMap<>();
        if (src.getAbilities() != null && src.getAbilities().getAbilities() != null) {
            for (Map.Entry<String, AbilityData> entry : src.getAbilities().getAbilities().entrySet()) {
                copiedAbilities.put(entry.getKey(), copyAbilityData(entry.getValue()));
            }
        }
        LevelingData lvl = src.getLeveling();
        LevelingData copiedLeveling = lvl != null
                ? LevelingData.builder().initialCost(lvl.getInitialCost()).maxLevel(lvl.getMaxLevel()).step(lvl.getStep()).build()
                : LevelingData.builder().build();

        LootCollection lc = src.getLoot() != null ? src.getLoot().getCollection() : null;
        Map<String, Float> copiedEntries = lc != null && lc.getEntries() != null
                ? new LinkedHashMap<>(lc.getEntries())
                : new LinkedHashMap<>();
        LootData copiedLoot = LootData.builder()
                .collection(LootCollection.builder().entries(copiedEntries).build())
                .build();

        StyleData style = src.getStyle() != null
                ? StyleData.builder().tooltip(src.getStyle().getTooltip()).build()
                : StyleData.builder().build();

        return RelicData.builder()
                .abilities(AbilitiesData.builder().abilities(copiedAbilities).build())
                .leveling(copiedLeveling)
                .loot(copiedLoot)
                .style(style)
                .build();
    }

    private static AbilityData copyAbilityData(AbilityData src) {
        Map<String, StatData> copiedStats = new LinkedHashMap<>();
        if (src.getStats() != null) {
            for (Map.Entry<String, StatData> entry : src.getStats().entrySet()) {
                StatData s = entry.getValue();
                StatData.StatDataBuilder sb = StatData.builder(s.getId());
                if (s.getInitialValue() != null) {
                    sb.initialValue(s.getInitialValue().getLeft(), s.getInitialValue().getRight());
                }
                if (s.getThresholdValue() != null) {
                    sb.thresholdValue(s.getThresholdValue().getLeft(), s.getThresholdValue().getRight());
                }
                if (s.getUpgradeModifier() != null) {
                    sb.upgradeModifier(s.getUpgradeModifier().getLeft(), s.getUpgradeModifier().getRight());
                }
                if (s.getFormatValue() != null) {
                    sb.formatValue(s.getFormatValue());
                }
                copiedStats.put(entry.getKey(), sb.build());
            }
        }
        AbilityData.AbilityDataBuilder ab = AbilityData.builder(src.getId())
                .maxLevel(src.getMaxLevel())
                .requiredLevel(src.getRequiredLevel())
                .requiredPoints(src.getRequiredPoints())
                .stats(copiedStats);
        if (src.getIcon() != null) {
            ab.icon(src.getIcon());
        }
        if (src.getCastData() != null) {
            CastData cd = src.getCastData();
            CastData.CastDataBuilder cdb = CastData.builder()
                    .type(cd.getType())
                    .castPredicates(new LinkedHashMap<>(cd.getCastPredicates()))
                    .visibilityPredicates(new ArrayList<>(cd.getVisibilityPredicates()));
            CastData builtCast = cdb.build();
            if (cd.getContainer() != null) {
                builtCast.setContainer(new ArrayList<>(cd.getContainer()));
            }
            ab.active(builtCast);
        }
        return ab.build();
    }

    /**
     * RelicData 顶层流式构建器。
     */
    public static class DataBuilderJS {
        private final ResourceLocation itemId;
        private final Map<String, AbilityData> abilities;
        private LevelingData leveling;
        private LootData loot;
        private StyleData style;
        private final RelicContainer defaultContainer;
        @Nullable
        private final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks;
        @Nullable
        private final Map<String, String> generatedLang;
        @Nullable
        private final Map<String, ResourceLocation> abilityIconOverrides;

        public DataBuilderJS(
                ResourceLocation itemId,
                @Nullable RelicData base,
                RelicContainer defaultContainer,
                @Nullable Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks,
                @Nullable Map<String, String> generatedLang,
                @Nullable Map<String, ResourceLocation> abilityIconOverrides
        ) {
            this.itemId = itemId;
            this.defaultContainer = defaultContainer;
            RelicData source = base != null ? copyRelicData(base) : RelicData.builder().build();
            this.abilities = new LinkedHashMap<>(source.getAbilities().getAbilities());
            this.leveling = source.getLeveling();
            this.loot = source.getLoot();
            this.style = source.getStyle();
            this.activationCallbacks = activationCallbacks;
            this.generatedLang = generatedLang;
            this.abilityIconOverrides = abilityIconOverrides;
        }

        public DataBuilderJS leveling(Consumer<LevelingBuilderJS> consumer) {
            LevelingBuilderJS builder = new LevelingBuilderJS(this.leveling);
            consumer.accept(builder);
            this.leveling = builder.build();
            return this;
        }

        public DataBuilderJS modifyLeveling(Consumer<LevelingBuilderJS> consumer) {
            return leveling(consumer);
        }

        public DataBuilderJS loot(Consumer<LootBuilderJS> consumer) {
            LootBuilderJS builder = new LootBuilderJS(this.loot);
            consumer.accept(builder);
            this.loot = builder.build();
            return this;
        }

        public DataBuilderJS modifyLoot(Consumer<LootBuilderJS> consumer) {
            return loot(consumer);
        }

        public DataBuilderJS style(Consumer<StyleBuilderJS> consumer) {
            StyleBuilderJS builder = new StyleBuilderJS(this.style);
            consumer.accept(builder);
            this.style = builder.build();
            return this;
        }

        public DataBuilderJS modifyStyle(Consumer<StyleBuilderJS> consumer) {
            return style(consumer);
        }

        public DataBuilderJS ability(String id, Consumer<AbilityBuilderJS> consumer) {
            AbilityData existing = this.abilities.get(id);
            AbilityBuilderJS builder = new AbilityBuilderJS(
                    itemId,
                    id,
                    existing,
                    defaultContainer,
                    activationCallbacks,
                    generatedLang,
                    abilityIconOverrides
            );
            consumer.accept(builder);
            this.abilities.put(id, builder.build());
            return this;
        }

        public DataBuilderJS modifyAbility(String id, Consumer<AbilityBuilderJS> consumer) {
            if (!this.abilities.containsKey(id)) {
                return this;
            }
            return ability(id, consumer);
        }

        public DataBuilderJS removeAbility(String id) {
            this.abilities.remove(id);
            return this;
        }

        public RelicData build() {
            return RelicData.builder()
                    .abilities(AbilitiesData.builder().abilities(new LinkedHashMap<>(abilities)).build())
                    .leveling(leveling)
                    .loot(loot)
                    .style(style)
                    .build();
        }
    }

    /**
     * 升级曲线构建器（initialCost / maxLevel / step）。
     */
    public static class LevelingBuilderJS {
        private int initialCost;
        private int maxLevel;
        private int step;

        public LevelingBuilderJS(@Nullable LevelingData base) {
            this.initialCost = base != null ? base.getInitialCost() : 100;
            this.maxLevel = base != null ? base.getMaxLevel() : 10;
            this.step = base != null ? base.getStep() : 100;
        }

        public LevelingBuilderJS initialCost(int cost) {
            this.initialCost = Math.max(1, cost);
            return this;
        }

        public LevelingBuilderJS maxLevel(int maxLevel) {
            this.maxLevel = Math.max(1, maxLevel);
            return this;
        }

        public LevelingBuilderJS step(int step) {
            this.step = Math.max(0, step);
            return this;
        }

        public LevelingData build() {
            return LevelingData.builder()
                    .initialCost(initialCost)
                    .maxLevel(maxLevel)
                    .step(step)
                    .build();
        }
    }

    /**
     * 战利品配置构建器（支持 11 个内置预设 + 任意战利品表正则与掉落概率）。
     */
    public static class LootBuilderJS {
        private final Map<String, Float> entries;

        public LootBuilderJS(@Nullable LootData base) {
            this.entries = new LinkedHashMap<>();
            if (base != null && base.getCollection() != null && base.getCollection().getEntries() != null) {
                this.entries.putAll(base.getCollection().getEntries());
            }
        }

        public LootBuilderJS clear() {
            this.entries.clear();
            return this;
        }

        public LootBuilderJS preset(String presetName) {
            LootCollection preset = RelicsTypeParsers.getLootPreset(presetName);
            if (preset != null) {
                this.entries.putAll(preset.getEntries());
            }
            return this;
        }

        public LootBuilderJS preset(String presetName, float chanceOverride) {
            LootCollection preset = RelicsTypeParsers.getLootPreset(presetName);
            if (preset != null) {
                float clamped = Math.max(0F, Math.min(1F, chanceOverride));
                for (String key : preset.getEntries().keySet()) {
                    this.entries.put(key, clamped);
                }
            }
            return this;
        }

        public LootBuilderJS entry(String tablePattern, float chance) {
            if (tablePattern != null && !tablePattern.isBlank()) {
                this.entries.put(tablePattern.trim(), Math.max(0F, Math.min(1F, chance)));
            }
            return this;
        }

        public LootBuilderJS remove(String tablePattern) {
            this.entries.remove(tablePattern);
            return this;
        }

        public LootData build() {
            return LootData.builder()
                    .collection(LootCollection.builder().entries(new LinkedHashMap<>(entries)).build())
                    .build();
        }
    }

    /**
     * 0.8.0.13 遗物 Tooltip 边框与背景主题样式构建器。
     */
    public static class StyleBuilderJS {
        private int borderTop = 0xFFDC41FF;
        private int borderBottom = 0xFF5A006B;
        private int backgroundTop = 0xFF1F002B;
        private int backgroundBottom = 0xFF0E0014;
        private boolean textured = true;
        private String icon = "";
        private boolean customized = false;
        @Nullable
        private final StyleData base;

        public StyleBuilderJS(@Nullable StyleData base) {
            this.base = base;
        }

        public StyleBuilderJS borderTop(Object argb) {
            this.borderTop = RelicsTypeParsers.parseArgbColor(argb, this.borderTop);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS borderBottom(Object argb) {
            this.borderBottom = RelicsTypeParsers.parseArgbColor(argb, this.borderBottom);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS border(Object topArgb, Object bottomArgb) {
            this.borderTop = RelicsTypeParsers.parseArgbColor(topArgb, this.borderTop);
            this.borderBottom = RelicsTypeParsers.parseArgbColor(bottomArgb, this.borderBottom);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS backgroundTop(Object argb) {
            this.backgroundTop = RelicsTypeParsers.parseArgbColor(argb, this.backgroundTop);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS backgroundBottom(Object argb) {
            this.backgroundBottom = RelicsTypeParsers.parseArgbColor(argb, this.backgroundBottom);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS background(Object topArgb, Object bottomArgb) {
            this.backgroundTop = RelicsTypeParsers.parseArgbColor(topArgb, this.backgroundTop);
            this.backgroundBottom = RelicsTypeParsers.parseArgbColor(bottomArgb, this.backgroundBottom);
            this.customized = true;
            return this;
        }

        public StyleBuilderJS textured(boolean textured) {
            this.textured = textured;
            this.customized = true;
            return this;
        }

        public StyleBuilderJS icon(String iconName) {
            this.icon = iconName == null ? "" : iconName.trim();
            this.customized = true;
            return this;
        }

        public StyleData build() {
            if (!customized && base != null) {
                return base;
            }
            TooltipData tooltip = TooltipData.builder()
                    .borderTop(borderTop)
                    .borderBottom(borderBottom)
                    .backgroundTop(backgroundTop)
                    .backgroundBottom(backgroundBottom)
                    .textured(textured)
                    .icon(icon)
                    .build();
            return StyleData.builder().tooltip(tooltip).build();
        }
    }

    /**
     * 单个技能构建器。
     */
    public static class AbilityBuilderJS {
        private final ResourceLocation itemId;
        private final String abilityId;
        private final RelicContainer defaultContainer;
        private int maxLevel;
        private int requiredLevel;
        private int requiredPoints;
        private com.mojang.datafixers.util.Function3<net.minecraft.world.entity.player.Player, net.minecraft.world.item.ItemStack, String, String> iconFn;
        private final Map<String, StatData> stats;
        private CastData castData;
        @Nullable
        private final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks;
        @Nullable
        private final Map<String, String> generatedLang;
        @Nullable
        private final Map<String, ResourceLocation> abilityIconOverrides;

        public AbilityBuilderJS(
                ResourceLocation itemId,
                String abilityId,
                @Nullable AbilityData base,
                RelicContainer defaultContainer,
                @Nullable Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks,
                @Nullable Map<String, String> generatedLang,
                @Nullable Map<String, ResourceLocation> abilityIconOverrides
        ) {
            this.itemId = itemId;
            this.abilityId = abilityId;
            this.defaultContainer = defaultContainer;
            this.maxLevel = base != null ? base.getMaxLevel() : 10;
            this.requiredLevel = base != null ? base.getRequiredLevel() : 0;
            this.requiredPoints = base != null ? base.getRequiredPoints() : 1;
            this.iconFn = base != null && base.getIcon() != null ? base.getIcon() : (p, s, a) -> a;
            this.stats = base != null ? new LinkedHashMap<>(base.getStats()) : new LinkedHashMap<>();
            this.castData = base != null && base.getCastData() != null ? base.getCastData() : CastData.builder().build();
            this.activationCallbacks = activationCallbacks;
            this.generatedLang = generatedLang;
            this.abilityIconOverrides = abilityIconOverrides;
        }

        public AbilityBuilderJS displayName(String name) {
            if (generatedLang != null && name != null) {
                generatedLang.put("tooltip.relics." + itemId.getPath() + ".ability." + abilityId, name);
            }
            return this;
        }

        public AbilityBuilderJS description(String desc) {
            if (generatedLang != null && desc != null) {
                generatedLang.put("tooltip.relics." + itemId.getPath() + ".ability." + abilityId + ".description", desc);
            }
            return this;
        }

        /**
         * 配置技能卡片图标：支持完整贴图路径（如 'relics:textures/gui/description/cards/space_dissector/dissection.png'）或图标短名。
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
                this.iconFn = (player, stack, ab) -> trimmed;
            }
            return this;
        }

        public AbilityBuilderJS maxLevel(int maxLevel) {
            this.maxLevel = Math.max(0, maxLevel);
            return this;
        }

        /**
         * 兼容 1.21.1 命名。
         */
        public AbilityBuilderJS levelContribution(int maxLevel) {
            return maxLevel(maxLevel);
        }

        public AbilityBuilderJS requiredLevel(int level) {
            this.requiredLevel = Math.max(0, level);
            return this;
        }

        public AbilityBuilderJS requiredPoints(int points) {
            this.requiredPoints = Math.max(1, points);
            return this;
        }

        public AbilityBuilderJS levelWeight(int points) {
            return requiredPoints(points);
        }

        public AbilityBuilderJS passive() {
            this.castData = CastData.builder().type(CastType.NONE).build();
            return this;
        }

        public AbilityBuilderJS activation(Object type) {
            return activation(type, c -> {});
        }

        public AbilityBuilderJS activation(Object type, Consumer<CastBuilderJS> consumer) {
            CastType castType = RelicsTypeParsers.parseCastType(type);
            CastBuilderJS builder = new CastBuilderJS(abilityId, castType, defaultContainer);
            consumer.accept(builder);
            this.castData = builder.build();
            return this;
        }

        public AbilityBuilderJS stat(String statId, Consumer<StatBuilderJS> consumer) {
            StatData existing = this.stats.get(statId);
            StatBuilderJS builder = new StatBuilderJS(itemId, abilityId, statId, existing, generatedLang);
            consumer.accept(builder);
            this.stats.put(statId, builder.build());
            return this;
        }

        public AbilityBuilderJS modifyStat(String statId, Consumer<StatBuilderJS> consumer) {
            if (!this.stats.containsKey(statId)) {
                return this;
            }
            return stat(statId, consumer);
        }

        public AbilityBuilderJS removeStat(String statId) {
            this.stats.remove(statId);
            return this;
        }

        public AbilityBuilderJS onActivate(Consumer<RelicRuntimeContextJS> callback) {
            if (activationCallbacks != null && callback != null) {
                activationCallbacks.put(abilityId, callback);
            }
            return this;
        }

        public AbilityData build() {
            AbilityData.AbilityDataBuilder builder = AbilityData.builder(abilityId)
                    .maxLevel(maxLevel)
                    .requiredLevel(requiredLevel)
                    .requiredPoints(requiredPoints)
                    .icon(iconFn)
                    .stats(new LinkedHashMap<>(stats));
            if (castData != null && castData.getType() != CastType.NONE) {
                builder.active(castData);
            }
            return builder.build();
        }
    }

    /**
     * 0.8.0.13 主动技能 CastData 构建器。
     */
    public static class CastBuilderJS {
        private final String abilityId;
        private final CastData.CastDataBuilder delegate;
        private boolean customContainerSet = false;
        private final RelicContainer defaultContainer;

        public CastBuilderJS(String abilityId, CastType type, RelicContainer defaultContainer) {
            this.abilityId = abilityId;
            this.defaultContainer = defaultContainer;
            this.delegate = CastData.builder().type(type);
        }

        public CastBuilderJS containers(List<?> containers) {
            List<RelicContainer> parsed = RelicsTypeParsers.parseContainers(containers);
            if (!parsed.isEmpty()) {
                this.delegate.container(parsed.toArray(RelicContainer[]::new));
                this.customContainerSet = true;
            }
            return this;
        }

        public CastBuilderJS predicate(String id, Predicate<RelicRuntimeContextJS> predicate) {
            return predicate(id, "cast", predicate);
        }

        public CastBuilderJS predicate(String id, String type, Predicate<RelicRuntimeContextJS> predicate) {
            boolean isVisibility = "visibility".equalsIgnoreCase(type);
            if (isVisibility) {
                this.delegate.visibilityPredicate((player, stack) -> {
                    if (!(stack.getItem() instanceof IRelicItem relic)) {
                        return false;
                    }
                    return predicate.test(RelicRuntimeContextJS.predicate(player, stack, relic, abilityId));
                });
            } else {
                this.delegate.castPredicate(id, (player, stack) -> {
                    if (!(stack.getItem() instanceof IRelicItem relic)) {
                        return false;
                    }
                    return predicate.test(RelicRuntimeContextJS.predicate(player, stack, relic, abilityId));
                });
            }
            return this;
        }

        public CastData build() {
            if (!customContainerSet) {
                this.delegate.container(defaultContainer);
            }
            return this.delegate.build();
        }
    }

    /**
     * 单个属性 StatData 构建器（含 0.8.0.13 标题/数值格式化键自动生成）。
     */
    public static class StatBuilderJS {
        private final ResourceLocation itemId;
        private final String abilityId;
        private final String statId;
        private final StatData.StatDataBuilder delegate;
        @Nullable
        private final Map<String, String> generatedLang;

        public StatBuilderJS(
                ResourceLocation itemId,
                String abilityId,
                String statId,
                @Nullable StatData base,
                @Nullable Map<String, String> generatedLang
        ) {
            this.itemId = itemId;
            this.abilityId = abilityId;
            this.statId = statId;
            this.generatedLang = generatedLang;
            this.delegate = StatData.builder(statId);
            if (base != null) {
                if (base.getInitialValue() != null) {
                    this.delegate.initialValue(base.getInitialValue().getLeft(), base.getInitialValue().getRight());
                }
                if (base.getThresholdValue() != null) {
                    this.delegate.thresholdValue(base.getThresholdValue().getLeft(), base.getThresholdValue().getRight());
                }
                if (base.getUpgradeModifier() != null) {
                    this.delegate.upgradeModifier(base.getUpgradeModifier().getLeft(), base.getUpgradeModifier().getRight());
                }
                if (base.getFormatValue() != null) {
                    this.delegate.formatValue(base.getFormatValue());
                }
            }
        }

        public StatBuilderJS title(String titleText) {
            if (generatedLang != null && titleText != null) {
                generatedLang.put("tooltip.relics." + itemId.getPath() + ".ability." + abilityId + ".stat." + statId + ".title", titleText);
            }
            return this;
        }

        public StatBuilderJS valueText(String formatText) {
            if (generatedLang != null && formatText != null) {
                generatedLang.put("tooltip.relics." + itemId.getPath() + ".ability." + abilityId + ".stat." + statId + ".value", formatText);
            }
            return this;
        }

        public StatBuilderJS initialValue(double min, double max) {
            this.delegate.initialValue(min, max);
            return this;
        }

        public StatBuilderJS initialValue(double fixed) {
            this.delegate.initialValue(fixed, fixed);
            return this;
        }

        public StatBuilderJS thresholdValue(double min, double max) {
            this.delegate.thresholdValue(min, max);
            return this;
        }

        public StatBuilderJS upgradeModifier(Object operation, double modifier) {
            UpgradeOperation op = RelicsTypeParsers.parseUpgradeOperation(operation);
            this.delegate.upgradeModifier(op, modifier);
            return this;
        }

        /**
         * 兼容 1.21.1 脚本写法：targetValue(op, modifier) 直接映射为 upgradeModifier。
         */
        public StatBuilderJS targetValue(Object operation, double modifier) {
            return upgradeModifier(operation, modifier);
        }

        public StatBuilderJS round(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v, safe));
            }
            return this;
        }

        public StatBuilderJS roundInt() {
            this.delegate.formatValue(v -> (int) Math.round(v));
            return this;
        }

        public StatBuilderJS formatPercent(int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v * 100D, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v * 100D, safe));
            }
            return this;
        }

        public StatBuilderJS formatMultiplier(double factor, int digits) {
            int safe = Math.max(0, Math.min(5, digits));
            if (safe == 0) {
                this.delegate.formatValue(v -> (int) MathUtils.round(v * factor, 0));
            } else {
                this.delegate.formatValue(v -> MathUtils.round(v * factor, safe));
            }
            return this;
        }

        public StatBuilderJS formatValue(Function<Double, ? extends Number> formatter) {
            if (formatter != null) {
                this.delegate.formatValue(formatter);
            }
            return this;
        }

        public StatData build() {
            return this.delegate.build();
        }
    }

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
        return new ResourceLocation(parsed.getNamespace(), path);
    }
}
