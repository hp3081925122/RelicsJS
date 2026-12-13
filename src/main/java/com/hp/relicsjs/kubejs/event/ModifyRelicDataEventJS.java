package com.hp.relicsjs.kubejs.event;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicDataSpec;
import dev.latvian.mods.kubejs.event.EventJS;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.RelicContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 1.20.1 已有遗物数据无侵入魔改与世界宝箱战利品批量魔改事件封装。
 */
public class ModifyRelicDataEventJS extends EventJS {

    @Nullable
    private IRelicItem resolveRelic(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item instanceof IRelicItem relic ? relic : null;
    }

    /**
     * 按物品 ID 修改指定遗物的 RelicData（技能、曲线、升级、样式与战利品）。
     */
    public ModifyRelicDataEventJS modify(String relicItemId, Consumer<RelicDataSpec.DataBuilderJS> consumer) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        IRelicItem relic = resolveRelic(relicItemId);
        if (id == null || relic == null) {
            RelicsJS.LOGGER.warn("[RelicsJS] modifyTemplate ignored unknown or non-relic item: {}", relicItemId);
            return this;
        }
        RelicData current = relic.getRelicData();
        RelicDataSpec.DataBuilderJS builder = new RelicDataSpec.DataBuilderJS(id, current, RelicContainer.CURIOS, null, null, null);
        consumer.accept(builder);
        relic.setRelicData(builder.build());
        return this;
    }

    public ModifyRelicDataEventJS modifyAbility(String relicItemId, String abilityId, Consumer<RelicDataSpec.AbilityBuilderJS> consumer) {
        return modify(relicItemId, data -> data.modifyAbility(abilityId, consumer));
    }

    public ModifyRelicDataEventJS modifyLeveling(String relicItemId, Consumer<RelicDataSpec.LevelingBuilderJS> consumer) {
        return modify(relicItemId, data -> data.modifyLeveling(consumer));
    }

    public ModifyRelicDataEventJS modifyStyle(String relicItemId, Consumer<RelicDataSpec.StyleBuilderJS> consumer) {
        return modify(relicItemId, data -> data.modifyStyle(consumer));
    }

    public ModifyRelicDataEventJS modifyLoot(String relicItemId, Consumer<RelicDataSpec.LootBuilderJS> consumer) {
        return modify(relicItemId, data -> data.modifyLoot(consumer));
    }

    /**
     * 世界宝箱遗物战利品池批量魔改事件（0.8.0.13 实时读取 RelicData.loot，写回即刻生效）。
     */
    public static class ModifyLootEventJS extends EventJS {

        @Nullable
        private IRelicItem resolveRelic(String relicItemId) {
            ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
            if (id == null) {
                return null;
            }
            Item item = ForgeRegistries.ITEMS.getValue(id);
            return item instanceof IRelicItem relic ? relic : null;
        }

        public ModifyLootEventJS clear(String relicItemId) {
            return modify(relicItemId, RelicDataSpec.LootBuilderJS::clear);
        }

        public ModifyLootEventJS addPreset(String relicItemId, String presetName) {
            return modify(relicItemId, b -> b.preset(presetName));
        }

        public ModifyLootEventJS addPreset(String relicItemId, String presetName, float chanceOverride) {
            return modify(relicItemId, b -> b.preset(presetName, chanceOverride));
        }

        public ModifyLootEventJS addEntry(String relicItemId, String tablePattern, float chance) {
            return modify(relicItemId, b -> b.entry(tablePattern, chance));
        }

        public ModifyLootEventJS removeEntry(String relicItemId, String tablePattern) {
            return modify(relicItemId, b -> b.remove(tablePattern));
        }

        public ModifyLootEventJS modify(String relicItemId, Consumer<RelicDataSpec.LootBuilderJS> consumer) {
            IRelicItem relic = resolveRelic(relicItemId);
            if (relic == null) {
                RelicsJS.LOGGER.warn("[RelicsJS] modifyLoot ignored unknown or non-relic item: {}", relicItemId);
                return this;
            }
            RelicData data = RelicDataSpec.copyRelicData(relic.getRelicData());
            RelicDataSpec.LootBuilderJS builder = new RelicDataSpec.LootBuilderJS(data.getLoot());
            consumer.accept(builder);
            data.setLoot(builder.build());
            relic.setRelicData(data);
            return this;
        }
    }
}
