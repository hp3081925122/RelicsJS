package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 全局运行时绑定 RelicRegistry（1.20.1 Relics 0.8.0.13）：检索全部已注册遗物、技能、属性、运算类型与容器。
 */
public final class RelicRegistryWrapper {
    private RelicRegistryWrapper() {
    }

    public static List<String> getAllRelics() {
        List<String> list = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof IRelicItem) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                if (key != null) {
                    list.add(key.toString());
                }
            }
        }
        return list;
    }

    public static List<String> getAbilities(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return List.of();
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (!(item instanceof IRelicItem relic) || relic.getAbilitiesData() == null) {
            return List.of();
        }
        return List.copyOf(relic.getAbilitiesData().getAbilities().keySet());
    }

    public static List<String> getStats(String relicItemId, String abilityId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return List.of();
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (!(item instanceof IRelicItem relic)) {
            return List.of();
        }
        AbilityData ab = relic.getAbilityData(abilityId);
        return ab == null || ab.getStats() == null ? List.of() : List.copyOf(ab.getStats().keySet());
    }

    public static List<String> getUpgradeOperations() {
        return List.of("add", "multiply_base", "multiply_total");
    }

    public static List<String> getContainers() {
        return List.of("curios", "inventory");
    }
}
