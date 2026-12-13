package com.hp.relicsjs.kubejs;

import com.hp.relicsjs.kubejs.event.ModifyRelicDataEventJS;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/**
 * RelicsJS 全局事件组（1.20.1 Forge / KubeJS 6）：
 * 提供 8 组全生命周期事件（含友好别名），零监听时零额外开销。
 */
public interface RelicEvents {
    EventGroup GROUP = EventGroup.of("RelicEvents");

    // 1. 魔改任意已有遗物的 RelicData（技能、成长曲线、主动施法、升级配置、样式、战利品）
    EventHandler MODIFY_TEMPLATE = GROUP.server("modifyTemplate", () -> ModifyRelicDataEventJS.class);
    EventHandler MODIFY_DATA = GROUP.server("modifyData", () -> ModifyRelicDataEventJS.class);

    // 2. 批量修改世界宝箱遗物战利品池
    EventHandler MODIFY_LOOT = GROUP.server("modifyLoot", () -> ModifyRelicDataEventJS.ModifyLootEventJS.class);

    // 3. 遗物经验变更（桥接原生 ExperienceAddEvent，可改 delta / amount 或取消）
    EventHandler EXPERIENCE_CHANGE = GROUP.server("experienceChange", () -> RelicLifecycleEventJS.ExperienceChangeEventJS.class).hasResult();

    // 4. 遗物等级变更（可改 delta 或取消）
    EventHandler LEVEL_CHANGE = GROUP.server("levelChange", () -> RelicLifecycleEventJS.LevelChangeEventJS.class).hasResult();

    // 5. 任意遗物主动技能释放拦截（可取消）
    EventHandler ABILITY_ACTIVATE = GROUP.server("abilityActivate", () -> RelicLifecycleEventJS.AbilityActivateEventJS.class).hasResult();

    // 6. 遗物技能升级拦截与自定义消耗（可取消或改写经验/技能点消耗）
    EventHandler ABILITY_UPGRADE = GROUP.server("abilityUpgrade", () -> RelicLifecycleEventJS.AbilityUpgradeEventJS.class).hasResult();

    // 7. 遗物技能品质重随拦截与自定义经验消耗（可取消或改写经验消耗）
    EventHandler REROLL = GROUP.server("reroll", () -> RelicLifecycleEventJS.RerollEventJS.class).hasResult();

    // 8. 遗物技能重置拦截与自定义经验消耗（可取消或改写经验消耗）
    EventHandler RESET = GROUP.server("reset", () -> RelicLifecycleEventJS.ResetEventJS.class).hasResult();
}
