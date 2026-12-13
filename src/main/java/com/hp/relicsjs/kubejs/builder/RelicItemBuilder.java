package com.hp.relicsjs.kubejs.builder;

import dev.latvian.mods.kubejs.KubeJSPaths;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 自定义遗物 KubeJS ItemBuilder：
 * 提供 'relics:relic'（Curios 穿戴型）与 'relics:item'（背包/手持型）两种构建器。
 */
public abstract class RelicItemBuilder extends ItemBuilder {
    // Relics 的 ItemMixin 会在 Item 构造器内提前调用 constructDefaultRelicTemplate()，此时子类字段尚未赋值，需用 ThreadLocal 传递当前正在构造的配置快照
    private static final ThreadLocal<CompiledSpec> CONSTRUCTING_SPEC = new ThreadLocal<>();

    public transient final Map<String, Consumer<RelicRuntimeContextJS>> activationCallbacks = new LinkedHashMap<>();
    public transient final Map<String, String> generatedLang = new LinkedHashMap<>();
    public transient final Map<String, ResourceLocation> abilityIconOverrides = new LinkedHashMap<>();
    public transient final Map<String, ResourceLocation> synergyIconOverrides = new LinkedHashMap<>();
    public transient final RelicTemplateSpec.TemplateBuilderJS templateBuilder;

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

    protected RelicItemBuilder(ResourceLocation id) {
        super(id);
        unstackable();
        rarity(Rarity.EPIC);
        this.templateBuilder = new RelicTemplateSpec.TemplateBuilderJS(
                id,
                null,
                activationCallbacks,
                generatedLang,
                abilityIconOverrides,
                synergyIconOverrides
        );
    }

    /**
     * 设置遗物书页主背景描述（自动写入 relics.description.<path>.description）。
     */
    public RelicItemBuilder description(String text) {
        if (text != null) {
            generatedLang.put("relics.description." + id.getPath() + ".description", text);
        }
        return this;
    }

    /**
     * 为穿戴型遗物自动注入 Curios 物品槽位标签（如 'ring' / 'back' / 'necklace' / 'charm' / 'belt' / 'hands' / 'feet' / 'head'）。
     */
    public RelicItemBuilder curioSlot(String... slots) {
        if (slots != null) {
            for (String slot : slots) {
                if (slot != null && !slot.isBlank()) {
                    tag(new ResourceLocation[]{ ResourceLocation.fromNamespaceAndPath("curios", slot.trim()) });
                }
            }
        }
        return this;
    }

    public RelicItemBuilder activeContainers(List<?> containers) {
        templateBuilder.activeContainers(containers);
        return this;
    }

    public RelicItemBuilder leveling(Consumer<RelicTemplateSpec.LevelingBuilderJS> consumer) {
        templateBuilder.leveling(consumer);
        return this;
    }

    public RelicItemBuilder loot(Consumer<RelicTemplateSpec.LootBuilderJS> consumer) {
        templateBuilder.loot(consumer);
        return this;
    }

    public RelicItemBuilder ability(String abilityId, Consumer<RelicTemplateSpec.AbilityBuilderJS> consumer) {
        templateBuilder.ability(abilityId, consumer);
        return this;
    }

    public RelicItemBuilder synergy(String synergyId, Consumer<RelicTemplateSpec.SynergyBuilderJS> consumer) {
        templateBuilder.synergy(synergyId, consumer);
        return this;
    }

    public RelicItemBuilder metric(String metricId, String displayText, String formatMode) {
        templateBuilder.metric(metricId, displayText, formatMode);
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

    protected CompiledSpec compileSpec() {
        RelicTemplate built = templateBuilder.build();
        RelicCustomRegistry.registerFallbackLang(generatedLang);
        for (Map.Entry<String, ResourceLocation> entry : abilityIconOverrides.entrySet()) {
            RelicCustomRegistry.registerAbilityIcon(id, entry.getKey(), entry.getValue());
        }
        for (Map.Entry<String, ResourceLocation> entry : synergyIconOverrides.entrySet()) {
            RelicCustomRegistry.registerSynergyIcon(id, entry.getKey(), entry.getValue());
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
     * 获取当前线程正在构造的自定义遗物配置快照（仅用于父类构造器回调阶段兜底）。
     */
    @Nullable
    public static CompiledSpec currentConstructingSpec() {
        return CONSTRUCTING_SPEC.get();
    }

    /**
     * 当脚本未显式配置物品贴图/模型且本地 kubejs/assets 下也不存在对应资源文件时，自动回退到安全的 Relics 内置贴图，避免背包与书页中出现紫黑格。
     */
    protected abstract String getFallbackItemTexture();

    private boolean hasLocalCustomItemAsset() {
        String ns = id.getNamespace();
        String path = id.getPath();
        return Files.exists(KubeJSPaths.ASSETS.resolve(ns + "/textures/item/" + path + ".png"))
                || Files.exists(KubeJSPaths.ASSETS.resolve(ns + "/models/item/" + path + ".json"));
    }

    @Override
    protected void generateItemModels(KubeAssetGenerator generator) {
        String defaultTexture = id.getNamespace() + ":item/" + id.getPath();
        boolean usingDefaultTexture = this.modelGenerator == null
                && this.parentModel == null
                && this.textures.isEmpty()
                && (this.baseTexture == null || this.baseTexture.isBlank() || defaultTexture.equals(this.baseTexture));
        if (usingDefaultTexture && !hasLocalCustomItemAsset()) {
            generator.itemModel(id, model -> {
                model.parent(KubeAssetGenerator.GENERATED_ITEM_MODEL);
                model.texture("layer0", getFallbackItemTexture());
            });
            return;
        }
        super.generateItemModels(generator);
    }

    /**
     * 穿戴型遗物 Builder（'relics:relic'）。
     */
    public static class Wearable extends RelicItemBuilder {
        public Wearable(ResourceLocation id) {
            super(id);
        }

        @Override
        protected String getFallbackItemTexture() {
            return "relics:item/ring_of_the_seven_deadly_sins";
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
            super(id);
        }

        @Override
        protected String getFallbackItemTexture() {
            return "relics:item/relic_experience_bottle";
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
            RelicTemplate template,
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
        void accept(@Nullable LivingEntity entity, ItemStack stack, RelicRuntimeContextJS ctx);
    }

    @FunctionalInterface
    public interface SlotModifierCallback {
        void accept(@Nullable LivingEntity entity, ItemStack stack, RelicRuntimeContextJS ctx);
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
