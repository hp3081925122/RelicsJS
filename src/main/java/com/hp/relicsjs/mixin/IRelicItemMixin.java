package com.hp.relicsjs.mixin;

import com.hp.relicsjs.RelicsJS;
import com.hp.relicsjs.kubejs.RelicEvents;
import com.hp.relicsjs.kubejs.event.RelicLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * 覆写 IRelicItem#addLevel（保持 0.8.0.13 原始升级与点数发放逻辑），在变动前派发 RelicEvents.levelChange 支持改写增量或取消。
 */
@Mixin(value = IRelicItem.class, remap = false)
public interface IRelicItemMixin {

    /**
     * @author RelicsJS
     * @reason Mixin 0.8.5 不支持对接口方法使用 @Inject，因此保留原版 addLevel 完整逻辑并前置派发 RelicEvents.levelChange。
     */
    @Overwrite
    default void addLevel(ItemStack stack, int amount) {
        IRelicItem self = (IRelicItem) (Object) this;
        int delta = amount;
        if (delta != 0 && RelicEvents.LEVEL_CHANGE.hasListeners()) {
            try {
                RelicLifecycleEventJS.LevelChangeEventJS jsEvent = new RelicLifecycleEventJS.LevelChangeEventJS(self, stack, delta);
                EventResult result = RelicEvents.LEVEL_CHANGE.post(ScriptType.SERVER, jsEvent);
                if (result.interruptFalse()) {
                    return;
                }
                delta = jsEvent.getDelta();
            } catch (Throwable t) {
                RelicsJS.LOGGER.error("[RelicsJS] Error in RelicEvents.levelChange", t);
            }
        }
        if (delta == 0) {
            return;
        }
        if (delta > 0) {
            self.addPoints(stack, Mth.clamp(delta, 0, self.getLevelingData().getMaxLevel() - self.getLevel(stack)));
        }
        self.setLevel(stack, self.getLevel(stack) + delta);
    }
}
