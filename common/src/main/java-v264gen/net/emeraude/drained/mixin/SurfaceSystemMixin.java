package net.emeraude.drained.mixin;

import net.emeraude.drained.DrainedConfig;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A drained ocean looks like an exposed sea floor instead of growing a lawn. 26.4 shape of the
 * rule: see the java-oldgen copy for why the rules have to be told the sea level.
 *
 * <p>26.4 moved the column walk out of {@code MaterialSystem.buildSurface} into
 * {@code ChunkTerrainBuilder.fillColumn}, which now places terrain and surface in one pass. It still
 * records a {@code waterHeight} only where it meets fluid ({@link Integer#MIN_VALUE} otherwise) and
 * passes it as argument 2 of {@code MaterialRuleContext.updateY(int, int, int, int)} — at both of its
 * call sites, which are the only callers of updateY on this line. The sea level now comes from the
 * rule context instead of a field of the surface system. The class name is kept so the mixin list
 * stays the same on every generation.
 */
@Mixin(ChunkTerrainBuilder.class)
public abstract class SurfaceSystemMixin {

    @Shadow @Final private MaterialRuleContext ruleContext;

    @ModifyArg(
            method = "fillColumn",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/level/levelgen/material/MaterialRuleContext;updateY(IIII)V"),
            index = 2,
            require = 1)
    private int drained$seabedStaysBare(int waterHeight) {
        if (!DrainedConfig.bareOceanFloors() || !DrainedConfig.drainWater()) return waterHeight;
        return waterHeight == Integer.MIN_VALUE ? this.ruleContext.getSeaLevel() : waterHeight;
    }
}
