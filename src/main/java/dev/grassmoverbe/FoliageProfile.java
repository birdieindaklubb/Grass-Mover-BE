package dev.grassmoverbe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public enum FoliageProfile {
    VANILLA,
    SHORT_GRASS(centered(0.1f, 0, 0.8f)),
    SHORT_DRY_GRASS(centered(0.125f, 0, 0.625f)),
    TALL_DRY_GRASS(centered(0.0625f, 0, 1)),
    FLOWER(Shapes.box(0.15f, 0, 0.15f, 0.7f, 0.6f, 0.7f)),
    DOUBLE_PLANT,
    BAMBOO,
    BAMBOO_SAPLING(centered(0.1f, 0, 0.8f)),
    SPIKE,
    HANGING_ROOTS(centered(0.15f, 0.7f, 1)),
    NETHER_SPROUTS(centered(0.15f, 0, 0.3f)),
    PROPAGULE,
    CORAL(centered(0.1f, 0, 0.8f)),
    CORAL_FAN(centered(0.2f, 0, 0.4f)),
    SEAGRASS(centered(0.1f, 0, 0.8f)),
    SMALL_DRIPLEAF;

    private static final VoxelShape LOWER_PLANT = centered(0.3f, 0, 1);
    private static final VoxelShape UPPER_PLANT = centered(0.3f, 0, 0.6f);
    private static final VoxelShape THIN_BAMBOO = Shapes.box(0.5, 0, 0.5, 0.625, 1, 0.625);
    private static final VoxelShape THICK_BAMBOO = Shapes.box(0.5, 0, 0.5, 0.6875, 1, 0.6875);
    private static final VoxelShape TIP_UP = centered(0.3125f, 0, 0.6875f);
    private static final VoxelShape TIP_DOWN = centered(0.3125f, 0.3125f, 1);
    private static final VoxelShape TIP_MERGE = centered(0.3125f, 0, 1);
    private static final VoxelShape FRUSTUM = centered(0.25f, 0, 1);
    private static final VoxelShape MIDDLE = centered(0.1875f, 0, 1);
    private static final VoxelShape BASE = centered(0.125f, 0, 1);
    private static final VoxelShape[] PROPAGULE_BY_AGE = {
        centered(0.375f, 0.75f, 1), centered(0.375f, 0.625f, 1),
        centered(0.375f, 0.4375f, 1), centered(0.375f, 0.1875f, 1), centered(0.375f, 0, 1)
    };

    private final VoxelShape outline;

    FoliageProfile() {
        this(null);
    }

    FoliageProfile(VoxelShape outline) {
        this.outline = outline;
    }

    public static FoliageProfile forState(BlockState state) {
        return BuiltInRegistries.BLOCK.getResourceKey(state.getBlock())
            .map(key -> forBlock(key.location())).orElse(VANILLA);
    }

    public static FoliageProfile forBlock(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")) {
            return VANILLA;
        }
        return switch (id.getPath()) {
            case "short_grass", "fern" -> SHORT_GRASS;
            case "short_dry_grass" -> SHORT_DRY_GRASS;
            case "tall_dry_grass" -> TALL_DRY_GRASS;
            case "dandelion", "golden_dandelion", "poppy", "blue_orchid", "allium", "azure_bluet",
                 "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower",
                 "wither_rose", "lily_of_the_valley", "torchflower", "open_eyeblossom", "closed_eyeblossom",
                 "crimson_roots", "warped_roots" -> FLOWER;
            case "tall_grass", "large_fern", "sunflower", "lilac", "rose_bush", "peony", "pitcher_plant" -> DOUBLE_PLANT;
            case "bamboo" -> BAMBOO;
            case "bamboo_sapling" -> BAMBOO_SAPLING;
            case "pointed_dripstone", "sulfur_spike" -> SPIKE;
            case "hanging_roots" -> HANGING_ROOTS;
            case "nether_sprouts" -> NETHER_SPROUTS;
            case "mangrove_propagule" -> PROPAGULE;
            case "tube_coral", "brain_coral", "bubble_coral", "fire_coral", "horn_coral",
                 "dead_tube_coral", "dead_brain_coral", "dead_bubble_coral", "dead_fire_coral", "dead_horn_coral" -> CORAL;
            case "tube_coral_fan", "brain_coral_fan", "bubble_coral_fan", "fire_coral_fan", "horn_coral_fan",
                 "dead_tube_coral_fan", "dead_brain_coral_fan", "dead_bubble_coral_fan", "dead_fire_coral_fan",
                 "dead_horn_coral_fan" -> CORAL_FAN;
            case "seagrass", "tall_seagrass" -> SEAGRASS;
            case "small_dripleaf" -> SMALL_DRIPLEAF;
            default -> VANILLA;
        };
    }

    public boolean editable() {
        return this != VANILLA && this != SEAGRASS && this != SMALL_DRIPLEAF;
    }

    public BlockPos anchor(BlockState state, BlockPos pos) {
        return this == DOUBLE_PLANT
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
            ? pos.below() : pos;
    }

    public OffsetGrid grid(OffsetVersionRange range) {
        if (this == SHORT_GRASS) {
            return range.shortGrassGrid();
        }
        if (range.isModern()) {
            return switch (this) {
                case SHORT_DRY_GRASS, TALL_DRY_GRASS -> OffsetGrid.MODERN_GRASS;
                case SPIKE -> OffsetGrid.MODERN_SPIKE;
                default -> OffsetGrid.MODERN_XZ;
            };
        }
        return switch (this) {
            case SHORT_DRY_GRASS, TALL_DRY_GRASS -> OffsetGrid.MODERN_GRASS;
            case FLOWER -> OffsetGrid.LEGACY_FLOWER;
            case DOUBLE_PLANT -> OffsetGrid.LEGACY_DOUBLE_PLANT;
            case BAMBOO, BAMBOO_SAPLING -> OffsetGrid.LEGACY_BAMBOO;
            case SPIKE -> OffsetGrid.LEGACY_SPIKE;
            case CORAL, HANGING_ROOTS, NETHER_SPROUTS -> OffsetGrid.LEGACY_ROOTS_AND_CORAL;
            case CORAL_FAN -> OffsetGrid.LEGACY_CORAL_FAN;
            case PROPAGULE -> OffsetGrid.LEGACY_PROPAGULE;
            default -> OffsetGrid.MODERN_XZ;
        };
    }

    public Vec3 modelOffset(BlockState state, BlockPos pos, OffsetSteps steps, OffsetGrid grid) {
        if (this == CORAL || this == SMALL_DRIPLEAF || this == SEAGRASS) {
            return Vec3.ZERO;
        }
        Vec3 offset = grid.offset(steps);
        if (grid.hasGrassMeshDrop()) {
            return offset.add(0, -grid.grassDrop(pos, steps) / 16.0, 0);
        }
        if (this == BAMBOO) {
            double halfThickness = isThickBamboo(state) ? 0.09375 : 0.0625;
            return offset.add(halfThickness, 0, halfThickness);
        }
        return offset;
    }

    public VoxelShape selectionShape(BlockState state, OffsetSteps steps, OffsetGrid grid) {
        if (this == SMALL_DRIPLEAF) {
            return Shapes.block();
        }
        VoxelShape box = switch (this) {
            case BAMBOO -> bambooBox(state);
            case SPIKE -> spikeBox(state);
            case DOUBLE_PLANT -> state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                ? UPPER_PLANT : LOWER_PLANT;
            case PROPAGULE -> PROPAGULE_BY_AGE[state.getValue(BlockStateProperties.HANGING)
                ? state.getValue(BlockStateProperties.AGE_4) : 4];
            default -> outline;
        };
        return box == null || this == SEAGRASS ? box : box.move(grid.offset(steps));
    }

    public VoxelShape collisionShape(BlockState state, OffsetSteps steps, OffsetGrid grid) {
        // These two blocks have solid Bedrock shapes. The other targets keep their vanilla empty collision.
        return switch (this) {
            case BAMBOO -> bambooBox(state).move(grid.offset(steps));
            case SPIKE -> spikeBox(state).move(grid.offset(steps));
            default -> null;
        };
    }

    public boolean hasSolidCollision() {
        return this == BAMBOO || this == SPIKE;
    }

    private static VoxelShape bambooBox(BlockState state) {
        return isThickBamboo(state) ? THICK_BAMBOO : THIN_BAMBOO;
    }

    private static boolean isThickBamboo(BlockState state) {
        return state.getValue(BlockStateProperties.AGE_1) != 0;
    }

    private static VoxelShape spikeBox(BlockState state) {
        return switch (state.getValue(BlockStateProperties.DRIPSTONE_THICKNESS)) {
            case TIP -> state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.DOWN ? TIP_DOWN : TIP_UP;
            case TIP_MERGE -> TIP_MERGE;
            case FRUSTUM -> FRUSTUM;
            case MIDDLE -> MIDDLE;
            case BASE -> BASE;
        };
    }

    private static VoxelShape centered(float inset, float bottom, float top) {
        return Shapes.box(inset, bottom, inset, 1 - inset, top, 1 - inset);
    }
}

