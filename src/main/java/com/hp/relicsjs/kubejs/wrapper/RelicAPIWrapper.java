package com.hp.relicsjs.kubejs.wrapper;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.builder.RelicsTypeParsers;
import it.hurts.sskirillss.relics.api.relic_containers.RelicContainer;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationStage;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.api.relics.data.AbilityStatData;
import it.hurts.sskirillss.relics.api.relics.data.LevelingData;
import it.hurts.sskirillss.relics.api.relics.data.RelicData;
import it.hurts.sskirillss.relics.api.relics.data.SynergyData;
import it.hurts.sskirillss.relics.handlers.CacheHandler;
import it.hurts.sskirillss.relics.init.RelicsRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 全局运行时绑定 RelicAPI：
 * 面向任意遗物（原版、第三方与自定义），提供等级、经验、阶位、品质、属性数值、冷却、模式、研究星图、主动触发与容器检索。
 */
public final class RelicAPIWrapper {
    private RelicAPIWrapper() {
    }

    public static boolean isRelic(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof IRelicItem;
    }

    @Nullable
    public static RelicData getData(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        if (!isRelic(stack)) {
            return null;
        }
        return ((IRelicItem) stack.getItem()).getRelicData(entity, stack);
    }

    @Nullable
    public static AbilityData getAbilityData(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        RelicData data = getData(entity, stack);
        return data == null ? null : data.getAbilitiesData().getAbilityData(abilityId);
    }

    // ===== 等级、经验、阶位与品质 =====

    public static int getLevel(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0 : data.getLevelingData().getLevel();
    }

    public static int getMaxLevel(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0 : data.calculateMaxLevel();
    }

    public static void setLevel(@Nullable LivingEntity entity, @Nullable ItemStack stack, int level) {
        RelicData data = getData(entity, stack);
        if (data != null) {
            data.getLevelingData().setLevel(level);
        }
    }

    public static boolean addLevel(@Nullable LivingEntity entity, @Nullable ItemStack stack, int delta) {
        RelicData data = getData(entity, stack);
        return data != null && data.getLevelingData().addLevel(delta);
    }

    public static double getExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0D : data.getLevelingData().getExperience();
    }

    public static void setExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack, double xp) {
        RelicData data = getData(entity, stack);
        if (data != null) {
            data.getLevelingData().setExperience(xp);
        }
    }

    public static boolean addExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack, double amount) {
        RelicData data = getData(entity, stack);
        return data != null && data.getLevelingData().addExperience(amount);
    }

    public static boolean addExperience(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String sourceId, double amount) {
        RelicData data = getData(entity, stack);
        return data != null && data.getLevelingData().addExperience(abilityId, sourceId, amount);
    }

    public static int getRank(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0 : data.getLevelingData().getRank();
    }

    public static void setRank(@Nullable LivingEntity entity, @Nullable ItemStack stack, int rank) {
        RelicData data = getData(entity, stack);
        if (data != null) {
            data.getLevelingData().setRank(rank);
        }
    }

    public static void addRank(@Nullable LivingEntity entity, @Nullable ItemStack stack, int delta) {
        RelicData data = getData(entity, stack);
        if (data != null) {
            data.getLevelingData().addRank(delta);
        }
    }

    public static int getQuality(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0 : data.calculateQuality();
    }

    public static double getProgress(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data == null ? 0D : data.calculateProgress();
    }

    public static boolean isFlawless(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        return data != null && data.isFlawless();
    }

    public static boolean rankup(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
        RelicData data = getData(entity, stack);
        if (data == null) {
            return false;
        }
        LevelingData leveling = data.getLevelingData();
        return leveling.rankup();
    }

    // ===== 技能数值、品质、冷却、模式与研究 =====

    public static double getStatValue(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String statId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab == null) {
            return 0D;
        }
        AbilityStatData stat = ab.getStatData(statId);
        return stat.getTemplate() == null ? 0D : stat.getValue();
    }

    public static double getStackedStatValue(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String statId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab == null) {
            return 0D;
        }
        AbilityStatData stat = ab.getStatData(statId);
        return stat.getTemplate() == null ? 0D : stat.getStackedValue();
    }

    public static int getStatQuality(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String statId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab == null ? 0 : ab.getStatData(statId).getQuality();
    }

    public static void setStatQuality(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String statId, int quality) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null && ab.getStatData(statId).getTemplate() != null) {
            ab.getStatData(statId).setInitialQuality(quality);
        }
    }

    public static void setStatOverride(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String statId, @Nullable Double value) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null && ab.getStatData(statId).getTemplate() != null) {
            ab.getStatData(statId).setOverrideValue(value);
        }
    }

    public static void randomizeStats(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.randomizeStats();
        }
    }

    public static int getCooldown(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab == null ? 0 : ab.getActivationCooldown();
    }

    public static void setCooldown(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, int ticks) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.setActivationCooldown(ticks);
        }
    }

    public static void addCooldown(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, int ticks) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.addActivationCooldown(ticks);
        }
    }

    public static String getMode(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab == null ? "" : ab.getMode();
    }

    public static void setMode(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String mode) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.setMode(mode);
        }
    }

    public static boolean cycleMode(@Nullable Player player, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(player, stack, abilityId);
        return ab != null && player != null && ab.cycleMode(player);
    }

    public static boolean isAbilityUnlocked(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab != null && ab.isUnlocked();
    }

    public static boolean isAbilityAvailable(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab != null && ab.isAvailable();
    }

    public static void setAbilityEnabled(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, boolean enabled) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.setEnabled(enabled);
        }
    }

    public static boolean isResearched(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab != null && ab.getResearchData().isResearched();
    }

    public static void completeResearch(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.getResearchData().complete();
        }
    }

    public static void resetResearch(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.getResearchData().resetResearch();
        }
    }

    public static boolean activateAbility(@Nullable Player player, @Nullable ItemStack stack, String abilityId) {
        return activateAbility(player, stack, abilityId, "start");
    }

    public static boolean activateAbility(@Nullable Player player, @Nullable ItemStack stack, String abilityId, Object stage) {
        AbilityData ab = getAbilityData(player, stack, abilityId);
        if (ab == null || player == null) {
            return false;
        }
        AbilityActivationStage parsed = RelicsTypeParsers.parseActivationStage(stage);
        return ab.activate(player, parsed);
    }

    public static void addMetric(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String metricId, double delta) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        if (ab != null) {
            ab.getStatisticData().getMetricData(metricId).addValue(delta);
        }
    }

    public static double getMetric(@Nullable LivingEntity entity, @Nullable ItemStack stack, String abilityId, String metricId) {
        AbilityData ab = getAbilityData(entity, stack, abilityId);
        return ab == null ? 0D : ab.getStatisticData().getMetricData(metricId).getValue();
    }

    // ===== 协同羁绊查询 =====

    public static boolean isSynergyUnlocked(@Nullable LivingEntity entity, @Nullable ItemStack stack, String synergyId) {
        RelicData data = getData(entity, stack);
        if (data == null) {
            return false;
        }
        SynergyData syn = data.getAbilitiesData().getSynergyData(synergyId);
        return syn != null && syn.isUnlocked();
    }

    public static double getSynergyStatValue(@Nullable LivingEntity entity, @Nullable ItemStack stack, String synergyId, String statId) {
        RelicData data = getData(entity, stack);
        if (data == null) {
            return 0D;
        }
        SynergyData syn = data.getAbilitiesData().getSynergyData(synergyId);
        return syn == null ? 0D : syn.getStatData(statId).getValue();
    }

    // ===== 实体遗物检索与模板缓存清理 =====

    /**
     * 在实体全部已注册遗物容器（Curios / 背包 / 手持）中查找指定物品 ID 的所有遗物堆叠。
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
        Item target = BuiltInRegistries.ITEM.get(id);
        if (!(target instanceof IRelicItem)) {
            return result;
        }
        for (RelicContainer.LocatedStack located : RelicContainer.locate(entity, RelicsRegistries.RELIC_CONTAINER_REGISTRY, s -> s.is(target))) {
            result.add(located.stack());
        }
        return result;
    }

    public static boolean hasRelic(@Nullable LivingEntity entity, String itemId) {
        return !findRelics(entity, itemId).isEmpty();
    }

    public static void clearTemplateCache() {
        CacheHandler.clearTemplateCache();
    }
}
