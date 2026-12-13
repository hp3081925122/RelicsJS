package com.hp.relicsjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import it.hurts.sskirillss.relics.api.events.relic.PlayerResearchChangedEvent;
import it.hurts.sskirillss.relics.api.events.relic.abilities.ability.AbilityModeSwitchEvent;
import it.hurts.sskirillss.relics.api.events.relic.abilities.synergy.SynergyModeSwitchEvent;
import it.hurts.sskirillss.relics.api.events.relic.leveling.RelicExperienceChangeEvent;
import it.hurts.sskirillss.relics.api.events.relic.leveling.RelicLevelChangeEvent;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationStage;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationType;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.api.relics.data.LevelingData;
import it.hurts.sskirillss.relics.api.relics.data.RelicData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 遗物全生命周期 KubeJS 事件包装集合：
 * 经验变更、等级变更、技能/协同模式切换、星图研究变化、主动技能释放、品质重随、阶位晋升与遗物拆解。
 */
public final class RelicLifecycleEventJS {
    private RelicLifecycleEventJS() {
    }

    /**
     * 遗物经验变更事件（可改 delta / source 或取消）。
     */
    public static class ExperienceChangeEventJS implements KubeEvent {
        private final RelicExperienceChangeEvent raw;

        public ExperienceChangeEventJS(RelicExperienceChangeEvent raw) {
            this.raw = raw;
        }

        public RelicExperienceChangeEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getBearer();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getBearer() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(raw.getStack().getItem()).toString();
        }

        @Nullable
        public String getAbility() {
            return raw.getAbility();
        }

        @Nullable
        public String getExperienceSource() {
            return raw.getExperienceSource();
        }

        public void setExperienceSource(@Nullable String source) {
            raw.setExperienceSource(source);
        }

        public double getDelta() {
            return raw.getDelta();
        }

        public void setDelta(double delta) {
            raw.setDelta(delta);
        }
    }

    /**
     * 遗物等级变更事件（可改 delta 或取消）。
     */
    public static class LevelChangeEventJS implements KubeEvent {
        private final RelicLevelChangeEvent raw;

        public LevelChangeEventJS(RelicLevelChangeEvent raw) {
            this.raw = raw;
        }

        public RelicLevelChangeEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getBearer();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getBearer() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(raw.getStack().getItem()).toString();
        }

        public int getDelta() {
            return raw.getDelta();
        }

        public void setDelta(int delta) {
            raw.setDelta(delta);
        }
    }

    /**
     * 遗物技能模式切换事件（可取消）。
     */
    public static class AbilityModeSwitchEventJS implements KubeEvent {
        private final AbilityModeSwitchEvent raw;

        public AbilityModeSwitchEventJS(AbilityModeSwitchEvent raw) {
            this.raw = raw;
        }

        public AbilityModeSwitchEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getBearer();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getBearer() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(raw.getStack().getItem()).toString();
        }

        public String getAbility() {
            return raw.getAbility();
        }

        public String getFromMode() {
            return raw.getFromMode();
        }

        public String getToMode() {
            return raw.getToMode();
        }
    }

    /**
     * 遗物协同羁绊模式切换事件（可取消）。
     */
    public static class SynergyModeSwitchEventJS implements KubeEvent {
        private final SynergyModeSwitchEvent raw;

        public SynergyModeSwitchEventJS(SynergyModeSwitchEvent raw) {
            this.raw = raw;
        }

        public SynergyModeSwitchEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getBearer();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getBearer() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(raw.getStack().getItem()).toString();
        }

        public String getSynergy() {
            return raw.getSynergy();
        }

        public String getFromMode() {
            return raw.getFromMode();
        }

        public String getToMode() {
            return raw.getToMode();
        }
    }

    /**
     * 玩家星图研究状态变化事件。
     */
    public static class ResearchChangeEventJS implements KubeEvent {
        private final PlayerResearchChangedEvent raw;

        public ResearchChangeEventJS(PlayerResearchChangedEvent raw) {
            this.raw = raw;
        }

        public PlayerResearchChangedEvent getRaw() {
            return raw;
        }

        public Player getPlayer() {
            return raw.getEntity();
        }
    }

    /**
     * 任意遗物主动技能激活前拦截事件（可取消）。
     */
    public static class AbilityActivateEventJS implements KubeEvent {
        private final Player player;
        private final ItemStack stack;
        private final AbilityData abilityData;
        private final AbilityActivationType activationType;
        private final AbilityActivationStage stage;

        public AbilityActivateEventJS(Player player, ItemStack stack, AbilityData abilityData, AbilityActivationType activationType, AbilityActivationStage stage) {
            this.player = player;
            this.stack = stack;
            this.abilityData = abilityData;
            this.activationType = activationType;
            this.stage = stage;
        }

        public Player getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        public String getAbility() {
            return abilityData.getId();
        }

        public AbilityData getAbilityData() {
            return abilityData;
        }

        public RelicData getRelicData() {
            return abilityData.getAbilitiesData().getRelicData();
        }

        public String getActivationType() {
            return activationType.name().toLowerCase(Locale.ROOT);
        }

        public String getStage() {
            return stage.name().toLowerCase(Locale.ROOT);
        }

        public double getStat(String statId) {
            return abilityData.getStatData(statId).getValue();
        }
    }

    /**
     * 遗物技能品质重随事件（可取消，或自定义玩家经验消耗）。
     */
    public static class RerollEventJS implements KubeEvent {
        private final Player player;
        private final ItemStack stack;
        private final AbilityData abilityData;
        private int xpCost;
        private boolean xpCostModified;

        public RerollEventJS(Player player, ItemStack stack, AbilityData abilityData, int xpCost) {
            this.player = player;
            this.stack = stack;
            this.abilityData = abilityData;
            this.xpCost = xpCost;
        }

        public Player getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        public String getAbility() {
            return abilityData.getId();
        }

        public AbilityData getAbilityData() {
            return abilityData;
        }

        public int getXpCost() {
            return xpCost;
        }

        public void setXpCost(int xpCost) {
            this.xpCost = Math.max(0, xpCost);
            this.xpCostModified = true;
        }

        public boolean isXpCostModified() {
            return xpCostModified;
        }
    }

    /**
     * 遗物升阶事件（可取消，或自定义玩家经验、阶位点消耗与升阶幅度）。
     */
    public static class RankupEventJS implements KubeEvent {
        private final ServerPlayer player;
        private final ItemStack stack;
        private final LevelingData levelingData;
        private final int currentRank;
        private int xpCost;
        private int rankPointCost;
        private int rankDelta = 1;
        private boolean modified;

        public RankupEventJS(ServerPlayer player, ItemStack stack, LevelingData levelingData, int xpCost, int rankPointCost) {
            this.player = player;
            this.stack = stack;
            this.levelingData = levelingData;
            this.currentRank = levelingData.getRank();
            this.xpCost = xpCost;
            this.rankPointCost = rankPointCost;
        }

        public ServerPlayer getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        public LevelingData getLevelingData() {
            return levelingData;
        }

        public int getCurrentRank() {
            return currentRank;
        }

        public int getXpCost() {
            return xpCost;
        }

        public void setXpCost(int xpCost) {
            this.xpCost = Math.max(0, xpCost);
            this.modified = true;
        }

        public int getRankPointCost() {
            return rankPointCost;
        }

        public void setRankPointCost(int rankPointCost) {
            this.rankPointCost = Math.max(0, rankPointCost);
            this.modified = true;
        }

        public int getRankDelta() {
            return rankDelta;
        }

        public void setRankDelta(int rankDelta) {
            this.rankDelta = Math.max(1, rankDelta);
            this.modified = true;
        }

        public boolean isModified() {
            return modified;
        }
    }

    /**
     * 遗物拆解换取阶位点事件（可取消，或自定义返还的阶位点奖励）。
     */
    public static class DismantleEventJS implements KubeEvent {
        private final ServerPlayer player;
        private final ItemStack stack;
        private final int rank;
        private long rewardPoints;
        private boolean rewardModified;

        public DismantleEventJS(ServerPlayer player, ItemStack stack, int rank, long rewardPoints) {
            this.player = player;
            this.stack = stack;
            this.rank = rank;
            this.rewardPoints = rewardPoints;
        }

        public ServerPlayer getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        public int getRank() {
            return rank;
        }

        public long getRewardPoints() {
            return rewardPoints;
        }

        public void setRewardPoints(long rewardPoints) {
            this.rewardPoints = Math.max(0L, rewardPoints);
            this.rewardModified = true;
        }

        public boolean isRewardModified() {
            return rewardModified;
        }
    }
}
