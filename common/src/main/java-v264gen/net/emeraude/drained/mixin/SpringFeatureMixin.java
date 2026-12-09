package net.emeraude.drained.mixin;

import net.emeraude.drained.DrainedFluids;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Rules 1 and 2, part three — no springs. 26.3 shape of the rule: see the java-oldgen copy for why
 * springs matter at all.
 *
 * <p>26.3 turned features into records that carry their own configuration, so the spring's fluid is
 * the record component {@code state()} rather than a field of a {@code SpringConfiguration} handed
 * in through a {@code FeaturePlaceContext}. {@code place} is the record's only method of that name.
 * The handler takes no target arguments, which Mixin allows for {@code @Inject}.
 */
@Mixin(SpringFeature.class)
public abstract class SpringFeatureMixin {

    @Shadow
    public abstract FluidState state();

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void drained$noSprings(CallbackInfoReturnable<Boolean> cir) {
        if (DrainedFluids.isDrained(this.state().createLegacyBlock())) {
            cir.setReturnValue(false);
        }
    }
}
