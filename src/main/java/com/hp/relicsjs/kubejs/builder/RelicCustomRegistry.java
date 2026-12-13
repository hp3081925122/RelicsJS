package com.hp.relicsjs.kubejs.builder;

import dev.latvian.mods.kubejs.client.LangEventJS;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 集中管理自定义遗物的兜底本地化、技能卡片图标跨命名空间映射与安全兜底解析（1.20.1 Forge）。
 */
public final class RelicCustomRegistry {
    private static final String CARD_PREFIX = "textures/gui/description/cards/";
    private static final ResourceLocation FALLBACK_CARD_TEXTURE = new ResourceLocation("relics", "textures/gui/description/cards/space_dissector/dissection.png");

    private static final Map<String, String> FALLBACK_LANG = new LinkedHashMap<>();
    private static final Map<String, ResourceLocation> ABILITY_ICON_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<String, String> CUSTOM_ITEM_NAMESPACES = new ConcurrentHashMap<>();

    private RelicCustomRegistry() {
    }

    public static void registerCustomItemNamespace(ResourceLocation itemId) {
        if (itemId != null) {
            CUSTOM_ITEM_NAMESPACES.put(itemId.getPath(), itemId.getNamespace());
        }
    }

    public static void registerFallbackLang(Map<String, String> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        synchronized (FALLBACK_LANG) {
            FALLBACK_LANG.putAll(entries);
        }
    }

    public static void registerAbilityIcon(ResourceLocation itemId, String abilityId, ResourceLocation texture) {
        if (itemId != null && abilityId != null && texture != null) {
            ABILITY_ICON_OVERRIDES.put(itemId.getPath() + "/" + abilityId, texture);
        }
    }

    /**
     * 供客户端 Mixin 调用：解析技能卡片贴图路径，支持显式自定义路径、物品自身命名空间与安全兜底（永不紫黑格）。
     */
    public static ResourceLocation resolveAbilityCardTexture(ResourceLocation original) {
        if (original == null || !"relics".equals(original.getNamespace())) {
            return original;
        }
        String path = original.getPath();
        if (!path.startsWith(CARD_PREFIX) || !path.endsWith(".png")) {
            return original;
        }
        String key = path.substring(CARD_PREFIX.length(), path.length() - 4);
        Minecraft mc = Minecraft.getInstance();

        // 1. 优先命中显式指定的跨命名空间图标（例如复用原版或其他模组技能卡片图标）
        ResourceLocation override = ABILITY_ICON_OVERRIDES.get(key);
        if (override != null && mc.getResourceManager().getResource(override).isPresent()) {
            return override;
        }

        // 2. 原路径存在时直接原样返回（原版遗物零干扰）
        if (mc.getResourceManager().getResource(original).isPresent()) {
            return original;
        }

        // 3. 尝试从自定义遗物自身命名空间加载（如 kubejs:textures/gui/description/cards/<itemPath>/<icon>.png）
        int slash = key.indexOf('/');
        if (slash > 0) {
            String itemPath = key.substring(0, slash);
            String ns = CUSTOM_ITEM_NAMESPACES.get(itemPath);
            if (ns != null && !"relics".equals(ns)) {
                ResourceLocation namespaced = new ResourceLocation(ns, path);
                if (mc.getResourceManager().getResource(namespaced).isPresent()) {
                    return namespaced;
                }
            }
        }

        // 4. 全部缺失时安全兜底到内置卡片图标，防止出现紫黑格
        return FALLBACK_CARD_TEXTURE;
    }

    /**
     * 供 KubeJSPlugin.generateLang 调用，写入自定义遗物默认本地化键。
     */
    public static void generateFallbackLang(LangEventJS lang) {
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
