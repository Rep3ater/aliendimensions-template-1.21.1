package com.alien.dimension.worldgen;

import com.alien.dimension.block.AlienFungalShelfBlock;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.FloraSpeciesSpec;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Generates evolved, multi-part alien flora architectures tailored to each dimension's
 * gravity, starlight, and biome ecology, complete with hanging tendrils, edible fruiting bulbs,
 * geothermal tube colonies, and basal organic detritus rings for decomposers.
 */
public final class AlienFloraGenerator {

    private AlienFloraGenerator() {}

    public static void generateFlora(WorldGenLevel level, BlockPos base, FloraSpeciesSpec spec, AlienDimensionProfile profile, RandomSource rand) {
        int height = spec.minHeight() + rand.nextInt(Math.max(1, spec.maxHeight() - spec.minHeight() + 1));
        switch (spec.archetype()) {
            case CANOPY_UMBRELLA -> buildCanopyUmbrella(level, base, height, spec, rand);
            case SPIRAL_SPIRE -> buildSpiralSpire(level, base, height, spec, rand);
            case BULBOUS_MANGROVE -> buildBulbousMangrove(level, base, height, spec, rand);
            case MYCELIAL_TOWER -> buildMycelialTower(level, base, height, spec, rand);
            case CRYSTAL_CORAL_FAN -> buildCrystalCoralFan(level, base, height, spec, rand);
            case TENDRIL_WILLOW -> buildTendrilWillow(level, base, height, spec, rand);
            case GEOTHERMAL_TUBE_COLONY -> buildGeothermalTubeColony(level, base, height, spec, rand);
        }

        // Mature alien flora sheds organic detritus AND hosts symbiotic bracket fungi & spore pods!
        if (rand.nextFloat() < 0.65f) {
            int dx = rand.nextIntBetweenInclusive(-2, 2);
            int dz = rand.nextIntBetweenInclusive(-2, 2);
            if (dx != 0 || dz != 0) {
                BlockPos litter = base.offset(dx, 0, dz);
                if (canReplaceAir(level, litter) && level.getBlockState(litter.below()).isSolid()) {
                    BlockState groundEco = rand.nextFloat() < 0.35f
                            ? ModBlocks.MYCELIAL_SPORE_POD.get().defaultBlockState()
                            : ModBlocks.ORGANIC_DETRITUS.get().defaultBlockState();
                    setSafe(level, litter, groundEco);
                }
            }
        }
        // Attach 3D glowing bracket fungi onto the lower trunk for rich layered silhouette!
        if (rand.nextFloat() < 0.60f && height >= 4) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(rand);
            BlockPos trunkPos = base.above(1 + rand.nextInt(Math.min(3, height - 2)));
            BlockPos shelfPos = trunkPos.relative(side);
            if (level.getBlockState(trunkPos).is(ModBlocks.ALIEN_STEM.get()) && canReplaceAir(level, shelfPos)) {
                setSafe(level, shelfPos, ModBlocks.ALIEN_FUNGAL_SHELF.get().defaultBlockState()
                        .setValue(AlienFungalShelfBlock.FACING, side));
            }
        }
    }

    /**
     * Generates an ancient half-buried alien megafauna fossil ribcage landmark,
     * grounding each dimension in thousands of years of evolutionary history!
     */
    public static void generateAncientFossil(WorldGenLevel level, BlockPos base, RandomSource rand) {
        BlockState boneY = ModBlocks.ALIEN_BONE_FOSSIL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState boneX = ModBlocks.ALIEN_BONE_FOSSIL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState boneZ = ModBlocks.ALIEN_BONE_FOSSIL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        boolean alongX = rand.nextBoolean();
        int ribs = 3 + rand.nextInt(3);

        for (int i = 0; i < ribs; i++) {
            int offset = i * 2;
            BlockPos spine = alongX ? base.offset(offset, 0, 0) : base.offset(0, 0, offset);
            setSafe(level, spine, alongX ? boneX : boneZ);

            // Arched rib bones curving upward on both sides
            for (int side : new int[]{-1, 1}) {
                BlockPos ribLow = alongX ? spine.offset(0, 1, side * 2) : spine.offset(side * 2, 1, 0);
                BlockPos ribMid = alongX ? spine.offset(0, 2, side * 2) : spine.offset(side * 2, 2, 0);
                BlockPos ribTop = alongX ? spine.offset(0, 3, side) : spine.offset(side, 3, 0);
                if (canReplaceAir(level, ribLow)) setSafe(level, ribLow, boneY);
                if (canReplaceAir(level, ribMid)) setSafe(level, ribMid, boneY);
                if (rand.nextFloat() < 0.7f && canReplaceAir(level, ribTop)) setSafe(level, ribTop, alongX ? boneZ : boneX);
            }
        }
    }

    private static void buildCanopyUmbrella(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        // Flared buttress roots for ancient evolved feel
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos root = base.relative(dir);
            if (canReplaceAir(level, root) && level.getBlockState(root.below()).isSolid()) {
                setSafe(level, root, stem);
            }
        }

        // Gently leaning trunk
        int leanX = rand.nextIntBetweenInclusive(-1, 1);
        int leanZ = rand.nextIntBetweenInclusive(-1, 1);
        BlockPos top = base;
        for (int y = 0; y < height; y++) {
            int ox = (y > height / 2) ? leanX : 0;
            int oz = (y > height / 2) ? leanZ : 0;
            top = base.offset(ox, y, oz);
            setSafe(level, top, stem);
        }

        // Broad multi-tiered solar-catching umbrella canopy
        int rad = Math.max(3, spec.canopyRadius());
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= rad + 0.35) {
                    int yOff = dist > rad - 1.0 ? -1 : (dist < 1.5 ? 1 : 0);
                    BlockPos p = top.offset(dx, yOff, dz);
                    if (canReplaceAir(level, p)) {
                        setSafe(level, p, canopy);
                    }
                    // Bioluminescent fruiting bulbs underneath for herbivores & light
                    if (spec.hasBiolumBulbs() && dist > 1.2 && dist < rad - 0.5 && rand.nextFloat() < 0.14f) {
                        BlockPos bp = p.below();
                        if (canReplaceAir(level, bp)) {
                            setSafe(level, bp, bulb);
                        }
                    } else if (spec.hasHangingTendrils() && dist >= rad - 1.2 && rand.nextFloat() < 0.25f) {
                        hangTendril(level, p.below(), 2 + rand.nextInt(4));
                    }
                }
            }
        }
    }

    private static void buildSpiralSpire(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        double phase = rand.nextDouble() * Math.PI * 2.0;
        BlockPos cur = base;
        for (int y = 0; y < height; y++) {
            int ox = (int) Math.round(Math.cos(phase + y * 0.45) * (y > 2 ? 1.0 : 0.0));
            int oz = (int) Math.round(Math.sin(phase + y * 0.45) * (y > 2 ? 1.0 : 0.0));
            cur = base.offset(ox, y, oz);
            setSafe(level, cur, stem);

            // Whorled photosynthetic fins every 3 blocks
            if (y >= 3 && y % 3 == 0) {
                int wRad = Math.max(1, spec.canopyRadius() - (y * 2 / height));
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    for (int s = 1; s <= wRad; s++) {
                        BlockPos fp = cur.relative(d, s);
                        if (canReplaceAir(level, fp)) setSafe(level, fp, canopy);
                    }
                }
            }
        }
        // Luminous crown bloom
        if (canReplaceAir(level, cur.above())) {
            setSafe(level, cur.above(), spec.hasBiolumBulbs() ? bulb : ModBlocks.ALIEN_SPORE_BLOOM.get().defaultBlockState());
        }
    }

    private static void buildBulbousMangrove(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        // Arched stilt roots lifting the trunk above tidal flats
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos foot = base.relative(d, 2);
            for (int y = -2; y <= 1; y++) {
                BlockPos p = foot.offset(0, y, 0);
                if (canReplaceAir(level, p)) setSafe(level, p, stem);
            }
            setSafe(level, base.relative(d).above(2), stem);
        }

        BlockPos top = base.above(2);
        for (int y = 2; y < height; y++) {
            top = base.above(y);
            setSafe(level, top, stem);
        }

        int rad = Math.max(2, spec.canopyRadius());
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.4);
                    if (d <= rad + 0.2) {
                        BlockPos p = top.offset(dx, dy, dz);
                        if (canReplaceAir(level, p)) {
                            setSafe(level, p, (dy == -1 && rand.nextFloat() < 0.2f && spec.hasBiolumBulbs()) ? bulb : canopy);
                        }
                    }
                }
            }
        }
    }

    private static void buildMycelialTower(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState cap = ModBlocks.ALIEN_CAP.get().defaultBlockState();
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        for (int y = 0; y < height; y++) {
            setSafe(level, base.above(y), stem);
            // Mid-trunk fungal shelves
            if (y > 2 && y < height - 2 && y % 3 == 0) {
                Direction shelfDir = Direction.Plane.HORIZONTAL.getRandomDirection(rand);
                BlockPos sc = base.above(y).relative(shelfDir);
                for (int sx = -1; sx <= 1; sx++) {
                    for (int sz = -1; sz <= 1; sz++) {
                        BlockPos sp = sc.offset(sx, 0, sz);
                        if (canReplaceAir(level, sp)) setSafe(level, sp, cap);
                    }
                }
            }
        }

        // Broad domed mycelial cap at apex
        BlockPos top = base.above(height);
        int rad = Math.max(2, spec.canopyRadius());
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= rad + 0.2) {
                    int yOff = dist < rad * 0.55 ? 1 : 0;
                    BlockPos cp = top.offset(dx, yOff, dz);
                    if (canReplaceAir(level, cp)) setSafe(level, cp, cap);
                    if (spec.hasBiolumBulbs() && dist <= 1.5 && canReplaceAir(level, cp.below())) {
                        setSafe(level, cp.below(), bulb);
                    }
                }
            }
        }
    }

    private static void buildCrystalCoralFan(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();
        BlockState cap = ModBlocks.ALIEN_CAP.get().defaultBlockState();

        int h = Math.max(4, Math.min(height, 10));
        boolean xAxis = rand.nextBoolean();
        for (int y = 0; y < h; y++) {
            setSafe(level, base.above(y), y < 2 ? stem : crystal);
            if (y >= 2) {
                int span = Math.min(3, y - 1);
                for (int s = -span; s <= span; s++) {
                    if (s == 0) continue;
                    if (Math.abs(s) == span && rand.nextFloat() < 0.3f) continue;
                    BlockPos bp = xAxis ? base.offset(s, y, 0) : base.offset(0, y, s);
                    if (canReplaceAir(level, bp)) {
                        setSafe(level, bp, (Math.abs(s) == span) ? cap : crystal);
                    }
                }
            }
        }
    }

    private static void buildTendrilWillow(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState();
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        Direction archDir = Direction.Plane.HORIZONTAL.getRandomDirection(rand);
        BlockPos cur = base;
        for (int y = 0; y < height; y++) {
            if (y > height / 2) {
                cur = cur.relative(archDir).above();
            } else {
                cur = cur.above();
            }
            setSafe(level, cur, stem);
        }

        // Drooping canopy curtain with long glowing tendrils
        int rad = Math.max(2, spec.canopyRadius());
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= rad) {
                    BlockPos p = cur.offset(dx, 0, dz);
                    if (canReplaceAir(level, p)) setSafe(level, p, canopy);
                    if (dist >= rad - 1.2 && rand.nextFloat() < 0.55f) {
                        hangTendril(level, p.below(), 3 + rand.nextInt(5));
                    } else if (spec.hasBiolumBulbs() && rand.nextFloat() < 0.15f && canReplaceAir(level, p.below())) {
                        setSafe(level, p.below(), bulb);
                    }
                }
            }
        }
    }

    private static void buildGeothermalTubeColony(WorldGenLevel level, BlockPos base, int height, FloraSpeciesSpec spec, RandomSource rand) {
        BlockState vent = ModBlocks.THERMAL_VENT.get().defaultBlockState();
        BlockState stem = ModBlocks.ALIEN_STEM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState bulb = ModBlocks.ALIEN_BULB.get().defaultBlockState();

        // Central hydrothermal chimney
        setSafe(level, base, vent);
        setSafe(level, base.above(), vent);

        // Ring of chemosynthetic living tube stalks feeding off the vent's minerals
        int tubes = 3 + rand.nextInt(4);
        for (int i = 0; i < tubes; i++) {
            int dx = rand.nextIntBetweenInclusive(-2, 2);
            int dz = rand.nextIntBetweenInclusive(-2, 2);
            if (dx == 0 && dz == 0) continue;
            int th = 2 + rand.nextInt(Math.max(3, Math.min(6, height / 2)));
            BlockPos tb = base.offset(dx, 0, dz);
            for (int y = 0; y < th; y++) {
                if (canReplaceAir(level, tb.above(y))) setSafe(level, tb.above(y), stem);
            }
            if (canReplaceAir(level, tb.above(th))) setSafe(level, tb.above(th), bulb);
        }
    }

    public static int hangTendril(WorldGenLevel level, BlockPos start, int len) {
        int clampedLen = Math.max(1, Math.min(len, com.alien.dimension.block.AlienTendrilBlock.MAX_LENGTH));
        int minY = level.getMinBuildHeight() + 1;
        int maxY = level.getMaxBuildHeight() - 1;
        if (start.getY() < minY || start.getY() > maxY) return 0;

        BlockPos abovePos = start.above();
        BlockState aboveState = level.getBlockState(abovePos);
        if (aboveState.is(ModBlocks.ALIEN_TENDRIL.get())) return 0;

        BlockState bodyState = ModBlocks.ALIEN_TENDRIL.get().defaultBlockState().setValue(com.alien.dimension.block.AlienTendrilBlock.TIP, false);
        BlockState tipState = ModBlocks.ALIEN_TENDRIL.get().defaultBlockState().setValue(com.alien.dimension.block.AlienTendrilBlock.TIP, true);
        if (!level.getBlockState(start).isAir() || !tipState.canSurvive(level, start)) {
            return 0;
        }

        int actualLen = 0;
        for (int i = 0; i < clampedLen; i++) {
            BlockPos p = start.below(i);
            if (p.getY() < minY || !level.getBlockState(p).isAir()) {
                break;
            }
            actualLen++;
        }
        if (actualLen == 0) return 0;

        for (int i = 0; i < actualLen; i++) {
            BlockPos p = start.below(i);
            BlockState state = (i == actualLen - 1) ? tipState : bodyState;
            level.setBlock(p, state, 2);
        }
        return actualLen;
    }

    public static boolean hangCluster(WorldGenLevel level, BlockPos pos) {
        if (pos.getY() < level.getMinBuildHeight() + 1 || pos.getY() >= level.getMaxBuildHeight() - 1) return false;
        if (!level.getBlockState(pos).isAir()) return false;
        BlockState clusterState = ModBlocks.ALIEN_HANGING_CLUSTER.get().defaultBlockState();
        if (clusterState.canSurvive(level, pos)) {
            level.setBlock(pos, clusterState, 2);
            return true;
        }
        return false;
    }

    private static boolean canReplaceAir(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || (state.canBeReplaced() && !state.liquid());
    }

    private static void setSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() >= level.getMinBuildHeight() + 1 && pos.getY() < level.getMaxBuildHeight() - 1) {
            level.setBlock(pos, state, 2);
        }
    }
}
