package com.hp.relicsjs;

import com.hp.relicsjs.kubejs.event.RelicEventBridge;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * RelicsJS 主模组入口（1.20.1 Forge）：初始化日志并注册 Forge 事件总线桥接器。
 */
@Mod(RelicsJS.MOD_ID)
public class RelicsJS {
    public static final String MOD_ID = "relicsjs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RelicsJS() {
        RelicEventBridge.register();
        LOGGER.info("[RelicsJS] Initialized RelicsJS for Minecraft 1.20.1 Forge");
    }

    /**
     * 构造本模组命名空间的资源定位符。
     */
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    /**
     * 构造 Relics 主模组命名空间的资源定位符。
     */
    public static ResourceLocation relicsId(String path) {
        return new ResourceLocation("relics", path);
    }

    /**
     * 解析资源定位符字符串，未包含冒号时自动补全默认命名空间。
     */
    @Nullable
    public static ResourceLocation parseId(@Nullable String raw, String defaultNamespace) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.contains(":")) {
            return ResourceLocation.tryParse(trimmed);
        }
        return new ResourceLocation(defaultNamespace, trimmed);
    }
}
