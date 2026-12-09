package net.emeraude.drained;

/**
 * Mixin targets of the 26.4 worldgen generation (26.3 plus the surface walk moving to ChunkTerrainBuilder). No carver here: carvers only mark blocks since
 * 26.3, and the aquifer fills them, so the picker and aquifer mixins already cover that path.
 */
final class WorldgenTargets {

    static final String[] TARGETS = {
        "net.minecraft.world.level.levelgen.material.rule.BlockRule",
        "net.minecraft.world.level.levelgen.ChunkTerrainBuilder",
        "net.minecraft.world.level.levelgen.feature.SpringFeature",
    };

    private WorldgenTargets() {}
}
