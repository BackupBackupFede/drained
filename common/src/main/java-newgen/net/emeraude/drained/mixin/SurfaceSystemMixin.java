package net.emeraude.drained.mixin;

import net.emeraude.drained.DrainedConfig;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A drained ocean looks like an exposed sea floor instead of growing a lawn. 26.3 shape of the
 * rule: see the java-oldgen copy for why the rules have to be told the sea level.
 *
 * <p>26.3 renamed {@code SurfaceSystem} to {@code material.MaterialSystem} and its context to
 * {@code MaterialRuleContext}; the mechanism is the same. {@code buildSurface} walks each column,
 * records a {@code waterHeight} only where it meets fluid, and passes it as argument 2 of
 * {@code MaterialRuleContext.updateY(int, int, int, int)} — {@code WaterCondition} still answers
 * "open air" when it is {@link Integer#MIN_VALUE}. {@code topMaterial} also calls {@code updateY},
 * but only for blocks above a carved cave, so it is left alone.
 */
@Mixin(MaterialSystem.class)
public abstract class SurfaceSystemMixin {

    @Shadow @Final private int seaLevel;

    @ModifyArg(
            method = "buildSurface",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/level/levelgen/material/MaterialRuleContext;updateY(IIII)V"),
            index = 2,
            require = 1)
    private int drained$seabedStaysBare(int waterHeight) {
        if (!DrainedConfig.bareOceanFloors() || !DrainedConfig.drainWater()) return waterHeight;
        return waterHeight == Integer.MIN_VALUE ? this.seaLevel : waterHeight;
    }
}
