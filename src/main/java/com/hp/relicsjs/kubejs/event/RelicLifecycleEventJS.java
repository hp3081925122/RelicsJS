package com.hp.relicsjs.kubejs.event;

import dev.latvian.mods.kubejs.event.EventJS;
import it.hurts.sskirillss.relics.api.events.leveling.ExperienceAddEvent;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastStage;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 1.20.1 遗物全生命周期 KubeJS 6 事件包装集合。
 */
public final class RelicLifecycleEventJS {
    private RelicLifecycleEventJS() {
    }

    private static String itemIdOf(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? "minecraft:air" : key.toString();
    }

    /**
     * 遗物经验变更事件（ExperienceAddEvent 封装，同时提供 amount 与 delta 别名）。
     */
    public static class ExperienceChangeEventJS extends EventJS {
        private final ExperienceAddEvent raw;

        public ExperienceChangeEventJS(ExperienceAddEvent raw) {
            this.raw = raw;
        }

        public ExperienceAddEvent getRaw() {
            return raw;
        }

        @Nullable
        public LivingEntity getBearer() {
            return raw.getEntity();
        }

        @Nullable
        public LivingEntity getEntity() {
            return raw.getEntity();
        }

        @Nullable
        public Player getPlayer() {
            return raw.getEntity() instanceof Player p ? p : null;
        }

        public ItemStack getStack() {
            return raw.getStack();
        }

        public String getItemId() {
            return itemIdOf(raw.getStack());
        }

        public int getAmount() {
            return raw.getAmount();
        }

        public void setAmount(int amount) {
            raw.setAmount(amount);
        }

        public int getDelta() {
            return raw.getAmount();
        }

        public void setDelta(int delta) {
            raw.setAmount(delta);
        }
    }

    /**
     * 遗物等级变更事件（可改 delta 或取消）。
     */
    public static class LevelChangeEventJS extends EventJS {
        private final IRelicItem relic;
        private final ItemStack stack;
        private int delta;
        private boolean modified;

        public LevelChangeEventJS(IRelicItem relic, ItemStack stack, int delta) {
            this.relic = relic;
            this.stack = stack;
            this.delta = delta;
        }

        public IRelicItem getRelic() {
            return relic;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return itemIdOf(stack);
        }

        public int getCurrentLevel() {
            return relic.getLevel(stack);
        }

        public int getDelta() {
            return delta;
        }

        public void setDelta(int delta) {
            this.delta = delta;
            this.modified = true;
        }

        public boolean isModified() {
            return modified;
        }
    }

    /**
     * 任意遗物主动技能释放拦截事件（可取消）。
     */
    public static class AbilityActivateEventJS extends EventJS {
        private final Player player;
        private final ItemStack stack;
        private final IRelicItem relic;
        private final String ability;
        private final CastType castType;
        private final CastStage stage;

        public AbilityActivateEventJS(Player player, ItemStack stack, IRelicItem relic, String ability, CastType castType, CastStage stage) {
            this.player = player;
            this.stack = stack;
            this.relic = relic;
            this.ability = ability;
            this.castType = castType;
            this.stage = stage;
        }

        public Player getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return itemIdOf(stack);
        }

        public String getAbility() {
            return ability;
        }

        public String getActivationType() {
            return castType == null ? "none" : castType.name().toLowerCase(Locale.ROOT);
        }

        public String getStage() {
            return stage == null ? "" : stage.name().toLowerCase(Locale.ROOT);
        }

        public double getStat(String statId) {
            return relic.getAbilityValue(stack, ability, statId);
        }
    }

    /**
     * 遗物技能升级事件（可取消，或自定义经验/技能点消耗）。
     */
    public static class AbilityUpgradeEventJS extends EventJS {
        private final ServerPlayer player;
        private final ItemStack stack;
        private final IRelicItem relic;
        private final String ability;
        private int xpCost;
        private int pointsCost;
        private boolean modified;

        public AbilityUpgradeEventJS(ServerPlayer player, ItemStack stack, IRelicItem relic, String ability, int xpCost, int pointsCost) {
            this.player = player;
            this.stack = stack;
            this.relic = relic;
            this.ability = ability;
            this.xpCost = xpCost;
            this.pointsCost = pointsCost;
        }

        public ServerPlayer getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return itemIdOf(stack);
        }

        public String getAbility() {
            return ability;
        }

        public int getCurrentAbilityPoints() {
            return relic.getAbilityPoints(stack, ability);
        }

        public int getXpCost() {
            return xpCost;
        }

        public void setXpCost(int xpCost) {
            this.xpCost = Math.max(0, xpCost);
            this.modified = true;
        }

        public int getPointsCost() {
            return pointsCost;
        }

        public void setPointsCost(int pointsCost) {
            this.pointsCost = Math.max(0, pointsCost);
            this.modified = true;
        }

        public boolean isModified() {
            return modified;
        }
    }

    /**
     * 遗物技能品质重随事件（可取消，或自定义玩家经验消耗）。
     */
    public static class RerollEventJS extends EventJS {
        private final ServerPlayer player;
        private final ItemStack stack;
        private final IRelicItem relic;
        private final String ability;
        private int xpCost;
        private boolean xpCostModified;

        public RerollEventJS(ServerPlayer player, ItemStack stack, IRelicItem relic, String ability, int xpCost) {
            this.player = player;
            this.stack = stack;
            this.relic = relic;
            this.ability = ability;
            this.xpCost = xpCost;
        }

        public ServerPlayer getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return itemIdOf(stack);
        }

        public String getAbility() {
            return ability;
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
     * 遗物技能点数重置事件（可取消，或自定义玩家经验消耗）。
     */
    public static class ResetEventJS extends EventJS {
        private final ServerPlayer player;
        private final ItemStack stack;
        private final IRelicItem relic;
        private final String ability;
        private int xpCost;
        private boolean xpCostModified;

        public ResetEventJS(ServerPlayer player, ItemStack stack, IRelicItem relic, String ability, int xpCost) {
            this.player = player;
            this.stack = stack;
            this.relic = relic;
            this.ability = ability;
            this.xpCost = xpCost;
        }

        public ServerPlayer getPlayer() {
            return player;
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getItemId() {
            return itemIdOf(stack);
        }

        public String getAbility() {
            return ability;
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
}
