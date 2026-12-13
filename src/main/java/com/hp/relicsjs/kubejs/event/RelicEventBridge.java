package com.hp.relicsjs.kubejs.event;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.api.events.relic.GatherRelicTemplateCacheKeyEvent;
import it.hurts.sskirillss.relics.api.events.relic.ModifyRelicTemplateEvent;
import it.hurts.sskirillss.relics.api.events.relic.PlayerResearchChangedEvent;
import it.hurts.sskirillss.relics.api.events.relic.abilities.ability.AbilityModeSwitchEvent;
import it.hurts.sskirillss.relics.api.events.relic.abilities.synergy.SynergyModeSwitchEvent;
import it.hurts.sskirillss.relics.api.events.relic.leveling.RelicExperienceChangeEvent;
import it.hurts.sskirillss.relics.api.events.relic.leveling.RelicLevelChangeEvent;
import it.hurts.sskirillss.relics.handlers.CacheHandler;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 桥接 Relics 原生 NeoForge 事件与 KubeJS RelicEvents，同时提供 Mixin 调用的静态派发入口。
 * 所有事件派发均先检查 hasListeners()，做到零监听零额外开销。
 */
public final class RelicEventBridge {
    private static boolean registered = false;

    private RelicEventBridge() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onModifyTemplate);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onGatherCacheKey);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onExperienceChange);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onLevelChange);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onAbilityModeSwitch);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onSynergyModeSwitch);
        NeoForge.EVENT_BUS.addListener(RelicEventBridge::onResearchChange);
    }

    private static void onModifyTemplate(ModifyRelicTemplateEvent event) {
        if (!RelicEvents.MODIFY_TEMPLATE.hasListeners()) {
            return;
        }
        try {
            ModifyRelicTemplateEventJS jsEvent = new ModifyRelicTemplateEventJS(event);
            RelicEvents.MODIFY_TEMPLATE.post(ScriptType.SERVER, jsEvent);
            jsEvent.applyChanges();
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.modifyTemplate", t);
        }
    }

    private static void onGatherCacheKey(GatherRelicTemplateCacheKeyEvent event) {
        if (!RelicEvents.CACHE_KEY.hasListeners()) {
            return;
        }
        try {
            ModifyRelicTemplateEventJS.CacheKeyEventJS jsEvent = new ModifyRelicTemplateEventJS.CacheKeyEventJS(event);
            RelicEvents.CACHE_KEY.post(ScriptType.SERVER, jsEvent);
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.cacheKey", t);
        }
    }

    private static void onExperienceChange(RelicExperienceChangeEvent event) {
        if (!RelicEvents.EXPERIENCE_CHANGE.hasListeners()) {
            return;
        }
        try {
            EventResult result = RelicEvents.EXPERIENCE_CHANGE.post(ScriptType.SERVER, new RelicLifecycleEventJS.ExperienceChangeEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.experienceChange", t);
        }
    }

    private static void onLevelChange(RelicLevelChangeEvent event) {
        if (!RelicEvents.LEVEL_CHANGE.hasListeners()) {
            return;
        }
        try {
            EventResult result = RelicEvents.LEVEL_CHANGE.post(ScriptType.SERVER, new RelicLifecycleEventJS.LevelChangeEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.levelChange", t);
        }
    }

    private static void onAbilityModeSwitch(AbilityModeSwitchEvent event) {
        if (!RelicEvents.ABILITY_MODE_SWITCH.hasListeners()) {
            return;
        }
        try {
            EventResult result = RelicEvents.ABILITY_MODE_SWITCH.post(ScriptType.SERVER, new RelicLifecycleEventJS.AbilityModeSwitchEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.abilityModeSwitch", t);
        }
    }

    private static void onSynergyModeSwitch(SynergyModeSwitchEvent event) {
        if (!RelicEvents.SYNERGY_MODE_SWITCH.hasListeners()) {
            return;
        }
        try {
            EventResult result = RelicEvents.SYNERGY_MODE_SWITCH.post(ScriptType.SERVER, new RelicLifecycleEventJS.SynergyModeSwitchEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.synergyModeSwitch", t);
        }
    }

    private static void onResearchChange(PlayerResearchChangedEvent event) {
        if (!RelicEvents.RESEARCH_CHANGE.hasListeners()) {
            return;
        }
        try {
            RelicEvents.RESEARCH_CHANGE.post(ScriptType.SERVER, new RelicLifecycleEventJS.ResearchChangeEventJS(event));
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.researchChange", t);
        }
    }

    /**
     * 服务端启动或重载脚本后触发 modifyLoot，并清空 Relics 模板缓存以确保新的 modifyTemplate 生效。
     */
    public static void fireModifyLootAndClearTemplateCache() {
        try {
            CacheHandler.clearTemplateCache();
        } catch (Throwable ignored) {
        }
        if (!RelicEvents.MODIFY_LOOT.hasListeners()) {
            return;
        }
        try {
            ModifyRelicTemplateEventJS.ModifyLootEventJS jsEvent = new ModifyRelicTemplateEventJS.ModifyLootEventJS();
            RelicEvents.MODIFY_LOOT.post(ScriptType.SERVER, jsEvent);
            jsEvent.flushCaches();
        } catch (Throwable t) {
            RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.modifyLoot", t);
        }
    }
}
