package com.hp.relicsjs.kubejs.builder;

import dev.latvian.mods.kubejs.client.LangKubeEvent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 集中登记自定义遗物的自动兜底本地化、技能/协同图标覆写映射，供客户端资产加载与 DescriptionTexturesMixin 查询。
 */
public final class RelicCustomRegistry {
    private static final Map<String, String> FALLBACK_LANG = new LinkedHashMap<>();
    private static final Map<String, ResourceLocation> ABILITY_ICON_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation> SYNERGY_ICON_OVERRIDES = new ConcurrentHashMap<>();

    private RelicCustomRegistry() {
    }

    /**
     * 登记自定义遗物生成的默认本地化键值（仍可被用户的资源包语言文件覆盖）。
     */
    public static void registerFallbackLang(Map<String, String> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        synchronized (FALLBACK_LANG) {
            FALLBACK_LANG.putAll(entries);
        }
    }

    /**
     * 登记指定遗物技能的显式图标路径。
     */
    public static void registerAbilityIcon(ResourceLocation itemId, String abilityId, ResourceLocation texture) {
        if (itemId != null && abilityId != null && texture != null) {
            ABILITY_ICON_OVERRIDES.put(itemId + "#" + abilityId, texture);
        }
    }

    /**
     * 登记指定遗物协同羁绊的显式图标路径。
     */
    public static void registerSynergyIcon(ResourceLocation itemId, String synergyId, ResourceLocation texture) {
        if (itemId != null && synergyId != null && texture != null) {
            SYNERGY_ICON_OVERRIDES.put(itemId + "#" + synergyId, texture);
        }
    }

    @Nullable
    public static ResourceLocation getAbilityIconOverride(ResourceLocation itemId, String abilityId) {
        if (itemId == null || abilityId == null) {
            return null;
        }
        return ABILITY_ICON_OVERRIDES.get(itemId + "#" + abilityId);
    }

    @Nullable
    public static ResourceLocation getSynergyIconOverride(ResourceLocation itemId, String synergyId) {
        if (itemId == null || synergyId == null) {
            return null;
        }
        return SYNERGY_ICON_OVERRIDES.get(itemId + "#" + synergyId);
    }

    /**
     * 供 KubeJSPlugin.generateLang 调用，将自定义遗物的描述/技能/统计文本写入内存资源包。
     */
    public static void generateFallbackLang(LangKubeEvent lang) {
        synchronized (FALLBACK_LANG) {
            for (Map.Entry<String, String> entry : FALLBACK_LANG.entrySet()) {
                lang.add("relics", entry.getKey(), entry.getValue());
            }
        }
    }

    public static Map<String, String> getRegisteredLangSnapshot() {
        synchronized (FALLBACK_LANG) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(FALLBACK_LANG));
        }
    }
}
