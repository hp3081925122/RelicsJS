package com.hp.relicsjs;

import com.hp.relicsjs.kubejs.event.RelicEventBridge;
import com.mojang.logging.LogUtils;
import it.hurts.sskirillss.relics.Relics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * RelicsJS 主模组入口：负责初始化日志、桥接 Relics 与 NeoForge 事件总线。
 */
@Mod(RelicsJS.MOD_ID)
public class RelicsJS {
    public static final String MOD_ID = "relicsjs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RelicsJS(IEventBus modEventBus) {
        RelicEventBridge.register();
        LOGGER.info("[RelicsJS] Initialized RelicsJS for Minecraft 1.21.1 NeoForge");
    }

    /**
     * 构造本模组命名空间的资源定位符。
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /**
     * 构造 Relics 主模组命名空间的资源定位符。
     */
    public static ResourceLocation relicsId(String path) {
        return ResourceLocation.fromNamespaceAndPath(Relics.MODID, path);
    }

    /**
     * 解析资源定位符字符串；未带命名空间时默认补全为指定命名空间。
     */
    public static ResourceLocation parseId(String raw, String defaultNamespace) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.contains(":")) {
            return ResourceLocation.tryParse(trimmed);
        }
        return ResourceLocation.fromNamespaceAndPath(defaultNamespace, trimmed);
    }
}
