package com.hp.relicsjs.kubejs;

import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import com.hp.relicsjs.kubejs.builder.RelicItemBuilder;
import com.hp.relicsjs.kubejs.event.RelicEventBridge;
import com.hp.relicsjs.kubejs.wrapper.RelicAPIWrapper;
import com.hp.relicsjs.kubejs.wrapper.RelicLootWrapper;
import com.hp.relicsjs.kubejs.wrapper.RelicRegistryWrapper;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.registry.RegistryInfo;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.server.ServerScriptManager;

/**
 * RelicsJS 的 KubeJS 6 核心插件入口（1.20.1 Forge）：
 * 注册自定义遗物 Builder（relics:relic / relics:item）、RelicEvents 事件组、3 个全局运行时绑定与兜底本地化。
 */
public class RelicsJSPlugin extends KubeJSPlugin {

    @Override
    public void init() {
        RegistryInfo.ITEM.addType("relics:relic", RelicItemBuilder.Wearable.class, RelicItemBuilder.Wearable::new);
        RegistryInfo.ITEM.addType("relics:item", RelicItemBuilder.Portable.class, RelicItemBuilder.Portable::new);
    }

    @Override
    public void registerEvents() {
        RelicEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("RelicAPI", RelicAPIWrapper.class);
        event.add("RelicLoot", RelicLootWrapper.class);
        event.add("RelicRegistry", RelicRegistryWrapper.class);
    }

    @Override
    public void generateLang(LangEventJS lang) {
        RelicCustomRegistry.generateFallbackLang(lang);
    }

    @Override
    public void onServerReload() {
        RelicEventBridge.applyServerDataModifications();
    }
}
