package dev.grassmoverbe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class BedrockOffsets {
    private static final long GOLDEN_RATIO = 0x9E3779B97F4A7C15L;
    private static final long SILVER_RATIO = 0x6A09E667F3BCC909L;
    private static final int POSITION_HASH_SALT = 0x9E3779B9;
    private static final long FNV_BASIS = 0xCBF29CE484222325L;
    private static final long FNV_PRIME = 0x100000001B3L;

    private BedrockOffsets() {
    }

    public static OffsetSteps at(BlockPos pos) {
        return at(pos, false);
    }

    static OffsetSteps at(BlockPos pos, boolean wrapX) {
        long xProduct = (long) pos.getX() * 3129871L;
        if (wrapX) {
            xProduct = (int) xProduct;
        }
        long seed = xProduct ^ (long) pos.getZ() * 116129781L;
        seed = (int) (seed * (seed * 42317861L + 11L) >>> 16);
        seed ^= SILVER_RATIO;

        long low = mixSeed(seed);
        long high = mixSeed(seed + GOLDEN_RATIO);
        if ((low | high) == 0) {
            low = GOLDEN_RATIO;
            high = SILVER_RATIO;
        }

        int x = index(low, high);
        long mixed = low ^ high;
        low = nextLow(low, mixed);
        high = Long.rotateLeft(mixed, 28);
        int y = index(low, high);

        mixed = low ^ high;
        low = nextLow(low, mixed);
        high = Long.rotateLeft(mixed, 28);
        return new OffsetSteps(x, y, index(low, high), OffsetSteps.AUTO_DROP);
    }

    static OffsetSteps legacyAt(BlockPos pos, boolean includeY) {
        int hash = legacyHash(pos, includeY);
        return new OffsetSteps(hash >>> 16 & 15, hash >>> 20 & 15, hash >>> 24 & 15, OffsetSteps.AUTO_DROP);
    }

    static OffsetSteps legacyBamboo(BlockPos pos) {
        int hash = legacyHash(pos, false);
        return new OffsetSteps(Integer.remainderUnsigned(hash, 12), 7, (hash >>> 8) % 12, OffsetSteps.AUTO_DROP);
    }

    static OffsetSteps legacyDripstone(BlockPos pos) {
        int hash = legacyHash(pos, false);
        return new OffsetSteps(hash & 15, 7, hash >>> 8 & 15, OffsetSteps.AUTO_DROP);
    }

    private static int legacyHash(BlockPos pos, boolean includeY) {
        // Both products and the quadratic expression wrap at 32 bits.
        int hash = (pos.getX() * 3129871) ^ (pos.getZ() * 116129781);
        if (includeY) {
            hash ^= pos.getY();
        }
        return hash * (hash * 42317861 + 11);
    }

    public static Vec3 base(OffsetSteps steps, float horizontalRange, float verticalRange) {
        return new Vec3(
            axis(steps.x(), -horizontalRange, horizontalRange),
            axis(steps.y(), -verticalRange, 0),
            axis(steps.z(), -horizontalRange, horizontalRange)
        );
    }

    public static int grassDrop(BlockPos pos, Vec3 offset) {
        return grassDrop(pos, offset, false);
    }

    static int grassDrop(BlockPos pos, Vec3 offset, boolean legacyLinear) {
        int x = (int) Math.floor((float) pos.getX() + (float) offset.x);
        int y = (int) Math.floor((float) pos.getY() + (float) offset.y);
        int z = (int) Math.floor((float) pos.getZ() + (float) offset.z);
        if (legacyLinear) {
            return (z - 2 * x - y) & 3;
        }

        long xHash = hashCoordinate(x) + Integer.toUnsignedLong(POSITION_HASH_SALT);
        int xyHash = (int) (xHash ^ ((xHash >>> 2) + hashCoordinate(y) + POSITION_HASH_SALT));
        int xyzHash = xyHash ^ ((xyHash >>> 2) + (int) hashCoordinate(z) + POSITION_HASH_SALT);
        return xyzHash & 3;
    }

    private static float axis(int index, float minimum, float maximum) {
        return minimum + ((maximum - minimum) / (OffsetSteps.COUNT - 1)) * index;
    }

    private static int index(long low, long high) {
        // Bedrock takes the upper 24 bits as a fraction and multiplies by exactly 16.
        return (int) ((Long.rotateLeft(low + high, 17) + low) >>> 60);
    }

    private static long nextLow(long low, long mixed) {
        return Long.rotateLeft(low, 49) ^ (mixed << 21) ^ mixed;
    }

    private static long mixSeed(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static long hashCoordinate(int coordinate) {
        long hash = FNV_BASIS;
        for (int shift = 0; shift < 32; shift += 8) {
            hash = (hash ^ ((coordinate >>> shift) & 0xFF)) * FNV_PRIME;
        }
        return hash;
    }
}
