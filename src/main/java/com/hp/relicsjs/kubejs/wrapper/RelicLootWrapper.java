package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicsTypeParsers;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootEntry;
import it.hurts.sskirillss.relics.level.RelicLootModifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 全局运行时绑定 RelicLoot：查询内置战利品预设与刷新世界宝箱遗物战利品缓存。
 */
public final class RelicLootWrapper {
    private RelicLootWrapper() {
    }

    @Nullable
    public static LootEntry preset(String name) {
        return RelicsTypeParsers.getLootPreset(name);
    }

    public static List<String> getPresetNames() {
        return RelicsTypeParsers.getLootPresetNames();
    }

    public static int getCachedEntryCount() {
        return RelicLootModifier.LOOT_ENTRIES.size();
    }

    public static boolean refreshCache(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return false;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (!(item instanceof IRelicItem relic)) {
            return false;
        }
        RelicLootModifier.processRelicCache(relic);
        return true;
    }

    public static int refreshAll() {
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof IRelicItem relic) {
                RelicLootModifier.processRelicCache(relic);
                count++;
            }
        }
        return count;
    }
}
