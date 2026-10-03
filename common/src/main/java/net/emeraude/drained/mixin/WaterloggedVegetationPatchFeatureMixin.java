package net.emeraude.drained.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.emeraude.drained.DrainedConfig;
import net.emeraude.drained.DrainedFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.WaterloggedVegetationPatchFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Rule 1 — the lush caves' clay pools stay dry.
 *
 * <p>{@code clay_pool_with_dripleaves} is a {@code waterlogged_vegetation_patch}: it lays a clay
 * patch, sets {@code Blocks.WATER} on every surface block walled in on all sides, then plants
 * dripleaf and waterlogs it. Both writes are water a bucket can take, placed by a feature — outside
 * the picker, the aquifers and the carvers.
 *
 * <p>The pool write is skipped, which leaves the clay where the water would have been; the
 * vegetation is planted unwaterlogged. Everything else about the patch stays vanilla.
 *
 * <p>Cross-version note: the class and both writes — {@code WorldGenLevel.setBlock(BlockPos,
 * BlockState, int)Z} — exist unchanged on 1.21.1, 26.2 and 26.3, and each method name is unique in
 * the class. Only the target methods' own parameters differ, which these handlers never see.
 */
@Mixin(WaterloggedVegetationPatchFeature.class)
public abstract class WaterloggedVegetationPatchFeatureMixin {

    @WrapWithCondition(
            method = "placeGroundPatch",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/WorldGenLevel;setBlock("
                                            + "Lnet/minecraft/core/BlockPos;"
                                            + "Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean drained$noClayPool(WorldGenLevel level, BlockPos pos, BlockState state, int flags) {
        return !DrainedFluids.isDrained(state);
    }

    @ModifyExpressionValue(
            method = "placeVegetation",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;hasProperty("
                                            + "Lnet/minecraft/world/level/block/state/properties/Property;)Z"))
    private boolean drained$noWaterloggedVegetation(boolean hasWaterlogged) {
        // "Has no WATERLOGGED property" sends vanilla past the waterlogging write.
        return hasWaterlogged && !DrainedConfig.drainWater();
    }
}
