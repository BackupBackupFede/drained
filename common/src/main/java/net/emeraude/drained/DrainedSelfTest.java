package net.emeraude.drained;

import net.emeraude.drained.compat.Structures;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.FluidState;

/**
 * Behaviour check for a dedicated server, off unless the environment variable
 * {@code DRAINED_SELFTEST=true} is set. {@code selftest.ps1} runs it on every loader x every line
 * of MATRIX; the server halts itself once it is done.
 *
 * <p>Two stages. First every mixin target is force-loaded: mixins apply when their target class
 * loads, and half of this mod's targets are cold ({@code RuinedPortalPiece} only loads when a
 * ruined portal generates), so a broken injection point would otherwise stay invisible. Then fresh
 * chunks are generated far from spawn and their fluids counted — the only proof that the rules
 * still do something, not merely that they apply.
 *
 * <p>The witness: run it once with {@code drain_water=false} and {@code drain_lava=false} in
 * {@code config/drained.properties}. The fluid checks must then fail with thousands of blocks —
 * vanilla puts aquifer water and the lava floor under every region — or the count measures nothing.
 */
public final class DrainedSelfTest {

    private static final String SWITCH = Drained.MOD_ID.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "") + "_SELFTEST";

    /**
     * Every class this mod mixes into on every line, plus {@link WorldgenTargets} for the ones that
     * moved in 26.3. Keep in step with {@code drained.mixins.json} and WORLDGEN_MIXINS.
     */
    private static final String[] TARGETS = {
        "net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator",
        "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer",
        "net.minecraft.world.level.levelgen.feature.LakeFeature",
        "net.minecraft.world.level.levelgen.feature.DeltaFeature",
        "net.minecraft.world.level.levelgen.feature.WaterloggedVegetationPatchFeature",
        "net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece",
        "net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces$OceanMonumentPiece",
        "net.minecraft.world.level.storage.loot.LootTable",
    };

    /** Targets of @Pseudo mixins: present on some lines only, loaded when they exist. */
    private static final String[] OPTIONAL_TARGETS = {
        "net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature",
        "net.minecraft.world.level.levelgen.feature.SpeleothemClusterFeature",
    };

    /** Chunks per side of each sampled square. 6x6 = 36 chunks per dimension. */
    private static final int SIDE = 6;

    private DrainedSelfTest() {}

    public static boolean requested() {
        return "true".equalsIgnoreCase(System.getenv(SWITCH));
    }

    public static void run(MinecraftServer server) {
        List<String> failures = new ArrayList<>();
        try {
            check(failures, "mixin targets", targets());
            // Never-generated chunks every run: an old region file would prove nothing about this build.
            String fixed = System.getenv(SWITCH + "_ORIGIN");
            int origin = fixed != null ? Integer.parseInt(fixed) : 2000 + new Random().nextInt(100_000);
            check(failures, "overworld below sea level", noFluid(server.overworld(), origin, -64, 62));
            check(failures, "nether lava sea", noFluid(server.getLevel(Level.NETHER), origin, 0, 40));
        } catch (Throwable t) {
            Drained.LOGGER.error("[SELFTEST] crashed", t);
            failures.add("crash: " + t);
        }
        Drained.LOGGER.info("[SELFTEST] RESULT {}", failures.isEmpty() ? "PASS" : "FAIL " + failures);
        server.halt(false);
    }

    private static void check(List<String> failures, String name, String error) {
        if (error == null) {
            Drained.LOGGER.info("[SELFTEST] {} OK", name);
        } else {
            Drained.LOGGER.error("[SELFTEST] {} FAILED: {}", name, error);
            failures.add(name + ": " + error);
        }
    }

    private static String targets() {
        List<String> failed = new ArrayList<>();
        // A production Fabric 1.21.1 server runs in intermediary names (class_6724...), where these
        // Mojang names cannot resolve. The mixins applying at all is then shown by the server having
        // started (defaultRequire = 1), and their effect by the fluid counts below.
        // The class literal is remapped with the jar, the string is not: they disagree exactly then.
        if (!Level.class.getName().equals("net.minecraft.world.level.Level")) {
            Drained.LOGGER.info("[SELFTEST] runtime is not in Mojang names ({}) - class-loading check skipped", Level.class.getName());
            return null;
        }
        List<String> all = new ArrayList<>(List.of(TARGETS));
        all.addAll(List.of(WorldgenTargets.TARGETS));
        for (String name : all) {
            try {
                Class.forName(name, false, DrainedSelfTest.class.getClassLoader());
            } catch (Throwable t) {
                Drained.LOGGER.error("[SELFTEST] cannot load {}", name, t);
                failed.add(name.substring(name.lastIndexOf('.') + 1));
            }
        }
        for (String name : OPTIONAL_TARGETS) {
            try {
                Class.forName(name, false, DrainedSelfTest.class.getClassLoader());
            } catch (ClassNotFoundException absentOnThisLine) {
                Drained.LOGGER.info("[SELFTEST] {} does not exist on this line, its mixin is skipped", name);
            } catch (Throwable t) {
                Drained.LOGGER.error("[SELFTEST] cannot load {}", name, t);
                failed.add(name.substring(name.lastIndexOf('.') + 1));
            }
        }
        return failed.isEmpty() ? null : failed.size() + " of " + all.size() + " target(s) failed: " + failed;
    }

    /**
     * Generates a SIDE x SIDE square of chunks at chunk ({@code origin}, {@code origin}) and counts
     * water and lava between {@code minY} and {@code maxY}. Fluid inside a structure piece is the
     * water baked into its template (a stronghold's fountain room), which the mod keeps on purpose:
     * it is counted apart and never fails the check.
     */
    private static String noFluid(ServerLevel level, int origin, int minY, int maxY) {
        int water = 0, lava = 0, inStructures = 0, dripstone = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = origin; cx < origin + SIDE; cx++) {
            for (int cz = origin; cz < origin + SIDE; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = minY; y < maxY; y++) {
                            FluidState fluid = chunk.getFluidState(pos.set((cx << 4) + x, y, (cz << 4) + z));
                            // Dripstone clusters dug water pools on every line: seeing their blocks here
                            // is what makes "0 water" mean something for that source.
                            if (chunk.getBlockState(pos).is(Blocks.DRIPSTONE_BLOCK)) dripstone++;
                            if (fluid.isEmpty()) continue;
                            if (Structures.isReal(level.structureManager().getStructureWithPieceAt(pos, (Predicate<Holder<Structure>>) h -> true))) {
                                inStructures++;
                                continue;
                            }
                            if (fluid.is(FluidTags.WATER)) water++;
                            else if (fluid.is(FluidTags.LAVA)) lava++;
                            // The first few are named, so a failure says where to look.
                            if (water + lava == 1 && System.getenv(SWITCH + "_ORIGIN") != null) {
                                // Diagnosis aid: what surrounds the first leak (only with a fixed origin).
                                for (int dy = 2; dy >= -2; dy--) {
                                    StringBuilder row = new StringBuilder();
                                    for (int dx = -2; dx <= 2; dx++) {
                                        for (int dz = -2; dz <= 2; dz++) {
                                            String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                                                    level.getBlockState(pos.offset(dx, dy, dz)).getBlock()));
                                            row.append(id.replace("minecraft:", "")).append(dz == 2 ? " | " : ",");
                                        }
                                    }
                                    Drained.LOGGER.info("[SELFTEST]   dy={} {}", dy, row);
                                }
                            }
                            if (water + lava <= 5) {
                                Drained.LOGGER.info("[SELFTEST]   fluid at {} in {}, biome {}", pos.immutable(), chunk.getBlockState(pos),
                                        level.getBiome(pos).unwrapKey().map(Object::toString).orElse("?"));
                            }
                        }
                    }
                }
            }
        }
        Drained.LOGGER.info("[SELFTEST] {} y{}..{} at chunk {}: {} water, {} lava (+{} fluid blocks inside structures, allowed; {} dripstone blocks)",
                level.dimension(), minY, maxY, origin, water, lava, inStructures, dripstone);
        boolean wantDry = DrainedConfig.drainWater() && DrainedConfig.drainLava();
        if (!wantDry) return "config does not drain both fluids (witness run?) - " + water + " water, " + lava + " lava";
        return water + lava == 0 ? null : water + " water, " + lava + " lava";
    }
}
