package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.builder.RelicsTypeParsers;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.CastData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * 全局运行时绑定 RelicAPI（1.20.1 Relics 0.8.0.13）：
 * 封装任意遗物的等级、经验、点数、技能加点、品质、属性数值、随机化、冷却、持续状态、研究鉴定与主动触发。
 */
public final class RelicAPIWrapper {
    private RelicAPIWrapper() {
    }

    public static boolean isRelic(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof IRelicItem;
    }

    @Nullable
    private static IRelicItem asRelic(@Nullable ItemStack stack) {
        return isRelic(stack) ? (IRelicItem) stack.getItem() : null;
    }

    // ===== 等级、经验、点数与品质 =====

    public static int getLevel(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getLevel(stack);
    }

    public static int getLevel(@Nullable LivingEntity ignored, @Nullable ItemStack stack) {
        return getLevel(stack);
    }

    public static int getMaxLevel(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getLevelingData().getMaxLevel();
    }

    public static int getMaxLevel(@Nullable LivingEntity ignored, @Nullable ItemStack stack) {
        return getMaxLevel(stack);
    }

    public static void setLevel(@Nullable ItemStack stack, int level) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setLevel(stack, Math.max(0, level));
        }
    }

    public static void setLevel(@Nullable LivingEntity ignored, @Nullable ItemStack stack, int level) {
        setLevel(stack, level);
    }

    public static void addLevel(@Nullable ItemStack stack, int delta) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.addLevel(stack, delta);
        }
    }

    public static void addLevel(@Nullable LivingEntity ignored, @Nullable ItemStack stack, int delta) {
        addLevel(stack, delta);
    }

    public static int getExperience(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getExperience(stack);
    }

    public static int getExperience(@Nullable LivingEntity ignored, @Nullable ItemStack stack) {
        return getExperience(stack);
    }

    public static void setExperience(@Nullable ItemStack stack, int xp) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setExperience(stack, Math.max(0, xp));
        }
    }

    public static void setExperience(@Nullable LivingEntity ignored, @Nullable ItemStack stack, int xp) {
        setExperience(stack, xp);
    }

    public static boolean addExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack, int amount) {
        IRelicItem relic = asRelic(stack);
        if (relic == null) {
            return false;
        }
        return entity != null ? relic.addExperience(entity, stack, amount) : relic.addExperience(stack, amount);
    }

    public static void spreadExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack, int amount) {
        IRelicItem relic = asRelic(stack);
        if (relic != null && entity != null) {
            relic.spreadExperience(entity, stack, amount);
        }
    }

    public static int getPoints(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getPoints(stack);
    }

    public static void setPoints(@Nullable ItemStack stack, int points) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setPoints(stack, Math.max(0, points));
        }
    }

    public static void addPoints(@Nullable ItemStack stack, int delta) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.addPoints(stack, delta);
        }
    }

    public static int getQuality(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getRelicQuality(stack);
    }

    public static int getQuality(@Nullable LivingEntity ignored, @Nullable ItemStack stack) {
        return getQuality(stack);
    }

    public static boolean isMaxLevel(@Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic != null && relic.isMaxLevel(stack);
    }

    // ===== 技能加点、属性数值、品质与随机化 =====

    public static int getAbilityPoints(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getAbilityPoints(stack, abilityId);
    }

    public static void setAbilityPoints(@Nullable ItemStack stack, String abilityId, int points) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setAbilityPoints(stack, abilityId, Math.max(0, points));
        }
    }

    public static void addAbilityPoints(@Nullable ItemStack stack, String abilityId, int delta) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.addAbilityPoints(stack, abilityId, delta);
        }
    }

    public static double getStatValue(@Nullable ItemStack stack, String abilityId, String statId) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0D : relic.getAbilityValue(stack, abilityId, statId);
    }

    public static double getStatValue(@Nullable LivingEntity ignored, @Nullable ItemStack stack, String abilityId, String statId) {
        return getStatValue(stack, abilityId, statId);
    }

    public static void setStatValue(@Nullable ItemStack stack, String abilityId, String statId, double value) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setAbilityValue(stack, abilityId, statId, value);
        }
    }

    public static int getStatQuality(@Nullable ItemStack stack, String abilityId, String statId) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getStatQuality(stack, abilityId, statId);
    }

    public static int getAbilityQuality(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getAbilityQuality(stack, abilityId);
    }

    public static void randomizeStats(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.randomizeStats(stack, abilityId);
        }
    }

    public static void randomizeStat(@Nullable ItemStack stack, String abilityId, String statId) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.randomizeStat(stack, abilityId, statId);
        }
    }

    // ===== 技能冷却、持续态、解锁与鉴定 =====

    public static int getCooldown(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        return relic == null ? 0 : relic.getAbilityCooldown(stack, abilityId);
    }

    public static void setCooldown(@Nullable ItemStack stack, String abilityId, int ticks) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setAbilityCooldown(stack, abilityId, Math.max(0, ticks));
        }
    }

    public static void addCooldown(@Nullable ItemStack stack, String abilityId, int ticks) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.addAbilityCooldown(stack, abilityId, ticks);
        }
    }

    public static boolean isTicking(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        return relic != null && relic.isAbilityTicking(stack, abilityId);
    }

    public static void setTicking(@Nullable ItemStack stack, String abilityId, boolean ticking) {
        IRelicItem relic = asRelic(stack);
        if (relic != null) {
            relic.setAbilityTicking(stack, abilityId, ticking);
        }
    }

    public static boolean isAbilityUnlocked(@Nullable ItemStack stack, String abilityId) {
        IRelicItem relic = asRelic(stack);
        return relic != null && relic.canUseAbility(stack, abilityId);
    }

    public static boolean isResearched(@Nullable Player player, @Nullable ItemStack stack) {
        IRelicItem relic = asRelic(stack);
        return relic != null && player != null && relic.isItemResearched(player);
    }

    public static void setResearched(@Nullable Player player, @Nullable ItemStack stack, boolean researched) {
        IRelicItem relic = asRelic(stack);
        if (relic != null && player != null) {
            relic.setItemResearched(player, researched);
        }
    }

    // ===== 主动技能触发 =====

    public static boolean activateAbility(@Nullable Player player, @Nullable ItemStack stack, String abilityId) {
        return activateAbility(player, stack, abilityId, "start");
    }

    public static boolean activateAbility(@Nullable Player player, @Nullable ItemStack stack, String abilityId, Object stageObj) {
        IRelicItem relic = asRelic(stack);
        if (relic == null || player == null) {
            return false;
        }
        CastData castData = relic.getAbilityCastData(abilityId);
        if (castData == null || castData.getType() == CastType.NONE) {
            return false;
        }
        if (!relic.canPlayerUseActiveAbility(player, stack, abilityId)) {
            return false;
        }
        CastStage stage = RelicsTypeParsers.parseCastStage(stageObj);
        if (RelicEvents.ABILITY_ACTIVATE.hasListeners()) {
            EventResult res = RelicEvents.ABILITY_ACTIVATE.post(
                    ScriptType.SERVER,
                    new RelicLifecycleEventJS.AbilityActivateEventJS(player, stack, relic, abilityId, castData.getType(), stage)
            );
            if (res.interruptFalse()) {
                return false;
            }
        }
        if (castData.getType() == CastType.TOGGLEABLE || castData.getType() == CastType.CYCLICAL) {
            if (stage == CastStage.START) {
                relic.setAbilityTicking(stack, abilityId, true);
            } else if (stage == CastStage.END) {
                relic.setAbilityTicking(stack, abilityId, false);
            }
        }
        relic.castActiveAbility(stack, player, abilityId, castData.getType(), stage);
        return true;
    }

    // ===== 实体遗物检索 =====

    /**
     * 在实体的 Curios 饰品栏与背包中检索指定物品 ID 的全部遗物堆叠。
     */
    public static List<ItemStack> findRelics(@Nullable LivingEntity entity, String itemId) {
        List<ItemStack> result = new ArrayList<>();
        if (entity == null || itemId == null || itemId.isBlank()) {
            return result;
        }
        ResourceLocation id = RelicsJS.parseId(itemId, "relics");
        if (id == null) {
            return result;
        }
        Item target = ForgeRegistries.ITEMS.getValue(id);
        if (!(target instanceof IRelicItem)) {
            return result;
        }
        // Relics 的 EntityUtils.getEquippedRelics 已同时包含玩家背包与 Curios 槽位，使用引用去重防止同一堆叠重复返回
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ItemStack equipped : EntityUtils.getEquippedRelics(entity)) {
            if (equipped.is(target) && seen.add(equipped)) {
                result.add(equipped);
            }
        }
        if (entity instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(target) && seen.add(s)) {
                    result.add(s);
                }
            }
        }
        return result;
    }

    public static boolean hasRelic(@Nullable LivingEntity entity, String itemId) {
        return !findRelics(entity, itemId).isEmpty();
    }
}
