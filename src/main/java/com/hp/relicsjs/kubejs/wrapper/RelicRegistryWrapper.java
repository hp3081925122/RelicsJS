package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.init.RelicsRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/**
 * 全局运行时绑定 RelicRegistry：检索已注册的全部遗物、技能、协同羁绊、缩放模型与遗物容器。
 */
public final class RelicRegistryWrapper {
    private RelicRegistryWrapper() {
    }

    public static List<String> getAllRelics() {
        List<String> list = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof IRelicItem) {
                list.add(BuiltInRegistries.ITEM.getKey(item).toString());
            }
        }
        return list;
    }

    public static List<String> getScalingModels() {
        List<String> list = new ArrayList<>();
        for (ResourceLocation key : RelicsRegistries.SCALING_MODEL_REGISTRY.keySet()) {
            list.add(key.toString());
        }
        return list;
    }

    public static List<String> getContainers() {
        List<String> list = new ArrayList<>();
        for (ResourceLocation key : RelicsRegistries.RELIC_CONTAINER_REGISTRY.keySet()) {
            list.add(key.toString());
        }
        return list;
    }

    public static List<String> getAbilities(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return List.of();
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (!(item instanceof IRelicItem relic)) {
            return List.of();
        }
        return List.copyOf(relic.getDefaultAbilitiesTemplate().getAbilities().keySet());
    }

    public static List<String> getSynergies(String relicItemId) {
        ResourceLocation id = RelicsJS.parseId(relicItemId, "relics");
        if (id == null) {
            return List.of();
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (!(item instanceof IRelicItem relic)) {
            return List.of();
        }
        return List.copyOf(relic.getDefaultAbilitiesTemplate().getSynergies().keySet());
    }
}
