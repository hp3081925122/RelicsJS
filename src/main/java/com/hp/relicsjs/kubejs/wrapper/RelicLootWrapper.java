package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicsTypeParsers;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootCollection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 全局运行时绑定 RelicLoot（1.20.1 Relics 0.8.0.13）：查询 11 个内置战利品预设与任意遗物当前战利品表。
 */
public final class RelicLootWrapper {
    private RelicLootWrapper() {
    }

    @Nullable
    public static LootCollection preset(String name) {
        return RelicsTypeParsers.getLootPreset(name);
    }

    public static List<String> getPresetNames() {
        return RelicsTypeParsers.getLootPresetNames();
    }

    public static Map<String, Float> getLootEntries(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return Collections.emptyMap();
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (!(item instanceof IRelicItem relic) || relic.getLootData() == null || relic.getLootData().getCollection() == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(relic.getLootData().getCollection().getEntries()));
    }
}
