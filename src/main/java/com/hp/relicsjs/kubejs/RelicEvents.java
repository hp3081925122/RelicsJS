package com.hp.relicsjs.kubejs;

import com.hp.relicsjs.kubejs.event.ModifyRelicTemplateEventJS;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/**
 * RelicsJS 全局事件组（RelicEvents）：
 * 覆盖 Relics 原生事件与扩展生命周期钩子，总计 12 组事件，零监听时零额外开销。
 */
public interface RelicEvents {
    EventGroup GROUP = EventGroup.of("RelicEvents");

    // 1. 动态或静态修改任意遗物模板（技能、数值曲线、研究星图、升级、协同、战利品）
    EventHandler MODIFY_TEMPLATE = GROUP.server("modifyTemplate", () -> ModifyRelicTemplateEventJS.class);

    // 2. 自定义遗物模板缓存键或禁用缓存（配合按玩家动态修改模板使用）
    EventHandler CACHE_KEY = GROUP.server("cacheKey", () -> ModifyRelicTemplateEventJS.CacheKeyEventJS.class);

    // 3. 批量修改世界宝箱遗物战利品池并热更新缓存
    EventHandler MODIFY_LOOT = GROUP.server("modifyLoot", () -> ModifyRelicTemplateEventJS.ModifyLootEventJS.class);

    // 4. 遗物经验变更（可改 delta / source / 取消）
    EventHandler EXPERIENCE_CHANGE = GROUP.server("experienceChange", () -> RelicLifecycleEventJS.ExperienceChangeEventJS.class).hasResult();

    // 5. 遗物等级变更（可改 delta / 取消）
    EventHandler LEVEL_CHANGE = GROUP.server("levelChange", () -> RelicLifecycleEventJS.LevelChangeEventJS.class).hasResult();

    // 6. 遗物技能模式切换（可取消）
    EventHandler ABILITY_MODE_SWITCH = GROUP.server("abilityModeSwitch", () -> RelicLifecycleEventJS.AbilityModeSwitchEventJS.class).hasResult();

    // 7. 遗物协同羁绊模式切换（可取消）
    EventHandler SYNERGY_MODE_SWITCH = GROUP.server("synergyModeSwitch", () -> RelicLifecycleEventJS.SynergyModeSwitchEventJS.class).hasResult();

    // 8. 玩家星图研究进度变化
    EventHandler RESEARCH_CHANGE = GROUP.server("researchChange", () -> RelicLifecycleEventJS.ResearchChangeEventJS.class);

    // 9. 任意遗物主动技能触发前拦截（可取消）
    EventHandler ABILITY_ACTIVATE = GROUP.server("abilityActivate", () -> RelicLifecycleEventJS.AbilityActivateEventJS.class).hasResult();

    // 10. 遗物技能品质重随（可改经验消耗 / 取消）
    EventHandler REROLL = GROUP.server("reroll", () -> RelicLifecycleEventJS.RerollEventJS.class).hasResult();

    // 11. 遗物阶位晋升（可改经验/阶位点消耗或取消）
    EventHandler RANKUP = GROUP.server("rankup", () -> RelicLifecycleEventJS.RankupEventJS.class).hasResult();

    // 12. 遗物拆解换取阶位点（可改奖励点数或取消）
    EventHandler DISMANTLE = GROUP.server("dismantle", () -> RelicLifecycleEventJS.DismantleEventJS.class).hasResult();
}
