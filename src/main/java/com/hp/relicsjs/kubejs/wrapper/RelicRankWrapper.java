package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import it.hurts.sskirillss.relics.handlers.RankHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * 全局运行时绑定 RelicRank：读写玩家的遗物阶位点（Rank Points），写操作自动同步到客户端。
 */
public final class RelicRankWrapper {
    private RelicRankWrapper() {
    }

    @Nullable
    private static Item resolveItem(String itemId) {
        ResourceLocation id = RelicsJS.parseId(itemId, "relics");
        if (id == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? null : item;
    }

    public static long getPoints(@Nullable Player player, String itemId) {
        if (player == null) {
            return 0L;
        }
        Item item = resolveItem(itemId);
        return item == null ? 0L : RankHandler.getRankPoints(player, item);
    }

    public static boolean setPoints(@Nullable Player player, String itemId, long amount) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        Item item = resolveItem(itemId);
        if (item == null) {
            return false;
        }
        RankHandler.setRankPoints(serverPlayer, item, Math.max(0L, amount));
        return true;
    }

    public static boolean addPoints(@Nullable Player player, String itemId, long delta) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        Item item = resolveItem(itemId);
        if (item == null) {
            return false;
        }
        long next = Math.max(0L, RankHandler.getRankPoints(serverPlayer, item) + delta);
        RankHandler.setRankPoints(serverPlayer, item, next);
        return true;
    }
}
