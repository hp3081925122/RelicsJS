package com.hp.relicsjs.kubejs.builder;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.RelicContainer;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.misc.UpgradeOperation;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootCollection;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootCollections;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 1.20.1 Relics 0.8.0.13 脚本参数解析工具：统一兼容 1.21.1 与 1.20.1 枚举名及预设别名。
 */
public final class RelicsTypeParsers {
    private static final Map<String, LootCollection> LOOT_PRESETS = new LinkedHashMap<>();

    static {
        LOOT_PRESETS.put("village", LootCollections.VILLAGE);
        LOOT_PRESETS.put("bastion", LootCollections.BASTION);
        LOOT_PRESETS.put("nether", LootCollections.NETHER);
        LOOT_PRESETS.put("the_nether", LootCollections.NETHER);
        LOOT_PRESETS.put("nether_like", LootCollections.NETHER);
        LOOT_PRESETS.put("jungle", LootCollections.JUNGLE);
        LOOT_PRESETS.put("tropic", LootCollections.JUNGLE);
        LOOT_PRESETS.put("desert", LootCollections.DESERT);
        LOOT_PRESETS.put("aquatic", LootCollections.AQUATIC);
        LOOT_PRESETS.put("pillage", LootCollections.PILLAGE);
        LOOT_PRESETS.put("cold", LootCollections.COLD);
        LOOT_PRESETS.put("frost", LootCollections.COLD);
        LOOT_PRESETS.put("end", LootCollections.END);
        LOOT_PRESETS.put("the_end", LootCollections.END);
        LOOT_PRESETS.put("end_like", LootCollections.END);
        LOOT_PRESETS.put("sculk", LootCollections.SCULK);
        LOOT_PRESETS.put("anthropogenic", LootCollections.ANTHROPOGENIC);
        LOOT_PRESETS.put("overworld", LootCollections.ANTHROPOGENIC);
    }

    private RelicsTypeParsers() {
    }

    /**
     * 解析属性升级运算类型（兼容 1.20.1 原生名称与 1.21.1 缩放模型别名）。
     */
    public static UpgradeOperation parseUpgradeOperation(Object raw) {
        if (raw instanceof UpgradeOperation op) {
            return op;
        }
        if (raw == null) {
            return UpgradeOperation.MULTIPLY_BASE;
        }
        String key = raw.toString().trim().toLowerCase(Locale.ROOT);
        return switch (key) {
            case "add", "additive", "relics:additive" -> UpgradeOperation.ADD;
            case "multiply_total", "mult_total", "exponential", "relics:exponential" -> UpgradeOperation.MULTIPLY_TOTAL;
            default -> UpgradeOperation.MULTIPLY_BASE;
        };
    }

    /**
     * 解析主动技能施法类型。
     */
    public static CastType parseCastType(Object raw) {
        if (raw instanceof CastType type) {
            return type;
        }
        if (raw == null) {
            return CastType.NONE;
        }
        String key = raw.toString().trim().toUpperCase(Locale.ROOT);
        return switch (key) {
            case "INSTANT", "INSTANTANEOUS" -> CastType.INSTANTANEOUS;
            case "INTERRUPTIBLE" -> CastType.INTERRUPTIBLE;
            case "CYCLICAL", "HOLD" -> CastType.CYCLICAL;
            case "TOGGLE", "TOGGLEABLE" -> CastType.TOGGLEABLE;
            case "CHARGE", "CHARGEABLE" -> CastType.CHARGEABLE;
            default -> CastType.NONE;
        };
    }

    /**
     * 解析主动技能施法阶段。
     */
    public static CastStage parseCastStage(Object raw) {
        if (raw instanceof CastStage stage) {
            return stage;
        }
        if (raw == null) {
            return CastStage.START;
        }
        String key = raw.toString().trim().toUpperCase(Locale.ROOT);
        try {
            return CastStage.valueOf(key);
        } catch (IllegalArgumentException ignored) {
            return CastStage.START;
        }
    }

    /**
     * 解析遗物生效容器（CURIOS / INVENTORY）。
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
        return switch (key) {
            case "curios", "curio", "relics:curios" -> RelicContainer.CURIOS;
            case "inventory", "inv", "hands", "hand", "relics:inventory", "relics:hands" -> RelicContainer.INVENTORY;
            default -> null;
        };
    }

    public static List<RelicContainer> parseContainers(Iterable<?> rawList) {
        List<RelicContainer> result = new ArrayList<>();
        if (rawList == null) {
            return result;
        }
        for (Object item : rawList) {
            RelicContainer parsed = parseContainer(item);
            if (parsed != null && !result.contains(parsed)) {
                result.add(parsed);
            }
        }
        return result;
    }

    /**
     * 解析原版属性修饰符运算类型。
     */
    public static AttributeModifier.Operation parseAttributeOperation(Object raw) {
        if (raw instanceof AttributeModifier.Operation op) {
            return op;
        }
        if (raw == null) {
            return AttributeModifier.Operation.ADDITION;
        }
        String key = raw.toString().trim().toLowerCase(Locale.ROOT);
        return switch (key) {
            case "multiply_base", "add_multiplied_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
            case "multiply_total", "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
            default -> AttributeModifier.Operation.ADDITION;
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
        return ForgeRegistries.ATTRIBUTES.getHolder(id).orElse(null);
    }

    /**
     * 获取内置战利品集合预设的独立副本，避免修改静态集合常量。
     */
    @Nullable
    public static LootCollection getLootPreset(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        LootCollection preset = LOOT_PRESETS.get(name.trim().toLowerCase(Locale.ROOT));
        if (preset == null) {
            return null;
        }
        return LootCollection.builder()
                .entries(new LinkedHashMap<>(preset.getEntries()))
                .build();
    }

    public static List<String> getLootPresetNames() {
        return List.copyOf(LOOT_PRESETS.keySet());
    }

    /**
     * 解析 ARGB 颜色值：兼容 JS 无符号 32 位十六进制整数（如 0xFF88CCFF）、24 位 RGB（如 0x88CCFF）与 #RRGGBB/#AARRGGBB 字符串。
     */
    public static int parseArgbColor(Object raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Number num) {
            long val = num.longValue();
            if (val > 0L && val <= 0xFFFFFFL) {
                return (int) (0xFF000000L | val);
            }
            return (int) val;
        }
        String text = raw.toString().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            if (text.startsWith("#")) {
                String hex = text.substring(1);
                long parsed = Long.parseUnsignedLong(hex, 16);
                return hex.length() <= 6 ? (int) (0xFF000000L | parsed) : (int) parsed;
            }
            if (text.startsWith("0x") || text.startsWith("0X")) {
                String hex = text.substring(2);
                long parsed = Long.parseUnsignedLong(hex, 16);
                return hex.length() <= 6 ? (int) (0xFF000000L | parsed) : (int) parsed;
            }
            long parsed = Long.parseLong(text);
            if (parsed > 0L && parsed <= 0xFFFFFFL) {
                return (int) (0xFF000000L | parsed);
            }
            return (int) parsed;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
