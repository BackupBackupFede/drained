package net.emeraude.drained.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.emeraude.drained.DrainedConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Rule 1, the last water source — dripstone clusters stop digging little pools into cave floors.
 *
 * <p>Found by the self-test, not by reading: a fresh 1.21.1 region held a scatter of single water
 * sources at y -3 to -9, in plain tuff and deepslate, surrounded by dripstone blocks and pointed
 * dripstone. {@code DripstoneClusterFeature.placeColumn} replaces the floor block of some columns
 * with {@code Blocks.WATER} — a feature, so outside the picker, the aquifers and the carvers.
 *
 * <p>Refusing the pool at {@code canPlacePool} rather than filtering the water write: the refusal
 * sends vanilla down its own no-pool branch, so the floor block stays and the stalagmite grows from
 * where it would have grown without a pool. Filtering the write would have left the column
 * lowered by one over a floor that is still there.
 *
 * <p>Cross-version note: 26.x renamed the feature {@code SpeleothemClusterFeature} (it now grows
 * sulfur spikes too) and kept {@code canPlacePool} — with one more parameter on 26.2, as a record
 * method on 26.3, returning boolean on all three. The handler only sees that boolean, so one mixin
 * names both classes by string, {@link Pseudo} letting each line skip the one it does not have.
 */
@Pseudo
@Mixin(
        targets = {
            "net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature", // 1.21.1
            "net.minecraft.world.level.levelgen.feature.SpeleothemClusterFeature", // 26.x
        })
public abstract class DripstoneClusterFeatureMixin {

    @ModifyReturnValue(method = "canPlacePool", at = @At("RETURN"))
    private boolean drained$noDripstonePools(boolean original) {
        return original && !DrainedConfig.drainWater();
    }
}
