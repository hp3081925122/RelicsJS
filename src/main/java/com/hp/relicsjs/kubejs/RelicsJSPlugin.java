package com.hp.relicsjs.kubejs;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicCustomRegistry;
import com.hp.relicsjs.kubejs.builder.RelicItemBuilder;
import com.hp.relicsjs.kubejs.event.RelicEventBridge;
import com.hp.relicsjs.kubejs.wrapper.RelicAPIWrapper;
import com.hp.relicsjs.kubejs.wrapper.RelicLootWrapper;
import com.hp.relicsjs.kubejs.wrapper.RelicRankWrapper;
import com.hp.relicsjs.kubejs.wrapper.RelicRegistryWrapper;
import dev.latvian.mods.kubejs.client.LangKubeEvent;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.DataComponentTypeInfoRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.rhino.type.TypeInfo;
import it.hurts.sskirillss.relics.init.RelicsDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * RelicsJS 的 KubeJS 7 核心插件入口：
 * 注册 RelicEvents 12 组事件、2 类自定义遗物物品 Builder、4 个运行时绑定、DataComponentType 类型提示与兜底本地化。
 */
public class RelicsJSPlugin implements KubeJSPlugin {

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(RelicEvents.GROUP);
    }

    @Override
    public void registerBuilderTypes(BuilderTypeRegistry registry) {
        registry.of(Registries.ITEM, callback -> {
            callback.add(RelicsJS.relicsId("relic"), RelicItemBuilder.Wearable.class, RelicItemBuilder.Wearable::new);
            callback.add(RelicsJS.relicsId("item"), RelicItemBuilder.Portable.class, RelicItemBuilder.Portable::new);
        });
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("RelicAPI", RelicAPIWrapper.class);
        bindings.add("RelicRank", RelicRankWrapper.class);
        bindings.add("RelicLoot", RelicLootWrapper.class);
        bindings.add("RelicRegistry", RelicRegistryWrapper.class);
    }

    @Override
    public void registerDataComponentTypeDescriptions(DataComponentTypeInfoRegistry registry) {
        // 自动注册 Relics 全部公开 DataComponentType，便于 KubeJS 与 ProbeJS 推导遗物组件类型
        try {
            for (Field field : RelicsDataComponents.class.getDeclaredFields()) {
                if (Modifier.isPublic(field.getModifiers())
                        && Modifier.isStatic(field.getModifiers())
                        && DeferredHolder.class.isAssignableFrom(field.getType())
                        && field.getGenericType() instanceof ParameterizedType holderType
                        && holderType.getActualTypeArguments().length >= 2) {
                    Type secondArg = holderType.getActualTypeArguments()[1];
                    if (secondArg instanceof ParameterizedType componentType && componentType.getActualTypeArguments().length >= 1) {
                        DeferredHolder<?, ?> holder = (DeferredHolder<?, ?>) field.get(null);
                        if (holder != null && holder.isBound() && holder.get() instanceof DataComponentType<?> dct) {
                            registry.register(dct, TypeInfo.of(componentType.getActualTypeArguments()[0]));
                        }
                    }
                }
            }
        } catch (Exception ex) {
            RelicsJS.LOGGER.error("[RelicsJS] Failed to register Relics DataComponentType descriptions", ex);
        }
    }

    @Override
    public void afterScriptsLoaded(ScriptManager manager) {
        // 服务端脚本重载后刷新模板缓存与战利品覆写
        if (manager.scriptType == ScriptType.SERVER) {
            RelicEventBridge.fireModifyLootAndClearTemplateCache();
        }
    }

    @Override
    public void generateLang(LangKubeEvent lang) {
        RelicCustomRegistry.generateFallbackLang(lang);
    }
}
