package com.hp.relicsjs.kubejs.event;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicTemplateSpec;
import dev.latvian.mods.kubejs.event.KubeEvent;
import it.hurts.sskirillss.relics.api.events.relic.GatherRelicTemplateCacheKeyEvent;
import it.hurts.sskirillss.relics.api.events.relic.ModifyRelicTemplateEvent;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.level.RelicLootModifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 遗物模板魔改、缓存键控制与世界宝箱战利品批量魔改事件封装。
 */
public class ModifyRelicTemplateEventJS implements KubeEvent {
    private final ModifyRelicTemplateEvent raw;
    private final ResourceLocation itemId;
    @Nullable
    private RelicTemplateSpec.TemplateBuilderJS builder;

    public ModifyRelicTemplateEventJS(ModifyRelicTemplateEvent raw) {
        this.raw = raw;
        this.itemId = BuiltInRegistries.ITEM.getKey(raw.getStack().getItem());
    }

    public ModifyRelicTemplateEvent getRaw() {
        return raw;
    }

    @Nullable
    public LivingEntity getBearer() {
        return raw.getBearer();
    }

    @Nullable
    public LivingEntity getEntity() {
        return raw.getBearer();
    }

    @Nullable
    public Player getPlayer() {
        return raw.getBearer() instanceof Player p ? p : null;
    }

    public ItemStack getStack() {
        return raw.getStack();
    }

    public String getItemId() {
        return itemId.toString();
    }

    public ResourceLocation getItemLocation() {
        return itemId;
    }

    public RelicTemplate getTemplate() {
        return builder != null ? builder.build() : raw.getTemplate();
    }

    public void setTemplate(RelicTemplate template) {
        if (template != null) {
            raw.setTemplate(template);
            this.builder = null;
        }
    }

    private RelicTemplateSpec.TemplateBuilderJS ensureBuilder() {
        if (builder == null) {
            builder = new RelicTemplateSpec.TemplateBuilderJS(itemId, raw.getTemplate(), null, null, null, null);
        }
        return builder;
    }

    public ModifyRelicTemplateEventJS activeContainers(List<?> containers) {
        ensureBuilder().activeContainers(containers);
        return this;
    }

    public ModifyRelicTemplateEventJS modifyLeveling(Consumer<RelicTemplateSpec.LevelingBuilderJS> consumer) {
        ensureBuilder().modifyLeveling(consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS modifyLoot(Consumer<RelicTemplateSpec.LootBuilderJS> consumer) {
        ensureBuilder().modifyLoot(consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS ability(String id, Consumer<RelicTemplateSpec.AbilityBuilderJS> consumer) {
        ensureBuilder().ability(id, consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS modifyAbility(String id, Consumer<RelicTemplateSpec.AbilityBuilderJS> consumer) {
        ensureBuilder().modifyAbility(id, consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS removeAbility(String id) {
        ensureBuilder().removeAbility(id);
        return this;
    }

    public ModifyRelicTemplateEventJS synergy(String id, Consumer<RelicTemplateSpec.SynergyBuilderJS> consumer) {
        ensureBuilder().synergy(id, consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS modifySynergy(String id, Consumer<RelicTemplateSpec.SynergyBuilderJS> consumer) {
        ensureBuilder().modifySynergy(id, consumer);
        return this;
    }

    public ModifyRelicTemplateEventJS removeSynergy(String id) {
        ensureBuilder().removeSynergy(id);
        return this;
    }

    /**
     * 若脚本改动了模板构建器，则写回原生事件对象。
     */
    public void applyChanges() {
        if (builder != null) {
            raw.setTemplate(builder.build());
        }
    }

    /**
     * 自定义遗物模板缓存键事件（GatherRelicTemplateCacheKeyEvent 封装）。
     */
    public static class CacheKeyEventJS implements KubeEvent {
        private final GatherRelicTemplateCacheKeyEvent raw;
        private final ResourceLocation itemId;

        public CacheKeyEventJS(GatherRelicTemplateCacheKeyEvent raw) {
            this.raw = raw;
            this.itemId = BuiltInRegistries.ITEM.getKey(raw.getStack().getItem());
        }

        public GatherRelicTemplateCacheKeyEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getBearer();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getBearer() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return itemId.toString();
        }

        public void addKey(String id, Object value) {
            if (id != null && value != null) {
                raw.add(id, value);
            }
        }

        public void disableCache() {
            raw.disableCache();
        }
    }

    /**
     * 世界宝箱遗物战利品池批量魔改事件（修改默认战利品模板并热更新 RelicLootModifier 缓存）。
     */
    public static class ModifyLootEventJS implements KubeEvent {
        private final Set<IRelicItem> dirtyRelics = new LinkedHashSet<>();

        @Nullable
        private IRelicItem resolveRelic(String relicItemId) {
            ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
            if (id == null) {
                return null;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            return item instanceof IRelicItem relic ? relic : null;
        }

        public ModifyLootEventJS clear(String relicItemId) {
            return modify(relicItemId, RelicTemplateSpec.LootBuilderJS::clear);
        }

        public ModifyLootEventJS addPreset(String relicItemId, String presetName) {
            return modify(relicItemId, b -> b.preset(presetName));
        }

        public ModifyLootEventJS addPreset(String relicItemId, String presetName, int weightOverride) {
            return modify(relicItemId, b -> b.preset(presetName, weightOverride));
        }

        public ModifyLootEventJS addEntry(String relicItemId, Consumer<RelicTemplateSpec.LootEntryBuilderJS> consumer) {
            return modify(relicItemId, b -> b.entry(consumer));
        }

        public ModifyLootEventJS modify(String relicItemId, Consumer<RelicTemplateSpec.LootBuilderJS> consumer) {
            IRelicItem relic = resolveRelic(relicItemId);
            if (relic == null) {
                RelicsJS.LOGGER.warn("[RelicsJS] modifyLoot ignored unknown or non-relic item: {}", relicItemId);
                return this;
            }
            RelicTemplate current = relic.getDefaultRelicTemplate();
            RelicTemplateSpec.LootBuilderJS builder = new RelicTemplateSpec.LootBuilderJS(current.getLoot());
            consumer.accept(builder);
            LootTemplate updatedLoot = builder.build();
            relic.setDefaultRelicTemplate(current.toBuilder().loot(updatedLoot).build());
            dirtyRelics.add(relic);
            return this;
        }

        /**
         * 刷新所有被本次脚本修改过的遗物战利品缓存。
         */
        public void flushCaches() {
            for (IRelicItem relic : dirtyRelics) {
                RelicLootModifier.processRelicCache(relic);
            }
        }
    }
}
