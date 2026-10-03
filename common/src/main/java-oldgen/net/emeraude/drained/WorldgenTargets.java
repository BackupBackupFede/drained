package net.emeraude.drained;

/** Mixin targets of the worldgen generation before 26.3 (1.21.1, 26.2). */
final class WorldgenTargets {

    static final String[] TARGETS = {
        "net.minecraft.world.level.levelgen.SurfaceRules$StateRule",
        "net.minecraft.world.level.levelgen.SurfaceSystem",
        "net.minecraft.world.level.levelgen.feature.SpringFeature",
        "net.minecraft.world.level.levelgen.carver.WorldCarver",
        "net.minecraft.world.level.levelgen.carver.NetherWorldCarver",
    };

    private WorldgenTargets() {}
}
