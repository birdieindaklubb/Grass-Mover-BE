package dev.grassmoverbe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public enum OffsetGrid {
    MODERN_XZ(0.25f, 0),
    MODERN_GRASS(0.25f, 0.2f, true),
    MODERN_SPIKE(0.125f, 0),
    LEGACY_LINEAR_GRASS(0.175f, 0.35f, true),
    LEGACY_EARLY_GRASS(0.175f, 0.35f, true),
    LEGACY_GRASS(0.125f, 0.35f, true),
    LEGACY_FLOWER(0.175f, 0.1f),
    LEGACY_DOUBLE_PLANT(0.15f, 0),
    LEGACY_ROOTS_AND_CORAL(0.175f, 0),
    LEGACY_CORAL_FAN(0.09f, 0),
    LEGACY_PROPAGULE(0.25f, 0),
    LEGACY_BAMBOO(0, 0),
    LEGACY_SPIKE(0.25f, 0);

    private final float horizontalRange;
    private final float verticalRange;
    private final boolean grassMeshDrop;

    OffsetGrid(float horizontalRange, float verticalRange) {
        this(horizontalRange, verticalRange, false);
    }

    OffsetGrid(float horizontalRange, float verticalRange, boolean grassMeshDrop) {
        this.horizontalRange = horizontalRange;
        this.verticalRange = verticalRange;
        this.grassMeshDrop = grassMeshDrop;
    }

    public OffsetSteps sample(BlockPos pos, OffsetVersionRange range) {
        return switch (this) {
            case MODERN_XZ, MODERN_GRASS, MODERN_SPIKE -> BedrockOffsets.at(pos, range.wrapsModernX());
            case LEGACY_BAMBOO -> BedrockOffsets.legacyBamboo(pos);
            case LEGACY_SPIKE -> BedrockOffsets.legacyDripstone(pos);
            case LEGACY_DOUBLE_PLANT -> BedrockOffsets.legacyAt(pos, range.usesDoublePlantY());
            default -> BedrockOffsets.legacyAt(pos, true);
        };
    }

    public Vec3 offset(OffsetSteps steps) {
        if (this == LEGACY_BAMBOO) {
            return new Vec3(bambooAxis(steps.x()), 0, bambooAxis(steps.z()));
        }
        Vec3 offset = BedrockOffsets.base(steps, horizontalRange, verticalRange);
        if (this == LEGACY_SPIKE) {
            return new Vec3(Mth.clamp(offset.x, -0.125, 0.125), 0, Mth.clamp(offset.z, -0.125, 0.125));
        }
        return offset;
    }

    public OffsetSteps middle() {
        return switch (this) {
            case LEGACY_BAMBOO -> new OffsetSteps(5, 7, 5, OffsetSteps.AUTO_DROP);
            default -> grassMeshDrop ? OffsetSteps.GRASS_MIDDLE : OffsetSteps.MIDDLE;
        };
    }

    public OffsetSteps move(OffsetSteps steps, Direction direction) {
        return switch (this) {
            case LEGACY_BAMBOO -> steps.move(direction, 0, 11);
            case LEGACY_SPIKE -> steps.move(direction, 3, 12);
            default -> steps.move(direction);
        };
    }

    public boolean hasVerticalOffset() {
        return verticalRange != 0;
    }

    public boolean hasGrassMeshDrop() {
        return grassMeshDrop;
    }

    int grassDrop(BlockPos pos, OffsetSteps steps) {
        return steps.drop() == OffsetSteps.AUTO_DROP
            ? BedrockOffsets.grassDrop(pos, offset(steps), this == LEGACY_LINEAR_GRASS) : steps.drop();
    }

    private static double bambooAxis(int index) {
        return (Math.min(index, 11) - 7) / 16.0;
    }
}
