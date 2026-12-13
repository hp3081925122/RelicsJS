package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.api.relic_containers.RelicContainer;
import it.hurts.sskirillss.relics.api.relics.VisibilityState;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationPredicateType;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationStage;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationType;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.api.scaling_models.ScalingModel;
import it.hurts.sskirillss.relics.init.RelicsRegistries;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootEntry;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 统一解析脚本中传入的字符串/枚举参数到 Relics 与原版对应类型，兼容大小写与简写。
 */
public final class RelicsTypeParsers {
    private static final Map<String, LootEntry> LOOT_PRESETS = new LinkedHashMap<>();

    static {
        LOOT_PRESETS.put("wildcard", LootEntries.WILDCARD);
        LOOT_PRESETS.put("overworld", LootEntries.OVERWORLD);
        LOOT_PRESETS.put("nether_like", LootEntries.NETHER_LIKE);
        LOOT_PRESETS.put("the_nether", LootEntries.THE_NETHER);
        LOOT_PRESETS.put("nether", LootEntries.THE_NETHER);
        LOOT_PRESETS.put("end_like", LootEntries.END_LIKE);
        LOOT_PRESETS.put("the_end", LootEntries.THE_END);
        LOOT_PRESETS.put("end", LootEntries.THE_END);
        LOOT_PRESETS.put("desert", LootEntries.DESERT);
        LOOT_PRESETS.put("savanna", LootEntries.SAVANNA);
        LOOT_PRESETS.put("forest", LootEntries.FOREST);
        LOOT_PRESETS.put("mountain", LootEntries.MOUNTAIN);
        LOOT_PRESETS.put("aquatic", LootEntries.AQUATIC);
        LOOT_PRESETS.put("tropic", LootEntries.TROPIC);
        LOOT_PRESETS.put("jungle", LootEntries.TROPIC);
        LOOT_PRESETS.put("taiga", LootEntries.TAIGA);
        LOOT_PRESETS.put("plains", LootEntries.PLAINS);
        LOOT_PRESETS.put("swamp", LootEntries.SWAMP);
        LOOT_PRESETS.put("frost", LootEntries.FROST);
        LOOT_PRESETS.put("cave", LootEntries.CAVE);
        LOOT_PRESETS.put("sculk", LootEntries.SCULK);
        LOOT_PRESETS.put("village", LootEntries.VILLAGE);
        LOOT_PRESETS.put("bastion", LootEntries.BASTION);
        LOOT_PRESETS.put("mineshaft", LootEntries.MINESHAFT);
    }

    private RelicsTypeParsers() {
    }

    /**
     * 解析数值缩放模型，支持直接传 ScalingModel 实例、注册表 ID 或简写名（如 'additive'、'multiplicative_base'）。
     */
    public static ScalingModel parseScalingModel(Object raw) {
        if (raw instanceof ScalingModel model) {
            return model;
        }
        if (raw == null) {
            return RelicsScalingModels.ADDITIVE.get();
        }
        String key = raw.toString().trim().toLowerCase(Locale.ROOT);
        ResourceLocation id = RelicsJS.parseId(key, "relics");
        if (id != null) {
            ScalingModel fromReg = RelicsRegistries.SCALING_MODEL_REGISTRY.get(id);
            if (fromReg != null) {
                return fromReg;
            }
        }
        return switch (key) {
            case "multiplicative_base", "mult_base", "relics:multiplicative_base" -> RelicsScalingModels.MULTIPLICATIVE_BASE.get();
            case "exponential", "exp", "relics:exponential" -> RelicsScalingModels.EXPONENTIAL.get();
            case "exponential_decay", "exp_decay", "relics:exponential_decay" -> RelicsScalingModels.EXPONENTIAL_DECAY.get();
            case "exponential_saturation", "exp_saturation", "relics:exponential_saturation" -> RelicsScalingModels.EXPONENTIAL_SATURATION.get();
            case "logarithmic", "log", "relics:logarithmic" -> RelicsScalingModels.LOGARITHMIC.get();
            case "radical", "sqrt", "relics:radical" -> RelicsScalingModels.RADICAL.get();
            default -> RelicsScalingModels.ADDITIVE.get();
        };
    }

    /**
     * 解析遗物生效容器（如 'curios'、'inventory'、'hands' 或自定义注册容器 ID）。
     */
    @Nullable
    public static RelicContainer parseContainer(Object raw) {
        if (raw instanceof RelicContainer container) {
            return container;
        }
        if (raw == null) {
            return null;
        }
        String key = raw.toString().trim().toLowerCase(Locale.ROOT);
        ResourceLocation id = RelicsJS.parseId(key, "relics");
        if (id != null) {
            RelicContainer fromReg = RelicsRegistries.RELIC_CONTAINER_REGISTRY.get(id);
            if (fromReg != null) {
                return fromReg;
            }
        }
        return switch (key) {
            case "curios", "curio", "relics:curios" -> RelicsRelicContainers.CURIOS.get();
            case "inventory", "inv", "relics:inventory" -> RelicsRelicContainers.INVENTORY.get();
            case "hands", "hand", "relics:hands" -> RelicsRelicContainers.HANDS.get();
            default -> null;
        };
    }

    /**
     * 批量解析容器列表。
     */
    public static List<RelicContainer> parseContainers(Iterable<?> rawList) {
        List<RelicContainer> result = new ArrayList<>();
        if (rawList == null) {
            return result;
        }
        for (Object item : rawList) {
            RelicContainer container = parseContainer(item);
            if (container != null && !result.contains(container)) {
                result.add(container);
            }
        }
        return result;
    }

    /**
     * 解析属性叠加策略枚举。
     */
    public static StatStackingType parseStackingType(Object raw) {
        if (raw instanceof StatStackingType type) {
            return type;
        }
        if (raw == null) {
            return StatStackingType.UNDEFINED;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        try {
            return StatStackingType.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return StatStackingType.UNDEFINED;
        }
    }

    /**
     * 解析技能激活类型枚举。
     */
    public static AbilityActivationType parseActivationType(Object raw) {
        if (raw instanceof AbilityActivationType type) {
            return type;
        }
        if (raw == null) {
            return AbilityActivationType.NONE;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        return switch (name) {
            case "INSTANT", "INSTANTANEOUS" -> AbilityActivationType.INSTANTANEOUS;
            case "INTERRUPTIBLE" -> AbilityActivationType.INTERRUPTIBLE;
            case "CYCLICAL", "HOLD" -> AbilityActivationType.CYCLICAL;
            case "TOGGLE", "TOGGLEABLE" -> AbilityActivationType.TOGGLEABLE;
            case "CHARGE", "CHARGEABLE" -> AbilityActivationType.CHARGEABLE;
            case "CYCLE_MODE", "MODE" -> AbilityActivationType.CYCLE_MODE;
            default -> AbilityActivationType.NONE;
        };
    }

    /**
     * 解析技能激活阶段枚举。
     */
    public static AbilityActivationStage parseActivationStage(Object raw) {
        if (raw instanceof AbilityActivationStage stage) {
            return stage;
        }
        if (raw == null) {
            return AbilityActivationStage.START;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        try {
            return AbilityActivationStage.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return AbilityActivationStage.START;
        }
    }

    /**
     * 解析激活条件判定类型（cast / visibility）。
     */
    public static AbilityActivationPredicateType parsePredicateType(Object raw) {
        if (raw instanceof AbilityActivationPredicateType type) {
            return type;
        }
        if (raw == null) {
            return AbilityActivationPredicateType.CAST;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        return "VISIBILITY".equals(name) ? AbilityActivationPredicateType.VISIBILITY : AbilityActivationPredicateType.CAST;
    }

    /**
     * 解析目标选择器类型（harmful / helpful / neutral）。
     */
    public static SelectorType parseSelectorType(Object raw) {
        if (raw instanceof SelectorType type) {
            return type;
        }
        if (raw == null) {
            return SelectorType.HARMFUL;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        try {
            return SelectorType.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return SelectorType.HARMFUL;
        }
    }

    /**
     * 解析可见性状态枚举（visible / hidden / obfuscated）。
     */
    public static VisibilityState parseVisibilityState(Object raw) {
        if (raw instanceof VisibilityState state) {
            return state;
        }
        if (raw == null) {
            return VisibilityState.VISIBLE;
        }
        String name = raw.toString().trim().toUpperCase(Locale.ROOT);
        try {
            return VisibilityState.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return VisibilityState.VISIBLE;
        }
    }

    /**
     * 解析属性修饰运算类型。
     */
    public static AttributeModifier.Operation parseAttributeOperation(Object raw) {
        if (raw instanceof AttributeModifier.Operation op) {
            return op;
        }
        if (raw == null) {
            return AttributeModifier.Operation.ADD_VALUE;
        }
        String name = raw.toString().trim().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "addition", "add", "add_value" -> AttributeModifier.Operation.ADD_VALUE;
            case "multiply_base", "add_multiplied_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "multiply_total", "add_multiplied_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> AttributeModifier.Operation.ADD_VALUE;
        };
    }

    /**
     * 解析原版/模组属性 Holder。
     */
    @Nullable
    public static Holder<Attribute> parseAttribute(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Holder<?> holder && holder.value() instanceof Attribute) {
            @SuppressWarnings("unchecked")
            Holder<Attribute> typed = (Holder<Attribute>) holder;
            return typed;
        }
        if (raw instanceof Attribute attr) {
            return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attr);
        }
        ResourceLocation id = RelicsJS.parseId(raw.toString(), "minecraft");
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.ATTRIBUTE.getHolder(id).orElse(null);
    }

    /**
     * 按预设名称读取 Relics 内置战利品条目，返回副本以防止外部误改静态常量。
     */
    @Nullable
    public static LootEntry getLootPreset(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        LootEntry preset = LOOT_PRESETS.get(name.trim().toLowerCase(Locale.ROOT));
        if (preset == null) {
            return null;
        }
        return LootEntry.builder()
                .dimensions(new ArrayList<>(preset.getDimensions()))
                .biomes(new ArrayList<>(preset.getBiomes()))
                .tables(new ArrayList<>(preset.getTables()))
                .weight(preset.getWeight())
                .build();
    }

    /**
     * 返回全部内置战利品预设名称。
     */
    public static List<String> getLootPresetNames() {
        return List.copyOf(LOOT_PRESETS.keySet());
    }
}
