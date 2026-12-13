package com.hp.relicsjs.kubejs.builder;

import dev.latvian.mods.kubejs.KubeJSPaths;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.RelicContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 自定义遗物 KubeJS 6 ItemBuilder（1.20.1 Forge）：
 * 注册 'relics:relic'（穿戴型）与 'relics:item'（背包/手持型），自带构造期 ThreadLocal 防 NPE、自动 Curios 标签、兜底语言与兜底贴图。
 */
public abstract class RelicItemBuilder extends ItemBuilder {
    static final ThreadLocal<CompiledSpec> CONSTRUCTING_SPEC = new ThreadLocal<>();

    public transient final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks = new LinkedHashMap<>();
    public transient final Map<String, String> generatedLang = new LinkedHashMap<>();
    public transient final Map<String, ResourceLocation> abilityIconOverrides = new LinkedHashMap<>();
    public transient final RelicDataSpec.DataBuilderJS dataBuilder;

    @Nullable
    public transient AttributeModifierCallback attributeCallback;
    @Nullable
    public transient SlotModifierCallback slotCallback;
    @Nullable
    public transient CurioTickCallback curioTickCallback;
    @Nullable
    public transient EquipCallback equipCallback;
    @Nullable
    public transient UnequipCallback unequipCallback;
    @Nullable
    public transient CanEquipPredicate canEquipPredicate;
    @Nullable
    public transient InventoryTickCallback inventoryTickCallback;
    @Nullable
    public transient UseCallback useCallback;
    public transient boolean equipFromUse = true;

    protected RelicItemBuilder(ResourceLocation id, RelicContainer defaultContainer) {
        super(id);
        unstackable();
        rarity(Rarity.EPIC);
        this.dataBuilder = new RelicDataSpec.DataBuilderJS(
                id,
                null,
                defaultContainer,
                activationCallbacks,
                generatedLang,
                abilityIconOverrides
        );
    }

    /**
     * 设置遗物书页主描述（自动写入 tooltip.relics.<path>.description）。
     */
    public RelicItemBuilder description(String text) {
        if (text != null) {
            generatedLang.put("tooltip.relics." + id.getPath() + ".description", text);
        }
        return this;
    }

    /**
     * 自动注入 Curios 物品槽位标签（如 'ring' / 'back' / 'necklace' / 'charm' 等）。
     */
    public RelicItemBuilder curioSlot(String... slots) {
        if (slots != null) {
            for (String slot : slots) {
                if (slot != null && !slot.isBlank()) {
                    tag(new ResourceLocation("curios", slot.trim()));
                }
            }
        }
        return this;
    }

    public RelicItemBuilder leveling(Consumer<RelicDataSpec.LevelingBuilderJS> consumer) {
        dataBuilder.leveling(consumer);
        return this;
    }

    public RelicItemBuilder loot(Consumer<RelicDataSpec.LootBuilderJS> consumer) {
        dataBuilder.loot(consumer);
        return this;
    }

    public RelicItemBuilder style(Consumer<RelicDataSpec.StyleBuilderJS> consumer) {
        dataBuilder.style(consumer);
        return this;
    }

    public RelicItemBuilder ability(String abilityId, Consumer<RelicDataSpec.AbilityBuilderJS> consumer) {
        dataBuilder.ability(abilityId, consumer);
        return this;
    }

    public RelicItemBuilder attributeModifiers(AttributeModifierCallback callback) {
        this.attributeCallback = callback;
        return this;
    }

    public RelicItemBuilder slotModifiers(SlotModifierCallback callback) {
        this.slotCallback = callback;
        return this;
    }

    public RelicItemBuilder onCurioTick(CurioTickCallback callback) {
        this.curioTickCallback = callback;
        return this;
    }

    public RelicItemBuilder onEquip(EquipCallback callback) {
        this.equipCallback = callback;
        return this;
    }

    public RelicItemBuilder onUnequip(UnequipCallback callback) {
        this.unequipCallback = callback;
        return this;
    }

    public RelicItemBuilder canEquip(CanEquipPredicate predicate) {
        this.canEquipPredicate = predicate;
        return this;
    }

    public RelicItemBuilder canEquipFromUse(boolean allow) {
        this.equipFromUse = allow;
        return this;
    }

    public RelicItemBuilder onInventoryTick(InventoryTickCallback callback) {
        this.inventoryTickCallback = callback;
        return this;
    }

    public RelicItemBuilder onUse(UseCallback callback) {
        this.useCallback = callback;
        return this;
    }

    protected abstract String getFallbackItemTexture();

    @Override
    public void generateAssetJsons(AssetJsonGenerator generator) {
        // 若用户未显式配置贴图/模型且 kubejs/assets 下无对应资源，自动兜底到内置 Relics 贴图避免紫黑格
        boolean hasExplicitTexture = textureJson != null && !textureJson.entrySet().isEmpty();
        boolean hasExplicitModel = modelJson != null || (parentModel != null && !parentModel.isBlank());
        if (!hasExplicitTexture && !hasExplicitModel && !hasLocalItemAsset()) {
            String fallback = getFallbackItemTexture();
            generator.itemModel(id, m -> {
                m.parent("minecraft:item/generated");
                m.texture("layer0", fallback);
            });
            return;
        }
        super.generateAssetJsons(generator);
    }

    private boolean hasLocalItemAsset() {
        Path assetsDir = KubeJSPaths.ASSETS;
        Path tex = assetsDir.resolve(id.getNamespace()).resolve("textures/item/" + id.getPath() + ".png");
        Path model = assetsDir.resolve(id.getNamespace()).resolve("models/item/" + id.getPath() + ".json");
        return Files.exists(tex) || Files.exists(model);
    }

    protected CompiledSpec compileSpec() {
        RelicData built = dataBuilder.build();
        RelicCustomRegistry.registerCustomItemNamespace(id);
        RelicCustomRegistry.registerFallbackLang(generatedLang);
        for (Map.Entry<String, ResourceLocation> entry : abilityIconOverrides.entrySet()) {
            RelicCustomRegistry.registerAbilityIcon(id, entry.getKey(), entry.getValue());
        }
        return new CompiledSpec(
                id,
                built,
                new LinkedHashMap<>(activationCallbacks),
                attributeCallback,
                slotCallback,
                curioTickCallback,
                equipCallback,
                unequipCallback,
                canEquipPredicate,
                inventoryTickCallback,
                useCallback,
                equipFromUse
        );
    }

    /**
     * 穿戴型遗物 Builder（'relics:relic'）。
     */
    public static class Wearable extends RelicItemBuilder {
        public Wearable(ResourceLocation id) {
            super(id, RelicContainer.CURIOS);
        }

        @Override
        protected String getFallbackItemTexture() {
            return "relics:item/bastion_ring";
        }

        @Override
        public Item createObject() {
            CompiledSpec compiled = compileSpec();
            CONSTRUCTING_SPEC.set(compiled);
            try {
                return new CustomWearableRelicItem(createItemProperties(), compiled);
            } finally {
                CONSTRUCTING_SPEC.remove();
            }
        }
    }

    /**
     * 背包 / 手持型遗物 Builder（'relics:item'）。
     */
    public static class Portable extends RelicItemBuilder {
        public Portable(ResourceLocation id) {
            super(id, RelicContainer.INVENTORY);
        }

        @Override
        protected String getFallbackItemTexture() {
            return "relics:item/space_dissector";
        }

        @Override
        public Item createObject() {
            CompiledSpec compiled = compileSpec();
            CONSTRUCTING_SPEC.set(compiled);
            try {
                return new CustomPortableRelicItem(createItemProperties(), compiled);
            } finally {
                CONSTRUCTING_SPEC.remove();
            }
        }
    }

    /**
     * 冻结后的自定义遗物运行时配置快照。
     */
    public record CompiledSpec(
            ResourceLocation itemId,
            RelicData relicData,
            Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks,
            @Nullable AttributeModifierCallback attributeCallback,
            @Nullable SlotModifierCallback slotCallback,
            @Nullable CurioTickCallback curioTickCallback,
            @Nullable EquipCallback equipCallback,
            @Nullable UnequipCallback unequipCallback,
            @Nullable CanEquipPredicate canEquipPredicate,
            @Nullable InventoryTickCallback inventoryTickCallback,
            @Nullable UseCallback useCallback,
            boolean equipFromUse
    ) {
    }

    @FunctionalInterface
    public interface AttributeModifierCallback {
        void accept(ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface SlotModifierCallback {
        void accept(ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface CurioTickCallback {
        void accept(SlotContext slotContext, ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface EquipCallback {
        void accept(SlotContext slotContext, ItemStack prevStack, ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface UnequipCallback {
        void accept(SlotContext slotContext, ItemStack newStack, ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface CanEquipPredicate {
        boolean test(SlotContext slotContext, ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface InventoryTickCallback {
        void accept(Level level, LivingEntity entity, ItemStack stack, int slot, boolean selected, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface UseCallback {
        Boolean apply(Level level, Player player, InteractionHand hand, ItemStack stack, RelicRuntimeContextJS ctx);
    }
}
