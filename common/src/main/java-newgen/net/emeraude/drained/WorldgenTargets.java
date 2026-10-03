package net.emeraude.drained;

/**
 * Mixin targets of the 26.3 worldgen generation. No carver here: carvers only mark blocks since
 * 26.3, and the aquifer fills them, so the picker and aquifer mixins already cover that path.
 */
final class WorldgenTargets {

    static final String[] TARGETS = {
        "net.minecraft.world.level.levelgen.material.rule.BlockRule",
        "net.minecraft.world.level.levelgen.material.MaterialSystem",
        "net.minecraft.world.level.levelgen.feature.SpringFeature",
    };

    private WorldgenTargets() {}
}
