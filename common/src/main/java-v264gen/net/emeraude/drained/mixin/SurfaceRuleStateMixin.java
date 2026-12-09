package net.emeraude.drained.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.emeraude.drained.DrainedFluids;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.material.rule.BlockRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Rules 1 and 2, part eight — the surface rules stop painting lava into the Nether's floor. 26.3
 * shape of the rule: see the java-oldgen copy for the hole-filled-with-lava rule it exists for.
 *
 * <p>26.3 replaced surface rules with data-driven "material rules". {@code BlockRule} is the leaf
 * that hands out a fixed block state — what {@code SurfaceRules$StateRule} was — and it is now a
 * public record, so it is named as a class literal. {@code tryApply(int, int, int)} keeps the old
 * descriptor.
 */
@Mixin(BlockRule.class)
public abstract class SurfaceRuleStateMixin {

    @ModifyReturnValue(method = "tryApply", at = @At("RETURN"), require = 1)
    private BlockState drained$noSurfaceFluid(BlockState original) {
        if (original == null) return null;
        return DrainedFluids.isDrained(original) ? Blocks.AIR.defaultBlockState() : original;
    }
}
