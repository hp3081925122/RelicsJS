package com.hp.relicsjs.kubejs.event;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.builder.RelicDataSpec;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.api.events.leveling.ExperienceAddEvent;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 桥接 Relics 0.8.0.13 Forge 事件与 KubeJS RelicEvents，并维护原始 RelicData 快照确保 /reload 幂等魔改。
 */
public final class RelicEventBridge {
    private static boolean registered = false;
    private static final Map<IRelicItem, RelicData> BASE_SNAPSHOTS = new LinkedHashMap<>();

    private RelicEventBridge() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        MinecraftForge.EVENT_BUS.addListener(RelicEventBridge::onExperienceAdd);
        MinecraftForge.EVENT_BUS.addListener(RelicEventBridge::onServerStarted);
    }

    private static void onExperienceAdd(ExperienceAddEvent event) {
        if (!RelicEvents.EXPERIENCE_CHANGE.hasListeners()) {
            return;
        }
        try {
            EventResult result = RelicEvents.EXPERIENCE_CHANGE.post(
                    ScriptType.SERVER,
                    new RelicLifecycleEventJS.ExperienceChangeEventJS(event)
            );
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.experienceChange", t);
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        applyServerDataModifications();
    }

    /**
     * 备份全部遗物的干净初始 RelicData（仅首次记录），并在服务端启动与 /reload 时幂等重放 modifyTemplate / modifyData / modifyLoot。
     */
    public static synchronized void applyServerDataModifications() {
        boolean hasTemplate = RelicEvents.MODIFY_TEMPLATE.hasListeners() || RelicEvents.MODIFY_DATA.hasListeners();
        boolean hasLoot = RelicEvents.MODIFY_LOOT.hasListeners();
        if (!hasTemplate && !hasLoot && BASE_SNAPSHOTS.isEmpty()) {
            return;
        }

        // 1. 首次建立全部遗物的干净基础快照
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof IRelicItem relic && !BASE_SNAPSHOTS.containsKey(relic)) {
                RelicData current = relic.getRelicData();
                if (current != null) {
                    BASE_SNAPSHOTS.put(relic, RelicDataSpec.copyRelicData(current));
                }
            }
        }

        // 2. 每次重放前先还原基础快照，避免 /reload 叠加污染
        for (Map.Entry<IRelicItem, RelicData> entry : BASE_SNAPSHOTS.entrySet()) {
            entry.getKey().setRelicData(RelicDataSpec.copyRelicData(entry.getValue()));
        }

        // 3. 依次派发 modifyTemplate / modifyData 与 modifyLoot
        if (RelicEvents.MODIFY_TEMPLATE.hasListeners()) {
            try {
                RelicEvents.MODIFY_TEMPLATE.post(ScriptType.SERVER, new ModifyRelicDataEventJS());
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.modifyTemplate", t);
            }
        }
        if (RelicEvents.MODIFY_DATA.hasListeners()) {
            try {
                RelicEvents.MODIFY_DATA.post(ScriptType.SERVER, new ModifyRelicDataEventJS());
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.modifyData", t);
            }
        }
        if (RelicEvents.MODIFY_LOOT.hasListeners()) {
            try {
                RelicEvents.MODIFY_LOOT.post(ScriptType.SERVER, new ModifyRelicDataEventJS.ModifyLootEventJS());
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.modifyLoot", t);
            }
        }
    }
}
