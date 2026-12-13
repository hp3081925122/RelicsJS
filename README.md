# RelicsJS

Full-featured KubeJS 7 addon for **Relics** (`0.12.x`, Minecraft `1.21.1` NeoForge) — create complete custom relics in pure JavaScript (abilities, scaling curves, active/toggle/charge/mode-cycle casts, research constellations, multi-relic synergies, ranks, loot injection, Curios attributes & slots), modify any existing relic dynamically, and hook into 12 relic lifecycle events.

## Documentation

- **English Wiki**: https://github.com/hp3081925122/RelicsJS/wiki
- **中文文档（GitHub Wiki）**: https://github.com/hp3081925122/RelicsJS/wiki/Home-zh

## Highlights

- **Zero-Java Custom Relics (`relics:relic` / `relics:item`)**: Wearable Curios relics & inventory/hand relics with automatic Curios slot tagging (`.curioSlot(...)`), automatic fallback localization & item textures, custom ability/synergy icon namespace support, abilities, stats, research star maps, synergies, loot pools, dynamic attributes, extra Curios slots, and lifecycle callbacks.
- **Dynamic Template & Loot Modification (`RelicEvents.modifyTemplate`, `RelicEvents.cacheKey`, `RelicEvents.modifyLoot`)**: Modify any vanilla Relics or third-party relic's stats, scaling curves, research constellations, leveling, synergies, and chest loot tables with full cache-key control.
- **12 Lifecycle Events (`RelicEvents`)**: `modifyTemplate`, `cacheKey`, `modifyLoot`, `experienceChange`, `levelChange`, `abilityModeSwitch`, `synergyModeSwitch`, `researchChange`, `abilityActivate`, `reroll`, `rankup`, `dismantle`.
- **4 Runtime Bindings**: `RelicAPI`, `RelicRank`, `RelicLoot`, `RelicRegistry`.

## License

MIT License — see [LICENSE](LICENSE).

---

# RelicsJS（Relics 遗物全功能 KubeJS 附属）

面向 **Relics（`0.12.x`，Minecraft `1.21.1` NeoForge）** 的全功能 KubeJS 7 附属模组：支持零 Java 代码用 JS 打造完整遗物（经验成长、多技能、属性曲线、主动/开关/蓄力/模式切换、星图研究、多遗物协同羁绊、世界宝箱掉落、动态属性与饰品槽、自动 Curios 标签与兜底本地化/贴图），支持无侵入魔改任意已有遗物，并提供 12 组全生命周期事件与 4 个运行时绑定。

## 文档入口

- **中文 Wiki**：https://github.com/hp3081925122/RelicsJS/wiki/Home-zh
- **English Wiki**：https://github.com/hp3081925122/RelicsJS/wiki

## 开源协议

MIT License — 详见 [LICENSE](LICENSE)。
